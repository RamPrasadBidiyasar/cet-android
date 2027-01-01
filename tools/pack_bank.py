"""Packs App-Data/question_bank_v2.json and App-Data/past_papers.json into app/src/main/assets/bank.tsv.

The past papers (set "past_paper", papers 201-211) come after the bank. A question the board cancelled has answer index
-1; a question marked "figure" needs the picture app/src/main/assets/figures/<id>.png.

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
PAST = SRC.with_name('past_papers.json')
OUT = HERE.parent / 'app/src/main/assets/bank.tsv'
FIGURES = OUT.parent / 'figures'
US, RS = '\u001f', '\u001e'

CIVIC_TOPICS = {
    unicodedata.normalize('NFC', 'नागरिक कर्तव्य एवं नैतिक मूल्य'),
    unicodedata.normalize('NFC', 'अनुचित साधन अधिनियम 2022'),
}


def split_subject(code, subject, topic):
    """Separates Civic Duties & Unfair Means Act out of Current Affairs ('ca' -> 'ca' + 'civic')."""
    if code != 'ca':
        return code, subject
    if unicodedata.normalize('NFC', topic or '') in CIVIC_TOPICS:
        return 'civic', 'नागरिक कर्तव्य एवं अनुचित साधन अधिनियम'
    return 'ca', 'Current Affairs (समसामयिकी)'


def clean(s):
    s = unicodedata.normalize('NFC', '' if s is None else str(s))
    return s.replace('\t', '\u001d').replace('\r', '').replace('\n', '\\n').replace(US, ' ').replace(RS, ' ')


def display_problems(q):
    """Reasons the app would show this question incompletely; empty when it is fine."""
    out = []
    table = q.get('table') or []
    if table and any(len(row) != 2 for row in table):
        out.append('table rows must have 2 cells (List-I, List-II)')
    if q.get('format') == 'match_following' and table and len(table) < 3:
        out.append('match table has fewer than 2 pairs')
    text = ' '.join([q.get('question') or ''] + list(q.get('statements') or []) + list(q.get('options') or []))
    if '\n|' in (q.get('question') or ''):
        out.append('markdown table inside the question text')
    if '\n' in (q.get('question') or ''):
        out.append('line breaks inside the question text (put lines in statements)')
    if q.get('figure') and not (FIGURES / f"{q['id']}.png").exists():
        out.append('figure picture is missing')
    if '`' in text:
        out.append('backticks')
    return out


def main():
    qs = json.loads((pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else SRC).read_text(encoding='utf-8'))
    qs += json.loads(PAST.read_text(encoding='utf-8'))
    if len({q['id'] for q in qs}) != len(qs):
        sys.exit('two questions have the same id')
    bad = [(q['id'], r) for q in qs for r in display_problems(q)]
    if bad:
        for i, r in bad[:20]:
            print(f'{i}: {r}')
        sys.exit(f'{len(bad)} display problems; fix the bank before packing')
    lines = []
    for q in qs:
        code, subj = split_subject(q['subject_code'], q['subject'], q.get('topic'))
        table = RS.join(US.join(clean(c) for c in row) for row in (q.get('table') or []))
        f = [q['id'], q['set'], q.get('paper') or 0, q.get('q_no') or 0, code, subj,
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
