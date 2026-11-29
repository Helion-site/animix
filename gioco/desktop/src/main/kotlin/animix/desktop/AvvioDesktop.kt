package animix.desktop

import animix.AnimixGioco
import animix.Opzioni
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration

/**
 * Avvio su PC, per provare il gioco mentre si sviluppa. Senza argomenti è la partita vera, salvata.
 * Argomenti per le prove (non toccano il salvataggio):
 *   --schermata=chisei|scelta|mondo|lotta  --zona=centro  --finestra=negozio  --contro=luca  --qte=Mirino
 *   --foto=percorso.png  --frame=40  --turni=2  --seme=1  --ora=millisecondi  --nome=Roma
 */
fun main(args: Array<String>) {
    val a = args.mapNotNull { arg -> arg.removePrefix("--").split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
    val schermata = a["schermata"] ?: ""
    val opzioni = Opzioni(
        schermata = schermata,
        foto = a["foto"],
        frame = a["frame"]?.toIntOrNull() ?: 40,
        turni = a["turni"]?.toIntOrNull() ?: 0,
        seme = a["seme"]?.toLongOrNull(),
        qte = a["qte"],
        zona = a["zona"],
        finestra = a["finestra"],
        contro = a["contro"],
        ora = a["ora"]?.toLongOrNull(),
        nome = a["nome"] ?: "Silvy",
        salva = schermata.isEmpty(),
    )
    val config = Lwjgl3ApplicationConfiguration().apply {
        setTitle("Animix")
        setWindowedMode(1280, 720)
        useVsync(true)
        setForegroundFPS(60)
    }
    Lwjgl3Application(AnimixGioco(opzioni), config)
}
