"""Motore delle lotte, con le regole della nota Lotte."""
from regole import R
from mosse import SPEC

POSITIVI = ("Guscio", "Carico", "Nascosto")


def salto(livello):
    k = 1.0
    for lv, m in sorted(R.SALTI.items()):
        if livello >= lv:
            k = m
    return k


def ritmo_qte(vel):
    for soglia, nome in R.QTE_RITMI:
        if vel <= soglia:
            return nome
    return R.QTE_RITMI[-1][1]


# ---------------- QTE ----------------

def qte_ia(lottatore, rng):
    p = min(1.0, R.QTE_IA_BASE + R.QTE_IA_PER_LIVELLO * (lottatore.livello - 1))
    r = rng.random()
    if r < p:
        return R.QTE["Perfetto"]
    return R.QTE["Buono"] if r < p + (1 - p) / 2 else R.QTE["Mancato"]


def qte_umano(lottatore, rng):
    perf, buono, _ = R.QTE_UMANO[ritmo_qte(lottatore.vel_base)]
    r = rng.random()
    if r < perf:
        return R.QTE["Perfetto"]
    return R.QTE["Buono"] if r < perf + buono else R.QTE["Mancato"]


def qte_fisso(risultato):
    return lambda lottatore, rng: R.QTE[risultato]


# ---------------- lottatori e squadre ----------------

class Lottatore:
    def __init__(self, animale, livello, attacchi, energia=1.0):
        self.animale = animale
        self.nome, self.tipo, self.livello = animale.nome, animale.tipo, livello
        k = (10 + livello) / 60 * salto(livello)
        stanco = 0.3 + 0.7 * energia
        f = {s: k * (stanco if s in R.STANCHEZZA_SU else 1) for s in ("vita", "att", "dif", "vel")}
        self.pv_max = max(1, round(animale.vita * f["vita"] * R.PV_PER_VITA))
        self.pv = self.pv_max
        self.att, self.dif, self.vel_base = animale.att * f["att"], animale.dif * f["dif"], animale.vel * f["vel"]
        nomi = animale.attacchi_al(livello) if R.SBLOCCO else [n for _, n in animale.attacchi]
        self.mosse = [attacchi[n] for n in nomi]
        pot = {}
        for lv, effetti in sorted(R.POTENZIAMENTO.items()):
            if livello >= lv:
                pot = effetti
        self.molt_potenza = pot.get("potenza", 1.0)
        self.turni_extra = pot.get("turni", 0)
        self.sconto_firme = pot.get("sconto_firme", 0)
        self.neg, self.nuovi, self.pos = {}, set(), set()
        self.preparando = None
        self.salta = False
        self.cure = []
        self.sonar = False
        self.aculei = 0
        self.ultima = None

    def costo(self, att):
        if att.ruolo in ("firma", "unica"):
            return max(0, att.fiato - self.sconto_firme)
        return att.fiato

    @property
    def vivo(self):
        return self.pv > 0

    def vel(self):
        return self.vel_base * (R.BAGNATO_VEL if "Bagnato" in self.neg else 1)

    def cura(self, parte):
        self.pv = min(self.pv_max, self.pv + round(self.pv_max * parte))


class Squadra:
    def __init__(self, lottatori, ia, qte):
        self.membri, self.ia, self.qte = lottatori, ia, qte
        self.i = 0
        self.fiato = R.FIATO_INIZIO
        self.ultimo_cambio = -10
        self.entrati = {0}

    @property
    def attivo(self):
        return self.membri[self.i]

    def panchina(self):
        return [j for j, m in enumerate(self.membri) if j != self.i and m.vivo]

    def viva(self):
        return any(m.vivo for m in self.membri)


# ---------------- lotta ----------------

