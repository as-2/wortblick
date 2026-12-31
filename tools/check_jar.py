"""Verify the packaged vocabulary and every shipped sound without starting Minecraft."""
import argparse
import io
import json
from pathlib import Path
import zipfile
import soundfile as sf
from voices import ROOT, fingerprint, german, manifest


def check(ok, why):
    if not ok:
        raise ValueError(why)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('jar', type=Path)
    parser.add_argument('--full', action='store_true')
    parser.add_argument('--cache', type=Path, default=ROOT/'.voice-cache')
    args = parser.parse_args()
    with zipfile.ZipFile(args.jar) as jar:
        paths = set(jar.namelist())
        mod = json.loads(jar.read('fabric.mod.json'))
        check(mod['environment'] == 'client' and mod['depends']['minecraft'] == '=26.4.1', 'wrong target')
        check('dev/wortblick/Wortblick.class' in paths, 'no entry point')
        check(not any(p.startswith(('net/minecraft/', 'assets/minecraft/')) or p.endswith('.onnx')
                      for p in paths), 'game or model files in artifact')
        check(jar.read('wortblick.tsv') == (ROOT/'src/main/resources/wortblick.tsv').read_bytes(), 'stale vocabulary')
        prefix = 'assets/wortblick/'
        sounds = json.loads(jar.read(prefix+'sounds.json'))
        table = dict(line.split('\t') for line in jar.read('wortblick-voices.tsv').decode().splitlines())
        check(set(sounds) == {'say.'+i for i in table.values()}, 'sound definition mismatch')
        check(fingerprint('die Diamantspitzhacke') in table, 'pilot sample missing')
        expected = set()
        if args.full:
            args.cache.mkdir(exist_ok=True, parents=True)
            phrases = manifest(german(args.cache))
            expected = {fingerprint(phrase) for phrase in phrases.values()}
            check(set(table) == expected, 'audio coverage mismatch')
        paths_expected = set()
        for audio in set(table.values()):
            check(sounds['say.'+audio]['sounds'] == ['wortblick:de/'+audio], 'broken event '+audio)
            path = prefix+'sounds/de/'+audio+'.ogg'
            paths_expected.add(path)
            with sf.SoundFile(io.BytesIO(jar.read(path))) as stream:
                check(stream.channels == 1 and stream.subtype == 'VORBIS', 'wrong format '+audio)
                samples = stream.read(dtype='float32')
                check(len(samples) > stream.samplerate/8 and abs(samples).max() > .01, 'empty clip '+audio)
        check(paths_expected == {p for p in paths if p.endswith('.ogg')}, 'orphaned sound')
        print('Verified', mod['version'], len(sounds), 'decodable mono clips,',
              len(jar.read('wortblick.tsv').splitlines()), 'vocabulary entries')


if __name__ == '__main__':
    main()
