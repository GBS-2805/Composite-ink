package com.example.inkstudio.ui.components

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.SystemClock
import android.util.Log
import android.view.TextureView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicReference

/**
 * Exact web wheel shader, drawn with OpenGL ES 2.0 into a TextureView.
 *
 * WebGL (GooeyToolWheel.tsx FRAG_SRC) renders the canvas at 172x210 CSS px *
 * min(dpr, 2) = 344x420. Native renders the same shader into a 344x420 FBO and
 * linearly blits it to the TextureView, so the goo edge, thermal edge and riso
 * grain have the same sampling grid and filtering as the web canvas. Motion is
 * driven by the Compose frame loop through [WheelGlState.time].
 */
internal data class WheelGlState(
    val blobData: FloatArray,
    val coolData: FloatArray,
    val count: Int,
    val hotX: Float,
    val hotY: Float,
    val hotRadius: Float,
    val heatOn: Float,
    val time: Float,
    val heat: Boolean,
    val excl: FloatArray
) {
    // Frozen proof clocks and settled rest frames produce identical state;
    // skip the GL draw so the emulator/software GL pipe stays free for HWUI.
    fun sameAs(o: WheelGlState): Boolean =
        count == o.count && hotX == o.hotX && hotY == o.hotY &&
            hotRadius == o.hotRadius && heatOn == o.heatOn && time == o.time &&
            heat == o.heat && blobData.contentEquals(o.blobData) &&
            coolData.contentEquals(o.coolData) && excl.contentEquals(o.excl)
}

internal class WheelGlTextureView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    private val pending = AtomicReference<WheelGlState?>(null)
    private val egl = WheelEgl()
    @Volatile private var running = false
    private var renderThread: Thread? = null
    private var bufferW = 0
    private var bufferH = 0

    init {
        isOpaque = false
        isClickable = false
        isFocusable = false
        surfaceTextureListener = this
    }

    fun submit(state: WheelGlState) {
        pending.set(state)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        bufferW = width
        bufferH = height
        running = true
        renderThread = Thread({
            if (!egl.create(surface)) {
                running = false
                return@Thread
            }
            val renderer = (GLES20.glGetString(GLES20.GL_RENDERER) ?: "").lowercase()
            val software = SOFTWARE_RENDERERS.any { renderer.contains(it) }
            Log.d("WheelGl", "renderer=$renderer software=$software")
            var lastDrawn: WheelGlState? = null
            try {
                // On software GL, let HWUI finish its startup shader compile
                // before the wheel threads start using the shared GL pipe.
                if (software) Thread.sleep(1200)
                while (running) {
                    val frameStart = SystemClock.uptimeMillis()
                    val next = pending.getAndSet(null)
                    if (next != null && (lastDrawn == null || !next.sameAs(lastDrawn!!))) {
                        egl.draw(next, bufferW, bufferH)
                        egl.swap()
                        lastDrawn = next
                    }
                    val minInterval = if (software) 220L else 4L
                    val waitMs = minInterval - (SystemClock.uptimeMillis() - frameStart)
                    if (waitMs > 4L) Thread.sleep(waitMs) else Thread.sleep(4)
                }
            } catch (_: InterruptedException) {
            } finally {
                egl.release()
            }
        }, "wheel-gl").apply { start() }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        bufferW = width
        bufferH = height
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        running = false
        renderThread?.let { thread ->
            thread.interrupt()
            try {
                thread.join(600)
            } catch (_: InterruptedException) {
            }
        }
        renderThread = null
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
}

private val SOFTWARE_RENDERERS = listOf("swiftshader", "emulator", "translator", "llvmpipe", "softpipe")

private class WheelEgl {
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var surface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var program = 0
    private var blitProgram = 0
    private var quadBuf = 0
    private var fbo = 0
    private var fboTexture = 0
    private var uRes = -1
    private var uCount = -1
    private var uBlobs = -1
    private var uHot = -1
    private var uHeatOn = -1
    private var uTime = -1
    private var uCool = -1
    private var uPalette = -1
    private var uExcl0 = -1
    private var uExcl1 = -1
    private val blobFlat = FloatArray(MAX_BLOBS * 4)
    private val coolFlat = FloatArray(MAX_BLOBS)

