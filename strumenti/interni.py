"""Gli interni del gioco: le 3 scuole, le case dei giocatori e il centro commerciale di Città Fiera.

Un interno è una zona del gioco a parte. Si entra da una porta sulla mappa della città, e la mappa cambia
del tutto. Si esce dalla porta d'uscita o dal bordo, e si torna fuori davanti alla porta. I piani delle scuole
sono zone diverse, collegate dalle scale.

- Le scuole vengono dalle piante di mappe_scuole.py: la stessa geometria dei PNG del vault.
- La casa e la galleria di Città Fiera sono piante nuove, nello stesso formato (inventate, come le scuole).

Le caselle sono da mezzo metro: 2 caselle per ogni metro della pianta. La griglia è spostata di mezza casella,
così ogni muro della pianta cade in mezzo a una casella e diventa una fila di caselle-muro.

Uso:  python interni.py CARTELLA_USCITA    (disegna le piante di casa e centro commerciale, per il vault)
Il resto lo usa zone_png.py.
"""
import re, sys
from collections import deque

import numpy as np
from PIL import Image

import mappa_udine as mu
import mappe_scuole as sc

C = sc.C
S = 2                         # caselle per metro della pianta
B = sc.T * sc.K // S          # pixel per casella nel disegno grande (24)
TM = 1 / S                    # metri per casella


# ------------------------------------------------------------------ arredi nuovi per casa e centro commerciale
def deco(m, x, y, w, h, kind, sub=None):
    if kind == "camera":
        m.rect(x + 0.5, y + 1.2, 2.0, 3.0, fill="#7d9cc0", outline="#4d6a8c", width=1)     # letto
        m.rect(x + 0.5, y + 1.2, 2.0, 0.7, fill="#f4f4f0")                                    # cuscino
        m.rect(x + w - 1.3, y + 1.1, 0.8, 2.6, fill="#a88f62")                               # armadio
        m.rect(x + 3.2, y + h - 1.4, 1.6, 0.7, fill="#c9b48a")                               # scrivania
    elif kind == "cucina":
        m.rect(x + 0.5, y + 1.0, w - 1.0, 0.8, fill="#b9b3a7", outline="#7f796e", width=1)   # piano cottura
        m.circle(x + w / 2, y + h / 2 + 0.8, 1.2, "#c9b48a", "#8a7a62", 1)                  # tavolo
        for dx, dy in ((-1.6, 0), (1.6, 0), (0, -1.5), (0, 1.5)):
            m.circle(x + w / 2 + dx, y + h / 2 + 0.8 + dy, 0.35, "#8a5a2b")
    elif kind == "soggiorno":
        m.rect(x + 1.0, y + 1.0, 4.0, 1.0, fill="#b3574b", outline="#7a3a32", width=1)       # divano
        m.rect(x + 1.5, y + 2.4, 3.0, 1.6, fill="#d9c7a5")                                     # tappeto
        m.rect(x + w - 2.6, y + h - 1.0, 2.0, 0.4, fill="#333333")                            # tv
    elif kind == "negozio":
        for j in range(int((h - 2.0) / 1.6)):
            m.rect(x + 0.7, y + 1.2 + j * 1.6, w - 1.4, 0.5, fill="#a88f62")
    elif kind == "cinema":
        m.rect(x + 0.6, y + 1.2, 0.5, h - 2.4, fill="#2b2b2b")                                # schermo
        for i in range(int((w - 3.5) / 1.0)):
            for j in range(int((h - 3.0) / 0.9)):
                m.rect(x + 2.8 + i * 1.0, y + 1.6 + j * 0.9, 0.6, 0.5, fill="#a33b3b")
    else:
        _deco_scuole(m, x, y, w, h, kind, sub)


_deco_scuole = sc.deco
sc.deco = deco
sc.FILL.update(camera="#f3ead9", cucina="#eef0f2", soggiorno="#f6efe2", negozio="#f7f3ea", cinema="#3a3340")


# ------------------------------------------------------------------ la casa (una pianta per tutte le case)
def casa_site(m):
    sc.ground(m, 30, 26)
    sc.road(m, 20, 30, "Strada")
    m.rect(1, 1, 28, 18.4, fill=C["grass"])
    m.rect(18, 16, 2, 4, fill=C["path"])
    m.line([(1, 19.4), (17.6, 19.4)], C["fence"], 3)
    m.line([(20.4, 19.4), (29, 19.4)], C["fence"], 3)
    for cx, cy in ((3, 3), (27, 4), (3, 17), (26.5, 17)):
        m.tree(cx, cy, 0.9)
    m.rect(7, 17, 6, 1.4, fill=C["tall"])                 # aiuola davanti
    m.text(15, 18.6, "Giardino", 11, C["muted"], True, "mm")


