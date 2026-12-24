package durak.model;

/**
 * Classic rule: beat with a higher card of the same suit, or with any trump
 * if the attack card is not a trump. A trump is beaten only by a higher trump.
 */
public class StandardDefenseRule implements DefenseRule {

    @Override
    public boolean canBeat(Card attack, Card defense, Suit trump) {
        if (attack == null || defense == null || trump == null) {
            return false;
        }
        if (defense.getSuit() == attack.getSuit()) {
            return defense.getRank().getValue() > attack.getRank().getValue();
        }
        return defense.getSuit() == trump;   // different suit: only a trump beats a non-trump
    }

    @Override
    public String describe() {
        return "beat with a higher card of the same suit, or with a trump";
    }
}
