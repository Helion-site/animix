package animix.regole

/** Un animale di un giocatore (o un selvatico): specie, livello ed esperienza. */
class Esemplare(val specie: Specie, livello: Int = 1, var xp: Int = 0, var id: Long = 0, var pettorina: Boolean = false) {
    var livello: Int = livello.coerceIn(1, Regole.LIVELLO_MAX)
        private set

    val nome get() = specie.nome
    val tipo get() = specie.tipo

    val pvMax get() = maxOf(1, Math.round(Regole.statistica(specie.vita, livello) * Regole.PV_PER_VITA).toInt())

    /** PV fuori dalla lotta. */
    var pv: Int = pvMax

    /** Aggiunge esperienza e restituisce i livelli guadagnati. */
    fun aggiungiXp(punti: Int): Int {
        var saliti = 0
        xp += punti
        while (livello < Regole.LIVELLO_MAX && xp >= Regole.xpPerSalireAnimale(livello)) {
            xp -= Regole.xpPerSalireAnimale(livello)
            livello++
            saliti++
        }
        if (livello == Regole.LIVELLO_MAX) xp = 0
        if (saliti > 0) pv = pvMax
        return saliti
    }

    fun cura() { pv = pvMax }

    override fun toString() = "$nome Lv $livello"
}
