# /// script
# requires-python = ">=3.10"
# dependencies = ["openpyxl"]
# ///
"""Send the app's text to native speakers in Excel, and bring their corrections back.

  uv run scripts/translations.py export [--ids id1,id2] [--out translations.xlsx]
  uv run scripts/translations.py import translations.xlsx
"""

import argparse
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from openpyxl import Workbook, load_workbook
from openpyxl.styles import Alignment, Font

ROOT = Path(__file__).resolve().parent.parent
# The screens' text, for both phones (Compose resources), and the text only Android shows: notifications, the
# widget (Android resources). A few ids are in both; a correction goes to every copy.
SCREENS = ROOT / "shared/src/commonMain/composeResources"
ANDROID = ROOT / "app/src/main/res"
LANGUAGES = {
    "as": "Assamese", "bn": "Bengali", "brx": "Bodo", "my": "Burmese", "zh": "Chinese", "doi": "Dogri",
    "fr": "French", "de": "German", "gu": "Gujarati", "hi": "Hindi", "ja": "Japanese", "kn": "Kannada",
    "ks": "Kashmiri", "kok": "Konkani", "ko": "Korean", "mai": "Maithili", "ml": "Malayalam",
    "mni": "Manipuri", "mr": "Marathi", "ne": "Nepali", "or": "Odia", "pt": "Portuguese", "pa": "Punjabi",
    "ru": "Russian", "sa": "Sanskrit", "sat": "Santali", "sd": "Sindhi", "es": "Spanish", "ta": "Tamil",
    "te": "Telugu", "th": "Thai", "ur": "Urdu",
}  # fmt: skip
HEADER = ["Id", "Where it appears", "English", "Translation", "Correction"]
PLACEHOLDER = re.compile(r"%(\d+\$)?[-#+ 0,(]*\d*(\.\d+)?[a-zA-Z%]")


def folder(root, code):
    return root / (f"values-b+{code}" if len(code) == 3 else f"values-{code}")


def folders(code):
    """The language's folders: the screens' first, then Android's."""
    return [folder(root, code) for root in (SCREENS, ANDROID)]


def unescape(text, root):
    if root == SCREENS:
        # Compose resources only read \\n, \\t, \\uXXXX and \\\\; everything else is as written.
        special = {"n": "\n", "t": "\t", "\\": "\\"}
        text = re.sub(r"\\(u[0-9a-fA-F]{4}|[nt\\])", lambda m: special.get(m[1]) or chr(int(m[1][1:], 16)), text or "")
        return text.strip()
    return re.sub(r"\\(.)", lambda m: "\n" if m[1] == "n" else m[1], text or "").strip()


def escape(text, root):
    if root == SCREENS:
        text = text.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t")
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    text = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    text = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    return "\\" + text if text[:1] in "@?" else text


def read_all(directories):
    """{row id: (file name, text)} for every translatable string in a language's folders. The first copy wins."""
    rows = {}
    for directory in directories:
        for row_id, row in read(directory).items():
            rows.setdefault(row_id, row)
    return rows


def read(directory):
    """{row id: (file name, text)} for every translatable string in one values folder."""
    root = directory.parent
    rows = {}
    for path in sorted(directory.glob("strings*.xml")):
        for el in ET.parse(path).getroot():
            name = el.get("name")
            if el.get("translatable") == "false":
                continue
            if el.tag == "string":
                rows[name] = (path.name, unescape("".join(el.itertext()), root))
            for i, item in enumerate(el.findall("item")):
                key = item.get("quantity") if el.tag == "plurals" else str(i)
                rows[f"{name}#{key}"] = (path.name, unescape("".join(item.itertext()), root))
    return rows


def where(file_name):
    stem = file_name.removesuffix(".xml").removeprefix("strings").lstrip("_")
    return stem.capitalize() or "Everywhere"


def english_for(english, row_id):
    """The English (file name, text) for a row. A plural form English lacks, such as Russian "few", gets "other"."""
    name, _, key = row_id.partition("#")
    return english.get(row_id) or (english.get(f"{name}#other") if key else None)


