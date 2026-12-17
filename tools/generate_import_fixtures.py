#!/usr/bin/env python3
"""Builds the small, real PSD and PDF-compatible AI fixtures used by unit tests."""
from pathlib import Path
import struct

ROOT = Path(__file__).resolve().parents[1]
FIXTURES = ROOT / "app" / "src" / "test" / "resources" / "fixtures"
FIXTURES.mkdir(parents=True, exist_ok=True)


def be16(value):
    return struct.pack(">H", value & 0xFFFF)


def be32(value):
    return struct.pack(">I", value & 0xFFFFFFFF)


def i32(value):
    return struct.pack(">i", value)


def pad4(data):
    return data + b"\0" * ((4 - len(data) % 4) % 4)


def pad2(data):
    return data + b"\0" * (len(data) % 2)


def pascal_name(name):
    raw = name.encode("macroman")
    return pad4(bytes([len(raw)]) + raw)


def additional_block(key, data):
    return b"8BIM" + key + be32(len(data)) + pad2(data)


def layer_record(name, top, left, bottom, right, blend, opacity, flags, section=None, channels=4):
    width = right - left
    height = bottom - top
    channel_info = b""
    for channel_id in ([0, 1, 2, -1] if channels == 4 else []):
        length = 2 + width * height
        channel_info += struct.pack(">hI", channel_id, length)
    extra = b""
    extra += be32(0)  # layer mask data
    extra += be32(0)  # blending ranges
    extra += pascal_name(name)
    if name:
        unicode_name = name.encode("utf-16-be")
        extra += additional_block(b"luni", be32(len(name)) + unicode_name)
    if section is not None:
        extra += additional_block(b"lsct", be32(section))
    record = b"".join([
        i32(top), i32(left), i32(bottom), i32(right),
        be16(channels), channel_info,
        b"8BIM", blend,
        bytes([opacity, 0, flags, 0]),
        be32(len(extra)), extra,
    ])
    return record


def plane(width, height, color):
    return bytes(color) * (width * height)


def build_psd():
    width, height = 320, 240
    header = b"8BPS" + be16(1) + b"\0" * 6 + be16(3) + be32(height) + be32(width) + be16(8) + be16(3)
    color_mode = be32(0)
    resources = be32(0)

    red = dict(name="Red block", top=50, left=40, bottom=130, right=160, blend=b"norm", opacity=255, flags=0x08)
    blue = dict(name="Blue overlay", top=120, left=100, bottom=200, right=260, blend=b"mul ", opacity=128, flags=0x08)
    hidden = dict(name="Hidden note", top=20, left=180, bottom=80, right=300, blend=b"scrn", opacity=255, flags=0x0A)
    group_start = dict(name="", top=0, left=0, bottom=0, right=0, blend=b"pass", opacity=255, flags=0x18, section=3, channels=0)
    group_end = dict(name="Shapes", top=0, left=0, bottom=0, right=0, blend=b"pass", opacity=255, flags=0x08, section=1, channels=0)

    order = [red, group_start, blue, hidden, group_end]
    records = b"".join(layer_record(**layer) for layer in order)
    channel_data = b""
    for layer in [red, blue, hidden]:
        w = layer["right"] - layer["left"]
        h = layer["bottom"] - layer["top"]
        if layer is red:
            rgba = (255, 0, 0, 255)
        elif layer is blue:
            rgba = (0, 90, 255, 255)
        else:
            rgba = (0, 230, 120, 255)
        for index in range(4):
            channel_data += be16(0) + plane(w, h, rgba[index:index + 1])

    layer_info_body = struct.pack(">h", len(order)) + records + channel_data
    if len(layer_info_body) % 2:
        layer_info_body += b"\0"
    layer_info = be32(len(layer_info_body)) + layer_info_body
    layer_and_mask_body = layer_info + be32(0)
    if len(layer_and_mask_body) % 2:
        layer_and_mask_body += b"\0"
    layer_and_mask = be32(len(layer_and_mask_body)) + layer_and_mask_body

    composite = be16(0)
    composite += bytes([240]) * (width * height)
    composite += bytes([238]) * (width * height)
    composite += bytes([232]) * (width * height)
    (FIXTURES / "three-layers.psd").write_bytes(header + color_mode + resources + layer_and_mask + composite)


def build_ai():
    width, height = 400, 240
    content = b"""1 0 0 rg
10 10 m
110 10 l
60 90 l
h
f
0 1 0 rg
150 30 80 60 re
f
0 0 1 rg
250 100 m
330 100 l
330 160 l
250 160 l
h
f
"""
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {width} {height}] /Contents 4 0 R /Resources << >> >>".encode(),
        b"<< /Length " + str(len(content)).encode() + b" >>\nstream\n" + content + b"endstream",
    ]
    output = bytearray(b"%PDF-1.5\n%\xe2\xe3\xcf\xd3\n%AI24_PDFCompatible\n")
    offsets = [0]
    for number, body in enumerate(objects, start=1):
        offsets.append(len(output))
        output += f"{number} 0 obj\n".encode() + body + b"\nendobj\n"
    xref = len(output)
    output += f"xref\n0 {len(objects) + 1}\n".encode()
    output += b"0000000000 65535 f \n"
    for offset in offsets[1:]:
        output += f"{offset:010d} 00000 n \n".encode()
    output += f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()
    (FIXTURES / "three-paths.ai").write_bytes(output)


