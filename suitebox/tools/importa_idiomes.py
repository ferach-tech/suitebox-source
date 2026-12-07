"""Genera res/values*/importa.xml: els textos d'importar feeds."""
from pathlib import Path

T = """en|Import from a text file|Feeds added: %d
ca|Importa d’un fitxer de text|Feeds afegits: %d
es|Importar de un archivo de texto|Feeds añadidos: %d
de|Aus Textdatei importieren|Hinzugefügte Feeds: %d
fr|Importer depuis un fichier texte|Flux ajoutés : %d
it|Importa da un file di testo|Feed aggiunti: %d
nl|Importeren uit een tekstbestand|Toegevoegde feeds: %d
pt|Importar de um ficheiro de texto|Feeds adicionados: %d"""

res = Path(__file__).resolve().parent.parent / "res"
for line in T.splitlines():
    code, button, done = line.split("|")
    body = f'  <string name="import_file">{button}</string>\n  <string name="imported">{done}</string>\n'
    for folder in [f"values-{code}"] + (["values"] if code == "en" else []):
        (res / folder).mkdir(parents=True, exist_ok=True)
        (res / folder / "importa.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "</resources>\n")
