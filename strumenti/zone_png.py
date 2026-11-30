"""
Porta nel gioco le mappe PNG del vault: il mondo del gioco è la stessa griglia di caselle dei PNG.

Rilancia gli script che disegnano i PNG (mappa_udine, mappa_parchi, mappa_zone_udine, mappa_gorizia),
ne cattura la griglia, i personaggi, le chest, le case e le zone notturne, e scrive:
  gioco/assets/zone/<mappa>.txt   la zona per il gioco
  gioco/assets/mappe/<mappa>.png  il PNG, da mostrare come mappa nel gioco

Uso (dalla cartella strumenti):  python zone_png.py
Le mappe delle scuole (piani interni) non hanno ancora una griglia: per ora restano fuori.
"""
import math, os, re, shutil, sys, tempfile
from collections import deque

import numpy as np

import mappa_udine as mu
import mappa_gorizia as mg
import mappa_parchi as mp
import mappa_stazione as ms
import mappa_zone_udine as mz
import zone_aperte
import interni
import ritocchi_zone

QUI = os.path.dirname(os.path.abspath(__file__))
GIOCO = os.path.join(QUI, "..", "gioco", "assets")
VAULT_PNG = os.path.join(QUI, "..", "Animix Vault", "attachments")

PASSABILE_NO = {mu.ID[c] for c in ("edificio", "chiesa", "castello", "muro", "acqua")}

# nome del file -> (nome nel gioco, città, posto dell'erba alta, posto del colle, posto urbano di notte)
INFO = {
    "udine-strade": ("Udine: le strade tra le zone", "Udine", "Parchi", "Castello", "Strade"),
    "udine-centro": ("Udine centro", "Udine", "Parchi", "Castello", "Centro"),
    "udine-castello": ("Il Castello di Udine", "Udine", "Castello", "Castello", "Centro"),
    "parco-moretti": ("Parco Moretti", "Udine", "Parchi", "Castello", "Centro"),
    "parco-stazione": ("Stazione di Udine", "Udine", "Parchi", "Castello", "Stazioni"),
    "parco-stadio": ("Stadio Friuli", "Udine", "Parchi", "Castello", "Centro"),
    "pasian-di-prato": ("Pasian di Prato", "Udine", "Pasian di Prato", "Castello", "Case"),
    "citta-fiera": ("Città Fiera", "Udine", "Parchi", "Castello", "Città Fiera"),
    "gorizia": ("Gorizia", "Gorizia", "Parco di Gorizia", "Gorizia", "Gorizia"),
    "gorizia-stazione": ("Gorizia: la stazione", "Gorizia", "Parco di Gorizia", "Gorizia", "Gorizia"),
    "gorizia-centro": ("Gorizia: centro e castello", "Gorizia", "Parco di Gorizia", "Gorizia", "Gorizia"),
    "gorizia-parco-casa": ("Gorizia: parco e casa", "Gorizia", "Parco di Gorizia", "Gorizia", "Gorizia"),
}

zone = {}          # id -> dati della zona
segnalini = []     # tutti i personaggi e le cose, con le coordinate vere (lat, lon)
_ultima = {}


def proiezione():
    return dict(lat1=mu.LAT1, lon0=mu.LON0, kx=mu.KX, ky=mu.KY)


def a_latlon(pr, mx, my):
    return pr["lat1"] - my / pr["ky"], pr["lon0"] + mx / pr["kx"]


# ------------------------------------------------------------------ cattura dai generatori

_disegna = mu.disegna_tile


def disegna_catturando(tiles, P, seed=7):
    _ultima["tiles"] = tiles.copy()
    _ultima["P"] = P
    return _disegna(tiles, P, seed)


mu.disegna_tile = disegna_catturando
_mappa = mg.mappa


