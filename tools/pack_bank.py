"""Packs App-Data/question_bank_v2.json into app/src/main/assets/bank.tsv.

One line per question, 16 tab-separated fields in this order:
id, set, paper, q_no, subject_code, subject, topic, format, question, statements, table, options,
answer_index, answer_text, explanation, source, pyq
(17 columns: pyq is the last.) Lists are joined with U+001F, table rows with U+001E (cells U+001F).
Inside text, a tab becomes U+001D and a newline becomes the two characters backslash-n.
All text is NFC-normalised. Run: python3 -I tools/pack_bank.py
"""
import json
import pathlib
import sys
import unicodedata

HERE = pathlib.Path(__file__).resolve().parent
SRC = pathlib.Path('/Users/B0296099/Documents/Learning/CET-college/App-Data/question_bank_v2.json')
OUT = HERE.parent / 'app/src/main/assets/bank.tsv'
US, RS = '\u001f', '\u001e'


def clean(s):
    s = unicodedata.normalize('NFC', '' if s is None else str(s))
    return s.replace('\t', '\u001d').replace('\r', '').replace('\n', '\\n').replace(US, ' ').replace(RS, ' ')


def main():
    qs = json.loads((pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else SRC).read_text(encoding='utf-8'))
    lines = []
    for q in qs:
        table = RS.join(US.join(clean(c) for c in row) for row in (q.get('table') or []))
        f = [q['id'], q['set'], q.get('paper') or 0, q.get('q_no') or 0, q['subject_code'], q['subject'],
             q.get('topic') or '', q['format'], q['question'], US.join(clean(x) for x in q.get('statements') or []),
             table, US.join(clean(x) for x in q.get('options') or []),
             q['answer_index'] if q.get('options') else -1, q.get('answer_text') or '',
             q.get('explanation') or '', q.get('source') or '', 1 if q.get('pyq') else 0]
        lines.append('\t'.join(x if i in (9, 10, 11) else clean(x) for i, x in enumerate(f)))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text('\n'.join(lines) + '\n', encoding='utf-8')
    print(f'{len(lines)} questions -> {OUT} ({OUT.stat().st_size // 1024} KB)')


if __name__ == '__main__':
    main()
