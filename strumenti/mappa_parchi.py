"""Mappe a tile dei parchi di Udine (prototipo Animix).

- Stadio Friuli e Parco Ardito Desio: il "verde sotto Città Fiera" del layout è lo stadio.
- Parco Moretti: il parco grande, con le case di Endy (sopra) e Xenom (sotto).
(La stazione di Udine, con il parco piccolo e la casa di Silvy, ha il suo script: mappa_stazione.py.)

Dati: OpenStreetMap (© OpenStreetMap contributors, ODbL). Posizioni di gioco in metri nel riquadro di ogni mappa.
Uso:  python mappa_parchi.py CARTELLA_USCITA   (legge i dati da dati/parco_*_osm.json)
"""
import json, sys
import mappa_udine as mu
import mappa_gorizia as mg

CATS = ["boss", "servizio", "allenatore", "gente", "fermata", "chest"]


def carica(nome, bbox):
    mu.imposta_riquadro(bbox)
    return json.load(open(f"dati/parco_{nome}_osm.json", encoding="utf-8"))


def stadio(out):
    d = carica("stadio", (46.0780, 13.1960, 46.0845, 13.2100))
    gioco = [
        (1, 285, 330, "boss", "Ettore, il custode dello stadio",
         "Custode della palestra dello stadio: si lotta in mezzo al campo. Capriolo, Cinghiale, Picchio verde. Lv 25-30"),
        (2, 782, 470, "allenatore", "Marta, studia gli insetti",
         "Nel Parco Ardito Desio. Coccinella, Mantide religiosa, Calabrone. Lv 15-20"),
        (3, 285, 215, "gente", "Il tifoso", "Sugli spalti. Racconta chi ha conquistato lo stadio e chi l'ha perso."),
        (4, 330, 560, "chest", "Chest piccola", "Nel parcheggio degli ospiti, a sud dello stadio."),
        (5, 500, 360, "allenatore", "Denis, gioca a pallavolo",
         "Davanti al Palasport Carnera. Cane randagio, Gazza, Lepre. Lv 18-22"),
    ]
    luoghi = [(285, 300, "Stadio Friuli", 0, -40), (782, 479, "Parco Ardito Desio", 0, -40),
              (502, 353, "Palasport Carnera", 0, 26), (40, 254, "Campi di allenamento", 60, 0),
              (62, 42, "Parcheggio Nord", 60, 0), (447, 622, "Parcheggio Sud", 0, 18)]
    uscite = [(0.01, 0.04, "← Città Fiera", "lm"), (0.99, 0.96, "centro di Udine →", "rm")]
    mg.mappa(d, out, (0, 0, d["W"], d["H"]), 3, 4, "Udine · Stadio Friuli",
             "Prototipo · il verde sotto Città Fiera è lo stadio", luoghi, gioco, CATS, "Allo stadio",
             erba_semi=[(782, 479, 400)], uscite=uscite)


def moretti(out):
    d = carica("moretti", (46.0580, 13.2205, 46.0635, 13.2290))
    gioco = [
        (1, 250, 265, "allenatore", "Giulia, runner",
         "Fa il giro del parco tra le case di Endy e Xenom. Coniglio selvatico, Scoiattolo rosso, Riccio. Lv 6-10"),
        (2, 255, 140, "gente", "Casa di Endy", "Sopra il parco, con la sua palestra di casa. Posizione inventata."),
        (3, 270, 400, "gente", "Casa di Xenom", "Sotto il parco, con la sua palestra di casa. Posizione inventata."),
        (4, 527, 309, "fermata", "Fermata Moretti", "La fermata del bus del parco grande."),
        (5, 300, 300, "chest", "Chest media", "In mezzo al parco, sotto i tigli."),
        (6, 45, 105, "chest", "Chest piccola", "Nel Bosco in città, a nord-ovest."),
        (7, 360, 200, "gente", "Il postino", "Passa ogni mattina dalle case di Endy e Xenom con le missioni."),
    ]
    luoghi = [(250, 240, "Parco Moretti", 0, -60), (27, 98, "Bosco in città", 40, -22),
              (565, 279, "Tempio Ossario", 0, -22)]
    uscite = [(0.99, 0.04, "centro di Udine →", "rm"), (0.99, 0.96, "stazione ↓", "rm")]
    mg.mappa(d, out, (0, 0, d["W"], d["H"]), 2, 4, "Udine · Parco Moretti",
             "Prototipo · il parco grande, con le case di Endy e Xenom", luoghi, gioco, CATS, "Al parco",
             erba_semi=[(250, 265, 260), (27, 98, 120), (315, 168, 200), (230, 393, 200), (165, 308, 200), (380, 250, 200)], uscite=uscite,
             case=[(255, 140, 1), (270, 400, 1)])


if __name__ == "__main__":
    out = sys.argv[1]
    stadio(f"{out}/parco-stadio.png")
    moretti(f"{out}/parco-moretti.png")
