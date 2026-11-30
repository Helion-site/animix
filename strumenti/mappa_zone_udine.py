"""Mappe a tile delle ultime zone di Udine (prototipo Animix).

- Pasian di Prato: Parco Missio, la piscina di Santa Caterina e la casa di Roma.
- Città Fiera: il centro commerciale con la palestra boss, la Fiera di Udine e il Parco del Cormor.
- Le strade tra le zone: tutta Udine, con i percorsi a piedi tra le zone calcolati sulle strade vere.

Dati: OpenStreetMap (© OpenStreetMap contributors, ODbL). Posizioni di gioco in metri nel riquadro di ogni mappa.
Uso:  python mappa_zone_udine.py CARTELLA_USCITA
      (legge dati/pasian_osm.json, dati/citta_fiera_osm.json, dati/udine_strade_osm.json)
"""
import heapq, json, math, sys
import mappa_udine as mu
import mappa_gorizia as mg
import mappa_stazione as ms

C = mu.COL
# riquadri (sud, ovest, nord, est) di tutte le mappe di Udine, per riportare le posizioni sulla mappa grande
BB_PASIAN = (46.0420, 13.1850, 46.0530, 13.2030)
BB_FIERA = (46.0815, 13.1730, 46.0915, 13.1900)
BB_STRADE = (46.0400, 13.1680, 46.0920, 13.2520)
BB_STADIO = (46.0780, 13.1960, 46.0845, 13.2100)
BB_MORETTI = (46.0580, 13.2205, 46.0635, 13.2290)
BB_STAZIONE = ms.BB                                  # la mappa della stazione
BB_CENTRO = (46.0575, 13.2255, 46.0705, 13.2475)

CASA_ROMA = (720, 260)          # posizione inventata, nel riquadro di Pasian


def latlon(bb, x, y):
    """Metri nel riquadro bb -> (lat, lon)."""
    kx = 111320 * math.cos(math.radians((bb[0] + bb[2]) / 2))
    return bb[2] - y / 110540, bb[1] + x / kx


def legenda_campagna(extra=()):
    return [("Edifici (con l'altezza in 2.5D)", C["edificio"]), ("Chiese", C["chiesa"]),
            ("Piazze e vie pedonali", C["piazza"]), ("Strade", C["strada"]), ("Viali", C["viale"]),
            ("Marciapiedi e sentieri", C["sentiero"]), ("Parcheggi", C["parcheggio"]),
            ("Campi sportivi", C["campo"]), ("Verde", C["verde"]), ("Bosco", C["bosco"]),
            ("Campi coltivati", C["coltivato"]), ("Erba alta: animali selvatici", C["erba_alta"]),
            ("Acqua: piscina, canali e torrente", C["acqua"])] + list(extra)


# ------------------------------------------------------------------ Pasian di Prato
def pasian(out):
    mu.imposta_riquadro(BB_PASIAN)
    d = json.load(open("dati/pasian_osm.json", encoding="utf-8"))
    gioco = [
        (1, 1135, 1035, "boss", "Erika, la bagnina",
         "Custode della palestra della piscina. Cigno reale, Tartaruga palustre, Luccio. Lv 25-30"),
        (2, *CASA_ROMA, "gente", "Casa di Roma",
         "Si parte da qui, con la palestra di casa. Posizione inventata: spostala dove vuoi."),
        (3, 690, 330, "gente", "Il postino", "Ogni mattina porta a Roma le 3 missioni del giorno."),
        (4, 820, 95, "allenatore", "Toni, contadino",
         "Nei campi sopra casa di Roma. Lepre, Cavalletta, Topo campagnolo. Lv 6-10"),
        (5, 420, 830, "servizio", "Catine, allevatrice",
         "Nella sua fattoria, tra i campi. Uova e lampada riscaldante."),
        (6, 160, 860, "allenatore", "Meni, pescatore",
         "Pesca nel Canale Passons. Carpa, Trota, Luccio. Lv 15-20"),
        (7, 608, 471, "fermata", "Fermata Pasian", "In Via Roma, all'incrocio con Via Torino."),
        (8, 560, 300, "chest", "Chest media", "In mezzo al Parco Missio."),
        (9, 70, 520, "chest", "Chest media", "Nel Parco Mulino dei Palma, vicino al canale."),
        (10, 1010, 925, "chest", "Chest piccola", "Dietro la chiesetta di Santa Caterina."),
        (11, 890, 1160, "chest", "Chest piccola", "A bordo del campo di calcio di Santa Caterina."),
    ]
    luoghi = [(509, 216, "Parco Missio", 0, -40), (448, 430, "Municipio", 0, 22),
              (242, 414, "San Giacomo", 0, 18), (1150, 985, "Piscina", 50, -26),
              (1004, 907, "Chiesetta di Santa Caterina", 0, -26), (150, 760, "Canale Passons", 70, 0),
              (64, 555, "Parco Mulino dei Palma", 70, 22), (884, 1150, "Campo di calcio", 0, -24),
              (1365, 300, "Torrente Cormor", -60, 0), (430, 860, "Fattoria di Catine", 0, 26),
              (800, 60, "Campi", 60, 0)]
    uscite = [(0.99, 0.30, "centro di Udine →", "rm")]
    mg.mappa(d, out, (0, 0, d["W"], d["H"]), 3, 3, "Udine · Pasian di Prato",
             "Prototipo · Parco Missio, la piscina e la casa di Roma", luoghi, gioco,
             ["boss", "servizio", "allenatore", "gente", "fermata", "chest"], "A Pasian",
             erba_semi=[(509, 280, 200), (450, 200, 120), (600, 190, 120), (64, 555, 130), (1300, 950, 170), (150, 850, 140), (1360, 420, 160)],
             uscite=uscite, case=[(*CASA_ROMA, 1)], togli=("abitato",),
             legenda=legenda_campagna([("Binari", C["binari"])]))


