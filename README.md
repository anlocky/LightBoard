<p align="center">
  <b>English</b> &nbsp;·&nbsp; <a href="README.ru.md">Русский</a>
</p>

# LightBoard

A lightweight, private keyboard for Android. Two designs (Material and an iOS-style Cupertino), swipe typing, smart suggestions from dictionaries you build yourself, an encrypted clipboard history and a small, fast, battery-friendly core.

- **No internet permission.** No analytics, no ads, no tracking.
- **Encrypted local data.** Clipboard history and learned words are sealed with a key held in the Android Keystore.
- **Light on resources.** One custom-drawn view instead of a view tree, compact dictionaries, background work only on demand.
- **Open source**, Apache License 2.0.

## Features

**Typing**
- Swipe typing with an optional trail, key popups and hints for digits and symbols; the decoder follows your finger speed and also weighs the word pairs you actually use
- Suggestions, next-word prediction and autocorrection from dictionaries built on your device; autocorrection also steers towards the words you have taught it
- 86 keyboard layouts: 26 with hand-made layouts (Latin, Cyrillic, Greek, Hebrew, Arabic, Persian) and 60 built from the language alphabet (more Latin and Cyrillic languages, Armenian, Georgian, Thai, Hindi, Bengali, Tamil, Telugu, Malayalam, Sinhala, Urdu); multilingual input follows the system language list
- Phone, number, PIN and date pads; a dedicated tablet layout with arrow keys
- Auto-capitalisation, automatic period, space after `.` and `,`, smart dash
- Calculator: type `2+2*3=` and get the result in place
- Cursor control by swiping the space bar, or (off by default, replaces the cursor swipe) language switching by swiping it horizontally or vertically, with an adjustable swipe distance; erase-all gesture, Undo button for deleted or pasted text
- Incognito mode: nothing is learned or stored
- Voice input and an emoji panel with recent emoji
- Optional comma key like in Gboard: tap for a comma, hold for emoji
- Long-press variants on symbol keys: currencies, fractions, arrows, math signs, quotes and more; № on Cyrillic layouts

**Design**
- Material and Cupertino designs, light, dark and automatic themes, Material colour schemes
- Optional background blur (Cupertino, Android 12+), key height, rounding, font size, bold font option
- Material panel and key colour sliders
- Adjustable corner radius of the keyboard itself
- Bottom bar with globe and microphone, language key, swappable icons
- One-handed mode and split keyboard
- Per-app overrides for the most important options

**Clipboard and shortcuts**
- Clipboard history with a retention period, pinned entries and clearing with a confirmation; animated list, swipe an entry to delete or pin it (the side is configurable)
- Strings that look like passwords, one-time codes, tokens or recovery phrases are filtered out and not recorded (a heuristic filter, not a guarantee)
- SMS codes offered in the suggestion bar (only the code is read, nothing is stored)
- Recent screenshot in the suggestion bar for image-capable fields
- Autofill suggestions on supported Android versions

**Backup**
- Export and import of settings, learned words and clipboard history
- Anything personal (learned words, clipboard) is always encrypted with your password: AES-256-GCM, PBKDF2-HMAC-SHA256 with 600,000 iterations
- Password fields are hidden by default and have a show/hide button

**Languages of the interface:** Русский, English, Українська, Deutsch, Español, Português, Français, Italiano, Türkçe, Polski, Bahasa Indonesia, Tiếng Việt.

## Privacy and security

- The app declares no `INTERNET` permission and has `allowBackup` disabled.
- Learned words, word pairs and the clipboard history live in files encrypted with AES-256-GCM; the key never leaves the Android Keystore.
- Nothing is learned and the clipboard history is not recorded in password, e-mail, address and name fields, in fields that forbid personalised learning, or in incognito mode.
- Permissions are requested only when the matching feature is turned on: microphone (voice input), SMS (codes), photos (recent screenshots).
- Voice input uses the speech service of your device. If a network recognizer is selected there, its provider receives the audio under its own policy; LightBoard itself cannot reach the internet.
- Details: [`PRIVACY.txt`](PRIVACY.txt), [`SECURITY.md`](SECURITY.md).

## Dictionaries

Dictionaries are built on your device from any word list (one word per line, optionally with a frequency; Hunspell and CSV-like files work too), in *Settings → Dictionaries*:

1. **Download a dictionary** opens a source list in your browser (LightBoard itself has no network access).
2. **Import a dictionary** builds the compact dictionary from the file you saved.

The language is taken from the file name (for example `en_50k.txt`) or detected from the words. Lists with counts are sorted by frequency, files up to 96 MB are accepted. After the import the source file can be deleted, the app keeps its own compact copy; every imported dictionary has a *Delete* button with a confirmation. Source licenses are listed in [`NOTICE`](NOTICE).

## What's new in 1.3.0

