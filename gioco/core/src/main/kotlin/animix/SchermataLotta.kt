package animix

import animix.regole.Allenatore
import animix.regole.Attacco
import animix.regole.Catalogo
import animix.regole.Azione
import animix.regole.Esemplare
import animix.regole.Evento
import animix.regole.GenerePalestra
import animix.regole.IaEsperta
import animix.regole.IaNpc
import animix.regole.Lotta
import animix.regole.Lottatore
import animix.regole.Missioni
import animix.regole.Oggetti
import animix.regole.Personaggi
import animix.regole.Qte
import animix.regole.Regole
import animix.regole.Ruolo
import animix.regole.Segno
import animix.regole.Squadra
import animix.regole.StatoPalestra
import animix.regole.Tempo
import animix.regole.Tipo
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.viewport.FitViewport
import kotlin.math.roundToInt
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Contro chi si lotta. */
sealed class Sfida {
    class Selvatico(val e: Esemplare, val posto: String) : Sfida()
    class Npc(
        val allenatore: Allenatore,
        val squadra: List<Esemplare>,
        val palestra: StatoPalestra? = null,
        /** Energia dei difensori di una palestra di un giocatore. */
        val energie: List<Double> = emptyList(),
    ) : Sfida()

    /** Sfida tra due giocatori online: [io] = 0 se l'ho proposta io, 1 se l'ho accettata. */
    class Giocatore(
        val id: Long, val da: String, val a: String, val io: Int,
        val squadraDa: List<Pair<Esemplare, Double>>, val squadraA: List<Pair<Esemplare, Double>>, val seme: Long,
    ) : Sfida()
}

/**
 * La lotta a turni: i primi 3 animali in piedi della squadra contro un selvatico, un allenatore o una palestra.
 * Sopra si vede cosa farà l'avversario, sotto i 5 attacchi con il costo in Fiato. Gli attacchi con un QTE
 * fanno partire il minigioco prima del turno.
 */
