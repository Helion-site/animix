package animix

import animix.regole.Allenatore
import animix.regole.Catalogo
import animix.regole.Difensore
import animix.regole.Esemplare
import animix.regole.Fortuna
import animix.regole.GenerePalestra
import animix.regole.Missioni
import animix.regole.Oggetti
import animix.regole.Oggetto
import animix.regole.Personaggi
import animix.regole.Regole
import animix.regole.Specie
import animix.regole.StatoPalestra
import animix.regole.Tempo
import animix.regole.Tipo
import animix.regole.Uovo
import com.badlogic.gdx.graphics.Color
import kotlin.math.roundToInt

/** Cosa succede quando parli con qualcuno o apri un menu: tutte le finestre del gioco. */
class Azioni(private val gioco: AnimixGioco, private val mondo: SchermataMondo) {
    private val p get() = gioco.partita
    private val g get() = gioco.grafica
    private fun ora() = gioco.ora()
    private fun oggi() = Tempo.giorno(ora())
    private fun msg(s: String) = mondo.mostraMessaggio(s)
    private fun A(testo: String, attiva: Boolean = true, fai: () -> Unit) = Voce.Azione(testo, attiva, fai)
    val online = AzioniOnline(gioco, mondo, this)
    val trucchi = Trucchi(gioco, mondo)

    /** Dopo un'azione: salva, aggiorna la finestra e mostra le missioni completate. */
    private fun fatto(messaggio: String? = null) {
        messaggio?.let { msg(it) }
        gioco.salva()
        mondo.aggiornaFinestra()
        mondo.annunci()
    }

    private val NOMI = mapOf(
        "bepi" to "Bepi", "mirela" to "Mirela", "sandra" to "Sandra", "catine" to "Catine", "ines" to "Ines",
        "zorzi" to "Dottor Zorzi", "zorzi_go" to "Dottor Zorzi", "nini" to "Nini", "nini_go" to "Nini",
        "pieri" to "Nonno Pieri", "edicola" to "Edicola", "edicola_go" to "Edicola",
    )

    private fun abitaQui(casaDi: String) = casaDi == p.nome || (casaDi == "Blaze" && p.nome in setOf("Maren", "Shay"))

    fun etichetta(c: Cosa): String = when (c.genere) {
        GenereCosa.ALLENATORE -> Personaggi.allenatore(c.id).nome
        GenereCosa.PALESTRA -> {
            val s = p.palestre.getValue(c.id)
            val di = when { s.mia -> "tua"; s.proprietario.isEmpty() -> s.def.custode?.nome ?: ""; else -> s.proprietario }
            "${s.def.nome.removePrefix("Palestra di casa di ").let { if (s.def.genere == GenerePalestra.CASA) "Palestra di $it" else it }} ($di)"
        }
        GenereCosa.NEGOZIO, GenereCosa.PERSONA, GenereCosa.TRENO -> NOMI[c.id] ?: c.breve
        GenereCosa.FERMATA -> "Bus"
        GenereCosa.CASA -> if (abitaQui(c.id)) "Casa tua" else if (c.id == "Blaze") "Casa di Blaze, Maren e Shay" else "Casa di ${c.id}"
        GenereCosa.CHEST -> "Chest"
        GenereCosa.PORTA -> c.breve
    }

    fun interagisci(c: Cosa) {
        when (c.genere) {
            GenereCosa.ALLENATORE -> mondo.apri { allenatoreNpc(Personaggi.allenatore(c.id)) }
            GenereCosa.PALESTRA -> if (gioco.online != null) online.apriPalestra(c.id) else mondo.apri { palestra(c.id) }
            GenereCosa.CHEST -> apriChest(c)
            GenereCosa.PORTA -> mondo.entraPorta(c)
            GenereCosa.FERMATA -> mondo.apri { fermata(c) }
            GenereCosa.TRENO -> mondo.apri { treno() }
            GenereCosa.CASA -> if (abitaQui(c.id)) mondo.apri { casa() }
                else msg(if (c.id == "Blaze") "Casa di Blaze, Maren e Shay. Non c'è nessuno." else "Casa di ${c.id}. Non c'è nessuno.")
            GenereCosa.NEGOZIO, GenereCosa.PERSONA -> if (c.id.startsWith("amico:")) mondo.apri { online.amico(c.id.removePrefix("amico:")) } else when (c.id) {
                "bepi" -> mondo.apri { negozio("Bepi, negozio di animali", "\"Ciao! Cibo, cure e tutto per gli incontri.\"", Oggetti.negozioAnimali, true) }
                "mirela" -> mondo.apri { negozio("Mirela, negozio di animali", "\"Dober dan! Qui trovi tutto, senza prendere il treno.\"", Oggetti.negozioAnimali, true) }
                "sandra" -> mondo.apri { pull() }
                "catine" -> mondo.apri { catine() }
                "ines" -> mondo.apri { ines() }
                "zorzi", "zorzi_go" -> mondo.apri { veterinario() }
                "pieri" -> mondo.apri { pieri() }
                "angelo" -> mondo.apri { pieri(angelo = true) }
                "edicola", "edicola_go" -> { p.evento("giornale"); mondo.apri { giornale() } }
                else -> when {
                    c.id.startsWith("tifoso") -> { p.evento("giornale"); mondo.apri { giornale(c.breve, "\"Qui allo stadio si sa tutto!\" ") } }
                    c.id.startsWith("postino") -> mondo.apri { Finestra(c.breve, "\"${p.nome}, ecco le missioni di oggi!\"", missioni().voci) }
                    else -> mondo.apri { Finestra(c.breve, c.testo.ifEmpty { "\"Buona giornata!\"" }) }
                }
            }
        }
    }

