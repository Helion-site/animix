package animix.desktop

import animix.Classe
import animix.Figure
import animix.Stanze
import animix.Suolo
import animix.regole.Oggetti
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
        // negli interni anche i mobili, al loro posto (il punto a terra è in basso al centro della figura)
        if (zona.interno) for (m in Stanze.mobili(zona)) {
            val p = Figure.mobile(m.tipo)
            val s = Trame.T / 20f
            val w = (p.width * s).toInt()
            val h = (p.height * s).toInt()
            val px = ((m.x - meglio.first * L) * Trame.T - w / 2f).toInt()
            val py = ((m.z - meglio.second * L) * Trame.T - h).toInt()
            foglio.drawPixmap(p, 0, 0, p.width, p.height, px, py, w, h)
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

    // persone, icone degli oggetti e oggetti del mondo, ingranditi 4 volte, una riga per gruppo
    val persone = listOf(Figure.allenatore()) +
        listOf("Silvy", "Roma", "Xenom", "Endy", "Blaze", "Shay", "Maren").map { Figure.persona("giocatore_$it") } +
        listOf("postino", "nini", "bepi", "mirela", "catine", "tifoso", "pieri", "edicola", "ines", "angelo",
            "luca", "giulia", "rita", "noemi", "marta", "denis", "passante_1", "passante_2").map { Figure.persona(it) }
    val icone = Oggetti.tutti.mapNotNull { Figure.icona(it.id) }
    val oggetti = listOf(Figure.chest(Trame.rgb("8d5a34"), Trame.rgb("4a4a52"), false),
        Figure.chest(Trame.rgb("9ea4aa"), Trame.rgb("5f6670"), false), Figure.chest(Trame.rgb("e0a82e"), Trame.rgb("8a5a10"), true),
        Figure.fermata(), Figure.cartello(), Figure.cassetta(), Figure.fumetto(), Figure.moneta(), Figure.uovo(),
        Figure.panchina(), Figure.lampione(), Figure.cestino(), Figure.cespuglio(), Figure.fioriera(), Figure.fiorellini(),
        Figure.bici(), Figure.fontana(), Figure.auto(Trame.rgb("d84a4a")), Figure.auto(Trame.rgb("2f6fdb")))
    val mobili = Figure.MOBILI.map { Figure.mobile(it) }
    val righe = listOf(persone.take(13), persone.drop(13), icone, oggetti) + mobili.chunked(11)
    val largoF = righe.maxOf { r -> r.sumOf { it.width * k + 8 } }
    val altoF = righe.sumOf { r -> r.maxOf { it.height } * k + 12 }
    val figure = Pixmap(largoF, altoF, Pixmap.Format.RGBA8888)
    figure.setColor(0.55f, 0.72f, 0.45f, 1f)
    figure.fill()
    figure.filter = Pixmap.Filter.NearestNeighbour
    var y = 0
    for (r in righe) {
        var xf = 4
        for (p in r) {
            figure.drawPixmap(p, 0, 0, p.width, p.height, xf, y, p.width * k, p.height * k)
            xf += p.width * k + 8
            p.dispose()
        }
        y += r.maxOf { it.height } * k + 12
    }
    salva("figure.png", figure)
    println("figure: ${persone.size} persone, ${icone.size} icone, ${oggetti.size} oggetti")
}
