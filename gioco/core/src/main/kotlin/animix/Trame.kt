package animix

import com.badlogic.gdx.graphics.Pixmap
import kotlin.random.Random

/**
 * Le trame a pixel del mondo, disegnate dal codice: le tessere del terreno, i tetti, le facciate e gli alberi.
 * Qui ci sono solo colori e Pixmap, niente Texture: così si possono salvare in PNG anche senza aprire il gioco
 * (vedi desktop/FoglioTrame.kt). Grafica le trasforma in Texture, Suolo usa le tessere per il terreno.
 * Lo stile è quello della mappa della stazione (strumenti/mappa_stazione.py).
 */
object Trame {
    /** Pixel per casella nel terreno. */
    const val T = 16
    /** Varianti di ogni tessera del terreno. */
    const val VARIANTI_TESSERA = 4

    // ---------------------------------------------------------------- colori come interi 0xRRGGBB
    fun rgb(hex: String): Int = hex.removePrefix("#").toInt(16)
    fun r(c: Int) = c shr 16 and 255
    fun g(c: Int) = c shr 8 and 255
    fun b(c: Int) = c and 255
    private fun cl(v: Int) = v.coerceIn(0, 255)
    fun rgb(r: Int, g: Int, b: Int) = (cl(r) shl 16) or (cl(g) shl 8) or cl(b)
    /** Più chiaro (d > 0) o più scuro (d < 0) della stessa quantità su tutti i canali. */
    fun piu(c: Int, d: Int) = rgb(r(c) + d, g(c) + d, b(c) + d)
    fun per(c: Int, f: Float) = rgb((r(c) * f).toInt(), (g(c) * f).toInt(), (b(c) * f).toInt())
    fun misto(a: Int, b: Int, t: Float) = rgb((r(a) + (r(b) - r(a)) * t).toInt(), (g(a) + (g(b) - g(a)) * t).toInt(),
        (b(a) + (b(b) - b(a)) * t).toInt())

    /** Un'immagine quadrata T×T di colori, riga per riga dall'alto. */
    class Tessera(val px: IntArray = IntArray(T * T)) {
        operator fun get(x: Int, y: Int) = px[y * T + x]
        operator fun set(x: Int, y: Int, c: Int) { if (x in 0 until T && y in 0 until T) px[y * T + x] = c }
        fun scurisci(x: Int, y: Int, d: Int) { if (x in 0 until T && y in 0 until T) px[y * T + x] = piu(px[y * T + x], d) }
    }

    private fun rumore(base: Int, forza: Int, rnd: Random) = Tessera(IntArray(T * T) { piu(base, rnd.nextInt(-forza, forza + 1)) })

    // ---------------------------------------------------------------- tessere del terreno
    private val tessere: Map<Classe, List<Tessera>> by lazy {
        Classe.entries.associateWith { c -> List(VARIANTI_TESSERA) { v -> tessera(c, v) } }
    }

    fun tessera(c: Classe, x: Int, z: Int): Tessera = tessere.getValue(c)[Math.floorMod(x * 7 + z * 13 + (x * z) % 5, VARIANTI_TESSERA)]

