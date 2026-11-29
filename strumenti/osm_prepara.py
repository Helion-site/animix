"""Legge i dati OpenStreetMap scaricati e li trasforma in forme semplici (in metri).

Solo libreria standard: si esegue con python -I.
Uso: python -I osm_prepara.py centro.json busstops.json landmarks.json uscita.json [SUD OVEST NORD EST]
Senza i 4 numeri usa il riquadro di Udine centro.
"""
import json, math, sys

BBOX = (46.0575, 13.2255, 46.0705, 13.2475)     # sud, ovest, nord, est (Udine centro)
if len(sys.argv) >= 9:
    BBOX = tuple(float(v) for v in sys.argv[5:9])
LAT0 = (BBOX[0] + BBOX[2]) / 2
LON0, LAT1 = BBOX[1], BBOX[2]                    # LON0 = bordo ovest, LAT1 = bordo nord
KX = 111320 * math.cos(math.radians(LAT0))
KY = 110540


def xy(lat, lon):
    return [round((lon - LON0) * KX, 2), round((LAT1 - lat) * KY, 2)]


def classe(t):
    """(classe, tipo, larghezza in metri) per una way; None se non interessa."""
    if "building" in t:
        if t.get("historic") == "castle" or t.get("building") == "castle":
            return ("castello", "poly", 0)
        if t.get("building") in ("church", "cathedral", "chapel") or t.get("amenity") == "place_of_worship":
            return ("chiesa", "poly", 0)
        return ("edificio", "poly", 0)
    h = t.get("highway")
    if h:
        if t.get("area") == "yes" and h in ("pedestrian", "footway", "service", "living_street"):
            return ("piazza", "poly", 0)
        if h in ("primary", "secondary", "tertiary", "primary_link", "secondary_link", "tertiary_link"):
            return ("viale", "line", 11)
        if h in ("residential", "unclassified", "living_street"):
            return ("strada", "line", 7)
        if h == "service":
            return ("strada", "line", 4)
        if h == "pedestrian":
            return ("piazza", "line", 7)
        if h == "steps":
            return ("scale", "line", 2.5)
        if h in ("footway", "path", "cycleway", "corridor", "bridleway", "track"):
            return ("sentiero", "line", 2.2)
        return None
    if "area:highway" in t:
        return ("piazza", "poly", 0)
    if t.get("place") == "square":
        return ("piazza", "poly", 0)
    if t.get("natural") == "water" or t.get("waterway") == "riverbank":
        return ("acqua", "poly", 0)
    if t.get("railway") in ("rail", "light_rail"):
        return ("binari", "line", 3)
    if t.get("railway") == "platform":
        return ("piazza", "poly" if t.get("area") != "no" else "line", 3)
    w = t.get("waterway")
    if w == "river":
        return ("acqua", "line", 45)
    if w in ("canal", "stream", "river", "ditch", "drain"):
        if t.get("tunnel") in ("yes", "culvert", "building_passage"):
            return None
        return ("acqua", "line", 3)
    if t.get("natural") == "tree_row":
        return ("alberi", "line", 4)
    if t.get("natural") in ("wood",) or t.get("landuse") == "forest":
        return ("bosco", "poly", 0)
    if t.get("leisure") == "swimming_pool":
        return ("acqua", "poly", 0)
    if t.get("leisure") in ("pitch", "track", "sports_centre"):
        return ("campo", "poly", 0)
    if t.get("leisure") in ("park", "garden", "dog_park", "playground") or \
       t.get("landuse") in ("grass", "flowerbed", "meadow", "village_green") or \
       t.get("natural") in ("grassland", "scrub"):
        return ("verde", "poly", 0)
    if t.get("landuse") in ("residential", "commercial", "retail", "industrial", "construction"):
        return ("abitato", "poly", 0)
    if t.get("landuse") in ("farmland", "orchard", "vineyard", "farmyard", "plant_nursery"):
        return ("coltivato", "poly", 0)
    if t.get("amenity") == "parking":
        return ("parcheggio", "poly", 0)
    if t.get("barrier") in ("wall", "retaining_wall", "city_wall"):
        return ("muro", "line", 0.8)
    return None


def main():
    src, bus, lm, out = sys.argv[1:5]
    d = json.load(open(src, encoding="utf-8"))
    feats = []
    for e in d["elements"]:
        t = e.get("tags", {})
        c = classe(t)
        if not c:
            continue
        cls, kind, width = c
        if e["type"] == "way" and "geometry" in e:
            pts = [xy(p["lat"], p["lon"]) for p in e["geometry"] if p]
            closed = len(pts) > 2 and pts[0] == pts[-1]
            if kind == "poly" and not closed:
                kind = "line"; width = width or 2
            feats.append({"c": cls, "k": kind, "w": width, "p": pts, "n": t.get("name", "")})
        elif e["type"] == "relation":
            for mem in e.get("members", []):
                if mem.get("type") != "way" or "geometry" not in mem:
                    continue
                pts = [xy(p["lat"], p["lon"]) for p in mem["geometry"] if p]
                if len(pts) < 3:
                    continue
                role = mem.get("role", "outer")
                if role == "inner" and cls not in ("edificio", "chiesa", "castello"):
                    continue          # i buchi di parchi e campi non sono cortili
                feats.append({"c": cls if role != "inner" else "cortile", "k": "poly" if kind == "poly" else "line",
                              "w": width or 2, "p": pts, "n": t.get("name", "")})
    stops = []
    for e in json.load(open(bus, encoding="utf-8"))["elements"]:
        if "lat" in e:
            stops.append({"p": xy(e["lat"], e["lon"]), "n": e.get("tags", {}).get("name", "")})
    marks = []
    for e in json.load(open(lm, encoding="utf-8"))["elements"]:
        t = e.get("tags", {})
        if not t.get("name"):
            continue
        lat = e.get("lat") or e.get("center", {}).get("lat")
        lon = e.get("lon") or e.get("center", {}).get("lon")
        if lat:
            marks.append({"p": xy(lat, lon), "n": t["name"]})
    W = round((BBOX[3] - LON0) * KX, 1)
    H = round((LAT1 - BBOX[0]) * KY, 1)
    json.dump({"W": W, "H": H, "bbox": BBOX, "feats": feats, "stops": stops, "marks": marks},
              open(out, "w", encoding="utf-8"), ensure_ascii=False)
    print("forme:", len(feats), "fermate:", len(stops), "luoghi:", len(marks), "area m:", W, H)


main()
