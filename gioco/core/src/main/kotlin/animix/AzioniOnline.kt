package animix

import animix.regole.Allenatore
import animix.regole.Esemplare
import animix.regole.Oggetti
import animix.regole.Personaggi
import animix.regole.Regole
import com.badlogic.gdx.utils.JsonValue
import kotlin.math.roundToInt

/** Le finestre della parte online: palestre condivise, amici vicini, scambi e sfide. */
class AzioniOnline(private val gioco: AnimixGioco, private val mondo: SchermataMondo, private val azioni: Azioni) {
    private val p get() = gioco.partita
    private val g get() = gioco.grafica
    private val o get() = gioco.online!!
    private fun msg(s: String) = mondo.mostraMessaggio(s)
    private fun A(testo: String, attiva: Boolean = true, fai: () -> Unit) = Voce.Azione(testo, attiva, fai)

    private class DifensoreOnline(val id: Long, val animale: Esemplare, val energia: Double)

    // ---------------------------------------------------------------- palestre condivise

    /** Chiede al server com'è la palestra adesso e apre la finestra. */
    fun apriPalestra(id: String) {
        val def = Personaggi.palestra(id)
        mondo.apri { Finestra(def.nome, "Collegamento al server...") }
        o.chiama("palestra", mapOf("p_id" to id)) { j ->
            if (mondo.titoloFinestra == def.nome) mondo.apri { palestra(id, j) }
        }
    }

    private fun palestra(id: String, j: JsonValue): Finestra {
        val s = p.palestre.getValue(id)
        val def = s.def
        val prop = j.getString("proprietario")
        s.proprietario = if (prop == o.nome) "io" else prop
        val difensori = j.get("difensori").mapNotNull { d ->
            Online.leggiAnimale(d.getString("animale"))?.let { DifensoreOnline(d.getLong("id"), it, d.getDouble("energia")) }
        }
        fun voce(d: DifensoreOnline, azioni: List<Voce.Azione>) = Voce("${d.animale.nome} Lv ${d.animale.livello}",
            "Energia ${(d.energia * 100).roundToInt()}%: Attacco e Velocità al ${((0.3 + 0.7 * d.energia) * 100).roundToInt()}%",
            g.animale(d.animale.specie), azioni = azioni)
        return when {
            prop == o.nome -> {
                val pronti = j.getInt("pronti", 0)
                val voci = difensori.map { d ->
                    voce(d, listOf(
                        A("Cibo") { mondo.apri { scegliCibo(id, d) } },
                        A("Riprendi") {
                            o.chiama("togli_difensore", mapOf("p_difensore" to d.id)) { t ->
                                p.importa(t.asString())?.let { p.accogli(it); msg("${it.nome} torna da te.") }
                                gioco.salva()
                                apriPalestra(id)
                            }
                        },
                    ))
                }
                val testo = "È tua. Stipendio: 1 coin ogni 15 minuti per difensore, al massimo ${Regole.TETTO_GIORNO} al giorno. " +
                    "Oggi hai ritirato ${j.getInt("ritirati_oggi", 0)} coin, ne sono pronti $pronti. Gli altri giocatori possono attaccarla " +
                    "anche quando sei offline: se la perdi, i coin non ritirati si perdono."
                Finestra(def.nome, testo, voci, listOf(
                    A("Ritira $pronti coin", pronti > 0) {
                        o.chiama("ritira", mapOf("p_id" to id)) { n ->
                            p.coin += n.asInt()
                            if (n.asInt() > 0) p.evento("ritiro")
                            gioco.salva()
                            msg("Hai ritirato ${n.asInt()} coin.")
                            apriPalestra(id)
                        }
                    },
                    A("Aggiungi difensore", difensori.size < Regole.MAX_DIFENSORI) {
                        mondo.apri {
                            azioni.scegliAnimale("Chi difende ${def.nome}?", p.squadra + p.casa) { e -> metti(id, e) }
                        }
                    },
                ))
            }
            prop.isEmpty() -> azioni.palestra(id)
            else -> {
                val testo = "È di $prop. " + if (difensori.isEmpty()) "Non ha difensori: puoi prenderla subito." else
                    "Se batti i suoi difensori diventa tua: i difensori tornano a $prop e lui perde i coin non ritirati. " +
                        "I difensori stanchi lottano peggio."
                val bottone = if (difensori.isEmpty()) A("Prendi la palestra") {
                    o.chiama("conquista", mapOf("p_id" to id, "p_vinto" to true)) {
                        p.conquista(s, gioco.ora())
                        gioco.salva()
                        apriPalestra(id)
                    }
                } else A("Attacca") {
                    p.evento("assalto")
                    val livelli = difensori.map { it.animale.livello }
                    val avversario = Allenatore("giocatore_$prop", prop, "Palestra di $prop", def.zona,
                        difensori.map { it.animale.nome }, livelli.min()..livelli.max(), "Questa palestra è mia. Prova a prenderla!")
                    azioni.lotta(Sfida.Npc(avversario, difensori.map { it.animale }, s, difensori.map { it.energia }))
                }
                Finestra(def.nome, testo, difensori.map { voce(it, emptyList()) }, listOf(bottone))
            }
        }
    }

