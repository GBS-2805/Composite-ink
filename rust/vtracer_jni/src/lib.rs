//! JNI bridge over vtracer 1.1.0 (MIT OR Apache-2.0, visioncortex).
//!
//! One entry point takes ARGB pixels plus a flat int config and returns a small line protocol
//! that Kotlin parses into `TraceDoc`. Progress and cancel use two atomics so a worker thread
//! can poll without touching JNI arrays while the pipeline runs.
//!
//! Config slots (`cfg: IntArray`):
//!  0 mode            0 = colours, 1 = line art, 2 = B&W
//!  1 maxColors       1..=256 (auto palette)
//!  2 filterSpeckle   px side; area = side^2
//!  3 simplifyX100    px tolerance * 100 (0 = off)
//!  4 cornerThreshold degrees
//!  5 lengthThreshX100 px * 100
//!  6 spliceThreshold degrees
//!  7 maxIterations
//!  8 optimize        0..=2
//!  9 pathPrecision   decimals
//! 10 binaryThreshold 0..=255 (B&W and line art)
//! 11 colorPrecision  1..=8 significant bits per channel
//! 12 layerDifference colour step between layers
//! 13 invert          1 = invert luminance before tracing (B&W ink/paper swap)

use std::fmt::Write as _;
use std::sync::atomic::{AtomicBool, AtomicI32, Ordering};

use jni::objects::{JClass, JIntArray};
use jni::sys::{jint, jstring};
use jni::JNIEnv;
use vtracer::ir::PathCmd;
use vtracer::progress::{CancelToken, Phase, Progress};
use vtracer::{Clustering, Color, ColorImage, Config, FitMode, Hierarchical, VectorDoc};

static CANCEL: AtomicBool = AtomicBool::new(false);
/// phase * 1000 + permille: 0 = idle, 1 = segment, 2 = compose, 3 = optimize, 4 = done.
static PROGRESS: AtomicI32 = AtomicI32::new(0);

const PHASE_SEGMENT: i32 = 1;
const PHASE_COMPOSE: i32 = 2;
const PHASE_OPTIMIZE: i32 = 3;
const PHASE_DONE: i32 = 4;

fn slot(cfg: &[jint], i: usize, default: i32) -> i32 {
    cfg.get(i).copied().unwrap_or(default)
}

#[no_mangle]
pub extern "system" fn Java_com_example_inkstudio_engine_VtracerNative_nativeCancel<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
) {
    CANCEL.store(true, Ordering::Relaxed);
}

#[no_mangle]
pub extern "system" fn Java_com_example_inkstudio_engine_VtracerNative_nativeProgress<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jint {
    PROGRESS.load(Ordering::Relaxed)
}

#[no_mangle]
pub extern "system" fn Java_com_example_inkstudio_engine_VtracerNative_nativeVersion<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jstring {
    let s = format!("vtracer {}", env!("CARGO_PKG_VERSION_VTRACER"));
    env.new_string(s).map(|v| v.into_raw()).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_inkstudio_engine_VtracerNative_nativeTrace<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    pixels: JIntArray<'local>,
    width: jint,
    height: jint,
    cfg: JIntArray<'local>,
) -> jstring {
    PROGRESS.store(0, Ordering::Relaxed);
    CANCEL.store(false, Ordering::Relaxed);
    let out = match run(&mut env, &pixels, width, height, &cfg) {
        Ok(s) => s,
        Err(e) => format!("ERR {e}"),
    };
    env.new_string(out).map(|v| v.into_raw()).unwrap_or(std::ptr::null_mut())
}

