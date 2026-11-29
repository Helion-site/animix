"""Genera Attacchi.md e Schede animali.md per il vault di Animix.

Uso: python -I gen_lotte.py "<cartella del vault>"
Legge Gameplay/Elenco animali.md per numeri, nomi, tipi e rarità.
"""
import re
import sys
from collections import defaultdict
from pathlib import Path

VAULT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent / "Animix Vault"

TIPI = ["Acqua", "Erba", "Urbano", "Volante", "Insetto", "Notturno", "Montagna"]
EMOJI = {"Acqua": "💧", "Erba": "🌿", "Urbano": "🏙️", "Volante": "🪶",
         "Insetto": "🐞", "Notturno": "🌙", "Montagna": "⛰️"}
RUOLI = {"base": "🟢 Base", "prepara": "🔵 Prepara", "supporto": "🟡 Supporto",
         "colpo": "🔴 Colpo", "firma": "⭐ Firma", "unica": "🌟 Firma unica"}

# nome, tipo, ruolo, fiato, potenza (None = speciale, 0 = nessun danno), effetto
ATTACCHI = [
    # Acqua
    ("Schizzo", "Acqua", "base", 0, 20, ""),
    ("Spruzzo", "Acqua", "prepara", 1, 10, "Bagnato per 4 turni"),
    ("Lingua appiccicosa", "Acqua", "prepara", 1, 10, "Impigliato per 2 turni"),
    ("Corrente", "Acqua", "prepara", 1, 15, "Il bersaglio esce e al suo posto entra un altro animale a caso della sua squadra. Chi esce perde i segni positivi"),
    ("Immersione", "Acqua", "supporto", 1, 0, "Nascosto"),
    ("Chiudersi nel guscio", "Acqua", "supporto", 1, 0, "Guscio, e cura il 10% dei PV"),
    ("Onda", "Acqua", "colpo", 2, 35, "Combo Stordito"),
    ("Risucchio", "Acqua", "colpo", 3, 35, "Cura metà del danno fatto"),
    ("Piena", "Acqua", "firma", 5, 70, "Bagnato per 4 turni"),
    ("Rotolo della morte", "Acqua", "unica", 5, 60, "Impigliato per 2 turni. Danno ×2 se il bersaglio era già Impigliato"),
    ("Fiuto del sangue", "Acqua", "unica", 5, 60, "Danno ×2 se il bersaglio ha meno di metà PV. Se lo sconfigge, +3 Fiato"),
    # Erba
    ("Rosicchio", "Erba", "base", 0, 20, ""),
    ("Rovi", "Erba", "prepara", 1, 10, "Impigliato per 2 turni"),
    ("Ruminare", "Erba", "supporto", 1, 0, "Cura il 20% dei PV"),
    ("Radici", "Erba", "supporto", 1, 0, "Cura il 10% dei PV a fine turno, per 3 turni"),
    ("Balzo", "Erba", "colpo", 1, 25, "Agisce sempre per primo"),
    ("Germoglio", "Erba", "colpo", 2, 35, "Combo Bagnato"),
    ("Carica del cinghiale", "Erba", "colpo", 3, 55, "Chi la usa perde il 10% dei suoi PV"),
    ("Forza della natura", "Erba", "firma", 5, 70, "Ignora Guscio e Nascosto"),
    ("Re della savana", "Erba", "unica", 4, 40, "Spaventato per 2 turni al bersaglio, Carico a sé"),
    ("Balzo della tigre", "Erba", "unica", 5, 70, "Agisce sempre per primo e ignora Nascosto"),
    ("Carica corazzata", "Erba", "unica", 5, 70, "Ignora il Guscio avversario, poi Guscio a sé"),
    # Urbano
    ("Graffio", "Urbano", "base", 0, 20, ""),
    ("Minaccia", "Urbano", "prepara", 1, 10, "Spaventato per 2 turni"),
    ("Scippo", "Urbano", "prepara", 1, 15, "Ruba 1 Fiato alla squadra avversaria"),
    ("Rovistare", "Urbano", "supporto", 0, 0, "+2 Fiato"),
    ("Colpo basso", "Urbano", "colpo", 2, 35, "Combo Accecato"),
    ("Assalto del branco", "Urbano", "colpo", 3, 40, "Combo Spaventato"),
    ("Imitazione", "Urbano", "colpo", 2, None, "Usa l'ultimo attacco dell'avversario, firme escluse"),
    ("Ribaltone", "Urbano", "firma", 5, 50, "Scambia i segni: i tuoi negativi passano all'avversario, i suoi positivi passano a te"),
    # Volante
    ("Beccata", "Volante", "base", 0, 20, ""),
    ("Polvere d'ali", "Volante", "prepara", 1, 10, "Accecato per 2 turni"),
    ("Vento d'ali", "Volante", "prepara", 1, 15, "Toglie i segni positivi del bersaglio"),
    ("Volo alto", "Volante", "supporto", 1, 0, "Nascosto"),
    ("Canto", "Volante", "supporto", 0, 0, "Carico"),
    ("Richiamo", "Volante", "supporto", 1, 0, "Cambia animale: chi entra ha Guscio ed è anche Carico"),
    ("Picchiata", "Volante", "colpo", 3, 40, "Combo Impigliato"),
    ("Caduta del falco", "Volante", "firma", 5, 70, "Agisce sempre per primo"),
    # Insetto
    ("Pizzico", "Insetto", "base", 0, 20, ""),
    ("Pungiglione", "Insetto", "prepara", 1, 10, "Avvelenato, +1 dose"),
    ("Ragnatela", "Insetto", "prepara", 1, 0, "Impigliato per 3 turni"),
    ("Mimetismo", "Insetto", "supporto", 1, 0, "Nascosto"),
    ("Muta", "Insetto", "supporto", 2, 0, "Toglie i propri segni negativi e cura il 20% dei PV"),
    ("Sciame", "Insetto", "colpo", 3, 40, "Combo Stordito"),
    ("Veleno in circolo", "Insetto", "colpo", 2, 20, "+20 di potenza per ogni dose di Avvelenato sul bersaglio. Non toglie il veleno"),
    ("Invasione", "Insetto", "firma", 5, 60, "Avvelenato, +2 dosi"),
    # Notturno
    ("Morso", "Notturno", "base", 0, 20, ""),
    ("Verso nel buio", "Notturno", "prepara", 1, 10, "Spaventato per 2 turni"),
    ("Sonar", "Notturno", "prepara", 1, 0, "Il tuo prossimo attacco ignora Nascosto e Guscio"),
    ("Ombra", "Notturno", "supporto", 1, 0, "Nascosto"),
    ("Aculei", "Notturno", "supporto", 1, 0, "Guscio. Chi ti colpisce nel prossimo turno perde il 5% dei suoi PV"),
    ("Agguato", "Notturno", "colpo", 2, 35, "Combo Accecato"),
    ("Artigli nel buio", "Notturno", "colpo", 3, 40, "Combo Impigliato"),
    ("Mezzanotte", "Notturno", "firma", 5, 50, "Danno ×2 se il bersaglio ha meno di metà PV"),
    ("Ombra nera", "Notturno", "unica", 5, 70, "Dopo il colpo diventa Nascosto"),
    # Montagna
    ("Testata", "Montagna", "base", 0, 20, ""),
    ("Cornata", "Montagna", "prepara", 1, 15, "Stordito per 1 turno"),
    ("Stretta", "Montagna", "prepara", 1, 15, "Impigliato per 2 turni"),
    ("Arrampicata", "Montagna", "supporto", 1, 0, "Carico, e toglie Impigliato da sé"),
    ("Pelle dura", "Montagna", "supporto", 1, 0, "Guscio"),
    ("Letargo", "Montagna", "supporto", 2, 0, "Cura il 40% dei PV, ma salta il turno dopo"),
    ("Carica in salita", "Montagna", "colpo", 2, 35, "Combo Spaventato"),
    ("Frana", "Montagna", "colpo", 3, 40, "Combo Bagnato"),
    ("Valanga", "Montagna", "firma", 5, 80, "Si prepara per un turno (⏳), poi colpisce. Se chi la prepara viene Stordito, è annullata"),
    ("Artigli dal cielo", "Montagna", "unica", 5, 80, "Combo Impigliato"),
    ("Abbraccio dell'orso", "Montagna", "unica", 5, 60, "Impigliato per 2 turni e Stordito per 1 turno"),
    ("Morso infetto", "Montagna", "unica", 4, 40, "Avvelenato, +3 dosi. Questo veleno non si toglie con sciroppo, pomata o Muta"),
    ("Tempesta artica", "Montagna", "unica", 5, 60, "Si prepara per un turno (⏳), poi colpisce: Bagnato e Stordito"),
    # firme dei mitici aggiunti
    ("Onda dell'orca", "Acqua", "unica", 5, 80, "Bagnato per 4 turni, e toglie i segni positivi del bersaglio"),
    ("Barrito", "Erba", "unica", 5, 60, "Spaventato per 2 turni e Stordito per 1 turno"),
    ("Furia del gorilla", "Erba", "unica", 5, 70, "Prima diventa Carico, poi colpisce: in pratica potenza 105"),
    ("Salto dal tetto", "Urbano", "unica", 5, 70, "Agisce sempre per primo. Combo Accecato"),
    ("Risata della iena", "Urbano", "unica", 4, 40, "Spaventato per 2 turni, e ruba 2 Fiato alla squadra avversaria"),
    ("Ombra delle Ande", "Volante", "unica", 5, 70, "Accecato per 2 turni al bersaglio, Nascosto a sé"),
    ("Artigli dell'arpia", "Volante", "unica", 5, 75, "Ignora Guscio e Nascosto. Impigliato per 2 turni"),
    ("Pungiglione gigante", "Insetto", "unica", 5, 50, "Avvelenato, +2 dosi, e Spaventato per 2 turni"),
    ("Peli urticanti", "Insetto", "unica", 4, 40, "Accecato per 2 turni e Avvelenato, +1 dose"),
    ("Morso del giaguaro", "Notturno", "unica", 5, 80, "Ignora Guscio: il morso più forte tra i felini"),
    ("Occhi di lince", "Notturno", "unica", 5, 60, "Non manca mai e ignora Nascosto. Per 3 turni vedi anche le intenzioni del turno dopo"),
]
ATT = {a[0]: a for a in ATTACCHI}