    // ---------------------------------------------------------------- lotte

    fun lotta(sfida: Sfida) {
        if (p.inLotta().isEmpty()) {
            msg("I tuoi animali sono tutti a terra: portali dal veterinario o a casa.")
            return
        }
        mondo.chiudi()
        gioco.salva()
        gioco.screen = SchermataLotta(gioco, sfida) { vinto ->
            gioco.apriMondo()
            if (p.x < 0) mondo.entraInZona(p.zona, -1, -1)
            mondo.aggiornaCose()
            val pal = (sfida as? Sfida.Npc)?.palestra
            if (vinto && pal != null) mondo.apri { palestra(pal.def.id) }
        }
    }

    /** La casella davanti alla tua casa, dove torni dopo una sconfitta. */
    fun posizioneCasa(zona: Zona): Pair<Int, Int>? {
        val casa = zona.cose.firstOrNull { it.genere == GenereCosa.CASA && abitaQui(it.id) } ?: return null
        return zona.accanto(casa)
    }

    private fun allenatoreNpc(a: Allenatore): Finestra {
        val fatto = p.ultimaLotta[a.id] == oggi()
        val testo = buildString {
            append("${a.chi}: \"${a.frase}\"\n")
            append("Animali: ${a.animali.joinToString(", ")}, livello ${a.livelli.first}-${a.livelli.last}.\n")
            append(if (a.id in p.battuti) "L'hai già battuto: la rivincita dà solo esperienza." else "Prima vittoria: ${Regole.PRIMA_VITTORIA_COIN} coin.")
            if (fatto) append("\nOggi avete già lottato: torna domani.")
        }
        return Finestra(a.nome, testo, bottoni = listOf(A("Lotta!", !fatto) { lotta(Sfida.Npc(a, a.squadra(gioco.caso))) }))
    }

    // ---------------------------------------------------------------- palestre

    fun palestra(id: String): Finestra {
        val s = p.palestre.getValue(id)
        val def = s.def
        val ora = ora()
        return when {
            s.mia -> {
                s.difensori.forEach { p.aggiornaEnergia(it, ora) }
                val pronti = p.pendente(s, ora)
                val voci = s.difensori.map { d ->
                    Voce("${d.esemplare.nome} Lv ${d.esemplare.livello}",
                        "Energia ${(d.energia * 100).roundToInt()}%: Attacco e Velocità al ${((0.3 + 0.7 * d.energia) * 100).roundToInt()}%",
                        g.animale(d.esemplare.specie), azioni = listOf(
                            A("Cibo") { mondo.apri { scegliCibo(s, d) } },
                            A("Riprendi") { fatto(p.togliDifensore(s, d, ora)) },
                        ))
                }
                val testo = "È tua. Stipendio: 1 coin ogni 15 minuti per difensore, al massimo ${Regole.TETTO_GIORNO} al giorno. " +
                    "Oggi hai ritirato ${s.ritiratiOggi} coin, ne sono pronti $pronti. " +
                    if (s.difensori.isEmpty()) "Metti almeno un difensore per guadagnare." else "I difensori si stancano: dagli il cibo del loro tipo."
                Finestra(def.nome, testo, voci, listOf(
                    A("Ritira $pronti coin", pronti > 0) { val n = p.ritira(s, ora); fatto("Hai ritirato $n coin.") },
                    A("Aggiungi difensore", s.difensori.size < Regole.MAX_DIFENSORI) {
                        mondo.apri {
                            scegliAnimale("Chi difende ${def.nome}?", p.squadra + p.casa) { e ->
                                val r = p.aggiungiDifensore(s, e, ora)
                                mondo.apri { palestra(id) }
                                fatto(r)
                            }
                        }
                    },
                ))
            }
            s.proprietario.isEmpty() -> {
                val a = def.custode!!
                val testo = buildString {
                    append("${a.nome}, ${a.chi.lowercase()}: \"${a.frase}\"\n")
                    append("Difensori: ${a.animali.joinToString(", ")}, livello ${a.livelli.first}-${a.livelli.last}.\n")
                    append("Se vinci, la palestra diventa tua e ${a.nome} non torna più.")
                    if (def.genere == GenerePalestra.BOSS) append(" È una palestra boss: in palio c'è anche la medaglia.")
                }
                Finestra(def.nome, testo, bottoni = listOf(A("Sfida ${a.nome}") {
                    p.evento("sfida_palestra")
                    lotta(Sfida.Npc(a, a.squadra(gioco.caso), s))
                }))
            }
            else -> Finestra(def.nome, "La tiene ${s.proprietario}. Attaccare le palestre degli amici si potrà con la parte online del gioco.")
        }
    }

