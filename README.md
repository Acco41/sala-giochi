# Sala Giochi

*Sala Giochi* is Italian for "games room". It is a small Android app with 30 card games, board games and puzzles in one place. It has no ads, no tracking and no network access, and it runs on phones back to Android 6.

The app was written as an alternative to the free solitaire apps that are full of ads, slow and large. The aims are simple: no ads, fast on old phones, easy to read, and every game in one app.

## Features

- **30 games** in three groups: solitaires, games against the computer, and puzzles.
- **No permissions.** The manifest asks for nothing. Without the `INTERNET` permission, ads and tracking cannot work.
- **Bilingual.** Every text is in English and Italian. The app follows the phone's language, or you can choose one in Settings.
- **Three levels** for most games (Easy, Normal, Hard), and for the computer players.
- **Autosave** for every game. You can also keep one manual save per game.
- **Undo, Hint and Rules** in every game. The Rules window shows the goal, the rules and the controls, with a numbered picture of the table.
- **Portrait and landscape** layouts for every game.
- **Statistics** for each game: games played, won, lost and drawn, and the current and best streak.
- **A 3D room.** Each win earns a star. Spend stars in the shop on furniture, then place, turn and recolour it in a room drawn with OpenGL ES 2. Picture frames can show your own photos, chosen through Android's own picker, which needs no permission.
- **Daily quests.** Three small goals each day give extra stars.
- **Settings:** sounds, animations, table colour, card back and language.

## Games

| Solitaires | Against the computer | Puzzles |
|---|---|---|
| Klondike | Briscola (Italian cards) | Sudoku |
| FreeCell | Scopa (Italian cards) | Minesweeper |
| Spider (1, 2 or 4 suits) | Hearts | Triples |
| Pyramid | Scala 40 | Match Three |
| TriPeaks | Machiavelli | Flower Sort |
| Castle | Pinnacola | Mahjong solitaire |
| | Canasta | Memory |
| | Burraco (2 or 4 players) | Doubles |
| | Checkers (Italian draughts) | Guess the Word |
| | Four in a Row | Crossword |
| | Five in a Row | Jigsaw (160 paintings or your own photos) |
| | | Colour by Number |
| | | Paint by Numbers |

Some notes on the games:

- **Flower Sort** deals are proven winnable by a search before they are shown, and the same search drives its hints.
- **Jigsaw**, **Colour by Number** and **Paint by Numbers** use public-domain museum paintings or your own photos. Paint by Numbers cuts a picture into areas of one colour each on the phone. After a win on a painting, the app shows its title, artist, date and a short text from the museum.
- **Crossword** and **Guess the Word** work in both languages, with separate word lists.

## Building

There is no Gradle, no Kotlin and no third-party library. `build.ps1` calls the Android SDK tools directly: `aapt2`, `javac`, `d8`, `zipalign` and `apksigner`.

### Requirements

- Windows with PowerShell. The script is short, so it is easy to port to a shell script.
- A JDK (11 or newer) on `PATH`.
- The Android SDK at `%LOCALAPPDATA%\Android\Sdk` with `build-tools\36.0.0` and `platforms\android-36`. You can install them with Android Studio's SDK Manager or with `sdkmanager`.

### Build

