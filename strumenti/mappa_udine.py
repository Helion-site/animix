"""Mappa a tile di Udine centro e del Castello (prototipo Animix).

Strade, edifici, verde e rogge vengono da OpenStreetMap (© OpenStreetMap contributors, ODbL),
già convertiti in metri da osm_prepara.py. Sopra si disegna il livello di gioco (NPC, zone, boss).

Uso:  python mappa_udine.py dati/udine_centro_osm.json CARTELLA_USCITA
"""
import json, math, sys, textwrap
import numpy as np
from PIL import Image, ImageDraw, ImageFont

LAT0, LON0, LAT1 = 46.065, 13.2180, 46.0725        # Udine centro, allargato fino alle scuole
KX = 111320 * math.cos(math.radians(LAT0))
KY = 110540


def imposta_riquadro(bbox):
    """Cambia la proiezione per un'altra città: bbox = (sud, ovest, nord, est)."""
    global LAT0, LON0, LAT1, KX
    LAT0 = (bbox[0] + bbox[2]) / 2
    LON0, LAT1 = bbox[1], bbox[2]
    KX = 111320 * math.cos(math.radians(LAT0))


def ll(lat, lon):
    """lat/lon -> metri nel sistema della mappa."""
    return ((lon - LON0) * KX, (LAT1 - lat) * KY)


# ---------------------------------------------------------------- classi di tile
CL = ["terreno", "verde", "bosco", "campo", "parcheggio", "piazza", "acqua", "viale", "strada",
      "sentiero", "scale", "edificio", "chiesa", "castello", "muro", "alberi", "cortile", "erba_alta", "colle", "binari", "abitato", "coltivato"]
ID = {c: i for i, c in enumerate(CL)}
COL = {
    "terreno": "#cbc3b1", "verde": "#8cc56a", "bosco": "#4f8f3f", "campo": "#c98b5a",
    "parcheggio": "#a7a7a2", "piazza": "#e8d9b5", "acqua": "#4f9fd1", "viale": "#6e6e6e",
    "strada": "#8c8c8a", "sentiero": "#d8c497", "scale": "#b09f7f", "edificio": "#b8644f",
    "chiesa": "#d6c3a0", "castello": "#eadcbc", "muro": "#5c5247", "alberi": "#3d7c33",
    "cortile": "#cbc3b1", "erba_alta": "#4c9a3c", "colle": "#7da35c", "binari": "#6b5d50",
    "abitato": "#c9ab9c", "coltivato": "#d8cd8c",
}
SOLIDI = {ID["edificio"], ID["chiesa"], ID["castello"]}
# (classe, quota minima del blocco): l'ultima regola vince
REGOLE = [("abitato", .4), ("coltivato", .4), ("parcheggio", .4), ("campo", .4), ("verde", .4), ("bosco", .4), ("alberi", .3),
          ("muro", .16), ("sentiero", .2), ("scale", .2), ("piazza", .4), ("binari", .2), ("strada", .3), ("viale", .3),
          ("edificio", .42), ("chiesa", .4), ("castello", .4), ("acqua", .24)]

POLY_ORDER = ["abitato", "coltivato", "verde", "bosco", "campo", "parcheggio", "piazza", "acqua"]
LINE_ORDER = ["alberi", "binari", "sentiero", "scale", "strada", "piazza", "viale", "acqua"]
TOP_ORDER = ["edificio", "chiesa", "castello", "cortile"]


def rasterizza(feats, x0, y0, wm, hm, s):
    img = Image.new("L", (int(wm * s), int(hm * s)), ID["terreno"])
    d = ImageDraw.Draw(img)
    P = lambda pts: [((x - x0) * s, (y - y0) * s) for x, y in pts]
    def poly(c):
        for f in feats:
            if f["c"] == c and f["k"] == "poly" and len(f["p"]) > 2:
                d.polygon(P(f["p"]), fill=ID[c])
    def line(c):
        for f in feats:
            if f["c"] == c and (f["k"] == "line" or c in ("piazza",)) and f["k"] == "line":
                d.line(P(f["p"]), fill=ID[c], width=max(1, round(f["w"] * s)), joint="curve")
    for c in POLY_ORDER: poly(c)
    for c in LINE_ORDER: line(c)
    for c in TOP_ORDER: poly(c)
    for f in feats:
        if f["c"] in TOP_ORDER and f["k"] == "line":
            d.line(P(f["p"]), fill=ID["edificio"], width=max(1, round(1.5 * s)))
    line("muro")
    return np.array(img)


