# AnkiDroid BOOX

An independent E Ink fork of [AnkiDroid](https://github.com/ankidroid/Anki-Android), the open-source spaced repetition flashcard app for Android. It is designed for reviewing cards and writing answers with a stylus on BOOX devices.

## Features

- **Low-latency handwriting.** Both reviewer whiteboards use the ONYX pen SDK for live ink. Completed strokes go into AnkiDroid’s undo history. Stylus-only mode defaults to on for BOOX. Turn it off to use standard Android input for both pen and finger. Disabling low-latency handwriting hides the stylus-only menu and restores standard input. Enable Debug in BOOX settings to see SDK and fallback messages. Tested with the stock stylus on a BOOX Note X3S.
- **Monochrome launcher icon.** The original AnkiDroid card, text lines and five-point star are redrawn in black on white for E Ink.
- **High-contrast interface.** The default daytime theme uses black text and outlines on white, with darker secondary labels and counts. Card templates keep their own styling.
- **Monochrome rating buttons.** Numbered labels distinguish the four ratings without color. All four ratings use black text and a black outline on white. Review intervals remain visible when enabled.
- **Reduced motion.** App animations are off by default. The launcher uses a plain white background without the large AnkiDroid logo.
- **Refresh control.** Both reviewers use system refresh by default. Open Settings → BOOX settings to configure handwriting, partial updates or periodic full refreshes.
- **Side-by-side use.** The BOOX build has a separate application ID. Where both apps can access the same shared collection directory, close one before opening the other. Existing collection locks remain in place.

[R8 release](https://github.com/oscarcx123/AnkiDroid-BOOX/releases/tag/boox-v2.25.3-r8) · [Single R8 patch](patches/AnkiDroid-BOOX-2.25.3-R8.patch) · [中文使用与维护说明](BOOX.md) · [Stable upgrade builds](https://github.com/oscarcx123/AnkiDroid-BOOX/actions/workflows/boox-stable.yml)

## License

The upstream licensing remains in place.

- [GNU GPL v3](COPYING) for AnkiDroid. Fork changes are licensed under [GPL-3.0-or-later](LICENSES/GPL-3.0-or-later.txt).
- [GNU AGPL v3](https://github.com/ankitects/anki/blob/main/LICENSE) for parts of the Anki backend.
- [GNU LGPL v3](api/COPYING.LESSER) for the AnkiDroid API.

### Additional BOOX dependencies

The [ONYX Android SDK](https://github.com/onyx-intl/OnyxAndroidDemo) provides pen input and E Ink refresh control. The [build script](prepare_boox.py) downloads pinned artifacts from the vendor. The SDK binaries are not checked into this repository.

| Component | License declared by the publisher |
| --- | --- |
| ONYX [pen 1.5.4.4](https://repo.boox.com/repository/maven-public/com/onyx/android/sdk/onyxsdk-pen/1.5.4.4/onyxsdk-pen-1.5.4.4.pom), device 1.3.5.3, base 1.8.5.5, baselite 1.1.1.3, geometry 1.1.3.4, penbrush 1.1.1.2 | [BSD-3-Clause](https://opensource.org/license/bsd-3-clause) in each Maven POM |
| ONYX [pennative 1.0.5](https://repo.boox.com/repository/maven-public/com/onyx/android/sdk/onyxsdk-pennative/1.0.5/onyxsdk-pennative-1.0.5.pom) | No license declared in the POM or bundled license file found in the AAR |
| [AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) 4.3, EventBus 3.3.1, RxAndroid 2.1.1, RxJava 2.2.21, Fastjson2 2.0.48.android8 | [Apache-2.0](LICENSES/Apache-2.0.txt) |
| Reactive Streams 1.0.3 | [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) |

Before redistributing APKs, verify the terms for pennative and the packaged native libraries, including the C++ runtime, and supply the applicable notices and corresponding source. The other ONYX modules’ BSD declarations do not establish those rights.
