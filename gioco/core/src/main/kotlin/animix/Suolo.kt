package animix

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.VertexAttributes.Usage
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute
import com.badlogic.gdx.graphics.g3d.decals.Decal
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.utils.Disposable

/**
 * Un pezzo di zona (32×32 caselle) pronto da disegnare: il suolo è un'immagine con gli stessi colori del PNG,
 * gli edifici sono alzati in 2.5D, alberi ed erba alta sono figure piatte. Si costruisce solo vicino al giocatore.
 */
class Pezzo(val modello: Model, val istanza: ModelInstance, private val texture: Texture, val figure: List<Decal>,
            /** Gli aloni dei lampioni: si vedono solo di notte. */
            val luci: List<Decal> = emptyList()) : Disposable {
    override fun dispose() {
        modello.dispose()
        texture.dispose()
    }
}

object Suolo {
    const val LATO = 32
    private const val PX = 8
    private val NOTTE = Color(40 / 255f, 60 / 255f, 140 / 255f, 1f)
    private val CIUFFO = Color.valueOf("2f6e27")
    private val STACCIONATA = Color.valueOf("6d4c2f")

    /** Una casella dove si potrebbe camminare ma che è chiusa: lì si mette la staccionata. */
    private fun chiusoCamminabile(zona: Zona, x: Int, z: Int) =
        zona.classe(x, z)?.calpestabile == true && !zona.aperta(x, z)

    private fun caso(x: Int, z: Int, k: Int = 0): Int {
        var h = x * 73856093 xor z * 19349663 xor k * 83492791
        h = h xor (h ushr 13)
        h *= 0x5bd1e995
        return h xor (h ushr 15)
    }

    private fun frazione(x: Int, z: Int, k: Int) = ((caso(x, z, k) ushr 8) and 0xffff) / 65535f

    /** L'immagine del suolo di un pezzo: ogni casella col colore della sua classe, come nel PNG. */
    private fun immagine(zona: Zona, x0: Int, z0: Int): Pixmap {
        val p = Pixmap(LATO * PX, LATO * PX, Pixmap.Format.RGB888)
        val c = Color()
        for (tz in 0 until LATO) for (tx in 0 until LATO) {
            val gx = x0 + tx
            val gz = z0 + tz
            val classe = zona.classe(gx, gz)
            val px = tx * PX
            val py = tz * PX
            if (classe == null) { p.setColor(0.18f, 0.2f, 0.17f, 1f); p.fillRectangle(px, py, PX, PX); continue }
            val r = (frazione(gx, gz, 1) - 0.5f) * 8f / 255f
            c.set(classe.colore).add(r, r, r, 0f)
            if (classe == Classe.COLLE && frazione(gx, gz, 2) < 0.16f) c.set(Color.valueOf("3f7a35"))
            if (zona.notturna(gx, gz)) c.lerp(NOTTE, 0.235f)
            c.a = 1f
            if (!zona.aperta(gx, gz)) {
                // fuori dalla parte esplorabile: scuro, senza dettagli
                val grigio = (c.r + c.g + c.b) / 3f
                c.set(grigio, grigio, grigio, 1f).lerp(classe.colore, 0.35f).mul(0.42f, 0.42f, 0.42f, 1f)
                c.a = 1f
                p.setColor(c)
                p.fillRectangle(px, py, PX, PX)
                continue
            }
            p.setColor(c)
            p.fillRectangle(px, py, PX, PX)
            // staccionata dove la parte aperta confina con quella chiusa
            p.setColor(STACCIONATA)
            if (chiusoCamminabile(zona, gx, gz - 1)) { p.drawLine(px, py, px + PX - 1, py); if (gx % 2 == 0) p.drawLine(px + 1, py, px + 1, py + 2) }
            if (chiusoCamminabile(zona, gx, gz + 1)) { p.drawLine(px, py + PX - 1, px + PX - 1, py + PX - 1); if (gx % 2 == 0) p.drawLine(px + 1, py + PX - 3, px + 1, py + PX - 1) }
            if (chiusoCamminabile(zona, gx - 1, gz)) p.drawLine(px, py, px, py + PX - 1)
            if (chiusoCamminabile(zona, gx + 1, gz)) p.drawLine(px + PX - 1, py, px + PX - 1, py + PX - 1)
            val scuro = Color(c).mul(0.86f, 0.86f, 0.86f, 1f)
            val chiaro = Color(c).lerp(Color.WHITE, 0.18f)
            when (classe) {
                Classe.ERBA_ALTA -> {
                    p.setColor(CIUFFO)
                    p.drawLine(px + 2, py + 3, px + 2, py + 7)
                    p.drawLine(px + 5, py + 2, px + 5, py + 6)
                }
                Classe.BOSCO, Classe.ALBERI -> {
                    p.setColor(scuro); p.fillCircle(px + 4, py + 4, 2)
                }
                Classe.ACQUA -> if (frazione(gx, gz, 3) < 0.4f) { p.setColor(chiaro); p.drawLine(px + 1, py + 3, px + 4, py + 3) }
                Classe.BINARI -> {
                    p.setColor(Color.valueOf("4a3a2c")); p.drawLine(px, py + 2, px + 7, py + 2); p.drawLine(px, py + 6, px + 7, py + 6)
                    p.setColor(Color.valueOf("b0b0b0")); p.drawLine(px + 2, py, px + 2, py + 7); p.drawLine(px + 5, py, px + 5, py + 7)
                }
                Classe.PIAZZA, Classe.PARCHEGGIO -> { p.setColor(scuro); p.drawLine(px, py + 7, px + 7, py + 7); p.drawLine(px + 7, py, px + 7, py + 7) }
                Classe.COLTIVATO -> { p.setColor(scuro); p.drawLine(px, py + 2, px + 7, py + 2); p.drawLine(px, py + 5, px + 7, py + 5) }
                Classe.CAMPO -> if ((gx + gz) % 2 == 0) { p.setColor(chiaro); p.fillRectangle(px, py, PX, PX / 2) }
                Classe.VERDE -> if (frazione(gx, gz, 4) < 0.25f) { p.setColor(chiaro); p.drawPixel(px + 3, py + 4) }
                else -> {}
            }
        }
        return p
    }

