# Durak — CS2001 Term Project 83

Card game for 2–4 players in Java Swing. Attack with cards the defender must beat with a higher card of the same suit or a trump; other players may throw in matching ranks. The last player holding cards is the *durak* (the fool).

**Group:** G__ · **Students:** Enes Baran Demirtaş (250201028, assigned no. 78) · Alibek İzat (250201338, assigned no. 83) · **Selected project:** 83 – Durak
**JDK:** 21 (any JDK 17+) · **GUI:** Swing · **Tests:** JUnit 4.13.2 + Hamcrest Core 1.3 in `lib/` (EPL 1.0 / BSD). No other dependencies.

## Build and run

Windows:
```
build.bat
java -jar Durak.jar
```
macOS / Linux:
```
./build.sh
java -jar Durak.jar
```
The script compiles the code, runs all 59 JUnit tests and creates `Durak.jar`. You can also double-click `Durak.jar`.

IntelliJ IDEA: open the folder, mark `src/main/java` as *Sources Root* and `src/test/java` as *Test Sources Root*, add the two jars in `lib/` as a library, run `durak.app.Main`.

## How to play

- **Attack / throw in:** click one of your cards.
- **Defend:** click one of your cards; it beats the first attack card it can. To choose the target yourself, click the attack card on the table first (gold frame), then your card.
- **Done** (attacker) / **Take the cards** (defender): the button at the bottom left; its text follows your role.
- A green dot marks cards you can use right now; trump cards have a gold tint.

## Additional features

- **Transfer rule (perevodnoy):** tick *Defender may transfer the attack* in the New game dialog. As defender, press **Transfer** and click a card with a blue dot. The attack passes to the next player. Computer players use the rule too, and it is stored in the save file.
- **Computer opponents** with adjustable thinking time, for 2–4 players.
- **Three throw-in variants**, chosen for each game.

## Sample workflow

1. Start: *Player 1 (Human)* vs *Computer (900 ms)*, variant "Everyone throws in".
2. Attack with a card; the computer defends or takes; draw back to 6 automatically.
3. **Save as…** in the middle of a bout (`.durak` is added), close, restart, **Open…** → the bout continues.
4. **Open…** `sample-data/sample_game.durak`: a 3-player game where Ayşe must beat 7♦.
5. **Open…** `sample-data/broken_duplicate_card.durak` → error message, current game kept.
6. **New game** → 3 or 4 players, several humans, other computer speed or "Only the main attacker throws in".

## Project structure

```
src/main/java/durak/
  model/  Card, Rank, Suit, Deck, TablePair, Decision,
          Player (abstract), HumanPlayer, ComputerPlayer, PlayerFactory,
          DefenseRule + StandardDefenseRule, ThrowInRule + OpenThrowInRule, AttackerOnlyThrowInRule, AttackRanksThrowInRule,
          TransferRule + NoTransferRule, SameRankTransferRule,
          ThrowInRules, GameView (read-only view for computer players)
  logic/  DurakGame, TurnRole (abstract), AttackerRole, DefenderRole, ActionResult
  io/     GameFileStore, StorageException
  gui/    MainFrame, TablePanel (custom JPanel), NewGameDialog
  app/    Main
src/test/java/durak/   59 JUnit tests
docs/   RULES.md, UML.md, FILE_FORMAT.md, TEST_CASES.md, DESIGN_EVALUATION.md
sample-data/  one valid mid-game save, four broken saves
```

## Storage

Games are saved where the user chooses (the dialog starts in the user's home folder). Format: `docs/FILE_FORMAT.md`. On first start there is no file; a new game is dealt.

## Known limitations

- Human hands are visible on the shared screen (computer hands are hidden).
- No special first-bout limit of 5.
- The computer follows simple rules (cheapest card first) and does not remember played cards.
