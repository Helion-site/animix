"""Numeri delle regole, copiati dalle note Tabelle/ del vault.

Se cambi un numero nelle tabelle, cambialo anche qui.
Le voci segnate IPOTESI non sono nelle note: servono solo al simulatore.
"""


class R:
    # ---- Lotte (Tabelle/Numeri di gioco, Lotte) ----
    FIATO_INIZIO = 2
    FIATO_TURNO = 1
    FIATO_MAX = 6
    PV_PER_VITA = 2
    SALTI = {10: 1.05, 25: 1.10, 50: 1.15}
    FORTE = 1.25
    DEBOLE = 0.8
    COMBO = 2.5
    CARICO = 1.5
    GUSCIO = 0.5
    BAGNATO_VEL = 0.75
    SPAVENTATO_ATT = 0.75
    ACCECATO_SBAGLIA = 0.30
    NASCOSTO_MANCA = 0.50
    VELENO_DOSE = 0.04
    VELENO_MAX = 3
    ACULEI = 0.05
    MAX_TURNI = 60  # IPOTESI: dopo 60 turni la lotta è pari
    STANCHEZZA_SU = ("att", "vel")  # statistiche che calano con la stanchezza
    # True: gli attacchi si sbloccano ai livelli 1, 10, 25 e 50. False: si hanno tutti da subito.
    SBLOCCO = False
    # Potenziamento degli attacchi ai salti: {livello: {"potenza": molt, "turni": +turni dei segni, "sconto_firme": -Fiato}}
    POTENZIAMENTO = {10: {"potenza": 1.1}, 25: {"potenza": 1.2, "turni": 1},
                     50: {"potenza": 1.3, "turni": 1, "sconto_firme": 1}}

    # ---- Statistiche (Tabelle/Numeri di gioco, Schede animali) ----
    # Servono solo per provare statistiche diverse: di base il simulatore usa quelle scritte nelle Schede.
    SOMME = {"Comune": 240, "Non comune": 258, "Raro": 276, "Epico": 297, "Leggendario": 320, "Mitico": 400}
    RUOLI_STAT = {"Equilibrato": (25, 25, 25, 25), "Veloce": (22, 27, 21, 30),
                  "Forte": (23, 37, 20, 20), "Robusto": (33, 18, 34, 15)}

    # ---- Quick time event ----
    QTE = {"Perfetto": 1.1, "Buono": 1.0, "Mancato": 0.9}
    # NPC (nota Lotte): mossa migliore il 40% delle volte al livello 1, +2,5% per livello, sempre dal 25
    NPC_BASE = 0.40
    NPC_PER_LIVELLO = 0.025
    QTE_IA_BASE = 0.25          # Perfetto al livello 1
    QTE_IA_PER_LIVELLO = 0.015  # +1,5% per livello
    QTE_RITMI = [(39, "Lento"), (79, "Normale"), (119, "Veloce"), (10 ** 9, "Velocissimo")]
    # IPOTESI: come va un giocatore medio (Perfetto, Buono, Mancato) per ritmo
    QTE_UMANO = {"Lento": (0.60, 0.30, 0.10), "Normale": (0.45, 0.40, 0.15),
                 "Veloce": (0.35, 0.40, 0.25), "Velocissimo": (0.25, 0.40, 0.35)}

    # ---- Incontri (Tabelle/Probabilità) ----
    INCONTRI = {"Comune": 65, "Non comune": 30, "Raro": 4, "Epico": 0.7, "Leggendario": 0.25, "Mitico": 0.05}
    LIVELLO_SELVATICO = {"Comune": (5, 15), "Non comune": (20, 30), "Raro": (40, 50),
                         "Epico": (50, 50), "Leggendario": (50, 50), "Mitico": (50, 50)}
    LIVELLO_PRIMO_ANIMALE = 5
    # Livello dei selvatici rispetto alla media della squadra (da, a), fino a 50. None = usa LIVELLO_SELVATICO
    SELVATICI_RELATIVI = {"Comune": (-3, 1), "Non comune": (0, 4), "Raro": (5, 10),
                          "Epico": (50, 50), "Leggendario": (50, 50), "Mitico": (50, 50)}

    # ---- Esperienza (Tabelle/Numeri di gioco, Esperienza) ----
    XP_PER_LIVELLO = 10  # dal livello L al L+1 servono L × 10
    XP_PER_LIVELLO_ALLENATORE = 20  # gli allenatori il doppio
    MOLT_RARITA = {"Comune": 1, "Non comune": 2, "Raro": 4, "Epico": 8, "Leggendario": 16, "Mitico": 32}
    XP_DOPPIONE = {"Comune": 50, "Non comune": 120, "Raro": 300, "Epico": 800, "Leggendario": 2000, "Mitico": 5000}

    # ---- Pull e uova (Tabelle/Prezzi, Tabelle/Probabilità) ----
    PREZZO_PULL = 50
    PULL = {"Comune": 0.76, "Non comune": 0.20, "Raro": 0.03, "Epico": 0.007, "Leggendario": 0.0025, "Mitico": 0.0005}

    # ---- Palestre (Tabelle/Numeri di gioco, Palestre) ----
    STIPENDIO_ORA = 4  # 1 coin ogni 15 minuti per difensore
    TETTO = 50
    MAX_DIFENSORI = 3
    ENERGIA_ORA = 0.025
    PALESTRE = 16

    # ---- Prezzi (Tabelle/Prezzi) ----
    CIBO_GIUSTO = 1.0   # energia ricaricata dal cibo del tipo giusto
    CIBO_ALTRO = 0.5
    SNACK = 1.0
    MIELE_RIDUZIONE = 0.5
    PREZZO_CIBO = 15
    PREZZO_SNACK = 20
    PREZZO_MIELE = 15
    PREZZO_BRODO = 10
    BUS = 2
    ABB_BUS = 15
    TRENO = 10
    ABB_TRENO = 30
    MISSIONI_GIORNO = 30
    TRAGUARDI = {"Uovo": 300, "Libro delle abilità": 500, "Voliera": 200, "Arena leggendaria (5.000)": 5000}
