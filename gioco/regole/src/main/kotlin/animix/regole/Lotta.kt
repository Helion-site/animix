package animix.regole

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/** Quello che succede in un turno, passo per passo: serve alle animazioni della lotta. */
sealed class Evento {
    data class Testo(val testo: String) : Evento()
    data class Colpo(val chi: Lottatore, val attacco: Attacco) : Evento()
    data class Danno(val chi: Lottatore, val quanto: Int, val pvDopo: Int, val forte: Boolean = false, val debole: Boolean = false) : Evento()
    data class Cura(val chi: Lottatore, val pvDopo: Int) : Evento()
    data class Mancato(val chi: Lottatore) : Evento()
    data class Segnato(val chi: Lottatore, val nome: String, val buono: Boolean) : Evento()
    data class Ko(val chi: Lottatore) : Evento()
    data class Entra(val lato: Int, val indice: Int) : Evento()
}

/** Un'azione scelta per un turno. */
sealed class Azione {
    data class Mossa(val attacco: Attacco) : Azione()
    data class Cambio(val indice: Int) : Azione()
    /** Colpisce con l'attacco preparato il turno prima (⏳). */
    data class Carica(val attacco: Attacco) : Azione()
    object Salta : Azione()
    /** Usa un oggetto dello zaino sull'animale in campo: occupa il turno. */
    data class Usa(val nome: String, val cura: Double, val pulisci: Boolean) : Azione()
}

/** Un animale in lotta, con i segni e le statistiche del momento. */
class Lottatore(
    val esemplare: Esemplare,
    energia: Double = 1.0,
    pieno: Boolean = true,
    /** Abilità dell'allenatore: +5% danni e difesa per il tipo scelto. */
    moltAtt: Double = 1.0,
    moltDif: Double = 1.0,
) {
    val specie get() = esemplare.specie
    val nome get() = esemplare.nome
    val tipo get() = esemplare.tipo
    val livello get() = esemplare.livello

    // la stanchezza (difensori) abbassa solo Attacco e Velocità
    private val stanco = 0.3 + 0.7 * energia
    val pvMax = esemplare.pvMax
    var pv = if (pieno) pvMax else esemplare.pv.coerceIn(0, pvMax)
    val att = Regole.statistica(specie.att, livello) * stanco * moltAtt
    val dif = Regole.statistica(specie.dif, livello) * moltDif * (if (esemplare.pettorina) 1.1 else 1.0)
    val velBase = Regole.statistica(specie.vel, livello) * stanco
    val mosse: List<Attacco> = specie.attacchi.map { Catalogo.attacco(it) }
    val potenziamento = Regole.potenza(livello)
    val turniExtra = Regole.turniExtraSegni(livello)
    private val sconto = Regole.scontoFirme(livello)

    val neg = mutableMapOf<Segno, Int>()
    val nuovi = mutableSetOf<Segno>()
    val pos = mutableSetOf<Positivo>()
    var preparando: Attacco? = null
    var salta = false
    val cure = mutableListOf<DoubleArray>() // [parte, turni]
    var sonar = false
    /** Sonar con il QTE mancato: ignora solo Nascosto. */
    var sonarDebole = false
    /** Carico vale x1,5; con l'Arrampicata mancata solo x1,25. */
    var caricoForza = Regole.CARICO
    var aculei = 0
    var ultima: Attacco? = null

    val vivo get() = pv > 0
    fun vel() = velBase * (if (Segno.BAGNATO in neg) Regole.BAGNATO_VEL else 1.0)
    fun costo(a: Attacco) = if (a.ruolo.eFirma) max(0, a.fiato - sconto) else a.fiato
    fun cura(parte: Double) { pv = min(pvMax, pv + (pvMax * parte).roundToInt()) }
}

class Squadra(
    val membri: List<Lottatore>,
    /** null = la guida il giocatore */
    val ia: Ia?,
    /**
     * QTE di difesa: quando un animale di questa squadra viene colpito da un attacco con QTE, dice com'è andata.
     * Perfetto (1,1) = si difende bene, Buono (1) = normale, Mancato (0,9) = si difende male.
     */
    val qte: (Lottatore, Attacco, Random) -> Double,
) {
    var i = membri.indexOfFirst { it.vivo }.coerceAtLeast(0)
    var fiato = Regole.FIATO_INIZIO
    var ultimoCambio = -10
    val entrati = mutableSetOf(i)
    /** Quante volte un attacco di questa squadra è stato forte contro il tipo avversario. */
    var colpiForti = 0

    val attivo get() = membri[i]
    fun panchina() = membri.indices.filter { it != i && membri[it].vivo }
    fun viva() = membri.any { it.vivo }
}