    fun create(texture: SurfaceTexture): Boolean {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display == EGL14.EGL_NO_DISPLAY) return false
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) return false
        val configAttrs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(display, configAttrs, 0, configs, 0, 1, numConfigs, 0) ||
            numConfigs[0] <= 0 || configs[0] == null
        ) return false
        val config = configs[0]!!
        context = EGL14.eglCreateContext(
            display, config, EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
        )
        if (context == EGL14.EGL_NO_CONTEXT) return false
        surface = EGL14.eglCreateWindowSurface(display, config, texture, intArrayOf(EGL14.EGL_NONE), 0)
        if (surface == EGL14.EGL_NO_SURFACE) return false
        if (!EGL14.eglMakeCurrent(display, surface, surface, context)) return false

        program = buildProgram(WHEEL_VERT, WHEEL_FRAG)
        blitProgram = buildProgram(WHEEL_VERT, BLIT_FRAG)
        if (program == 0 || blitProgram == 0) return false

        val vertices = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val vb = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vb.put(vertices).position(0)
        val bufs = IntArray(1)
        GLES20.glGenBuffers(1, bufs, 0)
        quadBuf = bufs[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadBuf)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vb, GLES20.GL_STATIC_DRAW)

        // Web canvas backing store: 172 x 210 CSS px * min(dpr, 2).
        val fw = (WHEEL_WIDTH_DP * WHEEL_BUFFER_SCALE).toInt()
        val fh = (WHEEL_HEIGHT_DP * WHEEL_BUFFER_SCALE).toInt()
        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        fboTexture = tex[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTexture)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
            fw, fh, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null
        )
        val fbs = IntArray(1)
        GLES20.glGenFramebuffers(1, fbs, 0)
        fbo = fbs[0]
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo)
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D, fboTexture, 0
        )
        if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) != GLES20.GL_FRAMEBUFFER_COMPLETE) {
            return false
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)

        uRes = GLES20.glGetUniformLocation(program, "u_resolution")
        uCount = GLES20.glGetUniformLocation(program, "u_count")
        uBlobs = GLES20.glGetUniformLocation(program, "u_blobs[0]")
        uHot = GLES20.glGetUniformLocation(program, "u_hot")
        uHeatOn = GLES20.glGetUniformLocation(program, "u_heatOn")
        uTime = GLES20.glGetUniformLocation(program, "u_time")
        uCool = GLES20.glGetUniformLocation(program, "u_cool[0]")
        uPalette = GLES20.glGetUniformLocation(program, "u_palette")
        uExcl0 = GLES20.glGetUniformLocation(program, "u_excl0")
        uExcl1 = GLES20.glGetUniformLocation(program, "u_excl1")
        return true
    }

    fun draw(state: WheelGlState, viewW: Int, viewH: Int) {
        if (viewW <= 0 || viewH <= 0) return
        val fw = (WHEEL_WIDTH_DP * WHEEL_BUFFER_SCALE).toInt()
        val fh = (WHEEL_HEIGHT_DP * WHEEL_BUFFER_SCALE).toInt()
        java.util.Arrays.fill(blobFlat, 0f)
        java.util.Arrays.fill(coolFlat, 0f)
        val n = state.count.coerceIn(0, MAX_BLOBS)
        System.arraycopy(state.blobData, 0, blobFlat, 0, n * 4)
        System.arraycopy(state.coolData, 0, coolFlat, 0, n)

        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo)
        GLES20.glViewport(0, 0, fw, fh)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)
        GLES20.glUniform2f(uRes, WHEEL_WIDTH_DP, WHEEL_HEIGHT_DP)
        GLES20.glUniform1i(uCount, n)
        GLES20.glUniform4fv(uBlobs, MAX_BLOBS, blobFlat, 0)
        GLES20.glUniform3f(uHot, state.hotX, state.hotY, state.hotRadius)
        GLES20.glUniform1f(uHeatOn, state.heatOn)
        GLES20.glUniform1f(uTime, state.time)
        GLES20.glUniform1f(uPalette, if (state.heat) 1f else 0f)
        GLES20.glUniform4f(uExcl0, state.excl[0], state.excl[1], state.excl[2], state.excl[3])
        GLES20.glUniform4f(uExcl1, state.excl[4], state.excl[5], state.excl[6], state.excl[7])
        GLES20.glUniform1fv(uCool, MAX_BLOBS, coolFlat, 0)
        drawQuad(program)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, viewW, viewH)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(blitProgram)
        val loc = GLES20.glGetAttribLocation(blitProgram, "a_pos")
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTexture)
        val texLoc = GLES20.glGetUniformLocation(blitProgram, "u_tex")
        GLES20.glUniform1i(texLoc, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadBuf)
        GLES20.glEnableVertexAttribArray(loc)
        GLES20.glVertexAttribPointer(loc, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(loc)
    }

    private fun drawQuad(prog: Int) {
        val loc = GLES20.glGetAttribLocation(prog, "a_pos")
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadBuf)
        GLES20.glEnableVertexAttribArray(loc)
        GLES20.glVertexAttribPointer(loc, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(loc)
    }

    fun swap() {
        if (display != EGL14.EGL_NO_DISPLAY && surface != EGL14.EGL_NO_SURFACE) {
            EGL14.eglSwapBuffers(display, surface)
        }
    }

    fun release() {
        if (display != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)
        }
        display = EGL14.EGL_NO_DISPLAY
        context = EGL14.EGL_NO_CONTEXT
        surface = EGL14.EGL_NO_SURFACE
        program = 0
        blitProgram = 0
    }

    private fun buildProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vsSrc)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fsSrc)
        if (vs == 0 || fs == 0) return 0
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (status[0] != 1) Log.e("WheelGl", "link failed: " + GLES20.glGetProgramInfoLog(prog))
        return if (status[0] == 1) prog else 0
    }

    private fun compile(type: Int, src: String): Int {
        val sh = GLES20.glCreateShader(type)
        GLES20.glShaderSource(sh, src)
        GLES20.glCompileShader(sh)
        val status = IntArray(1)
        GLES20.glGetShaderiv(sh, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] != 1) Log.e("WheelGl", "compile failed: " + GLES20.glGetShaderInfoLog(sh))
        return if (status[0] == 1) sh else 0
    }
}

