package durak;

import durak.io.GameFileStore;
import durak.io.StorageException;
import durak.logic.ActionResult;
import durak.logic.DurakGame;
import durak.model.AttackRanksThrowInRule;
import durak.model.AttackerOnlyThrowInRule;
import durak.model.Card;
import durak.model.ComputerPlayer;
import durak.model.Decision;
import durak.model.Deck;
import durak.model.HumanPlayer;
import durak.model.NoTransferRule;
import durak.model.OpenThrowInRule;
import durak.model.Player;
import durak.model.SameRankTransferRule;
import durak.model.StandardDefenseRule;
import durak.model.TablePair;
import durak.model.ThrowInRule;
import durak.model.TransferRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Tests for the optional transfer (perevodnoy) rule. */
public class TransferTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static Card c(String code) {
        return Card.parse(code);
    }

    /** Player 0 attacks player 1; the talon is empty and the trump suit is diamonds. */
    private static DurakGame game(TransferRule rule, List<Player> players, String table, String... hands) {
        List<Card> rest = Deck.standard();
        for (int i = 0; i < hands.length; i++) {
            players.get(i).setHand(TestGames.cards(hands[i]));
            rest.removeAll(players.get(i).getHand());
        }
        List<TablePair> pairs = TestGames.table(table);
        for (TablePair p : pairs) {
            rest.removeAll(p.cards());
        }
        return DurakGame.restore(players, new StandardDefenseRule(), new OpenThrowInRule(), rule,
                List.of(), c("AD"), rest, pairs, 0, 1, Math.min(6, players.get(1).handSize()), Set.of(), false);
    }

    private static List<Player> humans(int n) {
        List<Player> list = new ArrayList<>();
        for (String name : List.of("Ann", "Ben", "Cem", "Dora").subList(0, n)) {
            list.add(new HumanPlayer(name));
        }
        return list;
    }

    private static void assertRejectedUnchanged(DurakGame g, int player, String card, String text) {
        String before = TestGames.snapshot(g);
        ActionResult r = g.transfer(player, c(card));
        assertFalse(r.isAccepted());
        assertTrue(r.getMessage(), r.getMessage().contains(text));
        assertEquals(before, TestGames.snapshot(g));
    }

    @Test
    public void transferMovesTheAttackToTheNextPlayer() {
        DurakGame g = game(new SameRankTransferRule(), humans(3), "7H", "KC QC", "7S 9S 10S", "8H 8S KS");
        assertTrue(g.transfer(1, c("7S")).isAccepted());
        assertEquals(1, g.getMainAttackerIndex());
        assertEquals(2, g.getDefenderIndex());
        assertEquals(2, g.undefendedCount());
        assertEquals(3, g.getBoutLimit());          // Cem holds three cards
        assertTrue(g.playCard(2, c("8H"), 0).isAccepted());
        assertTrue(g.playCard(2, c("8S"), 1).isAccepted());
        assertTrue(g.getTable().isEmpty());
        assertEquals(2, g.getMainAttackerIndex());  // successful defender attacks next
    }

    @Test
    public void withTwoPlayersTheAttackGoesBackToTheAttacker() {
        DurakGame g = game(new SameRankTransferRule(), humans(2), "7H", "KC QC 9C", "7S 9S");
        assertTrue(g.transfer(1, c("7S")).isAccepted());
        assertEquals(0, g.getDefenderIndex());
        assertEquals(1, g.getMainAttackerIndex());
    }

    @Test
    public void anAttackCanBeTransferredTwice() {
        DurakGame g = game(new SameRankTransferRule(), humans(3), "7H", "KC QC 9C 10C", "7S 9S", "7C 8S KS");
        assertTrue(g.transfer(1, c("7S")).isAccepted());
        assertTrue(g.transfer(2, c("7C")).isAccepted());
        assertEquals(0, g.getDefenderIndex());
        assertEquals(3, g.getTable().size());
    }

    @Test
    public void illegalTransfersAreRejectedAndChangeNothing() {
        SameRankTransferRule on = new SameRankTransferRule();
        assertRejectedUnchanged(game(new NoTransferRule(), humans(3), "7H", "KC", "7S 9S", "8H 8S"), 1, "7S", "not allowed");
        assertRejectedUnchanged(game(on, humans(3), "7H", "KC", "7S 9S", "8H 8S"), 1, "9S", "same rank");
        assertRejectedUnchanged(game(on, humans(3), "7H", "KC", "7S 9S", "7C 8S"), 2, "7C", "Only the defender");
        assertRejectedUnchanged(game(on, humans(3), "7H", "KC", "7S 9S", "8H"), 1, "7S", "enough cards");
        assertRejectedUnchanged(game(on, humans(3), "7H/8H 7C", "KC", "7S 9S", "9H 8S KS QS"), 1, "7S", "has been beaten");
        assertRejectedUnchanged(game(on, humans(3), "", "KC", "7S 9S", "9H 8S"), 1, "7S", "no attack");
    }

    @Test
    public void transferIsRejectedAfterDecidingToTake() {
        DurakGame g = game(new SameRankTransferRule(), humans(3), "7H", "7C KC", "7S 9S", "8H 8S KS");
        assertTrue(g.finish(1).isAccepted());
        assertRejectedUnchanged(g, 1, "7S", "decided to take");
    }

    @Test
    public void computerTransfersWithANonTrumpButKeepsItsTrump() {
        List<Player> ps = new ArrayList<>(List.of(new HumanPlayer("Ann"), new ComputerPlayer("Bot", 500)));
        DurakGame g = game(new SameRankTransferRule(), ps, "7H", "KC QC 9C", "7D 7S 8H");
        Decision d = ps.get(1).decide(g, 1);
        assertEquals(Decision.Kind.TRANSFER, d.getKind());
        assertEquals(c("7S"), d.getCard());

        ps = new ArrayList<>(List.of(new HumanPlayer("Ann"), new ComputerPlayer("Bot", 500)));
        g = game(new SameRankTransferRule(), ps, "7H", "KC QC 9C", "7D 8H");
        d = ps.get(1).decide(g, 1);
        assertEquals(Decision.Kind.PLAY, d.getKind());
        assertEquals(c("8H"), d.getCard());
    }

    @Test
    public void transferSettingIsSavedAndOldFilesStillLoad() throws Exception {
        DurakGame g = game(new SameRankTransferRule(), humans(3), "7H", "KC QC", "7S 9S 10S", "8H 8S KS");
        g.transfer(1, c("7S"));
        GameFileStore store = new GameFileStore();
        Path file = tmp.getRoot().toPath().resolve("t.durak");
        store.save(g, file);
        DurakGame loaded = store.load(file);
        assertTrue(loaded.getTransferRule().isEnabled());
        assertEquals(TestGames.snapshot(g), TestGames.snapshot(loaded));

        String text = Files.readString(file, StandardCharsets.UTF_8);
        Files.writeString(file, text.replace("transfer=true\n", ""), StandardCharsets.UTF_8);
        assertFalse(store.load(file).getTransferRule().isEnabled());

        Files.writeString(file, text.replace("transfer=true", "transfer=maybe"), StandardCharsets.UTF_8);
        try {
            store.load(file);
            fail("Expected StorageException");
        } catch (StorageException e) {
            assertTrue(e.getMessage().contains("true or false"));
        }
    }

    /** 900 computer games with transferring: all finish, all 36 cards stay in the game. */
    @Test
    public void computerGamesWithTransferAlwaysFinish() {
        ThrowInRule[] rules = {new OpenThrowInRule(), new AttackerOnlyThrowInRule(), new AttackRanksThrowInRule()};
        int transfers = 0;
        for (int seed = 0; seed < 900; seed++) {
            List<Player> ps = new ArrayList<>();
            for (int i = 0; i < 2 + seed / 3 % 3; i++) {
                ps.add(new ComputerPlayer("C" + i, 300));
            }
            DurakGame g = DurakGame.deal(ps, new StandardDefenseRule(), rules[seed % 3],
                    new SameRankTransferRule(), new Random(seed));
            for (int step = 0; !g.isFinished(); step++) {
                assertTrue("game " + seed + " too long", step < 2000);
                int p = g.nextComputerToAct();
                assertTrue("game " + seed + " stuck", p >= 0);
                Decision d = g.getPlayer(p).decide(g, p);
                ActionResult r;
                if (d.getKind() == Decision.Kind.TRANSFER) {
                    r = g.transfer(p, d.getCard());
                    transfers++;
                } else {
                    r = d.getKind() == Decision.Kind.PLAY
                            ? g.playCard(p, d.getCard(), d.getTargetPair()) : g.finish(p);
                }
                assertTrue(r.getMessage(), r.isAccepted());
                int total = g.getTalonSize() + g.getDiscard().size();
                for (TablePair t : g.getTable()) {
                    total += t.cards().size();
                }
                for (Player pl : g.getPlayers()) {
                    total += pl.handSize();
                }
                assertEquals(36, total);
            }
        }
        assertTrue("transfers happened", transfers > 100);
    }
}
