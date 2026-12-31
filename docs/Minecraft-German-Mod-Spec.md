# Wortblick · German for Minecraft

**Implementation brief for a coding agent**  
Minecraft Java Edition · client-side mod · German (Germany) with English (US) hints

## 1. What to build

Build a small mod for an A1 German learner who already plays Minecraft with shaders through Modrinth. The player should be able to learn a noun, its article and its pronunciation while doing something useful in the game. Keep normal German menus and gameplay intact. Make English easy to get when needed.

**Start here.** Confirm the target profile, then implement the features and tests below. The small prototype in §7 is the first milestone. Continue through the full release scope and report any gaps. Return a playable JAR, source, build instructions, language coverage and test results. The player should only need the mod, its declared dependencies and Minecraft set to **Deutsch (Deutschland)**.

### What a play session should feel like

A player holding a diamond pickaxe points at a crafting table. Two quiet lines stay in the upper left in the game's own font.

| HUD label | Visible phrase | Audio |
| --- | --- | --- |
| Hand | **die Diamantspitzhacke** | Speak once after 3 seconds in hand. |
| Blick | **die Werkbank** | Quiet by default. Allow manual replay. |

Turning toward a pig changes only the second line to **das Schwein**. The pickaxe timer continues. Opening the pause screen hides the HUD. Hovering **Zurück zum Spiel** immediately adds **Back to Game** in a small tooltip. After 1 second the player hears *Zurück zum Spiel* once. Leaving the button cancels pending speech. The button still works normally.

## 2. Match the player's setup

- The working assumption is Java Edition with Fabric in Modrinth. Confirm the exact game patch and loader in the profile's Installation settings before pinning dependencies. Record the installed shader and rendering mods, including Iris and Sodium if present. Preserve the existing profile and worlds. Test in a matching separate instance.
- If profile details are unavailable, use Fabric on Java Edition 26.2 as a provisional development target for the examples and tests. Confirm the actual profile before claiming compatibility. If a different loader is confirmed, adapt the integration layer to that loader. Keep the player-facing behavior and test cases.
- For Fabric, use the matching template, Gradle wrapper, Loom, Fabric Loader, Fabric API and JDK. Pin versions in the project. Use the documentation for that exact release. For example, 1.21.11 and 26.1 differ in mappings and Java requirements. Avoid mixing examples across them.
- Declare a client entry point and client environment. Use local rendering and audio only. No server installation, custom packets, world changes or shader hooks. Include the player’s existing shader configuration in testing. Test on macOS with Apple silicon if available. Record untested platforms honestly.
- Let the player select German through Minecraft. Leave the language setting alone. If a different language is active, keep the settings accessible and show a one-time hint about selecting German. Suspend the learning features by default so an existing Spanish profile remains usable.

## 3. Player-facing requirements

### In the world

1. **Hand.** Show the selected main-hand item's learning phrase continuously, including after the vanilla hotbar label fades. Empty hand hides this row. An optional setting may show the offhand when the main hand is empty. Use the item's canonical name even if the player renamed it.
2. **Blick.** Show the object under the crosshair within normal interaction range. Support solid blocks, targetable non-solid blocks, mobs, other identifiable vanilla entities and visible dropped items. Use the placed block's name for a block, the entity type for a mob and the underlying stack for a dropped item. For an occupied item frame, prefer the displayed item. Ignore players, air and misses. For a miss, remove the row immediately. If both rows refer to the same vocabulary entry, use one row labeled *Hand · Blick* and preserve the hand timer.
3. **Readability.** Use Minecraft's active font renderer, native GUI scale, light text, shadow and a subtle optional background. Start 8 scaled pixels from the top and left. Measure and wrap long compounds, keeping the article with the start of the noun. Offer four corners and offsets. Hide the overlay with F1, in screens and outside a world. Test small windows, large GUI scales, subtitles and debug overlays.
4. **Learning controls.** Add rebindable actions for replaying the held phrase, replaying the target phrase, temporarily revealing English for both rows and opening settings. Avoid existing key conflicts. Never intercept typing or normal gameplay clicks. English disappears on key release. Replay works without reselecting an item.

