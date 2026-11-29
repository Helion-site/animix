"""Applica al vault le correzioni provate con il simulatore (una volta sola).

Uso: python applica_correzioni.py
Controlla tutte le sostituzioni prima di scrivere: se una non trova il testo, non scrive niente.
"""
import re
import sys
from pathlib import Path

V = Path(__file__).resolve().parent.parent / "Animix Vault"
files, errori = {}, []


def carica(rel):
    if rel not in files:
        raw = (V / rel).read_bytes().decode("utf-8")
        files[rel] = [raw.replace("\r\n", "\n"), "\r\n" in raw]
    return files[rel]


def rep(rel, vecchio, nuovo):
    f = carica(rel)
    n = f[0].count(vecchio)
    if n != 1:
        errori.append(f"{rel}: trovato {n} volte: {vecchio[:70]!r}")
        return
    f[0] = f[0].replace(vecchio, nuovo)


def riga(rel, inizio_regex, nuova):
    f = carica(rel)
    m = list(re.finditer(inizio_regex, f[0], re.M))
    if len(m) != 1:
        errori.append(f"{rel}: riga trovata {len(m)} volte: {inizio_regex!r}")
        return
    f[0] = f[0][:m[0].start()] + nuova + f[0][m[0].end():]


SOPRA = {"Comune": "da 3 sotto a 1 sopra", "Non comune": "da 0 a 4 sopra", "Raro": "da 5 a 10 sopra"}

# ---- tipi ×1,5 / ×0,75 ----
E = "Gameplay/Elenco animali.md"
rep(E, "> [!tip] Proposta: danni\n> - Attacco contro un tipo **debole**: danno **×2**.\n> - Attacco contro un tipo che è **forte contro di te**: danno **×0,5**.",
    "> [!info] Danni\n> - Attacco contro un tipo **debole**: danno **×1,5**.\n> - Attacco contro un tipo che è **forte contro di te**: danno **×0,75**.")
riga(E, r"^\| Comune +\| Sulla mappa, spesso +\|[^\n]*$", "| Comune      | Sulla mappa, spesso                                 | 35     | da 3 sotto a 1 sopra |")
riga(E, r"^\| Non comune +\| Sulla mappa +\|[^\n]*$", "| Non comune  | Sulla mappa                                         | 27     | da 0 a 4 sopra |")
riga(E, r"^\| Raro +\| Sulla mappa, con probabilità[^\n]*$", "| Raro        | Sulla mappa, con probabilità di apparire bassissima | 18     | da 5 a 10 sopra |")
rep(E, "| Rarità      | Dove si trova                                       | Quanti | LV apparizione |",
    "| Rarità      | Dove si trova                                       | Quanti | Livello rispetto alla tua squadra |")
rep(E, "- **Tutti gli animali sono sulla mappa**:",
    "- Il livello dei selvatici **segue la tua squadra**: si parte dalla media dei livelli dei tuoi animali, fino al 50. Vedi [[Animali e catture]].\n- **Tutti gli animali sono sulla mappa**:")

L = "Gameplay/Lotte.md"
rep(L, "| 🔴 Colpo | 1-3 | Frana: fa danno doppio se l'avversario è Bagnato |", "| 🔴 Colpo | 1-3 | Frana: fa danno ×2,5 se l'avversario è Bagnato |")
rep(L, "Un attacco con **Combo** fa **danno ×2** se il bersaglio ha il segno giusto", "Un attacco con **Combo** fa **danno ×2,5** se il bersaglio ha il segno giusto")
rep(L, "Spruzzo rende Bagnato, Frana fa ×2.", "Spruzzo rende Bagnato, Frana fa ×2,5.")
rep(L, "Cornata stordisce, Sciame fa ×2.", "Cornata stordisce, Sciame fa ×2,5.")
rep(L, "Polvere d'ali acceca, Agguato fa ×2.", "Polvere d'ali acceca, Agguato fa ×2,5.")
rep(L, "×2 perché Erba batte Acqua, ×2 per la combo con Bagnato. **Danno ×4**", "×1,5 perché Erba batte Acqua, ×2,5 per la combo con Bagnato. **Danno ×3,75**")
rep(L, "Tipo: ×2 se è forte contro il bersaglio, ×0,5 se è debole", "Tipo: ×1,5 se è forte contro il bersaglio, ×0,75 se è debole")
rep(L, ">   - Combo ×2, Carico ×1,5, Guscio ×0,5.", ">   - Combo ×2,5, Carico ×1,5, Guscio ×0,5.")
rep(L, "Un colpo con combo fa circa 70 danni: ne bastano 2.", "Un colpo con combo fa circa 90 danni: ne bastano 2.")
rep(L, "- Risultati: **Perfetto** ×1,2, **Buono** ×1, **Mancato** ×0,8.", "- Risultati: **Perfetto** ×1,1, **Buono** ×1, **Mancato** ×0,9.")