def casa_base(m, n):
    m.rect(5, 3, 20, 13, fill=C["corridor"])


def casa_walls(m, n):
    m.rect(5, 3, 20, 13, outline=C["wall"], width=4)
    m.rect(18.1, 15.75, 1.8, 0.5, fill=C["corridor"])     # porta d'ingresso
    m.text(19, 14.6, "Ingresso", 10, C["muted"], True, "mm")


CASA = dict(
    slug="casa", nome="Casa", mw=30, mh=26, site=casa_site, base=casa_base, walls=casa_walls,
    legend_extra=[], titles={1: "Piano terra, giardino e strada"},
    floors={1: [("Camera", 5, 3, 7, 6, "camera", [("B", 8)]),
                ("Bagno", 12, 3, 4, 6, "bagni", [("B", 13)]),
                ("Cucina", 16, 3, 9, 6, "cucina", [("B", 20)]),
                ("Soggiorno", 5, 11, 12, 5, "soggiorno", [("T", 10), ("R", 13)]),
                ("Ripostiglio", 21, 11, 4, 5, "ripostiglio", [("T", 22)])]},
    markers={1: []},
    notes={1: ["Si entra dal vialetto del giardino.", "Dentro non ci sono animali selvatici.",
               "È la stessa pianta per tutte le case: si può cambiare."]},
)


# ------------------------------------------------------------------ il centro commerciale di Città Fiera
def fiera_site(m):
    sc.ground(m, 60, 33)
    m.rect(0, 24.4, 60, 2.6, fill=C["path"])
    sc.road(m, 27, 60, "Parcheggio e fermata del bus")


def fiera_base(m, n):
    m.rect(2, 2, 56, 22, fill=C["corridor"])
    m.circle(23, 13, 1.7, "#4f9fd1", "#2f6f9e", 2)        # fontana in mezzo alla galleria
    for bx in (15, 30):
        m.bench(bx, 12.8)


def fiera_walls(m, n):
    m.rect(2, 2, 56, 22, outline=C["wall"], width=4)
    m.rect(26.1, 23.75, 3.8, 0.5, fill=C["corridor"])     # entrata sud
    m.text(28, 22.6, "Entrata", 10, C["muted"], True, "mm")
    m.text(22, 10.2, "Galleria", 12, C["muted"], True, "mm")


FIERA = dict(
    slug="citta-fiera-galleria", nome="Città Fiera · la galleria", mw=60, mh=33,
    site=fiera_site, base=fiera_base, walls=fiera_walls,
    legend_extra=[("#4f9fd1", "Fontana")], titles={1: "La galleria dei negozi e il cinema"},
    floors={1: [("Ipermercato", 2, 2, 12, 7, "negozio", [("B", 8), ("B", 9)]),
                ("Sandra: pull e stile", 14, 2, 7, 7, "negozio", [("B", 17)]),
                ("Sport", 21, 2, 7, 7, "negozio", [("B", 24)]),
                ("Elettronica", 28, 2, 7, 7, "negozio", [("B", 31)]),
                ("Libreria", 35, 2, 7, 7, "biblioteca", [("B", 38)]),
                ("Cinema", 42, 2, 16, 22, "cinema", [("L", 12), ("L", 13)]),
                ("Food court", 2, 17, 12, 7, "bar", [("T", 7), ("T", 8)]),
                ("Abbigliamento", 14, 17, 6, 7, "negozio", [("T", 16)]),
                ("Scarpe", 20, 17, 6, 7, "negozio", [("T", 22)]),
                ("Giochi", 30, 17, 6, 7, "negozio", [("T", 32)]),
                ("Bagni", 36, 17, 6, 7, "bagni", [("T", 38)])]},
    markers={1: [(1, 27.5, 13.0, "custode", "Il Collezionista",
                  "Boss della palestra, in mezzo alla galleria, accanto alla fontana. Procione, Macaco, Tigre. Lv 50"),
                 (2, 17.5, 7.0, "servizio", "Sandra, commessa", "Nel suo negozio: i pull e l'estetica."),
                 (3, 56.0, 21.6, "chest", "Chest grande", "Nel cinema, sotto l'ultima fila: 40-50 coin e un uovo.")]},
    notes={1: ["Si entra dall'entrata sud, davanti alla fermata del bus.",
               "Il Collezionista aspetta in mezzo alla galleria.",
               "Il cinema è in fondo, a est."]},
)