def mappa_catturando(data, out, win, tm, P, titolo, sottotitolo, luoghi, gioco, cats, titolo_elenco,
                     erba=(), notte=(), colle=None, uscite=(), riquadri=(), casa=None, case=(), **kw):
    pr = proiezione()
    _mappa(data, out, win, tm, P, titolo, sottotitolo, luoghi, gioco, cats, titolo_elenco,
           erba=erba, notte=notte, colle=colle, uscite=uscite, riquadri=riquadri, casa=casa, case=case, **kw)
    tiles = _ultima["tiles"]
    x0, y0 = win[0], win[1]
    th, tw = tiles.shape
    yy, xx = np.mgrid[0:th, 0:tw]
    cxm, cym = x0 + (xx + .5) * tm, y0 + (yy + .5) * tm
    nm = np.zeros((th, tw), bool)
    for zx, zy, r in notte:
        nm |= (cxm - zx) ** 2 + (cym - zy) ** 2 <= r * r
    nm &= np.isin(tiles, [mu.ID[c] for c in ("piazza", "strada", "sentiero", "viale")])
    registra(out, tiles, nm, pr, x0, y0, tm, P, [f for f in data["feats"] if f["c"] not in kw.get("togli", ())])
    aggiungi_segnalini(out, pr, P / tm, gioco, ([(casa[0], casa[1], 3)] if casa else []) + list(case))


def aggiungi_segnalini(out, pr, k, gioco, tutte):
    """Personaggi, chest e case di una mappa, con le coordinate vere."""
    for (n, mx, my, cat, nome, desc) in gioco:
        segnalini.append(dict(zona=_id(out), cat=cat, nome=nome, desc=desc, ll=a_latlon(pr, mx, my)))
    for hx, hy, torri in tutte:
        segnalini.append(dict(zona=_id(out), cat="casa", nome="casa", desc="", ll=a_latlon(pr, hx, hy), torri=torri,
                              torri_ll=[a_latlon(pr, hx + ox * max(9 * k, 12) / k, hy + oy * max(9 * k, 12) / k)
                                        for ox, oy in ([(0, 1.9)] if torri == 1 else [(-1.9, 1.3), (0, 1.9), (1.9, 1.3)][:torri])]))


mg.mappa = mappa_catturando


def stazione_udine(out):
    """La stazione di Udine ha un suo disegnatore (mappa_stazione.py): restituisce già le caselle del gioco."""
    r = ms.stazione(out)
    pr = proiezione()
    registra(out, r["tiles"], np.zeros(r["tiles"].shape, bool), pr, 0, 0, ms.TM, ms.P, r["feats"])
    aggiungi_segnalini(out, pr, ms.P / ms.TM, r["gioco"], r["case"])


def _id(out):
    return os.path.splitext(os.path.basename(out))[0]


def registra(out, tiles, notte, pr, x0, y0, tm, P, feats=()):
    zid = _id(out)
    zone[zid] = dict(id=zid, tiles=tiles, notte=notte, pr=pr, x0=x0, y0=y0, tm=tm, P=P, png=out, feats=list(feats))


def centro_e_castello(cartella):
    mu.imposta_riquadro(mz.BB_CENTRO)
    import json
    data = json.load(open("dati/udine_centro_osm.json", encoding="utf-8"))
    pr = proiezione()
    out = os.path.join(cartella, "udine-centro.png")
    mu.mappa_centro(data, out)
    t = _ultima["tiles"]
    registra(out, t, mu.zona_mask(t, 0, 0, mu.CENTRO_TM, mu.ZONA_NOTTE_CENTRO, ["piazza", "strada", "sentiero", "viale"]),
             pr, 0, 0, mu.CENTRO_TM, mu.CENTRO_P, data["feats"])
    for (n, lat, lon, cat, nome, desc) in mu.GIOCO_CENTRO:
        segnalini.append(dict(zona="udine-centro", cat=cat, nome=nome, desc=desc, ll=(lat, lon)))
    out = os.path.join(cartella, "udine-castello.png")
    mu.mappa_castello(data, out)
    t = _ultima["tiles"]
    x0, y0 = mu.CASTELLO_WIN[0], mu.CASTELLO_WIN[1]
    registra(out, t, mu.zona_mask(t, x0, y0, mu.CASTELLO_TM, mu.ZONA_NOTTE_CASTELLO,
                                  ["erba_alta", "verde", "bosco", "sentiero", "piazza"]), pr, x0, y0, mu.CASTELLO_TM, mu.CASTELLO_P,
             data["feats"])
    for (n, lat, lon, cat, nome, desc) in mu.GIOCO_CASTELLO:
        segnalini.append(dict(zona="udine-castello", cat=cat, nome=nome, desc=desc, ll=(lat, lon)))


