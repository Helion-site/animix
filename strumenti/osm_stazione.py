"""Prepara i dati OpenStreetMap della stazione di Udine per mappa_stazione.py.

Rispetto a osm_prepara.py tiene molti più dettagli:
- i singoli binari e i marciapiedi dei treni;
- le pensiline, il sottopassaggio e i ponti;
- le strisce pedonali;
- i punti: alberi, panchine, lampioni, cestini, rastrelliere, fontanelle e fermate.

Solo libreria standard: si esegue con python -I, perché i dati scaricati non sono fidati.
Dei dati tiene solo numeri e pochi tag scelti, accorciati.

Uso: python -I osm_stazione.py scaricato.json uscita.json SUD OVEST NORD EST
"""
import json, math, sys

src, out = sys.argv[1], sys.argv[2]
BBOX = tuple(float(v) for v in sys.argv[3:7])
LAT0 = (BBOX[0] + BBOX[2]) / 2
LON0, LAT1 = BBOX[1], BBOX[2]
KX = 111320 * math.cos(math.radians(LAT0))
KY = 110540
MARGINE = 60          # metri attorno al riquadro che si tengono, per le strade che entrano

TAG = ("highway", "railway", "building", "building:levels", "height", "layer", "tunnel", "bridge", "covered",
       "surface", "footway", "crossing", "amenity", "leisure", "sport", "natural", "landuse", "name", "ref",
       "lanes", "oneway", "service", "parking", "man_made", "waterway", "shelter", "area", "public_transport",
       "barrier", "entrance", "bicycle_parking", "historic", "tourism", "shop", "emergency", "level", "width",
       "leaf_type", "genus", "area:highway", "place", "indoor")


def xy(lat, lon):
    return [round((lon - LON0) * KX, 2), round((LAT1 - lat) * KY, 2)]


def pulisci(t):
    """Solo i tag scelti, con valori corti e senza caratteri strani."""
    r = {}
    for k in TAG:
        v = t.get(k)
        if isinstance(v, str):
            v = "".join(ch for ch in v[:60] if ch.isprintable())
            r[k] = v
    return r


def classe(t):
    """(classe come in osm_prepara, tipo, larghezza in metri). La classe "" vuol dire: solo dettaglio del disegno."""
    if t.get("tunnel") in ("yes", "culvert") or (t.get("layer", "0").lstrip("-").isdigit() and int(t.get("layer", "0")) < 0
                                                and t.get("tunnel")):
        return ("", "line", 2.4)                    # sottopassaggi e rogge coperte: sotto terra
    if t.get("indoor") == "yes" or t.get("highway") == "corridor":
        return None
    if "building" in t:
        if t["building"] == "roof":
            return ("", "poly", 0)                  # pensiline e tettoie: ci si passa sotto
        if t.get("building") in ("church", "cathedral", "chapel"):
            return ("chiesa", "poly", 0)
        return ("edificio", "poly", 0)
    if t.get("railway") == "platform_edge":
        return ("", "line", 0.3)
    if t.get("railway") == "platform":
        return ("piazza", "poly" if t.get("area") != "no" else "line", 3)
    if t.get("railway") in ("rail", "light_rail"):
        return ("binari", "line", 3.4)
    if t.get("railway") in ("disused", "abandoned"):
        return ("", "line", 3.4)
    if t.get("landuse") == "railway":
        return ("binari", "poly", 0)
    h = t.get("highway")
    if h:
        if t.get("area") == "yes" and h in ("pedestrian", "footway", "service", "living_street", "platform"):
            return ("piazza", "poly", 0)
        if h in ("primary", "secondary", "tertiary", "primary_link", "secondary_link", "tertiary_link", "trunk"):
            lanes = t.get("lanes", "")
            w = 3.4 * int(lanes) + 2 if lanes.isdigit() and 0 < int(lanes) < 7 else 10
            return ("viale", "line", w)
        if h in ("residential", "unclassified", "living_street"):
            return ("strada", "line", 7)
        if h == "service":
            return ("strada", "line", 3.6 if t.get("service") in ("parking_aisle", "driveway") else 4.5)
        if h == "pedestrian":
            return ("piazza", "line", 7)
        if h == "steps":
            return ("scale", "line", 2.5)
        if h == "platform":
            return ("piazza", "line", 2.5)
        if h in ("footway", "path", "cycleway", "bridleway", "track"):
            return ("sentiero", "line", 2.6 if t.get("footway") == "crossing" else 2.2)
        return None
    if "area:highway" in t or t.get("place") == "square":
        return ("piazza", "poly", 0)
    if t.get("natural") == "water" or t.get("waterway") == "riverbank" or t.get("leisure") == "swimming_pool":
        return ("acqua", "poly", 0)
    w = t.get("waterway")
    if w in ("canal", "stream", "river", "ditch", "drain"):
        return ("acqua", "line", 4)
    if t.get("natural") == "tree_row":
        return ("alberi", "line", 4)
    if t.get("natural") in ("wood", "scrub") or t.get("landuse") == "forest":
        return ("bosco", "poly", 0)
    if t.get("leisure") in ("pitch", "track"):
        return ("campo", "poly", 0)
    if t.get("leisure") in ("park", "garden", "dog_park", "playground") or \
       t.get("landuse") in ("grass", "flowerbed", "meadow", "village_green") or t.get("natural") == "grassland":
        return ("verde", "poly", 0)
    if t.get("landuse") == "allotments":
        return ("coltivato", "poly", 0)
    if t.get("amenity") == "parking" and t.get("parking") not in ("underground", "multi-storey", "street_side", "lane"):
        return ("parcheggio", "poly", 0)
    if t.get("barrier") in ("wall", "retaining_wall", "city_wall"):
        return ("muro", "line", 0.8)
    return None


