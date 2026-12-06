import json
import os
import tempfile
import time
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


NESTED_POWER = "(((((((((9)**64)**64)**64)**64)**64)**64)**64)**64)**64"


class VerifyKeysTest(unittest.TestCase):
    def run_check(self, questions, checks, language="id"):
        with tempfile.TemporaryDirectory() as root:
            write(root, "packs/bab-satu.json", {"version": 1, "chapter": "bab-satu", "language": language, "questions": questions})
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

    def one(self, option, expr, language="id"):
        return self.run_check([question("q1", "Hitung.", (option, "zzz"), 0)], [{"id": "q1", "expr": expr}], language)

    def test_nested_powers_fail_fast(self):
        start = time.monotonic()
        with self.assertRaises(ValueError):
            verify_keys.evaluate(NESTED_POWER)
        self.assertEqual(1, self.run_check([question()], [{"id": "q1", "expr": NESTED_POWER}]))
        self.assertLess(time.monotonic() - start, 1)

    def test_huge_exact_value_does_not_crash_the_message(self):
        expr = "*".join(["10**64"] * 28)
        self.assertEqual("a very large number", verify_keys.describe(verify_keys.evaluate(expr)))
        self.assertEqual(1, self.run_check([question()], [{"id": "q1", "expr": expr}]))

    def test_unicode_minus_keeps_its_sign(self):
        self.assertEqual(0, self.one("\u22125", "-5"))
        self.assertEqual(1, self.one("\u22125", "5"))
        self.assertEqual(0, self.one("-5", "-5"))

    def test_integer_option_must_be_exact(self):
        self.assertEqual(0, self.one("3", "3"))
        self.assertEqual(0, self.one("3 cm", "sqrt(9)"))
        self.assertEqual(1, self.one("3", "2.5"))
        self.assertEqual(1, self.one("3", "2.6"))

    def test_decimal_option_is_compared_at_its_precision(self):
        self.assertEqual(0, self.one("1,5", "1.54"))
        self.assertEqual(1, self.one("1,5", "1.6"))
        self.assertEqual(1, self.one("1,5", "1.4"))

    def test_indonesian_thousands_and_decimal_comma(self):
        self.assertEqual(0, self.one("1.000", "10**3"))
        self.assertEqual(1, self.one("1.000", "1"))
        self.assertEqual(0, self.one("Rp 1.500", "1500"))
        self.assertEqual(1, self.one("Rp 1.500", "1.5"))
        self.assertEqual(0, self.one("0,5", "1/2"))
        self.assertEqual(0, self.one("1.000.000", "10**6"))

    def test_english_thousands_and_decimal_point(self):
        self.assertEqual(0, self.one("1,000", "10**3", "en"))
        self.assertEqual(1, self.one("1,000", "1", "en"))
        self.assertEqual(0, self.one("0.5", "1/2", "en"))

    def test_option_with_zero_or_several_numbers_is_ambiguous(self):
        for option in ["x = 2 atau x = 7", "2x+3", "tidak ada", "2-7"]:
            with self.subTest(option=option):
                self.assertIsNone(verify_keys.matches(2, option))
                self.assertEqual(1, self.one(option, "2"))

    def test_ambiguous_option_may_use_a_null_expr_with_a_note(self):
        q = question("q1", "Hitung.", ("x = 2 atau x = 7", "zzz"), 0)
        self.assertEqual(0, self.run_check([q], [{"id": "q1", "expr": None, "note": "dua akar, dicek manual"}]))

    def test_bad_key_is_rejected(self):
        for key in [True, -1, 3, "1", 1.0]:
            with self.subTest(key=key):
                self.assertEqual(1, self.run_check([question(key=key)], [{"id": "q1", "expr": "8"}]))


if __name__ == "__main__":
    unittest.main()