class SchermataLotta(
    private val gioco: AnimixGioco,
    private val sfida: Sfida,
    private val alFinire: (vinto: Boolean) -> Unit,
) : ScreenAdapter() {
    private val cam = OrthographicCamera()
    private val vista = FitViewport(640f, 360f, cam)
    private val g = gioco.grafica
    private val d = Disegno(gioco.batch, gioco.font, g)
    private val tocco = Vector2()
    private val p = gioco.partita
    private val caso = gioco.caso

    private val pvp = sfida as? Sfida.Giocatore
    /** Quale squadra guido: 0 = la prima, 1 = la seconda (nelle sfide accettate). */
    private val io = pvp?.io ?: 0
    private val miei: List<Esemplare> = when (sfida) {
        is Sfida.Giocatore -> (if (io == 0) sfida.squadraDa else sfida.squadraA).map { it.first }
        else -> p.inLotta()
    }
    private val loro: List<Esemplare> = when (sfida) {
        is Sfida.Selvatico -> listOf(sfida.e)
        is Sfida.Npc -> sfida.squadra
        is Sfida.Giocatore -> (if (io == 0) sfida.squadraA else sfida.squadraDa).map { it.first }
    }
    private var qteGiocatore = Regole.QTE_BUONO
    private val qteTurno = doubleArrayOf(Regole.QTE_BUONO, Regole.QTE_BUONO)
    private val lotta = if (pvp != null) Lotta(
        Squadra(pvp.squadraDa.map { (e, m) -> Lottatore(e, moltAtt = m, moltDif = m) }, null) { _, _, _ -> qteTurno[0] },
        Squadra(pvp.squadraA.map { (e, m) -> Lottatore(e, moltAtt = m, moltDif = m) }, null) { _, _, _ -> qteTurno[1] },
        kotlin.random.Random(pvp.seme),
    ) else Lotta(
        Squadra(miei.map { Lottatore(it, pieno = false, moltAtt = p.bonusLotta(it.tipo), moltDif = p.bonusLotta(it.tipo)) }, null)
            { _, _, _ -> qteGiocatore },
        Squadra(loro.mapIndexed { i, e -> Lottatore(e, energia = (sfida as? Sfida.Npc)?.energie?.getOrNull(i) ?: 1.0) }, IaNpc(caso), Qte::ia),
        caso,
    )
    private val noi get() = lotta.sq[io]
    private val voi get() = lotta.sq[1 - io]
    // sfide tra giocatori: 20 secondi per scegliere, poi si aspetta la mossa dell'altro
    private var attesa = false
    private var tempoTurno = 0f
    private var tempoAttesa = 0f
    private var tempoControllo = 0f
    private var controlloInCorso = false

    // ---------------------------------------------------------------- animazioni: un evento del turno alla volta
    private val coda = ArrayDeque<Evento>()
    private var corrente: Evento? = null
    private var durata = 0f
    private var tEvento = 0f
    private var dopo: (() -> Unit)? = null
    private var veloce = false
    private val pvMostrati = HashMap<Lottatore, Float>()
    private val pvPrima = HashMap<Lottatore, Float>()
    private val mostrato = intArrayOf(0, 0)
    private val spariti = HashSet<Lottatore>()
    private class Numero(val testo: String, val colore: Color, val x: Float, val y: Float, var t: Float = 0f)
    private val numeri = mutableListOf<Numero>()
    private val animando get() = corrente != null || coda.isNotEmpty() || dopo != null

    /** Com'è la lotta prima del turno: le animazioni partono da qui. */
    private fun istantanea() {
        for (k in 0..1) {
            mostrato[k] = lotta.sq[k].i
            for (l in lotta.sq[k].membri) pvMostrati[l] = l.pv.coerceAtLeast(0).toFloat()
        }
        spariti.clear()
        for (k in 0..1) for (l in lotta.sq[k].membri) if (!l.vivo) spariti += l
    }

    private fun anima(poi: () -> Unit) {
        coda.addAll(lotta.eventi)
        dopo = poi
        veloce = false
        bottoni = emptyList()
    }

    /** Salta le animazioni (per le prove automatiche). */
    private fun saltaAnimazioni() {
        coda.clear()
        corrente = null
        dopo?.let { dopo = null; istantanea(); it() }
    }

    private fun lato(l: Lottatore) = if (l in lotta.sq[0].membri) 0 else 1
    private fun mioLato(l: Lottatore) = lato(l) == io
    private fun centro(l: Lottatore) = if (mioLato(l)) Vector2(175f, 192f) else Vector2(505f, 250f)

    private fun aggiornaAnimazione(delta: Float) {
        val dt = delta * if (veloce) 3f else 1f
        numeri.forEach { it.t += dt }
        numeri.removeAll { it.t > 0.9f }
        val c = corrente
        if (c != null) {
            tEvento += dt
            val f = (tEvento / durata * 1.4f).coerceIn(0f, 1f)
            when (c) {
                is Evento.Danno -> pvMostrati[c.chi] = (pvPrima[c.chi] ?: 0f) + (c.pvDopo.coerceAtLeast(0) - (pvPrima[c.chi] ?: 0f)) * f
                is Evento.Cura -> pvMostrati[c.chi] = (pvPrima[c.chi] ?: 0f) + (c.pvDopo.coerceAtLeast(0) - (pvPrima[c.chi] ?: 0f)) * f
                else -> {}
            }
            if (tEvento >= durata) {
                when (c) {
                    is Evento.Danno -> pvMostrati[c.chi] = c.pvDopo.coerceAtLeast(0).toFloat()
                    is Evento.Cura -> pvMostrati[c.chi] = c.pvDopo.coerceAtLeast(0).toFloat()
                    is Evento.Ko -> spariti += c.chi
                    else -> {}
                }
                corrente = null
            }
            return
        }
        val prossimo = coda.removeFirstOrNull()
        if (prossimo != null) { inizia(prossimo); return }
        dopo?.let { poi ->
            dopo = null
            istantanea()
            poi()
        }
    }

    private fun inizia(e: Evento) {
        corrente = e
        tEvento = 0f
        durata = when (e) {
            is Evento.Testo -> 0.3f
            is Evento.Colpo -> 0.5f
            is Evento.Danno -> 0.6f
            is Evento.Cura -> 0.5f
            is Evento.Mancato -> 0.5f
            is Evento.Segnato -> 0.4f
            is Evento.Ko -> 0.8f
            is Evento.Entra -> 0.55f
        }
        when (e) {
            is Evento.Testo -> aggiungi(e.testo)
            is Evento.Danno -> {
                pvPrima[e.chi] = pvMostrati[e.chi] ?: e.chi.pv.toFloat()
                val c = centro(e.chi)
                val colore = if (e.forte) Color.valueOf("ffca28") else if (e.debole) Color.valueOf("b0bec5") else Color.valueOf("ff5252")
                numeri += Numero("-${e.quanto}" + if (e.forte) "!" else "", colore, c.x, c.y + 30f)
            }
            is Evento.Cura -> {
                pvPrima[e.chi] = pvMostrati[e.chi] ?: e.chi.pv.toFloat()
                val c = centro(e.chi)
                numeri += Numero("+", Color.valueOf("69f0ae"), c.x, c.y + 30f)
            }
            is Evento.Mancato -> {
                val bersaglio = lotta.sq[1 - lato(e.chi)].membri[mostrato[1 - lato(e.chi)]]
                val c = centro(bersaglio)
                numeri += Numero("Mancato!", Color.valueOf("cfd8dc"), c.x, c.y + 30f)
            }
            is Evento.Segnato -> {
                val c = centro(e.chi)
                numeri += Numero(e.nome, if (e.buono) Color.valueOf("80d8ff") else Color.valueOf("ffab40"), c.x, c.y + 44f)
            }
            is Evento.Entra -> mostrato[e.lato] = e.indice
            else -> {}
        }
    }

    /** Un animale in campo, con l'animazione del momento: scatto, colpo, KO, entrata. */
    private fun disegnaAnimale(l: Lottatore, respiro: Float) {
        if (l in spariti) return
        val mio = mioLato(l)
        val w = if (mio) 140f else 100f
        var x = if (mio) 105f else 455f
        var y = if (mio) 122f - respiro else 200f + respiro
        var alfa = 1f
        var tinta = Color.WHITE
        val e = corrente
        val p = if (durata > 0f) (tEvento / durata).coerceIn(0f, 1f) else 1f
        val verso = if (mio) 1f else -1f
        when {
            e is Evento.Colpo && e.chi === l -> { val k = sin(p * PI.toFloat()); x += verso * 34f * k; y += verso * 14f * k }
            e is Evento.Danno && e.chi === l -> {
                x += sin(tEvento * 70f) * 6f * (1f - p)
                if ((tEvento * 18f).toInt() % 2 == 0) tinta = Color(1f, 0.4f, 0.4f, 1f)
            }
            e is Evento.Ko && e.chi === l -> { alfa = 1f - p; y -= 24f * p }
            e is Evento.Entra && lato(l) == e.lato && lotta.sq[e.lato].membri.getOrNull(e.indice) === l -> x -= verso * 180f * (1f - p)
            e is Evento.Cura && e.chi === l -> tinta = Color(0.6f, 1f, 0.6f, 1f).lerp(Color.WHITE, abs(sin(tEvento * 12f)))
        }
        val b = gioco.batch
        b.color = Color(tinta.r, tinta.g, tinta.b, alfa)
        val t = g.animale(l.specie)
        if (mio) b.draw(t, x, y, w, w) else b.draw(t, x + w, y, -w, w)
        b.color = Color.WHITE
        // lampo del colpo sul bersaglio, del colore del tipo
        if (e is Evento.Colpo && e.chi === l && p > 0.45f && (e.attacco.potenza ?: 0) > 0) {
            val bersaglio = lotta.sq[1 - lato(l)].membri[mostrato[1 - lato(l)]]
            val c = centro(bersaglio)
            val q = (p - 0.45f) / 0.55f
            val colore = Grafica.coloreTipo(e.attacco.tipo)
            d.cerchio(c.x, c.y, 10f + 34f * q, Color(colore.r, colore.g, colore.b, 0.55f * (1f - q)))
            d.cerchio(c.x, c.y, 4f + 14f * q, Color(1f, 1f, 1f, 0.8f * (1f - q)))
        }
        if (e is Evento.Cura && e.chi === l) for (k in 0..5) {
            val a = k * 1.05f + tEvento * 3f
            d.cerchio(x + w / 2 + cos(a) * w * 0.3f, y + w * 0.3f + tEvento * 60f + k * 4f, 2.5f, Color(0.5f, 1f, 0.6f, 1f - p))
        }
    }
    private val log = ArrayDeque<String>()
    private var bottoni = listOf<Bottone>()
    private var menu = "attacchi" // attacchi, cambio, zaino
    private var fine: List<String>? = null
    private var vinto = false
    private var minigioco: Minigioco? = null
    private var azioneInAttesa: Azione? = null
    /** L'attacco da cui ci si difende con il minigioco. */
    private var difesaDa: Attacco? = null
    /** Sfide online: la mia difesa di questo turno è già partita. */
    private var difesaInviata = false

    /** L'attacco che un'azione lancia sull'avversario, se ha un QTE di difesa. */
    private fun colpoConQte(az: Azione?): Attacco? = when (az) {
        is Azione.Mossa -> az.attacco.takeIf { !it.effetto.prepara }
        is Azione.Carica -> az.attacco
        else -> null
    }?.takeIf { Lotta.colpisceAvversario(it) }

    private fun avviaDifesa(colpo: Attacco) {
        difesaDa = colpo
        // il ritmo dipende dalla Velocità di chi attacca: più è veloce, più è difficile difendersi
        minigioco = Minigioco.crea(colpo.qte!!, Minigioco.ritmo(voi.attivo.vel()), caso, colpo.nome)
        bottoni = emptyList()
    }
    private var tempoFine = 0f

    init {
        when (sfida) {
            is Sfida.Selvatico -> aggiungi("Animale selvatico: ${sfida.e.nome}, Lv ${sfida.e.livello} (${sfida.e.specie.rarita.nome.lowercase()})")
            is Sfida.Npc -> aggiungi("${sfida.allenatore.nome}: \"${sfida.allenatore.frase}\"")
            is Sfida.Giocatore -> aggiungi("Sfida contro ${if (io == 0) sfida.a else sfida.da}: scegliete insieme, 20 secondi a turno.")
        }
        lotta.inizioTurno()
        aggiornaBottoni()
        istantanea()
        // prove su PC: i turni automatici; l'ultimo resta animato
        if (pvp == null) repeat(gioco.opzioni.turni) { n ->
            if (fine == null && !animando) { gioca(IaEsperta().scegli(lotta, 0)); if (n < gioco.opzioni.turni - 1) saltaAnimazioni() }
        }
        gioco.opzioni.qte?.let { minigioco = Minigioco.crea(it, 1f, caso, "") }
    }

    private fun aggiungi(s: String) {
        log.addLast(s)
        while (log.size > 4) log.removeFirst()
    }

    private fun aggiornaBottoni() {
        val me = noi.attivo
        val fiato = noi.fiato
        val nuovi = mutableListOf<Bottone>()
        if (fine != null || attesa || animando) { bottoni = emptyList(); return }
        fun posto(n: Int) = Pair(330f + (n % 2) * 152f, 72f - (n / 2) * 34f)
        when (menu) {
            "cambio" -> {
                noi.panchina().forEachIndexed { n, j ->
                    val x = noi.membri[j]
                    val (bx, by) = posto(n)
                    nuovi += Bottone(bx, by, 146f, 30f, "${x.nome} ${x.pv}/${x.pvMax}", Grafica.coloreTipo(x.tipo)) { scegli(Azione.Cambio(j)) }
                }
                nuovi += Bottone(330f + 152f, 4f, 146f, 30f, "Indietro", Color.DARK_GRAY) { menu = "attacchi"; aggiornaBottoni() }
            }
            "zaino" -> {
                val oggetti = listOf(Triple("brodo", 0.25, false), Triple("kit", 0.6, false), Triple("sciroppo", 0.0, true))
                oggetti.forEachIndexed { n, (id, cura, pulisci) ->
                    val o = Oggetti.da(id)
                    val (bx, by) = posto(n)
                    nuovi += Bottone(bx, by, 146f, 30f, "${o.nome} (${p.quanti(id)})", Color.valueOf("00796b"), p.quanti(id) > 0) {
                        p.togliOggetto(id)
                        scegli(Azione.Usa(o.nome, cura, pulisci))
                    }
                }
                nuovi += Bottone(330f + 152f, 4f, 146f, 30f, "Indietro", Color.DARK_GRAY) { menu = "attacchi"; aggiornaBottoni() }
            }
            else -> {
                me.mosse.forEachIndexed { n, att ->
                    val costo = me.costo(att)
                    val (bx, by) = posto(n)
                    nuovi += Bottone(bx, by, 146f, 30f, "${att.nome} ($costo)", Grafica.coloreTipo(att.tipo), costo <= fiato) {
                        scegli(if (me.preparando === att) Azione.Carica(att) else Azione.Mossa(att))
                    }
                }
                val puoCambiare = noi.panchina().isNotEmpty() && Segno.IMPIGLIATO !in me.neg
                nuovi += Bottone(330f + 152f, 4f, 72f, 30f, "Cambia", Color.valueOf("37474f"), puoCambiare) { menu = "cambio"; aggiornaBottoni() }
                if (pvp == null) nuovi += Bottone(330f + 152f + 74f, 4f, 72f, 30f, "Zaino", Color.valueOf("00796b")) { menu = "zaino"; aggiornaBottoni() }
                if (sfida is Sfida.Selvatico) nuovi += Bottone(250f, 4f, 72f, 30f, "Scappa", Color.valueOf("6d4c41")) { scappa() }
            }
        }
        // un attacco in preparazione si lancia da solo il turno dopo
        me.preparando?.let { prep ->
            nuovi.clear()
            nuovi += Bottone(330f, 72f, 298f, 30f, "Colpisci con ${prep.nome}!", Grafica.coloreTipo(prep.tipo)) { scegli(Azione.Carica(prep)) }
        }
        if (me.salta) {
            nuovi.clear()
            nuovi += Bottone(330f, 72f, 298f, 30f, "${me.nome} riposa (Letargo)", Color.DARK_GRAY) { scegli(Azione.Salta) }
        }
        bottoni = nuovi
    }

    /** Il giocatore ha scelto: se l'attacco ha un QTE, prima si gioca il minigioco. */
    /**
     * Il giocatore ha scelto. Se l'avversario sta per colpire con un attacco che ha un QTE (si vede in anticipo),
     * prima si gioca il QTE di difesa, poi il turno.
     */
    private fun scegli(azione: Azione) {
        val colpo = if (pvp == null) colpoConQte(lotta.intenzioni[1]) else null
        if (colpo != null) {
            azioneInAttesa = azione
            avviaDifesa(colpo)
            return
        }
        gioca(azione)
    }

    private fun gioca(azione: Azione) {
        menu = "attacchi"
        if (pvp != null) { invia(azione); return }
        istantanea()
        lotta.giocaTurno(azione)
        qteGiocatore = Regole.QTE_BUONO
        anima {
            val esito = lotta.esito
            if (esito != null) concludi(esito) else lotta.inizioTurno()
            aggiornaBottoni()
        }
    }

    // ---------------------------------------------------------------- sfide tra giocatori

    private val mioNome get() = gioco.online?.nome ?: ""
    private val avversario get() = pvp?.let { if (io == 0) it.a else it.da } ?: ""

    private fun codifica(a: Azione) = when (a) {
        is Azione.Mossa -> "M:${a.attacco.nome}"
        is Azione.Carica -> "C:${a.attacco.nome}"
        is Azione.Cambio -> "S:${a.indice}"
        else -> "R"
    }

    private fun decodifica(t: String): Azione = runCatching {
        when {
            t.startsWith("M:") -> Azione.Mossa(Catalogo.attacco(t.substring(2)))
            t.startsWith("C:") -> Azione.Carica(Catalogo.attacco(t.substring(2)))
            t.startsWith("S:") -> Azione.Cambio(t.substring(2).toInt())
            else -> Azione.Salta
        }
    }.getOrDefault(Azione.Salta)

    /** La mossa che si fa da sola se scade il tempo: l'attacco che costa meno. */
    private fun mossaDiDefault(): Azione {
        val me = noi.attivo
        if (me.salta) return Azione.Salta
        me.preparando?.let { return Azione.Carica(it) }
        return me.mosse.filter { me.costo(it) <= noi.fiato }.minByOrNull { me.costo(it) }?.let { Azione.Mossa(it) } ?: Azione.Salta
    }

    private fun invia(azione: Azione) {
        val sf = pvp ?: return
        val online = gioco.online ?: return
        attesa = true
        tempoAttesa = 0f
        bottoni = emptyList()
        val qte = qteGiocatore
        qteGiocatore = Regole.QTE_BUONO
        online.chiama("mossa_sfida", mapOf("p_id" to sf.id, "p_turno" to lotta.turno, "p_azione" to codifica(azione), "p_qte" to qte),
            errore = { e -> aggiungi(e.messaggio) }) { controllaMosse(it) }
    }

    /** Manda il risultato della mia difesa: è una riga del turno con il numero negativo. */
    private fun inviaDifesa(q: Double) {
        val sf = pvp ?: return
        val online = gioco.online ?: return
        difesaInviata = true
        online.chiama("mossa_sfida", mapOf("p_id" to sf.id, "p_turno" to -lotta.turno, "p_azione" to "D", "p_qte" to q),
            errore = { e -> aggiungi(e.messaggio) }) { controllaMosse(it) }
    }

    private fun controlla() {
        val sf = pvp ?: return
        val online = gioco.online ?: return
        if (controlloInCorso) return
        controlloInCorso = true
        online.chiama("sfida", mapOf("p_id" to sf.id), errore = { controlloInCorso = false }) { controlloInCorso = false; controllaMosse(it) }
    }

    private fun controllaMosse(j: com.badlogic.gdx.utils.JsonValue) {
        val sf = pvp ?: return
        if (fine != null) return
        if (j.getString("stato", "") == "finita") {
            val v = j.getString("vincitore", "") ?: ""
            vinto = v == mioNome
            fine = listOf(if (vinto) "$avversario si è ritirato: vinci tu." else if (v.isEmpty()) "La sfida è finita pari." else "La sfida è finita: ha vinto $v.")
            bottoni = emptyList()
            return
        }
        if (!attesa) return
        val righe = (j.getString("mosse", "") ?: "").lines().mapNotNull { r -> r.split('|').takeIf { it.size >= 4 } }
        fun del(turno: Int) = righe.filter { it[0].toIntOrNull() == turno }.associate { it[1] to (it[2] to (it[3].toDoubleOrNull() ?: 1.0)) }
        val mosse = del(lotta.turno)
        val md = mosse[sf.da] ?: return
        val ma = mosse[sf.a] ?: return
        // fase di difesa: se l'altro mi colpisce con un attacco con QTE, mi difendo con il minigioco
        if (!difesaInviata) {
            if (minigioco != null) return
            val colpo = colpoConQte(decodifica(if (io == 0) ma.first else md.first))
            tempoAttesa = 0f
            if (colpo != null) avviaDifesa(colpo) else inviaDifesa(Regole.QTE_BUONO)
            return
        }
        val difese = del(-lotta.turno)
        val dd = difese[sf.da] ?: return
        val da = difese[sf.a] ?: return
        attesa = false
        difesaInviata = false
        qteTurno[0] = dd.second
        qteTurno[1] = da.second
        lotta.intenzioni[1] = decodifica(ma.first)
        istantanea()
        lotta.giocaTurno(decodifica(md.first))
        anima {
            val esito = lotta.esito
            if (esito != null) concludiPvp(esito) else { lotta.inizioTurno(); tempoTurno = 0f }
            aggiornaBottoni()
        }
    }

    private fun aggiornaPvp(delta: Float) {
        if (pvp == null || fine != null || animando) return
        if (attesa) {
            if (minigioco != null) return
            tempoAttesa += delta
            tempoControllo += delta
            if (tempoControllo >= 1f) { tempoControllo = 0f; controlla() }
            if (tempoAttesa > 60f) {
                // l'altro non risponde da un minuto: vinci a tavolino
                gioco.online?.chiama("fine_sfida", mapOf("p_id" to pvp.id, "p_vincitore" to mioNome)) {}
                vinto = true
                fine = listOf("$avversario non risponde da un minuto: vinci a tavolino.")
                bottoni = emptyList()
            }
        } else {
            tempoTurno += delta
            if (tempoTurno > 20f && minigioco == null) gioca(mossaDiDefault())
        }
    }

    private fun concludiPvp(esito: Double) {
        val sf = pvp ?: return
        val pari = esito == 0.5
        vinto = (esito == 1.0 && io == 0) || (esito == 0.0 && io == 1)
        val righe = mutableListOf<String>()
        if (vinto) {
            righe += "Hai battuto $avversario!"
            val xp = loro.sumOf { Regole.xpVittoria(it.livello, it.specie.rarita) }
            for (j in noi.entrati) {
                val vero = p.tutti().firstOrNull { it.id == miei[j].id } ?: continue
                val saliti = p.aggiungiXp(vero, xp)
                righe += "${vero.nome} prende $xp di esperienza" + if (saliti > 0) " e sale al livello ${vero.livello}!" else "."
            }
            if (p.aggiungiXpAllenatore(xp) > 0) righe += "Sali al livello ${p.livelloAllenatore} come allenatore!"
        } else righe += if (pari) "La sfida è finita pari." else "Ha vinto $avversario."
        gioco.online?.chiama("fine_sfida", mapOf("p_id" to sf.id, "p_vincitore" to if (pari) "" else if (vinto) mioNome else avversario)) {}
        righe += p.annunci
        p.annunci.clear()
        fine = righe
        gioco.salva()
    }

    private fun scappa() {
        salvaPv()
        fine = listOf("Sei scappato.")
        vinto = false
        bottoni = emptyList()
        gioco.salva()
    }

    private fun salvaPv() {
        noi.membri.forEachIndexed { i, l -> miei[i].pv = l.pv.coerceIn(0, l.pvMax) }
    }

    private fun concludi(esito: Double) {
        salvaPv()
        val ora = gioco.ora()
        val righe = mutableListOf<String>()
        vinto = esito == 1.0
        val npc = sfida as? Sfida.Npc
        if (vinto) {
            righe += "Hai vinto!"
            var xp = loro.sumOf { Regole.xpVittoria(it.livello, it.specie.rarita) }
            if (p.integratore > 0) { xp = (xp * 1.5).roundToInt(); p.integratore-- }
            for (j in noi.entrati) {
                val e = miei[j]
                val saliti = p.aggiungiXp(e, xp)
                righe += "${e.nome} prende $xp di esperienza" + if (saliti > 0) " e sale al livello ${e.livello}!" else "."
            }
            val prima = p.livelloAllenatore
            if (p.aggiungiXpAllenatore(xp) > 0) {
                righe += "Sali al livello ${p.livelloAllenatore} come allenatore!"
                if (Regole.LIVELLI_ABILITA.any { it in (prima + 1)..p.livelloAllenatore }) righe += "Nuova abilità: scegli il tipo nel menu Allenatore."
            }
            if (noi.colpiForti > 0) p.evento("vittoria_tipo")
            when (sfida) {
                is Sfida.Selvatico -> {
                    val s = sfida.e.specie
                    righe += p.aggiungiAnimale(s, 1)
                    p.evento("vittoria_selvatico")
                    p.evento("cattura")
                    if (s.tipo == Missioni.tipoDelGiorno(Tempo.giorno(ora))) p.evento("cattura_tipo_giorno")
                    if (Tempo.notte(ora)) p.evento("cattura_notte")
                    if (s.tipo == Tipo.ACQUA && sfida.posto == "Piscina") p.evento("cattura_acqua_piscina")
                    if (p.tipiOggi.add(s.tipo)) p.evento("cattura_tipo_nuovo")
                    val casa = Personaggi.GIOCATORI[p.nome] ?: "stazione"
                    if (Personaggi.citta(p.zona) != Personaggi.citta(casa)) p.evento("cattura_lontano")
                    if (s.rarita >= animix.regole.Rarita.RARO) p.nota("Hai catturato ${s.nome} (${s.rarita.nome.lowercase()})!")
                }
                is Sfida.Giocatore -> {}
                is Sfida.Npc -> {
                    val a = sfida.allenatore
                    val palestra = sfida.palestra
                    if (palestra != null) {
                        gioco.online?.chiama("conquista", mapOf("p_id" to palestra.def.id, "p_vinto" to true)) {}
                        p.conquista(palestra, ora)
                        righe += "${palestra.def.nome} è tua! Metti fino a 3 difensori per lo stipendio."
                        if (palestra.def.genere == GenerePalestra.BOSS) righe += "Hai battuto ${a.nome}: prendi la medaglia!"
                    } else {
                        p.ultimaLotta[a.id] = Tempo.giorno(ora)
                        if (p.battuti.add(a.id)) {
                            p.coin += Regole.PRIMA_VITTORIA_COIN
                            righe += "Prima vittoria contro ${a.nome}: +${Regole.PRIMA_VITTORIA_COIN} coin!"
                        }
                        p.evento("allenatore")
                        if (a.id == "nane") p.evento("nane")
                    }
                }
            }
        } else {
            righe += if (esito == 0.0) "Hai perso..." else "La lotta è finita pari."
            if (npc != null && npc.palestra == null) p.ultimaLotta[npc.allenatore.id] = Tempo.giorno(ora)
            // una palestra di un giocatore che resiste: lui conta una difesa (missione Muro)
            if (npc?.palestra != null) gioco.online?.chiama("conquista", mapOf("p_id" to npc.palestra.def.id, "p_vinto" to false)) {}
            if (p.squadra.none { it.pv > 0 }) {
                p.sconfitta()
                righe += "Tutta la squadra è a terra: torni a casa e gli animali riprendono metà dei PV."
            }
        }
        righe += p.annunci
        p.annunci.clear()
        fine = righe
        gioco.salva()
    }

    override fun show() {
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(x: Int, y: Int, pointer: Int, button: Int): Boolean {
                vista.unproject(tocco.set(x.toFloat(), y.toFloat()))
                minigioco?.let { it.giu(tocco.x, tocco.y, pointer + 1); return true }
                if (fine != null) {
                    if (tempoFine > 0.4f) alFinire(vinto)
                    return true
                }
                if (animando) { veloce = true; return true }
                bottoni.firstOrNull { it.attivo && it.contiene(tocco.x, tocco.y) }?.azione?.invoke()
                return true
            }

            override fun touchDragged(x: Int, y: Int, pointer: Int): Boolean {
                vista.unproject(tocco.set(x.toFloat(), y.toFloat()))
                minigioco?.trascina(tocco.x, tocco.y)
                return true
            }

            override fun touchUp(x: Int, y: Int, pointer: Int, button: Int): Boolean {
                vista.unproject(tocco.set(x.toFloat(), y.toFloat()))
                minigioco?.su(tocco.x, tocco.y)
                return true
            }

            override fun keyDown(keycode: Int): Boolean {
                minigioco?.tasto(keycode)
                return true
            }
        }
    }

    override fun resize(w: Int, h: Int) = vista.update(w, h, true)

    private fun sfondo(): Pair<String, String> {
        val notte = Tempo.notte(gioco.ora())
        val (cielo, suolo) = when ((sfida as? Sfida.Selvatico)?.posto ?: gioco.partita.zona) {
            "Piscina" -> "8fc9e8" to "6fa0c0"
            "Castello", "centro" -> "b3d4ec" to "a89f90"
            "Città Fiera", "cittafiera" -> "c5d8e8" to "9e9e9e"
            "Pasian di Prato", "pasian" -> "a9dcf2" to "8cbf5a"
            "Gorizia", "gorizia", "Parco di Gorizia" -> "a9cfe8" to "7cb86a"
            "Strade", "Stazioni", "Centro", "Case" -> "b3d4ec" to "8d8d8d"
            else -> "a9dcf2" to "7cc06a"
        }
        return if (notte) "1d2747" to "3b4a3b" else cielo to suolo
    }

    override fun render(delta: Float) {
        if (fine != null) tempoFine += delta
        aggiornaAnimazione(delta)
        aggiornaPvp(delta)
        minigioco?.let { m ->
            m.aggiorna(delta)
            val esito = m.esito
            if (esito != null) {
                minigioco = null
                val testo = when { esito > 1.0 -> "perfetta!"; esito < 1.0 -> "mancata..."; else -> "buona" }
                aggiungi("Difesa $testo")
                if (pvp != null && difesaDa != null) inviaDifesa(esito)
                else {
                    qteGiocatore = esito
                    azioneInAttesa?.let { gioca(it) } ?: aggiornaBottoni()
                }
                azioneInAttesa = null
                difesaDa = null
            }
        }
        ScreenUtils.clear(Color.BLACK)
        vista.apply()
        val b = gioco.batch
        b.projectionMatrix = cam.combined
        b.begin()
        val (cielo, suolo) = sfondo()
        // cielo e terreno sfumati, con due pedane ovali per gli animali
        val c1 = Color.valueOf(cielo)
        val c2 = Color.valueOf(suolo)
        for (i in 0 until 20) d.rett(0f, 230f + i * 6.5f, 640f, 6.6f, Color(c1).lerp(Color.WHITE, 0.25f - i * 0.0125f))
        for (i in 0 until 15) d.rett(0f, 110f + i * 8f, 640f, 8.1f, Color(c2).lerp(Color.BLACK, 0.18f - i * 0.012f))
        val nemico = voi.membri[mostrato[1 - io]]
        val mio = noi.membri[mostrato[io]]
        b.color = Color(0f, 0f, 0f, 0.22f); b.draw(g.cerchio, 425f, 188f, 160f, 34f)
        b.color = Color(c2).lerp(Color.WHITE, 0.25f); b.draw(g.cerchio, 430f, 192f, 150f, 28f)
        b.color = Color(0f, 0f, 0f, 0.22f); b.draw(g.cerchio, 70f, 110f, 210f, 40f)
        b.color = Color(c2).lerp(Color.WHITE, 0.25f); b.draw(g.cerchio, 75f, 114f, 200f, 34f)
        b.color = Color.WHITE
        val respiro = sin(System.currentTimeMillis() / 400.0).toFloat() * 2f
        disegnaAnimale(nemico, respiro)
        disegnaAnimale(mio, respiro)
        if (sfida is Sfida.Npc) {
            b.draw(g.persona(sfida.allenatore.id), 590f, 230f, 36f, 60f)
            for (i in loro.indices) d.cerchio(457f + i * 14f, 293f, 5f, if (voi.membri[i].vivo) Color.valueOf("ef5350") else Color.DARK_GRAY)
        }

        scheda(nemico, voi, 14f, 300f, mostraIntenzione = pvp == null && !animando)
        scheda(mio, noi, 380f, 134f, mostraIntenzione = false)
        if (pvp != null && fine == null) {
            val testo = if (attesa) "Aspetto la mossa di ${if (io == 0) pvp.a else pvp.da}..." else "Scegli: ${maxOf(0, (20f - tempoTurno).toInt())} secondi"
            d.pillola(testo, 386f, 112f, if (attesa) Tema.SPENTO else Color.valueOf("b8860b"), 0.68f)
        }

        // numeri dei danni e nomi dei segni, che salgono e svaniscono
        for (n in numeri) {
            val a = (1f - n.t / 0.9f).coerceIn(0f, 1f)
            val w = d.larghezzaTesto(n.testo, 1.1f)
            d.testo(n.testo, n.x - w / 2, n.y + n.t * 40f, Color(n.colore.r, n.colore.g, n.colore.b, a), 1.1f)
        }

        // pannello in basso: racconto della lotta a sinistra, mosse a destra
        for (i in 0 until 11) d.rett(0f, i * 10f, 640f, 10.1f, Color(Tema.FONDO).lerp(Color.BLACK, 0.3f - i * 0.025f))
        d.pannello(6f, 6f, 238f, 98f, Tema.PANNELLO, ombra = false)
        var y = 98f
        for (riga in log) { d.testo(riga, 14f, y, Color.WHITE, 0.68f, 224f, Align.left, false); y -= 23f }
        for (bt in bottoni) bt.disegna(d, 0.7f)

        minigioco?.let { m ->
            d.rett(0f, 0f, 640f, 360f, Color(0f, 0f, 0f, 0.35f))
            d.pannello(110f, 100f, 420f, 236f, Color(0.07f, 0.09f, 0.13f, 0.94f))
            d.pannello(110f, 306f, 420f, 30f, Tema.INTESTAZIONE, ombra = false)
            val da = difesaDa?.let { "Difenditi da ${it.nome}! " } ?: ""
            d.testo("Difesa: ${m.nome}", 110f, 328f, Tema.ORO, 1f, 420f, Align.center)
            d.testo(da + m.istruzioni, 120f, 300f, Color.WHITE, 0.68f, 400f, Align.center, true)
            m.disegna(d)
        }

        fine?.let { righe ->
            val h = 56f + righe.size * 18f
            d.rett(0f, 0f, 640f, 360f, Color(0f, 0f, 0f, 0.35f))
            d.pannello(70f, 110f, 500f, h, Tema.PANNELLO)
            d.pannello(70f, 110f + h - 30f, 500f, 30f, if (vinto) Tema.VERDE else Tema.INTESTAZIONE, ombra = false)
            d.testo(righe.first(), 70f, 110f + h - 8f, Color.WHITE, 0.95f, 500f, Align.center)
            var yy = 110f + h - 40f
            for (r in righe.drop(1)) { d.testo(r, 80f, yy, Color.WHITE, 0.72f, 480f, Align.center); yy -= 18f }
            d.testo("Tocca per continuare", 70f, 128f, Tema.ORO, 0.72f, 500f, Align.center)
        }
        b.end()
    }

    private fun scheda(l: Lottatore, s: Squadra, x: Float, y: Float, mostraIntenzione: Boolean) {
        d.pannello(x, y - 4f, 246f, 56f, Color(0.09f, 0.12f, 0.19f, 0.9f))
        d.testo(l.nome, x + 10f, y + 46f, Color.WHITE, 0.82f, 120f, Align.left, false)
        val lw = minOf(120f, d.larghezzaTesto(l.nome, 0.82f))
        d.pillola("Lv ${l.livello}", x + 16f + lw, y + 34f, Color.valueOf("b8860b"), 0.58f)
        d.pillola(l.tipo.nome, x + 236f - d.larghezzaTesto(l.tipo.nome, 0.58f) - 14f, y + 34f, Grafica.coloreTipo(l.tipo), 0.58f)
        val pv = pvMostrati[l] ?: l.pv.toFloat()
        d.barra(x + 10f, y + 22f, 160f, 9f, pv / l.pvMax)
        d.testo("${maxOf(0, pv.toInt())}/${l.pvMax}", x + 176f, y + 32f, Tema.GRIGIO, 0.62f)
        for (i in 0 until Regole.FIATO_MAX) {
            d.cerchio(x + 15f + i * 12f, y + 10f, 4.5f, if (i < s.fiato) Color.valueOf("4fc3f7") else Color.valueOf("37474f"))
        }
        val segni = (l.neg.keys.map { it.nome } + l.pos.map { it.nome }).joinToString(", ")
        if (segni.isNotEmpty()) d.testo(segni, x + 84f, y + 20f, Color.valueOf("ffcc80"), 0.65f, 160f, Align.left, false)
        if (mostraIntenzione) {
            val testo = when (val a = lotta.intenzioni[1]) {
                is Azione.Mossa -> when {
                    a.attacco.effetto.prepara -> "Prepara ${a.attacco.nome}"
                    a.attacco.ruolo == Ruolo.SUPPORTO -> "Si difende: ${a.attacco.nome}"
                    a.attacco.ruolo == Ruolo.PREPARA -> "Mette un segno: ${a.attacco.nome}"
                    a.attacco.ruolo == Ruolo.BASE -> "Attacco debole: ${a.attacco.nome}"
                    else -> "Attacco forte: ${a.attacco.nome}"
                }
                is Azione.Carica -> "Colpisce con ${a.attacco.nome}!"
                is Azione.Cambio -> "Cambia animale"
                is Azione.Usa -> "Usa un oggetto"
                Azione.Salta -> "Riposa"
                null -> ""
            }
            if (testo.isNotEmpty()) {
                d.pannello(x, y - 28f, 246f, 20f, Color(0f, 0f, 0f, 0.62f), ombra = false, piccolo = true)
                val qte = if (colpoConQte(lotta.intenzioni[1]) != null) " (QTE di difesa)" else ""
                d.testo("Prossima mossa: $testo$qte", x + 8f, y - 13f, Tema.ORO, 0.66f, 232f, Align.left, false)
            }
        }
    }
}
