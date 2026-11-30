package animix

/** Che stanza è: decide il pavimento e i mobili. */
enum class TipoStanza { SOGGIORNO, CAMERA, CUCINA, BAGNO, RIPOSTIGLIO, NEGOZIO, CINEMA, AULA, PALESTRA, UFFICIO }

/** Una stanza di una zona interna: le caselle di cortile chiuse dai muri. Il riquadro è in caselle, estremi compresi. */
class Stanza(val tipo: TipoStanza, val x0: Int, val z0: Int, val x1: Int, val z1: Int, val area: Int) {
    val largo get() = x1 - x0 + 1
    val alto get() = z1 - z0 + 1
    val cx get() = (x0 + x1 + 1) / 2f
    /** Il tappeto del soggiorno: un rettangolo in mezzo alla stanza. */
    fun tappeto(x: Int, z: Int) = tipo == TipoStanza.SOGGIORNO &&
        x in (x0 + largo / 4)..(x1 - largo / 4) && z in (z0 + alto / 3)..(z1 - alto / 4)
}

/** Un mobile: dove sta (in caselle, il punto a terra) e che figura è (vedi Figure.mobile). */
class Mobile(val x: Float, val z: Float, val tipo: String)

/**
 * Le stanze e i mobili delle zone interne (case, scuole, galleria di Città Fiera).
 * Le stanze sono le caselle di cortile collegate tra loro: le porte e i corridoi sono di piazza, quindi le separano.
 * Il tipo si capisce dalla zona e dalla grandezza: tutte le case hanno la stessa pianta, e ordinate per grandezza
 * le stanze sono sempre soggiorno, cucina, camera, bagno e ripostiglio (vedi strumenti/interni.py).
 */
class Stanze private constructor(private val largo: Int, private val quale: IntArray, val elenco: List<Stanza>, val mobili: List<Mobile>) {
    fun di(x: Int, z: Int): Stanza? = if (x in 0 until largo && z >= 0 && z * largo + x < quale.size)
        quale[z * largo + x].let { if (it >= 0) elenco[it] else null } else null

