"""Legge animali, attacchi e tipi dalle note del vault di Animix."""
import re
from dataclasses import dataclass
from pathlib import Path

TIPI = ["Acqua", "Erba", "Urbano", "Volante", "Insetto", "Notturno", "Montagna"]
RARITA = ["Comune", "Non comune", "Raro", "Epico", "Leggendario", "Mitico"]
RUOLI = {"Base": "base", "Prepara": "prepara", "Supporto": "supporto",
         "Colpo": "colpo", "Firma": "firma", "Firma unica": "unica"}
VAULT_PREDEFINITO = Path(__file__).resolve().parents[2] / "Animix Vault"


@dataclass(frozen=True)
class Attacco:
    nome: str
    tipo: str
    ruolo: str
    fiato: int
    potenza: int | None  # None = speciale (Imitazione), 0 = nessun danno
    effetto: str
    qte: str | None


@dataclass(frozen=True)
class Animale:
    num: int
    nome: str
    tipo: str
    rarita: str
    ruolo: str
    vita: int
    att: int
    dif: int
    vel: int
    attacchi: tuple  # ((livello, nome attacco), ...)

    def attacchi_al(self, livello):
        return [n for lv, n in self.attacchi if lv <= livello]


def _celle(riga):
    return [c.strip() for c in riga.strip().strip("|").split("|")]


def _tipo_sezione(riga):
    m = re.match(r"^##+ \S+ (\w+)$", riga)
    return m.group(1) if m and m.group(1) in TIPI else None


def leggi(vault=VAULT_PREDEFINITO):
    """Restituisce (animali, attacchi, forte) letti dalle note.

    forte[tipo] = il tipo contro cui `tipo` fa danno doppio.
    """
    vault = Path(vault)

    attacchi, tipo = {}, None
    for riga in (vault / "Gameplay" / "Attacchi.md").read_text(encoding="utf-8").splitlines():
        if riga.startswith("## "):
            tipo = _tipo_sezione(riga)
            continue
        if tipo and riga.startswith("| **"):
            c = _celle(riga)
            pot = None if c[3] == "speciale" else (0 if c[3] == "—" else int(c[3]))
            attacchi[c[0].strip("*")] = Attacco(
                c[0].strip("*"), tipo, RUOLI[c[1].split(" ", 1)[1]], int(c[2]), pot, c[4],
                None if c[5] == "—" else c[5])

    animali, tipo = [], None
    for riga in (vault / "Gameplay" / "Schede animali.md").read_text(encoding="utf-8").splitlines():
        if riga.startswith("## "):
            tipo = _tipo_sezione(riga)
            continue
        if tipo and re.match(r"^\| \d+ \|", riga):
            c = _celle(riga)
            if len(c) >= 12:  # vecchio formato: colonne Lv 1, Lv 10, Lv 25, Lv 50
                lista = [(1, n.strip()) for n in c[8].split(",")]
                lista += [(10, c[9]), (25, c[10]), (50, c[11])]
            else:  # una colonna con i 5 attacchi, tutti da subito
                lista = [(1, n.strip()) for n in c[8].split(",")]
            animali.append(Animale(int(c[0]), c[1], tipo, c[2], c[3],
                                   int(c[4]), int(c[5]), int(c[6]), int(c[7]), tuple(lista)))

    forte = {}
    for riga in (vault / "Gameplay" / "Elenco animali.md").read_text(encoding="utf-8").splitlines():
        if riga.startswith("| ") and not riga.startswith("| Tipo"):
            c = _celle(riga)
            if len(c) >= 3:
                a, b = c[0].split(" ")[-1], c[1].split(" ")[-1]
                if a in TIPI and b in TIPI:
                    forte[a] = b

    errori = []
    for a in animali:
        for _, n in a.attacchi:
            if n not in attacchi:
                errori.append(f"{a.nome}: attacco sconosciuto {n}")
    if len(forte) != len(TIPI):
        errori.append(f"tabella dei tipi incompleta: {forte}")
    if errori:
        raise ValueError("Dati del vault non validi:\n" + "\n".join(errori))
    return animali, attacchi, forte
