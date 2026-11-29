package animix.regole

import kotlin.random.Random

/** Un allenatore guidato dal gioco: di strada, custode di una palestra o boss (nota Npc). */
data class Allenatore(
    val id: String,
    val nome: String,
    val chi: String,
    val zona: String,
    val animali: List<String>,
    val livelli: IntRange,
    val frase: String,
    /** Nane c'è solo di notte. */
    val notte: Boolean = false,
) {
    /** La sua squadra per una lotta: livelli a caso nel suo intervallo. */
    fun squadra(caso: Random) = animali.map { Esemplare(Catalogo.specie(it), caso.nextInt(livelli.first, livelli.last + 1)) }
}

enum class GenerePalestra { CASA, CUSTODE, BOSS }

data class DefPalestra(
    val id: String,
    val nome: String,
    val zona: String,
    val genere: GenerePalestra,
    /** Custode o boss che la tiene all'inizio. */
    val custode: Allenatore? = null,
    /** Per le palestre di casa: di chi è. */
    val casaDi: String? = null,
)

object Personaggi {
    /** I 7 giocatori e la zona dove abitano (nota Giocatori). */
    val GIOCATORI = linkedMapOf(
        "Silvy" to "parco-stazione", "Roma" to "pasian-di-prato", "Blaze" to "gorizia-parco-casa", "Maren" to "gorizia-parco-casa",
        "Shay" to "gorizia-parco-casa", "Xenom" to "parco-moretti", "Endy" to "parco-moretti",
    )

    /** Le zone del gioco: sono le mappe PNG del vault (vedi strumenti/zone_png.py). */
    val ZONE = linkedMapOf(
        "udine-strade" to "Udine: le strade tra le zone", "udine-centro" to "Udine centro", "udine-castello" to "Il Castello di Udine",
        "parco-moretti" to "Parco Moretti", "parco-stazione" to "Stazione di Udine", "parco-stadio" to "Stadio Friuli",
        "pasian-di-prato" to "Pasian di Prato", "citta-fiera" to "Città Fiera", "gorizia" to "Gorizia",
        "gorizia-stazione" to "Gorizia: la stazione", "gorizia-centro" to "Gorizia: centro e castello",
        "gorizia-parco-casa" to "Gorizia: parco e casa",
    )

    fun citta(zona: String) = if (zona.startsWith("gorizia")) "Gorizia" else "Udine"

    val strada = listOf(
        Allenatore("luca", "Luca", "Studente in bici", "udine-centro", listOf("Piccione", "Ratto"), 5..8,
            "Mandi! Ti ho visto passare. Vediamo cosa sa fare la tua squadra!"),
        Allenatore("rita", "Rita", "Signora dei gatti", "parco-stazione", listOf("Gatto randagio", "Gatto randagio", "Topolino"), 5..8,
            "I miei gatti non perdono mai. Quasi mai."),
        Allenatore("giulia", "Giulia", "Runner", "parco-stazione", listOf("Coniglio selvatico", "Scoiattolo rosso", "Riccio"), 6..10,
            "Faccio il giro del parco tre volte al giorno. Tu tieni il passo?"),
        Allenatore("toni", "Toni", "Contadino", "pasian-di-prato", listOf("Lepre", "Cavalletta", "Topo campagnolo"), 6..10,
            "Nei miei campi comandano le lepri. Vuoi provare?"),
        Allenatore("ivan", "Ivan", "Ciclista", "gorizia", listOf("Passero", "Donnola", "Rana verde"), 6..10,
            "Pedalo da Gorizia al Carso ogni domenica. Una lotta veloce?"),
        Allenatore("meni", "Meni", "Pescatore", "pasian-di-prato", listOf("Carpa", "Trota", "Luccio"), 15..20,
            "Zitto, che spaventi i pesci... Anzi no: lottiamo!"),
        Allenatore("marta", "Marta", "Studia gli insetti", "citta-fiera", listOf("Coccinella", "Mantide religiosa", "Calabrone"), 15..20,
            "Gli insetti sono gli animali più forti del mondo, in proporzione."),
        Allenatore("anja", "Anja", "Studentessa", "gorizia", listOf("Capriolo", "Salamandra pezzata", "Gambero di fiume"), 15..20,
            "Studio tra un esame e l'altro. Una lotta mi rilassa."),
        Allenatore("sofia", "Sofia", "Fotografa di uccelli", "pasian-di-prato", listOf("Merlo", "Gazza", "Poiana"), 18..22,
            "Sto aspettando la poiana da un'ora. Intanto, lottiamo?"),
        Allenatore("checo", "Checo", "Rider delle consegne", "citta-fiera", listOf("Gatto randagio", "Cornacchia grigia", "Cane randagio"), 25..30,
            "Ho una consegna tra cinque minuti. Facciamo in fretta!"),
        Allenatore("nane", "Nane", "Guardia notturna", "udine-centro", listOf("Pipistrello nano", "Faina", "Civetta"), 25..30,
            "A quest'ora in giro? Allora sai lottare.", notte = true),
        Allenatore("ale", "Ale", "Skater", "citta-fiera", listOf("Gabbiano reale", "Ratto", "Cane randagio"), 30..35,
            "Questo parcheggio è mio. Se vinci, ci giri anche tu."),
        Allenatore("bruno", "Bruno", "Alpino in pensione", "udine-centro", listOf("Lucertola muraiola", "Barbagianni", "Saettone"), 35..40,
            "Ho fatto questa salita diecimila volte. Tu sei solo all'inizio."),
        Allenatore("franco", "Franco", "Vecchio doganiere", "gorizia", listOf("Volpe rossa", "Gatto selvatico", "Sciacallo dorato"), 35..40,
            "Qui una volta c'era il confine. Adesso ci sono io."),
    )

