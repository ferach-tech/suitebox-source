"""Genera res/values*/faq.xml en els 8 idiomes."""
from pathlib import Path

# cada tema: (pregunta, resposta, paraules clau)
FAQ = {
    "en": [
        ("What is Suitebox?", "A set of small tools in black and white windows, in the style of retro computers.", "app, windows, start"),
        ("How do I move around?", "Tap an item in the list. In any window, tap its title to jump to another. × closes the window; the arrow next to it minimizes it (up to 4).", "list, close, minimize"),
        ("Notes", "A simple text editor: New, Open and Save. Your notes stay inside Suitebox.", "text, save, search"),
        ("Documents", "The folders with your notes, drawings, photos and videos. Hold an item to select, rename or remove it. Removed items go to the Trash.", "files, folders, trash"),
        ("Camera and Gallery", "A camera of few pixels: 1 bit, 8 bit or dots. Photos and short silent videos stay inside Suitebox and appear in the Gallery. Tap the image to zoom.", "photo, video, zoom"),
        ("Calendar and Appointments", "Appointments are written by hand, with reminders 1, 2 or 3 hours before. No phone calendar or account is used.", "month, events, reminders"),
        ("Gramola", "A player for podcasts by RSS, in two lists (talk and music), with your own playlists.", "audio, music, podcast"),
        ("Teletip", "A feed reader. + adds a feed by its address. N marks unread items. Hold a feed to remove it.", "feeds, news, rss"),
        ("Games", "Snake, Mines, Sudoku, a wooden puzzle, chess, checkers and go.", "games, chess, sudoku"),
        ("Options", "At the bottom of the main list: language, list or icons, and wallpapers.", "language, icons, wallpaper"),
        ("Permissions and your data", "Camera: only for the camera app. Notifications: appointment reminders. Internet: feeds and podcasts. Suitebox does not send your data anywhere.", "privacy, access, internet"),
    ],
    "ca": [
        ("Què és Suitebox?", "Un conjunt d’eines petites en finestres en blanc i negre, a l’estil de les computadores retro.", "app, finestres, engegar"),
        ("Com em moc?", "Toca un element de la llista. A qualsevol finestra, toca el nom per saltar a una altra. La × tanca la finestra; la fletxa del costat la minimitza (fins a 4).", "llista, tancar, minimitzar"),
        ("Notes", "Un editor de text senzill: Nou, Obre i Desa. Les notes es queden dins de Suitebox.", "text, desar, cercar"),
        ("Documents", "Les carpetes amb les notes, dibuixos, fotos i vídeos. Mantén premut un element per seleccionar-lo, canviar-ne el nom o treure’l. El que es treu va a la Paperera.", "fitxers, carpetes, paperera"),
        ("Càmera i Galeria", "Una càmera de pocs píxels: 1 bit, 8 bit o punts. Les fotos i els vídeos curts sense so es queden dins de Suitebox i surten a la Galeria. Toca la imatge per fer zoom.", "foto, vídeo, zoom"),
        ("Calendari i Cites", "Les cites s’escriuen a mà, amb avisos 1, 2 o 3 hores abans. No es fa servir cap calendari ni compte del telèfon.", "mes, agenda, avisos"),
        ("Gramola", "Un reproductor de podcasts per RSS, en dues llistes (parlats i música), amb playlists pròpies.", "àudio, música, podcast"),
        ("Teletip", "Un lector de feeds. + afegeix un feed per l’adreça. La N marca el que no has llegit. Mantén premut un feed per treure’l.", "feeds, notícies, rss"),
        ("Jocs", "Serp, Mines, Sudoku, Fusta, escacs, dames i go.", "jocs, escacs, sudoku"),
        ("Opcions", "A baix de la llista principal: idioma, llista o icones, i fons de pantalla.", "idioma, icones, fons"),
        ("Permisos i les teves dades", "Càmera: només per a la càmera. Notificacions: els avisos de les cites. Internet: feeds i podcasts. Suitebox no envia les teves dades enlloc.", "privacitat, accés, internet"),
    ],
    "es": [
        ("¿Qué es Suitebox?", "Un conjunto de herramientas pequeñas en ventanas en blanco y negro, al estilo de los ordenadores retro.", "app, ventanas, empezar"),
        ("¿Cómo me muevo?", "Toca un elemento de la lista. En cualquier ventana, toca el nombre para saltar a otra. La × cierra la ventana; la flecha de al lado la minimiza (hasta 4).", "lista, cerrar, minimizar"),
        ("Notas", "Un editor de texto sencillo: Nuevo, Abrir y Guardar. Las notas se quedan dentro de Suitebox.", "texto, guardar, buscar"),
        ("Documentos", "Las carpetas con las notas, dibujos, fotos y vídeos. Mantén pulsado un elemento para seleccionarlo, renombrarlo o quitarlo. Lo quitado va a la Papelera.", "archivos, carpetas, papelera"),
        ("Cámara y Galería", "Una cámara de pocos píxeles: 1 bit, 8 bit o puntos. Las fotos y los vídeos cortos sin sonido se quedan dentro de Suitebox y salen en la Galería. Toca la imagen para hacer zoom.", "foto, vídeo, zoom"),
        ("Calendario y Citas", "Las citas se escriben a mano, con avisos 1, 2 o 3 horas antes. No se usa ningún calendario ni cuenta del teléfono.", "mes, agenda, avisos"),
        ("Gramola", "Un reproductor de podcasts por RSS, en dos listas (hablados y música), con playlists propias.", "audio, música, podcast"),
        ("Teletipo", "Un lector de feeds. + añade un feed por su dirección. La N marca lo no leído. Mantén pulsado un feed para quitarlo.", "feeds, noticias, rss"),
        ("Juegos", "Serpiente, Minas, Sudoku, Madera, ajedrez, damas y go.", "juegos, ajedrez, sudoku"),
        ("Opciones", "Al final de la lista principal: idioma, lista o iconos, y fondos de pantalla.", "idioma, iconos, fondos"),
        ("Permisos y tus datos", "Cámara: solo para la cámara. Notificaciones: los avisos de las citas. Internet: feeds y podcasts. Suitebox no envía tus datos a ningún sitio.", "privacidad, acceso, internet"),
    ],
}

