"""Mappe a tile di Gorizia (prototipo Animix): panoramica + stazione, centro e castello, parco e casa.

Strade, edifici, verde, binari e Isonzo da OpenStreetMap (© OpenStreetMap contributors, ODbL).
Le posizioni del livello di gioco sono in metri nel riquadro di Gorizia (x verso est, y verso sud).

Uso:  python mappa_gorizia.py dati/gorizia_osm.json CARTELLA_USCITA
"""
import json, sys
import numpy as np
from PIL import Image, ImageDraw
import mappa_udine as mu

BBOX = (45.9295, 13.5960, 45.9495, 13.6310)

# ------------------------------------------------------------------ posti chiave (metri)
STAZIONE = (840, 1820)
PIAZZALE = (876, 1800)
CORSO_MEZZO = (1690, 1000)
RIMEMBRANZA = (1415, 1296)
CASA = (1395, 1610)                       # posizione inventata
PIAZZA_VITTORIA = (2256, 459)
CASTELLO = (2459, 572)
GIARDINI = (1895, 440)
ISONZO_PUNTI = [(800, 250), (620, 650), (430, 1100), (260, 1500)]

COLLE_GO = ((2470, 560, 175), [(2400, 520), (2520, 520), (2520, 640), (2400, 640), (2560, 580), (2360, 590)])

ERBA_ISONZO = [(x, y, 230) for x, y in ISONZO_PUNTI]
ERBA_PARCHI = [(RIMEMBRANZA[0], RIMEMBRANZA[1], 110), (GIARDINI[0], GIARDINI[1], 90)] 


def legenda_terreno():
    C = mu.COL
    return [("Edifici (con l'altezza in 2.5D)", C["edificio"]), ("Chiese e monumenti", C["chiesa"]),
            ("Castello", C["castello"]), ("Piazze e vie pedonali", C["piazza"]), ("Strade", C["strada"]),
            ("Viali", C["viale"]), ("Marciapiedi e sentieri", C["sentiero"]), ("Binari", C["binari"]),
            ("Verde", C["verde"]), ("Erba alta: animali selvatici", C["erba_alta"]),
            ("Colle del Castello: animali di Montagna", C["colle"]), ("Acqua: fiumi e rogge", C["acqua"]),
            ("Zona notturna: animali di notte", "#7f8fbf")]


