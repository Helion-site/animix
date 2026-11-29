package animix.regole

import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/** Il tempo del gioco: è sempre l'ora vera del telefono, in millisecondi. */
object Tempo {
    const val MINUTO = 60_000L
    const val ORA = 60 * MINUTO
    const val GIORNO = 24 * ORA

    private fun locale(ms: Long) = ms + TimeZone.getDefault().getOffset(ms)

    /** Numero del giorno (cambia a mezzanotte, ora locale). */
    fun giorno(ms: Long) = Math.floorDiv(locale(ms), GIORNO)
    fun oraDelGiorno(ms: Long) = (Math.floorMod(locale(ms), GIORNO) / ORA).toInt()
    /** Di notte = dalle 20 alle 6. */
    fun notte(ms: Long) = oraDelGiorno(ms).let { it >= 20 || it < 6 }

    fun durata(ms: Long): String {
        val minuti = max(0L, ms / MINUTO)
        return when {
            minuti >= 24 * 60 -> "${minuti / (24 * 60)} g ${(minuti / 60) % 24} h"
            minuti >= 60 -> "${minuti / 60} h ${minuti % 60} min"
            else -> "$minuti min"
        }
    }
}

/** Un animale che difende una palestra: l'energia scende col tempo. */
class Difensore(val esemplare: Esemplare, var energia: Double, var aggiornato: Long)

/** Come sta una palestra per questo giocatore. */
class StatoPalestra(val def: DefPalestra) {
    /** "" = la tiene ancora il custode o il boss, "io" = è tua, altrimenti il nome di un amico. */
    var proprietario = ""
    val difensori = mutableListOf<Difensore>()
    var accumulati = 0
    var incassoDa = 0L
    var ritiratiOggi = 0
    var giornoRitiro = 0L

    val mia get() = proprietario == "io"
}

class Uovo(val rarita: Rarita, val inizio: Long)

/** Tutto lo stato di una partita: si salva sul telefono come testo (vedi [salva] e [carica]). */
class Partita {
    var nome = ""
    var iniziata = false
    var coin = Regole.COIN_INIZIO
    var livelloAllenatore = 1
        private set
    var xpAllenatore = 0
        private set
    val squadra = mutableListOf<Esemplare>()
    val casa = mutableListOf<Esemplare>()
    val zaino = linkedMapOf<String, Int>()
    val posseduti = mutableSetOf<String>()
    val abilita = sortedMapOf<Int, Tipo>()
    val uova = mutableListOf<Uovo>()
    val palestre: Map<String, StatoPalestra> = Personaggi.palestre.associate { it.id to StatoPalestra(it) }
    val chestAperte = mutableSetOf<String>()
    val battuti = mutableSetOf<String>()
    val ultimaLotta = mutableMapOf<String, Long>()
    val medaglie = mutableSetOf<String>()
    var zona = "parco-stazione"
    var x = -1
    var z = -1
    var abbonamentoBus = 0L
    var abbonamentoTreno = 0L
    var fineCrocchette = 0L
    var fineFischietto = 0L
    var fineMiele = 0L
    var ciotolaZona = ""
    var fineCiotola = 0L
    var integratore = 0
    var giornoMissioni = -1L
    val progressi = mutableMapOf<Int, Int>()
    val completate = mutableSetOf<Int>()
    val tipiOggi = mutableSetOf<Tipo>()
    val parchiOggi = mutableSetOf<String>()
    var giornoPieri = -1L
    var ultimaCuraCasa = 0L
    var giornoVoliera = -1L
    val diario = mutableListOf<String>()
    /** Quando è stata salvata l'ultima volta (per scegliere tra il salvataggio del telefono e quello del server). */
    var salvata = 0L
    /** Giocando online ci sono anche le missioni con gli altri giocatori. Non si salva. */
    var online = false
    private var prossimoId = 1L

    // ---------- animali ----------

