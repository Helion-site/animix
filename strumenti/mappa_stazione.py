"""Mappa a tile della stazione di Udine e del parco piccolo (prototipo Animix).

Il terreno è a caselle da 2 metri, le stesse del gioco. Sopra ci sono i dettagli veri di OpenStreetMap
(© OpenStreetMap contributors, ODbL):
- i binari uno per uno, i marciapiedi dei treni con la linea gialla e le pensiline;
- il sottopassaggio, il cavalcavia e l'autostazione con le sue corsie;
- gli alberi, le panchine, i lampioni, le rastrelliere, le strisce pedonali e le auto nei parcheggi.
I treni, i bus e le auto sono disegnati per dare vita alla mappa: non sono dati veri.
Il livello di gioco (NPC, chest, casa di Silvy) sta sopra, in metri nel riquadro BB.

Uso:  python mappa_stazione.py CARTELLA_USCITA     (legge dati/stazione_osm.json)
I dati si rifanno con osm_stazione.py partendo da un download della Overpass API.
"""
import json, math, sys, textwrap
from collections import deque

import numpy as np
from PIL import Image, ImageDraw

import mappa_udine as mu

BB = (46.05036, 13.23878, 46.05851, 13.24862)     # sud, ovest, nord, est
TM = 2                                            # metri per casella
P = 5                                             # pixel per casella
K = P / TM                                        # pixel per metro
OX, OY = 20, 84                                   # dove comincia la mappa nel PNG (lo legge anche il gioco)

# ------------------------------------------------------------------ il livello di gioco (metri nel riquadro BB)
FERMATA = (338, 156)        # la fermata del bus all'autostazione: la usano anche le strade tra le zone
CASA_SILVY = (633, 672)     # posizione inventata
PARCO = (383, 832)

GIOCO = [
    (1, 248, 261, "servizio", "Nini, la bigliettaia",
     "Davanti all'ingresso della stazione. Treno per Gorizia: biglietti e abbonamenti."),
    (2, FERMATA[0], FERMATA[1], "fermata", "Fermata dell'autostazione", "La fermata del bus della stazione."),
    (3, 263, 250, "chest", "Chest piccola", "Sul piazzale davanti alla stazione, dietro le biciclette."),
    (4, 410, 800, "allenatore", "Noemi, porta a spasso il cane",
     "Nel parco piccolo. Cane randagio, Merlo, Coccinella. Lv 8-12"),
    (5, 338, 818, "chest", "Chest piccola", "Nel parco piccolo, vicino alle panchine."),
    (6, CASA_SILVY[0], CASA_SILVY[1], "gente", "Casa di Silvy",
     "La casa più in basso, a sud-est della stazione. Posizione inventata."),
    (7, 600, 690, "allenatore", "Rita, la signora dei gatti",
     "Vicino a casa di Silvy. Gatto randagio, Gatto randagio, Topolino. Lv 5-8"),
]
CASE = [(CASA_SILVY[0], CASA_SILVY[1], 1)]
CATS = ["boss", "servizio", "allenatore", "gente", "fermata", "chest"]
ERBA_SEMI = [(PARCO[0], PARCO[1], 110)]
USCITE = [(0.60, 0.012, "↑ centro di Udine", "mt"), (0.008, 0.15, "← Parco Moretti", "lm")]

# nomi dei posti: (x, y, testo, dimensione, colore)
LUOGHI = [
    (262, 279, "Stazione di Udine", 16, "#1f2a44"), (343, 108, "Autostazione", 13, "#2b2b2b"),
    (470, 128, "Piazzale D'Annunzio", 13, "#2b2b2b"), (458, 52, "Porta Aquileia", 12, "#2b2b2b"),
    (383, 760, "Parco Ilaria Alpi e Miran Hrovatin", 13, "#2b2b2b"),
    (372, 334, "Sottopassaggio", 10, "#5c4630"), (402, 520, "Roggia di Palma", 10, "#1f5f94"),
]
# i binari: (le ref dei marciapiedi, il nome)
BINARI = [(("1",), "Binario 1"), (("3", "4"), "Binari 3 e 4"), (("5", "6"), "Binari 5 e 6"), (("7", "8"), "Binari 7 e 8")]
# i treni: (binario, carrozze, colore della fascia, punto in metri dove sta il centro del treno)
TRENI = [("1", 5, (31, 122, 77), (262, 290)), ("4", 4, (40, 90, 160), (350, 262)), ("7", 3, (190, 52, 44), (320, 307))]

# ------------------------------------------------------------------ classi del terreno
F = ["terreno", "verde", "bosco", "campo", "parcheggio", "piazza", "acqua", "viale", "strada", "sentiero", "scale",
     "edificio", "chiesa", "muro", "erba_alta", "massicciata", "banchina", "stazione", "coltivato", "ponte", "cortile"]
FID = {c: i for i, c in enumerate(F)}
A_GIOCO = {"massicciata": "binari", "banchina": "piazza", "stazione": "edificio", "ponte": "viale", "cortile": "terreno"}
SOGLIE = [("coltivato", .4), ("verde", .4), ("bosco", .4), ("campo", .4), ("parcheggio", .4), ("massicciata", .3),
          ("piazza", .4), ("banchina", .35), ("sentiero", .25), ("scale", .25), ("strada", .3), ("viale", .3),
          ("acqua", .25), ("ponte", .3), ("edificio", .45), ("chiesa", .45), ("stazione", .4), ("muro", .2)]
COLORI = {  # colore di base e quanto varia da un pixel all'altro
    "terreno": ("#cfc6b2", 4), "verde": ("#86be60", 6), "bosco": ("#4b8a3d", 7), "campo": ("#78ad5a", 3),
    "parcheggio": ("#a6a6a1", 3), "piazza": ("#e5dbc4", 3), "acqua": ("#4d9ad0", 3), "viale": ("#7f7f7c", 3),
    "strada": ("#9a9a97", 3), "sentiero": ("#dad3c3", 3), "scale": ("#bdb199", 3), "edificio": ("#b8644f", 0),
    "chiesa": ("#d6c3a0", 0), "muro": ("#6b6156", 4), "erba_alta": ("#4c9a3c", 5), "massicciata": ("#8b7f72", 9),
    "banchina": ("#ccc8c0", 3), "stazione": ("#e6d9bd", 0), "coltivato": ("#b4bc72", 5), "ponte": ("#8c8c89", 3),
    "cortile": ("#cfc6b2", 4),
}
EDIFICI = ("edificio", "chiesa", "stazione")
STRADE = ("strada", "viale", "ponte", "parcheggio")


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


# ------------------------------------------------------------------ geometria delle linee
def lunghezza(pts):
    return sum(math.dist(a, b) for a, b in zip(pts, pts[1:]))


def campiona(pts, passo, inizio=0.0):
    """Punti ogni `passo` metri lungo la linea: (x, y, ux, uy) con la direzione."""
    out, s_prossimo, s = [], inizio, 0.0
    for a, b in zip(pts, pts[1:]):
        L = math.dist(a, b)
        if L == 0:
            continue
        ux, uy = (b[0] - a[0]) / L, (b[1] - a[1]) / L
        while s_prossimo <= s + L:
            t = s_prossimo - s
            out.append((a[0] + ux * t, a[1] + uy * t, ux, uy))
            s_prossimo += passo
        s += L
    return out


def sposta(pts, d):
    """La linea spostata di d metri a sinistra (rispetto al verso della linea)."""
    out = []
    n = len(pts)
    for i in range(n):
        dirs = []
        if i > 0:
            dirs.append((pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]))
        if i < n - 1:
            dirs.append((pts[i + 1][0] - pts[i][0], pts[i + 1][1] - pts[i][1]))
        dx = sum(v[0] / (math.hypot(*v) or 1) for v in dirs)
        dy = sum(v[1] / (math.hypot(*v) or 1) for v in dirs)
        L = math.hypot(dx, dy) or 1
        out.append((pts[i][0] + dy / L * d, pts[i][1] - dx / L * d))
    return out


