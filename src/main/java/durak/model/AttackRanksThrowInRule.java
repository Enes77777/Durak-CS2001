package durak.model;

import java.util.List;

/**
 * Added in the design-evaluation exercise. Everyone except the defender may throw in,
 * but only ranks of ATTACK cards count; the ranks of the defender's cards do not.
 */
public class AttackRanksThrowInRule implements ThrowInRule {
    public static final String CODE = "ATTACK_RANKS";

    @Override
    public boolean mayThrowIn(int playerIndex, int mainAttackerIndex, int defenderIndex) {
        return playerIndex != defenderIndex;
    }

    /** Replaces the shared default check, which also accepts the ranks of defense cards. */
    @Override
    public boolean rankAllowed(Card card, List<TablePair> table) {
        for (TablePair pair : table) {
            if (pair.getAttack().getRank() == card.getRank()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public String getDisplayName() {
        return "Only ranks of attack cards";
    }

    @Override
    public String describe() {
        return "every player except the defender may add cards, but only with the rank of an attack card";
    }
}
