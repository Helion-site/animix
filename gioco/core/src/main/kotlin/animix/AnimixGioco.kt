package animix

import animix.regole.Catalogo
import animix.regole.Fortuna
import animix.regole.Partita
import animix.regole.Personaggi
import animix.regole.Rarita
import animix.regole.Tempo
import animix.regole.Uovo
import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.utils.BufferUtils
import com.badlogic.gdx.utils.ScreenUtils
import kotlin.random.Random

/** Opzioni di avvio, utili soprattutto su PC per provare il gioco. */
data class Opzioni(
    /** "" = partita normale (salvata sul telefono); per le prove: "chisei", "scelta", "mondo", "lotta" */
    val schermata: String = "",
    /** Se c'è, dopo [frame] fotogrammi salva uno screenshot qui ed esce. */
    val foto: String? = null,
    val frame: Int = 40,
    /** Nella schermata di lotta, quanti turni giocare da soli prima della foto. */
    val turni: Int = 0,
    val seme: Long? = null,
    /** Apre subito un QTE (per provarlo): Mirino, Cerchio, Raffica, ... */
    val qte: String? = null,
    /** Zona di partenza per le prove. */
    val zona: String? = null,
    /** Finestra da aprire nel mondo per le prove (menu, negozio, pull, ...). */
    val finestra: String? = null,
    /** Allenatore da sfidare nella schermata di lotta (per le prove). */
    val contro: String? = null,
    /** Ora finta in millisecondi, per provare la notte. */
    val ora: Long? = null,
    val nome: String = "Silvy",
    /** false = partita di prova: non tocca il salvataggio vero. */
    val salva: Boolean = true,
)

class AnimixGioco(val opzioni: Opzioni = Opzioni()) : Game() {
    lateinit var grafica: Grafica
    lateinit var font: BitmapFont
    lateinit var batch: SpriteBatch
    var mondo: SchermataMondo? = null
        private set
    var partita = Partita()
    val caso: Random = opzioni.seme?.let { Random(it) } ?: Random.Default
    /** Il server, se assets/online.properties è compilato. Nelle prove su PC resta spento. */
    var server: Server? = null
        private set
    /** La parte online, dopo l'accesso. null = si gioca offline. */
    var online: Online? = null
        private set
    private var fotogrammi = 0

    /** Quanto avanti è l'orologio del gioco rispetto all'ora vera (il trucco dell'ora). Non si salva. */
    var avanti = 0L

    fun ora(): Long = (opzioni.ora ?: System.currentTimeMillis()) + avanti

    override fun create() {
        grafica = Grafica()
        font = creaFont() ?: BitmapFont().also {
            it.region.texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
            it.setUseIntegerPositions(true)
            Disegno.FATTORE = 1f
        }
        batch = SpriteBatch()
        when (opzioni.schermata) {
            "chisei" -> setScreen(SchermataChiSei(this))
            "scelta" -> { partita = Partita.nuova(opzioni.nome, ora()); setScreen(SchermataScelta(this)) }
            "mondo" -> {
                partitaDiProva()
                apriMondo()
                opzioni.finestra?.let { f -> mondo!!.apri { mondo!!.azioni.daNome(f) } }
            }
            "lotta" -> {
                partitaDiProva()
                apriMondo()
                val contro = opzioni.contro
                val sfida = if (contro != null) {
                    val a = Personaggi.allenatore(contro)
                    val pal = partita.palestre.values.firstOrNull { it.def.custode?.id == contro }
                    Sfida.Npc(a, a.squadra(caso), pal)
                } else Sfida.Selvatico(Catalogo.incontro("Parchi", partita.mediaLivelli(), caso)!!, "Parchi")
                setScreen(SchermataLotta(this, sfida) { apriMondo() })
            }
            else -> {
                server = Server.daConfigurazione()
                val prefs = Gdx.app.getPreferences(PREFERENZE)
                val nome = prefs.getString("nome", "")
                val password = prefs.getString("password", "")
                if (server != null && nome.isNotEmpty() && password.isNotEmpty()) accedi(nome, password)
                else giocaOffline()
            }
        }
    }