    private fun scegliCibo(s: StatoPalestra, d: Difensore): Finestra {
        val cibi = Oggetti.tutti.filter { (it.tipo != null || it.id == "snack") && p.quanti(it.id) > 0 }
        val voci = cibi.map { o ->
            val giusto = o.id == "snack" || o.tipo == d.esemplare.tipo
            Voce("${o.nome} (${p.quanti(o.id)})", if (giusto) "+100% energia" else "+50% energia", icona = g.oggetto(o.id), colore = Grafica.coloreCategoria(o.categoria),
                azioni = listOf(A("Dai") { val r = p.nutri(d, o.id, ora()); mondo.apri { palestra(s.def.id) }; fatto(r) }))
        }
        val testo = "${d.esemplare.nome} è di tipo ${d.esemplare.tipo.nome}: vuole ${Oggetti.CIBO_DEL_TIPO[d.esemplare.tipo]}." +
            if (cibi.isEmpty()) " Non hai cibo: lo vendono Bepi e Mirela." else ""
        return Finestra("Cibo per ${d.esemplare.nome}", testo, voci, listOf(A("Indietro") { mondo.apri { palestra(s.def.id) } }))
    }

    fun scegliAnimale(titolo: String, lista: List<Esemplare>, scelto: (Esemplare) -> Unit): Finestra =
        Finestra(titolo, if (lista.isEmpty()) "Non hai animali da scegliere." else "", lista.map { e ->
            Voce("${e.nome} Lv ${e.livello}", "${e.tipo.nome}, ${e.specie.rarita.nome.lowercase()}. PV ${e.pv}/${e.pvMax}" +
                if (e in p.squadra) " (in squadra)" else " (a casa)", g.animale(e.specie), azioni = listOf(A("Scegli") { scelto(e) }))
        })

    // ---------------------------------------------------------------- negozi

    private fun negozio(titolo: String, saluto: String, oggetti: List<Oggetto>, animali: Boolean): Finestra {
        val voci = oggetti.map { o ->
            val gia = !o.consumabile && o.id in p.posseduti
            Voce(o.nome + if (gia) " (già tuo)" else "",
                "${p.prezzo(o)} coin. ${o.descrizione}" + if (o.consumabile) ". Ne hai ${p.quanti(o.id)}" else "",
                icona = g.oggetto(o.id), colore = Grafica.coloreCategoria(o.categoria),
                azioni = listOf(A("Compra", !gia && p.coin >= p.prezzo(o)) {
                    val r = p.compra(o)
                    if (animali && r.startsWith("Hai comprato")) p.evento("compra")
                    fatto(r)
                }))
        }
        return Finestra(titolo, "$saluto Hai ${p.coin} coin, zaino ${p.pienoZaino()}/${p.capienza()}.", voci)
    }

    /** Il colore di una rarità, anche per comuni e non comuni (che in Grafica non ce l'hanno). */
    private fun coloreCarta(r: animix.regole.Rarita): com.badlogic.gdx.graphics.Color = Grafica.coloreRarita(r) ?: when (r) {
        animix.regole.Rarita.NON_COMUNE -> com.badlogic.gdx.graphics.Color.valueOf("66bb6a")
        else -> com.badlogic.gdx.graphics.Color.valueOf("9aa4b2")
    }

    private fun pull(): Finestra = Finestra("Sandra, commessa",
        "\"Vuoi tentare la fortuna?\" I doppioni diventano esperienza. Hai ${p.coin} coin.",
        bottoni = listOf(
            A("1 pull (${Fortuna.PREZZO_PULL})", p.coin >= Fortuna.PREZZO_PULL) { faiPull(1, Fortuna.PREZZO_PULL) },
            A("10 pull (${Fortuna.PREZZO_10_PULL})", p.coin >= Fortuna.PREZZO_10_PULL) { faiPull(10, Fortuna.PREZZO_10_PULL) },
        ),
        probabilita = Fortuna.PULL.map { (r, perc) -> Probabilita(r.nome, perc, coloreCarta(r)) })

    private fun faiPull(n: Int, prezzo: Int) {
        if (p.coin < prezzo) return
        p.coin -= prezzo
        mondo.apri { risultatoPull(n) }
    }

    /** Fa [n] pull e restituisce la finestra con le carte. Da solo (senza pagare) lo usa solo --finestra=pull10. */
    private fun risultatoPull(n: Int): Finestra {
        val usciti = List(n) { Fortuna.pull(gioco.caso) }
        val carte = usciti.map { s ->
            val r = p.aggiungiAnimale(s)
            if (s.rarita >= animix.regole.Rarita.EPICO) p.nota("Dal pull è uscito ${s.nome} (${s.rarita.nome.lowercase()})!")
            val nuovo = !r.startsWith("Hai già")
            val nota = when {
                !nuovo -> "Doppione: +${animix.regole.Regole.XP_DOPPIONE.getValue(s.rarita)} XP"
                r.contains("squadra!") -> "Entra in squadra"
                else -> "Va a casa"
            }
            Carta(s.nome, s.rarita.nome, g.animale(s), coloreCarta(s.rarita), s.rarita >= animix.regole.Rarita.EPICO, nuovo, nota)
        }
        gioco.salva()
        return Finestra("Risultato del pull", "", bottoni = listOf(A("Ancora") { mondo.apri { pull() } }), carte = carte)
    }

