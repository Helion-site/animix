package animix

import animix.regole.Rarita
import animix.regole.Specie
import animix.regole.Tipo
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * I ritratti degli animali in pixel art (48×48), disegnati dal codice: ogni specie ha la sua forma del corpo,
 * i suoi colori e i suoi dettagli (orecchie, corna, ali, code, macchie). Volumi ombreggiati e contorno scuro.
 * Guardano a destra: in lotta l'avversario si specchia.
 */
object Ritratti {
    const val LATO = 48

    // ---------------------------------------------------------------- tela

    private class Tela(val p: Pixmap) {
        fun punto(x: Int, y: Int, c: Color) {
            if (x in 0 until LATO && y in 0 until LATO) { p.setColor(c); p.drawPixel(x, y) }
        }

        fun ellisse(cx: Float, cy: Float, rx: Float, ry: Float, c: Color) {
            if (rx <= 0f || ry <= 0f) return
            p.setColor(c)
            for (y in (cy - ry).toInt() - 1..(cy + ry).toInt() + 1) for (x in (cx - rx).toInt() - 1..(cx + rx).toInt() + 1) {
                val dx = (x + 0.5f - cx) / rx
                val dy = (y + 0.5f - cy) / ry
                if (dx * dx + dy * dy <= 1f && x in 0 until LATO && y in 0 until LATO) p.drawPixel(x, y)
            }
        }

        /** Una forma tonda con volume: ombra sotto, colore, riflesso in alto a sinistra. */
        fun palla(cx: Float, cy: Float, rx: Float, ry: Float, c: Color) {
            ellisse(cx, cy, rx, ry, scuro(c))
            ellisse(cx, cy - 0.8f, rx - 0.4f, ry - 0.9f, c)
            ellisse(cx - rx * 0.28f, cy - ry * 0.38f, rx * 0.45f, ry * 0.32f, chiaro(c))
        }

        fun rett(x: Int, y: Int, w: Int, h: Int, c: Color) {
            p.setColor(c); p.fillRectangle(x, y, w, h)
        }

        fun linea(x0: Int, y0: Int, x1: Int, y1: Int, c: Color) {
            p.setColor(c); p.drawLine(x0, y0, x1, y1)
        }

        fun triangolo(x0: Int, y0: Int, x1: Int, y1: Int, x2: Int, y2: Int, c: Color) {
            p.setColor(c); p.fillTriangle(x0, y0, x1, y1, x2, y2)
        }

        /** Una zampa: colonna con il piede più scuro. */
        fun zampa(x: Int, y: Int, w: Int, h: Int, c: Color) {
            rett(x, y, w, h, c)
            rett(x, y, 1, h, scuro(c))
            rett(x, y + h - 1, w + 1, 1, scuro(scuro(c)))
        }

        fun occhio(x: Int, y: Int, grande: Boolean = false, iride: Color? = null) {
            if (grande) {
                ellisse(x + 1.5f, y + 1.5f, 2f, 2f, Color.WHITE)
                ellisse(x + 1.8f, y + 1.8f, 1.3f, 1.3f, iride ?: NERO)
                if (iride != null) punto(x + 2, y + 2, NERO)
                punto(x + 1, y + 1, Color.WHITE)
            } else {
                rett(x, y, 2, 2, iride ?: NERO)
                if (iride != null) punto(x + 1, y + 1, NERO)
                punto(x, y, Color.WHITE)
            }
        }
    }

    private val NERO = Color.valueOf("15151c")
    private fun c(hex: String) = Color.valueOf(hex)
    private fun scuro(c: Color) = Color(c.r * 0.68f, c.g * 0.68f, c.b * 0.72f, c.a)
    private fun chiaro(c: Color) = Color(c).lerp(Color.WHITE, 0.22f)

    // ---------------------------------------------------------------- forme del corpo

    enum class Orecchie { PUNTA, TONDA, LUNGA, PICCOLA, GRANDE, NESSUNA }
    enum class Coda { SOTTILE, FOLTA, SU, CORTA, CIUFFO, ANELLI, NESSUNA }
    enum class Corna { NESSUNA, PALCHI, RICURVE, CORTE, NASO, OSSICONI }
    enum class Motivo { NESSUNO, STRISCE, MACCHIE, ROSETTE, MASCHERA, CRINIERA, ACULEI, FASCE, PUNTINI }

    class Quadrupede(
        val corpo: String, val pancia: String, val dettaglio: String = "15151c",
        val lung: Float = 11f, val alt: Float = 7f, val gambe: Int = 7, val testa: Float = 5.5f, val muso: Int = 3,
        val orecchie: Orecchie = Orecchie.PUNTA, val coda: Coda = Coda.SOTTILE, val collo: Int = 0,
        val corna: Corna = Corna.NESSUNA, val motivo: Motivo = Motivo.NESSUNO, val zanne: Boolean = false,
        val proboscide: Boolean = false, val occhiGialli: Boolean = false, val basso: Boolean = false,
    )