PUNTI = {("natural", "tree"), ("amenity", "bench"), ("highway", "street_lamp"), ("amenity", "waste_basket"),
         ("amenity", "bicycle_parking"), ("amenity", "bicycle_rental"), ("amenity", "drinking_water"),
         ("amenity", "fountain"), ("highway", "bus_stop"), ("historic", "memorial"), ("amenity", "vending_machine"),
         ("leisure", "picnic_table"), ("amenity", "recycling"), ("entrance", "main"), ("man_made", "flagpole"),
         ("emergency", "fire_hydrant"), ("amenity", "post_box"), ("amenity", "telephone"), ("tourism", "information"),
         ("amenity", "ticket_validator"), ("railway", "buffer_stop"), ("amenity", "cafe"), ("amenity", "bar"),
         ("shop", "newsagent"), ("shop", "kiosk"), ("amenity", "police"), ("tourism", "artwork")}


def dentro(p):
    x, y = p
    return -MARGINE <= x <= W + MARGINE and -MARGINE <= y <= H + MARGINE


W = round((BBOX[3] - LON0) * KX, 1)
H = round((LAT1 - BBOX[0]) * KY, 1)


def main():
    d = json.load(open(src, encoding="utf-8"))
    feats, pts = [], []
    for e in d.get("elements", []):
        t = e.get("tags", {}) if isinstance(e.get("tags"), dict) else {}
        if e.get("type") == "node":
            if not isinstance(e.get("lat"), (int, float)) or not isinstance(e.get("lon"), (int, float)):
                continue
            if not any(t.get(k) == v for k, v in PUNTI):
                continue
            p = xy(e["lat"], e["lon"])
            if dentro(p):
                pts.append({"p": p, "t": pulisci(t)})
            continue
        c = classe(t)
        if not c:
            continue
        cls, kind, width = c
        geoms = []
        if e.get("type") == "way" and isinstance(e.get("geometry"), list):
            geoms.append(("outer", e["geometry"]))
        elif e.get("type") == "relation":
            for mem in e.get("members", []):
                if mem.get("type") == "way" and isinstance(mem.get("geometry"), list):
                    geoms.append((mem.get("role", "outer"), mem["geometry"]))
        for role, g in geoms:
            p = [xy(q["lat"], q["lon"]) for q in g if isinstance(q, dict) and "lat" in q and "lon" in q]
            if len(p) < 2 or not any(dentro(q) for q in p):
                continue
            k = kind
            if k == "poly" and not (len(p) > 2 and p[0] == p[-1]) and e.get("type") == "way":
                k, width = "line", width or 2
            if role == "inner":
                if cls not in ("edificio", "chiesa"):
                    continue
                cls2 = "cortile"
            else:
                cls2 = cls
            feats.append({"c": cls2, "k": k, "w": width, "p": p, "n": pulisci(t).get("name", ""), "t": pulisci(t)})
    json.dump({"W": W, "H": H, "bbox": BBOX, "feats": feats, "punti": pts},
              open(out, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print("forme:", len(feats), "punti:", len(pts), "area m:", W, H)


main()