def tratto(pts, s0, s1):
    """La parte della linea tra s0 e s1 metri dall'inizio."""
    out, s = [], 0.0
    for a, b in zip(pts, pts[1:]):
        L = math.dist(a, b)
        if L == 0:
            continue
        for t in (s0, s1):
            if s <= t <= s + L and (not out or t == s1):
                f = (t - s) / L
                out.append((a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f))
        if s0 < s + L and s < s1 and s + L < s1:
            out.append(b)
        s += L
    return out


def px(p):
    return (p[0] * K, p[1] * K)


def s_vicino(pts, q):
    """A quanti metri dall'inizio della linea c'è il punto più vicino a q."""
    best, s = (1e18, 0.0), 0.0
    for a, b in zip(pts, pts[1:]):
        L = math.dist(a, b)
        if L == 0:
            continue
        t = max(0.0, min(L, ((q[0] - a[0]) * (b[0] - a[0]) + (q[1] - a[1]) * (b[1] - a[1])) / L))
        p = (a[0] + (b[0] - a[0]) * t / L, a[1] + (b[1] - a[1]) * t / L)
        if math.dist(p, q) < best[0]:
            best = (math.dist(p, q), s + t)
        s += L
    return best[1]


# ------------------------------------------------------------------ dai dati alle classi
def classe_fine(f):
    t, c = f["t"], f["c"]
    if c in ("", "alberi"):
        return None
    alto = t.get("bridge") not in (None, "no") and t.get("layer", "1").isdigit()
    if c == "edificio":
        return "stazione" if t.get("building") == "train_station" else "edificio"
    if c == "piazza" and t.get("railway") == "platform":
        return "banchina"
    if c == "binari":
        return "massicciata"
    if c in ("viale", "strada") and alto:
        return "ponte"
    return c


def rasterizza(feats, W, H, s):
    """Una classe fine per pixel, s pixel per metro. Restituisce anche gli edifici numerati."""
    img = Image.new("L", (int(W * s), int(H * s)), FID["terreno"])
    num = Image.new("I", img.size, 0)
    d, dn = ImageDraw.Draw(img), ImageDraw.Draw(num)
    Q = lambda pts: [(x * s, y * s) for x, y in pts]
    fc = [(classe_fine(f), f) for f in feats]

    def poly(c, filtro=lambda f: True):
        for cf, f in fc:
            if cf == c and f["k"] == "poly" and len(f["p"]) > 2 and filtro(f):
                d.polygon(Q(f["p"]), fill=FID[c])

    def line(c, filtro=lambda f: True):
        for cf, f in fc:
            if cf == c and f["k"] == "line" and filtro(f):
                d.line(Q(f["p"]), fill=FID[c], width=max(1, round(f["w"] * s)), joint="curve")

    for c in ("coltivato", "verde", "bosco", "campo", "parcheggio", "massicciata", "piazza", "banchina", "acqua"):
        poly(c)
    for c in ("massicciata", "sentiero", "scale", "strada", "piazza", "banchina", "viale", "acqua"):
        line(c, lambda f: not (f["t"].get("bridge") not in (None, "no")))
    line("sentiero", lambda f: f["t"].get("bridge") not in (None, "no"))     # passerelle sulla roggia
    line("ponte")
    edifici = []
    for cf, f in fc:
        if cf in EDIFICI and f["k"] == "poly" and len(f["p"]) > 2:
            d.polygon(Q(f["p"]), fill=FID[cf])
            edifici.append(f)
            dn.polygon(Q(f["p"]), fill=len(edifici))
    for cf, f in fc:
        if cf == "cortile" and len(f["p"]) > 2:
            d.polygon(Q(f["p"]), fill=FID["terreno"])
            dn.polygon(Q(f["p"]), fill=0)
    line("muro")
    return np.array(img), np.array(num, dtype=np.int32), edifici


