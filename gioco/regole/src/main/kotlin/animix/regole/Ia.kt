package animix.regole

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Chi sceglie le mosse di una squadra guidata dal gioco. */
fun interface Ia {
    fun scegli(lotta: Lotta, k: Int): Azione
}

/** Danno atteso di un attacco, contando tipo, combo, Carico, Guscio, Nascosto e segni di chi attacca. */
fun dannoAtteso(lotta: Lotta, me: Lottatore, foe: Lottatore, att: Attacco): Double {
    val ef = att.effetto
    var p = ((att.potenza ?: 30) + ef.perDose * (foe.neg[Segno.AVVELENATO] ?: 0)).toDouble()
    if (p <= 0) return 0.0
    p *= me.potenziamento
    var m = lotta.moltTipo(att.tipo, foe.tipo)
    if (ef.combo != null && ef.combo in foe.neg) m *= Regole.COMBO
    if (ef.sottoMeta && foe.pv < foe.pvMax / 2.0) m *= 2
    if (ef.caricoPrima || Positivo.CARICO in me.pos) m *= Regole.CARICO
    val ignora = ef.ignora + if (me.sonar) setOf(Positivo.GUSCIO, Positivo.NASCOSTO) else emptySet()
    if (Positivo.GUSCIO in foe.pos && Positivo.GUSCIO !in ignora) m *= Regole.GUSCIO
    if (Positivo.NASCOSTO in foe.pos && Positivo.NASCOSTO !in ignora && !ef.nonManca) m *= 1 - Regole.NASCOSTO_MANCA
    if (Segno.ACCECATO in me.neg && !ef.nonManca) m *= 1 - Regole.ACCECATO_SBAGLIA
    if (Segno.SPAVENTATO in me.neg) m *= Regole.SPAVENTATO_ATT
    return p * me.att / foe.dif * m
}

/**
 * La regola degli NPC (nota Lotte): dà un valore a ogni azione guardando un turno avanti e sceglie la migliore.
 * Dal livello 25 sceglie sempre la migliore; sotto, a volte sbaglia (vedi [IaNpc]).
 */
