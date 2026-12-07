"""Genera res/values*/almanac.xml: els textos de l'Almanac i els noms de les festes. L'anglès és el de per defecte."""
from pathlib import Path

KEYS = """agenda month need allow new new_here none nothing calendars subscribed all_day until work no_work next reminders before change delete sure what minutes place save cannot_save no_calendar in one""".split()
FEASTS = """newyear epiphany george labour john assumption catalonia national saints constitution immaculate christmas stephen palm maundy goodfriday easter eastermonday pentecost corpus vesak""".split()

T = {}
def lang(code, texts, feasts): T[code] = texts.split("|") + feasts.split("|")

lang("en", "Agenda|Month|I need permission to read and write the phone calendar. Nothing leaves the phone.|Allow|New event|Event on this day|No events in the next four months.|Nothing on this day.|Calendars in the agenda|Subscribed calendar|all day|until %s|You work today|No work today|Next shift: %1$s, %2$s|Reminders|%d h before|Change event|Delete event|Sure? Delete it|What|Duration in minutes|Place (optional)|Save event|Could not save: check the title.|There is no calendar I can write to.|In %1$d h, at %2$s|You have an event",
 "New Year’s Day|Epiphany|Saint George|Labour Day|Saint John|Assumption|National Day of Catalonia|Spanish National Day|All Saints|Constitution Day|Immaculate Conception|Christmas|Saint Stephen|Palm Sunday|Maundy Thursday|Good Friday|Easter|Easter Monday|Pentecost|Corpus Christi|Vesak, Buddha’s birthday")
lang("ca", "Agenda|Mes|Cal permís per llegir i escriure el calendari del telèfon. No surt res del telèfon.|Dona permís|Cita nova|Cita aquest dia|Cap cita els propers quatre mesos.|Res aquest dia.|Calendaris a l’agenda|Calendari subscrit|tot el dia|fins %s|Avui treballes|Avui no treballes|Pròxim torn: %1$s, %2$s|Recordatoris|%d h abans|Canvia la cita|Esborra la cita|Segur? Esborra-la|Què|Durada en minuts|Lloc (opcional)|Desa la cita|No s’ha pogut desar: revisa el nom.|No trobo cap calendari on pugui escriure.|D’aquí a %1$d h, a les %2$s|Tens una cita",
 "Cap d’Any|Reis|Sant Jordi|Festa del Treball|Sant Joan|L’Assumpció|Diada de Catalunya|Festa Nacional|Tots Sants|La Constitució|La Immaculada|Nadal|Sant Esteve|Diumenge de Rams|Dijous Sant|Divendres Sant|Pasqua|Dilluns de Pasqua|Pentecosta|Corpus|Vesak, aniversari de Buda")
lang("es", "Agenda|Mes|Hace falta permiso para leer y escribir el calendario del teléfono. Nada sale del teléfono.|Dar permiso|Cita nueva|Cita este día|Ninguna cita en los próximos cuatro meses.|Nada este día.|Calendarios en la agenda|Calendario suscrito|todo el día|hasta %s|Hoy trabajas|Hoy no trabajas|Próximo turno: %1$s, %2$s|Recordatorios|%d h antes|Cambiar la cita|Borrar la cita|¿Seguro? Bórrala|Qué|Duración en minutos|Lugar (opcional)|Guardar la cita|No se ha podido guardar: revisa el nombre.|No hay ningún calendario donde pueda escribir.|En %1$d h, a las %2$s|Tienes una cita",
 "Año Nuevo|Reyes|San Jorge|Fiesta del Trabajo|San Juan|La Asunción|Diada de Cataluña|Fiesta Nacional|Todos los Santos|La Constitución|La Inmaculada|Navidad|San Esteban|Domingo de Ramos|Jueves Santo|Viernes Santo|Pascua|Lunes de Pascua|Pentecostés|Corpus|Vesak, aniversario de Buda")
