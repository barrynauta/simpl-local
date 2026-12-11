#!/bin/bash
# Phase 4: records demo/demo.mp4 (1920x1080, H.264, with a spoken voice-over) from a clean start.
#   bash demo/record.sh              clean start of the three stacks (about 4 minutes), record all acts (about 12 minutes), join
#   bash demo/record.sh --no-clean   record on stacks that were just started clean (acts 2 to 4 change the stacks, so only once per clean start)
#   bash demo/record.sh --join       only join the clips already in demo/clips into demo/demo.mp4
# Voice: Kokoro-82M in a local venv ($KOKORO_PY, default ~/.venvs/kokoro/bin/python; see VIDEO.md). DEMO_VOICE=0 records without voice.
# Needs: docker, the three stacks' images, /opt/homebrew/bin/ffmpeg, Python with playwright and its chromium (venv: $PWVENV, default /private/tmp/pwvenv, else demo/.pwvenv is created).
set -eu
D="$(cd "$(dirname "$0")" && pwd)"
FF=${FFMPEG:-/opt/homebrew/bin/ffmpeg}
VENV=${PWVENV:-/private/tmp/pwvenv}
[ -x "$VENV/bin/python" ] || VENV="$D/.pwvenv"
if [ ! -x "$VENV/bin/python" ]; then
  python3 -m venv "$VENV" && "$VENV/bin/pip" install -q playwright && "$VENV/bin/playwright" install chromium
fi
join() {
  cd "$D/clips"
  rm -f list.txt
  for f in 00-title 10-onboarding 20-catalogue 30-offboarding 40-effect 90-close; do
    [ -f "$f.webm" ] || { echo "missing clip $f.webm"; exit 1; }
    T=(); [ -f "$f.end" ] && T=(-t "$(cat "$f.end")")
    if [ "$f" = 30-offboarding ]; then
      # act 3 carries a label for its whole length: the Off-boarding service is the factory build, the other components are stubs
      [ -f act3-label.png ] || "$VENV/bin/python" -I "$D/make-label.py"
      "$FF" -v error -y ${T[@]+"${T[@]}"} -i "$f.webm" -i act3-label.png -filter_complex "[0:v]scale=1920:1080:flags=lanczos,fps=25[v];[v][1:v]overlay=x=(W-w)/2:y=8,format=yuv420p" -c:v libx264 -preset medium -crf 20 -an -movflags +faststart "$f.mp4"
    else
      "$FF" -v error -y ${T[@]+"${T[@]}"} -i "$f.webm" -vf "scale=1920:1080:flags=lanczos,fps=25,format=yuv420p" -c:v libx264 -preset medium -crf 20 -an -movflags +faststart "$f.mp4"
    fi
    python3 -I "$D/mux.py" "$D/clips" "$f"
    echo "file '$f.av.mp4'" >> list.txt
  done
  "$FF" -v error -y -f concat -safe 0 -i list.txt -c copy -movflags +faststart "$D/demo.mp4"
  "$FF" -hide_banner -i "$D/demo.mp4" 2>&1 | grep -E "Duration|Stream" || true
  ls -la "$D/demo.mp4"
}
case "${1:-}" in
  --join) join; exit 0;;
  --no-clean) ;;
  *) bash "$D/clean-start.sh";;
esac
rm -rf "$D/clips"; mkdir -p "$D/clips"
"$VENV/bin/python" -I "$D/record.py" --acts title,1,2,3,4,close 2>&1 | tee "$D/clips/record-log.txt"
join
