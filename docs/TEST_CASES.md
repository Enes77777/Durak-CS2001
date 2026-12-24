# Test cases

**A = automated (JUnit 4)**, run by `build.bat` / `build.sh` (59 test methods). **M = manual GUI test.**
Manual tests were run by Enes Baran Demirtaş on Windows, 23–24 December 2026. After TC37–TC46 and TC55 only the text of one rejection message was changed (see `DESIGN_EVALUATION.md`); TC56 was run on the corrected version.

| ID | Type | Setup / input | Expected result | Actual result | Status |
|---|---|---|---|---|---|
| TC01 | A | Parse/encode all 36 codes; parse `5H`, `2C`, `AZ`, `` | Round trip identical; invalid codes rejected | As expected | Pass |
| TC02 | A | `Deck.standard()` | 36 different cards | As expected | Pass |
| TC03 | A | 9H on 7H; 7H on 9H (trump S) | Beats; does not beat | As expected | Pass |
| TC04 | A | AC on 7H; 6S on AH (trump S) | Other suit fails; trump beats | As expected | Pass |
| TC05 | A | AH on 8S, 7S on 8S, 9S on 8S (trump S) | Only the higher trump beats | As expected | Pass |
| TC06 | A | Both ThrowInRules via the interface for main attacker / defender / third player | Open allows third player, AttackerOnly does not; nobody lets the defender add | As expected | Pass |
| TC07 | A | Rank check with table `7H/9H` for 7C, 9C, 8C | 7 and 9 allowed, 8 not | As expected | Pass |
| TC08 | A | Blank name, 21-character name | Rejected | As expected | Pass |
| TC09 | A | Change `getHand()`; remove a card not held; add a duplicate | Unmodifiable / rejected / rejected | As expected | Pass |
| TC10 | A | Computer delay 10 ms | Rejected (200–5000) | As expected | Pass |
| TC11 | A | Overridden methods through `Player[]`; human `decide` | Each subclass answers differently; human throws | As expected | Pass |
| TC12 | A | Computer opens with hand 9H 6D 6S AC 7D QS, trump D | Plays 6S | As expected | Pass |
| TC13 | A | Computer defends 9H with KH 10H 6D … | Uses 10H on pair 0 | As expected | Pass |
| TC14 | A | Computer cannot beat AH | Takes | As expected | Pass |
| TC15 | A | Computer may throw in 10S vs only a trump/high card, talon not empty | Throws 10S; otherwise Done | As expected | Pass |
| TC16 | A | Deal with 3 players (seed 42) | 6 cards each, talon 18 with trump last, 36 unique, lowest trump attacks, next player defends | As expected | Pass |
| TC17 | A | 5 players | Rejected | As expected | Pass |
| TC18 | A | Third player opens the bout | Rejected; main attacker accepted | As expected | Pass |
| TC19 | A | Throw in KH after 7H; then 7S | KH rejected, 7S accepted | As expected | Pass |
| TC20 | A | Attacker-only variant, third player throws 7S | Rejected; main attacker's 7C accepted | As expected | Pass |
| TC21 | A | Defend 7H with 6H, 9S, 6D (trump D) | Lower and off-suit rejected, trump accepted | As expected | Pass |
| TC22 | A | Four illegal actions | Game snapshot unchanged | As expected | Pass |
| TC23 | A | 7H beaten by 8H, attacker has nothing to add | 2 cards discarded, attacker draws first (7D), defender last (8D), defender attacks next | As expected | Pass |
| TC24 | A | 3 players: defender takes, Ann and Cem throw in 7s | Defender picks up 3 (9 cards), player after defender attacks next, refill order correct | As expected | Pass |
| TC25 | A | Bout limit 2; defender with 2 cards and limit 6 | Third card rejected ("limit" / "more cards than they hold") | As expected | Pass |
| TC26 | A | Beat a chosen target: already-beaten pair, then open pair | First rejected, second accepted | As expected | Pass |
| TC27 | A | `roleOf`, `finish` for attacker and defender before/after the first card | Right role class and button text; Done / Take behave differently; illegal finishes rejected | As expected | Pass |
| TC28 | A | Take when everything is beaten | Rejected ("no need") | As expected | Pass |
| TC29 | A | Talon empty: defender beats the last attack with the last card | Attacker is the durak; further actions rejected | As expected | Pass |
| TC30 | A | Both play their last card in the same bout | Draw | As expected | Pass |
| TC31 | A | Human opens vs computer defender | `nextComputerToAct` is −1, then the defender | As expected | Pass |
| TC32 | A | Restore with duplicate card, attacker = defender, trump not last, missing cards | Specific error each time | As expected | Pass |
| TC33 | A | 300 computer-only games (2–4 players, both variants) | All finish, no rejected computer action, always 36 cards | As expected | Pass |
| TC34 | A | Save mid-bout (3 players, defender taking, Unicode and `|` in names), load | Identical snapshot, rule, players | As expected | Pass |
| TC35 | A | Save the same file twice | No temporary files left | As expected | Pass |
| TC36 | A | Load: missing file, wrong header, `5D`, duplicate card, missing `limit`, `players=5`, `7H/8H/9H`, `taking=maybe` | `StorageException` with a specific message each time | As expected | Pass |
| TC37 | M | Start app, click a card with a green dot | Card goes to the table, computer answers after ~0.9 s, log entry, title gets `*` | Card moved to the table, the computer answered, title showed `*` | Pass |
| TC38 | M | As defender click a card that cannot beat | Red message "… cannot beat …", nothing changes | Red message shown, nothing changed | Pass |
| TC39 | M | Two unbeaten cards: click the second attack card, then a card | The chosen card is beaten (gold frame shows the target) | Gold frame shown on the chosen card, that card was beaten | Pass |
| TC40 | M | Press "Take the cards" | Computer may throw in, then you pick up all cards | All table cards were added to my hand | Pass |
| TC41 | M | New game with 4 players (1 human) and "Only the main attacker throws in" | 4 seats drawn, only the main attacker adds cards | 4 seats drawn; in the event log only the main attacker of each bout threw in cards | Pass |
| TC42 | M | Save in the middle of a bout → close → reopen → Open | Same table, hands, roles and button text | Same hand, table card (7♦), trump (Q♣), talon (24) and roles after loading | Pass |
| TC43 | M | Open each `sample-data/broken_*.durak` | Specific error; game on screen unchanged | 4 different errors: invalid card `5D`, 7H appears more than once, missing `limit`, missing header; game unchanged each time | Pass |
| TC44 | M | Make a move, close the window, Cancel / Discard | Cancel: stays open; Discard: closes | Title showed `*`; Cancel kept the window open, Discard closed it | Pass |
| TC45 | M | New game: empty name, two equal names | Warning; dialog stays open | Warning for the empty name and for the repeated name "Computer 1"; dialog stayed open | Pass |
| TC46 | M | Resize the window | Cards and table scale, buttons visible | Cards and table scaled, buttons stayed visible | Pass |
| TC47 | A | AttackRanksThrowInRule, table `7H/9H`: throw in 9C, then 7C; create rule from `ATTACK_RANKS` | 9C rejected and nothing changes (allowed under the default rule); 7C accepted; correct class | As expected | Pass |
| TC48 | A | Transfer, 3 players: Ben passes 7H on with 7S | Cem defends 2 cards, Ben is main attacker, limit = Cem's hand; after beating both, Cem attacks next | As expected | Pass |
| TC49 | A | Transfer with 2 players; two transfers in a row with 3 players | Attack returns to the attacker; table holds 3 attack cards | As expected | Pass |
| TC50 | A | Transfer: rule off, wrong rank, not the defender, next player has too few cards, a card already beaten, no attack | Each rejected with its own message, game unchanged | As expected | Pass |
| TC51 | A | Transfer after choosing Take | Rejected, game unchanged | As expected | Pass |
| TC52 | A | Computer defends 7H holding 7D (trump) 7S 8H; then 7D 8H | Transfers with 7S; in the second case beats with 8H and keeps the trump | As expected | Pass |
| TC53 | A | Save/load after a transfer; file without `transfer`; `transfer=maybe` | Identical game; old file loads with the rule off; error message | As expected | Pass |
| TC54 | A | 900 computer games with transfer, 2–4 players, all three throw-in variants | All finish, always 36 cards | As expected | Pass |
| TC55 | M | New game with the transfer box ticked; as defender press Transfer, click the card with a blue dot | Next player becomes DEFENDS, you become ATTACKS, log shows the transfer | Attack of 9♦ and 9♥ passed to Computer 1 with a third 9; the log showed the transfer | Pass |
| TC56 | M | New game with "Only ranks of attack cards"; throw in the rank of a defense card | Red message, nothing changes | With `sample-data/tc56_attack_ranks.durak`: 9♣ rejected with a red message, 7♣ accepted | Pass |

## Extra robustness checks (not JUnit, run during development)
- 3000 computer-only games (1000 each for 2, 3, 4 players): all ended, no rejected computer action, 36 cards at every step; longest game 137 actions.
- Random clicking: about 1.78 million random (mostly illegal) actions on 2000 games: every one of the 1.46 million rejected actions left the game unchanged; the attack limit and the 36-card total were never broken.
- Random clicking with the transfer rule: 3.15 million random actions on 3000 games (8,404 transfers): all games finished, no rejected action changed the game, and a player could always continue.

## Design-evaluation exercise

See `docs/DESIGN_EVALUATION.md`.
