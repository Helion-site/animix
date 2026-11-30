package animix.desktop

import animix.Classe
import animix.Suolo
import animix.Trame
import animix.Zona
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Files
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import com.badlogic.gdx.utils.GdxNativesLoader
import java.io.File

/**
 * Salva in PNG, senza aprire il gioco, alcuni pezzi di terreno e gli atlanti di tetti, facciate e alberi:
 * per controllare le trame (vedi Trame.kt).
 * Uso, dalla cartella assets, con nel classpath tutti i jar di desktop/build/install/desktop/lib:
 *   java -cp ... animix.desktop.FoglioTrameKt CARTELLA [zone...]
 */
fun main(args: Array<String>) {
    GdxNativesLoader.load()
    Gdx.files = Lwjgl3Files()
    val out = File(args.firstOrNull() ?: "trame").apply { mkdirs() }
    val salva = { nome: String, p: Pixmap -> PixmapIO.writePNG(FileHandle(File(out, nome)), p); p.dispose() }

    // terreno: per ogni zona i 2×2 pezzi con più caselle aperte
    for (id in args.drop(1).ifEmpty { listOf("parco-moretti", "udine-centro", "parco-stazione", "pasian-di-prato") }) {
        val zona = Zona.da(id)
        val L = Suolo.LATO
        var meglio = 0 to 0
        var quante = -1
        for (cz in 0 until (zona.alto + L - 1) / L - 1) for (cx in 0 until (zona.largo + L - 1) / L - 1) {
            var n = 0
            for (z in cz * L until (cz + 2) * L) for (x in cx * L until (cx + 2) * L) if (zona.aperta(x, z)) n++
            if (n > quante) { quante = n; meglio = cx to cz }
        }
        val lato = L * Trame.T
        val foglio = Pixmap(2 * lato, 2 * lato, Pixmap.Format.RGB888)
        for (dz in 0..1) for (dx in 0..1) {
            val p = Suolo.immagine(zona, (meglio.first + dx) * L, (meglio.second + dz) * L)
            foglio.drawPixmap(p, dx * lato, dz * lato)
            p.dispose()
        }
        salva("suolo_$id.png", foglio)
        println("$id: pezzi ${meglio.first},${meglio.second} con $quante caselle aperte")
    }

    // atlanti degli edifici e alberi, ingranditi 4 volte
    val edifici = Classe.entries.filter { it.edificio }
    val parti = edifici.flatMap { listOf(Trame.tetti(it), Trame.facciate(it)) } + Trame.alberi()
    val k = 4
    val largo = parti.sumOf { it.width * k + 8 }
    val alto = parti.maxOf { it.height * k }
    val foglio = Pixmap(largo, alto, Pixmap.Format.RGBA8888)
    foglio.setColor(0.86f, 0.88f, 0.84f, 1f)
    foglio.fill()
    foglio.filter = Pixmap.Filter.NearestNeighbour
    var x = 0
    for (p in parti) {
        foglio.drawPixmap(p, 0, 0, p.width, p.height, x, 0, p.width * k, p.height * k)
        x += p.width * k + 8
        p.dispose()
    }
    salva("atlanti.png", foglio)
    println("atlanti: ${parti.size} immagini")
}