    private fun metti(id: String, e: Esemplare) {
        if (e in p.squadra && p.squadra.size <= 1) { msg("Tieni almeno un animale con te."); return }
        e.cura()
        o.chiama("metti_difensore", mapOf("p_id" to id, "p_animale" to p.testo(e), "p_tipo" to e.tipo.name)) {
            p.squadra.remove(e) || p.casa.remove(e)
            gioco.salva()
            msg("${e.nome} difende ${Personaggi.palestra(id).nome}.")
            apriPalestra(id)
        }
    }

    private fun scegliCibo(id: String, d: DifensoreOnline): Finestra {
        val cibi = Oggetti.tutti.filter { (it.tipo != null || it.id == "snack") && p.quanti(it.id) > 0 }
        val voci = cibi.map { c ->
            val giusto = c.id == "snack" || c.tipo == d.animale.tipo
            Voce("${c.nome} (${p.quanti(c.id)})", if (giusto) "+100% energia" else "+50% energia", icona = g.oggetto(c.id), colore = Grafica.coloreCategoria(c.categoria),
                azioni = listOf(A("Dai") {
                    p.togliOggetto(c.id)
                    o.chiama("nutri", mapOf("p_difensore" to d.id, "p_cibo" to c.id), errore = { e -> p.aggiungiOggetto(c.id); msg(e.messaggio) }) { en ->
                        p.evento("pasto")
                        gioco.salva()
                        msg("${d.animale.nome} mangia ${c.nome}: energia ${(en.asDouble() * 100).roundToInt()}%.")
                        apriPalestra(id)
                    }
                }))
        }
        return Finestra("Cibo per ${d.animale.nome}", "${d.animale.nome} è di tipo ${d.animale.tipo.nome}: vuole ${Oggetti.CIBO_DEL_TIPO[d.animale.tipo]}." +
            if (cibi.isEmpty()) " Non hai cibo: lo vendono Bepi e Mirela." else "", voci, listOf(A("Indietro") { apriPalestra(id) }))
    }

    // ---------------------------------------------------------------- amici vicini

    fun amico(nome: String): Finestra = Finestra(nome,
        "$nome è qui con te. Potete scambiarvi animali e coin, o fare una sfida: scegliete le mosse insieme, senza vedere quella dell'altro.",
        bottoni = listOf(
            A("Scambia") { selezione.clear(); coinOfferti = 0; mondo.apri { componi(nome, null) } },
            A("Sfida", p.inLotta().isNotEmpty()) { proponiSfida(nome) },
        ))

    private val selezione = mutableSetOf<Long>()
    private var coinOfferti = 0

    /** Scegli cosa dare: animali (squadra e casa) e coin. [risposta] = lo scambio a cui rispondi, null se proponi tu. */
    private fun componi(con: String, risposta: Scambio?): Finestra {
        val tutti = p.squadra + p.casa
        val voci = tutti.map { e ->
            val dentro = e.id in selezione
            Voce("${e.nome} Lv ${e.livello}", if (dentro) "Nell'offerta" else if (e in p.squadra) "In squadra" else "A casa", g.animale(e.specie),
                azioni = listOf(A(if (dentro) "Togli" else "Metti") {
                    if (dentro) selezione.remove(e.id) else selezione.add(e.id)
                    mondo.aggiornaFinestra()
                }))
        }
        val testo = (if (risposta != null) "$con ti offre: ${Online.descrivi(risposta.offerta, risposta.coinDa)}. Cosa dai in cambio? " else "Cosa offri a $con? ") +
            "Nell'offerta: ${selezione.size} animali e $coinOfferti coin. Quello che offri resta al server finché lo scambio non si chiude."
        fun coin(n: Int) = A(if (n > 0) "+$n coin" else "$n coin", (coinOfferti + n) in 0..p.coin) { coinOfferti += n; mondo.aggiornaFinestra() }
        return Finestra(if (risposta != null) "Rispondi a $con" else "Scambio con $con", testo, voci, listOf(
            coin(-10), coin(10), coin(100),
            A(if (risposta != null) "Rispondi" else "Proponi", (selezione.isNotEmpty() || coinOfferti > 0) && selezione.size < tutti.size) {
                invia(con, risposta, tutti.filter { it.id in selezione }, coinOfferti)
            },
        ), chiudibile = risposta == null)
    }