# la resta d'idiomes, una línia per tema: pregunta|resposta|paraules clau
MORE = {
    "de": """Was ist Suitebox?|Kleine Werkzeuge in schwarz-weißen Fenstern im Stil alter Computer.|App, Fenster
Wie bewege ich mich?|Tippe auf einen Eintrag der Liste. In jedem Fenster führt ein Tipp auf den Titel zu einem anderen. × schließt das Fenster; der Pfeil daneben minimiert es (bis zu 4).|Liste, schließen
Notizen|Ein einfacher Texteditor: Neu, Öffnen und Speichern. Die Notizen bleiben in Suitebox.|Text, speichern
Dokumente|Die Ordner mit Notizen, Zeichnungen, Fotos und Videos. Lange drücken zum Auswählen, Umbenennen oder Entfernen. Entferntes landet im Papierkorb.|Dateien, Ordner, Papierkorb
Kamera und Galerie|Eine Kamera mit wenigen Pixeln: 1 Bit, 8 Bit oder Punkte. Fotos und kurze Videos ohne Ton bleiben in Suitebox und erscheinen in der Galerie. Tippe aufs Bild zum Zoomen.|Foto, Video
Kalender und Termine|Termine werden von Hand eingetragen, mit Erinnerungen 1, 2 oder 3 Stunden vorher. Kein Kalender oder Konto des Telefons wird genutzt.|Monat, Erinnerungen
Gramola|Ein Player für RSS-Podcasts in zwei Listen (Wort und Musik) mit eigenen Playlists.|Audio, Podcast
Teletip|Ein Feedreader. + fügt einen Feed über seine Adresse hinzu. N markiert Ungelesenes. Lange auf einen Feed drücken entfernt ihn.|Feeds, Nachrichten, RSS
Spiele|Schlange, Minen, Sudoku, ein Holzpuzzle, Schach, Dame und Go.|Spiele, Schach
Optionen|Unten in der Hauptliste: Sprache, Liste oder Symbole, und Hintergrundbilder.|Sprache, Symbole
Berechtigungen und Daten|Kamera: nur für die Kamera. Benachrichtigungen: Terminerinnerungen. Internet: Feeds und Podcasts. Suitebox sendet deine Daten nirgendwohin.|Datenschutz, Internet""",
    "fr": """Qu’est-ce que Suitebox ?|De petits outils dans des fenêtres noir et blanc, à la manière des ordinateurs rétro.|appli, fenêtres
Comment se déplacer ?|Touchez un élément de la liste. Dans chaque fenêtre, touchez le titre pour passer à une autre. × ferme la fenêtre ; la flèche à côté la réduit (4 maximum).|liste, fermer
Notes|Un éditeur de texte simple : Nouveau, Ouvrir et Enregistrer. Les notes restent dans Suitebox.|texte, enregistrer
Documents|Les dossiers des notes, dessins, photos et vidéos. Appui long pour sélectionner, renommer ou retirer. Ce qui est retiré va à la corbeille.|fichiers, dossiers, corbeille
Appareil photo et galerie|Un appareil à peu de pixels : 1 bit, 8 bits ou points. Les photos et courtes vidéos sans son restent dans Suitebox et apparaissent dans la galerie. Touchez l’image pour zoomer.|photo, vidéo
Calendrier et rendez-vous|Les rendez-vous se saisissent à la main, avec rappels 1, 2 ou 3 heures avant. Aucun calendrier ni compte du téléphone n’est utilisé.|mois, rappels
Gramola|Un lecteur de podcasts par RSS, en deux listes (parlés et musicaux), avec vos playlists.|audio, podcast
Teletip|Un lecteur de flux. + ajoute un flux par son adresse. N signale les non lus. Appui long sur un flux pour le retirer.|flux, actualités, rss
Jeux|Serpent, Mines, Sudoku, un puzzle en bois, échecs, dames et go.|jeux, échecs
Options|En bas de la liste principale : langue, liste ou icônes, et fonds d’écran.|langue, icônes
Autorisations et données|Appareil photo : seulement pour les photos. Notifications : rappels. Internet : flux et podcasts. Suitebox n’envoie vos données nulle part.|vie privée, internet""",
    "it": """Che cos’è Suitebox?|Piccoli strumenti in finestre in bianco e nero, nello stile dei computer d’epoca.|app, finestre
Come mi muovo?|Tocca una voce dell’elenco. In ogni finestra tocca il titolo per passare a un’altra. × chiude la finestra; la freccia accanto la riduce (fino a 4).|elenco, chiudere
Note|Un semplice editor di testo: Nuovo, Apri e Salva. Le note restano dentro Suitebox.|testo, salvare
Documenti|Le cartelle con note, disegni, foto e video. Tieni premuta una voce per selezionarla, rinominarla o rimuoverla. Ciò che rimuovi va nel cestino.|file, cartelle, cestino
Fotocamera e galleria|Una fotocamera di pochi pixel: 1 bit, 8 bit o punti. Foto e brevi video senza audio restano in Suitebox e compaiono nella galleria. Tocca l’immagine per ingrandire.|foto, video
Calendario e appuntamenti|Gli appuntamenti si scrivono a mano, con promemoria 1, 2 o 3 ore prima. Non si usa alcun calendario o account del telefono.|mese, promemoria
Gramola|Un lettore di podcast via RSS, in due elenchi (parlati e musicali), con playlist tue.|audio, podcast
Teletip|Un lettore di feed. + aggiunge un feed dall’indirizzo. N segna i non letti. Tieni premuto un feed per rimuoverlo.|feed, notizie, rss
Giochi|Serpente, Mine, Sudoku, un puzzle di legno, scacchi, dama e go.|giochi, scacchi
Opzioni|In fondo all’elenco principale: lingua, elenco o icone, e sfondi.|lingua, icone
Permessi e dati|Fotocamera: solo per la fotocamera. Notifiche: promemoria. Internet: feed e podcast. Suitebox non invia i tuoi dati da nessuna parte.|privacy, internet""",
    "nl": """Wat is Suitebox?|Kleine hulpmiddelen in zwart-witte vensters, in de stijl van retrocomputers.|app, vensters
Hoe navigeer ik?|Tik op een item in de lijst. Tik in elk venster op de titel om naar een ander te springen. × sluit het venster; de pijl ernaast minimaliseert het (max. 4).|lijst, sluiten
Notities|Een eenvoudige teksteditor: Nieuw, Openen en Opslaan. Notities blijven binnen Suitebox.|tekst, opslaan
Documenten|De mappen met notities, tekeningen, foto’s en video’s. Houd een item ingedrukt om te selecteren, hernoemen of verwijderen. Verwijderde items gaan naar de prullenbak.|bestanden, mappen, prullenbak
Camera en galerij|Een camera met weinig pixels: 1 bit, 8 bit of stippen. Foto’s en korte video’s zonder geluid blijven in Suitebox en staan in de galerij. Tik op het beeld om te zoomen.|foto, video
Kalender en afspraken|Afspraken voer je met de hand in, met herinneringen 1, 2 of 3 uur vooraf. Er wordt geen agenda of account van de telefoon gebruikt.|maand, herinneringen
Gramola|Een speler voor RSS-podcasts in twee lijsten (praat en muziek), met eigen afspeellijsten.|audio, podcast
Teletip|Een feedlezer. + voegt een feed toe via het adres. N markeert ongelezen. Houd een feed ingedrukt om te verwijderen.|feeds, nieuws, rss
Spellen|Slang, Mijnen, Sudoku, een houten puzzel, schaken, dammen en go.|spellen, schaken
Opties|Onderaan de hoofdlijst: taal, lijst of pictogrammen, en achtergronden.|taal, pictogrammen
Rechten en je gegevens|Camera: alleen voor de camera. Meldingen: herinneringen. Internet: feeds en podcasts. Suitebox stuurt je gegevens nergens heen.|privacy, internet""",
    "pt": """O que é o Suitebox?|Pequenas ferramentas em janelas a preto e branco, ao estilo dos computadores antigos.|app, janelas
Como me movo?|Toque num item da lista. Em qualquer janela, toque no título para saltar para outra. × fecha a janela; a seta ao lado minimiza-a (até 4).|lista, fechar
Notas|Um editor de texto simples: Novo, Abrir e Guardar. As notas ficam dentro do Suitebox.|texto, guardar
Documentos|As pastas com notas, desenhos, fotos e vídeos. Mantenha um item premido para o selecionar, mudar o nome ou remover. O que remove vai para o lixo.|ficheiros, pastas, lixo
Câmara e galeria|Uma câmara de poucos píxeis: 1 bit, 8 bits ou pontos. As fotos e vídeos curtos sem som ficam no Suitebox e aparecem na galeria. Toque na imagem para ampliar.|foto, vídeo
Calendário e marcações|As marcações escrevem-se à mão, com lembretes 1, 2 ou 3 horas antes. Não se usa nenhum calendário nem conta do telefone.|mês, lembretes
Gramola|Um leitor de podcasts por RSS, em duas listas (falados e música), com playlists próprias.|áudio, podcast
Teletip|Um leitor de feeds. + adiciona um feed pelo endereço. N marca o que não leu. Mantenha um feed premido para o remover.|feeds, notícias, rss
Jogos|Cobra, Minas, Sudoku, um puzzle de madeira, xadrez, damas e go.|jogos, xadrez
Opções|No fim da lista principal: idioma, lista ou ícones, e fundos de ecrã.|idioma, ícones
Permissões e dados|Câmara: só para a câmara. Notificações: lembretes. Internet: feeds e podcasts. O Suitebox não envia os seus dados para lado nenhum.|privacidade, internet""",
}
for code, text in MORE.items():
    FAQ[code] = [tuple(line.split("|")) for line in text.splitlines()]
    assert len(FAQ[code]) == len(FAQ["en"]) and all(len(t) == 3 for t in FAQ[code]), code

