"""Esporta animali, attacchi e tipi dal vault al codice del gioco.

Uso: python esporta_gioco.py
Scrive gioco/regole/src/main/kotlin/animix/regole/Dati.kt. Rilancialo ogni volta che cambi
Schede animali, Attacchi o Elenco animali (e prima rigenera le schede con genera_schede.py).
"""
import re
import sys
from pathlib import Path

QUI = Path(__file__).resolve().parent
sys.path.insert(0, str(QUI / "simulatore"))
from dati import leggi  # noqa: E402
from mosse import SPEC  # noqa: E402

VAULT = QUI.parent / "Animix Vault"
USCITA = QUI.parent / "gioco" / "regole" / "src" / "main" / "kotlin" / "animix" / "regole" / "Dati.kt"

TIPO = {"Acqua": "ACQUA", "Erba": "ERBA", "Urbano": "URBANO", "Volante": "VOLANTE",
        "Insetto": "INSETTO", "Notturno": "NOTTURNO", "Montagna": "MONTAGNA"}
RARITA = {"Comune": "COMUNE", "Non comune": "NON_COMUNE", "Raro": "RARO", "Epico": "EPICO",
          "Leggendario": "LEGGENDARIO", "Mitico": "MITICO"}
RUOLO = {"base": "BASE", "prepara": "PREPARA", "supporto": "SUPPORTO", "colpo": "COLPO",
         "firma": "FIRMA", "unica": "UNICA"}
SEGNO = {"Bagnato": "BAGNATO", "Impigliato": "IMPIGLIATO", "Spaventato": "SPAVENTATO",
         "Stordito": "STORDITO", "Accecato": "ACCECATO", "Avvelenato": "AVVELENATO"}
POS = {"Guscio": "GUSCIO", "Carico": "CARICO", "Nascosto": "NASCOSTO"}
BOOL = {"primo": "primo", "togli_pos": "togliPos", "forza_cambio": "forzaCambio", "richiamo": "richiamo",
        "letargo": "letargo", "prepara": "prepara", "pulisci": "pulisci", "via_impigliato": "viaImpigliato",
        "sotto_meta": "sottoMeta", "se_impigliato": "seImpigliato", "imita": "imita", "ribalta": "ribalta",
        "sonar": "sonar", "aculei": "aculei", "carico_prima": "caricoPrima", "non_manca": "nonManca"}


def s(t):
    return '"' + t.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


def effetto(sp):
    parti = []
    for k, v in sp.items():
        if k == "segni":
            parti.append("segni = listOf(" + ", ".join(f"Segno.{SEGNO[a]} to {n}" for a, n in v) + ")")
        elif k == "pos":
            parti.append("pos = setOf(" + ", ".join(f"Positivo.{POS[p]}" for p in v) + ")")
        elif k == "ignora":
            parti.append("ignora = setOf(" + ", ".join(f"Positivo.{POS[p]}" for p in sorted(v)) + ")")
        elif k == "combo":
            parti.append(f"combo = Segno.{SEGNO[v]}")
        elif k in ("cura", "risucchio", "rinculo"):
            parti.append(f"{k} = {float(v)}")
        elif k == "cura_turni":
            parti.append(f"curaTurni = {float(v[0])} to {v[1]}")
        elif k in ("fiato", "ruba"):
            parti.append(f"{k} = {v}")
        elif k == "per_dose":
            parti.append(f"perDose = {v}")
        elif k == "fiato_se_ko":
            parti.append(f"fiatoSeKo = {v}")
        elif k in BOOL:
            parti.append(f"{BOOL[k]} = true")
        else:
            raise ValueError(f"chiave sconosciuta {k}")
    return "Effetto(" + ", ".join(parti) + ")"


def habitat():
    dove = {}
    for riga in (VAULT / "Gameplay" / "Elenco animali.md").read_text(encoding="utf-8").splitlines():
        m = re.match(r"^\| (\d+) \| ([^|]+?) \| ([^|]+?) \| ([^|]+?) \|$", riga)
        if m:
            dove[m.group(2)] = m.group(4)
    return dove


def main():
    animali, attacchi, forte = leggi(VAULT)
    dove = habitat()
    righe = ["// GENERATO da strumenti/esporta_gioco.py a partire dal vault: non modificare a mano.",
             "package animix.regole", "",
             "internal val ATTACCHI_GENERATI: List<Attacco> = listOf("]
    for a in attacchi.values():
        pot = "null" if a.potenza is None else str(a.potenza)
        qte = "null" if a.qte is None else s(a.qte.split(" ", 1)[1] if " " in a.qte else a.qte)
        righe.append(f"    Attacco({s(a.nome)}, Tipo.{TIPO[a.tipo]}, Ruolo.{RUOLO[a.ruolo]}, {a.fiato}, {pot}, "
                     f"{effetto(SPEC[a.nome])}, {qte}, {s(a.effetto)}),")
    righe += [")", "", "internal val SPECIE_GENERATE: List<Specie> = listOf("]
    for x in animali:
        nomi = ", ".join(s(n) for _, n in x.attacchi)
        righe.append(f"    Specie({x.num}, {s(x.nome)}, Tipo.{TIPO[x.tipo]}, Rarita.{RARITA[x.rarita]}, {s(x.ruolo)}, "
                     f"{x.vita}, {x.att}, {x.dif}, {x.vel}, listOf({nomi}), {s(dove.get(x.nome, ''))}),")
    righe += [")", "", "internal val FORTE_GENERATO: Map<Tipo, Tipo> = mapOf("]
    righe += [f"    Tipo.{TIPO[a]} to Tipo.{TIPO[b]}," for a, b in forte.items()]
    righe += [")", ""]
    USCITA.write_text("\n".join(righe), encoding="utf-8")
    print(f"{len(attacchi)} attacchi e {len(animali)} animali scritti in {USCITA}")


if __name__ == "__main__":
    main()