### In menus and inventory

| Surface | Show immediately on hover | Say once after 1 second |
| --- | --- | --- |
| Title, pause, world selection, multiplayer and options buttons | English equivalent next to the unchanged German control | The German label. Never add an article to a command. |
| Settings tabs, toggles, sliders and nested option lists | English label and translated current value when available | German label, including a finite choice when practical. For a continuously varying number, read the label alone. |
| Inventory, creative inventory, crafting, recipe book, containers and trading items | Preserve the original tooltip. Add the German phrase with its article and the English item name. | The same German phrase heard in hand. |
| Other vanilla screens | Apply the same rule to identifiable translated controls and item slots. | Speak only the resolved German control or item. |

- Handle only the topmost visible, hovered element. Work inside scrolling lists and clipped panels. Moving within the same button must keep the timer running. Reset on a different widget, slot, recipe result, changed choice or screen. Suspend while dragging and restart on release.
- Keep existing tooltip text, lore, enchantments, shortcuts and click targets. Add a line to an item tooltip once. For a control with its own tooltip, append or place the hint alongside it within the window. Keep the hint passive so it cannot capture hover.
- Include actual displayed item variants where possible, such as distinct potion effects. For unresolved variants, use a clearly identifiable base item only when accurate. Exclude chat, signs, books' contents, custom names, player information, world names, server entries and text input from translation and speech.
- Static text with no hit area, custom-drawn mod screens and controls with no recoverable translation identity may require dedicated support. Track these gaps by screen. Keep the normal game behavior when the mod cannot identify a label.

## 4. German accuracy is part of the feature

**Use the installed game's words.** Load separate, read-only German and English dictionaries from the matching vanilla client resources, normally `assets/minecraft/lang/de_de.json` and `assets/minecraft/lang/en_us.json`. Read them through the base game resource provider, including indexed assets. Verify their origin when resource packs override translations. In particular, prevent a second article from appearing if a language pack already adds one. Refresh on resource reload and swap both dictionaries together. Never change the global locale to translate a single label.

Resolve the item's, block's, entity's or widget's actual translation key, including any meaningful variant. Some inventory items use block keys. Resolve nested translated arguments, siblings and indexed placeholders in each language independently. Use an explicit adapter for controls that flatten their text early. Avoid reverse lookup from a German string, which may have multiple meanings. Skip unresolved parts cleanly. Never show raw keys, format markers or a guessed English translation.

### Teach the whole noun phrase

Use the **nominative definite article** for standalone vocabulary. Keep the official name verbatim in vanilla UI. In the HUD, show the grammatical phrase as the main line. If adding the article changes the wording or ending, also show the exact game label in smaller text underneath. In inventory the vanilla title already serves this purpose. Speak only the natural phrase.

| Example key | Game label | Learning phrase | Reason |
| --- | --- | --- | --- |
| `block.minecraft.stone` | Stein | der Stein | Masculine |
| `item.minecraft.diamond_pickaxe` | Diamantspitzhacke | die Diamantspitzhacke | Feminine compound |
| `item.minecraft.bread` | Brot | das Brot | Neuter |
| `block.minecraft.red_bed` | Rotes Bett | das rote Bett | The adjective changes after *das*. |
| `item.minecraft.golden_apple` | Goldener Apfel | der goldene Apfel | The adjective changes after *der*. |
| `block.minecraft.oak_planks` | Eichenholzbretter | die Eichenholzbretter | Show a small *Pl.* tag. Omit the tag in audio. |

These examples use Java 26.2 as a reference. Check the chosen release's own files. Stack size never changes the dictionary entry. A stack of 64 stone blocks still teaches *der Stein*. A single inventory unit of an officially plural label still takes plural *die*.

### Maintain a versioned, reviewable vocabulary file

Store grammar separately from game assets. This example is a fixture for the data format.

```json
{
  "block.minecraft.stone": { "form": "m" },
  "item.minecraft.diamond_pickaxe": { "form": "f" },
  "block.minecraft.red_bed": {
    "form": "n",
    "expectedLabel": "Rotes Bett",
    "phraseOverride": "das rote Bett"
  },
  "block.minecraft.oak_planks": { "form": "pl" }
}
```