QTE = {  # attacco -> quick time event (vedi Quick time event.md)
    "Picchiata": "🎯 Mirino", "Caduta del falco": "🎯 Mirino", "Balzo della tigre": "🎯 Mirino", "Artigli dal cielo": "🎯 Mirino",
    "Onda": "⭕ Cerchio", "Agguato": "⭕ Cerchio",
    "Germoglio": "👆 Raffica", "Assalto del branco": "👆 Raffica", "Sciame": "👆 Raffica", "Invasione": "👆 Raffica",
    "Carica del cinghiale": "🔋 Carica", "Carica in salita": "🔋 Carica", "Carica corazzata": "🔋 Carica", "Piena": "🔋 Carica",
    "Balzo": "➡️ Freccia", "Colpo basso": "➡️ Freccia", "Artigli nel buio": "➡️ Freccia",
    "Forza della natura": "🔀 Sequenza", "Ribaltone": "🔀 Sequenza", "Rotolo della morte": "🔀 Sequenza", "Ombra nera": "🔀 Sequenza",
    "Ragnatela": "✍️ Traccia", "Tempesta artica": "✍️ Traccia",
    "Mezzanotte": "🥁 Ritmo", "Re della savana": "🥁 Ritmo",
    "Arrampicata": "⚖️ Equilibrio", "Valanga": "⚖️ Equilibrio",
    "Stretta": "🤏 Morsa", "Abbraccio dell'orso": "🤏 Morsa", "Morso infetto": "🤏 Morsa",
    "Frana": "⛏️ Scava", "Rovistare": "⛏️ Scava",
    "Fiuto del sangue": "🔍 Punto debole", "Sonar": "🔍 Punto debole",
    "Onda dell'orca": "🔋 Carica", "Barrito": "🥁 Ritmo", "Furia del gorilla": "👆 Raffica",
    "Salto dal tetto": "🎯 Mirino", "Risata della iena": "🥁 Ritmo", "Ombra delle Ande": "⚖️ Equilibrio",
    "Artigli dell'arpia": "🎯 Mirino", "Pungiglione gigante": "➡️ Freccia", "Peli urticanti": "🔍 Punto debole",
    "Morso del giaguaro": "🤏 Morsa", "Occhi di lince": "🔍 Punto debole",
}

