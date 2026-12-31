"""Generate offline speech from verified 26.4.1 German labels. No game assets are redistributed."""
import argparse
from concurrent.futures import ProcessPoolExecutor
import hashlib
import json
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'generated/voice'
VOICE = 'de_DE-thorsten-high.onnx'
MODEL_URL = 'https://huggingface.co/rhasspy/piper-voices/resolve/main/de/de_DE/thorsten/high/'
MODEL_SHA = '9df1c43c61149ef9b39e618e2b861fbe41e1fcea9390b2dac62e8761573ea4f1'
CONFIG_SHA = '6de734444e4c3f9e33b7ebe2746dbc19b71e85f613e79c65acf623200b99a76a'
INDEX = 'da4a23ffdc2e9251e3c2f374ea9ed7b8029a4f6c'
ARTICLES = {'m':'der ', 'n':'das ', 'f':'die ', 'pl':'die ', 'bare':''}
RECIPE = 'piper1.9.3-rate112-trim1-' + MODEL_SHA


def fingerprint(text):
    return hashlib.sha256(text.encode()).hexdigest()[:16]


def fetch(path, url, digest):
    if not path.exists():
        print('Downloading', path.name, flush=True)
        tmp = path.with_suffix(path.suffix + '.download')
        subprocess.run(['curl','-fsSL','--retry','3',url,'-o',str(tmp)], check=True)
        tmp.replace(path)
    checksum = hashlib.sha1 if len(digest) == 40 else hashlib.sha256
    if checksum(path.read_bytes()).hexdigest() != digest:
        raise ValueError(f'Wrong checksum for {path}, remove the file and retry')
    return path


def german(cache):
    index = fetch(cache/'asset.json', f'https://piston-meta.mojang.com/v1/packages/{INDEX}/36.json', INDEX)
    digest = json.loads(index.read_bytes())['objects']['minecraft/lang/de_de.json']['hash']
    path = fetch(cache/'de_de.json', f'https://resources.download.minecraft.net/{digest[:2]}/{digest}', digest)
    return json.loads(path.read_bytes())


def manifest(de):
    phrases = {}
    for line in (ROOT/'src/main/resources/wortblick.tsv').read_text(encoding='utf8').splitlines():
        key, stamp, form, *override = line.split('\t')
        word = de[key]
        if fingerprint(word) != stamp:
            raise ValueError(f'German label changed for {key}')
        phrases[key] = ARTICLES[form] + (override[0] if override else word)
    for key, label in de.items():
        if key.startswith(('menu.', 'gui.', 'options.', 'selectWorld.', 'multiplayer.',
                           'selectServer.', 'controls.', 'createWorld.', 'soundCategory.',
                           'optionsScreen.', 'pack.', 'difficulty.', 'accessibility.onboarding.')):
            if key.endswith(('tooltip','description','narration')) or '%' in label or '\n' in label:
                continue
            phrase = label.rstrip('.… ').strip()
            if 1 < len(phrase) <= 48 and phrase[0].isalpha():
                phrases[key] = phrase
    return phrases


def pronounce(phrase):
    # Respelling affects audio only. Keep the article and noun together.
    return (phrase.replace('spitzhacke','-Spitzhacke').replace('TNT','T N T')
            .replace('‐','-') + '.')


def setup_voice(cache):
    global voice
    import onnxruntime as ort
    from piper_tts import PiperVoice, PiperConfig
    options = ort.SessionOptions()
    options.intra_op_num_threads = 1
    options.inter_op_num_threads = 1
    session = ort.InferenceSession(str(cache/VOICE), sess_options=options, providers=['CPUExecutionProvider'])
    voice = PiperVoice(session=session, config=PiperConfig.from_dict(json.loads((cache/(VOICE+'.json')).read_bytes())))


