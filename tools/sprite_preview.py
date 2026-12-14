#!/usr/bin/env python3
"""Renderiza os sprites de SpriteArt.kt numa folha de contato PNG para conferir a arte.

Uso:  python tools/sprite_preview.py [saida.png]

Lê a paleta de Sprite.kt e os desenhos de SpriteArt.kt (mesmos arquivos do app), valida que todas as
linhas de cada desenho têm o mesmo tamanho e desenha: sprites coloridos sobre creme e sobre azul
escuro (os dois temas), e glifos em branco sobre azul petróleo. Requer Pillow.
"""
import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
SPRITES_DIR = ROOT / "app/src/main/kotlin/com/rodrigoleao/meuslocais/core/designsystem/sprites"
SCALE = 8
CREAM = (0xF4, 0xE4, 0xBF)
NIGHT = (0x17, 0x2B, 0x3A)
PETROL = (0x25, 0x4B, 0x59)


def load_palette():
    text = (SPRITES_DIR / "Sprite.kt").read_text(encoding="utf-8")
    return {m.group(1): tuple(int(m.group(2)[i:i + 2], 16) for i in (2, 4, 6))
            for m in re.finditer(r"'(.)' to 0x([0-9A-Fa-f]{8})", text)}


def load_art():
    found = []
    pattern = re.compile(r'val (\w+) = (sprite|glyph)\(\s*"""(.*?)"""', re.S)
    for filename in ("SpriteArt.kt", "SceneArt.kt"):
        text = (SPRITES_DIR / filename).read_text(encoding="utf-8")
        # O objeto (SpriteArt/GlyphArt/SceneArt) é o último "object X" antes do val.
        for m in pattern.finditer(text):
            owner = re.findall(r"object (\w+)", text[:m.start()])[-1]
            rows = [r.strip() for r in m.group(3).splitlines() if r.strip()]
            found.append((owner, m.group(1), m.group(2), rows))
    return found


def validate(name, rows):
    widths = {len(r) for r in rows}
    if len(widths) != 1:
        bad = [(i, len(r)) for i, r in enumerate(rows) if len(r) != len(rows[0])]
        raise SystemExit(f"ERRO {name}: largura esperada {len(rows[0])}, linhas fora: {bad}")


def draw_sprite(canvas, x, y, rows, kind, palette, tint=(255, 255, 255)):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch == ".":
                continue
            color = tint if kind == "glyph" else palette[ch]
            canvas.rectangle([x + i * SCALE, y + j * SCALE, x + (i + 1) * SCALE - 1, y + (j + 1) * SCALE - 1], fill=color)


def main():
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "tools/sprite_preview.png"
    palette = load_palette()
    art = load_art()
    for owner, name, kind, rows in art:
        validate(f"{owner}.{name}", rows)
    only = {n.upper() for n in sys.argv[2:]}  # opcional: nomes dos desenhos a mostrar
    if only:
        art = [a for a in art if a[1] in only]

    biggest = max(max(len(rows[0]), len(rows)) for _, _, _, rows in art)
    cell_w = cell_h = max(150, biggest * SCALE + 40)
    cols = 6 if cell_w <= 150 else 4
    rows_count = (len(art) + cols - 1) // cols
    image = Image.new("RGB", (cols * cell_w, rows_count * cell_h * 2 // 1 + 0), NIGHT)
    d = ImageDraw.Draw(image)
    for index, (owner, name, kind, rows) in enumerate(art):
        cx, cy = (index % cols) * cell_w, (index // cols) * cell_h * 2
        # fundo creme (tema Dia / slot do card) em cima, azul escuro (tema Noite) embaixo
        d.rectangle([cx, cy, cx + cell_w - 1, cy + cell_h - 1], fill=PETROL if kind == "glyph" else CREAM)
        d.rectangle([cx, cy + cell_h, cx + cell_w - 1, cy + 2 * cell_h - 1], fill=NIGHT)
        w, h = len(rows[0]) * SCALE, len(rows) * SCALE
        ox, oy = cx + (cell_w - w) // 2, cy + (cell_h - h) // 2 - 6
        draw_sprite(d, ox, oy, rows, kind, palette, tint=(0xF4, 0xE4, 0xBF))
        draw_sprite(d, ox, oy + cell_h, rows, kind, palette, tint=(0xF2, 0xC6, 0x6D))
        d.text((cx + 6, cy + cell_h - 14), name, fill=(0x17, 0x2B, 0x3A) if kind != "glyph" else (255, 255, 255))
    image.save(out)
    print(f"{len(art)} desenhos OK -> {out}")


if __name__ == "__main__":
    main()
