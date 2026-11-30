"""
Le parti esplorabili delle zone: si tiene aperto solo quello che serve, così le mappe non sono dispersive.

Per ogni zona resta aperto:
- un'area di circa 45 metri attorno a ogni cosa del gioco (palestre, negozi, case, allenatori, chest, fermate);
- i parchi interi che toccano la parte aperta (per esempio tutto Parco Moretti, con i suoi vialetti);
- le strade tra una location e l'altra (i percorsi a piedi sulle strade vere, gli stessi del PNG delle strade);
- le vie vicine che si ricollegano alla parte aperta da tutti e due i lati: fanno un giro, non finiscono nel nulla;
- le strade che collegano tra loro le cose aperte (doppie, quando c'è un secondo giro non troppo lungo);
- i punti dove si entra da una mappa più grande.
Niente vicoli ciechi: le punte strette senza niente in fondo si tolgono.
Il resto si chiude: nel gioco si vede più scuro, con una staccionata al bordo.
"""
import heapq
import math
from collections import deque

import numpy as np

import mappa_udine as mu

NO = np.array([mu.ID[c] for c in ("edificio", "chiesa", "castello", "muro", "acqua")])
STRADE = np.array([mu.ID[c] for c in ("strada", "viale", "piazza", "sentiero", "scale", "parcheggio", "cortile", "binari")])
ERBA = mu.ID["erba_alta"]


def larghezza_strada(tm):
    """Mezza larghezza dei corridoi, in caselle: circa 10-15 metri in tutto."""
    return 1 if tm >= 5 else 2


def raggio_cosa(tm):
    """Circa 45 metri attorno a ogni cosa (sulla mappa delle strade un po' meno)."""
    return {10: 3, 5: 9, 3: 15}.get(int(tm), 22)


PARCO = np.array([mu.ID[c] for c in ("verde", "erba_alta", "bosco", "campo")])
VIALETTI = np.array([mu.ID[c] for c in ("sentiero", "scale")])


VIE = np.array([mu.ID[c] for c in ("strada", "viale", "sentiero", "scale", "piazza")])
LINEE_VIE = {"strada", "viale", "sentiero", "scale", "piazza"}


class Tratto:
    """Un tratto di via da un incrocio all'altro (o fino alla fine della via)."""
    def __init__(self, a, b, celle, centro, lung):
        self.a, self.b = a, b              # i due capi (nodi del grafo)
        self.celle = celle                 # caselle della via (indici piatti)
        self.centro = centro               # caselle della linea centrale
        self.lung = lung                   # lunghezza in caselle


def tratti(z, cammina):
    """
    I tratti di via della zona, dalle linee delle strade di OpenStreetMap: ogni tratto va da un incrocio
    al successivo. Restituisce (tratti, posizione dei nodi in caselle).
    """
    from collections import defaultdict
    tiles = z["tiles"]
    h, w = tiles.shape
    x0, y0, tm = z["x0"], z["y0"], z["tm"]
    vicini = defaultdict(list)
    for f in z.get("feats", []):
        if f["k"] != "line" or f["c"] not in LINEE_VIE:
            continue
        pts = [(round(px, 2), round(py, 2)) for px, py in f["p"]]
        for a, b in zip(pts, pts[1:]):
            if a != b:
                vicini[a].append((b, f["w"]))
                vicini[b].append((a, f["w"]))
    grado = {n: len(v) for n, v in vicini.items()}
    visti = set()
    via = np.isin(tiles, VIE) & cammina
    out = []
    for n in vicini:
        if grado[n] == 2:
            continue
        for m, larg in vicini[n]:
            chiave = (min(n, m), max(n, m))
            if chiave in visti:
                continue
            visti.add(chiave)
            strada = [n, m]
            prima, ora = n, m
            while grado.get(ora, 0) == 2:
                dopo = [(q, wq) for q, wq in vicini[ora] if q != prima]
                if not dopo:
                    break
                q, wq = dopo[0]
                k2 = (min(ora, q), max(ora, q))
                if k2 in visti:
                    break
                visti.add(k2)
                strada.append(q)
                larg = max(larg, wq)
                prima, ora = ora, q
            # in caselle
            pts = [((px - x0) / tm, (py - y0) / tm) for px, py in strada]
            r = max(0, int(round(larg / tm / 2 - 0.25)))
            celle, centro = set(), set()
            lung = 0.0
            for (ax, ay), (bx, by) in zip(pts, pts[1:]):
                d = math.dist((ax, ay), (bx, by))
                lung += d
                for k in range(int(d * 2) + 1):
                    t = k / max(1, int(d * 2))
                    x, y = int(ax + (bx - ax) * t), int(ay + (by - ay) * t)
                    if 0 <= x < w and 0 <= y < h:
                        if via[y, x]:
                            centro.add(y * w + x)
                        for dy in range(-r, r + 1):
                            for dx in range(-r, r + 1):
                                xx, yy = x + dx, y + dy
                                if dx * dx + dy * dy <= r * r + r and 0 <= xx < w and 0 <= yy < h and via[yy, xx]:
                                    celle.add(yy * w + xx)
            if celle:
                out.append(Tratto(strada[0], strada[-1], np.array(sorted(celle)), np.array(sorted(centro)), lung))
    pos = {n: ((n[0] - x0) / tm, (n[1] - y0) / tm) for n in vicini}
    return out, pos


