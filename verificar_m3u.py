import urllib.request
import urllib.parse
import concurrent.futures
import sys

URL_LISTA = sys.argv[1] if len(sys.argv) > 1 else "https://iptv-org.github.io/iptv/countries/pe.m3u"
SALIDA = "canales_vivos.m3u"
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

print(f"Descargando lista: {URL_LISTA} ...")
req = urllib.request.Request(URL_LISTA, headers={"User-Agent": UA})
contenido = urllib.request.urlopen(req, timeout=15).read().decode("utf-8", errors="ignore").splitlines()

entradas = []
meta = []
for linea in contenido:
    l = linea.strip()
    if l.startswith("#EXTINF") or l.startswith("#EXTVLCOPT"):
        meta.append(l)
    elif l.startswith("http://") or l.startswith("https://"):
        entradas.append((meta, l))
        meta = []

print(f"Total: {len(entradas)}. Analizando DRM profundo (HLS, MPD, CENC/PSSH)...")

def probar_stream_real(url, headers, profundidad=0):
    if profundidad > 3:
        return False
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=6) as resp:
        if resp.status != 200:
            return False
        data = resp.read(32768)
        if not data:
            return False

        texto = data.decode("utf-8", errors="ignore")

        # 1. Descartar manifiestos DASH (.mpd) encriptados
        if "<MPD" in texto:
            if "ContentProtection" in texto or "cenc:" in texto or "widevine" in texto.lower():
                return False
            return True

        # 2. Analizar listas HLS (.m3u8)
        if "#EXTM3U" in texto:
            if ("#EXT-X-KEY" in texto or "#EXT-X-SESSION-KEY" in texto) and "METHOD=NONE" not in texto:
                return False
            # Probar el último segmento disponible (en vivo es el más actual)
            segmentos = [l.strip() for l in texto.splitlines() if l.strip() and not l.strip().startswith("#")]
            if not segmentos:
                return False
            objetivo = segmentos[-1] if "#EXTINF" in texto else segmentos[0]
            siguiente_url = urllib.parse.urljoin(url, objetivo)
            return probar_stream_real(siguiente_url, headers, profundidad + 1)

        # 3. Inspeccionar bytes binarios del segmento (.ts o .m4s): descartar si contiene cajas DRM (pssh / encv / cenc)
        if b"pssh" in data or b"encv" in data or b"enca" in data or b"cenc" in data:
            return False

        # Verificar cabecera válida de video MPEG-TS (byte 0x47) o MP4/CMAF (ftyp / moof / styp)
        es_ts = data[0] == 0x47
        es_mp4 = any(tag in data[:64] for tag in (b"ftyp", b"moof", b"styp", b"sidx"))
        return es_ts or es_mp4

def probar(item):
    cabeceras, url = item
    headers = {"User-Agent": UA}
    for c in cabeceras:
        if c.lower().startswith("#extvlcopt:http-user-agent="):
            headers["User-Agent"] = c.split("=", 1)[1].strip()
        elif c.lower().startswith("#extvlcopt:http-referrer=") or c.lower().startswith("#extvlcopt:http-referer="):
            headers["Referer"] = c.split("=", 1)[1].strip()
    try:
        if probar_stream_real(url, headers):
            return (cabeceras, url)
    except Exception:
        return None
    return None

vivos = []
with concurrent.futures.ThreadPoolExecutor(max_workers=20) as ex:
    for res in ex.map(probar, entradas):
        if res:
            vivos.append(res)

with open(SALIDA, "w", encoding="utf-8") as f:
    f.write("#EXTM3U\n")
    for cabeceras, url in vivos:
        for c in cabeceras:
            f.write(c + "\n")
        f.write(url + "\n")

print(f"\nLISTO: {len(vivos)} canales libres verificados (sin DRM) en {SALIDA}")
for cabeceras, _ in vivos:
    nombre = cabeceras[0].split(",")[-1] if cabeceras else "Sin nombre"
    print(f"  [LIBRE OK] {nombre}")
