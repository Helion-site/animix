package animix

import animix.regole.Catalogo
import animix.regole.GenerePalestra
import animix.regole.Personaggi
import animix.regole.Regole
import animix.regole.Tempo
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.input.GestureDetector
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.VertexAttributes.Usage
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute
import com.badlogic.gdx.graphics.g3d.decals.CameraGroupStrategy
import com.badlogic.gdx.graphics.g3d.decals.Decal
import com.badlogic.gdx.graphics.g3d.decals.DecalBatch
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.Plane
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.viewport.FitViewport
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Il mondo in 2.5D. Ogni zona è una mappa PNG del vault, casella per casella: si cammina solo lì.
 * Il suolo ha i colori del PNG, gli edifici sono alzati, alberi e personaggi sono figure piatte girate verso la telecamera.
 * Ci si muove con il joystick (o le frecce/WASD, o toccando dove andare). La posizione è solo nel gioco: niente GPS.
 */
class SchermataMondo(val gioco: AnimixGioco) : ScreenAdapter() {
    private val g = gioco.grafica
    private val p get() = gioco.partita
    var zona: Zona = Zona.da(if (Zona.esiste(p.zona)) p.zona else Personaggi.GIOCATORI[p.nome] ?: "parco-stazione")
        private set
    private val cam = PerspectiveCamera(38f, 1f, 1f)
    private val modelBatch = ModelBatch()
    private var luci = Environment()
    private val pezzi = HashMap<Int, Pezzo>()
    private var torre: Model? = null
    private val torri = mutableMapOf<String, ModelInstance>()
    private val decalBatch = DecalBatch(CameraGroupStrategy(cam))
    private val figureCose = mutableListOf<Decal>()
    private val giocatore = Decal.newDecal(0.78f, 1.3f, TextureRegion(g.allenatore), true)
    private val ombra = Decal.newDecal(0.8f, 0.4f, TextureRegion(g.ombra), true).apply { rotateX(-90f) }
    private val figureAmici = mutableMapOf<String, Decal>()

    /** La gente che passeggia: cammina per conto suo e, se la tocchi, dice qualcosa. */
    private class Passante(var x: Float, var z: Float, val figura: Decal, val cane: Decal?, val frase: String) {
        val percorso = ArrayDeque<Pair<Int, Int>>()
        var pausa = 0f
    }
    private val passanti = mutableListOf<Passante>()
    private val frasi = listOf(
        "Mandi! Bella giornata, eh?", "Attento all'erba alta: ieri mi è saltato fuori un riccio!",
        "Il bus è sempre in ritardo quando hai fretta.", "Hai già fatto le missioni di oggi?",
        "Dicono che al Castello ci sia un animale fortissimo.", "Il mio cane ha paura dei piccioni.",
        "Vado a prendermi un frico, ho una fame...", "Sto andando in stazione, ciao!",
        "I difensori rendono di più se gli dai il cibo giusto.", "Di notte in centro girano animali strani...",
        "Hai mai provato a scambiare animali con un amico?", "Ieri ho visto uno scoiattolo rosso!",
        "Bella squadra! Si vede che li alleni.", "Se trovi una chest grande, dentro c'è un uovo.",
        "Nonno Pieri sa sempre dove sono gli animali rari.", "Che caldo oggi, meno male che c'è l'ombra degli alberi.",
    )
    private var fbo: FrameBuffer? = null
    private var fboLargo = 0
    private var fboAlto = 0

    private val uiCam = OrthographicCamera()
    val vista = FitViewport(640f, 360f, uiCam)
    val d = Disegno(gioco.batch, gioco.font, g)
    private val tocco = Vector2()
    private val proiezione = Vector3()

    private val pos = Vector2()
    var casella = 0 to 0
        private set
    private val percorso = ArrayDeque<Pair<Int, Int>>()
    private var verso: Cosa? = null
    private var camX = 0f
    private var camZ = 0f
    private var tempo = 0f

    // joystick: dove si appoggia il pollice e quanto spinge (da -1 a 1)
    private val baseJoy = Vector2(72f, 74f)
    private val centroJoy = Vector2(72f, 74f)
    private val spinta = Vector2()
    private var dito = -1
    private val raggioJoy = 44f

    /** La zona appena lasciata: non ci si rientra finché non ci si allontana un po'. */
    private var bloccata: String? = null
    private var cartina: Texture? = null
    private var vicina: Cosa? = null

    private var mappaGrande = false
    private var mappaCitta = false
    private var mappaTex: Texture? = null
    private var mappaFile = ""
    private var mappaScala = 1f
    private var zoomMappa = 1f
    /** La spunta sulla mappa: ombre dove non si può andare. */
    private var ombreMappa = false
    private val ombre = mutableMapOf<String, Texture>()
    private var zoomInizio = 1f
    private val spostaMappa = Vector2()

    /** Dopo una lotta, qualche passo tranquillo: niente animali uno dietro l'altro. */
    private var passiTranquilli = 0

    /** Due dita per ingrandire la mappa, un dito per spostarla, doppio tocco per tornare normale. */
    private val gesti = GestureDetector(object : GestureDetector.GestureAdapter() {
        override fun touchDown(x: Float, y: Float, pointer: Int, button: Int): Boolean {
            zoomInizio = zoomMappa
            return false
        }

        override fun zoom(iniziale: Float, distanza: Float): Boolean {
            if (!mappaGrande || iniziale <= 0f) return false
            zoomMappa = (zoomInizio * distanza / iniziale).coerceIn(1f, 8f)
            return true
        }

        override fun pan(x: Float, y: Float, dx: Float, dy: Float): Boolean {
            if (!mappaGrande) return false
            val k = vista.worldWidth / vista.screenWidth.coerceAtLeast(1)
            spostaMappa.add(dx * k, -dy * k)
            return true
        }

        override fun tap(x: Float, y: Float, count: Int, button: Int): Boolean {
            if (!mappaGrande || count < 2) return false
            zoomMappa = if (zoomMappa > 1.5f) 1f else 3f
            spostaMappa.setZero()
            return true
        }
    })

    private val messaggi = ArrayDeque<String>()
    private var tempoMessaggio = 0f
    private val caso = gioco.caso
    private var notte = false
    private var tempoSalva = 0f

    /** La finestra aperta (menu, negozio, ...) e come ricostruirla quando cambia qualcosa. */
    private var finestra: Finestra? = null
    private var ricostruisci: (() -> Finestra)? = null
    val azioni = Azioni(gioco, this)

    private val bottoniHud = listOf(
        Bottone(552f, 214f, 82f, 26f, "Menu", Tema.BLU) { apri { azioni.menu() } },
        Bottone(552f, 184f, 82f, 26f, "Squadra", Tema.VERDE) { apri { azioni.squadra() } },
        Bottone(552f, 154f, 82f, 26f, "Zaino", Color.valueOf("00897b")) { apri { azioni.zaino() } },
        Bottone(552f, 124f, 82f, 26f, "Missioni", Color.valueOf("7b3fbf")) { apri { azioni.missioni() } },
        Bottone(552f, 94f, 82f, 26f, "Mappa", Color.valueOf("546e7a")) { apriMappa() },
    )