    private fun tessera(c: Classe, v: Int): Tessera {
        val rnd = Random(c.ordinal * 101 + v * 7 + 3)
        return when (c) {
            Classe.TERRENO, Classe.ABITATO -> rumore(rgb(if (c == Classe.TERRENO) "cfc6b2" else "cdb9a8"), 5, rnd).apply {
                repeat(5) { this[rnd.nextInt(T), rnd.nextInt(T)] = piu(this[0, 0], -20) }
                repeat(3) { this[rnd.nextInt(T), rnd.nextInt(T)] = piu(this[0, 0], 14) }
            }
            Classe.CORTILE -> lastre(rgb("d4ccba"), 8, rnd)
            Classe.SENTIERO -> lastre(rgb("ddd2b8"), 8, rnd).apply {
                repeat(6) { this[rnd.nextInt(T), rnd.nextInt(T)] = rgb("b9ab8c") }
            }
            Classe.PIAZZA -> if (v % 2 == 0) lastre(rgb("e5dbc4"), 8, rnd) else porfido(rnd)
            Classe.SCALE -> Tessera().apply {
                for (y in 0 until T) for (x in 0 until T) this[x, y] = when (y % 4) { 0 -> rgb("d0c4aa"); 3 -> rgb("948770"); else -> rgb("b9ad94") }
            }
            Classe.STRADA, Classe.VIALE, Classe.PARCHEGGIO -> {
                val base = rgb(when (c) { Classe.VIALE -> "7e7e7b"; Classe.STRADA -> "999996"; else -> "a6a6a1" })
                rumore(base, 3, rnd).apply {
                    repeat(10) { this[rnd.nextInt(T), rnd.nextInt(T)] = piu(base, -12) }
                    repeat(4) { this[rnd.nextInt(T), rnd.nextInt(T)] = piu(base, 10) }
                    if (c == Classe.PARCHEGGIO) for (y in 2 until T - 2) this[0, y] = rgb("eeeee8")
                }
            }
            Classe.VERDE, Classe.ALBERI -> {
                val base = rgb(if (c == Classe.VERDE) "84bd5f" else "6fa851")
                rumore(base, 6, rnd).apply {
                    repeat(7) {
                        val x = rnd.nextInt(T); val y = rnd.nextInt(2, T)
                        this[x, y] = piu(base, -28); this[x, y - 1] = piu(base, -14); this[x, y - 2] = rgb(166, 214, 126)
                    }
                    if (c == Classe.VERDE && v == 3) for (col in listOf("f6f2e2", "f2d14b", "e58fb0")) this[rnd.nextInt(T), rnd.nextInt(T)] = rgb(col)
                    if (c == Classe.ALBERI) repeat(4) { this[rnd.nextInt(T), rnd.nextInt(T)] = rgb("8a6a3c") }
                }
            }
            Classe.ERBA_ALTA -> rumore(rgb("4c9a3c"), 5, rnd).apply {
                repeat(16) {
                    val x = rnd.nextInt(T); val y = rnd.nextInt(3, T)
                    for (k in 0..2) this[x, y - k] = rgb("2f6e27")
                    this[x, y - 3] = rgb("7cc25f")
                }
            }
            Classe.BOSCO -> rumore(rgb("4b8a3d"), 6, rnd).apply {
                repeat(3) { macchia(this, rnd.nextInt(T), rnd.nextInt(T), 3, rgb("3a7230")) }
                repeat(2) { macchia(this, rnd.nextInt(T), rnd.nextInt(T), 2, rgb("5fa04c")) }
            }
            Classe.COLLE -> rumore(rgb("7da35c"), 6, rnd).apply {
                repeat(5) { val x = rnd.nextInt(T); val y = rnd.nextInt(1, T); this[x, y] = piu(this[x, y], -24); this[x, y - 1] = rgb(150, 196, 110) }
                if (v == 1) { macchia(this, 5 + rnd.nextInt(6), 5 + rnd.nextInt(6), 2, rgb("a39e92")); this[6, 6] = rgb("c9c4b8") }
            }
            Classe.CAMPO -> rumore(rgb("c98b5a"), 3, rnd)
            Classe.COLTIVATO -> Tessera().apply {
                for (y in 0 until T) for (x in 0 until T) {
                    val fila = (y / 2) % 2 == 0
                    this[x, y] = piu(if (fila) rgb("a7b462") else rgb("bba873"), rnd.nextInt(-5, 6))
                }
            }
            Classe.ACQUA -> rumore(rgb("4d9ad0"), 3, rnd).apply {
                repeat(3) {
                    val x = rnd.nextInt(T - 4); val y = rnd.nextInt(1, T - 1)
                    for (k in 0..3) this[x + k, y] = rgb("8fcaf0")
                    this[x + 1, y + 1] = rgb("3f86bd")
                }
            }
            Classe.BINARI -> rumore(rgb("8b7f72"), 9, rnd).apply {
                repeat(28) { this[rnd.nextInt(T), rnd.nextInt(T)] = rgb("675c52") }
                repeat(10) { this[rnd.nextInt(T), rnd.nextInt(T)] = rgb("aba196") }
            }
            else -> rumore(coloreRgb(c), 4, rnd)
        }
    }

    private fun coloreRgb(c: Classe) = rgb((c.colore.r * 255).toInt(), (c.colore.g * 255).toInt(), (c.colore.b * 255).toInt())

