package animix.desktop

import animix.Ritratti
import animix.regole.Catalogo
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import com.badlogic.gdx.utils.GdxNativesLoader
import java.io.File

/** Disegna tutti gli animali in un foglio PNG, senza aprire il gioco: per controllare i ritratti. */
fun main(args: Array<String>) {
    GdxNativesLoader.load()
    val specie = Catalogo.specie
    val colonne = 12
    val s = 2 * Ritratti.LATO
    val righe = (specie.size + colonne - 1) / colonne
    val foglio = Pixmap(colonne * s, righe * s, Pixmap.Format.RGBA8888)
    foglio.setColor(0.86f, 0.88f, 0.84f, 1f)
    foglio.fill()
    foglio.filter = Pixmap.Filter.NearestNeighbour
    specie.forEachIndexed { i, sp ->
        val p = Ritratti.disegna(sp)
        foglio.drawPixmap(p, 0, 0, p.width, p.height, (i % colonne) * s, (i / colonne) * s, s, s)
        p.dispose()
    }
    PixmapIO.writePNG(FileHandle(File(args.firstOrNull() ?: "animali.png")), foglio)
    println("foglio con ${specie.size} animali")
}