    private fun catine(): Finestra {
        val voci = uovaVoci() + Oggetti.negozioCatine.map { o ->
            val gia = o.id in p.posseduti
            Voce(o.nome + if (gia) " (già tua)" else "", "${o.prezzo} coin. ${o.descrizione}", icona = g.oggetto(o.id), colore = Grafica.coloreCategoria(o.categoria),
                azioni = listOf(A("Compra", !gia && p.coin >= o.prezzo) { fatto(p.compra(o)) }))
        }
        return Finestra("Catine, allevatrice",
            "\"Le mie uova non tradiscono mai!\" Un uovo costa ${Fortuna.PREZZO_UOVO} coin: non comune 84,4%, raro 12,7%, epico 2,9%. " +
                "Si apre in 2, 3 o 5 giorni (metà con la lampada). Hai ${p.coin} coin.",
            voci, listOf(A("Compra un uovo (${Fortuna.PREZZO_UOVO})", p.coin >= Fortuna.PREZZO_UOVO) {
                p.coin -= Fortuna.PREZZO_UOVO
                val r = Fortuna.rarita(Fortuna.UOVO_NEGOZIO, gioco.caso)
                p.uova += Uovo(r, ora())
                fatto("Hai un uovo nuovo! Si apre tra ${Tempo.durata(p.prontoUovo(p.uova.last()) - ora())}.")
            }))
    }

    private fun uovaVoci(): List<Voce> = p.uova.toList().map { u ->
        val manca = p.prontoUovo(u) - ora()
        Voce("Uovo", if (manca <= 0) "È pronto!" else "Si apre tra ${Tempo.durata(manca)}", g.uovo,
            azioni = listOf(A("Apri", manca <= 0) { fatto(p.schiudi(u, gioco.caso)) }))
    }

    fun uova(): Finestra = Finestra("Uova", if (p.uova.isEmpty()) "Non hai uova. Le vende Catine a Pasian di Prato, e ce n'è una in ogni chest grande." else
        "Le uova si aprono da sole col tempo" + if ("lampada" in p.posseduti) ", in metà tempo con la lampada." else ".", uovaVoci())

    private fun ines(): Finestra {
        val voci = Oggetti.negozioInes.map { o ->
            Voce(o.nome, "${o.prezzo} coin. ${o.descrizione}. Ne hai ${p.quanti(o.id)}", icona = g.oggetto(o.id), colore = Grafica.coloreCategoria(o.categoria),
                azioni = listOf(A("Compra", p.coin >= o.prezzo) { fatto(p.compra(o)) }))
        }
        return Finestra("Ines, bibliotecaria", "\"Silenzio, per favore. Questo libro cambia il tipo di una tua abilità.\" Hai ${p.coin} coin.", voci,
            listOf(A("Usa il libro", p.quanti("libro") > 0 && p.abilita.isNotEmpty()) { mondo.apri { allenatore(libro = true) } }))
    }

    private fun veterinario(): Finestra {
        val voci = p.squadra.filter { it.pv < it.pvMax }.map { e ->
            Voce("${e.nome} Lv ${e.livello}", if (e.pv == 0) "A terra: rianimato con metà dei PV" else "PV ${e.pv}/${e.pvMax}: cura completa",
                g.animale(e.specie), azioni = listOf(A("${Regole.VETERINARIO} coin", p.coin >= Regole.VETERINARIO) {
                    p.coin -= Regole.VETERINARIO
                    e.pv = if (e.pv == 0) e.pvMax / 2 else e.pvMax
                    p.evento("veterinario")
                    fatto("${e.nome} sta meglio.")
                }))
        }
        return Finestra("Dottor Zorzi, veterinario",
            if (voci.isEmpty()) "\"I tuoi animali stanno benissimo!\"" else "\"Chi ha bisogno di una visita?\" Una visita costa ${Regole.VETERINARIO} coin. Hai ${p.coin} coin.", voci)
    }

    // ---------------------------------------------------------------- persone

    fun avvistamentoDiOggi(): Specie? = if (p.giornoPieri == oggi()) Catalogo.avvistamento(oggi()) else null

    private fun dove(posto: String) = when (posto) {
        "Castello" -> "al Castello"
        "Piscina" -> "alla piscina di Pasian, tra le canne"
        "Parchi" -> "nei parchi"
        "Pasian di Prato" -> "nei campi di Pasian di Prato"
        "Gorizia" -> "nelle vie di Gorizia"
        "Città Fiera" -> "a Città Fiera"
        "Centro" -> "nei vicoli del centro di Udine"
        "Parco di Gorizia" -> "al parco di Gorizia"
        "Case" -> "nei giardini delle case"
        "Stazioni" -> "vicino alla stazione"
        else -> "per strada"
    }

    /** Nonno Pieri (o l'Angelo sul campanile del Castello) dice dov'è il raro di oggi. */
    private fun pieri(angelo: Boolean = false): Finestra {
        p.giornoPieri = oggi()
        val s = Catalogo.avvistamento(oggi())
        gioco.salva()
        val frase = if (angelo) "L'angelo d'oro gira con il vento e punta ${dove(Catalogo.postoDi(s))}: oggi lì c'è un ${s.nome}."
            else "\"Stamattina ${dove(Catalogo.postoDi(s))} ho visto un ${s.nome}! Io alla tua età sarei già lì.\""
        return Finestra(if (angelo) "L'Angelo" else "Nonno Pieri", "$frase\n\n" +
            "Oggi ${s.nome} (${s.rarita.nome.lowercase()}) si fa vedere molto più spesso in quel posto.", voci = listOf(
            Voce(s.nome, "${s.tipo.nome}, ${s.rarita.nome.lowercase()}", g.animale(s), Grafica.coloreRarita(s.rarita))))
    }

