# Speech and vocabulary

The 11 pilot clips in `src/pilot/resources` were generated with Piper 1.9.3 and the [German Thorsten high voice](https://huggingface.co/rhasspy/piper-voices/blob/main/de/de_DE/thorsten/high/MODEL_CARD). The voice card identifies a CC0 training dataset. The [Piper engine](https://github.com/OHF-Voice/piper1-gpl) is a build tool under GPL-3.0. Neither the model nor the engine ships in the mod. The clips are synthesized, not recordings from Minecraft.

Use Python 3.12, curl, and an activated virtual environment. From the repository root run

```sh
python3 -m venv .venv
source .venv/bin/activate
python3 -m pip install -r tools/requirements.txt
python3 tools/voices.py --jobs 2
./gradlew clean build
```

The script fetches the pinned 26.4.1 asset index, German text and the voice, verifies their digests and uses a local CPU. A full build takes several minutes. Keep the cache and output directories to reuse unchanged audio. The client never downloads speech. Without a full voice index, Gradle uses the committed pilot clips. For an explicit one-command rebuild after preparing Python, use `./gradlew -Pvoices clean build`.

- `--pilot` renders a separate test pack under `generated/pilot`. Use `-PvoiceDir=generated/pilot` to try it.
- `--audit` reports coverage without running inference. Check `.voice-cache/unmapped.txt` for excluded candidates.
- The noun file uses tab-separated translation key, first 16 hex characters of the UTF-8 label's SHA-256, form (`m`, `f`, `n`, `pl`, `bare`) and an optional inflected noun phrase without the article. Keep number independent of stack count. Preserve capitalization and review adjective endings. A changed game label makes the entry fall back to plain text and silences automatic speech.
- Use the `pronounce` function for speech-only corrections. Changing the voice or synthesis settings requires updating the recipe identifier. Spot-check regenerated pronunciations before distributing them.