    private fun quadrupede(t: Tela, q: Quadrupede) {
        val corpo = c(q.corpo)
        val pancia = c(q.pancia)
        val det = c(q.dettaglio)
        val suolo = 43
        val cy = (suolo - q.gambe - q.alt + 1).toFloat()
        val cx = 22f
        // coda (dietro al corpo)
        val cdx = (cx - q.lung).toInt()
        val cdy = cy.toInt() - 2
        when (q.coda) {
            Coda.SOTTILE -> { t.linea(cdx + 1, cdy + 1, cdx - 5, cdy - 4, scuro(corpo)); t.linea(cdx, cdy + 1, cdx - 5, cdy - 3, corpo) }
            Coda.FOLTA -> t.palla(cdx - 3f, cdy + 1f, 5f, 3f, corpo).also { t.ellisse(cdx - 6f, cdy + 1f, 2f, 2f, pancia) }
            Coda.SU -> { t.palla(cdx - 3f, cdy - 6f, 4.5f, 8f, corpo); t.ellisse(cdx - 3f, cdy - 11f, 2.5f, 2.5f, chiaro(corpo)) }
            Coda.CORTA -> t.palla(cdx - 1f, cdy.toFloat(), 2.5f, 2f, corpo)
            Coda.CIUFFO -> { t.linea(cdx, cdy + 1, cdx - 6, cdy + 6, corpo); t.palla(cdx - 6f, cdy + 7f, 2f, 2.5f, det) }
            Coda.ANELLI -> for (k in 0..4) t.ellisse(cdx - 1f - k * 1.6f, cdy + k * 1.2f, 2.2f, 2.2f, if (k % 2 == 0) det else corpo)
            Coda.NESSUNA -> {}
        }
        // zampe posteriori (più scure, dietro)
        val zg = q.gambe + 2
        val lato = if (q.basso) 3 else 2
        t.zampa((cx - q.lung * 0.62f).toInt(), (cy + q.alt * 0.4f).toInt(), lato, zg, scuro(corpo))
        t.zampa((cx + q.lung * 0.45f).toInt(), (cy + q.alt * 0.4f).toInt(), lato, zg, scuro(corpo))
        // corpo
        t.palla(cx, cy, q.lung, q.alt, corpo)
        t.ellisse(cx + 1f, cy + q.alt * 0.45f, q.lung * 0.7f, q.alt * 0.42f, pancia)
        when (q.motivo) {
            Motivo.STRISCE -> for (k in -3..3) t.linea((cx + k * 3).toInt(), (cy - q.alt + 2).toInt(), (cx + k * 3 - 1).toInt(), (cy + 1).toInt(), det)
            Motivo.MACCHIE -> { val r = Random(q.corpo.hashCode()); repeat(9) { t.ellisse(cx - q.lung + 3 + r.nextFloat() * (q.lung * 2 - 6), cy - q.alt + 2 + r.nextFloat() * q.alt, 1.4f, 1.2f, det) } }
            Motivo.ROSETTE -> { val r = Random(q.corpo.hashCode()); repeat(8) { val x = cx - q.lung + 3 + r.nextFloat() * (q.lung * 2 - 6); val y = cy - q.alt + 2 + r.nextFloat() * q.alt; t.ellisse(x, y, 1.8f, 1.6f, det); t.punto(x.toInt(), y.toInt(), corpo) } }
            Motivo.FASCE -> for (k in -2..2) t.rett((cx + k * 4).toInt(), (cy - q.alt + 1).toInt(), 2, q.alt.toInt(), det)
            Motivo.PUNTINI -> { val r = Random(7); repeat(14) { t.punto((cx - q.lung + 2 + r.nextFloat() * (q.lung * 2 - 4)).toInt(), (cy - q.alt + 2 + r.nextFloat() * q.alt).toInt(), chiaro(chiaro(corpo))) } }
            Motivo.ACULEI -> for (k in 0..16) { val a = PI * (0.15 + k / 16.0 * 0.8); val x0 = cx - cos(a).toFloat() * q.lung * 0.9f; val y0 = cy - sin(a).toFloat() * q.alt * 0.9f
                t.linea(x0.toInt(), y0.toInt(), (x0 - cos(a).toFloat() * 4).toInt(), (y0 - sin(a).toFloat() * 4).toInt(), if (k % 2 == 0) det else chiaro(corpo)) }
            else -> {}
        }
        // zampe anteriori
        t.zampa((cx - q.lung * 0.4f).toInt(), (cy + q.alt * 0.45f).toInt(), lato, zg - 1, corpo)
        t.zampa((cx + q.lung * 0.68f).toInt(), (cy + q.alt * 0.45f).toInt(), lato, zg - 1, corpo)
        // collo e testa
        val hx = cx + q.lung - 1f + q.collo * 0.45f
        val hy = cy - q.alt * 0.5f - q.collo
        if (q.collo > 0) {
            for (k in 0..q.collo) t.ellisse(cx + q.lung * 0.75f + k * 0.45f, cy - q.alt * 0.4f - k, 2.6f, 2.6f, corpo)
            if (q.motivo == Motivo.MACCHIE) for (k in 2..q.collo step 3) t.ellisse(cx + q.lung * 0.75f + k * 0.45f, cy - q.alt * 0.4f - k, 1.2f, 1.1f, det)
        }
        if (q.motivo == Motivo.CRINIERA) t.palla(hx - 1f, hy + 1f, q.testa + 3.5f, q.testa + 3f, det)
        when (q.orecchie) {
            Orecchie.PUNTA -> { t.triangolo((hx - 3).toInt(), (hy - q.testa + 2).toInt(), (hx - 1).toInt(), (hy - q.testa - 4).toInt(), (hx + 1).toInt(), (hy - q.testa + 2).toInt(), scuro(corpo))
                t.triangolo((hx).toInt(), (hy - q.testa + 2).toInt(), (hx + 2).toInt(), (hy - q.testa - 4).toInt(), (hx + 4).toInt(), (hy - q.testa + 2).toInt(), corpo)
                t.punto((hx + 2).toInt(), (hy - q.testa - 1).toInt(), pancia) }
            Orecchie.TONDA -> { t.palla(hx - 2.5f, hy - q.testa + 0.5f, 2.2f, 2.2f, corpo); t.palla(hx + 2.5f, hy - q.testa + 0.5f, 2.2f, 2.2f, corpo) }
            Orecchie.LUNGA -> { t.palla(hx - 2f, hy - q.testa - 4f, 1.6f, 5.5f, scuro(corpo)); t.palla(hx + 1f, hy - q.testa - 4.5f, 1.7f, 6f, corpo)
                t.ellisse(hx + 1f, hy - q.testa - 4f, 0.7f, 4f, c("f2b8b8")) }
            Orecchie.PICCOLA -> t.palla(hx - 1.5f, hy - q.testa + 1f, 1.6f, 1.6f, corpo)
            Orecchie.GRANDE -> t.palla(hx - 4f, hy + 1f, 5f, 6.5f, scuro(corpo))
            Orecchie.NESSUNA -> {}
        }
        t.palla(hx, hy, q.testa, q.testa * 0.92f, corpo)
        when (q.motivo) {
            Motivo.MASCHERA -> { t.rett((hx - 2).toInt(), (hy - 1).toInt(), (q.testa + 2).toInt(), 3, det) }
            Motivo.STRISCE -> { t.linea((hx - 2).toInt(), (hy - q.testa + 1).toInt(), (hx - 1).toInt(), (hy - 1).toInt(), det) }
            else -> {}
        }
        // muso
        val mx = hx + q.testa - 1.5f
        val my = hy + 1.2f
        if (q.muso > 0) t.palla(mx + q.muso * 0.5f, my, q.muso * 0.8f + 1.5f, q.testa * 0.5f, pancia)
        t.punto((mx + q.muso + 1).toInt(), (my - 1).toInt(), NERO)
        t.punto((mx + q.muso).toInt(), (my - 1).toInt(), NERO)
        t.linea((mx + q.muso * 0.3f).toInt(), (my + 1.5f).toInt(), (mx + q.muso).toInt(), (my + 1.5f).toInt(), scuro(pancia))
        if (q.zanne) { t.linea((mx + q.muso - 1).toInt(), (my + 1).toInt(), (mx + q.muso + 1).toInt(), (my - 3).toInt(), c("f5f0e0")); t.linea((mx + q.muso - 2).toInt(), (my + 1).toInt(), (mx + q.muso).toInt(), (my - 3).toInt(), c("f5f0e0")) }
        if (q.proboscide) {
            for (k in 0..9) t.ellisse(mx + 1 + sin(k / 3.0).toFloat() * 1.5f, my + k * 1.1f, 2f - k * 0.08f, 1.6f, corpo)
            t.linea((mx - 1).toInt(), (my + 1).toInt(), (mx + 3).toInt(), (my + 4).toInt(), c("f5f0e0"))
        }
        t.occhio((hx + 0.5f).toInt(), (hy - 2.5f).toInt(), iride = if (q.occhiGialli) c("f2c12e") else null)
        // corna
        val cxh = hx.toInt()
        val cyh = (hy - q.testa + 1).toInt()
        val avorio = c("e8dcc0")
        when (q.corna) {
            Corna.PALCHI -> { t.linea(cxh - 1, cyh, cxh - 4, cyh - 9, c("8a6a45")); t.linea(cxh - 3, cyh - 5, cxh - 7, cyh - 7, c("8a6a45")); t.linea(cxh - 4, cyh - 9, cxh - 1, cyh - 12, c("8a6a45"))
                t.linea(cxh + 1, cyh, cxh + 3, cyh - 9, c("a07c52")); t.linea(cxh + 2, cyh - 5, cxh + 6, cyh - 7, c("a07c52")); t.linea(cxh + 3, cyh - 9, cxh + 1, cyh - 12, c("a07c52")) }
            Corna.RICURVE -> for (k in 0..9) t.ellisse(cxh - 1f - sin(k / 3.2).toFloat() * 5f, cyh - k * 0.9f, 1.3f, 1.3f, if (k % 3 == 0) scuro(avorio) else avorio)
            Corna.CORTE -> { t.linea(cxh - 1, cyh, cxh - 3, cyh - 4, NERO); t.linea(cxh + 1, cyh, cxh + 1, cyh - 4, NERO) }
            Corna.NASO -> { t.triangolo((mx + q.muso - 2).toInt(), (my - 2).toInt(), (mx + q.muso + 2).toInt(), (my - 2).toInt(), (mx + q.muso + 1).toInt(), (my - 9).toInt(), avorio)
                t.triangolo((mx - 1).toInt(), (my - 3).toInt(), (mx + 2).toInt(), (my - 3).toInt(), (mx).toInt(), (my - 6).toInt(), avorio) }
            Corna.OSSICONI -> { t.rett(cxh - 1, cyh - 4, 1, 4, scuro(corpo)); t.rett(cxh + 2, cyh - 4, 1, 4, scuro(corpo)); t.punto(cxh - 1, cyh - 5, det); t.punto(cxh + 2, cyh - 5, det) }
            Corna.NESSUNA -> {}
        }
    }

    enum class Becco { CORTO, UNCINATO, LUNGO, PIATTO, GROSSO }

    class Uccello(
        val corpo: String, val ala: String, val petto: String, val testa: String, val becco: String,
        val forma: Becco = Becco.CORTO, val taglia: Float = 1f, val collo: Int = 0, val zampeLunghe: Boolean = false,
        val codaLunga: Boolean = false, val ventaglio: Boolean = false, val acqua: Boolean = false, val ciuffo: String? = null,
        val sopracciglio: Boolean = false,
    )

