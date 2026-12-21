from pathlib import Path
import zipfile,hashlib,urllib.request,ssl,time
tls = ssl.create_default_context()
# Some BOOX mirrors select obsolete finite-field DH on Linux. Offer ECDHE only.
tls.set_ciphers("ECDHE+AESGCM:ECDHE+CHACHA20:ECDHE+AES")
dest=Path(__file__).parent/'boox'
dest.mkdir(exist_ok=True)
versions = {
    'base': ('1.8.5.5', '28f0c936e1c8c99cb013cf8be5acf1091e35fe16268ae476b2f9a5edfd0c375c'),
    'baselite': ('1.1.1.3', 'db1df8ad67173b41fea157f61f3b28bfe5a0ccf9ce458a7b8d032ac01dfa38f7'),
    'geometry': ('1.1.3.4', '3020125c5fb9c1b4ad3236e70f7fa21498f18f110b2f781001958fc00f225524'),
    'device': ('1.3.5.3', '955e8df4b3439e0a4e15f007f72d99c7ef2af3c7eed083a67e453cdaea9e1e0c'),
    'penbrush': ('1.1.1.2', '6b946b2bdf18a906bb071ad2c59ca0c9630da8873a5dc1fcb705abb1e580f21d'),
    'pennative': ('1.0.5', '44923b7fcd983bb9ea5139635d9f578c1c621c5dc4a1a0e38cfc0e66e2107d9e'),
    'pen': ('1.5.4.4', '04140fd64a65442d3f1f0666a6880036c543078fafef51e57fa3bcf02d8a987c'),
}
for name,(v,digest) in versions.items():
    archive=Path(name+'.aar')
    if not archive.exists():
        module='onyxsdk-'+name
        url = f'https://repo.boox.com/repository/maven-public/com/onyx/android/sdk/{module}/{v}/{module}-{v}.aar'
        print("Fetching", module, v, flush=True)
        for attempt in range(3):
            try:
                with urllib.request.urlopen(url, context=tls, timeout=45) as response:
                    data = response.read()
                if hashlib.sha256(data).hexdigest() != digest:
                    raise ValueError(name)
                archive.write_bytes(data)
                break
            except OSError:
                if attempt == 2:
                    raise
                time.sleep(2 ** attempt)
    if hashlib.sha256(archive.read_bytes()).hexdigest()!=digest:
        raise ValueError(name)
    # No SDK manifest permissions, components, or sample resources.
    with zipfile.ZipFile(archive) as z:
        (dest/(name+'.jar')).write_bytes(z.read('classes.jar'))
        for path in z.namelist():
            if path.startswith(('jni/arm64-v8a/','jni/armeabi-v7a/')) and path.endswith('.so'):
                (dest/path).parent.mkdir(parents=True,exist_ok=True)
                (dest/path).write_bytes(z.read(path))