def mappa(data, out, win, tm, P, titolo, sottotitolo, luoghi, gioco, cats, titolo_elenco,
          erba=(), notte=(), colle=None, uscite=(), riquadri=(), casa=None, case=(), erba_semi=(), legenda=None, percorsi=(), togli=(), alto_min=1000):
    x0, y0, wm, hm = win
    s = 1 if tm >= 4 else 2
    feats = [f for f in data["feats"] if f["c"] not in togli]
    raster = mu.rasterizza(feats, x0, y0, wm, hm, s)
    tiles = mu.a_tile(raster, int(tm * s))
    if colle:
        tiles = mu.segna_colle(tiles, x0, y0, tm, colle[0], colle[1])
    th, tw = tiles.shape
    yy, xx = np.mgrid[0:th, 0:tw]
    cxm, cym = x0 + (xx + .5) * tm, y0 + (yy + .5) * tm
    def dentro(zone):
        m = np.zeros((th, tw), bool)
        for zx, zy, r in zone:
            m |= (cxm - zx) ** 2 + (cym - zy) ** 2 <= r * r
        return m
    tiles[dentro(erba) & np.isin(tiles, [mu.ID["verde"], mu.ID["bosco"]])] = mu.ID["erba_alta"]
    # erba alta che segue la forma vera del parco: si allarga sul verde partendo da un punto
    from collections import deque
    verdi = {mu.ID["verde"], mu.ID["bosco"]}
    for sx, sy, R in erba_semi:
        q = deque()
        tx0, ty0 = int((sx - x0) / tm), int((sy - y0) / tm)
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                ty, tx = ty0 + dy, tx0 + dx
                if 0 <= ty < th and 0 <= tx < tw and tiles[ty, tx] in verdi:
                    tiles[ty, tx] = mu.ID["erba_alta"]; q.append((ty, tx))
        while q:
            ty, tx = q.popleft()
            for ny, nx in ((ty + 1, tx), (ty - 1, tx), (ty, tx + 1), (ty, tx - 1)):
                if 0 <= ny < th and 0 <= nx < tw and tiles[ny, nx] in verdi and                         (x0 + nx * tm - sx) ** 2 + (y0 + ny * tm - sy) ** 2 <= R * R:
                    tiles[ny, nx] = mu.ID["erba_alta"]; q.append((ny, nx))
    img = mu.disegna_tile(tiles, P, seed=5)

    OXm, OYm = 20, 84
    panel_x = OXm + tw * P + 26
    cv = mu.Canvas(panel_x + 450, max(OYm + th * P + 40, alto_min))
    cv.im.paste(img, (OXm, OYm)); cv.d = ImageDraw.Draw(cv.im)
    nm = dentro(notte) & np.isin(tiles, [mu.ID[c] for c in ("piazza", "strada", "sentiero", "viale")])
    cv.overlay_circle_tiles(tiles, nm, (40, 60, 140, 60), OXm, OYm, P)
    k = P / tm
    X = lambda mx, my: (OXm + (mx - x0) * k, OYm + (my - y0) * k)

    for pts, colore, largo in percorsi:   # percorsi a piedi tra le zone (lista di punti in metri)
        xy = [X(px, py) for px, py in pts]
        cv.d.line(xy, fill="#ffffff", width=largo + 4, joint="curve")
        cv.d.line(xy, fill=colore, width=largo, joint="curve")

    tutte = ([(casa[0], casa[1], 3)] if casa else []) + list(case)
    for cxm_, cym_, torri in tutte:   # case di gioco disegnate sopra la città vera
        hx, hy = X(cxm_, cym_)
        w2 = max(9 * k, 12)
        cv.d.rectangle([hx - w2, hy - w2 * .7, hx + w2, hy + w2 * .7], fill="#f7f7f2", outline="#2b2b2b", width=2)
        cv.d.polygon([(hx - w2 - 3, hy - w2 * .7), (hx, hy - w2 * 1.5), (hx + w2 + 3, hy - w2 * .7)],
                     fill="#c0392b", outline="#2b2b2b")
        posti = [(0, 1.9)] if torri == 1 else [(-1.9, 1.3), (0, 1.9), (1.9, 1.3)][:torri]
        for i, (ox, oy) in enumerate(posti):
            tx, ty = hx + ox * w2, hy + oy * w2
            cv.d.rectangle([tx - 5, ty - 9, tx + 5, ty + 9], fill="#e8e2b0", outline="#6b6340", width=2)
            cv.d.line([tx, ty - 9, tx, ty - 16], fill="#ffffff", width=2)

    for wx, wy, ww, wh, label in riquadri:
        a, b = X(wx, wy)
        cv.d.rectangle([a, b, a + ww * k, b + wh * k], outline="#7b3fbf", width=3)
        cv.text(a + 4, b - 18, label, 12, "#7b3fbf", True)
    for mx, my, nome, dx, dy in luoghi:
        a, b = X(mx, my)
        cv.text(a + dx, b + dy, nome, 12 if P <= 4 else 13, "#2b2b2b", True, "mm")
    for (n, mx, my, cat, nome, desc) in gioco:
        a, b = X(mx, my)
        cv.marker(a, b, n, cat, r=13 if cat == "boss" else 11)
    for fx, fy, testo, anc in uscite:
        cv.text(OXm + fx * tw * P, OYm + fy * th * P, testo, 14, "#7b3fbf", True, anc)

    cv.text(OXm, 16, titolo, 26, bold=True, halo=False)
    cv.text(OXm, 52, f"{sottotitolo} · 1 tile = {tm:g} m · {tw} × {th} tile", 14, "#6f685c", halo=False)
    bar = 200 if tm >= 4 else 50
    mu.barra_scala(cv, OXm + tw * P - bar * k - 30, OYm + th * P + 10, bar, k)
    cv.text(OXm, OYm + th * P + 12, "Dati delle strade e degli edifici: © OpenStreetMap contributors (ODbL)",
            11, "#6f685c", halo=False)

    y = OYm
    cv.text(panel_x, y, "Terreno", 15, bold=True, halo=False); y += 28
    y = mu.legenda_tile(cv, panel_x, y, legenda or legenda_terreno()); y += 8
    cv.text(panel_x, y, "Gioco", 15, bold=True, halo=False); y += 28
    y = mu.legenda_cat(cv, panel_x, y, cats); y += 8
    cv.text(panel_x, y, titolo_elenco, 15, bold=True, halo=False); y += 28
    mu.elenco(cv, panel_x, y, [(n, c, nome, desc) for (n, a, b, c, nome, desc) in gioco])
    cv.im.save(out, optimize=True)
    print("salvato", out, cv.im.size, "tile", tw, th)