    private fun invia(con: String, risposta: Scambio?, animali: List<Esemplare>, coin: Int) {
        // si tolgono subito: restano sul server finché lo scambio non si chiude
        animali.forEach { p.squadra.remove(it) || p.casa.remove(it) }
        if (p.squadra.isEmpty()) p.casa.firstOrNull()?.let { p.casa.remove(it); p.squadra += it }
        p.coin -= coin
        val testo = animali.joinToString("") { p.testo(it) + "\n" }
        val annulla = { e: ErroreServer ->
            animali.forEach { p.accogli(it) }
            p.coin += coin
            gioco.salva()
            msg(e.messaggio)
        }
        if (risposta == null) {
            o.chiama("proponi_scambio", mapOf("p_a" to con, "p_offerta" to testo, "p_coin" to coin), errore = annulla) {
                msg("Proposta inviata a $con: aspetta la risposta.")
            }
        } else {
            o.chiama("rispondi_scambio", mapOf("p_id" to risposta.id, "p_risposta" to testo, "p_coin" to coin), errore = annulla) {
                msg("Risposta inviata: ora decide $con.")
            }
        }
        selezione.clear()
        coinOfferti = 0
        gioco.salva()
        mondo.chiudi()
    }

    private fun chiudiScambio(sc: Scambio, accetta: Boolean) {
        o.chiama("chiudi_scambio", mapOf("p_id" to sc.id, "p_accetta" to accetta)) {
            msg(if (accetta) "Scambio fatto! Quello che ricevi arriva tra pochi secondi." else "Scambio annullato: ognuno si riprende il suo.")
            o.stato()
        }
        mondo.chiudi()
    }

    // ---------------------------------------------------------------- sfide

    private fun proponiSfida(nome: String) {
        val squadra = p.inLotta()
        if (squadra.isEmpty()) { msg("I tuoi animali sono tutti a terra."); return }
        o.chiama("proponi_sfida", mapOf("p_a" to nome, "p_squadra" to o.squadraTesto(squadra))) {
            msg("Hai sfidato $nome: aspetta che accetti.")
        }
        mondo.chiudi()
    }

    private fun iniziaSfida(id: Long) {
        o.chiama("sfida", mapOf("p_id" to id)) { j ->
            if (j.getString("stato") != "accettata") return@chiama
            val da = j.getString("da")
            val a = j.getString("a")
            val sf = Sfida.Giocatore(id, da, a, if (da == o.nome) 0 else 1,
                Online.leggiSquadra(j.getString("squadra_da")), Online.leggiSquadra(j.getString("squadra_a")), j.getLong("seme"))
            if (sf.squadraDa.isEmpty() || sf.squadraA.isEmpty()) return@chiama
            mondo.chiudi()
            gioco.salva()
            gioco.screen = SchermataLotta(gioco, sf) { gioco.apriMondo() }
        }
    }

    // ---------------------------------------------------------------- inviti

    /** Apre da sola la finestra di uno scambio o di una sfida che aspetta te. */
    fun controllaInviti() {
        if (mondo.finestraAperta) return
        for (sc in o.scambi) {
            val chiave = "scambio:${sc.id}:${sc.stato}"
            if (chiave in o.gestiti) continue
            if (sc.a == o.nome && sc.stato == "proposto") {
                o.gestiti += chiave
                mondo.apri {
                    Finestra("Scambio da ${sc.da}", "${sc.da} ti propone uno scambio e ti offre: ${Online.descrivi(sc.offerta, sc.coinDa)}.",
                        bottoni = listOf(
                            A("Scegli cosa dai") { selezione.clear(); coinOfferti = 0; mondo.apri { componi(sc.da, sc) } },
                            A("Rifiuta") { chiudiScambio(sc, false) },
                        ), chiudibile = false)
                }
                return
            }
            if (sc.da == o.nome && sc.stato == "risposto") {
                o.gestiti += chiave
                mondo.apri {
                    Finestra("Risposta di ${sc.a}", "Tu dai: ${Online.descrivi(sc.offerta, sc.coinDa)}.\n${sc.a} dà: ${Online.descrivi(sc.risposta, sc.coinA)}.\nAccetti?",
                        bottoni = listOf(A("Accetta") { chiudiScambio(sc, true) }, A("Rifiuta") { chiudiScambio(sc, false) }), chiudibile = false)
                }
                return
            }
        }
        for (sf in o.sfide) {
            val chiave = "sfida:${sf.id}:${sf.stato}"
            if (chiave in o.gestiti) continue
            if (sf.a == o.nome && sf.stato == "proposta") {
                o.gestiti += chiave
                mondo.apri {
                    Finestra("Sfida da ${sf.da}", "${sf.da} ti sfida! Lottano i tuoi primi 3 animali in piedi, con tutti i PV. " +
                        "Scegliete le mosse insieme: 20 secondi a turno.", bottoni = listOf(
                        A("Accetta", p.inLotta().isNotEmpty()) {
                            o.chiama("rispondi_sfida", mapOf("p_id" to sf.id, "p_accetta" to true, "p_squadra" to o.squadraTesto(p.inLotta()))) {
                                iniziaSfida(sf.id)
                            }
                            mondo.chiudi()
                        },
                        A("Rifiuta") {
                            o.chiama("rispondi_sfida", mapOf("p_id" to sf.id, "p_accetta" to false, "p_squadra" to "")) {}
                            mondo.chiudi()
                        },
                    ), chiudibile = false)
                }
                return
            }
            if (sf.da == o.nome && sf.stato == "accettata") {
                o.gestiti += chiave
                iniziaSfida(sf.id)
                return
            }
        }
    }
}