# ruolo statistico, Lv 1 (2 attacchi), Lv 25, Lv 50
KIT = {
    # Acqua
    "Germano reale": ("E", "Schizzo", "Spruzzo", "Onda", "Picchiata"),
    "Rana verde": ("V", "Schizzo", "Lingua appiccicosa", "Onda", "Risucchio"),
    "Carpa": ("R", "Schizzo", "Immersione", "Onda", "Risucchio"),
    "Trota": ("V", "Schizzo", "Spruzzo", "Corrente", "Onda"),
    "Nutria": ("R", "Rosicchio", "Spruzzo", "Onda", "Germoglio"),
    "Biscia d'acqua": ("V", "Morso", "Spruzzo", "Onda", "Risucchio"),
    "Rospo comune": ("R", "Schizzo", "Lingua appiccicosa", "Immersione", "Onda"),
    "Luccio": ("F", "Schizzo", "Corrente", "Onda", "Agguato"),
    "Cigno reale": ("R", "Schizzo", "Immersione", "Vento d'ali", "Onda"),
    "Tartaruga palustre": ("R", "Schizzo", "Chiudersi nel guscio", "Onda", "Risucchio"),
    "Gambero di fiume": ("R", "Pizzico", "Spruzzo", "Chiudersi nel guscio", "Onda"),
    "Salamandra pezzata": ("E", "Schizzo", "Spruzzo", "Immersione", "Onda"),
    "Lontra": ("V", "Schizzo", "Spruzzo", "Onda", "Piena"),
    "Delfino": ("V", "Schizzo", "Sonar", "Onda", "Piena"),
    "Pinguino imperatore": ("R", "Schizzo", "Immersione", "Risucchio", "Piena"),
    "Tricheco": ("R", "Testata", "Spruzzo", "Frana", "Piena"),
    "Coccodrillo del Nilo": ("F", "Morso", "Spruzzo", "Corrente", "Rotolo della morte"),
    "Squalo bianco": ("F", "Morso", "Corrente", "Onda", "Fiuto del sangue"),
    # Erba
    "Coniglio selvatico": ("V", "Rosicchio", "Mimetismo", "Balzo", "Germoglio"),
    "Lepre": ("V", "Rosicchio", "Balzo", "Ruminare", "Germoglio"),
    "Scoiattolo rosso": ("V", "Rosicchio", "Scippo", "Balzo", "Germoglio"),
    "Topo campagnolo": ("E", "Rosicchio", "Rovistare", "Germoglio", "Balzo"),
    "Lumaca": ("R", "Rosicchio", "Chiudersi nel guscio", "Lingua appiccicosa", "Germoglio"),
    "Donnola": ("V", "Morso", "Rovi", "Balzo", "Agguato"),
    "Capriolo": ("V", "Rosicchio", "Cornata", "Balzo", "Germoglio"),
    "Ghiro": ("R", "Rosicchio", "Ruminare", "Letargo", "Germoglio"),
    "Cinghiale": ("F", "Testata", "Ruminare", "Carica del cinghiale", "Carica in salita"),
    "Orbettino": ("E", "Morso", "Mimetismo", "Rovi", "Germoglio"),
    "Ramarro": ("V", "Morso", "Balzo", "Rovi", "Germoglio"),
    "Testuggine di Hermann": ("R", "Rosicchio", "Chiudersi nel guscio", "Radici", "Germoglio"),
    "Cervo": ("F", "Testata", "Cornata", "Carica del cinghiale", "Forza della natura"),
    "Vipera comune": ("F", "Morso", "Pungiglione", "Veleno in circolo", "Forza della natura"),
    "Armadillo": ("R", "Rosicchio", "Chiudersi nel guscio", "Radici", "Forza della natura"),
    "Giraffa": ("R", "Ruminare", "Cornata", "Carica del cinghiale", "Forza della natura"),
    "Cobra reale": ("F", "Pungiglione", "Verso nel buio", "Veleno in circolo", "Forza della natura"),
    "Leone": ("F", "Morso", "Verso nel buio", "Carica del cinghiale", "Re della savana"),
    "Tigre": ("V", "Morso", "Mimetismo", "Agguato", "Balzo della tigre"),
    "Rinoceronte": ("R", "Cornata", "Pelle dura", "Carica del cinghiale", "Carica corazzata"),
    # Urbano
    "Piccione": ("E", "Beccata", "Rovistare", "Polvere d'ali", "Colpo basso"),
    "Ratto": ("V", "Morso", "Rovistare", "Colpo basso", "Assalto del branco"),
    "Topolino": ("V", "Rosicchio", "Scippo", "Mimetismo", "Colpo basso"),
    "Gatto randagio": ("V", "Graffio", "Minaccia", "Agguato", "Colpo basso"),
    "Cornacchia grigia": ("E", "Beccata", "Scippo", "Polvere d'ali", "Colpo basso"),
    "Gabbiano reale": ("F", "Beccata", "Scippo", "Picchiata", "Assalto del branco"),
    "Cane randagio": ("F", "Graffio", "Minaccia", "Assalto del branco", "Colpo basso"),
    "Procione": ("E", "Graffio", "Rovistare", "Imitazione", "Ribaltone"),
    "Macaco": ("V", "Graffio", "Scippo", "Imitazione", "Ribaltone"),
    # Volante
    "Passero": ("V", "Beccata", "Richiamo", "Polvere d'ali", "Picchiata"),
    "Merlo": ("E", "Beccata", "Canto", "Polvere d'ali", "Picchiata"),
    "Pettirosso": ("V", "Beccata", "Richiamo", "Volo alto", "Picchiata"),
    "Gazza": ("E", "Beccata", "Scippo", "Imitazione", "Colpo basso"),
    "Airone cenerino": ("F", "Beccata", "Polvere d'ali", "Picchiata", "Agguato"),
    "Picchio verde": ("E", "Beccata", "Cornata", "Polvere d'ali", "Picchiata"),
    "Poiana": ("F", "Beccata", "Volo alto", "Picchiata", "Agguato"),
    "Martin pescatore": ("V", "Beccata", "Volo alto", "Picchiata", "Caduta del falco"),
    "Falco pellegrino": ("V", "Beccata", "Polvere d'ali", "Picchiata", "Caduta del falco"),
    "Ara (pappagallo)": ("E", "Beccata", "Canto", "Imitazione", "Caduta del falco"),
    # Insetto
    "Formica": ("R", "Pizzico", "Rovistare", "Pungiglione", "Sciame"),
    "Coccinella": ("R", "Pizzico", "Mimetismo", "Muta", "Sciame"),
    "Ape": ("V", "Pungiglione", "Canto", "Sciame", "Veleno in circolo"),
    "Cavolaia (farfalla)": ("V", "Pizzico", "Polvere d'ali", "Muta", "Sciame"),
    "Cavalletta": ("V", "Pizzico", "Balzo", "Mimetismo", "Sciame"),
    "Ragno crociato": ("E", "Pizzico", "Ragnatela", "Pungiglione", "Veleno in circolo"),
    "Zanzara tigre": ("V", "Pungiglione", "Mimetismo", "Risucchio", "Sciame"),
    "Vespa": ("F", "Pizzico", "Pungiglione", "Sciame", "Veleno in circolo"),
    "Libellula": ("V", "Pizzico", "Volo alto", "Picchiata", "Sciame"),
    "Lucciola": ("E", "Pizzico", "Polvere d'ali", "Mimetismo", "Sciame"),
    "Mantide religiosa": ("F", "Pizzico", "Mimetismo", "Agguato", "Sciame"),
    "Calabrone": ("F", "Pizzico", "Minaccia", "Pungiglione", "Sciame"),
    "Cervo volante": ("R", "Pizzico", "Chiudersi nel guscio", "Cornata", "Invasione"),
    "Scarabeo Ercole": ("R", "Cornata", "Chiudersi nel guscio", "Sciame", "Invasione"),
    # Notturno
    "Pipistrello nano": ("V", "Morso", "Sonar", "Ombra", "Agguato"),
    "Falena": ("E", "Pizzico", "Polvere d'ali", "Ombra", "Agguato"),
    "Geco": ("V", "Morso", "Ombra", "Lingua appiccicosa", "Agguato"),
    "Riccio": ("R", "Morso", "Aculei", "Ombra", "Artigli nel buio"),
    "Faina": ("V", "Morso", "Verso nel buio", "Agguato", "Artigli nel buio"),
    "Civetta": ("E", "Beccata", "Verso nel buio", "Ombra", "Artigli nel buio"),
    "Barbagianni": ("E", "Beccata", "Verso nel buio", "Agguato", "Picchiata"),
    "Tasso": ("R", "Morso", "Pelle dura", "Verso nel buio", "Artigli nel buio"),
    "Scorpione italiano": ("R", "Pizzico", "Pungiglione", "Ombra", "Veleno in circolo"),
    "Volpe rossa": ("V", "Morso", "Scippo", "Agguato", "Artigli nel buio"),
    "Istrice": ("R", "Morso", "Aculei", "Verso nel buio", "Artigli nel buio"),
    "Gufo reale": ("F", "Beccata", "Verso nel buio", "Artigli nel buio", "Mezzanotte"),
    "Sciacallo dorato": ("V", "Morso", "Minaccia", "Agguato", "Mezzanotte"),
    "Pantera nera": ("V", "Morso", "Ombra", "Agguato", "Ombra nera"),
    # Montagna
    "Lucertola muraiola": ("V", "Morso", "Arrampicata", "Carica in salita", "Frana"),
    "Saettone": ("V", "Morso", "Stretta", "Carica in salita", "Valanga"),
    "Gatto selvatico": ("V", "Graffio", "Arrampicata", "Agguato", "Valanga"),
    "Marmotta": ("R", "Rosicchio", "Pelle dura", "Letargo", "Valanga"),
    "Camoscio": ("V", "Cornata", "Arrampicata", "Carica in salita", "Valanga"),
    "Stambecco": ("F", "Testata", "Cornata", "Carica in salita", "Valanga"),
    "Gallo cedrone": ("E", "Beccata", "Minaccia", "Carica in salita", "Valanga"),
    "Ermellino": ("V", "Morso", "Mimetismo", "Agguato", "Valanga"),
    "Lepre variabile": ("V", "Rosicchio", "Mimetismo", "Balzo", "Valanga"),
    "Lupo": ("F", "Morso", "Minaccia", "Assalto del branco", "Valanga"),
    "Gufo delle nevi": ("E", "Beccata", "Ombra", "Artigli nel buio", "Valanga"),
    "Aquila reale": ("F", "Beccata", "Vento d'ali", "Picchiata", "Artigli dal cielo"),
    "Orso bruno": ("R", "Graffio", "Pelle dura", "Carica in salita", "Abbraccio dell'orso"),
    "Drago di Komodo": ("R", "Morso", "Pungiglione", "Agguato", "Morso infetto"),
    "Orso polare": ("R", "Graffio", "Pelle dura", "Frana", "Tempesta artica"),
    # mitici aggiunti
    "Orca": ("F", "Schizzo", "Corrente", "Onda", "Onda dell'orca"),
    "Elefante africano": ("R", "Testata", "Ruminare", "Carica del cinghiale", "Barrito"),
    "Gorilla": ("F", "Rosicchio", "Minaccia", "Carica del cinghiale", "Furia del gorilla"),
    "Leopardo": ("V", "Graffio", "Arrampicata", "Agguato", "Salto dal tetto"),
    "Iena maculata": ("F", "Morso", "Rovistare", "Assalto del branco", "Risata della iena"),
    "Condor delle Ande": ("E", "Beccata", "Volo alto", "Picchiata", "Ombra delle Ande"),
    "Aquila arpia": ("F", "Beccata", "Vento d'ali", "Picchiata", "Artigli dell'arpia"),
    "Calabrone gigante asiatico": ("F", "Pungiglione", "Minaccia", "Sciame", "Pungiglione gigante"),
    "Tarantola Golia": ("R", "Pizzico", "Ragnatela", "Veleno in circolo", "Peli urticanti"),
    "Giaguaro": ("F", "Morso", "Ombra", "Agguato", "Morso del giaguaro"),
    "Lince": ("V", "Morso", "Mimetismo", "Agguato", "Occhi di lince"),
}

