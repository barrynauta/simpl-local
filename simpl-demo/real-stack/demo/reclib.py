"""Playwright helpers for the demo video: one browser context per act (one clip each), burnt-in captions and full-screen cards
(overlay HTML injected into every page), highlight before click. Voice-over: every caption and card is spoken (tts.py, Kokoro,
local) and stays on screen at least as long as its spoken line; record.sh mixes the lines into each clip at the logged times."""
import json, os, shutil, subprocess, time
from playwright.sync_api import sync_playwright

W, H = 1920, 1080
# Pace (11 Dec 2026, after a first viewer found the transitions too fast): captions stay at least READ_CPS characters per second
# on screen, a spoken line is followed by a pause, a card by a longer one, and an element is highlighted HIGHLIGHT s before it is used.
READ_CPS = float(os.environ.get("DEMO_READ_CPS", "14"))
PAUSE_AFTER_LINE = 1.2
PAUSE_AFTER_CARD = 1.8
HIGHLIGHT = 1.1
HERE = os.path.dirname(os.path.abspath(__file__))
KOKORO_PY = os.environ.get("KOKORO_PY", os.path.expanduser("~/.venvs/kokoro/bin/python"))


class Voice:
    """The tts.py process, kept open for the whole recording."""

    def __init__(self, cache):
        self.p = subprocess.Popen([KOKORO_PY, os.path.join(HERE, "tts.py"), cache], stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                  stderr=subprocess.DEVNULL, text=True, bufsize=1)
        self._read()

    def _read(self):
        while True:
            line = self.p.stdout.readline()
            if not line:
                raise RuntimeError("tts.py stopped")
            if line.startswith("{"):
                return json.loads(line)

    def render(self, text):
        self.p.stdin.write(json.dumps({"text": text}) + "\n")
        self.p.stdin.flush()
        r = self._read()
        return r["path"], r["secs"]

    def close(self):
        try:
            self.p.stdin.close()
            self.p.wait(10)
        except Exception:
            self.p.kill()
OVERLAY_JS = r"""
(() => {
  const css = `
  #__cap{position:fixed;left:0;right:0;bottom:0;z-index:2147483647;background:rgba(9,20,45,.93);color:#fff;font:600 36px/1.3 -apple-system,Helvetica,Arial,sans-serif;
    padding:22px 70px 26px;text-align:center;border-top:6px solid #ffb703;display:none;pointer-events:none}
  #__act{position:fixed;top:14px;right:18px;z-index:2147483646;background:#ffb703;color:#111;font:700 24px -apple-system,Helvetica,Arial,sans-serif;padding:6px 16px;border-radius:8px;display:none;pointer-events:none}
  #__card{position:fixed;inset:0;z-index:2147483647;display:none;flex-direction:column;justify-content:center;padding:70px 110px 190px;box-sizing:border-box;pointer-events:none}
  #__card.text{background:linear-gradient(135deg,#0b2545,#13315c);color:#fff;font-family:-apple-system,Helvetica,Arial,sans-serif}
  #__card.term{background:#0d1117;color:#d0d7de;font-family:Menlo,Monaco,monospace;justify-content:flex-start;padding-top:60px}
  #__card h1{font:700 78px/1.15 -apple-system,Helvetica,Arial,sans-serif;margin:0 0 30px}
  #__card.term h1{font:600 34px -apple-system,Helvetica,Arial,sans-serif;color:#ffb703;margin:0 0 26px}
  #__card .l{font-size:40px;line-height:1.35;margin:6px 0;white-space:pre-wrap}
  #__card.term .l{font-size:31px;line-height:1.3;margin:2px 0}
  #__card .l.cmd{color:#79c0ff}
  #__card .l.ok{color:#56d364}
  #__card .l.bad{color:#ff7b72}
  #__card .l.dim{color:#8b949e}
  #__card .l.hd{font-weight:700;color:#ffb703}
  #__card.text .l.sub{font-size:44px;color:#cfe3ff}
  #__card .l.row b{color:#ffb703;font-weight:700}
  `;
  const draw = async () => {
    if (!window.__recState) return;
    const s = await window.__recState();
    let st = document.getElementById('__recstyle');
    if (!st) { st = document.createElement('style'); st.id = '__recstyle'; st.textContent = css; document.documentElement.appendChild(st); }
    const el = (id) => { let e = document.getElementById(id); if (!e) { e = document.createElement('div'); e.id = id; document.documentElement.appendChild(e); } return e; };
    const cap = el('__cap'); document.documentElement.appendChild(cap); cap.textContent = s.caption || ''; cap.style.display = s.caption ? 'block' : 'none';
    const z = String(s.ovz || 1);
    if (s.cappos === 'top') { cap.style.top = '0'; cap.style.bottom = 'auto'; cap.style.borderTop = 'none'; cap.style.borderBottom = '6px solid #ffb703'; }
    else { cap.style.top = 'auto'; cap.style.bottom = '0'; cap.style.borderBottom = 'none'; cap.style.borderTop = '6px solid #ffb703'; }
    const act = el('__act'); act.textContent = s.act || ''; act.style.display = s.act ? 'block' : 'none';
    const card = el('__card');
    for (const e of [cap, act, card]) e.style.zoom = z;
    if (s.card) {
      card.className = s.card.kind; card.style.display = 'flex'; card.textContent = '';
      if (s.card.title) { const h = document.createElement('h1'); h.textContent = s.card.title; card.appendChild(h); }
      for (const [cls, t] of s.card.lines) { const d = document.createElement('div'); d.className = 'l ' + cls; d.textContent = t; card.appendChild(d); }
    } else { card.style.display = 'none'; }
  };
  window.__draw = draw;
  addEventListener('DOMContentLoaded', draw);
  if (document.readyState !== 'loading') draw();
})();
"""


