package animix

import animix.regole.Rarita
import animix.regole.Specie
import animix.regole.Tipo
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.utils.Disposable
import kotlin.random.Random

/**
 * Grafica provvisoria, disegnata dal codice a pixel: tile, allenatore, alberi e animali.
 * Quando ci saranno i disegni veri, basterà sostituire queste texture con immagini in assets/.
 */
class Grafica : Disposable {
    private val tutte = mutableListOf<Texture>()
    private val animali = mutableMapOf<String, Texture>()

    private fun tex(w: Int, h: Int, disegna: Pixmap.() -> Unit): Texture {
        val p = Pixmap(w, h, Pixmap.Format.RGBA8888)
        p.blending = Pixmap.Blending.None
        p.disegna()
        val t = Texture(p)
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        p.dispose()
        tutte += t
        return t
    }

    private fun Pixmap.rumore(base: Color, seme: Int, forza: Float) {
        val r = Random(seme)
        for (x in 0 until width) for (y in 0 until height) {
            val d = (r.nextFloat() - 0.5f) * forza
            setColor(base.r + d, base.g + d, base.b + d, base.a)
            drawPixel(x, y)
        }
    }

    val bianco = tex(1, 1) { setColor(Color.WHITE); fill() }

    val prato = tex(16, 16) { rumore(Color.valueOf("5fa84a"), 1, 0.10f) }
    val erbaAlta = tex(16, 16) {
        rumore(Color.valueOf("3f8a3a"), 2, 0.08f)
        val r = Random(3)
        setColor(Color.valueOf("7ccc5a"))
        repeat(14) { val x = r.nextInt(16); val y = r.nextInt(14); drawLine(x, y, x, y + 2) }
    }
    val canneto = tex(16, 16) {
        rumore(Color.valueOf("6f9a4a"), 4, 0.08f)
        val r = Random(5)
        setColor(Color.valueOf("b8c46a"))
        repeat(10) { val x = r.nextInt(16); val y = r.nextInt(12); drawLine(x, y, x, y + 4) }
    }
    val strada = tex(16, 16) { rumore(Color.valueOf("8d8d8d"), 6, 0.08f) }
    val sentiero = tex(16, 16) { rumore(Color.valueOf("cdb683"), 7, 0.10f) }
    val piazza = tex(16, 16) {
        rumore(Color.valueOf("bdb5a8"), 8, 0.06f)
        setColor(Color.valueOf("9c9488")); drawLine(0, 0, 15, 0); drawLine(0, 8, 15, 8); drawLine(0, 0, 0, 7); drawLine(8, 8, 8, 15)
    }
    val acqua = tex(16, 16) {
        rumore(Color.valueOf("3b7fd1"), 9, 0.05f)
        setColor(Color.valueOf("7fb4ee")); drawLine(2, 4, 6, 4); drawLine(9, 10, 13, 10); drawLine(4, 13, 7, 13)
    }
    val muro = tex(16, 16) {
        rumore(Color.valueOf("d8c7a3"), 10, 0.06f)
        setColor(Color.valueOf("5b7fa8")); fillRectangle(3, 4, 4, 5); fillRectangle(9, 4, 4, 5)
        setColor(Color.valueOf("8a5a3a")); fillRectangle(6, 11, 4, 5)
    }
    val tetto = tex(16, 16) { rumore(Color.valueOf("b5523b"), 11, 0.10f) }
    /** Il prato fuori dalla zona: più scuro, ripetuto. */
    val fuori = tex(16, 16) { rumore(Color.valueOf("4a8a3c"), 25, 0.10f) }.apply { setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat) }
    val erba2 = tex(16, 16) {
        rumore(Color.valueOf("4f9a3a"), 12, 0.08f)
        val r = Random(13)
        setColor(Color.valueOf("9bd86a"))
        repeat(10) { val x = r.nextInt(16); val y = r.nextInt(14); drawLine(x, y, x, y + 2) }
    }
    val vicolo = tex(16, 16) {
        rumore(Color.valueOf("a89f90"), 14, 0.07f)
        setColor(Color.valueOf("8f8676")); drawLine(0, 5, 15, 5); drawLine(0, 11, 15, 11); drawLine(4, 0, 4, 5); drawLine(12, 5, 12, 11); drawLine(7, 11, 7, 15)
        setColor(Color.valueOf("6f9a4a")); drawPixel(2, 6); drawPixel(13, 12); drawPixel(9, 2)
    }
    val fiori = tex(16, 16) {
        rumore(Color.valueOf("6fb04a"), 15, 0.08f)
        val r = Random(16)
        for (c in listOf("f06292", "ffd54f", "ffffff", "ba68c8")) {
            setColor(Color.valueOf(c)); repeat(3) { val x = r.nextInt(15); val y = r.nextInt(15); fillRectangle(x, y, 2, 2) }
        }
    }
    val campo = tex(16, 16) {
        rumore(Color.valueOf("49b84a"), 17, 0.05f)
        setColor(Color.valueOf("5cc85a")); fillRectangle(0, 0, 16, 8)
    }
    val binari = tex(16, 16) {
        rumore(Color.valueOf("7a6a5a"), 18, 0.12f)
        setColor(Color.valueOf("5a3e2a")); for (y in 1 until 16 step 4) fillRectangle(0, y, 16, 2)
        setColor(Color.valueOf("c0c0c0")); drawLine(4, 0, 4, 15); drawLine(11, 0, 11, 15)
    }
    private fun Pixmap.finestre(muro: String, vetro: String, seme: Int) {
        rumore(Color.valueOf(muro), seme, 0.05f)
        setColor(Color.valueOf(vetro)); fillRectangle(2, 3, 4, 4); fillRectangle(10, 3, 4, 4); fillRectangle(2, 10, 4, 4); fillRectangle(10, 10, 4, 4)
    }
    val palazzo = tex(16, 16) { finestre("9aa0aa", "4a6a90", 19) }
    val scuola = tex(16, 16) { finestre("d9a441", "3d5f87", 20) }
    val chiaro = tex(16, 16) { rumore(Color.valueOf("ece6d4"), 21, 0.04f); setColor(Color.valueOf("6ea0c8")); fillRectangle(1, 4, 14, 7) }
    val mura = tex(16, 16) {
        rumore(Color.valueOf("9a8f80"), 22, 0.08f)
        setColor(Color.valueOf("766c60")); drawLine(0, 4, 15, 4); drawLine(0, 9, 15, 9); drawLine(0, 14, 15, 14)
        drawLine(5, 0, 5, 4); drawLine(11, 4, 11, 9); drawLine(3, 9, 3, 14); drawLine(9, 9, 9, 14)
    }
    val tettoPiatto = tex(16, 16) { rumore(Color.valueOf("5e5e66"), 23, 0.06f) }
    val torre = tex(16, 16) {
        rumore(Color.valueOf("e0e0e0"), 24, 0.05f)
        setColor(Color.valueOf("bdbdbd")); drawRectangle(0, 0, 16, 16)
        setColor(Color.valueOf("9e9e9e")); fillCircle(8, 8, 4)
        setColor(Color.WHITE); fillCircle(8, 8, 2)
    }
    val bandiera = tex(12, 16) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("4a4a4a")); drawLine(1, 0, 1, 15)
        setColor(Color.WHITE); fillTriangle(2, 1, 11, 4, 2, 8)
    }
    private fun cassa(legno: String, bordo: String) = tex(12, 10) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf(legno)); fillRectangle(0, 1, 12, 9)
        setColor(Color.valueOf(bordo)); drawRectangle(0, 1, 12, 9); drawLine(0, 4, 11, 4)
        setColor(Color.valueOf("ffd54f")); fillRectangle(5, 3, 2, 3)
    }
    val chestPiccola = cassa("8d5a34", "5a3a20")
    val chestMedia = cassa("9e9e9e", "5f5f5f")
    val chestGrande = cassa("e0a82e", "8a5a10")
    val fermata = tex(8, 20) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("616161")); fillRectangle(3, 6, 2, 14)
        setColor(Color.valueOf("1e6fd9")); fillRectangle(0, 0, 8, 7)
        setColor(Color.WHITE); fillRectangle(2, 2, 4, 3)
    }
    val cartello = tex(10, 20) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("616161")); fillRectangle(4, 7, 2, 13)
        setColor(Color.valueOf("c62828")); fillRectangle(0, 0, 10, 8)
        setColor(Color.WHITE); fillRectangle(2, 3, 6, 2)
    }
    val cassetta = tex(8, 14) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("6b4a2b")); fillRectangle(3, 6, 2, 8)
        setColor(Color.valueOf("e53935")); fillRectangle(0, 0, 8, 6)
        setColor(Color.valueOf("ffeb3b")); fillRectangle(6, 1, 1, 3)
    }
    val freccia = tex(12, 12) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("ffeb3b")); fillTriangle(6, 0, 0, 7, 12, 7); fillRectangle(4, 7, 4, 5)
    }
    val fumetto = tex(8, 10) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.WHITE); fillRectangle(0, 0, 8, 8); fillTriangle(2, 8, 5, 8, 2, 9)
        setColor(Color.valueOf("e53935")); fillRectangle(3, 1, 2, 4); fillRectangle(3, 6, 2, 1)
    }
    val uovo = tex(12, 14) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("f5ecd7")); fillCircle(6, 8, 5); fillCircle(6, 5, 4)
        setColor(Color.valueOf("c9b38a")); drawPixel(4, 6); drawPixel(8, 9); drawPixel(5, 11)
    }
    val moneta = tex(8, 8) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("ffb300")); fillCircle(4, 4, 3)
        setColor(Color.valueOf("ffe082")); drawPixel(3, 3); drawPixel(4, 2)
    }

    val albero = tex(16, 24) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("6b4a2b")); fillRectangle(7, 15, 3, 9)
        setColor(Color.valueOf("2f7a34")); fillCircle(8, 9, 7)
        setColor(Color.valueOf("49a046")); fillCircle(6, 7, 4)
        setColor(Color.valueOf("6cc45e")); fillCircle(5, 5, 1)
    }
    val ciuffo = tex(8, 8) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("4f9b3f")); drawLine(1, 7, 2, 2); drawLine(4, 7, 4, 1); drawLine(6, 7, 7, 3)
        setColor(Color.valueOf("8ad46a")); drawPixel(2, 2); drawPixel(4, 1); drawPixel(7, 3)
    }
    val canna = tex(8, 12) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("9aa84a")); drawLine(2, 11, 2, 2); drawLine(5, 11, 6, 3)
        setColor(Color.valueOf("6b4a2b")); fillRectangle(1, 0, 3, 3)
    }
    val ombra = tex(12, 6) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(0f, 0f, 0f, 0.35f); fillCircle(6, 3, 3); fillRectangle(3, 1, 6, 4)
    }
    val allenatore = tex(12, 20) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("3a2a1e")); fillRectangle(3, 0, 6, 3)          // capelli
        setColor(Color.valueOf("f1c9a0")); fillRectangle(3, 3, 6, 4)          // viso
        setColor(Color.BLACK); drawPixel(4, 4); drawPixel(7, 4)                // occhi
        setColor(Color.valueOf("e8463a")); fillRectangle(2, 7, 8, 7)          // maglia
        setColor(Color.valueOf("f1c9a0")); fillRectangle(1, 8, 1, 4); fillRectangle(10, 8, 1, 4)
        setColor(Color.valueOf("2f3f6f")); fillRectangle(3, 14, 3, 5); fillRectangle(6, 14, 3, 5)
        setColor(Color.BLACK); fillRectangle(3, 19, 3, 1); fillRectangle(6, 19, 3, 1)
    }

    // ---------------------------------------------------------------- forme lisce per l'interfaccia

    /** Rettangolo arrotondato bianco con i bordi sfumati (per i pannelli a 9 parti). */
    private fun arrotondato(lato: Int, raggio: Float): Texture {
        val p = Pixmap(lato, lato, Pixmap.Format.RGBA8888)
        p.blending = Pixmap.Blending.None
        for (x in 0 until lato) for (y in 0 until lato) {
            val px = x + 0.5f
            val py = y + 0.5f
            val cx = px.coerceIn(raggio, lato - raggio)
            val cy = py.coerceIn(raggio, lato - raggio)
            val d = kotlin.math.hypot(px - cx, py - cy)
            p.setColor(1f, 1f, 1f, (raggio - d + 0.5f).coerceIn(0f, 1f))
            p.drawPixel(x, y)
        }
        val t = Texture(p)
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        p.dispose()
        tutte += t
        return t
    }

    val tondo = arrotondato(64, 22f)
    val tondoPiccolo = arrotondato(16, 6f)
    val cerchio = arrotondato(128, 63f)

    // ---------------------------------------------------------------- edifici delle mappe PNG

    private fun ripetuta(t: Texture) = t.apply { setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat) }

    private fun facciata(base: String, vetro: String?, seme: Int) = ripetuta(tex(16, 16) {
        val c = Color.valueOf(base)
        rumore(Color(c.r * 0.72f, c.g * 0.72f, c.b * 0.72f, 1f), seme, 0.05f)
        setColor(Color(c.r * 0.55f, c.g * 0.55f, c.b * 0.55f, 1f)); drawLine(0, 15, 15, 15)
        if (vetro != null) {
            setColor(Color.valueOf(vetro)); fillRectangle(3, 4, 3, 5); fillRectangle(10, 4, 3, 5)
            setColor(Color(1f, 1f, 1f, 0.35f)); drawPixel(3, 4); drawPixel(10, 4)
        } else {
            setColor(Color(c.r * 0.6f, c.g * 0.6f, c.b * 0.6f, 1f)); drawLine(0, 5, 15, 5); drawLine(0, 10, 15, 10); drawLine(7, 0, 7, 5); drawLine(3, 5, 3, 10); drawLine(11, 10, 11, 15)
        }
    })

    private fun copertura(base: String, seme: Int) = ripetuta(tex(16, 16) {
        val c = Color.valueOf(base)
        rumore(c, seme, 0.06f)
        setColor(Color(c.r * 0.85f, c.g * 0.85f, c.b * 0.85f, 1f)); drawLine(0, 7, 15, 7); drawLine(0, 15, 15, 15)
    })

    private val facciate = mapOf(
        Classe.EDIFICIO to facciata("b8644f", "3b4a63", 31), Classe.CHIESA to facciata("d6c3a0", "5b4a3a", 32),
        Classe.CASTELLO to facciata("eadcbc", "4a4a5a", 33), Classe.MURO to facciata("5c5247", null, 34),
    )
    private val tetti = mapOf(
        Classe.EDIFICIO to copertura("b8644f", 35), Classe.CHIESA to copertura("d6c3a0", 36),
        Classe.CASTELLO to copertura("eadcbc", 37), Classe.MURO to copertura("6e6458", 38),
    )

    fun facciata(c: Classe): Texture = facciate.getValue(c)
    fun tetto(c: Classe): Texture = tetti.getValue(c)

    // ---------------------------------------------------------------- arredo delle mappe

    val panchina = tex(16, 10) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("5a3a22")); fillRectangle(2, 6, 2, 4); fillRectangle(12, 6, 2, 4)
        setColor(Color.valueOf("a8743e")); fillRectangle(0, 1, 16, 2); fillRectangle(0, 5, 16, 2)
        setColor(Color.valueOf("c8945a")); drawLine(0, 1, 15, 1); drawLine(0, 5, 15, 5)
        setColor(Color.valueOf("3a2a1a")); drawLine(0, 3, 15, 3)
    }
    val lampione = tex(6, 26) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("2e3440")); fillRectangle(2, 5, 2, 21); fillRectangle(1, 24, 4, 2)
        setColor(Color.valueOf("3b4252")); fillRectangle(0, 2, 6, 3)
        setColor(Color.valueOf("ffe28a")); fillRectangle(1, 4, 4, 2)
    }
    val cestino = tex(6, 8) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("3e6b3e")); fillRectangle(0, 1, 6, 7)
        setColor(Color.valueOf("2a4a2a")); drawLine(0, 1, 5, 1); drawLine(2, 3, 2, 6)
    }
    val fontana = tex(24, 16) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("9a958c")); fillRectangle(1, 9, 22, 7)
        setColor(Color.valueOf("bdb8ae")); fillRectangle(1, 9, 22, 2)
        setColor(Color.valueOf("4f9fd1")); fillRectangle(3, 11, 18, 3)
        setColor(Color.valueOf("8a857c")); fillRectangle(10, 4, 4, 6)
        setColor(Color.valueOf("bfe6ff")); drawLine(12, 0, 12, 4); drawLine(9, 2, 11, 1); drawLine(13, 1, 15, 2); drawPixel(8, 4); drawPixel(16, 4)
    }
    val cespuglio = tex(14, 10) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("2f6e27")); fillCircle(4, 6, 4); fillCircle(9, 6, 4); fillCircle(7, 4, 4)
        setColor(Color.valueOf("4c9a3c")); fillCircle(6, 4, 2); fillCircle(10, 5, 2)
        setColor(Color.valueOf("7ccc5a")); drawPixel(5, 3); drawPixel(10, 4)
    }
    val fiorellini = tex(8, 6) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("3f8a3a")); drawLine(1, 5, 1, 2); drawLine(4, 5, 4, 1); drawLine(6, 5, 6, 3)
        setColor(Color.valueOf("f06292")); fillRectangle(0, 1, 2, 2)
        setColor(Color.valueOf("ffd54f")); fillRectangle(3, 0, 2, 2)
        setColor(Color.WHITE); fillRectangle(5, 2, 2, 2)
    }
    val fioriera = tex(10, 9) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("a0522d")); fillRectangle(1, 4, 8, 5)
        setColor(Color.valueOf("3f8a3a")); fillCircle(5, 3, 3)
        setColor(Color.valueOf("e53935")); drawPixel(3, 2); drawPixel(6, 1)
        setColor(Color.valueOf("ffd54f")); drawPixel(5, 3); drawPixel(7, 3)
    }
    val bici = tex(14, 9) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("222831")); drawCircle(3, 6, 2); drawCircle(10, 6, 2)
        setColor(Color.valueOf("d84a4a")); drawLine(3, 6, 6, 2); drawLine(6, 2, 10, 6); drawLine(6, 2, 9, 2); drawLine(5, 6, 6, 2)
        setColor(Color.valueOf("222831")); drawLine(9, 2, 10, 0); drawLine(5, 1, 7, 1)
    }
    val auto = listOf("d84a4a", "2f6fdb", "e8e8e8", "3a3a3a", "f2c12e", "2e9e5b").map { colore ->
        tex(20, 11) {
            setColor(0f, 0f, 0f, 0f); fill()
            val c = Color.valueOf(colore)
            setColor(c); fillRectangle(1, 4, 18, 5); fillRectangle(5, 1, 10, 4)
            setColor(Color(c).mul(0.7f, 0.7f, 0.7f, 1f)); drawLine(1, 8, 18, 8)
            setColor(Color.valueOf("a8d8f0")); fillRectangle(6, 2, 3, 2); fillRectangle(11, 2, 3, 2)
            setColor(Color.valueOf("15151c")); fillCircle(5, 9, 2); fillCircle(15, 9, 2)
            setColor(Color.valueOf("ffe28a")); drawPixel(18, 5)
        }
    }

    private val persone = mutableMapOf<String, Texture>()

    /** Sprite provvisorio di una persona (allenatori, negozianti): colori diversi per ognuno. */
    fun persona(chi: String): Texture = persone.getOrPut(chi) {
        val r = Random(chi.hashCode())
        val pelle = listOf("f1c9a0", "e0ac7e", "c68a5e", "8d5a3a").random(r)
        val capelli = listOf("3a2a1e", "1b1b1b", "a0522d", "e8c86a", "9e9e9e", "5d4037").random(r)
        val maglia = listOf("e8463a", "3f7fd6", "43a047", "8e44ad", "f39c12", "16a085", "d81b60", "607d8b").random(r)
        val pantaloni = listOf("2f3f6f", "3e2723", "263238", "4e342e", "1a237e").random(r)
        tex(12, 20) {
            setColor(0f, 0f, 0f, 0f); fill()
            setColor(Color.valueOf(capelli)); fillRectangle(3, 0, 6, 3); if (r.nextBoolean()) fillRectangle(2, 1, 1, 5)
            setColor(Color.valueOf(pelle)); fillRectangle(3, 3, 6, 4)
            setColor(Color.BLACK); drawPixel(4, 4); drawPixel(7, 4)
            setColor(Color.valueOf(maglia)); fillRectangle(2, 7, 8, 7)
            setColor(Color.valueOf(pelle)); fillRectangle(1, 8, 1, 4); fillRectangle(10, 8, 1, 4)
            setColor(Color.valueOf(pantaloni)); fillRectangle(3, 14, 3, 5); fillRectangle(6, 14, 3, 5)
            setColor(Color.BLACK); fillRectangle(3, 19, 3, 1); fillRectangle(6, 19, 3, 1)
        }
    }

    /** Il ritratto in pixel art di un animale (vedi Ritratti). */
    fun animale(specie: Specie): Texture = animali.getOrPut(specie.nome) {
        val p = Ritratti.disegna(specie)
        val t = Texture(p)
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        p.dispose()
        tutte += t
        t
    }

    override fun dispose() = tutte.forEach { it.dispose() }

    companion object {
        fun coloreTipo(t: Tipo): Color = when (t) {
            Tipo.ACQUA -> Color.valueOf("3a8ee6")
            Tipo.ERBA -> Color.valueOf("4caf50")
            Tipo.URBANO -> Color.valueOf("9e9e9e")
            Tipo.VOLANTE -> Color.valueOf("7fc8f0")
            Tipo.INSETTO -> Color.valueOf("b5c22b")
            Tipo.NOTTURNO -> Color.valueOf("6a45b8")
            Tipo.MONTAGNA -> Color.valueOf("9a7a62")
        }

        /** Un colore per ogni amico, per le loro palestre. */
        fun coloreAmico(nome: String): Color = when (nome) {
            "Silvy" -> Color.valueOf("ec407a")
            "Roma" -> Color.valueOf("ef6c00")
            "Blaze" -> Color.valueOf("e53935")
            "Maren" -> Color.valueOf("26a69a")
            "Shay" -> Color.valueOf("5c6bc0")
            "Xenom" -> Color.valueOf("7cb342")
            "Endy" -> Color.valueOf("29b6f6")
            else -> Color.valueOf("bdbdbd")
        }

        fun coloreCategoria(c: animix.regole.Categoria): Color = when (c) {
            animix.regole.Categoria.CIBO -> Color.valueOf("8d6e63")
            animix.regole.Categoria.CURA -> Color.valueOf("e57373")
            animix.regole.Categoria.INCONTRI -> Color.valueOf("4db6ac")
            animix.regole.Categoria.POTENZIAMENTO -> Color.valueOf("7986cb")
        }

        fun coloreRarita(r: Rarita): Color? = when (r) {
            Rarita.RARO -> Color.valueOf("4fc3f7")
            Rarita.EPICO -> Color.valueOf("ab47bc")
            Rarita.LEGGENDARIO -> Color.valueOf("ffca28")
            Rarita.MITICO -> Color.valueOf("ff5252")
            else -> null
        }
    }
}
