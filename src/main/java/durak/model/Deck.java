package durak.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Creates the 36-card Durak deck (6 to Ace in four suits). */
public final class Deck {
    public static final int SIZE = 36;

    private Deck() {
    }

    public static List<Card> standard() {
        List<Card> cards = new ArrayList<>(SIZE);
        for (Suit s : Suit.values()) {
            for (Rank r : Rank.values()) {
                cards.add(new Card(r, s));
            }
        }
        return cards;
    }

    /** Pass a seeded Random in tests for repeatable deals. */
    public static List<Card> shuffled(Random random) {
        List<Card> cards = standard();
        Collections.shuffle(cards, random);
        return cards;
    }
}
