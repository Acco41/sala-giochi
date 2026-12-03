"""Jigsaw pictures from the Cleveland Museum of Art's Open Access collection (CC0).

    python tools/paintings.py list     writes tools/paintings.csv, the candidates. Downloads no pictures.
    python tools/paintings.py fetch    downloads each row of the csv to assets/puzzle_<n>.jpg, 1080 px on the short side.

Edit the csv between the two steps to drop any picture. Needs Pillow for fetch. Run from the project root.
The Art Institute of Chicago was tried first: its image server answers scripts with a bot check, so it was left alone.
"""
import csv, io, json, os, sys, time, urllib.parse, urllib.request

API = "https://openaccess-api.clevelandart.org/api/artworks/?"
HEADERS = {"User-Agent": "jigsaw-picture-fetch/1.0"}
SUBJECTS = ["flowers", "garden", "landscape", "still life", "sea", "river", "village", "boats", "trees", "fruit", "bridge", "mountains", "harbor", "snow", "fields"]
WANTED = 190
CSV = "tools/paintings.csv"


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=HEADERS), timeout=180) as reply:
        return reply.read()


def search(subject):
    """Oil paintings in colour: a search across the whole museum returned mostly pale ink album leaves."""
    found = []
    for department in ["Modern European Painting and Sculpture", "American Painting and Sculpture", "European Painting and Sculpture"]:
        query = {"q": subject, "department": department, "type": "Painting", "cc0": 1, "has_image": 1, "limit": 100}
        found.append(json.loads(get(API + urllib.parse.urlencode(query)))["data"])
        time.sleep(.5)
    return [art for trio in zip(*[rows + [None] * 100 for rows in found]) for art in trio if art]  # the three departments in turn


def candidates():
    found, per_subject = {}, []
    for subject in SUBJECTS:
        rows = []
        for art in search(subject):
            picture = (art.get("images") or {}).get("print")
            if not picture or not picture.get("width") or not picture.get("height") or not art.get("creators") or art.get("share_license_status") != "CC0":
                continue
            w, h = int(picture["width"]), int(picture["height"])
            shape = w / h
            # Big enough, and close to 3:4 or 4:3, so the cut to that shape loses little.
            if min(w, h) < 1080 or not (0.66 <= shape <= 0.85 or 1.18 <= shape <= 1.5):
                continue
            rows.append({"id": art["id"], "title": art["title"], "artist": art["creators"][0]["description"], "date": art.get("creation_date") or "",
                         "url": picture["url"], "width": w, "height": h, "bytes": picture["filesize"], "source": art.get("url") or ""})
        per_subject.append(rows)
        time.sleep(1)
    turn = 0
    while len(found) < WANTED and any(per_subject):  # one from each subject in turn, best matches first
        rows = per_subject[turn % len(per_subject)]
        turn += 1
        if rows:
            art = rows.pop(0)
            found.setdefault(art["id"], art)
    return list(found.values())


