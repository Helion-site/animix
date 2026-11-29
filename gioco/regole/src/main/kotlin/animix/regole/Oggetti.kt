package animix.regole

import kotlin.random.Random

enum class Categoria(val nome: String) {
    CIBO("Cibo"), CURA("Cure"), INCONTRI("Incontri"), POTENZIAMENTO("Potenziamenti");
}

/** Un oggetto del negozio (Tabelle/Prezzi). [id] non cambia mai: è quello che finisce nel salvataggio. */
data class Oggetto(
    val id: String,
    val nome: String,
    val prezzo: Int,
    val categoria: Categoria,
    /** false = si compra una volta sola e resta per sempre (🔒) */
    val consumabile: Boolean,
    val descrizione: String,
    val tipo: Tipo? = null,
)

object Oggetti {
    /** Il cibo che vuole ogni tipo (Elenco animali). */
    val CIBO_DEL_TIPO = linkedMapOf(
        Tipo.ERBA to "Frutta e verdura", Tipo.ACQUA to "Mangime per pesci", Tipo.MONTAGNA to "Erbe di montagna",
        Tipo.NOTTURNO to "Topolini", Tipo.URBANO to "Avanzi", Tipo.VOLANTE to "Becchime", Tipo.INSETTO to "Nettare",
    )

    val tutti: List<Oggetto> = buildList {
        add(Oggetto("crocchette", "Crocchette", 8, Categoria.CIBO, true, "Per 10 minuti i rari appaiono il 50% più spesso"))
        for ((t, n) in CIBO_DEL_TIPO) add(Oggetto("cibo_${t.name}", n, 15, Categoria.CIBO, true,
            "+50% energia a un difensore, +100% se è di tipo ${t.nome}", t))
        add(Oggetto("miele", "Miele", 15, Categoria.CIBO, true, "Per 24 ore i tuoi difensori si stancano la metà"))
        add(Oggetto("snack", "Snack premium", 20, Categoria.CIBO, true, "+100% energia a un difensore di qualsiasi tipo"))
        add(Oggetto("brodo", "Brodo caldo", 10, Categoria.CURA, true, "Cura il 25% dei PV"))
        add(Oggetto("sciroppo", "Sciroppo", 20, Categoria.CURA, true, "Toglie i segni negativi in lotta"))
        add(Oggetto("kit", "Kit di pronto soccorso", 30, Categoria.CURA, true, "Cura il 60% dei PV"))
        add(Oggetto("ciotola", "Ciotola piena", 60, Categoria.INCONTRI, true, "Per 1 ora, nella zona dove la lasci, rari ×3"))
        add(Oggetto("fischietto", "Fischietto", 100, Categoria.INCONTRI, true, "Per 30 minuti il doppio degli incontri"))
        add(Oggetto("integratore", "Integratore proteico", 40, Categoria.POTENZIAMENTO, true, "+50% esperienza per 3 lotte"))
        add(Oggetto("pettorina", "Pettorina rinforzata", 80, Categoria.POTENZIAMENTO, true, "+10% Difesa a un animale, per sempre"))
        add(Oggetto("zaino", "Zaino più grande", 100, Categoria.POTENZIAMENTO, false, "Lo zaino passa da 30 a 60 oggetti"))
        add(Oggetto("lampada", "Lampada riscaldante", 150, Categoria.POTENZIAMENTO, false, "Le uova si aprono in metà tempo"))
        add(Oggetto("cuccia", "Cuccia più grande", 150, Categoria.POTENZIAMENTO, false, "A casa si guarisce in 4 ore invece di 8"))
        add(Oggetto("voliera", "Voliera", 200, Categoria.POTENZIAMENTO, false, "+20 esperienza al giorno agli animali a casa, fino al livello 25"))
        add(Oggetto("libro", "Libro delle abilità", 500, Categoria.POTENZIAMENTO, true, "Cambia il tipo di un'abilità"))
    }
    private val perId = tutti.associateBy { it.id }

    fun da(id: String): Oggetto = perId[id] ?: error("Oggetto sconosciuto: $id")
    fun cibo(t: Tipo) = da("cibo_${t.name}")

    /** Negozio di animali (Bepi a Udine, Mirela a Gorizia): cibo, cure, incontri e potenziamenti. */
    val negozioAnimali = tutti.filter { it.id !in setOf("lampada", "libro") }
    /** Catine, l'allevatrice: lampada (le uova le vende a parte). */
    val negozioCatine = listOf(da("lampada"))
    /** Ines, la bibliotecaria del Copernico. */
    val negozioInes = listOf(da("libro"))

    /** Oggetto base delle chest: uno a caso, 20% ciascuno. */
    fun oggettoBase(caso: Random): String = when (caso.nextInt(5)) {
        0 -> "crocchette"
        1 -> "cibo_" + Tipo.entries.random(caso).name
        2 -> "miele"
        3 -> "brodo"
        else -> "sciroppo"
    }
}

/** Pull, uova e chest (Tabelle/Probabilità). */
object Fortuna {
    const val PREZZO_PULL = 50
    const val PREZZO_10_PULL = 480
    const val PREZZO_UOVO = 300

    val PULL = linkedMapOf(
        Rarita.COMUNE to 76.0, Rarita.NON_COMUNE to 20.0, Rarita.RARO to 3.0,
        Rarita.EPICO to 0.7, Rarita.LEGGENDARIO to 0.25, Rarita.MITICO to 0.05,
    )
    val UOVO_NEGOZIO = linkedMapOf(Rarita.NON_COMUNE to 84.4, Rarita.RARO to 12.7, Rarita.EPICO to 2.9)
    val UOVO_CHEST = linkedMapOf(Rarita.COMUNE to 70.0, Rarita.NON_COMUNE to 25.0, Rarita.RARO to 5.0)

    /** Giorni per aprire un uovo; con la lampada la metà. */
    fun giorniUovo(r: Rarita) = when (r) {
        Rarita.COMUNE -> 1.0
        Rarita.NON_COMUNE -> 2.0
        Rarita.RARO -> 3.0
        else -> 5.0
    }

    fun rarita(tabella: Map<Rarita, Double>, caso: Random): Rarita {
        var x = caso.nextDouble() * tabella.values.sum()
        for ((r, p) in tabella) { x -= p; if (x <= 0) return r }
        return tabella.keys.last()
    }

    fun specieA(r: Rarita, caso: Random): Specie = Catalogo.specie.filter { it.rarita == r }.random(caso)

    fun pull(caso: Random): Specie = specieA(rarita(PULL, caso), caso)

    enum class Chest(val nome: String, val coin: IntRange, val oggetto: Double, val uovo: Boolean) {
        PICCOLA("Chest piccola", 5..10, 0.10, false),
        MEDIA("Chest media", 15..20, 0.15, false),
        GRANDE("Chest grande", 40..50, 0.0, true),
    }
}
