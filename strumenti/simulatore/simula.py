"""Simulatore di bilanciamento di Animix.

Uso:  python simula.py            (scrive Tabelle/Bilanciamento.md nel vault)
      python simula.py --prova    (prova le correzioni: Tabelle/Prova correzioni.md)
      python simula.py --veloce   (meno lotte, per una prova)
"""
import argparse
import datetime
from dataclasses import replace
import random
import statistics as st
import time
from collections import defaultdict
from itertools import permutations
from pathlib import Path

from dati import RARITA, TIPI, VAULT_PREDEFINITO, leggi
from economia import (GRUPPO, gruppo, manutenzione_difensore, profili, pull_per_trovare,
                      resa_palestra)
from lotta import IAEsperta, IANpc, IASpam, IAStrategica, combatti, qte_fisso, qte_ia, qte_umano
from regole import R


def pct(x):
    return f"{x * 100:.0f}%"


def num(x, dec=0):
    s = f"{x:,.{dec}f}".replace(",", "X").replace(".", ",").replace("X", ".")
    return s


def tabella(intestazione, righe):
    out = ["| " + " | ".join(intestazione) + " |", "|" + "---|" * len(intestazione)]
    out += ["| " + " | ".join(str(c) for c in r) + " |" for r in righe]
    return "\n".join(out)


def ricalcola(animali):
    """Rifà le statistiche da somme e ruoli di regole.py, come genera_schede.py."""
    nuovi = []
    for a in animali:
        tot, pct_r = R.SOMME[a.rarita], R.RUOLI_STAT[a.ruolo]
        att, dif, vel = (round(tot * p / 100) for p in pct_r[1:])
        nuovi.append(replace(a, vita=tot - att - dif - vel, att=att, dif=dif, vel=vel))
    return nuovi