object Qte {
    /** QTE di difesa degli avversari: Perfetto il 25% al livello 1, +1,5% per livello; il resto metà Buono, metà Mancato. */
    fun ia(l: Lottatore, a: Attacco, caso: Random): Double {
        val p = min(1.0, 0.25 + 0.015 * (l.livello - 1))
        val r = caso.nextDouble()
        return when {
            r < p -> Regole.QTE_PERFETTO
            r < p + (1 - p) / 2 -> Regole.QTE_BUONO
            else -> Regole.QTE_MANCATO
        }
    }

    fun buono(l: Lottatore, a: Attacco, caso: Random) = Regole.QTE_BUONO
}

class Lotta(val a: Squadra, val b: Squadra, val caso: Random = Random.Default) {
    val sq = arrayOf(a, b)
    var turno = 0
        private set
    /** Cosa farà ogni squadra guidata dal gioco in questo turno: si vede prima di scegliere. */
    val intenzioni = arrayOfNulls<Azione>(2)
    /** 1.0 se vince la squadra a, 0.0 se vince la b, 0.5 se pari; null finché si lotta. */
    var esito: Double? = null
        private set
    private val log = mutableListOf<String>()
    /** Gli eventi dell'ultimo turno, in ordine. */
    val eventi = mutableListOf<Evento>()

    private fun dici(testo: String) {
        log += testo
        eventi += Evento.Testo(testo)
    }

    fun moltTipo(att: Tipo, dif: Tipo) = Catalogo.moltiplicatoreTipo(att, dif)

    companion object {
        /** Un attacco con QTE che colpisce l'avversario: chi lo subisce gioca il QTE di difesa. */
        fun colpisceAvversario(a: Attacco) =
            a.qte != null && a.ruolo != Ruolo.SUPPORTO && !a.effetto.sonar && !a.effetto.richiamo
    }

    /** Inizio turno: +1 Fiato a tutti, e le squadre guidate dal gioco decidono (intenzioni). */
    fun inizioTurno() {
        turno++
        for (s in sq) s.fiato = min(Regole.FIATO_MAX, s.fiato + Regole.FIATO_TURNO)
        for (k in 0..1) intenzioni[k] = sq[k].ia?.scegli(this, k)
    }

    /** Gioca il turno. [azioneA] è la scelta del giocatore per la squadra a (null se la guida il gioco). */
    fun giocaTurno(azioneA: Azione? = null): List<String> {
        log.clear()
        eventi.clear()
        val scelte = listOf(
            0 to (azioneA ?: intenzioni[0] ?: a.ia!!.scegli(this, 0)),
            1 to (intenzioni[1] ?: b.ia!!.scegli(this, 1)),
        ).map { (k, az) -> Triple(k, az, sq[k].attivo) }
        val ordinate = scelte.sortedWith(compareBy<Triple<Int, Azione, Lottatore>>(
            { fase(it.second) }, { primo(it.second) }, { if (Segno.STORDITO in it.third.neg) 1 else 0 },
            { -it.third.vel() }).thenBy { caso.nextDouble() })
        for ((k, az, chi) in ordinate) {
            if (chi === sq[k].attivo && chi.vivo) esegui(k, az)
            if (!a.viva() || !b.viva()) break
        }
        fineTurno()
        val va = a.viva()
        val vb = b.viva()
        if (!va || !vb) esito = if (va == vb) 0.5 else if (va) 1.0 else 0.0
        else if (turno >= Regole.MAX_TURNI) esito = 0.5
        return log.toList()
    }

    /** Lotta completa tra due squadre guidate dal gioco (per test e simulazioni). */
    fun gioca(): Double {
        while (esito == null) {
            inizioTurno()
            giocaTurno()
        }
        return esito!!
    }