- Map `m / f / n / pl` to `der / die / das / die`. Support an explicit article-free exception when appropriate and a separate unreviewed state. Allow a speech-only correction for unusual stress or game terms. Preserve the visual spelling.
- Generate a review list from the target registries, translatable variants and both locale files. Group recurring families by final noun for review. Check compounds, plural-only labels, adjective endings, already-determined phrases, loanwords and invented terms. Require explicit phrase overrides where simple joining gives bad German. For a single compound, its final noun usually supplies the gender. For a longer phrase, identify the head noun first.
- Record the reviewed base label or its fingerprint per entry. Invalidate stale grammar and audio when it changes. For an unknown article, display the verified German label alone, retain English help and skip automatic noun audio. Flag it in a development report. Keep unreviewed guesses away from the learner.
- Report separate totals for items, blocks, entities, variants and UI controls. Count official labels, reviewed phrases, English matches, generated clips, pronunciation checks and missing entries. Track coverage by distinct vocabulary key or variant, with a list of exclusions. A partial dictionary is a prototype.

## 5. Pronunciation and settings

### Prepare speech once

Use original German neural speech clips, prepared outside the game. Minecraft has accessibility narration, but this design needs individual, repeatable phrases with the right grammar and timing. Leave vanilla narration settings untouched. Make menu speech independently switchable to avoid duplicate voices.

1. Build a phrase manifest from reviewed noun phrases and German menu labels. Strip formatting, trailing UI ellipses and visual annotations. Keep umlauts, ß and meaningful punctuation. Synthesize each article and noun together in one utterance so the stress sounds natural.
2. Audition a small set with Piper's `de_DE-thorsten-high` voice or an equivalent high-quality German (Germany) voice. Include short nouns, long compounds, adjective phrases, plurals, umlauts and a menu command. Have a fluent German speaker check the pilot and flagged pronunciations if available. Mark which clips have actually been checked. Correct poor output before generating the rest.
3. Batch-render unique phrases to WAV, trim long silences without clipping speech, level-match, then encode mono Ogg Vorbis. Generate stable audio IDs and a lookup manifest keyed by phrase, voice revision and pronunciation override. Reuse identical phrases across hand, target and inventory. Rebuild changed entries only. Use lowercase resource-safe paths.
4. Bundle the resulting clips and sound definitions under the mod's namespace for local UI playback. Keep the voice model, synthesis tooling and complete Minecraft language files out of the JAR. No runtime network requests, keys, microphone access or extra speech installation. Document tool and voice provenance. Check redistribution terms before public release.
5. Play through the client sound system as non-positional UI audio. Respect the game master volume and the mod volume. Verify playback in the title menu and paused single-player screens. Stop only this mod's active clip. A missing clip must leave text working without repeated errors.

### Timing rules

Use an injectable monotonic clock. Evaluate the timer on client updates that still run on the relevant screen, independently of simulation time and frame rate.

| Source | Default | What counts as continuous |
| --- | --- | --- |
| Selected hand | 3,000 ms | Same hand, selected slot and vocabulary identity. Ignore stack count, wear, animation, movement and gaze changes. |
| Hover | 1,000 ms | Same screen instance, visible control or slot and meaningful content. Small cursor motion within the target is fine. |
| Crosshair | Automatic speech off | Manual replay available. Optional automatic mode requires a stable target for 3,000 ms. |

- Each source tracks its current identity, start time and whether it has fired. Fire once on the first update at or after the threshold. A new identity starts a fresh wait. Switching away and back before the threshold discards elapsed time.
- Keep one voice at a time. Manual replay has highest priority, followed by hover, hand and optional gaze. Drop stale requests. If hand and gaze refer to the same entry, use hand only. Manual replay counts as that source's current utterance and prevents an immediate automatic repeat.
- On opening a screen, cancel world speech. A previously spoken held item stays silent when the menu closes if unchanged. Restart an unfinished hand wait from zero. On screen close or target loss, cancel that source's pending or playing utterance. Reset on world exit, focus loss or language reload. F1 suspends world cues.
- The master speech switch immediately stops all mod speech and clears pending triggers. Re-enabling starts fresh waits. Visual help stays available. A disabled automatic channel still allows deliberate replay when master speech is enabled.

