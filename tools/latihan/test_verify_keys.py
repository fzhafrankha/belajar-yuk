import json
import os
import tempfile
import unittest

import verify_keys


def write(root, name, data):
    path = os.path.join(root, name)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f)


def question(qid="q1", text="Berapa 2 pangkat 3?", options=("6", "8", "9"), key=1):
    return {"id": qid, "kind": "mcq", "text": text, "options": list(options), "key": key,
            "explanation": "x", "ditinjau_guru": False}


class VerifyKeysTest(unittest.TestCase):
    def run_check(self, questions, checks):
        with tempfile.TemporaryDirectory() as root:
            write(root, "packs/bab-satu.json", {"version": 1, "chapter": "bab-satu", "language": "id", "questions": questions})
            if checks is not None:
                write(root, "checks/bab-satu.json", checks)
            return verify_keys.main([root])

    def test_matching_expression_passes(self):
        self.assertEqual(0, self.run_check([question()], [{"id": "q1", "expr": "2**3"}]))

    def test_mismatch_exits_1(self):
        self.assertEqual(1, self.run_check([question()], [{"id": "q1", "expr": "2**2"}]))

    def test_fraction_and_decimal_options(self):
        qs = [question("q1", "Hitung.", ("1/2", "3/4"), 1), question("q2", "Hitung.", ("1,5", "2,5"), 0)]
        checks = [{"id": "q1", "expr": "Fraction(1, 2) + Fraction(1, 4)"}, {"id": "q2", "expr": "3 / 2"}]
        self.assertEqual(0, self.run_check(qs, checks))

    def test_rounded_option_matches(self):
        qs = [question("q1", "Hitung.", ("3.14", "3.15"), 0)]
        self.assertEqual(0, self.run_check(qs, [{"id": "q1", "expr": "pi"}]))

    def test_sqrt(self):
        qs = [question("q1", "Hitung.", ("4", "5"), 0)]
        self.assertEqual(0, self.run_check(qs, [{"id": "q1", "expr": "sqrt(16)"}]))

    def test_hostile_expressions_are_rejected(self):
        for expr in ["__import__('os').system('x')", "open('x')", "().__class__", "[1][0]", "[x for x in (1,)]",
                     "lambda: 1", "'8'", "9**9**9", "Fraction.from_float(1)", "sqrt(x=4)", "True"]:
            with self.subTest(expr=expr):
                with self.assertRaises(ValueError):
                    verify_keys.evaluate(expr)
                self.assertEqual(1, self.run_check([question()], [{"id": "q1", "expr": expr}]))

    def test_numeric_question_without_check_exits_1(self):
        self.assertEqual(1, self.run_check([question()], None))
        self.assertEqual(1, self.run_check([question()], []))

    def test_null_expr_needs_a_note(self):
        self.assertEqual(0, self.run_check([question()], [{"id": "q1", "expr": None, "note": "pilihan langsung dari teks"}]))
        self.assertEqual(1, self.run_check([question()], [{"id": "q1", "expr": None}]))

    def test_question_without_digits_needs_no_check(self):
        q = question("q1", "Ibu kota Indonesia?", ("Jakarta", "Bandung"), 0)
        self.assertEqual(0, self.run_check([q], None))

    def test_check_for_unknown_question_exits_1(self):
        self.assertEqual(1, self.run_check([question()], [{"id": "q1", "expr": "8"}, {"id": "zz", "expr": "1"}]))


if __name__ == "__main__":
    unittest.main()