class Vie:
    """Decide quali tratti di via aprire: interi, o niente."""
    def __init__(self, lista, pos, w, h, tm):
        from collections import defaultdict
        self.lista, self.pos, self.w, self.h = lista, pos, w, h
        self.lmax = 80 / tm                   # catene di vie fino a circa 80 metri
        self.aperti = set()
        self.nodi = defaultdict(list)
        for i, t in enumerate(lista):
            self.nodi[t.a].append(i)
            self.nodi[t.b].append(i)

    def dentro(self, aperta_flat, nodo):
        x, y = self.pos[nodo]
        xi, yi = int(x), int(y)
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                xx, yy = xi + dx, yi + dy
                if 0 <= xx < self.w and 0 <= yy < self.h and aperta_flat[yy * self.w + xx]:
                    return True
        return False

    def dentro_senza(self, af, nodo, proprie):
        """Il capo di un tratto tocca qualcosa di aperto che non è il tratto stesso?"""
        x, y = self.pos[nodo]
        xi, yi = int(x), int(y)
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                xx, yy = xi + dx, yi + dy
                if 0 <= xx < self.w and 0 <= yy < self.h:
                    k = yy * self.w + xx
                    if af[k] and k not in proprie:
                        return True
        return False

    def togli_ciechi(self, af, protetti):
        """I tratti aperti che finiscono nel nulla (un capo non tocca niente di aperto) si chiudono, finché ce ne sono."""
        tolti = 0
        cambiato = True
        while cambiato:
            cambiato = False
            for i in list(self.aperti):
                if i in protetti:
                    continue
                t = self.lista[i]
                proprie = set(t.celle.tolist())
                if self.dentro_senza(af, t.a, proprie) and self.dentro_senza(af, t.b, proprie):
                    continue
                af[t.celle] = False
                self.aperti.discard(i)
                for n in (t.a, t.b):
                    for j in self.nodi[n]:
                        if j in self.aperti:
                            af[self.lista[j].celle] = True
                tolti += 1
                cambiato = True
        return tolti

    def apri(self, aperta_flat, i):
        self.aperti.add(i)
        aperta_flat[self.lista[i].celle] = True

    def due_capi(self, af):
        """Si apre ogni tratto che ha tutti e due i capi nella parte aperta (quella di adesso: niente reazioni a catena)."""
        base = af.copy()
        for i, t in enumerate(self.lista):
            if i not in self.aperti and self.dentro(base, t.a) and self.dentro(base, t.b):
                self.apri(af, i)

    def catene(self, af):
        """
        Un tratto con un capo solo nella parte aperta: se con altri tratti corti si arriva di nuovo nella parte aperta,
        si apre tutta la catena (la via va da parte a parte). Altrimenti resta chiuso.
        """
        base = af.copy()           # si collegano solo le parti aperte di adesso, non le vie appena aperte
        for i, t in enumerate(self.lista):
            if i in self.aperti:
                continue
            da, db = self.dentro(base, t.a), self.dentro(base, t.b)
            if da == db:
                continue
            fuori = t.b if da else t.a
            dist, prec, coda, arrivo = {fuori: t.lung}, {fuori: None}, [(t.lung, fuori)], None
            while coda:
                d, n = heapq.heappop(coda)
                if d > dist[n]:
                    continue
                if n != fuori and self.dentro(base, n):
                    arrivo = n
                    break
                for j in self.nodi[n]:
                    if j == i or j in self.aperti:
                        continue
                    tj = self.lista[j]
                    m = tj.b if tj.a == n else tj.a
                    nd = d + tj.lung
                    if nd <= self.lmax and nd < dist.get(m, 1e18):
                        dist[m] = nd
                        prec[m] = (n, j)
                        heapq.heappush(coda, (nd, m))
            if arrivo is not None:
                self.apri(af, i)
                n = arrivo
                while prec[n] is not None:
                    n, j = prec[n]
                    self.apri(af, j)


