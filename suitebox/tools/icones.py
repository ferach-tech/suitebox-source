"""Genera les icones de les apps de Suitebox (res/drawable/ic_*.xml i res/mipmap-anydpi-v26/ic_*.xml): el mateix dibuix de línia que a la llista."""
from pathlib import Path

C = "M{a},{b} a{r},{r} 0 1,0 {d},0 a{r},{r} 0 1,0 -{d},0 Z"
def circle(x, y, r):
    return C.format(a=x - r, b=y, r=r, d=2 * r)

ICONES = {
    "editor": "M7,4 L19,4 L25,10 L25,28 L7,28 Z M19,4 L19,10 L25,10",
    "calendari": "M5,6 L27,6 L27,28 L5,28 Z M5,12 L27,12",
    "almanac": circle(16, 16, 12) + " M16,9 L16,16 L21,16",
    "gramola": circle(16, 16, 12) + " " + circle(16, 16, 3),
    "teletip": "M4,7 L28,7 L28,25 L4,25 Z M9,13 L23,13 M9,19 L18,19",
    "jocs": "M16,13 L16,26 M7,26 L25,26 " + circle(16, 9, 4),
    "documents": "M17,4 L28,4 L28,8 L17,8 Z M4,8 L28,8 L28,29 L4,29 Z",
    "galeria": "M4,6 L28,6 L28,26 L4,26 Z M4,22 L12,14 L18,20 L22,16 L28,22 " + circle(21, 11, 2.2),
    "faq": circle(16, 16, 12) + " M12,12.5 A4,4 0 1,1 16,16.5 M16,16.5 L16,19 M15.4,22 L16.6,22 L16.6,23.2 L15.4,23.2 Z",
}

res = Path(__file__).resolve().parent.parent / "res"
(res / "drawable").mkdir(exist_ok=True)
(res / "mipmap-anydpi-v26").mkdir(exist_ok=True)
TEMES = {"fosc": ("@color/fons", "#fff4e2"), "clar": ("@color/blanc", "#000000")}   # fons i traç de cada tema
for nom, path in ICONES.items():
    for tema, (fons, traç) in TEMES.items():
        (res / "drawable" / f"ic_{nom}_{tema}.xml").write_text(
            '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" '
            'android:viewportWidth="108" android:viewportHeight="108">\n'
            '  <group android:translateX="30" android:translateY="30" android:scaleX="1.5" android:scaleY="1.5">\n'
            f'    <path android:strokeColor="{traç}" android:strokeWidth="1.8" android:strokeLineCap="square" android:strokeLineJoin="miter" android:pathData="{path}"/>\n'
            '  </group>\n</vector>\n')
        (res / "mipmap-anydpi-v26" / f"ic_{nom}_{tema}.xml").write_text(
            f'<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="{fons}"/>'
            f'<foreground android:drawable="@drawable/ic_{nom}_{tema}"/><monochrome android:drawable="@drawable/ic_{nom}_{tema}"/></adaptive-icon>')
