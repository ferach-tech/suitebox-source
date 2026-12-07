"""Genera res/values*/fons.xml."""
from pathlib import Path

T = """en|Wallpapers|Set as wallpaper|Wallpaper set|Could not set the wallpaper
ca|Fons de pantalla|Posa com a fons|Fons posat|No s’ha pogut posar el fons
es|Fondos de pantalla|Poner como fondo|Fondo puesto|No se ha podido poner el fondo
de|Hintergrundbilder|Als Hintergrund setzen|Hintergrund gesetzt|Hintergrund konnte nicht gesetzt werden
fr|Fonds d’écran|Définir comme fond|Fond d’écran défini|Impossible de définir le fond d’écran
it|Sfondi|Imposta come sfondo|Sfondo impostato|Impossibile impostare lo sfondo
nl|Achtergronden|Als achtergrond instellen|Achtergrond ingesteld|Achtergrond kon niet worden ingesteld
pt|Fundos de ecrã|Definir como fundo|Fundo definido|Não foi possível definir o fundo"""

# el títol de l'apartat de colors
COLORS = {"en": "Colours", "ca": "Colors", "es": "Colores", "de": "Farben", "fr": "Couleurs", "it": "Colori", "nl": "Kleuren", "pt": "Cores", }

res = Path(__file__).resolve().parent.parent / "res"
for line in T.splitlines():
    code, *v = line.split("|")
    v.append(COLORS[code])
    body = "".join(f'  <string name="{k}">{x}</string>\n' for k, x in zip(("wp_title", "wp_set", "wp_done", "wp_fail", "wp_colors"), v))
    for folder in [f"values-{code}"] + (["values"] if code == "en" else []):
        (res / folder).mkdir(parents=True, exist_ok=True)
        (res / folder / "fons.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "</resources>\n")
