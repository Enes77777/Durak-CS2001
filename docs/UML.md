# UML class diagram

Paste the block into https://mermaid.live to export a PNG/SVG for the report.

```mermaid
classDiagram
    direction TB

    class Player {
        <<abstract>>
        -String name
        -List~Card~ hand
        +getHand() List~Card~
        +addCards(Collection)
        +removeCard(Card)
        +isAutomatic()* boolean
        +getTypeName()* String
        +getStorageCode()* String
        +getActionDelayMs() int
        +decide(GameView, int) Decision
    }
    class HumanPlayer
    class ComputerPlayer {
        -int actionDelayMs
        +decide(GameView, int) Decision
    }
    class TurnRole {
        <<abstract>>
        +getName()* String
        +getFinishLabel()* String
        +playCard(DurakGame, int, Card, int)* ActionResult
        +finish(DurakGame, int)* ActionResult
        +transfer(DurakGame, int, Card) ActionResult
        #checkCommon(DurakGame, int, Card) ActionResult
    }
    class AttackerRole
    class DefenderRole
    class DefenseRule {
        <<interface>>
        +canBeat(Card, Card, Suit) boolean
        +describe() String
    }
    class StandardDefenseRule
    class ThrowInRule {
        <<interface>>
        +mayThrowIn(int, int, int) boolean
        +rankAllowed(Card, List) boolean
        +getCode() String
    }
    class OpenThrowInRule
    class AttackerOnlyThrowInRule
    class AttackRanksThrowInRule {
        +rankAllowed(Card, List) boolean
    }
    class TransferRule {
        <<interface>>
        +isEnabled() boolean
        +canTransfer(Card, List) boolean
    }
    class NoTransferRule
    class SameRankTransferRule
    class GameView {
        <<interface>>
        +getTrumpSuit() Suit
        +getTable() List~TablePair~
        +getDefenderIndex() int
        +canAttackWith(int, Card) boolean
        +canBeat(Card, Card) boolean
    }
    class DurakGame {
        -List~Player~ players
        -Deque~Card~ talon
        -List~Card~ discard
        -List~TablePair~ table
        -Card trumpCard
        -int mainAttacker
        -int defender
        -boolean taking
        +deal(...)$ DurakGame
        +restore(...)$ DurakGame
        +roleOf(int) TurnRole
        +playCard(int, Card, int) ActionResult
        +finish(int) ActionResult
        +transfer(int, Card) ActionResult
        +nextComputerToAct() int
    }
    class TablePair {
        -Card attack
        -Card defense
        +isDefended() boolean
        +withDefense(Card) TablePair
    }
    class Card {
        -Rank rank
        -Suit suit
    }
    class GameFileStore {
        +save(DurakGame, Path)
        +load(Path) DurakGame
    }
    class MainFrame
    class TablePanel
    class NewGameDialog

    Player <|-- HumanPlayer
    Player <|-- ComputerPlayer
    TurnRole <|-- AttackerRole
    TurnRole <|-- DefenderRole
    DefenseRule <|.. StandardDefenseRule
    ThrowInRule <|.. OpenThrowInRule
    ThrowInRule <|.. AttackerOnlyThrowInRule
    ThrowInRule <|.. AttackRanksThrowInRule
    TransferRule <|.. NoTransferRule
    TransferRule <|.. SameRankTransferRule
    GameView <|.. DurakGame

    DurakGame o-- "2..4" Player
    DurakGame o-- DefenseRule
    DurakGame o-- ThrowInRule
    DurakGame o-- TransferRule
    DurakGame *-- "0..6" TablePair
    DurakGame *-- AttackerRole
    DurakGame *-- DefenderRole
    TablePair --> Card
    Player o-- Card : hand
    ComputerPlayer ..> GameView : reads
    GameFileStore ..> DurakGame : creates / reads
    MainFrame --> DurakGame
    MainFrame --> GameFileStore
    MainFrame *-- TablePanel
    MainFrame ..> NewGameDialog
```

## Why these relationships

- **TurnRole → AttackerRole / DefenderRole (abstract class, as suggested by the guide).** The same user action – "play this card" or "finish" – means something different for each role: for an attacker a card is an attack or throw-in and finishing means *Done*; for the defender a card beats an attack card and finishing means *Take*. `DurakGame.roleOf(player)` returns the right object and the GUI simply calls it (the button text also comes from the role).
- **Player → HumanPlayer / ComputerPlayer.** Both have a name and a hand (shared state); only the computer decides automatically (overridden `decide`).
- **DefenseRule and ThrowInRule (interfaces, as suggested by the guide).** They check different actions on the table pairs. The throw-in variant is chosen per game; two implementations share the rank check through a default method, the third (`AttackRanksThrowInRule`) overrides it.
- **TransferRule (interface).** The optional transfer feature is a rule object too: `NoTransferRule` for classic Durak, `SameRankTransferRule` for perevodnoy. `TurnRole.transfer` rejects by default and only `DefenderRole` overrides it.
- **GameView (interface).** Computer players receive a read-only view, so a strategy cannot change the game by mistake.
- **Composition.** `DurakGame` owns its table, talon, discard pile and role objects; players and rules are passed in. `TablePair` and `Card` are small immutable value classes.