# ------------------------------------------------------------------ Città Fiera
def fiera(out):
    mu.imposta_riquadro(BB_FIERA)
    d = json.load(open("dati/citta_fiera_osm.json", encoding="utf-8"))
    gioco = [
        (1, 715, 650, "boss", "Il Collezionista",
         "Palestra boss nella galleria del centro commerciale. Ha speso tutto nei pull. Procione, Macaco, Tigre. Lv 50"),
        (2, 600, 690, "servizio", "Sandra, commessa", "Il negozio dei pull e dell'estetica, nella galleria."),
        (3, 722, 832, "fermata", "Fermata Città Fiera", "Il capolinea del bus, davanti all'entrata sud."),
        (4, 620, 850, "allenatore", "Ale, skater",
         "Nel parcheggio sud. Gabbiano reale, Ratto, Cane randagio. Lv 30-35"),
        (5, 790, 700, "chest", "Chest grande", "Nel cinema, sotto l'ultima fila. 40-50 coin e un uovo."),
        (6, 1130, 900, "chest", "Chest media", "Nel Parco del Cormor, vicino al torrente."),
        (7, 1076, 410, "chest", "Chest media", "Alla Fiera di Udine, davanti all'ingresso sud."),
        (8, 300, 392, "chest", "Chest piccola", "Sulla riva del Canale Ledra."),
    ]
    luoghi = [(484, 571, "Città Fiera", -60, -150), (700, 655, "Galleria", 0, -26), (783, 686, "Cinema", 58, 0),
              (1000, 250, "Fiera di Udine", 0, -70), (200, 380, "Canale Ledra", 0, -18),
              (1170, 760, "Parco del Cormor", 0, 0), (955, 960, "Torrente Cormor", -70, 0),
              (650, 880, "Parcheggio", 0, 30), (920, 560, "Parcheggio", 0, 0), (870, 300, "Parcheggio", -50, 0)]
    uscite = [(0.99, 0.50, "stadio e centro di Udine →", "rm")]
    mg.mappa(d, out, (0, 0, d["W"], d["H"]), 3, 3, "Udine · Città Fiera",
             "Prototipo · il centro commerciale con la palestra boss", luoghi, gioco,
             ["boss", "servizio", "allenatore", "fermata", "chest"], "A Città Fiera",
             erba_semi=[(1150, 880, 380), (60, 600, 260), (250, 960, 160), (1200, 520, 150)],
             uscite=uscite, togli=("abitato",), legenda=legenda_campagna())


# ------------------------------------------------------------------ percorsi sulle strade vere
PESO = {"viale": 1.0, "strada": 1.0, "piazza": 1.0, "sentiero": 1.25}


def grafo(feats):
    g = {}
    for f in feats:
        if f["k"] != "line" or f["c"] not in PESO:
            continue
        w = PESO[f["c"]]
        pts = [tuple(p) for p in f["p"]]
        for a, b in zip(pts, pts[1:]):
            dd = math.dist(a, b) * w
            g.setdefault(a, []).append((b, dd)); g.setdefault(b, []).append((a, dd))
    return g


def vicino(g, p):
    return min(g, key=lambda n: (n[0] - p[0]) ** 2 + (n[1] - p[1]) ** 2)


