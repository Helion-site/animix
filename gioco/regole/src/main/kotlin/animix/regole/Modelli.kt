package animix.regole

/** I 7 tipi, in cerchio: ognuno è forte contro quello dopo (vedi Elenco animali). */
enum class Tipo(val nome: String) {
    ACQUA("Acqua"), ERBA("Erba"), URBANO("Urbano"), VOLANTE("Volante"),
    INSETTO("Insetto"), NOTTURNO("Notturno"), MONTAGNA("Montagna");
}

enum class Rarita(val nome: String, val moltiplicatoreXp: Int) {
    COMUNE("Comune", 1), NON_COMUNE("Non comune", 2), RARO("Raro", 4),
    EPICO("Epico", 8), LEGGENDARIO("Leggendario", 16), MITICO("Mitico", 32);
}

enum class Ruolo(val nome: String) {
    BASE("Base"), PREPARA("Prepara"), SUPPORTO("Supporto"), COLPO("Colpo"), FIRMA("Firma"), UNICA("Firma unica");

    val eFirma get() = this == FIRMA || this == UNICA
}

/** Segni negativi, messi sull'avversario. */
enum class Segno(val nome: String) {
    BAGNATO("Bagnato"), IMPIGLIATO("Impigliato"), SPAVENTATO("Spaventato"),
    STORDITO("Stordito"), ACCECATO("Accecato"), AVVELENATO("Avvelenato");
}

/** Segni positivi, su di sé. */
enum class Positivo(val nome: String) {
    GUSCIO("Guscio"), CARICO("Carico"), NASCOSTO("Nascosto");
}

/** Cosa fa un attacco oltre al danno. Riscritto dalla colonna Effetto della nota Attacchi. */
data class Effetto(
    val segni: List<Pair<Segno, Int>> = emptyList(),
    val pos: Set<Positivo> = emptySet(),
    val combo: Segno? = null,
    val primo: Boolean = false,
    val ignora: Set<Positivo> = emptySet(),
    val cura: Double = 0.0,
    val curaTurni: Pair<Double, Int>? = null,
    val risucchio: Double = 0.0,
    val rinculo: Double = 0.0,
    val fiato: Int = 0,
    val ruba: Int = 0,
    val togliPos: Boolean = false,
    val forzaCambio: Boolean = false,
    val richiamo: Boolean = false,
    val letargo: Boolean = false,
    val prepara: Boolean = false,
    val pulisci: Boolean = false,
    val viaImpigliato: Boolean = false,
    val sottoMeta: Boolean = false,
    val seImpigliato: Boolean = false,
    val perDose: Int = 0,
    val imita: Boolean = false,
    val ribalta: Boolean = false,
    val sonar: Boolean = false,
    val aculei: Boolean = false,
    val caricoPrima: Boolean = false,
    val nonManca: Boolean = false,
    val fiatoSeKo: Int = 0,
)

data class Attacco(
    val nome: String,
    val tipo: Tipo,
    val ruolo: Ruolo,
    val fiato: Int,
    /** null = speciale (Imitazione), 0 = nessun danno */
    val potenza: Int?,
    val effetto: Effetto,
    val qte: String?,
    val descrizione: String,
)

/** Una specie di animale, come nelle Schede animali. Le statistiche sono i valori base. */
data class Specie(
    val num: Int,
    val nome: String,
    val tipo: Tipo,
    val rarita: Rarita,
    val ruolo: String,
    val vita: Int,
    val att: Int,
    val dif: Int,
    val vel: Int,
    val attacchi: List<String>,
    val dove: String,
)