    companion object {
        private val cache = mutableMapOf<String, Stanze>()

        fun di(zona: Zona): Stanze = cache.getOrPut(zona.id) { calcola(zona) }

        /** Che tipo di interno è: le case, la galleria del centro commerciale o una scuola. */
        fun genere(zona: Zona) = when {
            zona.id.startsWith("casa") -> "casa"
            "galleria" in zona.id || "fiera" in zona.id -> "galleria"
            else -> "scuola"
        }

        private fun calcola(zona: Zona): Stanze {
            val w = zona.largo
            val h = zona.alto
            val quale = IntArray(w * h) { -1 }
            if (!zona.interno) return Stanze(w, quale, emptyList(), emptyList())
            // le stanze: caselle di cortile collegate (4 vicini)
            class Grezza(val celle: IntArray)
            val grezze = mutableListOf<Grezza>()
            val coda = IntArray(w * h)
            for (i in 0 until w * h) {
                if (quale[i] != -1 || zona.classe(i % w, i / w) != Classe.CORTILE) continue
                var testa = 0
                var fine = 0
                coda[fine++] = i
                quale[i] = -2
                while (testa < fine) {
                    val k = coda[testa++]
                    val x = k % w
                    val z = k / w
                    for ((dx, dz) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                        val nx = x + dx
                        val nz = z + dz
                        if (nx !in 0 until w || nz !in 0 until h) continue
                        val n = nz * w + nx
                        if (quale[n] == -1 && zona.classe(nx, nz) == Classe.CORTILE) { quale[n] = -2; coda[fine++] = n }
                    }
                }
                grezze += Grezza(coda.copyOf(fine))
            }
            // il tipo di ogni stanza
            val genere = genere(zona)
            val perGrandezza = grezze.indices.sortedByDescending { grezze[it].celle.size }
            val tipi = arrayOfNulls<TipoStanza>(grezze.size)
            perGrandezza.forEachIndexed { rango, i ->
                val area = grezze[i].celle.size
                tipi[i] = when (genere) {
                    "casa" -> listOf(TipoStanza.SOGGIORNO, TipoStanza.CUCINA, TipoStanza.CAMERA, TipoStanza.BAGNO, TipoStanza.RIPOSTIGLIO)
                        .getOrElse(rango) { TipoStanza.UFFICIO }
                    "galleria" -> if (rango == 0) TipoStanza.CINEMA else TipoStanza.NEGOZIO
                    else -> when {
                        area >= 300 -> TipoStanza.PALESTRA
                        area >= 60 -> TipoStanza.AULA
                        area >= 48 -> TipoStanza.UFFICIO
                        else -> TipoStanza.BAGNO
                    }
                }
            }
            val elenco = grezze.mapIndexed { i, g ->
                for (k in g.celle) quale[k] = i
                val xs = g.celle.map { it % w }
                val zs = g.celle.map { it / w }
                Stanza(tipi[i]!!, xs.min(), zs.min(), xs.max(), zs.max(), g.celle.size)
            }
            for (k in quale.indices) if (quale[k] == -2) quale[k] = -1
            val st = Stanze(w, quale, elenco, emptyList())
            return Stanze(w, quale, elenco, arreda(zona, st, genere))
        }

        /** Dove mettere i mobili: quasi tutti contro il muro a nord, così si vedono di fronte. */
        private fun arreda(zona: Zona, st: Stanze, genere: String): List<Mobile> {
            val out = mutableListOf<Mobile>()
            for (s in st.elenco) {
                fun dentro(x: Float, z: Float) = st.di(x.toInt(), z.toInt()) === s
                fun metti(x: Float, z: Float, tipo: String) { if (dentro(x, z)) out += Mobile(x, z, tipo) }
                val nord = s.z0 + 0.9f
                val l = s.largo.toFloat()
                when (s.tipo) {
                    TipoStanza.SOGGIORNO -> {
                        metti(s.x0 + l * 0.3f, nord, "divano"); metti(s.x0 + l * 0.62f, nord, "tv")
                        metti(s.x1 - 0.8f, nord, "libreria"); metti(s.x0 + 1f, nord, "pianta")
                        metti(s.cx, s.z0 + s.alto * 0.55f, "tavolino"); metti(s.x1 - 1f, s.z1 - 0.2f, "pianta")
                    }
                    TipoStanza.CAMERA -> {
                        metti(s.x0 + l * 0.3f, nord + 0.6f, "letto"); metti(s.x1 - 1.2f, nord, "armadio")
                        metti(s.x1 - 1.5f, s.z1 - 0.3f, "scrivania"); metti(s.x0 + 1f, s.z1 - 0.2f, "pianta")
                    }
                    TipoStanza.CUCINA -> {
                        metti(s.x0 + l * 0.35f, nord, "cucina"); metti(s.x1 - 1f, nord, "frigo")
                        metti(s.cx, s.z0 + s.alto * 0.65f, "tavolo")
                    }
                    TipoStanza.BAGNO -> { metti(s.cx - 0.6f, nord + 0.3f, "vasca"); metti(s.x1 - 0.8f, s.z0 + s.alto * 0.6f, "lavandino") }
                    TipoStanza.RIPOSTIGLIO -> { metti(s.x0 + 1.4f, nord, "scaffale"); metti(s.x1 - 1.2f, s.z1 - 0.6f, "scatole") }
                    TipoStanza.NEGOZIO -> {
                        var x = s.x0 + 1.4f
                        while (x < s.x1 - 0.6f) { metti(x, nord, "scaffale"); x += 2.6f }
                        if (s.alto >= 10) { x = s.x0 + 2.6f; while (x < s.x1 - 2f) { metti(x, s.z0 + s.alto * 0.5f, "scaffale"); x += 3.2f } }
                        metti(s.x1 - 1.8f, s.z1 - 0.6f, "bancone")
                    }
                    TipoStanza.CINEMA -> {
                        metti(s.cx, nord + 0.2f, "schermo")
                        var z = s.z0 + 6f
                        while (z < s.z1) { var x = s.x0 + 2f; while (x < s.x1 - 1f) { metti(x, z, "poltrona"); x += 1.3f }; z += 2.2f }
                    }
                    TipoStanza.AULA -> {
                        metti(s.cx, nord + 0.1f, "lavagna"); metti(s.cx, s.z0 + 2.6f, "cattedra")
                        var z = s.z0 + 4.6f
                        while (z < s.z1 - 0.2f) { var x = s.x0 + 1.4f; while (x < s.x1 - 0.4f) { metti(x, z, "banco"); x += 2.2f }; z += 2.4f }
                    }
                    TipoStanza.PALESTRA -> {
                        var x = s.x0 + 1.5f
                        while (x < s.x1 - 1f) { metti(x, nord, "spalliera"); x += 2.4f }
                        metti(s.x0 + 1f, s.z0 + s.alto * 0.5f, "canestro"); metti(s.x1 - 0.2f, s.z0 + s.alto * 0.5f, "canestro")
                        metti(s.cx, s.z1 - 0.4f, "panca")
                    }
                    TipoStanza.UFFICIO -> { metti(s.cx, nord + 0.4f, "scrivania"); metti(s.x1 - 0.9f, nord, "armadio"); metti(s.x0 + 0.9f, s.z1 - 0.2f, "pianta") }
                }
            }
            // corridoi: armadietti a scuola, piante altrove, contro il muro a nord ogni tanto
            val passo = if (genere == "scuola") 3 else 9
            for (z in 1 until zona.alto) for (x in 0 until zona.largo) {
                if (zona.classe(x, z) != Classe.PIAZZA || zona.classe(x, z - 1) != Classe.MURO || !zona.aperta(x, z)) continue
                if (Math.floorMod(x * 7 + z * 3, passo) != 0) continue
                // non davanti a una porta: ai lati ci deve essere muro anche sopra
                if (zona.classe(x - 1, z - 1) != Classe.MURO || zona.classe(x + 1, z - 1) != Classe.MURO) continue
                out += Mobile(x + 0.5f, z + 0.35f, if (genere == "scuola") "armadietti" else if (genere == "galleria") "panchina" else "pianta")
            }
            return out
        }
    }
}