    init {
        // un salvataggio delle mappe vecchie: si riparte da casa
        if (!Zona.esiste(p.zona)) { p.x = -1; p.z = -1 }
        entraInZona(zona.id, p.x, p.z, primaVolta = true)
    }

    // ---------------------------------------------------------------- finestre e messaggi

    val finestraAperta get() = finestra != null || mappaGrande
    val titoloFinestra get() = finestra?.titolo

    fun apri(costruttore: () -> Finestra) {
        ricostruisci = costruttore
        val pagina = finestra?.pagina ?: 0
        finestra = costruttore().also { if (finestra?.titolo == it.titolo) it.pagina = pagina }
        dito = -1
        spinta.setZero()
    }

    fun aggiornaFinestra() {
        val c = ricostruisci ?: return
        val pagina = finestra?.pagina ?: 0
        finestra = c().also { it.pagina = pagina }
    }

    fun chiudi() {
        finestra = null
        ricostruisci = null
        aggiornaCose()
    }

    fun mostraMessaggio(testo: String) {
        messaggi.addLast(testo)
        if (messaggi.size == 1) tempoMessaggio = 4f
    }

    fun annunci() {
        for (a in p.annunci) mostraMessaggio(a)
        p.annunci.clear()
    }

    /** Dopo ogni risposta del server: colori delle palestre e inviti di scambi e sfide. */
    fun dopoStato() {
        aggiornaCose()
        annunci()
        if (gioco.screen === this) azioni.controllaInviti()
    }

    // ---------------------------------------------------------------- zone

    /** Entra in una zona; con x < 0 si va davanti a casa (o in un posto sicuro della zona). */
    fun entraInZona(id: String, x: Int, z: Int, primaVolta: Boolean = false) {
        val nuova = Zona.da(id)
        val cambia = nuova !== zona || primaVolta
        zona = nuova
        p.zona = zona.id
        val inizio = when {
            x >= 0 && zona.calpestabile(x, z) -> x to z
            x >= 0 -> zona.liberaVicina(x, z)
            else -> null
        } ?: azioni.posizioneCasa(zona) ?: zona.cose.firstOrNull { it.genere == GenereCosa.FERMATA || it.genere == GenereCosa.TRENO }
            ?.let { zona.accanto(it) } ?: zona.liberaVicina(zona.largo / 2, zona.alto / 2) ?: (zona.largo / 2 to zona.alto / 2)
        casella = inizio
        pos.set(inizio.first + 0.5f, inizio.second + 0.5f)
        camX = pos.x
        camZ = pos.y
        p.x = inizio.first; p.z = inizio.second
        percorso.clear()
        verso = null
        if (cambia) costruisci()
        if (!primaVolta) {
            val casa = Personaggi.GIOCATORI[p.nome] ?: "parco-stazione"
            if (zona.id != casa && !zona.interno) p.evento("gita")
            annunci()
            mostraMessaggio(zona.nome)
        }
    }

    private fun materiale(t: Texture) = Material(TextureAttribute.createDiffuse(t), IntAttribute.createCullFace(GL20.GL_NONE))

