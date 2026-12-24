package durak.model;

import java.util.List;

/**
 * Application-defined interface: who may add ("throw in") extra attack cards,
 * and which cards may be added. Implementations: OpenThrowInRule, AttackerOnlyThrowInRule.
 */
public interface ThrowInRule {

    /** May this player add cards in the current bout (besides the first card)? */
    boolean mayThrowIn(int playerIndex, int mainAttackerIndex, int defenderIndex);

    /** Shared rule for both variants: the rank must already be on the table (attack or defense card). */
    default boolean rankAllowed(Card card, List<TablePair> table) {
        for (TablePair pair : table) {
            for (Card c : pair.cards()) {
                if (c.getRank() == card.getRank()) {
                    return true;
                }
            }
        }
        return false;
    }

    String getCode();

    String getDisplayName();

    String describe();
}
