package durak;

import durak.io.GameFileStore;
import durak.io.StorageException;
import durak.logic.DurakGame;
import durak.model.AttackerOnlyThrowInRule;
import durak.model.Card;
import durak.model.ComputerPlayer;
import durak.model.HumanPlayer;
import durak.model.Player;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static durak.TestGames.build;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class GameFileStoreTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private final GameFileStore store = new GameFileStore();

    /**
     * Three players in the middle of a bout: Enes attacked with 7H, the defender (a computer)
     * decided to take, and Enes may still throw in his 7C.
     */
    private DurakGame midBout() {
        List<Player> ps = new ArrayList<>(List.of(new HumanPlayer("Enes Barış Öztürk"),
                new ComputerPlayer("Bot | v2", 800), new HumanPlayer("Cem")));
        DurakGame g = build(ps, new AttackerOnlyThrowInRule(),
                new String[] {"7H 7C 9C 10C JC QC", "6S 8S 9S 10S JS QS", "7S KH QH JH 10H 9H"},
                "", "6D 8D", "AD", true, 0, 1, 6, "", false);
        g.playCard(0, Card.parse("7H"), -1);
        g.finish(1);
        return g;
    }

    @Test
    public void saveThenLoadRestoresEverythingMidBout() throws Exception {
        DurakGame g = midBout();
        Path file = tmp.getRoot().toPath().resolve("game.durak");
        store.save(g, file);
        DurakGame loaded = store.load(file);

        assertEquals(TestGames.snapshot(g), TestGames.snapshot(loaded));
        assertEquals("ATTACKER_ONLY", loaded.getThrowInRule().getCode());
        for (int i = 0; i < 3; i++) {
            assertEquals(g.getPlayer(i).getName(), loaded.getPlayer(i).getName());
            assertEquals(g.getPlayer(i).getStorageCode(), loaded.getPlayer(i).getStorageCode());
            assertEquals(g.getPlayer(i).getActionDelayMs(), loaded.getPlayer(i).getActionDelayMs());
        }
        assertTrue(loaded.isDefenderTaking());
        assertEquals(g.getTrumpCard(), loaded.getTrumpCard());
    }

    @Test
    public void savingTwiceLeavesNoTemporaryFiles() throws Exception {
        DurakGame g = midBout();
        Path file = tmp.getRoot().toPath().resolve("g.durak");
        store.save(g, file);
        store.save(g, file);
        try (Stream<Path> files = Files.list(tmp.getRoot().toPath())) {
            assertEquals(1, files.count());
        }
    }

    @Test
    public void missingFile() {
        assertLoadFails(tmp.getRoot().toPath().resolve("nope.durak"), "not found");
    }

    @Test
    public void wrongHeader() throws Exception {
        assertLoadFails(write("hello\n"), "not a Durak save file");
    }

    @Test
    public void cardBelowSix() throws Exception {
        String t = validText();
        assertLoadFails(write(t.replace(line(t, "trump="), "trump=5D")), "invalid card");
    }

    @Test
    public void duplicateCard() throws Exception {
        String t = validText();
        String trump = line(t, "trump=").substring("trump=".length());
        String discard = line(t, "discard=");
        assertLoadFails(write(t.replace(discard, discard + "," + trump)), "more than once");
    }

    @Test
    public void missingKey() throws Exception {
        String t = validText();
        assertLoadFails(write(t.replace(line(t, "limit=") + "\n", "")), "missing \"limit\"");
    }

    @Test
    public void tooManyPlayers() throws Exception {
        String t = validText();
        assertLoadFails(write(t.replace(line(t, "players="), "players=5")), "between 2 and 4");
    }

    @Test
    public void malformedTableEntry() throws Exception {
        String t = validText();
        assertLoadFails(write(t.replace(line(t, "table="), "table=7H/8H/9H")), "must look like");
    }

    @Test
    public void takingMustBeTrueOrFalse() throws Exception {
        String t = validText();
        assertLoadFails(write(t.replace(line(t, "taking="), "taking=maybe")), "true or false");
    }

    // ------------------------------------------------------------------ helpers

    private String validText() throws Exception {
        Path f = tmp.getRoot().toPath().resolve("valid-" + System.nanoTime() + ".durak");
        store.save(midBout(), f);
        return Files.readString(f, StandardCharsets.UTF_8);
    }

    private static String line(String text, String prefix) {
        for (String l : text.split("\n")) {
            if (l.startsWith(prefix)) {
                return l;
            }
        }
        throw new AssertionError("No line starting with " + prefix);
    }

    private Path write(String content) throws Exception {
        Path f = tmp.newFile().toPath();
        Files.writeString(f, content, StandardCharsets.UTF_8);
        return f;
    }

    private void assertLoadFails(Path file, String expected) {
        try {
            store.load(file);
            fail("Expected StorageException");
        } catch (StorageException e) {
            assertTrue("Message was: " + e.getMessage(), e.getMessage().contains(expected));
        }
    }
}