    /** Senza server (o senza internet): la partita salvata sul telefono. */
    private fun giocaOffline(messaggio: String? = null) {
        val salvata = carica()
        if (salvata != null && salvata.iniziata) {
            partita = salvata
            partita.aggiornaGiorno(ora())
            partita.aggiornaCasa(ora())
            apriMondo()
            messaggio?.let { mondo?.mostraMessaggio(it) }
        } else setScreen(SchermataChiSei(this, messaggio))
    }

    /**
     * Accesso al server: la prima volta la password scelta diventa quella del giocatore, dopo il server la controlla.
     * Tra il salvataggio del telefono e quello del server vince il più recente.
     */
    fun accedi(nome: String, password: String) {
        val srv = server ?: return
        setScreen(SchermataChiSei(this, "Collegamento al server...", attesa = true))
        srv.chiama("accedi", mapOf("p_nome" to nome, "p_password" to password), { j ->
            val prefs = Gdx.app.getPreferences(PREFERENZE)
            prefs.putString("nome", nome).putString("password", password).flush()
            online = Online(this, srv, nome, password)
            val locale = carica()?.takeIf { it.nome == nome && it.iniziata }
            val remota = j.getString("partita", null)?.let { runCatching { Partita.carica(it) }.getOrNull() }?.takeIf { it.iniziata }
            val scelta = listOfNotNull(locale, remota).maxByOrNull { it.salvata }
            if (scelta != null) {
                partita = scelta
                partita.online = true
                // le palestre ora sono sul server: i difensori della partita offline tornano a casa
                for (s in partita.palestre.values) {
                    s.difensori.forEach { partita.accogli(it.esemplare) }
                    s.difensori.clear()
                }
                partita.aggiornaGiorno(ora())
                partita.aggiornaCasa(ora())
                apriMondo()
                online?.stato()
            } else {
                partita = Partita.nuova(nome, ora())
                partita.online = true
                setScreen(SchermataScelta(this))
            }
        }) { e ->
            if (e.rete) giocaOffline("Nessuna connessione: giochi offline, la partita si salva sul telefono.")
            else {
                Gdx.app.getPreferences(PREFERENZE).remove("password")
                Gdx.app.getPreferences(PREFERENZE).flush()
                setScreen(SchermataChiSei(this, e.messaggio))
            }
        }
    }

