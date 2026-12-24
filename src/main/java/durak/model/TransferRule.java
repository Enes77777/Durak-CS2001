package durak.model;

import java.util.List;

/**
 * Application-defined interface: may the defender pass the attack on to the next player
 * by adding this card? Implementations: NoTransferRule (classic Durak) and
 * SameRankTransferRule (perevodnoy Durak).
 */
public interface TransferRule {

    /** Is transferring part of this game at all? */
    boolean isEnabled();

    /** Does the card fit the cards on the table? Hand sizes and limits are checked by DurakGame. */
    boolean canTransfer(Card card, List<TablePair> table);
}
