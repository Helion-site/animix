package animix

import animix.regole.Regole
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * I 12 quick time event (nota Quick time event). Ognuno dura pochi secondi e dà Perfetto, Buono o Mancato.
 * [ritmo] viene dalla Velocità di chi attacca: ×0,8 lento, ×1 normale, ×1,3 veloce, ×1,6 velocissimo.
 * Il campo di gioco è il riquadro centrale dello schermo di lotta (coordinate 640×360).
 */
abstract class Minigioco(val nome: String, val istruzioni: String, val ritmo: Float, protected val caso: Random) {
    protected val cx = 320f
    protected val cy = 205f
    protected var t = 0f
    var esito: Double? = null
        private set

    protected fun fine(punti: Int) {
        if (esito == null) esito = when (punti) { 2 -> Regole.QTE_PERFETTO; 1 -> Regole.QTE_BUONO; else -> Regole.QTE_MANCATO }
    }

    fun aggiorna(dt: Float) {
        if (esito != null) return
        t += dt
        passo(dt)
    }

    protected abstract fun passo(dt: Float)
    abstract fun disegna(d: Disegno)
    open fun giu(x: Float, y: Float, dita: Int) {}
    open fun trascina(x: Float, y: Float) {}
    open fun su(x: Float, y: Float) {}
    open fun tasto(k: Int) {}

    /** Direzione di uno scorrimento: 0 destra, 1 su, 2 sinistra, 3 giù. */
    protected fun direzione(dx: Float, dy: Float): Int? {
        if (hypot(dx, dy) < 25f) return null
        return if (abs(dx) > abs(dy)) (if (dx > 0) 0 else 2) else (if (dy > 0) 1 else 3)
    }

    protected fun tastoDirezione(k: Int) = when (k) {
        Input.Keys.RIGHT, Input.Keys.D -> 0
        Input.Keys.UP, Input.Keys.W -> 1
        Input.Keys.LEFT, Input.Keys.A -> 2
        Input.Keys.DOWN, Input.Keys.S -> 3
        else -> null
    }

    protected fun freccia(d: Disegno, x: Float, y: Float, dir: Int, colore: Color, lato: Float = 26f) {
        val testo = when (dir) { 0 -> ">"; 1 -> "^"; 2 -> "<"; else -> "v" }
        d.cornice(x - lato / 2, y - lato / 2, lato, lato, colore)
        d.testo(testo, x - lato / 2, y + 8f, Color.WHITE, 1.3f, lato, Align.center)
    }

    protected fun anello(d: Disegno, x: Float, y: Float, r: Float, colore: Color, punti: Int = 48) {
        for (i in 0 until punti) {
            val a = i * 2 * PI / punti
            d.rett(x + (r * cos(a)).toFloat() - 1.5f, y + (r * sin(a)).toFloat() - 1.5f, 3f, 3f, colore)
        }
    }

    companion object {
        val VERDE: Color = Color.valueOf("66bb6a")
        val GIALLO: Color = Color.valueOf("ffd54f")
        val ROSSO: Color = Color.valueOf("ef5350")
        val BIANCO: Color = Color.WHITE

        /** Ritmo dalla Velocità (Tabelle/Numeri di gioco). */
        fun ritmo(velocita: Double) = when {
            velocita < 40 -> 0.8f
            velocita < 80 -> 1f
            velocita < 120 -> 1.3f
            else -> 1.6f
        }

        fun crea(qte: String, ritmo: Float, caso: Random, attacco: String): Minigioco = when (qte) {
            "Mirino" -> Mirino(ritmo, caso)
            "Cerchio" -> Cerchio(ritmo, caso)
            "Raffica" -> Raffica(ritmo, caso)
            "Carica" -> Carica(ritmo, caso)
            "Freccia" -> Freccia(ritmo, caso)
            "Sequenza" -> Sequenza(ritmo, caso)
            "Traccia" -> Traccia(ritmo, caso)
            "Ritmo" -> Ritmo(ritmo, caso, if (attacco == "Mezzanotte") 12 else 4)
            "Equilibrio" -> Equilibrio(ritmo, caso)
            "Morsa" -> Morsa(ritmo, caso)
            "Scava" -> Scava(ritmo, caso)
            else -> PuntoDebole(ritmo, caso)
        }
    }
}