# ------------------------------------------------------------------ geometria

def casella(z, lat, lon):
    pr = z["pr"]
    mx = (lon - pr["lon0"]) * pr["kx"]
    my = (pr["lat1"] - lat) * pr["ky"]
    return (mx - z["x0"]) / z["tm"], (my - z["y0"]) / z["tm"]


def dentro(z, lat, lon, margine=0):
    tx, ty = casella(z, lat, lon)
    th, tw = z["tiles"].shape
    return margine <= tx < tw - margine and margine <= ty < th - margine


def piu_fine(lat, lon, citta):
    """La zona più dettagliata che contiene il punto."""
    c = [z for z in zone.values() if INFO[z["id"]][1] == citta and dentro(z, lat, lon, 2)]
    return min(c, key=lambda z: z["tm"]) if c else None


def a_latlon_array(z, xs, ys):
    """Da caselle (array) a lat/lon."""
    pr = z["pr"]
    mx = z["x0"] + np.asarray(xs) * z["tm"]
    my = z["y0"] + np.asarray(ys) * z["tm"]
    return pr["lat1"] - my / pr["ky"], pr["lon0"] + mx / pr["kx"]


def rotte_tra_location():
    """
    Le strade tra una location e l'altra: i percorsi a piedi sulle strade vere (gli stessi del PNG delle strade),
    più quelli verso il Castello, le scuole e lo stadio. In lat/lon, divisi per città.
    """
    import json
    mu.imposta_riquadro(mz.BB_STRADE)
    pr = proiezione()
    d = json.load(open("dati/udine_strade_osm.json", encoding="utf-8"))
    P = lambda bb, x, y: mu.ll(*mz.latlon(bb, x, y))
    Q = lambda lat, lon: mu.ll(lat, lon)
    fiera_bus = P(mz.BB_FIERA, 722, 832)
    stadio = P(mz.BB_STADIO, 447, 622)
    liberta = Q(46.06345, 13.23560)
    castello = Q(46.06441, 13.23607)
    pasian_bus = P(mz.BB_PASIAN, 608, 471)
    stazione = P(mz.BB_STAZIONE, *ms.FERMATA)
    silvy = P(mz.BB_STAZIONE, *ms.CASA_SILVY)
    moretti_bus = P(mz.BB_MORETTI, 527, 309)
    malignani, zanon, copernico = Q(46.06841, 13.22056), Q(46.06719, 13.22392), Q(46.07090, 13.24264)
    g = mz.grafo(d["feats"])

    def strada(a, b):
        try:
            return mz.percorso(g, a, b)
        except KeyError:          # i due punti non sono collegati nel grafo delle strade
            print("  nessuna strada tra", a, b)
            return []

    r_fiera = strada(fiera_bus, liberta)
    vicino_stadio = min(r_fiera, key=lambda p: math.dist(p, stadio))
    rotte_m = [r_fiera, strada(pasian_bus, liberta), strada(liberta, stazione), strada(stazione, moretti_bus),
               strada(stazione, silvy), strada(liberta, zanon), strada(zanon, malignani), strada(liberta, copernico),
               strada(vicino_stadio, stadio)]
    udine = [[a_latlon(pr, x, y) for x, y in r] for r in rotte_m if r]
    return {"Udine": udine}


def ancore_gorizia():
    """A Gorizia non ci sono percorsi già fatti: si collegano stazione, parco, centro e casa per le vie."""
    mu.imposta_riquadro(mg.BBOX)
    pr = proiezione()
    punti = [mg.STAZIONE, mg.RIMEMBRANZA, mg.PIAZZA_VITTORIA, mg.CASA, mg.CORSO_MEZZO]
    return {"gorizia": [a_latlon(pr, x, y) for x, y in punti],
            # a Udine centro: la salita al Castello e Piazza Libertà
            "udine-centro": [(46.06441, 13.23607), (46.06345, 13.23560)]}


def libera_vicina(z, tx, ty, occupate):
    """La casella calpestabile e libera più vicina."""
    th, tw = z["tiles"].shape
    tx, ty = min(max(int(tx), 1), tw - 2), min(max(int(ty), 1), th - 2)
    q, visti = deque([(tx, ty)]), {(tx, ty)}
    while q:
        x, y = q.popleft()
        if z["tiles"][y, x] not in PASSABILE_NO and (x, y) not in occupate:
            return x, y
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, y + dy)
            if 1 <= n[0] < tw - 1 and 1 <= n[1] < th - 1 and n not in visti:
                visti.add(n); q.append(n)
    return tx, ty


