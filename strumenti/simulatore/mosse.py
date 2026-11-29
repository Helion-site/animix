"""Come funziona ogni attacco, in forma leggibile dal simulatore.

Costo, potenza, tipo e QTE li legge da Attacchi.md. Qui c'è solo l'effetto,
riscritto dalla colonna "Effetto" della stessa nota.

Chiavi:
  segni        segni messi sul bersaglio: [(segno, turni o dosi)]
  pos          segni positivi messi su di sé
  combo        danno ×2 se il bersaglio ha quel segno (che poi sparisce)
  primo        agisce sempre per primo
  ignora       segni positivi del bersaglio da ignorare
  cura         cura subito questa parte dei PV
  cura_turni   (parte dei PV, turni) a fine turno
  risucchio    cura questa parte del danno fatto
  rinculo      chi attacca perde questa parte dei suoi PV
  fiato / ruba Fiato guadagnato / rubato
  togli_pos    toglie i segni positivi del bersaglio
  forza_cambio il bersaglio esce (Corrente)
  richiamo     cambia animale: chi entra è anche Carico
  letargo      salta il turno dopo
  prepara      si prepara un turno, poi colpisce
  pulisci      toglie i propri segni negativi
  via_impigliato toglie Impigliato da sé
  sotto_meta   danno ×2 se il bersaglio ha meno di metà PV
  se_impigliato danno ×2 se il bersaglio è già Impigliato
  per_dose     potenza in più per ogni dose di veleno sul bersaglio
  imita, ribalta, sonar, aculei, carico_prima, non_manca, fiato_se_ko
"""

SPEC = {
    # ---------- Acqua ----------
    "Schizzo": {},
    "Spruzzo": {"segni": [("Bagnato", 4)]},
    "Lingua appiccicosa": {"segni": [("Impigliato", 2)]},
    "Corrente": {"forza_cambio": True},
    "Immersione": {"pos": ["Nascosto"]},
    "Chiudersi nel guscio": {"pos": ["Guscio"], "cura": 0.10},
    "Onda": {"combo": "Stordito"},
    "Risucchio": {"risucchio": 0.5},
    "Piena": {"segni": [("Bagnato", 4)]},
    "Rotolo della morte": {"segni": [("Impigliato", 2)], "se_impigliato": True},
    "Fiuto del sangue": {"sotto_meta": True, "fiato_se_ko": 3},
    "Onda dell'orca": {"segni": [("Bagnato", 4)], "togli_pos": True},
    # ---------- Erba ----------
    "Rosicchio": {},
    "Rovi": {"segni": [("Impigliato", 2)]},
    "Ruminare": {"cura": 0.20},
    "Radici": {"cura_turni": (0.10, 3)},
    "Balzo": {"primo": True},
    "Germoglio": {"combo": "Bagnato"},
    "Carica del cinghiale": {"rinculo": 0.10},
    "Forza della natura": {"ignora": {"Guscio", "Nascosto"}},
    "Re della savana": {"segni": [("Spaventato", 2)], "pos": ["Carico"]},
    "Balzo della tigre": {"primo": True, "ignora": {"Nascosto"}},
    "Carica corazzata": {"ignora": {"Guscio"}, "pos": ["Guscio"]},
    "Barrito": {"segni": [("Spaventato", 2), ("Stordito", 1)]},
    "Furia del gorilla": {"carico_prima": True},
    # ---------- Urbano ----------
    "Graffio": {},
    "Minaccia": {"segni": [("Spaventato", 2)]},
    "Scippo": {"ruba": 1},
    "Rovistare": {"fiato": 2},
    "Colpo basso": {"combo": "Accecato"},
    "Assalto del branco": {"combo": "Spaventato"},
    "Imitazione": {"imita": True},
    "Ribaltone": {"ribalta": True},
    "Salto dal tetto": {"primo": True, "combo": "Accecato"},
    "Risata della iena": {"segni": [("Spaventato", 2)], "ruba": 2},
    # ---------- Volante ----------
    "Beccata": {},
    "Polvere d'ali": {"segni": [("Accecato", 2)]},
    "Vento d'ali": {"togli_pos": True},
    "Volo alto": {"pos": ["Nascosto"]},
    "Canto": {"pos": ["Carico"]},
    "Richiamo": {"richiamo": True},
    "Picchiata": {"combo": "Impigliato"},
    "Caduta del falco": {"primo": True},
    "Ombra delle Ande": {"segni": [("Accecato", 2)], "pos": ["Nascosto"]},
    "Artigli dell'arpia": {"ignora": {"Guscio", "Nascosto"}, "segni": [("Impigliato", 2)]},
    # ---------- Insetto ----------
    "Pizzico": {},
    "Pungiglione": {"segni": [("Avvelenato", 1)]},
    "Ragnatela": {"segni": [("Impigliato", 3)]},
    "Mimetismo": {"pos": ["Nascosto"]},
    "Muta": {"pulisci": True, "cura": 0.20},
    "Sciame": {"combo": "Stordito"},
    "Veleno in circolo": {"per_dose": 20},
    "Invasione": {"segni": [("Avvelenato", 2)]},
    "Pungiglione gigante": {"segni": [("Avvelenato", 2), ("Spaventato", 2)]},
    "Peli urticanti": {"segni": [("Accecato", 2), ("Avvelenato", 1)]},
    # ---------- Notturno ----------
    "Morso": {},
    "Verso nel buio": {"segni": [("Spaventato", 2)]},
    "Sonar": {"sonar": True},
    "Ombra": {"pos": ["Nascosto"]},
    "Aculei": {"pos": ["Guscio"], "aculei": True},
    "Agguato": {"combo": "Accecato"},
    "Artigli nel buio": {"combo": "Impigliato"},
    "Mezzanotte": {"sotto_meta": True},
    "Ombra nera": {"pos": ["Nascosto"]},
    "Morso del giaguaro": {"ignora": {"Guscio"}},
    "Occhi di lince": {"non_manca": True, "ignora": {"Nascosto"}},
    # ---------- Montagna ----------
    "Testata": {},
    "Cornata": {"segni": [("Stordito", 1)]},
    "Stretta": {"segni": [("Impigliato", 2)]},
    "Arrampicata": {"pos": ["Carico"], "via_impigliato": True},
    "Pelle dura": {"pos": ["Guscio"]},
    "Letargo": {"cura": 0.40, "letargo": True},
    "Carica in salita": {"combo": "Spaventato"},
    "Frana": {"combo": "Bagnato"},
    "Valanga": {"prepara": True},
    "Artigli dal cielo": {"combo": "Impigliato"},
    "Abbraccio dell'orso": {"segni": [("Impigliato", 2), ("Stordito", 1)]},
    "Morso infetto": {"segni": [("Avvelenato", 3)]},
    "Tempesta artica": {"prepara": True, "segni": [("Bagnato", 4), ("Stordito", 1)]},
}
