# Selected ruleset and simplifications (Project 83 – Durak)

The project guide asks for a 36-card deck, a documented throw-in variant, trump, attack limits, defense pairs, pickup and refilling in the correct order. This is the exact ruleset implemented.

## Deck and deal
- 36 cards: 6, 7, 8, 9, 10, J, Q, K, A in four suits. 2–4 players.
- Each player receives 6 cards. The next card is turned face up; its suit is the **trump** suit. It lies under the talon and is the **last** card to be drawn.

## Bouts
- The player holding the **lowest trump** attacks first (if nobody holds a trump: player 1).
- The **main attacker** plays any card against the next player clockwise, the **defender**.

## Defending
- An attack card is beaten by a **higher card of the same suit**, or by **any trump** if the attack card is not a trump. A trump is beaten only by a higher trump.
- The defender may choose which unbeaten attack card to beat.
- If the defender cannot or will not beat the cards, they choose **Take the cards**.

## Throwing in
- After the first card, attackers may add cards whose **rank is already on the table** (attack or defense cards).
- Variant chosen at the start of a game:
  - **Everyone throws in (default):** all players except the defender may add cards.
  - **Only the main attacker throws in.**
  - **Only ranks of attack cards:** all players except the defender may add, but the ranks of defense cards do not count.
- Limits: at most **6 attack cards** per bout, and never more than the defender held at the start of the bout; unbeaten cards can never exceed the defender's current hand.
- Attackers press **Done** when they do not want to add more. Adding a new card re-opens the chance for everyone to add.
- While the defender is taking, attackers may still throw in matching cards (within the limits) before the defender picks up.

## Transferring (optional, additional feature)
- Switched on in the New game dialog; off by default.
- While no attack card has been beaten and the defender has not chosen to take, the defender may add a card of the **same rank** and pass the whole attack to the next player clockwise who holds cards.
- The new defender must hold at least as many cards as are then on the table. That hand size (at most 6) becomes the limit of the bout.
- The old defender becomes the main attacker, so they draw first when the bout ends.
- An attack may be transferred several times. With two players it goes back to the attacker.
- Simplification: a trump of the same rank must be played like any other card; showing it without playing it is not supported.

## End of a bout
- **Successful defense:** all attack cards are beaten and no attacker can or wants to add more → all table cards are discarded; the **defender attacks next**.
- **Pickup:** the defender takes all table cards; the **player after the defender** attacks next.
- **Refill order:** everyone draws back up to 6 cards: main attacker first, then the other attackers clockwise, the defender last.

## End of the game
- When the talon is empty, players without cards are out.
- The last player still holding cards is the **durak** (loser). If the last cards leave at the same time, the game is a draw.

## Simplifications (documented on purpose)
- Hands of human players are visible on the shared screen (computer hands are hidden). With several human players, all human hands are visible.
- No special 5-card limit for the very first bout.
- One game only, no multi-game score.
