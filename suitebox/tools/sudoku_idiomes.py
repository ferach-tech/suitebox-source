"""Genera res/values*/sudoku.xml."""
from pathlib import Path

T = """en|Sudoku|To fill: %d|Tap a cell, then a number.
ca|Sudoku|Per omplir: %d|Toca casella i número. Repetir-lo l’esborra.
es|Sudoku|Por rellenar: %d|Toca casilla y número. Repetirlo lo borra.
de|Sudoku|Noch offen: %d|Tippe auf ein Feld, dann auf eine Zahl.
fr|Sudoku|À remplir : %d|Touchez une case puis un chiffre.
it|Sudoku|Da riempire: %d|Tocca una casella e poi un numero.
nl|Sudoku|Nog in te vullen: %d|Tik op een vakje en dan op een cijfer.
pt|Sudoku|Por preencher: %d|Toque numa casa e depois num número."""

res = Path(__file__).resolve().parent.parent / "res"
for line in T.splitlines():
    code, name, left, help_ = line.split("|")
    body = f'  <string name="sudoku">{name}</string>\n  <string name="su_left">{left}</string>\n  <string name="help_sudoku">{help_}</string>\n'
    for folder in [f"values-{code}"] + (["values"] if code == "en" else []):
        (res / folder).mkdir(parents=True, exist_ok=True)
        (res / folder / "sudoku.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "</resources>\n")
