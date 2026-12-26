"""Fabrique horaires.json à partir des horaires officiels CTS (GTFS, licence ouverte)."""
import csv, io, json, sys, urllib.request, zipfile
from datetime import date, timedelta

URL = "https://opendata.cts-strasbourg.eu/google_transit.zip"
MAISON = "Lerchenberg"
VILLE = ["Les Halles Pont de Paris", "République"]  # République pendant le Marché de Noël
COMMERCES = ["Boulevard des Enseignes"]
GARE = ["Hoenheim Gare"]
LIGNES = {"C9"}  # la 76 part d'un autre arrêt en ville, on garde une seule ligne

brut = open(sys.argv[1], "rb").read() if len(sys.argv) > 1 else urllib.request.urlopen(URL, timeout=90).read()
z = zipfile.ZipFile(io.BytesIO(brut))
lit = lambda n: csv.DictReader(io.TextIOWrapper(z.open(n), "utf-8-sig"))
mn = lambda t: int(t.split(":")[0]) * 60 + int(t.split(":")[1])

routes = {r["route_id"]: r["route_short_name"] for r in lit("routes.txt") if r["route_short_name"] in LIGNES}
trips = {t["trip_id"]: t for t in lit("trips.txt") if t["route_id"] in routes}
noms = {s["stop_id"]: s["stop_name"] for s in lit("stops.txt")}
passages = {}
for s in lit("stop_times.txt"):
    if s["trip_id"] in trips:
        passages.setdefault(s["trip_id"], []).append((int(s["stop_sequence"]), noms[s["stop_id"]], mn(s["arrival_time"]), mn(s["departure_time"])))

textes, services = [], {}
def idx(t):
    if t not in textes: textes.append(t)
    return textes.index(t)

for tid, ps in passages.items():
    ps.sort(); rang = {p[1]: i for i, p in enumerate(ps)}
    if MAISON not in rang: continue
    m, t = rang[MAISON], trips[tid]
    for cle, lieux in (("ville", VILLE), ("commerces", COMMERCES), ("gare", GARE)):
        for l in lieux:
            if l not in rang: continue
            a, b, sens = (m, rang[l], "aller_") if rang[l] > m else (rang[l], m, "retour_")
            services.setdefault(t["service_id"], {}).setdefault(sens + cle, []).append(
                [ps[a][3], ps[b][2], idx(routes[t["route_id"]]), idx(t["trip_headsign"]), idx(ps[a][1]), idx(ps[b][1])])
            break

ids = list(services); jours = {}
cal = list(lit("calendar.txt")); exc = list(lit("calendar_dates.txt"))
toutes = [r["start_date"] for r in cal] + [r["end_date"] for r in cal]
d8 = lambda s: date(int(s[:4]), int(s[4:6]), int(s[6:]))
d, fin = d8(min(toutes)), d8(max(toutes))
SEM = "monday tuesday wednesday thursday friday saturday sunday".split()
while d <= fin:
    k = d.strftime("%Y%m%d")
    act = {r["service_id"] for r in cal if r["start_date"] <= k <= r["end_date"] and r[SEM[d.weekday()]] == "1"}
    act |= {e["service_id"] for e in exc if e["date"] == k and e["exception_type"] == "1"}
    act -= {e["service_id"] for e in exc if e["date"] == k and e["exception_type"] == "2"}
    jours[d.isoformat()] = sorted(ids.index(s) for s in act if s in services)
    d += timedelta(1)
# On n'écrase jamais de bons horaires par un fichier vide ou cassé
if len(services) < 3 or not any(jours.values()): sys.exit("Horaires illisibles, fichier conservé.")
json.dump({"fin": fin.isoformat(), "textes": textes, "services": [services[i] for i in ids], "jours": jours},
          open("horaires.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
print(len(services), "services, jusqu'au", fin)