def ripara_diagonali(aperta, tiles, cammina, bloccato):
    """
    Due caselle aperte che si toccano solo per lo spigolo non si possono attraversare nel gioco:
    si apre la casella d'angolo (se serve diventa via), così le vie strette in diagonale restano percorribili.
    """
    h, w = aperta.shape
    for dy, dx in ((1, 1), (1, -1)):
        ys, xs = np.nonzero(aperta)
        for y, x in zip(ys.tolist(), xs.tolist()):
            y2, x2 = y + dy, x + dx
            if not (0 <= y2 < h and 0 <= x2 < w) or not aperta[y2, x2] or aperta[y, x2] or aperta[y2, x]:
                continue
            gomiti = [(e1, e2) for e1, e2 in ((y, x2), (y2, x)) if not bloccato[e1, e2]]
            if not gomiti:
                continue
            fatto = False
            for ey, ex in gomiti:
                if cammina[ey, ex]:
                    aperta[ey, ex] = True
                    fatto = True
                    break
            if not fatto:
                ey, ex = gomiti[0]
                tiles[ey, ex] = tiles[y, x] if tiles[y, x] in VIE else mu.ID["strada"]
                cammina[ey, ex] = True
                aperta[ey, ex] = True


def vicini_aperti(aperta):
    """Quanti dei 4 vicini di ogni casella sono aperti."""
    n = np.zeros(aperta.shape, np.int8)
    n[1:] += aperta[:-1]; n[:-1] += aperta[1:]; n[:, 1:] += aperta[:, :-1]; n[:, :-1] += aperta[:, 1:]
    return n


def disco(mask, x, y, r, lecito=None):
    h, w = mask.shape
    xi, yi = int(x), int(y)
    for dy in range(-r, r + 1):
        for dx in range(-r, r + 1):
            if dx * dx + dy * dy <= r * r + r:
                tx, ty = xi + dx, yi + dy
                if 0 <= tx < w and 0 <= ty < h and (lecito is None or lecito[ty, tx]):
                    mask[ty, tx] = True


def linea(mask, z, punti_ll, r, lecito, casella):
    """Segna un percorso (lista di lat/lon) nella zona, largo 2r+1 caselle."""
    pts = [casella(z, la, lo) for la, lo in punti_ll]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(1, int(math.dist((x0, y0), (x1, y1)) * 2))
        for k in range(n + 1):
            x = x0 + (x1 - x0) * k / n
            y = y0 + (y1 - y0) * k / n
            if -r <= x < mask.shape[1] + r and -r <= y < mask.shape[0] + r:
                disco(mask, x, y, r, lecito)


