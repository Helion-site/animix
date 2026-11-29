package animix

import animix.regole.Personaggi
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.viewport.FitViewport

/** La prima schermata di una partita nuova: chi dei 7 sei. Decide dove abiti e qual è la tua palestra di casa. */
class SchermataChiSei(
    private val gioco: AnimixGioco,
    private val messaggio: String? = null,
    /** true mentre si aspetta il server: i nomi non si toccano. */
    private val attesa: Boolean = false,
) : ScreenAdapter() {
    private val cam = OrthographicCamera()
    private val vista = FitViewport(640f, 360f, cam)
    private val d = Disegno(gioco.batch, gioco.font, gioco.grafica)
    private val tocco = Vector2()
    private val nomi = Personaggi.GIOCATORI.keys.toList()
    private val carte = nomi.mapIndexed { i, nome ->
        Bottone(14f + i * 89f, 110f, 84f, 150f, "", Grafica.coloreAmico(nome)) { gioco.nuovaPartita(nome) }
    }

    override fun show() {
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(x: Int, y: Int, p: Int, b: Int): Boolean {
                vista.unproject(tocco.set(x.toFloat(), y.toFloat()))
                if (!attesa) carte.firstOrNull { it.contiene(tocco.x, tocco.y) }?.azione?.invoke()
                return true
            }
        }
    }

    override fun resize(w: Int, h: Int) = vista.update(w, h, true)

    override fun render(delta: Float) {
        ScreenUtils.clear(Color.valueOf("23324a"))
        vista.apply()
        val b = gioco.batch
        b.projectionMatrix = cam.combined
        b.begin()
        for (i in 0 until 36) d.rett(0f, i * 10f, 640f, 10.1f, Color.valueOf("141c2b").lerp(Color.valueOf("2f4468"), i / 36f))
        d.testo("ANIMIX", 0f, 340f, Color.valueOf("ffd54f"), 2.5f, 640f, Align.center)
        d.testo("Chi sei?", 0f, 292f, Color.WHITE, 1.2f, 640f, Align.center)
        for ((i, carta) in carte.withIndex()) {
            val nome = nomi[i]
            carta.disegna(d)
            b.draw(gioco.grafica.persona("giocatore_$nome"), carta.x + 24f, carta.y + 60f, 36f, 60f)
            d.testo(nome, carta.x, carta.y + 46f, Color.WHITE, 1f, carta.w, Align.center)
            d.testo(Personaggi.ZONE.getValue(Personaggi.GIOCATORI.getValue(nome)).substringBefore(" e "), carta.x + 2f, carta.y + 24f,
                Color.WHITE, 0.6f, carta.w - 4f, Align.center, true)
        }
        val sotto = when {
            messaggio != null -> messaggio
            gioco.server != null -> "Dove abiti decide la tua palestra di casa. Poi scrivi la tua password: la prima volta la scegli tu."
            else -> "Dove abiti decide la tua palestra di casa. La partita si salva sul telefono."
        }
        d.testo(sotto, 20f, 80f, if (messaggio != null) Color.valueOf("ffd54f") else Color.LIGHT_GRAY, 0.8f, 600f, Align.center, true)
        b.end()
    }
}
