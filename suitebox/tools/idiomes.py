"""Genera res/values*/strings.xml. L'anglès és el de per defecte. Ús: python3 tools/idiomes.py"""
from pathlib import Path

KEYS = """options back language phone_language feeds all loading no_response failed no_articles no_app no_text
add_feed add https_only already testing cannot_read remove_feed remove load_error save_error snake mines robots wood best score
game_over mines_left won level pieces all_fit help_snake help_mines help_robots help_wood jump turn flip""".split()

T = {}
def lang(code, name, text): T[code] = (name, [l.strip() for l in text.strip().splitlines()])

lang("en", "English", """
Options
Back
Language
Phone language
Feeds
All
Loading… %d
no response
Feeds not responding: %d
No articles.
No app can open this
No text: open it on the web.
Add a feed
Add
The address must start with https://
Already added
Testing the feed…
Could not read: %s
Remove feed
Remove
Could not read the feeds
Could not save
Snake
Mines
Robots
Wood
best %d
Score %d
Game over.
Mines: %d
You won!
Level %d
Pieces: %1$d / %2$d
All 12 pieces fit!
Swipe to turn.
Tap to open; press and hold to flag.
Tap where you want to go, or on yourself to wait. Make the robots crash.
Drag onto the board.
Random jump
Rotate
Flip
""")
lang("ca", "Català", """
Opcions
Enrere
Idioma
Idioma del telèfon
Feeds
Tot
Carregant… %d
no respon
Feeds que no responen: %d
Cap article.
Cap app pot obrir-ho
Sense text: obre'l al web.
Afegeix un feed
Afegeix
L'adreça ha de començar per https://
Ja hi és
Provant el feed…
No s'ha pogut llegir: %s
Treu el feed
Treu
No s'han pogut llegir els feeds
No s'ha pogut desar
Serp
Mines
Robots
Fusta
rècord %d
Punts %d
S'ha acabat.
Mines: %d
Has guanyat!
Nivell %d
Peces: %1$d / %2$d
Has encaixat les 12!
Llisca el dit per girar.
Toca per obrir; mantén premut per marcar.
Toca cap on vols anar, o a sobre teu per esperar. Fes xocar els robots.
Arrossega al tauler.
Salta a l'atzar
Gira
Volteja
""")
lang("es", "Español", """
Opciones
Atrás
Idioma
Idioma del teléfono
Feeds
Todo
Cargando… %d
no responde
Feeds que no responden: %d
Ningún artículo.
Ninguna app puede abrirlo
Sin texto: ábrelo en la web.
Añadir un feed
Añadir
La dirección debe empezar por https://
Ya está añadido
Probando el feed…
No se ha podido leer: %s
Quitar el feed
Quitar
No se han podido leer los feeds
No se ha podido guardar
Serpiente
Minas
Robots
Madera
récord %d
Puntos %d
Fin de la partida.
Minas: %d
¡Has ganado!
Nivel %d
Piezas: %1$d / %2$d
¡Has encajado las 12!
Desliza el dedo para girar.
Toca para abrir; mantén pulsado para marcar.
Toca hacia donde quieras ir, o sobre ti para esperar. Haz chocar los robots.
Arrastra al tablero.
Salto al azar
Girar
Voltear
""")
lang("fr", "Français", """
Options
Retour
Langue
Langue du téléphone
Flux
Tout
Chargement… %d
pas de réponse
Flux sans réponse : %d
Aucun article.
Aucune appli ne peut l'ouvrir
Pas de texte : ouvrez-le sur le web.
Ajouter un flux
Ajouter
L'adresse doit commencer par https://
Déjà ajouté
Test du flux…
Lecture impossible : %s
Retirer le flux
Retirer
Impossible de lire les flux
Impossible d'enregistrer
Serpent
Mines
Robots
Bois
record %d
Score %d
Partie terminée.
Mines : %d
Vous avez gagné !
Niveau %d
Pièces : %1$d / %2$d
Les 12 pièces sont placées !
Glissez le doigt pour tourner.
Touchez pour ouvrir ; appui long pour marquer.
Touchez là où vous voulez aller, ou sur vous pour attendre. Faites se percuter les robots.
Glissez sur le plateau.
Saut au hasard
Pivoter
Retourner
""")
lang("de", "Deutsch", """
Optionen
Zurück
Sprache
Sprache des Telefons
Feeds
Alle
Wird geladen… %d
keine Antwort
Feeds ohne Antwort: %d
Keine Artikel.
Keine App kann das öffnen
Kein Text: im Web öffnen.
Feed hinzufügen
Hinzufügen
Die Adresse muss mit https:// beginnen
Bereits vorhanden
Feed wird geprüft…
Nicht lesbar: %s
Feed entfernen
Entfernen
Feeds konnten nicht gelesen werden
Speichern fehlgeschlagen
Schlange
Minen
Roboter
Holz
Rekord %d
Punkte %d
Spiel vorbei.
Minen: %d
Gewonnen!
Stufe %d
Teile: %1$d / %2$d
Alle 12 Teile passen!
Wischen zum Abbiegen.
Tippen zum Öffnen; lange drücken zum Markieren.
Tippe dorthin, wo du hinwillst, oder auf dich, um zu warten. Lass die Roboter zusammenstoßen.
Aufs Brett ziehen.
Zufallssprung
Drehen
Spiegeln
""")
lang("it", "Italiano", """
Opzioni
Indietro
Lingua
Lingua del telefono
Feed
Tutto
Caricamento… %d
non risponde
Feed che non rispondono: %d
Nessun articolo.
Nessuna app può aprirlo
Nessun testo: aprilo sul web.
Aggiungi un feed
Aggiungi
L'indirizzo deve iniziare con https://
Già presente
Verifica del feed…
Impossibile leggere: %s
Rimuovi il feed
Rimuovi
Impossibile leggere i feed
Impossibile salvare
Serpente
Mine
Robot
Legno
record %d
Punti %d
Partita finita.
Mine: %d
Hai vinto!
Livello %d
Pezzi: %1$d / %2$d
Hai incastrato tutti e 12!
Scorri il dito per girare.
Tocca per aprire; tieni premuto per segnare.
Tocca dove vuoi andare, o su di te per aspettare. Fai scontrare i robot.
Trascina sulla tavola.
Salto a caso
Ruota
Capovolgi
""")
lang("pt", "Português", """
Opções
Voltar
Idioma
Idioma do telefone
Feeds
Tudo
A carregar… %d
sem resposta
Feeds sem resposta: %d
Nenhum artigo.
Nenhuma app consegue abrir isto
Sem texto: abra-o na web.
Adicionar um feed
Adicionar
O endereço tem de começar por https://
Já foi adicionado
A testar o feed…
Não foi possível ler: %s
Remover o feed
Remover
Não foi possível ler os feeds
Não foi possível guardar
Cobra
Minas
Robôs
Madeira
recorde %d
Pontos %d
Fim do jogo.
Minas: %d
Ganhou!
Nível %d
Peças: %1$d / %2$d
Encaixou as 12 peças!
Deslize o dedo para virar.
Toque para abrir; mantenha premido para marcar.
Toque para onde quer ir, ou em si para esperar. Faça os robôs chocar.
Arraste para o tabuleiro.
Salto ao acaso
Rodar
Virar
""")
lang("nl", "Nederlands", """
Opties
Terug
Taal
Taal van de telefoon
Feeds
Alles
Laden… %d
geen reactie
Feeds zonder reactie: %d
Geen artikelen.
Geen app kan dit openen
Geen tekst: open het op het web.
Feed toevoegen
Toevoegen
Het adres moet beginnen met https://
Al toegevoegd
Feed testen…
Kon niet lezen: %s
Feed verwijderen
Verwijder
Kon de feeds niet lezen
Kon niet opslaan
Slang
Mijnen
Robots
Hout
record %d
Punten %d
Spel voorbij.
Mijnen: %d
Gewonnen!
Niveau %d
Stukken: %1$d / %2$d
Alle 12 stukken passen!
Veeg om te draaien.
Tik om te openen; houd ingedrukt om te markeren.
Tik waar je heen wilt, of op jezelf om te wachten. Laat de robots botsen.
Sleep naar het bord.
Willekeurige sprong
Draai
Spiegel
""")
def esc(s):
    if "\\u2019" in s: s = s.replace("\\u2019", "’")
    return s.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')

res = Path(__file__).resolve().parent.parent / "res"
def write(folder, body):
    (res / folder).mkdir(parents=True, exist_ok=True)
    (res / folder / "strings.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "</resources>\n")

for code, (name, lines) in T.items():
    assert len(lines) == len(KEYS), (code, len(lines), len(KEYS))
    body = "".join(f'  <string name="{k}">{esc(v)}</string>\n' for k, v in zip(KEYS, lines))
    write(f"values-{code}", body)
    if code == "en": english = body      # l'anglès també és el de per defecte
order = sorted(T, key=lambda c: T[c][0].casefold())
arrays = "".join(f'  <string-array name="{n}">' + "".join(f"<item>{v}</item>" for v in vals) + "</string-array>\n"
                 for n, vals in (("lang_codes", order), ("lang_names", [T[c][0] for c in order])))
write("values", english + arrays)
print(len(T), "idiomes")