open class IaEsperta : Ia {
    override fun scegli(lotta: Lotta, k: Int): Azione {
        val s = lotta.sq[k]
        val avv = lotta.sq[1 - k]
        val me = s.attivo
        val foe = avv.attivo
        if (me.salta) return Azione.Salta
        me.preparando?.let { return Azione.Carica(it) }
        val usabili = me.mosse.filter { me.costo(it) <= s.fiato }
        val danni = me.mosse.associate { it.nome to dannoAtteso(lotta, me, foe, it) }

        val ko = usabili.filter { danni.getValue(it.nome) >= foe.pv }
        if (ko.isNotEmpty()) {
            return Azione.Mossa(ko.minWith(compareBy<Attacco> { me.costo(it) }.thenByDescending { danni.getValue(it.nome) }))
        }
        var minaccia = foe.mosse.filter { foe.costo(it) <= avv.fiato + 1 }.maxOfOrNull { dannoAtteso(lotta, foe, me, it) } ?: 0.0
        foe.preparando?.let { minaccia = max(minaccia, dannoAtteso(lotta, foe, me, it) * 1.2) }
        val base = me.mosse.filter { me.costo(it) == 0 }.maxOfOrNull { danni.getValue(it.nome) } ?: 0.0
        val perFiato = (me.mosse.filter { me.costo(it) > 0 && danni.getValue(it.nome) > 0 }
            .maxOfOrNull { (danni.getValue(it.nome) - base) / me.costo(it) } ?: 0.0).coerceAtLeast(0.0)
        val prossimo = danni.values.maxOrNull() ?: 0.0

        fun valoreCombo(segno: Segno, fiatoDopo: Int): Double {
            var v = 0.0
            for (c in me.mosse) if (c.effetto.combo == segno && me.costo(c) <= fiatoDopo + 1) {
                v = max(v, dannoAtteso(lotta, me, foe, c) * (Regole.COMBO - 1))
            }
            for ((j, x) in s.membri.withIndex()) if (j != s.i && x.vivo) for (c in x.mosse) {
                if (c.effetto.combo == segno && c.potenza != null) v = max(v, 0.3 * c.potenza * x.att / foe.dif)
            }
            return v
        }

        fun punteggio(m: Attacco): Double {
            val ef = m.effetto
            var v = if (ef.prepara) 0.8 * danni.getValue(m.nome) - base else danni.getValue(m.nome)
            val dopo = s.fiato - me.costo(m)
            for ((seg, n) in ef.segni) {
                if (seg in foe.neg && seg != Segno.AVVELENATO) continue
                v += valoreCombo(seg, dopo)
                v += when (seg) {
                    Segno.STORDITO -> 0.5 * minaccia + (foe.preparando?.let { dannoAtteso(lotta, foe, me, it) } ?: 0.0)
                    Segno.SPAVENTATO -> 0.25 * minaccia * min(n, 2)
                    Segno.ACCECATO -> Regole.ACCECATO_SBAGLIA * minaccia * min(n, 2)
                    Segno.AVVELENATO -> foe.pvMax * Regole.VELENO_DOSE * min(n, Regole.VELENO_MAX - (foe.neg[seg] ?: 0)) * 4
                    else -> 0.0
                }
            }
            for (p in ef.pos) {
                if (p in me.pos) continue
                v += if (p == Positivo.GUSCIO || p == Positivo.NASCOSTO) 0.5 * minaccia else 0.5 * prossimo
            }
            if (ef.cura > 0) v += min((me.pvMax - me.pv).toDouble(), me.pvMax * ef.cura)
            ef.curaTurni?.let { v += min((me.pvMax - me.pv).toDouble(), me.pvMax * it.first * it.second) * 0.7 }
            v += (ef.fiato + ef.ruba) * perFiato
            if (ef.togliPos) v += 0.5 * prossimo * foe.pos.count { it == Positivo.GUSCIO || it == Positivo.NASCOSTO }
            if (ef.letargo) v -= minaccia
            if (ef.sonar) v += if (foe.pos.any { it == Positivo.GUSCIO || it == Positivo.NASCOSTO }) 0.5 * prossimo else 0.1 * prossimo
            if (ef.richiamo) v += if (s.panchina().isNotEmpty()) 0.5 * minaccia + 0.5 * prossimo else 0.0
            // il Fiato vale meno quando è quasi al massimo: oltre il 6 andrebbe sprecato
            return v - me.costo(m) * perFiato * 0.6 * (1 - s.fiato.toDouble() / Regole.FIATO_MAX)
        }

        val scelta = usabili.maxByOrNull { punteggio(it) } ?: me.mosse.first()
        val migliore = punteggio(scelta)
        if (Segno.IMPIGLIATO !in me.neg && lotta.turno - s.ultimoCambio > 1) {
            lotta.migliorCambio(k)?.let { j ->
                val x = s.membri[j]
                val guadagno = (lotta.moltTipo(x.tipo, foe.tipo) - lotta.moltTipo(me.tipo, foe.tipo)
                    + lotta.moltTipo(foe.tipo, me.tipo) - lotta.moltTipo(foe.tipo, x.tipo))
                if (guadagno > 0.2 && 0.5 * minaccia + guadagno * base * 4 > migliore) return Azione.Cambio(j)
            }
        }
        return Azione.Mossa(scelta)
    }
}

/** NPC e difensori: la mossa migliore il 40% delle volte al livello 1, +2,5% per livello, sempre dal livello 25. */
class IaNpc(private val caso: Random = Random.Default) : IaEsperta() {
    override fun scegli(lotta: Lotta, k: Int): Azione {
        val s = lotta.sq[k]
        val me = s.attivo
        if (me.salta || me.preparando != null) return super.scegli(lotta, k)
        val p = min(1.0, Regole.NPC_BASE + Regole.NPC_PER_LIVELLO * (me.livello - 1))
        if (caso.nextDouble() < p) return super.scegli(lotta, k)
        val usabili = me.mosse.filter { me.costo(it) <= s.fiato }
        return Azione.Mossa(usabili.random(caso))
    }
}
