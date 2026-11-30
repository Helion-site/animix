package animix

import animix.regole.Catalogo
import animix.regole.Oggetti
import animix.regole.Regole
import animix.regole.Specie
import animix.regole.Tempo
import animix.regole.Tipo

/**
 * Il menu dei trucchi (dal Menu): teletrasporto in ogni zona e accanto a ogni cosa, soldi, animali, oggetti,
 * livelli, ora del giorno, chest e allenatori di nuovo disponibili. Serve per provare il gioco.
 * Tutto si salva come una partita normale (anche online).
 */
class Trucchi(private val gioco: AnimixGioco, private val mondo: SchermataMondo) {
    private val p get() = gioco.partita
    private val g get() = gioco.grafica
    private fun A(testo: String, attiva: Boolean = true, fai: () -> Unit) = Voce.Azione(testo, attiva, fai)

    private fun fatto(messaggio: String) {
        mondo.mostraMessaggio(messaggio)
        gioco.salva()
        mondo.aggiornaFinestra()
        mondo.annunci()
    }

    fun menu(): Finestra {
        val ora = Tempo.oraDelGiorno(gioco.ora())
        val avanti = gioco.avanti / Tempo.ORA
        return Finestra("Trucchi", "Per provare il gioco. Quello che cambi si salva come in una partita normale.", listOf(
            Voce("Teletrasporto", "In ogni zona e interno, o accanto a una cosa", azioni = listOf(A("Apri") { mondo.apri { zone() } })),
            Voce("Soldi", "Ne hai ${p.coin}", azioni = listOf(
                A("+100") { p.coin += 100; fatto("+100 coin") },
                A("+1000") { p.coin += 1000; fatto("+1000 coin") },
                A("+10000") { p.coin += 10000; fatto("+10000 coin") },
            )),
            Voce("Animali", "Qualsiasi animale, al livello che vuoi", azioni = listOf(A("Apri") { mondo.apri { tipi() } })),
            Voce("Oggetti", "Ogni oggetto, anche oltre il limite dello zaino", azioni = listOf(A("Apri") { mondo.apri { oggetti() } })),
            Voce("Squadra", "Cura tutti, o +5 livelli a ogni animale della squadra", azioni = listOf(
                A("Cura") { (p.squadra + p.casa).forEach { it.cura() }; fatto("Tutti i tuoi animali sono curati.") },
                A("+5 livelli") { p.squadra.forEach { su(it, 5) }; fatto("+5 livelli a tutta la squadra.") },
            )),
            Voce("Allenatore", "Livello ${p.livelloAllenatore}", azioni = listOf(
                A("+1 livello", p.livelloAllenatore < Regole.LIVELLO_MAX) { allenatoreSu(1) },
                A("+10 livelli", p.livelloAllenatore < Regole.LIVELLO_MAX) { allenatoreSu(10) },
            )),
            Voce("Ora del giorno", "Sono le $ora" + (if (avanti > 0) ", $avanti ore avanti rispetto all'ora vera" else "") +
                (if (Tempo.notte(gioco.ora())) ": è notte" else ""), azioni = listOf(
                A("+1 ora") { gioco.avanti += Tempo.ORA; fatto("Avanti di un'ora.") },
                A("+6 ore") { gioco.avanti += 6 * Tempo.ORA; fatto("Avanti di 6 ore.") },
                A("Ora vera", gioco.avanti != 0L) { gioco.avanti = 0L; fatto("Di nuovo all'ora vera.") },
            )),
            Voce("Chest e allenatori", "Chiude di nuovo le chest e rimette in gioco gli allenatori di oggi", azioni = listOf(
                A("Chest") { p.chestAperte.clear(); mondo.aggiornaCose(); fatto("Tutte le chest sono di nuovo chiuse.") },
                A("Allenatori") { p.ultimaLotta.clear(); mondo.aggiornaCose(); fatto("Puoi sfidare di nuovo tutti gli allenatori.") },
            )),
        ))
    }

    /** Per provare le finestre dal PC (--finestra=trucchi-animali). */
    fun daNome(nome: String): Finestra = when (nome) {
        "animali" -> animali(Tipo.VOLANTE)
        "zone" -> zone()
        "oggetti" -> oggetti()
        else -> menu()
    }

    // ---------------------------------------------------------------- teletrasporto