def a_tile(raster, b):
    h, w = raster.shape[0] // b, raster.shape[1] // b
    blocks = raster[:h * b, :w * b].reshape(h, b, w, b).transpose(0, 2, 1, 3)
    out = np.full((h, w), ID["terreno"], dtype=np.uint8)
    area = b * b
    for c, q in REGOLE:
        cnt = (blocks == ID[c]).sum(axis=(2, 3))
        out[cnt >= q * area] = ID[c]
    return out


COLLE_CENTRO = (46.06455, 13.23620, 140)          # centro del colle e raggio massimo in metri
COLLE_SEMI = [(46.06470, 13.23530), (46.06545, 13.23640), (46.06505, 13.23720), (46.06395, 13.23560),
              (46.06420, 13.23700), (46.06520, 13.23540), (46.06560, 13.23700)]


def segna_colle(tiles, x0, y0, tm, centro_m=None, semi_m=None):
    """Riempie i pendii del colle: parte da alcuni punti e si allarga sul terreno libero.
    Senza argomenti usa il colle del Castello di Udine; altrimenti centro_m=(x, y, raggio) e semi_m in metri."""
    from collections import deque
    th, tw = tiles.shape
    if centro_m:
        cx, cy, R = centro_m
    else:
        cx, cy = ll(COLLE_CENTRO[0], COLLE_CENTRO[1]); R = COLLE_CENTRO[2]
    semi = semi_m if semi_m is not None else [ll(a, b) for a, b in COLLE_SEMI]
    ok = lambda ty, tx: (0 <= ty < th and 0 <= tx < tw and tiles[ty, tx] == ID["terreno"]
                         and (x0 + (tx + .5) * tm - cx) ** 2 + (y0 + (ty + .5) * tm - cy) ** 2 <= R * R)
    q = deque()
    for sx, sy in semi:
        tx, ty = int((sx - x0) / tm), int((sy - y0) / tm)
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if ok(ty + dy, tx + dx):
                    tiles[ty + dy, tx + dx] = ID["colle"]; q.append((ty + dy, tx + dx))
    while q:
        ty, tx = q.popleft()
        for ny, nx in ((ty + 1, tx), (ty - 1, tx), (ty, tx + 1), (ty, tx - 1)):
            if ok(ny, nx):
                tiles[ny, nx] = ID["colle"]; q.append((ny, nx))
    return tiles


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def disegna_tile(tiles, P, seed=7):
    th, tw = tiles.shape
    pal = np.array([hexrgb(COL[c]) for c in CL], dtype=np.int16)
    rgb = pal[tiles]
    rng = np.random.default_rng(seed)
    rgb = rgb + rng.integers(-4, 5, size=(th, tw, 1))
    alberi_colle = (tiles == ID["colle"]) & (rng.random((th, tw)) < 0.16)
    rgb[alberi_colle] = hexrgb("#3f7a35")
    img = np.repeat(np.repeat(rgb, P, axis=0), P, axis=1)
    # facciata scura sotto gli edifici: effetto altezza 2.5D
    solid = np.isin(tiles, list(SOLIDI))
    below = np.zeros_like(solid); below[:-1] = solid[1:]
    face = solid & ~below
    fh = max(1, P // 3)
    for yy in range(P - fh, P):
        sl = img[yy::P]
        sl[np.repeat(face, P, axis=1)] = (sl[np.repeat(face, P, axis=1)] * 0.62).astype(np.int16)
    # ciuffi nell'erba alta
    tall = np.repeat(np.repeat(tiles == ID["erba_alta"], P, axis=0), P, axis=1)
    yy, xx = np.mgrid[0:img.shape[0], 0:img.shape[1]]
    tuft = tall & ((xx % P) == (P // 2)) & ((yy % P) >= P // 3)
    img[tuft] = hexrgb("#2f6e27")
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB")


# ---------------------------------------------------------------- disegno vettoriale sopra
FONT = "C:/Windows/Fonts/segoeui.ttf"
FONTB = "C:/Windows/Fonts/segoeuib.ttf"
_fc = {}
def font(size, bold=False):
    """Segoe UI su Windows; su Linux (per esempio nel cloud) DejaVu Sans."""
    if (size, bold) not in _fc:
        for nome in ((FONTB, "DejaVuSans-Bold.ttf") if bold else (FONT, "DejaVuSans.ttf")):
            try:
                _fc[(size, bold)] = ImageFont.truetype(nome, size)
                break
            except OSError:
                continue
        else:
            _fc[(size, bold)] = ImageFont.load_default(size)
    return _fc[(size, bold)]

CAT = dict(boss="#7b3fbf", servizio="#2f6fdb", allenatore="#d64545", gente="#e08a1e", chest="#9b5a1a",
           fermata="#0f9d8a", luogo="#2b2b2b")
CAT_NOME = dict(boss="Palestra: custode o boss", servizio="Servizio", allenatore="Allenatore",
                gente="Gente del posto", chest="Chest", fermata="Fermata del bus (proposta)", luogo="Luogo vero")


class Canvas:
    def __init__(self, w, h):
        self.im = Image.new("RGB", (w, h), "#f4f1ea")
        self.d = ImageDraw.Draw(self.im)

    def text(self, x, y, s, size=12, fill="#2b2b2b", bold=False, anchor="la", halo=True):
        kw = dict(stroke_width=3, stroke_fill="#ffffff") if halo else {}
        self.d.text((x, y), s, font=font(size, bold), fill=fill, anchor=anchor, **kw)

    def marker(self, x, y, n, cat, r=11):
        col = CAT[cat]
        if cat == "chest":
            self.d.rounded_rectangle([x - r, y - r * .8, x + r, y + r * .8], 3, fill=col, outline="#4a2a08", width=2)
            self.d.line([x - r, y - 1, x + r, y - 1], fill="#f2c14e", width=3)
        elif cat == "boss":
            self.d.ellipse([x - r - 5, y - r - 5, x + r + 5, y + r + 5], fill="#ffffff", outline=col, width=4)
            self.d.ellipse([x - r, y - r, x + r, y + r], fill=col)
        elif cat == "fermata":
            self.d.rounded_rectangle([x - r, y - r, x + r, y + r], 4, fill=col, outline="#ffffff", width=2)
        else:
            self.d.ellipse([x - r, y - r, x + r, y + r], fill=col, outline="#ffffff", width=2)
        self.d.text((x, y), str(n), font=font(12, True), fill="#ffffff", anchor="mm")

    def overlay_circle_tiles(self, tiles, mask, rgba, ox, oy, P):
        layer = Image.new("RGBA", self.im.size, (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        ys, xs = np.nonzero(mask)
        for ty, tx in zip(ys, xs):
            ld.rectangle([ox + tx * P, oy + ty * P, ox + tx * P + P - 1, oy + ty * P + P - 1], fill=rgba)
            if (tx + ty) % 3 == 0:
                cx, cy = ox + tx * P + P // 2, oy + ty * P + P // 2
                ld.ellipse([cx - 1, cy - 1, cx + 1, cy + 1], fill=(30, 40, 90, 255))
        self.im = Image.alpha_composite(self.im.convert("RGBA"), layer).convert("RGB")
        self.d = ImageDraw.Draw(self.im)


def zona_mask(tiles, x0, y0, tm, zone, classi):
    """Tile delle classi date dentro una delle zone (cerchi in lat/lon con raggio in metri)."""
    th, tw = tiles.shape
    yy, xx = np.mgrid[0:th, 0:tw]
    cx_m = x0 + (xx + .5) * tm; cy_m = y0 + (yy + .5) * tm
    m = np.zeros((th, tw), bool)
    for lat, lon, r in zone:
        zx, zy = ll(lat, lon)
        m |= (cx_m - zx) ** 2 + (cy_m - zy) ** 2 <= r * r
    return m & np.isin(tiles, [ID[c] for c in classi])


def legenda_tile(cv, x, y, voci):
    for nome, col in voci:
        cv.d.rectangle([x, y + 2, x + 18, y + 16], fill=col, outline="#00000033")
        cv.text(x + 26, y, nome, 12, halo=False); y += 22
    return y


def legenda_cat(cv, x, y, cats):
    for c in cats:
        cv.marker(x + 9, y + 9, "", c, r=8)
        cv.text(x + 26, y, CAT_NOME[c], 12, halo=False); y += 24
    return y


def elenco(cv, x, y, items, wrap=48):
    for (n, cat, nome, desc) in items:
        cv.marker(x + 10, y + 10, n, cat, r=10)
        cv.text(x + 28, y, nome, 12, bold=True, halo=False); y += 19
        for line in textwrap.wrap(desc, wrap):
            cv.text(x + 28, y, line, 11, "#6f685c", halo=False); y += 16
        y += 8
    return y


def barra_scala(cv, x, y, metri, px_per_m):
    L = metri * px_per_m
    cv.d.rectangle([x, y, x + L, y + 6], fill="#2b2b2b")
    cv.d.rectangle([x + L / 2, y, x + L, y + 6], fill="#ffffff", outline="#2b2b2b")
    cv.text(x, y + 10, "0", 10, halo=False); cv.text(x + L, y + 10, f"{metri} m", 10, anchor="ra", halo=False)


# ================================================================ UDINE CENTRO
CENTRO_TM = 5          # metri per tile
CENTRO_P = 4           # pixel per tile

LUOGHI_CENTRO = [  # (lat, lon, nome, dx, dy)
    (46.06345, 13.23560, "Piazza Libertà", 62, 10),
    (46.06314, 13.23358, "Piazza Matteotti", 0, 12),
    (46.06345, 13.23455, "Via Mercatovecchio", -20, -16),
    (46.06596, 13.23778, "Giardin Grande", 0, 18),
    (46.06219, 13.23714, "Duomo", 14, 4),
    (46.06377, 13.23982, "Palazzo Patriarcale", 0, -14),
    (46.06303, 13.23946, "Giardino Ricasoli", 0, 14),
    (46.06415, 13.23813, "Porta Manin", 0, -12),
    (46.06136, 13.23421, "Piazza XX Settembre", 0, 12),
    (46.06480, 13.23420, "Piazza Marconi", -6, -14),
    (46.06709, 13.22635, "Porta Villalta", 0, -14),
    (46.05787, 13.24465, "Porta Aquileia", 0, -14),
    (46.06387, 13.23198, "Torre di Santa Maria", 0, -12),
    (46.06080, 13.22840, "Tempio Ossario", 0, -12),
    (46.06711, 13.23666, "Giardino Loris Fortuna", 0, -14),
    (46.06857, 13.24438, "Piazzale Oberdan", 0, 12),
    (46.06077, 13.23538, "San Francesco", 0, 12),
    (46.06266, 13.23462, "Palazzo D'Aronco (municipio)", 0, 14),
    (46.06120, 13.22400, "Parco Moretti", 0, 0),
]

ZONE_ERBA_CENTRO = [(46.06596, 13.23778, 70), (46.06303, 13.23946, 30), (46.06061, 13.22461, 80),
                    (46.06711, 13.23666, 35), (46.06441, 13.23607, 120)]
ZONA_NOTTE_CENTRO = [(46.06330, 13.23500, 150)]

GIOCO_CENTRO = [  # (n, lat, lon, categoria, nome, descrizione)
    (1, 46.06441, 13.23607, "boss", "Il Custode dell'Angelo",
     "Palestra boss sul Castello. Vedi la mappa del Castello."),
    (2, 46.06340, 13.23440, "servizio", "Bepi, negozio di animali",
     "In Via Mercatovecchio, sotto i portici. Cibo, cure e strumenti di cattura."),
    (3, 46.06150, 13.23425, "servizio", "Dottor Zorzi, veterinario", "In Piazza XX Settembre. Cure e rianimazione."),
    (4, 46.06314, 13.23345, "gente", "Nonno Pieri",
     "Seduto alla fontana di Piazza Matteotti. Ogni giorno dice dove si è visto un raro."),
    (5, 46.06262, 13.23690, "gente", "L'edicolante", "In Piazza Duomo. Il giornale: chi ha rubato quale palestra."),
    (6, 46.06596, 13.23778, "allenatore", "Nane, guardia notturna",
     "Gira per il Giardin Grande, solo di notte. Pipistrello nano, Faina, Civetta. Lv 25-30"),
    (7, 46.05880, 13.24350, "allenatore", "Luca, studente in bici",
     "In Via Aquileia, verso la stazione. Piccione, Ratto. Lv 5-8"),
    (8, 46.06630, 13.23800, "fermata", "Fermata Giardin Grande", "Proposta: la fermata del bus del centro."),
    (9, 46.06030, 13.23480, "fermata", "Fermata Via Roma", "Proposta: la fermata verso la stazione."),
    (10, 46.06841, 13.22056, "boss", "Scuola Malignani",
     "Si entra dalla porta: dentro c'è la palestra di Volt. Vedi la mappa della scuola."),
    (11, 46.06719, 13.22392, "boss", "Scuola Zanon",
     "Si entra dalla porta: dentro c'è la palestra di Gigi. Vedi la mappa della scuola."),
    (12, 46.07090, 13.24264, "boss", "Scuola Copernico",
     "Si entra dalla porta: dentro c'è la palestra di Stella. Vedi la mappa della scuola."),
]

USCITE_CENTRO = [  # (x_frac, y_frac, testo, ancora)
    (0.01, 0.47, "← Pasian di Prato", "lm"),
    (0.01, 0.03, "↑ Città Fiera", "lm"),
    (0.80, 0.985, "↓ Stazione", "mm"),
]


def mappa_centro(data, out):
    W, H = data["W"], data["H"]
    feats = data["feats"]
    s = 1  # px per metro nel raster
    raster = rasterizza(feats, 0, 0, W, H, s)
    tiles = a_tile(raster, CENTRO_TM * s)
    tiles = segna_colle(tiles, 0, 0, CENTRO_TM)
    th, tw = tiles.shape
    erba = zona_mask(tiles, 0, 0, CENTRO_TM, ZONE_ERBA_CENTRO, ["verde", "bosco"])
    tiles[erba] = ID["erba_alta"]
    mapimg = disegna_tile(tiles, CENTRO_P)

    OXm, OYm = 20, 84
    panel_x = OXm + tw * CENTRO_P + 26
    cw, ch = panel_x + 450, OYm + th * CENTRO_P + 40
    cv = Canvas(cw, ch)
    cv.im.paste(mapimg, (OXm, OYm)); cv.d = ImageDraw.Draw(cv.im)
    notte = zona_mask(tiles, 0, 0, CENTRO_TM, ZONA_NOTTE_CENTRO, ["piazza", "strada", "sentiero", "viale"])
    cv.overlay_circle_tiles(tiles, notte, (40, 60, 140, 60), OXm, OYm, CENTRO_P)
    k = CENTRO_P / CENTRO_TM  # px per metro
    X = lambda lat, lon: (OXm + ll(lat, lon)[0] * k, OYm + ll(lat, lon)[1] * k)

    # riquadro della mappa del Castello
    cx0, cy0 = OXm + CASTELLO_WIN[0] * k, OYm + CASTELLO_WIN[1] * k
    cv.d.rectangle([cx0, cy0, cx0 + CASTELLO_WIN[2] * k, cy0 + CASTELLO_WIN[3] * k], outline="#7b3fbf", width=3)
    cv.text(cx0 + 4, cy0 - 18, "Mappa del Castello", 12, "#7b3fbf", True)

    for lat, lon, nome, dx, dy in LUOGHI_CENTRO:
        x, y = X(lat, lon)
        cv.text(x + dx, y + dy, nome, 12, "#2b2b2b", True, "mm")
    for (n, lat, lon, cat, nome, desc) in GIOCO_CENTRO:
        x, y = X(lat, lon)
        cv.marker(x, y, n, cat, r=13 if cat == "boss" else 11)
    for fx, fy, testo, anc in USCITE_CENTRO:
        cv.text(OXm + fx * tw * CENTRO_P, OYm + fy * th * CENTRO_P, testo, 14, "#7b3fbf", True, anc)

    # intestazione
    cv.text(OXm, 16, "Udine centro", 26, bold=True, halo=False)
    cv.text(OXm, 52, f"Prototipo · strade ed edifici veri · 1 tile = {CENTRO_TM} m · {tw} × {th} tile "
                     f"(circa {round(W / 100) / 10} × {round(H / 100) / 10} km)", 14, "#6f685c", halo=False)
    barra_scala(cv, OXm + tw * CENTRO_P - 230, OYm + th * CENTRO_P + 10, 200, k)
    cv.text(OXm, OYm + th * CENTRO_P + 12, "Dati delle strade e degli edifici: © OpenStreetMap contributors (ODbL)",
            11, "#6f685c", halo=False)

    # pannello
    y = OYm
    cv.text(panel_x, y, "Terreno", 15, bold=True, halo=False); y += 28
    y = legenda_tile(cv, panel_x, y, [
        ("Edifici (con l'altezza in 2.5D)", COL["edificio"]), ("Chiese e monumenti", COL["chiesa"]),
        ("Castello", COL["castello"]), ("Piazze e vie pedonali", COL["piazza"]),
        ("Strade", COL["strada"]), ("Viali", COL["viale"]), ("Marciapiedi e sentieri", COL["sentiero"]),
        ("Verde", COL["verde"]), ("Erba alta: animali selvatici", COL["erba_alta"]),
        ("Colle del Castello: animali di Montagna", COL["colle"]),
        ("Rogge (acqua)", COL["acqua"]), ("Zona notturna: animali di notte", "#7f8fbf")])
    y += 8
    cv.text(panel_x, y, "Gioco", 15, bold=True, halo=False); y += 28
    y = legenda_cat(cv, panel_x, y, ["boss", "servizio", "allenatore", "gente", "fermata"])
    y += 8
    cv.text(panel_x, y, "Nel centro", 15, bold=True, halo=False); y += 28
    y = elenco(cv, panel_x, y, [(n, c, nome, desc) for (n, la, lo, c, nome, desc) in GIOCO_CENTRO])
    cv.im.save(out, optimize=True)
    print("salvato", out, cv.im.size, "tile", tw, th)
    return tiles


# ================================================================ CASTELLO
CASTELLO_WIN = (1209, 691, 380, 340)  # x0, y0, larghezza, altezza in metri dall'angolo del centro
CASTELLO_TM = 2
CASTELLO_P = 7

LUOGHI_CASTELLO = [
    (46.06441, 13.23607, "Castello", 0, 0),
    (46.06459, 13.23694, "Santa Maria di Castello", -95, -26),
    (46.06519, 13.23593, "Casa della Contadinanza", 0, -18),
    (46.06478, 13.23644, "Casa della Confraternita", 30, -8),
    (46.06403, 13.23635, "Loggia del Lippomano", 70, 6),
    (46.06379, 13.23566, "Arco Bollani", -62, 4),
    (46.06350, 13.23560, "Piazza Libertà", 0, 16),
    (46.06369, 13.23592, "Torre dell'Orologio", 56, 14),
    (46.06327, 13.23538, "Loggia del Lionello", -40, 10),
    (46.06596, 13.23778, "Giardin Grande", 0, 0),
    (46.06480, 13.23420, "Piazza Marconi", 0, 22),
    (46.06492, 13.23517, "Vicolo Sottomonte", -30, -14),
]

ZONE_ERBA_CASTELLO = [(46.06441, 13.23607, 130), (46.06596, 13.23778, 70)]
ZONA_NOTTE_CASTELLO = [(46.06441, 13.23607, 95)]

GIOCO_CASTELLO = [
    (1, 46.06425, 13.23650, "boss", "Il Custode dell'Angelo",
     "Davanti al Castello. Falco pellegrino, Gufo reale, Aquila reale. Lv 50."),
    (2, 46.06445, 13.23685, "gente", "La guida del Castello",
     "Davanti a Santa Maria di Castello. Spiega i tipi e racconta la leggenda del colle."),
    (3, 46.06462, 13.23700, "gente", "L'Angelo",
     "L'angelo d'oro sul campanile gira con il vento. Proposta: indica dove c'è il raro di oggi."),
    (4, 46.06398, 13.23620, "allenatore", "Bruno, alpino in pensione",
     "Sotto la Loggia del Lippomano. Lucertola muraiola, Barbagianni, Saettone. Lv 35-40."),
    (5, 46.06535, 13.23545, "chest", "Chest grande", "Dietro la Casa della Contadinanza. 40-50 coin e un uovo."),
    (6, 46.06474, 13.23465, "servizio", "Ascensore per il Castello",
     "C'è davvero, da Piazza Marconi. Proposta: si sblocca dopo aver battuto il boss."),
    (7, 46.06379, 13.23566, "luogo", "Arco Bollani", "L'entrata della salita al Castello, da Piazza Libertà."),
]


def mappa_castello(data, out):
    x0, y0, wm, hm = CASTELLO_WIN
    s = 2
    raster = rasterizza(data["feats"], x0, y0, wm, hm, s)
    tiles = a_tile(raster, CASTELLO_TM * s)
    tiles = segna_colle(tiles, x0, y0, CASTELLO_TM)
    th, tw = tiles.shape
    erba = zona_mask(tiles, x0, y0, CASTELLO_TM, ZONE_ERBA_CASTELLO, ["verde", "bosco"])
    tiles[erba] = ID["erba_alta"]
    mapimg = disegna_tile(tiles, CASTELLO_P, seed=11)

    OXm, OYm = 20, 84
    panel_x = OXm + tw * CASTELLO_P + 26
    cw, ch = panel_x + 450, OYm + th * CASTELLO_P + 40
    cv = Canvas(cw, ch)
    cv.im.paste(mapimg, (OXm, OYm)); cv.d = ImageDraw.Draw(cv.im)
    notte = zona_mask(tiles, x0, y0, CASTELLO_TM, ZONA_NOTTE_CASTELLO, ["erba_alta", "verde", "bosco", "sentiero", "piazza"])
    cv.overlay_circle_tiles(tiles, notte, (40, 60, 140, 45), OXm, OYm, CASTELLO_P)
    k = CASTELLO_P / CASTELLO_TM
    X = lambda lat, lon: (OXm + (ll(lat, lon)[0] - x0) * k, OYm + (ll(lat, lon)[1] - y0) * k)

    for lat, lon, nome, dx, dy in LUOGHI_CASTELLO:
        x, y = X(lat, lon)
        cv.text(x + dx, y + dy, nome, 13, "#2b2b2b", True, "mm")
    for (n, lat, lon, cat, nome, desc) in GIOCO_CASTELLO:
        x, y = X(lat, lon)
        cv.marker(x, y, n, cat, r=15 if cat == "boss" else 12)

    cv.text(OXm, 16, "Il Castello di Udine", 26, bold=True, halo=False)
    cv.text(OXm, 52, f"Prototipo · il colle, la salita e la palestra boss · 1 tile = {CASTELLO_TM} m · {tw} × {th} tile",
            14, "#6f685c", halo=False)
    barra_scala(cv, OXm + tw * CASTELLO_P - 160, OYm + th * CASTELLO_P + 10, 50, k)
    cv.text(OXm, OYm + th * CASTELLO_P + 12, "Dati delle strade e degli edifici: © OpenStreetMap contributors (ODbL)",
            11, "#6f685c", halo=False)

    y = OYm
    cv.text(panel_x, y, "Terreno", 15, bold=True, halo=False); y += 28
    y = legenda_tile(cv, panel_x, y, [
        ("Edifici", COL["edificio"]), ("Chiese e monumenti", COL["chiesa"]), ("Castello", COL["castello"]),
        ("Piazze e vie pedonali", COL["piazza"]), ("Sentieri e salite", COL["sentiero"]), ("Scale", COL["scale"]),
        ("Muri", COL["muro"]), ("Pendii del colle: animali di Montagna", COL["colle"]),
        ("Erba alta: animali selvatici", COL["erba_alta"]),
        ("Zona notturna: animali di notte", "#7f8fbf")])
    y += 8
    cv.text(panel_x, y, "Gioco", 15, bold=True, halo=False); y += 28
    y = legenda_cat(cv, panel_x, y, ["boss", "servizio", "allenatore", "gente", "chest", "luogo"])
    y += 8
    cv.text(panel_x, y, "Sul colle", 15, bold=True, halo=False); y += 28
    y = elenco(cv, panel_x, y, [(n, c, nome, desc) for (n, la, lo, c, nome, desc) in GIOCO_CASTELLO])
    cv.im.save(out, optimize=True)
    print("salvato", out, cv.im.size, "tile", tw, th)


if __name__ == "__main__":
    data = json.load(open(sys.argv[1], encoding="utf-8"))
    out = sys.argv[2]
    mappa_centro(data, f"{out}/udine-centro.png")
    mappa_castello(data, f"{out}/udine-castello.png")