def render(job):
    import numpy as np
    import soundfile as sf
    from piper_tts import SynthesisConfig
    path, text = job
    samples = np.concatenate([a.audio_float_array for a in voice.synthesize(text,
                              syn_config=SynthesisConfig(length_scale=1.12))])
    rate = voice.config.sample_rate
    audible = np.flatnonzero(np.abs(samples) > .006)
    if audible.size == 0:
        raise ValueError(f'Silent audio for {text}')
    samples = samples[max(0, audible[0]-rate//15):audible[-1]+rate//6]
    samples *= min(.90/np.max(np.abs(samples)), .105/np.sqrt(np.mean(samples**2)))
    tmp = path.with_suffix('.tmp')
    sf.write(tmp, samples, rate, format='OGG', subtype='VORBIS')
    tmp.replace(path)


def main():
    global OUT
    parser = argparse.ArgumentParser()
    parser.add_argument('--cache', type=Path, default=ROOT/'.voice-cache')
    parser.add_argument('--jobs', type=int, default=2)
    parser.add_argument('--pilot', action='store_true', help='Only the prototype phrases')
    parser.add_argument('--audit', action='store_true', help='Skip inference and write coverage only')
    args = parser.parse_args()
    cache = args.cache.resolve()
    cache.mkdir(exist_ok=True, parents=True)
    de = german(cache)
    phrases = manifest(de)
    if args.pilot:
        OUT = ROOT / 'generated/pilot'
        keys = {'block.minecraft.'+x for x in ('stone','crafting_table','red_bed','oak_planks')}
        keys.update(('item.minecraft.diamond_pickaxe','item.minecraft.bread','item.minecraft.golden_apple',
                     'entity.minecraft.pig','menu.returnToGame','menu.singleplayer','menu.options'))
        phrases = {k:phrases[k] for k in keys}
    speech = {fingerprint(p): pronounce(p) for p in phrases.values()}
    sounds = OUT/'assets/wortblick/sounds/de'
    sounds.mkdir(parents=True, exist_ok=True)
    ids = {h:fingerprint(RECIPE+text) for h,text in speech.items()}
    jobs = [(sounds/(ids[h]+'.ogg'),text) for h,text in speech.items()]
    jobs = [j for j in jobs if not j[0].exists()]
    print(len(phrases),'keys,',len(ids),'unique speech inputs,',len(jobs),'missing',flush=True)
    if jobs and not args.audit:
        fetch(cache/VOICE,MODEL_URL+VOICE,MODEL_SHA)
        fetch(cache/(VOICE+'.json'),MODEL_URL+VOICE+'.json',CONFIG_SHA)
        with ProcessPoolExecutor(max_workers=args.jobs,initializer=setup_voice,initargs=(cache,)) as pool:
            for i,_ in enumerate(pool.map(render,jobs,chunksize=8),1):
                if i%100 == 0:
                    print('Synthesized',i,'of',len(jobs),flush=True)
    available = {h:i for h,i in ids.items() if (sounds/(i+'.ogg')).is_file()}
    if not args.audit:
        for file in sounds.glob('*.ogg'):
            if file.stem not in ids.values():
                file.unlink()
        events = {'say.'+i:{'sounds':['wortblick:de/'+i]} for i in sorted(set(available.values()))}
        (sounds.parent.parent/'sounds.json').write_text(json.dumps(events,sort_keys=True),encoding='utf8')
        (OUT/'wortblick-voices.tsv').write_text(''.join(f'{h}\t{i}\n' for h,i in sorted(available.items())),encoding='utf8')
    keys = {k for k in de if re.fullmatch(r'(block|item|entity)\.minecraft\.\w+(?:\.effect\.\w+)?',k)}
    for prefix in ['block.','item.','entity.']:
        group = {k for k in keys if k.startswith(prefix)}
        print(prefix, len(group & phrases.keys()), '/', len(group), 'mapped,',
              sum(fingerprint(phrases[k]) in available for k in group & phrases.keys()), 'voiced')
    print('UI labels:',len(phrases.keys()-keys), '  Unique clips:', len(set(available.values())))
    (cache/'unmapped.txt').write_text('\n'.join(sorted(keys-phrases.keys())),encoding='utf8')
    print('Unmapped keys in',cache/'unmapped.txt')


if __name__ == '__main__':
    main()
