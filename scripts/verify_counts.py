#!/usr/bin/env python3
"""Compare the web catalogue with the bundled app assets and print a count table.

Reads, side by side:
  web: public/catalogue_items.json + src/ink/services/benchoKit.ts (BENCHO_BLOCKS)
  app: ink-native/app/src/main/assets/{catalogue_items,kits_curated,web_icons}.json
       ink-native/app/src/main/assets/kits_previews/*.jpg
       ARTBOARD_PRESETS in KitsRepository.kt
Fails (exit 1) when any source has fewer app entries than web entries.
"""
from __future__ import annotations

import json
import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
WEB = ROOT
APP = ROOT / "ink-native" / "app" / "src" / "main" / "assets"
KITS_REPO = ROOT / "ink-native" / "app" / "src" / "main" / "java" / "com" / "example" / "inkstudio" / "data" / "KitsRepository.kt"

SOURCES = ["Motion Lab", "beUI", "blocks.so", "Reactbits", "Bencho"]


def read_json(path: Path):
    with path.open(encoding="utf-8") as fh:
        return json.load(fh)


def web_bencho_blocks() -> list[dict]:
    text = (WEB / "src" / "ink" / "services" / "benchoKit.ts").read_text(encoding="utf-8")
    start = text.index("export const BENCHO_BLOCKS")
    body = text[text.index("[", text.index("=", start)):]
    depth = 0
    end = None
    quote = None
    escape = False
    for i, ch in enumerate(body):
        if quote:
            if escape:
                escape = False
            elif ch == "\\":
                escape = True
            elif ch == quote:
                quote = None
            continue
        if ch in "'\"`":
            quote = ch
        elif ch == "[":
            depth += 1
        elif ch == "]":
            depth -= 1
            if depth == 0:
                end = i
                break
    if end is None:
        raise SystemExit("Could not find the end of BENCHO_BLOCKS")
    array = body[: end + 1]
    entries = []
    for line in array.splitlines():
        stripped = line.strip()
        if not stripped.startswith("{"):
            continue
        m = re.search(r"source:\s*'([a-z]+)'", stripped)
        entries.append({"source": m.group(1) if m else "bencho"})
    return entries


def main() -> int:
    web_items = read_json(WEB / "public" / "catalogue_items.json")
    web_blocks = web_bencho_blocks()

    app_items = read_json(APP / "catalogue_items.json")
    app_curated = read_json(APP / "kits_curated.json")
    app_icons = read_json(APP / "web_icons.json")

    web_curated = Counter(b["source"] for b in web_blocks)
    app_curated = Counter(c["source"] for c in app_curated)

    web = {
        "Motion Lab": len(web_items),
        "beUI": web_curated["beui"],
        "blocks.so": web_curated["blocksso"],
        "Reactbits": web_curated["reactbits"],
        # The Bencho shelf on the web shows every non-Reactbits block.
        "Bencho": len(web_blocks) - web_curated["reactbits"],
    }
    app = {
        "Motion Lab": len(app_items),
        "beUI": app_curated["beui"],
        "blocks.so": app_curated["blocksso"],
        "Reactbits": app_curated["reactbits"],
        "Bencho": sum(n for s, n in app_curated.items() if s != "reactbits"),
    }

    preview_dir = APP / "kits_previews"
    preview_jpgs = len([p for p in preview_dir.glob("*.jpg") if p.is_file()]) if preview_dir.is_dir() else 0
    kits_src = KITS_REPO.read_text(encoding="utf-8")
    presets_match = re.search(r"val ARTBOARD_PRESETS\s*=\s*listOf\((.*?)\n\s*\)", kits_src, re.S)
    presets = len(re.findall(r"Artboard\(\"ab-", presets_match.group(1))) if presets_match else 0

    print(f"{'':<12}{'web':>8}{'app':>8}   status")
    print("-" * 40)
    ok = True
    for source in SOURCES:
        good = app[source] >= web[source]
        ok = ok and good
        print(f"{source:<12}{web[source]:>8}{app[source]:>8}   {'ok' if good else 'FAIL (app < web)'}")
    print("-" * 40)
    print(f"{'total':<12}{len(web_items):>8}{len(app_items):>8}   {'ok' if len(app_items) >= len(web_items) else 'FAIL (app < web)'}")
    ok = ok and len(app_items) >= len(web_items)
    print()
    print(f"preview JPGs in app/src/main/assets/kits_previews/: {preview_jpgs}")
    print(f"icons in web_icons.json: {len(app_icons)}")
    print(f"ARTBOARD_PRESETS: {presets}")
    print()
    print("RESULT:", "PASS" if ok else "FAIL")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
