"""Genera le mappe 2D dei piani delle scuole di Animix (prototipi).

Uso:  python mappe_scuole.py CARTELLA_DI_USCITA [copernico|zanon ...]
Senza nomi disegna tutte le scuole.
"""
import sys, textwrap
from PIL import Image, ImageDraw, ImageFont

K = 2            # supersampling
T = 24           # px per tile (finale)
OX, OY = 20, 90  # margine mappa (px finali)

C = dict(
    bg="#f4f1ea", ground="#e6e2d8", grid="#d8d3c7", road="#7b7b7b", roadline="#efefef", sidewalk="#bdb7ab",
    path="#dccb9f", court="#cdc6b5", grass="#93cf74", tall="#4c9a3c", tuft="#2f6e27", tree="#2f6f2f",
    treeb="#1c4a1c", hedge="#3d7f35", fence="#5a4a3a", gate="#c8862e", portico="#c9c1b0", column="#8d8576",
    night="#2c3a6b",
    wall="#333333", corridor="#e9e1d0", room="#faf6ee", stairs="#cfc7b7", stair_line="#8f8676",
    lift="#c3d0e0", gym="#ead8b2", lab="#dcecef", lib="#f0e3cb", office="#efeae0", roof="#d5d5d5",
    desk="#c9b48a", text="#2b2b2b", muted="#6f685c", white="#ffffff",
)
CAT = dict(servizio="#2f6fdb", allenatore="#d64545", custode="#7b3fbf", gente="#e08a1e", chest="#9b5a1a")
CAT_NOME = dict(servizio="Servizio", allenatore="Allenatore", custode="Custode della palestra",
                gente="Gente del posto", chest="Chest")

FONT = "C:/Windows/Fonts/segoeui.ttf"
FONTB = "C:/Windows/Fonts/segoeuib.ttf"
_fc = {}
def font(size, bold=False):
    key = (size, bold)
    if key not in _fc:
        _fc[key] = ImageFont.truetype(FONTB if bold else FONT, size * K)
    return _fc[key]

def X(v): return (OX + v * T) * K
def Y(v): return (OY + v * T) * K


class Map:
    def __init__(self, w, h):
        self.W, self.H = w, h
        self.im = Image.new("RGB", (w * K, h * K), C["bg"])
        self.d = ImageDraw.Draw(self.im)

    def rect(self, x, y, w, h, fill=None, outline=None, width=0, radius=0):
        box = [X(x), Y(y), X(x + w), Y(y + h)]
        if radius:
            self.d.rounded_rectangle(box, radius * K, fill=fill, outline=outline, width=width * K)
        else:
            self.d.rectangle(box, fill=fill, outline=outline, width=width * K)

    def line(self, pts, fill, width=1):
        self.d.line([(X(a), Y(b)) for a, b in pts], fill=fill, width=int(width * K))

    def circle(self, cx, cy, r, fill, outline=None, width=0):
        self.d.ellipse([X(cx - r), Y(cy - r), X(cx + r), Y(cy + r)], fill=fill, outline=outline, width=width * K)

    def text(self, x, y, s, size=11, fill=None, bold=False, anchor="la"):
        self.d.text((X(x), Y(y)), s, font=font(size, bold), fill=fill or C["text"], anchor=anchor)

    def ptext(self, px, py, s, size=12, fill=None, bold=False, anchor="la"):
        self.d.text((px * K, py * K), s, font=font(size, bold), fill=fill or C["text"], anchor=anchor)

    def overlay(self, box_tiles, rgba):
        """Velo semitrasparente su un rettangolo (coordinate tile)."""
        x, y, w, h = box_tiles
        veil = Image.new("RGBA", self.im.size, (0, 0, 0, 0))
        ImageDraw.Draw(veil).rectangle([X(x), Y(y), X(x + w), Y(y + h)], fill=rgba)
        self.im = Image.alpha_composite(self.im.convert("RGBA"), veil).convert("RGB")
        self.d = ImageDraw.Draw(self.im)

    def save(self, path):
        self.im.resize((self.W, self.H), Image.LANCZOS).save(path, optimize=True)

    # --- elementi ---
    def tall_grass(self, x, y, w, h):
        self.rect(x, y, w, h, fill=C["tall"])
        for i in range(int(w * 2)):
            for j in range(int(h * 2)):
                cx, cy = x + 0.25 + i * 0.5, y + 0.3 + j * 0.5
                self.line([(cx - 0.12, cy), (cx, cy + 0.2), (cx + 0.12, cy)], C["tuft"], 1.5)

    def night_zone(self, x, y, w, h):
        self.overlay((x, y, w, h), (44, 58, 107, 40))
        for i in range(int(w)):
            for j in range(int(h)):
                if (i + j) % 2 == 0:
                    self.circle(x + i + 0.5, y + j + 0.5, 0.07, C["night"])

    def tree(self, cx, cy, r=0.9):
        self.circle(cx, cy, r, C["tree"], C["treeb"], 2)

    def bench(self, x, y, vertical=False):
        if vertical: self.rect(x, y, 0.4, 1.4, fill="#8a5a2b")
        else: self.rect(x, y, 1.4, 0.4, fill="#8a5a2b")

    def marker(self, n, cx, cy, cat):
        col = CAT[cat]
        if cat == "chest":
            self.rect(cx - 0.55, cy - 0.45, 1.1, 0.9, fill=col, outline="#4a2a08", width=2, radius=3)
            self.line([(cx - 0.55, cy - 0.05), (cx + 0.55, cy - 0.05)], "#f2c14e", 2.5)
            self.text(cx, cy + 0.05, str(n), 10, C["white"], True, "mm")
            return
        if cat == "custode":
            self.circle(cx, cy, 0.78, C["white"], col, 3)
        self.circle(cx, cy, 0.55, col, C["white"], 2)
        self.text(cx, cy - 0.02, str(n), 10, C["white"], True, "mm")