### Settings the player can reach

Provide a native settings screen accessible from a rebindable in-game shortcut, with an optional Mod Menu entry. Include German labels with English hints, a voice test button and reset to defaults. Save settings per instance across restarts. A missing or malformed file falls back to defaults.

| Setting | Default |
| --- | --- |
| Speech, held auto-speech, menu auto-speech | On, on, on |
| Crosshair auto-speech, offhand fallback | Off, off |
| Held and hover delays | 3.0 s and 1.0 s, independently adjustable |
| Speech volume | 80% of game master, adjustable |
| Hand and crosshair rows, English hover hints | All on |
| HUD placement, scale, background | Upper left, 100% of GUI scale, subtle background |
| English in the world | Only while holding the reveal key |

## 6. Integration guide

Keep the game-specific code thin. A pure Java resolver and timer can be tested without starting Minecraft.

| Component | Job |
| --- | --- |
| Client adapter | Capture the selected stack and vanilla crosshair hit. Resolve block state, mob type or item stack. If dropped items cannot be hit normally, test a narrow camera ray against visible item bounds within reach, capped by the nearest obstruction. Never change the game's actual hit result. |
| Language resolver | Return the exact German label, English hint, reviewed phrase, grammatical number, speech ID and coverage status from immutable maps. Cache by vocabulary identity and resource revision. |
| HUD renderer | Use Fabric's version-appropriate HUD layer API, such as `HudElementRegistry`, and the game font. Render a snapshot. Keep disk access and synthesis out of rendering and tick paths. |
| UI adapter | Use screen lifecycle hooks such as `ScreenEvents`, widget hit testing and item tooltip hooks such as `ItemTooltipCallback`. Use actual hovered slots for timers. Tooltip construction can also occur offscreen. Use a narrowly scoped accessor or mixin only where a needed field or hit area is unavailable. |
| Speech controller | Own the clock, priority rules and current sound handle. Cancel stale callbacks and pending audio on transitions. Never register server-side content for local sounds. |
| Data tools | Generate review lists, validate entries against the target assets, build audio and print coverage. Keep synthesis separate from normal compilation so an existing audio pack can be reused. |

## 7. Build plan and release checks

1. **End-to-end prototype.** Get one of each working first — a held tool, a placed block, a mob, a dropped item, an inventory slot, a title button and a paused-menu button. Include every grammar example from §4. Play real German clips. Prove the timing and shader behavior early.
2. **Finish interactions.** Implement settings, keybindings, screen adapters, variant handling, speech cancellation and resource reloads. Validate on a small set of common survival vocabulary before scaling.
3. **Complete coverage.** Inventory all reachable vanilla item, block and entity names plus the menu surfaces in §3 for the pinned version. Review grammar, generate the remaining speech and test all covered surfaces. Track dynamic variants and custom controls separately. Report unresolved or unverified cases explicitly. Never silently count a fallback as full support.
4. **Package and verify.** Run the project's clean build and automated tests with a fake clock and a recording audio stub, launch the development client, then test the production JAR in the matching Modrinth instance. Document the actual versions and any checks that required access to a game client or a German reviewer.

### Acceptance tests

