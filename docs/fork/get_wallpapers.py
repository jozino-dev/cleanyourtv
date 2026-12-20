"""Downloads the 65OLED818's wallpapers from Bing and prepares them as the TV has them.

    tools\\venv\\Scripts\\python.exe -I docs\\fork\\get_wallpapers.py work\\theme-bing-hq
    powershell -ExecutionPolicy Bypass -File tools\\theme.ps1 -TvHost <tv ip> work\\theme-bing-hq

The pictures are Bing pictures of the day, listed with their photographers in docs/fork/wallpapers.json and
docs/fork/wallpapers.md. They are not in this repository: each is © its photographer, and Microsoft offers them
for use as a wallpaper, not to be shared again. This script fetches each one from bing.com in UHD into
<theme>/originals (a picture already there is not fetched again), then runs tools/wallpaper_prep.py with the
settings used on the TV (1920x1080, brightness 0.7, gradient 0.45, JPEG 92 under 900 KB) to write
<theme>/wallpapers/01.jpg ... 56.jpg in the list's order, and writes a <theme>/config.json for tools/theme.ps1
(rotate every 60 minutes, shuffled, true colour) unless one is there already.

Needs Pillow in tools/venv: tools\\venv\\Scripts\\pip install -r tools\\requirements-photos.txt
"""
import json
import os
import subprocess
import sys
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
LIST = os.path.join(HERE, "wallpapers.json")
PREP = os.path.join(ROOT, "tools", "wallpaper_prep.py")
CONFIG = {"wallpaper": True, "wallpaper_rotation_minutes": 60, "wallpaper_order": "shuffle",
          "wallpaper_true_color": True}


def url(picture_id):
    # Daily pictures (OHR.*) come in UHD as <id>_UHD.jpg; the few others (e.g. OBGA.*) by their bare id.
    if picture_id.startswith("OHR."):
        return "https://www.bing.com/th?id=%s_UHD.jpg" % picture_id
    return "https://www.bing.com/th?id=%s" % picture_id


def fetch(address, path):
    request = urllib.request.Request(address, headers={"User-Agent": "cleanyourtv-wallpapers"})
    with urllib.request.urlopen(request, timeout=60) as reply:
        data = reply.read()
    if not data.startswith(b"\xff\xd8"):
        raise ValueError("not a JPEG")
    with open(path + ".part", "wb") as f:
        f.write(data)
    os.replace(path + ".part", path)
    return len(data)


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    theme = os.path.abspath(sys.argv[1])
    originals = os.path.join(theme, "originals")
    os.makedirs(originals, exist_ok=True)
    with open(LIST, encoding="utf-8") as f:
        pictures = json.load(f)

    failed = []
    for p in pictures:
        # The number first, so wallpaper_prep.py (which goes by file name) keeps the list's order.
        path = os.path.join(originals, "%02d_%s.jpg" % (p["n"], p["id"]))
        if os.path.exists(path):
            continue
        try:
            size = fetch(url(p["id"]), path)
            print("%02d %s (%d KB)" % (p["n"], p["title"], size // 1024))
        except Exception as error:   # keep going: one missing picture should not cost the other 55
            failed.append(p)
            print("%02d %s: could not download (%s)" % (p["n"], p["title"], error))

    subprocess.run([sys.executable, "-I", PREP, "--size", "1920x1080", "--quality", "92", "--max-kb", "900",
                    "--brightness", "0.7", "--gradient", "0.45", originals, os.path.join(theme, "wallpapers")],
                   check=True)

    config = os.path.join(theme, "config.json")
    if not os.path.exists(config):
        with open(config, "w", encoding="utf-8") as f:
            json.dump(CONFIG, f)
            f.write("\n")

    if failed:
        print("\n%d of %d pictures could not be downloaded; the wallpapers after them moved up a number:"
              % (len(failed), len(pictures)))
        for p in failed:
            print("  %02d %s (%s)" % (p["n"], p["title"], url(p["id"])))
        sys.exit(1)
    print("\nDone: %d wallpapers in %s" % (len(pictures), os.path.join(theme, "wallpapers")))


if __name__ == "__main__":
    main()
