"""Rebuild the self-contained BRC Android guide and pin the exact download bytes."""
import argparse
import base64
import hashlib
from pathlib import Path
import re

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent / 'dist' if (HERE.parent / 'dist').is_dir() else HERE.parent
GUIDE = 'BRC-Android-Guide.html'


def digest(data):
    return hashlib.sha256(data).hexdigest()


def embed(match):
    image = ROOT / match.group(1)
    if image.is_symlink() or not image.resolve().is_relative_to((ROOT / 'assets').resolve()):
        raise ValueError('Untrusted guide image')
    return 'data:image/png;base64,' + base64.b64encode(image.read_bytes()).decode('ascii')


def replace_once(pattern, replacement, source):
    text, count = re.subn(pattern, lambda _: replacement, source)
    if count != 1:
        raise ValueError(f'Expected one occurrence of {pattern}, got {count}')
    return text


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--check', action='store_true', help='Check the generated files without writing')
    args = parser.parse_args()
    template = (HERE / 'guide.html').read_text(encoding='utf-8')
    article = re.sub(r'(?<=")(assets/(?:radar/)?[a-z0-9.-]+\.png)(?=")', embed, template)
    if 'src="assets/' in article or 'src="http' in article or not article.endswith('</script></body></html>'):
        raise ValueError('The offline guide must be self-contained and have a stable closing tag')
    body = article.encode('utf-8')
    pin = digest(body)
    html = (ROOT / 'index.html').read_text(encoding='utf-8')
    version = re.search(r'"softwareVersion":\s*"([.0-9]+)"', html).group(1)
    if 'Android guide ' + version + '</title>' not in article:
        raise ValueError('The guide and website versions differ')
    url = re.search(r'"downloadUrl":\s*"(https://apps[.]streamit2[.]me/fdroid/repo/[^"]+[.]apk)"', html).group(1)
    if html.count('href="' + url + '"') != 3 or article.count('href="' + url + '"') != 1:
        raise ValueError('The guide and website installer links differ')
    raw = 'assets/brc-guide-' + version + '-' + pin[:12] + '.bin'
    html = replace_once(r'<span data-guide-size>[0-9.]+ MB</span>', f'<span data-guide-size>{len(body)/1000000:.1f} MB</span>', html)
    js = (ROOT / 'assets/site.js').read_text(encoding='utf-8')
    js = replace_once(r"const expected = '[0-9a-f]{64}'", "const expected = '" + pin + "'", js)
    html = replace_once(r'assets/brc-guide-[.0-9]+-[0-9a-f]+[.]bin', raw, html)
    for suffix, data in [('js', js.encode()), ('css', (ROOT / 'assets/site.css').read_bytes())]:
        link = 'assets/site.' + suffix + '?v='
        html = replace_once(re.escape(link) + '[0-9a-f]+', link + digest(data)[:10], html)
    files = {GUIDE: body,raw: body,'BRC-Android-Guide.sha256': (pin + '  ' + GUIDE + chr(10)).encode(),
             'assets/site.js': js.encode(),'index.html': html.encode()}
    for name, data in files.items():
        path = ROOT / name
        if args.check:
            if path.read_bytes() != data:
                raise ValueError(f'Stale output: {name}')
        else:
            path.write_bytes(data)
    print('Guide', version, len(body), 'bytes', pin)


if __name__ == '__main__':
    main()
