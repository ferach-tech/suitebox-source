"""Genera res/values*/vista.xml: l'opció de veure la llista com a llista o com a icones."""
from pathlib import Path

T = """en|View|List|Icons
ca|Format|Llista|Icones
es|Formato|Lista|Iconos
de|Ansicht|Liste|Symbole
fr|Affichage|Liste|Icônes
it|Vista|Elenco|Icone
nl|Weergave|Lijst|Pictogrammen
pt|Formato|Lista|Ícones"""

res = Path(__file__).resolve().parent.parent / "res"
for row in T.splitlines():
    code, view, as_list, icons = row.split("|")
    body = f'  <string name="vw_view">{view}</string>\n  <string name="vw_list">{as_list}</string>\n  <string name="vw_icons">{icons}</string>\n'
    for folder in [f"values-{code}"] + (["values"] if code == "en" else []):
        (res / folder).mkdir(parents=True, exist_ok=True)
        (res / folder / "vista.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "</resources>\n")