    private fun uccello(t: Tela, u: Uccello) {
        val corpo = c(u.corpo)
        val ala = c(u.ala)
        val petto = c(u.petto)
        val testa = c(u.testa)
        val becco = c(u.becco)
        val s = u.taglia
        val gambe = if (u.zampeLunghe) 14 else if (u.acqua) 0 else 4
        val cy = 43f - gambe - 7f * s
        val cx = 21f
        if (u.acqua) t.ellisse(cx + 1f, 43f, 15f, 2.5f, c("4f9fd1"))
        // coda
        if (u.ventaglio) for (k in -3..3) t.linea((cx - 9 * s).toInt(), cy.toInt(), (cx - 16 * s + abs(k)).toInt(), (cy - 9 + k * 2).toInt(), if (k % 2 == 0) scuro(ala) else ala)
        else if (u.codaLunga) t.triangolo((cx - 8 * s).toInt(), (cy - 1).toInt(), (cx - 20 * s).toInt(), (cy - 6).toInt(), (cx - 20 * s).toInt(), (cy - 2).toInt(), scuro(ala))
        else t.triangolo((cx - 8 * s).toInt(), (cy - 1).toInt(), (cx - 14 * s).toInt(), (cy - 4).toInt(), (cx - 13 * s).toInt(), (cy + 2).toInt(), scuro(ala))
        // zampe
        if (gambe > 0) {
            val zc = c("c9a03a").takeIf { !u.zampeLunghe } ?: c("8a7a60")
            t.linea((cx - 1).toInt(), (cy + 6 * s).toInt(), (cx - 2).toInt(), 42, zc)
            t.linea((cx + 3).toInt(), (cy + 6 * s).toInt(), (cx + 3).toInt(), 42, zc)
            t.linea((cx - 4).toInt(), 42, (cx).toInt(), 42, zc); t.linea((cx + 1).toInt(), 42, (cx + 5).toInt(), 42, zc)
        }
        t.palla(cx, cy, 9.5f * s, 7f * s, corpo)
        t.ellisse(cx + 3f * s, cy + 2f * s, 6f * s, 4.5f * s, petto)
        t.palla(cx - 2f * s, cy - 0.5f, 7f * s, 4.2f * s, ala)
        for (k in 0..2) t.linea((cx - 6 * s + k * 3).toInt(), (cy + 2 * s).toInt(), (cx - 8 * s + k * 3).toInt(), (cy + 3.5f * s).toInt(), scuro(ala))
        // collo e testa
        val hx = cx + 7f * s + u.collo * 0.3f
        val hy = cy - 6f * s - u.collo
        if (u.collo > 0) for (k in 0..u.collo) t.ellisse(cx + 6f * s + k * 0.3f, cy - 3f * s - k, 2.4f * s, 2.4f * s, testa)
        u.ciuffo?.let { t.triangolo((hx - 4).toInt(), (hy - 2).toInt(), (hx - 1).toInt(), (hy - 7 * s).toInt(), (hx + 1).toInt(), (hy - 3).toInt(), c(it)) }
        t.palla(hx, hy, 4.6f * s, 4.3f * s, testa)
        val bx = (hx + 3.5f * s).toInt()
        val by = hy.toInt()
        when (u.forma) {
            Becco.CORTO -> t.triangolo(bx, by - 1, bx, by + 2, bx + 4, by + 1, becco)
            Becco.UNCINATO -> { t.triangolo(bx, by - 2, bx, by + 2, bx + 4, by, becco); t.rett(bx + 3, by, 2, 3, becco); t.punto(bx + 4, by + 2, NERO) }
            Becco.LUNGO -> { t.triangolo(bx, by - 1, bx, by + 2, bx + 11, by + 1, becco); t.linea(bx, by + 1, bx + 10, by + 1, scuro(becco)) }
            Becco.PIATTO -> { t.rett(bx, by, 6, 2, becco); t.rett(bx, by + 2, 5, 1, scuro(becco)) }
            Becco.GROSSO -> { t.palla(bx + 1.5f, by + 1f, 3f, 3f, becco); t.punto(bx + 3, by + 3, NERO) }
        }
        t.occhio((hx + 0.5f).toInt(), (hy - 2f).toInt(), iride = if (u.forma == Becco.UNCINATO) c("f2c12e") else null)
        if (u.sopracciglio) t.linea((hx - 1).toInt(), (hy - 3).toInt(), (hx + 3).toInt(), (hy - 3).toInt(), scuro(testa))
    }

    private fun gufo(t: Tela, corpo: String, disco: String, iride: String, ciuffi: Boolean, cuore: Boolean) {
        val c1 = c(corpo)
        val d = c(disco)
        t.palla(24f, 30f, 12f, 13f, c1)
        t.ellisse(24f, 33f, 8f, 9f, chiaro(c1))
        for (k in 0..5) t.punto(19 + k * 2, 30 + (k % 2) * 4, scuro(c1))
        t.palla(14f, 31f, 4f, 9f, scuro(c1))
        t.palla(34f, 31f, 4f, 9f, scuro(c1))
        if (ciuffi) { t.triangolo(14, 14, 18, 18, 13, 7, scuro(c1)); t.triangolo(34, 14, 30, 18, 35, 7, scuro(c1)) }
        if (cuore) { t.ellisse(20f, 19f, 5.5f, 6f, d); t.ellisse(28f, 19f, 5.5f, 6f, d) } else t.ellisse(24f, 19f, 10f, 7f, d)
        t.occhio(18, 16, true, c(iride)); t.occhio(26, 16, true, c(iride))
        t.triangolo(23, 21, 25, 21, 24, 24, c("4a3a2a"))
        t.rett(19, 42, 3, 2, c("c9a03a")); t.rett(27, 42, 3, 2, c("c9a03a"))
    }

    private fun pinguino(t: Tela) {
        t.palla(24f, 29f, 10f, 14f, c("1d2330"))
        t.ellisse(25f, 31f, 7f, 11f, c("f4f4f0"))
        t.ellisse(24f, 22f, 6f, 3f, c("f6d55c"))
        t.palla(24f, 14f, 6f, 6f, c("1d2330"))
        t.triangolo(29, 14, 29, 16, 34, 16, c("f29b38"))
        t.occhio(26, 12)
        t.palla(14f, 30f, 2.5f, 8f, c("1d2330"))
        t.rett(19, 42, 4, 2, c("f29b38")); t.rett(26, 42, 4, 2, c("f29b38"))
    }

    class Pesce(val corpo: String, val pancia: String, val pinne: String, val lung: Float = 14f, val alt: Float = 7f,
                val macchie: String? = null, val denti: Boolean = false, val rostro: Boolean = false, val orca: Boolean = false, val baffi: Boolean = false)

    private fun pesce(t: Tela, f: Pesce) {
        val corpo = c(f.corpo)
        val pinne = c(f.pinne)
        val cx = 24f
        val cy = 26f
        t.triangolo((cx - f.lung + 2).toInt(), cy.toInt(), (cx - f.lung - 7).toInt(), (cy - 8).toInt(), (cx - f.lung - 7).toInt(), (cy + 8).toInt(), pinne)
        t.triangolo((cx - 4).toInt(), (cy - f.alt + 1).toInt(), (cx + 3).toInt(), (cy - f.alt + 1).toInt(), (cx - 5).toInt(), (cy - f.alt - (if (f.denti || f.orca) 9 else 5)).toInt(), pinne)
        t.palla(cx, cy, f.lung, f.alt, corpo)
        t.ellisse(cx + 2f, cy + f.alt * 0.45f, f.lung * 0.75f, f.alt * 0.45f, c(f.pancia))
        if (f.orca) { t.ellisse(cx + 6f, cy - 2f, 3f, 1.6f, Color.WHITE); t.ellisse(cx - 3f, cy + 3f, 6f, 2.5f, Color.WHITE) }
        f.macchie?.let { m -> val r = Random(f.corpo.hashCode()); repeat(10) { t.ellisse(cx - f.lung + 4 + r.nextFloat() * (f.lung * 1.6f), cy - f.alt + 2 + r.nextFloat() * f.alt, 0.9f, 0.9f, c(m)) } }
        t.triangolo((cx - 1).toInt(), (cy + 1).toInt(), (cx + 4).toInt(), (cy + 1).toInt(), (cx).toInt(), (cy + 4).toInt(), scuro(pinne))
        t.linea((cx + f.lung * 0.55f).toInt(), (cy - 3).toInt(), (cx + f.lung * 0.5f).toInt(), (cy + 2).toInt(), scuro(corpo))
        if (f.rostro) t.palla(cx + f.lung + 1f, cy + 1f, 3f, 1.6f, corpo)
        if (f.denti) { t.linea((cx + f.lung - 5).toInt(), (cy + 3).toInt(), (cx + f.lung).toInt(), (cy + 2).toInt(), NERO); for (k in 0..2) t.punto((cx + f.lung - 4 + k * 2).toInt(), (cy + 3).toInt(), Color.WHITE) }
        else t.linea((cx + f.lung - 2).toInt(), (cy + 2).toInt(), (cx + f.lung).toInt(), (cy + 1).toInt(), scuro(corpo))
        if (f.baffi) { t.linea((cx + f.lung - 1).toInt(), (cy + 3).toInt(), (cx + f.lung + 1).toInt(), (cy + 6).toInt(), scuro(corpo)) }
        t.occhio((cx + f.lung * 0.7f).toInt(), (cy - 3).toInt(), iride = if (f.denti) null else c("e8c547"))
    }

    class Rettile(val corpo: String, val pancia: String, val det: String? = null, val lung: Float = 10f, val coda: Float = 12f,
                  val muso: Int = 3, val grande: Boolean = false, val creste: Boolean = false, val occhiGrandi: Boolean = false, val zampe: Boolean = true)