/** 1. Un mirino si muove sopra il bersaglio: tocca quando è al centro. */
class Mirino(ritmo: Float, caso: Random) : Minigioco("Mirino", "Tocca quando il mirino è al centro!", ritmo, caso) {
    private val fase = caso.nextFloat() * 6f
    private fun mx() = cx + 90f * sin((t * 2.1f * ritmo + fase).toDouble()).toFloat()
    private fun my() = cy + 50f * sin((t * 3.3f * ritmo + fase * 2).toDouble()).toFloat()
    override fun passo(dt: Float) { if (t > 4f) fine(0) }
    override fun giu(x: Float, y: Float, dita: Int) {
        val dist = hypot(mx() - cx, my() - cy)
        fine(if (dist < 10f) 2 else if (dist < 26f) 1 else 0)
    }
    override fun tasto(k: Int) { if (k == Input.Keys.SPACE) giu(0f, 0f, 1) }
    override fun disegna(d: Disegno) {
        anello(d, cx, cy, 26f, GIALLO)
        anello(d, cx, cy, 10f, VERDE, 20)
        val x = mx(); val y = my()
        d.rett(x - 16f, y - 1f, 32f, 3f, ROSSO)
        d.rett(x - 1f, y - 16f, 3f, 32f, ROSSO)
        anello(d, x, y, 12f, ROSSO, 24)
    }
}

/** 2. Un cerchio si stringe: tocca quando arriva sul bordo giusto. */
class Cerchio(ritmo: Float, caso: Random) : Minigioco("Cerchio", "Tocca quando il cerchio rosso tocca quello verde!", ritmo, caso) {
    private fun r() = 110f - t * 55f * ritmo
    override fun passo(dt: Float) { if (r() < 0f) fine(0) }
    override fun giu(x: Float, y: Float, dita: Int) {
        val e = abs(r() - 34f)
        fine(if (e < 5f) 2 else if (e < 14f) 1 else 0)
    }
    override fun tasto(k: Int) { if (k == Input.Keys.SPACE) giu(0f, 0f, 1) }
    override fun disegna(d: Disegno) {
        anello(d, cx, cy, 34f, VERDE)
        anello(d, cx, cy, r().coerceAtLeast(1f), ROSSO, 64)
    }
}

/** 3. Tocca più volte che puoi in 2 secondi. */
class Raffica(ritmo: Float, caso: Random) : Minigioco("Raffica", "Tocca lo schermo più volte che puoi!", ritmo, caso) {
    private val serve = when (ritmo) { 0.8f -> 8; 1f -> 10; 1.3f -> 13; else -> 16 }
    private var tocchi = 0
    override fun passo(dt: Float) {
        if (t > 2f) fine(if (tocchi >= serve) 2 else if (tocchi >= serve * 6 / 10) 1 else 0)
    }
    override fun giu(x: Float, y: Float, dita: Int) { tocchi++ }
    override fun tasto(k: Int) { if (k == Input.Keys.SPACE) tocchi++ }
    override fun disegna(d: Disegno) {
        d.testo("$tocchi / $serve", cx - 100f, cy + 30f, GIALLO, 2.2f, 200f, Align.center)
        d.barra(cx - 100f, cy - 30f, 200f, 12f, 1f - t / 2f)
    }
}

/** 4. Tieni premuto: la barra sale e poi scende. Rilascia nella zona verde. */
class Carica(ritmo: Float, caso: Random) : Minigioco("Carica", "Tieni premuto e rilascia nella zona verde!", ritmo, caso) {
    private var premuto = false
    private var tempoPremuto = 0f
    private val zona = 0.12f / ritmo
    private val inizioZona = 0.72f
    private fun livello(): Float {
        val x = (tempoPremuto * 0.6f * ritmo) % 2f
        return if (x < 1f) x else 2f - x
    }
    override fun passo(dt: Float) {
        if (premuto) tempoPremuto += dt
        if (t > 6f) fine(0)
    }
    override fun giu(x: Float, y: Float, dita: Int) { premuto = true }
    override fun su(x: Float, y: Float) {
        if (!premuto) return
        val l = livello()
        val centro = inizioZona + zona / 2
        fine(if (abs(l - centro) < zona / 4) 2 else if (l in inizioZona..(inizioZona + zona)) 1 else 0)
    }
    override fun tasto(k: Int) { if (k == Input.Keys.SPACE) { if (!premuto) premuto = true else su(0f, 0f) } }
    override fun disegna(d: Disegno) {
        val x = cx - 15f; val y = cy - 80f; val h = 160f
        d.rett(x, y, 30f, h, Color.valueOf("37474f"))
        d.rett(x, y + h * inizioZona, 30f, h * zona, VERDE)
        d.rett(x, y + h * (inizioZona + zona / 2) - 1f, 30f, 2f, BIANCO)
        d.rett(x + 6f, y, 18f, h * livello(), GIALLO)
    }
}