    fun nuovo(specie: Specie, livello: Int = 1) = Esemplare(specie, livello, id = prossimoId++)

    fun tutti(): List<Esemplare> = squadra + casa + palestre.values.flatMap { p -> if (p.mia) p.difensori.map { it.esemplare } else emptyList() }

    /** I primi 3 animali in piedi della squadra: sono quelli che lottano. */
    fun inLotta() = squadra.filter { it.pv > 0 }.take(Regole.IN_LOTTA)

    fun mediaLivelli() = (inLotta().ifEmpty { squadra }).map { it.livello }.average().let { if (it.isNaN()) 1 else it.roundToInt() }.coerceAtLeast(1)

    /**
     * Un animale nuovo (cattura, pull, uovo). Se hai già la specie, diventa esperienza per quello di livello più alto
     * (Tabelle/Numeri di gioco, doppioni). Restituisce cosa è successo, da mostrare.
     */
    fun aggiungiAnimale(specie: Specie, livello: Int = 1): String {
        val gia = tutti().filter { it.specie == specie }.maxByOrNull { it.livello }
        if (gia != null) {
            val xp = Regole.XP_DOPPIONE.getValue(specie.rarita)
            val saliti = aggiungiXp(gia, xp)
            return "Hai già ${specie.nome}: il doppione diventa $xp di esperienza" +
                if (saliti > 0) " e sale al livello ${gia.livello}!" else "."
        }
        val e = nuovo(specie, livello)
        return if (squadra.size < Regole.SQUADRA_MAX) { squadra += e; "${e.nome} entra nella tua squadra!" }
        else { casa += e; "${e.nome} va a casa: in giro porti già ${Regole.SQUADRA_MAX} animali." }
    }

    /** Esperienza a un animale, contando le missioni di allenamento. */
    fun aggiungiXp(e: Esemplare, punti: Int): Int {
        val saliti = e.aggiungiXp(punti)
        if (saliti > 0) evento("livello")
        return saliti
    }

    fun aggiungiXpAllenatore(punti: Int): Int {
        var saliti = 0
        xpAllenatore += punti
        while (livelloAllenatore < Regole.LIVELLO_MAX && xpAllenatore >= Regole.xpPerSalireAllenatore(livelloAllenatore)) {
            xpAllenatore -= Regole.xpPerSalireAllenatore(livelloAllenatore)
            livelloAllenatore++
            saliti++
        }
        return saliti
    }

    // ---------- abilità ----------

    fun abilitaDaScegliere() = Regole.LIVELLI_ABILITA.filter { it <= livelloAllenatore && it !in abilita }

    /** +5% danni e difesa per le abilità del livello 10 e 50 dello stesso tipo dell'animale. */
    fun bonusLotta(t: Tipo) = 1.0 + 0.05 * listOf(10, 50).count { abilita[it] == t }

    // ---------- zaino e negozio ----------

    fun quanti(id: String) = zaino[id] ?: 0
    fun capienza() = if ("zaino" in posseduti) Regole.ZAINO_GRANDE else Regole.ZAINO
    fun pienoZaino() = zaino.values.sum()

    fun aggiungiOggetto(id: String, n: Int = 1): Boolean {
        if (pienoZaino() + n > capienza()) return false
        zaino[id] = quanti(id) + n
        return true
    }

    fun togliOggetto(id: String): Boolean {
        val q = quanti(id)
        if (q <= 0) return false
        if (q == 1) zaino.remove(id) else zaino[id] = q - 1
        return true
    }

    fun prezzo(o: Oggetto): Int =
        if (o.tipo != null && abilita[40] == o.tipo) (o.prezzo * 0.95).roundToInt() else o.prezzo

    fun compra(o: Oggetto): String {
        val p = prezzo(o)
        if (!o.consumabile && o.id in posseduti) return "Hai già ${o.nome}."
        if (coin < p) return "Non hai abbastanza coin: ne servono $p."
        if (o.consumabile && !aggiungiOggetto(o.id)) return "Lo zaino è pieno (${capienza()} oggetti)."
        if (!o.consumabile) posseduti += o.id
        coin -= p
        return "Hai comprato ${o.nome}."
    }

