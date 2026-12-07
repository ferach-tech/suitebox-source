"""Genera res/values*/editor.xml: els textos de l'Editor."""
from pathlib import Path

KEYS = "new open save untitled unsaved discard saved cannot_open cannot_save send pin draw camera calc trash max select rename keep norename title access".split()
TITLES = dict(x.split(":") for x in "en:Notes ca:Notes es:Notas de:Notizen fr:Notes it:Note nl:Notities pt:Notas".split())
T = """en|New|Open|Save|Untitled|There are unsaved changes.|Discard changes|Saved|Cannot open: it is not text or it is too big.|Could not save|Send|Pin|Drawing|Camera|Calculator|Trash|Maximum 4 apps
ca|Nou|Obre|Desa|Sense nom|Hi ha canvis sense desar.|Descarta els canvis|Desat|No es pot obrir: no és text o és massa gran.|No s’ha pogut desar|Envia|Fixa|Dibuix|Càmera|Calculadora|Paperera|Màxim 4 apps
es|Nuevo|Abrir|Guardar|Sin nombre|Hay cambios sin guardar.|Descartar cambios|Guardado|No se puede abrir: no es texto o es demasiado grande.|No se ha podido guardar|Enviar|Fijar|Dibujo|Cámara|Calculadora|Papelera|Máximo 4 apps
de|Neu|Öffnen|Speichern|Ohne Namen|Es gibt ungespeicherte Änderungen.|Änderungen verwerfen|Gespeichert|Kann nicht geöffnet werden: kein Text oder zu groß.|Speichern fehlgeschlagen|Senden|Anheften|Zeichnen|Kamera|Rechner|Papierkorb|Maximal 4 Apps
fr|Nouveau|Ouvrir|Enregistrer|Sans titre|Des changements ne sont pas enregistrés.|Abandonner les changements|Enregistré|Impossible d’ouvrir : pas du texte ou trop grand.|Échec de l’enregistrement|Envoyer|Épingler|Dessin|Appareil photo|Calculatrice|Corbeille|4 applis maximum
it|Nuovo|Apri|Salva|Senza nome|Ci sono modifiche non salvate.|Annulla le modifiche|Salvato|Impossibile aprire: non è testo o è troppo grande.|Salvataggio non riuscito|Invia|Fissa|Disegno|Fotocamera|Calcolatrice|Cestino|Massimo 4 app
nl|Nieuw|Openen|Opslaan|Naamloos|Er zijn niet-opgeslagen wijzigingen.|Wijzigingen verwerpen|Opgeslagen|Kan niet openen: geen tekst of te groot.|Opslaan mislukt|Verzenden|Vastzetten|Tekening|Camera|Rekenmachine|Prullenbak|Maximaal 4 apps
pt|Novo|Abrir|Guardar|Sem nome|Há alterações por guardar.|Descartar alterações|Guardado|Não é possível abrir: não é texto ou é demasiado grande.|Não foi possível guardar|Enviar|Afixar|Desenho|Câmara|Calculadora|Lixo|Máximo 4 apps"""

ACCESS = dict(x.split(":", 1) for x in """en:To see the phone folders, Suitebox needs access to all files.
ca:Per veure les carpetes del telèfon, Suitebox necessita accés a tots els fitxers.
es:Para ver las carpetas del teléfono, Suitebox necesita acceso a todos los archivos.
de:Um die Ordner des Telefons zu sehen, braucht Suitebox Zugriff auf alle Dateien.
fr:Pour voir les dossiers du téléphone, Suitebox doit accéder à tous les fichiers.
it:Per vedere le cartelle del telefono, Suitebox ha bisogno dell’accesso a tutti i file.
nl:Om de mappen van de telefoon te zien, heeft Suitebox toegang tot alle bestanden nodig.
pt:Para ver as pastas do telefone, o Suitebox precisa de acesso a todos os ficheiros.""".splitlines())

SELECT = {c: v.replace("_", " ") for c, v in (x.split(":") for x in "en:Select|Rename ca:Selecciona|Canvia_el_nom es:Seleccionar|Cambiar_nombre de:Auswählen|Umbenennen fr:Sélectionner|Renommer it:Seleziona|Rinomina nl:Selecteren|Hernoemen pt:Selecionar|Mudar_o_nome".split())}

KEEP = dict(x.split(":", 1) for x in """en:This folder cannot be deleted.
ca:Aquesta carpeta no es pot esborrar.
es:Esta carpeta no se puede borrar.
de:Dieser Ordner kann nicht gelöscht werden.
fr:Ce dossier ne peut pas être supprimé.
it:Questa cartella non si può eliminare.
nl:Deze map kan niet worden verwijderd.
pt:Esta pasta não pode ser apagada.""".splitlines())

NORENAME = dict(x.split(":", 1) for x in """en:This folder cannot be renamed.
ca:No es pot canviar el nom d’aquesta carpeta.
es:Esta carpeta no se puede renombrar.
de:Dieser Ordner kann nicht umbenannt werden.
fr:Ce dossier ne peut pas être renommé.
it:Questa cartella non si può rinominare.
nl:Deze map kan niet worden hernoemd.
pt:Não é possível mudar o nome desta pasta.""".splitlines())

res = Path(__file__).resolve().parent.parent / "res"
for line in T.splitlines():
    code, *values = line.split("|")
    values += SELECT[code].split("|") + [KEEP[code], NORENAME[code], TITLES[code], ACCESS[code]]
    assert len(values) == len(KEYS), code
    body = "".join(f'  <string name="ed_{k}">{v}</string>\n' for k, v in zip(KEYS, values))
    for folder in [f"values-{code}"] + (["values"] if code == "en" else []):
        (res / folder).mkdir(parents=True, exist_ok=True)
        (res / folder / "editor.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "</resources>\n")