# ------------------------------------------------------------------ chi è dove
SCUOLE = {
    "copernico": dict(pianta=sc.COPERNICO, palestra="copernico", uscita=(29, 28.6),
                      porta=(46.07090, 13.24264), nome="Scuola Copernico"),
    "zanon": dict(pianta=sc.ZANON, palestra="zanon", uscita=(24, 20.5),
                  porta=(46.06719, 13.22392), nome="Scuola Zanon"),
    "malignani": dict(pianta=sc.MALIGNANI, palestra="malignani", uscita=(42.8, 10.5),
                      porta=(46.06841, 13.22056), nome="Scuola Malignani"),
}
GALLERIA = dict(pianta=FIERA, palestra="cittafiera", uscita=(28, 25.6), nome="Città Fiera")
CASA_USCITA = (19, 20.5)

# colori della pianta -> classi del gioco (None: fuori, chiuso)
PALETTE = [
    (C["bg"], None), (C["roof"], None),
    (C["ground"], "terreno"), (C["grid"], "terreno"),
    (C["road"], "strada"), (C["roadline"], "strada"), (C["sidewalk"], "sentiero"), (C["path"], "sentiero"),
    (C["gate"], "sentiero"), (C["court"], "cortile"), (C["portico"], "piazza"),
    (C["grass"], "verde"), (C["tall"], "erba_alta"), (C["tuft"], "erba_alta"),
    (C["tree"], "alberi"), (C["treeb"], "alberi"),
    (C["corridor"], "piazza"), (sc.BASEMENT, "piazza"), (C["room"], "cortile"),
    (C["stairs"], "scale"), (C["stair_line"], "scale"), (C["lift"], "cortile"), (C["gym"], "campo"),
    ("#c9825a", "campo"), ("#ffffff", "campo"), ("#f2c14e", "campo"),
    ("#b9b3a7", "scale"), ("#7f796e", "scale"), ("#a39b8c", "scale"), ("#6f685c", "scale"),
    ("#4f9fd1", "acqua"), ("#2f6f9e", "acqua"), ("#8a5a2b", "piazza"), ("#6b6b6b", "cortile"),
] + [(c, "cortile") for c in set(sc.FILL.values())]
MURI = [C["wall"], C["fence"], C["hedge"], C["column"], "#5e574b"]


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def disegno_colori(s, n):
    """Il piano disegnato come nel vault, ma senza scritte, segnalini e arredi: servono solo i colori."""
    m = sc.Map(sc.OX + s["mw"] * sc.T + 60, sc.OY + s["mh"] * sc.T + 60)
    m.text = lambda *a, **k: None
    m.ptext = lambda *a, **k: None
    if n == s.get("ground", 1):
        s["site"](m)
    s["base"](m, n)
    for room in s["floors"][n]:
        name, x, y, rw, rh, kind, doors = room[:7]
        m.rect(x, y, rw, rh, fill=sc.FILL[kind], outline=C["wall"], width=2)
        for side, pos in doors:
            sc.door(m, x, y, rw, rh, side, pos, s.get("corridor", {}).get(n, C["corridor"]))
    s["walls"](m, n)
    return np.array(m.im)


