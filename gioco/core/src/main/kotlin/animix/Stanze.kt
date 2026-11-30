package animix

/** Un mobile: dove sta (in caselle, il punto a terra) e che figura è (vedi Figure.mobile). */
class Mobile(val x: Float, val z: Float, val tipo: String)

/**
 * Pavimenti e mobili delle zone interne (case, scuole, galleria di Città Fiera).
 * Le stanze vengono dai file delle zone (sezione "stanze", vedi Zona.stanze): qui si decide solo
 * che pavimento hanno e dove stanno i mobili. Quasi tutti i mobili stanno contro il muro a nord,
 * così si vedono di fronte.
 */
object Stanze {
    private val cache = mutableMapOf<String, List<Mobile>>()

    /** I mobili di una zona interna (vuoto fuori). */
    fun mobili(zona: Zona): List<Mobile> = cache.getOrPut(zona.id) { if (zona.interno) arreda(zona) else emptyList() }

    /** Che tipo di interno è: le case, la galleria del centro commerciale o una scuola. */
    fun genere(zona: Zona) = when {
        zona.id.startsWith("casa") -> "casa"
        "galleria" in zona.id || "fiera" in zona.id -> "galleria"
        else -> "scuola"
    }

    /** Il pavimento di un tipo di stanza (vedi Trame.pavimento). */
    fun pavimento(tipo: String) = when (tipo) {
        "soggiorno", "biblioteca", "office", "salaprof" -> "parquet"
        "camera" -> "parquet_scuro"
        "cucina", "lab", "macchinette", "bar" -> "piastrelle"
        "bagni" -> "bagno"
        "ripostiglio", "archivio", "caldaie", "officina", "lift" -> "cemento"
        "negozio", "portineria" -> "negozio"
        "cinema", "aulamagna" -> "moquette"
        "aula", "disegno", "informatica" -> "linoleum"
        "palestra" -> "legno_palestra"
        else -> "marmo"                          // scale e il resto
    }

    /** Il tappeto del soggiorno: un rettangolo in mezzo alla stanza. */
    fun tappeto(s: Stanza, x: Int, z: Int): Boolean {
        if (s.tipo != "soggiorno") return false
        val l = s.x1 - s.x0 + 1
        val a = s.z1 - s.z0 + 1
        return x in (s.x0 + l / 4)..(s.x1 - l / 4) && z in (s.z0 + a / 3)..(s.z1 - a / 4)
    }