# ------------------------------------------------------------------ dai segnalini alle cose del gioco

PALESTRE = [("Collezionista", "cittafiera"), ("Ettore", "stadio"), ("Erika", "piscina"), ("Angelo", "castello"),
            ("Volt", "malignani"), ("Gigi", "zanon"), ("Stella", "copernico"), ("Vesna", "gorizia_centro"),
            ("Mirko", "parco_gorizia"), ("Palestra del parco", "parco_gorizia")]
SERVIZI = [("Bepi", "NEGOZIO", "bepi"), ("Mirela", "NEGOZIO", "mirela"), ("Zorzi", "NEGOZIO", "zorzi"),
           ("Sandra", "NEGOZIO", "sandra"), ("Catine", "NEGOZIO", "catine"), ("Ines", "NEGOZIO", "ines"),
           ("Nini", "TRENO", "nini")]
# le porte degli edifici con l'interno (vedi interni.py): dove sta la porta fuori e come si chiama
PORTE = {
    "copernico": (lambda: interni.SCUOLE["copernico"]["porta"], "Scuola Copernico", "Si entra nella scuola."),
    "zanon": (lambda: interni.SCUOLE["zanon"]["porta"], "Scuola Zanon", "Si entra nella scuola."),
    "malignani": (lambda: interni.SCUOLE["malignani"]["porta"], "Scuola Malignani", "Si entra nella scuola."),
    "galleria": (lambda: mz.latlon(mz.BB_FIERA, 716, 784), "Centro commerciale",
                 "Si entra nella galleria di Città Fiera."),
}

GENTE = [("Nonno Pieri", "pieri"), ("edicolante", "edicola"), ("postino", "postino"), ("tifoso", "tifoso"),
         ("Angelo", "angelo")]


def allenatore(nome, desc):
    """Specie e livelli dalla descrizione: '... Cane randagio, Gazza, Lepre. Lv 18-22'."""
    m = re.search(r"([^.]*)\.\s*Lv\s*(\d+)\s*-\s*(\d+)", desc)
    if not m:
        return None
    specie = [s.strip() for s in m.group(1).split(",") if s.strip()]
    return ",".join(specie), f"{m.group(2)}-{m.group(3)}"


def cosa_da(s):
    """(GENERE, id, extra) per il gioco, o None per i segnalini da saltare."""
    nome, cat, desc = s["nome"], s["cat"], s["desc"]
    if "Vedi la mappa" in desc or cat == "luogo":
        return None
    if cat == "boss":
        for k, pid in PALESTRE:
            if k in nome:
                return "PALESTRA", pid, ""
        return None
    if cat == "servizio":
        for k, gen, sid in SERVIZI:
            if k in nome:
                return gen, sid, ""
        return "PERSONA", "info", ""
    if cat == "allenatore":
        aid = nome.split(",")[0].strip().lower()
        a = allenatore(nome, desc)
        return "ALLENATORE", aid, f"{a[0]};{a[1]}" if a else ""
    if cat == "fermata":
        return "FERMATA", "bus", ""
    if cat == "chest":
        taglia = "GRANDE" if "grande" in nome.lower() else "MEDIA" if "media" in nome.lower() else "PICCOLA"
        return "CHEST", "chest", taglia
    if cat == "gente":
        if nome.startswith("Casa di"):
            return None          # le case vengono dalle liste delle case, con le torri
        for k, gid in GENTE:
            if k in nome:
                return "PERSONA", gid, ""
        return "PERSONA", "info", ""
    return None