/** 5. Una freccia: scorri in quella direzione prima che sparisca. */
class Freccia(ritmo: Float, caso: Random) : Minigioco("Freccia", "Scorri il dito nella direzione della freccia!", ritmo, caso) {
    private val dir = caso.nextInt(4)
    private val durata = 1.4f / ritmo
    private var da: Pair<Float, Float>? = null
    override fun passo(dt: Float) { if (t > durata) fine(0) }
    override fun giu(x: Float, y: Float, dita: Int) { da = x to y }
    override fun trascina(x: Float, y: Float) {
        val (x0, y0) = da ?: return
        val g = direzione(x - x0, y - y0) ?: return
        fine(if (g != dir) 0 else if (t < durata / 2) 2 else 1)
    }
    override fun tasto(k: Int) { tastoDirezione(k)?.let { fine(if (it != dir) 0 else if (t < durata / 2) 2 else 1) } }
    override fun disegna(d: Disegno) {
        freccia(d, cx, cy, dir, if (t < durata / 2) VERDE else GIALLO, 60f)
        d.barra(cx - 60f, cy - 50f, 120f, 8f, 1f - t / durata)
    }
}

/** 6. Più frecce in fila: scorrile tutte, nell'ordine giusto. */
class Sequenza(ritmo: Float, caso: Random) : Minigioco("Sequenza", "Scorri tutte le frecce, nell'ordine!", ritmo, caso) {
    private val frecce = List(when (ritmo) { 0.8f -> 3; 1f -> 4; 1.3f -> 5; else -> 6 }) { caso.nextInt(4) }
    private val durata = 1.1f * frecce.size
    private var fatte = 0
    private var da: Pair<Float, Float>? = null
    override fun passo(dt: Float) { if (t > durata) fine(if (fatte >= frecce.size / 2) 1 else 0) }
    private fun prova(g: Int) {
        if (g != frecce[fatte]) { fine(0); return }
        fatte++
        if (fatte == frecce.size) fine(if (t < durata * 0.6f) 2 else 1)
    }
    override fun giu(x: Float, y: Float, dita: Int) { da = x to y }
    override fun trascina(x: Float, y: Float) {
        val (x0, y0) = da ?: return
        val g = direzione(x - x0, y - y0) ?: return
        da = null
        prova(g)
    }
    override fun tasto(k: Int) { tastoDirezione(k)?.let { prova(it) } }
    override fun disegna(d: Disegno) {
        val passo = 46f
        val x0 = cx - (frecce.size - 1) * passo / 2
        frecce.forEachIndexed { i, f -> freccia(d, x0 + i * passo, cy, f, if (i < fatte) VERDE else if (i == fatte) GIALLO else Color.GRAY, 36f) }
        d.barra(cx - 100f, cy - 50f, 200f, 8f, 1f - t / durata)
    }
}

/** 7. Segui una linea a spirale con il dito, senza uscire. */
class Traccia(ritmo: Float, caso: Random) : Minigioco("Traccia", "Tieni premuto e segui la spirale dall'inizio alla fine!", ritmo, caso) {
    private val punti = List(40) { i ->
        val a = i * 0.32f
        val r = 14f + i * 1.9f
        (cx + r * cos(a.toDouble()).toFloat()) to (cy + r * sin(a.toDouble()).toFloat() * 0.8f)
    }
    private val presi = BooleanArray(punti.size)
    private var fuori = 0f
    private var premuto = false
    private val durata = 4.5f / ritmo
    private fun prossimo() = presi.indexOfFirst { !it }.let { if (it < 0) punti.size else it }
    private fun valuta() {
        val f = presi.count { it }.toFloat() / punti.size
        fine(if (f >= 0.95f && fuori < 0.25f) 2 else if (f >= 0.6f) 1 else 0)
    }
    override fun passo(dt: Float) { if (t > durata) valuta() }
    override fun giu(x: Float, y: Float, dita: Int) { premuto = true; trascina(x, y) }
    override fun trascina(x: Float, y: Float) {
        if (!premuto) return
        var vicino = false
        for (i in punti.indices) {
            val (px, py) = punti[i]
            if (hypot(px - x, py - y) < 16f) {
                vicino = true
                if (i <= prossimo() + 2) presi[i] = true
            }
        }
        if (!vicino) fuori += 1f / 60f
        if (prossimo() == punti.size) valuta()
    }
    override fun su(x: Float, y: Float) { premuto = false }
    override fun disegna(d: Disegno) {
        punti.forEachIndexed { i, (px, py) -> d.rett(px - 3f, py - 3f, 6f, 6f, if (presi[i]) VERDE else if (i == prossimo()) GIALLO else Color.LIGHT_GRAY) }
        d.barra(cx - 100f, cy - 92f, 200f, 8f, 1f - t / durata)
    }
}