    // ---------- uova ----------

    fun prontoUovo(u: Uovo): Long =
        u.inizio + (Fortuna.giorniUovo(u.rarita) * Tempo.GIORNO * (if ("lampada" in posseduti) 0.5 else 1.0)).toLong()

    fun schiudi(u: Uovo, caso: Random): String {
        uova.remove(u)
        val specie = Fortuna.specieA(u.rarita, caso)
        return "Dall'uovo esce ${specie.nome} (${specie.rarita.nome.lowercase()})! " + aggiungiAnimale(specie)
    }

    // ---------- palestre ----------

    /** Aggiorna l'energia di un difensore fino a [ora]: −2,5% all'ora, metà con il miele, −5% con l'abilità del 30. */
    fun aggiornaEnergia(d: Difensore, ora: Long) {
        if (ora <= d.aggiornato) return
        val ore = (ora - d.aggiornato).toDouble() / Tempo.ORA
        val conMiele = max(0L, min(ora, fineMiele) - d.aggiornato).toDouble() / Tempo.ORA
        val ritmo = Regole.ENERGIA_ORA * (if (abilita[30] == d.esemplare.tipo) 0.95 else 1.0)
        d.energia = (d.energia - ritmo * (ore - conMiele.coerceAtMost(ore) / 2)).coerceIn(0.0, 1.0)
        d.aggiornato = ora
    }

    private fun giornoRitiro(p: StatoPalestra, ora: Long) {
        val g = Tempo.giorno(ora)
        if (p.giornoRitiro != g) { p.giornoRitiro = g; p.ritiratiOggi = 0 }
    }

    /** Coin pronti da ritirare: 1 ogni 15 minuti per difensore, al massimo 50 al giorno. */
    fun pendente(p: StatoPalestra, ora: Long): Int {
        if (!p.mia) return 0
        giornoRitiro(p, ora)
        val intervalli = floor((ora - p.incassoDa).toDouble() / (Regole.STIPENDIO_MINUTI * Tempo.MINUTO)).toInt().coerceAtLeast(0)
        return min(Regole.TETTO_GIORNO - p.ritiratiOggi, p.accumulati + intervalli * p.difensori.size).coerceAtLeast(0)
    }

    /** Ferma il conto prima di cambiare i difensori, così lo stipendio già fatto non si perde. */
    private fun fissa(p: StatoPalestra, ora: Long) {
        p.accumulati = pendente(p, ora)
        p.incassoDa = ora
    }

    fun ritira(p: StatoPalestra, ora: Long): Int {
        val n = pendente(p, ora)
        coin += n
        p.ritiratiOggi += n
        p.accumulati = 0
        p.incassoDa = ora
        if (n > 0) evento("ritiro")
        return n
    }

    fun aggiungiDifensore(p: StatoPalestra, e: Esemplare, ora: Long): String {
        if (!p.mia) return "La palestra non è tua."
        if (p.difensori.size >= Regole.MAX_DIFENSORI) return "Ci sono già ${Regole.MAX_DIFENSORI} difensori."
        if (squadra.size <= 1 && e in squadra) return "Tieni almeno un animale con te."
        fissa(p, ora)
        squadra.remove(e) || casa.remove(e)
        e.cura()
        p.difensori += Difensore(e, 1.0, ora)
        return "${e.nome} difende ${p.def.nome}."
    }

    fun togliDifensore(p: StatoPalestra, d: Difensore, ora: Long): String {
        fissa(p, ora)
        p.difensori.remove(d)
        if (squadra.size < Regole.SQUADRA_MAX) squadra += d.esemplare else casa += d.esemplare
        return "${d.esemplare.nome} torna da te."
    }

