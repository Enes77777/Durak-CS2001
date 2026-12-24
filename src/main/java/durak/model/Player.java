package durak.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/**
 * Abstract base class for human and computer players.
 * Shared state: name and hand. The hand is private; others get a read-only view.
 */
public abstract class Player {
    public static final int HAND_SIZE = 6;
    public static final int MAX_NAME_LENGTH = 20;

    private final String name;
    private final List<Card> hand = new ArrayList<>();

    protected Player(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Player name must not be empty.");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Player name must be at most " + MAX_NAME_LENGTH + " characters.");
        }
        if (trimmed.contains("\n") || trimmed.contains("\r")) {
            throw new IllegalArgumentException("Player name must be a single line.");
        }
        this.name = trimmed;
    }

    public String getName() {
        return name;
    }

    public List<Card> getHand() {
        return Collections.unmodifiableList(hand);
    }

    public int handSize() {
        return hand.size();
    }

    public boolean hasCards() {
        return !hand.isEmpty();
    }

    public boolean holds(Card card) {
        return hand.contains(card);
    }

    /** Adds cards (drawing from the talon or picking up the table). */
    public void addCards(Collection<Card> cards) {
        for (Card c : cards) {
            if (c == null) {
                throw new IllegalArgumentException("Card must not be null.");
            }
            if (hand.contains(c)) {
                throw new IllegalArgumentException(name + " already holds " + c + ".");
            }
        }
        hand.addAll(cards);
    }

    public void removeCard(Card card) {
        if (!hand.remove(card)) {
            throw new IllegalArgumentException(name + " does not hold " + card + ".");
        }
    }

    /** Replaces the whole hand (used when loading a save file). */
    public void setHand(List<Card> cards) {
        for (Card c : cards) {
            if (c == null) {
                throw new IllegalArgumentException(name + ": hand contains an empty card.");
            }
        }
        if (new HashSet<>(cards).size() != cards.size()) {
            throw new IllegalArgumentException(name + ": hand contains a duplicate card.");
        }
        hand.clear();
        hand.addAll(cards);
    }

    public abstract boolean isAutomatic();

    public abstract String getTypeName();

    public abstract String getStorageCode();

    /** Thinking time of a computer player in ms; 0 for humans. */
    public int getActionDelayMs() {
        return 0;
    }

    /** Computer players decide here; human players act with the mouse, so the base version refuses. */
    public Decision decide(GameView view, int myIndex) {
        throw new IllegalStateException(name + " plays with the mouse.");
    }

    @Override
    public String toString() {
        return name + " (" + getTypeName() + ")";
    }
}
