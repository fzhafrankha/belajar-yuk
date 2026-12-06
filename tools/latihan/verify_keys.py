"""Check every numeric answer key in content/latihan against an independent calculation.

Usage: python3 -I tools/latihan/verify_keys.py [content/latihan]

Content files are untrusted data: they are read as JSON and each "expr" is walked node by node
against an allow-list. Nothing is ever passed to eval/exec/compile.
"""
import ast
import json
import math
import operator
import os
import re
import sys
from fractions import Fraction

DEFAULT_ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "content", "latihan"))
MAX_EXPR_LENGTH = 200
MAX_EXPONENT = 64
MAX_BITS = 10_000  # no intermediate value may be bigger, so nested powers cannot hang the check
EPSILON = Fraction(1, 10 ** 9)
MINUS = "−"
EN_DASH = "–"

BINARY = {ast.Add: operator.add, ast.Sub: operator.sub, ast.Mult: operator.mul,
          ast.Div: operator.truediv, ast.Mod: operator.mod, ast.Pow: operator.pow}
FUNCTIONS = {"Fraction": Fraction, "sqrt": math.sqrt}
CONSTANTS = {"pi": math.pi}

# One number in an option: optional sign (not glued to a word), a fraction a/b, or a decimal/thousands-grouped number.
NUMBER = re.compile(
    r"(?:(?<!\w)[-" + MINUS + EN_DASH + r"](?=\d))?"
    r"(?:\d+/\d+|\d{1,3}(?:[.,]\d{3})+(?:[.,]\d+)?|\d+(?:[.,]\d+)?)"
)


def evaluate(expr):
    """Value of a small arithmetic expression; ValueError for anything outside the allow-list."""
    if not isinstance(expr, str) or len(expr) > MAX_EXPR_LENGTH:
        raise ValueError("expression missing or too long")
    try:
        return _walk(ast.parse(expr, mode="eval").body)
    except (SyntaxError, ArithmeticError, TypeError, MemoryError, RecursionError) as e:
        raise ValueError(f"cannot evaluate {expr!r}: {e}") from e


def _bits(value):
    if isinstance(value, int):
        return value.bit_length()
    if isinstance(value, Fraction):
        return max(value.numerator.bit_length(), value.denominator.bit_length())
    return 0  # floats are bounded by their own range


def _checked(value):
    if _bits(value) > MAX_BITS:
        raise ValueError("number too large")
    return value


def _walk(node):
    if isinstance(node, ast.Constant) and type(node.value) in (int, float):
        return _checked(node.value)
    if isinstance(node, ast.Name) and node.id in CONSTANTS:
        return CONSTANTS[node.id]
    if isinstance(node, ast.UnaryOp) and isinstance(node.op, (ast.USub, ast.UAdd)):
        value = _walk(node.operand)
        return -value if isinstance(node.op, ast.USub) else value
    if isinstance(node, ast.BinOp) and type(node.op) in BINARY:
        left, right = _walk(node.left), _walk(node.right)
        if isinstance(node.op, ast.Pow):
            if abs(right) > MAX_EXPONENT:
                raise ValueError("exponent too large")
            if isinstance(right, int) and _bits(left) * abs(right) > MAX_BITS:
                raise ValueError("number too large")  # decided before the power is computed
        return _checked(BINARY[type(node.op)](left, right))
    if isinstance(node, ast.Call) and isinstance(node.func, ast.Name) and node.func.id in FUNCTIONS and not node.keywords:
        return _checked(FUNCTIONS[node.func.id](*[_walk(a) for a in node.args]))
    raise ValueError(f"{type(node).__name__} is not allowed")