    private fun fase(az: Azione) = when (az) {
        is Azione.Cambio, Azione.Salta, is Azione.Usa -> 0
        is Azione.Mossa -> if (az.attacco.ruolo == Ruolo.SUPPORTO) 0 else 1
        is Azione.Carica -> 1
    }

    private fun primo(az: Azione) = when (az) {
        is Azione.Mossa -> if (az.attacco.effetto.primo) 0 else 1
        is Azione.Carica -> if (az.attacco.effetto.primo) 0 else 1
        else -> 1
    }

    fun cambia(k: Int, j: Int, guscio: Boolean = true) {
        val s = sq[k]
        val uscente = s.attivo
        uscente.pos.clear()
        uscente.preparando = null
        s.i = j
        s.entrati.add(j)
        s.ultimoCambio = turno
        if (guscio) s.attivo.pos.add(Positivo.GUSCIO)
        eventi += Evento.Entra(k, j)
        dici("Entra ${s.attivo.nome}.")
    }

    fun migliorCambio(k: Int): Int? {
        val s = sq[k]
        val foe = sq[1 - k].attivo
        return s.panchina().maxWithOrNull(compareBy(
            { moltTipo(s.membri[it].tipo, foe.tipo) - moltTipo(foe.tipo, s.membri[it].tipo) },
            { s.membri[it].pv.toDouble() / s.membri[it].pvMax }))
    }

    private fun esegui(k: Int, az: Azione) {
        val s = sq[k]
        val me = s.attivo
        when (az) {
            Azione.Salta -> { me.salta = false; dici("${me.nome} riposa."); return }
            is Azione.Usa -> {
                if (az.cura > 0) me.cura(az.cura)
                if (az.pulisci) me.neg.clear()
                dici("Usi ${az.nome} su ${me.nome}.")
                eventi += Evento.Cura(me, me.pv)
                return
            }
            is Azione.Cambio -> {
                if (Segno.IMPIGLIATO !in me.neg && az.indice in s.panchina()) cambia(k, az.indice)
                return
            }
            is Azione.Mossa -> {
                var att = az.attacco
                if (me.costo(att) > s.fiato) {
                    att = me.mosse.filter { me.costo(it) <= s.fiato && (it.potenza ?: 0) > 0 }
                        .maxByOrNull { it.potenza ?: 0 } ?: return
                }
                s.fiato -= me.costo(att)
                if (att.effetto.prepara) {
                    me.preparando = att
                    dici("${me.nome} prepara ${att.nome}!")
                    eventi += Evento.Segnato(me, "Prepara", true)
                    return
                }
                applica(k, att)
            }
            is Azione.Carica -> {
                if (me.preparando !== az.attacco) return
                me.preparando = null
                applica(k, az.attacco)
            }
        }
    }