private const val WHEEL_VERT = """
attribute vec2 a_pos;
varying vec2 v_uv;
void main() {
  v_uv = a_pos * 0.5 + 0.5;
  gl_Position = vec4(a_pos, 0.0, 1.0);
}
"""

private const val BLIT_FRAG = """
precision mediump float;
varying vec2 v_uv;
uniform sampler2D u_tex;
void main() {
  gl_FragColor = texture2D(u_tex, v_uv);
}
"""

// Adapted from src/ink/components/GooeyToolWheel.tsx FRAG_SRC. The blob loop
// is unrolled with constant uniform indexes (same 34 terms, zero padded), and
// exp uses fastExpNeg; the math is identical to <1e-4 relative error.
private const val WHEEL_FRAG_TEMPLATE = """
precision highp float;
varying vec2 v_uv;

uniform vec2 u_resolution;
uniform int u_count;
uniform vec4 u_blobs[${MAX_BLOBS}]; // xy = canvas px (top-left origin), z = sigma, w = weight
uniform vec3 u_hot;                 // xy = active reveal center px, z = reveal disc radius
uniform float u_heatOn;             // 0..1 reveal power
uniform float u_time;
uniform float u_cool[${MAX_BLOBS}]; // 0 = full heat orb, 1 = faded frosted orb
uniform float u_palette;            // 0 = goo gradient, 1 = heat thermal
uniform vec4 u_excl0;               // keep-out border: xy center canvas px, zw half extents (0 = off)
uniform vec4 u_excl1;               // second keep-out border (redo)

// exp(-t) to <1e-4 relative error on t in [0, 12]: 6-term Taylor for
// exp(-t/16), raised to the 16th power. Same value as exp(-t) to well below
// 8-bit color, without the software-GL exp cost for every blob per fragment.
float fastExpNeg(float t) {
  float x = t * 0.0625;
  float e = 1.0 + x * (-1.0 + x * (0.5 + x * (-0.16666667 + x * (0.041666668 + x * (-0.008333334 + x * 0.001388889)))));
  e *= e;
  e *= e;
  e *= e;
  e *= e;
  return e;
}

vec2 evalBlob(vec2 p, vec4 b, float cool) {
  vec2 d = p - b.xy;
  float t = dot(d, d) / (2.0 * b.z * b.z);
  // t >= 12 -> exp(-t) < 6.2e-6; summing all 34 blobs stays under 2e-4
  // field, far below the 0.40 edge and its 0.042 half width. Skipping the
  // tail is visually identical to FRAG_SRC and keeps software GL moving.
  if (t < 12.0) {
    float g = b.w * fastExpNeg(t);
    return vec2(g, cool * g);
  }
  return vec2(0.0);
}

void evalFieldCool(vec2 p, out float f, out float coolMask) {
  float fAcc = 0.0;
  float cAcc = 0.0;
__BLOB_EVAL__
  if (u_excl0.z > 0.0) {
    vec2 q0 = abs(p - u_excl0.xy) - u_excl0.zw;
    float d0 = length(max(q0, 0.0)) + min(max(q0.x, q0.y), 0.0);
    fAcc -= 1.4 * exp(-max(d0, 0.0) / 7.0);
  }
  if (u_excl1.z > 0.0) {
    vec2 q1 = abs(p - u_excl1.xy) - u_excl1.zw;
    float d1 = length(max(q1, 0.0)) + min(max(q1.x, q1.y), 0.0);
    fAcc -= 1.4 * exp(-max(d1, 0.0) / 7.0);
  }
  f = fAcc;
  coolMask = clamp(cAcc / max(fAcc, 0.0001), 0.0, 1.0);
}

vec3 neonLut(float u) {
  // The bencho editor's shipped NEON ramp (editor gist 5d6e0f28), verbatim:
  // pink rim -> red -> gold -> teal -> blue -> deep blue core.
  if (u < 0.10) return mix(vec3(1.000, 0.588, 0.882), vec3(1.000, 0.353, 0.745), u / 0.10);
  if (u < 0.20) return mix(vec3(1.000, 0.353, 0.745), vec3(1.000, 0.196, 0.235), (u - 0.10) / 0.10);
  if (u < 0.32) return mix(vec3(1.000, 0.196, 0.235), vec3(1.000, 0.588, 0.157), (u - 0.20) / 0.12);
  if (u < 0.42) return mix(vec3(1.000, 0.588, 0.157), vec3(1.000, 0.894, 0.392), (u - 0.32) / 0.10);
  if (u < 0.54) return mix(vec3(1.000, 0.894, 0.392), vec3(0.471, 0.843, 1.000), (u - 0.42) / 0.12);
  if (u < 0.68) return mix(vec3(0.471, 0.843, 1.000), vec3(0.157, 0.471, 0.961), (u - 0.54) / 0.14);
  if (u < 0.84) return mix(vec3(0.157, 0.471, 0.961), vec3(0.047, 0.173, 0.588), (u - 0.68) / 0.16);
  return mix(vec3(0.047, 0.173, 0.588), vec3(0.024, 0.071, 0.314), clamp((u - 0.84) / 0.16, 0.0, 1.0));
}

vec3 thermalRamp(float t) {
  // Sampled from the approved thermal master (photo-67e836 / v14 mock), core -> rim:
  // red -> orange -> green -> teal -> blue -> indigo -> deep blue -> navy rim.
  if (t < 0.10) return vec3(1.000, 0.259, 0.224);
  if (t < 0.26) return mix(vec3(1.000, 0.259, 0.224), vec3(0.984, 0.576, 0.306), (t - 0.10) / 0.16);
  if (t < 0.40) return mix(vec3(0.984, 0.576, 0.306), vec3(0.533, 0.788, 0.431), (t - 0.26) / 0.14);
  if (t < 0.52) return mix(vec3(0.533, 0.788, 0.431), vec3(0.239, 0.737, 0.663), (t - 0.40) / 0.12);
  if (t < 0.66) return mix(vec3(0.239, 0.737, 0.663), vec3(0.337, 0.631, 0.820), (t - 0.52) / 0.11);
  if (t < 0.80) return mix(vec3(0.337, 0.631, 0.820), vec3(0.286, 0.439, 0.694), (t - 0.63) / 0.14);
  if (t < 0.92) return mix(vec3(0.286, 0.439, 0.694), vec3(0.192, 0.271, 0.514), (t - 0.77) / 0.13);
  return mix(vec3(0.192, 0.271, 0.514), vec3(0.153, 0.212, 0.451), clamp((t - 0.90) / 0.10, 0.0, 1.0));
}

void main() {
  vec2 px = vec2(v_uv.x, 1.0 - v_uv.y) * u_resolution;
  float field;
  float coolMask;
  evalFieldCool(px, field, coolMask);

  float edge = 0.40;
  float fw = mix(0.085, 0.042, u_palette);
  float alpha = smoothstep(edge - fw, edge + fw, field);
  if (alpha <= 0.004) {
    gl_FragColor = vec4(0.0);
    return;
  }

  // Normalized interior depth (0 at silhouette edge, 1 deep inside puddle/orb)
  float bodyDepth = clamp((field - edge) / 0.38, 0.0, 1.0);

  // Circular thermal reveal disc centered on active orb / crest
  vec2 dh = px - u_hot.xy;
  float rHot = max(16.0, u_hot.z);
  float distH = length(dh);
  float disc = exp(-(distH * distH) / (2.0 * rHot * rHot));
  float breath = 1.0 + 0.02 * sin(u_time * 2.2 + dh.x * 0.06);
  float reveal = clamp(disc * u_heatOn * breath, 0.0, 1.0);

  vec3 colOut;
  if (u_palette > 0.5) {
    // Approved thermal master (photo-67e836 + the v14 mock the user signed off):
    // the ramp fills the WHOLE goo — navy rim through blue, teal, green, gold
    // and orange into the red cores under the icons. Heat is a full-mass field
    // (body depth + wide soft core falloff); no hard-edged reveal disc anywhere.
    vec2 dhb = px - u_hot.xy;
    float rCore = max(12.0, u_hot.z * 0.35);
    float coreFall = exp(-dot(dhb, dhb) / (2.0 * rCore * rCore));
    // Mock-matched thermal fill: the ramp radiates from the crest core across
    // the whole mass — red core, gold ring, teal/green body, blue-navy rim.
    float R = max(90.0, u_hot.z * 4.2);
    float h = clamp(1.0 - length(dhb) / R, 0.0, 1.0) + 0.26 * coreFall * u_heatOn * u_heatOn;
    colOut = thermalRamp(pow(clamp(1.0 - h, 0.0, 1.0), 0.90)) * (0.85 + 0.15 * u_heatOn);
    // riso grain so the field reads printed, not plastic
    float gn = fract(sin(dot(px + vec2(u_time * 13.0, u_time * 7.0), vec2(12.9898, 78.233))) * 43758.5453);
    colOut *= 0.94 + 0.12 * gn;
  } else {
    // Goo palette (photo-d41623): soft multi-stop gradient cloud under the
    // cursor and icons — pale lavender edge out to a warm pink core, feathered.
    // The docked orb's heat deepens its core slightly.
    // photo-d41623 ramp: pink core (#FFC4D2 -> #F4A0C8) out through lilac
    // (#C9A6E8 -> #B88EE0), feathered; the gradient spans the whole body,
    // not just the deep orb interiors.
    float d = clamp((field - edge) / 0.22 + reveal * 0.15, 0.0, 1.0);
    vec3 cRim   = vec3(0.722, 0.557, 0.878); // #B88EE0 deep lilac
    vec3 cLilac = vec3(0.788, 0.651, 0.909); // #C9A6E8
    vec3 cPink  = vec3(0.957, 0.627, 0.784); // #F4A0C8
    vec3 cCore  = vec3(1.0, 0.769, 0.824);   // #FFC4D2
    vec3 orbCol = mix(cRim, cLilac, smoothstep(0.0, 0.30, d));
    orbCol = mix(orbCol, cPink, smoothstep(0.30, 0.62, d));
    orbCol = mix(orbCol, cCore, smoothstep(0.62, 1.0, d));
    colOut = orbCol;
  }

  float alphaOut = alpha * mix(1.0, 0.62, coolMask);

  gl_FragColor = vec4(colOut * alphaOut, alphaOut);
}
"""

private val WHEEL_FRAG: String = WHEEL_FRAG_TEMPLATE.replace(
    "__BLOB_EVAL__",
    buildString {
        for (i in 0 until MAX_BLOBS) {
            append("  { vec2 r$i = evalBlob(p, u_blobs[$i], u_cool[$i]); fAcc += r$i.x; cAcc += r$i.y; }\n")
        }
    }
)