    /** Cibo a un difensore: +50% energia, +100% se è il cibo del suo tipo; lo snack +100% sempre. */
    fun nutri(d: Difensore, cibo: String, ora: Long): String {
        if (!togliOggetto(cibo)) return "Non hai ${Oggetti.da(cibo).nome}."
        aggiornaEnergia(d, ora)
        val o = Oggetti.da(cibo)
        val piu = if (cibo == "snack" || o.tipo == d.esemplare.tipo) 1.0 else 0.5
        d.energia = min(1.0, d.energia + piu)
        evento("pasto")
        return "${d.esemplare.nome} mangia ${o.nome}: energia ${(d.energia * 100).roundToInt()}%."
    }

    /** Hai vinto contro chi teneva la palestra: ora è tua, vuota. I difensori del custode non tornano. */
    fun conquista(p: StatoPalestra, ora: Long) {
        p.proprietario = "io"
        p.difensori.clear()
        p.accumulati = 0
        p.incassoDa = ora
        evento("conquista")
        if (p.def.genere == GenerePalestra.BOSS) medaglie += p.def.id
        nota("Hai conquistato ${p.def.nome}!")
    }

    // ---------- casa ----------

    /** A casa gli animali guariscono in 8 ore (4 con la cuccia); la voliera dà esperienza ogni giorno. */
    fun aggiornaCasa(ora: Long) {
        if (ultimaCuraCasa == 0L) ultimaCuraCasa = ora
        val ore = if ("cuccia" in posseduti) Regole.ORE_CURA_CASA_CUCCIA else Regole.ORE_CURA_CASA
        val parte = (ora - ultimaCuraCasa).toDouble() / (ore * Tempo.ORA)
        if (parte > 0) {
            for (e in casa) e.pv = min(e.pvMax, e.pv + (e.pvMax * parte).roundToInt().coerceAtLeast(if (parte > 0.01) 1 else 0))
            ultimaCuraCasa = ora
        }
        val g = Tempo.giorno(ora)
        if ("voliera" in posseduti && giornoVoliera in 0 until g) {
            val giorni = (g - giornoVoliera).toInt().coerceAtMost(7)
            for (e in casa) if (e.livello < Regole.VOLIERA_FINO_A) e.aggiungiXp(Regole.VOLIERA_XP * giorni)
        }
        giornoVoliera = g
    }

    /** Tutta la squadra è a terra: si torna a casa con metà dei PV. */
    fun sconfitta() {
        for (e in squadra) e.pv = max(e.pv, e.pvMax / 2)
        zona = Personaggi.GIOCATORI[nome] ?: "parco-stazione"
        x = -1; z = -1
    }

    // ---------- missioni ----------

    fun aggiornaGiorno(ora: Long) {
        val g = Tempo.giorno(ora)
        if (g != giornoMissioni) {
            giornoMissioni = g
            progressi.clear(); completate.clear(); tipiOggi.clear(); parchiOggi.clear()
        }
    }

    fun missioniDiOggi() = Missioni.delGiorno(giornoMissioni, online)

    /** Messaggi delle missioni appena completate (con i coin già dati). */
    val annunci = mutableListOf<String>()

    fun evento(chiave: String, n: Int = 1) {
        for (m in missioniDiOggi()) {
            if (m.chiave != chiave || m.id in completate) continue
            progressi[m.id] = min(m.quanti, (progressi[m.id] ?: 0) + n)
            if (progressi.getValue(m.id) >= m.quanti) {
                completate += m.id
                coin += m.coin
                annunci += "Missione completata: ${m.nome} (+${m.coin} coin)"
                if (m.chiave != "tuttofare") evento("tuttofare")
            }
        }
    }

    fun nota(s: String) {
        diario.add(0, s)
        while (diario.size > 12) diario.removeAt(diario.size - 1)
    }

    // ---------- animali come testo (server, scambi, palestre online) ----------