    /**
     * Un font nitido: quello del telefono (Roboto) o del PC, generato alla misura vera dello schermo.
     * Se non c'è, si usa il font di base di libGDX.
     */
    private fun creaFont(): BitmapFont? = runCatching {
        val percorsi = listOf("/system/fonts/Roboto-Regular.ttf", "/system/fonts/DroidSans.ttf", "C:/Windows/Fonts/segoeui.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "/System/Library/Fonts/Supplemental/Arial.ttf")
        val file = percorsi.map { Gdx.files.absolute(it) }.firstOrNull { it.exists() } ?: return@runCatching null
        val k = (Gdx.graphics.height / 360f).coerceIn(1f, 4f)
        val generatore = com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator(file)
        val parametri = com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter().apply {
            size = (15 * k).toInt()
            characters = com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.DEFAULT_CHARS + "àèéìòùÀÈÉÌÒÙáíóúçñ·–—’‘“”…€°×«»"
            minFilter = Texture.TextureFilter.Linear
            magFilter = Texture.TextureFilter.Linear
            shadowOffsetY = maxOf(1, (k * 0.8f).toInt())
            shadowColor = com.badlogic.gdx.graphics.Color(0f, 0f, 0f, 0.4f)
        }
        val f = generatore.generateFont(parametri)
        generatore.dispose()
        f.setUseIntegerPositions(false)
        Disegno.FATTORE = 1f / k
        f.data.setScale(Disegno.FATTORE)
        f
    }.getOrNull()

    /** Una partita già avviata, per provare il gioco su PC senza toccare il salvataggio. */
    private fun partitaDiProva() {
        val ora = ora()
        partita = Partita.nuova(opzioni.nome, ora).apply {
            iniziata = true
            coin = 1500
            for ((nome, livello) in listOf("Rana verde" to 12, "Capriolo" to 11, "Pettirosso" to 12, "Gatto randagio" to 9, "Ragno crociato" to 14)) {
                aggiungiAnimale(Catalogo.specie(nome), livello)
            }
            for (nome in listOf("Riccio", "Passero", "Lepre", "Trota")) casa += nuovo(Catalogo.specie(nome), 6)
            squadra[3].pv = squadra[3].pvMax / 3
            aggiungiOggetto("kit", 2); aggiungiOggetto("snack", 2); aggiungiOggetto("cibo_ACQUA", 1); aggiungiOggetto("fischietto")
            uova += Uovo(Rarita.RARO, ora - 4 * Tempo.GIORNO)
            uova += Uovo(Fortuna.rarita(Fortuna.UOVO_NEGOZIO, caso), ora)
            repeat(14) { aggiungiXpAllenatore(200) }
            abilita[10] = animix.regole.Tipo.ACQUA
            nota("Hai conquistato la palestra di prova!")
            opzioni.zona?.let { zona = it; x = -1; z = -1 }
            val mia = palestre.values.first { it.mia }
            aggiungiDifensore(mia, casa.first(), ora - 6 * Tempo.ORA)
        }
    }

    /** Dalla scelta del nome: online si chiede la password, offline si parte subito. */
    fun nuovaPartita(nome: String) {
        if (server != null) {
            chiediPassword(nome)
            return
        }
        partita = Partita.nuova(nome, ora())
        setScreen(SchermataScelta(this))
    }

    private fun chiediPassword(nome: String) {
        Gdx.input.getTextInput(object : com.badlogic.gdx.Input.TextInputListener {
            override fun input(testo: String) { Gdx.app.postRunnable { accedi(nome, testo.trim()) } }
            override fun canceled() {}
        }, "Password di $nome", "", "La prima volta la scegli tu (almeno 4 caratteri)", com.badlogic.gdx.Input.OnscreenKeyboardType.Password)
    }

    fun apriMondo() {
        val m = mondo ?: SchermataMondo(this).also { mondo = it }
        setScreen(m)
    }

    fun salva() {
        if (!opzioni.salva || !partita.iniziata) return
        partita.salvata = ora() - avanti
        runCatching { Gdx.files.local(FILE).writeString(partita.salva(), false, "UTF-8") }
            .onFailure { Gdx.app.error("Animix", "Salvataggio non riuscito", it) }
        online?.daSalvare = true
    }

    /** Esce dall'account: la prossima volta si sceglie di nuovo chi sei. */
    fun esci() {
        online?.salvaOra()
        Gdx.app.getPreferences(PREFERENZE).clear()
        Gdx.app.getPreferences(PREFERENZE).flush()
        online = null
        mondo?.dispose()
        mondo = null
        setScreen(SchermataChiSei(this))
    }

    private fun carica(): Partita? = runCatching {
        val f = Gdx.files.local(FILE)
        if (f.exists()) Partita.carica(f.readString("UTF-8")) else null
    }.getOrNull()

    override fun pause() {
        super.pause()
        salva()
        online?.salvaOra()
    }

    override fun render() {
        super.render()
        fotogrammi++
        val foto = opzioni.foto
        if (foto != null && fotogrammi == opzioni.frame) {
            salvaFoto(foto)
            Gdx.app.exit()
        }
    }

    private fun salvaFoto(percorso: String) {
        val w = Gdx.graphics.backBufferWidth
        val h = Gdx.graphics.backBufferHeight
        val pixel = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true)
        val pixmap = Pixmap(w, h, Pixmap.Format.RGBA8888)
        BufferUtils.copy(pixel, 0, pixmap.pixels, pixel.size)
        PixmapIO.writePNG(Gdx.files.absolute(percorso), pixmap)
        pixmap.dispose()
    }

    override fun dispose() {
        salva()
        super.dispose()
        mondo?.dispose()
        grafica.dispose()
        font.dispose()
        batch.dispose()
    }

    companion object {
        const val FILE = "animix-salvataggio.txt"
        const val PREFERENZE = "animix"
    }
}