def door(m, x, y, w, h, side, pos, color):
    """Apre un varco largo 1 tile nel muro della stanza."""
    t = 0.22
    if side == "R": m.rect(x + w - t, pos + 0.1, 2 * t, 0.8, fill=color)
    if side == "L": m.rect(x - t, pos + 0.1, 2 * t, 0.8, fill=color)
    if side == "B": m.rect(pos + 0.1, y + h - t, 0.8, 2 * t, fill=color)
    if side == "T": m.rect(pos + 0.1, y - t, 0.8, 2 * t, fill=color)


def deco(m, x, y, w, h, kind, sub=None):
    if kind == "aula":
        m.rect(x + 0.6, y + 1.1, 1.6, 0.5, fill="#a88f62")  # cattedra
        for i in range(int((w - 0.5) / 1.35)):
            for j in range(int(h) - 3):
                m.rect(x + 0.6 + i * 1.35, y + 2.2 + j * 0.95, 0.9, 0.5, fill=C["desk"])
    elif kind == "stairs":
        for i in range(8):
            yy = y + 1.0 + i * (h - 1.3) / 8
            m.line([(x + 0.4, yy), (x + w - 0.4, yy)], C["stair_line"], 1.5)
        m.text(x + w / 2, y + h - 0.45, sub or "piani 1-2-3", 9, C["muted"], anchor="mm")
    elif kind == "lift":
        cx = x + w / 2
        m.rect(cx - 0.8, y + 0.9, 1.6, 1.6, fill="#9fb2c9", outline="#5d708a", width=2)
        m.d.polygon([(X(cx - 0.35), Y(y + 1.55)), (X(cx + 0.35), Y(y + 1.55)), (X(cx), Y(y + 1.1))], fill="#2c3e57")
        m.d.polygon([(X(cx - 0.35), Y(y + 1.85)), (X(cx + 0.35), Y(y + 1.85)), (X(cx), Y(y + 2.3))], fill="#2c3e57")
    elif kind == "bagni":
        for i in range(int((w - 0.5) / 1.4)):
            m.rect(x + 0.5 + i * 1.4, y + 1.2, 1.0, 1.2, fill="#ffffff", outline="#b8b1a3", width=1)
    elif kind == "biblioteca":
        for i in range(int((w - 0.5) / 1.9)):
            m.rect(x + 0.5 + i * 1.9, y + 1.1, 1.3, 0.35, fill="#8a5a2b")
            m.rect(x + 0.5 + i * 1.9, y + 2.4, 1.3, 0.35, fill="#8a5a2b")
    elif kind == "lab":
        n_banchi = 3 if h >= 8 else max(1, int((h - 1.2) / 1.6))
        passo = 2.2 if h >= 8 else 1.6
        for i in range(n_banchi):
            m.rect(x + 0.8, y + 1.6 + i * passo, 3.0, 0.7, fill="#9fbfc5", outline="#6a8f96", width=1)
        m.rect(x + w - 1.4, y + 1.2, 0.8, min(3.0, h - 1.7), fill="#9fbfc5", outline="#6a8f96", width=1)
    elif kind == "palestra":
        m.rect(x + 0.7, y + 1.2, w - 1.4, h - 1.9, outline="#b0894a", width=2)
        m.line([(x + 0.7, y + 1.2 + (h - 1.9) / 2), (x + w - 0.7, y + 1.2 + (h - 1.9) / 2)], "#b0894a", 2)
        m.circle(x + w / 2, y + 1.2 + (h - 1.9) / 2, 1.0, None, "#b0894a", 2)
    elif kind in ("macchinette", "bar"):
        for i in range(3):
            m.rect(x + 0.4 + i * 1.15, y + 0.95, 0.9, 1.3, fill="#3b6fb5", outline="#24476f", width=1)
        if kind == "bar":
            m.rect(x + 0.5, y + h - 1.5, w - 1.0, 0.6, fill="#a88f62")
    elif kind == "portineria":
        m.rect(x + 0.5, y + h - 1.4, w - 1.0, 0.5, fill="#a88f62")
    elif kind == "informatica":
        for j in range(int(h) - 2):
            m.rect(x + 0.6, y + 1.2 + j * 1.1, w - 1.2, 0.45, fill="#c9c9c9")
            for i in range(int((w - 1.2) / 1.3)):
                m.rect(x + 0.9 + i * 1.3, y + 1.05 + j * 1.1, 0.5, 0.25, fill="#333333")
    elif kind == "office":
        m.rect(x + 0.6, y + 1.3, 1.6, 0.6, fill="#a88f62")
        m.rect(x + 2.6, y + 2.6, 1.6, 0.6, fill="#a88f62")
    elif kind == "salaprof":
        m.rect(x + 0.8, y + 1.5, w - 1.6, h - 2.5, fill="#a88f62")
    elif kind in ("ripostiglio", "archivio"):
        for i in range(int(h) - 1):
            m.rect(x + 0.5, y + 1.0 + i * 0.9, w - 1.0, 0.3, fill="#8a7a62")
    elif kind == "officina":
        for j in range(int((h - 1.5) / 2.2)):
            m.rect(x + 0.5, y + 1.2 + j * 2.2, w - 1.0, 0.6, fill="#8a7a62")
            for i in range(int((w - 1.0) / 1.6)):
                m.rect(x + 0.8 + i * 1.6, y + 2.0 + j * 2.2, 0.9, 0.8, fill="#7d8790", outline="#4f565c", width=1)
    elif kind == "caldaie":
        for i in range(int((w - 0.5) / 2.0)):
            m.circle(x + 1.4 + i * 2.0, y + h / 2 + 0.3, 0.75, "#a3a9ad", "#5f666b", 2)
    elif kind == "disegno":
        for i in range(2):
            for j in range(int(h) - 2):
                bx, by = x + 0.7 + i * 2.6, y + 1.2 + j * 1.25
                m.rect(bx, by, 2.0, 0.8, fill="#f4f4f0", outline="#9a9384", width=1)
                m.line([(bx + 0.2, by + 0.65), (bx + 1.7, by + 0.15)], "#9a9384", 1)
    elif kind == "aulamagna":
        m.rect(x + 0.5, y + 1.2, 2.0, h - 2.2, fill="#b9956a")          # palco
        m.text(x + 1.5, y + h / 2, "palco", 9, C["white"], True, "mm")
        for i in range(int((w - 3.6) / 0.9)):
            for j in range(int((h - 2.0) / 0.9)):
                m.rect(x + 3.2 + i * 0.9, y + 1.4 + j * 0.9, 0.55, 0.5, fill="#c46a4a")


