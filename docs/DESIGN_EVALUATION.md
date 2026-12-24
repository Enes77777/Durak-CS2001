# Design-evaluation exercise

**Question:** can a new rule be added through an existing abstraction without changing the game logic?

**Change:** a third throw-in variant, `AttackRanksThrowInRule implements ThrowInRule`. In the default rule a card may be thrown in if its rank matches any card on the table. In the new rule only the ranks of **attack** cards count. Example: 7H is beaten by 9H; the default rule allows another 7 or 9, the new rule only another 7.

## Files changed (measured with `git diff --stat`)

| File | Lines | Why |
|---|---|---|
| `model/AttackRanksThrowInRule.java` | new, 42 | The rule itself; overrides the default method `rankAllowed` |
| `model/ThrowInRules.java` | +3 | Creates the rule from its saved code |
| `gui/NewGameDialog.java` | 6 changed | Import and list entry, so that players can choose it |
| `test/.../AttackRanksThrowInRuleTest.java` | new, 53 | Three tests for the rule |
| `build.sh`, `build.bat` | 1 changed line each | Run the new test class |

**Not changed:** `DurakGame`, `TurnRole` and both roles, `Player` and both player classes, `GameFileStore`, `TablePanel`, `MainFrame`. They only use the `ThrowInRule` interface, so the new object works without them knowing its class.

## Test result

Before the change: `OK (48 tests)`. After the change: `OK (51 tests)`.

## What we learned about the design

- Overriding a default interface method was enough to change *which* cards fit.
- The interface has a limit. A rule such as "only the two neighbours of the defender may throw in" needs the number of players, and `mayThrowIn` does not receive it. That rule would require changing the interface and `DurakGame`.

## Problem found later, during manual testing

While preparing manual test TC56 we saw that the card was rejected correctly, but the message was wrong for the new rule: it said that only ranks already on the table may be thrown in, although the rank was on the table. The text was written directly in `DurakGame`. It now comes from `ThrowInRule.describe()` (one changed line in `DurakGame`), and the unit test also checks the message. So the rule check itself was fully behind the interface, but one message was not.

## Comparison: the transfer rule (additional feature)

The transfer rule was added afterwards and did require changes in `DurakGame`, `TurnRole`, `DefenderRole`, `ComputerPlayer`, `GameFileStore` and the GUI. It adds a new *action*, not a new variant of an existing one. All 48 original test methods still pass unchanged; the project now has 59.
