"""Builds app/src/main/res/font/google_sans_flex_*.ttf.

    pip install fonttools skia-pathops
    python docs/fonts/build_fonts.py "GoogleSansFlex[ROND,opsz,slnt,wdth,wght].ttf"

The source is https://github.com/google/fonts/tree/main/ofl/googlesansflex. minSdk 24 cannot read
variable fonts, so each weight is a static file cut down to the characters the app shows. The font
has no "π" or "∛"; both are added here to match its rounded strokes.
"""
import sys
from pathlib import Path

import pathops
from fontTools import subset
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.cu2quPen import Cu2QuPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

OUT = Path(__file__).parents[2] / "app/src/main/res/font"
WEIGHTS = {"regular": 400, "medium": 500, "bold": 700}
# Latin-1 and Latin Extended-A, plus typographic punctuation and the calculator's symbols
CHARACTERS = [*range(0x20, 0x180), *map(ord, "–—‘’“”…•€™−√⁻¹³")]


def subset_font(source):
    options = subset.Options()
    options.layout_features = ["ccmp", "kern", "liga", "locl", "mark", "mkmk", "tnum"]
    options.name_IDs = ["*"]  # keeps the copyright and license notices
    options.notdef_outline = True
    font = TTFont(source)
    subsetter = subset.Subsetter(options)
    subsetter.populate(unicodes=CHARACTERS)
    subsetter.subset(font)
    return font


def bounds(font, name):
    glyphs = font.getGlyphSet()
    pen = BoundsPen(glyphs)
    glyphs[name].draw(pen)
    return pen.bounds


def add_glyph(font, character, name, path, advance):
    path.simplify(clockwise=True)
    pen = TTGlyphPen(None)
    path.draw(Cu2QuPen(pen, max_err=0.5, all_quadratic=True))
    font.setGlyphOrder([*font.getGlyphOrder(), name])
    font["glyf"][name] = glyph = pen.glyph()
    glyph.recalcBounds(font["glyf"])
    font["hmtx"][name] = (round(advance), glyph.xMin)
    for table in font["cmap"].tables:
        if table.isUnicode():
            table.cmap[ord(character)] = name


def add_pi(font):
    cmap = font.getBestCmap()
    left, _, right, _ = bounds(font, cmap[ord("l")])
    stem = right - left
    x_height = bounds(font, cmap[ord("x")])[3]
    n_left, _, n_right, _ = bounds(font, cmap[ord("n")])
    width = (n_right - n_left) * 1.25
    bar = x_height - stem / 2
    x0 = n_left * 0.6 + stem / 2
    x1 = x0 + width - stem

    path = pathops.Path()
    for points in (
        [(x0, bar), (x1, bar)],
        [(x0 + width * 0.19, bar), (x0 + width * 0.19, stem / 2)],
        [(x1 - width * 0.19, bar), (x1 - width * 0.19, stem / 2)],
    ):
        stroke = pathops.Path()
        stroke.moveTo(*points[0])
        stroke.lineTo(*points[1])
        stroke.stroke(stem, pathops.LineCap.ROUND_CAP, pathops.LineJoin.ROUND_JOIN, 4)
        stroke.convertConicsToQuads()
        stroke.draw(path.getPen())
    add_glyph(font, "π", "pi", path, x1 + x0)


def add_cube_root(font):
    cmap, glyphs = font.getBestCmap(), font.getGlyphSet()
    root, three = cmap[ord("√")], cmap[ord("³")]
    root_left, root_bottom, root_right, root_top = bounds(font, root)
    three_left, three_bottom, three_right, _ = bounds(font, three)
    scale = 0.74
    # the index rests just above the short left stroke and stops short of the rising one
    index_right = root_left + (root_right - root_left) * 0.4
    index_bottom = root_bottom + (root_top - root_bottom) * 0.7
    shift = max(0, (three_right - three_left) * scale - (index_right - root_left))

    path = pathops.Path()
    glyphs[root].draw(TransformPen(path.getPen(glyphSet=glyphs), (1, 0, 0, 1, shift, 0)))
    glyphs[three].draw(TransformPen(path.getPen(glyphSet=glyphs), (
        scale, 0, 0, scale,
        index_right + shift - three_right * scale,
        index_bottom - three_bottom * scale,
    )))
    add_glyph(font, "∛", "cuberoot", path, font["hmtx"][root][0] + shift)


def main(source):
    OUT.mkdir(parents=True, exist_ok=True)
    variable = OUT / "variable.tmp"
    subset_font(source).save(variable)
    for name, weight in WEIGHTS.items():
        font = instantiateVariableFont(
            TTFont(variable), {"wght": weight, "ROND": 100, "opsz": 36, "wdth": 100, "slnt": 0}
        )
        add_pi(font)
        add_cube_root(font)
        font.save(OUT / f"google_sans_flex_{name}.ttf")
    variable.unlink()


if __name__ == "__main__":
    main(sys.argv[1])