    private fun rettile(t: Tela, r: Rettile) {
        val corpo = c(r.corpo)
        val cy = if (r.grande) 34f else 36f
        val cx = 24f
        for (k in 0..r.coda.toInt()) t.ellisse(cx - r.lung + 2 - k * 1.2f, cy + k * 0.35f, 3.2f - k * (2.6f / r.coda), 2.6f - k * (2f / r.coda), if (k % 2 == 0) corpo else scuro(corpo))
        if (r.zampe) {
            t.zampa((cx - r.lung * 0.55f).toInt(), (cy + 2).toInt(), 2, 6, scuro(corpo)); t.zampa((cx + r.lung * 0.55f).toInt(), (cy + 2).toInt(), 2, 6, scuro(corpo))
        }
        t.palla(cx, cy, r.lung, if (r.grande) 5f else 3.8f, corpo)
        t.ellisse(cx + 1f, cy + 2f, r.lung * 0.75f, 1.6f, c(r.pancia))
        r.det?.let { m -> val rr = Random(r.corpo.hashCode()); repeat(10) { t.ellisse(cx - r.lung + 2 + rr.nextFloat() * r.lung * 1.8f, cy - 2 + rr.nextFloat() * 3, 1f, 0.9f, c(m)) } }
        if (r.creste) for (k in -4..4) t.triangolo((cx + k * 2.2f).toInt(), (cy - 3.5f).toInt(), (cx + k * 2.2f + 2).toInt(), (cy - 3.5f).toInt(), (cx + k * 2.2f + 1).toInt(), (cy - 6).toInt(), scuro(corpo))
        if (r.zampe) {
            t.zampa((cx - r.lung * 0.35f).toInt(), (cy + 2).toInt(), 2, 6, corpo); t.zampa((cx + r.lung * 0.7f).toInt(), (cy + 2).toInt(), 2, 6, corpo)
        }
        val hx = cx + r.lung + 1f
        val hy = cy - 1.5f
        t.palla(hx, hy, 4f + (if (r.grande) 1 else 0), 3.2f + (if (r.grande) 0.8f else 0f), corpo)
        t.palla(hx + 2f + r.muso * 0.6f, hy + 0.8f, r.muso * 0.9f + 1.5f, 2.2f, corpo)
        t.linea((hx + 1).toInt(), (hy + 2).toInt(), (hx + 2 + r.muso * 1.4f).toInt(), (hy + 2).toInt(), scuro(corpo))
        if (r.muso > 4) for (k in 0..2) t.punto((hx + 3 + k * 2).toInt(), (hy + 2).toInt(), Color.WHITE)
        t.occhio((hx - 0.5f).toInt(), (hy - 2.5f).toInt(), r.occhiGrandi, iride = c("e8c547"))
    }

    private fun serpente(t: Tela, corpo: String, pancia: String, det: String?, cappuccio: Boolean, rombi: Boolean) {
        val c1 = c(corpo)
        val d = det?.let { c(it) }
        for (k in 0..40) {
            val a = k / 40.0 * PI * 2.4
            val x = 8f + k * 0.62f
            val y = 37f + sin(a).toFloat() * 4.5f
            t.ellisse(x, y, 3.2f, 3f, if (d != null && rombi && k % 5 == 0) d else if (k % 2 == 0) c1 else scuro(c1))
            if (d != null && !rombi && k % 6 == 0) t.punto(x.toInt(), (y - 1).toInt(), d)
        }
        for (k in 0..10) t.ellisse(33f + k * 0.15f, 34f - k * 1.6f, 3.2f, 2f, c1)
        if (cappuccio) t.palla(35f, 16f, 6f, 6f, scuro(c1)).also { t.ellisse(35f, 17f, 3f, 4f, c(pancia)) }
        t.palla(36f, 13f, 4.2f, 3.4f, c1)
        t.ellisse(38f, 14f, 3f, 1.6f, c(pancia))
        t.occhio(36, 11, iride = c("e8c547"))
        t.linea(40, 14, 44, 14, c("d9363e")); t.punto(45, 13, c("d9363e")); t.punto(45, 15, c("d9363e"))
    }

    private fun tartaruga(t: Tela, guscio: String, pelle: String, armadillo: Boolean) {
        val g = c(guscio)
        val p = c(pelle)
        t.zampa(14, 34, 3, 7, scuro(p)); t.zampa(30, 34, 3, 7, scuro(p))
        if (armadillo) {
            t.palla(22f, 30f, 13f, 10f, g)
            for (k in -3..3) t.linea(22 + k * 3, 21, 22 + k * 3, 38, scuro(g))
            t.palla(37f, 31f, 4f, 4f, p); t.triangolo(37, 30, 37, 34, 46, 33, p); t.palla(35f, 25f, 1.6f, 3f, p)
            t.occhio(37, 29)
            t.linea(9, 33, 3, 36, g)
        } else {
            t.palla(38f, 32f, 4f, 3.5f, p)
            t.occhio(38, 30)
            t.palla(22f, 30f, 14f, 9f, g)
            for ((x, y) in listOf(16 to 27, 22 to 24, 28 to 27, 19 to 32, 25 to 32)) { t.ellisse(x.toFloat(), y.toFloat(), 2.8f, 2.2f, chiaro(g)); t.ellisse(x.toFloat(), y.toFloat(), 1.4f, 1.1f, scuro(g)) }
            t.rett(9, 35, 27, 2, scuro(g))
        }
        t.zampa(17, 35, 3, 6, p); t.zampa(33, 35, 3, 6, p)
    }

    private fun rana(t: Tela, corpo: String, pancia: String, bitorzoli: Boolean) {
        val c1 = c(corpo)
        t.palla(14f, 37f, 6f, 4.5f, scuro(c1))
        t.palla(24f, 32f, 13f, 9f, c1)
        t.ellisse(26f, 36f, 9f, 4.5f, c(pancia))
        if (bitorzoli) { val r = Random(3); repeat(12) { t.ellisse(14f + r.nextFloat() * 20f, 26f + r.nextFloat() * 7f, 0.9f, 0.9f, scuro(c1)) } }
        t.palla(19f, 23f, 3.5f, 3.5f, c1); t.palla(30f, 23f, 3.5f, 3.5f, c1)
        t.occhio(18, 21, true, c("e8c547")); t.occhio(29, 21, true, c("e8c547"))
        t.linea(24, 33, 35, 32, scuro(c1))
        t.palla(33f, 40f, 4f, 2.5f, c1); t.palla(16f, 41f, 5f, 2f, c1)
    }

    enum class Insetto { FORMICA, COCCINELLA, APE, VESPA, CALABRONE, ZANZARA, CAVALLETTA, MANTIDE, CERVO, SCARABEO, LUCCIOLA }

    private fun insetto(t: Tela, tipo: Insetto, corpo: String, det: String, grande: Boolean = false) {
        val c1 = c(corpo)
        val d = c(det)
        val s = if (grande) 1.25f else 1f
        val cy = 30f
        val ali = tipo in setOf(Insetto.APE, Insetto.VESPA, Insetto.CALABRONE, Insetto.ZANZARA, Insetto.LUCCIOLA)
        if (ali) { t.ellisse(20f, 19f, 7f * s, 4.5f * s, Color(0.85f, 0.95f, 1f, 1f)); t.ellisse(26f, 18f, 6f * s, 4f * s, Color(0.75f, 0.88f, 1f, 1f)) }
        // zampe
        val zampe = if (tipo == Insetto.ZANZARA) 12 else 6
        for (k in 0..2) {
            t.linea((20 + k * 4), (cy + 2).toInt(), (16 + k * 5), (cy + zampe).toInt(), scuro(c1))
            t.linea((16 + k * 5), (cy + zampe).toInt(), (14 + k * 5), (cy + zampe + 1).toInt(), scuro(c1))
        }
        when (tipo) {
            Insetto.COCCINELLA, Insetto.SCARABEO, Insetto.CERVO -> {
                t.palla(22f, cy, 12f * s, 9f * s, c1)
                if (tipo == Insetto.COCCINELLA) { t.linea(22, (cy - 9).toInt(), 22, (cy + 8).toInt(), NERO); for ((x, y) in listOf(16 to 27, 27 to 27, 18 to 33, 26 to 34, 13 to 31, 31 to 31)) t.ellisse(x.toFloat(), y.toFloat(), 1.8f, 1.8f, NERO) }
                t.palla(35f, cy + 1, 4.5f, 4f, d)
                if (tipo == Insetto.CERVO) { for (k in listOf(-1, 1)) for (j in 0..8) t.punto(38 + j, (cy + 1 + k * (2 + sin(j / 2.5).toFloat() * 3)).toInt(), c("8a3a1f")) }
                if (tipo == Insetto.SCARABEO) { for (j in 0..10) t.ellisse(38f + j * 0.6f, cy - 1 - j * 1.1f, 1.4f, 1.4f, NERO); for (j in 0..6) t.ellisse(31f + j * 0.9f, cy - 6 - j * 0.9f, 1.1f, 1.1f, NERO) }
                t.occhio(36, (cy - 1).toInt())
            }
            Insetto.CAVALLETTA, Insetto.MANTIDE -> {
                t.palla(18f, cy, 10f, 3.5f, c1)
                t.palla(28f, cy - 2, 4f, 3f, c1)
                if (tipo == Insetto.CAVALLETTA) { t.linea(14, (cy + 1).toInt(), 24, (cy - 8).toInt(), scuro(c1)); t.linea(24, (cy - 8).toInt(), 12, (cy + 9).toInt(), scuro(c1)); t.palla(17f, cy - 2, 9f, 2.5f, d) }
                else { t.linea(30, (cy - 3).toInt(), 36, (cy - 9).toInt(), c1); t.linea(36, (cy - 9).toInt(), 38, (cy - 3).toInt(), c1); t.palla(16f, cy - 1, 8f, 3f, d) }
                t.triangolo(31, (cy - 8).toInt(), 37, (cy - 6).toInt(), 33, (cy - 1).toInt(), c1)
                t.occhio(33, (cy - 7).toInt(), iride = c("c8e06a"))
                t.linea(35, (cy - 8).toInt(), 42, (cy - 14).toInt(), scuro(c1))
            }
            else -> {
                // formica, api, vespe, zanzara, lucciola: testa, torace, addome
                val strisce = tipo in setOf(Insetto.APE, Insetto.VESPA, Insetto.CALABRONE, Insetto.ZANZARA)
                t.palla(14f, cy + 1, 8f * s, 6f * s, c1)
                if (strisce) for (k in 0..3) t.rett((8 + k * 4 * s).toInt(), (cy - 4 * s).toInt(), 2, (10 * s).toInt(), d)
                if (tipo == Insetto.LUCCIOLA) { t.ellisse(9f, cy + 2, 6f, 5f, Color(1f, 1f, 0.5f, 1f)); t.ellisse(9f, cy + 2, 3f, 3f, Color.WHITE) }
                t.palla(24f, cy - 1, 4.5f * s, 4f * s, if (tipo == Insetto.FORMICA) c1 else d)
                t.palla(32f, cy - 3, 4.5f * s, 4f * s, c1)
                t.occhio(33, (cy - 5).toInt(), iride = if (tipo == Insetto.FORMICA) null else c("d9363e"))
                if (tipo == Insetto.ZANZARA) t.linea(36, (cy - 2).toInt(), 44, (cy + 2).toInt(), NERO)
                if (tipo == Insetto.FORMICA) { t.linea(35, (cy - 1).toInt(), 38, (cy + 1).toInt(), NERO) }
            }
        }
        // antenne
        t.linea(34, (cy - 6).toInt(), 38, (cy - 13).toInt(), NERO)
        t.linea(32, (cy - 6).toInt(), 33, (cy - 14).toInt(), NERO)
    }

