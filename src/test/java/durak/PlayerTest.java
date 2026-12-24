package durak;

import durak.logic.DurakGame;
import durak.model.Card;
import durak.model.ComputerPlayer;
import durak.model.Decision;
import durak.model.HumanPlayer;
import durak.model.OpenThrowInRule;
import durak.model.Player;
import org.junit.Test;

import java.util.List;

import static durak.TestGames.build;
import static durak.TestGames.cards;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PlayerTest {

    @Test(expected = IllegalArgumentException.class)
    public void blankNameIsRejected() {
        new HumanPlayer("   ");
    }

    @Test(expected = IllegalArgumentException.class)
    public void tooLongNameIsRejected() {
        new HumanPlayer("x".repeat(Player.MAX_NAME_LENGTH + 1));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void handIsReadOnlyFromOutside() {
        Player p = new HumanPlayer("A");
        p.setHand(cards("7H 8H"));
        p.getHand().clear();
    }

    @Test(expected = IllegalArgumentException.class)
    public void removingACardNotHeldFails() {
        Player p = new HumanPlayer("A");
        p.setHand(cards("7H"));
        p.removeCard(Card.parse("8H"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void addingADuplicateCardFails() {
        Player p = new HumanPlayer("A");
        p.setHand(cards("7H"));
        p.addCards(cards("7H"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void computerDelayOutsideRangeIsRejected() {
        new ComputerPlayer("Bot", 10);
    }

    /** Overridden methods called through the abstract Player type. */
    @Test
    public void subclassesOverrideBehaviourThroughSuperclassReference() {
        Player[] ps = {new HumanPlayer("Ada"), new ComputerPlayer("Bot", 700)};
        assertFalse(ps[0].isAutomatic());
        assertTrue(ps[1].isAutomatic());
        assertEquals("HUMAN", ps[0].getStorageCode());
        assertEquals("COMPUTER", ps[1].getStorageCode());
        assertEquals(0, ps[0].getActionDelayMs());
        assertEquals(700, ps[1].getActionDelayMs());
    }

    @Test(expected = IllegalStateException.class)
    public void humanCannotDecideAutomatically() {
        Player h = new HumanPlayer("Ada");
        DurakGame g = DurakGame.deal(List.of(h, new HumanPlayer("Ben")), new durak.model.StandardDefenseRule(),
                new OpenThrowInRule(), new java.util.Random(1));
        h.decide(g, 0);
    }

    @Test
    public void computerOpensWithCheapestNonTrump() {
        Player bot = new ComputerPlayer("Bot", 500);
        DurakGame g = build(List.of(bot, new HumanPlayer("Ann")), new OpenThrowInRule(),
                new String[] {"9H 6D 6S AC 7D QS", "6H 7H 8H 10H JH QH"}, "", "6C", "AD", true, 0, 1, 6, "", false);
        Decision d = bot.decide(g, 0);
        assertEquals(Decision.Kind.PLAY, d.getKind());
        assertEquals(Card.parse("6S"), d.getCard());   // 6D is trump, so 6S is cheaper
    }

    @Test
    public void computerDefendsWithCheapestBeatingCard() {
        Player bot = new ComputerPlayer("Bot", 500);
        DurakGame g = build(List.of(new HumanPlayer("Ann"), bot), new OpenThrowInRule(),
                new String[] {"6H 7H 8H 6C 7C", "KH 10H 6D 7S 8S 9S"}, "9H", "6S", "AD", true, 0, 1, 6, "", false);
        Decision d = bot.decide(g, 1);
        assertEquals(Card.parse("10H"), d.getCard());
        assertEquals(0, d.getTargetPair());
    }

    @Test
    public void computerTakesWhenItCannotBeat() {
        Player bot = new ComputerPlayer("Bot", 500);
        DurakGame g = build(List.of(new HumanPlayer("Ann"), bot), new OpenThrowInRule(),
                new String[] {"6H 7H 8H 6C 7C", "6S 7S 8S 9S 10S JS"}, "AH", "6D", "AD", true, 0, 1, 6, "", false);
        assertEquals(Decision.Kind.FINISH, bot.decide(g, 1).getKind());
    }

    @Test
    public void computerKeepsExpensiveCardsWhileTalonHasCards() {
        Player bot = new ComputerPlayer("Bot", 500);
        // table 9H beaten by 10H; bot only has a trump 9 and a high card with a matching rank
        DurakGame g = build(List.of(bot, new HumanPlayer("Ann")), new OpenThrowInRule(),
                new String[] {"9D 10S", "6H 7H 8H 6C 7C"}, "9H/10H", "6S", "AD", true, 0, 1, 6, "", false);
        // 10S is cheap (non-trump, rank 10) -> throws it in
        assertEquals(Card.parse("10S"), bot.decide(g, 0).getCard());

        Player bot2 = new ComputerPlayer("Bot2", 500);
        DurakGame g2 = build(List.of(bot2, new HumanPlayer("Ann")), new OpenThrowInRule(),
                new String[] {"9D KS", "6H 7H 8H 6C 7C"}, "9H/10H", "6S", "AD", true, 0, 1, 6, "", false);
        assertEquals(Decision.Kind.FINISH, bot2.decide(g2, 0).getKind());   // only a trump would fit
    }
}