# ------------------------------------------------------------------ le 4 mappe
W_STAZIONE = (640, 1560, 500, 400)
W_CENTRO = (2080, 330, 600, 600)
W_PARCO = (1180, 1150, 560, 560)


def panoramica(data, out):
    W, H = data["W"], data["H"]
    gioco = [
        (1, *STAZIONE, "servizio", "Stazione Gorizia Centrale", "Treno per Udine e fermata del bus. Vedi la mappa della stazione."),
        (2, *CORSO_MEZZO, "allenatore", "Franco, vecchio doganiere",
         "Su Corso Italia, a metà strada. Volpe rossa, Gatto selvatico, Sciacallo dorato. Lv 35-40"),
        (3, *RIMEMBRANZA, "boss", "Palestra del parco",
         "Parco della Rimembranza: il custode Mirko. Vedi la mappa del parco."),
        (4, *CASA, "gente", "Casa di Blaze, Maren e Shay", "Con le loro 3 palestre di casa. Posizione inventata."),
        (5, *PIAZZA_VITTORIA, "boss", "Vesna, la ranger del Carso",
         "Palestra boss in Piazza della Vittoria. Vedi la mappa del centro."),
        (6, 610, 690, "chest", "Chest media", "Sulla riva dell'Isonzo."),
        (7, 1860, 470, "chest", "Chest piccola", "Nei Giardini Pubblici di Corso Verdi."),
    ]
    luoghi = [
        (*STAZIONE, "Gorizia Centrale", 0, 22), (1150, 1420, "Corso Italia", 0, 0),
        (*RIMEMBRANZA, "Parco della Rimembranza", 0, -22), (*PIAZZA_VITTORIA, "Piazza della Vittoria", -10, -22),
        (*CASTELLO, "Castello", 30, 22), (*GIARDINI, "Giardini Pubblici", 0, -22),
        (1550, 420, "Parco della Valletta del Corno", 0, 0), (2268, 795, "Piazza Cavour", 0, 16),
        (2000, 1132, "Borgo San Rocco", 0, 18), (1866, 82, "Parco Coronini", 0, 16),
        (440, 900, "Isonzo", 0, 0), (1335, 1193, "Largo del Milite Ignoto", -70, -6),
    ]
    uscite = [(0.99, 0.03, "↑ Piazza Transalpina e Nova Gorica", "rm"), (0.01, 0.97, "↓ Parco naturale dell'Isonzo", "lm"),
              (0.01, 0.80, "← verso il ponte sull'Isonzo", "lm")]
    riquadri = [(*W_STAZIONE, "Mappa della stazione"), (*W_CENTRO, "Mappa del centro e del castello"),
                (*W_PARCO, "Mappa del parco e della casa")]
    mappa(data, out, (0, 0, W, H), 5, 3, "Gorizia",
          f"Prototipo · strade ed edifici veri · circa {round(W / 100) / 10} × {round(H / 100) / 10} km",
          luoghi, gioco, ["boss", "servizio", "allenatore", "gente", "chest"], "A Gorizia",
          erba=ERBA_ISONZO + ERBA_PARCHI, notte=[(*PIAZZA_VITTORIA, 160)], colle=COLLE_GO,
          uscite=uscite, riquadri=riquadri, casa=CASA)


def stazione(data, out):
    gioco = [
        (1, 860, 1790, "servizio", "Nini, la bigliettaia", "Biglietti e abbonamenti del treno per Udine."),
        (2, 905, 1765, "fermata", "Fermata del bus", "L'unica fermata di Gorizia, davanti alla stazione."),
        (3, 800, 1785, "gente", "L'edicolante", "Il giornale: chi ha rubato quale palestra."),
        (4, 950, 1735, "chest", "Chest piccola", "Dietro l'edicola, sul piazzale."),
        (5, 990, 1690, "allenatore", "Ivan, ciclista", "Arriva in bici dalla casa. Passero, Donnola, Rana verde. Lv 6-10"),
    ]
    luoghi = [(*STAZIONE, "Gorizia Centrale", 0, 34), (*PIAZZALE, "Piazzale Martiri per la Libertà d'Italia", 60, -40),
              (1040, 1640, "Corso Italia →", 0, 0), (700, 1940, "binari per Udine ←", 0, 0)]
    mappa(data, out, W_STAZIONE, 2, 5, "Gorizia · Stazione", "Prototipo · arrivo del treno da Udine",
          luoghi, gioco, ["servizio", "fermata", "gente", "allenatore", "chest"], "Alla stazione")


