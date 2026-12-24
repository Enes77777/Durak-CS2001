package durak.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** One attack card on the table and the card that beat it (null while it is not beaten). Immutable. */
public final class TablePair {
    private final Card attack;
    private final Card defense;

    public TablePair(Card attack, Card defense) {
        this.attack = Objects.requireNonNull(attack, "attack card");
        this.defense = defense;
    }

    public Card getAttack() {
        return attack;
    }

    /** The beating card, or null. */
    public Card getDefense() {
        return defense;
    }

    public boolean isDefended() {
        return defense != null;
    }

    public TablePair withDefense(Card card) {
        if (defense != null) {
            throw new IllegalStateException(attack + " is already beaten.");
        }
        return new TablePair(attack, Objects.requireNonNull(card, "defense card"));
    }

    public List<Card> cards() {
        List<Card> list = new ArrayList<>(2);
        list.add(attack);
        if (defense != null) {
            list.add(defense);
        }
        return list;
    }

    @Override
    public String toString() {
        return attack + (defense == null ? "" : "/" + defense);
    }
}
