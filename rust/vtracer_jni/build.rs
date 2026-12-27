fn main() {
    // The crate version of vtracer lives in Cargo.lock; expose it to the version string.
    let lock = std::fs::read_to_string("Cargo.lock").unwrap_or_default();
    let mut ver = "1.1.0";
    let mut in_pkg = false;
    for line in lock.lines() {
        let l = line.trim();
        if l == "[[package]]" {
            in_pkg = false;
        } else if l == "name = \"vtracer\"" {
            in_pkg = true;
        } else if in_pkg && l.starts_with("version = ") {
            ver = l.trim_start_matches("version = ").trim_matches('"');
            break;
        }
    }
    // Leak-free static string: build.rs sets an env var for compile-time inclusion.
    println!("cargo:rustc-env=CARGO_PKG_VERSION_VTRACER={ver}");
}