    private fun farfalla(t: Tela, ala1: String, ala2: String, falena: Boolean) {
        val a = c(ala1)
        val b = c(ala2)
        t.palla(15f, 18f, 11f, 10f, a); t.palla(33f, 18f, 11f, 10f, a)
        t.palla(17f, 33f, 8f, 7f, scuro(a)); t.palla(31f, 33f, 8f, 7f, scuro(a))
        t.ellisse(13f, 16f, 4f, 3.5f, b); t.ellisse(35f, 16f, 4f, 3.5f, b)
        if (falena) { t.ellisse(13f, 16f, 2f, 2f, NERO); t.ellisse(35f, 16f, 2f, 2f, NERO) }
        else { t.ellisse(9f, 11f, 2.5f, 2f, NERO); t.ellisse(39f, 11f, 2.5f, 2f, NERO) }
        t.palla(24f, 26f, 2.5f, 11f, c("3a3a3a"))
        t.palla(24f, 14f, 3f, 3f, c("3a3a3a"))
        t.linea(23, 12, 19, 4, NERO); t.linea(25, 12, 29, 4, NERO)
        t.occhio(24, 13)
    }

    private fun libellula(t: Tela) {
        t.ellisse(18f, 18f, 12f, 3.5f, Color(0.8f, 0.93f, 1f, 1f)); t.ellisse(18f, 25f, 11f, 3f, Color(0.75f, 0.9f, 1f, 1f))
        t.ellisse(30f, 18f, 12f, 3.5f, Color(0.8f, 0.93f, 1f, 1f)); t.ellisse(30f, 25f, 11f, 3f, Color(0.75f, 0.9f, 1f, 1f))
        for (k in 0..14) t.ellisse(24f - k * 1.2f + 14f, 22f, 1.6f, 1.6f, if (k % 3 == 0) c("1f4f8f") else c("2a7fd4"))
        t.palla(40f, 21f, 4f, 4f, c("2a7fd4"))
        t.occhio(40, 18, true, c("3fa34d"))
    }

    private fun ragno(t: Tela, corpo: String, det: String, peloso: Boolean, croce: Boolean) {
        val c1 = c(corpo)
        for (k in 0..3) {
            val y = 24 + k * 3
            t.linea(22, y, 8 - k, y - 8 + k * 5, scuro(c1)); t.linea(8 - k, y - 8 + k * 5, 5 - k, y + 2 + k * 4, scuro(c1))
            t.linea(28, y, 40 + k, y - 8 + k * 5, scuro(c1)); t.linea(40 + k, y - 8 + k * 5, 43 + k, y + 2 + k * 4, scuro(c1))
        }
        t.palla(19f, 30f, 10f, 9f, c1)
        if (croce) { t.linea(19, 23, 19, 36, c(det)); t.linea(14, 28, 24, 28, c(det)) }
        if (peloso) { val r = Random(11); repeat(30) { t.punto((10 + r.nextFloat() * 18).toInt(), (22 + r.nextFloat() * 16).toInt(), chiaro(c1)) } }
        t.palla(31f, 27f, 6f, 5.5f, if (peloso) c1 else c(det))
        t.occhio(32, 24, iride = c("d9363e")); t.punto(35, 25, c("d9363e"))
    }

    private fun scorpione(t: Tela) {
        val c1 = c("8a6a2f")
        for (k in 0..9) t.ellisse(12f - k * 0.3f, 32f - k * 2.2f + (k * k) * 0.08f, 2.6f, 2.2f, if (k % 2 == 0) c1 else scuro(c1))
        t.triangolo(13, 11, 18, 13, 14, 16, c("3a2a12"))
        for (k in 0..3) t.linea(18 + k * 4, 36, 15 + k * 5, 42, scuro(c1))
        t.palla(24f, 34f, 10f, 4.5f, c1)
        t.palla(36f, 33f, 4f, 3.5f, c1)
        t.linea(38, 32, 44, 27, c1); t.palla(44f, 25f, 3f, 2.2f, c1)
        t.linea(38, 35, 44, 38, c1); t.palla(44f, 39f, 3f, 2.2f, c1)
        t.occhio(37, 31)
    }

    private fun lumaca(t: Tela) {
        t.palla(26f, 40f, 16f, 3.2f, c("b9a88a"))
        t.palla(38f, 35f, 4f, 5f, c("b9a88a"))
        t.linea(38, 31, 37, 24, c("8a7a60")); t.linea(40, 31, 42, 24, c("8a7a60"))
        t.palla(37f, 24f, 1.5f, 1.5f, NERO); t.palla(42f, 24f, 1.5f, 1.5f, NERO)
        t.palla(22f, 29f, 11f, 10f, c("b5703a"))
        for (k in 0..30) { val a = k / 30.0 * PI * 4; val r = 9f - k * 0.27f; t.punto((22 + cos(a) * r).toInt(), (29 + sin(a) * r).toInt(), c("6e3f1c")) }
    }

    private fun gambero(t: Tela) {
        val c1 = c("8a4a2f")
        for (k in 0..4) t.ellisse(14f - k * 2.2f, 32f + k * 1.2f, 4f - k * 0.4f, 3.2f, if (k % 2 == 0) c1 else scuro(c1))
        t.triangolo(4, 36, 2, 42, 8, 41, scuro(c1))
        t.palla(24f, 30f, 9f, 5f, c1)
        for (k in 0..3) t.linea(19 + k * 3, 34, 17 + k * 3, 40, scuro(c1))
        t.linea(30, 29, 38, 24, c1); t.palla(41f, 22f, 4f, 2.6f, c1); t.triangolo(43, 20, 47, 18, 44, 23, scuro(c1))
        t.linea(30, 32, 38, 36, c1); t.palla(41f, 37f, 4f, 2.6f, c1)
        t.linea(32, 27, 46, 16, scuro(c1)); t.linea(33, 28, 46, 30, scuro(c1))
        t.occhio(31, 26)
    }

    private fun pipistrello(t: Tela, corpo: String) {
        val c1 = c(corpo)
        val membrana = c("4a3a4a")
        t.triangolo(24, 22, 2, 14, 8, 34, membrana); t.triangolo(24, 22, 46, 14, 40, 34, membrana)
        for (x in listOf(2, 8, 14)) t.linea(22, 22, x, 34 - (x / 3), scuro(membrana))
        for (x in listOf(46, 40, 34)) t.linea(26, 22, x, 34 - ((48 - x) / 3), scuro(membrana))
        t.palla(24f, 26f, 5f, 7f, c1)
        t.triangolo(19, 18, 21, 10, 23, 18, c1); t.triangolo(25, 18, 27, 10, 29, 18, c1)
        t.palla(24f, 19f, 4f, 3.5f, c1)
        t.occhio(21, 18); t.occhio(25, 18)
        t.punto(23, 22, Color.WHITE); t.punto(25, 22, Color.WHITE)
    }