rep("Gameplay/Missioni giornaliere.md", "contro il tipo avversario (danno ×2)", "contro il tipo avversario (danno ×1,5)")

# ---- QTE ×1,1 / ×0,9 ----
Q = "Gameplay/Quick time event.md"
rep(Q, "| ✨ **Perfetto** | Danno ×1,2 |", "| ✨ **Perfetto** | Danno ×1,1 |")
rep(Q, "| 💨 **Mancato** | Danno ×0,8 |", "| 💨 **Mancato** | Danno ×0,9 |")
rep(Q, "con 🏃 Veloce il Perfetto vale **×1,25** e con ⚡ Velocissimo **×1,3**, invece di ×1,2.",
    "con 🏃 Veloce il Perfetto vale **×1,15** e con ⚡ Velocissimo **×1,2**, invece di ×1,1.")

# ---- stanchezza ed energia ----
P = "Gameplay/Palestre.md"
rep(P, "- **Più un difensore è stanco, più le sue statistiche calano**, in percentuale.",
    "- **Più un difensore è stanco, più calano il suo Attacco e la sua Velocità**, in percentuale. Vita e Difesa restano uguali.")
rep(P, "> - L'**energia** va da 100% a 0% e scende del **5% ogni ora**.",
    "> - L'**energia** va da 100% a 0% e scende del **2,5% ogni ora**: da piena a zero in 40 ore.")
rep(P, "> - Le statistiche valgono **30% + 7/10 dell'energia**: a energia piena sono al 100%, a energia zero al 30%.",
    "> - **Attacco e Velocità** valgono **30% + 7/10 dell'energia**: a energia piena sono al 100%, a energia zero al 30%. Vita e Difesa non calano.")

C = "Economia/Economia dei coin.md"
rep(C, "> | Cibo, 2 difensori × 15 | −30 |\n> | Cure | −10 |\n> | **Netto** | **+40** |\n>\n> Circa 4 pull ogni 5 giorni.",
    "> | Cibo, 2 difensori × 9 | −18 |\n> | Cure | −10 |\n> | **Netto** | **+52** |\n>\n> Circa un pull al giorno.")
rep(C, "> | Cibo, 6 difensori × 15 | −90 |\n> | Cure | −10 |\n> | **Netto** | **+80** |\n>\n> Circa 8 pull ogni 5 giorni.",
    "> | Cibo, 6 difensori × 9 | −54 |\n> | Cure | −10 |\n> | **Netto** | **+116** |\n>\n> Circa 2 pull al giorno.")
rep(C, "> **Solo la palestra di casa, 2 difensori:**",
    "> Un difensore perde il 60% di energia al giorno, quindi mangia circa 0,6 porzioni del suo cibo: 9 coin al giorno.\n>\n> **Solo la palestra di casa, 2 difensori:**")

# ---- selvatici al livello della squadra ----
A = "Gameplay/Animali e catture.md"
rep(A, "- Il livello del selvatico dipende dalla **rarità**:\n  - gli animali **base** sono bassi, intorno al **livello 10**;\n  - i **rari** sono vicini al **livello massimo** e appaiono **di rado**:",
    "- Il livello del selvatico **segue la tua squadra**: si parte dalla media dei livelli dei tuoi animali e si aggiunge qualcosa in base alla rarità. Così chi inizia trova sempre avversari alla sua portata:\n"
    "  - i **comuni** sono da 3 livelli sotto a 1 livello sopra;\n"
    "  - i **non comuni** da 0 a 4 livelli sopra;\n"
    "  - i **rari** da 5 a 10 livelli sopra, e appaiono **di rado**:")
rep(A, "> | Comune | 5-15 | 65 |", "> | Comune | da 3 sotto a 1 sopra la squadra | 65 |")
rep(A, "> | Non comune | 20-30 | 30 |", "> | Non comune | da 0 a 4 sopra | 30 |")
rep(A, "> | Raro | 40-50 | 4 |", "> | Raro | da 5 a 10 sopra | 4 |")
rep(A, "> Crocchette, fischietto e ciotola piena fanno apparire più spesso i rari.",
    "> Nessun selvatico supera il livello 50. Crocchette, fischietto e ciotola piena fanno apparire più spesso i rari.")