    private fun macchia(t: Tessera, cx: Int, cy: Int, r: Int, col: Int) {
        for (y in -r..r) for (x in -r..r) if (x * x + y * y <= r * r) t[Math.floorMod(cx + x, T), Math.floorMod(cy + y, T)] = col
    }

    /** Lastre quadrate di [lato] pixel, con le fughe scure e un tono diverso per ogni lastra. */
    private fun lastre(base: Int, lato: Int, rnd: Random) = Tessera().apply {
        val toni = IntArray((T / lato) * (T / lato)) { rnd.nextInt(-6, 7) }
        for (y in 0 until T) for (x in 0 until T) {
            val fuga = x % lato == 0 || y % lato == 0
            val c = piu(base, toni[(y / lato) * (T / lato) + x / lato] + rnd.nextInt(-2, 3))
            this[x, y] = if (fuga) piu(c, -16) else c
        }
    }

    /** Cubetti di porfido: sassi di 4 pixel con le fughe, color pietra. */
    private fun porfido(rnd: Random) = Tessera().apply {
        val sassi = listOf("c9b79c", "bfa98e", "d4c2a6", "b8a184", "cdbba0").map(::rgb)
        for (sy in 0 until T / 4) for (sx in 0 until T / 4) {
            val c = sassi[rnd.nextInt(sassi.size)]
            val off = if (sy % 2 == 0) 0 else 2
            for (y in 0 until 4) for (x in 0 until 4) {
                val px = Math.floorMod(sx * 4 + x + off, T)
                this[px, sy * 4 + y] = if (x == 3 || y == 3) piu(c, -38) else piu(c, rnd.nextInt(-3, 4) + if (y == 0) 6 else 0)
            }
        }
    }

    /** Traverse e rotaie sopra la massicciata: [orizzontali] se il binario va da ovest a est. */
    fun rotaie(t: Tessera, orizzontali: Boolean) {
        val legno = rgb("5e4634")
        val ferro = rgb("cfd1d3")
        val ombra = rgb("4a4a4a")
        for (k in 0 until T) for (s in 3..12) {
            if (k % 4 < 2) { if (orizzontali) t[k, s] = legno else t[s, k] = legno }
        }
        for (k in 0 until T) for (pos in intArrayOf(5, 10)) {
            if (orizzontali) { t[k, pos] = ferro; t[k, pos + 1] = ombra } else { t[pos, k] = ferro; t[pos + 1, k] = ombra }
        }
    }

    // ---------------------------------------------------------------- interni: pavimenti e muri
    private val pavimenti = mutableMapOf<String, List<Tessera>>()

    /** Il pavimento di una stanza o di un corridoio interno (vedi Suolo e Stanze). */
    fun pavimento(nome: String, x: Int, z: Int): Tessera =
        pavimenti.getOrPut(nome) { List(VARIANTI_TESSERA) { v -> disegnaPavimento(nome, v) } }[Math.floorMod(x * 7 + z * 13 + (x * z) % 5, VARIANTI_TESSERA)]