class Rec:
    def __init__(self, outdir, args=None):
        """args: extra chromium arguments (the full stack maps *.simpl.test to the loopback proxy and trusts its one key)."""
        self.out = outdir
        os.makedirs(outdir, exist_ok=True)
        self.pw = sync_playwright().start()
        self.browser = self.pw.chromium.launch(args=["--force-device-scale-factor=1", "--hide-scrollbars"] + (args or []))
        self.state = {"caption": "", "act": "", "card": None, "cappos": "bottom", "ovz": 1}
        self.scale = 1.0
        self.ctx = None
        self.page = None
        self.name = None
        self.t0 = 0.0
        self.log = []
        self.lines = []  # (seconds from the clip start, wav) per clip
        self.voice = None
        if os.environ.get("DEMO_VOICE", "1") != "0" and os.path.exists(KOKORO_PY):
            self.voice = Voice(os.path.join(HERE, "voice-cache"))

    # ------------------------------------------------------------ clips
    def start(self, name, act="", scale=1.0):
        """scale > 1 zooms the page for the video: a smaller viewport, recorded at its own size; record.sh scales every clip to 1920x1080 when it joins them.
        The overlay is zoomed back by 1/scale so captions keep the same size in every clip."""
        vdir = os.path.join(self.out, "_v_" + name)
        shutil.rmtree(vdir, ignore_errors=True)
        self.scale = scale
        vw, vh = round(W / scale), round(H / scale)
        self.ctx = self.browser.new_context(viewport={"width": vw, "height": vh}, record_video_dir=vdir, record_video_size={"width": vw, "height": vh}, device_scale_factor=1,
                                           accept_downloads=True)
        self.ctx.expose_binding("__recState", lambda src: self.state)
        self.ctx.add_init_script(OVERLAY_JS)
        self.page = self.ctx.new_page()
        self.name = name
        self.state.update(caption="", act=act, card=None, cappos="bottom", ovz=round(1 / scale, 4))
        self.lines = []
        self.t0 = time.time()
        return self.page

    def stop(self):
        vid = self.page.video
        self.page.wait_for_timeout(500)
        with open(os.path.join(self.out, self.name + ".end"), "w") as f:
            f.write("%.2f" % (time.time() - self.t0))  # record.sh cuts the clip here: Playwright keeps writing the last frame until close
        self.ctx.close()
        dst = os.path.join(self.out, self.name + ".webm")
        vid.save_as(dst)
        shutil.rmtree(os.path.join(self.out, "_v_" + self.name), ignore_errors=True)
        with open(os.path.join(self.out, self.name + ".voice.json"), "w") as f:
            json.dump(self.lines, f, indent=1)
        dur = time.time() - self.t0
        print("clip %s recorded, about %.0f s" % (self.name, dur), flush=True)
        self.page = self.ctx = None
        return dst

    def close(self):
        self.browser.close()
        self.pw.stop()
        if self.voice:
            self.voice.close()

    # ------------------------------------------------------------ voice
    def prepare(self, text):
        """Render the spoken line before it is shown, so picture and voice start together. Returns (wav, seconds) or None."""
        if not (self.voice and text and text.strip()):
            return None
        return self.voice.render(text.strip())

    def speak(self, line):
        """Log the rendered line at this moment of the clip; returns how long it lasts."""
        if not line:
            return 0.0
        self.lines.append([round(time.time() - self.t0, 3), line[0]])
        return line[1]

    # ------------------------------------------------------------ overlay
    def draw(self):
        try:
            self.page.evaluate("window.__draw && window.__draw()")
        except Exception:
            pass

    def caption(self, text, secs=None, say=None):
        """Show a caption and speak it (say: other spoken words, for example without an id). It stays on screen secs (reading time;
        default about 0.33 s per word, at least 2.5 s), and at least as long as the spoken line plus a short pause."""
        line = self.prepare(text if say is None else say)
        self.state["caption"] = text
        self.draw()
        spoken = self.speak(line)
        if secs is None:
            secs = max(2.5, 0.33 * len(text.split()))
        secs = max(secs, len(text) / READ_CPS)  # a comfortable reading speed, also for a viewer who reads and listens
        if spoken:
            secs = max(secs, spoken + PAUSE_AFTER_LINE)
        if secs:
            self.page.wait_for_timeout(int(secs * 1000))

    def no_caption(self):
        self.state["caption"] = ""
        self.draw()

    def hold(self, secs):
        self.page.wait_for_timeout(int(secs * 1000))

    def card(self, kind, title, lines, caption="", secs=None, say=None):
        """kind text or term. lines: list of (class, text); class one of cmd ok bad dim hd sub row or empty.
        say: what the voice tells about the card (default the caption); the card stays at least as long as that, plus a pause."""
        line = self.prepare(caption if say is None else say)
        self.state["card"] = {"kind": kind, "title": title, "lines": lines}
        self.state["caption"] = caption
        pos, self.state["cappos"] = self.state["cappos"], "bottom"  # a card has its own space for the caption at the bottom
        self.draw()
        if secs is None:
            words = len(" ".join(t for _, t in lines).split()) * (0.25 if kind == "term" else 0.3) + len(caption.split()) * 0.25
            secs = max(6.0, min(28.0, words))
        secs = max(secs, (len(title or "") + len(caption)) / READ_CPS)
        spoken = self.speak(line)
        if spoken:
            secs = max(secs, spoken + PAUSE_AFTER_CARD)
        self.page.wait_for_timeout(int(secs * 1000))
        self.state["card"] = None
        self.state["caption"] = ""
        self.state["cappos"] = pos
        self.draw()
        self.page.wait_for_timeout(int(PAUSE_AFTER_CARD * 400))  # a short breath before the next screen

    # ------------------------------------------------------------ actions
    def place_caption(self, locator):
        """Move the caption to the top while the element acted on sits in the bottom band the caption would cover, back down otherwise."""
        try:
            box = locator.bounding_box()
            vh = H / self.scale
            pos = "top" if box and box["y"] + box["height"] > vh - 200 / self.scale else "bottom"
            if pos != self.state["cappos"]:
                self.state["cappos"] = pos
                self.draw()
        except Exception:
            pass

    def hl(self, locator, secs=None):
        secs = HIGHLIGHT if secs is None else secs
        try:
            locator.scroll_into_view_if_needed(timeout=5000)
            self.place_caption(locator)
            locator.evaluate("e => { e.dataset._o = e.style.outline; e.style.outline = '6px solid #ffb703'; e.style.outlineOffset = '3px'; }")
            self.page.wait_for_timeout(int(secs * 1000))
            locator.evaluate("e => { e.style.outline = e.dataset._o || ''; }")
        except Exception:
            pass

    def click(self, locator, secs=None):
        self.hl(locator, secs)
        locator.click()

    def type(self, locator, text, delay=45):
        self.hl(locator, HIGHLIGHT * 0.6)
        locator.click()
        locator.press_sequentially(text, delay=delay)
