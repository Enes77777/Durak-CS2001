package durak.model;

import java.util.List;

/** Classic Durak: an attack can never be transferred. */
public class NoTransferRule implements TransferRule {

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    public boolean canTransfer(Card card, List<TablePair> table) {
        return false;
    }
}