    private fun applica(k: Int, attacco: Attacco) {
        val s = sq[k]
        val avv = sq[1 - k]
        val me = s.attivo
        val foe = avv.attivo
        var att = attacco
        var ef = att.effetto
        if (ef.imita) {
            val copia = foe.ultima
            att = if (copia == null || copia.ruolo.eFirma || copia.effetto.imita) me.mosse.firstOrNull { it.ruolo == Ruolo.BASE } ?: return else copia
            ef = att.effetto
            dici("${me.nome} imita ${att.nome}!")
        } else {
            dici("${me.nome} usa ${att.nome}!")
        }
        eventi += Evento.Colpo(me, att)
        me.ultima = att
        // QTE di difesa: lo fa chi viene colpito. Perfetto: danno x0,9 e segni un turno in meno;
        // Mancato: danno x1,1 e segni un turno in più. Gli attacchi su di sé (Sonar, Rovistare, Arrampicata) non ne hanno.
        val difesa = colpisceAvversario(att) && foe.vivo
        val q = if (difesa) avv.qte(foe, att, caso) else Regole.QTE_BUONO
        if (difesa && q > Regole.QTE_BUONO) dici("${foe.nome} si difende alla perfezione!")
        if (difesa && q < Regole.QTE_BUONO) dici("${foe.nome} non riesce a difendersi...")
        if (ef.sonar) {
            me.sonar = true
            return
        }
        if (ef.richiamo) {
            val j = migliorCambio(k)
            if (j != null && Segno.IMPIGLIATO !in me.neg) cambia(k, j)
            s.attivo.pos.add(Positivo.CARICO)
            return
        }
        if (att.ruolo == Ruolo.SUPPORTO) { suDiSe(s, me, ef, Regole.QTE_BUONO); return }
        if (!foe.vivo) return

        val ignora = ef.ignora.toMutableSet()
        if (me.sonar) {
            ignora += Positivo.NASCOSTO
            if (!me.sonarDebole) ignora += Positivo.GUSCIO
            me.sonar = false
        }
        if (!ef.nonManca) {
            if (Segno.ACCECATO in me.neg && caso.nextDouble() < Regole.ACCECATO_SBAGLIA) { dici("${me.nome} non vede e sbaglia!"); eventi += Evento.Mancato(me); return }
            if (Positivo.NASCOSTO in foe.pos && Positivo.NASCOSTO !in ignora) {
                foe.pos.remove(Positivo.NASCOSTO)
                if (caso.nextDouble() < Regole.NASCOSTO_MANCA) { dici("${foe.nome} è nascosto: il colpo manca!"); eventi += Evento.Mancato(me); return }
            }
        }

        val potenza = ((att.potenza ?: 0) + ef.perDose * (foe.neg[Segno.AVVELENATO] ?: 0)) * me.potenziamento
        if (potenza > 0) {
            var m = moltTipo(att.tipo, foe.tipo)
            if (m > 1) { dici("Il tipo ${att.tipo.nome} è forte contro ${foe.tipo.nome}!"); s.colpiForti++ }
            if (m < 1) dici("Il tipo ${att.tipo.nome} è debole contro ${foe.tipo.nome}...")
            val combo = ef.combo
            if (combo != null && combo in foe.neg) { m *= Regole.COMBO; foe.neg.remove(combo); dici("Combo su ${combo.nome}!") }
            if (ef.sottoMeta && foe.pv < foe.pvMax / 2.0) m *= 2
            if (ef.seImpigliato && Segno.IMPIGLIATO in foe.neg) m *= 2
            if (Positivo.CARICO in me.pos || ef.caricoPrima) {
                m *= if (Positivo.CARICO in me.pos) me.caricoForza else Regole.CARICO
                me.pos.remove(Positivo.CARICO)
                me.caricoForza = Regole.CARICO
            }
            if (Positivo.GUSCIO in foe.pos && Positivo.GUSCIO !in ignora) { m *= Regole.GUSCIO; foe.pos.remove(Positivo.GUSCIO) }
            m *= 2.0 - q
            val a = me.att * (if (Segno.SPAVENTATO in me.neg) Regole.SPAVENTATO_ATT else 1.0)
            val danno = max(1, (potenza * a / foe.dif * m).roundToInt())
            foe.pv -= danno
            val mt = moltTipo(att.tipo, foe.tipo)
            eventi += Evento.Danno(foe, danno, foe.pv, mt > 1, mt < 1)
            if (foe.aculei > 0) {
                val a = max(1, (me.pvMax * Regole.ACULEI).roundToInt())
                me.pv -= a
                eventi += Evento.Danno(me, a, me.pv)
            }
            if (ef.risucchio > 0) { me.pv = min(me.pvMax, me.pv + (danno * ef.risucchio).roundToInt()); eventi += Evento.Cura(me, me.pv) }
            if (ef.rinculo > 0) { val r = (me.pvMax * ef.rinculo).roundToInt(); me.pv -= r; eventi += Evento.Danno(me, r, me.pv) }
            if (!me.vivo) { dici("${me.nome} è fuori combattimento!"); eventi += Evento.Ko(me) }
            if (ef.fiatoSeKo > 0 && !foe.vivo) s.fiato = min(Regole.FIATO_MAX, s.fiato + ef.fiatoSeKo)
            if (!foe.vivo) { dici("${foe.nome} è fuori combattimento!"); eventi += Evento.Ko(foe) }
        }

        if (foe.vivo) {
            // attacchi che preparano (Ragnatela, Stretta): difesa perfetta -1 turno, mancata +1
            val qteTurni = if (!difesa || att.ruolo != Ruolo.PREPARA) 0
                else if (q > Regole.QTE_BUONO) -1 else if (q < Regole.QTE_BUONO) 1 else 0
            for ((segno, n) in ef.segni) {
                if (segno == Segno.AVVELENATO) {
                    foe.neg[segno] = min(Regole.VELENO_MAX, (foe.neg[segno] ?: 0) + n)
                } else {
                    foe.neg[segno] = max(foe.neg[segno] ?: 0, max(1, n + me.turniExtra + qteTurni))
                    foe.nuovi += segno
                }
                dici("${foe.nome} è ${segno.nome}.")
                eventi += Evento.Segnato(foe, segno.nome, false)
                if (segno == Segno.STORDITO && foe.preparando != null) {
                    foe.preparando = null
                    dici("Il colpo che preparava è annullato!")
                }
            }
            if (ef.togliPos) foe.pos.clear()
            if (ef.ruba > 0) {
                val preso = min(avv.fiato, ef.ruba)
                avv.fiato -= preso
                s.fiato = min(Regole.FIATO_MAX, s.fiato + preso)
            }
            if (ef.ribalta) {
                val miei = me.neg.toMap()
                val suoi = foe.pos.toSet()
                me.neg.clear(); foe.pos.clear()
                for ((seg, n) in miei) foe.neg[seg] = max(foe.neg[seg] ?: 0, n)
                me.pos += suoi
            }
            if (ef.forzaCambio) {
                val panca = avv.panchina()
                if (panca.isNotEmpty()) cambia(1 - k, panca.random(caso), guscio = false)
            }
        }
        if (me.vivo) for (pp in ef.pos) if (me.pos.add(pp)) eventi += Evento.Segnato(me, pp.nome, true)
    }