    private fun custode(id: String, nome: String, chi: String, zona: String, animali: List<String>, livelli: IntRange, frase: String) =
        Allenatore(id, nome, chi, zona, animali, livelli, frase)

    val palestre: List<DefPalestra> = buildList {
        for ((g, zona) in GIOCATORI) add(DefPalestra("casa_$g", "Palestra di casa di $g", zona, GenerePalestra.CASA, casaDi = g))
        add(DefPalestra("malignani", "Scuola Malignani", "udine-strade", GenerePalestra.CUSTODE,
            custode("volt", "Volt", "Tecnico di laboratorio", "parco-stazione", listOf("Cornacchia grigia", "Ratto", "Formica"), 20..25,
                "Nel laboratorio di elettronica si entra solo vincendo.")))
        add(DefPalestra("zanon", "Scuola Zanon", "udine-strade", GenerePalestra.CUSTODE,
            custode("gigi", "Gigi", "Il bidello", "udine-centro", listOf("Topolino", "Piccione", "Gatto randagio"), 20..25,
                "L'aula magna è chiusa. Se mi batti, te la apro.")))
        add(DefPalestra("copernico", "Scuola Copernico", "udine-strade", GenerePalestra.CUSTODE,
            custode("stella", "Stella", "Prof di scienze", "udine-centro", listOf("Ragno crociato", "Rospo comune", "Geco"), 20..25,
                "Interrogazione a sorpresa: vediamo se hai studiato i tipi.")))
        add(DefPalestra("stadio", "Stadio Friuli", "parco-stadio", GenerePalestra.CUSTODE,
            custode("ettore", "Ettore", "Custode dello stadio", "citta-fiera", listOf("Capriolo", "Cinghiale", "Picchio verde"), 25..30,
                "In mezzo al campo si gioca solo con me.")))
        add(DefPalestra("piscina", "Piscina di Pasian di Prato", "pasian-di-prato", GenerePalestra.CUSTODE,
            custode("erika", "Erika", "Bagnina", "pasian-di-prato", listOf("Cigno reale", "Tartaruga palustre", "Luccio"), 25..30,
                "Vietato correre a bordo vasca. Lottare invece si può.")))
        add(DefPalestra("parco_gorizia", "Parco di Gorizia", "gorizia-parco-casa", GenerePalestra.CUSTODE,
            custode("mirko", "Mirko", "Giardiniere", "gorizia", listOf("Lepre", "Ramarro", "Salamandra pezzata"), 25..30,
                "Non calpestare le aiuole. E non perdere.")))
        add(DefPalestra("castello", "Castello di Udine", "udine-castello", GenerePalestra.BOSS,
            custode("angelo", "Il Custode dell'Angelo", "Boss del Castello", "udine-centro", listOf("Falco pellegrino", "Gufo reale", "Aquila reale"), 50..50,
                "Dall'alto del Castello vedo tutta Udine. Anche te, che sali.")))
        add(DefPalestra("cittafiera", "Città Fiera", "citta-fiera", GenerePalestra.BOSS,
            custode("collezionista", "Il Collezionista", "Boss di Città Fiera", "citta-fiera", listOf("Procione", "Macaco", "Tigre"), 50..50,
                "Sai quanti pull ho fatto per questa tigre? Non dirlo a nessuno.")))
        add(DefPalestra("gorizia_centro", "Centro di Gorizia", "gorizia-centro", GenerePalestra.BOSS,
            custode("vesna", "Vesna", "La ranger del Carso", "gorizia", listOf("Sciacallo dorato", "Lupo", "Orso bruno"), 50..50,
                "Lupi e orsi non guardano i confini. Tu sì?")))
    }

    private val perId = (strada + palestre.mapNotNull { it.custode }).associateBy { it.id }.toMutableMap()
    private val palestrePerId = palestre.associateBy { it.id }

    fun allenatore(id: String) = perId[id] ?: error("Allenatore sconosciuto: $id")
    fun esiste(id: String) = id in perId

    /** Allenatori nuovi che arrivano dalle mappe (per esempio Denis e Sara). */
    fun registra(a: Allenatore) { if (a.id !in perId) perId[a.id] = a }
    fun palestra(id: String) = palestrePerId[id] ?: error("Palestra sconosciuta: $id")
}