def rows(english, translated):
    """(row id, file name, English text) in English order. Plurals list the forms the language itself uses."""
    done = set()
    for row_id, (file_name, text) in english.items():
        name, _, key = row_id.partition("#")
        if not key or key.isdigit():
            yield row_id, file_name, text
        elif name not in done:
            done.add(name)
            own = [k for k in translated if k.partition("#")[0] == name] or [k for k in english if k.partition("#")[0] == name]
            for k in own:
                yield k, file_name, english_for(english, k)[1]


def export(ids, out):
    english = read_all([SCREENS / "values", ANDROID / "values"])
    wanted = set(ids.split(",")) if ids else None
    book = Workbook()
    book.remove(book.active)
    for code, language in LANGUAGES.items():
        if not any(f.is_dir() for f in folders(code)):
            continue
        translated = read_all(folders(code))
        sheet = book.create_sheet(language)
        sheet.append(HEADER)
        for row_id, file_name, text in rows(english, translated):
            if wanted is None or row_id.split("#")[0] in wanted:
                sheet.append([row_id, where(file_name), text, translated.get(row_id, ("", ""))[1], ""])
        for cell in sheet[1]:
            cell.font = Font(bold=True)
        for row in sheet.iter_rows():
            for cell in row:
                cell.alignment = Alignment(wrap_text=True, vertical="top")
        for column, width in zip("ABCDE", [28, 16, 45, 45, 45]):
            sheet.column_dimensions[column].width = width
        sheet.freeze_panes = "A2"
    book.save(out)
    print(f"Wrote {len(book.sheetnames)} languages to {out}")


def replace(source, row_id, text):
    """Swap one string's text inside the raw file, leaving every other byte alone. None if not found."""
    name, _, key = row_id.partition("#")
    if not key:
        pattern = rf'(<string name="{re.escape(name)}"[^>]*>)(.*?)(</string>)'
        new, count = re.subn(pattern, lambda m: m[1] + text + m[3], source, count=1, flags=re.S)
        return new if count else None
    block = re.search(rf'<(plurals|string-array) name="{re.escape(name)}"[^>]*>.*?</\1>', source, re.S)
    if not block:
        return None
    items = list(re.finditer(r"(<item[^>]*>)(.*?)(</item>)", block[0], re.S))
    match = next((m for i, m in enumerate(items) if f'quantity="{key}"' in m[1] or str(i) == key), None)
    if not match:
        return None
    start = block.start() + match.start(2)
    return source[:start] + text + source[block.start() + match.end(2) :]


def placeholders(text):
    return sorted(m[0] for m in PLACEHOLDER.finditer(text))


def check(code, row_id, correction, english):
    if not code:
        return "the sheet name is not a known language"
    if not english_for(english, row_id):
        return "no such id in the English text"
    wanted = placeholders(english_for(english, row_id)[1])
    if placeholders(correction) != wanted:
        return f"must keep exactly these %-codes: {' '.join(wanted) or 'none'}"
    return None


def import_(xlsx):
    english = read_all([SCREENS / "values", ANDROID / "values"])
    codes = {language: code for code, language in LANGUAGES.items()}
    problems = 0
    for sheet in load_workbook(xlsx).worksheets:
        code, done = codes.get(sheet.title), 0
        files = [path for f in folders(code) for path in sorted(f.glob("strings*.xml"))] if code else []
        sources = {path: path.read_text(encoding="utf-8") for path in files}
        for number, (row_id, _, _, _, correction) in enumerate(sheet.iter_rows(min_row=2, values_only=True), 2):
            if not correction or not str(correction).strip():
                continue
            correction = str(correction).strip()
            problem = check(code, row_id, correction, english)
            if not problem:
                problem = f"not found in {folder(SCREENS, code).name}"
                found = False
                for path, source in sources.items():
                    new = replace(source, row_id, escape(correction, path.parent.parent))
                    if new is not None:
                        sources[path], found, problem = new, True, None
                done += found
            if problem:
                print(f"Skipped {sheet.title} row {number} ({row_id}): {problem}")
                problems += 1
        for path, source in sources.items():
            if source != path.read_text(encoding="utf-8"):
                path.write_text(source, encoding="utf-8")
        print(f"{sheet.title}: {done} corrections")
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    export_args = commands.add_parser("export")
    export_args.add_argument("--ids")
    export_args.add_argument("--out", default="translations.xlsx")
    commands.add_parser("import").add_argument("xlsx")
    args = parser.parse_args()
    export(args.ids, args.out) if args.command == "export" else import_(args.xlsx)