    private fun materiale(t: Texture, colore: ColorAttribute? = null) =
        Material(TextureAttribute.createDiffuse(t), IntAttribute.createCullFace(GL20.GL_NONE)).apply { if (colore != null) set(colore) }

    fun costruisci(zona: Zona, cx: Int, cz: Int, g: Grafica): Pezzo {
        val x0 = cx * LATO
        val z0 = cz * LATO
        val w = minOf(LATO, zona.largo - x0)
        val h = minOf(LATO, zona.alto - z0)
        val pix = immagine(zona, x0, z0)
        val tex = Texture(pix)
        pix.dispose()
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)

        val attr = (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong()
        val mb = ModelBuilder()
        mb.begin()
        val suolo = mb.part("suolo", GL20.GL_TRIANGLES, attr, materiale(tex))
        suolo.setUVRange(0f, 0f, w / LATO.toFloat(), h / LATO.toFloat())
        val fx0 = x0.toFloat()
        val fz0 = z0.toFloat()
        suolo.rect(fx0, 0f, fz0 + h, fx0 + w, 0f, fz0 + h, fx0 + w, 0f, fz0, fx0, 0f, fz0, 0f, 1f, 0f)

        // edifici: tetti e muri a strisce, per usare pochi vertici.
        // Quelli lontani dalla parte aperta sono più scuri, come il suolo chiuso.
        val luce = BooleanArray(w * h)
        for (z in z0 until z0 + h) for (x in x0 until x0 + w) {
            var vicino = false
            for (dz in -3..3) { for (dx in -3..3) if (zona.aperta(x + dx, z + dz)) { vicino = true; break }; if (vicino) break }
            luce[(z - z0) * w + (x - x0)] = vicino
        }
        fun acceso(x: Int, z: Int) = x in x0 until x0 + w && z in z0 until z0 + h && luce[(z - z0) * w + (x - x0)]
        fun alto(x: Int, z: Int) = zona.classe(x, z)?.altezza ?: 0f
        for (classe in Classe.entries.filter { it.edificio }) for (illuminato in listOf(true, false)) {
            val a = classe.altezza
            val scuro = if (illuminato) null else ColorAttribute.createDiffuse(0.42f, 0.42f, 0.42f, 1f)
            val tetto = mb.part("tetto_${classe}_$illuminato", GL20.GL_TRIANGLES, attr, materiale(g.tetto(classe), scuro))
            val muri = mb.part("muri_${classe}_$illuminato", GL20.GL_TRIANGLES, attr, materiale(g.facciata(classe), scuro))
            fun mio(x: Int, z: Int) = zona.classe(x, z) == classe && acceso(x, z) == illuminato
            for (z in z0 until z0 + h) {
                var x = x0
                while (x < x0 + w) {
                    if (!mio(x, z)) { x++; continue }
                    var fine = x
                    while (fine + 1 < x0 + w && mio(fine + 1, z)) fine++
                    val l = (fine - x + 1).toFloat()
                    tetto.setUVRange(0f, 0f, l, 1f)
                    tetto.rect(x.toFloat(), a, z + 1f, fine + 1f, a, z + 1f, fine + 1f, a, z.toFloat(), x.toFloat(), a, z.toFloat(), 0f, 1f, 0f)
                    x = fine + 1
                }
                // facciate verso sud (quelle che si vedono di più)
                x = x0
                while (x < x0 + w) {
                    if (!mio(x, z) || alto(x, z + 1) >= a) { x++; continue }
                    var fine = x
                    while (fine + 1 < x0 + w && mio(fine + 1, z) && alto(fine + 1, z + 1) < a) fine++
                    val l = (fine - x + 1).toFloat()
                    muri.setUVRange(0f, 0f, l, a)
                    muri.rect(x.toFloat(), 0f, z + 1f, fine + 1f, 0f, z + 1f, fine + 1f, a, z + 1f, x.toFloat(), a, z + 1f, 0f, 0f, 1f)
                    x = fine + 1
                }
            }
            // facciate verso est e ovest
            for (x in x0 until x0 + w) for (lato in listOf(1, -1)) {
                var z = z0
                while (z < z0 + h) {
                    if (!mio(x, z) || alto(x + lato, z) >= a) { z++; continue }
                    var fine = z
                    while (fine + 1 < z0 + h && mio(x, fine + 1) && alto(x + lato, fine + 1) < a) fine++
                    val l = (fine - z + 1).toFloat()
                    val px = if (lato > 0) x + 1f else x.toFloat()
                    muri.setUVRange(0f, 0f, l, a)
                    muri.rect(px, 0f, fine + 1f, px, 0f, z.toFloat(), px, a, z.toFloat(), px, a, fine + 1f, lato.toFloat(), 0f, 0f)
                    z = fine + 1
                }
            }
        }
        val modello = mb.end()

        // alberi, ciuffi d'erba e canne; nelle parti aperte anche l'arredo: panchine, lampioni, fontane, auto...
        val figure = mutableListOf<Decal>()
        val luci = mutableListOf<Decal>()
        for (z in z0 until z0 + h) for (x in x0 until x0 + w) {
            val classe = zona.classe(x, z) ?: continue
            // fuori dalla parte aperta solo gli alberi del bordo, per non riempire la scena
            if (!zona.aperta(x, z) && (classe != Classe.ALBERI && classe != Classe.BOSCO ||
                    !(zona.aperta(x + 1, z) || zona.aperta(x - 1, z) || zona.aperta(x, z + 1) || zona.aperta(x, z - 1)))) continue
            val f = frazione(x, z, 7)
            val ox = x + 0.25f + frazione(x, z, 8) * 0.5f
            val oz = z + 0.25f + frazione(x, z, 9) * 0.5f
            when {
                (classe == Classe.ALBERI && f < 0.45f) || (classe == Classe.BOSCO && f < 0.3f) || (classe == Classe.COLLE && f < 0.12f) ->
                    figure += Decal.newDecal(1.5f, 2.25f, TextureRegion(g.albero), true).apply { setPosition(ox, 1.0f, oz) }
                classe == Classe.ERBA_ALTA && f < 0.5f ->
                    figure += Decal.newDecal(0.5f, 0.5f, TextureRegion(g.ciuffo), true).apply { setPosition(ox, 0.22f, oz) }
                classe.calpestabile && f < 0.35f && (zona.classe(x + 1, z) == Classe.ACQUA || zona.classe(x - 1, z) == Classe.ACQUA ||
                    zona.classe(x, z + 1) == Classe.ACQUA || zona.classe(x, z - 1) == Classe.ACQUA) ->
                    figure += Decal.newDecal(0.4f, 0.6f, TextureRegion(g.canna), true).apply { setPosition(ox, 0.28f, oz) }
                else -> if (zona.aperta(x, z) && !zona.interno) arredo(zona, g, classe, x, z, f, figure, luci)   // dentro gli edifici niente lampioni e fontane
            }
        }
        return Pezzo(modello, ModelInstance(modello), tex, figure, luci)
    }