class Simulatore:
    def __init__(self, vault, semi, scala, rifai_statistiche=False):
        self.animali, self.attacchi, self.forte = leggi(vault)
        if rifai_statistiche:
            self.animali = ricalcola(self.animali)
        self.rng = random.Random(semi)
        self.scala = scala
        self.per_rarita = {r: [a for a in self.animali if a.rarita == r] for r in RARITA}
        self.problemi = []
        self.m = {}  # numeri chiave, per confrontare prima e dopo

    def lotta(self, a, b, **kw):
        return combatti(a, b, self.attacchi, self.forte, self.rng, **kw)[0]

    def squadra(self, rarita=None, n=3):
        pool = self.animali if rarita is None else [x for r in ([rarita] if isinstance(rarita, str) else rarita)
                                                     for x in self.per_rarita[r]]
        return self.rng.sample(pool, n)

    # ------------------------------------------------------------------ lotte

    def tutti_contro_tutti(self, ripetizioni):
        risultati = defaultdict(list)
        coppie = defaultdict(list)
        uso = {}
        for a, b in permutations(self.animali, 2):
            for _ in range(ripetizioni):
                r = combatti([a], [b], self.attacchi, self.forte, self.rng)[0]
                risultati[a.nome].append(r)
                coppie[(a.nome, b.nome)].append(r)
        self.vittorie = {n: st.mean(v) for n, v in risultati.items()}
        self.coppie = {k: st.mean(v) for k, v in coppie.items()}
        self.uso = uso

    def sezione_rarita(self):
        per_nome = {a.nome: a for a in self.animali}
        matrice = defaultdict(list)
        for (na, nb), r in self.coppie.items():
            matrice[(per_nome[na].rarita, per_nome[nb].rarita)].append(r)
        righe = []
        for ra in RARITA:
            righe.append([f"**{ra}**"] + [pct(st.mean(matrice[(ra, rb)])) for rb in RARITA])
        com_raro = st.mean(matrice[("Comune", "Raro")])
        self.m["comune_raro_1v1"] = com_raro
        if com_raro < 0.15:
            self.problemi.append(f"Al livello 50 un comune batte un raro solo il **{pct(com_raro)}** delle volte in 1 contro 1: "
                                 "la nota Schede animali dice che un comune usato bene può battere un raro.")
        for r1, r2 in zip(RARITA, RARITA[1:]):
            if st.mean(matrice[(r2, r1)]) < 0.5:
                self.problemi.append(f"I **{r2.lower()}** perdono contro i **{r1.lower()}** "
                                     f"({pct(st.mean(matrice[(r2, r1)]))} di vittorie): la rarità più alta dovrebbe vincere.")
        testo = ["### Rarità contro rarità", "",
                 "Ogni animale contro ogni altro, 1 contro 1, tutti al livello 50. "
                 "La riga dice quante volte vince la rarità della riga contro quella della colonna.", "",
                 tabella(["Rarità"] + RARITA, righe)]
        medie = []
        for r in RARITA:
            vals = [self.vittorie[a.nome] for a in self.per_rarita[r]]
            medie.append([r, pct(st.mean(vals)), pct(min(vals)), pct(max(vals))])
        testo += ["", "Vittorie contro tutti gli altri animali, per rarità:", "",
                  tabella(["Rarità", "Media", "Il più debole", "Il più forte"], medie)]
        return "\n".join(testo)

    def sezione_animali(self):
        righe_fuori = []
        for r in RARITA:
            gruppo_r = self.per_rarita[r]
            media = st.mean(self.vittorie[a.nome] for a in gruppo_r)
            for a in gruppo_r:
                diff = self.vittorie[a.nome] - media
                if abs(diff) >= 0.15:
                    righe_fuori.append([a.nome, r, a.tipo, a.ruolo, pct(self.vittorie[a.nome]), pct(media),
                                        ("più forte" if diff > 0 else "più debole")])
        righe_fuori.sort(key=lambda x: (RARITA.index(x[1]), x[6]))
        self.m["fuori_misura"] = len(righe_fuori)
        testo = ["### Animali fuori misura", "",
                 "Animali che vincono almeno 15 punti in più o in meno della media della loro rarità.", ""]
        if righe_fuori:
            testo.append(tabella(["Animale", "Rarità", "Tipo", "Ruolo", "Vittorie", "Media rarità", ""], righe_fuori))
            self.problemi.append(f"**{len(righe_fuori)} animali** sono molto più forti o più deboli degli altri della stessa rarità "
                                 "(vedi Animali fuori misura).")
        else:
            testo.append("Nessuno: dentro ogni rarità gli animali sono abbastanza alla pari.")
        top = sorted(self.animali, key=lambda a: -self.vittorie[a.nome])
        testo += ["", "I 10 più forti e i 10 più deboli in assoluto:", "",
                  tabella(["Più forti", "Vittorie", "Più deboli", "Vittorie"],
                          [[f"{a.nome} ({a.rarita.lower()})", pct(self.vittorie[a.nome]),
                            f"{b.nome} ({b.rarita.lower()})", pct(self.vittorie[b.nome])]
                           for a, b in zip(top[:10], reversed(top[-10:]))])]
        return "\n".join(testo)

    def sezione_tipi_ruoli(self):
        per_nome = {a.nome: a for a in self.animali}
        rel = defaultdict(list)
        ruoli = defaultdict(list)
        for (na, nb), r in self.coppie.items():
            a, b = per_nome[na], per_nome[nb]
            if a.rarita != b.rarita:
                continue
            if self.forte[a.tipo] == b.tipo:
                rel["Con il tipo forte"].append(r)
            elif self.forte[b.tipo] == a.tipo:
                rel["Con il tipo debole"].append(r)
            else:
                rel["Tipi neutri"].append(r)
            ruoli[a.ruolo].append(r)
        vantaggio = st.mean(rel["Con il tipo forte"])
        self.m["tipo_forte"] = vantaggio
        if vantaggio < 0.6:
            self.problemi.append(f"Il vantaggio di tipo pesa poco: con il tipo forte si vince solo il {pct(vantaggio)}.")
        if vantaggio > 0.85:
            self.problemi.append(f"Il vantaggio di tipo pesa molto: in 1 contro 1 tra animali della stessa rarità, con il tipo forte "
                                 f"si vince il **{pct(vantaggio)}** delle volte.")
        tipi_media = []
        for t in TIPI:
            vals = [self.vittorie[a.nome] for a in self.animali if a.tipo == t]
            tipi_media.append([t, len(vals), pct(st.mean(vals))])
        ruoli_r = [[r, pct(st.mean(v))] for r, v in sorted(ruoli.items())]
        bassi = [r for r, v in ruoli.items() if st.mean(v) < 0.42]
        self.m.update({f"ruolo_{r}": st.mean(v) for r, v in ruoli.items()})
        alti = [r for r, v in ruoli.items() if st.mean(v) > 0.58]
        if bassi or alti:
            self.problemi.append("I ruoli non sono alla pari: "
                                 + ", ".join(f"**{r}** {pct(st.mean(ruoli[r]))}" for r in alti + bassi)
                                 + " di vittorie contro animali della stessa rarità.")
        return "\n".join([
            "### Tipi e ruoli", "",
            "Solo lotte tra animali della **stessa rarità**, al livello 50.", "",
            tabella(["Situazione", "Vittorie"], [[k, pct(st.mean(v))] for k, v in rel.items()]), "",
            tabella(["Tipo", "Animali", "Vittorie contro tutti"], tipi_media), "",
            tabella(["Ruolo", "Vittorie contro la stessa rarità"], ruoli_r)])

    def sezione_attacchi(self, n):
        uso = {}
        for _ in range(n):
            combatti(self.squadra(), self.squadra(), self.attacchi, self.forte, self.rng, statistiche=uso)
        # quante volte un attacco poteva essere usato: quanti animali lo conoscono al livello 50
        usi = {k: v[0] for k, v in uso.items()}
        tot = sum(usi.values())
        piu = sorted(usi.items(), key=lambda x: -x[1])[:10]
        mai = sorted(k for k in self.attacchi if usi.get(k, 0) == 0)
        poco = sorted(k for k in self.attacchi if 0 < usi.get(k, 0) < tot * 0.0005)
        testo = ["### Attacchi usati dall'IA", "",
                 f"Quante volte il buon giocatore ha usato ogni attacco in {num(n)} lotte 3 contro 3 tra squadre a caso, al livello 50.", "",
                 tabella(["Più usati", "Usi", "Quota"], [[n, num(u), pct(u / tot)] for n, u in piu])]
        if mai:
            testo += ["", "**Mai usati:** " + ", ".join(mai) + "."]
            self.problemi.append(f"L'IA non usa mai **{len(mai)} attacchi**: " + ", ".join(mai)
                                 + ". O sono deboli, o l'IA non sa quando usarli.")
        if poco:
            testo += ["", "**Quasi mai usati:** " + ", ".join(poco) + "."]
        return "\n".join(testo)

    def strategia_contro_spam(self, n):
        righe = []
        for lv in (10, 25, 50):
            valori = []
            for ia in (IAEsperta, IANpc):
                ris = []
                for _ in range(n):
                    sq = self.squadra()
                    ris.append(self.lotta(sq, sq, livello_a=lv, livello_b=lv, ia_a=ia(), ia_b=IASpam()))
                    ris.append(1 - self.lotta(sq, sq, livello_a=lv, livello_b=lv, ia_a=IASpam(), ia_b=ia()))
                valori.append(st.mean(ris))
            righe.append([f"Livello {lv}", pct(valori[0]), pct(valori[1])])
            self.m[f"strategia_{lv}"], self.m[f"nota_{lv}"] = valori
            self.strategia = valori[0]
            if valori[0] < 0.6:
                self.problemi.append(f"Al livello {lv} anche un buon giocatore batte chi usa sempre l'attacco più forte solo il "
                                     f"**{pct(valori[0])}** delle volte: a quel livello la strategia conta poco.")
            if valori[1] < 0.5:
                if lv >= 25:
                    self.problemi.append(f"Al livello {lv} gli NPC perdono contro chi usa sempre l'attacco più forte "
                                         f"(**{pct(valori[1])}**): NPC e difensori sarebbero troppo facili.")
        return "\n".join(["### Strategia contro attacco più forte", "",
                          "Due squadre **identiche** da 3. Una gioca d'astuzia, l'altra usa sempre l'attacco che fa più danno subito.", "",
                          "- **Buon giocatore:** l'IA del simulatore, che dà un valore a ogni scelta guardando un turno avanti "
                          "(combo, firme, difesa, cambi, Fiato).",
                          "- **NPC:** le regole della nota [[Lotte]]: la mossa migliore dal livello 25 in su, più errori sotto.", "",
                          tabella(["Livello", "Vince il buon giocatore", "Vincono gli NPC"], righe)])

    def squadre_rarita(self, n):
        sfide = [("Comune", "Non comune"), ("Comune", "Raro"), ("Non comune", "Raro"), ("Raro", "Epico"),
                 ("Epico", "Leggendario"), ("Leggendario", "Mitico")]
        righe = []
        for basso, alto in sfide:
            v = st.mean(self.lotta(self.squadra(basso), self.squadra(alto)) for _ in range(n))
            righe.append([f"3 {basso.lower()} contro 3 {alto.lower()}", pct(v)])
        extra = [
            ["3 comuni al livello 50 contro 3 rari NPC al livello 20, che a volte sbagliano",
             pct(st.mean(self.lotta(self.squadra("Comune"), self.squadra("Raro"), livello_b=20, ia_b=IANpc()) for _ in range(n)))],
            ["3 comuni al livello 50 contro 3 rari al livello 40",
             pct(st.mean(self.lotta(self.squadra("Comune"), self.squadra("Raro"), livello_b=40) for _ in range(n)))],
            ["3 comuni al livello 50 contro 3 rari al livello 30",
             pct(st.mean(self.lotta(self.squadra("Comune"), self.squadra("Raro"), livello_b=30) for _ in range(n)))],
        ]
        piu_bassa = min(float(r[1].rstrip("%")) for r in righe) / 100
        self.m["rarita_vicine_min"] = piu_bassa
        if piu_bassa < 0.15:
            self.problemi.append(f"Tra squadre di rarità vicine la più debole a volte vince solo il **{pct(piu_bassa)}**: "
                                 "il salto di statistiche tra una rarità e l'altra pesa molto.")
        return "\n".join(["### Squadre di rarità diverse", "",
                          "3 contro 3 al livello 50, animali scelti a caso, tutti e due buoni giocatori.", "",
                          tabella(["Sfida", "Vince la squadra più debole"], righe), "",
                          "Cosa serve a dei comuni per battere dei rari:", "",
                          tabella(["Sfida", "Vincono i comuni"], extra)])

    def peso_qte(self, n):
        perf = st.mean(self.lotta(s, s, qte_a=qte_fisso("Perfetto"), qte_b=qte_fisso("Mancato"))
                       for s in (self.squadra() for _ in range(n)))
        umano = st.mean(self.lotta(s, s, qte_a=qte_umano, qte_b=qte_ia)
                        for s in (self.squadra() for _ in range(n)))
        self.m["qte"], self.m["qte_umano"] = perf, umano
        if perf > getattr(self, "strategia", 1):
            self.problemi.append(f"I QTE pesano più della strategia: chi fa sempre Perfetto batte chi sbaglia sempre il **{pct(perf)}** "
                                 f"delle volte, mentre un buon giocatore batte chi usa sempre l'attacco più forte il {pct(self.strategia)}.")
        return "\n".join([
            "### Quanto pesano i QTE", "",
            tabella(["Sfida, squadre identiche al livello 50", "Vince la prima"], [
                ["Sempre Perfetto contro sempre Mancato", pct(perf)],
                ["Giocatore medio contro difensori del livello 50 guidati dal gioco", pct(umano)]]), "",
            "Il \"giocatore medio\" è un'ipotesi del simulatore: fa Perfetto dal 60% (QTE lenti) al 25% (velocissimi)."])

    def difensori_stanchi(self, n):
        nomi = {"vita": "Vita", "att": "Attacco", "dif": "Difesa", "vel": "Velocità"}
        calano = ", ".join(nomi[x] for x in R.STANCHEZZA_SU)
        righe = []
        for ore in (0, 4, 8, 12, 24):
            en = max(0.0, 1 - ore * R.ENERGIA_ORA)
            v = st.mean(self.lotta(s, s, energia_b=en) for s in (self.squadra() for _ in range(n)))
            righe.append([ore, pct(en), pct(0.3 + 0.7 * en), pct(v)])
            self.m[f"stanco_{ore}h"] = v
            if ore == 8 and v > 0.75:
                self.problemi.append(f"Dopo **8 ore** senza mangiare (una notte) un difensore perde il **{pct(v)}** delle lotte "
                                     f"contro una squadra uguale ma in forma. Con la stanchezza calano: {calano}.")
        return "\n".join(["### Difensori stanchi", "",
                          f"Squadre identiche al livello 50: chi attacca è in forma, i difensori non mangiano da qualche ora. "
                          f"L'energia scende del {num(R.ENERGIA_ORA * 100, 1)}% all'ora e con la stanchezza calano: {calano}.", "",
                          tabella(["Ore senza mangiare", "Energia", "Statistiche che calano", "Vince chi attacca"], righe), "",
                          "Attenzione: tra squadre identiche anche un piccolo svantaggio fa perdere quasi sempre. "
                          "Per confronto, vedi Livelli e salti qui sotto."])

    def salti(self, n):
        righe = []
        for basso, alto in ((9, 10), (24, 25), (49, 50), (40, 50)):
            v = st.mean(self.lotta(s, s, livello_a=basso, livello_b=alto) for s in (self.squadra() for _ in range(n)))
            righe.append([f"Livello {basso} contro livello {alto}", pct(v)])
        return "\n".join(["### Livelli e salti", "",
                          "Squadre identiche: quanto conta un livello in più, soprattutto quando c'è un salto (10, 25, 50).", "",
                          tabella(["Sfida", "Vince il livello più basso"], righe)])

    # ------------------------------------------------------------ esperienza

    def esperienza(self, n):
        livelli = [5, 10, 15, 20, 25, 30, 35, 40, 45]
        rarita_pesi = [R.INCONTRI[r] for r in RARITA]
        quanti = {r: len(self.per_rarita[r]) for r in RARITA}
        tab, xp_lotta, xp_dop = [], {}, {}
        for L in livelli:
            vinte, xp_tot, dop_tot = defaultdict(list), 0, 0
            for _ in range(n):
                r = self.rng.choices(RARITA, rarita_pesi)[0]
                selv = self.rng.choice(self.per_rarita[r])
                if R.SELVATICI_RELATIVI:
                    da, a = R.SELVATICI_RELATIVI[r]
                    lv_s = min(50, max(1, L + self.rng.randint(da, a)))
                else:
                    lv_s = self.rng.randint(*R.LIVELLO_SELVATICO[r])
                mia = self.squadra(["Comune", "Non comune"])
                ris, sq = combatti(mia, [selv], self.attacchi, self.forte, self.rng, livello_a=L, livello_b=lv_s,
                                   qte_a=qte_umano, qte_b=qte_ia)
                vinte[r].append(ris == 1)
                if ris == 1:
                    xp_tot += lv_s * R.MOLT_RARITA[r] * len(sq.entrati) / 3
                    # doppione della stessa specie di uno dei miei: ipotesi caccia in una zona con 1/4 delle specie
                    p_specie = 1 / max(1, quanti[r] / 4)
                    if r in ("Comune", "Non comune"):
                        dop_tot += p_specie * R.XP_DOPPIONE[r]
            xp_lotta[L], xp_dop[L] = xp_tot / n, dop_tot / n
            tot_v = sum(sum(v) for v in vinte.values()) / n
            def q(r):
                return pct(st.mean(vinte[r])) if len(vinte[r]) >= 10 else "—"
            tab.append([L, pct(tot_v), q("Comune"), q("Non comune"), q("Raro"),
                        num(xp_lotta[L], 1), num(L * R.XP_PER_LIVELLO / max(xp_lotta[L], 0.01), 0)])
        vittorie_5 = float(tab[0][1].rstrip("%")) / 100
        self.m["vittorie_lv5"] = vittorie_5
        if vittorie_5 < 0.5:
            self.problemi.append(f"Al livello 5, quello del primo animale, si vince solo il **{pct(vittorie_5)}** delle lotte contro i "
                                 f"selvatici: i non comuni sono il 30% degli incontri e sono molto più forti di una squadra al livello 5. "
                                 f"E qui la squadra ha già 3 animali, mentre all'inizio se ne ha uno solo.")

        def giorni(lotte, con_doppioni, obiettivo):
            L, xp, g = R.LIVELLO_PRIMO_ANIMALE, 0.0, 0
            while L < obiettivo and g < 2000:
                g += 1
                base = max(l for l in livelli if l <= L)
                xp += lotte * (xp_lotta[base] + (xp_dop[base] if con_doppioni else 0))
                while L < obiettivo and xp >= L * R.XP_PER_LIVELLO:
                    xp -= L * R.XP_PER_LIVELLO
                    L += 1
            return g if L >= obiettivo else None

        righe_g = []
        for lotte in (10, 25):
            for dop in (False, True):
                righe_g.append([f"{lotte} lotte al giorno" + (", con i doppioni" if dop else "")]
                               + [num(giorni(lotte, dop, o)) if giorni(lotte, dop, o) else "mai" for o in (10, 25, 50)])
        g50 = giorni(10, False, 50)
        self.m["giorni_50"], self.m["giorni_50_doppioni"] = g50, giorni(10, True, 50)
        if g50 is None or g50 > 120:
            self.problemi.append(f"Con 10 lotte al giorno servono **{g50 or 'troppi'} giorni** per portare un animale al livello 50.")
        if g50 is not None and g50 < 20:
            self.problemi.append(f"Con 10 lotte al giorno bastano **{g50} giorni** per il livello 50: forse troppo veloce.")
        return "\n".join([
            "## Esperienza", "",
            "Lotte contro selvatici: la mia squadra di 3 comuni e non comuni, tutti allo stesso livello, contro un selvatico "
            "scelto con le probabilità degli incontri. QTE: giocatore medio contro gioco.", "",
            tabella(["Livello della squadra", "Vittorie", "contro comuni", "contro non comuni", "contro rari",
                     "Esperienza a lotta per animale", "Lotte per salire di livello"], tab), "",
            "Giorni per portare un animale dal livello 5 (il primo animale) a 10, 25 e 50:", "",
            tabella(["Ritmo", "Livello 10", "Livello 25", "Livello 50"], righe_g), "",
            "\"Con i doppioni\" vuol dire che unisce anche i doppioni della **stessa specie** che cattura. "
            "Ipotesi: si caccia in una zona con circa un quarto delle specie di ogni rarità."])

    # --------------------------------------------------------------- economia

    def economia(self):
        man = manutenzione_difensore()
        costo = min(c for _, c in man)
        testo = ["## Economia", "", "### Mantenere un difensore", "",
                 "L'energia scende del 5% all'ora, cioè del 120% al giorno. Quanto costa tenere un difensore sempre in forma:", "",
                 tabella(["Come", "Coin al giorno"], [[n, num(c)] for n, c in man])]
        righe = []
        for d in range(1, R.MAX_DIFENSORI + 1):
            e, s, netto, ore = resa_palestra(d, costo)
            self.m[f"cibo_{d}"] = s / e
            righe.append([d, num(e), num(s), num(netto), pct(s / e), num(ore, 1)])
            if s / e > 0.5:
                self.problemi.append(f"Con **{d} difensori** il cibo costa il {pct(s / e)} di quello che rende la palestra "
                                     f"(netto {num(netto)} coin al giorno). La nota Palestre consiglia al massimo il 40-50%.")
        testo += ["", "Una palestra, con il cibo del tipo giusto:", "",
                  tabella(["Difensori", "Entrate", "Cibo", "Netto", "Cibo / entrate", "Ore per il tetto"], righe)]

        pr = profili(costo)
        righe_p = []
        for p in pr:
            netto = p["netto"]
            giorni = [num(c / netto) if netto > 0 else "mai" for c in R.TRAGUARDI.values()]
            righe_p.append([p["nome"], p["palestre"], p["difensori"], num(p["entrate"]), num(p["uscite"]), num(netto),
                            num(max(0, netto) * 7 / R.PREZZO_PULL, 1)] + giorni)
        testo += ["", "### Giocatori tipo", "",
                  "Al giorno, con il cibo del tipo giusto per tutti i difensori. Entrate: palestre e missioni. "
                  "Uscite: cibo, cure e trasporti.", "",
                  tabella(["Giocatore", "Palestre", "Difensori a palestra", "Entrate", "Uscite", "Netto", "Pull a settimana"]
                          + [f"Giorni per: {k}" for k in R.TRAGUARDI], righe_p)]

        entrate, netto, pull_sett, attesi = gruppo(pr)
        self.m["pull_settimana"] = pull_sett
        testo += ["", "### Tutto il gruppo", "",
                  "Con " + ", ".join(f"{q} {n.lower()}" for n, q in GRUPPO.items()) + f": {R.PALESTRE} palestre occupate.", "",
                  tabella(["Cosa", "Valore"], [
                      ["Coin che entrano al giorno", num(entrate)],
                      ["Coin che restano al giorno, tolte le spese", num(netto)],
                      ["Pull a settimana se si spende tutto nei pull", num(pull_sett)]]
                      + [[f"{r} dai pull a settimana", num(v, 2)] for r, v in attesi.items() if r != "Comune"])]

        righe_pull = []
        for r in RARITA[2:]:
            p = R.PULL[r]
            n50, n90 = pull_per_trovare(p, 0.5), pull_per_trovare(p, 0.9)
            medio = next(x for x in pr if x["nome"] == "Medio")["netto"]
            righe_pull.append([r, num(n50), num(n50 * R.PREZZO_PULL), num(n90), num(n90 * R.PREZZO_PULL),
                               num(n50 * R.PREZZO_PULL / medio) if medio > 0 else "mai"])
        righe_mappa = []
        for r in RARITA[2:]:
            n50 = pull_per_trovare(R.INCONTRI[r] / 100, 0.5)
            righe_mappa.append([r, num(n50), num(n50 / 10), num(n50 / 25)])
        if abs(pull_sett - 70) > 15:
            self.problemi.append(f"La nota Economia dei coin stima circa 70 pull a settimana per il gruppo; contando il cibo dei "
                                 f"difensori il simulatore ne trova **{num(pull_sett)}**.")
        testo += ["", "### Quanto ci vuole a trovare una rarità sulla mappa", "",
                  tabella(["Rarità", "Incontri per il 50%", "Giorni con 10 incontri al giorno",
                           "Giorni con 25 incontri al giorno"], righe_mappa)]
        testo += ["", "### Quanto costa trovare una rarità con i pull", "",
                  tabella(["Rarità", "Pull per il 50%", "Coin", "Pull per il 90%", "Coin",
                           "Giorni di un giocatore medio (50%)"], righe_pull)]
        return "\n".join(testo)


