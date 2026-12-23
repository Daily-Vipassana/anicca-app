# Writes the iPhone widget's colours and words from the Android sources. Do not edit the outputs by hand.
#   AniccaWidget/Palette.swift          from design/system/tokens.json
#   AniccaWidget/Localizable.xcstrings  from the strings*.xml of every language: the screens' text in
#                                       shared/src/commonMain/composeResources/ and Android's own in app/src/main/res/
# Run from the repo root: python3 iosApp/scripts/gen_widget_resources.py
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
# The screens' text first, then the text only Android shows (the widget's description).
RES = [ROOT / 'shared/src/commonMain/composeResources', ROOT / 'app/src/main/res']
OUT = ROOT / 'iosApp/AniccaWidget'

# The Android strings the widget uses.
STRINGS = ['home_app_name', 'widget_description', 'home_streak', 'widget_day_done', 'widget_day_not_done']
PLURALS = ['home_streak_weeks']
ARRAYS = ['home_day_letters']


def palette():
    colors = json.loads((ROOT / 'design/system/tokens.json').read_text())['color']
    night = colors['night']
    light = {k: v['value'] for k, v in colors.items() if isinstance(v, dict) and v.get('value', '').startswith('#')}

    def hex_color(h):
        return f'Color(hex: 0x{h[1:].upper()})'

    lines = ['// Generated from design/system/tokens.json by iosApp/scripts/gen_widget_resources.py. Do not edit.',
             'import SwiftUI', '', 'struct Palette {']
    lines += [f'    let {k}: Color' for k in light]
    for name, pick in (('light', lambda k: light[k]), ('night', lambda k: night.get(k, {}).get('value', light[k]))):
        args = ', '.join(f'{k}: {hex_color(pick(k))}' for k in light)
        lines.append(f'    static let {name} = Palette({args})')
    lines += ['}', '', 'extension Color {', '    init(hex: UInt32) {',
              '        self.init(red: Double(hex >> 16 & 0xFF) / 255, green: Double(hex >> 8 & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)',
              '    }', '}', '']
    (OUT / 'Palette.swift').write_text('\n'.join(lines))


def language(folder):
    """values -> en, values-b+brx -> brx, values-zh -> zh-Hans. None for folders that are not a language."""
    if folder == 'values':
        return 'en'
    code = folder[len('values-'):]
    if code.startswith('b+'):
        code = code[2:].replace('+', '-')
    if code == 'zh':
        return 'zh-Hans'
    return code if re.fullmatch(r'[a-z]{2,3}', code) else None


def text(node):
    value = ''.join(node.itertext()).strip()
    if len(value) >= 2 and value[0] == value[-1] == '"':
        value = value[1:-1]
    value = value.replace("\\'", "'").replace('\\"', '"').replace('\\n', '\n')
    # Android %1$s / %1$d to Apple %1$@ / %1$lld.
    return re.sub(r'%(\d+\$)?d', r'%\1lld', re.sub(r'%(\d+\$)?s', r'%\1@', value))


def unit(value):
    return {'stringUnit': {'state': 'translated', 'value': value}}


def catalog():
    strings = {}
    for folder in [f for res in RES for f in sorted(res.glob('values*'))]:
        lang = language(folder.name)
        if not lang:
            continue
        for file in sorted(folder.glob('strings*.xml')):
            for node in ET.parse(file).getroot():
                name = node.get('name')
                if node.tag == 'string' and name in STRINGS:
                    strings.setdefault(name, {})[lang] = unit(text(node))
                elif node.tag == 'plurals' and name in PLURALS:
                    forms = {item.get('quantity'): unit(text(item)) for item in node}
                    strings.setdefault(name, {})[lang] = {
                        'stringUnit': {'state': 'translated', 'value': '%#@count@'},
                        'substitutions': {'count': {'argNum': 1, 'formatSpecifier': 'lld',
                                                    'variations': {'plural': forms}}},
                    }
                elif node.tag == 'string-array' and name in ARRAYS:
                    for i, item in enumerate(node.findall('item')):
                        strings.setdefault(f'{name}_{i}', {})[lang] = unit(text(item))
    missing = [k for k in STRINGS + PLURALS if k not in strings]
    if missing:
        sys.exit(f'Not found in {RES}: {missing}')
    out = {'sourceLanguage': 'en', 'version': '1.0',
           'strings': {k: {'extractionState': 'manual', 'localizations': v} for k, v in sorted(strings.items())}}
    (OUT / 'Localizable.xcstrings').write_text(json.dumps(out, ensure_ascii=False, indent=2, sort_keys=True) + '\n')
    return {lang for v in strings.values() for lang in v}


if __name__ == '__main__':
    palette()
    langs = catalog()
    print(f'Wrote Palette.swift and Localizable.xcstrings ({len(langs)} languages)')
