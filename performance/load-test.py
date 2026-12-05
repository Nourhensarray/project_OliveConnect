#!/usr/bin/env python3
"""Mesure concurrente des cartes publique et authentifiée; pas de création de données."""
import concurrent.futures, gzip, json, os, statistics, time, urllib.error, urllib.request

BASE = os.getenv("OLIVE_PERF_BASE_URL", "http://localhost:8081").rstrip("/")
USERS = int(os.getenv("OLIVE_PERF_USERS", "100"))
ITERATIONS = int(os.getenv("OLIVE_PERF_ITERATIONS", "5"))

def call(path, token=None):
    headers = {"Accept": "application/json", "Accept-Encoding": "gzip"}
    if token: headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(BASE + path, headers=headers)
    start = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=30) as res:
            payload = res.read()
            if res.headers.get("Content-Encoding") == "gzip":
                gzip.decompress(payload)
            return time.perf_counter() - start, res.status, None
    except Exception as exc:
        return time.perf_counter() - start, getattr(exc, "code", 0), str(exc)

def login():
    token = os.getenv("OLIVE_PERF_TOKEN")
    if token: return token
    email, password = os.getenv("OLIVE_PERF_EMAIL"), os.getenv("OLIVE_PERF_PASSWORD")
    if not email or not password: return None
    body = json.dumps({"email": email, "password": password}).encode()
    req = urllib.request.Request(BASE + "/api/auth/login", data=body, headers={"Content-Type":"application/json"}, method="POST")
    with urllib.request.urlopen(req, timeout=15) as res: return json.load(res)["token"]

def summarize(name, results):
    durations = sorted(r[0] for r in results)
    errors = [r for r in results if r[1] < 200 or r[1] >= 300]
    p95 = durations[min(len(durations)-1, int(len(durations)*0.95))]
    print(f"{name}: n={len(results)} p50={statistics.median(durations):.3f}s p95={p95:.3f}s max={max(durations):.3f}s erreurs={len(errors)}")
    if errors: print("  exemple erreur:", errors[0][2] or errors[0][1])

def run(label, path, token=None):
    tasks = [path] * (USERS * ITERATIONS)
    with concurrent.futures.ThreadPoolExecutor(max_workers=USERS) as pool:
        return label, list(pool.map(lambda p: call(p, token), tasks))

def main():
    print(f"Base API={BASE}; utilisateurs simultanés={USERS}; appels par scénario={USERS*ITERATIONS}")
    token = login()
    scenarios = [run("Carte publique + filtres", "/api/vergers/carte/publique?statut=MATURE&variete=PERF-CHE")]
    if token:
        scenarios.append(run("Carte connectée + requêtes géographiques", "/api/vergers/carte", token))
        scenarios.append(run("Météo/alertes dans un rayon de 10 km", "/api/vergers/carte/environs?latitude=34.74&longitude=10.76&rayonKm=10", token))
    else: print("OLIVE_PERF_TOKEN ou OLIVE_PERF_EMAIL/OLIVE_PERF_PASSWORD absents: scénarios authentifiés ignorés.")
    failed = False
    for label, results in scenarios:
        summarize(label, results)
        if any(r[1] < 200 or r[1] >= 300 for r in results) or sorted(r[0] for r in results)[min(len(results)-1,int(len(results)*.95))] >= 10: failed = True
    raise SystemExit(1 if failed else 0)

if __name__ == "__main__": main()
