package durak.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Simple computer opponent:
 * - attacks with its cheapest card (non-trumps first, low ranks first);
 * - throws in only cheap non-trump cards while the talon still has cards;
 * - if transferring is allowed, passes the attack on with a non-trump card when it can;
 * - defends each attack card with the cheapest card that beats it, otherwise takes.
 */
public class ComputerPlayer extends Player {
    public static final String CODE = "COMPUTER";
    public static final int MIN_DELAY_MS = 200;
    public static final int MAX_DELAY_MS = 5000;

    private final int actionDelayMs;

    public ComputerPlayer(String name, int actionDelayMs) {
        super(name);
        if (actionDelayMs < MIN_DELAY_MS || actionDelayMs > MAX_DELAY_MS) {
            throw new IllegalArgumentException("Computer delay must be between "
                    + MIN_DELAY_MS + " and " + MAX_DELAY_MS + " ms.");
        }
        this.actionDelayMs = actionDelayMs;
    }

    @Override
    public boolean isAutomatic() {
        return true;
    }

    @Override
    public String getTypeName() {
        return "Computer";
    }

    @Override
    public String getStorageCode() {
        return CODE;
    }

    @Override
    public int getActionDelayMs() {
        return actionDelayMs;
    }

    @Override
    public Decision decide(GameView view, int myIndex) {
        List<Card> sorted = cheapestFirst(view.getTrumpSuit());
        return myIndex == view.getDefenderIndex() ? defend(view, myIndex, sorted) : attack(view, myIndex, sorted);
    }

    private Decision defend(GameView view, int myIndex, List<Card> sorted) {
        for (Card c : sorted) {   // transferring with a non-trump is cheaper than beating or taking
            if (c.getSuit() != view.getTrumpSuit() && view.canTransferWith(myIndex, c)) {
                return Decision.transfer(c);
            }
        }
        List<TablePair> table = view.getTable();
        for (int i = 0; i < table.size(); i++) {
            TablePair pair = table.get(i);
            if (pair.isDefended()) {
                continue;
            }
            for (Card c : sorted) {
                if (view.canBeat(pair.getAttack(), c)) {
                    return Decision.play(c, i);
                }
            }
            return Decision.finish();   // cannot beat this card: take everything
        }
        return Decision.finish();
    }

    private Decision attack(GameView view, int myIndex, List<Card> sorted) {
        boolean opening = view.getTable().isEmpty();
        for (Card c : sorted) {
            if (!view.canAttackWith(myIndex, c)) {
                continue;
            }
            if (opening) {
                return Decision.play(c, -1);
            }
            boolean cheap = c.getSuit() != view.getTrumpSuit() && c.getRank().getValue() <= Rank.TEN.getValue();
            if (cheap || view.getTalonSize() == 0) {
                return Decision.play(c, -1);
            }
        }
        return Decision.finish();
    }

    /** Hand sorted so that the card the computer would rather give away comes first. */
    private List<Card> cheapestFirst(Suit trump) {
        List<Card> sorted = new ArrayList<>(getHand());
        sorted.sort(Comparator.comparing((Card c) -> c.getSuit() == trump)
                .thenComparing(c -> c.getRank().getValue()));
        return sorted;
    }
}
