package animix.regole

import kotlin.random.Random

/** Tutti gli animali e gli attacchi del gioco, presi da Dati.kt (generato dal vault). */
object Catalogo {
    val attacchi: Map<String, Attacco> = ATTACCHI_GENERATI.associateBy { it.nome }
    val specie: List<Specie> = SPECIE_GENERATE
    private val perNome = specie.associateBy { it.nome }
    private val forte: Map<Tipo, Tipo> = FORTE_GENERATO

    fun specie(nome: String): Specie = perNome[nome] ?: error("Specie sconosciuta: $nome")
    fun attacco(nome: String): Attacco = attacchi[nome] ?: error("Attacco sconosciuto: $nome")

    /** Il tipo contro cui [tipo] fa più danno. */
    fun forteContro(tipo: Tipo): Tipo = forte.getValue(tipo)

    fun moltiplicatoreTipo(attacco: Tipo, difesa: Tipo): Double = when {
        forte[attacco] == difesa -> Regole.TIPO_FORTE
        forte[difesa] == attacco -> Regole.TIPO_DEBOLE
        else -> 1.0
    }

    /** I 7 animali tra cui scegliere il primo (vedi Npc, la vicina di casa). */
    val primiAnimali = listOf("Rana verde", "Coniglio selvatico", "Gatto randagio", "Passero",
        "Coccinella", "Riccio", "Lucertola muraiola").map { specie(it) }

    private fun parti(s: Specie) = s.dove.split(",").map { it.trim().lowercase() }

    /** Specie che vivono in un posto, secondo la colonna "Dove" dell'Elenco animali. */
    fun specieDi(posto: String): List<Specie> =
        specie.filter { s -> parti(s).any { it.startsWith(posto.lowercase()) } }

    /** Chi si può incontrare in un posto: quelli del posto più quelli che stanno ovunque; "di notte" solo dalle 20 alle 6. */
    fun disponibili(posto: String, notte: Boolean): List<Specie> = specie.filter { s ->
        val p = parti(s)
        (p.any { it.startsWith(posto.lowercase()) } || "ovunque" in p) && (notte || "di notte" !in p)
    }

    /**
     * Sceglie un selvatico. Ogni rarità ha la sua probabilità (Tabelle/Probabilità), divisa tra le specie del posto.
     * [molRari] = crocchette e ciotola, [tipoRari] = abilità del livello 20, [avvistato] = il raro di Nonno Pieri.
     */
    fun incontro(
        posto: String, mediaSquadra: Int, caso: Random, notte: Boolean = false,
        molRari: Double = 1.0, tipoRari: Tipo? = null, avvistato: String? = null,
    ): Esemplare? {
        val pool = disponibili(posto, notte)
        if (pool.isEmpty()) return null
        val quanti = pool.groupingBy { it.rarita }.eachCount()
        val pesi = pool.map { s ->
            var w = Regole.INCONTRI.getValue(s.rarita) / quanti.getValue(s.rarita)
            if (s.rarita >= Rarita.RARO) {
                w *= molRari
                if (s.tipo == tipoRari) w *= 1.05
            }
            if (s.nome == avvistato) w *= 10
            w
        }
        var x = caso.nextDouble() * pesi.sum()
        var scelta = pool.last()
        for ((k, s) in pool.withIndex()) {
            x -= pesi[k]
            if (x <= 0) { scelta = s; break }
        }
        return Esemplare(scelta, Regole.livelloSelvatico(scelta.rarita, mediaSquadra, caso))
    }

    /** Il raro di oggi di Nonno Pieri: una specie rara (o epica) che vive in un posto del gioco. */
    fun avvistamento(giorno: Long): Specie {
        val candidati = specie.filter { (it.rarita == Rarita.RARO || it.rarita == Rarita.EPICO) && parti(it).any { p ->
            POSTI.any { p.startsWith(it.lowercase()) } } }
        return candidati[Random(giorno * 101 + 7).nextInt(candidati.size)]
    }

    /** I posti dove si incontrano animali, come nella colonna "Dove". */
    val POSTI = listOf("Parchi", "Pasian di Prato", "Piscina", "Gorizia", "Castello", "Città Fiera", "Centro",
        "Parco di Gorizia", "Case", "Stazioni", "Strade")

    /** Il primo posto della specie, per dire dove cercarla. */
    fun postoDi(s: Specie): String = parti(s).firstNotNullOfOrNull { p -> POSTI.firstOrNull { p.startsWith(it.lowercase()) } } ?: "Parchi"
}
