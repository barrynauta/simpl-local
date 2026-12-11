"""Adds the voice-over to one clip: the spoken lines (from <clip>.voice.json, written by reclib) at their logged times.
    python3 demo/mux.py <clips dir> <clip name>     reads <clip>.mp4 (video only), writes <clip>.av.mp4
Every clip gets an audio track (silence when nothing is spoken), so the clips can be joined without re-encoding."""
import json
import os
import subprocess
import sys

FF = os.environ.get("FFMPEG", "/opt/homebrew/bin/ffmpeg")
LEAD = float(os.environ.get("DEMO_VOICE_LEAD", "0.15"))  # small delay: the voice follows the picture, never runs ahead of it


def main():
    clips, name = sys.argv[1], sys.argv[2]
    src, dst = os.path.join(clips, name + ".mp4"), os.path.join(clips, name + ".av.mp4")
    vj = os.path.join(clips, name + ".voice.json")
    lines = json.load(open(vj)) if os.path.exists(vj) else []
    cmd = [FF, "-v", "error", "-y", "-i", src]
    if lines:
        parts = []
        for i, (t, wav) in enumerate(lines, start=1):
            cmd += ["-i", wav]
            ms = int(max(0.0, t + LEAD) * 1000)
            parts.append("[%d:a]aresample=48000,adelay=%d:all=1[a%d]" % (i, ms, i))
        mix = "".join("[a%d]" % i for i in range(1, len(lines) + 1))
        fc = ";".join(parts) + ";%samix=inputs=%d:normalize=0:dropout_transition=0,apad[a]" % (mix, len(lines))
        cmd += ["-filter_complex", fc, "-map", "0:v", "-map", "[a]"]
    else:
        cmd += ["-f", "lavfi", "-i", "anullsrc=r=48000:cl=mono", "-map", "0:v", "-map", "1:a"]
    cmd += ["-c:v", "copy", "-c:a", "aac", "-b:a", "128k", "-ar", "48000", "-ac", "1", "-shortest", "-movflags", "+faststart", dst]
    subprocess.run(cmd, check=True)
    print("voice %s: %d line(s)" % (name, len(lines)), flush=True)


if __name__ == "__main__":
    main()