def dilata(mask, passi):
    m = mask.copy()
    for _ in range(passi):
        n = m.copy()
        n[1:] |= m[:-1]; n[:-1] |= m[1:]; n[:, 1:] |= m[:, :-1]; n[:, :-1] |= m[:, 1:]
        m = n
    return m


def componenti(mask):
    """Etichetta le parti collegate (4 vicini) di una maschera. 0 = fuori.
    Lavora a strisce orizzontali (una riga di caselle di fila) e le unisce riga per riga: è molto più veloce
    che visitare le caselle una alla volta."""
    h, w = mask.shape
    d = np.diff(np.pad(mask.astype(np.int8), ((0, 0), (1, 1))), axis=1)
    ys, xa = np.nonzero(d == 1)          # inizio di ogni striscia
    _, xb = np.nonzero(d == -1)          # fine (esclusa), nello stesso ordine
    n = len(xa)
    padre = list(range(n))

    def radice(i):
        while padre[i] != i:
            padre[i] = padre[padre[i]]
            i = padre[i]
        return i

    inizio_riga = np.searchsorted(ys, np.arange(h + 1)).tolist()
    xa_l, xb_l = xa.tolist(), xb.tolist()
    for y in range(1, h):
        i, fi = inizio_riga[y - 1], inizio_riga[y]
        j, fj = inizio_riga[y], inizio_riga[y + 1]
        while i < fi and j < fj:
            if xa_l[i] < xb_l[j] and xa_l[j] < xb_l[i]:
                ri, rj = radice(i), radice(j)
                if ri != rj:
                    padre[rj] = ri
            if xb_l[i] < xb_l[j]:
                i += 1
            else:
                j += 1
    numeri = {}
    etichetta = np.empty(n, np.int32)
    for i in range(n):
        etichetta[i] = numeri.setdefault(radice(i), len(numeri) + 1)
    etichette = np.zeros((h, w), dtype=np.int32)
    for i, (y, a, b) in enumerate(zip(ys.tolist(), xa_l, xb_l)):
        etichette[y, a:b] = etichetta[i]
    return etichette, len(numeri)


def strada_piu_corta(cammina, costo, da_mask, verso_mask):
    """Dijkstra da tutte le caselle di da_mask fino alla prima di verso_mask. Restituisce le caselle del percorso."""
    h, w = cammina.shape
    dist = np.full(h * w, np.inf)
    prima = np.full(h * w, -1, dtype=np.int64)
    coda = []
    for i in np.flatnonzero(da_mask):
        dist[i] = 0
        coda.append((0.0, int(i)))
    heapq.heapify(coda)
    cam = cammina.ravel()
    cos = costo.ravel()
    verso = verso_mask.ravel()
    fine = -1
    while coda:
        d, i = heapq.heappop(coda)
        if d > dist[i]:
            continue
        if verso[i]:
            fine = i
            break
        y, x = divmod(i, w)
        for ny, nx in ((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)):
            if 0 <= ny < h and 0 <= nx < w:
                j = ny * w + nx
                if not cam[j]:
                    continue
                nd = d + cos[j]
                if nd < dist[j]:
                    dist[j] = nd
                    prima[j] = i
                    heapq.heappush(coda, (nd, j))
    if fine < 0:
        return []
    out = []
    i = fine
    while i >= 0 and dist[i] > 0:
        out.append(divmod(i, w))
        i = prima[i]
    return out