# el text de «About»
ABOUT = {
    "en": "Suitebox is designed to interact with Android as little as possible and to ask for as few permissions as possible; the camera is only for the photo app.\\n\\nIt has no servers behind it: it only connects to the feeds and podcasts you add. Updates come from Google Play. No trackers.\\n\\nMade in the spirit of fair play and enthusiasm for vintage computing.\\n\\nThe author made this app as a personal project, with the help of AI.",
    "ca": "Suitebox està pensada per interactuar amb Android el mínim possible i demanar tan pocs permisos com es pugui; la càmera és només per a l’app de fotos.\\n\\nNo enllaça amb cap servidor propi ni de tercers: només es connecta als feeds i podcasts que hi afegeixes. Les actualitzacions arriben per Google Play. Sense rastrejadors.\\n\\nFeta des del joc net i l’entusiasme per la informàtica vintage.\\n\\nL’autor ha fet aquesta app com un projecte personal, amb el suport de la IA.",
    "es": "Suitebox está pensada para interactuar con Android lo mínimo posible y pedir tan pocos permisos como se pueda; la cámara es solo para la app de fotos.\\n\\nNo enlaza con ningún servidor propio ni de terceros: solo se conecta a los feeds y podcasts que añades. Las actualizaciones llegan por Google Play. Sin rastreadores.\\n\\nHecha desde el juego limpio y el entusiasmo por la informática vintage.\\n\\nEl autor ha hecho esta app como un proyecto personal, apoyándose en la IA.",
    "de": "Suitebox soll so wenig wie möglich mit Android zu tun haben und so wenige Berechtigungen wie möglich verlangen; die Kamera dient nur der Foto-App.\\n\\nKeine Server dahinter: Verbunden wird nur mit den Feeds und Podcasts, die du hinzufügst. Updates kommen über Google Play. Keine Tracker.\\n\\nEntstanden aus Fairplay und Begeisterung für Vintage-Computer.\\n\\nDer Autor hat diese App als persönliches Projekt mit Unterstützung von KI entwickelt.",
    "fr": "Suitebox est pensée pour interagir le moins possible avec Android et demander le moins d’autorisations possible ; l’appareil photo ne sert qu’à l’appli photo.\\n\\nAucun serveur derrière : elle ne se connecte qu’aux flux et podcasts que vous ajoutez. Les mises à jour viennent de Google Play. Aucun traqueur.\\n\\nCréée dans un esprit de fair-play et d’enthousiasme pour l’informatique vintage.\\n\\nL’auteur a réalisé cette appli comme un projet personnel, avec l’aide de l’IA.",
    "it": "Suitebox è pensata per interagire con Android il meno possibile e chiedere meno permessi possibile; la fotocamera serve solo all’app delle foto.\\n\\nNessun server dietro: si collega solo ai feed e ai podcast che aggiungi. Gli aggiornamenti arrivano da Google Play. Nessun tracker.\\n\\nNata dal fair play e dall’entusiasmo per l’informatica vintage.\\n\\nL’autore ha realizzato questa app come progetto personale, con l’aiuto dell’IA.",
    "nl": "Suitebox is gemaakt om zo min mogelijk met Android te doen en zo min mogelijk rechten te vragen; de camera is alleen voor de foto-app.\\n\\nGeen servers erachter: er is alleen verbinding met de feeds en podcasts die je toevoegt. Updates komen via Google Play. Geen trackers.\\n\\nGemaakt vanuit fair play en enthousiasme voor vintage computers.\\n\\nDe maker heeft deze app als persoonlijk project gemaakt, met hulp van AI.",
    "pt": "O Suitebox foi pensado para interagir o mínimo possível com o Android e pedir o mínimo de permissões; a câmara é só para a app de fotos.\\n\\nSem servidores por trás: liga-se apenas aos feeds e podcasts que adicionar. As atualizações chegam pelo Google Play. Sem rastreadores.\\n\\nFeito com fair play e entusiasmo pela informática vintage.\\n\\nO autor fez esta app como um projeto pessoal, com o apoio da IA.",
}

