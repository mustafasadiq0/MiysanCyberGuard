import re, json, glob, hashlib
units=[]
for f in sorted(glob.glob('kb/src/*.txt')):
    cur=None
    for line in open(f,encoding='utf-8'):
        line=line.rstrip('\n')
        if line.startswith('@@ '):
            if cur: units.append(cur)
            meta={}
            for part in line[3:].split(' | '):
                k,v=part.split('=',1); meta[k.strip()]=v.strip()
            cur=dict(id=meta['id'],ch=meta['ch'],pol=meta['pol'],title=meta['title'],page=meta['page'],aud=meta['aud'],k='',q=[],text=[])
        elif line.startswith('k: '): cur['k']=line[3:]
        elif line.startswith('q: '): cur['q']=[x.strip() for x in line[3:].split(';') if x.strip()]
        elif line.strip()=='' : continue
        else: cur['text'].append(line)
    if cur: units.append(cur)
for line in open('kb/src/01_defs.tsv',encoding='utf-8'):
    if not line.strip(): continue
    term,defn,page=line.rstrip('\n').split('\t')
    units.append(dict(id='def-%d'%len([u for u in units if u['id'].startswith('def-')]),ch='الفصل الأول: التعاريف',pol='التعاريف',
      title='تعريف: '+term,page=page,aud='all',k=term+'، تعريف، معنى، مفهوم، مصطلح',
      q=['ما معنى '+term+'؟','ما هو '+term+'؟','ما المقصود بـ'+term+'؟','عرف '+term],text=[defn]))
ids=[u['id'] for u in units]; assert len(ids)==len(set(ids)), 'dup ids'
for u in units: u['text']='\n'.join(u['text'])
data=json.dumps({'version':'1.0','source':'وثيقة السياسات والمعايير لأمن المعلومات ومشاركة البيانات - الإصدار 0.9.2 نيسان 2020','units':units},ensure_ascii=False,separators=(',',':'))
open('kb/build/kb.json','w',encoding='utf-8').write(data)
print(len(units),'units',len(data.encode()),'bytes sha256',hashlib.sha256(data.encode()).hexdigest())
import collections; print(collections.Counter(u['aud'] for u in units))
# compact record format for the app (no JSON parser needed): records \x1e, fields \x1f, list items \x1d
recs=[]
for u in units:
    recs.append('\x1f'.join([u['id'],u['ch'],u['pol'],u['title'],u['page'],u['aud'],u['k'],'\x1d'.join(u['q']),u['text']]))
blob=('\x1e'.join(recs)).encode('utf-8')
open('assets/kb.dat','wb').write(blob)
print('kb.dat',len(blob),'sha256',hashlib.sha256(blob).hexdigest())
