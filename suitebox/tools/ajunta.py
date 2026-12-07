"""Posa a build/ajunt/ el codi, els recursos i els assets de Suitebox i Gramola.
Els originals manen: aquí només es copien i s'hi canvia el que xocaria en anar tots en una sola app."""
import os, re, shutil, subprocess, sys
from pathlib import Path
S = Path(__file__).resolve().parent.parent
P = S.parent
O = S / 'build/ajunt'
G = P / 'gramola-apk'

def canvia(f, a, b):
    t = f.read_text()
    assert a in t, f'{f.name}: no hi trobo {a!r}'
    f.write_text(t.replace(a, b))

def corre(cwd, *c): subprocess.run(c, cwd=cwd, check=True)

# cada projecte prepara els seus assets
if not os.environ.get('NET'): corre(G, sys.executable, '-I', 'personal.py')   # private builds only

shutil.rmtree(O, ignore_errors=True)
shutil.copytree(S / 'src', O / 'src'); shutil.copytree(S / 'res', O / 'res'); shutil.copytree(S / 'assets', O / 'assets')
for p, pkg in ((G, 'eu/ferach/gramola'),):
    shutil.copytree(p / 'src' / pkg, O / 'src' / pkg)

# assets: cada app a la seva carpeta (les lletres de la finestra ja són a l'arrel)
(O / 'assets/gramola').mkdir(); (O / 'assets/gramola/feeds.json').write_text('[]' if os.environ.get('NET') else (G / 'assets/feeds.json').read_text())
J = O / 'src/eu/ferach'
# tot va en una sola tasca: en saltar d'app no s'ha d'amagar res
for f in (J / 'gramola/Mac.java',):
    canvia(f, 'a.moveTaskToBack(true);        // si no, es veuria darrere la finestra nova', '')
    canvia(f, 'addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));\n        a.moveTaskToBack(true);', 'addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));\n        else a.moveTaskToBack(true);')
canvia(J / 'gramola/MainActivity.java', 'widthPixels - dp(40), -2);', 'widthPixels - dp(40), -2);\n        org.retrosuite.Dedins.dialog(d);')
for f in (J / 'gramola/MainActivity.java', J / 'gramola/PlayerService.java'):
    canvia(f, '    @Override public void onCreate' if f.name == 'PlayerService.java' else '    @Override protected void onCreate',
           '    @Override protected void attachBaseContext(android.content.Context c) { super.attachBaseContext(org.retrosuite.Lang.wrap(c)); }\n\n'
           + ('    @Override public void onCreate' if f.name == 'PlayerService.java' else '    @Override protected void onCreate'))
canvia(J / 'gramola/Store.java', 'open("feeds.json")', 'open("gramola/feeds.json")')
# recursos: els de la Gramola, sense les icones d'app ni res que es trepitgi
def recurs(f, nom=None):
    d = O / 'res' / f.parent.name / (nom or f.name)
    d.parent.mkdir(exist_ok=True)
    if d.exists(): assert d.read_bytes() == f.read_bytes(), f'recurs repetit i diferent: {d}'
    else: shutil.copy(f, d)
    return d
recurs(G / 'res/layout/quadrat.xml'); recurs(G / 'res/xml/quadrat.xml'); recurs(G / 'res/drawable-nodpi/quadrat.png')
for f in G.glob('res/values*/gramola_text.xml'): recurs(f)
g = recurs(G / 'res/values/styles.xml', 'gramola.xml')
canvia(g, 'name="Finestra"', 'name="TemaGramola"')
canvia(g, '</style>', '  <item name="android:windowOptOutEdgeToEdgeEnforcement">true</item>\n  </style>')   # no dibuixa sota les barres