    private fun disegnaPavimento(nome: String, v: Int): Tessera {
        val rnd = Random(nome.hashCode() * 31 + v)
        return when (nome) {
            "parquet", "parquet_scuro", "legno_palestra" -> Tessera().apply {
                val base = rgb(when (nome) { "parquet" -> "c08e5e"; "parquet_scuro" -> "8e5c3c"; else -> "dcb57e" })
                val alta = if (nome == "legno_palestra") 3 else 4
                for (fila in 0 until T / alta) {
                    val giunto = (fila * 5 + v * 7) % T
                    val toni = intArrayOf(rnd.nextInt(-10, 11), rnd.nextInt(-10, 11))
                    for (y in fila * alta until (fila + 1) * alta) for (x in 0 until T) {
                        var c = piu(base, toni[if (x < giunto) 0 else 1] + rnd.nextInt(-3, 4))
                        if (x == giunto) c = piu(c, -30)
                        if (y == (fila + 1) * alta - 1) c = piu(c, -14)
                        if (rnd.nextInt(14) == 0) c = piu(c, -10)
                        this[x, y] = c
                    }
                }
                if (nome == "legno_palestra" && v == 0) for (x in 0 until T) this[x, 7] = rgb("d84a4a")
            }
            "piastrelle" -> piastrelle(rgb("efebe2"), rgb("cfcac0"), rgb("dcd7cd"), 8, rnd)
            "bagno" -> piastrelle(rgb("d8ecf2"), rgb("c4e0ea"), rgb("a9c3cc"), 4, rnd).apply {
                if (v == 2) for (y in 1..2) for (x in 5..6) this[x, y] = rgb("5f9fc0")
            }
            "negozio" -> piastrelle(rgb("f2efe8"), rgb("ebe7de"), rgb("cfcbc2"), 8, rnd).apply { this[2, 2] = rgb("ffffff"); this[10, 10] = rgb("ffffff") }
            "cemento" -> rumore(rgb("aaa69e"), 5, rnd).apply { repeat(5) { this[rnd.nextInt(T), rnd.nextInt(T)] = rgb("8f8b84") } }
            "moquette" -> rumore(rgb("7a2a34"), 4, rnd).apply {
                for (y in 0 until T step 4) for (x in 0 until T step 4) this[x + (y / 4) % 2 * 2, y] = rgb("9a3a44")
            }
            "linoleum" -> rumore(rgb("ccd5c6"), 3, rnd).apply {
                repeat(14) { this[rnd.nextInt(T), rnd.nextInt(T)] = rgb(if (rnd.nextBoolean()) "b3bfb0" else "e2e8dc") }
            }
            "marmo" -> lastre(rgb("e8e4dc"), 8, rnd).apply {
                var x = rnd.nextInt(T); var y = 0
                while (y < T) { this[x, y] = rgb("c9c4ba"); x = Math.floorMod(x + rnd.nextInt(-1, 2), T); y++ }
            }
            "cotto" -> piastrelle(rgb("c2724f"), rgb("b8674a"), rgb("e3cdb4"), 8, rnd)
            "tappeto" -> Tessera().apply {
                for (y in 0 until T) for (x in 0 until T) {
                    val d = (Math.abs(x - 7.5f) + Math.abs(y - 7.5f)).toInt()
                    this[x, y] = when {
                        d % 8 == 0 -> rgb("e8d4a8")
                        d % 8 in 3..4 -> rgb("2f4f7f")
                        else -> piu(rgb("a8423a"), rnd.nextInt(-4, 5))
                    }
                }
            }
            else -> rumore(rgb("cfc6b2"), 4, rnd)
        }
    }

    /** Piastrelle quadrate di [lato] pixel, a scacchiera di due colori, con le fughe. */
    private fun piastrelle(a: Int, b: Int, fuga: Int, lato: Int, rnd: Random) = Tessera().apply {
        for (y in 0 until T) for (x in 0 until T) {
            val c = if ((x / lato + y / lato) % 2 == 0) a else b
            this[x, y] = if (x % lato == 0 || y % lato == 0) fuga else piu(c, rnd.nextInt(-2, 3))
        }
    }

    /** I muri dentro gli edifici sono più alti di quelli fuori (in caselle). */
    const val ALTEZZA_MURO_INTERNO = 1.4f
    fun altezzaMuroInterno() = (ALTEZZA_MURO_INTERNO * T).toInt()
    fun altezzaAtlanteMuroInterno() = pot(altezzaMuroInterno())

    /** La facciata dei muri interni: intonaco chiaro, fascia più scura in basso e battiscopa di legno. */
    fun muroInterno(): Pixmap {
        val h = altezzaMuroInterno()
        val rnd = Random(77)
        val a = IntArray(T * h) { piu(rgb("efe6d2"), rnd.nextInt(-3, 4)) }
        for (x in 0 until T) {
            a[x] = rgb("f8f2e4")
            val fascia = h * 2 / 3
            a[fascia * T + x] = rgb("c9b89a")
            for (y in fascia + 1 until h - 2) a[y * T + x] = piu(rgb("dacdb2"), rnd.nextInt(-3, 4))
            a[(h - 2) * T + x] = rgb("7a5232"); a[(h - 1) * T + x] = rgb("5a3c26")
        }
        val p = Pixmap(T, altezzaAtlanteMuroInterno(), Pixmap.Format.RGBA8888)
        scrivi(p, a, T, h, 0, 0)
        return p
    }

    /** La cima dei muri interni, vista dall'alto: scura, come nelle piante tagliate. */
    fun cimaMuroInterno(): Pixmap {
        val rnd = Random(78)
        val t = rumore(rgb("4a3f38"), 4, rnd)
        val p = Pixmap(T, T, Pixmap.Format.RGBA8888)
        scrivi(p, t.px, T, T, 0, 0)
        return p
    }