def a_caselle(raster, num, b):
    h, w = raster.shape[0] // b, raster.shape[1] // b
    blocks = raster[:h * b, :w * b].reshape(h, b, w, b).transpose(0, 2, 1, 3)
    out = np.full((h, w), FID["terreno"], dtype=np.uint8)
    for c, q in SOGLIE:
        out[(blocks == FID[c]).sum(axis=(2, 3)) >= q * b * b] = FID[c]
    bid = num[b // 2::b, b // 2::b][:h, :w]
    return out, bid


def erba_alta(ft, semi):
    th, tw = ft.shape
    verdi = {FID["verde"], FID["bosco"]}
    for sx, sy, R in semi:
        tx0, ty0 = int(sx / TM), int(sy / TM)
        q = deque()
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                ty, tx = ty0 + dy, tx0 + dx
                if 0 <= ty < th and 0 <= tx < tw and ft[ty, tx] in verdi:
                    ft[ty, tx] = FID["erba_alta"]; q.append((ty, tx))
        while q:
            ty, tx = q.popleft()
            for ny, nx in ((ty + 1, tx), (ty - 1, tx), (ty, tx + 1), (ty, tx - 1)):
                if 0 <= ny < th and 0 <= nx < tw and ft[ny, nx] in verdi and \
                        (nx * TM - sx) ** 2 + (ny * TM - sy) ** 2 <= R * R:
                    ft[ny, nx] = FID["erba_alta"]; q.append((ny, nx))
    return ft


# ------------------------------------------------------------------ il terreno a pixel
def vicino_diverso(m, dy, dx):
    """Caselle di m il cui vicino (dy, dx) non è in m (i bordi della mappa non contano)."""
    v = np.ones_like(m)
    if dy == -1: v[1:] = m[:-1]
    if dy == 1: v[:-1] = m[1:]
    if dx == -1: v[:, 1:] = m[:, :-1]
    if dx == 1: v[:, :-1] = m[:, 1:]
    return m & ~v


def bordo_pixel(img, mtile, lato, colore=None, delta=0):
    """Colora la riga di pixel di un lato delle caselle segnate."""
    ys, xs = np.nonzero(mtile)
    for ty, tx in zip(ys, xs):
        y0, x0 = ty * P, tx * P
        sl = {"su": (slice(y0, y0 + 1), slice(x0, x0 + P)), "giu": (slice(y0 + P - 1, y0 + P), slice(x0, x0 + P)),
              "sx": (slice(y0, y0 + P), slice(x0, x0 + 1)), "dx": (slice(y0, y0 + P), slice(x0 + P - 1, x0 + P))}[lato]
        if colore is not None:
            img[sl] = colore
        else:
            img[sl] = img[sl] + delta


def terreno(ft, seed=11):
    th, tw = ft.shape
    rng = np.random.default_rng(seed)
    base = np.array([rgb(COLORI[c][0]) for c in F], dtype=np.int16)
    amp = np.array([COLORI[c][1] for c in F], dtype=np.float32)
    fp = np.repeat(np.repeat(ft, P, 0), P, 1)
    H, W = fp.shape
    img = base[fp].astype(np.int16)
    # rumore a quadri di 41 x 37 pixel che si ripetono: si vede uguale, ma il PNG pesa molto meno
    ripeti = lambda a: np.tile(a, (H // a.shape[0] + 1, W // a.shape[1] + 1))[:H, :W]
    img += (ripeti(rng.standard_normal((37, 41))) * amp[fp]).astype(np.int16)[..., None]
    yy, xx = np.mgrid[0:H, 0:W]
    lx, ly = xx % P, yy % P
    r = ripeti(rng.random((43, 47)))
    is_ = lambda *cs: np.isin(fp, [FID[c] for c in cs])
    # lastre dei marciapiedi, delle piazze e delle banchine
    img[is_("sentiero", "banchina") & ((lx == 0) | (ly == 0))] -= 7
    tpar = ((xx // P + yy // P) % 2 == 0)
    img[is_("piazza") & tpar] += 3
    img[is_("piazza") & ((lx == 0) | (ly == 0))] -= 5
    # ghiaia dei binari
    m = is_("massicciata")
    img[m & (r < .10)] -= 16
    img[m & (r > .95)] += 14
    # prati, erba alta, bosco
    m = is_("verde")
    img[m & (r < .05)] += np.array([-4, 14, -6], dtype=np.int16)
    for col, a, b in (("#f2efe0", .9965, .9978), ("#f2d14b", .9978, .9988), ("#e58fb0", .9988, 1.0)):
        img[m & (r >= a) & (r < b)] = rgb(col)
    m = is_("erba_alta")
    img[m & (r < .22)] = rgb("#2f6e27")
    img[m & (r > .94)] = rgb("#7cc25f")
    m = is_("bosco")
    tono = rng.integers(-9, 10, size=(th, tw))
    img[m] += np.repeat(np.repeat(tono, P, 0), P, 1)[m][:, None].astype(np.int16)
    img[m & (r < .16)] = rgb("#2f6a2c")
    m = is_("acqua")
    img[m & (r < .05)] = rgb("#8fcaf0")
    img[m & (yy % 4 == 0) & (r < .35)] += 9
    img[is_("coltivato") & (yy % 3 == 0)] -= 12
    img[is_("strada", "viale", "ponte", "parcheggio") & (r < .02)] -= 9
    # bordi: marciapiedi dritti, prati con la siepe, rive
    T = lambda *cs: np.isin(ft, [FID[c] for c in cs])
    strade = T(*STRADE)
    for lato, (dy, dx) in (("su", (-1, 0)), ("giu", (1, 0)), ("sx", (0, -1)), ("dx", (0, 1))):
        bordo_pixel(img, vicino_diverso(strade, dy, dx), lato, rgb("#d6d2c8"))
        bordo_pixel(img, vicino_diverso(T("verde", "erba_alta", "bosco"), dy, dx), lato, delta=-16)
        bordo_pixel(img, vicino_diverso(T("acqua"), dy, dx), lato, rgb("#2f6f9e"))
    return img


# ------------------------------------------------------------------ edifici in 2.5D
TETTI_CASE = ["#b5634b", "#bf7254", "#a95a45", "#c27b5c", "#b06a50", "#b8705a"]
TETTI_PIATTI = ["#9aa0a3", "#8e959a", "#a7a49d", "#b2ab9e", "#a2a7a9"]
TETTI_BASSI = ["#8d7f72", "#958676", "#7f7468"]
MURI = ["#ddc9a4", "#e3cfa8", "#d9b99c", "#cfc2ad", "#e6d6bf", "#d7c0a0"]


def piani(t):
    v = t.get("building:levels", "")
    if v.replace(".", "", 1).isdigit():
        return float(v)
    h = t.get("height", "").replace("m", "").strip()
    if h.replace(".", "", 1).isdigit():
        return float(h) / 3.2
    return {"hut": 1, "garage": 1, "garages": 1, "shed": 1, "roof": 1, "service": 1, "house": 2,
            "train_station": 3}.get(t.get("building"), 3)


def stile(f, i):
    t = f["t"]
    b = t.get("building", "yes")
    rnd = np.random.default_rng(i * 7919 + 3)
    if b == "train_station":            # tetto blu-ardesia e facciata chiara: si riconosce subito
        return dict(tetto=np.array(rgb("#6a7480"), np.int16), muro=np.array(rgb("#f1e6cd"), np.int16),
                    tipo="stazione", piani=piani(t))
    elif f["c"] == "chiesa":
        tetto, tipo = "#d6c3a0", "piatto"
    elif b in ("hut", "garage", "garages", "shed", "carport", "service"):
        tetto, tipo = TETTI_BASSI[rnd.integers(len(TETTI_BASSI))], "piatto"
    elif b in ("industrial", "commercial", "retail", "warehouse", "office", "government", "public", "school",
               "hospital", "university", "college", "supermarket", "transportation", "sports_hall", "kindergarten"):
        tetto, tipo = TETTI_PIATTI[rnd.integers(len(TETTI_PIATTI))], "piatto"
    else:
        tetto, tipo = TETTI_CASE[rnd.integers(len(TETTI_CASE))], "coppi"
    return dict(tetto=np.array(rgb(tetto), np.int16), muro=np.array(rgb(MURI[rnd.integers(len(MURI))]), np.int16),
                tipo=tipo, piani=piani(t))


def disegna_edifici(img, ft, bid, edifici, seed=5):
    th, tw = ft.shape
    rng = np.random.default_rng(seed)
    E = np.isin(ft, [FID[c] for c in EDIFICI])
    bid = np.where(E, bid, 0)
    bid[E & (bid == 0)] = -1
    stili = {i + 1: stile(f, i) for i, f in enumerate(edifici)}
    stili[-1] = dict(tetto=np.array(rgb("#b8644f"), np.int16), muro=np.array(rgb(MURI[0]), np.int16),
                     tipo="coppi", piani=2)
    Epx = np.repeat(np.repeat(E, P, 0), P, 1)
    # ombra verso sud-est
    om = np.zeros_like(Epx)
    om[3:, 3:] = Epx[:-3, :-3]
    img[om & ~Epx] = (img[om & ~Epx] * 0.78).astype(np.int16)
    # tetti
    H, W = Epx.shape
    yy, xx = np.mgrid[0:P, 0:P]
    for ty, tx in zip(*np.nonzero(E)):
        s = stili.get(int(bid[ty, tx]), stili[-1])
        blk = np.broadcast_to(s["tetto"], (P, P, 3)).copy()
        blk += rng.integers(-3, 4, size=(P, P, 1)).astype(np.int16)
        gy = ty * P + yy
        if s["tipo"] == "coppi":
            blk[(gy % 2) == 0] -= 7
        elif s["tipo"] == "stazione":
            blk[((ty * P + yy) % 3) == 0] += 14
        stesso = lambda y, x: 0 <= y < th and 0 <= x < tw and bid[y, x] == bid[ty, tx]
        if not stesso(ty - 1, tx): blk[0] += 24
        if not stesso(ty, tx - 1): blk[:, 0] += 12
        if not stesso(ty + 1, tx): blk[P - 1] -= 28
        if not stesso(ty, tx + 1): blk[:, P - 1] -= 18
        img[ty * P:(ty + 1) * P, tx * P:(tx + 1) * P] = blk
    # facciate sotto i tetti: l'altezza in 2.5D
    for ty, tx in zip(*np.nonzero(E[:-1] & ~E[1:])):
        s = stili.get(int(bid[ty, tx]), stili[-1])
        fh = int(np.clip(round(1 + s["piani"] * .9), 2, P))
        y0, x0 = (ty + 1) * P, tx * P
        muro = (s["muro"] * (.9 if s["tipo"] == "stazione" else .72)).astype(np.int16)
        img[y0:y0 + fh, x0:x0 + P] = muro
        img[y0 + fh - 1, x0:x0 + P] = (muro * .8).astype(np.int16)
        if s["tipo"] == "stazione":          # archi alti delle finestre
            img[y0 + 1:y0 + fh - 1, x0 + 1:x0 + P - 1:2] = (70, 84, 104)
        elif fh >= 3:
            for wy in range(y0 + 1, y0 + fh - 1, 2):
                img[wy, x0 + 1:x0 + P:2] = (52, 60, 70)
    return img


# ------------------------------------------------------------------ dettagli disegnati sopra
def poly_mask(feats, filtro, size):
    m = Image.new("L", size, 0)
    d = ImageDraw.Draw(m)
    for f in feats:
        if f["k"] == "poly" and len(f["p"]) > 2 and filtro(f):
            d.polygon([px(p) for p in f["p"]], fill=255)
    return np.array(m) > 0


def erodi(m, n=1):
    for _ in range(n):
        e = m.copy()
        e[1:] &= m[:-1]; e[:-1] &= m[1:]; e[:, 1:] &= m[:, :-1]; e[:, :-1] &= m[:, 1:]
        m = e
    return m


def disegna_binari(d, feats):
    rotaie = [f for f in feats if f["t"].get("railway") in ("rail", "light_rail", "disused", "abandoned")
              and f["t"].get("tunnel") is None and f["k"] == "line"]
    for f in rotaie:          # massicciata liscia sotto ogni binario
        d.line([px(p) for p in f["p"]], fill=(128, 116, 104), width=round(3.6 * K), joint="curve")
    for f in rotaie:
        vecchio = f["t"].get("railway") in ("disused", "abandoned")
        for x, y, ux, uy in campiona(f["p"], 1.15):
            a, b = (x - uy * 1.3, y + ux * 1.3), (x + uy * 1.3, y - ux * 1.3)
            d.line([px(a), px(b)], fill=(96, 76, 58) if not vecchio else (120, 104, 88), width=1)
        for off in (-.72, .72):
            d.line([px(p) for p in sposta(f["p"], off)], fill=(206, 208, 210) if not vecchio else (150, 120, 96),
                   width=1)


def disegna_banchine(img, feats):
    """Marciapiedi dei treni: cemento, bordo scuro e la linea gialla."""
    size = (img.shape[1], img.shape[0])
    m = poly_mask(feats, lambda f: f["t"].get("railway") == "platform", size)
    e1, e2 = erodi(m, 1), erodi(m, 2)
    base = np.array(rgb("#cdc9c1"), np.int16)
    yy, xx = np.nonzero(m)
    img[yy, xx] = base + ((xx // 6 + yy // 6) % 2 * 4)[:, None]
    img[m & ~e1] = rgb("#6c6862")
    img[e1 & ~e2] = rgb("#e9c335")
    return m


def disegna_pensiline(lay, feats):
    """Pensiline e tettoie: tetto grigio-ardesia un po' trasparente, con il colmo.
    Sui marciapiedi dei treni la pensilina copre la parte segnata "shelter=yes"."""
    m = poly_mask(feats, lambda f: f["t"].get("railway") == "platform" and f["t"].get("shelter") == "yes", lay.size)
    tetto = erodi(m, 2)
    a = np.array(lay)
    a[tetto] = (84, 104, 116, 215)
    a[erodi(tetto, 3) & ~erodi(tetto, 4)] = (128, 148, 160, 230)
    a[tetto & ~erodi(tetto, 1)] = (44, 56, 64, 255)
    om = np.zeros_like(tetto)
    om[3:, 3:] = tetto[:-3, :-3]
    a[om & ~tetto & (a[..., 3] == 0)] = (0, 0, 0, 45)
    lay.paste(Image.fromarray(a, "RGBA"))
    d = ImageDraw.Draw(lay)
    for f in feats:
        if f["t"].get("building") != "roof" or f["k"] != "poly" or len(f["p"]) < 3:
            continue
        pts = [px(p) for p in f["p"]]
        ombra = [(x + 3, y + 3) for x, y in pts]
        d.polygon(ombra, fill=(0, 0, 0, 50))
        d.polygon(pts, fill=(84, 104, 116, 205), outline=(46, 58, 66, 255))
        # colmo lungo il lato più lungo
        xs, ys = [p[0] for p in f["p"]], [p[1] for p in f["p"]]
        cx, cy = sum(xs) / len(xs), sum(ys) / len(ys)
        a, b = max(zip(f["p"], f["p"][1:]), key=lambda s: math.dist(*s))
        L = math.dist(a, b)
        if L > 8:
            ux, uy = (b[0] - a[0]) / L, (b[1] - a[1]) / L
            d.line([px((cx - ux * L * .45, cy - uy * L * .45)), px((cx + ux * L * .45, cy + uy * L * .45))],
                   fill=(132, 152, 164, 230), width=1)


def disegna_sottopassaggi(d, feats):
    for f in feats:
        t = f["t"]
        if f["k"] != "line" or t.get("tunnel") is None:
            continue
        acqua = "waterway" in t or t.get("man_made") == "waterway"
        if t.get("access") == "no":
            continue
        for x, y, ux, uy in campiona(f["p"], 2.6):
            a, b = px((x, y)), px((x + ux * 1.5, y + uy * 1.5))
            if acqua:
                d.line([a, b], fill=(60, 120, 190), width=1)
            else:                   # tratteggio chiaro con il bordo scuro: si vede anche sui binari
                d.line([a, b], fill=(58, 42, 30), width=4)
                d.line([a, b], fill=(246, 226, 170), width=2)


def disegna_strisce(d, feats):
    for f in feats:
        t = f["t"]
        if f["k"] != "line" or not (t.get("footway") == "crossing" or t.get("crossing") in ("marked", "zebra", "uncontrolled")):
            continue
        for x, y, ux, uy in campiona(f["p"], 1.2, .6):
            a, b = (x - uy * 1.4, y + ux * 1.4), (x + uy * 1.4, y - ux * 1.4)
            d.line([px(a), px(b)], fill=(244, 244, 240), width=1)


def disegna_mezzeria(d, feats):
    for f in feats:
        t = f["t"]
        if f["c"] != "viale" or f["k"] != "line" or t.get("tunnel") or t.get("oneway") == "yes":
            continue
        for x, y, ux, uy in campiona(f["p"], 6.0, 2.0):
            d.line([px((x, y)), px((x + ux * 3, y + uy * 3))], fill=(236, 236, 228), width=1)


def disegna_ponti(d, feats):
    for f in feats:
        t = f["t"]
        if f["k"] == "line" and f["c"] in ("viale", "strada") and t.get("bridge") not in (None, "no"):
            for off in (-f["w"] / 2 - .3, f["w"] / 2 + .3):
                d.line([px(p) for p in sposta(f["p"], off)], fill=(70, 70, 68), width=2)


def disegna_campi(d, feats):
    for f in feats:
        if f["c"] != "campo" or f["k"] != "poly" or len(f["p"]) < 3:
            continue
        sport = f["t"].get("sport", "")
        fondo = (196, 120, 82) if sport == "tennis" else (183, 103, 76) if "basket" in sport else (108, 168, 82)
        pts = [px(p) for p in f["p"]]
        d.polygon(pts, fill=fondo)
        xs, ys = [p[0] for p in f["p"]], [p[1] for p in f["p"]]
        cx, cy = sum(xs) / len(xs), sum(ys) / len(ys)
        interno = [px((cx + (x - cx) * .9, cy + (y - cy) * .9)) for x, y in f["p"]]
        d.line(interno + [interno[0]], fill=(240, 240, 232), width=1)


AUTO = [(236, 236, 232), (190, 192, 196), (44, 46, 52), (178, 44, 40), (46, 84, 150), (120, 124, 128), (220, 200, 150)]


def rettangolo(c, u, L, Wd):
    ux, uy = u
    vx, vy = -uy, ux
    return [px((c[0] + ux * L / 2 * sx + vx * Wd / 2 * sy, c[1] + uy * L / 2 * sx + vy * Wd / 2 * sy))
            for sx, sy in ((1, 1), (1, -1), (-1, -1), (-1, 1))]


def disegna_parcheggi(d, feats, ft, seed=3):
    rng = np.random.default_rng(seed)
    size = (ft.shape[1] * P, ft.shape[0] * P)
    m = poly_mask(feats, lambda f: f["c"] == "parcheggio", size)
    ok = lambda x, y: 0 <= int(y * K) < m.shape[0] and 0 <= int(x * K) < m.shape[1] and m[int(y * K), int(x * K)] \
        and ft[int(y / TM), int(x / TM)] in (FID["parcheggio"], FID["strada"])
    for f in feats:
        if f["k"] != "line" or f["t"].get("service") != "parking_aisle":
            continue
        for x, y, ux, uy in campiona(f["p"], 2.6, 1.3):
            for lato in (1, -1):
                c = (x - uy * 5.6 * lato, y + ux * 5.6 * lato)
                if not ok(*c):
                    continue
                n = (-uy * lato, ux * lato)
                a = (c[0] - ux * 1.3 - n[0] * 2.4, c[1] - uy * 1.3 - n[1] * 2.4)
                b = (c[0] - ux * 1.3 + n[0] * 2.4, c[1] - uy * 1.3 + n[1] * 2.4)
                d.line([px(a), px(b)], fill=(236, 236, 230), width=1)
                if rng.random() < .62:
                    col = AUTO[rng.integers(len(AUTO))]
                    d.polygon(rettangolo(c, n, 4.3, 1.8), fill=col, outline=(40, 40, 44))
                    d.polygon(rettangolo((c[0] + n[0] * .6, c[1] + n[1] * .6), n, 1.0, 1.4), fill=(60, 74, 90))


def treno(d, linea, s0, carrozze, colore):
    """Un treno regionale visto dall'alto, lungo la linea a partire da s0 metri."""
    Lc, gap = 26.0, .8
    for i in range(carrozze):
        a = s0 + i * (Lc + gap)
        seg = tratto(linea, a, a + Lc)
        if len(seg) < 2:
            return
        c0, c1 = seg[0], seg[-1]
        L = math.dist(c0, c1) or 1
        u = ((c1[0] - c0[0]) / L, (c1[1] - c0[1]) / L)
        c = ((c0[0] + c1[0]) / 2, (c0[1] + c1[1]) / 2)
        d.polygon(rettangolo(c, u, Lc, 2.9), fill=(222, 225, 226), outline=(52, 56, 60))
        d.line([px(p) for p in sposta([c0, c1], 1.2)], fill=colore, width=1)
        d.line([px(p) for p in sposta([c0, c1], -1.2)], fill=colore, width=1)
        for k in range(1, 4):            # condizionatori sul tetto
            q = (c0[0] + u[0] * Lc * k / 4, c0[1] + u[1] * Lc * k / 4)
            d.polygon(rettangolo(q, u, 2.2, 1.4), fill=(166, 170, 174))
        if i in (0, carrozze - 1):       # le cabine di guida
            fine = c0 if i == 0 else c1
            verso = (u[0], u[1]) if i == 0 else (-u[0], -u[1])
            q = (fine[0] + verso[0] * 1.2, fine[1] + verso[1] * 1.2)
            d.polygon(rettangolo(q, u, 1.6, 2.6), fill=(40, 46, 56))


def bus(d, linea, colore=(46, 120, 160)):
    """Un bus di 12 metri sul tratto dritto più lungo della corsia."""
    a, b = max(zip(linea, linea[1:]), key=lambda s: math.dist(*s))
    Lb = math.dist(a, b)
    if Lb < 10:
        return
    u = ((b[0] - a[0]) / Lb, (b[1] - a[1]) / Lb)
    c = (a[0] + u[0] * Lb / 2, a[1] + u[1] * Lb / 2)
    c1 = (c[0] + u[0] * 6, c[1] + u[1] * 6)
    d.polygon(rettangolo(c, u, 12, 2.55), fill=(240, 240, 236), outline=(44, 48, 52))
    d.polygon(rettangolo((c[0] - u[0] * 1.5, c[1] - u[1] * 1.5), u, 3.2, 1.6), fill=(170, 174, 178))
    q = (c1[0] - u[0] * .8, c1[1] - u[1] * .8)
    d.polygon(rettangolo(q, u, 1.2, 2.3), fill=colore)


def disegna_alberi(lay, feats, punti, ft, seed=21):
    """Alberi veri (punti e filari) più quelli dei parchi e dei boschi, che in OSM non ci sono uno per uno."""
    rng = np.random.default_rng(seed)
    pos = [(q["p"][0], q["p"][1]) for q in punti if q["t"].get("natural") == "tree"]
    for f in feats:
        if f["t"].get("natural") == "tree_row" and f["k"] == "line":
            pos += [(x, y) for x, y, _, _ in campiona(f["p"], 7.5, 2.0)]
    th, tw = ft.shape
    libero = lambda x, y: all(math.dist((x, y), q) > 6.5 for q in pos[-400:])
    for ty in range(0, th, 3):
        for tx in range(0, tw, 3):
            c = ft[ty, tx]
            p = {FID["bosco"]: .55, FID["verde"]: .10, FID["erba_alta"]: .07}.get(int(c), 0)
            if p and rng.random() < p:
                x, y = (tx + rng.random() * 3) * TM, (ty + rng.random() * 3) * TM
                if ft[min(int(y / TM), th - 1), min(int(x / TM), tw - 1)] == c and libero(x, y):
                    pos.append((x, y))
    d = ImageDraw.Draw(lay)
    verdi = [(62, 132, 56), (74, 148, 62), (54, 118, 50), (86, 150, 64)]
    alberi = sorted(pos, key=lambda q: q[1])
    for x, y in alberi:
        r = (2.2 + rng.random() * 1.1) * K
        X, Y = px((x, y))
        d.ellipse([X - r + 3, Y - r * .7 + 4, X + r + 3, Y + r * .7 + 4], fill=(0, 0, 0, 60))
    for x, y in alberi:
        r = (2.2 + rng.random() * 1.1) * K
        X, Y = px((x, y))
        col = verdi[rng.integers(len(verdi))]
        d.ellipse([X - r, Y - r, X + r, Y + r], fill=col + (255,), outline=(36, 80, 34, 255))
        d.ellipse([X - r * .55, Y - r * .6, X + r * .1, Y - r * .05], fill=tuple(min(255, v + 34) for v in col) + (255,))
    return len(alberi)


def disegna_arredi(d, punti):
    for q in punti:
        t = q["t"]
        X, Y = px(q["p"])
        X, Y = round(X), round(Y)
        a = t.get("amenity")
        if a == "bench":
            d.rectangle([X - 2, Y - 1, X + 2, Y], fill=(124, 78, 38), outline=None)
            d.line([X - 2, Y + 1, X + 2, Y + 1], fill=(70, 44, 24))
        elif t.get("highway") == "street_lamp":
            d.point([(X, Y + 1)], fill=(58, 58, 60))
            d.point([(X, Y)], fill=(250, 236, 160))
        elif a == "waste_basket":
            d.rectangle([X, Y, X + 1, Y + 1], fill=(44, 92, 58))
        elif a in ("bicycle_parking", "bicycle_rental"):
            d.rectangle([X - 4, Y - 1, X + 4, Y + 1], fill=(150, 152, 156))
            for i in range(-4, 5, 2):
                d.point([(X + i, Y)], fill=(70, 72, 76))
            if a == "bicycle_rental":
                d.rectangle([X + 5, Y - 2, X + 7, Y + 1], fill=(40, 150, 90))
        elif a in ("drinking_water", "fountain"):
            d.rectangle([X - 1, Y - 1, X + 1, Y + 1], fill=(74, 163, 223))
            d.point([(X, Y)], fill=(255, 255, 255))
        elif t.get("historic") == "memorial":
            d.rectangle([X - 1, Y - 1, X + 1, Y + 1], fill=(160, 154, 144), outline=(90, 86, 80))
        elif t.get("leisure") == "picnic_table":
            d.rectangle([X - 2, Y - 1, X + 2, Y + 1], fill=(140, 92, 48))
        elif t.get("man_made") == "flagpole":
            d.point([(X, Y)], fill=(60, 60, 60)); d.point([(X + 1, Y - 1)], fill=(200, 40, 40))
        elif t.get("railway") == "buffer_stop":
            d.rectangle([X - 1, Y - 1, X + 1, Y + 1], fill=(200, 40, 40))
        elif t.get("emergency") == "fire_hydrant":
            d.point([(X, Y)], fill=(210, 40, 36))
        elif t.get("highway") == "bus_stop":
            d.rectangle([X - 1, Y - 1, X + 1, Y + 1], fill=(15, 157, 138))


# ------------------------------------------------------------------ nomi delle vie
def etichetta(cv, testo, cx, cy, ang, size, colore, bold=True):
    """Un testo ruotato di `ang` gradi, centrato in (cx, cy). Restituisce il riquadro occupato."""
    f = mu.font(size, bold)
    lab = Image.new("RGBA", (int(f.getlength(testo)) + 10, size + 10), (0, 0, 0, 0))
    ImageDraw.Draw(lab).text((5, lab.height / 2), testo, font=f, fill=colore, anchor="lm", stroke_width=2,
                             stroke_fill=(255, 255, 255))
    lab = lab.rotate(ang, expand=True, resample=Image.BICUBIC)
    box = (cx - lab.width / 2, cy - lab.height / 2, cx + lab.width / 2, cy + lab.height / 2)
    cv.im.paste(lab, (int(box[0]), int(box[1])), lab)
    cv.d = ImageDraw.Draw(cv.im)
    return box


def nomi_vie(cv, feats, W, H, occupati):
    gruppi = {}
    for f in feats:
        n = f["t"].get("name", "")
        if not n or f["k"] != "line" or f["c"] not in ("viale", "strada") or f["t"].get("tunnel"):
            continue
        gruppi.setdefault(n, []).append(f["p"])
    fatti = 0
    for nome, linee in sorted(gruppi.items(), key=lambda g: -max(lunghezza(p) for p in g[1])):
        best = None
        for pts in linee:
            for i, (a, b) in enumerate(zip(pts, pts[1:])):
                L = math.dist(a, b)
                mx, my = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2
                if L < 28 or not (15 < mx < W - 15 and 15 < my < H - 15):
                    continue
                if best is None or L > best[0]:
                    best = (L, a, b)
        if not best:
            continue
        L, a, b = best
        ang = math.degrees(math.atan2(-(b[1] - a[1]), b[0] - a[0]))
        if ang > 90: ang -= 180
        if ang < -90: ang += 180
        f = mu.font(11, True)
        tw_ = int(f.getlength(nome)) + 8
        if tw_ > L * K * .95:
            continue
        lab = Image.new("RGBA", (tw_, 18), (0, 0, 0, 0))
        ImageDraw.Draw(lab).text((4, 9), nome, font=f, fill=(58, 56, 52), anchor="lm", stroke_width=2,
                                 stroke_fill=(255, 255, 255))
        lab = lab.rotate(ang, expand=True, resample=Image.BICUBIC)
        cx, cy = OX + (a[0] + b[0]) / 2 * K, OY + (a[1] + b[1]) / 2 * K
        box = (cx - lab.width / 2, cy - lab.height / 2, cx + lab.width / 2, cy + lab.height / 2)
        if any(not (box[2] < o[0] or box[0] > o[2] or box[3] < o[1] or box[1] > o[3]) for o in occupati):
            continue
        occupati.append(box)
        cv.im.paste(lab, (int(box[0]), int(box[1])), lab)
        fatti += 1
    cv.d = ImageDraw.Draw(cv.im)
    return fatti


# ------------------------------------------------------------------ legenda
def campione(classe, w=18, h=14):
    ft = np.full((4, 5), FID[classe], dtype=np.uint8)
    img = terreno(ft, seed=2)
    if classe in EDIFICI:
        tipo = {"stazione": "train_station", "chiesa": "church"}.get(classe, "apartments")
        finto = [{"c": "chiesa" if classe == "chiesa" else "edificio", "t": {"building": tipo}}]
        disegna_edifici(img, np.vstack([ft[:3], np.full((1, 5), FID["terreno"], np.uint8)]),
                        np.ones((4, 5), np.int32), finto, seed=2)
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)[:h, :w], "RGB")


def legenda(cv, x, y):
    cv.text(x, y, "Terreno (le caselle del gioco)", 15, bold=True, halo=False); y += 28
    voci = [("edificio", "Edifici, con l'altezza in 2.5D"), ("stazione", "Stazione dei treni"),
            ("viale", "Viali"), ("strada", "Strade"), ("sentiero", "Marciapiedi e vialetti"),
            ("piazza", "Piazze e piazzali"), ("parcheggio", "Parcheggi"), ("massicciata", "Binari"),
            ("verde", "Verde"), ("erba_alta", "Erba alta: animali selvatici"), ("acqua", "Acqua: la Roggia di Palma")]
    for c, nome in voci:
        cv.im.paste(campione(c), (x, y + 2))
        cv.d.rectangle([x, y + 2, x + 17, y + 15], outline=(0, 0, 0))
        cv.text(x + 26, y, nome, 12, halo=False); y += 22
    y += 8
    cv.text(x, y, "Dettagli veri", 15, bold=True, halo=False); y += 28
    d = cv.d
    icone = [
        ("Marciapiedi dei treni, con la linea gialla", lambda X, Y: (d.rectangle([X, Y + 3, X + 17, Y + 12], fill=(205, 201, 193), outline=(108, 104, 98)), d.line([X + 1, Y + 5, X + 16, Y + 5], fill=(233, 195, 53)))),
        ("Pensiline e tettoie", lambda X, Y: d.rectangle([X, Y + 2, X + 17, Y + 13], fill=(84, 104, 116), outline=(46, 58, 66))),
        ("Treni e bus (disegnati per dare vita)", lambda X, Y: (d.rectangle([X, Y + 4, X + 17, Y + 10], fill=(222, 225, 226), outline=(52, 56, 60)), d.line([X + 1, Y + 5, X + 16, Y + 5], fill=(31, 122, 77)))),
        ("Sottopassaggio (sotto terra)", lambda X, Y: [d.line([X + i, Y + 8, X + i + 2, Y + 8], fill=(92, 70, 48), width=2) for i in range(0, 17, 6)]),
        ("Alberi", lambda X, Y: (d.ellipse([X + 3, Y + 1, X + 15, Y + 13], fill=(74, 148, 62), outline=(36, 80, 34)), d.ellipse([X + 5, Y + 3, X + 9, Y + 7], fill=(108, 182, 96)))),
        ("Panchine, lampioni e cestini", lambda X, Y: (d.rectangle([X + 1, Y + 6, X + 6, Y + 8], fill=(124, 78, 38)), d.point([(X + 10, Y + 7)], fill=(250, 236, 160)), d.point([(X + 10, Y + 8)], fill=(58, 58, 60)), d.rectangle([X + 14, Y + 7, X + 15, Y + 8], fill=(44, 92, 58)))),
        ("Rastrelliere delle bici", lambda X, Y: (d.rectangle([X + 2, Y + 6, X + 15, Y + 9], fill=(150, 152, 156)), [d.point([(X + i, Y + 7)], fill=(70, 72, 76)) for i in range(3, 15, 2)])),
        ("Strisce pedonali", lambda X, Y: (d.rectangle([X, Y + 2, X + 17, Y + 13], fill=(154, 154, 151)), [d.line([X + 2, Y + i, X + 15, Y + i], fill=(244, 244, 240)) for i in range(4, 13, 3)])),
        ("Auto nei parcheggi", lambda X, Y: (d.rectangle([X + 2, Y + 4, X + 15, Y + 10], fill=(178, 44, 40), outline=(40, 40, 44)), d.rectangle([X + 9, Y + 5, X + 11, Y + 9], fill=(60, 74, 90)))),
    ]
    for nome, f in icone:
        f(x, y)
        cv.text(x + 26, y, nome, 12, halo=False); y += 22
    return y + 8


# ------------------------------------------------------------------ proposta: dentro la stazione
def interno(cv, x, y):
    """Una pianta inventata dell'interno, a caselle da 1 metro: è una proposta, non è nel gioco."""
    Q = 8                                     # pixel per casella
    Wt, Ht = 52, 30
    rng = np.random.default_rng(4)
    cv.text(x, y, "Proposta: dentro la stazione", 15, "#0f7d6a", True, halo=False); y += 22
    for riga in textwrap.wrap("Non è nel gioco: è un'idea per quando ci saranno gli interni. 1 casella = 1 m.", 60):
        cv.text(x, y, riga, 11, "#6f685c", halo=False); y += 16
    y += 18
    d = cv.d
    R = lambda tx, ty, w, h, **kw: d.rectangle([x + tx * Q, y + ty * Q, x + (tx + w) * Q - 1, y + (ty + h) * Q - 1], **kw)
    # pavimento a scacchi e muri
    for ty in range(Ht):
        for tx in range(Wt):
            c = (233, 227, 214) if (tx + ty) % 2 else (222, 215, 200)
            c = tuple(v + int(rng.integers(-2, 3)) for v in c)
            R(tx, ty, 1, 1, fill=c)
    muro = (92, 82, 71)
    R(0, 0, Wt, 1, fill=muro); R(0, Ht - 1, Wt, 1, fill=muro); R(0, 0, 1, Ht, fill=muro); R(Wt - 1, 0, 1, Ht, fill=muro)
    R(14, 0, 1, Ht, fill=muro); R(37, 0, 1, Ht, fill=muro)
    R(1, 15, 13, 1, fill=muro); R(38, 12, 13, 1, fill=muro); R(38, 21, 13, 1, fill=muro)
    vetro = (156, 200, 230)
    for tx in (20, 24, 28):                   # le porte verso il viale e verso il binario 1
        R(tx, 0, 3, 1, fill=vetro); R(tx, Ht - 1, 3, 1, fill=vetro)
    for tx, ty, w, h in ((14, 6, 1, 3), (14, 20, 1, 3), (37, 5, 1, 3), (37, 15, 1, 3), (37, 24, 1, 3)):
        R(tx, ty, w, h, fill=(233, 227, 214))  # porte interne
    # biglietteria: il bancone con 3 sportelli e Nini
    R(1, 9, 13, 1, fill=(138, 90, 43))
    for tx in (3, 7, 11):
        R(tx, 9, 1, 1, fill=vetro)
    cv.marker(x + 7.5 * Q, y + 5 * Q, 1, "servizio", r=9)
    # sala d'attesa: file di panchine
    for ty in (18, 21, 24):
        R(2, ty, 10, 1, fill=(124, 78, 38))
    # atrio: tabellone, colonne, biglietterie automatiche, scale del sottopassaggio
    R(19, 4, 14, 3, fill=(28, 30, 34), outline=(10, 10, 12))
    for i in range(3):
        d.line([x + 20 * Q, y + (4.7 + i * .8) * Q, x + 32 * Q, y + (4.7 + i * .8) * Q], fill=(242, 196, 60), width=2)
    for tx in (17, 35):
        for ty in (10, 16, 22):
            R(tx, ty, 1, 1, fill=(150, 144, 134), outline=(100, 96, 90))
    for tx in (16, 34):
        R(tx, 2, 2, 1, fill=(200, 48, 44))
    for i in range(6):                         # scale che scendono
        R(29, 19 + i, 6, 1, fill=(196 - i * 14, 186 - i * 14, 170 - i * 14))
    # bar ed edicola
    R(38, 4, 12, 1, fill=(138, 90, 43))
    for tx, ty in ((41, 8), (45, 8), (48, 9)):
        d.ellipse([x + tx * Q, y + ty * Q, x + (tx + 2) * Q - 1, y + (ty + 2) * Q - 1], fill=(240, 240, 236),
                  outline=(120, 110, 96))
    for ty in (14, 16, 18):
        R(39, ty, 11, 1, fill=(64, 112, 168))
    R(45, 23, 5, 5, fill=(210, 226, 232), outline=(140, 150, 156))
    # nomi
    t = lambda tx, ty, s: cv.text(x + tx * Q, y + ty * Q, s, 11, "#2b2b2b", True, "mm")
    t(7.5, 12.5, "Biglietteria"); t(7.5, 27, "Sala d'attesa"); t(26, 9.5, "Atrio")
    t(26, 2.5, "Tabellone delle partenze"); t(32, 26.5, "Sottopassaggio"); t(44, 2.4, "Bar")
    t(44.5, 19.8, "Edicola"); t(44, 25.5, "Bagni")
    y += Ht * Q + 6
    cv.text(x + 24 * Q, y + 6, "↓ ai binari: binario 1", 12, "#7b3fbf", True, "mt", halo=False)
    cv.text(x + 24 * Q, y - Ht * Q - 26, "↑ Viale Europa Unita", 12, "#7b3fbf", True, "mt", halo=False)
    return y + 28


# ------------------------------------------------------------------ la mappa
def carica():
    mu.imposta_riquadro(BB)
    return json.load(open("dati/stazione_osm.json", encoding="utf-8"))


def stazione(out):
    data = carica()
    feats, punti = data["feats"], data["punti"]
    W, H = data["W"], data["H"]
    s = 2
    raster, num, edifici = rasterizza(feats, W, H, s)
    ft, bid = a_caselle(raster, num, int(TM * s))
    ft = erba_alta(ft, ERBA_SEMI)
    th, tw = ft.shape

    # 1. terreno a caselle e dettagli a terra
    img = terreno(ft)
    disegna_banchine(img, feats)
    base = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB")
    d = ImageDraw.Draw(base)
    disegna_campi(d, feats)
    disegna_parcheggi(d, feats, ft)
    disegna_binari(d, feats)
    disegna_strisce(d, feats)
    disegna_mezzeria(d, feats)
    disegna_sottopassaggi(d, feats)
    # i treni lungo i marciapiedi, dal lato dei binari (il lato dove non c'è cemento)
    banchine = poly_mask(feats, lambda f: f["t"].get("railway") == "platform", base.size)
    bordi = {}
    for f in feats:
        if f["t"].get("railway") == "platform_edge" and f["k"] == "line":
            r = f["t"].get("ref")
            if r not in bordi or lunghezza(f["p"]) > lunghezza(bordi[r]):
                bordi[r] = f["p"]
    for ref, carrozze, col, centro in TRENI:
        if ref not in bordi:
            continue
        lati = []
        for lato in (2.3, -2.3):
            linea = sposta(bordi[ref], lato)
            dentro = sum(banchine[min(int(y * K), banchine.shape[0] - 1), min(int(x * K), banchine.shape[1] - 1)]
                         for x, y, _, _ in campiona(linea, 10) if x >= 0 and y >= 0)
            lati.append((dentro, linea))
        linea = min(lati, key=lambda v: v[0])[1]
        lungo = carrozze * 26.8
        treno(d, linea, max(0.0, s_vicino(linea, centro) - lungo / 2), carrozze, col)
    disegna_ponti(d, feats)
    corsie = [f["p"] for f in feats if f["t"].get("highway") == "service" and f["t"].get("covered") == "yes"
              and 290 < f["p"][0][0] < 345 and 110 < f["p"][0][1] < 190]

    # 2. edifici, pensiline, alberi e arredi
    img = np.array(base).astype(np.int16)
    img = disegna_edifici(img, ft, bid, edifici)
    mappa = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    lay = Image.new("RGBA", mappa.size, (0, 0, 0, 0))
    disegna_pensiline(lay, feats)
    mappa = Image.alpha_composite(mappa, lay)
    db = ImageDraw.Draw(mappa)          # i bus sotto le tettoie dell'autostazione, ma visibili
    for i, linea in enumerate(sorted(corsie, key=lambda p: p[0][1])):
        if i % 2 == 0:
            bus(db, linea)
    lay = Image.new("RGBA", mappa.size, (0, 0, 0, 0))
    n_alberi = disegna_alberi(lay, feats, punti, ft)
    mappa = Image.alpha_composite(mappa, lay).convert("RGB")
    disegna_arredi(ImageDraw.Draw(mappa), punti)

    # 3. la tela con titolo, nomi, segnalini e legenda
    panel_x = OX + tw * P + 26
    cv = mu.Canvas(panel_x + 460, OY + th * P + 40)
    cv.im.paste(mappa, (OX, OY))
    cv.d = ImageDraw.Draw(cv.im)
    X = lambda mx, my: (OX + mx * K, OY + my * K)
    occupati = []
    for (n, mx, my, cat, nome, desc) in GIOCO:
        a, b = X(mx, my)
        occupati.append((a - 26, b - 26, a + 26, b + 26))
    for hx, hy, torri in CASE:
        a, b = X(hx, hy)
        occupati.append((a - 30, b - 30, a + 30, b + 40))
    for mx, my, nome, size, _ in LUOGHI:
        a, b = X(mx, my)
        w2 = mu.font(size, True).getlength(nome) / 2
        occupati.append((a - w2 - 4, b - size, a + w2 + 4, b + size))
    # i binari: un nome per marciapiede, lungo il marciapiede, vicino all'edificio della stazione
    for refs, testo in BINARI:
        polys = [f["p"] for f in feats if f["t"].get("railway") == "platform" and f["t"].get("ref") in refs
                 and f["k"] == "poly"]
        bordo = max((f["p"] for f in feats if f["t"].get("railway") == "platform_edge" and f["t"].get("ref") in refs),
                    key=lunghezza, default=None)
        if not polys or not bordo:
            continue
        pts = [p for poly in polys for p in poly]
        cy_med = sum(p[1] for p in pts) / len(pts)
        s = s_vicino(bordo, (395, cy_med))
        x, y, ux, uy = campiona(bordo, 1e9, s)[0]
        cx = sum(p[0] for p in pts) / len(pts)
        # centro del marciapiede: dal bordo verso l'interno del poligono
        mid = min(((x - uy * dd, y + ux * dd) for dd in (-3.5, 3.5)),
                  key=lambda q: min(math.dist(q, p) for p in pts))
        ang = math.degrees(math.atan2(-uy, ux))
        ang = ang - 180 if ang > 90 else ang + 180 if ang < -90 else ang
        box = etichetta(cv, testo, *X(*mid), ang, 11, (52, 44, 30))
        occupati.append(box)
    nomi_vie(cv, feats, W, H, occupati)
    # case di gioco: come nelle altre mappe
    for hx, hy, torri in CASE:
        a, b = X(hx, hy)
        w2 = max(9 * K, 12)             # come in mappa_gorizia.mappa: il gioco mette la palestra di casa qui
        cv.d.rectangle([a - w2, b - w2 * .7, a + w2, b + w2 * .7], fill="#f7f7f2", outline="#2b2b2b", width=2)
        cv.d.polygon([(a - w2 - 3, b - w2 * .7), (a, b - w2 * 1.5), (a + w2 + 3, b - w2 * .7)], fill="#c0392b",
                     outline="#2b2b2b")
        tx, ty = a, b + 1.9 * w2
        cv.d.rectangle([tx - 5, ty - 9, tx + 5, ty + 9], fill="#e8e2b0", outline="#6b6340", width=2)
        cv.d.line([tx, ty - 9, tx, ty - 16], fill="#ffffff", width=2)
    for mx, my, nome, size, colore in LUOGHI:
        a, b = X(mx, my)
        cv.text(a, b, nome, size, colore, True, "mm")
        if nome.startswith("Stazione"):     # l'orologio della stazione
            ox = a - mu.font(size, True).getlength(nome) / 2 - 16
            cv.d.ellipse([ox - 9, b - 9, ox + 9, b + 9], fill="#ffffff", outline="#1f2a44", width=2)
            cv.d.line([ox, b, ox, b - 6], fill="#1f2a44", width=2)
            cv.d.line([ox, b, ox + 5, b + 2], fill="#1f2a44", width=2)
    for (n, mx, my, cat, nome, desc) in GIOCO:
        a, b = X(mx, my)
        cv.marker(a, b, n, cat, r=12)
    for fx, fy, testo, anc in USCITE:
        cv.text(OX + fx * tw * P, OY + fy * th * P, testo, 15, "#7b3fbf", True, anc)
    # rosa dei venti
    nx, ny = OX + tw * P - 34, OY + 40
    cv.d.ellipse([nx - 20, ny - 20, nx + 20, ny + 20], fill="#ffffffcc", outline="#2b2b2b", width=2)
    cv.d.polygon([(nx, ny - 16), (nx - 6, ny + 4), (nx, ny), (nx + 6, ny + 4)], fill="#c0392b")
    cv.text(nx, ny + 10, "N", 11, bold=True, anchor="mm")

    cv.text(OX, 16, "Udine · La stazione e il parco piccolo", 26, bold=True, halo=False)
    cv.text(OX, 52, f"Prototipo · i treni per Gorizia, l'autostazione, il parco a sud e la casa di Silvy · "
                    f"1 tile = {TM} m · {tw} × {th} tile", 14, "#6f685c", halo=False)
    mu.barra_scala(cv, OX + tw * P - 100 * K - 30, OY + th * P + 10, 100, K)
    cv.text(OX, OY + th * P + 12, "Strade, binari, edifici, alberi e arredi: © OpenStreetMap contributors (ODbL). "
                                  "Treni, bus e auto sono disegnati.", 11, "#6f685c", halo=False)

    y = OY
    y = legenda(cv, panel_x, y)
    cv.text(panel_x, y, "Gioco", 15, bold=True, halo=False); y += 28
    y = mu.legenda_cat(cv, panel_x, y, CATS) + 8
    cv.text(panel_x, y, "Alla stazione", 15, bold=True, halo=False); y += 28
    y = mu.elenco(cv, panel_x, y, [(n, c, nome, desc) for (n, a, b, c, nome, desc) in GIOCO], wrap=52) + 24
    interno(cv, panel_x, y)
    cv.im.save(out, optimize=True)
    print("salvato", out, cv.im.size, "tile", tw, th, "alberi", n_alberi)

    gioco_tiles = np.zeros_like(ft)
    for c in F:
        gioco_tiles[ft == FID[c]] = mu.ID[A_GIOCO.get(c, c)]
    return dict(tiles=gioco_tiles, gioco=GIOCO, case=CASE,
                feats=[f for f in feats if f["c"] and not f["t"].get("tunnel")])


if __name__ == "__main__":
    stazione(f"{sys.argv[1]}/parco-stazione.png")
