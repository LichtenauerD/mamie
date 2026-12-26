"""Fabrique horaires.json à partir des horaires officiels CTS (GTFS, licence ouverte)."""
import csv, io, json, sys, urllib.request, zipfile
from datetime import date, timedelta

URL = "https://opendata.cts-strasbourg.eu/google_transit.zip"
MAISON = "Lerchenberg"
VILLE = ["Les Halles Pont de Paris", "République"]  # République pendant le Marché de Noël
COMMERCES = ["Boulevard des Enseignes"]
GARE = ["Hoenheim Gare"]
LIGNES = {"C9", "C6"}  # la 76 part d'un autre arrêt en ville, on ne la prend pas. Aux Halles, le C6 devient C9 et inversement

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

for ps in passages.values(): ps.sort()

textes, services = [], {}
def idx(t):
    if t not in textes: textes.append(t)
    return textes.index(t)

for tid, ps in passages.items():
    rang = {p[1]: i for i, p in enumerate(ps)}
    if MAISON not in rang: continue
    m, t = rang[MAISON], trips[tid]
    for cle, lieux in (("ville", VILLE), ("commerces", COMMERCES), ("gare", GARE), ("halles", VILLE[:1]), ("republique", VILLE[1:])):
        for l in lieux:
            if l not in rang: continue
            a, b, sens = (m, rang[l], "aller_") if rang[l] > m else (rang[l], m, "retour_")
            # Au retour de Strasbourg, on distingue les deux arrêts de départ ; à l'aller, un seul bouton suffit
            if (sens == "retour_") == (cle == "ville") and cle in ("ville", "halles", "republique"): continue
            services.setdefault(t["service_id"], {}).setdefault(sens + cle, []).append(
                [ps[a][3], ps[b][2], idx(routes[t["route_id"]]), idx(t["trip_headsign"]), idx(ps[a][1]), idx(ps[b][1])])
            break

# Même véhicule : C6 pris à République qui devient C9 aux Halles, et C9 qui continue en C6 jusqu'à République
blocs = {}
for tid, ps in passages.items():
    if trips[tid].get("block_id"): blocs.setdefault((trips[tid]["service_id"], trips[tid]["block_id"]), []).append((ps[0][3], tid))
for (svc, _), l in blocs.items():
    l.sort()
    for (_, x), (_, y) in zip(l, l[1:]):
        px, py = passages[x], passages[y]; lx, ly = routes[trips[x]["route_id"]], routes[trips[y]["route_id"]]
        if px[-1][1] != py[0][1] or not 0 <= py[0][3] - px[-1][2] <= 10: continue
        if lx == "C6" and ly == "C9":
            dep = next((q for q in px if q[1] == "République"), None); arr = next((q for q in py if q[1] == MAISON), None)
            if dep and arr and px[-1][1] != "République":
                services.setdefault(svc, {}).setdefault("retour_republique", []).append([dep[3], arr[2], idx("C6"), idx(trips[x]["trip_headsign"]), idx("République"), idx(MAISON), 1])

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
