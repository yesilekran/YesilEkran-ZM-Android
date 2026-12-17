# -*- coding: utf-8 -*-
"""Android giriş noktası (Chaquopy). MainActivity.kt -> android_main.start(files_dir, port).

PC'deki pinechart_server.py + matriks_bridge.py + matriks_wrapper aynen çalışır; tek fark:
Playwright/Chromium ile giriş yerine uygulamanın kendi giriş penceresi (LoginActivity) kullanılır."""
import asyncio
import json
import os
import sys
import threading

_HERE = os.path.dirname(os.path.abspath(__file__))
if _HERE not in sys.path:
    sys.path.insert(0, _HERE)

_lock = threading.Lock()
_started = False
_env_done = False
_srv = None
_thr = None
_port = 0


def _write_private(path, content):
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    with os.fdopen(fd, "w", encoding="utf-8") as f:
        f.write(content)


def _patch_login():
    from matriks_wrapper import login

    async def android_login_flow(headless=None):
        from com.yesilekran.zm import LoginBridge          # Kotlin nesnesi (Chaquopy Java köprüsü)
        loop = asyncio.get_running_loop()
        print("[matriks-login] Giriş penceresi açılıyor…")
        res = await loop.run_in_executor(None, LoginBridge.startLogin, login.LOGIN_URL, login.TAP_JS)
        if not res:
            print("[matriks-login] Giriş tamamlanmadı (pencere kapatıldı veya açılamadı).")
            return False
        try:
            cap = json.loads(str(res))
        except ValueError:
            return False
        if not cap.get("session"):
            return False
        os.makedirs(login.SECRETS, exist_ok=True)
        _write_private(os.path.join(login.SECRETS, "session_store.json"),
                       json.dumps(cap["session"], ensure_ascii=False, indent=2))
        if cap.get("token"):
            _write_private(os.path.join(login.SECRETS, "jwt.txt"), cap["token"])
        print("[matriks-login] Giriş başarılı; oturum kaydedildi.")
        return True

    login._login_flow = android_login_flow


def init_env(files_dir, port):
    """Hafif başlangıç (HTTP sunucusu YOK): ortam değişkenleri + giriş yaması. Arka plan alarm kontrolü (AlarmManager)
    arayüz açılmadan yeni bir süreçte çalıştığında matriks_bridge'in oturumu/klasörü bulabilmesi için yeterlidir."""
    global _env_done
    with _lock:
        if _env_done or _started:
            return True
        home = os.path.join(str(files_dir), "app")
        wrapper = os.path.join(str(files_dir), "matriks-wrapper-main")
        os.makedirs(home, exist_ok=True)
        os.makedirs(wrapper, exist_ok=True)
        os.environ["PINECHART_HOME"] = home
        os.environ["PINECHART_PORT"] = str(int(port))
        os.environ["MATRIKS_WRAPPER_DIR"] = wrapper
        os.environ["MTX_HOME"] = wrapper
        _patch_login()
        _env_done = True
        return True


def start(files_dir, port):
    """Yerel sunucuyu 127.0.0.1:<port> üzerinde başlatır (bir kez); dinlemeye başlayınca döner."""
    global _started, _srv, _thr, _port
    with _lock:
        if _started:
            return ensure_server(files_dir, port, _locked=True)
        home = os.path.join(str(files_dir), "app")
        wrapper = os.path.join(str(files_dir), "matriks-wrapper-main")
        os.makedirs(home, exist_ok=True)
        os.makedirs(wrapper, exist_ok=True)
        os.environ["PINECHART_HOME"] = home
        os.environ["PINECHART_PORT"] = str(int(port))
        os.environ["MATRIKS_WRAPPER_DIR"] = wrapper
        os.environ["MTX_HOME"] = wrapper

        import pinechart_server as srvmod
        if not _env_done:
            _patch_login()

        srv = srvmod.Server(("127.0.0.1", int(port)), srvmod.Handler)
        t = threading.Thread(target=srv.serve_forever, daemon=True, name="pinechart-http")
        t.start()
        _srv, _thr, _port = srv, t, int(port)
        print("YeşilEkran-ZM yerel sunucusu: http://127.0.0.1:%d" % int(port))
        _started = True
        return True


def _answers(port, timeout=2.0):
    """Yerel sunucu gerçekten yanıt veriyor mu (yalnızca bağlanıp kısa bir istek atar)."""
    import socket
    try:
        with socket.create_connection(("127.0.0.1", int(port)), timeout=timeout) as c:
            c.settimeout(timeout)
            c.sendall(b"GET /YesilEkran-ZM.html HTTP/1.0\r\nHost: 127.0.0.1:%d\r\n\r\n" % int(port))
            return c.recv(16).startswith(b"HTTP/")
    except Exception:  # noqa: BLE001
        return False


def ensure_server(files_dir, port, _locked=False):
    """Sunucu iş parçacığı öldüyse ya da yanıt vermiyorsa yenisini başlatır (arka planda uzun süre kalan süreç için)."""
    global _srv, _thr
    def _do():
        global _srv, _thr
        if _thr is not None and _thr.is_alive() and _answers(port):
            return True
        import pinechart_server as srvmod
        old = _srv
        if old is not None:
            try:
                old.server_close()
            except Exception:  # noqa: BLE001
                pass
        srv = srvmod.Server(("127.0.0.1", int(port)), srvmod.Handler)
        t = threading.Thread(target=srv.serve_forever, daemon=True, name="pinechart-http")
        t.start()
        _srv, _thr = srv, t
        print("YeşilEkran-ZM yerel sunucusu yeniden başlatıldı")
        return True
    if _locked:
        return _do()
    with _lock:
        return _do()