FILL = dict(aula=C["room"], stairs=C["stairs"], lift=C["lift"], bagni="#e6eef0", biblioteca=C["lib"],
            lab=C["lab"], palestra=C["gym"], macchinette=C["room"], bar=C["lib"], portineria=C["office"],
            informatica=C["room"], office=C["office"], salaprof=C["office"], ripostiglio="#e3dccd",
            archivio="#e3dccd", aulamagna="#f3e6d6", officina="#e1ddd4", caldaie="#dcdcdc",
            disegno=C["room"])


def road(m, y, mw, label):
    m.rect(0, y, mw, 1, fill=C["sidewalk"])
    m.rect(0, y + 1, mw, 5, fill=C["road"])
    for i in range(0, mw, 3): m.line([(i + 0.3, y + 3.5), (i + 1.8, y + 3.5)], C["roadline"], 2)
    m.text(1.0, y + 2.3, label, 12, C["white"], True, "lm")


def ground(m, mw, mh):
    m.rect(0, 0, mw, mh, fill=C["ground"])
    for i in range(mw + 1): m.line([(i, 0), (i, mh)], C["grid"], 1)
    for j in range(mh + 1): m.line([(0, j), (mw, j)], C["grid"], 1)


# ============================== COPERNICO ==============================

def copernico_site(m):
    ground(m, 48, 34)
    road(m, 28, 48, "← Strada verso il centro di Udine")
    m.line([(28, 27), (1, 27), (1, 1), (47, 1), (47, 27), (30, 27)], C["fence"], 3)
    m.rect(28, 4, 2, 24, fill=C["path"])
    m.rect(11, 25, 19, 2, fill=C["path"])
    m.rect(30, 13, 8, 2, fill=C["path"])
    m.rect(27.6, 26.75, 0.4, 0.5, fill=C["gate"]); m.rect(30, 26.75, 0.4, 0.5, fill=C["gate"])
    m.text(29, 28.5, "Cancello ↑", 11, C["text"], True, "mm")
    m.rect(11, 10, 8, 15, fill=C["court"])
    m.tree(15, 17.5, 1.0)
    m.bench(12, 14); m.bench(16.6, 21.5); m.bench(12, 21.5)
    m.text(15, 23.6, "Cortile", 11, C["muted"], True, "mm")
    m.rect(31, 3, 15, 22, fill=C["grass"], outline=C["hedge"], width=4)
    m.rect(30.7, 13.1, 0.7, 1.8, fill=C["path"])
    for (x, y, w, h) in [(33, 5, 5, 4), (39, 9, 6, 3), (33, 18, 6, 4), (40, 18, 5, 5)]:
        m.tall_grass(x, y, w, h)
    m.circle(39.5, 14, 1.7, C["path"])
    m.bench(38.9, 11.7); m.bench(38.9, 15.9)
    for (cx, cy) in [(32.6, 11.2), (35.8, 11.5), (44.6, 6.0), (43.5, 14.5), (32.5, 16.0),
                     (36.8, 16.2), (44.6, 16.0), (35.0, 23.6), (38.6, 6.8), (32.6, 23.6)]:
        m.tree(cx, cy, 0.85)
    m.text(38.5, 24.2, "Parco", 12, C["hedge"], True, "mm")


def copernico_base(m, n):
    if n > 1:
        m.text(15, 17.5, "cortile (sotto)", 11, C["muted"], anchor="mm")
    if n in (1, 2):
        poly = [(3, 3), (27, 3), (27, 25), (19, 25), (19, 10), (11, 10), (11, 25), (3, 25)]
        m.d.polygon([(X(a), Y(b)) for a, b in poly], fill=C["corridor"])
    else:
        m.rect(3, 3, 8, 22, fill=C["corridor"]); m.rect(19, 3, 8, 22, fill=C["corridor"])
        m.rect(11, 3, 8, 7, fill=C["roof"])
        for x0 in [11 + k * 0.6 for k in range(14)]:
            m.line([(x0, 3.15), (x0 + 0.3, 3.15)], "#777777", 2)
            m.line([(x0, 9.85), (x0 + 0.3, 9.85)], "#777777", 2)
        m.text(15, 6.0, "Tetto del piano 2", 11, C["muted"], True, "mm")
        m.text(15, 7.1, "qui non si cammina", 10, C["muted"], anchor="mm")


def copernico_walls(m, n):
    if n in (1, 2):
        pts = [(3, 3), (27, 3), (27, 25), (19, 25), (19, 10), (11, 10), (11, 25), (3, 25), (3, 3)]
        m.line(pts, C["wall"], 4)
    else:
        for x0 in (3, 19):
            m.rect(x0, 3, 8, 22, outline=C["wall"], width=4)
    if n == 1:
        m.rect(14, 9.75, 2, 0.5, fill=C["corridor"])
        m.text(15, 11.2, "Entrata ↑", 11, C["text"], True, "mm")
        m.text(15, 8.5, "Atrio", 10, C["muted"], True, "mm")