    private fun giornale(titolo: String = "Edicola", saluto: String = ""): Finestra {
        val g0 = oggi()
        val testo = saluto + "Il giornale di oggi. Tipo del giorno: ${Missioni.tipoDelGiorno(g0).nome}. " +
            "Nonno Pieri dice di aver visto un animale raro: chiedi a lui in piazza a Udine." +
            if (gioco.online == null) " Le notizie degli amici arrivano giocando online." else ""
        val notizie = gioco.online?.notizie.orEmpty() + p.diario
        val voci = notizie.map { Voce(it) }.ifEmpty { listOf(Voce("Nessuna notizia. Per ora.")) }
        return Finestra(titolo, testo, voci)
    }

    fun benvenuto(nome: String): Finestra = Finestra("La vicina di casa",
        "\"Benvenuto, $nome! Ti ho regalato 3 crocchette e 2 brodi caldi. Tocca dove vuoi andare: nell'erba alta, tra le canne " +
            "e nei vicoli si nascondono gli animali. Se vinci, l'animale è tuo. Le palestre danno coin, gli allenatori esperienza. " +
            "Con il bus giri Udine, con il treno arrivi a Gorizia. Buona fortuna!\"")

    // ---------------------------------------------------------------- chest e viaggi

    private fun apriChest(c: Cosa) {
        if (c.id in p.chestAperte) { msg("La chest è vuota."); return }
        val tipo = Fortuna.Chest.valueOf(c.extra)
        val r = gioco.caso
        val coin = r.nextInt(tipo.coin.first, tipo.coin.last + 1)
        p.coin += coin
        var testo = "${tipo.nome}: +$coin coin"
        if (tipo.uovo) {
            val rar = Fortuna.rarita(Fortuna.UOVO_CHEST, r)
            p.uova += Uovo(rar, ora())
            testo += " e un uovo! Lo trovi nel menu Uova."
        } else if (r.nextDouble() < tipo.oggetto) {
            val id = Oggetti.oggettoBase(r)
            testo += if (p.aggiungiOggetto(id)) " e ${Oggetti.da(id).nome}!" else ". Lo zaino è pieno: l'oggetto resta qui."
        }
        p.chestAperte += c.id
        mondo.aggiornaCose()
        gioco.salva()
        msg(testo)
    }

    /** Tutte le fermate del bus della città, in tutte le mappe. */
    private fun fermate(citta: String): List<Pair<Zona, Cosa>> =
        Zona.tutte.values.filter { it.citta == citta }.flatMap { z -> z.cose.filter { it.genere == GenereCosa.FERMATA }.map { z to it } }

    private fun fermata(qui: Cosa): Finestra {
        val ora = ora()
        val abbonato = ora < p.abbonamentoBus
        val voci = fermate(mondo.zona.citta).filter { (_, c) -> c.id != qui.id }.map { (z, c) ->
            Voce(c.nome.ifEmpty { "Fermata" }, z.nome + ". " + if (abbonato) "Gratis con l'abbonamento" else "${Regole.BUS} coin",
                azioni = listOf(A("Vai", abbonato || p.coin >= Regole.BUS) {
                    if (!abbonato) p.coin -= Regole.BUS
                    viaggia(z, c)
                    p.evento("bus")
                }))
        }
        val testo = "L'autista: \"Dove andiamo?\" " + if (abbonato) "Abbonamento valido ancora ${Tempo.durata(p.abbonamentoBus - ora)}." else
            "Biglietto ${Regole.BUS} coin, abbonamento ${Regole.GIORNI_ABBONAMENTO} giorni ${Regole.BUS_ABBONAMENTO} coin. Hai ${p.coin} coin."
        return Finestra(qui.nome.ifEmpty { "Fermata del bus" }, testo, voci.ifEmpty { listOf(Voce("Da qui il bus non va da nessun'altra parte.")) },
            listOf(A("Abbonamento (${Regole.BUS_ABBONAMENTO})", p.coin >= Regole.BUS_ABBONAMENTO) {
                p.coin -= Regole.BUS_ABBONAMENTO
                p.abbonamentoBus = maxOf(ora, p.abbonamentoBus) + Regole.GIORNI_ABBONAMENTO * Tempo.GIORNO
                fatto("Abbonamento del bus per ${Regole.GIORNI_ABBONAMENTO} giorni.")
            }))
    }

