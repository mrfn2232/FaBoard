#!/usr/bin/env python3
"""Normalize English/Persian FrequencyWords lists. Input data: CC BY-SA 4.0,
Hermit Dave, https://github.com/hermitdave/FrequencyWords/tree/master/content/2018 .
Adapted output remains CC BY-SA 4.0. Run: prepare_lexicons.py DIR_WITH_en.txt_fa.txt."""
import pathlib, sys, re, gzip, unicodedata
root=pathlib.Path(__file__).resolve().parents[1]
source=pathlib.Path(sys.argv[1]); dest=root/'app/src/main/assets'
mapping=str.maketrans({'ي':'ی','ى':'ی','ك':'ک','ۀ':'هٔ','ة':'ه','أ':'ا','إ':'ا','ؤ':'و','ئ':'ی','ٱ':'ا'})
# preserve آ, ZWNJ and Persian vocabulary in display. Use normalized letters for matches.
for lang in ('fa','en'):
    words={}
    for line in (source/(lang+'.txt')).read_text(encoding='utf-8').splitlines():
        try: w,n=line.rsplit(' ',1); n=int(n)
        except ValueError: continue
        w=unicodedata.normalize('NFC',w).lower()
        if lang=='fa':
            w=''.join(c for c in w.translate(mapping) if unicodedata.category(c)!='Mn')
            if not re.fullmatch('[آابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی\u200c]{1,25}',w): continue
            w=w.strip('\u200c')
        else:
            if not re.fullmatch("[a-z]{1,24}(?:'[a-z]{1,10})?",w): continue
        if not w: continue
        words[w]=words.get(w,0)+n
    if lang=='fa':
        # common chat and orthographically preferred forms
        for w,n in [('سلام',200000),('ممنون',100000),('خیلی',100000),('متشکرم',18000),('می\u200cخواهم',30000),('می\u200cشود',30000),('می\u200cتوانم',24000),('خوشحالم',25000),('پارسی',18000),('کیبورد',15000),('گوشی',35000),('آفلاین',15000),('باشه',50000)]:
            words[w]=max(words.get(w,0),n)
    sorted_words=sorted(words.items(),key=lambda kv:(-kv[1],kv[0]))[:30000]
    path=dest/(f'lexicon-{lang}.tsv.gz')
    with gzip.GzipFile(filename=str(path),mode='wb',mtime=0) as out:
        out.write(''.join(f'{w}\t{n}\n' for w,n in sorted_words).encode('utf-8'))
    print(lang,len(sorted_words),path.stat().st_size)