    private fun costruisci() {
        pezzi.values.forEach { it.dispose() }
        pezzi.clear()
        cartina?.dispose()
        cartina = Suolo.cartina(zona)
        if (torre == null) {
            torre = ModelBuilder().createBox(0.9f, 2.4f, 0.9f, materiale(g.torre),
                (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong())
        }
        torri.clear()
        for (c in zona.cose) if (c.genere == GenereCosa.PALESTRA) {
            val boss = Personaggi.palestra(c.id).genere == GenerePalestra.BOSS
            torri[c.id] = ModelInstance(torre).apply {
                transform.setToTranslation(c.x + 0.5f, 1.2f, c.z + 0.5f)
                if (boss) transform.scale(1.25f, 1.3f, 1.25f)
            }
        }
        aggiornaPezzi(tutti = true)
        aggiornaCose()
        creaPassanti()
    }

    // ---------------------------------------------------------------- passanti

    private fun posizioneVicina(cx: Float, cz: Float, rMin: Int, rMax: Int): Pair<Int, Int>? {
        repeat(40) {
            val a = caso.nextFloat() * 6.2832f
            val r = rMin + caso.nextFloat() * (rMax - rMin)
            val x = (cx + kotlin.math.cos(a) * r).toInt()
            val z = (cz + kotlin.math.sin(a) * r).toInt()
            if (zona.calpestabile(x, z)) return x to z
        }
        return null
    }

    private fun creaPassanti() {
        passanti.clear()
        val quanti = (zona.quanteAperte / 1500).coerceIn(5, 18) / (if (Tempo.notte(gioco.ora())) 2 else 1)
        repeat(quanti) { i ->
            val (x, z) = posizioneVicina(pos.x, pos.y, 4, 30) ?: return@repeat
            val cane = if (i % 4 == 0) Decal.newDecal(0.6f, 0.6f, TextureRegion(g.animale(Catalogo.specie("Cane randagio"))), true) else null
            passanti += Passante(x + 0.5f, z + 0.5f, Decal.newDecal(0.78f, 1.3f, TextureRegion(g.persona("passante_$i")), true), cane,
                frasi[(i * 7 + zona.id.length) % frasi.size])
        }
    }

    private fun aggiornaPassanti(delta: Float) {
        for (pa in passanti) {
            // chi resta troppo indietro ricompare un po' più avanti, vicino a te
            if (abs(pa.x - pos.x) > 42f || abs(pa.z - pos.y) > 42f) {
                posizioneVicina(pos.x, pos.y, 16, 32)?.let { (x, z) -> pa.x = x + 0.5f; pa.z = z + 0.5f; pa.percorso.clear() }
                continue
            }
            val prossima = pa.percorso.firstOrNull()
            if (prossima == null) {
                pa.pausa -= delta
                if (pa.pausa <= 0f) {
                    posizioneVicina(pa.x, pa.z, 4, 12)?.let { meta ->
                        pa.percorso.addAll(zona.percorso(pa.x.toInt() to pa.z.toInt(), meta, 4000).take(40))
                    }
                    pa.pausa = 1f + caso.nextFloat() * 3f
                }
                continue
            }
            val tx = prossima.first + 0.5f
            val tz = prossima.second + 0.5f
            val dx = tx - pa.x
            val dz = tz - pa.z
            val dist = hypot(dx, dz)
            val passo = 1.4f * minOf(delta, 0.05f)
            if (dist <= passo) { pa.x = tx; pa.z = tz; pa.percorso.removeFirst() }
            else { pa.x += dx / dist * passo; pa.z += dz / dist * passo }
        }
    }

    private fun chiave(cx: Int, cz: Int) = cz * 1000 + cx

    /** Costruisce i pezzi di mappa vicini alla telecamera e butta quelli lontani. */
    private fun aggiornaPezzi(tutti: Boolean = false) {
        val l = Suolo.LATO
        val x0 = ((camX - 24f) / l).toInt().coerceAtLeast(0)
        val x1 = ((camX + 24f) / l).toInt().coerceAtMost((zona.largo - 1) / l)
        val z0 = ((camZ - 28f) / l).toInt().coerceAtLeast(0)
        val z1 = ((camZ + 10f) / l).toInt().coerceAtMost((zona.alto - 1) / l)
        var fatti = 0
        val mancanti = mutableListOf<Pair<Int, Int>>()
        for (cz in z0..z1) for (cx in x0..x1) if (chiave(cx, cz) !in pezzi) mancanti += cx to cz
        mancanti.sortBy { (cx, cz) -> abs(cx * l + l / 2 - camX) + abs(cz * l + l / 2 - camZ) }
        for ((cx, cz) in mancanti) {
            if (!tutti && fatti >= 2) break
            pezzi[chiave(cx, cz)] = Suolo.costruisci(zona, cx, cz, g)
            fatti++
        }
        val lontani = pezzi.keys.filter { k -> val cx = k % 1000; val cz = k / 1000; cx < x0 - 2 || cx > x1 + 2 || cz < z0 - 2 || cz > z1 + 2 }
        for (k in lontani) pezzi.remove(k)?.dispose()
    }

    /** Colore di chi tiene una palestra: oro se è tua, grigio il custode, viola il boss, un colore per ogni amico. */
    fun colorePalestra(id: String): Color {
        val s = p.palestre.getValue(id)
        return when {
            s.mia -> Color.valueOf("ffca28")
            s.proprietario.isEmpty() -> if (s.def.genere == GenerePalestra.BOSS) Color.valueOf("8e24aa") else Color.valueOf("9e9e9e")
            else -> Grafica.coloreAmico(s.proprietario)
        }
    }

    /** Ricrea le figure delle cose (chest aperte, colori delle palestre, chi c'è di notte). */
    fun aggiornaCose() {
        notte = Tempo.notte(gioco.ora()) && !zona.interno
        luci = Environment().apply {
            if (notte) {
                set(ColorAttribute(ColorAttribute.AmbientLight, 0.30f, 0.33f, 0.50f, 1f))
                add(DirectionalLight().set(0.25f, 0.25f, 0.4f, -0.4f, -1f, -0.3f))
            } else {
                set(ColorAttribute(ColorAttribute.AmbientLight, 0.64f, 0.64f, 0.62f, 1f))
                add(DirectionalLight().set(0.55f, 0.55f, 0.5f, -0.4f, -1f, -0.3f))
            }
        }
        figureCose.clear()
        val oggi = Tempo.giorno(gioco.ora())
        for (c in zona.cose) {
            fun figura(t: Texture, w: Float, h: Float, y: Float = h / 2, dx: Float = 0f) =
                Decal.newDecal(w, h, TextureRegion(t), true).apply { setPosition(c.x + 0.5f + dx, y, c.z + 0.5f) }
            when (c.genere) {
                GenereCosa.ALLENATORE -> {
                    if (!visibile(c)) continue
                    figureCose += figura(g.persona(c.id), 0.78f, 1.3f, 0.65f)
                    if (p.ultimaLotta[c.id] != oggi) figureCose += figura(g.fumetto, 0.32f, 0.4f, 1.55f)
                }
                GenereCosa.NEGOZIO -> {
                    figureCose += figura(g.persona(c.id), 0.78f, 1.3f, 0.65f)
                    figureCose += figura(g.moneta, 0.3f, 0.3f, 1.5f)
                }
                GenereCosa.PERSONA -> {
                    figureCose += figura(g.persona(c.id.substringBefore('_')), 0.78f, 1.3f, 0.65f)
                    figureCose += figura(g.fumetto, 0.32f, 0.4f, 1.55f)
                }
                GenereCosa.TRENO -> {
                    figureCose += figura(g.persona(c.id), 0.78f, 1.3f, 0.65f)
                    figureCose += figura(g.cartello, 0.4f, 0.9f, 0.6f, 0.4f)
                }
                GenereCosa.FERMATA -> figureCose += figura(g.fermata, 0.4f, 1.1f)
                GenereCosa.CASA -> figureCose += figura(g.cassetta, 0.4f, 0.7f)
                GenereCosa.PORTA -> figureCose += figura(g.freccia, 0.45f, 0.45f, 0.9f)
                GenereCosa.CHEST -> if (c.id !in p.chestAperte) {
                    val t = when (c.extra) { "GRANDE" -> g.chestGrande; "MEDIA" -> g.chestMedia; else -> g.chestPiccola }
                    figureCose += figura(t, 0.6f, 0.5f, 0.25f)
                }
                GenereCosa.PALESTRA -> {
                    val colore = colorePalestra(c.id)
                    torri[c.id]?.materials?.forEach { it.set(ColorAttribute.createDiffuse(colore)) }
                    val boss = Personaggi.palestra(c.id).genere == GenerePalestra.BOSS
                    figureCose += figura(g.bandiera, 0.5f, 0.65f, if (boss) 3.5f else 2.75f).apply { setColor(colore.r, colore.g, colore.b, 1f) }
                }
            }
        }
    }

    /** Nane c'è solo di notte. */
    fun visibile(c: Cosa) = c.genere != GenereCosa.ALLENATORE || !Personaggi.allenatore(c.id).notte || notte

    // ---------------------------------------------------------------- mappa PNG

    private fun apriMappa() {
        mappaGrande = true
        zoomMappa = 1f
        spostaMappa.setZero()
        mappaCitta = false
        dito = -1
        spinta.setZero()
        caricaMappa()
    }

    private fun zonaMappa(): Zona = if (mappaCitta) Zona.da(if (zona.citta == "Gorizia") "gorizia" else "udine-strade") else zona

    /** Carica il PNG della mappa (rimpicciolito se è troppo grande per il telefono). */
    private fun caricaMappa() {
        val z = zonaMappa()
        if (mappaFile == z.png && mappaTex != null) return
        mappaTex?.dispose()
        mappaTex = null
        runCatching {
            var pix = Pixmap(Gdx.files.internal("mappe/${z.png}"))
            mappaScala = 1f
            if (pix.width > 2048 || pix.height > 2048) {
                mappaScala = 2048f / maxOf(pix.width, pix.height)
                val piccola = Pixmap((pix.width * mappaScala).toInt(), (pix.height * mappaScala).toInt(), pix.format)
                piccola.filter = Pixmap.Filter.BiLinear
                piccola.drawPixmap(pix, 0, 0, pix.width, pix.height, 0, 0, piccola.width, piccola.height)
                pix.dispose()
                pix = piccola
            }
            mappaTex = Texture(pix).apply { setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear) }
            pix.dispose()
            mappaFile = z.png
        }
    }