    private fun treno(): Finestra {
        val ora = ora()
        val abbonato = ora < p.abbonamentoTreno
        val altra = if (mondo.zona.citta == "Gorizia") "Udine" else "Gorizia"
        val arrivo = Zona.tutte.values.filter { it.citta == altra }.flatMap { z -> z.cose.filter { it.genere == GenereCosa.TRENO }.map { z to it } }.firstOrNull()
        val testo = "Nini: \"Biglietto o abbonamento? Con l'abbonamento risparmi, eh.\" " + if (abbonato) "Abbonamento valido ancora ${Tempo.durata(p.abbonamentoTreno - ora)}." else
            "Biglietto ${Regole.TRENO} coin, abbonamento ${Regole.GIORNI_ABBONAMENTO} giorni ${Regole.TRENO_ABBONAMENTO} coin. Hai ${p.coin} coin."
        return Finestra("Treno", testo, listOf(Voce("Treno per $altra", if (abbonato) "Gratis con l'abbonamento" else "${Regole.TRENO} coin",
            azioni = listOf(A("Parti", arrivo != null && (abbonato || p.coin >= Regole.TRENO)) {
                if (!abbonato) p.coin -= Regole.TRENO
                arrivo?.let { (z, c) -> viaggia(z, c) }
                p.evento("treno")
            }))),
            listOf(A("Abbonamento (${Regole.TRENO_ABBONAMENTO})", p.coin >= Regole.TRENO_ABBONAMENTO) {
                p.coin -= Regole.TRENO_ABBONAMENTO
                p.abbonamentoTreno = maxOf(ora, p.abbonamentoTreno) + Regole.GIORNI_ABBONAMENTO * Tempo.GIORNO
                fatto("Abbonamento del treno per ${Regole.GIORNI_ABBONAMENTO} giorni.")
            }))
    }

    private fun viaggia(zona: Zona, arrivo: Cosa) {
        val dove = zona.accanto(arrivo)
        mondo.chiudi()
        mondo.entraInZona(zona.id, dove.first, dove.second)
        gioco.salva()
    }

    // ---------------------------------------------------------------- casa

    private fun casa(): Finestra {
        p.aggiornaCasa(ora())
        val ore = if ("cuccia" in p.posseduti) Regole.ORE_CURA_CASA_CUCCIA else Regole.ORE_CURA_CASA
        val voci = p.squadra.map { e ->
            Voce("${e.nome} Lv ${e.livello} (con te)", "PV ${e.pv}/${e.pvMax}", g.animale(e.specie),
                azioni = listOf(A("Lascia a casa", p.squadra.size > 1) { p.squadra.remove(e); p.casa.add(0, e); fatto() }))
        } + p.casa.map { e ->
            Voce("${e.nome} Lv ${e.livello} (a casa)", "PV ${e.pv}/${e.pvMax}", g.animale(e.specie),
                azioni = listOf(A("Porta con te", p.squadra.size < Regole.SQUADRA_MAX) { p.casa.remove(e); p.squadra += e; fatto() }))
        }
        val extra = listOfNotNull(
            if ("voliera" in p.posseduti) "La voliera dà ${Regole.VOLIERA_XP} esperienza al giorno agli animali a casa." else null,
            if (p.uova.isNotEmpty()) "Hai ${p.uova.size} uova: aprile dal menu Uova." else null,
        ).joinToString(" ")
        return Finestra("Casa tua", "Porti con te al massimo ${Regole.SQUADRA_MAX} animali: in lotta vanno i primi 3 in piedi. " +
            "Chi resta a casa guarisce del tutto in $ore ore. $extra", voci)
    }

    // ---------------------------------------------------------------- menu

    fun menu(): Finestra {
        val serve = Regole.xpPerSalireAllenatore(p.livelloAllenatore)
        val testo = "${p.nome}: allenatore livello ${p.livelloAllenatore} (${p.xpAllenatore}/$serve esperienza), ${p.coin} coin, " +
            "${p.tutti().size} animali, ${p.medaglie.size} medaglie su 3."
        return Finestra("Menu", testo, listOf(
            Voce("Squadra", "I ${p.squadra.size} animali che porti con te", azioni = listOf(A("Apri") { mondo.apri { squadra() } })),
            Voce("Zaino", "${p.pienoZaino()}/${p.capienza()} oggetti", azioni = listOf(A("Apri") { mondo.apri { zaino() } })),
            Voce("Missioni", "${p.completate.size}/3 fatte oggi", azioni = listOf(A("Apri") { mondo.apri { missioni() } })),
            Voce("Allenatore e abilità", if (p.abilitaDaScegliere().isNotEmpty()) "Hai un'abilità da scegliere!" else "Le abilità dei livelli 10, 20, 30, 40, 50",
                azioni = listOf(A("Apri") { mondo.apri { allenatore() } })),
            Voce("Palestre", "${p.palestre.values.count { it.mia }} tue su ${p.palestre.size}", azioni = listOf(A("Apri") { mondo.apri { palestre() } })),
            Voce("Uova", "${p.uova.size} uova", azioni = listOf(A("Apri") { mondo.apri { uova() } })),
            Voce("Diario", "Le tue ultime imprese", azioni = listOf(A("Apri") { mondo.apri { Finestra("Diario", "", p.diario.map { Voce(it) }) } })),
            Voce("Trucchi", "Teletrasporto, soldi, animali, oggetti e altro", azioni = listOf(A("Apri") { mondo.apri { trucchi.menu() } })),
        ) + listOfNotNull(gioco.online?.let { o ->
            Voce("Account: ${o.nome}", if (o.connesso) "Online" else "Senza connessione", azioni = listOf(A("Esci") { gioco.esci() }))
        }))
    }