/** 8. Note che scendono: tocca quando arrivano sulla linea. */
class Ritmo(ritmo: Float, caso: Random, quante: Int) : Minigioco("Ritmo", "Tocca quando la nota arriva sulla linea!", ritmo, caso) {
    private val velocita = 120f * ritmo
    private val arrivi = List(quante) { i -> 1.0f + i * (if (quante > 4) 0.45f else 0.7f) / ritmo.coerceAtLeast(1f) }
    private val voti = IntArray(quante) { -1 }
    private val linea = cy - 60f
    override fun passo(dt: Float) {
        for (i in arrivi.indices) if (voti[i] < 0 && t > arrivi[i] + 0.25f) voti[i] = 0
        if (voti.all { it >= 0 }) {
            val perfetti = voti.count { it == 2 }
            val presi = voti.count { it >= 1 }
            fine(if (perfetti * 4 >= voti.size * 3 && presi == voti.size) 2 else if (presi * 2 >= voti.size) 1 else 0)
        }
    }
    override fun giu(x: Float, y: Float, dita: Int) {
        val i = arrivi.indices.filter { voti[it] < 0 }.minByOrNull { abs(arrivi[it] - t) } ?: return
        val e = abs(arrivi[i] - t)
        if (e < 0.35f) voti[i] = if (e < 0.08f) 2 else if (e < 0.18f) 1 else 0
    }
    override fun tasto(k: Int) { if (k == Input.Keys.SPACE) giu(0f, 0f, 1) }
    override fun disegna(d: Disegno) {
        d.rett(cx - 80f, linea - 2f, 160f, 4f, BIANCO)
        for (i in arrivi.indices) {
            if (voti[i] >= 0) continue
            val y = linea + (arrivi[i] - t) * velocita
            if (y < cy + 100f) d.rett(cx - 14f, y - 6f, 28f, 12f, GIALLO)
        }
        d.testo("${voti.count { it >= 0 }} / ${voti.size}", cx + 90f, linea + 8f, BIANCO, 0.8f)
    }
}

/** 9. Un pallino scivola: trascinalo per tenerlo nella zona per 3 secondi. */
class Equilibrio(ritmo: Float, caso: Random) : Minigioco("Equilibrio", "Trascina il pallino e tienilo nella zona verde!", ritmo, caso) {
    private var x = 0f
    private var v = 0f
    private var spinta = 0f
    private var dentro = 0f
    private var dito: Float? = null
    override fun passo(dt: Float) {
        spinta += (caso.nextFloat() - 0.5f) * 900f * ritmo * dt
        spinta = spinta.coerceIn(-160f * ritmo, 160f * ritmo)
        v += spinta * dt
        dito?.let { v += ((it - cx) - x) * 9f * dt }
        v *= 0.97f
        x = (x + v * dt).coerceIn(-130f, 130f)
        if (abs(x) < 30f) dentro += dt
        if (t > 3f) fine(if (dentro > 2.7f) 2 else if (dentro > 1.8f) 1 else 0)
    }
    override fun giu(x: Float, y: Float, dita: Int) { dito = x }
    override fun trascina(x: Float, y: Float) { dito = x }
    override fun su(x: Float, y: Float) { dito = null }
    override fun tasto(k: Int) {
        when (tastoDirezione(k)) { 0 -> v += 80f; 2 -> v -= 80f; else -> {} }
    }
    override fun disegna(d: Disegno) {
        d.rett(cx - 135f, cy - 4f, 270f, 8f, Color.valueOf("37474f"))
        d.rett(cx - 30f, cy - 6f, 60f, 12f, VERDE)
        d.cornice(cx + x - 9f, cy - 9f, 18f, 18f, if (abs(x) < 30f) GIALLO else ROSSO)
        d.barra(cx - 100f, cy - 50f, 200f, 8f, 1f - t / 3f)
    }
}

