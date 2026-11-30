package animix

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Align

/** I colori dell'interfaccia, tutti in un posto. */
object Tema {
    val FONDO: Color = Color.valueOf("172030")
    val PANNELLO: Color = Color.valueOf("1f2a3c")
    val SCHEDA: Color = Color.valueOf("2a3850")
    val INTESTAZIONE: Color = Color.valueOf("2f4468")
    val ORO: Color = Color.valueOf("ffd54f")
    val TESTO: Color = Color.WHITE
    val GRIGIO: Color = Color.valueOf("aab6c8")
    val VERDE: Color = Color.valueOf("2e9e5b")
    val BLU: Color = Color.valueOf("2f6fdb")
    val ROSSO: Color = Color.valueOf("d84a4a")
    val SPENTO: Color = Color.valueOf("4a5568")
    val OMBRA = Color(0f, 0f, 0f, 0.35f)
}

/** Piccoli aiuti per disegnare l'interfaccia con uno SpriteBatch: pannelli arrotondati, testo, barre. */
class Disegno(val batch: SpriteBatch, val font: BitmapFont, val grafica: Grafica) {
    private val misura = GlyphLayout()
    private val tondo = NinePatch(TextureRegion(grafica.tondo), 22, 22, 22, 22).apply { scale(0.5f, 0.5f) }
    private val tondino = NinePatch(TextureRegion(grafica.tondoPiccolo), 6, 6, 6, 6).apply { scale(0.5f, 0.5f) }
    private val tmp = Color()

    companion object {
        /** Il font è generato più grande dello schermo virtuale (640×360): qui si riporta alla misura giusta. */
        var FATTORE = 1f
    }

    fun rett(x: Float, y: Float, w: Float, h: Float, colore: Color) {
        batch.color = colore
        batch.draw(grafica.bianco, x, y, w, h)
        batch.color = Color.WHITE
    }

    /**
     * Pannello arrotondato, con un'ombra leggera sotto, un contorno più scuro e una riga di luce in alto:
     * così sembra in rilievo. [bordo] = false per le forme piatte (per esempio il lucido dei bottoni).
     */
    fun pannello(x: Float, y: Float, w: Float, h: Float, colore: Color, ombra: Boolean = true, piccolo: Boolean = false,
                 bordo: Boolean = true) {
        val stretto = piccolo || h < 24f || w < 24f
        val np = if (stretto) tondino else tondo
        if (ombra) {
            np.color = tmp.set(0f, 0f, 0f, 0.35f * colore.a)
            np.draw(batch, x + 1.5f, y - 2.5f, w, h)
        }
        if (bordo && w > 4f && h > 4f) {
            np.color = tmp.set(colore.r * 0.5f, colore.g * 0.5f, colore.b * 0.5f, colore.a)
            np.draw(batch, x, y, w, h)
            np.color = colore
            np.draw(batch, x + 1f, y + 1f, w - 2f, h - 2f)
            // riga di luce sotto il bordo in alto
            val r = if (stretto) 3f else 10f
            if (h >= 10f && w > 2 * r + 2f) {
                batch.color = tmp.set(1f, 1f, 1f, 0.16f * colore.a)
                batch.draw(grafica.bianco, x + r, y + h - 2.5f, w - 2 * r, 1f)
            }
        } else {
            np.color = colore
            np.draw(batch, x, y, w, h)
        }
        batch.color = Color.WHITE
    }

    fun cornice(x: Float, y: Float, w: Float, h: Float, fondo: Color, bordo: Color = Color.WHITE) {
        pannello(x, y, w, h, bordo, bordo = false)
        pannello(x + 2f, y + 2f, w - 4f, h - 4f, fondo, ombra = false)
    }

    fun cerchio(cx: Float, cy: Float, r: Float, colore: Color) {
        batch.color = colore
        batch.draw(grafica.cerchio, cx - r, cy - r, 2 * r, 2 * r)
        batch.color = Color.WHITE
    }

    fun immagine(t: Texture, x: Float, y: Float, w: Float, h: Float) = batch.draw(t, x, y, w, h)

    private fun disegnabile(c: Char) = c == '\n' || font.data.hasGlyph(c)
    private fun leggibile(s: String) = if (s.all(::disegnabile)) s
        else s.filter(::disegnabile).replace("  ", " ").trim()