COPERNICO = dict(
    slug="copernico", nome="Scuola Copernico", mw=48, mh=34,
    site=copernico_site, base=copernico_base, walls=copernico_walls,
    legend_extra=[(C["tall"], "Erba alta: animali selvatici"), (C["stairs"], "Scale")],
    titles={1: "Piano 1 · piano terra, cortile e parco", 2: "Piano 2", 3: "Piano 3 · senza la parte centrale"},
    floors={
        1: [("Scale A", 3, 3, 5, 4, "stairs", [("R", 4)]),
            ("Aula 1A", 3, 7, 5, 5, "aula", [("R", 9)]),
            ("Aula 1B", 3, 12, 5, 5, "aula", [("R", 14)]),
            ("Aula 1C", 3, 17, 5, 5, "aula", [("R", 19)]),
            ("Bagni", 3, 22, 5, 3, "bagni", [("R", 23)]),
            ("Portineria", 11, 3, 4, 4, "portineria", [("B", 13)]),
            ("Macchinette", 15, 3, 4, 4, "macchinette", [("B", 16)]),
            ("Scale B", 22, 3, 5, 4, "stairs", [("L", 4)]),
            ("Ascensore", 22, 7, 5, 3, "lift", [("L", 8)]),
            ("Segreteria", 22, 10, 5, 5, "office", [("L", 12)]),
            ("Palestra della scuola", 19, 15, 8, 10, "palestra", [("T", 20)])],
        2: [("Scale A", 3, 3, 5, 4, "stairs", [("R", 4)]),
            ("Aula 2A", 3, 7, 5, 5, "aula", [("R", 9)]),
            ("Aula 2B", 3, 12, 5, 5, "aula", [("R", 14)]),
            ("Aula 2C", 3, 17, 5, 5, "aula", [("R", 19)]),
            ("Bagni", 3, 22, 5, 3, "bagni", [("R", 23)]),
            ("Biblioteca", 11, 3, 8, 4, "biblioteca", [("B", 14)]),
            ("Scale B", 22, 3, 5, 4, "stairs", [("L", 4)]),
            ("Ascensore", 22, 7, 5, 3, "lift", [("L", 8)]),
            ("Informatica", 22, 10, 5, 5, "informatica", [("L", 12)]),
            ("Aula 2D", 22, 15, 5, 5, "aula", [("L", 17)]),
            ("Aula 2E", 22, 20, 5, 5, "aula", [("L", 22)])],
        3: [("Scale A", 3, 3, 5, 4, "stairs", [("R", 4)]),
            ("Aula 3A", 3, 7, 5, 5, "aula", [("R", 9)]),
            ("Aula 3B", 3, 12, 5, 5, "aula", [("R", 14)]),
            ("Aula 3C", 3, 17, 5, 5, "aula", [("R", 19)]),
            ("Ripostiglio", 3, 22, 5, 3, "ripostiglio", [("R", 23)]),
            ("Scale B", 22, 3, 5, 4, "stairs", [("L", 4)]),
            ("Ascensore", 22, 7, 5, 3, "lift", [("L", 8)]),
            ("Aula 3D", 22, 10, 5, 5, "aula", [("L", 12)]),
            ("Laboratorio di scienze", 19, 15, 8, 10, "lab", [("T", 20)])],
    },
    markers={
        1: [(1, 12.5, 8.5, "gente", "Dario, il bidello",
             "All'entrata. «Stella? All'ultimo piano, ala est: prendi le scale B.»"),
            (2, 17, 5.6, "servizio", "Macchinette", "Snack e crocchette, a prezzo pieno."),
            (3, 9.5, 15.5, "allenatore", "Pietro, studente di prima", "Piccione, Gazza, Topolino. Lv 14-16"),
            (4, 23, 21.5, "allenatore", "Coach Daniela, prof di ginnastica",
             "Lepre, Capriolo, Cane randagio. Lv 17-19"),
            (5, 36, 14, "allenatore", "Samuele",
             "Salta la lezione per stare al parco. Scoiattolo rosso, Merlo. Lv 10-12"),
            (6, 45.2, 4.2, "chest", "Chest piccola", "Dietro l'albero in fondo al parco.")],
        2: [(7, 15, 5.4, "servizio", "Ines, la bibliotecaria", "Vende il libro delle abilità."),
            (8, 20.5, 18, "allenatore", "Elisa, rappresentante di classe", "Coccinella, Ape, Cavolaia. Lv 16-18"),
            (9, 24.5, 13.6, "allenatore", "Tommy", "Ratto, Cornacchia grigia, Topolino. Lv 17-19"),
            (10, 15, 8.5, "gente", "Bacheca della scuola",
             "Dice chi tiene la palestra Copernico e da quanto tempo."),
            (11, 6.9, 20.4, "chest", "Chest piccola", "Sotto un banco dell'aula 2C.")],
        3: [(12, 9.5, 14, "allenatore", "Giorgio, maturando",
             "Riccio, Orbettino, Gazza. Lv 19-21. «Contro Stella servono gli uccelli.»"),
            (13, 5.5, 23.6, "chest", "Chest media",
             "In fondo all'ala ovest. Ci si arriva solo dalle scale A."),
            (14, 20.5, 11.5, "allenatore", "Kevin, assistente di laboratorio",
             "Rospo comune, Lumaca, Ragno crociato. Lv 20-22"),
            (15, 24.6, 21.6, "custode", "Stella, prof di scienze",
             "Custode della palestra Copernico. Ragno crociato, Rospo comune, Geco. Lv 20-25")],
    },
    notes={
        1: ["Si entra dal cancello in basso e poi dal cortile.",
            "Erba alta del parco: animali dei parchi.",
            "Ascensore: si sblocca dopo aver battuto Stella."],
        2: ["Il corridoio centrale collega le due ali.", "Sotto c'è il cortile."],
        3: ["Le due ali NON sono collegate.",
            "Ala ovest: scale A. Ala est: scale B o ascensore.",
            "In mezzo c'è il tetto del piano 2."],
    },
)


# ================================ ZANON ================================
# Edificio rettangolare (x 6..42, y 4..16) con un portico a colonne sul davanti,
# corridoio centrale (y 9..11) e aule ai due lati.

ZB = (6, 4, 36, 12)                       # edificio
COLONNE = [7 + i * 2.125 for i in range(17)]


