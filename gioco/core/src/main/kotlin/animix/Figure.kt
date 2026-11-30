package animix

import com.badlogic.gdx.graphics.Pixmap
import kotlin.random.Random

/**
 * Le figure a pixel disegnate dal codice: le persone, le icone degli oggetti e gli oggetti del mondo.
 * Come Trame, qui ci sono solo Pixmap: Grafica le trasforma in Texture, e desktop/FoglioTrame.kt le salva in PNG
 * senza aprire il gioco. Tutte hanno il contorno scuro, la luce da sinistra e l'ombra a destra.
 */
object Figure {
    private fun c(hex: String) = Trame.rgb(hex)
    private fun piu(col: Int, d: Int) = Trame.piu(col, d)

    /** Una tela di pixel: -1 vuol dire trasparente. */
    class Tela(val w: Int, val h: Int) {
        val a = IntArray(w * h) { -1 }
        operator fun get(x: Int, y: Int) = if (x in 0 until w && y in 0 until h) a[y * w + x] else -1
        fun p(x: Int, y: Int, col: Int) { if (x in 0 until w && y in 0 until h) a[y * w + x] = col }
        fun r(x0: Int, y0: Int, x1: Int, y1: Int, col: Int) { for (y in y0..y1) for (x in x0..x1) p(x, y, col) }
        fun linea(x0: Int, y0: Int, x1: Int, y1: Int, col: Int) {
            var x = x0; var y = y0
            val dx = kotlin.math.abs(x1 - x0); val dy = -kotlin.math.abs(y1 - y0)
            val sx = if (x0 < x1) 1 else -1; val sy = if (y0 < y1) 1 else -1
            var err = dx + dy
            while (true) {
                p(x, y, col)
                if (x == x1 && y == y1) break
                val e2 = 2 * err
                if (e2 >= dy) { err += dy; x += sx }
                if (e2 <= dx) { err += dx; y += sy }
            }
        }
        fun ellisse(cx: Float, cy: Float, rx: Float, ry: Float, col: Int) {
            for (y in 0 until h) for (x in 0 until w) {
                val dx = (x + 0.5f - cx) / rx; val dy = (y + 0.5f - cy) / ry
                if (dx * dx + dy * dy <= 1f) p(x, y, col)
            }
        }
        /** Ombra a destra e in basso, luce a sinistra e in alto, dentro i pixel del colore dato. */
        fun rilievo(col: Int, luce: Int = 18, ombra: Int = -24) {
            val copia = a.copyOf()
            for (y in 0 until h) for (x in 0 until w) {
                if (copia[y * w + x] != col) continue
                val dx = if (x + 1 < w) copia[y * w + x + 1] else -1
                val dd = if (y + 1 < h) copia[(y + 1) * w + x] else -1
                val sx = if (x > 0) copia[y * w + x - 1] else -1
                val su = if (y > 0) copia[(y - 1) * w + x] else -1
                a[y * w + x] = when {
                    dx != col || dd != col -> piu(col, ombra)
                    sx != col || su != col -> piu(col, luce)
                    else -> col
                }
            }
        }
        /** Contorno di 1 pixel attorno alla figura. */
        fun contorno(col: Int = c("23202b")) {
            val copia = a.copyOf()
            for (y in 0 until h) for (x in 0 until w) {
                if (copia[y * w + x] != -1) continue
                val vicino = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).any { (ddx, ddy) ->
                    val nx = x + ddx; val ny = y + ddy
                    nx in 0 until w && ny in 0 until h && copia[ny * w + nx] != -1
                }
                if (vicino) a[y * w + x] = col
            }
        }
        fun pixmap(): Pixmap {
            val pm = Pixmap(w, h, Pixmap.Format.RGBA8888)
            pm.blending = Pixmap.Blending.None
            for (y in 0 until h) for (x in 0 until w) {
                val col = a[y * w + x]
                pm.drawPixel(x, y, if (col == -1) 0 else (col shl 8) or 0xff)
            }
            return pm
        }
    }

    // ---------------------------------------------------------------- persone (16×26)
    enum class Capelli { CORTI, LUNGHI, CODA, RICCI, CALVO, RASATI }

    class Aspetto(
        val pelle: Int, val capelli: Int, val stile: Capelli, val maglia: Int, val pantaloni: Int, val scarpe: Int,
        val cappello: Int? = null, val visiera: Boolean = true, val paglia: Boolean = false, val occhiali: Boolean = false,
        val grembiule: Int? = null, val sciarpa: List<Int>? = null, val bretelle: Int? = null, val barba: Boolean = false,
        val strisce: Int? = null, val gonna: Boolean = false,
    )

    private val PELLI = listOf("f1c9a0", "e8b88f", "d9a074", "c68a5e", "a86e48", "8d5a3a").map(::c)
    private val CAPELLI = listOf("3a2a1e", "1b1b1f", "6b3e22", "a0522d", "d9b25e", "e8c86a", "8c8c8c", "4a3426").map(::c)
    private val MAGLIE = listOf("e8463a", "3f7fd6", "43a047", "8e44ad", "f39c12", "16a085", "d81b60", "607d8b", "f2f0e8", "2b2f3a", "c9a227", "5d8aa8").map(::c)
    private val PANTALONI = listOf("2f3f6f", "3e2723", "263238", "4e342e", "1a237e", "5d5d5d", "6b5a3e").map(::c)
    private val SCARPE = listOf("1e1e24", "6b4a2b", "f2f2ee", "8a2c2c").map(::c)

    /** L'aspetto di qualcuno: alcuni hanno un aspetto loro (postino, bigliettaia, negozianti...), gli altri a caso dal nome. */
    fun aspetto(chi: String): Aspetto {
        val rnd = Random(chi.hashCode())
        val pelle = PELLI[rnd.nextInt(PELLI.size)]
        val capelli = CAPELLI[rnd.nextInt(CAPELLI.size)]
        val stile = Capelli.entries[rnd.nextInt(Capelli.entries.size)]
        val maglia = MAGLIE[rnd.nextInt(MAGLIE.size)]
        val pant = PANTALONI[rnd.nextInt(PANTALONI.size)]
        val scarpe = SCARPE[rnd.nextInt(SCARPE.size)]
        val chiave = chi.lowercase()
        return when {
            chiave.startsWith("giocatore_") -> {
                val nome = chi.substringAfter("giocatore_")
                val col = Grafica.coloreAmico(nome)
                Aspetto(pelle, capelli, if (stile == Capelli.CALVO) Capelli.CORTI else stile,
                    Trame.rgb((col.r * 255).toInt(), (col.g * 255).toInt(), (col.b * 255).toInt()), pant, scarpe,
                    bretelle = c("3a3a44"), occhiali = nome == "Endy")
            }
            chiave.startsWith("postino") -> Aspetto(pelle, capelli, Capelli.CORTI, c("3f62a8"), c("22305a"), c("1e1e24"),
                cappello = c("2f4f8f"), bretelle = c("e3b43a"))
            chiave.startsWith("nini") -> Aspetto(pelle, c("3a2a1e"), Capelli.CODA, c("24345c"), c("1e2740"), c("1e1e24"),
                sciarpa = listOf(c("c0392b")), gonna = true)
            chiave.startsWith("bepi") || chiave.startsWith("zorzi") -> Aspetto(pelle, capelli, Capelli.CORTI, c("5d8aa8"), pant, scarpe,
                grembiule = c("3f8a5a"), barba = chiave.startsWith("bepi"))
            chiave.startsWith("mirela") || chiave.startsWith("sandra") -> Aspetto(pelle, capelli, Capelli.LUNGHI, c("d81b60"), pant, scarpe,
                grembiule = c("f2efe6"))
            chiave.startsWith("catine") -> Aspetto(pelle, c("8c8c8c"), Capelli.LUNGHI, c("b84a3a"), c("3e5a3a"), c("6b4a2b"),
                cappello = c("e3c46a"), paglia = true, strisce = c("e8d9c0"))
            chiave.startsWith("tifoso") -> Aspetto(pelle, capelli, Capelli.RASATI, c("f2f0e8"), c("1e1e24"), c("1e1e24"),
                sciarpa = listOf(c("1e1e24"), c("f2f0e8")), strisce = c("1e1e24"))
            chiave.startsWith("pieri") -> Aspetto(c("e8b88f"), c("d8d8d8"), Capelli.CALVO, c("7a5a40"), c("5d5d5d"), c("3e2723"),
                barba = true, occhiali = true)
            chiave.startsWith("edicola") -> Aspetto(pelle, c("6b3e22"), Capelli.CORTI, c("6a7f5a"), pant, scarpe, occhiali = true,
                cappello = c("4a4a52"))
            chiave.startsWith("ines") -> Aspetto(pelle, c("4a3426"), Capelli.LUNGHI, c("7b4f9e"), c("2b2f3a"), scarpe,
                occhiali = true, gonna = true)
            chiave.startsWith("angelo") -> Aspetto(pelle, c("8c8c8c"), Capelli.CORTI, c("6d7480"), c("3a3f48"), c("1e1e24"),
                cappello = c("3a3f48"), barba = true)
            else -> Aspetto(pelle, capelli, stile, maglia, pant, scarpe,
                cappello = if (rnd.nextInt(5) == 0) MAGLIE[rnd.nextInt(MAGLIE.size)] else null,
                occhiali = rnd.nextInt(6) == 0, barba = rnd.nextInt(7) == 0,
                bretelle = if (rnd.nextInt(4) == 0) c("3a3a44") else null,
                gonna = stile == Capelli.LUNGHI && rnd.nextBoolean())
        }
    }

    /** L'allenatore che guida il giocatore: cappellino rosso, giacca rossa, jeans e lo zaino. */
    fun allenatore(): Pixmap = persona(Aspetto(c("f1c9a0"), c("4a3426"), Capelli.CORTI, c("d8382e"), c("33508a"), c("1e1e24"),
        cappello = c("d8382e"), bretelle = c("e3b43a")), giacca = true)

    fun persona(chi: String): Pixmap = persona(aspetto(chi))

    fun persona(a: Aspetto, giacca: Boolean = false): Pixmap {
        val t = Tela(16, 26)
        val pelleOmbra = piu(a.pelle, -26)
        // scarpe
        t.r(4, 24, 7, 25, a.scarpe); t.r(8, 24, 11, 25, a.scarpe)
        t.r(4, 24, 6, 24, piu(a.scarpe, 30)); t.r(8, 24, 10, 24, piu(a.scarpe, 30))
        // gambe o gonna
        if (a.gonna) {
            t.r(4, 18, 11, 20, a.pantaloni); t.r(3, 20, 12, 20, a.pantaloni)
            t.r(5, 21, 6, 23, a.pelle); t.r(9, 21, 10, 23, pelleOmbra)
        } else {
            t.r(4, 18, 7, 23, a.pantaloni); t.r(8, 18, 11, 23, piu(a.pantaloni, -14))
            t.r(7, 20, 8, 23, piu(a.pantaloni, -34))
        }
        // busto
        t.r(3, 10, 12, 17, a.maglia)
        a.strisce?.let { s -> for (x in 4..12 step 3) t.r(x, 11, x, 17, s) }
        for (y in 11..17) for (x in 10..12) t.p(x, y, piu(t[x, y], -22))   // ombra sul lato destro
        t.r(3, 17, 12, 17, piu(a.maglia, -36))                       // cintura
        if (giacca) { t.r(7, 11, 8, 16, c("f2f0e8")); t.r(4, 13, 5, 14, piu(a.maglia, 24)) }
        t.r(6, 10, 9, 10, a.pelle); t.p(7, 11, a.pelle)                // scollo
        // braccia e mani
        t.r(2, 10, 2, 15, piu(a.maglia, -10)); t.r(13, 10, 13, 15, piu(a.maglia, -30))
        t.r(2, 16, 2, 17, a.pelle); t.r(13, 16, 13, 17, pelleOmbra)
        a.grembiule?.let { g -> t.r(5, 11, 10, 19, g); t.r(5, 11, 5, 11, piu(g, 20)); t.r(9, 12, 10, 19, piu(g, -18)); t.r(4, 10, 4, 11, g); t.r(11, 10, 11, 11, g) }
        a.bretelle?.let { b -> t.r(5, 10, 5, 16, b); t.r(10, 10, 10, 16, piu(b, -20)) }
        // collo e testa
        t.r(7, 9, 8, 9, pelleOmbra)
        t.r(4, 2, 11, 8, a.pelle)
        t.r(11, 3, 11, 8, pelleOmbra); t.r(5, 8, 10, 8, piu(a.pelle, -12))
        t.p(3, 5, a.pelle); t.p(3, 6, a.pelle); t.p(12, 5, pelleOmbra); t.p(12, 6, pelleOmbra)   // orecchie
        // occhi, guance e bocca
        val occhio = c("2a2230")
        t.r(6, 5, 6, 6, occhio); t.r(9, 5, 9, 6, occhio)
        t.p(5, 7, piu(a.pelle, -8)); t.p(10, 7, piu(a.pelle, -14))
        t.r(7, 7, 8, 7, piu(a.pelle, -40))
        if (a.occhiali) { t.r(5, 5, 7, 5, c("2a2230")); t.r(8, 5, 10, 5, c("2a2230")); t.p(6, 6, c("a8d8f0")); t.p(9, 6, c("a8d8f0")) }
        if (a.barba) { t.r(5, 7, 10, 8, a.capelli); t.r(7, 7, 8, 7, piu(a.pelle, -40)) }
        // capelli
        val ch = a.capelli
        when (a.stile) {
            Capelli.CORTI -> { t.r(4, 1, 11, 2, ch); t.p(4, 3, ch); t.p(11, 3, ch); t.r(5, 3, 7, 3, ch) }
            Capelli.RASATI -> { t.r(4, 1, 11, 2, piu(ch, 10)); t.p(4, 3, ch); t.p(11, 3, ch) }
            Capelli.LUNGHI -> { t.r(4, 1, 11, 2, ch); t.r(3, 2, 4, 11, ch); t.r(11, 2, 12, 11, piu(ch, -16)); t.r(5, 3, 8, 3, ch) }
            Capelli.CODA -> { t.r(4, 1, 11, 2, ch); t.p(4, 3, ch); t.p(11, 3, ch); t.r(12, 2, 13, 6, piu(ch, -12)); t.p(12, 1, c("c0392b")) }
            Capelli.RICCI -> { for (x in 3..12) t.r(x, if (x % 2 == 0) 0 else 1, x, 2, ch); t.r(3, 3, 3, 5, ch); t.r(12, 3, 12, 5, piu(ch, -14)) }
            Capelli.CALVO -> { t.r(3, 3, 4, 5, ch); t.r(11, 3, 12, 5, ch) }
        }
        if (a.stile != Capelli.CALVO) t.p(5, 1, piu(ch, 26))           // riflesso
        // cappello
        a.cappello?.let { k ->
            if (a.paglia) { t.r(4, 0, 11, 2, k); t.r(1, 3, 14, 3, piu(k, -10)); t.r(4, 2, 11, 2, c("b84a3a")) }
            else {
                t.r(4, 0, 11, 2, k); t.p(5, 0, piu(k, 28)); t.r(10, 0, 11, 2, piu(k, -22))
                if (a.visiera) t.r(3, 3, 9, 3, piu(k, -34))
                if (k == c("d8382e")) t.r(6, 1, 8, 1, c("f2f0e8"))
            }
        }
        // sciarpa
        a.sciarpa?.let { s -> for (x in 4..11) t.p(x, 9, s[(x / 2) % s.size]); for (y in 10..13) t.p(10, y, s[y % s.size]) }
        t.contorno()
        return t.pixmap()
    }

    // ---------------------------------------------------------------- icone degli oggetti (16×16)
    /** L'icona di un oggetto dello zaino o dei negozi; null se l'oggetto non ce l'ha. */
    fun icona(id: String): Pixmap? {
        val t = Tela(16, 16)
        when {
            id == "crocchette" -> {
                t.r(3, 4, 12, 14, c("c9a46a")); t.r(3, 4, 12, 5, c("a07a44")); t.r(6, 2, 9, 4, c("a07a44"))
                t.r(5, 8, 10, 11, c("f2ede2")); t.p(6, 9, c("8a5a2b")); t.p(9, 9, c("8a5a2b")); t.r(7, 10, 8, 11, c("8a5a2b"))
                t.rilievo(c("c9a46a"))
            }
            id.startsWith("cibo_") -> cibo(t, id.substringAfter("cibo_"))
            id == "miele" -> {
                t.r(4, 5, 11, 14, c("e8a826")); t.r(4, 3, 11, 4, c("f2f0e8")); t.r(5, 2, 10, 2, c("c0392b"))
                t.r(5, 8, 10, 11, c("f2d14b")); t.p(6, 9, c("8a5a2b")); t.p(9, 10, c("8a5a2b"))
                t.rilievo(c("e8a826"))
            }
            id == "snack" -> {
                t.r(2, 6, 13, 10, c("d9a65e")); t.r(1, 7, 2, 9, c("d9a65e")); t.r(13, 7, 14, 9, c("d9a65e"))
                for (x in 4..11 step 3) t.p(x, 8, c("8a5a2b"))
                t.rilievo(c("d9a65e"))
            }
            id == "brodo" -> {
                t.ellisse(8f, 10f, 6.5f, 4f, c("e8e2d4")); t.ellisse(8f, 8.6f, 5f, 2f, c("e0a84a"))
                t.p(6, 8, c("f2d14b")); t.p(10, 9, c("6fa851"))
                for (x in intArrayOf(5, 8, 11)) { t.p(x, 4, c("dcdcdc")); t.p(x + 1, 3, c("dcdcdc")); t.p(x, 2, c("dcdcdc")) }
                t.rilievo(c("e8e2d4"))
            }
            id == "sciroppo" -> {
                t.r(5, 6, 10, 14, c("b03a6a")); t.r(6, 3, 9, 5, c("8a2c4c")); t.r(6, 2, 9, 2, c("f2f0e8"))
                t.r(6, 9, 9, 12, c("f2f0e8")); t.r(7, 10, 8, 11, c("e53935"))
                t.rilievo(c("b03a6a"))
            }
            id == "kit" -> {
                t.r(2, 5, 13, 14, c("f2f0e8")); t.r(6, 3, 9, 4, c("9e9e9e"))
                t.r(7, 7, 8, 12, c("e53935")); t.r(5, 9, 10, 10, c("e53935"))
                t.rilievo(c("f2f0e8"), luce = 8, ombra = -30)
            }
            id == "ciotola" -> {
                t.ellisse(8f, 11f, 7f, 3.5f, c("3f7fd6")); t.ellisse(8f, 9f, 5.5f, 2f, c("c9a46a"))
                for (x in 4..12 step 2) t.p(x, 8 + x % 3 / 2, c("8a5a2b"))
                t.rilievo(c("3f7fd6"))
            }
            id == "fischietto" -> {
                t.r(3, 7, 10, 11, c("c9cdd2")); t.ellisse(10f, 10f, 3.5f, 3.5f, c("c9cdd2")); t.r(1, 7, 3, 9, c("9ea4aa"))
                t.p(9, 8, c("2a2230")); t.linea(12, 7, 14, 3, c("e53935"))
                t.rilievo(c("c9cdd2"))
            }
            id == "integratore" -> {
                t.r(4, 4, 11, 14, c("2b2f3a")); t.r(4, 2, 11, 3, c("e53935"))
                t.r(5, 7, 10, 11, c("f2d14b")); t.r(6, 8, 9, 8, c("2b2f3a")); t.r(6, 10, 8, 10, c("2b2f3a"))
                t.rilievo(c("2b2f3a"), luce = 30)
            }
            id == "pettorina" -> {
                t.r(3, 4, 12, 12, c("e3762a")); t.r(6, 2, 9, 4, -1); t.r(5, 13, 10, 13, c("e3762a"))
                t.r(3, 7, 12, 8, c("2b2f3a")); t.p(7, 7, c("c9cdd2")); t.p(8, 7, c("c9cdd2"))
                t.rilievo(c("e3762a"))
            }
            id == "zaino" -> {
                t.r(3, 3, 12, 14, c("3f8a5a")); t.r(5, 1, 10, 2, c("2e6a44")); t.r(5, 8, 10, 12, c("2e6a44"))
                t.r(5, 8, 10, 8, c("e3b43a")); t.r(7, 8, 8, 9, c("e3b43a"))
                t.rilievo(c("3f8a5a"))
            }
            id == "lampada" -> {
                t.ellisse(8f, 6f, 6f, 4.5f, c("e85a2a")); t.r(4, 6, 11, 9, -1); t.ellisse(8f, 6.5f, 4f, 2.5f, c("ffd54f"))
                t.r(7, 9, 8, 13, c("5d5d5d")); t.r(4, 14, 11, 14, c("3a3a44"))
                t.rilievo(c("e85a2a"))
            }
            id == "cuccia" -> {
                t.r(3, 7, 12, 14, c("b5763e")); for (y in 0..5) t.r(8 - y - 1, 2 + y, 8 + y, 2 + y, c("8a3a2c"))
                t.ellisse(8f, 12f, 2.5f, 3f, c("3a2a1e"))
                t.rilievo(c("b5763e"))
            }
            id == "voliera" -> {
                t.ellisse(8f, 6f, 5.5f, 4f, c("c9a227")); t.r(2, 6, 13, 13, -1)
                for (x in 3..13 step 2) t.r(x, 5, x, 13, c("c9a227")); t.r(2, 14, 13, 14, c("8a6a20")); t.r(7, 0, 8, 1, c("c9a227"))
                t.r(6, 9, 8, 11, c("4fc3f7")); t.p(9, 9, c("f2d14b"))
            }
            id == "libro" -> {
                t.r(3, 2, 12, 14, c("6a3fa0")); t.r(3, 2, 4, 14, c("4a2878")); t.r(5, 13, 12, 14, c("f2ede2"))
                t.r(7, 5, 10, 8, c("ffd54f")); t.p(8, 4, c("ffd54f")); t.p(8, 9, c("ffd54f"))
                t.rilievo(c("6a3fa0"))
            }
            else -> return null
        }
        t.contorno()
        return t.pixmap()
    }

    private fun cibo(t: Tela, tipo: String) {
        when (tipo) {
            "ERBA" -> { t.ellisse(6f, 9f, 4f, 4f, c("e53935")); t.p(6, 4, c("6b4a2b")); t.r(7, 4, 8, 5, c("43a047"))
                t.ellisse(11f, 11f, 3.5f, 3f, c("f39c12")); t.r(11, 7, 12, 8, c("43a047")); t.rilievo(c("e53935")) }
            "ACQUA" -> { t.ellisse(7f, 8f, 5.5f, 3f, c("5d8aa8")); t.r(12, 6, 14, 10, c("5d8aa8")); t.r(12, 8, 12, 8, -1)
                t.p(4, 7, c("f2f0e8")); t.r(5, 9, 9, 9, c("8fb4d8")); t.rilievo(c("5d8aa8")) }
            "MONTAGNA" -> { for ((x, y) in listOf(5 to 10, 8 to 6, 11 to 10, 8 to 12)) t.ellisse(x.toFloat(), y.toFloat(), 2.5f, 3.5f, c("6fa851"))
                t.linea(8, 15, 8, 4, c("3e6b2e")) }
            "NOTTURNO" -> { t.ellisse(7f, 10f, 5f, 3f, c("9e9e9e")); t.ellisse(11.5f, 8.5f, 2f, 2f, c("9e9e9e")); t.p(12, 8, c("2a2230"))
                t.p(13, 6, c("e8a0a0")); t.linea(2, 10, 0, 13, c("e8a0a0")); t.rilievo(c("9e9e9e")) }
            "URBANO" -> { t.r(2, 7, 13, 12, c("d9a65e")); t.r(2, 9, 13, 9, c("6fa851")); t.r(2, 10, 13, 10, c("c0392b"))
                t.r(3, 6, 12, 6, c("e8c48a")); t.rilievo(c("d9a65e")) }
            "VOLANTE" -> { t.r(4, 5, 11, 14, c("c9a46a")); t.r(4, 3, 11, 4, c("a07a44"))
                for (k in 0..7) t.p(5 + (k * 3) % 6, 7 + k % 6, c("e3c46a")); t.rilievo(c("c9a46a")) }
            "INSETTO" -> { t.ellisse(8f, 9f, 5f, 4.5f, c("f06292")); t.ellisse(8f, 9f, 2f, 2f, c("ffd54f"))
                t.r(8, 13, 8, 15, c("43a047")); t.rilievo(c("f06292")) }
            else -> { t.ellisse(8f, 8f, 5f, 5f, c("c9a46a")); t.rilievo(c("c9a46a")) }
        }
    }

    // ---------------------------------------------------------------- oggetti del mondo
    /** Le chest: [colore] del legno o del metallo, [fascia] dei bordi. 18×15. */
    fun chest(legno: Int, fascia: Int, brilla: Boolean): Pixmap {
        val t = Tela(18, 15)
        t.r(1, 6, 16, 14, legno)                                       // cassa
        t.r(1, 2, 16, 6, piu(legno, 22)); t.r(2, 1, 15, 1, piu(legno, 22))   // coperchio
        for (y in intArrayOf(9, 12)) t.r(1, y, 16, y, piu(legno, -22))   // assi
        t.r(1, 6, 16, 6, piu(legno, -38))
        t.r(3, 1, 4, 14, fascia); t.r(13, 1, 14, 14, fascia)
        t.r(7, 5, 10, 9, c("ffd54f")); t.r(8, 7, 9, 8, c("6b4a2b"))      // serratura
        t.rilievo(piu(legno, 22), luce = 14, ombra = -10)
        if (brilla) { t.p(2, 2, c("ffffff")); t.p(15, 3, c("fff3b0")) }
        t.contorno()
        return t.pixmap()
    }

    fun fermata(): Pixmap {
        val t = Tela(9, 22)
        t.r(4, 7, 4, 21, c("7a7f88")); t.r(3, 21, 5, 21, c("5a5f68"))
        t.r(0, 0, 8, 7, c("1e6fd9")); t.r(1, 1, 7, 1, c("4f93f0"))
        t.r(2, 2, 6, 5, c("f2f0e8")); t.r(3, 3, 5, 4, c("1e6fd9"))      // il simbolo del bus
        t.r(5, 12, 8, 16, c("f2d14b")); t.r(6, 13, 7, 13, c("2a2230")); t.r(6, 15, 7, 15, c("2a2230"))   // orari
        t.contorno()
        return t.pixmap()
    }

    fun cartello(): Pixmap {
        val t = Tela(9, 18)
        t.r(4, 7, 4, 17, c("7a7f88"))
        t.r(0, 0, 8, 7, c("c62828")); t.r(1, 1, 7, 1, c("e8504a"))
        t.r(2, 3, 6, 4, c("f2f0e8")); t.p(4, 2, c("f2f0e8")); t.p(4, 5, c("f2f0e8"))   // treno stilizzato
        t.contorno()
        return t.pixmap()
    }

    fun cassetta(): Pixmap {
        val t = Tela(8, 14)
        t.r(3, 6, 4, 13, c("6b4a2b"))
        t.r(0, 1, 7, 6, c("e53935")); t.r(1, 0, 6, 0, c("e53935")); t.r(1, 1, 6, 1, c("f06a60"))
        t.r(2, 3, 5, 3, c("2a2230")); t.r(7, 1, 7, 3, c("ffd54f"))
        t.contorno()
        return t.pixmap()
    }

    fun fumetto(): Pixmap {
        val t = Tela(9, 11)
        t.r(0, 0, 8, 7, c("ffffff")); t.r(2, 8, 4, 8, c("ffffff")); t.p(2, 9, c("ffffff"))
        t.r(4, 1, 4, 4, c("e53935")); t.r(4, 6, 4, 6, c("e53935"))
        t.r(5, 1, 5, 4, c("b02a2a"))
        t.contorno()
        return t.pixmap()
    }

    fun moneta(): Pixmap {
        val t = Tela(8, 8)
        t.ellisse(4f, 4f, 3.6f, 3.6f, c("f2b01e")); t.ellisse(4f, 4f, 2.2f, 2.2f, c("ffd54f"))
        t.r(4, 2, 4, 5, c("c98a10")); t.p(2, 2, c("fff3b0"))
        t.contorno(c("6b4a10"))
        return t.pixmap()
    }

    fun uovo(): Pixmap {
        val t = Tela(12, 14)
        t.ellisse(6f, 8f, 4.6f, 5.5f, c("f5ecd7"))
        t.rilievo(c("f5ecd7"), luce = 8, ombra = -26)
        for ((x, y) in listOf(4 to 6, 7 to 9, 5 to 11, 8 to 5)) t.p(x, y, c("c9b38a"))
        t.p(4, 4, c("ffffff"))
        t.contorno(c("7a6a4a"))
        return t.pixmap()
    }

    fun panchina(): Pixmap {
        val t = Tela(18, 11)
        t.r(2, 7, 3, 10, c("3a3a40")); t.r(14, 7, 15, 10, c("3a3a40"))
        t.r(0, 1, 17, 2, c("a8743e")); t.r(0, 5, 17, 6, c("a8743e"))
        t.r(0, 1, 17, 1, c("c8945a")); t.r(0, 5, 17, 5, c("c8945a"))
        t.r(2, 3, 3, 4, c("3a3a40")); t.r(14, 3, 15, 4, c("3a3a40"))
        t.contorno(c("2a2018"))
        return t.pixmap()
    }

    fun lampione(): Pixmap {
        val t = Tela(7, 32)
        t.r(3, 6, 3, 30, c("2e3440")); t.r(2, 29, 4, 31, c("2e3440")); t.r(2, 6, 2, 30, c("444c5a"))
        t.r(0, 2, 6, 4, c("3b4252")); t.r(1, 1, 5, 1, c("3b4252"))
        t.r(1, 4, 5, 6, c("ffe28a")); t.p(2, 5, c("ffffff"))
        t.contorno(c("1a1d24"))
        return t.pixmap()
    }

    fun cestino(): Pixmap {
        val t = Tela(7, 9)
        t.r(0, 1, 6, 8, c("3e6b3e")); t.r(0, 0, 6, 1, c("4f8a4f"))
        for (x in 1..5 step 2) t.r(x, 2, x, 7, c("2a4a2a"))
        t.contorno(c("1c2a1c"))
        return t.pixmap()
    }

    fun cespuglio(): Pixmap {
        val t = Tela(16, 11)
        t.ellisse(5f, 7f, 4.5f, 4f, c("3f7d38")); t.ellisse(11f, 7f, 4.5f, 4f, c("3f7d38")); t.ellisse(8f, 4.5f, 4.5f, 4f, c("4c9a42"))
        t.rilievo(c("4c9a42"), luce = 24, ombra = 0); t.rilievo(c("3f7d38"), luce = 10, ombra = -14)
        t.p(6, 3, c("8ad46a")); t.p(11, 5, c("8ad46a")); t.p(4, 6, c("f06292"))
        t.contorno(c("1f3f1e"))
        return t.pixmap()
    }

    fun fioriera(): Pixmap {
        val t = Tela(11, 10)
        t.r(1, 5, 9, 9, c("a0522d")); t.r(0, 5, 10, 5, c("c0703d"))
        t.ellisse(5.5f, 3.5f, 4.5f, 3f, c("3f8a3a"))
        for ((x, y, col) in listOf(Triple(3, 2, "e53935"), Triple(6, 1, "ffd54f"), Triple(8, 3, "f06292"), Triple(4, 4, "ffffff")))
            t.p(x, y, c(col))
        t.contorno(c("2a1a10"))
        return t.pixmap()
    }

    fun auto(colore: Int): Pixmap {
        val t = Tela(26, 14)
        t.r(1, 6, 24, 11, colore); t.r(6, 2, 18, 6, colore)
        t.r(7, 3, 11, 5, c("a8d8f0")); t.r(13, 3, 17, 5, c("a8d8f0")); t.p(7, 3, c("ffffff"))
        t.r(1, 10, 24, 11, piu(colore, -40)); t.r(2, 6, 23, 6, piu(colore, 26))
        t.ellisse(6.5f, 11.5f, 2.6f, 2.6f, c("15151c")); t.ellisse(19.5f, 11.5f, 2.6f, 2.6f, c("15151c"))
        t.p(6, 11, c("9e9e9e")); t.p(19, 11, c("9e9e9e"))
        t.r(24, 7, 24, 8, c("ffe28a")); t.r(1, 7, 1, 8, c("e53935"))
        t.contorno(c("1a1a20"))
        return t.pixmap()
    }

    fun bici(): Pixmap {
        val t = Tela(15, 10)
        for ((cx, cy) in listOf(3 to 6, 11 to 6)) for (y in cy - 3..cy + 3) for (x in cx - 3..cx + 3) {
            val d = (x - cx) * (x - cx) + (y - cy) * (y - cy)
            if (d in 6..10) t.p(x, y, c("222831"))
        }
        val telaio = c("d84a4a")
        t.linea(3, 6, 6, 2, telaio); t.linea(6, 2, 11, 6, telaio); t.linea(6, 2, 10, 2, telaio); t.linea(5, 6, 6, 2, telaio)
        t.linea(10, 2, 11, 0, c("222831")); t.r(5, 1, 7, 1, c("222831"))
        return t.pixmap()
    }

    fun fontana(): Pixmap {
        val t = Tela(32, 21)
        t.r(1, 12, 30, 20, c("9a958c")); t.r(1, 12, 30, 13, c("c9c4b8")); t.r(1, 19, 30, 20, c("7a756c"))
        t.r(3, 14, 28, 17, c("4f9fd1")); t.r(5, 15, 10, 15, c("9fd2f2")); t.r(18, 16, 24, 16, c("9fd2f2"))
        t.r(14, 5, 17, 13, c("8a857c")); t.r(12, 4, 19, 5, c("a9a49a"))
        for ((x0, y0, x1, y1) in listOf(listOf(16, 0, 16, 4), listOf(12, 2, 15, 1), listOf(17, 1, 20, 2), listOf(10, 4, 11, 3), listOf(21, 3, 22, 4)))
            t.linea(x0, y0, x1, y1, c("bfe6ff"))
        t.contorno(c("3a3630"))
        return t.pixmap()
    }

    // ---------------------------------------------------------------- mobili degli interni (vedi Stanze)
    /** Tutti i mobili che Stanze sa mettere. */
    val MOBILI = listOf("divano", "tv", "libreria", "pianta", "tavolino", "letto", "armadio", "scrivania", "cucina", "frigo",
        "tavolo", "vasca", "lavandino", "scaffale", "scatole", "bancone", "schermo", "poltrona", "lavagna", "cattedra", "banco",
        "spalliera", "canestro", "panca", "armadietti", "panchina", "computer", "lab", "macchinetta", "banco_lavoro", "caldaia")

    /** Larghezza, altezza e quanto sta sollevato da terra, in caselle (come le persone: 20 pixel per casella). */
    fun misura(tipo: String): Triple<Float, Float, Float> = misure.getOrPut(tipo) {
        val p = mobile(tipo)
        val m = Triple(p.width / 20f, p.height / 20f, when (tipo) { "lavagna" -> 0.45f; "schermo" -> 0.3f; else -> 0f })
        p.dispose()
        m
    }

    private val misure = mutableMapOf<String, Triple<Float, Float, Float>>()

    fun mobile(tipo: String): Pixmap {
        val legno = c("9a6a40"); val legnoChiaro = c("c08e5e"); val metallo = c("9ea4aa"); val bianco = c("eeeae2")
        val t: Tela
        when (tipo) {
            "divano" -> { t = Tela(32, 16)
                t.r(1, 3, 30, 10, c("b3574b")); t.r(0, 6, 3, 14, c("9a4a40")); t.r(28, 6, 31, 14, c("9a4a40"))
                t.r(3, 10, 28, 14, c("c4685a")); t.r(15, 10, 16, 14, c("9a4a40")); t.r(3, 3, 28, 4, c("c4685a"))
                t.p(8, 6, c("e8d4a8")); t.p(22, 6, c("e8d4a8")) }
            "tv" -> { t = Tela(18, 16)
                t.r(1, 0, 16, 9, c("22252c")); t.r(2, 1, 15, 8, c("3a5a7a")); t.r(3, 2, 7, 3, c("6a8aaa"))
                t.r(2, 10, 15, 15, legno); t.r(2, 12, 15, 12, c("6b4a2b")); t.p(8, 10, metallo) }
            "libreria" -> { t = Tela(18, 28)
                t.r(0, 0, 17, 27, legno); t.r(2, 2, 15, 25, c("5a3c26"))
                val libri = listOf("c0392b", "2f6fdb", "43a047", "e3b43a", "8e44ad", "e8e2d4").map(::c)
                for (ripiano in 0..3) { val y = 2 + ripiano * 6
                    t.r(2, y + 5, 15, y + 5, legnoChiaro)
                    var x = 2; var k = ripiano
                    while (x < 15) { val lw = 1 + (k % 2); t.r(x, y + 1 + k % 2, x + lw - 1, y + 4, libri[k % libri.size]); x += lw + 1; k++ } } }
            "pianta" -> { t = Tela(10, 18)
                t.r(2, 12, 7, 17, c("c0703d")); t.r(1, 12, 8, 13, c("d0804d"))
                t.ellisse(5f, 7f, 4.5f, 6f, c("3f8a3a")); t.ellisse(3.5f, 5f, 2f, 2.5f, c("5fa04c")); t.p(6, 3, c("7cc25f")) }
            "tavolino" -> { t = Tela(20, 8)
                t.r(0, 0, 19, 2, legnoChiaro); t.r(2, 3, 3, 7, legno); t.r(16, 3, 17, 7, legno); t.r(8, 0, 11, 0, c("e8d4a8")) }
            "letto" -> { t = Tela(30, 20)
                t.r(0, 0, 29, 8, legno); t.r(1, 1, 28, 7, legnoChiaro)
                t.r(1, 8, 28, 17, c("7d9cc0")); t.r(3, 7, 12, 10, bianco); t.r(17, 7, 26, 10, bianco)
                t.r(1, 13, 28, 13, c("5d7ca0")); t.r(0, 17, 1, 19, legno); t.r(28, 17, 29, 19, legno) }
            "armadio" -> { t = Tela(20, 30)
                t.r(0, 0, 19, 29, legno); t.r(1, 1, 9, 27, legnoChiaro); t.r(10, 1, 18, 27, legnoChiaro)
                t.r(9, 1, 10, 27, c("6b4a2b")); t.r(7, 12, 7, 15, metallo); t.r(12, 12, 12, 15, metallo); t.r(0, 28, 19, 29, c("5a3c26")) }
            "scrivania" -> { t = Tela(22, 14)
                t.r(0, 4, 21, 6, legnoChiaro); t.r(1, 7, 2, 13, legno); t.r(19, 7, 20, 13, legno); t.r(13, 7, 18, 11, legno)
                t.r(3, 0, 4, 3, metallo); t.r(2, 0, 6, 0, c("f2d14b")); t.r(9, 1, 15, 3, c("3a5a7a")) }
            "cucina" -> { t = Tela(40, 20)
                t.r(0, 6, 39, 19, bianco); t.r(0, 5, 39, 6, c("8a857c"))
                for (x in intArrayOf(1, 11, 21, 31)) { t.r(x, 9, x + 7, 18, c("dcd7cd")); t.p(x + 6, 11, metallo) }
                t.r(12, 4, 19, 5, c("3a3a44")); t.p(14, 4, c("e85a2a")); t.p(17, 4, c("e85a2a"))
                t.r(26, 3, 32, 5, metallo); t.r(28, 0, 29, 3, metallo) }
            "frigo" -> { t = Tela(14, 30)
                t.r(0, 0, 13, 29, c("e8eef0")); t.r(0, 11, 13, 11, c("b8c4c8")); t.r(10, 4, 10, 8, metallo); t.r(10, 14, 10, 22, metallo)
                t.p(3, 3, c("e53935")); t.p(5, 4, c("43a047")) }
            "tavolo" -> { t = Tela(28, 16)
                t.r(0, 2, 5, 15, legno); t.r(22, 2, 27, 15, legno); t.r(1, 3, 4, 7, legnoChiaro); t.r(23, 3, 26, 7, legnoChiaro)
                t.r(4, 6, 23, 8, legnoChiaro); t.r(6, 9, 7, 15, legno); t.r(20, 9, 21, 15, legno)
                t.r(10, 4, 17, 6, bianco); t.p(13, 4, c("e53935")) }
            "vasca" -> { t = Tela(30, 14)
                t.r(0, 3, 29, 13, bianco); t.r(2, 4, 27, 8, c("a8d8f0")); t.r(3, 5, 10, 5, c("d8f0fa")); t.r(25, 0, 26, 3, metallo) }
            "lavandino" -> { t = Tela(12, 20)
                t.r(1, 0, 10, 7, c("bfe6ff")); t.r(2, 1, 4, 2, c("eaf8ff"))
                t.r(0, 9, 11, 12, bianco); t.r(4, 13, 7, 19, bianco); t.r(5, 8, 6, 9, metallo) }
            "scaffale" -> { t = Tela(26, 28)
                t.r(0, 0, 25, 27, metallo); t.r(1, 1, 24, 26, c("d8dcdf"))
                val merce = listOf("e53935", "f39c12", "2f6fdb", "43a047", "e3b43a", "8e44ad", "ffffff").map(::c)
                for (ripiano in 0..3) { val y = 1 + ripiano * 7
                    t.r(1, y + 6, 24, y + 6, c("7a7f88"))
                    for (k in 0 until 6) t.r(2 + k * 4, y + 2 + (k + ripiano) % 2, 4 + k * 4, y + 5, merce[(k + ripiano * 2) % merce.size]) } }
            "scatole" -> { t = Tela(16, 14)
                t.r(0, 5, 9, 13, c("c9a46a")); t.r(7, 0, 15, 8, c("b8935a")); t.r(9, 10, 15, 13, c("c9a46a"))
                t.r(3, 5, 4, 13, c("e3d2a8")); t.r(10, 0, 11, 8, c("e3d2a8")) }
            "bancone" -> { t = Tela(32, 18)
                t.r(0, 6, 31, 17, c("3f8a5a")); t.r(0, 5, 31, 6, c("e8e2d4")); t.r(0, 10, 31, 10, c("2e6a44"))
                t.r(20, 0, 28, 5, c("3a3a44")); t.r(21, 1, 27, 2, c("6ad06a")) }
            "schermo" -> { t = Tela(80, 36)
                t.r(0, 0, 79, 35, c("2a2a30")); t.r(3, 3, 76, 32, c("e8eef4")); t.r(10, 8, 40, 18, c("a8c8e8")); t.r(44, 12, 70, 26, c("c8d8b8")) }
            "poltrona" -> { t = Tela(14, 14)
                t.r(1, 0, 12, 8, c("a33b3b")); t.r(0, 5, 1, 13, c("7a2a2a")); t.r(12, 5, 13, 13, c("7a2a2a")); t.r(2, 8, 11, 12, c("c04848")) }
            "lavagna" -> { t = Tela(40, 24)
                t.r(0, 0, 39, 21, c("8a5a2b")); t.r(2, 2, 37, 19, c("2f5a3f"))
                t.linea(6, 6, 18, 6, bianco); t.linea(6, 10, 24, 10, bianco); t.linea(6, 14, 14, 14, bianco); t.r(26, 8, 32, 14, c("4a7a5a"))
                t.r(4, 21, 35, 23, c("6b4a2b")); t.r(30, 21, 32, 21, bianco) }
            "cattedra" -> { t = Tela(26, 14)
                t.r(0, 3, 25, 13, legno); t.r(0, 2, 25, 3, legnoChiaro); t.r(2, 6, 23, 11, legnoChiaro); t.r(4, 0, 9, 2, c("e8e2d4")) }
            "banco" -> { t = Tela(16, 14)
                t.r(0, 4, 15, 5, c("dcb57e")); t.r(1, 6, 1, 13, metallo); t.r(14, 6, 14, 13, metallo)
                t.r(4, 7, 11, 9, c("3f62a8")); t.r(5, 10, 5, 13, metallo); t.r(10, 10, 10, 13, metallo); t.r(3, 1, 7, 3, bianco) }
            "spalliera" -> { t = Tela(24, 32)
                t.r(0, 0, 2, 31, legno); t.r(21, 0, 23, 31, legno)
                for (y in 2 until 30 step 3) t.r(3, y, 20, y, legnoChiaro) }
            "canestro" -> { t = Tela(20, 40)
                t.r(9, 12, 10, 39, metallo); t.r(6, 37, 13, 39, c("3a3a44"))
                t.r(1, 0, 18, 11, bianco); t.r(6, 4, 13, 9, -1); t.r(6, 4, 13, 4, c("e53935")); t.r(6, 9, 13, 9, c("e53935"))
                t.r(6, 4, 6, 9, c("e53935")); t.r(13, 4, 13, 9, c("e53935")); t.r(5, 11, 14, 12, c("e85a2a")) }
            "panca" -> { t = Tela(30, 8)
                t.r(0, 0, 29, 2, legnoChiaro); t.r(2, 3, 3, 7, legno); t.r(26, 3, 27, 7, legno) }
            "armadietti" -> { t = Tela(22, 30)
                val col = c("4f6f86")
                t.r(0, 0, 21, 29, col)
                for (k in 0..2) { val x = 1 + k * 7; t.r(x, 1, x + 5, 28, piu(col, 18)); t.r(x + 1, 3, x + 4, 3, piu(col, -20))
                    t.r(x + 1, 5, x + 4, 5, piu(col, -20)); t.r(x + 4, 14, x + 4, 16, metallo) } }
            "computer" -> { t = Tela(18, 16)
                t.r(0, 7, 17, 8, c("dcb57e")); t.r(1, 9, 1, 15, metallo); t.r(16, 9, 16, 15, metallo)
                t.r(4, 0, 13, 6, c("2a2d34")); t.r(5, 1, 12, 5, c("4f8fd0")); t.r(6, 2, 8, 2, c("a8d8f0")); t.r(8, 6, 9, 6, c("2a2d34"))
                t.r(3, 7, 9, 7, c("e8e8e8")) }
            "lab" -> { t = Tela(32, 16)
                t.r(0, 5, 31, 7, c("2b2f3a")); t.r(1, 8, 30, 15, c("eeeae2")); t.r(15, 8, 16, 15, c("cfcac0"))
                t.r(4, 1, 5, 4, c("a8d8f0")); t.p(4, 3, c("43a047")); t.r(10, 0, 11, 4, c("a8d8f0")); t.p(10, 3, c("e53935"))
                t.r(24, 2, 27, 4, metallo); t.r(25, 0, 26, 1, metallo) }
            "macchinetta" -> { t = Tela(16, 30)
                t.r(0, 0, 15, 29, c("c0392b")); t.r(2, 2, 10, 20, c("2a2d34"))
                for (y in 4 until 20 step 4) for (x in 3 until 10 step 3) t.r(x, y, x + 1, y + 1, listOf(c("f2d14b"), c("43a047"), c("2f6fdb"))[(x + y) % 3])
                t.r(12, 4, 14, 8, c("2a2d34")); t.r(12, 10, 14, 11, c("f2d14b")); t.r(3, 23, 10, 26, c("1a1a20")) }
            "banco_lavoro" -> { t = Tela(30, 18)
                t.r(0, 6, 29, 8, c("8a6a44")); t.r(1, 9, 2, 17, c("5a4a3a")); t.r(27, 9, 28, 17, c("5a4a3a")); t.r(3, 12, 26, 13, c("5a4a3a"))
                t.r(2, 0, 27, 5, c("6d7480")); for (x in 4..24 step 5) { t.r(x, 1, x, 4, metallo); t.r(x - 1, 1, x + 1, 1, metallo) }
                t.r(18, 4, 23, 5, c("e53935")) }
            "caldaia" -> { t = Tela(20, 30)
                t.r(1, 4, 18, 29, c("b8c0c8")); t.r(0, 4, 19, 6, metallo); t.r(4, 0, 5, 4, metallo); t.r(14, 0, 15, 4, metallo)
                t.r(5, 10, 14, 15, c("2a2d34")); t.r(7, 12, 8, 13, c("e85a2a")); t.r(11, 12, 12, 13, c("6ad06a")); t.r(1, 26, 18, 26, c("7a8088")) }
            "panchina" -> return panchina()
            else -> { t = Tela(8, 8); t.r(0, 0, 7, 7, c("ff00ff")) }
        }
        t.contorno(c("2a2420"))
        return t.pixmap()
    }

    fun fiorellini(): Pixmap {
        val t = Tela(9, 7)
        t.linea(1, 6, 1, 3, c("3f8a3a")); t.linea(4, 6, 4, 2, c("3f8a3a")); t.linea(7, 6, 7, 3, c("3f8a3a"))
        t.r(0, 1, 2, 2, c("f06292")); t.r(3, 0, 5, 1, c("ffd54f")); t.r(6, 2, 8, 3, c("ffffff"))
        t.p(1, 1, c("ffd54f")); t.p(4, 0, c("e8a826")); t.p(7, 2, c("ffd54f"))
        return t.pixmap()
    }
}