def centro(data, out):
    gioco = [
        (1, 2250, 470, "boss", "Vesna, la ranger del Carso",
         "Boss della palestra in Piazza della Vittoria. Sciacallo dorato, Lupo, Orso bruno. Lv 50"),
        (2, 2205, 430, "servizio", "Mirela, negozio di animali", "Cibo, cure e strumenti di cattura."),
        (3, 2290, 515, "servizio", "Dottor Zorzi, veterinario", "Cure e rianimazione."),
        (4, 2470, 560, "chest", "Chest grande", "Nel cortile del Castello. 40-50 coin e un uovo."),
        (5, 2526, 814, "gente", "Porta Leopoldina", "L'entrata del Borgo Castello. Da qui si sale."),
        (6, 2300, 790, "gente", "La signora del Borgo",
         "In Piazza Cavour. Racconta di lupi e orsi che scendono dal Carso."),
    ]
    luoghi = [(*PIAZZA_VITTORIA, "Piazza della Vittoria", 0, -26), (*CASTELLO, "Castello di Gorizia", 0, 26),
              (2235, 506, "Sant'Ignazio", -70, 6), (2424, 705, "Borgo Castello", 0, 18),
              (2268, 795, "Piazza Cavour", -10, 22), (2570, 504, "Parco del Castello", 30, -18)]
    mappa(data, out, W_CENTRO, 2, 4, "Gorizia · Centro e Castello", "Prototipo · la piazza grande e il colle",
          luoghi, gioco, ["boss", "servizio", "gente", "chest"], "In centro",
          notte=[(*PIAZZA_VITTORIA, 160)], colle=COLLE_GO)


def parco(data, out):
    gioco = [
        (1, 1425, 1300, "boss", "Mirko, il giardiniere",
         "Custode della palestra del parco. Lepre, Ramarro, Salamandra pezzata. Lv 25-30"),
        (2, 1380, 1250, "allenatore", "Anja, studentessa", "Capriolo, Salamandra pezzata, Gambero di fiume. Lv 15-20"),
        (3, 1460, 1340, "chest", "Chest media", "Sotto gli alberi del parco."),
        (4, *CASA, "gente", "Casa di Blaze, Maren e Shay",
         "Si parte da qui. Le 3 torri sono le palestre di casa. Posizione inventata: spostala dove vuoi."),
        (5, 1440, 1560, "chest", "Chest piccola", "Nel cortile vicino a casa."),
        (6, 1330, 1500, "allenatore", "Ivan, ciclista", "Passero, Donnola, Rana verde. Lv 6-10"),
        (7, 1255, 1430, "gente", "Il postino", "Ogni mattina porta le 3 missioni del giorno."),
    ]
    luoghi = [(*RIMEMBRANZA, "Parco della Rimembranza", 0, -34), (1335, 1193, "Largo del Milite Ignoto", 0, -16),
              (1260, 1330, "Corso Italia", 0, 0), (1560, 1440, "Via Duca d'Aosta", 0, 0)]
    mappa(data, out, W_PARCO, 2, 4, "Gorizia · Parco e casa", "Prototipo · l'incrocio di Corso Italia",
          luoghi, gioco, ["boss", "allenatore", "gente", "chest"], "Al parco e a casa",
          erba=[(RIMEMBRANZA[0], RIMEMBRANZA[1], 110)], casa=CASA)


if __name__ == "__main__":
    mu.imposta_riquadro(BBOX)
    data = json.load(open(sys.argv[1], encoding="utf-8"))
    out = sys.argv[2]
    panoramica(data, f"{out}/gorizia.png")
    stazione(data, f"{out}/gorizia-stazione.png")
    centro(data, f"{out}/gorizia-centro.png")
    parco(data, f"{out}/gorizia-parco-casa.png")