def caselle(s, n):
    """Classi del gioco (id di mappa_udine) e caselle aperte di un piano."""
    img = disegno_colori(s, n).astype(np.int32)
    w, h = s["mw"] * S + 1, s["mh"] * S + 1
    x0, y0 = sc.OX * sc.K - B // 2, sc.OY * sc.K - B // 2
    pad = np.zeros((h * B, w * B, 3), np.int32) + np.array(hexrgb(C["bg"]))
    ys, xs = max(0, -y0), max(0, -x0)
    sub = img[max(0, y0):y0 + h * B, max(0, x0):x0 + w * B]
    pad[ys:ys + sub.shape[0], xs:xs + sub.shape[1]] = sub
    # colore più vicino della tavolozza: si calcola una volta per ogni colore diverso (sono poche centinaia)
    pal = np.array([hexrgb(c) for c, _ in PALETTE], np.int64)
    codici = (pad[..., 0] << 16) | (pad[..., 1] << 8) | pad[..., 2]
    unici, inv = np.unique(codici, return_inverse=True)
    uc = np.stack([(unici >> 16) & 255, (unici >> 8) & 255, unici & 255], axis=1)
    vicino = ((uc[:, None, :] - pal[None, :, :]) ** 2).sum(axis=2).argmin(axis=1)
    best = vicino[inv.reshape(-1)].reshape(codici.shape)
    muri = {(r << 16) | (g << 8) | b for r, g, b in (hexrgb(c) for c in MURI)}
    muro = np.isin(unici, list(muri))[inv.reshape(-1)].reshape(codici.shape)
    blocchi = best.reshape(h, B, w, B).transpose(0, 2, 1, 3).reshape(h, w, B * B)
    quota_muro = muro.reshape(h, B, w, B).transpose(0, 2, 1, 3).reshape(h, w, B * B).mean(axis=2)
    classi = [cl for _, cl in PALETTE]
    tiles = np.full((h, w), mu.ID["terreno"], np.uint8)
    aperta = np.zeros((h, w), bool)
    for ty in range(h):
        for tx in range(w):
            if quota_muro[ty, tx] >= 0.08:
                tiles[ty, tx] = mu.ID["muro"]
                aperta[ty, tx] = True
                continue
            conti = np.bincount(blocchi[ty, tx], minlength=len(PALETTE))
            cl = classi[int(conti.argmax())]
            if cl is not None:
                tiles[ty, tx] = mu.ID[cl]
                aperta[ty, tx] = True
    return tiles, aperta


NO = {mu.ID[c] for c in ("edificio", "chiesa", "castello", "muro", "acqua")}


def libera(tiles, aperta, tx, ty, occupate=()):
    """La casella calpestabile e libera più vicina."""
    h, w = tiles.shape
    tx, ty = min(max(int(tx), 0), w - 1), min(max(int(ty), 0), h - 1)
    q, visti = deque([(tx, ty)]), {(tx, ty)}
    while q:
        x, y = q.popleft()
        if aperta[y, x] and tiles[y, x] not in NO and (x, y) not in occupate:
            return x, y
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, y + dy)
            if 0 <= n[0] < w and 0 <= n[1] < h and n not in visti:
                visti.add(n); q.append(n)
    return tx, ty


def casella(u):
    """Da metri della pianta a casella (la casella t ha il centro sul metro t/S)."""
    return round(u[0] * S), round(u[1] * S)


def id_persona(nome):
    n = nome.split(",")[0].strip().lower().replace("prof. ", "prof_").replace(" ", "_")
    return re.sub(r"[^a-z0-9_àèéìòù]", "", n)


def specie_livelli(desc):
    m = re.search(r"([^.«»]*)\.\s*Lv\s*(\d+)\s*-\s*(\d+)", desc)
    if not m:
        return ""
    specie = [x.strip() for x in m.group(1).split(",") if x.strip()]
    return f"{','.join(specie)};{m.group(2)}-{m.group(3)}"


def cosa(zid, palestra, num, cat, nome, desc, k):
    """(genere, id, extra) del gioco per un segnalino della pianta."""
    if cat == "custode":
        return "PALESTRA", palestra, ""
    if cat == "allenatore":
        return "ALLENATORE", id_persona(nome), specie_livelli(desc)
    if cat == "chest":
        t = "GRANDE" if "grande" in nome.lower() else "MEDIA" if "media" in nome.lower() else "PICCOLA"
        return "CHEST", f"chest_{zid}_{k}", t
    if cat == "servizio" and "Ines" in nome:
        return "NEGOZIO", "ines", ""
    if cat == "servizio" and "Sandra" in nome:
        return "NEGOZIO", "sandra", ""
    return "PERSONA", f"info_{zid}_{k}", ""


def nome_piano(s, n):
    return s.get("tabs", {}).get(n, f"piano {n}").lower()