class Lotta:
    def __init__(self, a, b, forte, rng, statistiche=None):
        self.sq = [a, b]
        self.forte = forte
        self.rng = rng
        self.turno = 0
        self.stat = statistiche  # dict facoltativo: attacco -> [usi, danno]

    def molt_tipo(self, tipo_att, tipo_dif):
        if self.forte.get(tipo_att) == tipo_dif:
            return R.FORTE
        if self.forte.get(tipo_dif) == tipo_att:
            return R.DEBOLE
        return 1.0

    def gioca(self):
        """1 se vince la squadra 0, 0 se vince la 1, 0.5 se pari."""
        while self.turno < R.MAX_TURNI:
            self.turno += 1
            for s in self.sq:
                s.fiato = min(R.FIATO_MAX, s.fiato + R.FIATO_TURNO)
            scelte = [(k, self.sq[k].ia.scegli(self, k)) for k in (0, 1)]
            for k, azione in sorted(scelte, key=self._ordine):
                if azione[1] is self.sq[k].attivo and azione[1].vivo:
                    self._esegui(k, azione)
                if not self.sq[0].viva() or not self.sq[1].viva():
                    break
            self._fine_turno()
            v0, v1 = self.sq[0].viva(), self.sq[1].viva()
            if not v0 or not v1:
                return 0.5 if v0 == v1 else (1.0 if v0 else 0.0)
        return 0.5

    def _ordine(self, kv):
        k, azione = kv
        me = azione[1]
        if azione[0] == "cambio":
            fase, primo = 0, 0
        elif azione[0] == "salta":
            fase, primo = 0, 0
        else:
            att = azione[2]
            fase = 0 if att.ruolo == "supporto" else 1
            primo = 0 if SPEC[att.nome].get("primo") else 1
        stordito = 1 if "Stordito" in me.neg else 0
        return (fase, primo, stordito, -me.vel(), self.rng.random())

    # ---- azioni ----

    def cambia(self, k, j, guscio=True):
        s = self.sq[k]
        uscente = s.attivo
        uscente.pos.clear()
        uscente.preparando = None
        s.i = j
        s.entrati.add(j)
        s.ultimo_cambio = self.turno
        if guscio:
            s.attivo.pos.add("Guscio")

    def miglior_cambio(self, k):
        s, foe = self.sq[k], self.sq[1 - k].attivo
        panca = s.panchina()
        if not panca:
            return None
        return max(panca, key=lambda j: (self.molt_tipo(s.membri[j].tipo, foe.tipo)
                                         - self.molt_tipo(foe.tipo, s.membri[j].tipo),
                                         s.membri[j].pv / s.membri[j].pv_max))

    def _esegui(self, k, azione):
        s, me = self.sq[k], azione[1]
        if azione[0] == "salta":
            me.salta = False
            return
        if azione[0] == "cambio":
            if "Impigliato" not in me.neg and azione[2] in s.panchina():
                self.cambia(k, azione[2])
            return
        att = azione[2]
        if azione[0] == "mossa":
            if me.costo(att) > s.fiato:  # gli hanno rubato Fiato prima che agisse
                pronti = [m for m in me.mosse if me.costo(m) <= s.fiato and (m.potenza or 0) > 0]
                if not pronti:
                    return
                att = max(pronti, key=lambda m: m.potenza)
            s.fiato -= me.costo(att)
            if SPEC[att.nome].get("prepara"):
                me.preparando = att
                return
        else:  # "carica": colpisce con l'attacco preparato, se non l'hanno annullato
            if me.preparando is not att:
                return
            me.preparando = None
        self._applica(k, att)

    def _applica(self, k, att):
        s, avv = self.sq[k], self.sq[1 - k]
        me, foe = s.attivo, avv.attivo
        sp = SPEC[att.nome]
        if self.stat is not None:
            self.stat.setdefault(att.nome, [0, 0])[0] += 1
        if sp.get("imita"):
            copia = foe.ultima
            if copia is None or copia.ruolo in ("firma", "unica") or copia.nome == "Imitazione":
                copia = next((m for m in me.mosse if m.ruolo == "base"), None)
            if copia is None:
                return
            att, sp = copia, SPEC[copia.nome]
        me.ultima = att

        if sp.get("sonar"):
            me.sonar = True
            return
        if sp.get("richiamo"):
            j = self.miglior_cambio(k)
            if j is not None and "Impigliato" not in me.neg:
                self.cambia(k, j)
            s.attivo.pos.add("Carico")
            return
        if att.ruolo == "supporto":
            self._su_di_se(s, me, sp)
            return
        if not foe.vivo:
            return

        ignora = set(sp.get("ignora", ()))
        if me.sonar:
            ignora |= {"Guscio", "Nascosto"}
            me.sonar = False
        if not sp.get("non_manca"):
            if "Accecato" in me.neg and self.rng.random() < R.ACCECATO_SBAGLIA:
                return
            if "Nascosto" in foe.pos and "Nascosto" not in ignora:
                foe.pos.discard("Nascosto")
                if self.rng.random() < R.NASCOSTO_MANCA:
                    return

        danno = 0
        potenza = ((att.potenza or 0) + sp.get("per_dose", 0) * foe.neg.get("Avvelenato", 0)) * me.molt_potenza
        if potenza > 0:
            m = self.molt_tipo(att.tipo, foe.tipo)
            combo = sp.get("combo")
            if combo and combo in foe.neg:
                m *= R.COMBO
                del foe.neg[combo]
            if sp.get("sotto_meta") and foe.pv < foe.pv_max / 2:
                m *= 2
            if sp.get("se_impigliato") and "Impigliato" in foe.neg:
                m *= 2
            if "Carico" in me.pos or sp.get("carico_prima"):
                m *= R.CARICO
                me.pos.discard("Carico")
            if "Guscio" in foe.pos and "Guscio" not in ignora:
                m *= R.GUSCIO
                foe.pos.discard("Guscio")
            if att.qte:
                m *= s.qte(me, self.rng)
            a = me.att * (R.SPAVENTATO_ATT if "Spaventato" in me.neg else 1)
            danno = max(1, round(potenza * a / foe.dif * m))
            foe.pv -= danno
            if self.stat is not None:
                self.stat.setdefault(att.nome, [0, 0])[1] += danno
            if foe.aculei:
                me.pv -= max(1, round(me.pv_max * R.ACULEI))
            if sp.get("risucchio"):
                me.pv = min(me.pv_max, me.pv + round(danno * sp["risucchio"]))
            if sp.get("rinculo"):
                me.pv -= round(me.pv_max * sp["rinculo"])
            if sp.get("fiato_se_ko") and not foe.vivo:
                s.fiato = min(R.FIATO_MAX, s.fiato + sp["fiato_se_ko"])

        if foe.vivo:
            for segno, n in sp.get("segni", ()):
                if segno == "Avvelenato":
                    foe.neg[segno] = min(R.VELENO_MAX, foe.neg.get(segno, 0) + n)
                else:
                    foe.neg[segno] = max(foe.neg.get(segno, 0), n + me.turni_extra)
                    foe.nuovi.add(segno)
                if segno == "Stordito":
                    foe.preparando = None
            if sp.get("togli_pos"):
                foe.pos.clear()
            if sp.get("ruba"):
                preso = min(avv.fiato, sp["ruba"])
                avv.fiato -= preso
                s.fiato = min(R.FIATO_MAX, s.fiato + preso)
            if sp.get("ribalta"):
                miei_neg, suoi_pos = dict(me.neg), set(foe.pos)
                me.neg, foe.pos = {}, set()
                for seg, n in miei_neg.items():
                    foe.neg[seg] = max(foe.neg.get(seg, 0), n)
                me.pos |= suoi_pos
            if sp.get("forza_cambio"):
                panca = avv.panchina()
                if panca:
                    self.cambia(1 - k, self.rng.choice(panca), guscio=False)
        if me.vivo:
            me.pos |= set(sp.get("pos", ()))

    def _su_di_se(self, s, me, sp):
        me.pos |= set(sp.get("pos", ()))
        if sp.get("cura"):
            me.cura(sp["cura"])
        if sp.get("cura_turni"):
            me.cure.append(list(sp["cura_turni"]))
        if sp.get("fiato"):
            s.fiato = min(R.FIATO_MAX, s.fiato + sp["fiato"])
        if sp.get("pulisci"):
            me.neg.clear()
        if sp.get("via_impigliato"):
            me.neg.pop("Impigliato", None)
        if sp.get("letargo"):
            me.salta = True
        if sp.get("sonar"):
            me.sonar = True
        if sp.get("aculei"):
            me.aculei = 2

    def _fine_turno(self):
        for k, s in enumerate(self.sq):
            m = s.attivo
            if m.vivo:
                dosi = m.neg.get("Avvelenato", 0)
                if dosi:
                    m.pv -= max(1, round(m.pv_max * R.VELENO_DOSE * dosi))
                for c in m.cure:
                    m.cura(c[0])
                    c[1] -= 1
                m.cure = [c for c in m.cure if c[1] > 0]
                for seg in list(m.neg):
                    if seg != "Avvelenato" and seg not in m.nuovi:
                        m.neg[seg] -= 1
                        if m.neg[seg] <= 0:
                            del m.neg[seg]
                m.nuovi.clear()
                m.aculei = max(0, m.aculei - 1)
            if not m.vivo and s.viva():
                self.cambia(k, self.miglior_cambio(k), guscio=False)