    private fun suDiSe(s: Squadra, me: Lottatore, ef: Effetto, q: Double) {
        for (pp in ef.pos) if (me.pos.add(pp)) eventi += Evento.Segnato(me, pp.nome, true)
        if (ef.cura > 0) { me.cura(ef.cura); eventi += Evento.Cura(me, me.pv) }
        ef.curaTurni?.let { me.cure += doubleArrayOf(it.first, it.second.toDouble()) }
        // QTE dei supporti: Rovistare +3/+1 Fiato invece di +2; Arrampicata perfetta +1 Fiato, mancata Carico solo x1,25
        val extra = if (q > Regole.QTE_BUONO) 1 else if (q < Regole.QTE_BUONO && ef.fiato > 0) -1 else 0
        if (ef.fiato > 0 || extra > 0) s.fiato = min(Regole.FIATO_MAX, s.fiato + ef.fiato + extra)
        if (q < Regole.QTE_BUONO && Positivo.CARICO in ef.pos) me.caricoForza = 1.25
        if (ef.pulisci) me.neg.clear()
        if (ef.viaImpigliato) me.neg.remove(Segno.IMPIGLIATO)
        if (ef.letargo) me.salta = true
        if (ef.aculei) me.aculei = 2
    }

    private fun fineTurno() {
        for (k in 0..1) {
            val s = sq[k]
            val m = s.attivo
            if (m.vivo) {
                val dosi = m.neg[Segno.AVVELENATO] ?: 0
                if (dosi > 0) {
                    val v = max(1, (m.pvMax * Regole.VELENO_DOSE * dosi).roundToInt())
                    m.pv -= v
                    dici("${m.nome} soffre per il veleno.")
                    eventi += Evento.Danno(m, v, m.pv)
                    if (!m.vivo) { dici("${m.nome} è fuori combattimento!"); eventi += Evento.Ko(m) }
                }
                if (m.vivo && m.cure.isNotEmpty()) {
                    for (c in m.cure) { m.cura(c[0]); c[1] -= 1.0 }
                    eventi += Evento.Cura(m, m.pv)
                }
                m.cure.removeAll { it[1] <= 0 }
                for (seg in m.neg.keys.toList()) {
                    if (seg != Segno.AVVELENATO && seg !in m.nuovi) {
                        val n = m.neg.getValue(seg) - 1
                        if (n <= 0) m.neg.remove(seg) else m.neg[seg] = n
                    }
                }
                m.nuovi.clear()
                m.aculei = max(0, m.aculei - 1)
            }
            if (!m.vivo && s.viva()) migliorCambio(k)?.let { cambia(k, it, guscio = false) }
        }
    }
}