def calcola(zone, cose, rotte, ancore_extra, casella, a_latlon_casella, citta_di):
    """
    zone: id -> dati (tiles, tm, ...); cose: id -> lista di (genere, id, x, y, ...);
    rotte: lista di percorsi in lat/lon; ancore_extra: id zona -> lista di lat/lon da collegare.
    casella(z, lat, lon) -> (x, y); a_latlon_casella(z, xs, ys) -> (lats, lons) per array.
    Scrive z["aperta"] (maschera di caselle esplorabili) e z["entrate"].
    """
    for z in sorted(zone.values(), key=lambda z: -z["tm"]):
        tiles = z["tiles"]
        h, w = tiles.shape
        tm = z["tm"]
        cammina = ~np.isin(tiles, NO)
        costo = np.where(np.isin(tiles, STRADE), 1.0, 2.5)
        aperta = np.zeros((h, w), bool)
        r = larghezza_strada(tm)
        R = raggio_cosa(tm)
        ancore = []

        # le strade tra le location: la riga centrale passa sempre, anche dove la mappa ha disegnato
        # l'acqua o un muro sopra la strada (i ponti sui canali e sulle rogge)
        ponti = np.zeros((h, w), bool)
        for rotta in rotte.get(citta_di(z["id"]), []):
            linea(ponti, z, rotta, 0, None, casella)
        forzati = ponti & ~cammina
        tiles[forzati] = mu.ID["strada"]
        cammina |= forzati
        costo = np.where(np.isin(tiles, STRADE), 1.0, 2.5)
        aperta |= ponti
        for rotta in rotte.get(citta_di(z["id"]), []):
            linea(aperta, z, rotta, r, cammina, casella)
        for c in cose[z["id"]]:
            x, y = c[2], c[3]
            disco(aperta, x, y, R, cammina)
            ancore.append((x, y))
        for la, lo in ancore_extra.get(z["id"], []):
            x, y = casella(z, la, lo)
            if 0 <= x < w and 0 <= y < h:
                disco(aperta, x, y, R, cammina)
                ancore.append((int(x), int(y)))

        # entrate: dove una zona più grande (già calcolata) è aperta proprio al bordo di questa
        entrate = []
        for c in zone.values():
            if c is z or c["tm"] <= tm or "aperta" not in c or citta_di(c["id"]) != citta_di(z["id"]):
                continue
            cy, cx = np.nonzero(c["aperta"])
            if len(cx) == 0:
                continue
            lats, lons = a_latlon_casella(c, cx + 0.5, cy + 0.5)
            for la, lo in zip(lats, lons):
                x, y = casella(z, la, lo)
                bordo = min(x, y, w - 1 - x, h - 1 - y)
                if 2 <= bordo <= 2 + 2.5 * c["tm"] / tm:
                    entrate.append((int(x), int(y)))
                    disco(aperta, x, y, max(r, int(c["tm"] / tm)), cammina)
        z["entrate"] = entrate
        ancore += entrate

        if tm < 10:
            # i parchi interi che toccano la parte aperta, con i vialetti
            verde = np.isin(tiles, PARCO)
            parco = (verde | (np.isin(tiles, VIALETTI) & dilata(verde, 2))) & cammina
            et, n = componenti(parco)
            massimo = 130000 / (tm * tm)               # circa 13 ettari: un parco grande, non la campagna intera
            vicino_aperto = dilata(aperta, int(60 / tm))
            for k in np.unique(et[aperta & parco]):
                if k == 0:
                    continue
                pezzo = et == k
                aperta |= pezzo if pezzo.sum() <= massimo else (pezzo & vicino_aperto)
            # l'erba alta vicina, per gli animali
            aperta |= dilata(aperta, int(40 / tm)) & (tiles == ERBA) & cammina
            # le vie, un tratto intero alla volta (da incrocio a incrocio): o aperto da parte a parte, o tolto.
            # Restano interi i percorsi tra le location, le entrate e i tratti dove c'è una cosa del gioco.
            lista, pos = tratti(z, cammina)
            corridoio = np.zeros((h, w), bool)
            for rotta in rotte.get(citta_di(z["id"]), []):
                linea(corridoio, z, rotta, r, cammina, casella)
            tutte = np.zeros(h * w, bool)
            for t in lista:
                tutte[t.celle] = True
            tutte = tutte.reshape(h, w)
            # dei corridoi restano solo i pezzi che non sono vie (ponti, piazze): le vie si aprono intere o niente
            protette_vie = (corridoio & ~tutte) | ponti
            for x, y in entrate:
                disco(protette_vie, x, y, max(r, 2))
            af = (aperta & ~(tutte & ~protette_vie)).ravel().copy()
            vie = Vie(lista, pos, w, h, tm)
            celle_cose = np.array([c[3] * w + c[2] for c in cose[z["id"]]], dtype=np.int64)
            cf = corridoio.ravel()
            protetti_tratti = set()
            for i, t in enumerate(lista):
                sulla_rotta = len(t.centro) > 0 and cf[t.centro].mean() >= 0.6
                if sulla_rotta or np.isin(celle_cose, t.celle).any():
                    vie.apri(af, i)
                    protetti_tratti.add(i)
            vie.due_capi(af)
            vie.catene(af)
            aperta = af.reshape(h, w)

        # il bordo si chiude, tranne dove si passa a un'altra mappa
        anello = np.zeros((h, w), bool)
        anello[:2] = anello[-2:] = True
        anello[:, :2] = anello[:, -2:] = True
        passaggi = np.zeros((h, w), bool)
        for x, y in entrate:
            disco(passaggi, x, y, 4 + r)
        for rotta in rotte.get(citta_di(z["id"]), []):
            if z["id"] not in ("udine-strade", "gorizia"):
                linea(passaggi, z, rotta, r + 1, None, casella)
        bloccato = anello & ~passaggi
        aperta &= cammina & ~bloccato

        # tutto collegato: le parti staccate si uniscono con la strada più corta, che preferisce le vie;
        # se serve passa sull'acqua o su un muro, e lì diventa strada (un ponte, un varco)
        forzi = 0
        ciechi = 0
        for passata in range(4):
            ripara_diagonali(aperta, tiles, cammina, bloccato)
            for giro in range(12):
                etichette, n = componenti(aperta)
                if n <= 1:
                    break
                principale = etichette[ancore[0][1], ancore[0][0]] if ancore and 0 <= ancore[0][0] < w and 0 <= ancore[0][1] < h                 and aperta[ancore[0][1], ancore[0][0]] else 0
                if principale == 0:
                    principale = int(np.bincount(etichette.ravel())[1:].argmax()) + 1
                passa = ~bloccato
                costo_tutto = np.where(cammina, costo, np.where(np.isin(tiles, [mu.ID["edificio"], mu.ID["chiesa"], mu.ID["castello"]]), 80.0, 40.0))
                for k in range(1, n + 1):
                    if k == principale:
                        continue
                    parte = etichette == k
                    if parte.sum() < 6 and not any(parte[y, x] for x, y in ancore if 0 <= x < w and 0 <= y < h):
                        aperta[parte] = False          # briciole senza niente dentro: via
                        continue
                    gruppo = etichette == principale
                    strada = strada_piu_corta(passa, costo_tutto, parte, gruppo)
                    # un secondo collegamento, se c'è un giro non troppo lungo: così non è un vicolo cieco
                    if strada:
                        evita = np.zeros((h, w), bool)
                        for y, x in strada:
                            evita[y, x] = True
                        evita = dilata(evita, max(2, r + 1)) & ~parte & ~gruppo
                        seconda = strada_piu_corta(passa, np.where(evita, 1e6, costo_tutto), parte, gruppo)
                        if seconda and len(seconda) <= 2.2 * len(strada) + 10 and not any(evita[y, x] for y, x in seconda):
                            strada = strada + seconda
                    for y, x in strada:
                        if not cammina[y, x]:
                            tiles[y, x] = mu.ID["strada"]
                            cammina[y, x] = True
                            forzi += 1
                        aperta[y, x] = True
                    for y, x in strada:
                        disco(aperta, x, y, max(1, r - 1), cammina & ~bloccato)
                    etichette[parte] = principale
                    for y, x in strada:
                        etichette[y, x] = principale
            aperta &= cammina & ~bloccato
            # i tratti aperti solo in parte si completano (e si ricollegano), poi si ricollega tutto
            if tm < 10 and passata < 3:
                af = aperta.ravel().copy()
                # i tratti aperti anche solo in parte si aprono interi: niente moncherini a metà via
                for i, t in enumerate(vie.lista):
                    if i not in vie.aperti and len(t.centro) and af[t.centro].any():
                        vie.apri(af, i)
                # i bordi delle vie larghe (caselle di via che non stanno in nessun tratto) si aprono con la via accanto
                m = af.reshape(h, w)
                orfane = np.isin(tiles, VIE) & cammina & ~tutte & ~bloccato
                for _ in range(4):
                    m = m | (dilata(m, 1) & orfane)
                af = m.ravel().copy()
                # i marciapiedi che corrono lungo una via aperta si aprono con lei (niente strisce chiuse accanto)
                vicino = dilata(af.reshape(h, w), 2).ravel()
                for i, t in enumerate(vie.lista):
                    if i not in vie.aperti and len(t.centro) and vicino[t.centro].mean() >= 0.8:
                        vie.apri(af, i)
                if passata == 0:
                    vie.due_capi(af)
                    vie.catene(af)
                elif passata == 1:
                    # e i tratti che finiscono nel nulla si tolgono (tranne percorsi, cose e passaggi verso altre mappe)
                    pf = passaggi.ravel()
                    protetti = set(protetti_tratti)
                    for i, t in enumerate(vie.lista):
                        for n in (t.a, t.b):
                            x, y = vie.pos[n]
                            if 0 <= int(x) < w and 0 <= int(y) < h and pf[int(y) * w + int(x)]:
                                protetti.add(i)
                    ciechi = vie.togli_ciechi(af, protetti)
                aperta = af.reshape(h, w) & cammina & ~bloccato
        parchetti = [0, 0]
        if tm < 10:
            # niente parchi aperti a metà (vialetti aperti in mezzo al prato chiuso): o parchetto intero o chiuso.
            # - si apre tutto se dentro c'è una cosa del gioco o se è già aperto almeno per un quinto;
            # - altrimenti si chiude, tranne i marciapiedi lungo le vie aperte, i percorsi e i passaggi;
            # - se chiuderlo staccherebbe un pezzo di mappa, si apre tutto.
            # I parchi enormi (la campagna) restano aperti solo attorno alle vie, come prima.
            verde = np.isin(tiles, PARCO)
            parco = (verde | (np.isin(tiles, VIALETTI) & dilata(verde, 2))) & cammina & ~bloccato
            et, _ = componenti(parco)
            vicino_cose = np.zeros((h, w), bool)
            for x, y in ancore:
                if 0 <= x < w and 0 <= y < h:
                    disco(vicino_cose, x, y, 2)
            fisse = passaggi | ponti | corridoio | vicino_cose
            _, prima = componenti(aperta)
            for k in np.unique(et[aperta & parco]):
                if k == 0:
                    continue
                pezzo = et == k
                n = int(pezzo.sum())
                quota = (aperta & pezzo).sum() / n
                if n > massimo or quota >= 0.9:
                    continue
                piccolo = n * tm * tm < 1500         # meno di 1500 m²: una striscia di prato, non un parchetto
                if (quota >= 0.2 and not piccolo) or (pezzo & vicino_cose).any():
                    aperta |= pezzo
                    parchetti[0] += 1
                    _, prima = componenti(aperta)
                    continue
                lungo_via = np.isin(tiles, VIALETTI) & dilata(aperta & ~pezzo & np.isin(tiles, STRADE), 1)
                prova = aperta & ~(pezzo & ~fisse & ~lungo_via)
                _, dopo = componenti(prova)
                if dopo <= prima:
                    aperta, prima = prova, dopo
                    parchetti[1] += 1
                else:
                    aperta |= pezzo
                    parchetti[0] += 1
                    _, prima = componenti(aperta)
        # niente punte: si tolgono le caselle con un solo vicino aperto (tranne cose ed entrate)
        protette = np.zeros((h, w), bool)
        for x, y in ancore:
            if 0 <= x < w and 0 <= y < h:
                disco(protette, x, y, 2)
        protette |= passaggi
        for _ in range(60):
            punte = aperta & (vicini_aperti(aperta) <= 1) & ~protette
            if not punte.any():
                break
            aperta &= ~punte
        _, n = componenti(aperta)
        z["aperta"] = aperta
        if tm < 10:
            cf = aperta.ravel()
            parziali = sum(1 for i, t in enumerate(vie.lista) if len(t.centro) and 0 < cf[t.centro].mean() < 0.9)
            print(f"  {z['id']}: tratti di via aperti {len(vie.aperti)}, vicoli ciechi tolti {ciechi}, tratti ancora a metà {parziali}, "
                  f"parchetti aperti interi {parchetti[0]}, parchi a metà chiusi {parchetti[1]}")
        print(f"  {z['id']}: aperto {100 * aperta.sum() / (w * h):.1f}%, {len(entrate)} entrate, "
              f"{int(forzati.sum())} caselle di ponte sui percorsi, {forzi} varchi aperti, parti staccate: {n}")