T = "Tabelle/Probabilità.md"
rep(T, "| Rarità | Su 100 incontri | Livello | Quanti animali |", "| Rarità | Su 100 incontri | Livello rispetto alla tua squadra | Quanti animali |")
rep(T, "| Comune | 65 | 5-15 | 35 |", "| Comune | 65 | da 3 sotto a 1 sopra | 35 |")
rep(T, "| Non comune | 30 | 20-30 | 27 |", "| Non comune | 30 | da 0 a 4 sopra | 27 |")
rep(T, "| Raro | 4 | 40-50 | 18 |", "| Raro | 4 | da 5 a 10 sopra | 18 |")
rep(T, "- **Cattura:** se vinci la lotta, l'animale è tuo. Sempre.",
    "- Il livello parte dalla **media dei livelli della tua squadra**, e non supera mai il 50.\n- **Cattura:** se vinci la lotta, l'animale è tuo. Sempre.")

N = "Tabelle/Numeri di gioco.md"
rep(N, "| Tipo forte contro il bersaglio | Danno ×2 |", "| Tipo forte contro il bersaglio | Danno ×1,5 |")
rep(N, "| Tipo debole contro il bersaglio | Danno ×0,5 |", "| Tipo debole contro il bersaglio | Danno ×0,75 |")
rep(N, "| Combo | Danno ×2 |", "| Combo | Danno ×2,5 |")
rep(N, "| QTE Perfetto / Buono / Mancato | ×1,2 / ×1 / ×0,8 |", "| QTE Perfetto / Buono / Mancato | ×1,1 / ×1 / ×0,9 |")
rep(N, "| Energia | −5% ogni ora |", "| Energia | −2,5% ogni ora |")
rep(N, "| Statistiche di un difensore | 30% + 7/10 dell'energia |", "| Attacco e Velocità di un difensore | 30% + 7/10 dell'energia (Vita e Difesa non calano) |")
rep(N, "| Veloce | 20% | 27% | 15% | 38% |", "| Veloce | 22% | 27% | 21% | 30% |")

# ---- consigli sui tipi nelle scuole, con il cerchio dei tipi ----
rep("Mondo/Zanon.md", "Contro di lui funzionano i **Notturni** e gli animali di **Montagna**, che fanno danno doppio. Meglio non portare Volanti o Erba, perché l'Urbano è forte contro di loro.",
    "Contro di lui funzionano i **Notturni**, che gli fanno danno ×1,5. Meglio non portare Volanti, perché l'Urbano è forte contro di loro.")
M = "Mondo/Malignani.md"
rep(M, "- contro **cornacchia e ratto** funzionano i **Notturni** (o la Montagna);", "- contro **cornacchia e ratto** funzionano i **Notturni**;")
rep(M, "- contro la **formica** funzionano i **Volanti** (o l'Acqua).", "- contro la **formica** funzionano i **Volanti**.")
rep(M, "Attenzione a usarli contro l'avversario giusto: la formica è forte contro i Notturni e gli Urbani sono forti contro i Volanti.",
    "Attenzione a usarli contro l'avversario giusto: gli Urbani sono forti contro i Volanti, quindi l'uccello va usato solo contro la formica.")

# ---- Domande aperte ----
D = "Domande aperte.md"
rep(D, "→ Più è stanco, più le sue statistiche calano in percentuale", "→ Più è stanco, più le sue statistiche calano in percentuale (poi: calano solo Attacco e Velocità)")
rep(D, "- [x] Energia dei difensori → −5% all'ora", "- [x] Energia dei difensori → −5% all'ora, poi −2,5% dopo le prove del simulatore")
rep(D, "- [ ] Controllare i numeri delle tabelle → [[Prezzi]], [[Probabilità]], [[Numeri di gioco]]",
    "- [ ] Controllare i numeri delle tabelle → [[Prezzi]], [[Probabilità]], [[Numeri di gioco]]\n"
    "- [x] Correzioni provate con il simulatore → applicate: tipi ×1,5 e ×0,75, combo ×2,5, QTE ×1,1 e ×0,9, stanchezza solo su "
    "Attacco e Velocità, energia −2,5% all'ora, selvatici al livello della squadra, ruolo Veloce 22/27/21/30. Vedi [[Prova correzioni]] e [[Bilanciamento]]")

if errori:
    print("NIENTE SCRITTO. Errori:\n" + "\n".join(errori))
    sys.exit(1)
for rel, (testo, crlf) in files.items():
    (V / rel).write_bytes((testo.replace("\n", "\r\n") if crlf else testo).encode("utf-8"))
print("aggiornate:", ", ".join(files))