def edificio(slug, info, zid_di, nome_zona, png_di):
    """Le zone di un edificio (un piano = una zona), con le scale tra un piano e l'altro.
    Restituisce la lista delle zone; la porta d'uscita (al piano terra) ha extra vuoto: lo riempie zone_png."""
    s = info["pianta"]
    ordine = s.get("order", sorted(s["floors"]))
    terra = s.get("ground", 1)
    zone = []
    for n in ordine:
        zid = zid_di(n)
        tiles, aperta = caselle(s, n)
        occ, cose = set(), []
        for k, (num, cx, cy, cat, nome, desc) in enumerate(s["markers"][n], 1):
            g, cid, extra = cosa(zid, info.get("palestra"), num, cat, nome, desc, k)
            x, y = libera(tiles, aperta, *casella((cx, cy)), occ)
            occ.add((x, y))
            cose.append([g, cid, x, y, extra, nome, desc])
        # le stanze: tipo (aula, bagni, cucina, negozio...), nome e pavimento in caselle (bordi compresi, muri esclusi)
        stanze = [(room[5], room[1] * S + 1, room[2] * S + 1, (room[1] + room[3]) * S - 1, (room[2] + room[4]) * S - 1, room[0])
                  for room in s["floors"][n]]
        zone.append(dict(id=zid, nome=nome_zona(n), tiles=tiles, aperta=aperta, cose=cose, occ=occ, piano=n,
                         png=png_di(n), terra=n == terra, edificio=slug, stanze=stanze))
    # le scale: una stanza "stairs" con lo stesso nome su due piani di fila
    per_piano = {z["piano"]: z for z in zone}
    scale = {}
    for a, b in zip(ordine, ordine[1:]):
        for room in s["floors"][a]:
            if room[5] != "stairs":
                continue
            if any(r[0] == room[0] and r[5] == "stairs" for r in s["floors"][b]):
                scale.setdefault((a, room[0]), []).append(("su", b))
                scale.setdefault((b, room[0]), []).append(("giu", a))
    porte = {}
    for (n, nome_scala), dirs in scale.items():
        room = next(r for r in s["floors"][n] if r[0] == nome_scala)
        _, x, y, rw, rh = room[:5]
        z = per_piano[n]
        for i, (verso, altro) in enumerate(sorted(dirs)):
            fx = 0.5 if len(dirs) == 1 else (0.3 if i == 0 else 0.7)
            tx, ty = libera(z["tiles"], z["aperta"], *casella((x + rw * fx, y + rh * 0.5)), z["occ"])
            z["occ"].add((tx, ty))
            testo = f"{nome_scala}: {'su' if verso == 'su' else 'giù'}, {nome_piano(s, altro)}"
            porta = ["PORTA", f"scale_{z['id']}_{len(porte)}", tx, ty, "", testo, "Le scale."]
            z["cose"].append(porta)
            porte[(n, nome_scala, altro)] = porta
    for (n, nome_scala, altro), porta in porte.items():
        arrivo = porte.get((altro, nome_scala, n))
        if arrivo:
            porta[4] = f"{per_piano[altro]['id']};{arrivo[2]};{arrivo[3]}"
    # la porta d'uscita, al piano terra
    z = per_piano[terra]
    tx, ty = libera(z["tiles"], z["aperta"], *casella(info["uscita"]), z["occ"])
    z["uscita_porta"] = ["PORTA", f"uscita_{z['id']}", tx, ty, "", "Uscita", "Si torna fuori."]
    z["cose"].append(z["uscita_porta"])
    return zone


def tutti():
    """Tutti gli interni: scuole, galleria di Città Fiera e una casa per ogni giocatore (o famiglia)."""
    out = {}
    for slug, info in SCUOLE.items():
        s = info["pianta"]
        out[slug] = edificio(slug, info, lambda n, s=s, slug=slug: s.get("files", {}).get(n, f"{slug}-piano-{n}.png")[:-4],
                             lambda n, s=s, info=info: f"{info['nome']} · {nome_piano(s, n)}",
                             lambda n, s=s, slug=slug: s.get("files", {}).get(n, f"{slug}-piano-{n}.png"))
    out["galleria"] = edificio("galleria", GALLERIA, lambda n: "citta-fiera-galleria",
                               lambda n: "Città Fiera · la galleria", lambda n: "citta-fiera-galleria.png")
    for chi in ("Silvy", "Roma", "Endy", "Xenom", "Blaze"):
        info = dict(pianta=CASA, uscita=CASA_USCITA)
        nome = "Casa di Blaze, Maren e Shay" if chi == "Blaze" else f"Casa di {chi}"
        out[f"casa:{chi}"] = edificio("casa", info, lambda n, chi=chi: f"casa-{chi.lower()}",
                                      lambda n, nome=nome: nome, lambda n: "casa-interno.png")
    return out


def disegna_piante(cartella):
    """Le piante nuove (casa e galleria) come PNG per il vault, come quelle delle scuole."""
    for s, nome in ((CASA, "casa-interno.png"), (FIERA, "citta-fiera-galleria.png")):
        sc.draw_floor(s, 1).save(f"{cartella}/{nome}")
        print("salvato", f"{cartella}/{nome}")


if __name__ == "__main__":
    disegna_piante(sys.argv[1])