def option_numbers(text, language):
    """Every number in an option as (value, decimals); decimals is None for a fraction.

    Indonesian ("id") writes 1.000 for a thousand and 0,5 for a half; English ("en") the other way round.
    """
    thousands, decimal = (".", ",") if language == "id" else (",", ".")
    found = []
    for m in NUMBER.finditer(text):
        token = m.group(0)
        sign = -1 if token[0] in "-" + MINUS + EN_DASH else 1
        token = token.lstrip("-" + MINUS + EN_DASH)
        if "/" in token:
            num, den = token.split("/")
            if int(den) == 0:
                return None  # treated as ambiguous by the caller
            found.append((sign * Fraction(int(num), int(den)), None))
            continue
        token = re.sub(re.escape(thousands) + r"(?=\d{3}(?!\d))", "", token)  # grouping, not a decimal point
        if len(re.findall(r"[.,]", token)) > 1:
            return None
        token = token.replace(",", ".")
        decimals = len(token.split(".")[1]) if "." in token else 0
        found.append((sign * Fraction(token), decimals))
    return found


def matches(value, option, language="id"):
    """True when value equals the single number in option. None when option has no or several numbers."""
    numbers = option_numbers(option, language)
    if numbers is None or len(numbers) != 1:
        return None
    expected, decimals = numbers[0]
    try:
        exact = Fraction(value).limit_denominator(10 ** 12)
    except (TypeError, ValueError, OverflowError):
        return False
    if not decimals:  # integers and fractions must be exact
        return abs(exact - expected) <= EPSILON
    # A decimal option is right when the exact value rounds (half up) to it at that precision.
    scale = 10 ** decimals
    rounded = math.floor(exact * scale + Fraction(1, 2) + EPSILON)
    return rounded == expected * scale


def describe(value):
    try:
        return f"{float(value):g}"
    except OverflowError:
        return "a very large number"


def _load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def verify_pack(pack, checks, name):
    problems = []
    by_id = {}
    for row in checks:
        if not isinstance(row, dict) or row.get("id") in by_id:
            problems.append(f"{name}: bad or repeated check row {row!r}")
            continue
        by_id[row.get("id")] = row
    known = {q.get("id") for q in pack["questions"]}
    for qid in by_id.keys() - known:
        problems.append(f"{name}: check for unknown question '{qid}'")
    for q in pack["questions"]:
        qid = q["id"]
        row = by_id.get(qid)
        if row is None:
            if any(ch.isdigit() for ch in q["text"] + "".join(q["options"])):
                problems.append(f"{name}/{qid}: has numbers but no checks row")
            continue
        if row.get("expr") is None:
            if not str(row.get("note") or "").strip():
                problems.append(f"{name}/{qid}: null expr needs a note")
            continue
        key = q["key"]
        if type(key) is not int or not 0 <= key < len(q["options"]):
            problems.append(f"{name}/{qid}: key {key!r} is not an index into the options")
            continue
        try:
            value = evaluate(row["expr"])
        except ValueError as e:
            problems.append(f"{name}/{qid}: {e}")
            continue
        option = q["options"][key]
        result = matches(value, option, pack.get("language"))
        if result is None:
            problems.append(f"{name}/{qid}: AMBIGUOUS key option {option!r} (needs exactly one number); use expr null with a note")
        elif not result:
            problems.append(f"{name}/{qid}: expr gives {describe(value)} but the key says {option!r}")
    return problems


def main(argv):
    root = argv[0] if argv else DEFAULT_ROOT
    packs_dir = os.path.join(root, "packs")
    problems = []
    names = sorted(f for f in os.listdir(packs_dir) if f.endswith(".json")) if os.path.isdir(packs_dir) else []
    for filename in names:
        chapter = filename[: -len(".json")]
        try:
            pack = _load(os.path.join(packs_dir, filename))
            check_path = os.path.join(root, "checks", filename)
            checks = _load(check_path) if os.path.exists(check_path) else []
            problems += verify_pack(pack, checks, chapter)
        except (OSError, ValueError, KeyError, TypeError, IndexError) as e:
            problems.append(f"{chapter}: unreadable ({type(e).__name__}: {e})")
    for p in problems:
        print(p, file=sys.stderr)
    print(f"{len(names)} pack(s), {len(problems)} problem(s)")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