def esegui(vault, seme, veloce, rifai_statistiche=False):
    scala = 0.25 if veloce else 1.0
    n = lambda x: max(20, int(x * scala))
    inizio = time.time()
    sim = Simulatore(vault, seme, scala, rifai_statistiche)
    sim.tutti_contro_tutti(1 if veloce else 2)
    parti_lotte = [sim.sezione_rarita(), sim.sezione_animali(), sim.sezione_tipi_ruoli(),
                   sim.strategia_contro_spam(n(400)), sim.squadre_rarita(n(400)), sim.peso_qte(n(400)),
                   sim.difensori_stanchi(n(300)), sim.salti(n(300)), sim.sezione_attacchi(n(1500))]
    parte_xp = sim.esperienza(n(400))
    parte_eco = sim.economia()
    lotte = len(sim.animali) * (len(sim.animali) - 1) * (1 if veloce else 2)
    return sim, parti_lotte, parte_xp, parte_eco, lotte, time.time() - inizio


def report_completo(sim, parti_lotte, parte_xp, parte_eco, lotte, durata):
    problemi = sim.problemi or ["Niente di grave: i numeri reggono."]
    oggi = datetime.date.today().strftime("%d/%m/%Y")
    return "\n".join([
        "---", "tags: [animix, tabelle, bilanciamento]", "---", "",
        "# Bilanciamento", "",
        "> [!info] Generato dal simulatore",
        f"> Scritto il {oggi} dal simulatore in `strumenti/simulatore`, che legge animali e attacchi da questo vault. "
        "**Non modificare a mano**: rilancia il simulatore e la nota si riscrive da sola.",
        "> ```", "> cd strumenti/simulatore", "> python simula.py", "> ```",
        f"> Più di {num(lotte)} lotte simulate in {num(durata)} secondi. I numeri delle regole sono in `regole.py`, "
        "copiati da [[Prezzi]], [[Probabilità]] e [[Numeri di gioco]]. Prove di correzioni: [[Prova correzioni]].", "",
        "## Cosa non torna", "",
        "\n".join(f"- {p}" for p in problemi), "",
        "## Lotte", "", "\n\n".join(parti_lotte), "",
        parte_xp, "", parte_eco, "",
        "Vedi anche: [[Lotte]], [[Schede animali]], [[Attacchi]], [[Economia dei coin]].", ""])


