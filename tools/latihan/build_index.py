"""Build the release files and chapter index for the practice packs.

Usage: python3 -I tools/latihan/build_index.py [content/latihan] [build/latihan]

Writes <out>/release/<id>.<8 hex of sha256>.json (copies of the packs) and <out>/index.json.
Content files are untrusted data: they are only ever read as JSON.
"""
import hashlib
import json
import os
import re
import shutil
import sys

# Keep in step with CoreConfig.PRACTICE_URL_PREFIX and the release tag the pack files are uploaded to.
URL_PREFIX = "https://github.com/fzhafrankha/belajar-yuk/releases/download/"
RELEASE_TAG = "latihan-v1"
MAX_PACK_BYTES = 256 * 1024  # CoreConfig.PRACTICE_PACK_MAX_BYTES
CHAPTER_ID = re.compile(r"[a-z0-9-]{3,60}")
TRACKS = {"MERDEKA", "IGCSE", "ALEVEL"}
ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def chapter_problems(c):
    if not isinstance(c, dict):
        return ["entry is not an object"]
    problems = []
    if not isinstance(c.get("id"), str) or not CHAPTER_ID.fullmatch(c["id"]):
        problems.append("id must match [a-z0-9-]{3,60}")
    if c.get("track") not in TRACKS:
        problems.append("track must be one of " + ", ".join(sorted(TRACKS)))
    if not isinstance(c.get("subject"), str) or not c["subject"].strip():
        problems.append("subject is missing")
    grade = c.get("grade")
    if grade is not None and (type(grade) is not int or grade <= 0):
        problems.append("grade must be a positive integer or null")
    title = c.get("title")
    if not isinstance(title, dict) or not all(isinstance(title.get(k), str) and title[k].strip() for k in ("id", "en")):
        problems.append("title needs id and en")
    if not isinstance(c.get("syllabus"), str) or not c["syllabus"].strip():
        problems.append("syllabus (official source) is missing")
    return problems


def main(argv):
    content = argv[0] if len(argv) > 0 else os.path.join(ROOT, "content", "latihan")
    out = argv[1] if len(argv) > 1 else os.path.join(ROOT, "build", "latihan")
    chapters = load(os.path.join(content, "chapters.json"))
    problems = []
    seen = set()
    for c in chapters if isinstance(chapters, list) else []:
        errs = chapter_problems(c)
        cid = c.get("id") if isinstance(c, dict) else None
        if cid in seen:
            errs.append("id used twice")
        seen.add(cid)
        problems += [f"chapters.json '{cid}': {e}" for e in errs]
    if not isinstance(chapters, list):
        problems.append("chapters.json must be a list")
    if problems:
        print("\n".join(problems), file=sys.stderr)
        return 1

    release = os.path.join(out, "release")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(release)
    entries = []
    for c in chapters:
        source = os.path.join(content, "packs", c["id"] + ".json")
        if not os.path.isfile(source):
            print(f"no pack for chapter '{c['id']}'", file=sys.stderr)
            return 1
        with open(source, "rb") as f:
            data = f.read()
        if not 0 < len(data) <= MAX_PACK_BYTES:
            print(f"pack '{c['id']}' is {len(data)} bytes", file=sys.stderr)
            return 1
        sha = hashlib.sha256(data).hexdigest()
        name = f"{c['id']}.{sha[:8]}.json"
        with open(os.path.join(release, name), "wb") as f:
            f.write(data)
        entries.append({"id": c["id"], "track": c["track"], "subject": c["subject"], "grade": c.get("grade"),
                        "title": {"id": c["title"]["id"], "en": c["title"]["en"]},
                        "url": URL_PREFIX + RELEASE_TAG + "/" + name, "bytes": len(data), "sha256": sha})
    with open(os.path.join(out, "index.json"), "w", encoding="utf-8") as f:
        json.dump({"version": 1, "chapters": entries}, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(f"{len(entries)} chapter(s) written to {out}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