lang("de", "Termine|Monat|Ich brauche die Erlaubnis, den Telefonkalender zu lesen und zu beschreiben. Nichts verlässt das Telefon.|Erlauben|Neuer Termin|Termin an diesem Tag|Keine Termine in den nächsten vier Monaten.|Nichts an diesem Tag.|Kalender in der Terminliste|Abonnierter Kalender|ganztägig|bis %s|Heute arbeitest du|Heute hast du frei|Nächster Dienst: %1$s, %2$s|Erinnerungen|%d Std. vorher|Termin ändern|Termin löschen|Sicher? Löschen|Was|Dauer in Minuten|Ort (optional)|Termin speichern|Speichern fehlgeschlagen: Titel prüfen.|Es gibt keinen beschreibbaren Kalender.|In %1$d Std., um %2$s|Du hast einen Termin",
 "Neujahr|Heilige Drei Könige|Sankt Georg|Tag der Arbeit|Johannistag|Mariä Himmelfahrt|Nationalfeiertag Kataloniens|Spanischer Nationalfeiertag|Allerheiligen|Tag der Verfassung|Mariä Empfängnis|Weihnachten|Stephanstag|Palmsonntag|Gründonnerstag|Karfreitag|Ostern|Ostermontag|Pfingsten|Fronleichnam|Vesakh, Buddhas Geburtstag")
lang("fr", "Agenda|Mois|Il me faut l’autorisation de lire et d’écrire dans l’agenda du téléphone. Rien ne quitte le téléphone.|Autoriser|Nouveau rendez-vous|Rendez-vous ce jour|Aucun rendez-vous dans les quatre prochains mois.|Rien ce jour.|Agendas affichés|Agenda abonné|toute la journée|jusqu’à %s|Tu travailles aujourd’hui|Tu ne travailles pas aujourd’hui|Prochain service : %1$s, %2$s|Rappels|%d h avant|Modifier|Supprimer|Sûr ? Supprimer|Quoi|Durée en minutes|Lieu (facultatif)|Enregistrer|Échec de l’enregistrement : vérifiez le titre.|Aucun agenda où je puisse écrire.|Dans %1$d h, à %2$s|Vous avez un rendez-vous",
 "Jour de l’An|Épiphanie|Saint-Georges|Fête du Travail|Saint-Jean|Assomption|Fête nationale de la Catalogne|Fête nationale espagnole|Toussaint|Jour de la Constitution|Immaculée Conception|Noël|Saint-Étienne|Rameaux|Jeudi saint|Vendredi saint|Pâques|Lundi de Pâques|Pentecôte|Fête-Dieu|Vesak, anniversaire du Bouddha")
lang("it", "Agenda|Mese|Serve il permesso di leggere e scrivere il calendario del telefono. Nulla esce dal telefono.|Consenti|Nuovo appuntamento|Appuntamento in questo giorno|Nessun appuntamento nei prossimi quattro mesi.|Niente in questo giorno.|Calendari nell’agenda|Calendario in abbonamento|tutto il giorno|fino alle %s|Oggi lavori|Oggi non lavori|Prossimo turno: %1$s, %2$s|Promemoria|%d h prima|Modifica|Elimina|Sicuro? Elimina|Cosa|Durata in minuti|Luogo (facoltativo)|Salva|Salvataggio non riuscito: controlla il titolo.|Nessun calendario in cui scrivere.|Tra %1$d h, alle %2$s|Hai un appuntamento",
 "Capodanno|Epifania|San Giorgio|Festa del Lavoro|San Giovanni|Assunzione|Festa nazionale della Catalogna|Festa nazionale spagnola|Ognissanti|Festa della Costituzione|Immacolata Concezione|Natale|Santo Stefano|Domenica delle Palme|Giovedì santo|Venerdì santo|Pasqua|Lunedì dell’Angelo|Pentecoste|Corpus Domini|Vesak, compleanno del Buddha")