def ritocca(z, regole, cose_zona, punti, rotte, casella):
    """
    I ritocchi a mano (vedi ritocchi_zone.py), dopo il calcolo automatico.
    "tieni": resta aperto solo dentro questi riquadri; "chiudi": si chiude il riquadro; "apri": si apre il riquadro.
    Restano sempre aperti le cose del gioco, i punti da collegare e i percorsi tra le zone. Le parti rimaste staccate
    che hanno dentro qualcosa si riattaccano per le vie che erano già aperte; quelle vuote si tolgono.
    Restituisce quante caselle erano aperte prima e quante dopo.
    """
    tiles = z["tiles"]
    h, w = tiles.shape
    prima = z["aperta"].copy()
    cammina = ~np.isin(tiles, NO)

    def riquadro(b):
        n, o, s, e = b
        xa, ya = casella(z, n, o)
        xb, yb = casella(z, s, e)
        m = np.zeros((h, w), bool)
        x0, x1 = sorted((int(xa), int(xb)))
        y0, y1 = sorted((int(ya), int(yb)))
        m[max(0, y0):min(h, y1 + 1), max(0, x0):min(w, x1 + 1)] = True
        return m

    fisse = np.zeros((h, w), bool)
    for c in cose_zona:
        disco(fisse, c[2], c[3], 2)
    for x, y in punti:
        if 0 <= x < w and 0 <= y < h:
            disco(fisse, x, y, 3)
    for rotta in rotte:
        linea(fisse, z, rotta, 1, None, casella)
    fisse &= prima
    tieni = [riquadro(r[1]) for r in regole if r[0] == "tieni"]
    chiudi = ~np.logical_or.reduce(tieni) if tieni else np.zeros((h, w), bool)
    for r in regole:
        if r[0] == "chiudi":
            chiudi |= riquadro(r[1])
    nuova = prima & ~(chiudi & ~fisse)
    for r in regole:
        if r[0] == "apri":
            nuova |= riquadro(r[1]) & cammina
    # tutto collegato, per le vie che erano già aperte
    uno = np.ones((h, w))
    for _ in range(300):
        et, n = componenti(nuova)
        if n <= 1:
            break
        conta = np.bincount(et[fisse], minlength=n + 1)
        conta[0] = 0
        principale = int(conta.argmax()) if conta.max() > 0 else int(np.bincount(et.ravel())[1:].argmax()) + 1
        for k in range(1, n + 1):
            if k != principale and conta[k] == 0:
                nuova[et == k] = False                 # un pezzo staccato senza niente dentro: via
        staccate = [k for k in range(1, n + 1) if k != principale and conta[k] > 0]
        if not staccate:
            break
        k = staccate[0]
        strada = strada_piu_corta(prima | nuova, uno, et == k, et == principale)
        if not strada:
            fisse[et == k] = False                     # non si riesce a collegare: non conta più
            continue
        for y, x in strada:
            disco(nuova, x, y, 1, prima)
            nuova[y, x] = True
    # niente vicoli ciechi nuovi
    for _ in range(120):
        punte = nuova & (vicini_aperti(nuova) <= 1) & ~fisse
        if not punte.any():
            break
        nuova &= ~punte
    z["aperta"] = nuova
    return int(prima.sum()), int(nuova.sum())