    private fun arreda(zona: Zona): List<Mobile> {
        val out = mutableListOf<Mobile>()
        val casa = genere(zona) == "casa"
        for (s in zona.stanze) {
            fun metti(x: Float, z: Float, tipo: String) {
                if (s.contiene(x.toInt(), z.toInt()) && zona.classe(x.toInt(), z.toInt())?.calpestabile == true) out += Mobile(x, z, tipo)
            }
            /** Una fila di mobili uguali, ogni [passo] caselle, da x0+[da] a x1-[a]. */
            fun fila(z: Float, tipo: String, passo: Float, da: Float = 1.4f, a: Float = 0.6f) {
                var x = s.x0 + da
                while (x < s.x1 + 1 - a) { metti(x, z, tipo); x += passo }
            }
            fun righe(tipo: String, passoX: Float, passoZ: Float, daZ: Float) {
                var z = s.z0 + daZ
                while (z < s.z1 + 0.8f) { fila(z, tipo, passoX); z += passoZ }
            }
            val l = (s.x1 - s.x0 + 1).toFloat()
            val a = (s.z1 - s.z0 + 1).toFloat()
            val cx = (s.x0 + s.x1 + 1) / 2f
            val nord = s.z0 + 0.9f
            val sud = s.z1 + 0.8f
            when (s.tipo) {
                "soggiorno" -> {
                    metti(s.x0 + l * 0.3f, nord, "divano"); metti(s.x0 + l * 0.62f, nord, "tv")
                    metti(s.x1 + 0.2f, nord, "libreria"); metti(s.x0 + 1f, nord, "pianta")
                    metti(cx, s.z0 + a * 0.55f, "tavolino"); metti(s.x1 + 0.3f, sud, "pianta")
                }
                "camera" -> {
                    metti(s.x0 + l * 0.3f, nord + 0.6f, "letto"); metti(s.x1 - 0.2f, nord, "armadio")
                    metti(s.x1 - 0.5f, sud, "scrivania"); metti(s.x0 + 1f, sud, "pianta")
                }
                "cucina" -> { metti(s.x0 + l * 0.35f, nord, "cucina"); metti(s.x1 + 0.3f, nord, "frigo"); metti(cx, s.z0 + a * 0.65f, "tavolo") }
                "bagni" -> if (casa) { metti(cx - 0.6f, nord + 0.3f, "vasca"); metti(s.x1 + 0.3f, s.z0 + a * 0.6f, "lavandino") }
                    else fila(nord, "lavandino", 1.6f)
                "ripostiglio", "archivio" -> { fila(nord, "scaffale", 2.8f); metti(s.x1 - 0.2f, sud, "scatole") }
                "negozio" -> {
                    fila(nord, "scaffale", 2.6f)
                    if (a >= 10) { var x = s.x0 + 2.6f; while (x < s.x1 - 1f) { metti(x, s.z0 + a * 0.5f, "scaffale"); x += 3.2f } }
                    metti(s.x1 - 0.8f, sud - 0.4f, "bancone")
                }
                "cinema", "aulamagna" -> {
                    metti(cx, nord + 0.2f, "schermo")
                    var z = s.z0 + 6f
                    while (z < sud) { fila(z, "poltrona", 1.3f, 2f, 1f); z += 2.2f }
                }
                "aula", "disegno" -> { metti(cx, nord + 0.1f, "lavagna"); metti(cx, s.z0 + 2.6f, "cattedra"); righe("banco", 2.2f, 2.4f, 4.6f) }
                "informatica" -> { metti(cx, nord + 0.1f, "lavagna"); righe("computer", 2.4f, 2.4f, 3.4f) }
                "lab" -> { fila(nord, "scaffale", 3.4f); righe("lab", 3.2f, 3f, 3.6f) }
                "palestra" -> {
                    fila(nord, "spalliera", 2.4f, 1.5f, 1f)
                    metti(s.x0 + 1f, s.z0 + a * 0.5f, "canestro"); metti(s.x1 + 0.8f, s.z0 + a * 0.5f, "canestro")
                    metti(cx, sud - 0.4f, "panca")
                }
                "biblioteca" -> { fila(nord, "libreria", 1.6f); metti(cx, s.z0 + a * 0.6f, "tavolo") }
                "office", "salaprof" -> { metti(cx, nord + 0.4f, "scrivania"); metti(s.x1 - 0.1f, nord, "armadio"); metti(s.x0 + 0.9f, sud, "pianta")
                    if (s.tipo == "salaprof") metti(cx, s.z0 + a * 0.65f, "tavolo") }
                "portineria" -> { metti(cx, s.z0 + a * 0.5f, "bancone"); metti(s.x1 - 0.1f, nord, "armadio") }
                "macchinette" -> fila(nord, "macchinetta", 1.4f)
                "bar" -> { metti(s.x0 + l * 0.3f, nord + 0.2f, "bancone"); righe("tavolo", 3.4f, 3f, 4f) }
                "officina" -> { fila(nord, "banco_lavoro", 3f); metti(s.x1 - 0.2f, sud, "scaffale") }
                "caldaie" -> fila(nord, "caldaia", 2.2f)
            }
        }
        // corridoi: armadietti a scuola, panchine in galleria, piante in casa, contro il muro a nord ogni tanto
        val g = genere(zona)
        val passo = if (g == "scuola") 3 else 9
        for (z in 1 until zona.alto) for (x in 1 until zona.largo - 1) {
            if (zona.classe(x, z) != Classe.PIAZZA || zona.classe(x, z - 1) != Classe.MURO || !zona.aperta(x, z)) continue
            if (zona.stanza(x, z) != null || Math.floorMod(x * 7 + z * 3, passo) != 0) continue
            // non davanti a una porta: ai lati ci deve essere muro anche sopra
            if (zona.classe(x - 1, z - 1) != Classe.MURO || zona.classe(x + 1, z - 1) != Classe.MURO) continue
            out += Mobile(x + 0.5f, z + 0.35f, when (g) { "scuola" -> "armadietti"; "galleria" -> "panchina"; else -> "pianta" })
        }
        return out
    }
}