def zanon_site(m):
    ground(m, 48, 26)
    road(m, 20, 48, "Strada verso il centro di Udine →")
    # cortile sul retro
    m.rect(6, 0.6, 36, 3.4, fill=C["court"])
    for cx in (8, 13, 35, 40):
        m.tree(cx, 2.2, 0.85)
    for i in range(6):
        m.rect(18 + i * 1.0, 1.2, 0.25, 1.8, fill="#6b6b6b")      # rastrelliera bici
    m.text(21, 3.5, "bici", 9, C["muted"], anchor="mm")
    m.text(29, 2.2, "Cortile sul retro", 11, C["muted"], True, "mm")
    # alberi sui lati
    for (cx, cy) in [(2.5, 6), (2.5, 11), (2.5, 16), (45.5, 6), (45.5, 11), (45.5, 16)]:
        m.tree(cx, cy, 0.9)
    # portico a colonne
    m.rect(6, 16, 36, 3, fill=C["portico"])
    m.night_zone(6, 16, 36, 3)
    for cx in COLONNE:
        m.rect(cx - 0.3, 18.15, 0.6, 0.6, fill=C["column"], outline="#5e574b", width=1)
    m.text(24, 17.4, "Portico", 11, C["text"], True, "mm")


def zanon_base(m, n):
    x, y, w, h = ZB
    m.rect(x, y, w, h, fill=C["corridor"])


def zanon_walls(m, n):
    x, y, w, h = ZB
    m.rect(x, y, w, h, outline=C["wall"], width=4)
    if n == 1:
        m.rect(19.1, 15.75, 1.8, 0.5, fill=C["corridor"])
        m.text(20, 15.0, "Atrio", 10, C["muted"], True, "mm")
        m.text(20, 16.6, "Entrata ↑", 11, C["text"], True, "mm")


ZANON = dict(
    slug="zanon", nome="Scuola Zanon", mw=48, mh=26,
    site=zanon_site, base=zanon_base, walls=zanon_walls,
    legend_extra=[((60, 80, 140), "Zona notturna: animali di notte"), (C["stairs"], "Scale")],
    titles={1: "Piano 1 · piano terra, portico e strada", 2: "Piano 2", 3: "Piano 3 · ci si arriva solo dalle scale est"},
    floors={
        1: [("Bar", 6, 4, 6, 5, "bar", [("B", 9)]),
            ("Aula 1A", 12, 4, 5, 5, "aula", [("B", 14)]),
            ("Scalone", 17, 4, 6, 5, "stairs", [("B", 19), ("B", 20)], "piani 1-2"),
            ("Ascensore", 23, 4, 3, 5, "lift", [("B", 24)]),
            ("Aula 1B", 26, 4, 6, 5, "aula", [("B", 28)]),
            ("Aula 1C", 32, 4, 6, 5, "aula", [("B", 34)]),
            ("Scale est", 38, 4, 4, 5, "stairs", [("B", 39)], "piani 1-2-3"),
            ("Segreteria", 6, 11, 6, 5, "office", [("T", 9)]),
            ("Portineria", 12, 11, 4, 5, "portineria", [("T", 13)]),
            ("Aula 1D", 24, 11, 6, 5, "aula", [("T", 26)]),
            ("Bagni", 30, 11, 4, 5, "bagni", [("T", 31)]),
            ("Lab. di lingue", 34, 11, 8, 5, "informatica", [("T", 36)])],
        2: [("Informatica", 6, 4, 6, 5, "informatica", [("B", 9)]),
            ("Aula 2A", 12, 4, 5, 5, "aula", [("B", 14)]),
            ("Scalone", 17, 4, 6, 5, "stairs", [("B", 19), ("B", 20)], "piani 1-2"),
            ("Ascensore", 23, 4, 3, 5, "lift", [("B", 24)]),
            ("Aula 2B", 26, 4, 6, 5, "aula", [("B", 28)]),
            ("Aula 2C", 32, 4, 6, 5, "aula", [("B", 34)]),
            ("Scale est", 38, 4, 4, 5, "stairs", [("B", 39)], "piani 1-2-3"),
            ("Aula 2D", 6, 11, 6, 5, "aula", [("T", 9)]),
            ("Sala prof", 12, 11, 4, 5, "salaprof", [("T", 13)]),
            ("Aula 2E", 16, 11, 8, 5, "aula", [("T", 19)]),
            ("Aula 2F", 24, 11, 6, 5, "aula", [("T", 26)]),
            ("Bagni", 30, 11, 4, 5, "bagni", [("T", 31)]),
            ("Aula 2G", 34, 11, 8, 5, "aula", [("T", 36)])],
        3: [("Aula magna", 6, 4, 9, 12, "aulamagna", [("R", 9)]),
            ("Aula 3A", 15, 4, 5, 5, "aula", [("B", 17)]),
            ("Archivio", 20, 4, 3, 5, "archivio", [("B", 21)]),
            ("Ascensore", 23, 4, 3, 5, "lift", [("B", 24)]),
            ("Aula 3B", 26, 4, 6, 5, "aula", [("B", 28)]),
            ("Aula 3C", 32, 4, 6, 5, "aula", [("B", 34)]),
            ("Scale est", 38, 4, 4, 5, "stairs", [("B", 39)], "piani 1-2-3"),
            ("Aula 3D", 15, 11, 6, 5, "aula", [("T", 17)]),
            ("Aula 3E", 21, 11, 6, 5, "aula", [("T", 23)]),
            ("Aula 3F", 27, 11, 6, 5, "aula", [("T", 29)]),
            ("Bagni", 33, 11, 4, 5, "bagni", [("T", 34)]),
            ("Ripostiglio", 37, 11, 5, 5, "ripostiglio", [("T", 39)])],
    },
    markers={
        1: [(1, 14, 13.8, "gente", "Loredana, la bidella",
             "In portineria. «Gigi? È in aula magna, all'ultimo piano. Su ci arrivi solo dalle scale est.»"),
            (2, 9, 7.6, "servizio", "Bar della scuola", "Panini e avanzi: il cibo per il tipo Urbano."),
            (3, 11.5, 17.4, "allenatore", "Marco, aspetta il bus",
             "Sotto il portico. Piccione, Passero. Lv 10-12"),
            (4, 31, 10, "allenatore", "Sara, studentessa di prima", "Topolino, Gazza, Formica. Lv 13-15"),
            (5, 41.3, 17.3, "chest", "Chest piccola", "Dietro l'ultima colonna del portico, a est.")],
        2: [(6, 14, 10, "allenatore", "Nicolò, rappresentante d'istituto",
             "Ratto, Cornacchia grigia, Merlo. Lv 15-17"),
            (7, 38, 13.6, "allenatore", "Martina, prof di lingue",
             "Pettirosso, Picchio verde, Gabbiano reale. Lv 17-19"),
            (8, 36.5, 10, "allenatore", "Davide",
             "Davanti alle scale est. Cane randagio, Gatto randagio, Falena. Lv 18-20"),
            (9, 22, 10, "gente", "Bacheca della scuola",
             "Dice chi tiene la palestra Zanon e da quanto tempo.")],
        3: [(10, 33, 10, "allenatore", "Federica, maturanda",
             "Pipistrello nano, Geco, Civetta. Lv 19-21. «Contro Gigi ci vogliono animali notturni.»"),
            (11, 21.5, 6.2, "chest", "Chest media", "Nell'archivio, tra i vecchi registri."),
            (12, 7.5, 5.9, "custode", "Gigi, il bidello",
             "Custode della palestra Zanon, sul palco dell'aula magna. Topolino, Piccione, Gatto randagio. "
             "Lv 20-25")],
    },
    notes={
        1: ["Si entra dal portico, al centro della facciata.",
            "Sotto il portico, di notte, si trovano animali notturni.",
            "Lo scalone porta solo al piano 2.",
            "Ascensore: si sblocca dopo aver battuto Gigi."],
        2: ["Per salire al piano 3 bisogna attraversare tutto il piano fino alle scale est."],
        3: ["L'aula magna è in fondo, a ovest: si attraversa tutto il piano.",
            "Gigi ha solo animali Urbani: contro di lui funzionano Notturno e Montagna."],
    },
)