# qui l'ha fet: (pregunta, resposta)
CREATOR = {
    "en": ("Who is the creator?", "Ferach is an ambient music enthusiast, a former graphic designer and a hobbyist game maker.\\n\\nThere has never been any intention to infringe any copyright or patent. In case of a claim, the app will be removed from Google Play as soon as humanly possible."),
    "ca": ("Qui n’és l’autor?", "Ferach és un entusiasta de la música ambient, exprofessional del disseny gràfic i creador de jocs per afició.\\n\\nEn cap moment s’ha volgut infringir cap dret d’autor ni patent. En cas de reclamació, l’app es traurà de Google Play tan aviat com sigui humanament possible."),
    "es": ("¿Quién es el autor?", "Ferach es un entusiasta de la música ambient, antiguo profesional del diseño gráfico y creador de juegos por afición.\\n\\nEn ningún momento se ha querido infringir ningún derecho de autor ni patente. En caso de reclamación, la app se retirará de Google Play tan pronto como sea humanamente posible."),
    "de": ("Wer steckt dahinter?", "Ferach begeistert sich für Ambient-Musik, hat früher als Grafikdesigner gearbeitet und entwickelt hobbymäßig Spiele.\\n\\nEs war nie beabsichtigt, Urheberrechte oder Patente zu verletzen. Bei einer Beanstandung wird die App so schnell wie menschenmöglich aus Google Play entfernt."),
    "fr": ("Qui est l’auteur ?", "Ferach est passionné de musique ambient, ancien graphiste et créateur de jeux amateur.\\n\\nIl n’y a jamais eu d’intention d’enfreindre un droit d’auteur ou un brevet. En cas de réclamation, l’appli sera retirée de Google Play aussi vite qu’il est humainement possible."),
    "it": ("Chi è l’autore?", "Ferach è appassionato di musica ambient, ex grafico e creatore di giochi per hobby.\\n\\nNon c’è mai stata l’intenzione di violare alcun diritto d’autore o brevetto. In caso di reclamo, l’app sarà rimossa da Google Play il prima umanamente possibile."),
    "nl": ("Wie is de maker?", "Ferach is een liefhebber van ambientmuziek, voormalig grafisch ontwerper en hobbymatig spellenmaker.\\n\\nEr is nooit de bedoeling geweest auteursrechten of octrooien te schenden. Bij een klacht wordt de app zo snel als menselijk mogelijk uit Google Play verwijderd."),
    "pt": ("Quem é o autor?", "Ferach é um entusiasta de música ambient, antigo designer gráfico e criador de jogos por passatempo.\\n\\nNunca houve intenção de infringir qualquer direito de autor ou patente. Em caso de reclamação, a app será retirada do Google Play tão depressa quanto for humanamente possível."),
}

def esc(s): return s.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'")

res = Path(__file__).resolve().parent.parent / "res"
for old in res.glob("values*/faq.xml"): old.unlink()
for code, topics in FAQ.items():
    items = "".join(f"    <item>{esc(q)}</item>\n    <item>{esc(a)}</item>\n" for q, a, _ in topics)
    keys = "".join(f"    <item>{esc(k)}</item>\n" for _, _, k in topics)
    body = f'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n  <string-array name="faq">\n{items}  </string-array>\n  <string-array name="faq_claus">\n{keys}  </string-array>\n  <string name="about_text">{esc(ABOUT[code])}</string>\n  <string name="creator_q">{esc(CREATOR[code][0])}</string>\n  <string name="creator_a">{esc(CREATOR[code][1])}</string>\n</resources>\n'
    for folder in [f"values-{code}"] + (["values"] if code == "en" else []):
        (res / folder / "faq.xml").write_text(body)