# ---------------- intelligenze ----------------

def stima(lotta, me, foe, att, fiato):
    """Danno atteso di un attacco, per scegliere."""
    sp = SPEC[att.nome]
    p = (att.potenza or 0) + sp.get("per_dose", 0) * foe.neg.get("Avvelenato", 0)
    if att.potenza is None:
        p = 30
    m = lotta.molt_tipo(att.tipo, foe.tipo)
    if sp.get("combo") in foe.neg:
        m *= R.COMBO
    if sp.get("sotto_meta") and foe.pv < foe.pv_max / 2:
        m *= 2
    if sp.get("carico_prima") or "Carico" in me.pos:
        m *= R.CARICO
    return p * me.molt_potenza * me.att / foe.dif * m


class IAStrategica:
    """Le regole della nota Lotte: combo, firma, difesa, cambio, segni."""

    def scegli(self, lotta, k):
        s, avv = lotta.sq[k], lotta.sq[1 - k]
        me, foe = s.attivo, avv.attivo
        if me.salta:
            return ("salta", me)
        if me.preparando:
            return ("carica", me, me.preparando)
        usabili = [m for m in me.mosse if me.costo(m) <= s.fiato]

        def migliore(lista):
            return ("mossa", me, max(lista, key=lambda m: stima(lotta, me, foe, m, s.fiato)))

        if me.pv < 0.35 * me.pv_max:
            cure = [m for m in usabili if SPEC[m.nome].get("cura", 0) >= 0.2]
            if cure:
                return ("mossa", me, cure[0])
        if foe.preparando:
            stordisce = [m for m in usabili if any(sg == "Stordito" for sg, _ in SPEC[m.nome].get("segni", ()))
                         and not SPEC[m.nome].get("prepara")]
            if stordisce:
                return ("mossa", me, stordisce[0])
        combo = [m for m in usabili if SPEC[m.nome].get("combo") in foe.neg]
        if combo:
            return migliore(combo)
        firme = [m for m in usabili if m.ruolo in ("firma", "unica")]
        if firme:
            return migliore(firme)
        if avv.fiato >= 5 or foe.preparando:
            difese = [m for m in usabili if m.ruolo == "supporto"
                      and {"Guscio", "Nascosto"} & set(SPEC[m.nome].get("pos", ()))]
            if difese and not ({"Guscio", "Nascosto"} & me.pos):
                return ("mossa", me, difese[0])
        if ("Impigliato" not in me.neg and lotta.turno - s.ultimo_cambio > 2
                and lotta.molt_tipo(foe.tipo, me.tipo) > 1):
            j = lotta.miglior_cambio(k)
            if j is not None and lotta.molt_tipo(foe.tipo, s.membri[j].tipo) <= 1:
                return ("cambio", me, j)
        combo_squadra = {SPEC[m.nome].get("combo") for x in s.membri if x.vivo for m in x.mosse}
        utili = [m for m in usabili if m.ruolo == "prepara" and any(
            sg in combo_squadra and sg not in foe.neg for sg, _ in SPEC[m.nome].get("segni", ()))]
        if utili:
            return ("mossa", me, utili[0])
        colpi = [m for m in usabili if m.ruolo == "colpo" and s.fiato - me.costo(m) >= 2]
        if colpi:
            return migliore(colpi)
        altri = [m for m in usabili if m.ruolo == "prepara" and any(
            sg not in foe.neg for sg, _ in SPEC[m.nome].get("segni", ()))]
        if altri and lotta.rng.random() < 0.5:
            return ("mossa", me, altri[0])
        danni = [m for m in usabili if (m.potenza or 0) > 0 and me.costo(m) <= 1]
        return migliore(danni or usabili)