    fun squadra(): Finestra = Finestra("Squadra", "In lotta vanno i primi 3 animali in piedi. Usa \"Su\" per cambiare l'ordine.",
        p.squadra.mapIndexed { i, e ->
            Voce("${e.nome} Lv ${e.livello}" + if (e.pettorina) " (pettorina)" else "",
                "${e.tipo.nome}, ${e.specie.rarita.nome.lowercase()}. PV ${e.pv}/${e.pvMax}. Esperienza ${e.xp}/${Regole.xpPerSalireAnimale(e.livello)}",
                g.animale(e.specie), azioni = listOf(
                    A("Info") { mondo.apri { info(e) } },
                    A("Cura") { mondo.apri { usaSu(e) } },
                    A("Su", i > 0) { p.squadra.removeAt(i); p.squadra.add(i - 1, e); fatto() },
                ))
        })

    private fun info(e: Esemplare): Finestra {
        val s = e.specie
        fun st(b: Int) = Regole.statistica(b, e.livello).roundToInt()
        val dif = (Regole.statistica(s.dif, e.livello) * (if (e.pettorina) 1.1 else 1.0)).roundToInt()
        val potenza = Regole.potenza(e.livello)
        val testo = "${s.tipo.nome}, ${s.rarita.nome.lowercase()}, ${s.ruolo.lowercase()}. Vive: ${s.dove}.\n" +
            "PV ${e.pv}/${e.pvMax}, Attacco ${st(s.att)}, Difesa $dif, Velocità ${st(s.vel)}. Attacchi x$potenza."
        val voci = s.attacchi.map { Catalogo.attacco(it) }.map { a ->
            Voce("${a.nome}: ${a.fiato} Fiato, ${a.tipo.nome}, ${a.ruolo.nome.lowercase()}" + (if (animix.regole.Lotta.colpisceAvversario(a)) " (chi lo subisce si difende: QTE ${a.qte})" else ""),
                (a.potenza?.let { if (it > 0) "Potenza $it. " else "" } ?: "Speciale. ") + a.descrizione, colore = Grafica.coloreTipo(a.tipo))
        }
        return Finestra("${e.nome} Lv ${e.livello}", testo, voci, listOf(A("Indietro") { mondo.apri { squadra() } }))
    }

    private fun usaSu(e: Esemplare): Finestra {
        val voci = listOf("brodo", "kit", "pettorina").map { Oggetti.da(it) }.map { o ->
            val ok = p.quanti(o.id) > 0 && when (o.id) { "pettorina" -> !e.pettorina; else -> e.pv in 1 until e.pvMax }
            Voce("${o.nome} (${p.quanti(o.id)})", o.descrizione, icona = g.oggetto(o.id), colore = Grafica.coloreCategoria(o.categoria), azioni = listOf(A("Usa", ok) {
                p.togliOggetto(o.id)
                when (o.id) {
                    "brodo" -> e.pv = minOf(e.pvMax, e.pv + (e.pvMax * 0.25).roundToInt())
                    "kit" -> e.pv = minOf(e.pvMax, e.pv + (e.pvMax * 0.6).roundToInt())
                    else -> e.pettorina = true
                }
                fatto("Hai usato ${o.nome} su ${e.nome}.")
            }))
        }
        val testo = "${e.nome}: PV ${e.pv}/${e.pvMax}." + if (e.pv == 0) " È a terra: brodo e kit non bastano, serve il veterinario o la casa." else ""
        return Finestra("Cura ${e.nome}", testo, voci, listOf(A("Indietro") { mondo.apri { squadra() } }))
    }

    fun zaino(): Finestra {
        val ora = ora()
        val voci = p.zaino.keys.toList().map { Oggetti.da(it) }.map { o ->
            val (testo, azione) = when (o.id) {
                "crocchette" -> "Usa" to { p.fineCrocchette = maxOf(ora, p.fineCrocchette) + 10 * Tempo.MINUTO; "Per 10 minuti i rari appaiono più spesso." }
                "fischietto" -> "Usa" to { p.fineFischietto = maxOf(ora, p.fineFischietto) + 30 * Tempo.MINUTO; "Per 30 minuti il doppio degli incontri." }
                "ciotola" -> "Lascia qui" to { p.ciotolaZona = mondo.zona.id; p.fineCiotola = ora + Tempo.ORA; "Ciotola lasciata in ${mondo.zona.nome}: per un'ora rari ×3." }
                "miele" -> "Usa" to { p.fineMiele = maxOf(ora, p.fineMiele) + Tempo.GIORNO; "Per 24 ore i difensori si stancano la metà." }
                "integratore" -> "Usa" to { p.integratore += 3; "+50% esperienza per le prossime 3 lotte vinte." }
                else -> null to null
            }
            val azioni = mutableListOf<Voce.Azione>()
            if (testo != null && azione != null) azioni += A(testo) { p.togliOggetto(o.id); fatto(azione()) }
            if (o.id in setOf("brodo", "kit", "pettorina")) azioni += A("Usa") {
                mondo.apri { scegliAnimale("Su chi usi ${o.nome}?", p.squadra) { e -> mondo.apri { usaSu(e) } } }
            }
            if (o.id == "libro") azioni += A("Usa", p.abilita.isNotEmpty()) { mondo.apri { allenatore(libro = true) } }
            val nota = when {
                o.id == "sciroppo" -> " Si usa in lotta."
                o.tipo != null || o.id == "snack" -> " Si dà ai difensori, nella palestra."
                else -> ""
            }
            Voce("${o.nome} x${p.quanti(o.id)}", o.descrizione + "." + nota, icona = g.oggetto(o.id), colore = Grafica.coloreCategoria(o.categoria), azioni = azioni)
        }
        val potenziamenti = p.posseduti.joinToString(", ") { Oggetti.da(it).nome }
        return Finestra("Zaino", "${p.pienoZaino()}/${p.capienza()} oggetti." + if (potenziamenti.isNotEmpty()) " Hai anche: $potenziamenti." else "",
            voci.ifEmpty { listOf(Voce("Lo zaino è vuoto", "Bepi e Mirela vendono cibo, cure e oggetti per gli incontri.")) })
    }