    private fun primate(t: Tela, corpo: String, viso: String, gorilla: Boolean) {
        val c1 = c(corpo)
        val v = c(viso)
        val s = if (gorilla) 1.25f else 1f
        t.zampa(17, 34, (3 * s).toInt(), 9, scuro(c1)); t.zampa(27, 34, (3 * s).toInt(), 9, scuro(c1))
        t.palla(24f, 29f, 10f * s, 11f * s, c1)
        if (gorilla) t.ellisse(24f, 31f, 7f, 7f, scuro(c1)) else t.ellisse(24f, 32f, 6f, 7f, v)
        t.palla(12f, 31f, 3f * s, 9f * s, c1); t.palla(36f, 31f, 3f * s, 9f * s, c1)
        if (!gorilla) { t.palla(14f, 13f, 2.5f, 2.5f, v); t.palla(34f, 13f, 2.5f, 2.5f, v) }
        t.palla(24f, 14f, 7.5f * s, 7f * s, c1)
        t.ellisse(24f, 16f, 5f * s, 4.5f * s, v)
        if (gorilla) t.rett(18, 11, 12, 2, scuro(c1))
        t.occhio(20, 13); t.occhio(26, 13)
        t.linea(22, 19, 26, 19, scuro(v))
        if (!gorilla) { t.punto(23, 17, NERO); t.punto(25, 17, NERO) }
    }

    private fun tricheco(t: Tela) {
        val c1 = c("8a6a52")
        t.palla(20f, 31f, 15f, 11f, c1)
        t.ellisse(14f, 42f, 6f, 2f, scuro(c1)); t.ellisse(30f, 42f, 5f, 2f, scuro(c1))
        t.palla(34f, 22f, 8f, 7f, c1)
        t.palla(38f, 26f, 5f, 3.5f, c("c9a98a"))
        t.rett(35, 28, 2, 10, c("f5f0e0")); t.rett(40, 28, 2, 10, c("f5f0e0"))
        for (k in 0..3) t.punto(36 + k * 2, 25, scuro(c1))
        t.occhio(35, 18)
    }

    private fun riccio(t: Tela, istrice: Boolean) {
        val corpo = c(if (istrice) "3a3028" else "6e5a45")
        for (k in 0..22) {
            val a = PI * (0.05 + k / 22.0 * 0.9)
            val l = if (istrice) 14f else 8f
            val x0 = 21f - cos(a).toFloat() * 9f
            val y0 = 33f - sin(a).toFloat() * 7f
            t.linea(x0.toInt(), y0.toInt(), (x0 - cos(a).toFloat() * l).toInt(), (y0 - sin(a).toFloat() * l).toInt(), if (k % 2 == 0) c("2a2018") else c(if (istrice) "e8e0d0" else "a08a70"))
        }
        t.palla(21f, 34f, 11f, 7.5f, corpo)
        t.palla(33f, 37f, 5f, 4f, c("c9a98a"))
        t.punto(38, 37, NERO); t.punto(37, 37, NERO)
        t.occhio(32, 34)
        t.zampa(16, 40, 2, 3, scuro(corpo)); t.zampa(28, 40, 2, 3, scuro(corpo))
    }

    // ---------------------------------------------------------------- le specie