# ============================== MALIGNANI ==============================
# Strada a est con il cancello, atrio d'ingresso attaccato al lato est dell'edificio,
# campo da basket con spalti a ovest, prato in basso. 2 piani + sotterraneo.

MB = (16, 1, 15, 25)                      # edificio (x 16..31, y 1..26)
BASEMENT = "#ddd4c2"


def malignani_site(m):
    ground(m, 48, 36)
    # strada verticale a est
    m.rect(42.3, 0, 0.9, 36, fill=C["sidewalk"])
    m.rect(43.2, 0, 4.8, 36, fill=C["road"])
    for j in range(0, 36, 3): m.line([(45.6, j + 0.3), (45.6, j + 1.8)], C["roadline"], 2)
    m.text(45.6, 1.0, "Strada", 11, C["white"], True, "mm")
    m.text(45.6, 34.8, "↓ centro", 10, C["white"], True, "mm")
    # recinzione con cancello a est
    m.line([(42, 9.4), (42, 0.5), (0.5, 0.5), (0.5, 35.5), (42, 35.5), (42, 11.6)], C["fence"], 3)
    m.rect(41.75, 9.0, 0.5, 0.4, fill=C["gate"]); m.rect(41.75, 11.6, 0.5, 0.4, fill=C["gate"])
    m.text(40.0, 8.3, "Cancello", 10, C["text"], True, "mm")
    # sentieri
    m.rect(38, 9.5, 4.3, 2, fill=C["path"])
    m.rect(39, 11.5, 2, 17, fill=C["path"])
    m.rect(2, 28, 39, 1.5, fill=C["path"])
    m.rect(7.5, 15, 1.5, 13, fill=C["path"])
    # campo da basket
    m.rect(2, 2, 12, 8, fill="#c9825a")
    m.rect(2.4, 2.4, 11.2, 7.2, outline="#ffffff", width=2)
    m.line([(8, 2.4), (8, 9.6)], "#ffffff", 2)
    m.circle(8, 6, 1.1, None, "#ffffff", 2)
    for xk in (2.4, 11.2):
        m.rect(xk, 4.8, 2.4, 2.4, outline="#ffffff", width=2)
    m.circle(3.0, 6, 0.3, None, "#f2c14e", 2); m.circle(13.0, 6, 0.3, None, "#f2c14e", 2)
    m.text(8, 1.4, "Campo da basket", 10, C["muted"], True, "mm")
    # spalti con gente seduta
    m.rect(2, 10.5, 12, 4.5, fill="#b9b3a7", outline="#7f796e", width=2)
    for r in range(4):
        m.line([(2, 11.6 + r * 1.0), (14, 11.6 + r * 1.0)], "#7f796e", 2)
    for (cx, cy, col) in [(3.4, 11.1, "#e07a5f"), (4.3, 11.1, "#3d405b"), (9.6, 12.1, "#81b29a"),
                          (11.2, 13.1, "#f2cc8f"), (5.5, 13.1, "#6d597a"), (12.4, 11.1, "#e07a5f")]:
        m.circle(cx, cy, 0.28, col)
    m.text(8, 14.5, "Spalti", 10, C["text"], True, "mm")
    # prato in basso con erba alta
    m.rect(0.6, 29.5, 41.3, 5.9, fill=C["grass"])
    for (x, y, w, h) in [(2, 30.5, 7, 4), (12, 31, 8, 3.5), (24, 30.5, 6, 4), (33, 31, 7, 3.5)]:
        m.tall_grass(x, y, w, h)
    for (cx, cy) in [(10.5, 31.0), (21.8, 33.8), (31.5, 30.7)]:
        m.tree(cx, cy, 0.8)
    m.text(21, 30.2, "Prato", 11, C["hedge"], True, "mm")
    # alberi sul lato est
    for (cx, cy) in [(35, 2.5), (39.5, 3), (34.5, 17.5), (36.5, 23.5)]:
        m.tree(cx, cy, 0.85)


def malignani_base(m, n):
    x, y, w, h = MB
    m.rect(x, y, w, h, fill=BASEMENT if n == 0 else C["corridor"])
    if n == 1:
        m.rect(31, 7, 7, 7, fill=C["corridor"])            # atrio d'ingresso
    elif n == 2:
        m.rect(31, 7, 7, 7, fill=C["roof"])
        m.text(34.5, 10.5, "tetto dell'atrio", 9, C["muted"], anchor="mm")


