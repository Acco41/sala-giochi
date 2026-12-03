"""Fetches the clip art drawings for Paint by Numbers into assets/disegno_<n>.png.

Run from the project root: python tools/drawings.py
The list is tools/drawings.csv: number, Openclipart id, title. Everything on openclipart.org is released
into the public domain (CC0) by its uploader. The app cuts each drawing into areas itself, so this only downloads.
"""
import csv
import os
import urllib.request

here = os.path.dirname(os.path.abspath(__file__))
for number, clip, title in csv.reader(open(os.path.join(here, 'drawings.csv'), encoding='utf8')):
    out = os.path.join(here, '..', 'assets', 'disegno_%s.png' % number)
    if os.path.exists(out):
        continue
    request = urllib.request.Request('https://openclipart.org/image/800px/' + clip, headers={'User-Agent': 'Mozilla/5.0'})
    data = urllib.request.urlopen(request, timeout=60).read()
    assert data[:8] == b'\x89PNG\r\n\x1a\n', title + ' did not come back as a PNG'
    open(out, 'wb').write(data)
    print(number, title, len(data))