def danno_atteso(lotta, me, foe, att):
    """Danno atteso contando anche Guscio e Nascosto del bersaglio."""
    if (att.potenza or 0) <= 0 and att.potenza is not None and not SPEC[att.nome].get("per_dose"):
        return 0.0
    sp = SPEC[att.nome]
    d = stima(lotta, me, foe, att, 0)
    ign = set(sp.get("ignora", ())) | ({"Guscio", "Nascosto"} if me.sonar else set())
    if "Guscio" in foe.pos and "Guscio" not in ign:
        d *= R.GUSCIO
    if "Nascosto" in foe.pos and "Nascosto" not in ign and not sp.get("non_manca"):
        d *= 1 - R.NASCOSTO_MANCA
    if "Accecato" in me.neg and not sp.get("non_manca"):
        d *= 1 - R.ACCECATO_SBAGLIA
    if "Spaventato" in me.neg:
        d *= R.SPAVENTATO_ATT
    return d


class IAEsperta:
    """Un buon giocatore: dà un valore a ogni scelta guardando un turno avanti."""

    def scegli(self, lotta, k):
        s, avv = lotta.sq[k], lotta.sq[1 - k]
        me, foe = s.attivo, avv.attivo
        if me.salta:
            return ("salta", me)
        if me.preparando:
            return ("carica", me, me.preparando)
        usabili = [m for m in me.mosse if me.costo(m) <= s.fiato]
        danni = {m.nome: danno_atteso(lotta, me, foe, m) for m in me.mosse}

        # chi può essere messo fuori combattimento subito, con il meno Fiato possibile
        ko = [m for m in usabili if danni[m.nome] >= foe.pv]
        if ko:
            return ("mossa", me, min(ko, key=lambda m: (me.costo(m), -danni[m.nome])))

        minaccia = max((danno_atteso(lotta, foe, me, m) for m in foe.mosse
                        if foe.costo(m) <= avv.fiato + 1), default=0.0)
        if foe.preparando:
            minaccia = max(minaccia, danno_atteso(lotta, foe, me, foe.preparando) * 1.2)
        base = max((danni[m.nome] for m in me.mosse if me.costo(m) == 0), default=0.0)
        per_fiato = max([0.0] + [(danni[m.nome] - base) / me.costo(m) for m in me.mosse if me.costo(m) > 0 and danni[m.nome] > 0])
        prossimo = max(danni.values(), default=0.0)

        def valore_combo(segno, fiato_dopo):
            v = 0.0
            for c in me.mosse:
                if SPEC[c.nome].get("combo") == segno and me.costo(c) <= fiato_dopo + 1:
                    v = max(v, danno_atteso(lotta, me, foe, c) * (R.COMBO - 1))
            for j, x in enumerate(s.membri):
                if j != s.i and x.vivo:
                    for c in x.mosse:
                        if SPEC[c.nome].get("combo") == segno:
                            v = max(v, 0.3 * c.potenza * x.att / foe.dif if c.potenza else 0)
            return v

        def punteggio(m):
            sp = SPEC[m.nome]
            if sp.get("prepara"):
                v = 0.8 * danni[m.nome] - base
            else:
                v = danni[m.nome]
            dopo = s.fiato - me.costo(m)
            for seg, n in sp.get("segni", ()):
                if seg in foe.neg and seg != "Avvelenato":
                    continue
                v += valore_combo(seg, dopo)
                if seg == "Stordito":
                    v += 0.5 * minaccia + (danno_atteso(lotta, foe, me, foe.preparando) if foe.preparando else 0)
                elif seg == "Spaventato":
                    v += 0.25 * minaccia * min(n, 2)
                elif seg == "Accecato":
                    v += R.ACCECATO_SBAGLIA * minaccia * min(n, 2)
                elif seg == "Avvelenato":
                    v += foe.pv_max * R.VELENO_DOSE * min(n, R.VELENO_MAX - foe.neg.get(seg, 0)) * 4
            for p in sp.get("pos", ()):
                if p in me.pos:
                    continue
                v += 0.5 * minaccia if p in ("Guscio", "Nascosto") else 0.5 * prossimo
            if sp.get("cura"):
                v += min(me.pv_max - me.pv, me.pv_max * sp["cura"])
            if sp.get("cura_turni"):
                v += min(me.pv_max - me.pv, me.pv_max * sp["cura_turni"][0] * sp["cura_turni"][1]) * 0.7
            v += (sp.get("fiato", 0) + sp.get("ruba", 0)) * per_fiato
            if sp.get("togli_pos"):
                v += 0.5 * prossimo * len({"Guscio", "Nascosto"} & foe.pos)
            if sp.get("letargo"):
                v -= minaccia
            if sp.get("sonar"):
                v += 0.5 * prossimo if {"Guscio", "Nascosto"} & foe.pos else 0.1 * prossimo
            if sp.get("richiamo"):
                v += 0.5 * minaccia + 0.5 * prossimo if s.panchina() else 0
            # il Fiato vale meno quando è quasi al massimo: oltre il 6 andrebbe sprecato
            return v - me.costo(m) * per_fiato * 0.6 * (1 - s.fiato / R.FIATO_MAX)

        scelta = max(usabili, key=punteggio)
        migliore = punteggio(scelta)
        if "Impigliato" not in me.neg and lotta.turno - s.ultimo_cambio > 1:
            j = lotta.miglior_cambio(k)
            if j is not None:
                x = s.membri[j]
                guadagno = (lotta.molt_tipo(x.tipo, foe.tipo) - lotta.molt_tipo(me.tipo, foe.tipo)
                            + lotta.molt_tipo(foe.tipo, me.tipo) - lotta.molt_tipo(foe.tipo, x.tipo))
                if guadagno > 1 and 0.5 * minaccia + guadagno * base > migliore:
                    return ("cambio", me, j)
        return ("mossa", me, scelta)