    private fun zone(): Finestra {
        val tutte = Zona.tutte.values.sortedWith(compareBy<Zona>({ it.interno }, { it.citta }, { it.nome }))
        return Finestra("Teletrasporto", "Vai in una zona, o scegli il posto preciso.", tutte.map { z ->
            Voce(z.nome + if (z.id == mondo.zona.id) " (sei qui)" else "",
                (if (z.interno) "Interno, " else "") + "${z.citta}, ${z.cose.size} cose", azioni = listOf(
                    A("Vai") { vai(z, null) },
                    A("Posti", z.cose.isNotEmpty()) { mondo.apri { posti(z) } },
                ))
        })
    }

    private fun posti(z: Zona): Finestra = Finestra(z.nome, "Vai accanto a una cosa.", z.cose.map { c ->
        Voce(c.nome.ifEmpty { c.id }, c.genere.name.lowercase().replaceFirstChar { it.uppercase() },
            azioni = listOf(A("Vai") { vai(z, c) }))
    })

    /** Accanto alla cosa scelta; senza cosa accanto alla fermata, o alla prima cosa della zona. */
    private fun vai(z: Zona, c: Cosa?) {
        val dove = c ?: z.cose.firstOrNull { it.genere == GenereCosa.FERMATA || it.genere == GenereCosa.TRENO }
            ?: z.cose.firstOrNull { it.genere == GenereCosa.PORTA } ?: z.cose.firstOrNull()
        val (x, y) = dove?.let { z.accanto(it) } ?: (-1 to -1)
        mondo.chiudi()
        mondo.entraInZona(z.id, x, y)
        gioco.salva()
    }

    // ---------------------------------------------------------------- animali

    private fun tipi(): Finestra = Finestra("Animali", "Scegli il tipo.", Tipo.entries.map { t ->
        val n = Catalogo.specie.count { it.tipo == t }
        Voce(t.nome, "$n animali", azioni = listOf(A("Apri") { mondo.apri { animali(t) } }))
    })

    private fun animali(t: Tipo): Finestra {
        val lista = Catalogo.specie.filter { it.tipo == t }.sortedWith(compareBy({ it.rarita }, { it.nome }))
        return Finestra("Animali: ${t.nome}", "Lo aggiungi alla squadra (o a casa, se la squadra è piena).", lista.map { s ->
            val gia = p.tutti().count { it.specie == s }
            Voce(s.nome + if (gia > 0) " (ne hai $gia)" else "", "${s.rarita.nome}. ${s.dove}", g.animale(s), azioni = listOf(
                A("Lv 5") { dai(s, 5) }, A("Lv 25") { dai(s, 25) }, A("Lv 50") { dai(s, Regole.LIVELLO_MAX) },
            ))
        })
    }

    private fun dai(s: Specie, livello: Int) {
        val e = p.nuovo(s, livello)
        if (p.squadra.size < Regole.SQUADRA_MAX) { p.squadra += e; fatto("${s.nome} Lv $livello entra nella squadra.") }
        else { p.casa += e; fatto("${s.nome} Lv $livello va a casa: la squadra è piena.") }
    }

    private fun su(e: animix.regole.Esemplare, livelli: Int) {
        repeat(livelli) { if (e.livello < Regole.LIVELLO_MAX) e.aggiungiXp(Regole.xpPerSalireAnimale(e.livello) - e.xp) }
        e.cura()
    }

    private fun allenatoreSu(livelli: Int) {
        repeat(livelli) {
            if (p.livelloAllenatore < Regole.LIVELLO_MAX) p.aggiungiXpAllenatore(Regole.xpPerSalireAllenatore(p.livelloAllenatore) - p.xpAllenatore)
        }
        fatto("Allenatore al livello ${p.livelloAllenatore}." + if (p.abilitaDaScegliere().isNotEmpty()) " Hai un'abilità da scegliere." else "")
    }

    // ---------------------------------------------------------------- oggetti

    private fun oggetti(): Finestra = Finestra("Oggetti", "Nello zaino ${p.pienoZaino()}/${p.capienza()}.", Oggetti.tutti.map { o ->
        if (o.consumabile) Voce("${o.nome} (${p.quanti(o.id)})", o.descrizione, g.oggetto(o.id), Grafica.coloreCategoria(o.categoria),
            azioni = listOf(
                A("+1") { p.zaino[o.id] = p.quanti(o.id) + 1; fatto("+1 ${o.nome}") },
                A("+10") { p.zaino[o.id] = p.quanti(o.id) + 10; fatto("+10 ${o.nome}") },
            ))
        else Voce(o.nome + if (o.id in p.posseduti) " (già tuo)" else "", o.descrizione, g.oggetto(o.id), Grafica.coloreCategoria(o.categoria),
            azioni = listOf(A("Prendi", o.id !in p.posseduti) { p.posseduti += o.id; fatto("Ora hai ${o.nome}.") }))
    })
}
