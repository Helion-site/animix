package animix.regole

import kotlin.random.Random

/**
 * Una missione giornaliera (nota Missioni giornaliere). Si completa quando l'evento [chiave] succede [quanti] volte.
 */
data class Missione(
    val id: Int, val nome: String, val testo: String, val coin: Int, val chiave: String, val quanti: Int = 1,
    /** Serve la parte online (gli altri giocatori). */
    val soloOnline: Boolean = false,
)

object Missioni {
    val tutte = listOf(
        Missione(1, "Cacciatore", "Cattura 3 animali", 10, "cattura", 3),
        Missione(2, "Tipo del giorno", "Cattura 1 animale del tipo del giorno", 15, "cattura_tipo_giorno"),
        Missione(3, "Lottatore", "Vinci 2 lotte contro animali selvatici", 10, "vittoria_selvatico", 2),
        Missione(4, "Assalto", "Attacca una palestra di un altro giocatore, anche se perdi", 15, "assalto", soloOnline = true),
        Missione(5, "Pranzo", "Dai da mangiare a uno dei tuoi difensori", 5, "pasto"),
        Missione(6, "Stipendio", "Ritira i coin da una tua palestra", 5, "ritiro"),
        Missione(7, "Passeggiata", "Fai 500 metri a piedi (100 caselle)", 10, "passo", 100),
        Missione(8, "Gita", "Visita una zona diversa da quella di casa", 5, "gita"),
        Missione(9, "Allenamento", "Fai salire di livello un animale", 10, "livello"),
        Missione(10, "Nottambulo", "Cattura un animale tra le 20 e le 6", 10, "cattura_notte"),
        Missione(11, "Pendolare", "Prendi il bus", 5, "bus"),
        Missione(12, "Capotreno", "Prendi il treno", 10, "treno"),
        Missione(13, "Sfida di strada", "Batti un allenatore di strada", 10, "allenatore"),
        Missione(14, "Giro degli allenatori", "Batti 3 allenatori di strada", 15, "allenatore", 3),
        Missione(15, "Conquista", "Conquista una palestra", 15, "conquista"),
        Missione(16, "Muro", "Una tua palestra resiste a un attacco", 10, "muro", soloOnline = true),
        Missione(17, "Collezione", "Cattura 2 animali di tipi diversi", 10, "cattura_tipo_nuovo", 2),
        Missione(18, "Avvistamento", "Vai dove Nonno Pieri ha visto il raro di oggi", 10, "avvistamento"),
        Missione(19, "Cliente", "Compra qualcosa da Bepi o da Mirela", 5, "compra"),
        Missione(20, "Dal veterinario", "Cura un animale dal veterinario", 5, "veterinario"),
        Missione(21, "Pescatore", "Cattura un animale di tipo Acqua alla piscina", 10, "cattura_acqua_piscina"),
        Missione(22, "Parchi", "Visita 3 parchi diversi", 10, "parco", 3),
        Missione(23, "Tipo giusto", "Vinci una lotta con un attacco forte contro il tipo avversario", 10, "vittoria_tipo"),
        Missione(24, "Allenamento duro", "Fai salire di livello 3 animali", 15, "livello", 3),
        Missione(25, "Tuttofare", "Completa le altre 2 missioni del giorno", 10, "tuttofare", 2),
        Missione(26, "Notizie", "Leggi il giornale dall'edicolante", 5, "giornale"),
        Missione(27, "Lontano da casa", "Cattura un animale nell'altra città (Udine o Gorizia)", 15, "cattura_lontano"),
        Missione(28, "Turista", "Sali al Castello di Udine", 5, "castello"),
        Missione(29, "Coraggio", "Sfida un custode o un boss, anche se perdi", 10, "sfida_palestra"),
        Missione(30, "Notte di guardia", "Batti Nane, la guardia notturna", 15, "nane"),
    )

    private val perId = tutte.associateBy { it.id }
    fun da(id: Int) = perId.getValue(id)

    /** Le 3 missioni di un giorno: uguali per tutti, scelte dal numero del giorno. Assalto e Muro solo online. */
    fun delGiorno(giorno: Long, online: Boolean = false): List<Missione> =
        tutte.filter { online || !it.soloOnline }.shuffled(Random(giorno * 7919 + 13)).take(3)

    /** Il tipo del giorno (missione 2). */
    fun tipoDelGiorno(giorno: Long): Tipo = Tipo.entries[Random(giorno * 31 + 5).nextInt(Tipo.entries.size)]
}