/** 10. Due ganasce oscillano: tocca quando sono allineate con il bersaglio. */
class Morsa(ritmo: Float, caso: Random) : Minigioco("Morsa", "Tocca (o pizzica con due dita) quando le ganasce sono allineate!", ritmo, caso) {
    private val fase = caso.nextFloat() * 3f
    private fun scarto() = 80f * sin((t * 3.2f * ritmo + fase).toDouble()).toFloat()
    override fun passo(dt: Float) { if (t > 4f) fine(0) }
    override fun giu(x: Float, y: Float, dita: Int) {
        val e = abs(scarto())
        fine(if (e < 7f) 2 else if (e < 20f) 1 else 0)
    }
    override fun tasto(k: Int) { if (k == Input.Keys.SPACE) giu(0f, 0f, 2) }
    override fun disegna(d: Disegno) {
        d.rett(cx - 2f, cy - 50f, 4f, 100f, VERDE)
        val s = scarto()
        d.rett(cx - 70f, cy + s - 6f, 50f, 12f, GIALLO)
        d.rett(cx + 20f, cy - s - 6f, 50f, 12f, GIALLO)
    }
}

/** 11. Scorri in su e in giù, alternando, finché la barra è piena. */
class Scava(ritmo: Float, caso: Random) : Minigioco("Scava", "Scorri su e giù, alternando, per riempire la barra!", ritmo, caso) {
    private var pieno = 0f
    private var ultima = -1
    private var da: Pair<Float, Float>? = null
    override fun passo(dt: Float) {
        pieno = (pieno - 0.22f * ritmo * dt).coerceAtLeast(0f)
        if (pieno >= 1f) fine(2)
        if (t > 3f) fine(if (pieno >= 0.6f) 1 else 0)
    }
    private fun prova(g: Int) {
        if (g != 1 && g != 3) return
        if (g != ultima) { pieno += 0.11f; ultima = g }
    }
    override fun giu(x: Float, y: Float, dita: Int) { da = x to y }
    override fun trascina(x: Float, y: Float) {
        val (x0, y0) = da ?: return
        val g = direzione(x - x0, y - y0) ?: return
        da = x to y
        prova(g)
    }
    override fun tasto(k: Int) { tastoDirezione(k)?.let { prova(it) } }
    override fun disegna(d: Disegno) {
        d.rett(cx - 15f, cy - 70f, 30f, 140f, Color.valueOf("37474f"))
        d.rett(cx - 15f, cy - 70f, 30f, 140f * pieno.coerceAtMost(1f), Color.valueOf("a1887f"))
        d.testo(if (ultima == 1) "v" else "^", cx + 30f, cy + 10f, GIALLO, 2f)
        d.barra(cx - 100f, cy - 90f, 200f, 8f, 1f - t / 3f)
    }
}

/** 12. Un punto si accende e si spegne: tocca dove era. */
class PuntoDebole(ritmo: Float, caso: Random) : Minigioco("Punto debole", "Guarda il punto luminoso, poi tocca dove era!", ritmo, caso) {
    private val px = cx + (caso.nextFloat() - 0.5f) * 220f
    private val py = cy + (caso.nextFloat() - 0.5f) * 120f
    private val acceso = 0.7f / ritmo
    override fun passo(dt: Float) { if (t > acceso + 3f) fine(0) }
    override fun giu(x: Float, y: Float, dita: Int) {
        if (t < acceso) return
        val e = hypot(x - px, y - py)
        fine(if (e < 14f) 2 else if (e < 34f) 1 else 0)
    }
    override fun disegna(d: Disegno) {
        d.cornice(cx - 120f, cy - 70f, 240f, 140f, Color(0.1f, 0.1f, 0.15f, 0.6f), Color.GRAY)
        if (t < acceso) { d.rett(px - 6f, py - 6f, 12f, 12f, GIALLO); anello(d, px, py, 10f, BIANCO, 16) }
        else d.testo("Dove era?", cx - 60f, cy + 80f, BIANCO, 0.8f, 120f, Align.center)
    }
}
