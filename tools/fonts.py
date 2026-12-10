import os, sys
from fontTools.ttLib import TTFont
from fontTools import subset
from fontTools.varLib import instancer

G = "/usr/share/fonts/truetype/google-fonts/ofl"
I = "/usr/share/fonts/opentype/inter"
P = "/usr/share/fonts/truetype/google-fonts"
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)

# (family_id, weight, source, variable axes or None)
FACES = [
    ("inter", 100, f"{I}/InterDisplay-Thin.otf", None),
    ("inter", 300, f"{I}/InterDisplay-Light.otf", None),
    ("inter", 400, f"{I}/InterDisplay-Regular.otf", None),
    ("inter", 500, f"{I}/InterDisplay-Medium.otf", None),
    ("inter", 600, f"{I}/InterDisplay-SemiBold.otf", None),
    ("inter", 700, f"{I}/InterDisplay-Bold.otf", None),
    ("inter", 900, f"{I}/InterDisplay-Black.otf", None),
    ("poppins", 300, f"{P}/Poppins-Light.ttf", None),
    ("poppins", 400, f"{P}/Poppins-Regular.ttf", None),
    ("poppins", 500, f"{P}/Poppins-Medium.ttf", None),
    ("poppins", 700, f"{P}/Poppins-Bold.ttf", None),
    ("montserrat", 200, f"{G}/montserrat/Montserrat[wght].ttf", {"wght": 200}),
    ("montserrat", 400, f"{G}/montserrat/Montserrat[wght].ttf", {"wght": 400}),
    ("montserrat", 600, f"{G}/montserrat/Montserrat[wght].ttf", {"wght": 600}),
    ("montserrat", 800, f"{G}/montserrat/Montserrat[wght].ttf", {"wght": 800}),
    ("dmsans", 300, f"{G}/dmsans/DMSans[opsz,wght].ttf", {"wght": 300, "opsz": 32}),
    ("dmsans", 400, f"{G}/dmsans/DMSans[opsz,wght].ttf", {"wght": 400, "opsz": 32}),
    ("dmsans", 500, f"{G}/dmsans/DMSans[opsz,wght].ttf", {"wght": 500, "opsz": 32}),
    ("dmsans", 700, f"{G}/dmsans/DMSans[opsz,wght].ttf", {"wght": 700, "opsz": 32}),
    ("lora", 400, f"{P}/Lora-Variable.ttf", {"wght": 400}),
    ("lora", 500, f"{P}/Lora-Variable.ttf", {"wght": 500}),
    ("lora", 700, f"{P}/Lora-Variable.ttf", {"wght": 700}),
    ("crimson", 400, f"{G}/crimsontext/CrimsonText-Regular.ttf", None),
    ("crimson", 600, f"{G}/crimsontext/CrimsonText-SemiBold.ttf", None),
    ("crimson", 700, f"{G}/crimsontext/CrimsonText-Bold.ttf", None),
    ("bitter", 300, f"{G}/bitter/Bitter[wght].ttf", {"wght": 300}),
    ("bitter", 500, f"{G}/bitter/Bitter[wght].ttf", {"wght": 500}),
    ("bitter", 800, f"{G}/bitter/Bitter[wght].ttf", {"wght": 800}),
    ("anton", 400, f"{G}/anton/Anton-Regular.ttf", None),
    ("archivo", 900, f"{G}/archivoblack/ArchivoBlack-Regular.ttf", None),
    ("mono", 400, f"{G}/anonymouspro/AnonymousPro-Regular.ttf", None),
    ("mono", 700, f"{G}/anonymouspro/AnonymousPro-Bold.ttf", None),
    ("comic", 400, f"{G}/comicrelief/ComicRelief-Regular.ttf", None),
    ("comic", 700, f"{G}/comicrelief/ComicRelief-Bold.ttf", None),
]

UNICODES = (
    list(range(0x20, 0x7F)) + list(range(0xA0, 0x180)) + list(range(0x2010, 0x2028))
    + list(range(0x2030, 0x203B)) + [0x20AC, 0x2191, 0x2193, 0x2212, 0x2022, 0x2026]
)

for fam, w, src, axes in FACES:
    f = TTFont(src)
    if axes:
        f = instancer.instantiateVariableFont(f, axes)
    opts = subset.Options()
    opts.layout_features = ["kern", "liga", "tnum", "lnum", "case", "calt", "ccmp", "locl", "mark", "mkmk"]
    opts.name_IDs = ["*"]
    opts.notdef_outline = True
    opts.hinting = False
    s = subset.Subsetter(opts)
    s.populate(unicodes=UNICODES)
    s.subset(f)
    ext = "otf" if "CFF " in f else "ttf"
    out = f"{OUT}/{fam}_{w}.{ext}"
    f.save(out)
    print(out, os.path.getsize(out))
