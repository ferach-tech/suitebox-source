"""Genera res/values*/cerca.xml: el cercador d'apps i l'opció de mostrar o no el text sota les icones."""
from pathlib import Path

T = """en|Search|Text on icons|Yes|No
ca|Cerca|Text a les icones|Sí|No
es|Buscar|Texto en los iconos|Sí|No
de|Suchen|Text unter Symbolen|Ja|Nein
fr|Rechercher|Texte sous les icônes|Oui|Non
it|Cerca|Testo sulle icone|Sì|No
nl|Zoeken|Tekst bij pictogrammen|Ja|Nee
pt|Pesquisar|Texto nos ícones|Sim|Não"""

TEMA = """en|Icon theme|Light|Dark
ca|Tema de les icones|Clar|Fosc
es|Tema de los iconos|Claro|Oscuro
de|Symboldesign|Hell|Dunkel
fr|Thème des icônes|Clair|Sombre
it|Tema delle icone|Chiaro|Scuro
nl|Pictogramthema|Licht|Donker
pt|Tema dos ícones|Claro|Escuro"""
TEMES = {r.split("|")[0]: r.split("|")[1:] for r in TEMA.splitlines()}


AFEGIR = {"en":"Add to desktop","ca":"Afegir a escriptori","es":"Añadir al escritorio","de":"Zum Desktop hinzufügen","fr":"Ajouter au bureau","it":"Aggiungi al desktop","nl":"Toevoegen aan bureaublad","pt":"Adicionar ao ambiente de trabalho",}

PLE = {"en":"This space is full","ca":"Aquest espai és ple","es":"Este espacio está lleno","de":"Dieser Bereich ist voll","fr":"Cet espace est plein","it":"Questo spazio è pieno","nl":"Deze ruimte is vol","pt":"Este espaço está cheio",}

res = Path(__file__).resolve().parent.parent / "res"
for row in T.splitlines():
    code, search, labels, yes, no = row.split("|")
    body = (f'  <string name="sr_search">{search}</string>\n  <string name="sr_labels">{labels}</string>\n'
            f'  <string name="sr_yes">{yes}</string>\n  <string name="sr_no">{no}</string>\n'
            f'  <string name="sr_theme">{TEMES[code][0]}</string>\n  <string name="sr_light">{TEMES[code][1]}</string>\n  <string name="sr_dark">{TEMES[code][2]}</string>\n'
            f'  <string name="sr_add">{AFEGIR[code]}</string>\n'
            f'  <string name="sr_full">{PLE[code]}</string>\n')
    for folder in [f"values-{code}"] + (["values"] if code == "en" else []):
        (res / folder).mkdir(parents=True, exist_ok=True)
        (res / folder / "cerca.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "</resources>\n")
