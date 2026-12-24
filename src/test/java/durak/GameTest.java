package durak;

import durak.logic.ActionResult;
import durak.logic.AttackerRole;
import durak.logic.DefenderRole;
import durak.logic.DurakGame;
import durak.model.AttackerOnlyThrowInRule;
import durak.model.Card;
import durak.model.ComputerPlayer;
import durak.model.Decision;
import durak.model.HumanPlayer;
import durak.model.OpenThrowInRule;
import durak.model.Player;
import durak.model.StandardDefenseRule;
import durak.model.TablePair;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static durak.TestGames.build;
import static durak.TestGames.snapshot;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class GameTest {
    private Player ann;
    private Player ben;
    private Player cem;

    @Before
    public void setUp() {
        ann = new HumanPlayer("Ann");
        ben = new HumanPlayer("Ben");
        cem = new HumanPlayer("Cem");
    }

    private static Card c(String code) {
        return Card.parse(code);
    }

    @Test
    public void dealGivesSixCardsTrumpUnderTalonAndLowestTrumpAttacks() {
        DurakGame g = DurakGame.deal(List.of(ann, ben, cem), new StandardDefenseRule(), new OpenThrowInRule(),
                new Random(42));
        Set<Card> all = new HashSet<>(g.getTalonCards());
        for (Player p : g.getPlayers()) {
            assertEquals(6, p.handSize());
            all.addAll(p.getHand());
        }
        assertEquals(36, all.size());
        assertEquals(36 - 18, g.getTalonSize());
        List<Card> talon = g.getTalonCards();
        assertEquals(g.getTrumpCard(), talon.get(talon.size() - 1));

        int expected = 0;
        int best = 99;
        for (int i = 0; i < 3; i++) {
            for (Card card : g.getPlayer(i).getHand()) {
                if (card.getSuit() == g.getTrumpSuit() && card.getRank().getValue() < best) {
                    best = card.getRank().getValue();
                    expected = i;
                }
            }
        }
        assertEquals(expected, g.getMainAttackerIndex());
        assertEquals((expected + 1) % 3, g.getDefenderIndex());
    }

    @Test(expected = IllegalArgumentException.class)
    public void fivePlayersAreRejected() {
        DurakGame.deal(List.of(ann, ben, cem, new HumanPlayer("D"), new HumanPlayer("E")),
                new StandardDefenseRule(), new OpenThrowInRule(), new Random());
    }

    private DurakGame threePlayers(boolean attackerOnly) {
        return build(new ArrayList<>(List.of(ann, ben, cem)),
                attackerOnly ? new AttackerOnlyThrowInRule() : new OpenThrowInRule(),
                new String[] {"7H 7C 9C 10C JC QC", "6S 8S 9S 10S JS QS", "7S KH QH JH 10H 9H"},
                "", "6D 8D", "AD", true, 0, 1, 6, "", false);
    }

    @Test
    public void onlyTheMainAttackerOpensTheBout() {
        DurakGame g = threePlayers(false);
        ActionResult r = g.playCard(2, c("7S"), -1);
        assertFalse(r.isAccepted());
        assertTrue(r.getMessage().contains("starts this attack"));
        assertTrue(g.playCard(0, c("7H"), -1).isAccepted());
    }

    @Test
    public void throwInNeedsARankThatIsOnTheTable() {
        DurakGame g = threePlayers(false);
        g.playCard(0, c("7H"), -1);
        assertFalse(g.playCard(2, c("KH"), -1).isAccepted());
        assertTrue(g.playCard(2, c("7S"), -1).isAccepted());
        assertEquals(2, g.getTable().size());
    }

    @Test
    public void attackerOnlyVariantStopsOtherPlayersFromThrowingIn() {
        DurakGame g = threePlayers(true);
        g.playCard(0, c("7H"), -1);
        ActionResult r = g.playCard(2, c("7S"), -1);
        assertFalse(r.isAccepted());
        assertTrue(r.getMessage().contains("may not add"));
        assertTrue(g.playCard(0, c("7C"), -1).isAccepted());   // the main attacker still may
    }

    private DurakGame twoPlayers() {
        return build(new ArrayList<>(List.of(ann, ben)), new OpenThrowInRule(),
                new String[] {"7H 9C 10C JC QC KC", "8H 6H 6S 7S 6D 9S"}, "", "7D 8D", "AD", true, 0, 1, 6, "", false);
    }

    @Test
    public void defenseNeedsHigherSameSuitOrTrump() {
        DurakGame g = twoPlayers();
        g.playCard(0, c("7H"), -1);
        assertFalse(g.playCard(1, c("6H"), -1).isAccepted());   // lower heart
        assertFalse(g.playCard(1, c("9S"), -1).isAccepted());   // other suit, not trump
        assertTrue(g.playCard(1, c("6D"), -1).isAccepted());    // trump
    }

    @Test
    public void rejectedActionsChangeNothing() {
        DurakGame g = twoPlayers();
        g.playCard(0, c("7H"), -1);
        String before = snapshot(g);
        assertFalse(g.playCard(1, c("6H"), -1).isAccepted());
        assertFalse(g.playCard(0, c("KC"), -1).isAccepted());
        assertFalse(g.playCard(1, c("AS"), -1).isAccepted());   // not in hand
        assertFalse(g.playCard(0, c("9C"), 3).isAccepted());    // rank not on table
        assertEquals(before, snapshot(g));
    }

    @Test
    public void successfulDefenseDiscardsRefillsAndDefenderAttacksNext() {
        DurakGame g = twoPlayers();
        int discardBefore = g.getDiscard().size();
        g.playCard(0, c("7H"), -1);
        ActionResult r = g.playCard(1, c("8H"), -1);
        // Ann has no 7 or 8 to throw in, so the bout ends at once
        assertTrue(r.getMessage(), r.getMessage().contains("beat everything"));
        assertEquals(discardBefore + 2, g.getDiscard().size());
        assertTrue(g.getTable().isEmpty());
        assertEquals(6, ann.handSize());           // attacker drew first: 7D
        assertTrue(ann.holds(c("7D")));
        assertTrue(ben.holds(c("8D")));            // defender drew last
        assertEquals(1, g.getTalonSize());         // only the trump card is left
        assertEquals(1, g.getMainAttackerIndex());
        assertEquals(0, g.getDefenderIndex());
    }

    @Test
    public void defenderTakesAndOthersThrowInFirst() {
        DurakGame g = threePlayers(false);
        g.playCard(0, c("7H"), -1);
        assertTrue(g.finish(1).isAccepted());               // Ben takes
        assertTrue(g.isDefenderTaking());
        assertTrue(g.playCard(0, c("7C"), -1).isAccepted()); // Ann throws in while Ben is taking
        ActionResult last = g.playCard(2, c("7S"), -1);      // Cem throws in; nobody has another 7
        assertTrue(last.getMessage(), last.getMessage().contains("picks up 3 cards"));
        assertEquals(9, ben.handSize());
        assertEquals(2, g.getMainAttackerIndex());          // player after the defender attacks next
        assertEquals(0, g.getDefenderIndex());
        assertEquals(0, g.getTalonSize());
    }

    @Test
    public void attackLimitAndDefenderHandSizeAreEnforced() {
        // limit 2 for this bout
        DurakGame g = build(new ArrayList<>(List.of(ann, ben)), new OpenThrowInRule(),
                new String[] {"6H 6C 6S 9C 10C JC", "QD KD"}, "", "", "AD", false, 0, 1, 2, "", false);
        assertTrue(g.playCard(0, c("6H"), -1).isAccepted());
        assertTrue(g.playCard(0, c("6C"), -1).isAccepted());
        ActionResult r = g.playCard(0, c("6S"), -1);
        assertFalse(r.isAccepted());
        assertTrue(r.getMessage(), r.getMessage().contains("limit"));

        // limit 6, but Ben only holds 2 cards: max 2 unbeaten cards
        Player a2 = new HumanPlayer("Ann");
        Player b2 = new HumanPlayer("Ben");
        DurakGame g2 = build(new ArrayList<>(List.of(a2, b2)), new OpenThrowInRule(),
                new String[] {"6H 6C 6S 9C 10C JC", "QD KD"}, "", "", "AD", false, 0, 1, 6, "", false);
        g2.playCard(0, c("6H"), -1);
        g2.playCard(0, c("6C"), -1);
        ActionResult r2 = g2.playCard(0, c("6S"), -1);
        assertFalse(r2.isAccepted());
        assertTrue(r2.getMessage(), r2.getMessage().contains("more cards than they hold"));
    }

    @Test
    public void defenderCanChooseWhichCardToBeat() {
        DurakGame g = build(new ArrayList<>(List.of(ann, ben)), new OpenThrowInRule(),
                new String[] {"6H 9C 10C JC QC KC", "8H 8S 9S 10S JS QS"}, "6S/7S 7H", "", "AD", false, 0, 1, 6, "", false);
        assertFalse(g.playCard(1, c("8H"), 0).isAccepted());   // position 0 is already beaten
        assertTrue(g.playCard(1, c("8H"), 1).isAccepted());
        // all beaten; Ann has 6H (rank 6 is on the table) so the bout continues
        assertEquals(2, g.getTable().size());
        assertTrue(g.getTable().get(1).isDefended());
    }

    @Test
    public void finishMeansDoneOrTakeDependingOnRole() {
        DurakGame g = threePlayers(false);
        assertTrue(g.roleOf(1) instanceof DefenderRole);
        assertTrue(g.roleOf(0) instanceof AttackerRole);
        assertEquals("Take the cards", g.roleOf(1).getFinishLabel());

        assertFalse(g.finish(0).isAccepted());               // must open with a card
        assertFalse(g.finish(1).isAccepted());               // nothing to take yet
        g.playCard(0, c("7H"), -1);
        assertTrue(g.finish(2).isAccepted());                // Cem: Done
        assertTrue(g.hasPassed(2));
        assertTrue(g.finish(1).isAccepted());                // Ben: Take
        assertTrue(g.isDefenderTaking());
    }

    @Test
    public void takeIsRefusedWhenEverythingIsBeaten() {
        DurakGame g = build(new ArrayList<>(List.of(ann, ben)), new OpenThrowInRule(),
                new String[] {"6H 9C 10C JC QC KC", "8H 7C 9S 10S JS QS"}, "6S/7S", "", "AD", false, 0, 1, 6, "", false);
        ActionResult r = g.finish(1);
        assertFalse(r.isAccepted());
        assertTrue(r.getMessage().contains("no need"));
    }

    @Test
    public void lastPlayerWithCardsIsTheDurak() {
        DurakGame g = build(new ArrayList<>(List.of(ann, ben)), new OpenThrowInRule(),
                new String[] {"7H KC", "8H"}, "", "", "AD", false, 0, 1, 1, "", false);
        g.playCard(0, c("7H"), -1);
        g.playCard(1, c("8H"), -1);
        assertTrue(g.isFinished());
        assertSame(ann, g.getLoser());
        assertFalse(g.playCard(0, c("KC"), -1).isAccepted());
    }

    @Test
    public void lastCardsAtTheSameTimeIsADraw() {
        DurakGame g = build(new ArrayList<>(List.of(ann, ben)), new OpenThrowInRule(),
                new String[] {"7H", "8H"}, "", "", "AD", false, 0, 1, 1, "", false);
        g.playCard(0, c("7H"), -1);
        g.playCard(1, c("8H"), -1);
        assertTrue(g.isFinished());
        assertNull(g.getLoser());
    }

    @Test
    public void computerDefenderIsAskedToActFirst() {
        Player bot = new ComputerPlayer("Bot", 300);
        DurakGame g = build(new ArrayList<>(List.of(ann, bot)), new OpenThrowInRule(),
                new String[] {"7H 9C 10C JC QC KC", "8H 6H 6S 7S 6D 9S"}, "", "7D 8D", "AD", true, 0, 1, 6, "", false);
        assertEquals(-1, g.nextComputerToAct());   // Ann (human) must open
        g.playCard(0, c("7H"), -1);
        assertEquals(1, g.nextComputerToAct());
    }

    @Test
    public void restoreRejectsInconsistentData() {
        String[] hands = {"7H 9C 10C JC QC KC", "8H 6H 6S 7S 6D 9S"};
        expectRestoreFailure(() -> build(new ArrayList<>(List.of(ann, ben)), new OpenThrowInRule(), hands,
                "9C", "7D", "AD", true, 0, 1, 6, "", false), "more than once");
        expectRestoreFailure(() -> build(new ArrayList<>(List.of(new HumanPlayer("A"), new HumanPlayer("B"))),
                new OpenThrowInRule(), hands, "", "7D", "AD", true, 0, 0, 6, "", false), "positions");
        expectRestoreFailure(() -> DurakGame.restore(List.of(new HumanPlayer("A"), new HumanPlayer("B")),
                new StandardDefenseRule(), new OpenThrowInRule(), List.of(c("AD"), c("7D")), c("AD"),
                List.of(), List.of(), 0, 1, 6, Set.of(), false), "last card of the talon");
        expectRestoreFailure(() -> DurakGame.restore(List.of(new HumanPlayer("A"), new HumanPlayer("B")),
                new StandardDefenseRule(), new OpenThrowInRule(), List.of(c("AD")), c("AD"),
                List.of(), List.<TablePair>of(), 0, 1, 6, Set.of(), false), "missing");
    }

    private void expectRestoreFailure(Runnable r, String text) {
        try {
            r.run();
            fail("Expected IllegalArgumentException containing \"" + text + "\"");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(text));
        }
    }

    /** 300 computer-only games with 2-4 players always end and never lose a card. */
    @Test
    public void computerGamesAlwaysFinish() {
        for (int seed = 0; seed < 300; seed++) {
            int n = 2 + seed % 3;
            List<Player> ps = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                ps.add(new ComputerPlayer("C" + i, 300));
            }
            DurakGame g = DurakGame.deal(ps, new StandardDefenseRule(),
                    seed % 2 == 0 ? new OpenThrowInRule() : new AttackerOnlyThrowInRule(), new Random(seed));
            for (int step = 0; !g.isFinished(); step++) {
                assertTrue("game " + seed + " too long", step < 2000);
                int p = g.nextComputerToAct();
                assertTrue("game " + seed + " stuck", p >= 0);
                Decision d = g.getPlayer(p).decide(g, p);
                ActionResult r = d.getKind() == Decision.Kind.PLAY
                        ? g.playCard(p, d.getCard(), d.getTargetPair()) : g.finish(p);
                assertTrue(r.getMessage(), r.isAccepted());
                int total = g.getTalonSize() + g.getDiscard().size();
                for (TablePair tp : g.getTable()) {
                    total += tp.cards().size();
                }
                for (Player pl : g.getPlayers()) {
                    total += pl.handSize();
                }
                assertEquals(36, total);
            }
        }
    }
}