    /**
     * Scrive un testo; [y] è la riga in alto. I testi chiari hanno un'ombra leggera sotto, così si leggono
     * anche sopra il mondo; [ombra] = false la toglie.
     */
    fun testo(s: String, x: Float, y: Float, colore: Color = Color.WHITE, scala: Float = 1f,
              larghezza: Float = 0f, allinea: Int = Align.left, aCapo: Boolean = false, ombra: Boolean = true) {
        font.data.setScale(scala * FATTORE)
        val t = leggibile(s)
        val chiaro = colore.r * 0.3f + colore.g * 0.59f + colore.b * 0.11f > 0.45f
        if (ombra && chiaro) {
            font.color = tmp.set(0f, 0f, 0f, 0.5f * colore.a)
            font.draw(batch, t, x + 0.7f, y - 0.9f, larghezza, allinea, aCapo)
        }
        font.color = colore
        font.draw(batch, t, x, y, larghezza, allinea, aCapo)
        font.data.setScale(FATTORE)
        font.color = Color.WHITE
    }

    fun larghezzaTesto(s: String, scala: Float = 1f): Float {
        font.data.setScale(scala * FATTORE)
        misura.setText(font, leggibile(s))
        font.data.setScale(FATTORE)
        return misura.width
    }

    fun altezzaTesto(s: String, scala: Float, larghezza: Float): Float {
        font.data.setScale(scala * FATTORE)
        misura.setText(font, leggibile(s), Color.WHITE, larghezza, Align.left, true)
        font.data.setScale(FATTORE)
        return misura.height
    }

    /** Barra arrotondata (PV, energia, esperienza): verde, gialla o rossa, o del colore dato. */
    fun barra(x: Float, y: Float, w: Float, h: Float, frazione: Float, colore: Color? = null) {
        pannello(x, y, w, h, Color.valueOf("12161f"), ombra = false, piccolo = true)
        val f = frazione.coerceIn(0f, 1f)
        val c = colore ?: when {
            f > 0.5f -> Color.valueOf("4caf50")
            f > 0.2f -> Color.valueOf("ffb300")
            else -> Color.valueOf("e53935")
        }
        if (f > 0f) {
            val lw = maxOf(h - 2f, (w - 2f) * f)
            pannello(x + 1f, y + 1f, lw, h - 2f, c, ombra = false, piccolo = true, bordo = false)
            // il lucido sulla metà di sopra
            if (h >= 6f) pannello(x + 2f, y + h / 2f, maxOf(2f, lw - 2f), (h - 3f) / 2f, tmp.set(1f, 1f, 1f, 0.22f),
                ombra = false, piccolo = true, bordo = false)
        }
    }

    /** Una pillola con un testo, per numeri e stati (coin, livello, ...). */
    fun pillola(testo: String, x: Float, y: Float, colore: Color, scala: Float = 0.7f, icona: Texture? = null): Float {
        val w = larghezzaTesto(testo, scala) + 14f + if (icona != null) 12f else 0f
        pannello(x, y, w, 16f, colore, piccolo = true)
        var tx = x + 7f
        if (icona != null) { batch.draw(icona, x + 4f, y + 3f, 10f, 10f); tx += 12f }
        testo(testo, tx, y + 12.5f, Color.WHITE, scala)
        return w
    }
}

/** Un bottone arrotondato e in rilievo. */
class Bottone(
    val x: Float, val y: Float, val w: Float, val h: Float,
    var testo: String, var colore: Color, var attivo: Boolean = true,
    val icona: Texture? = null,
    val azione: () -> Unit,
) {
    fun contiene(px: Float, py: Float) = px in x..(x + w) && py in y..(y + h)

    fun disegna(d: Disegno, scala: Float = 1f) {
        val fondo = if (attivo) colore else Tema.SPENTO
        val sotto = Color(fondo).mul(0.55f, 0.55f, 0.55f, 1f)
        // il fianco scuro sotto, il bottone con il bordo e il lucido sulla metà di sopra
        d.pannello(x, y - 2.5f, w, h, sotto, piccolo = h < 30f, bordo = false)
        d.pannello(x, y, w, h, fondo, ombra = false, piccolo = h < 30f)
        d.pannello(x + 2.5f, y + h * 0.52f, w - 5f, h * 0.4f, Color(1f, 1f, 1f, if (attivo) 0.13f else 0.06f), ombra = false,
            piccolo = true, bordo = false)
        var tx = x + 4f
        var tw = w - 8f
        if (icona != null) {
            val s = minOf(h - 8f, 22f)
            d.batch.draw(icona, x + 6f, y + (h - s) / 2, s, s)
            tx += s + 4f
            tw -= s + 4f
        }
        d.testo(testo, tx, y + h / 2 + 6 * scala, if (attivo) Color.WHITE else Color.LIGHT_GRAY, scala, tw, Align.center)
    }
}