# ---------------------------------------------------------------- prove di correzioni

# Prossime correzioni da provare (i numeri finali del 29/11/2026 sono già nel vault).
CORREZIONI = [
    ("Robusti meno robusti", "Ruolo Robusto: Vita 30%, Attacco 20%, Difesa 32%, Velocità 18% (invece di 33/18/34/15).",
     {"RUOLI_STAT": {**R.RUOLI_STAT, "Robusto": (30, 20, 32, 18)}}),
]
IDEE = [
    ("Cibo più economico", "Cibo per tipo a 12 coin invece di 15, così 3 difensori costano meno della metà della palestra.",
     {"PREZZO_CIBO": 12}),
]

def conta(n, uno, tanti):
    return uno if n == 1 else tanti.format(n)


def _tra(a, b):
    return lambda v, m: a <= v <= b


# chiave, cosa misura, obiettivo, controllo (valore, tutte le metriche) -> bool, formato
METRICHE = [
    ("tipo_forte", "1 contro 1 della stessa rarità: vince chi ha il tipo forte", "65-80%", _tra(0.65, 0.80), pct),
    ("ruolo_Veloce", "Animali Veloci contro la stessa rarità", "42-58%", _tra(0.42, 0.58), pct),
    ("ruolo_Robusto", "Animali Robusti contro la stessa rarità", "42-58%", _tra(0.42, 0.58), pct),
    ("ruolo_Forte", "Animali Forti contro la stessa rarità", "42-58%", _tra(0.42, 0.58), pct),
    ("ruolo_Equilibrato", "Animali Equilibrati contro la stessa rarità", "42-58%", _tra(0.42, 0.58), pct),
    ("fuori_misura", "Animali fuori misura nella loro rarità", "al massimo 10", lambda v, m: v <= 10, str),
    ("comune_raro_1v1", "1 contro 1: un comune batte un raro", "almeno 15%", lambda v, m: v >= 0.15, pct),
    ("rarita_vicine_min", "3 contro 3 tra rarità vicine: la più debole vince almeno", "almeno 20%", lambda v, m: v >= 0.20, pct),
    ("strategia_10", "Livello 10: il buon giocatore batte chi usa sempre l'attacco più forte", "almeno 55%", lambda v, m: v >= 0.55, pct),
    ("strategia_25", "Livello 25: il buon giocatore batte chi usa sempre l'attacco più forte", "almeno 60%", lambda v, m: v >= 0.60, pct),
    ("strategia_50", "Livello 50: il buon giocatore batte chi usa sempre l'attacco più forte", "almeno 60%", lambda v, m: v >= 0.60, pct),
    ("qte", "Sempre Perfetto contro sempre Mancato", "meno della riga sopra", lambda v, m: v <= m["strategia_50"], pct),
    ("stanco_8h", "Difensori dopo 8 ore senza mangiare: vince chi attacca", "al massimo 75%", lambda v, m: v <= 0.75, pct),
    ("stanco_24h", "Difensori dopo 24 ore senza mangiare: vince chi attacca", "al massimo 90%", lambda v, m: v <= 0.90, pct),
    ("vittorie_lv5", "Livello 5: lotte vinte contro i selvatici", "almeno 50%", lambda v, m: v >= 0.50, pct),
    ("giorni_50", "Giorni per il livello 50, con 10 lotte al giorno", "da decidere", None,
     lambda v: num(v) if v else "mai"),
    ("giorni_50_doppioni", "Giorni per il livello 50, unendo anche i doppioni", "da decidere", None,
     lambda v: num(v) if v else "mai"),
    ("cibo_2", "Palestra con 2 difensori: il cibo costa", "al massimo 50% delle entrate", lambda v, m: v <= 0.50, pct),
    ("cibo_3", "Palestra con 3 difensori: il cibo costa", "al massimo 50% delle entrate", lambda v, m: v <= 0.50, pct),
    ("pull_settimana", "Pull a settimana per tutto il gruppo", "da decidere", None, lambda v: num(v)),
]