    private fun chiudiMappa() {
        mappaGrande = false
        mappaTex?.dispose()
        mappaTex = null
        mappaFile = ""
    }

    /**
     * Le ombre di una mappa: un pixel per casella, scuro dove non si può andare.
     * Nella mappa di tutta la città contano anche le parti aperte delle mappe più dettagliate.
     */
    private fun ombreDi(z: Zona): Texture = ombre.getOrPut(z.id) {
        val pix = Pixmap(z.largo, z.alto, Pixmap.Format.RGBA8888)
        pix.blending = Pixmap.Blending.None
        val fini = Zona.tutte.values.filter { it.citta == z.citta && it.tm < z.tm }
        for (y in 0 until z.alto) for (x in 0 until z.largo) {
            var aperta = z.aperta(x, y)
            if (!aperta) for (f in fini) {
                val (la, lo) = z.latlon(x + 0.5f, y + 0.5f)
                if (!f.contiene(la, lo)) continue
                val (fx, fz) = f.daLatlon(la, lo)
                val r = (z.tm / f.tm / 2).toInt()
                for (dz in -r..r) { for (dx in -r..r) if (f.aperta(fx.toInt() + dx, fz.toInt() + dz)) { aperta = true; break }; if (aperta) break }
                if (aperta) break
            }
            pix.setColor(0.02f, 0.03f, 0.06f, if (aperta) 0f else 0.66f)
            pix.drawPixel(x, y)
        }
        val t = Texture(pix)
        pix.dispose()
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        t
    }

    // ---------------------------------------------------------------- input

    override fun show() {
        aggiornaCose()
        annunci()
        passiTranquilli = maxOf(passiTranquilli, 25)
        Gdx.input.inputProcessor = InputMultiplexer(gesti, object : InputAdapter() {
            override fun scrolled(amountX: Float, amountY: Float): Boolean {
                if (!mappaGrande) return false
                zoomMappa = (zoomMappa * if (amountY > 0) 0.85f else 1.18f).coerceIn(1f, 8f)
                return true
            }

            override fun touchDown(x: Int, y: Int, puntatore: Int, b: Int): Boolean {
                vista.unproject(tocco.set(x.toFloat(), y.toFloat()))
                val f = finestra
                if (f != null) return f.tocca(d, tocco.x, tocco.y) { chiudi() }
                if (mappaGrande) { toccaMappa(tocco.x, tocco.y); return true }
                bottoniHud.firstOrNull { it.contiene(tocco.x, tocco.y) }?.let { it.azione(); return true }
                val v = vicina
                if (v != null && hypot(tocco.x - 588f, tocco.y - 52f) < 36f) { interagisci(v); return true }
                if (tocco.x < 210f && tocco.y < 170f && dito < 0) {
                    dito = puntatore
                    centroJoy.set(tocco.x.coerceIn(raggioJoy + 6f, 200f), tocco.y.coerceIn(raggioJoy + 6f, 160f))
                    spinta.setZero()
                    percorso.clear()
                    verso = null
                    return true
                }
                vaiVerso(x, y)
                return true
            }

            override fun touchDragged(x: Int, y: Int, puntatore: Int): Boolean {
                if (puntatore != dito) return false
                vista.unproject(tocco.set(x.toFloat(), y.toFloat()))
                spinta.set(tocco.x - centroJoy.x, tocco.y - centroJoy.y).scl(1f / raggioJoy)
                if (spinta.len() > 1f) spinta.nor()
                return true
            }

            override fun touchUp(x: Int, y: Int, puntatore: Int, b: Int): Boolean {
                if (puntatore == dito) { dito = -1; spinta.setZero(); centroJoy.set(baseJoy) }
                return true
            }

            override fun keyDown(tasto: Int): Boolean {
                if (finestra != null) { if (tasto == Input.Keys.ESCAPE || tasto == Input.Keys.BACK) chiudi(); return true }
                if (tasto == Input.Keys.M) { if (mappaGrande) chiudiMappa() else apriMappa(); return true }
                if (mappaGrande) { if (tasto == Input.Keys.ESCAPE || tasto == Input.Keys.BACK) chiudiMappa(); return true }
                when (tasto) {
                    Input.Keys.ESCAPE, Input.Keys.BACK -> apri { azioni.menu() }
                    Input.Keys.E, Input.Keys.SPACE, Input.Keys.ENTER -> vicina?.let { interagisci(it) }
                    else -> return false
                }
                return true
            }
        })
    }

    private fun toccaMappa(x: Float, y: Float) {
        when {
            x > 594f && y > 324f -> chiudiMappa()
            y > 324f && x in 200f..320f -> { mappaCitta = false; caricaMappa() }
            y > 324f && x in 324f..444f -> { mappaCitta = true; caricaMappa() }
            y > 324f && x in 450f..594f -> ombreMappa = !ombreMappa
        }
    }