| Check | Expected result |
| --- | --- |
| Hold a pickaxe for 20 seconds while mining and moving the crosshair | Persistent name. No speech at 2,999 ms. One start on the first update at or after 3,000 ms. Wear and gaze changes cause no repeats. |
| Switch slots at 2.9 seconds, then empty the hand | No stale phrase. A new item gets its own full wait. Empty hand clears the row. |
| Point at a workbench, a mob, a dropped tool, then sky | Correct labels in sequence. No target through a wall, no lingering name and no change to reach or interaction. |
| Hold a red bed or golden apple and browse oak planks | Exact game labels remain visible. Natural inflected forms are spoken. The plural tag stays silent. |
| Hover *Zurück zum Spiel* for 0.9 seconds, leave, return for 5 seconds | English appears immediately both times. Only the second hover speaks once. This works when game ticks are paused. |
| Scroll options, change a toggle, drag a slider, open a submenu | Current English hint follows the visible control. No queued chatter, duplicate hints or blocked clicks. |
| Hover an enchanted tool, a renamed tool and two different potion types | Original tooltip survives. Base names ignore personal text. Distinct verified variants remain distinct. |
| Disable speech mid-word, restart, then enable it again | Audio stops immediately and stays muted after restart. Text remains. New waits start after enabling. |
| Change languages, reload resources or remove a test clip | No stale language, guessed articles, crashes or per-frame warnings. |
| Run with shaders on and off, F1, a small window and a large GUI scale | Legible native font, no clipping or permanent layout changes, and no effect on the shader pipeline. |

**Deliver** the production JAR, source with Gradle wrapper, test results, coverage report, data and audio rebuild scripts, plus a short README. Explain how to open the matching Modrinth instance folder, put the JAR and compatible dependencies in its `mods` directory, choose German, access settings and remove the mod. Avoid changing the player's working instance or publishing anything as part of the build.

## 8. Optional learning features after the core works

- **Article recall.** Hide the article until a keypress, then show and play the whole phrase. Keep this off initially.
- **Compound help.** On demand, highlight the final noun in *Diamantspitzhacke* and show *die Spitzhacke*. Use reviewed splits so the learner sees why the article carries over.
- **Useful sentences.** Offer short spoken lines for reviewed words, such as *Das ist ein Stein* and *Ich brauche einen Stein*. Keep sentence case separate from dictionary articles.
- **Save a word.** A keypress adds the current phrase and English meaning to a local list. Offer a simple TSV export for flashcards. Save only words the player chooses.

## Reference links for the builder

Use the matching game version in the documentation selector. The versioned pages below illustrate the APIs and labels, without assuming a particular installed patch.

- [Modrinth instance settings](https://support.modrinth.com/en/articles/8827653-installing-updating-mod-loaders-and-game-versions) · [Fabric project templates](https://fabricmc.net/develop/) · [Fabric version migration notes](https://fabricmc.net/2026/03/14/261.html) · [Installing mods](https://docs.fabricmc.net/players/installing-mods)
- [HUD rendering](https://docs.fabricmc.net/26.2/develop/rendering/hud) · [Drawing text](https://docs.fabricmc.net/26.2/develop/rendering/gui-graphics) · [Key mappings](https://docs.fabricmc.net/26.2/develop/key-mappings) · [Translatable components](https://docs.fabricmc.net/26.2/develop/text-and-translations)
- [Screen events](https://maven.fabricmc.net/docs/fabric-api-0.155.2%2B26.2/net/fabricmc/fabric/api/client/screen/v1/ScreenEvents.html) · [Item tooltips](https://maven.fabricmc.net/docs/fabric-api-0.155.2%2B26.2/net/fabricmc/fabric/api/client/item/v1/ItemTooltipCallback.html) · [Minecraft narration example](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-4)
- [German label examples from Java 26.2](https://mcasset.cloud/26.2/assets/minecraft/lang/de_de.json) · [English label examples](https://mcasset.cloud/26.2/assets/minecraft/lang/en_us.json) · [Leibniz Institute for the German Language on adjective endings](https://grammis.ids-mannheim.de/kontrastive-grammatik/3610)
- [Piper](https://github.com/OHF-Voice/piper1-gpl) · [Batch speech generation](https://github.com/OHF-Voice/piper1-gpl/blob/main/docs/CLI.md) · [German voice model card](https://huggingface.co/rhasspy/piper-voices/blob/main/de/de_DE/thorsten/high/MODEL_CARD) · [Minecraft audio format](https://docs.fabricmc.net/26.2/develop/sounds/custom)
- [Existing article resource pack](https://modrinth.com/resourcepack/german_with_der_die_das) · [Related Japanese learning mod](https://modrinth.com/project/mojikurafuto). These are useful behavior references. The article pack discloses automated assignments. Build and review the vocabulary independently.