    // ---------------------------------------------------------------- tetti e facciate: atlanti a bande
    /** Una banda per variante: in Suolo si sceglie con setUVRange(0, k/N, l, (k+1)/N). */
    fun bande(c: Classe): Int = if (c == Classe.EDIFICIO) Zona.VARIANTI else 1

    private val TETTI = listOf("b5634b", "c27b5c", "a95a45", "bf7254", "9aa0a3", "7a5a48").map(::rgb)
    private val INTONACI = listOf("e8d9b8", "d9a65e", "d98e73", "e6c86e", "cfcac0", "dca0a0").map(::rgb)
    private val PERSIANE = listOf("4f7a4a", "7a5232", "4f7a4a", "4f6f86", "7a5232", "4f7a4a").map(::rgb)

    /** La potenza di 2 che contiene n: su Android le texture che si ripetono devono avere lati potenza di 2. */
    private fun pot(n: Int): Int { var p = 1; while (p < n) p *= 2; return p }

    /** Altezza in pixel dell'atlante dei tetti (le bande stanno in alto, il resto è vuoto). */
    fun altezzaAtlanteTetti(c: Classe) = pot(bande(c) * T)

    /** Altezza in pixel dell'atlante delle facciate. */
    fun altezzaAtlanteFacciate(c: Classe) = pot(bande(c) * altezzaFacciata(c))

    /** L'atlante dei tetti di una classe: T pixel di larghezza, T per ogni variante. */
    fun tetti(c: Classe): Pixmap {
        val n = bande(c)
        val p = Pixmap(T, altezzaAtlanteTetti(c), Pixmap.Format.RGBA8888)
        for (k in 0 until n) {
            val rnd = Random(c.ordinal * 31 + k)
            val t = when (c) {
                Classe.EDIFICIO -> if (k == 4) tettoPiatto(TETTI[k], rnd) else coppi(TETTI[k], rnd)
                Classe.CHIESA -> coppi(rgb("a85f47"), rnd)
                Classe.CASTELLO -> tettoPiatto(rgb("cdbd9c"), rnd).also { merli(it) }
                else -> tettoPiatto(rgb("7c7064"), rnd)
            }
            scrivi(p, t.px, T, T, 0, k * T)
        }
        return p
    }

    private fun coppi(base: Int, rnd: Random) = Tessera().apply {
        for (y in 0 until T) for (x in 0 until T) {
            val riga = y / 4
            val sfas = if (riga % 2 == 0) 0 else 2
            var c = piu(base, rnd.nextInt(-3, 4))
            when (y % 4) { 0 -> c = piu(c, 22); 3 -> c = piu(c, -26) }
            if ((x + sfas) % 4 == 0 && y % 4 != 0) c = piu(c, -14)
            this[x, y] = c
        }
    }

    private fun tettoPiatto(base: Int, rnd: Random) = rumore(base, 4, rnd).apply {
        repeat(6) { this[rnd.nextInt(T), rnd.nextInt(T)] = piu(base, -18) }
        if (rnd.nextInt(3) == 0) for (y in 5..8) for (x in 6..9) this[x, y] = if (y == 5) piu(base, 30) else piu(base, -22)
    }

    private fun merli(t: Tessera) {
        for (x in 0 until T) for (y in 0..2) if (x % 6 < 3) t[x, y] = piu(t[x, y], 24)
    }

    /** Larghezza in pixel della facciata: 2 caselle (porta e vetrina si alternano). */
    fun larghezzaFacciata(c: Classe) = if (c == Classe.EDIFICIO) 2 * T else T

    /** Altezza in pixel della banda di facciata: una casella di altezza = T pixel, così i pixel sono quadrati. */
    fun altezzaFacciata(c: Classe) = maxOf(8, (c.altezza * T).toInt())

