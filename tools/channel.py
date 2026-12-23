"""Build the signed update channel without duplicating photos in the APK download."""
import base64, hashlib, json, pathlib, struct, subprocess, sys, zipfile

root = pathlib.Path(__file__).resolve().parents[1]
assets = root / 'app/src/main/assets'
resources = root / 'app/src/main/resources'
updates = root / 'updates'
updates.mkdir(exist_ok=True)
def digest(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()
def write(path, obj):
    path.write_bytes(json.dumps(obj, ensure_ascii=False, sort_keys=True, separators=(',',':')).encode())
def index():
    paths = {p.relative_to(assets).as_posix():p for p in assets.rglob('*') if p.is_file()}
    paths['portion-rules.json'] = resources / 'portion-rules.json'
    return {name:[digest(p),p.stat().st_size] for name,p in sorted(paths.items())}
def pack(apk, target):
    # Local file headers describe the exact byte ranges occupied by stored media.
    # All other bytes (including APK signing block and central directory) are verbatim.
    spans = []
    with zipfile.ZipFile(apk) as z, apk.open('rb') as src, target.open('wb') as out:
        cursor = 0
        for item in sorted(z.infolist(),key=lambda i:i.header_offset):
            if not item.filename.startswith(('assets/steps/','assets/recipes/')) or item.is_dir():
                continue
            if item.compress_type != zipfile.ZIP_STORED: continue
            name = item.filename.removeprefix('assets/')
            src.seek(item.header_offset + 26)
            start = item.header_offset + 30 + sum(struct.unpack('<HH',src.read(4)))
            src.seek(cursor)
            out.write(src.read(start-cursor))
            spans.append([start-cursor,name])
            cursor = start+item.file_size
        src.seek(cursor)
        out.write(src.read())
        if not spans or out.tell()>80*1024*1024: raise ValueError('Unexpected APK structure')
    return spans
def check(apk, target, info):
    h = hashlib.sha256()
    with target.open('rb') as src:
        for size,name in info['spans']:
            h.update(src.read(size))
            h.update((assets/name).read_bytes())
        h.update(src.read())
    if h.hexdigest()!=digest(apk): raise ValueError('APK reconstruction failed')
mode = sys.argv[1]
if mode=='stage':
    sources=[]
    for name,(sha,size) in json.loads((updates/'content.json').read_bytes()).items():
        if '/' not in name: continue
        if digest(root/'web-preview/assets'/name)!=sha: raise ValueError('Web mismatch: '+name)
        p=root/'catalog-staging/media/images'/pathlib.Path(name).name
        if p.is_file() and digest(p)==sha: sources.append(p.relative_to(root).as_posix())
    if sources:
        subprocess.run(['git','add','--pathspec-from-file=-','--pathspec-file-nul'],
                       input=b'\0'.join(s.encode() for s in sources),check=True,cwd=root)
elif mode in ('bootstrap','catalog'):
    data=index()
    write(updates/'content.json',data)
    if mode=='bootstrap': write(resources/'bundled.json',data)
elif mode=='pack':
    apk=pathlib.Path(sys.argv[2])
    if (resources/'bundled.json').read_bytes()!=(updates/'content.json').read_bytes():
        raise ValueError('Run bootstrap before assembling a release')
    with zipfile.ZipFile(apk) as z:
        for name in ('portion-rules.json','bundled.json','macro-rules.json'):
            if z.read(name)!=(resources/name).read_bytes(): raise ValueError('Stale APK resource: '+name)
        for p in assets.glob('*.json'):
            if z.read('assets/'+p.name)!=p.read_bytes(): raise ValueError('Stale APK asset: '+p.name)
    target=updates/'android.pack'
    info=dict(apk=digest(apk),size=apk.stat().st_size,spans=pack(apk,target),delta=digest(target),bytes=target.stat().st_size)
    check(apk,target,info)
    info['content']=digest(updates/'content.json')
    write(updates/'android.json',info)
    print('APK',info['size'],'download',info['bytes'],'reused',len(info['spans']))
elif mode=='manifest':
    commit,code,version,serial,note=sys.argv[2:]
    prev=updates/'stable.json'
    old=json.loads(base64.b64decode(json.loads(prev.read_text(encoding='utf-8'))['payload'])) if prev.exists() else {}
    if int(serial)<=old.get('serial',0) or int(code)<old.get('code',0): raise ValueError('Non-monotonic version')
    if int(code)==old.get('code'):
        app=old['app']
        if app['info']!=digest(updates/'android.json') or version!=old['version']: raise ValueError('Bump versionCode for a new APK')
    else:
        app=dict(ref=commit,info=digest(updates/'android.json'))
    write(root/'build/channel-payload.json',dict(format=1,package='pl.ksiazkakucharska',serial=int(serial),code=int(code),
        version=version,ref=commit,content=digest(updates/'content.json'),app=app,note=note))
else: raise ValueError('Invalid mode')