    private val QUADRUPEDI = mapOf(
        "Coniglio selvatico" to Quadrupede("9a7d5e", "e6d6c0", lung = 8f, alt = 6f, gambe = 3, testa = 5f, muso = 1, orecchie = Orecchie.LUNGA, coda = Coda.CORTA, basso = true),
        "Lepre" to Quadrupede("a8865a", "e8d9b8", lung = 9f, alt = 6f, gambe = 5, testa = 5f, muso = 1, orecchie = Orecchie.LUNGA, coda = Coda.CORTA),
        "Lepre variabile" to Quadrupede("eef1f4", "ffffff", "2a2a2a", lung = 9f, alt = 6f, gambe = 5, testa = 5f, muso = 1, orecchie = Orecchie.LUNGA, coda = Coda.CORTA),
        "Scoiattolo rosso" to Quadrupede("c0602a", "f2dcc0", lung = 7f, alt = 5.5f, gambe = 3, testa = 4.5f, muso = 1, orecchie = Orecchie.PUNTA, coda = Coda.SU, basso = true),
        "Topo campagnolo" to Quadrupede("8a7058", "d8c8b0", lung = 7f, alt = 5f, gambe = 2, testa = 4f, muso = 2, orecchie = Orecchie.TONDA, coda = Coda.SOTTILE, basso = true),
        "Topolino" to Quadrupede("9e9a96", "e8e4e0", lung = 7f, alt = 5f, gambe = 2, testa = 4.2f, muso = 2, orecchie = Orecchie.TONDA, coda = Coda.SOTTILE, basso = true),
        "Ratto" to Quadrupede("6e6258", "b8aea4", lung = 9f, alt = 5.5f, gambe = 3, testa = 4.5f, muso = 3, orecchie = Orecchie.TONDA, coda = Coda.SOTTILE, basso = true),
        "Ghiro" to Quadrupede("9a9590", "eeeae4", "3a3530", lung = 7f, alt = 5.5f, gambe = 2, testa = 4.5f, muso = 1, orecchie = Orecchie.TONDA, coda = Coda.FOLTA, motivo = Motivo.MASCHERA, basso = true),
        "Marmotta" to Quadrupede("8a6a45", "c9a98a", lung = 10f, alt = 7.5f, gambe = 3, testa = 5f, muso = 2, orecchie = Orecchie.PICCOLA, coda = Coda.CORTA, basso = true),
        "Nutria" to Quadrupede("6a4a30", "a88a6a", lung = 11f, alt = 6.5f, gambe = 3, testa = 5f, muso = 3, orecchie = Orecchie.PICCOLA, coda = Coda.SOTTILE, basso = true),
        "Lontra" to Quadrupede("5a3e28", "c9b090", lung = 12f, alt = 5f, gambe = 3, testa = 4.5f, muso = 2, orecchie = Orecchie.PICCOLA, coda = Coda.SOTTILE, basso = true),
        "Donnola" to Quadrupede("a8683a", "f2e8d8", lung = 11f, alt = 4f, gambe = 3, testa = 4f, muso = 2, orecchie = Orecchie.PICCOLA, coda = Coda.SOTTILE, basso = true),
        "Ermellino" to Quadrupede("f4f2ee", "ffffff", "15151c", lung = 11f, alt = 4f, gambe = 3, testa = 4f, muso = 2, orecchie = Orecchie.PICCOLA, coda = Coda.CIUFFO, basso = true),
        "Faina" to Quadrupede("6a4a32", "f0eadc", lung = 11f, alt = 4.5f, gambe = 3, testa = 4.2f, muso = 2, orecchie = Orecchie.TONDA, coda = Coda.FOLTA, basso = true),
        "Tasso" to Quadrupede("8a8682", "3a3632", "f4f4f0", lung = 11f, alt = 6.5f, gambe = 3, testa = 5f, muso = 3, orecchie = Orecchie.PICCOLA, coda = Coda.CORTA, motivo = Motivo.STRISCE, basso = true),
        "Procione" to Quadrupede("8a8682", "c9c5c0", "2a2622", lung = 10f, alt = 6.5f, gambe = 4, testa = 5f, muso = 2, orecchie = Orecchie.PUNTA, coda = Coda.ANELLI, motivo = Motivo.MASCHERA),
        "Volpe rossa" to Quadrupede("d0682a", "f4ecdc", "2a1a12", lung = 10f, alt = 5.5f, gambe = 6, testa = 5f, muso = 4, orecchie = Orecchie.PUNTA, coda = Coda.FOLTA, occhiGialli = true),
        "Sciacallo dorato" to Quadrupede("c8a060", "eadcc0", lung = 10f, alt = 5.5f, gambe = 7, testa = 5f, muso = 4, orecchie = Orecchie.PUNTA, coda = Coda.FOLTA, occhiGialli = true),
        "Lupo" to Quadrupede("8a8a88", "d8d6d2", lung = 12f, alt = 6.5f, gambe = 8, testa = 5.5f, muso = 4, orecchie = Orecchie.PUNTA, coda = Coda.FOLTA, occhiGialli = true),
        "Cane randagio" to Quadrupede("a8865e", "e6d8c0", lung = 10f, alt = 6f, gambe = 7, testa = 5f, muso = 3, orecchie = Orecchie.TONDA, coda = Coda.SOTTILE),
        "Iena maculata" to Quadrupede("b8a070", "d8c8a0", "4a3a28", lung = 11f, alt = 7f, gambe = 7, testa = 5.5f, muso = 3, orecchie = Orecchie.TONDA, coda = Coda.CORTA, motivo = Motivo.MACCHIE),
        "Gatto randagio" to Quadrupede("9e8a72", "e8dcc8", "5a4a3a", lung = 9f, alt = 5.5f, gambe = 6, testa = 5f, muso = 1, orecchie = Orecchie.PUNTA, coda = Coda.SOTTILE, motivo = Motivo.STRISCE, occhiGialli = true),
        "Gatto selvatico" to Quadrupede("8a7a62", "d8ccb8", "3a2e24", lung = 10f, alt = 6f, gambe = 6, testa = 5.2f, muso = 1, orecchie = Orecchie.PUNTA, coda = Coda.FOLTA, motivo = Motivo.STRISCE, occhiGialli = true),
        "Lince" to Quadrupede("c8a070", "f0e6d4", "4a3628", lung = 10f, alt = 6.5f, gambe = 7, testa = 5.5f, muso = 1, orecchie = Orecchie.PUNTA, coda = Coda.CORTA, motivo = Motivo.MACCHIE, occhiGialli = true),
        "Leone" to Quadrupede("d8a450", "f0dcb0", "8a5424", lung = 13f, alt = 7.5f, gambe = 8, testa = 5.5f, muso = 2, orecchie = Orecchie.TONDA, coda = Coda.CIUFFO, motivo = Motivo.CRINIERA, occhiGialli = true),
        "Tigre" to Quadrupede("e07a2a", "f6ecdc", "1a1410", lung = 13f, alt = 7.5f, gambe = 8, testa = 5.8f, muso = 2, orecchie = Orecchie.TONDA, coda = Coda.SOTTILE, motivo = Motivo.STRISCE, occhiGialli = true),
        "Leopardo" to Quadrupede("d8b060", "f4e8cc", "2a1e14", lung = 12f, alt = 6.5f, gambe = 8, testa = 5f, muso = 2, orecchie = Orecchie.TONDA, coda = Coda.SOTTILE, motivo = Motivo.ROSETTE, occhiGialli = true),
        "Giaguaro" to Quadrupede("c89a50", "f0e0c0", "1a140e", lung = 13f, alt = 7f, gambe = 7, testa = 5.8f, muso = 2, orecchie = Orecchie.TONDA, coda = Coda.SOTTILE, motivo = Motivo.ROSETTE, occhiGialli = true),
        "Pantera nera" to Quadrupede("22222c", "2e2e3a", "44445a", lung = 13f, alt = 7f, gambe = 8, testa = 5.5f, muso = 2, orecchie = Orecchie.TONDA, coda = Coda.SOTTILE, motivo = Motivo.PUNTINI, occhiGialli = true),
        "Capriolo" to Quadrupede("a8703a", "eadcc0", lung = 10f, alt = 6f, gambe = 10, testa = 4.5f, muso = 3, orecchie = Orecchie.PUNTA, coda = Coda.CORTA, collo = 3, corna = Corna.CORTE),
        "Cervo" to Quadrupede("8a5a32", "d8c0a0", lung = 12f, alt = 7f, gambe = 11, testa = 5f, muso = 3, orecchie = Orecchie.PUNTA, coda = Coda.CORTA, collo = 3, corna = Corna.PALCHI),
        "Camoscio" to Quadrupede("6a5240", "d8c8b0", "1a1410", lung = 10f, alt = 6.5f, gambe = 9, testa = 4.5f, muso = 2, orecchie = Orecchie.PUNTA, coda = Coda.CORTA, collo = 2, corna = Corna.CORTE, motivo = Motivo.MASCHERA),
        "Stambecco" to Quadrupede("8a7a68", "c8b8a4", lung = 11f, alt = 7f, gambe = 9, testa = 5f, muso = 2, orecchie = Orecchie.PICCOLA, coda = Coda.CORTA, collo = 2, corna = Corna.RICURVE),
        "Cinghiale" to Quadrupede("4a3a30", "6a5a4c", lung = 12f, alt = 8f, gambe = 5, testa = 6f, muso = 5, orecchie = Orecchie.PUNTA, coda = Coda.CORTA, zanne = true),
        "Giraffa" to Quadrupede("e8b860", "f6e6c4", "8a4a1a", lung = 10f, alt = 6f, gambe = 12, testa = 4f, muso = 2, orecchie = Orecchie.PICCOLA, coda = Coda.CIUFFO, collo = 14, corna = Corna.OSSICONI, motivo = Motivo.MACCHIE),
        "Rinoceronte" to Quadrupede("8a8a90", "a8a8ae", lung = 14f, alt = 9f, gambe = 6, testa = 6f, muso = 4, orecchie = Orecchie.PUNTA, coda = Coda.CORTA, corna = Corna.NASO),
        "Elefante africano" to Quadrupede("8a8a92", "a4a4ac", lung = 14f, alt = 10f, gambe = 7, testa = 6.5f, muso = 0, orecchie = Orecchie.GRANDE, coda = Coda.CIUFFO, proboscide = true),
        "Orso bruno" to Quadrupede("6a4a30", "8a6a48", lung = 14f, alt = 9f, gambe = 6, testa = 6f, muso = 3, orecchie = Orecchie.TONDA, coda = Coda.CORTA),
        "Orso polare" to Quadrupede("eeeae0", "ffffff", lung = 14f, alt = 9f, gambe = 6, testa = 6f, muso = 4, orecchie = Orecchie.TONDA, coda = Coda.CORTA),
    )

    private val UCCELLI = mapOf(
        "Passero" to Uccello("a07850", "7a5a3a", "e0d4c0", "8a6a4a", "4a3a2a"),
        "Merlo" to Uccello("22222a", "1a1a22", "2e2e38", "22222a", "f2a020"),
        "Pettirosso" to Uccello("8a7058", "6e5644", "e8642a", "8a7058", "3a2a1a"),
        "Gazza" to Uccello("1a1a24", "2a3a6a", "f4f4f0", "1a1a24", "1a1a24", codaLunga = true),
        "Piccione" to Uccello("8a8e9a", "6e7280", "9a8aa8", "6e7a8a", "c8a0a0", taglia = 1.1f),
        "Cornacchia grigia" to Uccello("9a9a9e", "1e1e24", "a4a4a8", "1e1e24", "1e1e24", Becco.CORTO, taglia = 1.15f),
        "Gabbiano reale" to Uccello("f4f4f2", "a8b0b8", "ffffff", "f4f4f2", "f2c12e", Becco.UNCINATO, taglia = 1.15f),
        "Airone cenerino" to Uccello("a8acb2", "7a7e86", "e6e8ea", "f0f0f0", "e8b83a", Becco.LUNGO, collo = 8, zampeLunghe = true, ciuffo = "22222a"),
        "Picchio verde" to Uccello("5a9a3a", "4a7a2a", "c8d870", "d9363e", "3a3a3a", Becco.LUNGO),
        "Poiana" to Uccello("7a5a3a", "5a4028", "e0ccaa", "7a5a3a", "3a3a3a", Becco.UNCINATO, taglia = 1.2f),
        "Martin pescatore" to Uccello("2a8ad0", "1a6aa8", "e8782a", "2a8ad0", "1a1a1a", Becco.LUNGO),
        "Falco pellegrino" to Uccello("5a6a7a", "3a4a5a", "e8e0d0", "2a3038", "f2c12e", Becco.UNCINATO, taglia = 1.15f),
        "Ara (pappagallo)" to Uccello("e02a2a", "2a6ad8", "e02a2a", "e02a2a", "e8e0d0", Becco.GROSSO, codaLunga = true),
        "Condor delle Ande" to Uccello("1e1e24", "2a2a30", "f4f4f0", "d89a8a", "e0d0b0", Becco.UNCINATO, taglia = 1.3f),
        "Aquila arpia" to Uccello("5a5a62", "3a3a42", "f0f0ec", "a8a8ae", "2a2a2a", Becco.UNCINATO, taglia = 1.3f, ciuffo = "3a3a42", sopracciglio = true),
        "Aquila reale" to Uccello("6a4a2a", "4a3018", "8a6a40", "c8a050", "f2c12e", Becco.UNCINATO, taglia = 1.3f, sopracciglio = true),
        "Germano reale" to Uccello("8a7458", "6a5a48", "a88a6a", "2a7a3a", "f2c12e", Becco.PIATTO, acqua = true),
        "Cigno reale" to Uccello("fafaf8", "e8e8e4", "ffffff", "fafaf8", "f28a2a", Becco.PIATTO, collo = 10, acqua = true, taglia = 1.1f),
        "Gallo cedrone" to Uccello("2a2a32", "4a3a2a", "2a4a3a", "2a2a32", "e8e0c8", Becco.CORTO, taglia = 1.2f, ventaglio = true, sopracciglio = true),
    )