/** Una riga di una [Finestra]: icona, titolo, sottotitolo e fino a 3 bottoni. */
class Voce(
    val titolo: String,
    val sotto: String = "",
    val icona: Texture? = null,
    val colore: Color? = null,
    val azioni: List<Azione> = emptyList(),
) {
    class Azione(val testo: String, val attiva: Boolean = true, val fai: () -> Unit)
}

/**
 * Una finestra sopra il gioco: intestazione con titolo e X per chiudere, testo, una lista di schede a pagine
 * e dei bottoni in fondo. Quando un'azione cambia qualcosa, chi l'ha aperta ricostruisce la finestra.
 */
class Finestra(
    val titolo: String,
    val testo: String = "",
    val voci: List<Voce> = emptyList(),
    val bottoni: List<Voce.Azione> = emptyList(),
    val chiudibile: Boolean = true,
) {
    var pagina = 0
    private val x0 = 20f
    private val y0 = 10f
    private val w = 600f
    private val h = 340f
    private val riga = 46f

    private class Pezzo(val bottone: Bottone, val scala: Float)

    private fun altoLista(d: Disegno): Float {
        val testoH = if (testo.isEmpty()) 0f else d.altezzaTesto(testo, 0.78f, w - 32f) + 10f
        return y0 + h - 40f - testoH
    }

    private fun perPagina(d: Disegno) = maxOf(1, ((altoLista(d) - (y0 + 50f)) / riga).toInt())

    private fun pezzi(d: Disegno, chiudi: () -> Unit): List<Pezzo> {
        val out = mutableListOf<Pezzo>()
        val alto = altoLista(d)
        val n = perPagina(d)
        val pagine = maxOf(1, (voci.size + n - 1) / n)
        pagina = pagina.coerceIn(0, pagine - 1)
        voci.drop(pagina * n).take(n).forEachIndexed { i, v ->
            val y = alto - (i + 1) * riga
            var x = x0 + w - 14f
            for (a in v.azioni.reversed()) {
                val bw = maxOf(64f, d.larghezzaTesto(a.testo, 0.68f) + 18f)
                x -= bw
                out += Pezzo(Bottone(x, y + 9f, bw, 26f, a.testo, Tema.VERDE, a.attiva, azione = a.fai), 0.68f)
                x -= 5f
            }
        }
        var bx = x0 + 12f
        for (a in bottoni) {
            val bw = maxOf(84f, d.larghezzaTesto(a.testo, 0.74f) + 20f)
            out += Pezzo(Bottone(bx, y0 + 10f, bw, 30f, a.testo, Tema.BLU, a.attiva, azione = a.fai), 0.74f)
            bx += bw + 6f
        }
        if (pagine > 1) {
            out += Pezzo(Bottone(x0 + w - 136f, y0 + 10f, 34f, 30f, "<", Tema.SPENTO.cpy().lerp(Tema.BLU, 0.4f), pagina > 0) { pagina-- }, 0.9f)
            out += Pezzo(Bottone(x0 + w - 48f, y0 + 10f, 34f, 30f, ">", Tema.SPENTO.cpy().lerp(Tema.BLU, 0.4f), pagina < pagine - 1) { pagina++ }, 0.9f)
        }
        if (chiudibile) out += Pezzo(Bottone(x0 + w - 36f, y0 + h - 33f, 28f, 26f, "X", Tema.ROSSO, true, azione = chiudi), 0.8f)
        return out
    }

    fun disegna(d: Disegno) {
        d.rett(0f, 0f, 640f, 360f, Color(0f, 0f, 0f, 0.55f))
        d.pannello(x0, y0, w, h, Tema.PANNELLO)
        // intestazione: due toni e la riga d'oro sotto
        d.pannello(x0 + 1f, y0 + h - 41f, w - 2f, 40f, Tema.INTESTAZIONE, ombra = false)
        d.pannello(x0 + 4f, y0 + h - 20f, w - 8f, 16f, Color(1f, 1f, 1f, 0.06f), ombra = false, piccolo = true, bordo = false)
        d.rett(x0 + 8f, y0 + h - 42f, w - 16f, 2f, Tema.ORO)
        d.rett(x0 + 8f, y0 + h - 43f, w - 16f, 1f, Color(0f, 0f, 0f, 0.35f))
        d.testo(titolo, x0 + 16f, y0 + h - 12f, Tema.ORO, 1.05f, w - 70f, Align.left, false)
        if (testo.isNotEmpty()) d.testo(testo, x0 + 16f, y0 + h - 48f, Tema.TESTO, 0.78f, w - 32f, Align.left, true)
        val lista = pezzi(d) {}
        val alto = altoLista(d)
        val n = perPagina(d)
        voci.drop(pagina * n).take(n).forEachIndexed { i, v ->
            val y = alto - (i + 1) * riga
            val scheda = if (i % 2 == 0) Tema.SCHEDA else Color(Tema.SCHEDA).lerp(Color.WHITE, 0.04f)
            d.pannello(x0 + 10f, y + 3f, w - 20f, riga - 6f, scheda, ombra = false)
            // la striscia di colore a sinistra
            d.pannello(x0 + 13f, y + 8f, 3f, riga - 16f, v.colore ?: Color.valueOf("5b78a8"), ombra = false, piccolo = true, bordo = false)
            var tx = x0 + 22f
            if (v.colore != null || v.icona != null) {
                d.pannello(x0 + 19f, y + 7f, 32f, 32f, v.colore ?: Color.valueOf("3a4a66"), ombra = false, piccolo = true)
                d.pannello(x0 + 21f, y + 9f, 28f, 28f, Color(0f, 0f, 0f, 0.18f), ombra = false, piccolo = true, bordo = false)
                if (v.icona != null) d.batch.draw(v.icona, x0 + 19f, y + 7f, 32f, 32f)
                tx = x0 + 60f
            }
            val spazio = (lista.filter { it.bottone.y in (y..y + riga) && it.bottone.w < 200f }.minOfOrNull { it.bottone.x } ?: (x0 + w - 14f)) - tx - 6f
            if (v.sotto.isEmpty()) d.testo(v.titolo, tx, y + 30f, Tema.TESTO, 0.8f, spazio, Align.left, false)
            else {
                d.testo(v.titolo, tx, y + 37f, Tema.TESTO, 0.78f, spazio, Align.left, false)
                d.testo(v.sotto, tx, y + 20f, Tema.GRIGIO, 0.62f, spazio, Align.left, false)
            }
        }
        if (voci.size > n) {
            // le pagine: un pallino per pagina (con tante pagine, il numero)
            val pagine = (voci.size + n - 1) / n
            val cx = x0 + w - 75f
            if (pagine <= 7) {
                val passo = 7f
                val inizio = cx - (pagine - 1) * passo / 2f
                for (k in 0 until pagine) {
                    val r = if (k == pagina) 2.8f else 2f
                    d.cerchio(inizio + k * passo, y0 + 25f, r + 0.8f, Color(0f, 0f, 0f, 0.5f))
                    d.cerchio(inizio + k * passo, y0 + 25f, r, if (k == pagina) Tema.ORO else Tema.GRIGIO)
                }
            } else d.testo("${pagina + 1}/$pagine", x0 + w - 100f, y0 + 31f, Tema.TESTO, 0.8f, 50f, Align.center)
        }
        for (p in lista) p.bottone.disegna(d, p.scala)
    }

    /** Gestisce un tocco: restituisce sempre true (la finestra copre tutto). */
    fun tocca(d: Disegno, px: Float, py: Float, chiudi: () -> Unit): Boolean {
        val lista = pezzi(d, chiudi)
        lista.firstOrNull { it.bottone.attivo && it.bottone.contiene(px, py) }?.bottone?.azione?.invoke()
        return true
    }
}