    /** "id|specie|livello|xp|pv|pettorina" */
    fun testo(e: Esemplare) = listOf(e.id, e.specie.nome, e.livello, e.xp, e.pv, e.pettorina).joinToString("|")

    /** Un animale arrivato da fuori (scambio, palestra persa): prende un numero nuovo. null se il testo non va. */
    fun importa(t: String): Esemplare? = runCatching {
        val parti = t.trim().split('|')
        Esemplare(Catalogo.specie(parti[1]), parti[2].toInt(), parti[3].toInt(), prossimoId++, parti[5].toBoolean())
            .also { it.pv = parti[4].toInt().coerceIn(0, it.pvMax) }
    }.getOrNull()

    /** Mette un animale arrivato da fuori in squadra, se c'è posto, o a casa. */
    fun accogli(e: Esemplare) {
        if (squadra.size < Regole.SQUADRA_MAX) squadra += e else casa += e
    }

    // ---------- salvataggio ----------

    fun salva(): String = buildString {
        fun riga(k: String, v: Any) = append(k).append('=').append(v).append('\n')
        riga("versione", 1)
        riga("salvata", salvata)
        riga("nome", nome); riga("iniziata", iniziata); riga("coin", coin)
        riga("livello", livelloAllenatore); riga("xp", xpAllenatore)
        riga("prossimoId", prossimoId)
        riga("zona", zona); riga("x", x); riga("z", z)
        fun animale(dove: String, e: Esemplare) =
            riga("animale", listOf(dove, e.id, e.specie.nome, e.livello, e.xp, e.pv, e.pettorina).joinToString("|"))
        squadra.forEach { animale("s", it) }
        casa.forEach { animale("c", it) }
        for (p in palestre.values) {
            riga("palestra", listOf(p.def.id, p.proprietario, p.accumulati, p.incassoDa, p.ritiratiOggi, p.giornoRitiro).joinToString("|"))
            for (d in p.difensori) animale("p:${p.def.id}:${d.energia}:${d.aggiornato}", d.esemplare)
        }
        for ((id, n) in zaino) riga("oggetto", "$id|$n")
        if (posseduti.isNotEmpty()) riga("posseduti", posseduti.joinToString("|"))
        for ((l, t) in abilita) riga("abilita", "$l|${t.name}")
        for (u in uova) riga("uovo", "${u.rarita.name}|${u.inizio}")
        if (chestAperte.isNotEmpty()) riga("chest", chestAperte.joinToString("|"))
        if (battuti.isNotEmpty()) riga("battuti", battuti.joinToString("|"))
        for ((id, g) in ultimaLotta) riga("rivincita", "$id|$g")
        if (medaglie.isNotEmpty()) riga("medaglie", medaglie.joinToString("|"))
        riga("bus", abbonamentoBus); riga("treno", abbonamentoTreno)
        riga("crocchette", fineCrocchette); riga("fischietto", fineFischietto); riga("miele", fineMiele)
        riga("ciotola", "$ciotolaZona|$fineCiotola"); riga("integratore", integratore)
        riga("giornoMissioni", giornoMissioni)
        for ((id, n) in progressi) riga("progresso", "$id|$n")
        if (completate.isNotEmpty()) riga("completate", completate.joinToString("|"))
        if (tipiOggi.isNotEmpty()) riga("tipiOggi", tipiOggi.joinToString("|") { it.name })
        if (parchiOggi.isNotEmpty()) riga("parchiOggi", parchiOggi.joinToString("|"))
        riga("giornoPieri", giornoPieri); riga("curaCasa", ultimaCuraCasa); riga("voliera", giornoVoliera)
        for (d in diario.reversed()) riga("diario", d.replace('\n', ' '))
    }