LV10 = {  # attacco imparato al salto del livello 10
    # Acqua
    "Germano reale": "Immersione", "Rana verde": "Spruzzo", "Carpa": "Spruzzo", "Trota": "Balzo",
    "Nutria": "Immersione", "Biscia d'acqua": "Stretta", "Rospo comune": "Minaccia", "Luccio": "Immersione",
    "Cigno reale": "Minaccia", "Tartaruga palustre": "Spruzzo", "Gambero di fiume": "Immersione",
    "Salamandra pezzata": "Pungiglione", "Lontra": "Corrente", "Delfino": "Balzo", "Pinguino imperatore": "Spruzzo",
    "Tricheco": "Pelle dura", "Coccodrillo del Nilo": "Immersione", "Squalo bianco": "Agguato", "Orca": "Sonar",
    # Erba
    "Coniglio selvatico": "Ruminare", "Lepre": "Rovi", "Scoiattolo rosso": "Arrampicata",
    "Topo campagnolo": "Mimetismo", "Lumaca": "Ruminare", "Donnola": "Scippo", "Capriolo": "Ruminare",
    "Ghiro": "Arrampicata", "Cinghiale": "Minaccia", "Orbettino": "Muta", "Ramarro": "Arrampicata",
    "Testuggine di Hermann": "Ruminare", "Cervo": "Ruminare", "Vipera comune": "Mimetismo",
    "Armadillo": "Rovistare", "Giraffa": "Germoglio", "Cobra reale": "Morso", "Leone": "Balzo", "Tigre": "Balzo",
    "Rinoceronte": "Testata", "Elefante africano": "Spruzzo", "Gorilla": "Arrampicata",
    # Urbano
    "Piccione": "Volo alto", "Ratto": "Scippo", "Topolino": "Rovistare", "Gatto randagio": "Arrampicata",
    "Cornacchia grigia": "Imitazione", "Gabbiano reale": "Rovistare", "Cane randagio": "Morso",
    "Procione": "Scippo", "Macaco": "Arrampicata", "Leopardo": "Ombra", "Iena maculata": "Minaccia",
    # Volante
    "Passero": "Canto", "Merlo": "Volo alto", "Pettirosso": "Canto", "Gazza": "Volo alto",
    "Airone cenerino": "Volo alto", "Picchio verde": "Arrampicata", "Poiana": "Vento d'ali",
    "Martin pescatore": "Spruzzo", "Falco pellegrino": "Vento d'ali", "Ara (pappagallo)": "Polvere d'ali",
    "Condor delle Ande": "Vento d'ali", "Aquila arpia": "Volo alto",
    # Insetto
    "Formica": "Veleno in circolo", "Coccinella": "Chiudersi nel guscio", "Ape": "Pizzico",
    "Cavolaia (farfalla)": "Volo alto", "Cavalletta": "Canto", "Ragno crociato": "Agguato",
    "Zanzara tigre": "Volo alto", "Vespa": "Minaccia", "Libellula": "Agguato", "Lucciola": "Ombra",
    "Mantide religiosa": "Minaccia", "Calabrone": "Volo alto", "Cervo volante": "Arrampicata",
    "Scarabeo Ercole": "Pizzico", "Calabrone gigante asiatico": "Veleno in circolo", "Tarantola Golia": "Agguato",
    # Notturno
    "Pipistrello nano": "Volo alto", "Falena": "Mimetismo", "Geco": "Arrampicata", "Riccio": "Rovistare",
    "Faina": "Scippo", "Civetta": "Volo alto", "Barbagianni": "Ombra", "Tasso": "Rovistare",
    "Scorpione italiano": "Agguato", "Volpe rossa": "Ombra", "Istrice": "Rovistare", "Gufo reale": "Ombra",
    "Sciacallo dorato": "Rovistare", "Pantera nera": "Arrampicata", "Giaguaro": "Immersione", "Lince": "Balzo",
    # Montagna
    "Lucertola muraiola": "Mimetismo", "Saettone": "Arrampicata", "Gatto selvatico": "Minaccia",
    "Marmotta": "Rovistare", "Camoscio": "Testata", "Stambecco": "Pelle dura", "Gallo cedrone": "Canto",
    "Ermellino": "Balzo", "Lepre variabile": "Ruminare", "Lupo": "Verso nel buio", "Gufo delle nevi": "Volo alto",
    "Aquila reale": "Volo alto", "Orso bruno": "Letargo", "Drago di Komodo": "Pelle dura", "Orso polare": "Immersione",
}