fn run(
    env: &mut JNIEnv,
    pixels: &JIntArray,
    width: jint,
    height: jint,
    cfg_arr: &JIntArray,
) -> Result<String, String> {
    if width <= 0 || height <= 0 {
        return Err("empty image".into());
    }
    let count = (width as usize) * (height as usize);
    let mut argb: Vec<jint> = vec![0; count];
    env.get_int_array_region(pixels, 0, &mut argb)
        .map_err(|e| format!("pixels: {e}"))?;
    let mut cfg: Vec<jint> = vec![0; 16];
    env.get_int_array_region(cfg_arr, 0, &mut cfg)
        .map_err(|e| format!("config: {e}"))?;

    let mode = slot(&cfg, 0, 0);
    let max_colors = slot(&cfg, 1, 12).clamp(1, 256) as usize;
    let filter_speckle = slot(&cfg, 2, 4).max(0) as usize;
    let simplify_x100 = slot(&cfg, 3, 60);
    let corner_threshold = slot(&cfg, 4, 60);
    let length_x100 = slot(&cfg, 5, 400);
    let splice_threshold = slot(&cfg, 6, 45);
    let max_iterations = slot(&cfg, 7, 10).max(1) as usize;
    let optimize = slot(&cfg, 8, 1).clamp(0, 2) as u8;
    let path_precision = slot(&cfg, 9, 2).clamp(0, 4) as u32;
    let binary_threshold = slot(&cfg, 10, 128).clamp(0, 255) as u8;
    let color_precision = slot(&cfg, 11, 8).clamp(1, 8);
    let layer_difference = slot(&cfg, 12, 16).clamp(1, 255);
    let invert = slot(&cfg, 13, 0) == 1;

    // ARGB int -> RGBA8, with optional luminance inversion for the B&W ink/paper swap.
    let mut rgba: Vec<u8> = Vec::with_capacity(count * 4);
    for p in &argb {
        let a = ((*p as u32) >> 24) & 0xFF;
        let mut r = ((*p as u32) >> 16) & 0xFF;
        let mut g = ((*p as u32) >> 8) & 0xFF;
        let mut b = (*p as u32) & 0xFF;
        if a < 128 {
            // Transparent pixels read as paper white so they never become ink.
            r = 255;
            g = 255;
            b = 255;
        }
        if invert {
            let gray = (r + g + b) / 3;
            let v = 255 - gray;
            r = v;
            g = v;
            b = v;
        }
        rgba.push(r as u8);
        rgba.push(g as u8);
        rgba.push(b as u8);
        rgba.push(255);
    }
    let img = ColorImage {
        pixels: rgba,
        width: width as usize,
        height: height as usize,
    };

    let simplify = if simplify_x100 > 0 {
        Some(simplify_x100 as f64 / 100.0)
    } else {
        None
    };

    let mut config = match mode {
        1 => Config {
            clustering: Clustering::Binary,
            mode: FitMode::LineArt,
            binary_threshold,
            filter_speckle,
            simplify,
            corner_threshold,
            path_precision: Some(path_precision),
            optimize,
            ..Config::default()
        },
        2 => Config {
            clustering: Clustering::Binary,
            hierarchical: Hierarchical::Stacked,
            mode: FitMode::Spline,
            binary_threshold,
            filter_speckle,
            simplify,
            corner_threshold,
            length_threshold: length_x100 as f64 / 100.0,
            splice_threshold,
            max_iterations,
            path_precision: Some(path_precision),
            optimize,
            ..Config::default()
        },
        _ => Config {
            clustering: Clustering::ColorCluster,
            hierarchical: Hierarchical::Stacked,
            mode: FitMode::Spline,
            max_colors: Some(max_colors),
            color_precision,
            layer_difference,
            filter_speckle,
            simplify,
            corner_threshold,
            length_threshold: length_x100 as f64 / 100.0,
            splice_threshold,
            max_iterations,
            path_precision: Some(path_precision),
            optimize,
            ..Config::default()
        },
    };
    if mode == 1 {
        // Line art always thresholds the luminance; the threshold knob is shared with B&W.
        config.binary_threshold = binary_threshold;
    }

    let pipeline = config.build().map_err(|e| format!("config: {e}"))?;
    let token = CancelToken::new();
    let token_for_cb = token.clone();
    let mut on_progress = |p: Progress| {
        let ph = match p.phase {
            Phase::Segment => PHASE_SEGMENT,
            Phase::Compose => PHASE_COMPOSE,
            Phase::Optimize => PHASE_OPTIMIZE,
        };
        let permille = (p.fraction * 1000.0).round() as i32;
        PROGRESS.store(ph * 1000 + permille, Ordering::Relaxed);
        if CANCEL.load(Ordering::Relaxed) {
            token_for_cb.cancel();
        }
    };
    let doc = pipeline
        .run_with_progress(&img, &token, &mut on_progress)
        .map_err(|e| format!("trace: {e}"))?;
    PROGRESS.store(PHASE_DONE * 1000, Ordering::Relaxed);

    Ok(encode(&doc))
}

/// Line protocol:
///   OK <width> <height> <shapeCount>
///   S <fill|none> <strokeWidth>
///   P M x,y L x,y C x1,y1 x2,y2 x,y Z
/// One `P` line per subpath; the `S` line applies to the `P` lines that follow it.
fn encode(doc: &VectorDoc) -> String {
    let mut out = String::with_capacity(64 * 1024);
    let _ = writeln!(out, "OK {} {} {}", doc.width, doc.height, doc.shapes.len());
    for shape in &doc.shapes {
        let c: Color = shape.paint.color();
        let fill = format!("#{:02x}{:02x}{:02x}", c.r, c.g, c.b);
        match shape.stroke {
            Some(w) => {
                let _ = writeln!(out, "S none {:.2}", w);
            }
            None => {
                let _ = writeln!(out, "S {} 0.00", fill);
            }
        }
        for sub in &shape.path.subpaths {
            out.push('P');
            for cmd in &sub.commands {
                match cmd {
                    PathCmd::MoveTo(p) => {
                        let _ = write!(out, " M {:.2},{:.2}", p.x, p.y);
                    }
                    PathCmd::LineTo(p) => {
                        let _ = write!(out, " L {:.2},{:.2}", p.x, p.y);
                    }
                    PathCmd::CubicTo(c1, c2, p) => {
                        let _ = write!(
                            out,
                            " C {:.2},{:.2} {:.2},{:.2} {:.2},{:.2}",
                            c1.x, c1.y, c2.x, c2.y, p.x, p.y
                        );
                    }
                    PathCmd::Close => out.push_str(" Z"),
                }
            }
            out.push('\n');
        }
    }
    out
}
