# 0.1.0 prototype checks

Test target is Minecraft Java Edition 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.1+26.4.1, Temurin JDK 25 and Gradle 9.9.4. The isolated Linux test instance uses offscreen SDL, software OpenGL and a silent OpenAL device. It has no connection to a player's own saves or account.

## Vocabulary

The German and English dictionaries come from the installed vanilla resource provider. The test client loaded 8,803 German and 8,805 English strings. Only a subset of all strings describes physical objects. In particular, block items often share their translation key with the placed block.

| Speech source | Mapped keys |
| --- | ---: |
| Block names | 1,297 |
| Item names | 577 |
| Potion and tipped arrow variants | 108 |
| Entity names | 167 |
| **Vocabulary total** | **2,149** |
| Additional short interface labels | 657 |

The test client also checked each registry entry against the lexicon. A single name can cover several blocks or items, so these counts overlap and should not be added together.

| Registry | Entries with speakable names | Total entries |
| --- | ---: | ---: |
| Items | 1,684 | 1,686 |
| Blocks | 1,309 | 1,311 |
| Entity types | 162 | 163 |

The full voice set contains 2,566 unique German clips. Repeated phrases reuse audio. Short interface labels are candidates for narration, not a count of controls confirmed to work. Menu controls require translatable text and identifiable bounds. Arbitrary user input and literal server text are intentionally excluded.

The two Nylium names, *Karmesin-Nezel* and *Wirr-Nezel*, retain plain German labels until their articles are settled. Other excluded text patterns are the player entity, a spawn status message and a formatting template for falling blocks. The ordinary falling block has a separate name. The preparation script writes the candidate omissions to the build cache.

The vocabulary combines German grammatical analysis with reviewed exceptions, including the two meanings of *Schild*. For unusual game terms, examples of usage include [Netherrack](https://de.minecraft.wiki/w/Netherrack), [Sculk](https://de.minecraft.wiki/w/Sculk), [Mooshroom](https://de.minecraft.wiki/w/Mooshroom) and [Endermite](https://www.g-portal.com/wiki/de/minecraft-endermite/). German usage for invented words can vary. No independent native-speaker review is claimed.

## Build and test boundaries

Gradle ran the Java build with the local client library option. The workspace rejected the Unix-domain socket that Loom tests during initialization. The production JAR is compiled against Mojang's 26.4.1 client, its libraries and the pinned Fabric dependencies. The normal Loom development launch still needs a separate check.

Ten automated tests cover the noun phrases, stale data, menu formatting, timing boundaries, priority, replay, clearing a target, menu transitions, mute and saved settings. The separate packaging check verifies the entry point, exact game version, vocabulary and voice indexes, sound definitions and Ogg decodability.

## Client smoke test

The packaged full JAR loaded in the offscreen Fabric client. A separate test harness rendered the settings controls and HUD, resolved the pause action and nine title-screen labels, and verified that OpenAL started a German clip. Playback used a silent device. This verifies the playback path without measuring perceived volume or pronunciation.

In a new single-player world the harness verified the selected stack, a renamed diamond pickaxe, a red bed, distinct potion variants and the English inventory tooltip. Simulated crosshair results verified a crafting table, pig, missed target, dropped stack and a block in front of that stack. The harness is separate from the distributed mod and the Gradle unit suite.

SHA-256 for the tested full JAR is `76c3b9cdb9d670ce09b166a55de85c95dbae5794006019c9ccbc6ab14c6373aa`. Rebuilding the speech pack may change the digest.

## Manual checks to repeat on the player's setup

- Use the existing shaders and try bright/dark scenes, a large GUI scale, all corners, F1 and debug overlays.
- Hold a tool for 20 seconds while mining. Listen for one utterance. Replay it, swap slots, open a menu and test mute mid-word.
- Move across nested menus, inventory, crafting and trade offers. Check screen-specific clipping, complex labels and tooltip overlap.
- Listen to uncommon nouns and compounds with a German speaker. Spot checks cannot certify the full catalog. Check both speakers and headphones on macOS.
- Test multiplayer and any additional mods separately. The mod registers client features only.
