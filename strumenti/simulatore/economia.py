"""Conti dell'economia: palestre, profili di giocatore, pull."""
import math
from regole import R

RARITA = ["Comune", "Non comune", "Raro", "Epico", "Leggendario", "Mitico"]


def manutenzione_difensore():
    """Coin al giorno per tenere un difensore sempre al 100% di energia."""
    perdita = R.ENERGIA_ORA * 24
    return [
        ("Cibo del tipo giusto", perdita / R.CIBO_GIUSTO * R.PREZZO_CIBO),
        ("Cibo di un altro tipo", perdita / R.CIBO_ALTRO * R.PREZZO_CIBO),
        ("Snack premium", perdita / R.SNACK * R.PREZZO_SNACK),
        ("Miele e cibo del tipo giusto", R.PREZZO_MIELE + perdita * R.MIELE_RIDUZIONE / R.CIBO_GIUSTO * R.PREZZO_CIBO),
    ]


def resa_palestra(difensori, costo_difensore):
    entrata = min(R.TETTO, difensori * R.STIPENDIO_ORA * 24)
    spesa = difensori * costo_difensore
    ore_tetto = R.TETTO / (difensori * R.STIPENDIO_ORA)
    return entrata, spesa, entrata - spesa, ore_tetto


PROFILI = [
    # nome, palestre, difensori per palestra, missioni (coin), cure, trasporti al giorno
    ("Tranquillo", 1, 1, 20, 10, R.BUS),
    ("Medio", 2, 2, R.MISSIONI_GIORNO, 15, R.ABB_BUS / 5),
    ("Attivo", 4, 2, R.MISSIONI_GIORNO, 20, R.ABB_BUS / 5 + R.ABB_TRENO / 5),
]
# 2 tranquilli + 3 medi + 2 attivi = 2 + 6 + 8 = 16 palestre, tutte quelle del gioco
GRUPPO = {"Tranquillo": 2, "Medio": 3, "Attivo": 2}


def profili(costo_difensore):
    righe = []
    for nome, pal, dif, missioni, cure, trasporti in PROFILI:
        entrate = pal * min(R.TETTO, dif * R.STIPENDIO_ORA * 24) + missioni
        uscite = pal * dif * costo_difensore + cure + trasporti
        netto = entrate - uscite
        righe.append({"nome": nome, "palestre": pal, "difensori": dif, "entrate": entrate,
                      "uscite": uscite, "netto": netto})
    return righe


def pull_per_trovare(p, quota):
    """Pull necessari per avere almeno un animale con probabilità `quota`."""
    return math.ceil(math.log(1 - quota) / math.log(1 - p))


def gruppo(righe):
    per_nome = {r["nome"]: r for r in righe}
    entrate = sum(per_nome[n]["entrate"] * q for n, q in GRUPPO.items())
    netto = sum(per_nome[n]["netto"] * q for n, q in GRUPPO.items())
    pull_settimana = max(0, netto) * 7 / R.PREZZO_PULL
    attesi = {r: pull_settimana * R.PULL[r] for r in RARITA}
    return entrate, netto, pull_settimana, attesi