def build_image_ai():
    width, height = 300, 200
    content = b"q\n20 0 0 20 40 40 cm\n/Im0 Do\nQ\n"
    pixels = bytes([255, 0, 0, 0, 255, 0, 0, 0, 255, 255, 255, 255])
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {width} {height}] /Contents 4 0 R /Resources << /XObject << /Im0 5 0 R >> >> >>".encode(),
        b"<< /Length " + str(len(content)).encode() + b" >>\nstream\n" + content + b"endstream",
        b"<< /Type /XObject /Subtype /Image /Width 2 /Height 2 /ColorSpace /DeviceRGB /BitsPerComponent 8 /Length 12 >>\nstream\n"
        + pixels + b"\nendstream",
    ]
    output = bytearray(b"%PDF-1.5\n%\xe2\xe3\xcf\xd3\n%AI24_PDFCompatible\n")
    offsets = [0]
    for number, body in enumerate(objects, start=1):
        offsets.append(len(output))
        output += f"{number} 0 obj\n".encode() + body + b"\nendobj\n"
    xref = len(output)
    output += f"xref\n0 {len(objects) + 1}\n".encode()
    output += b"0000000000 65535 f \n"
    for offset in offsets[1:]:
        output += f"{offset:010d} 00000 n \n".encode()
    output += f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()
    (FIXTURES / "placed-image.ai").write_bytes(output)


def build_gradient_ai():
    width, height = 300, 200
    content = b"q\n40 40 220 120 re W n\n/Sh0 sh\nQ\n"
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {width} {height}] /Contents 4 0 R /Resources << /Shading << /Sh0 5 0 R >> >> >>".encode(),
        b"<< /Length " + str(len(content)).encode() + b" >>\nstream\n" + content + b"endstream",
        b"<< /ShadingType 2 /ColorSpace /DeviceRGB /Coords [40 40 260 160] "
        b"/Function << /FunctionType 2 /Domain [0 1] /C0 [1 0 0] /C1 [0 0 1] /N 1 >> /Extend [true true] >>",
    ]
    output = bytearray(b"%PDF-1.5\n%\xe2\xe3\xcf\xd3\n%AI24_PDFCompatible\n")
    offsets = [0]
    for number, body in enumerate(objects, start=1):
        offsets.append(len(output))
        output += f"{number} 0 obj\n".encode() + body + b"\nendobj\n"
    xref = len(output)
    output += f"xref\n0 {len(objects) + 1}\n".encode()
    output += b"0000000000 65535 f \n"
    for offset in offsets[1:]:
        output += f"{offset:010d} 00000 n \n".encode()
    output += f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()
    (FIXTURES / "gradient.ai").write_bytes(output)


def write_pdf(path, width, height, content, extra_objects=(), resources="<< >>", header=b"%PDF-1.5\n%\xe2\xe3\xcf\xd3\n"):
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {width} {height}] /Contents 4 0 R /Resources {resources} >>".encode(),
        b"<< /Length " + str(len(content)).encode() + b" >>\nstream\n" + content + b"endstream",
    ] + list(extra_objects)
    output = bytearray(header)
    offsets = [0]
    for number, body in enumerate(objects, start=1):
        offsets.append(len(output))
        output += f"{number} 0 obj\n".encode() + body + b"\nendobj\n"
    xref = len(output)
    output += f"xref\n0 {len(objects) + 1}\n".encode()
    output += b"0000000000 65535 f \n"
    for offset in offsets[1:]:
        output += f"{offset:010d} 00000 n \n".encode()
    output += f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()
    path.write_bytes(output)


def build_pdf_vector():
    width, height = 420, 300
    # Four real painting paths: red triangle, green rectangle, blue bezier
    # circle, and a blue stroked line inside a 2x CTM (stroke width 6).
    content = b"""1 0 0 rg
30 30 m
150 30 l
90 140 l
h
f
0 0.7 0.4 rg
180 30 90 110 re
f
0.15 0.35 0.95 rg
370 90 m
370 117.61 347.61 140 320 140 c
292.39 140 270 117.61 270 90 c
270 62.39 292.39 40 320 40 c
347.61 40 370 62.39 370 90 c
h
f
q
2 0 0 2 30 190 cm
0 0 1 RG
3 w
0 0 m
80 0 l
S
Q
"""
    write_pdf(FIXTURES / "vector-paths.pdf", width, height, content)


def build_pdf_no_vectors():
    import zlib
    width, height, iw, ih = 420, 300, 42, 30
    pixels = bytearray()
    for y in range(ih):
        for x in range(iw):
            r, g, b = 244, 239, 230
            if 3 <= x < 18 and 4 <= y < 26:
                r, g, b = 235, 99, 27
            if 23 <= x < 39 and 6 <= y < 24:
                r, g, b = 37, 99, 235
            if 10 <= x < 32 and 13 <= y < 18:
                r, g, b = 24, 24, 27
            pixels += bytes((r, g, b))
    data = zlib.compress(bytes(pixels))
    content = b"q\n420 0 0 300 0 0 cm\n/Im0 Do\nQ\n"
    image = (
        f"<< /Type /XObject /Subtype /Image /Width {iw} /Height {ih} /ColorSpace /DeviceRGB "
        f"/BitsPerComponent 8 /Filter /FlateDecode /Length {len(data)} >>\nstream\n"
    ).encode() + data + b"\nendstream"
    write_pdf(
        FIXTURES / "no-vectors.pdf", width, height, content,
        extra_objects=[image],
        resources="<< /XObject << /Im0 5 0 R >> >>",
    )



if __name__ == "__main__":
    build_psd()
    build_ai()
    build_gradient_ai()
    build_image_ai()
    build_pdf_vector()
    build_pdf_no_vectors()
    print("fixtures:", *(p.name for p in sorted(FIXTURES.iterdir())))