    companion object {
        /** Una partita nuova: la palestra di casa di [nome] è sua, quelle degli amici sono loro. */
        fun nuova(nome: String, ora: Long): Partita = Partita().apply {
            this.nome = nome
            zona = Personaggi.GIOCATORI[nome] ?: "parco-stazione"
            for (p in palestre.values) {
                val di = p.def.casaDi
                if (di != null) p.proprietario = if (di == nome) "io" else di
                p.incassoDa = ora
            }
            aggiungiOggetto("crocchette", 3)
            aggiungiOggetto("brodo", 2)
            ultimaCuraCasa = ora
            aggiornaGiorno(ora)
        }

        fun carica(testo: String): Partita {
            val p = Partita()
            for (linea in testo.lines()) {
                val i = linea.indexOf('=')
                if (i <= 0) continue
                val k = linea.substring(0, i)
                val v = linea.substring(i + 1)
                val parti = v.split('|')
                runCatching {
                    when (k) {
                        "nome" -> p.nome = v
                        "salvata" -> p.salvata = v.toLong()
                        "iniziata" -> p.iniziata = v.toBoolean()
                        "coin" -> p.coin = v.toInt()
                        "livello" -> p.livelloAllenatore = v.toInt()
                        "xp" -> p.xpAllenatore = v.toInt()
                        "prossimoId" -> p.prossimoId = v.toLong()
                        "zona" -> p.zona = v
                        "x" -> p.x = v.toInt()
                        "z" -> p.z = v.toInt()
                        "animale" -> {
                            val e = Esemplare(Catalogo.specie(parti[2]), parti[3].toInt(), parti[4].toInt(), parti[1].toLong(), parti[6].toBoolean())
                            e.pv = parti[5].toInt().coerceIn(0, e.pvMax)
                            val dove = parti[0]
                            when {
                                dove == "s" -> p.squadra += e
                                dove == "c" -> p.casa += e
                                dove.startsWith("p:") -> {
                                    val d = dove.split(':')
                                    p.palestre.getValue(d[1]).difensori += Difensore(e, d[2].toDouble(), d[3].toLong())
                                }
                            }
                        }
                        "palestra" -> p.palestre[parti[0]]?.apply {
                            proprietario = parti[1]; accumulati = parti[2].toInt(); incassoDa = parti[3].toLong()
                            ritiratiOggi = parti[4].toInt(); giornoRitiro = parti[5].toLong()
                        }
                        "oggetto" -> p.zaino[parti[0]] = parti[1].toInt()
                        "posseduti" -> p.posseduti += parti
                        "abilita" -> p.abilita[parti[0].toInt()] = Tipo.valueOf(parti[1])
                        "uovo" -> p.uova += Uovo(Rarita.valueOf(parti[0]), parti[1].toLong())
                        "chest" -> p.chestAperte += parti
                        "battuti" -> p.battuti += parti
                        "rivincita" -> p.ultimaLotta[parti[0]] = parti[1].toLong()
                        "medaglie" -> p.medaglie += parti
                        "bus" -> p.abbonamentoBus = v.toLong()
                        "treno" -> p.abbonamentoTreno = v.toLong()
                        "crocchette" -> p.fineCrocchette = v.toLong()
                        "fischietto" -> p.fineFischietto = v.toLong()
                        "miele" -> p.fineMiele = v.toLong()
                        "ciotola" -> { p.ciotolaZona = parti[0]; p.fineCiotola = parti[1].toLong() }
                        "integratore" -> p.integratore = v.toInt()
                        "giornoMissioni" -> p.giornoMissioni = v.toLong()
                        "progresso" -> p.progressi[parti[0].toInt()] = parti[1].toInt()
                        "completate" -> p.completate += parti.map { it.toInt() }
                        "tipiOggi" -> p.tipiOggi += parti.map { Tipo.valueOf(it) }
                        "parchiOggi" -> p.parchiOggi += parti
                        "giornoPieri" -> p.giornoPieri = v.toLong()
                        "curaCasa" -> p.ultimaCuraCasa = v.toLong()
                        "voliera" -> p.giornoVoliera = v.toLong()
                        "diario" -> p.nota(v)
                    }
                }
            }
            return p
        }
    }
}
