"""Generate the original synthetic font fixtures with fontTools (development-only)."""
from pathlib import Path
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

DEST = Path(__file__).parent / "assets" / "symbol-fonts"

def rectangle(x0, y0, x1, y1):
    pen = TTGlyphPen(None)
    pen.moveTo((x0, y0))
    pen.lineTo((x1, y0))
    pen.lineTo((x1, y1))
    pen.lineTo((x0, y1))
    pen.closePath()
    return pen.glyph()

def make_font(filename, private_use):
    font = FontBuilder(1000, isTTF=True)
    names = [".notdef", "A", "symbol"]
    font.setupGlyphOrder(names)
    cmap = {0x41: "A"}
    if private_use:
        cmap.update({p: "symbol" for p in (0xF013, 0xE0B8, 0xF0001, 0x100001)})
        cmap.update({p: "symbol" for p in range(0xE200, 0xE600)})
    font.setupCharacterMap(cmap)
    font.setupGlyf({name: rectangle(100, 100, 500 if name == "A" else 900, 600) for name in names})
    font.setupHorizontalMetrics({".notdef": (600, 100), "A": (600, 100), "symbol": (1000, 100)})
    font.setupHorizontalHeader(ascent=800, descent=-200)
    font.setupNameTable({"familyName": filename, "styleName": "Regular", "uniqueFontIdentifier": filename,
                         "fullName": filename, "psName": filename})
    font.setupOS2(sTypoAscender=800, sTypoDescender=-200, usWinAscent=800, usWinDescent=200)
    font.setupPost()
    font.setupMaxp()
    # Deterministic generated test-only outline and metadata.
    font.font.recalcTimestamp = False
    font.font["head"].created = font.font["head"].modified = 2082844800
    font.save(DEST / (filename + ".ttf"))

DEST.mkdir(parents=True, exist_ok=True)
make_font("SymbolFixture", True)
make_font("LatinFixture", False)
