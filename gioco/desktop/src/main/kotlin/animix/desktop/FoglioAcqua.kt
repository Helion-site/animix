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
 * Salva in PNG, senza aprire il gioco, i pezzi di terreno con più acqua: per controllare la trama dell'acqua.
 * Uso, dalla cartella assets, con nel classpath i jar di desktop/build/install/desktop/lib:
 *   java -cp ... animix.desktop.FoglioAcquaKt FILE.png [zone...]
 */
fun main(args: Array<String>) {
    GdxNativesLoader.load()
    Gdx.files = Lwjgl3Files()
    val zone = args.drop(1).ifEmpty { listOf("gorizia", "citta-fiera", "pasian-di-prato", "udine-centro") }
    val L = Suolo.LATO
    val lato = L * Trame.T
    val foglio = Pixmap(2 * lato * zone.size + 8 * (zone.size - 1), 2 * lato, Pixmap.Format.RGB888)
    foglio.setColor(1f, 1f, 1f, 1f)
    foglio.fill()
    for ((i, id) in zone.withIndex()) {
        val zona = Zona.da(id)
        var meglio = 0 to 0
        var quante = -1
        for (cz in 0 until (zona.alto + L - 1) / L - 1) for (cx in 0 until (zona.largo + L - 1) / L - 1) {
            var n = 0
            for (z in cz * L until (cz + 2) * L) for (x in cx * L until (cx + 2) * L)
                if (zona.classe(x, z) == Classe.ACQUA && (zona.aperta(x, z) || zona.aperta(x + 1, z) || zona.aperta(x - 1, z))) n++
            if (n > quante) { quante = n; meglio = cx to cz }
        }
        for (dz in 0..1) for (dx in 0..1) {
            val p = Suolo.immagine(zona, (meglio.first + dx) * L, (meglio.second + dz) * L)
            foglio.drawPixmap(p, i * (2 * lato + 8) + dx * lato, dz * lato)
            p.dispose()
        }
        println("$id: pezzi ${meglio.first},${meglio.second}, caselle d'acqua $quante")
    }
    PixmapIO.writePNG(FileHandle(File(args.firstOrNull() ?: "acqua.png")), foglio)
}
