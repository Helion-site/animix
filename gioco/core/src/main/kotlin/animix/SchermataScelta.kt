package animix

import animix.regole.Catalogo
import animix.regole.Regole
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.viewport.FitViewport

/** Il primo giorno: la vicina di casa fa scegliere un animale base tra 7, uno per tipo. */
class SchermataScelta(private val gioco: AnimixGioco) : ScreenAdapter() {
    private val cam = OrthographicCamera()
    private val vista = FitViewport(640f, 360f, cam)
    private val d = Disegno(gioco.batch, gioco.font, gioco.grafica)
    private val tocco = Vector2()
    private val carte = Catalogo.primiAnimali.mapIndexed { i, specie ->
        Bottone(14f + i * 89f, 110f, 84f, 150f, "", Grafica.coloreTipo(specie.tipo)) {
            val partita = gioco.partita
            partita.aggiungiAnimale(specie, Regole.LIVELLO_PRIMO_ANIMALE)
            partita.iniziata = true
            partita.x = -1
            partita.z = -1
            gioco.salva()
            gioco.apriMondo()
            gioco.mondo?.let { m -> m.apri { m.azioni.benvenuto(partita.nome) } }
        }
    }

    override fun show() {
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(x: Int, y: Int, p: Int, b: Int): Boolean {
                vista.unproject(tocco.set(x.toFloat(), y.toFloat()))
                carte.firstOrNull { it.contiene(tocco.x, tocco.y) }?.azione?.invoke()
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
        d.testo("La vicina di casa ti regala il primo animale. Quale scegli?", 0f, 292f, Color.WHITE, 1f, 640f, Align.center)
        for ((i, carta) in carte.withIndex()) {
            val specie = Catalogo.primiAnimali[i]
            carta.disegna(d)
            b.draw(gioco.grafica.animale(specie), carta.x + 10f, carta.y + 70f, 64f, 64f)
            d.testo(specie.nome, carta.x + 2f, carta.y + 62f, Color.WHITE, 0.8f, carta.w - 4f, Align.center, true)
            d.testo(specie.tipo.nome, carta.x, carta.y + 22f, Color.WHITE, 0.8f, carta.w, Align.center)
        }
        d.testo("Tocca una carta. Gli animali sono tutti comuni: conta il tipo, non la forza.", 0f, 80f,
            Color.LIGHT_GRAY, 0.8f, 640f, Align.center)
        b.end()
    }
}