def main():
    cartella = tempfile.mkdtemp(prefix="animix_mappe_")
    os.chdir(QUI)
    centro_e_castello(cartella)
    mp.stadio(os.path.join(cartella, "parco-stadio.png"))
    mp.moretti(os.path.join(cartella, "parco-moretti.png"))
    stazione_udine(os.path.join(cartella, "parco-stazione.png"))
    mz.pasian(os.path.join(cartella, "pasian-di-prato.png"))
    mz.fiera(os.path.join(cartella, "citta-fiera.png"))
    mz.strade(os.path.join(cartella, "udine-strade.png"))
    import json
    mu.imposta_riquadro(mg.BBOX)
    data = json.load(open("dati/gorizia_osm.json", encoding="utf-8"))
    mg.panoramica(data, os.path.join(cartella, "gorizia.png"))
    mg.stazione(data, os.path.join(cartella, "gorizia-stazione.png"))
    mg.centro(data, os.path.join(cartella, "gorizia-centro.png"))
    mg.parco(data, os.path.join(cartella, "gorizia-parco-casa.png"))
    dentro = interni.tutti()
    interni.disegna_piante(cartella)
    citta_dentro = lambda k: "Gorizia" if k == "casa:Blaze" else "Udine"

    # ogni segnalino va nella zona più dettagliata che lo contiene; i doppioni restano una volta sola
    cose = {zid: [] for zid in zone}
    occupate = {zid: set() for zid in zone}
    visti = []
    contatori = {}
    # le cose che stanno dentro gli edifici vincono: le loro copie fuori (per esempio le palestre delle scuole
    # sulla mappa delle strade) si saltano
    for k, piani in dentro.items():
        for zi in piani:
            for c in zi["cose"]:
                if c[0] in ("PALESTRA", "NEGOZIO", "TRENO", "ALLENATORE"):
                    visti.append(((c[0], c[1], citta_dentro(k)), (0.0, 0.0)))
    for s in sorted(segnalini, key=lambda s: zone[s["zona"]]["tm"]):
        citta = INFO[s["zona"]][1]
        lat, lon = s["ll"]
        z = piu_fine(lat, lon, citta) or zone[s["zona"]]
        if s["cat"] == "casa":
            chiave = ("casa", round(lat, 3), round(lon, 3))
            if any(v[0] == "casa" and math.dist(v[1:], (lat * 1000, lon * 1000)) < 1.2 for v in visti):
                continue
            visti.append(("casa", lat * 1000, lon * 1000))
            gioc = [g for g, zz in (("Endy", "parco-moretti"), ("Xenom", "parco-moretti"), ("Silvy", "parco-stazione"),
                                     ("Roma", "pasian-di-prato"), ("Blaze", "gorizia-parco-casa"))]
            # di chi è la casa: il segnalino "Casa di ..." più vicino
            vicini = [t for t in segnalini if t["nome"].startswith("Casa di")]
            nome = min(vicini, key=lambda t: math.dist(t["ll"], (lat, lon)))["nome"].removeprefix("Casa di ").split(",")[0].strip()
            tx, ty = libera_vicina(z, *casella(z, lat, lon), occupate[z["id"]])
            occupate[z["id"]].add((tx, ty))
            cose[z["id"]].append(("CASA", nome, tx, ty, "", f"Casa di {nome}", ""))
            proprietari = [nome] if s["torri"] == 1 else ["Blaze", "Maren", "Shay"]
            for chi, (la, lo) in zip(proprietari, s["torri_ll"]):
                gx, gy = libera_vicina(z, *casella(z, la, lo), occupate[z["id"]])
                occupate[z["id"]].add((gx, gy))
                cose[z["id"]].append(("PALESTRA", f"casa_{chi}", gx, gy, "", f"Palestra di {chi}", ""))
            continue
        c = cosa_da(s)
        if c is None:
            continue
        genere, cid, extra = c
        unico = genere in ("PALESTRA", "NEGOZIO", "TRENO", "ALLENATORE") or (genere == "PERSONA" and cid in ("pieri", "angelo"))
        chiave = (genere, cid if unico else s["nome"], citta)
        doppio = [v for v in visti if v[0] == chiave]
        if unico and doppio:
            continue
        if not unico and any(math.dist(v[1], (lat * 1000, lon * 1000)) < 0.1 for v in doppio):
            continue
        visti.append((chiave, (lat * 1000, lon * 1000)))
        if genere in ("CHEST", "FERMATA", "PERSONA") and cid in ("chest", "bus", "info", "postino", "tifoso"):
            contatori[z["id"]] = contatori.get(z["id"], 0) + 1
            cid = f"{cid}_{z['id']}_{contatori[z['id']]}"
        if genere == "NEGOZIO" and cid == "zorzi" and citta == "Gorizia":
            cid = "zorzi_go"
        if genere == "TRENO" and citta == "Gorizia":
            cid = "nini_go"
        if genere == "PERSONA" and cid.startswith("edicola") and citta == "Gorizia":
            cid = "edicola_go"
        tx, ty = libera_vicina(z, *casella(z, lat, lon), occupate[z["id"]])
        occupate[z["id"]].add((tx, ty))
        cose[z["id"]].append((genere, cid, tx, ty, extra, s["nome"], s["desc"]))
        if genere == "PALESTRA" and cid == "copernico":   # Ines, la bibliotecaria, sta al Copernico
            ix, iy = libera_vicina(z, tx + 2, ty, occupate[z["id"]])
            occupate[z["id"]].add((ix, iy))
            cose[z["id"]].append(("NEGOZIO", "ines", ix, iy, "", "Ines, bibliotecaria", "Nella biblioteca del Copernico."))

    # le porte: da fuori si entra negli edifici; da dentro si torna fuori davanti alla porta
    def collega(k, z, tx, ty, nome, desc):
        terra = next(zi for zi in dentro[k] if zi["terra"])
        u = terra["uscita_porta"]
        occupate[z["id"]].add((tx, ty))
        cose[z["id"]].append(("PORTA", f"porta_{terra['id']}", tx, ty, f"{terra['id']};{u[2]};{u[3]}", nome, desc))
        u[4] = f"{z['id']};{tx};{ty}"
        terra["uscita"] = u[4]
    for k, (dove, nome, desc) in PORTE.items():
        lat, lon = dove()
        z = piu_fine(lat, lon, "Udine")
        collega(k, z, *libera_vicina(z, *casella(z, lat, lon), occupate[z["id"]]), nome, desc)
    for zid in list(cose):
        for c in list(cose[zid]):
            if c[0] == "CASA" and f"casa:{c[1]}" in dentro:
                z = zone[zid]
                tx, ty = libera_vicina(z, c[2] + 1, c[3], occupate[zid])
                collega(f"casa:{c[1]}", z, tx, ty, "Casa di Blaze, Maren e Shay" if c[1] == "Blaze" else f"Casa di {c[1]}",
                        "Si entra in casa.")

    # le parti esplorabili: le cose, l'erba vicina e le strade tra le location
    print("parti esplorabili:")
    rotte, extra = rotte_tra_location(), ancore_gorizia()
    zone_aperte.calcola(zone, cose, rotte, extra, casella, a_latlon_array, lambda zid: INFO[zid][1])
    # i ritocchi a mano: in ogni zona resta aperto solo quello che serve (vedi ritocchi_zone.py)
    for zid, regole in ritocchi_zone.RITOCCHI.items():
        if zid not in zone:
            continue
        z = zone[zid]
        punti = [tuple(int(v) for v in casella(z, la, lo)) for la, lo in extra.get(zid, [])]
        a, b = zone_aperte.ritocca(z, regole, cose[zid], punti, rotte.get(INFO[zid][1], []), casella)
        print(f"  {zid}: ritocchi a mano, caselle aperte da {a} a {b}")

    # scrittura
    os.makedirs(os.path.join(GIOCO, "zone"), exist_ok=True)
    os.makedirs(os.path.join(GIOCO, "mappe"), exist_ok=True)
    for zid, z in zone.items():
        nome, citta, erba, colle, urbano = INFO[zid]
        th, tw = z["tiles"].shape
        pr = z["pr"]
        testa = [f"id={zid}", f"nome={nome}", f"citta={citta}", f"tm={z['tm']}", f"largo={tw}", f"alto={th}",
                 f"geo={pr['lat1']!r},{pr['lon0']!r},{pr['kx']!r},{pr['ky']!r},{z['x0']!r},{z['y0']!r}",
                 f"png={zid}.png", f"pngP={z['P']}", "pngOx=20", "pngOy=84",
                 f"erba={erba}", f"colle={colle}", f"urbano={urbano}"]
        scrivi(zid, testa, z["tiles"], z["notte"], z["aperta"], cose[zid])
        # la mappa del gioco è il PNG del vault; se manca, quello appena disegnato
        dal_vault = os.path.join(VAULT_PNG, f"{zid}.png")
        shutil.copyfile(dal_vault if os.path.exists(dal_vault) else z["png"], os.path.join(GIOCO, "mappe", f"{zid}.png"))
        print(f"{zid}: {tw}x{th} tile da {z['tm']} m, {len(cose[zid])} cose")
    # gli interni: una zona per ogni piano, senza posizione vera (si entra e si esce dalle porte)
    geo_finta = "0.0,0.0,1.0,1.0,0,0"
    elenco = list(zone.keys())
    for k, piani in dentro.items():
        for zi in piani:
            th, tw = zi["tiles"].shape
            testa = [f"id={zi['id']}", f"nome={zi['nome']}", f"citta={citta_dentro(k)}", f"tm={interni.TM}",
                     f"largo={tw}", f"alto={th}", f"geo={geo_finta}", f"png={zi['png']}",
                     f"pngP={interni.sc.T // interni.S}", f"pngOx={interni.sc.OX - interni.sc.T // (2 * interni.S)}",
                     f"pngOy={interni.sc.OY - interni.sc.T // (2 * interni.S)}", "erba=Parchi", "colle=Castello",
                     "urbano=Centro", "interno=1", f"uscita={zi.get('uscita', '')}"]
            scrivi(zi["id"], testa, zi["tiles"], np.zeros(zi["tiles"].shape, bool), zi["aperta"],
                   [tuple(c) for c in zi["cose"]], zi["stanze"])
            dal_vault = os.path.join(VAULT_PNG, zi["png"])
            shutil.copyfile(dal_vault if os.path.exists(dal_vault) else os.path.join(cartella, zi["png"]),
                            os.path.join(GIOCO, "mappe", zi["png"]))
            elenco.append(zi["id"])
            print(f"{zi['id']}: {tw}x{th} caselle da {interni.TM} m, {len(zi['cose'])} cose (interno)")
    with open(os.path.join(GIOCO, "zone", "elenco.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(elenco) + "\n")
    shutil.rmtree(cartella, ignore_errors=True)


def scrivi(zid, testa, tiles, notte, aperta, cose_zona, stanze=()):
    """Scrive gioco/assets/zone/<zid>.txt: l'intestazione, la griglia, le caselle aperte, le cose e (negli interni)
    le stanze, una per riga: tipo|x0|z0|x1|z1|nome, con il pavimento della stanza in caselle (bordi compresi)."""
    lettere = "abcdefghijklmnopqrstuvwxyz"
    righe = list(testa) + ["griglia"]
    th, tw = tiles.shape
    z = dict(tiles=tiles, notte=notte, aperta=aperta)
    for y in range(th):
        riga = []
        x = 0
        while x < tw:
            c = lettere[z["tiles"][y, x]]
            if z["notte"][y, x]:
                c = c.upper()
            n = 1
            while x + n < tw and lettere[z["tiles"][y, x + n]].__eq__(c.lower()) and bool(z["notte"][y, x + n]) == c.isupper():
                n += 1
            riga.append((str(n) if n > 1 else "") + c)
            x += n
        righe.append("".join(riga))
    # le caselle aperte (#) e chiuse (.), a gruppi come la griglia
    righe.append("aperte")
    for y in range(th):
        riga = []
        x = 0
        while x < tw:
            v = bool(z["aperta"][y, x])
            n = 1
            while x + n < tw and bool(z["aperta"][y, x + n]) == v:
                n += 1
            riga.append((str(n) if n > 1 else "") + ("#" if v else "."))
            x += n
        righe.append("".join(riga))
    righe.append("cose")
    for (genere, cid, x, y, extra, nomec, desc) in cose_zona:
        righe.append("|".join([genere, cid, str(x), str(y), extra, nomec.replace("|", "/"), desc.replace("|", "/").replace("\n", " ")]))
    if stanze:
        righe.append("stanze")
        for tipo, x0, z0, x1, z1, nome in stanze:
            righe.append("|".join([tipo, str(int(x0)), str(int(z0)), str(int(x1)), str(int(z1)), nome.replace("|", "/")]))
    with open(os.path.join(GIOCO, "zone", f"{zid}.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(righe) + "\n")


if __name__ == "__main__":
    main()
