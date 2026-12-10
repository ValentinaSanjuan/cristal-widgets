import os, glob
ROOT = "/home/claude/CristalWidgets/app/src/main"
RES = f"{ROOT}/res"
FAMILIES = [
    ("inter", "Moderna", "Como iOS"),
    ("system", "Sistema", "La de tu teléfono"),
    ("dmsans", "Suave", "Limpia y amable"),
    ("poppins", "Redonda", "Geométrica y redonda"),
    ("montserrat", "Geométrica", "Ancha y moderna"),
    ("tektur", "Tecno", "Cuadrada y retro-futurista"),
    ("pixel", "Píxel", "Videojuego retro"),
    ("arcade", "Arcade", "Pixeles en mayúsculas"),
    ("jura", "Futuro", "Cuadrada y ligera"),
    ("shoulders", "Industrial", "Condensada y cuadrada"),
    ("terminal", "Terminal", "Monoespaciada cuadrada"),
    ("wide", "Ancha", "Display extendida"),
    ("deco", "Art déco", "Retro años 20"),
    ("serif", "Elegante", "Serif contemporánea"),
    ("crimson", "Clásica", "Serif de libro"),
    ("bitter", "Editorial", "Serif robusta"),
    ("anton", "Impacto", "Alta y condensada"),
    ("archivo", "Bloque", "Muy gruesa"),
    ("mono", "Máquina", "Monoespaciada"),
    ("comic", "Divertida", "Informal"),
]
SYSTEM = {100: "sans-serif-thin", 300: "sans-serif-light", 400: "sans-serif", 500: "sans-serif-medium", 900: "sans-serif-black"}

faces = {}
for f in sorted(glob.glob(f"{RES}/font/*")):
    name = os.path.basename(f).rsplit(".", 1)[0]
    fam, w = name.rsplit("_", 1)
    faces.setdefault(fam, []).append(int(w))
faces["system"] = sorted(SYSTEM)

def clock_layout(fam, w):
    font = SYSTEM[w] if fam == "system" else f"@font/{fam}_{w}"
    date_font = "sans-serif-medium" if fam == "system" else "@font/inter_600"
    def tc(id_, size, fontf, extra=""):
        return f'''    <TextClock
        android:id="@+id/{id_}"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:fontFamily="{fontf}"
        android:includeFontPadding="false"
        android:maxLines="1"
        android:shadowColor="#26000000"
        android:shadowDy="1"
        android:shadowRadius="3"
        android:textColor="#FFFFFFFF"
        android:textSize="{size}sp"{extra} />
'''
    date_extra = '\n        android:format12Hour="EEEE, d MMMM"\n        android:format24Hour="EEEE, d MMMM"\n        android:visibility="gone"'
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por tools/gen.py -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/clock_box"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:gravity="center"
    android:orientation="vertical"
    android:paddingLeft="18dp"
    android:paddingRight="18dp">

{tc("clock_date_top", 15, date_font, date_extra)}
{tc("clock_time", 56, font, chr(10) + '        android:format12Hour="h:mm"' + chr(10) + '        android:format24Hour="HH:mm"')}
{tc("clock_date_bottom", 15, date_font, date_extra)}
</LinearLayout>
'''

entries = []
for fam, label, desc in FAMILIES:
    for w in faces[fam]:
        lay = f"rv_clock_{fam}_{w}"
        open(f"{RES}/layout/{lay}.xml", "w").write(clock_layout(fam, w))
        res = "0" if fam == "system" else f"R.font.{fam}_{w}"
        sysname = f'"{SYSTEM[w]}"' if fam == "system" else "null"
        entries.append((fam, label, desc, w, res, sysname, lay))

kt = ['// Generado por tools/gen.py: no editar a mano.', 'package com.cristal.widgets.data', '', 'import com.cristal.widgets.R', '',
      'internal val GENERATED_FAMILIES: List<FontFamilyDef> = listOf(']
for fam, label, desc in FAMILIES:
    kt.append(f'    FontFamilyDef(')
    kt.append(f'        id = "{fam}", name = "{label}", description = "{desc}",')
    kt.append(f'        faces = listOf(')
    for e in entries:
        if e[0] == fam:
            kt.append(f'            FontFace("{fam}", {e[3]}, {e[4]}, {e[5]}, R.layout.{e[6]}),')
    kt.append('        ),')
    kt.append('    ),')
kt.append(')')
os.makedirs(f"{ROOT}/java/com/cristal/widgets/data", exist_ok=True)
open(f"{ROOT}/java/com/cristal/widgets/data/FontCatalogGenerated.kt", "w").write("\n".join(kt) + "\n")

# ---------- Reloj analógico: esfera vacía (tamaño de referencia) y manecillas ----------
def vec(body):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="200dp"
    android:height="200dp"
    android:viewportWidth="200"
    android:viewportHeight="200">
{body}
</vector>
'''
def rrect(cx, top, bottom, w):
    r = w / 2
    l, rgt = cx - r, cx + r
    return (f"M{l},{top + r} A{r},{r} 0 0 1 {rgt},{top + r} L{rgt},{bottom - r} "
            f"A{r},{r} 0 0 1 {l},{bottom - r} Z")
def circle(cx, cy, r):
    return f"M{cx - r},{cy} A{r},{r} 0 1 1 {cx + r},{cy} A{r},{r} 0 1 1 {cx - r},{cy} Z"
def path(d, color):
    return f'    <path android:fillColor="{color}" android:pathData="{d}" />'

D = f"{RES}/drawable"
open(f"{D}/dial_empty.xml", "w").write(vec(path("M0,0h200v200h-200z", "#00000000")))
for name, color in [("white", "#FFFFFFFF"), ("black", "#FF1C1C1E")]:
    open(f"{D}/hand_hour_{name}.xml", "w").write(vec(path(rrect(100, 50, 112, 7), color)))
    open(f"{D}/hand_minute_{name}.xml", "w").write(vec(
        path(rrect(100, 22, 112, 5), color) + "\n" + path(circle(100, 100, 6), color)))
orange = "#FFFF9F0A"
open(f"{D}/hand_second.xml", "w").write(vec(
    path(rrect(100, 14, 122, 2), orange) + "\n" + path(circle(100, 100, 3.5), orange)
    + "\n" + path(circle(100, 100, 1.4), "#FF1C1C1E")))

for name, color in [("light", "black"), ("dark", "white")]:
    open(f"{RES}/layout/rv_analog_{name}.xml", "w").write(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por tools/gen.py. La esfera se dibuja en la imagen de fondo; aquí sólo van las manecillas. -->
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:padding="12dp">

    <AnalogClock
        android:id="@+id/analog"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:dial="@drawable/dial_empty"
        android:hand_hour="@drawable/hand_hour_{color}"
        android:hand_minute="@drawable/hand_minute_{color}"
        android:hand_second="@drawable/hand_second" />
</FrameLayout>
''')
print(len(entries), "faces")