def malignani_walls(m, n):
    x, y, w, h = MB
    m.rect(x, y, w, h, outline=C["wall"], width=4)
    if n == 1:
        m.rect(31, 7, 7, 7, outline=C["wall"], width=4)
        m.rect(30.75, 9.1, 0.5, 2.8, fill=C["corridor"])     # passaggio atrio-edificio
        m.rect(37.75, 9.6, 0.5, 1.8, fill=C["corridor"])     # entrata
        m.text(34.5, 12.8, "Atrio", 10, C["muted"], True, "mm")
        m.text(39.6, 12.6, "← Entrata", 10, C["text"], True, "mm")
        # rampa esterna verso il sotterraneo
        m.rect(16.6, 26.1, 2.0, 1.9, fill="#a39b8c")
        for i in range(5):
            m.line([(16.6, 26.3 + i * 0.35), (18.6, 26.3 + i * 0.35)], "#6f685c", 1.5)
        m.text(21.6, 27.0, "Rampa ↑ sotterraneo", 9, C["text"], True, "mm")
    if n == 0:
        m.rect(17.1, 25.75, 0.8, 0.5, fill=BASEMENT)
        m.text(19.5, 25.0, "Porta per la rampa", 9, C["muted"], True, "mm")


MALIGNANI = dict(
    slug="malignani", nome="Scuola Malignani", mw=48, mh=36,
    site=malignani_site, base=malignani_base, walls=malignani_walls,
    ground=1, order=[0, 1, 2], tabs={0: "Sotterraneo", 1: "Piano 1", 2: "Piano 2"},
    files={0: "malignani-sotterraneo.png", 1: "malignani-piano-1.png", 2: "malignani-piano-2.png"},
    corridor={0: BASEMENT},
    legend_extra=[(C["tall"], "Erba alta: animali selvatici"), (C["stairs"], "Scale")],
    titles={1: "Piano 1 · piano terra, campo da basket e prato", 2: "Piano 2",
            0: "Sotterraneo · officina e laboratori"},
    floors={
        1: [("Scale nord", 16, 1, 6, 4, "stairs", [("R", 2)], "piani 1-2"),
            ("Aula 1A", 16, 5, 6, 5, "aula", [("R", 7)]),
            ("Aula 1B", 16, 10, 6, 4, "aula", [("R", 11)]),
            ("Bagni", 16, 14, 6, 4, "bagni", [("R", 15)]),
            ("Scale sud", 16, 18, 6, 4, "stairs", [("R", 19)], "sotterraneo e piano 1"),
            ("Aula 1C", 16, 22, 6, 4, "aula", [("R", 23)]),
            ("Segreteria", 25, 1, 6, 4, "office", [("L", 2)]),
            ("Sala prof", 25, 5, 6, 4, "salaprof", [("L", 6)]),
            ("Aula 1D", 25, 12, 6, 5, "aula", [("L", 14)]),
            ("Aula 1E", 25, 17, 6, 5, "aula", [("L", 19)]),
            ("Lab. di fisica", 25, 22, 6, 4, "lab", [("L", 23)])],
        2: [("Scale nord", 16, 1, 6, 4, "stairs", [("R", 2)], "piani 1-2"),
            ("Aula 2A", 16, 5, 6, 5, "aula", [("R", 7)]),
            ("Lab. di informatica", 16, 10, 6, 6, "informatica", [("R", 12)]),
            ("Aula 2B", 16, 16, 6, 5, "aula", [("R", 18)]),
            ("Aula 2C", 16, 21, 6, 5, "aula", [("R", 23)]),
            ("Aula 2D", 25, 1, 6, 5, "aula", [("L", 3)]),
            ("Aula di disegno", 25, 6, 6, 6, "disegno", [("L", 8)]),
            ("Aula 2E", 25, 12, 6, 5, "aula", [("L", 14)]),
            ("Bagni", 25, 17, 6, 4, "bagni", [("L", 18)]),
            ("Aula 2F", 25, 21, 6, 5, "aula", [("L", 23)])],
        0: [("Officina", 16, 1, 6, 8, "officina", [("R", 4)]),
            ("Magazzino", 16, 9, 6, 5, "archivio", [("R", 11)]),
            ("Caldaie", 16, 14, 6, 4, "caldaie", [("R", 15)]),
            ("Scale sud", 16, 18, 6, 4, "stairs", [("R", 19)], "sotterraneo e piano 1"),
            ("Lab. di elettronica", 25, 1, 6, 10, "lab", [("L", 9)]),
            ("Lab. di robotica", 25, 11, 6, 7, "informatica", [("L", 14)]),
            ("Spogliatoio", 25, 18, 6, 4, "bagni", [("L", 19)]),
            ("Ripostiglio", 25, 22, 6, 4, "ripostiglio", [("L", 23)])],
    },
    markers={
        1: [(1, 34.5, 8.6, "gente", "Ottavio, il bidello",
             "Nell'atrio. «Volt? È giù nel sotterraneo, nel laboratorio di elettronica. Si scende dalle scale sud.»"),
            (2, 6.2, 12.6, "servizio", "I ragazzi degli spalti",
             "Vendono «caramelle» a 5 coin. Cosa fanno lo scopri solo mangiandole."),
            (3, 10.5, 4.2, "allenatore", "Jordan, gioca a basket", "Cane randagio, Lepre, Passero. Lv 12-14"),
            (4, 23.5, 15.5, "allenatore", "Mattia, studente di elettronica", "Ratto, Topolino, Formica. Lv 14-16"),
            (5, 13.0, 14.3, "chest", "Chest piccola", "Sotto l'ultima fila degli spalti.")],
        2: [(6, 19, 13.8, "allenatore", "Giada, studentessa di informatica",
             "Cornacchia grigia, Gazza, Ape. Lv 16-18"),
            (7, 28, 10.6, "allenatore", "Prof. Bullone, disegno tecnico",
             "Picchio verde, Merlo, Calabrone. Lv 17-19"),
            (8, 23.5, 6.0, "gente", "Bacheca della scuola",
             "Dice chi tiene la palestra Malignani e da quanto tempo.")],
        0: [(9, 23.5, 20.0, "allenatore", "Igor, quello dell'officina",
             "Tasso, Istrice, Faina. Lv 19-21. «Contro i ratti di Volt servono i notturni, contro la formica un uccello.»"),
            (10, 23.5, 12.5, "allenatore", "Elena, maturanda", "Pipistrello nano, Civetta, Airone cenerino. Lv 20-22"),
            (11, 19.0, 11.6, "chest", "Chest media", "Nel magazzino, tra gli scaffali."),
            (12, 28.2, 9.4, "custode", "Volt, tecnico di laboratorio",
             "Custode della palestra Malignani. Cornacchia grigia, Ratto, Formica. Lv 20-25")],
    },
    notes={
        1: ["Si entra dal cancello a est e poi dall'atrio.",
            "A ovest campo da basket e spalti; in basso il prato con l'erba alta.",
            "Scale nord: su al piano 2. Scale sud: giù nel sotterraneo.",
            "La rampa porta al sotterraneo, ma la porta si apre solo da dentro."],
        2: ["Si sale solo dalle scale nord.",
            "Da qui non ci sono scale per il sotterraneo."],
        0: ["Si scende solo dalle scale sud.",
            "Volt è in fondo a nord, nel laboratorio di elettronica.",
            "Dopo averlo battuto, la porta verso la rampa resta aperta: è una scorciatoia."],
    },
)

