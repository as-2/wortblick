# Wortblick

A client-only German vocabulary mod for Minecraft Java Edition **26.4.1**. Hold a tool and point at a block to see *Hand · die Diamantspitzhacke* and *Blick · die Werkbank*. Stay on a German menu button to see the English meaning and hear the German label.

This is a **0.1.0 prototype**. The [original design brief](docs/Minecraft-German-Mod-Spec.md) describes the larger project. The confirmed 26.4.1 target supersedes the provisional 26.2 examples.

## Human Note
I have been casually learning German for quite a bit, and am probably at an A1-A2 level. My Spanish is around high B2, so I can just switch the language normally and play, but since I need more support for German, I decided to create a mod to facilitate learning while making sure that I don't just get lost in the menus XD. I would like to not only just learn vocabulary, but also pronunciation and ARTICLES (of course - I am so terrible at them). So with this lil mod, here are some main features:

- If you hold something in your hand or look at something, then the words appear (in proper Minecraft font) on the top left corner of the screen in German, and stay there until you hold something else or look somewhere else.
- If you hold the item for 1-2 seconds, then the word and its appropriate article are said aloud - who wouldn't want some german TTS (ty [piper](https://piper.ttstool.com/)) murmuring in their ear "diamond pickaxe" as they run around a cave, amiright?
- When in your inventory, if you hover over an item, it is shown in German, then with its article, then in English. And of course, it is also read aloud.
- When navigating any menus or buttons, the English text is also shown at the top of the screen and hovering over a button also gives a spoken pronunciation.

Note that both the German and English text are taken directly from Minecraft's official German and English localization files, so it is all accurate. However, Minecraft's translations generally don't include grammatical gender or articles, so those were done by an LLM. The LLM also did adjective declension and adjusted the entries accordingly, but idek what that means if i'm being honest...

Anywho, you can see the gender for each item at `src/main/resources/wortblick.tsv`. I will do further checks in the future to ensure that this is all accurate.

As of its creation on 30 Dec 2026, this very much works (I have already tested it of course), but this is quite literally the first version. Will improve upon it further as I think of further improvements that can be made to help me get to B1...or at least a strong A2...assuming that I'm already at a strong A1...

## Install in Modrinth

1. Use a separate copy of a **Fabric** instance for Java Edition 26.4.1. The tested versions are Fabric Loader 0.20.1, [Fabric API](https://modrinth.com/mod/fabric-api) 0.170.1+26.4.1 and Java 25.
2. Close the game. Open that instance's folder, put the built Wortblick JAR in `mods`, and keep one copy of the mod installed. Existing shader packs stay in their usual location. No server installation is required.
3. Launch the instance and select **Deutsch (Deutschland)** in the game language menu. Other languages suspend learning cues. In a world, press **Y** to change settings.
4. To uninstall, close the game and remove the Wortblick JAR. Optionally remove `config/wortblick.json`. No saved world data needs changing.

## Play

| Default key | Action |
| --- | --- |
| Hold **G** | Reveal English on the two HUD rows |
| **J** | Replay the held item's German phrase |
| **K** | Replay the crosshair target |
| **Y** | Open speech and display settings |

Rebind these under Controls → Key Binds → Wortblick if the shader loader or another mod uses a shortcut. The **Sprache** tab includes the master speech switch, independent hand, gaze and menu switches, delays, volume and a voice test. **Anzeige** changes the corner, scale, background and margins. Hover over a setting for an English hint.

- Holding the same item for 3 seconds speaks it once. Durability and stack count changes do not restart the timer. Gaze speech is opt-in.
- Hover over an item or a supported translated control for 1 second to hear German. English control hints sit along the opposite edge of the screen so the normal tooltip remains readable.
- The game still shows its own label. When an adjective needs a different ending, the learning row teaches the inflected phrase, for example *das rote Bett*. Plural vocabulary carries a silent **Pl.** tag.
- Playback uses Minecraft's UI sound channel. If the test is silent, check the master and UI volumes, the speech switch and which voice set you built. Minecraft's accessibility narrator remains independent.

## Build

Install **JDK 25**. The checked-in Gradle 9.9.4 wrapper uses Fabric Loom 1.20.2. Use `gradlew.bat` in place of `./gradlew` on Windows.

| Command | Result |
| --- | --- |
| `./gradlew clean build` | Compile, run the unit tests and build the mod with the available speech set. A fresh clone includes 11 pilot clips. |
| `./gradlew runClient` | Start the Fabric development client. |
| `./gradlew -Pvoices clean build` | Generate the full German speech set and build the JAR. First follow [the Python setup](tools/README.md). |
| `python3 tools/check_jar.py build/libs/wortblick-0.1.0+mc26.4.1.jar --full` | Check the packaged dictionary, clip mappings and all audio decodes after a full build. |

Use the JAR in `build/libs` whose name ends in `26.4.1.jar`. The `-sources.jar` is for reading code. Generated full audio stays outside Git. The full build is self-contained at play time. No Python, inference service, credentials or microphone access are needed on the player's computer.

The alternative `-PlocalClientLibs=/path/to/jars` Gradle property accepts a flat directory of matching unobfuscated client libraries, loader and unpacked Fabric API modules. It exists for environments that cannot run Loom's Unix-socket check. It compiles against those libraries without bundling them. Use Loom for normal development.

## Limitations and checks

- [Validation and coverage notes](docs/validation.md) distinguish automated checks from remaining playtesting. Language data is based on the installed vanilla game's own translation keys. Articles and pronunciations have not had a full native-speaker review.
- The HUD deliberately ignores players and unrecognized personal text. Missing article data falls back to a plain official name. Nonstandard custom screens, labels flattened to arbitrary text, some nested widgets and merchant offers can lack hints or voice. The mod does not translate chat, books, server names or world names.
- The build does not depend on Iris or Sodium. Test with your own shader profile before relying on the layout. macOS and shader-specific behavior remain unverified.
- This is a personal project, unaffiliated with Mojang or Microsoft. No Minecraft client or full vanilla language bundle is included.