def applica(modifiche):
    vecchi = {k: getattr(R, k) for k in modifiche}
    for k, v in modifiche.items():
        setattr(R, k, v)
    return vecchi


def cella(chiave, controllo, fmt, m):
    if chiave not in m:
        return "—"
    v = m[chiave]
    testo = fmt(v)
    if controllo is not None and v is not None:
        testo += " ✅" if controllo(v, m) else " ⚠️"
    return testo


def prova(args):
    inizio = time.time()
    prima = esegui(args.vault, args.seme, args.veloce)[0]
    vecchi = applica({k: v for _, _, mod in CORREZIONI for k, v in mod.items()})
    dopo = esegui(args.vault, args.seme, args.veloce, rifai_statistiche=True)[0]
    for k, v in applica({k: v for _, _, mod in IDEE for k, v in mod.items()}).items():
        vecchi.setdefault(k, v)
    idee = esegui(args.vault, args.seme, args.veloce, rifai_statistiche=True)[0]
    applica(vecchi)
    durata = time.time() - inizio

    righe = [[cosa, obiettivo] + [cella(k, controllo, fmt, s.m) for s in (prima, dopo, idee)]
             for k, cosa, obiettivo, controllo, fmt in METRICHE]
    con_obiettivo = [(k, c) for k, _, _, c, _ in METRICHE if c]
    contati = [sum(1 for k, c in con_obiettivo if k in s.m and c(s.m[k], s.m)) for s in (prima, dopo, idee)]
    oggi = datetime.date.today().strftime("%d/%m/%Y")
    testo = "\n".join([
        "---", "tags: [animix, tabelle, bilanciamento]", "---", "",
        "# Prova correzioni", "",
        "> [!info] Generato dal simulatore",
        f"> Scritto il {oggi} con `python simula.py --prova` in {num(durata)} secondi. **Non modificare a mano.** "
        "Le correzioni sono solo nel simulatore: le note del vault non sono cambiate.", "",
        "## Correzioni provate", "",
        f"**{conta(len(CORREZIONI), 'La correzione', 'Le {} correzioni')}:**", "",
        "\n".join(f"{i}. **{n}:** {d}" for i, (n, d, _) in enumerate(CORREZIONI, 1)), "",
        f"**{conta(len(IDEE), 'Un\'idea in più', '{} idee in più')}**, provata insieme alle correzioni:", "",
        "\n".join(f"{i}. **{n}:** {d}" for i, (n, d, _) in enumerate(IDEE, len(CORREZIONI) + 1)), "",
        "## Prima e dopo", "",
        "✅ = obiettivo raggiunto, ⚠️ = non ancora. Gli obiettivi li ho scelti io in base alle note: si possono cambiare.", "",
        tabella(["Cosa", "Obiettivo", "Prima", conta(len(CORREZIONI), "Con la correzione", "Con le {} correzioni"), conta(len(IDEE), "Con anche l'idea", "Con anche le {} idee")], righe), "",
        f"Obiettivi raggiunti: **{contati[0]}** su {len(con_obiettivo)} prima, **{contati[1]}** {conta(len(CORREZIONI), 'con la correzione', 'con le {} correzioni')}, "
        f"**{contati[2]}** {conta(len(IDEE), 'con anche l\'idea', 'con anche le {} idee')}.", "",
        "## Problemi che restano con tutte le correzioni", "",
        "\n".join(f"- {p}" for p in idee.problemi) or "Nessuno.", "",
        "Il report completo, con i numeri di adesso, è in [[Bilanciamento]].", ""])
    uscita = Path(args.vault) / "Tabelle" / "Prova correzioni.md"
    uscita.write_text(testo, encoding="utf-8")
    print(f"Fatto in {durata:.1f} s. Confronto: {uscita}")
    print("Obiettivi raggiunti:", contati, "su", len(con_obiettivo))


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--vault", default=str(VAULT_PREDEFINITO))
    ap.add_argument("--seme", type=int, default=1)
    ap.add_argument("--veloce", action="store_true", help="meno lotte, per una prova")
    ap.add_argument("--prova", action="store_true",
                    help="confronta i numeri di adesso con le correzioni in CORREZIONI e IDEE")
    ap.add_argument("--uscita", default=None, help="file del report (di base Tabelle/Bilanciamento.md)")
    args = ap.parse_args()
    if args.prova:
        prova(args)
        return
    risultato = esegui(args.vault, args.seme, args.veloce)
    uscita = Path(args.uscita) if args.uscita else Path(args.vault) / "Tabelle" / "Bilanciamento.md"
    uscita.write_text(report_completo(*risultato), encoding="utf-8")
    print(f"Fatto in {risultato[5]:.1f} s. Report: {uscita}")
    print(f"Problemi trovati: {len(risultato[0].problemi)}")


if __name__ == "__main__":
    main()
