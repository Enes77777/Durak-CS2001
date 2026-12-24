package durak.model;

import java.util.List;

/**
 * Perevodnoy Durak: while no attack card has been beaten yet, the defender may add a card
 * of the same rank and pass the whole attack on to the next player.
 */
public class SameRankTransferRule implements TransferRule {

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean canTransfer(Card card, List<TablePair> table) {
        if (card == null || table.isEmpty()) {
            return false;
        }
        for (TablePair pair : table) {
            if (pair.isDefended() || pair.getAttack().getRank() != card.getRank()) {
                return false;
            }
        }
        return true;
    }
}