    private fun decal(t: Texture, w: Float, h: Float, x: Float, z: Float, y: Float) =
        Decal.newDecal(w, h, TextureRegion(t), true).apply { setPosition(x, y, z) }

    private fun vicinoA(zona: Zona, x: Int, z: Int, vararg classi: Classe) =
        listOf(x + 1 to z, x - 1 to z, x to z + 1, x to z - 1).any { (a, b) -> zona.classe(a, b) in classi }

    /** L'arredo di una casella aperta: dipende da cos'è e da cosa c'è attorno. Solo figure, non bloccano. */
    private fun arredo(zona: Zona, g: Grafica, classe: Classe, x: Int, z: Int, f: Float,
                       figure: MutableList<Decal>, luci: MutableList<Decal>) {
        val cx = x + 0.5f
        val cz = z + 0.5f
        val k = frazione(x, z, 11)
        fun lampione() {
            figure += decal(g.lampione, 0.3f, 1.6f, cx, cz, 0.8f)
            luci += decal(g.cerchio, 1.6f, 1.6f, cx, cz + 0.05f, 1.45f).apply { setColor(1f, 0.85f, 0.45f, 0.35f) }
        }
        when (classe) {
            Classe.VERDE -> when {
                f < 0.05f -> figure += decal(g.cespuglio, 0.8f, 0.55f, cx, cz, 0.27f)
                f < 0.09f -> figure += decal(g.fiorellini, 0.4f, 0.3f, cx, cz, 0.15f)
            }
            Classe.SENTIERO -> if (vicinoA(zona, x, z, Classe.VERDE, Classe.ERBA_ALTA, Classe.BOSCO)) when {
                f < 0.05f -> figure += decal(g.panchina, 0.9f, 0.55f, cx, cz, 0.27f)
                f < 0.075f -> lampione()
                f < 0.09f -> figure += decal(g.cestino, 0.3f, 0.4f, cx, cz, 0.2f)
            }
            Classe.STRADA, Classe.VIALE ->
                if (f < 0.025f && vicinoA(zona, x, z, Classe.PIAZZA, Classe.TERRENO, Classe.CORTILE, Classe.VERDE, Classe.SENTIERO)) lampione()
            Classe.PIAZZA -> when {
                f < 0.004f && listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).all { (dx, dz) -> zona.classe(x + dx, z + dz) == Classe.PIAZZA } ->
                    figure += decal(g.fontana, 1.6f, 1.05f, cx, cz, 0.52f)
                f < 0.02f -> figure += decal(g.fioriera, 0.55f, 0.5f, cx, cz, 0.25f)
                f < 0.035f -> figure += decal(g.panchina, 0.9f, 0.55f, cx, cz, 0.27f)
                f < 0.05f -> figure += decal(g.cestino, 0.3f, 0.4f, cx, cz, 0.2f)
                f < 0.065f -> lampione()
                f < 0.075f -> figure += decal(g.bici, 0.7f, 0.45f, cx, cz, 0.22f)
            }
            Classe.PARCHEGGIO -> when {
                f < 0.16f -> figure += decal(g.auto[(k * g.auto.size).toInt().coerceAtMost(g.auto.size - 1)], 1.3f, 0.72f, cx, cz, 0.36f)
                f < 0.18f -> lampione()
            }
            Classe.CORTILE, Classe.TERRENO -> when {
                f < 0.01f -> figure += decal(g.bici, 0.7f, 0.45f, cx, cz, 0.22f)
                f < 0.02f -> figure += decal(g.fioriera, 0.55f, 0.5f, cx, cz, 0.25f)
            }
            else -> {}
        }
    }

    /** La cartina piccola: un pixel per casella, con i colori del PNG. */
    fun cartina(zona: Zona): Texture {
        val p = Pixmap(zona.largo, zona.alto, Pixmap.Format.RGB888)
        val c = Color()
        for (z in 0 until zona.alto) for (x in 0 until zona.largo) {
            c.set(zona.classe(x, z)!!.colore)
            if (zona.notturna(x, z)) c.lerp(NOTTE, 0.235f)
            if (!zona.aperta(x, z)) c.mul(0.4f, 0.4f, 0.4f, 1f)
            p.setColor(c)
            p.drawPixel(x, z)
        }
        val t = Texture(p)
        p.dispose()
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        return t
    }
}
