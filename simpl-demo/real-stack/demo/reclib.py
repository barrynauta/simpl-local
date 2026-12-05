"""Playwright helpers for the demo video: one browser context per act (one clip each), burnt-in captions and full-screen cards
(overlay HTML injected into every page), highlight before click. No audio. Phase 4."""
import json, os, shutil, time
from playwright.sync_api import sync_playwright

W, H = 1920, 1080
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
    const act = el('__act'); act.textContent = s.act || ''; act.style.display = s.act ? 'block' : 'none';
    const card = el('__card');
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
    def __init__(self, outdir):
        self.out = outdir
        os.makedirs(outdir, exist_ok=True)
        self.pw = sync_playwright().start()
        self.browser = self.pw.chromium.launch(args=["--force-device-scale-factor=1", "--hide-scrollbars"])
        self.state = {"caption": "", "act": "", "card": None}
        self.ctx = None
        self.page = None
        self.name = None
        self.t0 = 0.0
        self.log = []

    # ------------------------------------------------------------ clips
    def start(self, name, act=""):
        vdir = os.path.join(self.out, "_v_" + name)
        shutil.rmtree(vdir, ignore_errors=True)
        self.ctx = self.browser.new_context(viewport={"width": W, "height": H}, record_video_dir=vdir, record_video_size={"width": W, "height": H}, device_scale_factor=1)
        self.ctx.expose_binding("__recState", lambda src: self.state)
        self.ctx.add_init_script(OVERLAY_JS)
        self.page = self.ctx.new_page()
        self.name = name
        self.state.update(caption="", act=act, card=None)
        self.t0 = time.time()
        return self.page

    def stop(self):
        vid = self.page.video
        self.ctx.close()
        dst = os.path.join(self.out, self.name + ".webm")
        vid.save_as(dst)
        shutil.rmtree(os.path.join(self.out, "_v_" + self.name), ignore_errors=True)
        dur = time.time() - self.t0
        print("clip %s recorded, about %.0f s" % (self.name, dur), flush=True)
        self.page = self.ctx = None
        return dst

    def close(self):
        self.browser.close()
        self.pw.stop()

    # ------------------------------------------------------------ overlay
    def draw(self):
        try:
            self.page.evaluate("window.__draw && window.__draw()")
        except Exception:
            pass

    def caption(self, text, secs=None):
        """Show a caption. With secs it stays on screen that long (reading time); default is about 0.33 s per word, at least 2.5 s."""
        self.state["caption"] = text
        self.draw()
        if secs is None:
            secs = max(2.5, 0.33 * len(text.split()))
        if secs:
            self.page.wait_for_timeout(int(secs * 1000))

    def no_caption(self):
        self.state["caption"] = ""
        self.draw()

    def hold(self, secs):
        self.page.wait_for_timeout(int(secs * 1000))

    def card(self, kind, title, lines, caption="", secs=None):
        """kind text or term. lines: list of (class, text); class one of cmd ok bad dim hd sub row or empty."""
        self.state["card"] = {"kind": kind, "title": title, "lines": lines}
        self.state["caption"] = caption
        self.draw()
        if secs is None:
            words = len(" ".join(t for _, t in lines).split()) * (0.18 if kind == "term" else 0.3) + len(caption.split()) * 0.25
            secs = max(5.0, min(18.0, words))
        self.page.wait_for_timeout(int(secs * 1000))
        self.state["card"] = None
        self.state["caption"] = ""
        self.draw()

    # ------------------------------------------------------------ actions
    def hl(self, locator, secs=0.7):
        try:
            locator.scroll_into_view_if_needed(timeout=5000)
            locator.evaluate("e => { e.dataset._o = e.style.outline; e.style.outline = '6px solid #ffb703'; e.style.outlineOffset = '3px'; }")
            self.page.wait_for_timeout(int(secs * 1000))
            locator.evaluate("e => { e.style.outline = e.dataset._o || ''; }")
        except Exception:
            pass

    def click(self, locator, secs=0.7):
        self.hl(locator, secs)
        locator.click()

    def type(self, locator, text, delay=45):
        self.hl(locator, 0.4)
        locator.click()
        locator.press_sequentially(text, delay=delay)