RUOLO_STAT = {  # Vita, Attacco, Difesa, Velocità in %
    "E": ("Equilibrato", (25, 25, 25, 25)),
    "V": ("Veloce", (22, 27, 21, 30)),
    "F": ("Forte", (23, 37, 20, 20)),
    "R": ("Robusto", (33, 18, 34, 15)),
}
TOTALE = {"Comune": 240, "Non comune": 258, "Raro": 276, "Epico": 297,
          "Leggendario": 320, "Mitico": 400}


def statistiche(rarita, ruolo):
    tot = TOTALE[rarita]
    _, pct = RUOLO_STAT[ruolo]
    att, dif, vel = (round(tot * p / 100) for p in pct[1:])
    return tot - att - dif - vel, att, dif, vel


# --- leggi l'elenco animali ---
animali = []  # (num, nome, tipo, rarita)
tipo = None
for riga in (VAULT / "Gameplay" / "Elenco animali.md").read_text(encoding="utf-8").splitlines():
    m = re.match(r"^### \S+ (\w+)$", riga)
    if m:
        tipo = m.group(1)
        continue
    m = re.match(r"^\| (\d+) \| ([^|]+?) \| ([^|]+?) \| ([^|]+?) \|$", riga)
    if m and tipo in TIPI:
        animali.append((int(m.group(1)), m.group(2), tipo, m.group(3)))

