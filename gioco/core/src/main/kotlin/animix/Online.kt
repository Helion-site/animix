package animix

import animix.regole.Catalogo
import animix.regole.Esemplare
import com.badlogic.gdx.utils.JsonValue

class Amico(val nome: String, val x: Int, val z: Int)

class Scambio(val id: Long, val da: String, val a: String, val offerta: String, val coinDa: Int,
              val risposta: String, val coinA: Int, val stato: String)

class SfidaAperta(val id: Long, val da: String, val a: String, val stato: String)

/**
 * La parte online: si è entrati con nome e password, e ogni 5 secondi si chiede al server lo stato del mondo
 * (amici vicini, palestre, notizie, scambi, sfide). Il salvataggio va sul server ogni 30 secondi.
 * Il server controlla la password a ogni chiamata.
 */
class Online(private val gioco: AnimixGioco, val server: Server, val nome: String, private val password: String) {
    var amici = listOf<Amico>()
        private set
    var collegati = listOf<String>()
        private set
    var notizie = listOf<String>()
        private set
    var scambi = listOf<Scambio>()
        private set
    var sfide = listOf<SfidaAperta>()
        private set
    /** Difensori per palestra, secondo il server. */
    val difensori = mutableMapOf<String, Int>()
    var connesso = true
        private set
    var daSalvare = false

    private var ultimaNotizia = -1L
    private var tempo = 5f
    private var tempoSalva = 0f
    private var inCorso = false
    /** Scambi e sfide già mostrati, per non riaprire la stessa finestra. */
    val gestiti = mutableSetOf<String>()

    private val p get() = gioco.partita

    fun chiama(funzione: String, argomenti: Map<String, Any?> = emptyMap(), errore: ((ErroreServer) -> Unit)? = null, ok: (JsonValue) -> Unit) {
        server.chiama(funzione, mapOf("p_nome" to nome, "p_password" to password) + argomenti, ok) { e ->
            if (e.rete) connesso = false
            if (errore != null) errore(e) else gioco.mondo?.mostraMessaggio(e.messaggio)
        }
    }

    fun aggiorna(delta: Float) {
        tempo += delta
        tempoSalva += delta
        if (tempo >= 5f && !inCorso) { tempo = 0f; stato() }
        if (tempoSalva >= 30f && daSalvare) { tempoSalva = 0f; salvaOra() }
    }

    fun salvaOra() {
        daSalvare = false
        val miele = if (p.fineMiele > gioco.ora()) p.fineMiele else 0L
        chiama("salva_partita", mapOf(
            "p_partita" to p.salva(), "p_salvata" to p.salvata,
            "p_tipo_riposo" to (p.abilita[30]?.name ?: ""), "p_miele_fino" to miele,
        ), errore = { daSalvare = true }) {}
    }

    fun stato() {
        inCorso = true
        chiama("stato", mapOf("p_zona" to p.zona, "p_x" to p.x, "p_z" to p.z), errore = { e ->
            inCorso = false
            if (e.rete) connesso = false
        }) { j ->
            inCorso = false
            connesso = true
            applica(j)
        }
    }

    private fun applica(j: JsonValue) {
        val mondo = gioco.mondo
        amici = j.get("amici").map { Amico(it.getString("nome"), it.getInt("x"), it.getInt("z")) }
        collegati = j.get("online").map { it.asString() }
        for (g in j.get("palestre")) {
            val id = g.getString("id")
            val s = p.palestre[id] ?: continue
            val prop = g.getString("proprietario")
            val prima = s.proprietario
            s.proprietario = if (prop == nome) "io" else prop
            difensori[id] = g.getInt("difensori")
            if (prima == "io" && s.proprietario != "io") mondo?.mostraMessaggio("${prop.ifEmpty { "Qualcuno" }} ti ha preso ${s.def.nome}!")
        }
        val nuove = j.get("notizie").map { it.getLong("id") to it.getString("testo") }
        notizie = nuove.map { it.second }
        val ultima = nuove.maxOfOrNull { it.first } ?: ultimaNotizia
        if (ultimaNotizia >= 0) nuove.filter { it.first > ultimaNotizia }.reversed().forEach { mondo?.mostraMessaggio(it.second) }
        ultimaNotizia = ultima

        // difensori tornati da palestre perse, e quello che arriva dagli scambi
        for (riga in j.getString("restituire", "").lines().filter { it.isNotBlank() }) {
            p.importa(riga)?.let { p.accogli(it); mondo?.mostraMessaggio("${it.nome} torna da te: ha perso la palestra.") }
        }
        val consegne = j.getString("consegne", "").lines().filter { it.isNotBlank() }.mapNotNull { p.importa(it) }
        val coin = j.getInt("coin", 0)
        if (consegne.isNotEmpty() || coin > 0) {
            consegne.forEach { p.accogli(it) }
            p.coin += coin
            mondo?.mostraMessaggio("Scambio: ricevi " + (consegne.map { "${it.nome} Lv ${it.livello}" } +
                (if (coin > 0) listOf("$coin coin") else emptyList())).joinToString(", ") + ".")
        }
        repeat(j.getInt("difese", 0)) { p.evento("muro") }

        scambi = j.get("scambi").map {
            Scambio(it.getLong("id"), it.getString("da"), it.getString("a"), it.getString("offerta"), it.getInt("coin_da"),
                it.getString("risposta"), it.getInt("coin_a"), it.getString("stato"))
        }
        sfide = j.get("sfide").map { SfidaAperta(it.getLong("id"), it.getString("da"), it.getString("a"), it.getString("stato")) }
        if (consegne.isNotEmpty() || coin > 0 || j.getString("restituire", "").isNotBlank()) gioco.salva()
        mondo?.dopoStato()
    }

    // ---------------------------------------------------------------- animali come testo

    /** Una squadra per una sfida: "id|specie|livello|xp|pv|pettorina|bonus" per riga. */
    fun squadraTesto(lista: List<Esemplare>) = lista.joinToString("\n") { p.testo(it) + "|" + p.bonusLotta(it.tipo) }

    companion object {
        /** Un animale da "id|specie|livello|xp|pv|pettorina", con il suo numero. */
        fun leggiAnimale(t: String): Esemplare? = runCatching {
            val x = t.trim().split('|')
            Esemplare(Catalogo.specie(x[1]), x[2].toInt(), x[3].toInt(), x[0].toLong(), x[5].toBoolean())
        }.getOrNull()

        fun leggiSquadra(testo: String): List<Pair<Esemplare, Double>> = testo.lines().filter { it.isNotBlank() }.mapNotNull { riga ->
            runCatching {
                val x = riga.split('|')
                Esemplare(Catalogo.specie(x[1]), x[2].toInt(), x[3].toInt(), x[0].toLong(), x[5].toBoolean()) to x[6].toDouble()
            }.getOrNull()
        }

        /** "Riccio Lv 5, Lepre Lv 3" da un elenco di animali in testo. */
        fun descrivi(testo: String, coin: Int): String {
            val animali = testo.lines().filter { it.isNotBlank() }.mapNotNull { r -> r.split('|').takeIf { it.size > 2 }?.let { "${it[1]} Lv ${it[2]}" } }
            val tutto = animali + if (coin > 0) listOf("$coin coin") else emptyList()
            return tutto.joinToString(", ").ifEmpty { "niente" }
        }
    }
}