    /** L'atlante delle facciate di una classe. */
    fun facciate(c: Classe): Pixmap {
        val n = bande(c)
        val w = larghezzaFacciata(c)
        val h = altezzaFacciata(c)
        val p = Pixmap(w, altezzaAtlanteFacciate(c), Pixmap.Format.RGBA8888)
        for (k in 0 until n) {
            val rnd = Random(c.ordinal * 53 + k)
            val px = when (c) {
                Classe.EDIFICIO -> facciataCasa(INTONACI[k], PERSIANE[k], w, h, rnd)
                Classe.CHIESA -> facciataPietra(rgb("d6c3a0"), w, h, rnd, arco = true)
                Classe.CASTELLO -> facciataPietra(rgb("e2d4b4"), w, h, rnd, arco = false)
                else -> muroPietra(rgb("6b6156"), w, h, rnd)
            }
            scrivi(p, px, w, h, 0, k * h)
        }
        return p
    }

    private fun facciataCasa(intonaco: Int, persiana: Int, w: Int, h: Int, rnd: Random): IntArray {
        val a = IntArray(w * h) { piu(intonaco, rnd.nextInt(-3, 4)) }
        fun set(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) a[y * w + x] = c }
        fun rett(x0: Int, y0: Int, x1: Int, y1: Int, c: Int) { for (y in y0..y1) for (x in x0..x1) set(x, y, c) }
        val vetro = rgb("34465f")
        val cornice = rgb("f2ede2")
        // gronda in alto e zoccolo in basso
        rett(0, 0, w - 1, 0, rgb("4a3c34")); rett(0, 1, w - 1, 1, per(intonaco, 0.72f))
        rett(0, h - 3, w - 1, h - 1, per(intonaco, 0.6f)); rett(0, h - 3, w - 1, h - 3, per(intonaco, 0.5f))
        val piano = h / 2
        // fascia marcapiano
        rett(0, piano, w - 1, piano, per(intonaco, 0.86f))
        for (col in 0 until w / T) {
            val x0 = col * T
            // finestra di sopra con le persiane
            val fy0 = 3; val fy1 = piano - 3
            rett(x0 + 5, fy0, x0 + 10, fy1, vetro)
            rett(x0 + 5, fy0, x0 + 10, fy0, cornice); rett(x0 + 7, fy0, x0 + 8, fy1, cornice)
            rett(x0 + 3, fy0, x0 + 4, fy1, persiana); rett(x0 + 11, fy0, x0 + 12, fy1, persiana)
            for (y in fy0 + 1..fy1 step 2) { set(x0 + 3, y, per(persiana, 0.75f)); set(x0 + 12, y, per(persiana, 0.75f)) }
            rett(x0 + 3, fy1 + 1, x0 + 12, fy1 + 1, rgb("efe8da"))
            // piano terra: una casella la vetrina, l'altra la porta
            if (col % 2 == 0) {
                rett(x0 + 3, piano + 3, x0 + 12, h - 5, vetro)
                rett(x0 + 2, piano + 2, x0 + 13, piano + 2, per(intonaco, 0.7f))
                for (y in piano + 3..h - 5) set(x0 + 7, y, cornice)
                set(x0 + 4, piano + 4, rgb("8fb4d8"))
            } else {
                rett(x0 + 5, piano + 2, x0 + 10, h - 4, rgb("6b4a30"))
                rett(x0 + 5, piano + 2, x0 + 10, piano + 2, per(intonaco, 0.7f))
                set(x0 + 9, (piano + h) / 2, rgb("e0c060"))
                for (y in piano + 4 until h - 4 step 3) rett(x0 + 6, y, x0 + 9, y, rgb("5a3c26"))
            }
        }
        return a
    }

    private fun facciataPietra(pietra: Int, w: Int, h: Int, rnd: Random, arco: Boolean): IntArray {
        val a = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val fila = y / 4
            val giunto = y % 4 == 3 || (x + if (fila % 2 == 0) 0 else 4) % 8 == 7
            a[y * w + x] = if (giunto) per(pietra, 0.78f) else piu(pietra, rnd.nextInt(-5, 6))
        }
        val vetro = rgb(if (arco) "4a3d5c" else "3a3a46")
        val x0 = w / 2 - 2
        val y0 = h / 4
        val y1 = h * 2 / 3
        for (y in y0..y1) for (x in x0..x0 + 3) a[y * w + x] = vetro
        if (arco) { a[(y0 - 1) * w + x0 + 1] = vetro; a[(y0 - 1) * w + x0 + 2] = vetro }
        for (x in 0 until w) a[(h - 1) * w + x] = per(pietra, 0.6f)
        return a
    }

    private fun muroPietra(pietra: Int, w: Int, h: Int, rnd: Random): IntArray {
        val a = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val giunto = y % 3 == 2 || (x + (y / 3) % 2 * 3) % 6 == 5
            a[y * w + x] = if (giunto) per(pietra, 0.7f) else piu(pietra, rnd.nextInt(-8, 9))
        }
        for (x in 0 until w) a[x] = piu(pietra, 28)
        return a
    }

    // ---------------------------------------------------------------- alberi
    /** Tre alberi: tondo chiaro, tondo scuro e conifera. 16×24, sfondo trasparente. */
    fun alberi(): List<Pixmap> = listOf(
        alberoTondo(rgb("4c9a42"), rgb("2f6e2c"), rgb("7cc25f"), 1),
        alberoTondo(rgb("3b7d38"), rgb("24562a"), rgb("5fa04c"), 2),
        conifera(),
    )

    private fun alberoTondo(chioma: Int, scuro: Int, chiaro: Int, seme: Int): Pixmap {
        val w = 16; val h = 24
        val a = IntArray(w * h) { -1 }
        val rnd = Random(seme)
        fun set(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) a[y * w + x] = c }
        // tronco
        for (y in 15 until 24) for (x in 7..8) set(x, y, if (x == 7) rgb("6b4a2b") else rgb("4e3520"))
        set(6, 23, rgb("4e3520")); set(9, 23, rgb("4e3520"))
        // chioma: tre cerchi, ombra in basso a destra, luce in alto a sinistra
        val cerchi = listOf(Triple(8, 9, 7), Triple(5, 11, 4), Triple(11, 11, 4))
        for (y in 0 until 20) for (x in 0 until w) {
            val dentro = cerchi.any { (cx, cy, r) -> (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r }
            if (!dentro) continue
            val lx = x - 8; val ly = y - 9
            val c = when {
                lx + ly > 5 -> scuro
                lx + ly < -6 -> chiaro
                else -> chioma
            }
            set(x, y, piu(c, rnd.nextInt(-6, 7)))
        }
        contorna(a, w, h, rgb("1f3f1e"))
        return pixmap(a, w, h)
    }

    private fun conifera(): Pixmap {
        val w = 16; val h = 24
        val a = IntArray(w * h) { -1 }
        fun set(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) a[y * w + x] = c }
        for (y in 18 until 24) { set(7, y, rgb("6b4a2b")); set(8, y, rgb("4e3520")) }
        for (y in 1 until 19) {
            val semi = (y % 6) / 2 + y / 5
            for (x in 8 - semi..7 + semi) set(x, y, if (x < 8) rgb("3f7d44") else rgb("2c5e34"))
            if (y % 6 == 5) for (x in 8 - semi..7 + semi) set(x, y, rgb("23502b"))
        }
        set(7, 0, rgb("3f7d44")); set(8, 0, rgb("2c5e34"))
        contorna(a, w, h, rgb("173a20"))
        return pixmap(a, w, h)
    }

    /** Contorno di 1 pixel attorno ai pixel pieni (-1 = trasparente). */
    private fun contorna(a: IntArray, w: Int, h: Int, col: Int) {
        val copia = a.copyOf()
        for (y in 0 until h) for (x in 0 until w) {
            if (copia[y * w + x] != -1) continue
            val vicino = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).any { (dx, dy) ->
                val nx = x + dx; val ny = y + dy
                nx in 0 until w && ny in 0 until h && copia[ny * w + nx] != -1 && copia[ny * w + nx] != col
            }
            if (vicino) a[y * w + x] = col
        }
    }

    private fun pixmap(a: IntArray, w: Int, h: Int): Pixmap {
        val p = Pixmap(w, h, Pixmap.Format.RGBA8888)
        p.blending = Pixmap.Blending.None
        for (y in 0 until h) for (x in 0 until w) {
            val c = a[y * w + x]
            p.drawPixel(x, y, if (c == -1) 0 else (c shl 8) or 0xff)
        }
        return p
    }

    private fun scrivi(p: Pixmap, a: IntArray, w: Int, h: Int, ox: Int, oy: Int) {
        p.blending = Pixmap.Blending.None
        for (y in 0 until h) for (x in 0 until w) p.drawPixel(ox + x, oy + y, (a[y * w + x] shl 8) or 0xff)
    }
}