# --- controlli ---
errori = []
if len(animali) != 111:
    errori.append(f"animali trovati: {len(animali)}")
nomi = {a[1] for a in animali}
for n in nomi - KIT.keys():
    errori.append(f"manca il kit di {n}")
for n in KIT.keys() - nomi:
    errori.append(f"kit senza animale: {n}")
uso = defaultdict(list)
for num, nome, tipo, rar in animali:
    if nome not in KIT:
        continue
    ruolo, a1, a2, a25, a50 = KIT[nome]
    a10 = LV10.get(nome)
    if a10 is None:
        errori.append(f"{nome}: manca l'attacco del Lv 10")
    elif a10 in ATT and (ATT[a10][2] in ("firma", "unica") or ATT[a10][3] > 2):
        errori.append(f"{nome}: al Lv 10 {a10} è una firma o costa più di 2")
    for a in (a1, a2, a10, a25, a50):
        if a not in ATT:
            errori.append(f"{nome}: attacco inesistente {a}")
        else:
            uso[a].append(nome)
    if len({a1, a2, a10, a25, a50}) != 5:
        errori.append(f"{nome}: attacchi ripetuti")
    if any(ATT[a][3] > 1 for a in (a1, a2) if a in ATT):
        errori.append(f"{nome}: attacco del Lv 1 che costa più di 1")
    r50 = ATT.get(a50, (0, 0, ""))[2]
    atteso = {"Comune": {"colpo"}, "Non comune": {"colpo"}, "Raro": {"firma"},
              "Epico": {"firma"}, "Leggendario": {"unica"}, "Mitico": {"unica"}}[rar]
    if r50 not in atteso:
        errori.append(f"{nome} ({rar}): al Lv 50 ha {a50} ({r50})")
