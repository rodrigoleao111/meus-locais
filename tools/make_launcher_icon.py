#!/usr/bin/env python3
"""Gera o ícone do app (vetores adaptativos) a partir do sprite LOGO de SpriteArt.kt.

Uso:  python tools/make_launcher_icon.py

Escreve em app/src/main/res:
  drawable/ic_launcher_foreground.xml   o logo, pixel a pixel, centrado na zona segura (60 dp de 108 dp)
  drawable/ic_launcher_monochrome.xml   silhueta do logo para o ícone temático do Android 13+
  values/ic_launcher_background.xml     cor de fundo (azul-noite da paleta)
  mipmap-anydpi-v26/ic_launcher.xml e ic_launcher_round.xml

O app tem minSdk 26, então todo aparelho suporta ícone adaptativo e não são necessários PNGs.
Os pixels são agrupados em faixas horizontais por cor, para o XML ficar pequeno.
"""
import re
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SPRITES = ROOT / "app/src/main/kotlin/com/rodrigoleao/meuslocais/core/designsystem/sprites"
RES = ROOT / "app/src/main/res"
VIEWPORT = 108
LOGO_SIZE = 60  # dp; a zona segura do ícone adaptativo tem 66 dp
BACKGROUND = "#172B3A"


def load_palette():
    text = (SPRITES / "Sprite.kt").read_text(encoding="utf-8")
    palette = {}
    for m in re.finditer(r"'(.)' to 0x([0-9A-Fa-f]{8})", text):
        argb = m.group(2)
        palette[m.group(1)] = "#" + argb[2:].upper()  # descarta o canal alfa (sempre FF)
    return palette


def load_logo():
    text = (SPRITES / "SpriteArt.kt").read_text(encoding="utf-8")
    m = re.search(r'val LOGO = sprite\(\s*"""(.*?)"""', text, re.S)
    rows = [r.strip() for r in m.group(1).splitlines() if r.strip()]
    if len({len(r) for r in rows}) != 1:
        raise SystemExit("LOGO com linhas de larguras diferentes")
    return rows


def runs(rows):
    """Faixas horizontais contíguas por caractere: (char, x, y, largura)."""
    found = []
    for y, row in enumerate(rows):
        x = 0
        while x < len(row):
            ch = row[x]
            start = x
            while x < len(row) and row[x] == ch:
                x += 1
            if ch != ".":
                found.append((ch, start, y, x - start))
    return found


def fmt(value):
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    return text or "0"


def vector(rows, color_of):
    cols, count = len(rows[0]), len(rows)
    scale = LOGO_SIZE / max(cols, count)
    offset_x = (VIEWPORT - cols * scale) / 2
    offset_y = (VIEWPORT - count * scale) / 2
    by_color = defaultdict(list)
    for ch, x, y, w in runs(rows):
        by_color[color_of(ch)].append((x, y, w))
    paths = []
    for color, items in by_color.items():
        data = "".join(
            f"M{fmt(offset_x + x * scale)},{fmt(offset_y + y * scale)}h{fmt(w * scale)}v{fmt(scale)}h-{fmt(w * scale)}z"
            for x, y, w in items
        )
        paths.append(f'    <path android:fillColor="{color}" android:pathData="{data}" />')
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{VIEWPORT}dp"\n    android:height="{VIEWPORT}dp"\n'
        f'    android:viewportWidth="{VIEWPORT}"\n    android:viewportHeight="{VIEWPORT}">\n'
        + "\n".join(paths)
        + "\n</vector>\n"
    )


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")
    print("escrito", path.relative_to(ROOT))


def main():
    palette = load_palette()
    rows = load_logo()
    write(RES / "drawable/ic_launcher_foreground.xml", vector(rows, lambda ch: palette[ch]))
    write(RES / "drawable/ic_launcher_monochrome.xml", vector(rows, lambda ch: "#FFFFFF"))
    write(
        RES / "values/ic_launcher_background.xml",
        '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'
        f'    <color name="ic_launcher_background">{BACKGROUND}</color>\n</resources>\n',
    )
    adaptive = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@color/ic_launcher_background" />\n'
        '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
        '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
        '</adaptive-icon>\n'
    )
    write(RES / "mipmap-anydpi-v26/ic_launcher.xml", adaptive)
    write(RES / "mipmap-anydpi-v26/ic_launcher_round.xml", adaptive)


if __name__ == "__main__":
    main()
