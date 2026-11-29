package animix

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Net
import com.badlogic.gdx.net.HttpRequestBuilder
import com.badlogic.gdx.utils.JsonReader
import com.badlogic.gdx.utils.JsonValue
import java.util.Properties

/** Un errore del server. [rete] = il server non si raggiunge (niente internet). */
class ErroreServer(val messaggio: String, val rete: Boolean)

/**
 * Parla con le funzioni del database su Supabase (POST /rest/v1/rpc/<funzione>).
 * La chiave è quella "publishable": è pubblica, l'app non può leggere le tabelle, solo chiamare le funzioni.
 * Le risposte arrivano sul thread del gioco.
 */
class Server(val url: String, private val chiave: String) {

    fun chiama(funzione: String, argomenti: Map<String, Any?>, ok: (JsonValue) -> Unit, errore: (ErroreServer) -> Unit) {
        val richiesta = HttpRequestBuilder().newRequest()
            .method(Net.HttpMethods.POST)
            .url("$url/rest/v1/rpc/$funzione")
            .header("apikey", chiave)
            .header("Content-Type", "application/json")
            .timeout(15000)
            .content(json(argomenti))
            .build()
        if (chiave.startsWith("eyJ")) richiesta.setHeader("Authorization", "Bearer $chiave")
        Gdx.net.sendHttpRequest(richiesta, object : Net.HttpResponseListener {
            override fun handleHttpResponse(risposta: Net.HttpResponse) {
                val codice = risposta.status.statusCode
                val testo = risposta.resultAsString ?: ""
                Gdx.app.postRunnable {
                    if (codice in 200..299) {
                        // anche numeri e stringhe: li avvolgo in un oggetto per leggerli tutti allo stesso modo
                        val valore = runCatching { JsonReader().parse("{\"v\":${testo.ifBlank { "null" }}}").get("v") }.getOrNull()
                        if (valore != null) ok(valore) else errore(ErroreServer("Risposta strana dal server", false))
                    } else errore(ErroreServer(messaggio(testo, codice), false))
                }
            }

            override fun failed(t: Throwable) {
                Gdx.app.postRunnable { errore(ErroreServer("Nessuna connessione al server", true)) }
            }

            override fun cancelled() {
                Gdx.app.postRunnable { errore(ErroreServer("Richiesta annullata", true)) }
            }
        })
    }

    private fun messaggio(testo: String, codice: Int) =
        runCatching { JsonReader().parse(testo).getString("message") }.getOrNull() ?: "Errore del server ($codice)"

    companion object {
        fun json(m: Map<String, Any?>): String = m.entries.joinToString(",", "{", "}") { (k, v) -> stringa(k) + ":" + valore(v) }

        private fun valore(v: Any?): String = when (v) {
            null -> "null"
            is String -> stringa(v)
            is Boolean, is Int, is Long -> v.toString()
            is Double -> if (v.isFinite()) v.toString() else "0"
            is Float -> if (v.isFinite()) v.toString() else "0"
            else -> stringa(v.toString())
        }

        fun stringa(s: String) = buildString {
            append('"')
            for (c in s) when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
            append('"')
        }

        /** Legge assets/online.properties (url e chiave del progetto). Se manca o è vuoto, il gioco va offline. */
        fun daConfigurazione(): Server? = runCatching {
            val f = Gdx.files.internal("online.properties")
            if (!f.exists()) return null
            val props = Properties()
            f.reader("UTF-8").use { props.load(it) }
            val url = props.getProperty("url", "").trim().trimEnd('/')
            val chiave = props.getProperty("chiave", "").trim()
            if (url.isEmpty() || chiave.isEmpty()) null else Server(url, chiave)
        }.getOrNull()
    }
}