**Typing, suggestions and autocorrection**
- **Glued words are split automatically** into two or three words (*какдела → как дела*, *нехочу*, *thankyou*), in every language with a dictionary, even when the glued form is a frequent typo in the list; glued words are no longer learned, and the ones learned earlier are dropped.
- **Digits typed by mistake** inside a word are fixed (*прив6т → привет*, *7оворить → говорить*).
- **Tap into a word** and the suggestions are for the whole word under the cursor, a tap on a suggestion replaces it entirely.
- **Hidden words:** long-press a suggestion to hide the word; it is never suggested or substituted again (swipe typing and next-word suggestions included). Edit the list in *Dictionaries → Words*.
- **Swipe typing** understands accented letters that are not on a key (ğ, ü, ö, ä, ñ, ё and others) and hyphenated words such as *что-то*, *почему-то* (when they are in your dictionary); words that are already in your dictionary are no longer duplicated.
- **Autocorrection** fixes the English *i → I* and *im → I'm*, a crash when deleting by swipe with a slow app, and learns words with long consonant clusters.
- **Delete by swipe** is by words only (the experiment with several lines was removed).
- **Turkish and German** use the familiar QWERTY/QWERTZ layout; special letters (ç, ğ, ı, ö, ş, ü, ä, ß) are under the letters they belong to. Long-pressing a letter can preselect the diacritic (a new switch next to *Symbols on letter keys*), and the popup menu no longer mixes symbols and diacritics near the screen edges or shows empty sections on the *e / у* keys.
- **Voice input** shows the words in the text field while you speak (like other keyboards) and has a faster, graceful stop; you can choose the speech engine in *Input*, including third-party ones.

**Emoji**
- About 1500 emoji including 270 flags, search that keeps your keyboard on screen (the query and the results replace the suggestion bar), synonyms in Russian and English, flags by country name in the device language, recently used emoji can be removed by a long press, a clearer category highlight, smooth animations.

**Toolbar and modes**
- Every toolbar button can be switched on or off and reordered (*Look → Suggestion bar and menu → Menu button order*); new buttons *Copy*, *Select* (tap: the word on the left, tap again: extend, long press: select all) and *Floating keyboard*. The icons keep their size up to six buttons and shrink smoothly when there are more or the keyboard is narrow.
- **Floating keyboard:** drag it by the handle, resize it from the handle's corner, hold the handle to return it to the default place and size. It never pushes the app up, only the keyboard itself is touchable.
- **One-hand mode:** adjustable width (55–85 %) in *Modes* and by dragging the side bar (both panels follow your finger without gaps); everything on the keys fits when the keyboard gets narrow.

**Look**
- **Panel opacity** (0–100 %) in both designs, **key opacity**, **key pad width and height** (60–120 %), equal letter size across the top row when digits are shown, panel and key rounding stay in sync.
- **Background image** with a system blur (Android 12+), rounded exactly like the keyboard panel, also under the navigation area on Android 15+; stored downscaled to 720 px.
- **Themes:** *Export and import themes* saves or loads the whole *Look* tab (and the background) as a small file you can share; nothing from other tabs is included.
- **Per-app settings:** *Applications → For separate applications* opens the same *Look* tab for any app; only what you change is stored, a red *Reset* button clears one app or all of them.
- **The *Look* tab is reorganised** into logical sections, dependent options live in collapsible groups (the arrow sits before the switch), and the theme of dark-mode popups in the settings is fixed.
- **Launcher icon:** hiding it is offered only on Android versions where it really disappears (not on 15 and newer).
- New launcher icon size optimisations (the PNG for old Androids is about four times smaller).

**Setup, speed and size**
- **Any dictionary** is accepted (one word per line, optionally with a frequency; Hunspell and CSV-like files work too), no matter where it comes from.
- **Keyboard works before the first unlock** after a reboot (Direct Boot); minimum Android is now 7.0 (API 24).
- Fewer wake-ups: the SMS receiver is registered only while the feature is on, suggestions are not recomputed while the keyboard is hidden, restarting input in the same field is almost free, the theme is applied only when it changed.
- UI translations moved out of the code into a compressed resource; duplicated code and unused strings were removed.

## Build

```
gradle assembleRelease
```

Create `keystore.properties` to sign a release (the file is git-ignored). Without it the build is signed with the debug key and prints a warning; `-Plb.strictSigning=true` turns the warning into an error. Unit tests: `gradle testDebugUnitTest`.

Requirements: Android 7.0 (API 24) or newer. Built with Android Gradle Plugin 8.13, Gradle 8.13 and JDK 17; compiles and targets Android 16 (API 36).

## Support the project

LightBoard is free. If it is useful to you, you can support its development:

| Boosty | USDT (TRC-20) | TON / USDT (TON network) |
|:--:|:--:|:--:|
| [boosty.to/anlocky/donate](https://boosty.to/anlocky/donate) | <img src="docs/qr-usdt-trc20.png" width="150" alt="USDT TRC-20 QR code"> | <img src="docs/qr-ton.png" width="150" alt="TON QR code"> |
| | `TVTsixvbheZMNhD46SJELECFEw1ba5xknh` | `UQBKbiajQEHpBDEnwa9KRLcUs8mcl9fQpMA4xukmCCLqSXgn` |

Send only USDT on the Tron network to the first address and only TON or USDT on the TON network to the second one, otherwise the funds can be lost.

## License and documents

Licensed under the Apache License 2.0.

- [`LICENSE`](LICENSE), [`NOTICE`](NOTICE): license and notices
- [`PRIVACY.txt`](PRIVACY.txt): privacy policy
- [`CONTRIBUTING.md`](CONTRIBUTING.md), [`SECURITY.md`](SECURITY.md): contributing and reporting vulnerabilities

Names and trademarks of other companies belong to their owners. The project is independent and is not affiliated with them.