non_usati = [a for a in ATT if a not in uso]
for a in QTE:
    if a not in ATT:
        errori.append(f"QTE su attacco inesistente: {a}")
if any(r == "base" for n, _, r, *_ in ATTACCHI if n in QTE):
    errori.append("QTE su un attacco base")
if non_usati:
    errori.append("attacchi non usati: " + ", ".join(non_usati))
if errori:
    print("ERRORI:\n" + "\n".join(errori))
    sys.exit(1)


def potenza(p):
    return "speciale" if p is None else ("—" if p == 0 else str(p))


# --- Attacchi.md ---
out = ["---", "tags: [animix, gameplay, lotte]", "---", "", "# Attacchi", "",
       "> [!info] Prima versione",
       f"> {len(ATTACCHI)} attacchi proposti da Claude. Costi, potenze ed effetti sono **da testare**. "
       "Lo stesso attacco può averlo più di un animale.", "",
       "Come funzionano Fiato, segni e combo è in [[Lotte]]. Chi ha quale attacco è in [[Schede animali]].", "",
       "## Ruoli", "",
       "| Ruolo | Fiato | A cosa serve |", "|---|---|---|",
       "| 🟢 Base | 0 | Attacco debole che si può usare sempre |",
       "| 🔵 Prepara | 1 | Mette un segno sull'avversario |",
       "| 🟡 Supporto | 0-2 | Difesa, cure, Fiato, cambi |",
       "| 🔴 Colpo | 1-3 | Attacco forte. Molti hanno una **Combo**: danno ×2,5 se il bersaglio ha quel segno |",
       "| ⭐ Firma | 5 | Il colpo più forte del tipo. Ce l'hanno rari ed epici. Dal livello 50 costa 1 Fiato in meno |",
       "| 🌟 Firma unica | 4-5 | Ne ha una sola ogni leggendario e ogni mitico |", "",
       "La potenza è quella che entra nella formula del danno in [[Lotte]]. \"—\" vuol dire che l'attacco non fa danno.", "",
       f"La colonna **QTE** dice quale quick time event fa partire l'attacco: ce l'hanno {len(QTE)} attacchi su {len(ATTACCHI)}. Come funzionano è in [[Quick time event]].", ""]
for t in TIPI:
    out += [f"## {EMOJI[t]} {t}", "",
            "| Attacco | Ruolo | Fiato | Potenza | Effetto | QTE | Chi lo impara |",
            "|---|---|---|---|---|---|---|"]
    for nome, tipo_a, ruolo, costo, pot, eff in ATTACCHI:
        if tipo_a == t:
            chi = ", ".join(uso[nome])
            out.append(f"| **{nome}** | {RUOLI[ruolo]} | {costo} | {potenza(pot)} | {eff or '—'} | {QTE.get(nome, '—')} | {chi} |")
    out.append("")
