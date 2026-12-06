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
MAX_EXPONENT = 64  # keeps 9**9**9 from hanging the check
NUMBER = re.compile(r"-?\d+(?:[.,]\d+)?(?:/\d+)?")

BINARY = {ast.Add: operator.add, ast.Sub: operator.sub, ast.Mult: operator.mul,
          ast.Div: operator.truediv, ast.Mod: operator.mod, ast.Pow: operator.pow}
FUNCTIONS = {"Fraction": Fraction, "sqrt": math.sqrt}
CONSTANTS = {"pi": math.pi}


def evaluate(expr):
    """Value of a small arithmetic expression; ValueError for anything outside the allow-list."""
    if not isinstance(expr, str) or len(expr) > MAX_EXPR_LENGTH:
        raise ValueError("expression missing or too long")
    try:
        tree = ast.parse(expr, mode="eval")
        return _walk(tree.body)
    except (SyntaxError, ArithmeticError, TypeError) as e:
        raise ValueError(f"cannot evaluate {expr!r}: {e}") from e


def _walk(node):
    if isinstance(node, ast.Constant) and type(node.value) in (int, float):
        return node.value
    if isinstance(node, ast.Name) and node.id in CONSTANTS:
        return CONSTANTS[node.id]
    if isinstance(node, ast.UnaryOp) and isinstance(node.op, (ast.USub, ast.UAdd)):
        value = _walk(node.operand)
        return -value if isinstance(node.op, ast.USub) else value
    if isinstance(node, ast.BinOp) and type(node.op) in BINARY:
        left, right = _walk(node.left), _walk(node.right)
        if isinstance(node.op, ast.Pow) and abs(right) > MAX_EXPONENT:
            raise ValueError("exponent too large")
        return BINARY[type(node.op)](left, right)
    if isinstance(node, ast.Call) and isinstance(node.func, ast.Name) and node.func.id in FUNCTIONS and not node.keywords:
        return FUNCTIONS[node.func.id](*[_walk(a) for a in node.args])
    raise ValueError(f"{type(node).__name__} is not allowed")


def option_number(text):
    """First number in an option as (value, decimals): '3/4', '1,5', '-2', '8 cm'. None if there is none."""
    m = NUMBER.search(text)
    if not m:
        return None
    token = m.group(0).replace(",", ".")
    if "/" in token:
        num, den = token.split("/")
        return (Fraction(num) / Fraction(den), None) if int(den) else None
    decimals = len(token.split(".")[1]) if "." in token else 0
    return Fraction(token), decimals


def matches(value, option):
    parsed = option_number(option)
    if parsed is None:
        return False
    expected, decimals = parsed
    # An option rounded to d decimals is right when the exact value rounds to it.
    tolerance = 0 if decimals is None else Fraction(1, 2 * 10 ** decimals)
    try:
        return abs(Fraction(value).limit_denominator(10 ** 12) - expected) <= tolerance + Fraction(1, 10 ** 9)
    except (TypeError, ValueError, OverflowError):
        return False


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
        try:
            value = evaluate(row["expr"])
        except ValueError as e:
            problems.append(f"{name}/{qid}: {e}")
            continue
        if not matches(value, q["options"][q["key"]]):
            problems.append(f"{name}/{qid}: expr gives {float(value):g} but the key says {q['options'][q['key']]!r}")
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
