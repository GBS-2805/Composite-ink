# Third-party notices

## DrPTrace 2.0.0
- Source: https://github.com/DrPlantabyte/DrPTrace, tag v2.0.0 (commit f35bc4d3d7e816200db3a7810927170e6f7a30b7)
- Licence: MIT (Copyright (c) 2021 Chris Hall). Full text: `DrPTrace-2.0.0-LICENSE.txt`.
- Used as: the core package `net.plantabyte.drptrace` copied as Java source into
  `app/src/main/java/net/plantabyte/drptrace/` (each file keeps its MIT header). The `utils`
  module is not copied (it needs java.awt).
- Role: corner-keeping Bezier refit of traced outlines, and the pure-Java fallback tracer.

## vtracer 1.1.0
- Source: https://github.com/visioncortex/vtracer (crate `vtracer` 1.1.0, MIT OR Apache-2.0,
  Copyright (c) Chris Tsang / visioncortex), with dependencies `visioncortex` 0.9.3 (MIT) and
  `flo_curves` 0.8 (Apache-2.0).
- Licence: MIT OR Apache-2.0. Full text: `vtracer-1.1.0-LICENSE.txt`.
- Used as: compiled unmodified into `libvtracer_jni.so` by `rust/vtracer_jni` and
  `scripts/build-vtracer-android.sh`; the `.so` files ship in `app/src/main/jniLibs/`.

Licence texts in this folder: `vtracer-1.1.0-LICENSE.txt` (MIT, from the 1.1.0 tag),
`visioncortex-0.9.3-LICENSE-MIT.txt`, `visioncortex-0.9.3-LICENSE-APACHE.txt`,
`flo_curves-0.8.1-LICENSE.txt` (Apache-2.0).

Not used: Potrace, AutoTrace (GPL).