    fun missioni(): Finestra {
        p.aggiornaGiorno(ora())
        val voci = p.missioniDiOggi().map { m ->
            val fatta = m.id in p.completate
            Voce("${m.nome}: +${m.coin} coin" + if (fatta) " (fatta!)" else "",
                "${m.testo}. " + if (fatta) "Completata." else "${p.progressi[m.id] ?: 0}/${m.quanti}",
                colore = if (fatta) Color.valueOf("66bb6a") else Color.valueOf("6a1b9a"))
        }
        return Finestra("Missioni di oggi", "Tipo del giorno: ${Missioni.tipoDelGiorno(oggi()).nome}. Le missioni si rinnovano a mezzanotte e i coin arrivano da soli.", voci)
    }

    private fun allenatore(libro: Boolean = false): Finestra {
        val voci = Regole.LIVELLI_ABILITA.map { l ->
            val t = p.abilita[l]
            val sotto = when {
                t != null -> "Tipo scelto: ${t.nome}"
                l <= p.livelloAllenatore -> "Da scegliere!"
                else -> "Si sblocca al livello $l"
            }
            val azioni = when {
                t == null && l <= p.livelloAllenatore -> listOf(A("Scegli") { mondo.apri { scegliTipo(l, false) } })
                t != null && libro -> listOf(A("Cambia", p.quanti("libro") > 0) { mondo.apri { scegliTipo(l, true) } })
                else -> emptyList()
            }
            Voce("Livello $l: ${Regole.descrizioneAbilita(l)}", sotto, colore = t?.let { Grafica.coloreTipo(it) } ?: Color.DARK_GRAY, azioni = azioni)
        }
        val testo = "Livello ${p.livelloAllenatore}, esperienza ${p.xpAllenatore}/${Regole.xpPerSalireAllenatore(p.livelloAllenatore)}. " +
            "Medaglie: " + (p.medaglie.joinToString(", ") { Personaggi.palestra(it).nome }.ifEmpty { "nessuna" }) + "." +
            if (libro) " Scegli l'abilità da cambiare con il libro." else ""
        return Finestra("Allenatore", testo, voci)
    }

    private fun scegliTipo(livello: Int, conLibro: Boolean): Finestra = Finestra("Abilità del livello $livello",
        Regole.descrizioneAbilita(livello) + ": per quale tipo?", Tipo.entries.map { t ->
            Voce(t.nome, if (livello == 40) "Cibo: ${Oggetti.CIBO_DEL_TIPO[t]}" else "", colore = Grafica.coloreTipo(t), azioni = listOf(A("Scegli") {
                if (conLibro) p.togliOggetto("libro")
                p.abilita[livello] = t
                mondo.apri { allenatore() }
                fatto("Abilità del livello $livello: ${t.nome}.")
            }))
        })

    private fun palestre(): Finestra {
        val ora = ora()
        val voci = p.palestre.values.sortedBy { if (it.mia) 0 else 1 }.map { s ->
            val chi = when { s.mia -> "Tua"; s.proprietario.isEmpty() -> "Di ${s.def.custode?.nome}"; else -> "Di ${s.proprietario}" }
            val dettagli = gioco.online?.let { o -> ". Difensori ${o.difensori[s.def.id] ?: 0}/3" }
                ?: if (s.mia) ". Difensori ${s.difensori.size}/3, pronti ${p.pendente(s, ora)} coin" else ""
            Voce(s.def.nome, "$chi, ${Personaggi.ZONE[s.def.zona]}$dettagli",
                colore = mondo.colorePalestra(s.def.id))
        }
        return Finestra("Palestre", "Lo stipendio si ritira andando alla palestra. Senza difensori una palestra non rende.", voci)
    }

    fun controllaInviti() {
        if (gioco.online != null) online.controllaInviti()
    }

    /** Per le prove su PC: apre una finestra per nome. */
    fun daNome(nome: String): Finestra = when (nome) {
        "menu" -> menu()
        "trucchi" -> trucchi.menu()
        "trucchi-animali" -> trucchi.daNome("animali")
        "squadra" -> squadra()
        "zaino" -> zaino()
        "missioni" -> missioni()
        "allenatore" -> allenatore()
        "palestre" -> palestre()
        "uova" -> uova()
        "casa" -> casa()
        "negozio" -> negozio("Bepi, negozio di animali", "\"Ciao!\"", Oggetti.negozioAnimali, true)
        "pull" -> pull()
        "pull10" -> risultatoPull(10)
        "catine" -> catine()
        "fermata" -> fermata(fermate(mondo.zona.citta).first().second)
        "treno" -> treno()
        "veterinario" -> veterinario()
        "pieri" -> pieri()
        "giornale" -> giornale()
        "info" -> info(p.squadra.first())
        else -> palestra(nome)
    }
}