def write_list():
    rows = candidates()
    with open(CSV, "w", newline="", encoding="utf-8") as out:
        writer = csv.DictWriter(out, ["n", "file", "id", "title", "artist", "date", "url", "width", "height", "bytes", "source"])
        writer.writeheader()
        for n, art in enumerate(rows):
            writer.writerow({**art, "n": n, "file": "puzzle_%d.jpg" % n})
    print(len(rows), "candidates written to", CSV, "- download traffic about", sum(int(r["bytes"]) for r in rows) // 1000000, "MB")


def fetch():
    from PIL import Image
    total = 0
    with open(CSV, encoding="utf-8") as source:
        for art in csv.DictReader(source):
            name = "assets/" + art["file"]
            if os.path.exists(name):  # a second run only fetches what is missing
                continue
            picture = Image.open(io.BytesIO(get(art["url"]))).convert("RGB")
            w, h = picture.size
            wide = w > h
            cut_w, cut_h = (min(w, h * 4 // 3), min(h, w * 3 // 4)) if wide else (min(w, h * 3 // 4), min(h, w * 4 // 3))
            left, top = (w - cut_w) // 2, (h - cut_h) // 2
            picture = picture.crop((left, top, left + cut_w, top + cut_h)).resize((1440, 1080) if wide else (1080, 1440), Image.LANCZOS)
            picture.save(name, "JPEG", quality=85)
            total += 1
            print(name, flush=True)
            time.sleep(1)
    print(total, "pictures saved")


FACTS, ITALIAN, TEXT = "tools/painting_facts.json", "tools/paintings_it.txt", "assets/paintings.txt"
# How sure the museum is of the artist. Anything not listed here stops the script, so no doubt is dropped silently.
QUALIFIER = {"": ("", ""), "circle of": ("Circle of ", "Cerchia di "), "follower of": ("Follower of ", "Seguace di "), "workshop of": ("Workshop of ", "Bottega di "),
             "attributed to": ("Attributed to ", "Attribuito a "), "after": ("After ", "Da "), "imitator of": ("Imitator of ", "Imitatore di "),
             "studio of": ("Studio of ", "Bottega di "), "style of": ("Style of ", "Maniera di "), "school of": ("School of ", "Scuola di "), "probably by": ("Probably by ", "Probabilmente di ")}


def facts():
    """The museum's own words about each kept painting. The stories are never written here, only copied."""
    import re
    found = {}
    with open(CSV, encoding="utf-8") as source:
        for art in csv.DictReader(source):
            if not os.path.exists("assets/" + art["file"]):
                continue
            data = json.loads(get("https://openaccess-api.clevelandart.org/api/artworks/%s?fields=title,creators,creation_date,did_you_know,description" % art["id"]))["data"]
            story = (data.get("did_you_know") or "").strip()
            if not story and data.get("description"):  # no short fact: the first sentence or two of the description
                parts = re.split(r"(?<=[.!?])\s+", data["description"].strip())
                story = parts[0] + (" " + parts[1] if len(parts) > 1 and len(parts[0]) + len(parts[1]) < 260 else "")
            maker = data["creators"][0]
            found[art["n"]] = {"title": " ".join(data["title"].split()), "artist": maker["description"].split(" (")[0], "qualifier": (maker.get("qualifier") or "").strip().lower(),
                               "date": (data.get("creation_date") or "").strip(), "story": " ".join(re.sub(r"</?em>", "", story).split())}
            time.sleep(.3)
    with open(FACTS, "w", encoding="utf-8") as out:
        json.dump(found, out, ensure_ascii=False, indent=1)
    return found


def text():
    """Writes assets/paintings.txt: number|date|date in Italian|title|title in Italian|artist|artist in Italian|story|story in Italian."""
    found = facts()
    italian = {}
    with open(ITALIAN, encoding="utf-8") as source:
        for line in source:
            if line.strip() and not line.startswith("#"):
                parts = line.rstrip("\n").split("|") + ["", ""]
                italian[parts[0]] = parts[1:4]
    with open(TEXT, "w", encoding="utf-8", newline="\n") as out:
        for n, art in found.items():
            title, story, date = italian[n]  # a painting with no Italian stops the script
            english = art["story"]
            if story == "-" or not story:  # one language without the other would show an Italian reader less than the English reader
                assert story == "-" or not english, "no Italian story for " + n
                english = story = ""
            when = art["date"]
            if not date:
                date = "circa " + when[3:] if when.startswith("c. ") else when
                assert all(ch in "0123456789–- " for ch in date.replace("circa", "")), "date needs Italian: " + n + " " + when
            elif date == "-":
                when = date = ""
            en, it = QUALIFIER[art["qualifier"]]
            row = [n, when, date.replace("–", "-"), art["title"], title, en + art["artist"], it + art["artist"], english, story]
            assert not any("|" in field for field in row)
            out.write("|".join(row) + "\n")
    print(len(found), "paintings described in", TEXT)


if __name__ == "__main__":
    {"list": write_list, "fetch": fetch, "text": text}.get(" ".join(sys.argv[1:]), lambda: print(__doc__))()
