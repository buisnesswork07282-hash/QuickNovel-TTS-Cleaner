# QuickNovel

**English** | [Русский](README_RU.md)

Adfree FOSS Android app for downloading novels. It also functions as an Epub reader.

**Discord:** https://discord.gg/5Hus6fM

**Download:** https://github.com/LagradOst/QuickNovel/releases

**Providers used:** 

- https://allnovel.org
- https://annas-archive.org
- https://bestlightnovel.com
- https://chrysanthemumgarden.com
- https://www.fanmtl.com
- https://fenrirealm.com
- https://free.kolnovel.com
- https://freewebnovel.com
- https://fucknovelpia.com
- https://graycity.net
- https://hiraethtranslation.com
- https://indowebnovel.id
- https://libread.com
- https://lightnovelstranslations.com
- https://lightnovelworld.org
- https://lnmtl.com
- https://meionovels.com
- https://mtlnovel.me
- https://www.nobadnovel.com
- https://novelbin.com
- https://novelbuddy.com
- https://novelfire.net
- https://novelfull.com
- https://novelsonline.org
- https://novlove.com
- https://pawread.com
- https://readfrom.net
- https://readnovelfull.com
- https://readonlinefreebook.com
- https://rewayat.club
- https://risenovel.com
- https://www.royalroad.com
- https://sakuranovel.id
- https://www.scribblehub.com
- https://www.skynovels.net
- https://www.sonicmtl.com
- https://wtr-lab.com
- https://wuxia.click
- https://www.wuxiabox.com

**Screenshoots:**

<img src="./.github/home.jpg" height="400"/><img src="./.github/search.jpg" height="400"/><img src="./.github/downloads.jpg" height="400"/><img src="./.github/result.jpg" height="400"/><img src="./.github/reader.jpg" height="400"/>

**Legal notice:**

Any legal issues regarding the content on this application should be taken up with the actual file hosts and providers themselves as we are not affiliated with them.

In case of copyright infringement, please directly contact the responsible parties or the streaming websites.

The app is purely for educational and personal use.

QuickNovel does not host any content on the app, and has no control over what media is put up or taken down. QuickNovel functions like any other search engine, such as Google. QuickNovel does not host, upload or manage any videos, films or content. It simply crawls, aggregates and displayes links in a convenient, user-friendly interface.

It merely scrapes 3rd-party websites that are publicly accessable via any regular web browser. It is the responsibility of user to avoid any actions that might violate the laws governing his/her locality. Use QuickNovel at your own risk.


## Custom TTS text filter

The reader's Voice settings include **Custom TTS text filter**. It changes only the text passed to Android TextToSpeech; the chapter content, visible text, EPUB, and reader highlighting positions are left unchanged.

- **Remove text anywhere:** enter one literal word or symbol sequence per line. Every occurrence is removed (case-insensitive).
- **Remove between paired markers:** enter one pair per line in `OPEN => CLOSE` format. The opening marker, everything through the next closing marker, and the closing marker are removed. Unclosed pairs are preserved rather than deleting the rest of the narration.

Examples:

```text
Remove text anywhere:
#
Advertisement

Remove between paired markers:
= => =
[[ => ]]
($ => $)
```
---

# Screenshots

## Custom TTS Filter Settings

![TTS Filter Settings](screenshots/tts-filter-settings.png)

## Remove Unwanted Text Anywhere

![Remove Text Anywhere](screenshots/remove-text-anywhere.png)

## Remove Text Between Paired Markers

![Paired Markers](screenshots/paired-markers.png)

## Original Reader Appearance

![Original Reader Text](screenshots/reader-original-text.png)

Add feature screenshots to README

The filter is off by default and its configuration is saved in the app's reader preferences.

## Kokoro LiteRT offline TTS

The reader's Voice settings allow you to select **Kokoro LiteRT (Offline)** or **Android System TTS**. Kokoro is bundled into the APK, starts at **1.3x**, and supports selectable voices and adjustable speed. If the Kokoro model cannot initialize or playback fails, the reader falls back to Android System TTS.

The GitHub Actions workflow downloads a pinned model revision, verifies its SHA-256 checksum, and embeds it in the APK. The installed app copies the model into private app storage on first use; no model download is required after installation. The model increases APK size substantially and currently targets Android 9 (API 28) or later on arm64-v8a devices.

See [Kokoro model and dependency notices](KOKORO_TTS_NOTICE.md) and [custom TTS build instructions](CUSTOM_TTS_FILTER_BUILD.md).
