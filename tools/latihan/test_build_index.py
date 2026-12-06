import hashlib
import json
import os
import tempfile
import unittest

import build_index

CHAPTER = {"id": "bilangan-bulat", "track": "MERDEKA", "subject": "matematika", "grade": 7,
           "title": {"id": "Bilangan Bulat", "en": "Integers"}, "syllabus": "Kurikulum Merdeka"}


def questions(n=5):
    return [{"id": f"q{i}", "kind": "mcq", "text": f"Berapa {i}?", "options": ["1", "2"], "key": 0,
             "explanation": "x", "ditinjau_guru": False} for i in range(n)]


def pack(**changes):
    value = {"version": 1, "chapter": "bilangan-bulat", "language": "id", "questions": questions()}
    value.update(changes)
    return value


class BuildIndexTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.root = self.dir.name
        self.content = os.path.join(self.root, "content")
        self.out = os.path.join(self.root, "build", "latihan")
        os.makedirs(os.path.join(self.content, "packs"))

    def tearDown(self):
        self.dir.cleanup()

    def build(self, raw, chapter=CHAPTER):
        with open(os.path.join(self.content, "chapters.json"), "w") as f:
            json.dump([chapter], f)
        with open(os.path.join(self.content, "packs", chapter["id"] + ".json"), "w") as f:
            f.write(raw if isinstance(raw, str) else json.dumps(raw))
        return build_index.main([self.content, self.out])

    def test_good_pack_is_indexed_with_matching_hash(self):
        self.assertEqual(0, self.build(pack()))
        with open(os.path.join(self.out, "index.json")) as f:
            entry = json.load(f)["chapters"][0]
        name = entry["url"].rsplit("/", 1)[1]
        with open(os.path.join(self.out, "release", name), "rb") as f:
            data = f.read()
        self.assertEqual(hashlib.sha256(data).hexdigest(), entry["sha256"])
        self.assertEqual(len(data), entry["bytes"])
        self.assertEqual(f"bilangan-bulat.{entry['sha256'][:8]}.json", name)

    def test_corrupt_json_is_refused(self):
        self.assertEqual(1, self.build('{"version": 1, "chap'))
        self.assertFalse(os.path.exists(os.path.join(self.out, "index.json")))

    def test_wrong_chapter_is_refused(self):
        self.assertEqual(1, self.build(pack(chapter="lain")))

    def test_wrong_language_for_the_track_is_refused(self):
        self.assertEqual(1, self.build(pack(language="en")))
        english = dict(CHAPTER, id="algebra", track="IGCSE", grade=None)
        self.assertEqual(1, self.build(pack(chapter="algebra", language="id"), english))
        self.assertEqual(0, self.build(pack(chapter="algebra", language="en"), english))

    def test_empty_or_too_few_questions_are_refused(self):
        self.assertEqual(1, self.build(pack(questions=[])))
        self.assertEqual(1, self.build(pack(questions=questions(4))))
        self.assertEqual(1, self.build(pack(questions=questions(61))))

    def test_bad_question_is_refused(self):
        for change in [{"key": True}, {"key": 2}, {"key": -1}, {"options": ["1"]}, {"options": ["1", 2]}, {"ditinjau_guru": "no"}]:
            with self.subTest(change=change):
                qs = questions()
                qs[0].update(change)
                self.assertEqual(1, self.build(pack(questions=qs)))

    def test_rebuild_removes_old_release_files_but_keeps_the_out_folder(self):
        self.assertEqual(0, self.build(pack()))
        keep = os.path.join(self.out, "notes.txt")
        with open(keep, "w") as f:
            f.write("mine")
        self.assertEqual(0, self.build(pack(questions=questions(6))))
        self.assertEqual(1, len(os.listdir(os.path.join(self.out, "release"))))
        self.assertTrue(os.path.exists(keep))


if __name__ == "__main__":
    unittest.main()
