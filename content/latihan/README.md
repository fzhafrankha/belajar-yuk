# Practice packs (latihan)

Questions for the app's practice mode. Everything here is data: the tools read it as JSON and never run it.

## Layout

- `chapters.json`: list of `{"id", "track", "subject", "grade", "title": {"id", "en"}, "syllabus"}`.
  `id` matches `[a-z0-9-]{3,60}`, `track` is `MERDEKA`, `IGCSE` or `ALEVEL`, `grade` is a number or `null`,
  `syllabus` names the official syllabus the chapter follows. Not published.
- `packs/<id>.json`: the pack the app downloads: `{"version": 1, "chapter", "language", "questions": [...]}`.
  `language` is `id` for `MERDEKA`, `en` for `IGCSE` and `ALEVEL`. At least 10 questions. Each question:
  `{"id", "kind": "mcq", "text", "options", "key", "explanation", "ditinjau_guru": false}`.
  `ditinjau_guru` stays `false` until a teacher has reviewed the question.
- `checks/<id>.json`: not published. One row per question that contains a number:
  `{"id": "<questionId>", "expr": "<expression>" | null, "note": "<why, when expr is null>"}`.
  `expr` may use numbers, `+ - * / ** %`, parentheses, unary minus, `Fraction(a, b)`, `sqrt(x)` and `pi`.

How `verify_keys.py` reads the keyed option: it must contain exactly one number (an option with none or
several, such as `x = 2 atau x = 7` or `2x+3`, is reported as AMBIGUOUS: give it `"expr": null` and a `note`).
`−5` and `-5` are both negative. In `id` packs `1.000` is one thousand and `0,5` is a half; in `en` packs
`1,000` is one thousand and `0.5` is a half. An integer or fraction option must equal the expression exactly;
a decimal option must equal the expression rounded (half up) to the option's own number of decimals.
Expressions may not produce numbers beyond 10,000 bits (nested powers are refused).

## Commands

Run from the repository root.

```
python3 -I -m unittest discover -s tools/latihan -p 'test_*.py'
python3 -I tools/latihan/verify_keys.py
python3 -I tools/latihan/build_index.py
./gradlew --max-workers=2 :app:testDebugUnitTest --tests '*ContentPacksTest'
```

`verify_keys.py` exits 1 when an expression disagrees with the keyed option, is not allowed, or when a
question with numbers has no `checks` row. `build_index.py` writes `build/latihan/index.json` and the
renamed pack copies in `build/latihan/release/` (git-ignored). Upload the copies to the `latihan-v1`
release and `index.json` to the `latihan-index` release.
