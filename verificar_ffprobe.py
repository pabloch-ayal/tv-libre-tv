import subprocess, urllib.request, concurrent.futures, json, sys
URL = sys.argv[1] if len(sys.argv) > 1 else "https://iptv-org.github.io/iptv/countries/pe.m3u"
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
print("Descargando lista...")
lines = urllib.request.urlopen(urllib.request.Request(URL, headers={"User-Agent": UA}), timeout=15).read().decode("utf-8", errors="ignore").splitlines()
entradas, meta = [], []
for l in lines:
    l = l.strip()
    if l.startswith("#EXTINF") or l.startswith("#EXTVLCOPT"): meta.append(l)
    elif l.startswith("http"): entradas.append((meta, l)); meta = []
print(f"Probando video real en {len(entradas)} canales...")
def check(item):
    cabs, url = item
    ua, ref = UA, ""
    for c in cabs:
        if "http-user-agent=" in c.lower(): ua = c.split("=", 1)[1].strip()
        elif "http-refer" in c.lower(): ref = c.split("=", 1)[1].strip()
    cmd = ["ffprobe", "-v", "error", "-user_agent", ua, "-rw_timeout", "6000000", "-select_streams", "v:0", "-show_entries", "stream=codec_name,width,height", "-of", "json", url]
    if ref: cmd[3:3] = ["-headers", f"Referer: {ref}\r\n"]
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=8)
        if r.returncode == 0 and r.stdout:
            st = json.loads(r.stdout).get("streams", [])
            if st and st[0].get("width", 0) > 0:
                return (cabs, url, f"{st[0]['width']}x{st[0]['height']}")
    except: pass
    return None
vivos = [r for r in concurrent.futures.ThreadPoolExecutor(max_workers=10).map(check, entradas) if r]
with open("canales_100_reales.m3u", "w", encoding="utf-8") as f:
    f.write("#EXTM3U\n")
    for cabs, url, _ in vivos:
        f.write("\n".join(cabs) + "\n" + url + "\n")
print(f"\nLISTO: {len(vivos)} canales reales guardados en canales_100_reales.m3u")
for cabs, _, res in vivos: print("  [OK REAL]", cabs[0].split(",")[-1], "->", res)