SCUOLE = {"copernico": COPERNICO, "zanon": ZANON, "malignani": MALIGNANI}


def draw_floor(s, n):
    mw, mh = s["mw"], s["mh"]
    px = OX + mw * T + 28
    w = px + 400
    h = max(OY + mh * T + 24, 820)
    m = Map(w, h)
    s["site"](m)
    if n != s.get("ground", 1):
        m.overlay((0, 0, mw, mh), (244, 241, 234, 190))
    s["base"](m, n)
    for room in s["floors"][n]:
        name, x, y, rw, rh, kind, doors = room[:7]
        sub = room[7] if len(room) > 7 else None
        m.rect(x, y, rw, rh, fill=FILL[kind], outline=C["wall"], width=2)
        deco(m, x, y, rw, rh, kind, sub)
        m.text(x + 0.25, y + 0.15, name, 10 if len(name) < 16 else 9, C["muted"], True)
        for side, pos in doors:
            door(m, x, y, rw, rh, side, pos, s.get("corridor", {}).get(n, C["corridor"]))
    s["walls"](m, n)
    for (num, cx, cy, cat, nome, desc) in s["markers"][n]:
        m.marker(num, cx, cy, cat)

    # --- intestazione ---
    m.ptext(OX, 22, s["nome"], 24, C["text"], True)
    m.ptext(OX, 56, s["titles"][n], 14, C["muted"])
    tx = OX + 470
    for i, k in enumerate(s.get("order", sorted(s["floors"]))):
        active = k == n
        bx = tx + i * 116
        m.d.rounded_rectangle([bx * K, 30 * K, (bx + 106) * K, 62 * K], 8 * K,
                              fill="#2b2b2b" if active else "#e2ddd2")
        label = s.get("tabs", {}).get(k, f"Piano {k}")
        m.ptext(bx + 53, 46, label, 13, C["white"] if active else C["muted"], True, "mm")

    # --- pannello laterale ---
    y = OY
    m.ptext(px, y, "Legenda", 15, C["text"], True); y += 30
    for cat in ["servizio", "allenatore", "custode", "gente", "chest"]:
        cx, cy = px + 10, y + 9
        if cat == "chest":
            m.d.rounded_rectangle([(cx - 9) * K, (cy - 7) * K, (cx + 9) * K, (cy + 7) * K], 3 * K, fill=CAT[cat])
        else:
            if cat == "custode":
                m.d.ellipse([(cx - 12) * K, (cy - 12) * K, (cx + 12) * K, (cy + 12) * K], fill=C["white"],
                            outline=CAT[cat], width=3 * K)
            m.d.ellipse([(cx - 9) * K, (cy - 9) * K, (cx + 9) * K, (cy + 9) * K], fill=CAT[cat])
        m.ptext(px + 28, y + 1, CAT_NOME[cat], 12, C["text"])
        y += 26
    for col, label in s["legend_extra"]:
        m.d.rectangle([px * K, y * K, (px + 20) * K, (y + 16) * K], fill=col)
        m.ptext(px + 28, y, label, 12, C["text"]); y += 26
    y += 10

    m.ptext(px, y, "Su questo piano", 15, C["text"], True); y += 30
    for (num, cx, cy, cat, nome, desc) in sorted(s["markers"][n], key=lambda r: r[0]):
        col = CAT[cat]
        if cat == "chest":
            m.d.rounded_rectangle([px * K, (y + 1) * K, (px + 20) * K, (y + 19) * K], 3 * K, fill=col)
        else:
            if cat == "custode":
                m.d.ellipse([(px - 3) * K, (y - 3) * K, (px + 23) * K, (y + 23) * K], fill=C["white"],
                            outline=col, width=3 * K)
            m.d.ellipse([px * K, y * K, (px + 20) * K, (y + 20) * K], fill=col)
        m.ptext(px + 10, y + 9, str(num), 11, C["white"], True, "mm")
        m.ptext(px + 30, y, nome, 12, C["text"], True); y += 20
        for line in textwrap.wrap(desc, 44):
            m.ptext(px + 30, y, line, 11, C["muted"]); y += 17
        y += 10
    y += 6
    m.ptext(px, y, "Da sapere", 15, C["text"], True); y += 28
    for note in s["notes"][n]:
        for i, line in enumerate(textwrap.wrap(note, 46)):
            m.ptext(px, y, ("• " if i == 0 else "  ") + line, 11, C["text"]); y += 17
        y += 4
    m.ptext(px, h - 30, "Prototipo: interni inventati sullo schizzo.", 10, C["muted"])
    return m


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "."
    nomi = sys.argv[2:] or list(SCUOLE)
    for nome in nomi:
        s = SCUOLE[nome]
        for n in sorted(s["floors"]):
            p = f"{out}/" + s.get("files", {}).get(n, f"{s['slug']}-piano-{n}.png")
            draw_floor(s, n).save(p)
            print("salvato", p)
