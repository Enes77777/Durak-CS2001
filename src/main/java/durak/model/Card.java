package durak.model;

import java.util.Objects;

/** Immutable playing card. Equal if rank and suit are equal. */
public final class Card {
    private final Rank rank;
    private final Suit suit;

    public Card(Rank rank, Suit suit) {
        this.rank = Objects.requireNonNull(rank, "rank");
        this.suit = Objects.requireNonNull(suit, "suit");
    }

    public Rank getRank() {
        return rank;
    }

    public Suit getSuit() {
        return suit;
    }

    /** Save-file code, e.g. "10H", "AS", "6C". */
    public String getCode() {
        return rank.getLabel() + suit.getCode();
    }

    /** GUI text, e.g. "10♥". */
    public String getDisplayText() {
        return rank.getLabel() + suit.getSymbol();
    }

    public static Card parse(String code) {
        if (code == null || code.trim().length() < 2) {
            throw new IllegalArgumentException("Invalid card code: \"" + code + "\"");
        }
        String c = code.trim();
        return new Card(Rank.fromLabel(c.substring(0, c.length() - 1)), Suit.fromCode(c.charAt(c.length() - 1)));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Card)) {
            return false;
        }
        Card other = (Card) o;
        return rank == other.rank && suit == other.suit;
    }

    @Override
    public int hashCode() {
        return Objects.hash(rank, suit);
    }

    @Override
    public String toString() {
        return getDisplayText();
    }
}
