# Save file format (`.durak`)

UTF-8 text, one `key=value` per line. Blank lines and a leading BOM are ignored; line order after the header does not matter. A game can be saved at any moment, also in the middle of a bout.

```
DURAK-SAVE v1
throwin=OPEN
transfer=false
players=3
player1=HUMAN|0|Ayşe Yılmaz
player1.hand=KC,JD,9H,AC,7S,6D
player2=COMPUTER|900|Computer 1
player2.hand=AH,10H,JC,8H,9S,9C
player3=COMPUTER|900|Computer 2
player3.hand=6H,10S,QS,JS,QD
trump=7H
talon=JH,QH,KS,QC,8S,KH,8D,7H
discard=6S,AS,6C,7C,9D,AD,8C,10C,10D,KD
table=7D
attacker=3
defender=1
limit=6
passed=
taking=false
```

| Key | Meaning |
|---|---|
| `throwin` | `OPEN` (everyone throws in), `ATTACKER_ONLY` or `ATTACK_RANKS` |
| `transfer` | `true` if the defender may transfer attacks. Optional: a missing key means `false`, so older files still load |
| `players` | 2 to 4 |
| `playerN` | `TYPE|delay|Name`; TYPE is `HUMAN` or `COMPUTER`; delay = computer thinking time in ms (0 for humans) |
| `playerN.hand` | Cards in the hand |
| `trump` | The trump card (its suit is the trump suit) |
| `talon` | Cards still to be drawn, next card first; if not empty, the **last** one must be the trump card |
| `discard` | Discarded cards |
| `table` | Comma-separated pairs `attack/defense`; an unbeaten card is written without `/…`, e.g. `7H/9H,8C` |
| `attacker`, `defender` | Seat numbers (1-based) of the main attacker and the defender |
| `limit` | Maximum number of attack cards in this bout (1–6) |
| `passed` | Seat numbers of attackers who pressed Done (may be empty) |
| `taking` | `true` if the defender has decided to take |

Card codes: rank `6 7 8 9 10 J Q K A` + suit `C D H S`, e.g. `10H`, `QS`, `6C`.

Special characters: the name is everything after the **second** `|`, so it may contain `|`, `=`, commas and any Unicode letter; line breaks are not allowed (max 20 characters).

## Loading checks
The file becomes a **new** game; the game on screen is replaced only if every check passes: header; all required keys present and none repeated; valid variant, player types, numbers and card codes; 2–4 players with different names; all **36 cards exactly once**; trump card last in the talon; valid attacker/defender seats; table not larger than the limit; `passed` not containing the defender; `taking` only while some card is unbeaten.

## Saving
Written to a temporary file in the same folder, then moved over the target, so a failed save leaves the previous file intact.