class IANpc(IAEsperta):
    """Le regole della nota Lotte: la mossa migliore, ma sotto il livello 25 a volte sbaglia."""

    def scegli(self, lotta, k):
        s = lotta.sq[k]
        me = s.attivo
        if me.salta or me.preparando:
            return super().scegli(lotta, k)
        p = min(1.0, R.NPC_BASE + R.NPC_PER_LIVELLO * (me.livello - 1))
        if lotta.rng.random() < p:
            return super().scegli(lotta, k)
        usabili = [m for m in me.mosse if me.costo(m) <= s.fiato]
        return ("mossa", me, lotta.rng.choice(usabili))


class IASpam:
    """Usa sempre l'attacco che fa più danno subito. Non cambia, non si difende."""

    def scegli(self, lotta, k):
        s = lotta.sq[k]
        me, foe = s.attivo, lotta.sq[1 - k].attivo
        if me.salta:
            return ("salta", me)
        if me.preparando:
            return ("carica", me, me.preparando)
        usabili = [m for m in me.mosse if me.costo(m) <= s.fiato and (m.potenza is None or m.potenza > 0)]
        usabili = usabili or [m for m in me.mosse if me.costo(m) <= s.fiato]
        return ("mossa", me, max(usabili, key=lambda m: stima(lotta, me, foe, m, s.fiato)))


def combatti(animali_a, animali_b, attacchi, forte, rng, *, livello_a=50, livello_b=50,
             ia_a=None, ia_b=None, qte_a=qte_ia, qte_b=qte_ia, energia_b=1.0, statistiche=None):
    """Fa una lotta e restituisce (risultato per A, squadra A)."""
    lv_a = livello_a if isinstance(livello_a, (list, tuple)) else [livello_a] * len(animali_a)
    lv_b = livello_b if isinstance(livello_b, (list, tuple)) else [livello_b] * len(animali_b)
    a = Squadra([Lottatore(x, l, attacchi) for x, l in zip(animali_a, lv_a)], ia_a or IAEsperta(), qte_a)
    b = Squadra([Lottatore(x, l, attacchi, energia_b) for x, l in zip(animali_b, lv_b)], ia_b or IAEsperta(), qte_b)
    return Lotta(a, b, forte, rng, statistiche).gioca(), a