    private fun vaiVerso(sx: Int, sy: Int) {
        val raggio = cam.getPickRay(sx.toFloat(), sy.toFloat(), 0f, 0f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        val punto = Vector3()
        if (!Intersector.intersectRayPlane(raggio, Plane(Vector3.Y, 0f), punto)) return
        val dx = floor(punto.x).toInt()
        val dz = floor(punto.z).toInt()
        // le figure sono alte: un tocco appena sopra una cosa vale per la cosa
        val amico = gioco.online?.amici?.firstOrNull { it.x == dx && (it.z == dz || it.z == dz + 1) }
        val cosa = amico?.let { Cosa(GenereCosa.PERSONA, "amico:${it.nome}", it.x, it.z, nome = it.nome) }
            ?: listOf(dx to dz, dx to dz + 1).mapNotNull { (x, z) -> zona.cosaIn(x, z) }.firstOrNull { visibile(it) }
        if (cosa != null) {
            if (hypot(cosa.x + 0.5f - pos.x, cosa.z + 0.5f - pos.y) < 1.8f) { interagisci(cosa); return }
            val strada = zona.percorso(casella, zona.accanto(cosa))
            percorso.clear(); percorso.addAll(strada)
            verso = cosa
            if (strada.isEmpty()) arrivato()
            return
        }
        val strada = zona.percorso(casella, dx to dz)
        if (strada.isNotEmpty()) { percorso.clear(); percorso.addAll(strada); verso = null }
    }

    private fun arrivato() {
        val c = verso ?: return
        verso = null
        interagisci(c)
    }

    fun interagisci(c: Cosa) {
        percorso.clear()
        verso = null
        dito = -1
        spinta.setZero()
        azioni.interagisci(c)
        annunci()
    }

    // ---------------------------------------------------------------- movimento libero e incontri

    private val velocita = 4.2f

    private fun libero(x: Float, z: Float): Boolean {
        val r = 0.28f
        return zona.calpestabile(floor(x - r).toInt(), floor(z - r).toInt()) && zona.calpestabile(floor(x + r).toInt(), floor(z - r).toInt()) &&
            zona.calpestabile(floor(x - r).toInt(), floor(z + r).toInt()) && zona.calpestabile(floor(x + r).toInt(), floor(z + r).toInt())
    }

    private fun tastiMovimento(): Pair<Float, Float> {
        val i = Gdx.input
        var vx = 0f
        var vz = 0f
        if (i.isKeyPressed(Input.Keys.LEFT) || i.isKeyPressed(Input.Keys.A)) vx -= 1f
        if (i.isKeyPressed(Input.Keys.RIGHT) || i.isKeyPressed(Input.Keys.D)) vx += 1f
        if (i.isKeyPressed(Input.Keys.UP) || i.isKeyPressed(Input.Keys.W)) vz -= 1f
        if (i.isKeyPressed(Input.Keys.DOWN) || i.isKeyPressed(Input.Keys.S)) vz += 1f
        return vx to vz
    }

    private fun aggiorna(delta: Float) {
        val dt = minOf(delta, 0.05f)
        var (vx, vz) = tastiMovimento()
        if (dito >= 0 && spinta.len() > 0.15f) { vx = spinta.x; vz = -spinta.y }
        val lunghezza = hypot(vx, vz)
        if (lunghezza > 0.01f) {
            percorso.clear()
            verso = null
            val k = if (lunghezza > 1f) 1f / lunghezza else 1f
            val nx = pos.x + vx * k * velocita * dt
            if (libero(nx, pos.y)) pos.x = nx
            val nz = pos.y + vz * k * velocita * dt
            if (libero(pos.x, nz)) pos.y = nz
        } else {
            val prossima = percorso.firstOrNull()
            if (prossima != null) {
                val tx = prossima.first + 0.5f
                val tz = prossima.second + 0.5f
                val dx = tx - pos.x
                val dz = tz - pos.y
                val dist = hypot(dx, dz)
                val passo = velocita * dt
                if (dist <= passo) {
                    pos.set(tx, tz)
                    percorso.removeFirst()
                    if (percorso.isEmpty()) {
                        controllaCasella()
                        arrivato()
                        return
                    }
                } else {
                    pos.x += dx / dist * passo
                    pos.y += dz / dist * passo
                }
            }
        }
        controllaCasella()
    }

    private fun controllaCasella() {
        val c = floor(pos.x).toInt() to floor(pos.y).toInt()
        if (c != casella) {
            casella = c
            entraIn(c)
        }
    }

    /** Passaggio a un'altra mappa: dal bordo verso quella accanto, o dentro una mappa più dettagliata. */
    private fun cambiaZona(c: Pair<Int, Int>): Boolean {
        if (zona.interno) {
            // da una zona interna si esce dal bordo, verso la porta da cui si è entrati
            val bordoInterno = c.first <= 0 || c.second <= 0 || c.first >= zona.largo - 1 || c.second >= zona.alto - 1
            if (!bordoInterno || zona.uscita.isEmpty()) return false
            vaiPorta(zona.uscita)
            return true
        }
        val (lat, lon) = zona.latlon(pos.x, pos.y)
        val bordo = c.first <= 0 || c.second <= 0 || c.first >= zona.largo - 1 || c.second >= zona.alto - 1
        if (bordo) {
            val fx = when { c.first <= 0 -> -1.5f; c.first >= zona.largo - 1 -> zona.largo + 1.5f; else -> pos.x }
            val fz = when { c.second <= 0 -> -1.5f; c.second >= zona.alto - 1 -> zona.alto + 1.5f; else -> pos.y }
            val (la, lo) = zona.latlon(fx, fz)
            val dest = Zona.piuFine(la, lo, zona.citta, esclusa = zona.id, margine = 0.5f) ?: return false
            bloccata = zona.id
            vaiA(dest, la, lo, dentro = dest.tm < zona.tm)
            return true
        }
        val fine = Zona.piuFine(lat, lon, zona.citta, esclusa = zona.id, margine = 2f)
        if (fine != null && fine.tm < zona.tm && fine.id != bloccata) {
            vaiA(fine, lat, lon, dentro = true)
            return true
        }
        bloccata?.let { b -> if (!Zona.da(b).contiene(lat, lon, -4f)) bloccata = null }
        return false
    }

    /** Entra da una porta: dentro una scuola, una casa, il centro commerciale, o su un altro piano. */
    fun entraPorta(c: Cosa) = vaiPorta(c.extra)

    private fun vaiPorta(dove: String) {
        val parti = dove.split(';')
        val id = parti.getOrNull(0) ?: return
        if (!Zona.esiste(id)) return
        entraInZona(id, parti.getOrNull(1)?.toIntOrNull() ?: -1, parti.getOrNull(2)?.toIntOrNull() ?: -1)
    }

    private fun vaiA(dest: Zona, lat: Double, lon: Double, dentro: Boolean) {
        val (x, z) = dest.daLatlon(lat, lon)
        val m = if (dentro) 3 else 1
        val cx = x.toInt().coerceIn(m, dest.largo - 1 - m)
        val cz = z.toInt().coerceIn(m, dest.alto - 1 - m)
        val (ax, az) = dest.liberaVicina(cx, cz) ?: (cx to cz)
        entraInZona(dest.id, ax.coerceIn(1, dest.largo - 2), az.coerceIn(1, dest.alto - 2))
    }

    private fun entraIn(c: Pair<Int, Int>) {
        p.x = c.first; p.z = c.second
        p.evento("passo")
        if (cambiaZona(c)) return
        val ora = gioco.ora()
        val diNotte = Tempo.notte(ora)
        val (posto, base) = zona.incontro(c.first, c.second, diNotte) ?: run { annunci(); return }
        if (posto == "Parchi" && p.parchiOggi.add(zona.id)) p.evento("parco")
        if (posto == "Castello") p.evento("castello")
        val avvistato = azioni.avvistamentoDiOggi()
        if (avvistato != null && Catalogo.postoDi(avvistato).equals(posto, ignoreCase = true)) p.evento("avvistamento")
        annunci()
        if (p.squadra.none { it.pv > 0 }) return
        if (passiTranquilli > 0) { passiTranquilli--; return }
        var probabilita = base
        if (ora < p.fineFischietto) probabilita *= 2
        if (caso.nextFloat() >= probabilita) return
        var molRari = 1.0
        if (ora < p.fineCrocchette) molRari *= 1.5
        if (ora < p.fineCiotola && p.ciotolaZona == zona.id) molRari *= 3
        val selvatico = Catalogo.incontro(posto, p.mediaLivelli(), caso, diNotte, molRari, p.abilita[20], avvistato?.nome) ?: return
        percorso.clear()
        verso = null
        dito = -1
        spinta.setZero()
        azioni.lotta(Sfida.Selvatico(selvatico, posto))
    }

    /** La cosa (o l'amico) più vicina, per il bottone "parla". */
    private fun cercaVicina(): Cosa? {
        var meglio: Cosa? = null
        var dist = 1.9f
        for (c in zona.cose) {
            if (!visibile(c) || (c.genere == GenereCosa.CHEST && c.id in p.chestAperte)) continue
            val dd = hypot(c.x + 0.5f - pos.x, c.z + 0.5f - pos.y)
            if (dd < dist) { dist = dd; meglio = c }
        }
        for (a in gioco.online?.amici.orEmpty()) {
            val dd = hypot(a.x + 0.5f - pos.x, a.z + 0.5f - pos.y)
            if (dd < dist) { dist = dd; meglio = Cosa(GenereCosa.PERSONA, "amico:${a.nome}", a.x, a.z, nome = a.nome) }
        }
        passanti.forEachIndexed { i, pa ->
            val dd = hypot(pa.x - pos.x, pa.z - pos.y)
            if (dd < dist) { dist = dd; meglio = Cosa(GenereCosa.PERSONA, "passante:$i", pa.x.toInt(), pa.z.toInt(), nome = "Passante", testo = pa.frase) }
        }
        return meglio
    }

    // ---------------------------------------------------------------- disegno

    override fun resize(w: Int, h: Int) {
        vista.update(w, h, true)
        fboAlto = 240
        fboLargo = (240f * w / h.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
        fbo?.dispose()
        fbo = FrameBuffer(Pixmap.Format.RGBA8888, fboLargo, fboAlto, true).also {
            it.colorBufferTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        }
        cam.viewportWidth = fboLargo.toFloat()
        cam.viewportHeight = fboAlto.toFloat()
    }

    override fun pause() = gioco.salva()

    private fun staCamminando(): Boolean {
        val (vx, vz) = tastiMovimento()
        return percorso.isNotEmpty() || spinta.len() > 0.15f || vx != 0f || vz != 0f
    }

    override fun render(delta: Float) {
        tempo += delta
        if (finestra == null && !mappaGrande) aggiorna(delta)
        aggiornaPassanti(delta)
        gioco.online?.aggiorna(delta)
        vicina = if (finestra == null && !mappaGrande) cercaVicina() else null
        if (tempoMessaggio > 0) {
            tempoMessaggio -= delta
            if (tempoMessaggio <= 0 && messaggi.isNotEmpty()) {
                messaggi.removeFirst()
                if (messaggi.isNotEmpty()) tempoMessaggio = 4f
            }
        }
        tempoSalva += delta
        if (tempoSalva > 20f) {
            tempoSalva = 0f
            p.aggiornaGiorno(gioco.ora())
            p.aggiornaCasa(gioco.ora())
            gioco.salva()
            if ((Tempo.notte(gioco.ora()) && !zona.interno) != notte) aggiornaCose()
        }
        // la telecamera segue il giocatore con un po' di morbidezza, senza uscire dalla zona
        camX += (pos.x.coerceIn(10f, zona.largo - 10f) - camX) * minOf(1f, delta * 8f)
        camZ += (pos.y.coerceIn(6f, zona.alto - 3f) - camZ) * minOf(1f, delta * 8f)
        aggiornaPezzi()
        cam.position.set(camX, 13f, camZ + 8.5f)
        cam.up.set(Vector3.Y)
        cam.lookAt(camX, 0f, camZ)
        cam.near = 0.5f
        cam.far = 90f
        cam.update()

        val buffer = fbo ?: return
        buffer.begin()
        ScreenUtils.clear(if (zona.interno) Color.valueOf("2a2622") else if (notte) Color.valueOf("1a2340") else Color.valueOf("9fd3f0"), true)
        modelBatch.begin(cam)
        for (pz in pezzi.values) modelBatch.render(pz.istanza, luci)
        modelBatch.render(torri.values, luci)
        modelBatch.end()
        for (pz in pezzi.values) for (f in pz.figure) {
            if (abs(f.x - camX) > 21f || f.z - camZ > 10f || camZ - f.z > 24f) continue
            f.lookAt(cam.position, cam.up)
            if (notte) f.setColor(0.45f, 0.5f, 0.75f, 1f) else f.setColor(1f, 1f, 1f, 1f)
            decalBatch.add(f)
        }
        // di notte i lampioni fanno luce
        if (notte) for (pz in pezzi.values) for (f in pz.luci) {
            if (abs(f.x - camX) > 21f || f.z - camZ > 10f || camZ - f.z > 24f) continue
            f.lookAt(cam.position, cam.up)
            decalBatch.add(f)
        }
        for (pa in passanti) {
            if (abs(pa.x - camX) > 21f || pa.z - camZ > 10f || camZ - pa.z > 24f) continue
            val salto = if (pa.percorso.isNotEmpty()) abs(sin((tempo + pa.frase.length) * 11f)) * 0.07f else 0f
            pa.figura.setPosition(pa.x, 0.62f + salto, pa.z)
            pa.figura.lookAt(cam.position, cam.up)
            if (notte) pa.figura.setColor(0.6f, 0.65f, 0.85f, 1f) else pa.figura.setColor(1f, 1f, 1f, 1f)
            decalBatch.add(pa.figura)
            pa.cane?.let { c ->
                c.setPosition(pa.x - 0.7f, 0.28f, pa.z + 0.15f)
                c.lookAt(cam.position, cam.up)
                decalBatch.add(c)
            }
        }
        for (f in figureCose) {
            if (abs(f.x - camX) > 21f || f.z - camZ > 10f || camZ - f.z > 24f) continue
            f.lookAt(cam.position, cam.up)
            decalBatch.add(f)
        }
        ombra.setPosition(pos.x, 0.02f, pos.y)
        decalBatch.add(ombra)
        val amici = gioco.online?.amici.orEmpty()
        figureAmici.keys.retainAll(amici.map { it.nome }.toSet())
        for (a in amici) {
            val f = figureAmici.getOrPut(a.nome) { Decal.newDecal(0.78f, 1.3f, TextureRegion(g.persona("giocatore_${a.nome}")), true) }
            f.setPosition(a.x + 0.5f, 0.62f, a.z + 0.5f)
            f.lookAt(cam.position, cam.up)
            decalBatch.add(f)
        }
        // un piccolo saltello mentre si cammina
        val salto = if (staCamminando()) abs(sin(tempo * 12f)) * 0.08f else 0f
        giocatore.setPosition(pos.x, 0.62f + salto, pos.y)
        giocatore.lookAt(cam.position, cam.up)
        decalBatch.add(giocatore)
        decalBatch.flush()
        buffer.end()

        ScreenUtils.clear(Color.BLACK)
        val b = gioco.batch
        Gdx.gl.glViewport(0, 0, Gdx.graphics.backBufferWidth, Gdx.graphics.backBufferHeight)
        b.projectionMatrix.setToOrtho2D(0f, 0f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        b.begin()
        b.draw(buffer.colorBufferTexture, 0f, 0f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat(),
            0, 0, fboLargo, fboAlto, false, true)
        b.end()
        disegnaHud()
    }

    /** Da un punto del mondo alle coordinate dell'interfaccia (640×360). */
    private fun suSchermo(x: Float, y: Float, z: Float): Vector2? {
        proiezione.set(x, y, z)
        cam.project(proiezione, 0f, 0f, fboLargo.toFloat(), fboAlto.toFloat())
        if (proiezione.z !in 0f..1f) return null
        val sx = proiezione.x / fboLargo * Gdx.graphics.width
        val sy = Gdx.graphics.height - proiezione.y / fboAlto * Gdx.graphics.height
        return vista.unproject(Vector2(sx, sy))
    }

    private fun etichetta(testo: String, x: Float, y: Float, colore: Color) {
        val w = d.larghezzaTesto(testo, 0.58f) + 10f
        d.pannello(x - w / 2, y - 2f, w, 14f, Color(0f, 0f, 0f, 0.55f), ombra = false, piccolo = true)
        d.testo(testo, x - w / 2, y + 9.5f, colore, 0.58f, w, Align.center)
    }

    private fun disegnaHud() {
        vista.apply()
        val b = gioco.batch
        b.projectionMatrix = uiCam.combined
        b.begin()
        // nomi sopra le cose vicine
        for (c in zona.cose) {
            if (!visibile(c) || abs(c.x + 0.5f - pos.x) > 7f || abs(c.z + 0.5f - pos.y) > 6f) continue
            if (c.genere == GenereCosa.CHEST && c.id in p.chestAperte) continue
            val alto = when (c.genere) { GenereCosa.PALESTRA -> 3.4f; GenereCosa.CHEST, GenereCosa.CASA -> 0.9f; else -> 1.8f }
            val s = suSchermo(c.x + 0.5f, alto, c.z + 0.5f) ?: continue
            etichetta(azioni.etichetta(c), s.x, s.y, if (c.genere == GenereCosa.PALESTRA) colorePalestra(c.id) else Color.WHITE)
        }
        for (a in gioco.online?.amici.orEmpty()) {
            val s = suSchermo(a.x + 0.5f, 1.8f, a.z + 0.5f) ?: continue
            etichetta(a.nome, s.x, s.y, Grafica.coloreAmico(a.nome))
        }

        // scheda dell'allenatore
        val ora = gioco.ora()
        d.pannello(6f, 312f, 238f, 42f, Color(0.09f, 0.12f, 0.19f, 0.82f))
        d.testo(p.nome, 14f, 349f, Color.WHITE, 0.92f)
        val lx = 14f + d.larghezzaTesto(p.nome, 0.92f) + 8f
        d.pillola("Lv ${p.livelloAllenatore}", lx, 335f, Color.valueOf("b8860b"), 0.62f)
        d.barra(14f, 318f, 120f, 7f, p.xpAllenatore.toFloat() / Regole.xpPerSalireAllenatore(p.livelloAllenatore), Color.valueOf("4fc3f7"))
        d.pillola("${p.coin}", 142f, 314f, Color.valueOf("8d6e00"), 0.66f, g.moneta)
        val orario = "%02d:00".format(Tempo.oraDelGiorno(ora)) + if (notte) " (notte)" else ""
        d.testo(orario, 160f, 349f, if (notte) Color.valueOf("9fa8da") else Tema.GRIGIO, 0.6f, 78f, Align.right)
        var yInfo = 302f
        d.pillola(zona.nome, 6f, yInfo - 10f, Color(0.09f, 0.12f, 0.19f, 0.82f), 0.62f); yInfo -= 16f
        val attivi = buildList {
            if (ora < p.fineFischietto) add("Fischietto ${Tempo.durata(p.fineFischietto - ora)}")
            if (ora < p.fineCrocchette) add("Crocchette ${Tempo.durata(p.fineCrocchette - ora)}")
            if (ora < p.fineCiotola && p.ciotolaZona == zona.id) add("Ciotola ${Tempo.durata(p.fineCiotola - ora)}")
            if (p.integratore > 0) add("Integratore x${p.integratore}")
        }
        if (attivi.isNotEmpty()) { d.pillola(attivi.joinToString("  "), 6f, yInfo - 10f, Color(0f, 0.3f, 0.35f, 0.8f), 0.56f); yInfo -= 16f }
        gioco.online?.let { o ->
            val testo = if (!o.connesso) "Offline: riprovo..." else if (o.collegati.isEmpty()) "Online" else "Online: " + o.collegati.joinToString(", ")
            d.pillola(testo, 6f, yInfo - 10f, if (o.connesso) Color(0.1f, 0.4f, 0.2f, 0.8f) else Color(0.5f, 0.15f, 0.15f, 0.8f), 0.56f)
        }

        cartinaPiccola()
        for (bt in bottoniHud) bt.disegna(d, 0.66f)

        // squadra in basso al centro
        val y0 = 6f
        p.squadra.forEachIndexed { i, e ->
            val x = 136f + i * 74f
            d.pannello(x, y0, 70f, 36f, Color(0.09f, 0.12f, 0.19f, if (i < 3) 0.85f else 0.6f))
            b.draw(g.animale(e.specie), x + 2f, y0 + 4f, 28f, 28f)
            d.testo("Lv ${e.livello}", x + 31f, y0 + 31f, if (i < 3) Color.WHITE else Tema.GRIGIO, 0.56f)
            d.barra(x + 31f, y0 + 8f, 35f, 6f, e.pv.toFloat() / e.pvMax)
        }

        // joystick
        val c = if (dito >= 0) centroJoy else baseJoy
        d.cerchio(c.x, c.y, raggioJoy, Color(1f, 1f, 1f, if (dito >= 0) 0.22f else 0.13f))
        d.cerchio(c.x, c.y, raggioJoy - 3f, Color(0f, 0f, 0f, 0.18f))
        d.cerchio(c.x + spinta.x * raggioJoy, c.y + spinta.y * raggioJoy, 19f, Color(1f, 1f, 1f, if (dito >= 0) 0.75f else 0.45f))

        // bottone per parlare
        vicina?.let { v ->
            d.cerchio(588f, 50f, 34f, Color(0f, 0f, 0f, 0.3f))
            d.cerchio(588f, 52f, 32f, Color.valueOf("ffb300"))
            d.cerchio(588f, 54f, 26f, Color.valueOf("ffca28"))
            d.testo("!", 568f, 66f, Color.valueOf("3e2723"), 1.6f, 40f, Align.center)
            val nome = if (v.id.startsWith("amico:")) v.nome else azioni.etichetta(v)
            val w = d.larghezzaTesto(nome, 0.62f) + 14f
            d.pannello(548f - w, 44f, w, 16f, Color(0f, 0f, 0f, 0.65f), piccolo = true)
            d.testo(nome, 548f - w, 56f, Color.WHITE, 0.62f, w, Align.center)
        }

        if (tempoMessaggio > 0 && messaggi.isNotEmpty()) {
            val m = messaggi.first()
            val h = d.altezzaTesto(m, 0.74f, 320f) + 12f
            d.pannello(160f, 262f - h, 340f, h, Color(0.07f, 0.09f, 0.14f, 0.85f))
            d.testo(m, 170f, 256f, Color.WHITE, 0.74f, 320f, Align.center, true)
        }

        if (mappaGrande) disegnaMappaGrande()
        finestra?.disegna(d)
        b.end()
    }

    /** La cartina nell'angolo: un pezzo della zona attorno al giocatore. */
    private fun cartinaPiccola() {
        val t = cartina ?: return
        val x0 = 520f
        val y0 = 250f
        val w = 114f
        val h = 104f
        d.pannello(x0 - 4f, y0 - 4f, w + 8f, h + 8f, Color(0.09f, 0.12f, 0.19f, 0.85f))
        val s = 1.5f
        val tw = (w / s).toInt()
        val th = (h / s).toInt()
        val sx = (pos.x - tw / 2).toInt().coerceIn(0, maxOf(0, zona.largo - tw))
        val sz = (pos.y - th / 2).toInt().coerceIn(0, maxOf(0, zona.alto - th))
        gioco.batch.draw(t, x0, y0, w, h, sx, sz, tw, th, false, false)
        for (c in zona.cose) {
            if (!visibile(c) || c.x !in sx until sx + tw || c.z !in sz until sz + th) continue
            val colore = when (c.genere) {
                GenereCosa.PALESTRA -> colorePalestra(c.id)
                GenereCosa.ALLENATORE -> Color.valueOf("ff7043")
                GenereCosa.NEGOZIO, GenereCosa.PERSONA -> Color.valueOf("4fc3f7")
                GenereCosa.FERMATA, GenereCosa.TRENO -> Color.valueOf("1e6fd9")
                GenereCosa.CASA -> Color.WHITE
                GenereCosa.PORTA -> Color.valueOf("ffeb3b")
                GenereCosa.CHEST -> if (c.id in p.chestAperte) continue else Color.valueOf("8d5a34")
            }
            d.cerchio(x0 + (c.x - sx + 0.5f) * s, y0 + h - (c.z - sz + 0.5f) * s, 2.6f, colore)
        }
        d.cerchio(x0 + (pos.x - sx) * s, y0 + h - (pos.y - sz) * s, 3.6f, Color.WHITE)
        d.cerchio(x0 + (pos.x - sx) * s, y0 + h - (pos.y - sz) * s, 2.6f, Color.RED)
    }

    /** La mappa grande: il PNG del vault, con il punto dove sei. */
    private fun disegnaMappaGrande() {
        d.rett(0f, 0f, 640f, 360f, Color(0.05f, 0.06f, 0.09f, 0.92f))
        val z = zonaMappa()
        d.testo(if (mappaCitta) "Mappa di ${zona.citta}" else z.nome, 12f, 350f, Tema.ORO, 1f, 184f, Align.left, false)
        Bottone(200f, 328f, 120f, 26f, "Questa zona", if (!mappaCitta) Tema.BLU else Tema.SPENTO) {}.disegna(d, 0.66f)
        Bottone(324f, 328f, 120f, 26f, "Tutta ${zona.citta}", if (mappaCitta) Tema.BLU else Tema.SPENTO) {}.disegna(d, 0.66f)
        Bottone(598f, 328f, 32f, 26f, "X", Tema.ROSSO) {}.disegna(d, 0.8f)
        // la spunta: visuale normale o con le ombre dove non puoi andare
        d.pannello(450f, 328f, 142f, 26f, Color(0.15f, 0.19f, 0.27f, 1f))
        d.pannello(456f, 334f, 14f, 14f, Color.WHITE, ombra = false, piccolo = true)
        if (ombreMappa) {
            d.pannello(458f, 336f, 10f, 10f, Tema.VERDE, ombra = false, piccolo = true)
            d.testo("v", 456f, 347f, Color.WHITE, 0.7f, 14f, Align.center)
        }
        d.testo("Dove non puoi andare", 474f, 346f, Color.WHITE, 0.58f, 116f, Align.left, false)
        val t = mappaTex
        if (t == null) {
            d.testo("Mappa non trovata.", 0f, 180f, Color.WHITE, 1f, 640f, Align.center)
            return
        }
        val areaW = 620f
        val areaH = 312f
        val k = minOf(areaW / t.width, areaH / t.height) * zoomMappa
        val w = t.width * k
        val h = t.height * k
        // la mappa ingrandita si sposta, ma non esce dal riquadro
        val maxX = maxOf(0f, (w - areaW) / 2)
        val maxY = maxOf(0f, (h - areaH) / 2)
        spostaMappa.x = spostaMappa.x.coerceIn(-maxX, maxX)
        spostaMappa.y = spostaMappa.y.coerceIn(-maxY, maxY)
        val ox = 10f + (areaW - w) / 2 + spostaMappa.x
        val oy = 8f + (areaH - h) / 2 + spostaMappa.y
        val b = gioco.batch
        b.flush()
        val area = Rectangle(10f, 8f, areaW, areaH)
        val taglio = Rectangle()
        vista.calculateScissors(b.transformMatrix, area, taglio)
        val tagliato = ScissorStack.pushScissors(taglio)
        b.draw(t, ox, oy, w, h)
        // le ombre stanno esattamente sopra le caselle del PNG
        if (ombreMappa) {
            val q = mappaScala * k
            val ow = z.largo * z.pngP * q
            val oh = z.alto * z.pngP * q
            b.draw(ombreDi(z), ox + z.pngOx * q, oy + h - z.pngOy * q - oh, ow, oh)
        }
        // dove sei, sul PNG: casella -> pixel del PNG
        val (lat, lon) = zona.latlon(pos.x, pos.y)
        val (mx, mz) = z.daLatlon(lat, lon)
        if (mx in 0f..z.largo.toFloat() && mz in 0f..z.alto.toFloat()) {
            val px = (z.pngOx + mx * z.pngP) * mappaScala
            val py = (z.pngOy + mz * z.pngP) * mappaScala
            val sx = ox + px * k
            val sy = oy + h - py * k
            val r = 5f + abs(sin(tempo * 4f)) * 2f
            d.cerchio(sx, sy, r + 2f, Color.WHITE)
            d.cerchio(sx, sy, r, Color.valueOf("e53935"))
        }
        b.flush()
        if (tagliato) ScissorStack.popScissors()
        if (zoomMappa < 1.05f) d.pillola("Due dita per ingrandire, trascina per spostare", 12f, 12f, Color(0f, 0f, 0f, 0.6f), 0.6f)
    }

    override fun dispose() {
        modelBatch.dispose()
        pezzi.values.forEach { it.dispose() }
        torre?.dispose()
        cartina?.dispose()
        mappaTex?.dispose()
        ombre.values.forEach { it.dispose() }
        decalBatch.dispose()
        fbo?.dispose()
    }
}
