<div align="center">

# ❄️ WOS Farm

### Bot & companion for **Whiteout Survival** – right on your phone

**Record a routine once, let the bot replay it.** Polar Terror, non-stop SvS rallies, dailies, auto heal –
plus a state timeline, a Fire Crystal calculator and a big guide collection.

[![Download](https://img.shields.io/github/v/release/FGSeRaser/WOS-Farm-App?label=Download%20APK&style=for-the-badge&color=66c0f4&logo=android&logoColor=white)](https://github.com/FGSeRaser/WOS-Farm-App/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/FGSeRaser/WOS-Farm-App/apk.yml?style=for-the-badge&label=Build&logo=githubactions&logoColor=white)](https://github.com/FGSeRaser/WOS-Farm-App/actions)
![Android](https://img.shields.io/badge/Android-11%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![No root](https://img.shields.io/badge/Root-not%20needed-ff8a3d?style=for-the-badge)
![Languages](https://img.shields.io/badge/Language-EN%20%7C%20DE-b8e4ff?style=for-the-badge)

**🇬🇧 English** · [🇩🇪 Deutsch](README.de.md)

by **[FGSeRaser](https://github.com/FGSeRaser)**

</div>

---

## ✨ Features

| | Feature | What it does |
|---|---|---|
| 🤖 | **Polar Terror** | Starts rallies in rounds with random breaks – skips Polar Terrors someone else already marked |
| ⚔️ | **Non-stop rally (SvS)** | One rally after another without breaks – perfect for the beast day |
| 🩹 | **Auto heal** | Spots the small heal sign on the world map, heals and asks for alliance help |
| 📋 | **Dailies** | Alliance tech, intel, adventure chests, gathering – or any routine you record |
| ⏺ | **Recorder** | Play a routine once. Every tap is saved with a small picture of the button. On replay the bot looks for the button – if it can't find it, it taps the recorded spot |
| ❄️ | **Floating bubble** | Start / stop, record and take screenshots without leaving the game |
| 💬 | **Saved texts** | Recruiting, alliance rules, reminders – tap 💬 in the bubble over the game and the text is copied for the chat |
| 🖼 | **Picture trainer** | Crop buttons from a screenshot, test what the bot recognizes, see which pictures are still missing |
| 💻 | **PC bot import** | Import the `WOS-Farm-Bot` folder (scripts, pictures, config) as a ZIP – same script language |
| 🏰 | **Your state** | Enter state number and age → hero generation, FC level, upcoming unlocks with dates, 4-week event rhythm |
| 🔥 | **Fire Crystal calculator** | Cost from any level to FC10 per building or the whole stage, requirements and "is it enough?" |
| 📚 | **Guides** | Expert sigils per level & upgrade order, SvS prep days, best heroes per generation, Bear Hunt formations, pets, gear & charm priority |
| ⬆️ | **Auto updates** | The app checks GitHub releases and installs new versions itself |
| 🌍 | **English & German** | Switch any time in the settings |

## 🚀 Install

1. Download **`WOS-Farm-App.apk`** from the [latest release](https://github.com/FGSeRaser/WOS-Farm-App/releases/latest) and install it.
2. Open the app → **🤖 Bot** → **Turn on** → enable **WOS Farm Bot** in the accessibility settings.
   > Greyed out? Android locks this for apps outside the Play Store: **App info → ⋮ → Allow restricted settings**, then try again.
3. Pictures: either import your PC bot folder as a ZIP (**🖼 Pictures → Import ZIP**) or crop them yourself (bubble **📸** in the game, then crop in the app).
4. Open Whiteout Survival on the world map and start a routine – in the app or with the ❄️ bubble.

## ⏺ How recording works

```
⏺ start  →  play the routine in the game  →  ⏹ stop
```

A transparent layer lies over the game, remembers each tap (position, timing and a small picture around it) and passes it straight to the game. The result is a normal script you can edit step by step:

```text
klick rec_chest_1 52.3 61.0     # find the picture and tap it – else tap 52.3% / 61.0%
warte 2.5
wische 80 50 20 50 400
zurueck
fertig
```

## 📝 Script commands

| Command | Meaning |
|---|---|
| `tippe pic` / `tippe? pic` | wait for the picture and tap it (`?` = only if visible) |
| `klick pic x y [sec]` | recorded step: picture, else fixed spot in percent (optional hold) |
| `erwarte pic` | wait until visible without tapping |
| `warte 2` · `warte 1-3` | wait seconds (random range) |
| `mitte` · `punkt 50 85` · `wische 50 70 50 30 [ms]` | tap middle / point / swipe in percent |
| `zoom_raus` · `zurueck` | two-finger zoom out / Android back |
| `wenn pic: …` · `wenn_nicht pic: …` | condition – e.g. `abbrechen`, `pause 30`, `fertig`, `stopp` |
| `wiederhole 3: …` · `rufe script arg` | repeat · call another script (`$1` = arg) |
| `tippe_eins a b c` · `tippe_oft pic 25` · `halte pic 10` · `ziehe pic -75 0` | first visible · tap 25× · hold · drag |
| `tippe_knopf? pic blau unten 8` | picture, else the wide coloured button in that area |
| `wische_bis a\|b 15 50 85 50 6` · `suche_karte pic 24` | swipe until visible · search the map in a spiral |

## 🛠 Build it yourself

Every push builds the APK with GitHub Actions (`.github/workflows/apk.yml`) and creates a release on `main` (only the 3 newest stay).
For updates that install over the old version, add the repository secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD`.

Tech: Kotlin · Jetpack Compose · OpenCV (template matching) · Android accessibility service (gestures + screenshots, Android 11+).

## ⚠️ Disclaimer

Unofficial fan project, **not affiliated with Century Games**. Automating the game is against its rules and can get an account banned – use at your own risk, ideally only with a farm account. Game data in the guides comes from community sources and may change with updates.

<div align="center">

Made with ❄️ by **[FGSeRaser](https://github.com/FGSeRaser)**

</div>
