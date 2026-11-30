package animix

import animix.regole.Allenatore
import animix.regole.Catalogo
import animix.regole.Personaggi
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color

/**
 * Le classi di casella delle mappe PNG (stesso ordine e stessi colori di strumenti/mappa_udine.py).
 * [altezza] > 0 = edificio in 2.5D, che non si attraversa.
 */
enum class Classe(hex: String, val calpestabile: Boolean = true, val altezza: Float = 0f) {
    TERRENO("cbc3b1"), VERDE("8cc56a"), BOSCO("4f8f3f"), CAMPO("c98b5a"), PARCHEGGIO("a7a7a2"), PIAZZA("e8d9b5"),
    ACQUA("4f9fd1", false), VIALE("6e6e6e"), STRADA("8c8c8a"), SENTIERO("d8c497"), SCALE("b09f7f"),
    EDIFICIO("b8644f", false, 1.6f), CHIESA("d6c3a0", false, 2.2f), CASTELLO("eadcbc", false, 2.4f), MURO("5c5247", false, 0.6f),
    ALBERI("3d7c33"), CORTILE("cbc3b1"), ERBA_ALTA("4c9a3c"), COLLE("7da35c"), BINARI("6b5d50"), ABITATO("c9ab9c"), COLTIVATO("d8cd8c");

    val colore: Color = Color.valueOf(hex)
    val edificio get() = altezza > 0f
}

/** PORTA: entra in un'altra zona (dentro una scuola, una casa, il centro commerciale, o su per le scale).
 *  In [Cosa.extra] c'è "zona;x;z": dove si arriva. */
enum class GenereCosa { ALLENATORE, PALESTRA, NEGOZIO, PERSONA, CHEST, FERMATA, TRENO, CASA, PORTA }

/** Qualcosa sulla mappa: un NPC, una palestra, una chest, una fermata, una casa. Viene dai segnalini dei PNG. */
/**
 * Una stanza di un interno: [tipo] come nelle piante (aula, bagni, cucina, camera, soggiorno, negozio, cinema, bar, lab,
 * palestra, biblioteca, stairs...), il nome e il pavimento in caselle, bordi compresi (i muri sono appena fuori).
 */
class Stanza(val tipo: String, val nome: String, val x0: Int, val z0: Int, val x1: Int, val z1: Int) {
    fun contiene(x: Int, z: Int) = x in x0..x1 && z in z0..z1
}

class Cosa(
    val genere: GenereCosa,
    val id: String,
    val x: Int,
    val z: Int,
    val extra: String = "",
    val nome: String = "",
    val testo: String = "",
) {
    /** Il nome corto, per l'etichetta: "Bepi" da "Bepi, negozio di animali". */
    val breve get() = nome.substringBefore(",").ifEmpty { id }
}

/**
 * Una zona del mondo: è una mappa PNG del vault, casella per casella (esportata da strumenti/zone_png.py).
 * Si cammina solo sulle caselle della mappa che non sono edifici, muri o acqua.
 * Ogni zona sa dove sta davvero (latitudine e longitudine), così si passa da una mappa all'altra nel punto giusto.
 */
