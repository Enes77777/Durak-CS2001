package durak;

import durak.model.AttackerOnlyThrowInRule;
import durak.model.Card;
import durak.model.DefenseRule;
import durak.model.Deck;
import durak.model.OpenThrowInRule;
import durak.model.StandardDefenseRule;
import durak.model.Suit;
import durak.model.ThrowInRule;
import org.junit.Test;

import java.util.HashSet;

import static durak.TestGames.table;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CardAndRuleTest {
    private final DefenseRule rule = new StandardDefenseRule();

    @Test
    public void allCardCodesRoundTrip() {
        for (Card c : Deck.standard()) {
            assertEquals(c, Card.parse(c.getCode()));
        }
    }

    @Test
    public void ranksBelowSixAndBadCodesAreRejected() {
        for (String bad : new String[] {"5H", "2C", "1S", "AZ", "", "Q"}) {
            try {
                Card.parse(bad);
                fail("Expected rejection of \"" + bad + "\"");
            } catch (IllegalArgumentException expected) {
                // ok
            }
        }
    }

    @Test
    public void deckHas36DifferentCards() {
        assertEquals(36, Deck.standard().size());
        assertEquals(36, new HashSet<>(Deck.standard()).size());
    }

    @Test
    public void sameSuitHigherBeatsLowerDoesNot() {
        assertTrue(rule.canBeat(Card.parse("7H"), Card.parse("9H"), Suit.SPADES));
        assertFalse(rule.canBeat(Card.parse("9H"), Card.parse("7H"), Suit.SPADES));
    }

    @Test
    public void otherSuitOnlyBeatsWhenTrump() {
        assertFalse(rule.canBeat(Card.parse("7H"), Card.parse("AC"), Suit.SPADES));
        assertTrue(rule.canBeat(Card.parse("AH"), Card.parse("6S"), Suit.SPADES));
    }

    @Test
    public void trumpIsBeatenOnlyByHigherTrump() {
        assertFalse(rule.canBeat(Card.parse("8S"), Card.parse("AH"), Suit.SPADES));
        assertFalse(rule.canBeat(Card.parse("8S"), Card.parse("7S"), Suit.SPADES));
        assertTrue(rule.canBeat(Card.parse("8S"), Card.parse("9S"), Suit.SPADES));
    }

    /** The two ThrowInRule implementations, used through the interface, disagree for a third player. */
    @Test
    public void throwInVariantsDecideWhoMayAdd() {
        ThrowInRule[] rules = {new OpenThrowInRule(), new AttackerOnlyThrowInRule()};
        // main attacker 0, defender 1, other player 2
        assertTrue(rules[0].mayThrowIn(2, 0, 1));
        assertFalse(rules[1].mayThrowIn(2, 0, 1));
        assertTrue(rules[0].mayThrowIn(0, 0, 1));
        assertTrue(rules[1].mayThrowIn(0, 0, 1));
        assertFalse(rules[0].mayThrowIn(1, 0, 1));
        assertFalse(rules[1].mayThrowIn(1, 0, 1));
    }

    @Test
    public void throwInRankMayMatchAttackOrDefenseCards() {
        ThrowInRule r = new OpenThrowInRule();
        assertTrue(r.rankAllowed(Card.parse("7C"), table("7H/9H")));
        assertTrue(r.rankAllowed(Card.parse("9C"), table("7H/9H")));
        assertFalse(r.rankAllowed(Card.parse("8C"), table("7H/9H")));
    }
}