lang("nl", "Agenda|Maand|Ik heb toestemming nodig om de telefoonagenda te lezen en te schrijven. Niets verlaat de telefoon.|Toestaan|Nieuwe afspraak|Afspraak op deze dag|Geen afspraken in de komende vier maanden.|Niets op deze dag.|Agenda’s in de lijst|Geabonneerde agenda|hele dag|tot %s|Je werkt vandaag|Je werkt vandaag niet|Volgende dienst: %1$s, %2$s|Herinneringen|%d u van tevoren|Afspraak wijzigen|Afspraak verwijderen|Zeker? Verwijderen|Wat|Duur in minuten|Plaats (optioneel)|Afspraak opslaan|Opslaan mislukt: controleer de titel.|Er is geen agenda waarin ik kan schrijven.|Over %1$d u, om %2$s|Je hebt een afspraak",
 "Nieuwjaarsdag|Driekoningen|Sint-Joris|Dag van de Arbeid|Sint-Jan|Maria-Hemelvaart|Nationale feestdag van Catalonië|Spaanse nationale feestdag|Allerheiligen|Dag van de Grondwet|Onbevlekte Ontvangenis|Kerstmis|Sint-Stefanus|Palmzondag|Witte Donderdag|Goede Vrijdag|Pasen|Paasmaandag|Pinksteren|Sacramentsdag|Vesak, geboortedag van Boeddha")
lang("pt", "Agenda|Mês|Preciso de autorização para ler e escrever no calendário do telefone. Nada sai do telefone.|Autorizar|Novo evento|Evento neste dia|Sem eventos nos próximos quatro meses.|Nada neste dia.|Calendários na agenda|Calendário subscrito|todo o dia|até %s|Hoje trabalhas|Hoje não trabalhas|Próximo turno: %1$s, %2$s|Lembretes|%d h antes|Alterar evento|Apagar evento|Tem a certeza? Apagar|O quê|Duração em minutos|Local (opcional)|Guardar evento|Não foi possível guardar: verifique o título.|Não há nenhum calendário onde escrever.|Daqui a %1$d h, às %2$s|Tem um evento",
 "Ano Novo|Reis|São Jorge|Dia do Trabalhador|São João|Assunção|Dia Nacional da Catalunha|Festa Nacional de Espanha|Todos os Santos|Dia da Constituição|Imaculada Conceição|Natal|Santo Estêvão|Domingo de Ramos|Quinta-feira Santa|Sexta-feira Santa|Páscoa|Segunda-feira de Páscoa|Pentecostes|Corpo de Deus|Vesak, aniversário de Buda")
NAMES = dict(x.split(":") for x in "en:Calendar ca:Calendari es:Calendario de:Kalender fr:Calendrier it:Calendario nl:Kalender pt:Calendário".split())
for code in T: T[code].append(NAMES[code])

OVER = dict(x.split(":") for x in """en:Pop-ups over other apps
ca:Finestres sobre altres apps
es:Ventanas sobre otras apps
de:Fenster über anderen Apps
fr:Fenêtres sur les autres applis
it:Finestre sopra le altre app
nl:Vensters over andere apps
pt:Janelas sobre outras apps""".splitlines())
for code in T: T[code].append(OVER[code])

APPTS = dict(x.split(":") for x in "en:Appointments ca:Cites es:Citas de:Termine fr:Rendez-vous it:Appuntamenti nl:Afspraken pt:Marcações".split())
for code in T: T[code].append(APPTS[code])

ALL = KEYS + ["f_" + k for k in FEASTS] + ["calendar", "over", "appts"]

def esc(s): return s.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')

res = Path(__file__).resolve().parent.parent / "res"
for code, values in T.items():
    assert len(values) == len(ALL), (code, len(values), len(ALL))
    body = "".join(f'  <string name="al_{k}">{esc(v)}</string>\n' for k, v in zip(ALL, values))
    for folder in [f"values-{code}"] + (["values"] if code == "en" else []):
        (res / folder).mkdir(parents=True, exist_ok=True)
        (res / folder / "almanac.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "</resources>\n")
print(len(T), "idiomes de l'Almanac")