class Zona(
    val id: String,
    val nome: String,
    val citta: String,
    /** Metri per casella. */
    val tm: Double,
    val largo: Int,
    val alto: Int,
    private val geo: DoubleArray,
    val png: String,
    val pngP: Int,
    val pngOx: Int,
    val pngOy: Int,
    private val postoErba: String,
    private val postoColle: String,
    private val postoUrbano: String,
    private val classi: ByteArray,
    private val notte: BooleanArray,
    /** Le caselle esplorabili: il resto della mappa è chiuso (vedi strumenti/zone_aperte.py). */
    private val aperte: BooleanArray,
    val cose: List<Cosa>,
    /** Una zona interna (una scuola, una casa, il centro commerciale): non sta sulla mappa della città. */
    val interno: Boolean = false,
    /** Da una zona interna, dove si esce dal bordo: "zona;x;z". */
    val uscita: String = "",
    /** Le stanze di una zona interna (vuoto fuori). */
    val stanze: List<Stanza> = emptyList(),
) {
    /** La stanza della casella, o null (corridoio, cortile, fuori). */
    fun stanza(x: Int, z: Int): Stanza? = stanze.firstOrNull { it.contiene(x, z) }

    fun classe(x: Int, z: Int): Classe? = if (x in 0 until largo && z in 0 until alto) Classe.entries[classi[z * largo + x].toInt()] else null
    fun notturna(x: Int, z: Int) = x in 0 until largo && z in 0 until alto && notte[z * largo + x]
    fun aperta(x: Int, z: Int) = x in 0 until largo && z in 0 until alto && aperte[z * largo + x]

    /** Quante caselle si possono esplorare: serve a decidere quanti passanti mettere. */
    val quanteAperte: Int by lazy { aperte.count { it } }

    /**
     * Per ogni casella di edificio, una variante da 0 a [VARIANTI]-1 per tetto e facciata (vedi Trame).
     * Un edificio piccolo ha una variante sola; i blocchi grandi (case attaccate) cambiano ogni 6 caselle,
     * come le case vere una accanto all'altra.
     */
    private val varianti: ByteArray by lazy {
        val v = ByteArray(largo * alto)
        val visto = BooleanArray(largo * alto)
        val coda = IntArray(largo * alto)
        for (i in 0 until largo * alto) {
            if (visto[i] || !Classe.entries[classi[i].toInt()].edificio) continue
            var testa = 0
            var fine = 0
            coda[fine++] = i
            visto[i] = true
            while (testa < fine) {
                val k = coda[testa++]
                val x = k % largo
                val z = k / largo
                for ((dx, dz) in VICINI4) {
                    val nx = x + dx
                    val nz = z + dz
                    if (nx !in 0 until largo || nz !in 0 until alto) continue
                    val n = nz * largo + nx
                    if (!visto[n] && classi[n] == classi[i]) { visto[n] = true; coda[fine++] = n }
                }
            }
            for (j in 0 until fine) {
                val k = coda[j]
                val seme = if (fine <= 90) i else i * 31 + (k % largo) / 6 * 7919 + (k / largo) / 6 * 104729
                v[k] = Math.floorMod((seme * -0x61c88647) ushr 7, VARIANTI).toByte()
            }
        }
        v
    }

    fun variante(x: Int, z: Int): Int = if (x in 0 until largo && z in 0 until alto) varianti[z * largo + x].toInt() else 0
    fun calpestabile(x: Int, z: Int) = classe(x, z)?.calpestabile == true && aperte[z * largo + x]

    fun cosaIn(x: Int, z: Int): Cosa? = cose.firstOrNull { it.x == x && it.z == z }

    private fun rivaVicina(x: Int, z: Int): Boolean {
        for (dz in -1..1) for (dx in -1..1) if (classe(x + dx, z + dz) == Classe.ACQUA) return true
        return false
    }

    /** Dove si incontrano animali su questa casella e con che probabilità a ogni passo. */
    fun incontro(x: Int, z: Int, diNotte: Boolean): Pair<String, Float>? {
        val c = classe(x, z) ?: return null
        // dentro gli edifici niente animali, tranne nel verde (per esempio il parco della scuola)
        if (interno && c != Classe.ERBA_ALTA && c != Classe.VERDE && c != Classe.BOSCO) return null
        // probabilità basse: si deve poter camminare senza un animale a ogni passo
        return when {
            c == Classe.ERBA_ALTA -> postoErba to 0.03f
            c == Classe.COLLE -> postoColle to 0.025f
            rivaVicina(x, z) -> "Piscina" to 0.02f
            c == Classe.BOSCO -> postoErba to 0.012f
            c == Classe.COLTIVATO -> "Pasian di Prato" to 0.012f
            diNotte && notturna(x, z) -> postoUrbano to 0.015f
            c == Classe.STRADA || c == Classe.VIALE -> "Strade" to 0.003f
            c == Classe.PIAZZA || c == Classe.PARCHEGGIO || c == Classe.CORTILE || c == Classe.ABITATO -> postoUrbano to 0.004f
            c == Classe.VERDE -> postoErba to 0.004f
            else -> null
        }
    }

    // ---------------------------------------------------------------- dove sta davvero

    /** Latitudine e longitudine di un punto della zona (in caselle). */
    fun latlon(x: Float, z: Float): Pair<Double, Double> {
        val mx = geo[4] + x * tm
        val my = geo[5] + z * tm
        return (geo[0] - my / geo[3]) to (geo[1] + mx / geo[2])
    }

    /** Da latitudine e longitudine alle caselle di questa zona. */
    fun daLatlon(lat: Double, lon: Double): Pair<Float, Float> {
        val mx = (lon - geo[1]) * geo[2]
        val my = (geo[0] - lat) * geo[3]
        return ((mx - geo[4]) / tm).toFloat() to ((my - geo[5]) / tm).toFloat()
    }

    fun contiene(lat: Double, lon: Double, margine: Float = 0f): Boolean {
        val (x, z) = daLatlon(lat, lon)
        return x >= margine && z >= margine && x < largo - margine && z < alto - margine
    }

    /** La casella calpestabile più vicina a (x, z). */
    fun liberaVicina(x: Int, z: Int, raggio: Int = 60): Pair<Int, Int>? {
        val sx = x.coerceIn(0, largo - 1)
        val sz = z.coerceIn(0, alto - 1)
        if (calpestabile(sx, sz)) return sx to sz
        for (r in 1..raggio) {
            for (d in -r..r) {
                for ((cx, cz) in listOf(sx + d to sz - r, sx + d to sz + r, sx - r to sz + d, sx + r to sz + d)) {
                    if (calpestabile(cx, cz)) return cx to cz
                }
            }
        }
        return null
    }

    /** Una casella calpestabile accanto a una cosa, per parlarci. */
    fun accanto(c: Cosa): Pair<Int, Int> =
        listOf(0 to 1, 1 to 0, -1 to 0, 0 to -1, 1 to 1, -1 to 1).map { (dx, dz) -> (c.x + dx) to (c.z + dz) }
            .firstOrNull { calpestabile(it.first, it.second) } ?: liberaVicina(c.x, c.z) ?: (c.x to c.z)

    /** Percorso più breve (8 direzioni, senza tagliare gli angoli degli edifici), senza la partenza. */
    fun percorso(da: Pair<Int, Int>, a: Pair<Int, Int>, massimo: Int = 120_000): List<Pair<Int, Int>> {
        if (!calpestabile(a.first, a.second) || da == a) return emptyList()
        val prima = HashMap<Int, Int>()
        val coda = ArrayDeque<Int>()
        val inizio = da.second * largo + da.first
        val fine = a.second * largo + a.first
        coda.addLast(inizio)
        prima[inizio] = inizio
        while (coda.isNotEmpty() && prima.size < massimo) {
            val c = coda.removeFirst()
            if (c == fine) break
            val cx = c % largo
            val cz = c / largo
            for ((dx, dz) in VICINI8) {
                val nx = cx + dx
                val nz = cz + dz
                if (!calpestabile(nx, nz)) continue
                if (dx != 0 && dz != 0 && (!calpestabile(cx + dx, cz) || !calpestabile(cx, cz + dz))) continue
                val n = nz * largo + nx
                if (n !in prima) { prima[n] = c; coda.addLast(n) }
            }
        }
        if (fine !in prima) return emptyList()
        val strada = mutableListOf(fine)
        while (strada.last() != inizio) strada += prima.getValue(strada.last())
        return strada.reversed().drop(1).map { (it % largo) to (it / largo) }
    }

    companion object {
        val VICINI8 = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, 1 to -1, -1 to 1, -1 to -1)
        private val VICINI4 = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        /** Quante varianti di tetto e facciata ha un edificio. */
        const val VARIANTI = 6

        val tutte: Map<String, Zona> by lazy {
            Gdx.files.internal("zone/elenco.txt").readString("UTF-8").lines().map { it.trim() }.filter { it.isNotEmpty() }
                .associateWith { carica(it) }
        }

        fun esiste(id: String) = id in tutte
        fun da(id: String): Zona = tutte[id] ?: tutte.getValue("udine-centro")

        /** La zona più dettagliata (casella più piccola) che contiene il punto, nella stessa città. */
        fun piuFine(lat: Double, lon: Double, citta: String, esclusa: String? = null, margine: Float = 2f): Zona? =
            tutte.values.filter { !it.interno && it.citta == citta && it.id != esclusa && it.contiene(lat, lon, margine) }.minByOrNull { it.tm }

        private fun carica(id: String): Zona {
            val righe = Gdx.files.internal("zone/$id.txt").readString("UTF-8").lines()
            val testa = mutableMapOf<String, String>()
            var i = 0
            while (righe[i] != "griglia") {
                val r = righe[i]
                val k = r.indexOf('=')
                if (k > 0) testa[r.substring(0, k)] = r.substring(k + 1)
                i++
            }
            i++
            val largo = testa.getValue("largo").toInt()
            val alto = testa.getValue("alto").toInt()
            val classi = ByteArray(largo * alto)
            val notte = BooleanArray(largo * alto)
            for (z in 0 until alto) {
                val r = righe[i + z]
                var x = 0
                var n = 0
                for (ch in r) {
                    if (ch.isDigit()) { n = n * 10 + (ch - '0'); continue }
                    val volte = if (n == 0) 1 else n
                    val classe = (ch.lowercaseChar() - 'a').toByte()
                    val buia = ch.isUpperCase()
                    repeat(volte) {
                        if (x < largo) { classi[z * largo + x] = classe; notte[z * largo + x] = buia }
                        x++
                    }
                    n = 0
                }
            }
            i += alto
            // le caselle aperte: "#" aperta, "." chiusa (se manca la sezione, tutto aperto)
            val aperte = BooleanArray(largo * alto) { true }
            while (i < righe.size && righe[i] != "aperte" && righe[i] != "cose") i++
            if (i < righe.size && righe[i] == "aperte") {
                i++
                for (z in 0 until alto) {
                    var x = 0
                    var n = 0
                    for (ch in righe[i + z]) {
                        if (ch.isDigit()) { n = n * 10 + (ch - '0'); continue }
                        val volte = if (n == 0) 1 else n
                        val v = ch == '#'
                        repeat(volte) { if (x < largo) aperte[z * largo + x] = v; x++ }
                        n = 0
                    }
                }
                i += alto
            }
            while (i < righe.size && righe[i] != "cose") i++
            val inizioStanze = righe.indexOf("stanze").let { if (it < 0) righe.size else it }
            val stanze = righe.drop(inizioStanze + 1).filter { it.isNotBlank() }.mapNotNull { riga ->
                val p = riga.split('|')
                runCatching { Stanza(p[0], p.getOrElse(5) { p[0] }, p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt()) }.getOrNull()
            }
            val cose = righe.subList(minOf(i + 1, inizioStanze), inizioStanze).filter { it.isNotBlank() }.mapNotNull { riga ->
                val p = riga.split('|')
                runCatching {
                    Cosa(GenereCosa.valueOf(p[0]), p[1], p[2].toInt(), p[3].toInt(), p.getOrElse(4) { "" }, p.getOrElse(5) { "" }, p.getOrElse(6) { "" })
                }.getOrNull()
            }
            // allenatori nuovi delle mappe (per esempio Denis e Sara): specie e livelli dalla descrizione
            for (c in cose) if (c.genere == GenereCosa.ALLENATORE && !Personaggi.esiste(c.id)) {
                val (specie, livelli) = c.extra.split(';').let { (it.getOrNull(0) ?: "") to (it.getOrNull(1) ?: "") }
                val nomiSpecie = specie.split(',').map { it.trim() }.filter { n -> Catalogo.specie.any { it.nome == n } }
                val (da, a) = livelli.split('-').mapNotNull { it.trim().toIntOrNull() }.let { (it.getOrNull(0) ?: 5) to (it.getOrNull(1) ?: 10) }
                if (nomiSpecie.isNotEmpty()) Personaggi.registra(Allenatore(c.id, c.breve, c.nome.substringAfter(", ", ""),
                    id, nomiSpecie, da..maxOf(da, a), "Ciao! Facciamo una lotta?"))
            }
            val g = testa.getValue("geo").split(',').map { it.toDouble() }.toDoubleArray()
            return Zona(id, testa["nome"] ?: id, testa["citta"] ?: "Udine", testa.getValue("tm").toDouble(), largo, alto, g,
                testa["png"] ?: "$id.png", testa["pngP"]?.toInt() ?: 4, testa["pngOx"]?.toInt() ?: 20, testa["pngOy"]?.toInt() ?: 84,
                testa["erba"] ?: "Parchi", testa["colle"] ?: "Castello", testa["urbano"] ?: "Centro", classi, notte, aperte,
                cose.filter { c -> c.genere != GenereCosa.ALLENATORE || Personaggi.esiste(c.id) },
                interno = testa["interno"] == "1", uscita = testa["uscita"] ?: "", stanze = stanze)
        }
    }
}
