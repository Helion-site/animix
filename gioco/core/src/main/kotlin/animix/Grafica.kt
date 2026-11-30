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
    /** Da un Pixmap di Figure a una Texture a pixel netti. */
    private fun daFigura(p: Pixmap): Texture {
        val t = Texture(p)
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        p.dispose()
        tutte += t
        return t
    }

    val chestPiccola = daFigura(Figure.chest(Trame.rgb("8d5a34"), Trame.rgb("4a4a52"), false))
    val chestMedia = daFigura(Figure.chest(Trame.rgb("9ea4aa"), Trame.rgb("5f6670"), false))
    val chestGrande = daFigura(Figure.chest(Trame.rgb("e0a82e"), Trame.rgb("8a5a10"), true))
    val fermata = daFigura(Figure.fermata())
    val cartello = daFigura(Figure.cartello())
    val cassetta = daFigura(Figure.cassetta())
    val freccia = tex(12, 12) {
        setColor(0f, 0f, 0f, 0f); fill()
        setColor(Color.valueOf("ffeb3b")); fillTriangle(6, 0, 0, 7, 12, 7); fillRectangle(4, 7, 4, 5)
    }
    val fumetto = daFigura(Figure.fumetto())
    val uovo = daFigura(Figure.uovo())
    val moneta = daFigura(Figure.moneta())

    private val icone = mutableMapOf<String, Texture?>()

    /** L'icona di un oggetto dello zaino o dei negozi (vedi Figure.icona); null se non ce l'ha. */
    fun oggetto(id: String): Texture? = icone.getOrPut(id) { Figure.icona(id)?.let(::daFigura) }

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
    /** Il giocatore: cappellino, giacca rossa, jeans e zaino (vedi Figure). */
    val allenatore = daFigura(Figure.allenatore())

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

    /** Da un Pixmap di Trame a una Texture che si ripete in orizzontale (le bande dell'atlante restano in verticale). */
    private fun daTrama(p: Pixmap): Texture {
        val t = Texture(p)
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        t.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge)
        p.dispose()
        tutte += t
        return t
    }

    /** Atlanti di facciate e tetti (vedi Trame): per EDIFICIO una banda per variante. */
    private val facciate = Classe.entries.filter { it.edificio }.associateWith { daTrama(Trame.facciate(it)) }
    private val tetti = Classe.entries.filter { it.edificio }.associateWith { daTrama(Trame.tetti(it)) }

    fun facciata(c: Classe): Texture = facciate.getValue(c)
    fun tetto(c: Classe): Texture = tetti.getValue(c)

    /** Dentro gli edifici: la facciata dei muri e la loro cima (vedi Trame). */
    val muroInterno: Texture = daTrama(Trame.muroInterno())
    val cimaMuroInterno: Texture = daTrama(Trame.cimaMuroInterno())

    private val mobili = mutableMapOf<String, Texture>()

    /** Un mobile delle stanze (vedi Figure.mobile e Stanze). */
    fun mobile(tipo: String): Texture = mobili.getOrPut(tipo) { daFigura(Figure.mobile(tipo)) }

    /** Tre alberi diversi: tondo chiaro, tondo scuro e conifera. */
    val alberi: List<Texture> = Trame.alberi().map { p ->
        Texture(p).also { it.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest); p.dispose(); tutte += it }
    }

    // ---------------------------------------------------------------- arredo delle mappe (vedi Figure)

    val panchina = daFigura(Figure.panchina())
    val lampione = daFigura(Figure.lampione())
    val cestino = daFigura(Figure.cestino())
    val fontana = daFigura(Figure.fontana())
    val cespuglio = daFigura(Figure.cespuglio())
    val fiorellini = daFigura(Figure.fiorellini())
    val fioriera = daFigura(Figure.fioriera())
    val bici = daFigura(Figure.bici())
    val auto = listOf("d84a4a", "2f6fdb", "e8e8e8", "3a3a3a", "f2c12e", "2e9e5b").map { daFigura(Figure.auto(Trame.rgb(it))) }

    private val persone = mutableMapOf<String, Texture>()

    /** Lo sprite di una persona (allenatori, negozianti, passanti, amici): vedi Figure.aspetto. */
    fun persona(chi: String): Texture = persone.getOrPut(chi) { daFigura(Figure.persona(chi)) }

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