    private val PESCI = mapOf(
        "Carpa" to Pesce("c8963a", "f0dca0", "a8762a", lung = 13f, alt = 8f, baffi = true),
        "Trota" to Pesce("8a9a7a", "f0e0d8", "7a8a6a", macchie = "d9363e"),
        "Luccio" to Pesce("6a8a4a", "e8e8c8", "5a7a3a", lung = 16f, alt = 5.5f, macchie = "d8e0a0"),
        "Squalo bianco" to Pesce("6a7a8a", "f4f4f4", "5a6a7a", lung = 16f, alt = 7f, denti = true),
        "Delfino" to Pesce("6a8aa8", "dfe8ef", "5a7a98", lung = 15f, alt = 6.5f, rostro = true),
        "Orca" to Pesce("15151c", "f4f4f4", "15151c", lung = 16f, alt = 7.5f, orca = true),
    )

    private val RETTILI = mapOf(
        "Lucertola muraiola" to Rettile("8a7a5a", "d8ccaa", "4a3a2a"),
        "Ramarro" to Rettile("4aa83a", "d8e870", "2a7a2a", lung = 11f),
        "Geco" to Rettile("c8b8a0", "eee4d8", "8a7a6a", lung = 9f, coda = 9f, muso = 2, occhiGrandi = true),
        "Salamandra pezzata" to Rettile("1e1e24", "2a2a30", "f2c12e", lung = 10f, coda = 9f, muso = 2),
        "Drago di Komodo" to Rettile("6a6a4a", "9a9070", "4a4a30", lung = 13f, coda = 14f, muso = 4, grande = true),
        "Coccodrillo del Nilo" to Rettile("4a6a3a", "a8b080", lung = 13f, coda = 15f, muso = 7, grande = true, creste = true),
        "Orbettino" to Rettile("a8885a", "d8c090", lung = 12f, coda = 14f, muso = 1, zampe = false),
    )

    /** Il ritratto di una specie, come Pixmap 48×48 (chi lo usa lo trasforma in Texture). */
    fun disegna(specie: Specie): Pixmap {
        val p = Pixmap(LATO, LATO, Pixmap.Format.RGBA8888)
        p.blending = Pixmap.Blending.None
        p.setColor(0f, 0f, 0f, 0f)
        p.fill()
        val t = Tela(p)
        aura(t, specie.rarita)
        val n = specie.nome
        when {
            n in QUADRUPEDI -> quadrupede(t, QUADRUPEDI.getValue(n))
            n in UCCELLI -> uccello(t, UCCELLI.getValue(n))
            n in PESCI -> pesce(t, PESCI.getValue(n))
            n in RETTILI -> rettile(t, RETTILI.getValue(n))
            n == "Civetta" -> gufo(t, "9a7a5a", "c8b090", "f2c12e", ciuffi = false, cuore = false)
            n == "Gufo reale" -> gufo(t, "8a6a42", "c8a878", "f28a2a", ciuffi = true, cuore = false)
            n == "Barbagianni" -> gufo(t, "d8b070", "f8f4ec", "1a1a1a", ciuffi = false, cuore = true)
            n == "Gufo delle nevi" -> gufo(t, "f4f4f2", "ffffff", "f2c12e", ciuffi = false, cuore = false)
            n == "Pinguino imperatore" -> pinguino(t)
            n == "Rana verde" -> rana(t, "5aa83a", "e8e8b0", bitorzoli = false)
            n == "Rospo comune" -> rana(t, "8a6a42", "d8c8a0", bitorzoli = true)
            n == "Biscia d'acqua" -> serpente(t, "5a6a4a", "f2e070", "1e1e24", cappuccio = false, rombi = false)
            n == "Vipera comune" -> serpente(t, "a08a68", "d8c8a8", "2a2018", cappuccio = false, rombi = true)
            n == "Cobra reale" -> serpente(t, "7a6a3a", "e8d8a0", "3a3020", cappuccio = true, rombi = false)
            n == "Saettone" -> serpente(t, "6a5a3a", "e8e0a0", null, cappuccio = false, rombi = false)
            n == "Tartaruga palustre" -> tartaruga(t, "3a4a2a", "5a6a3a", armadillo = false)
            n == "Testuggine di Hermann" -> tartaruga(t, "a8883a", "c8b070", armadillo = false)
            n == "Armadillo" -> tartaruga(t, "a88a78", "d8b8a8", armadillo = true)
            n == "Formica" -> insetto(t, Insetto.FORMICA, "3a2218", "2a1810")
            n == "Coccinella" -> insetto(t, Insetto.COCCINELLA, "d9262e", "15151c")
            n == "Ape" -> insetto(t, Insetto.APE, "e8b02a", "2a2018")
            n == "Vespa" -> insetto(t, Insetto.VESPA, "f2d02a", "15151c")
            n == "Calabrone" -> insetto(t, Insetto.CALABRONE, "b8742a", "3a2010")
            n == "Calabrone gigante asiatico" -> insetto(t, Insetto.CALABRONE, "e8a02a", "2a1a10", grande = true)
            n == "Zanzara tigre" -> insetto(t, Insetto.ZANZARA, "2a2a30", "f4f4f4")
            n == "Lucciola" -> insetto(t, Insetto.LUCCIOLA, "4a3a30", "d9363e")
            n == "Cavalletta" -> insetto(t, Insetto.CAVALLETTA, "7ab83a", "5a9a2a")
            n == "Mantide religiosa" -> insetto(t, Insetto.MANTIDE, "8ac84a", "6aa83a")
            n == "Cervo volante" -> insetto(t, Insetto.CERVO, "3a2218", "4a2a1a")
            n == "Scarabeo Ercole" -> insetto(t, Insetto.SCARABEO, "c8b870", "2a2018", grande = true)
            n == "Cavolaia (farfalla)" -> farfalla(t, "f4f2ea", "f2e6a0", falena = false)
            n == "Falena" -> farfalla(t, "9a8a70", "c8b890", falena = true)
            n == "Libellula" -> libellula(t)
            n == "Ragno crociato" -> ragno(t, "8a5a2a", "f4ecd8", peloso = false, croce = true)
            n == "Tarantola Golia" -> ragno(t, "5a4030", "8a6a50", peloso = true, croce = false)
            n == "Scorpione italiano" -> scorpione(t)
            n == "Lumaca" -> lumaca(t)
            n == "Gambero di fiume" -> gambero(t)
            n == "Pipistrello nano" -> pipistrello(t, "6a5040")
            n == "Macaco" -> primate(t, "a8906a", "e8b8a0", gorilla = false)
            n == "Gorilla" -> primate(t, "2a2a30", "4a4a52", gorilla = true)
            n == "Tricheco" -> tricheco(t)
            n == "Riccio" -> riccio(t, istrice = false)
            n == "Istrice" -> riccio(t, istrice = true)
            else -> quadrupede(t, Quadrupede(coloreDi(specie.tipo), "e8e0d0"))
        }
        contorno(p)
        return p
    }

    private fun coloreDi(tipo: Tipo) = when (tipo) {
        Tipo.ACQUA -> "3a8ee6"; Tipo.ERBA -> "4caf50"; Tipo.URBANO -> "9e9e9e"; Tipo.VOLANTE -> "7fc8f0"
        Tipo.INSETTO -> "b5c22b"; Tipo.NOTTURNO -> "6a45b8"; Tipo.MONTAGNA -> "9a7a62"
    }

    /** Un alone leggero dietro gli animali rari, epici, leggendari e mitici. */
    private fun aura(t: Tela, r: Rarita) {
        val colore = Grafica.coloreRarita(r) ?: return
        for (y in 0 until LATO) for (x in 0 until LATO) {
            val d = kotlin.math.hypot(x - 24f, y - 26f)
            if (d < 23f) t.punto(x, y, Color(colore.r, colore.g, colore.b, (1f - d / 23f) * 0.45f))
        }
        if (r >= Rarita.LEGGENDARIO) for ((x, y) in listOf(5 to 8, 42 to 6, 44 to 30, 3 to 34, 24 to 2)) {
            t.punto(x, y, Color.WHITE); t.punto(x - 1, y, colore); t.punto(x + 1, y, colore); t.punto(x, y - 1, colore); t.punto(x, y + 1, colore)
        }
    }

    /** Contorno scuro attorno alla figura: la fa staccare dallo sfondo. */
    private fun contorno(p: Pixmap) {
        val pieno = Array(LATO) { y -> BooleanArray(LATO) { x -> (p.getPixel(x, y) and 0xff) >= 230 } }
        p.setColor(Color(0.08f, 0.08f, 0.11f, 1f))
        for (y in 0 until LATO) for (x in 0 until LATO) {
            if (pieno[y][x]) continue
            val vicino = (x > 0 && pieno[y][x - 1]) || (x < LATO - 1 && pieno[y][x + 1]) || (y > 0 && pieno[y - 1][x]) || (y < LATO - 1 && pieno[y + 1][x])
            if (vicino) p.drawPixel(x, y)
        }
    }
}