def percorso(g, a, b):
    a, b = vicino(g, a), vicino(g, b)
    dist, prev, q = {a: 0}, {}, [(0, a)]
    while q:
        dd, n = heapq.heappop(q)
        if n == b:
            break
        if dd > dist[n]:
            continue
        for m, w in g[n]:
            nd = dd + w
            if nd < dist.get(m, 1e18):
                dist[m] = nd; prev[m] = n; heapq.heappush(q, (nd, m))
    pts = [b]
    while pts[-1] != a:
        pts.append(prev[pts[-1]])
    return pts[::-1]


def lunghezza(pts):
    return sum(math.dist(a, b) for a, b in zip(pts, pts[1:]))


def punto(pts, t):
    """Il punto a una frazione t della lunghezza del percorso."""
    L, acc = lunghezza(pts) * t, 0
    for a, b in zip(pts, pts[1:]):
        dd = math.dist(a, b)
        if acc + dd >= L:
            k = (L - acc) / dd if dd else 0
            return (a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k)
        acc += dd
    return pts[-1]


def strade(out):
    mu.imposta_riquadro(BB_STRADE)
    d = json.load(open("dati/udine_strade_osm.json", encoding="utf-8"))
    P = lambda bb, x, y: mu.ll(*latlon(bb, x, y))
    Q = lambda lat, lon: mu.ll(lat, lon)

    fiera_bus = P(BB_FIERA, 722, 832)
    fiera_boss = P(BB_FIERA, 715, 650)
    stadio = P(BB_STADIO, 447, 622)
    ettore = P(BB_STADIO, 285, 330)
    liberta = Q(46.06345, 13.23560)
    castello = Q(46.06441, 13.23607)
    pasian_bus = P(BB_PASIAN, 608, 471)
    piscina = P(BB_PASIAN, 1135, 1035)
    roma = P(BB_PASIAN, *CASA_ROMA)
    stazione = P(BB_STAZIONE, *ms.FERMATA)
    silvy = P(BB_STAZIONE, *ms.CASA_SILVY)
    moretti_bus = P(BB_MORETTI, 527, 309)
    endy, xenom = P(BB_MORETTI, 255, 140), P(BB_MORETTI, 270, 400)
    giardin = Q(46.06630, 13.23800)
    malignani, zanon, copernico = Q(46.06841, 13.22056), Q(46.06719, 13.22392), Q(46.07090, 13.24264)

    g = grafo(d["feats"])
    r_fiera = percorso(g, fiera_bus, liberta)
    r_pasian = percorso(g, pasian_bus, liberta)
    r_stazione = percorso(g, liberta, stazione)
    r_moretti = percorso(g, stazione, moretti_bus)
    r_silvy = percorso(g, stazione, silvy)
    km = lambda r: f"{lunghezza(r) / 1000:.1f} km".replace(".", ",")
    print("percorsi:", km(r_fiera), km(r_pasian), km(r_stazione), km(r_moretti), km(r_silvy))

    ROSSO, BLU, VIOLA, ARANCIO = "#d6336c", "#1c7ed6", "#7048e8", "#f08c00"
    percorsi = [(r_fiera, ROSSO, 5), (r_pasian, BLU, 5), (r_stazione, VIOLA, 5),
                (r_moretti, ARANCIO, 5), (r_silvy, ARANCIO, 5)]
    i = min(range(len(r_fiera)), key=lambda k: math.dist(r_fiera[k], stadio))
    stad_t = lunghezza(r_fiera[:i + 1]) / lunghezza(r_fiera)      # dove il percorso passa dallo stadio

    gioco = [
        (1, *fiera_boss, "boss", "Il Collezionista", "Palestra boss di Città Fiera. Lv 50"),
        (2, *ettore, "boss", "Ettore, allo stadio", "Custode della palestra dello stadio. Lv 25-30"),
        (3, *piscina, "boss", "Erika, alla piscina", "Custode della palestra di Pasian. Lv 25-30"),
        (4, *castello, "boss", "Il Custode dell'Angelo", "Palestra boss sul Castello. Lv 50"),
        (5, *malignani, "boss", "Volt, Malignani", "Custode della scuola. Lv 20-25"),
        (6, *zanon, "boss", "Gigi, Zanon", "Custode della scuola. Lv 20-25"),
        (7, *copernico, "boss", "Stella, Copernico", "Custode della scuola. Lv 20-25"),
        (8, *punto(r_fiera, stad_t + (1 - stad_t) * .3), "allenatore", "Checo, rider",
         f"Tra lo stadio e il centro. Lv 25-30"),
        (9, *punto(r_pasian, .5), "allenatore", "Sofia, fotografa di uccelli",
         "A metà della strada lunga da Pasian. Merlo, Gazza, Poiana. Lv 18-22"),
        (10, *punto(r_stazione, .6), "allenatore", "Luca, studente in bici", "Verso la stazione. Lv 5-8"),
        (11, *punto(r_fiera, stad_t * .5), "chest", "Chest piccola", "A metà strada tra Città Fiera e lo stadio."),
        (12, *punto(r_fiera, stad_t + (1 - stad_t) * .55), "chest", "Chest piccola", "Sulla strada dallo stadio al centro."),
        (13, *punto(r_pasian, .3), "chest", "Chest piccola", "Sulla strada lunga, appena fuori Pasian."),
        (14, *punto(r_pasian, .62), "chest", "Chest piccola", "Sulla strada lunga, prima di Parco Moretti."),
        (15, *fiera_bus, "fermata", "Fermata Città Fiera", ""),
        (16, *pasian_bus, "fermata", "Fermata Pasian", ""),
        (17, *giardin, "fermata", "Fermata Giardin Grande", "La fermata del centro."),
        (18, *moretti_bus, "fermata", "Fermata Moretti", ""),
        (19, *stazione, "fermata", "Fermata dell'autostazione", "Accanto alla stazione: treno per Gorizia."),
    ]
    luoghi = [(fiera_boss[0], fiera_boss[1], "Città Fiera", 0, -30), (ettore[0], ettore[1], "Stadio", 0, -28),
              (pasian_bus[0], pasian_bus[1], "Pasian di Prato", 0, -26), (piscina[0], piscina[1], "Piscina", 0, 24),
              (liberta[0], liberta[1], "Centro", -40, 14), (castello[0], castello[1], "Castello", 0, -28),
              (stazione[0], stazione[1], "Stazione", 50, 14), (moretti_bus[0], moretti_bus[1], "Parco Moretti", 0, -26),
              (malignani[0], malignani[1], "Malignani", -10, -26), (zanon[0], zanon[1], "Zanon", -40, 10),
              (copernico[0], copernico[1], "Copernico", 0, -26),
              (roma[0], roma[1], "Roma", 0, -30), (endy[0], endy[1], "Endy", -34, -12),
              (xenom[0], xenom[1], "Xenom", -36, 8), (silvy[0], silvy[1], "Silvy", 0, 28)]
    riq = []
    for bb, nome in ((BB_FIERA, "Città Fiera"), (BB_STADIO, "Stadio"), (BB_PASIAN, "Pasian di Prato"),
                     (BB_CENTRO, "Udine centro"), (BB_MORETTI, "Parco Moretti"), (BB_STAZIONE, "Stazione")):
        x0, y0 = mu.ll(bb[2], bb[1]); x1, y1 = mu.ll(bb[0], bb[3])
        riq.append((x0, y0, x1 - x0, y1 - y0, nome))
    legenda = [("Zone abitate", C["abitato"]), ("Strade", C["strada"]), ("Viali", C["viale"]),
               ("Verde", C["verde"]), ("Bosco", C["bosco"]), ("Campi coltivati", C["coltivato"]),
               ("Campi sportivi", C["campo"]), ("Acqua", C["acqua"]), ("Binari", C["binari"]),
               (f"A piedi: Città Fiera → stadio → centro ({km(r_fiera)})", ROSSO),
               (f"A piedi: Pasian → centro ({km(r_pasian)})", BLU),
               (f"A piedi: centro → stazione ({km(r_stazione)})", VIOLA),
               (f"A piedi: stazione → Parco Moretti e casa di Silvy", ARANCIO),
               ("Riquadri viola: le zone con una mappa più grande", "#ffffff")]
    for n, x, y, cat, nome, _ in gioco:      # le chest delle strade non devono cadere dentro un'altra mappa
        if cat in ("chest", "allenatore") and any(a <= x <= a + w and b <= y <= b + h for a, b, w, h, _ in riq):
            print("attenzione: dentro un riquadro:", n, nome)
    uscite = [(0.99, 0.985, "In treno per Gorizia: dalla stazione →", "rm")]
    mg.mappa(d, out, (0, 0, d["W"], d["H"]), 10, 2, "Udine · Le strade tra le zone",
             "Prototipo · i percorsi a piedi sono calcolati sulle strade vere", luoghi, gioco,
             ["boss", "allenatore", "fermata", "chest"], "Sulla strada",
             uscite=uscite, riquadri=riq, case=[(*roma, 1), (*endy, 1), (*xenom, 1), (*silvy, 1)],
             togli=("sentiero", "edificio", "muro"), legenda=legenda, percorsi=percorsi, alto_min=1420)


if __name__ == "__main__":
    out = sys.argv[1]
    pasian(f"{out}/pasian-di-prato.png")
    fiera(f"{out}/citta-fiera.png")
    strade(f"{out}/udine-strade.png")
