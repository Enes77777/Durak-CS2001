package durak.model;

import java.util.List;

/**
 * Read-only view of a running game, given to computer players so they can decide
 * without being able to change the game. Implemented by durak.logic.DurakGame.
 */
public interface GameView {

    Suit getTrumpSuit();

    /** Copy of the cards on the table. */
    List<TablePair> getTable();

    int getMainAttackerIndex();

    int getDefenderIndex();

    boolean isDefenderTaking();

    int getTalonSize();

    /** Would the game accept this card as an attack / throw-in from this player right now? */
    boolean canAttackWith(int playerIndex, Card card);

    /** Could this player (the defender) pass the attack on with this card right now? */
    boolean canTransferWith(int playerIndex, Card card);

    /** Does the defense card beat the attack card under the current trump? */
    boolean canBeat(Card attack, Card defense);
}