Run this from the project root:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
```

The script does these steps in order:

1. Compiles the rule code and runs the checks in `test/Check.java` with assertions on. The build stops if a check fails.
2. Compiles the resources, links them with `assets/`, compiles the Java code and dexes it.
3. Signs the result as `sala-giochi.apk`.

On the first run the script makes a keystore, `sala-giochi.jks`, with the password `android`. Keep that file. Android installs an update over an existing app only if the same key signed it, and uninstalling the app deletes its saved games. That key is good enough for sideloading. Use a real key, with a real password, for any store release.

Install the APK with:

```powershell
adb install -r sala-giochi.apk
```

### Sounds

The repository has **no sound files**. The app runs silently without them. To add sounds, put these WAV files in `assets/`: `select.wav`, `deal.wav`, `info.wav`, `tada.wav`, `refuse.wav`, `lose.wav` and `chimes.wav`. Use 22050 Hz, 16-bit, stereo for all of them. `SoundPool` garbled sounds when the files had mixed formats. `build.ps1` stores WAV files uncompressed, which `SoundPool` needs.

## Tests

`test/Check.java` runs on the desktop JVM, because the rule classes have no Android imports. It runs on every build. It covers:

- rule tests for each game,
- a full playout of each game,
- a fuzz test of every game id, which checks among other things that a refused tap changes nothing,
- `followHints`, which plays each game using only its own hints,
- layout checks, such as no pile starting off the table in landscape.

Three slower tools are not part of the build. Compile each one with the same files as the first `javac` line in `build.ps1`:

| Class | Purpose | Arguments |
|---|---|---|
| `com.salagiochi.Strength` | Plays the computer against itself and checks that higher levels win more often. | Optional: a multiplier for the number of games, then one game id, such as `3 burraco`. |
| `com.salagiochi.Balance` | Measures how often a simple player passes each Match Three stage. | None. |
| `com.salagiochi.Winnable` | Searches how many Castle deals can be won. Needs a large heap, such as `-Xmx4g`. | Deals per level, then the node limit per deal. |

Test the app itself on a real Android 6 device or emulator as well as a recent one. Android 6 has caught bugs that newer versions did not show.

## How the code works

All source is in `src/com/salagiochi/`. The rule classes have no Android imports, so the desktop tests can run them.

### Model

- **A card is an `int`:** `suit*13 + rank-1`, plus `UP` (64) when face up and `SEL` (128) when selected. Jokers are ids 52 and 53. Always mask with `& 63` before you compare cards. Suits are 0 spades, 1 hearts, 2 clubs and 3 diamonds.
- **A game is a list of `Pile`s plus `int[] v`**, 16 slots for all other state. Because of this, save and undo need no code in each game. New game state must go in `v` or in a pile.
- **Pile positions** are in card-width units. A pile with `x < 0` is not drawn. The constructor sets the portrait layout and `layoutWide` sets the landscape one. Move piles with `Pile.at`.
- **Rules live in the `Game` subclass:** `canGrab`, `canDrop`, `tap`, `settle`, `won` or `result`, `status` and `aiStep`. When `tap` returns false, it must change nothing. `aiStep` does one computer action and returns true while more actions remain. The screen calls it every `stepMs`, which is 700 ms unless the game changes it.
- **Rules never touch the screen.** `GameActivity.changed()` runs after every change. It compares card positions to animate the moves, autosaves, plays sounds, and shows messages.
- **Tile games** (Sudoku, Minesweeper, Mahjong and others) set `tiles`. Each pile then holds a cell value instead of a card. Games that set `slides` animate tiles between piles.

### Files

| File | Role |
|---|---|
| `Game.java` | Base model: `Pile`, card encoding, undo, save format, levels, the game list and new-game options. |
| `Games.java` | Klondike, FreeCell, Spider, Pyramid, TriPeaks, Castle, Sudoku, Minesweeper, Triples, Match Three, Briscola, Hearts. |
| `Fiori.java` | Flower Sort, with the search that proves each deal winnable. |
| `Jigsaw.java` | Jigsaw rules: swapping picture pieces. |
| `Colori.java`, `Regions.java` | Colour by Number and Paint by Numbers. `Regions` cuts a picture into areas and picks the crayon colours. |
| `Scala.java`, `Canasta.java`, `Burraco.java`, `Ramino.java` | Rummy-style games with computer players. `Ramino` holds Machiavelli and Pinnacola. |
| `Scopa.java` | Scopa. |
| `Tavolo.java` | Board games on tiles: Memory, Mahjong, Doubles, Four and Five in a Row, Checkers. |
| `Parole.java` | A letter keyboard, Guess the Word and Crossword. |
| `Words.java`, `Clues.java` | Generated word lists and crossword clues. Do not edit them by hand. |
| `Rules.java` | Rules text for each game. |
| `Room.java`, `Mesh.java`, `RoomGL.java`, `RoomActivity.java` | The 3D room: shop, models, OpenGL rendering and touch. |
| `Quests.java` | Daily quests. |
| `GameActivity.java` | The game screen: drawing, touch, slide animation, autosave and the buttons above the table. |
| `MainActivity.java` | Game menu and new-game dialog. |
| `PuzzleActivity.java` | Picture gallery and photo picking. |
| `SettingsActivity.java`, `Settings.java` | Settings screen, stored preferences and save files. |
| `Style.java` | Felt background, buttons, menu tiles and one drawn icon for each game. |
| `Sounds.java` | Plays the WAV files through `SoundPool`. |

### Saves

Each game has its own preferences file, `game_<tile>`. The saved state is the output of `Game.dump()`. Piles are saved in the order they were made. To add piles to an existing game, make them after all existing piles. Otherwise older saves no longer load correctly.

## Adding a game

1. Add the class. Use an existing game as the pattern.
2. Add it to `IDS`, `TILES`, `title`, `make` and, if it has options, `levels` in `Game.java`. Add its menu icon to `Style.GameIcon` and its text to `Rules.java`.
3. Keep `TILES` under 32 entries, because daily quests keep one bit per game.
4. Add rule tests and a full playout to `test/Check.java`. Give the game a hint. Override `worth` and `drawHint` for card games, or `hint` for other games.
5. Build, then test on an old and a new Android version.

## Rules for contributions

- Plain Java and the Android SDK only. Do not add Gradle, Kotlin or libraries.
- Do not add permissions.
- `minSdk` is 23. `javac` compiles against API 36 and does not catch newer APIs. Guard any API newer than 23. For example, `ArrayList.sort` and `java.util.function` need API 24.
- Every text needs both languages: `Game.t("English", "Italiano")`.
- Keep `assets/` flat. On Windows, `aapt2` stores subfolder paths with a backslash, and Android cannot open those files.
- Do not use font glyphs for card suits, because Android 6 draws them as emoji. Use the drawn shapes in `GameActivity.SHAPES`.
- Do not use `Paint.setShadowLayer` on shapes. Before Android 9 it needs software rendering.

## Tools

The scripts in `tools/` rebuild generated data. Run them from the project root with Python 3. The app and `build.ps1` do not need them.

| Command | Output | Needs |
|---|---|---|
| `python tools/words.py dictionary` | `Words.java` | Network |
| `python tools/words.py clues` | `Clues.java` | Network, and `pyarrow` for the Italian table (see the script's header) |
| `python tools/paintings.py list`, then `fetch` | `assets/puzzle_<n>.jpg` | Network, Pillow |
| `python tools/paintings.py text` | `assets/paintings.txt` | Network |
| `python tools/drawings.py` | `assets/disegno_<n>.png` | Network |
| `python tools/furniture.py` | `assets/furniture.bin` | The Kenney Furniture Kit, unzipped in the project root as `kenney_furniture-kit/` |

## Credits and licences

The **source code** is under the [MIT License](LICENSE). The bundled data and media keep their own terms:

| What | Source | Licence |
|---|---|---|
| Paintings, `assets/puzzle_<n>.jpg`, and their texts | [Cleveland Museum of Art Open Access](https://www.clevelandart.org/open-access), listed in `tools/paintings.csv` | CC0. The museum's texts are translated into Italian in `tools/paintings_it.txt`. |
| Clip art, `assets/disegno_<n>.png` | [Openclipart](https://openclipart.org), listed in `tools/drawings.csv` | Public domain (CC0), as the site states |
| Piacentine cards, `assets/piacentine_<n>.jpg` | Cut from `Carte_piacentine_al_completo.jpg` on Wikimedia Commons | Released into the public domain by its uploader |
| 3D furniture, `assets/furniture.bin` | [Kenney Furniture Kit](https://kenney.nl/assets/furniture-kit), converted by `tools/furniture.py` | CC0 |
| English word list in `Words.java` | [dwyl/english-words](https://github.com/dwyl/english-words) | Unlicense |
| Italian word list in `Words.java` | [napolux/paroleitaliane](https://github.com/napolux/paroleitaliane) | MIT |
| English crossword clues in `Clues.java` | Definitions from [Wiktionary](https://en.wiktionary.org) | CC BY-SA 4.0 |
| Italian crossword clues in `Clues.java` | [mii-llm/cruciverba](https://huggingface.co/datasets/mii-llm/cruciverba) on Hugging Face | **No licence stated.** Check before you redistribute them, or replace them. |

These licences were taken from each source's own statements. They were not checked item by item.

## Known limitations

- The build script is for Windows PowerShell only.
- The Italian crossword clues come from a set with no stated licence (see above).
- There are no sound files in the repository (see [Sounds](#sounds)).
- Painting texts and clues read naturally in most cases, but not all of them have been checked by a native speaker.
