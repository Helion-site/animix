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
    private const val PX = Trame.T
    private val NOTTE = Color(40 / 255f, 60 / 255f, 140 / 255f, 1f)
    private val NOTTE_RGB = Trame.rgb(40, 60, 140)
    private val STACCIONATA = Trame.rgb("6d4c2f")
    private val PALO = Trame.rgb("4a321e")
    private val CORDOLO = Trame.rgb("d6d2c8")
    private val STRADE = setOf(Classe.STRADA, Classe.VIALE)
    private val PEDONALI = setOf(Classe.SENTIERO, Classe.PIAZZA, Classe.TERRENO, Classe.CORTILE, Classe.VERDE, Classe.ERBA_ALTA,
        Classe.ABITATO, Classe.SCALE, Classe.ALBERI, Classe.BOSCO, Classe.COLLE, Classe.COLTIVATO, Classe.CAMPO)
    private val VERDI = setOf(Classe.VERDE, Classe.ERBA_ALTA, Classe.BOSCO, Classe.COLLE, Classe.ALBERI)
    /** I quattro lati: nord, sud, ovest, est (dx, dz). */
    private val LATI = listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)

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

    /** Il pixel k-esimo (lungo il lato) della riga [prof] contata dal lato dato, dentro una tessera. */
    private inline fun sulLato(lato: Int, k: Int, prof: Int, fai: (Int, Int) -> Unit) = when (lato) {
        0 -> fai(k, prof)
        1 -> fai(k, PX - 1 - prof)
        2 -> fai(prof, k)
        else -> fai(PX - 1 - prof, k)
    }

    /** I dettagli che dipendono dalle caselle vicine: cordoli, bordi del prato, rive, binari, ombre dei muri. */
    private fun dettagli(zona: Zona, classe: Classe, gx: Int, gz: Int, t: Trame.Tessera) {
        if (classe == Classe.BINARI) {
            val b = { dx: Int, dz: Int -> zona.classe(gx + dx, gz + dz) == Classe.BINARI }
            val oriz = b(-1, 0) || b(1, 0) || !(b(0, -1) || b(0, 1))
            // in un fascio di binari (binari anche sopra e sotto) una rotaia ogni due righe, come i binari veri
            val fascio = oriz && b(0, -1) && b(0, 1)
            if (!fascio || Math.floorMod(gz, 2) == 0) Trame.rotaie(t, oriz)
        }
        for ((i, d) in LATI.withIndex()) {
            val n = zona.classe(gx + d.first, gz + d.second) ?: continue
            when {
                classe in STRADE && n in PEDONALI -> for (k in 0 until PX) {
                    sulLato(i, k, 0) { x, y -> t[x, y] = CORDOLO }
                    sulLato(i, k, 1) { x, y -> t[x, y] = Trame.per(t[x, y], 0.78f) }
                }
                classe in VERDI && n !in VERDI && n != Classe.ACQUA -> for (k in 0 until PX)
                    sulLato(i, k, 0) { x, y -> t[x, y] = Trame.per(t[x, y], 0.78f) }
                classe != Classe.ACQUA && n == Classe.ACQUA && !classe.edificio -> for (k in 0 until PX) {
                    sulLato(i, k, 0) { x, y -> t[x, y] = Trame.misto(t[x, y], RIVA_BAGNATA, 0.55f) }
                    sulLato(i, k, 1) { x, y -> t[x, y] = Trame.per(t[x, y], 0.86f) }
                }
                classe == Classe.CAMPO && n != Classe.CAMPO -> for (k in 0 until PX)
                    sulLato(i, k, 1) { x, y -> t[x, y] = Trame.rgb("f2f0e6") }
            }
            // ombra morbida per terra ai piedi dei muri
            if (classe.calpestabile && n.edificio) {
                val f = floatArrayOf(0.64f, 0.76f, 0.87f, 0.95f)
                for (prof in f.indices) for (k in 0 until PX) sulLato(i, k, prof) { x, y -> t[x, y] = Trame.per(t[x, y], f[prof]) }
            }
        }
    }

    /** Il pavimento dentro gli edifici: dipende dal tipo di stanza (vedi Stanze). Null fuori dagli edifici. */
    private fun pavimentoInterno(zona: Zona, classe: Classe, stanza: Stanza?, gx: Int, gz: Int): Trame.Tessera? {
        if (!zona.interno || !classe.calpestabile) return null
        val nome = when {
            stanza != null && Stanze.tappeto(stanza, gx, gz) -> "tappeto"
            stanza != null -> Stanze.pavimento(stanza.tipo)
            classe == Classe.PIAZZA -> if (Stanze.genere(zona) == "casa") "cotto" else "marmo"
            else -> return null
        }
        return Trame.pavimento(nome, gx, gz)
    }

    /** Il bordo chiaro del tappeto dove finisce. */
    private fun bordoTappeto(s: Stanza, gx: Int, gz: Int, t: Trame.Tessera) {
        val bordo = Trame.rgb("e8d4a8")
        for ((i, d) in LATI.withIndex()) {
            if (Stanze.tappeto(s, gx + d.first, gz + d.second)) continue
            for (k in 0 until PX) { sulLato(i, k, 0) { x, y -> t[x, y] = Trame.rgb("6a2a24") }; sulLato(i, k, 1) { x, y -> t[x, y] = bordo } }
        }
    }

    private val ACQUA_BASSA = Trame.rgb("62b5e2")
    private val ACQUA_MEDIA = Trame.rgb("3a8fcc")
    private val ACQUA_FONDA = Trame.rgb("27629f")
    private val RIFLESSO = Trame.rgb("c4eafa")
    private val SCHIUMA = Trame.rgb("eef9fd")
    private val RIVA_BAGNATA = Trame.rgb("4f5a48")

    /** Quanto è fonda l'acqua: 0 accanto alla riva, 1 da 4 caselle in là. Fuori dall'acqua 0. */
    private fun profondita(zona: Zona, gx: Int, gz: Int): Float {
        if (zona.classe(gx, gz) != Classe.ACQUA) return 0f
        for (r in 1..3) {
            for (d in -r..r) {
                for ((x, z) in arrayOf(gx + d to gz - r, gx + d to gz + r, gx - r to gz + d, gx + r to gz + d)) {
                    val c = zona.classe(x, z)
                    if (c != null && c != Classe.ACQUA) return (r - 1) / 3f
                }
            }
        }
        return 1f
    }

    /**
     * L'acqua vicina alla parte aperta si disegna come acqua vera, non grigia come le parti chiuse:
     * un canale stretto solo se tocca la parte aperta (2 caselle), un fiume largo fino a 8 caselle.
     */
    private fun acquaVista(zona: Zona, gx: Int, gz: Int): Boolean {
        val r = if (profondita(zona, gx, gz) > 0f) 8 else 2
        for (dz in -r..r) for (dx in -r..r) if (zona.aperta(gx + dx, gz + dz)) return true
        return false
    }

    /**
     * L'acqua, pixel per pixel: più chiara vicino alla riva e più blu in mezzo (sfumata tra le caselle),
     * increspature ondulate a chiazze, qualche luccichio e la schiuma lungo le rive.
     * Il disegno dipende dalla posizione nel mondo, così continua da una casella all'altra senza ripetersi.
     */
    private fun acqua(zona: Zona, gx: Int, gz: Int, t: Trame.Tessera, prof: (Int, Int) -> Float) {
        for (y in 0 until PX) for (x in 0 until PX) {
            val u = gx + (x + 0.5f) / PX - 0.5f
            val v = gz + (y + 0.5f) / PX - 0.5f
            val ix = kotlin.math.floor(u).toInt()
            val iz = kotlin.math.floor(v).toInt()
            val fx = u - ix
            val fz = v - iz
            val d = (prof(ix, iz) * (1 - fx) + prof(ix + 1, iz) * fx) * (1 - fz) +
                (prof(ix, iz + 1) * (1 - fx) + prof(ix + 1, iz + 1) * fx) * fz
            var c = if (d < 0.5f) Trame.misto(ACQUA_BASSA, ACQUA_MEDIA, d * 2) else Trame.misto(ACQUA_MEDIA, ACQUA_FONDA, (d - 0.5f) * 2)
            val px = gx * PX + x
            val py = gz * PX + y
            val fase = py / 5.5f + 1.3f * kotlin.math.sin(px / 8f) + 0.7f * kotlin.math.sin((px + 2 * py) / 21f)
            val banda = fase - kotlin.math.floor(fase)
            val chiazza = kotlin.math.sin(px / 12f + 1.9f * kotlin.math.sin(py / 10f)) + 0.6f * kotlin.math.sin((px - py) / 17f)
            if (chiazza > 0.45f) {
                if (banda < 0.13f) c = Trame.misto(c, RIFLESSO, 0.7f)
                else if (banda < 0.22f) c = Trame.per(c, 0.9f)
            }
            val h = caso(px, py, 5)
            if (Math.floorMod(h, 1000) < 3) c = SCHIUMA
            t[x, y] = Trame.piu(c, Math.floorMod(h ushr 10, 5) - 2)
        }
        // la schiuma dove l'acqua tocca la riva: continua da una casella all'altra, con qualche buco
        for ((i, dd) in LATI.withIndex()) {
            val n = zona.classe(gx + dd.first, gz + dd.second) ?: continue
            if (n == Classe.ACQUA) continue
            for (k in 0 until PX) {
                val lungo = if (i < 2) gx * PX + k else gz * PX + k
                val h = caso(lungo, if (i < 2) gz * 2 + i else gx * 2 + i - 2, 9)
                sulLato(i, k, 0) { x, y -> t[x, y] = if (Math.floorMod(h, 5) != 0) SCHIUMA else Trame.misto(t[x, y], RIFLESSO, 0.6f) }
                sulLato(i, k, 1) { x, y -> t[x, y] = Trame.misto(t[x, y], RIFLESSO, 0.45f) }
                if (Math.floorMod(h, 3) == 0) sulLato(i, k, 2) { x, y -> t[x, y] = Trame.misto(t[x, y], SCHIUMA, 0.35f) }
            }
        }
    }

    /** La staccionata dove la parte aperta confina con quella chiusa: due assi e un palo ogni 4 pixel. */
    private fun staccionata(zona: Zona, gx: Int, gz: Int, t: Trame.Tessera) {
        for ((i, d) in LATI.withIndex()) {
            if (!chiusoCamminabile(zona, gx + d.first, gz + d.second)) continue
            for (k in 0 until PX) {
                sulLato(i, k, 0) { x, y -> t[x, y] = STACCIONATA }
                sulLato(i, k, 2) { x, y -> t[x, y] = STACCIONATA }
                if (k % 4 == 1) for (prof in 0..3) sulLato(i, k, prof) { x, y -> t[x, y] = PALO }
            }
        }
    }

    /**
     * L'immagine del suolo di un pezzo: ogni casella con la sua tessera (vedi Trame) e i dettagli dei vicini.
     * I pixel si scrivono in un array e si copiano nel Pixmap in un colpo solo: pixel per pixel su Android è lento.
     */
    fun immagine(zona: Zona, x0: Int, z0: Int): Pixmap {
        val lato = LATO * PX
        val buf = ByteArray(lato * lato * 3)
        val t = Trame.Tessera()
        // profondità dell'acqua per le caselle del pezzo e quelle attorno (per sfumare da una casella all'altra)
        val m = LATO + 2
        val prof = FloatArray(m * m) { i -> profondita(zona, x0 - 1 + i % m, z0 - 1 + i / m) }
        val profDi = { x: Int, z: Int ->
            val i = (z - z0 + 1) * m + (x - x0 + 1)
            if (x - x0 + 1 in 0 until m && z - z0 + 1 in 0 until m) prof[i] else profondita(zona, x, z)
        }
        for (tz in 0 until LATO) for (tx in 0 until LATO) {
            val gx = x0 + tx
            val gz = z0 + tz
            val classe = zona.classe(gx, gz)
            if (classe == null) {
                t.px.fill(Trame.rgb("2e332b"))
            } else {
                val acqua = classe == Classe.ACQUA
                // dentro gli edifici il pavimento dipende dalla stanza (parquet, piastrelle, tappeto...)
                val stanza = if (zona.interno) zona.stanza(gx, gz) else null
                val pavimento = pavimentoInterno(zona, classe, stanza, gx, gz)
                when {
                    acqua -> acqua(zona, gx, gz, t, profDi)
                    pavimento != null -> pavimento.px.copyInto(t.px)
                    else -> Trame.tessera(classe, gx, gz).px.copyInto(t.px)
                }
                if (stanza != null && pavimento != null && Stanze.tappeto(stanza, gx, gz)) bordoTappeto(stanza, gx, gz, t)
                if (zona.aperta(gx, gz)) {
                    dettagli(zona, classe, gx, gz, t)
                    staccionata(zona, gx, gz, t)
                } else if (acqua && acquaVista(zona, gx, gz)) {
                    // l'acqua non si calpesta, ma vicino alla parte aperta si vede com'è
                } else {
                    // fuori dalla parte esplorabile: scuro e quasi grigio, si vede che lì non si va
                    for (k in t.px.indices) {
                        val c = t.px[k]
                        val grigio = (Trame.r(c) + Trame.g(c) + Trame.b(c)) / 3
                        t.px[k] = Trame.per(Trame.misto(Trame.rgb(grigio, grigio, grigio), c, 0.35f), 0.42f)
                    }
                }
                if (zona.notturna(gx, gz)) for (k in t.px.indices) t.px[k] = Trame.misto(t.px[k], NOTTE_RGB, 0.235f)
            }
            for (y in 0 until PX) {
                var o = ((tz * PX + y) * lato + tx * PX) * 3
                for (x in 0 until PX) {
                    val c = t.px[y * PX + x]
                    buf[o] = (c shr 16).toByte(); buf[o + 1] = (c shr 8).toByte(); buf[o + 2] = c.toByte()
                    o += 3
                }
            }
        }
        val p = Pixmap(lato, lato, Pixmap.Format.RGB888)
        p.pixels.apply { position(0); put(buf); position(0) }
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
        // dentro gli edifici i muri sono più alti e intonacati, con la cima scura
        fun altezza(c: Classe) = if (zona.interno && c == Classe.MURO) Trame.ALTEZZA_MURO_INTERNO else c.altezza
        fun alto(x: Int, z: Int) = zona.classe(x, z)?.let(::altezza) ?: 0f
        for (classe in Classe.entries.filter { it.edificio }) for (illuminato in listOf(true, false)) {
            val dentro = zona.interno && classe == Classe.MURO
            val a = altezza(classe)
            val scuro = if (illuminato) null else ColorAttribute.createDiffuse(0.42f, 0.42f, 0.42f, 1f)
            // Attenzione: ModelBuilder mette i vertici sempre nell'ultima parte creata. Prima si fanno tutti i tetti,
            // poi si crea la parte dei muri e si fanno tutti i muri (prima i tetti finivano nella parte dei muri).
            val tetto = mb.part("tetto_${classe}_$illuminato", GL20.GL_TRIANGLES, attr,
                materiale(if (dentro) g.cimaMuroInterno else g.tetto(classe), scuro))
            // atlanti a bande: una banda per variante; mezzo pixel di margine per non prendere la banda vicina
            val bande = if (dentro) 1 else Trame.bande(classe)
            val hTetto = if (dentro) Trame.T.toFloat() else Trame.altezzaAtlanteTetti(classe).toFloat()
            val pxMuro = if (dentro) Trame.altezzaMuroInterno() else Trame.altezzaFacciata(classe)
            val hMuro = (if (dentro) Trame.altezzaAtlanteMuroInterno() else Trame.altezzaAtlanteFacciate(classe)).toFloat()
            val caselleMuro = if (dentro) 1f else (Trame.larghezzaFacciata(classe) / Trame.T).toFloat()
            fun banda(x: Int, z: Int) = if (bande > 1) zona.variante(x, z) else 0
            fun vTetto(k: Int) = (k * Trame.T + 0.5f) / hTetto to ((k + 1) * Trame.T - 0.5f) / hTetto
            fun vMuro(k: Int) = (k * pxMuro + 0.5f) / hMuro to ((k + 1) * pxMuro - 0.5f) / hMuro
            fun mio(x: Int, z: Int) = zona.classe(x, z) == classe && acceso(x, z) == illuminato
            for (z in z0 until z0 + h) {
                var x = x0
                while (x < x0 + w) {
                    if (!mio(x, z)) { x++; continue }
                    val k = banda(x, z)
                    var fine = x
                    while (fine + 1 < x0 + w && mio(fine + 1, z) && banda(fine + 1, z) == k) fine++
                    val l = (fine - x + 1).toFloat()
                    val (v1, v2) = vTetto(k)
                    tetto.setUVRange(0f, v1, l, v2)
                    tetto.rect(x.toFloat(), a, z + 1f, fine + 1f, a, z + 1f, fine + 1f, a, z.toFloat(), x.toFloat(), a, z.toFloat(), 0f, 1f, 0f)
                    x = fine + 1
                }
            }
            val muri = mb.part("muri_${classe}_$illuminato", GL20.GL_TRIANGLES, attr,
                materiale(if (dentro) g.muroInterno else g.facciata(classe), scuro))
            for (z in z0 until z0 + h) {
                // facciate verso sud (quelle che si vedono di più)
                var x = x0
                while (x < x0 + w) {
                    if (!mio(x, z) || alto(x, z + 1) >= a) { x++; continue }
                    val k = banda(x, z)
                    var fine = x
                    while (fine + 1 < x0 + w && mio(fine + 1, z) && alto(fine + 1, z + 1) < a && banda(fine + 1, z) == k) fine++
                    val l = (fine - x + 1).toFloat()
                    val (v1, v2) = vMuro(k)
                    // la u parte dalla x vera: le porte e le vetrine restano al loro posto da un pezzo all'altro
                    val u0 = Math.floorMod(x, caselleMuro.toInt()) / caselleMuro
                    muri.setUVRange(u0, v1, u0 + l / caselleMuro, v2)
                    muri.rect(x.toFloat(), 0f, z + 1f, fine + 1f, 0f, z + 1f, fine + 1f, a, z + 1f, x.toFloat(), a, z + 1f, 0f, 0f, 1f)
                    x = fine + 1
                }
            }
            // facciate verso est e ovest
            for (x in x0 until x0 + w) for (lato in listOf(1, -1)) {
                var z = z0
                while (z < z0 + h) {
                    if (!mio(x, z) || alto(x + lato, z) >= a) { z++; continue }
                    val k = banda(x, z)
                    var fine = z
                    while (fine + 1 < z0 + h && mio(x, fine + 1) && alto(x + lato, fine + 1) < a && banda(x, fine + 1) == k) fine++
                    val l = (fine - z + 1).toFloat()
                    val px = if (lato > 0) x + 1f else x.toFloat()
                    val (v1, v2) = vMuro(k)
                    muri.setUVRange(0f, v1, l / caselleMuro, v2)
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
                    figure += Decal.newDecal(1.5f, 2.25f, TextureRegion(g.alberi[(frazione(x, z, 12) * g.alberi.size).toInt()
                        .coerceAtMost(g.alberi.size - 1)]), true).apply { setPosition(ox, 1.0f, oz) }
                classe == Classe.ERBA_ALTA && f < 0.5f ->
                    figure += Decal.newDecal(0.5f, 0.5f, TextureRegion(g.ciuffo), true).apply { setPosition(ox, 0.22f, oz) }
                classe.calpestabile && f < 0.35f && (zona.classe(x + 1, z) == Classe.ACQUA || zona.classe(x - 1, z) == Classe.ACQUA ||
                    zona.classe(x, z + 1) == Classe.ACQUA || zona.classe(x, z - 1) == Classe.ACQUA) ->
                    figure += Decal.newDecal(0.4f, 0.6f, TextureRegion(g.canna), true).apply { setPosition(ox, 0.28f, oz) }
                else -> if (zona.aperta(x, z) && !zona.interno) arredo(zona, g, classe, x, z, f, figure, luci)   // dentro gli edifici niente lampioni e fontane
            }
        }
        // dentro gli edifici: i mobili delle stanze e dei corridoi (vedi Stanze)
        if (zona.interno) for (m in Stanze.mobili(zona)) {
            if (m.x < x0 || m.x >= x0 + w || m.z < z0 || m.z >= z0 + h) continue
            val (mw, mh, su) = Figure.misura(m.tipo)
            figure += decal(g.mobile(m.tipo), mw, mh, m.x, m.z, mh / 2f + su)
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
            if (!zona.aperta(x, z) && !(zona.classe(x, z) == Classe.ACQUA && acquaVista(zona, x, z))) c.mul(0.4f, 0.4f, 0.4f, 1f)
            p.setColor(c)
            p.drawPixel(x, z)
        }
        val t = Texture(p)
        p.dispose()
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        return t
    }
}