out += ["Vedi anche: [[Lotte]], [[Schede animali]], [[Quick time event]], [[Elenco animali]].", ""]
(VAULT / "Gameplay" / "Attacchi.md").write_text("\n".join(out), encoding="utf-8")

# --- Schede animali.md ---
out = ["---", "tags: [animix, gameplay, animali, lotte]", "---", "", "# Schede animali", "",
       "> [!info] Prima versione",
       f"> Statistiche e attacchi proposti da Claude per i {len(animali)} animali dell'[[Elenco animali]]. Tutti i numeri sono **da testare**.", "",
       "## Statistiche", "",
       "Ogni animale ha 4 statistiche: **Vita**, **Attacco**, **Difesa** e **Velocità**. I valori qui sotto sono i valori **base**: al livello 50 sono questi, più il 15% dei 3 salti ai livelli 10, 25 e 50 (vedi [[Animali e catture]]). "
       "Ai livelli più bassi sono più piccoli: la formula è in [[Lotte]]. I PV sono Vita × 2.", "",
       "La somma delle 4 statistiche dipende dalla rarità. Un comune ben allenato e usato bene può battere un raro.", "",
       "| Rarità | Somma |", "|---|---|"]
out += [f"| {r} | {v} |" for r, v in TOTALE.items()]
out += ["", "Come si divide la somma dipende dal **ruolo** dell'animale:", "",
        "| Ruolo | Vita | Attacco | Difesa | Velocità |", "|---|---|---|---|---|"]
for nome_r, pct in RUOLO_STAT.values():
    out.append(f"| {nome_r} | {pct[0]}% | {pct[1]}% | {pct[2]}% | {pct[3]}% |")
out += ["", "## Attacchi", "",
        "Ogni animale ha **5 attacchi**, tutti **da subito**. Ai salti dei livelli **10**, **25** e **50** gli attacchi "
        "non cambiano ma si **potenziano** (vedi [[Animali e catture]]). Cosa fa ogni attacco è in [[Attacchi]].", "",
        "| Livello | Cosa succede agli attacchi |", "|---|---|",
        "| 1-9 | Normali |", "| 10 | Potenza ×1,1 |",
        "| 25 | Potenza ×1,2, e i segni che mettono durano 1 turno in più |",
        "| 50 | Potenza ×1,3, segni +1 turno, e le firme costano 1 Fiato in meno |", "",
        "I 5 attacchi di ogni animale, nell'ordine della tabella:", "",
        "1. e 2. **Due attacchi leggeri** che costano 0 o 1 Fiato, così l'animale può sempre agire.",
        "3. **Un attacco leggero** (al massimo 2 Fiato) che difende o prepara, legato a cosa fa l'animale: la lontra trascina con la Corrente, lo scoiattolo si arrampica, l'elefante spruzza acqua con la proboscide.",
        "4. Di solito **un colpo** con combo, o un attacco che apre nuove combo.",
        "5. **Il più forte:** un colpo per comuni e non comuni, la ⭐ firma del tipo per rari ed epici, la 🌟 firma unica per leggendari e mitici.", "",
        "Alcuni animali hanno attacchi di un altro tipo: per esempio il delfino usa il Sonar e il picchio verde la Cornata.", ""]
for t in TIPI:
    out += [f"## {EMOJI[t]} {t}", "",
            "| # | Animale | Rarità | Ruolo | Vita | Att | Dif | Vel | Attacchi |",
            "|---|---|---|---|---|---|---|---|---|"]
    for num, nome, tipo, rar in animali:
        if tipo != t:
            continue
        ruolo, a1, a2, a25, a50 = KIT[nome]
        v, a, d, s = statistiche(rar, ruolo)
        out.append(f"| {num} | {nome} | {rar} | {RUOLO_STAT[ruolo][0]} | {v} | {a} | {d} | {s} | {a1}, {a2}, {LV10[nome]}, {a25}, {a50} |")
    out.append("")
out += ["Vedi anche: [[Lotte]], [[Attacchi]], [[Elenco animali]].", ""]
(VAULT / "Gameplay" / "Schede animali.md").write_text("\n".join(out), encoding="utf-8")

# --- riepilogo ---
print(f"animali: {len(animali)}, attacchi: {len(ATTACCHI)}, con QTE: {len(QTE)}")
for ruolo in RUOLI:
    print(ruolo, sum(1 for a in ATTACCHI if a[2] == ruolo))
print("più usati:", sorted(((len(v), k) for k, v in uso.items()), reverse=True)[:8])
print("usati da 1 solo:", sorted(k for k, v in uso.items() if len(v) == 1))
kits = defaultdict(list)
for n, k in KIT.items():
    kits[tuple(sorted(k[1:] + (LV10[n],)))].append(n)
print("kit identici:", [v for v in kits.values() if len(v) > 1])
