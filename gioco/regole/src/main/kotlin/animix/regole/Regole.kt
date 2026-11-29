package animix.regole

/**
 * I numeri del gioco. Vengono dalle note Tabelle/ del vault (Prezzi, Probabilità, Numeri di gioco).
 * Se cambi un numero nelle tabelle, cambialo anche qui.
 */
object Regole {
    // Lotte
    const val FIATO_INIZIO = 2
    const val FIATO_TURNO = 1
    const val FIATO_MAX = 6
    const val PV_PER_VITA = 2
    const val TIPO_FORTE = 1.25
    const val TIPO_DEBOLE = 0.8
    const val COMBO = 2.5
    const val CARICO = 1.5
    const val GUSCIO = 0.5
    const val BAGNATO_VEL = 0.75
    const val SPAVENTATO_ATT = 0.75
    const val ACCECATO_SBAGLIA = 0.30
    const val NASCOSTO_MANCA = 0.50
    const val VELENO_DOSE = 0.04
    const val VELENO_MAX = 3
    const val ACULEI = 0.05
    const val MAX_TURNI = 60

    // QTE
    const val QTE_PERFETTO = 1.1
    const val QTE_BUONO = 1.0
    const val QTE_MANCATO = 0.9

    // NPC: mossa migliore il 40% delle volte al livello 1, +2,5% per livello, sempre dal 25
    const val NPC_BASE = 0.40
    const val NPC_PER_LIVELLO = 0.025

    // Livelli
    const val LIVELLO_MAX = 50
    const val LIVELLO_PRIMO_ANIMALE = 5

    /** +5% di statistiche a ogni salto (10, 25, 50). */
    fun salto(livello: Int) = when {
        livello >= 50 -> 1.15
        livello >= 25 -> 1.10
        livello >= 10 -> 1.05
        else -> 1.0
    }

    /** Potenziamento degli attacchi ai salti. */
    fun potenza(livello: Int) = when {
        livello >= 50 -> 1.3
        livello >= 25 -> 1.2
        livello >= 10 -> 1.1
        else -> 1.0
    }

    fun turniExtraSegni(livello: Int) = if (livello >= 25) 1 else 0
    fun scontoFirme(livello: Int) = if (livello >= 50) 1 else 0

    /** Statistica al livello L = base × (10 + L) ÷ 60 × salto. */
    fun statistica(base: Int, livello: Int) = base * (10 + livello) / 60.0 * salto(livello)

    // Esperienza
    fun xpPerSalireAnimale(livello: Int) = livello * 10
    fun xpPerSalireAllenatore(livello: Int) = livello * 20
    fun xpVittoria(livelloAvversario: Int, rarita: Rarita) = livelloAvversario * rarita.moltiplicatoreXp

    // Incontri: su 100 incontri, e livello rispetto alla media della squadra
    val INCONTRI = mapOf(
        Rarita.COMUNE to 65.0, Rarita.NON_COMUNE to 30.0, Rarita.RARO to 4.0,
        Rarita.EPICO to 0.7, Rarita.LEGGENDARIO to 0.25, Rarita.MITICO to 0.05,
    )
    val LIVELLO_SELVATICO = mapOf(
        Rarita.COMUNE to (-3..1), Rarita.NON_COMUNE to (0..4), Rarita.RARO to (5..10),
    )

    fun livelloSelvatico(rarita: Rarita, mediaSquadra: Int, caso: kotlin.random.Random): Int {
        val r = LIVELLO_SELVATICO[rarita] ?: return LIVELLO_MAX
        return (mediaSquadra + caso.nextInt(r.first, r.last + 1)).coerceIn(1, LIVELLO_MAX)
    }

    // Doppioni: esperienza quando ne catturi uno che hai già
    val XP_DOPPIONE = mapOf(
        Rarita.COMUNE to 50, Rarita.NON_COMUNE to 120, Rarita.RARO to 300,
        Rarita.EPICO to 800, Rarita.LEGGENDARIO to 2000, Rarita.MITICO to 5000,
    )

    // Squadra e zaino
    const val SQUADRA_MAX = 5
    const val IN_LOTTA = 3
    const val ZAINO = 30
    const val ZAINO_GRANDE = 60

    // Palestre
    const val STIPENDIO_MINUTI = 15
    const val TETTO_GIORNO = 50
    const val MAX_DIFENSORI = 3
    const val ENERGIA_ORA = 0.025

    // Mondo
    const val INCONTRO_ERBA = 0.12
    const val INCONTRO_STRADA = 0.02
    const val PRIMA_VITTORIA_COIN = 10
    const val VETERINARIO = 50
    const val BUS = 2
    const val BUS_ABBONAMENTO = 15
    const val TRENO = 10
    const val TRENO_ABBONAMENTO = 30
    const val GIORNI_ABBONAMENTO = 5
    const val ORE_CURA_CASA = 8
    const val ORE_CURA_CASA_CUCCIA = 4
    const val VOLIERA_XP = 20
    const val VOLIERA_FINO_A = 25
    const val COIN_INIZIO = 50

    /** Livelli dell'allenatore che danno un'abilità (nota Allenatori e abilità). */
    val LIVELLI_ABILITA = listOf(10, 20, 30, 40, 50)

    fun descrizioneAbilita(livello: Int) = when (livello) {
        10, 50 -> "+5% danni e +5% difesa agli animali del tipo"
        20 -> "I rari del tipo appaiono il 5% più spesso"
        30 -> "I difensori del tipo si stancano il 5% più lentamente"
        else -> "-5% sul prezzo del cibo del tipo"
    }
}
