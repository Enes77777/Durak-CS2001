package durak.io;

import durak.logic.DurakGame;
import durak.model.Card;
import durak.model.NoTransferRule;
import durak.model.Player;
import durak.model.PlayerFactory;
import durak.model.SameRankTransferRule;
import durak.model.StandardDefenseRule;
import durak.model.TablePair;
import durak.model.ThrowInRule;
import durak.model.ThrowInRules;
import durak.model.TransferRule;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Saves and loads a game, also in the middle of a bout, as UTF-8 text (docs/FILE_FORMAT.md). */
public class GameFileStore {
    public static final String HEADER = "DURAK-SAVE v1";
    public static final String EXTENSION = ".durak";

    private static final String[] REQUIRED_KEYS = {
        "throwin", "players", "trump", "talon", "discard", "table", "attacker", "defender", "limit", "passed", "taking"
    };

    /** Writes a temporary file first, then replaces the target: a failed save keeps the old file. */
    public void save(DurakGame game, Path target) throws StorageException {
        Path dir = target.toAbsolutePath().getParent();
        Path temp = null;
        try {
            temp = Files.createTempFile(dir, "durak-", ".tmp");
            Files.writeString(temp, toText(game), StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new StorageException("Could not save to " + target.getFileName() + ": " + e.getMessage(), e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // a leftover temp file does not affect the saved game
                }
            }
        }
    }

    /** Reads and validates a file into a NEW game. The caller replaces its game only on success. */
    public DurakGame load(Path source) throws StorageException {
        List<String> lines;
        try {
            lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new StorageException("File not found: " + source.getFileName(), e);
        } catch (CharacterCodingException e) {
            throw new StorageException("The file is not valid UTF-8 text.", e);
        } catch (IOException e) {
            throw new StorageException("Could not read the file: " + e.getMessage(), e);
        }
        return fromLines(lines);
    }

    String toText(DurakGame g) {
        StringBuilder sb = new StringBuilder(HEADER).append('\n');
        sb.append("throwin=").append(g.getThrowInRule().getCode()).append('\n');
        sb.append("transfer=").append(g.getTransferRule().isEnabled()).append('\n');
        sb.append("players=").append(g.getPlayerCount()).append('\n');
        for (int i = 0; i < g.getPlayerCount(); i++) {
            Player p = g.getPlayer(i);
            String key = "player" + (i + 1);
            sb.append(key).append('=').append(p.getStorageCode()).append('|')
              .append(p.getActionDelayMs()).append('|').append(p.getName()).append('\n');
            sb.append(key).append(".hand=").append(codes(p.getHand())).append('\n');
        }
        sb.append("trump=").append(g.getTrumpCard().getCode()).append('\n');
        sb.append("talon=").append(codes(g.getTalonCards())).append('\n');
        sb.append("discard=").append(codes(g.getDiscard())).append('\n');
        List<String> pairs = new ArrayList<>();
        for (TablePair p : g.getTable()) {
            pairs.add(p.getAttack().getCode() + (p.isDefended() ? "/" + p.getDefense().getCode() : ""));
        }
        sb.append("table=").append(String.join(",", pairs)).append('\n');
        sb.append("attacker=").append(g.getMainAttackerIndex() + 1).append('\n');
        sb.append("defender=").append(g.getDefenderIndex() + 1).append('\n');
        sb.append("limit=").append(g.getBoutLimit()).append('\n');
        List<String> passed = new ArrayList<>();
        for (int p : g.getPassed()) {
            passed.add(String.valueOf(p + 1));
        }
        passed.sort(null);
        sb.append("passed=").append(String.join(",", passed)).append('\n');
        sb.append("taking=").append(g.isDefenderTaking()).append('\n');
        return sb.toString();
    }

    DurakGame fromLines(List<String> rawLines) throws StorageException {
        List<String> lines = new ArrayList<>();
        for (String line : rawLines) {
            String clean = line.replace("\uFEFF", "");
            if (!clean.isBlank()) {
                lines.add(clean);
            }
        }
        if (lines.isEmpty() || !lines.get(0).trim().equals(HEADER)) {
            throw new StorageException("This is not a Durak save file (missing header \"" + HEADER + "\").");
        }
        Map<String, String> values = new LinkedHashMap<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            int eq = line.indexOf('=');
            if (eq <= 0) {
                throw new StorageException("Line " + (i + 1) + " is malformed: \"" + line + "\"");
            }
            String key = line.substring(0, eq).trim();
            if (values.put(key, line.substring(eq + 1)) != null) {
                throw new StorageException("\"" + key + "\" appears more than once.");
            }
        }
        for (String key : REQUIRED_KEYS) {
            require(values, key);
        }

        int count = parseInt(values, "players");
        if (count < DurakGame.MIN_PLAYERS || count > DurakGame.MAX_PLAYERS) {
            throw new StorageException("\"players\" must be between " + DurakGame.MIN_PLAYERS
                    + " and " + DurakGame.MAX_PLAYERS + ".");
        }
        try {
            ThrowInRule rule = ThrowInRules.fromCode(values.get("throwin").trim());
            List<Player> players = new ArrayList<>();
            for (int i = 1; i <= count; i++) {
                players.add(parsePlayer(values, "player" + i));
            }
            // optional key: files saved before the transfer rule existed do not have it
            String transferText = values.getOrDefault("transfer", "false").trim();
            if (!transferText.equals("true") && !transferText.equals("false")) {
                throw new StorageException("\"transfer\" must be true or false.");
            }
            TransferRule transfer = transferText.equals("true") ? new SameRankTransferRule() : new NoTransferRule();
            String takingText = values.get("taking").trim();
            if (!takingText.equals("true") && !takingText.equals("false")) {
                throw new StorageException("\"taking\" must be true or false.");
            }
            Set<Integer> passed = new HashSet<>();
            for (int p : parseIndexes(values, "passed")) {
                passed.add(p);
            }
            return DurakGame.restore(players, new StandardDefenseRule(), rule, transfer,
                    parseCards(values, "talon"), parseCard(values.get("trump"), "trump"),
                    parseCards(values, "discard"), parseTable(values.get("table")),
                    parseInt(values, "attacker") - 1, parseInt(values, "defender") - 1,
                    parseInt(values, "limit"), passed, Boolean.parseBoolean(takingText));
        } catch (IllegalArgumentException e) {
            throw new StorageException("The saved game is invalid: " + e.getMessage(), e);
        }
    }

    private Player parsePlayer(Map<String, String> values, String key) throws StorageException {
        String[] parts = require(values, key).split("\\|", 3);
        if (parts.length != 3) {
            throw new StorageException("\"" + key + "\" must look like TYPE|delay|Name.");
        }
        int delay;
        try {
            delay = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            throw new StorageException("\"" + key + "\": delay is not a number: \"" + parts[1] + "\"", e);
        }
        Player p = PlayerFactory.create(parts[0].trim(), parts[2], delay);
        require(values, key + ".hand");
        p.setHand(parseCards(values, key + ".hand"));
        return p;
    }

    private List<TablePair> parseTable(String text) throws StorageException {
        List<TablePair> pairs = new ArrayList<>();
        if (text.isBlank()) {
            return pairs;
        }
        for (String item : text.split(",", -1)) {
            String[] parts = item.trim().split("/", -1);
            if (parts.length > 2 || parts[0].isBlank()) {
                throw new StorageException("\"table\" entry \"" + item.trim() + "\" must look like 7H or 7H/9H.");
            }
            Card attack = parseCard(parts[0], "table");
            Card defense = parts.length == 2 && !parts[1].isBlank() ? parseCard(parts[1], "table") : null;
            pairs.add(new TablePair(attack, defense));
        }
        return pairs;
    }

    private List<Card> parseCards(Map<String, String> values, String key) throws StorageException {
        String text = values.get(key);
        List<Card> cards = new ArrayList<>();
        if (text.isBlank()) {
            return cards;
        }
        for (String code : text.split(",", -1)) {
            cards.add(parseCard(code, key));
        }
        return cards;
    }

    private Card parseCard(String code, String key) throws StorageException {
        try {
            return Card.parse(code);
        } catch (IllegalArgumentException e) {
            throw new StorageException("\"" + key + "\" contains an invalid card: \"" + code.trim() + "\"", e);
        }
    }

    private List<Integer> parseIndexes(Map<String, String> values, String key) throws StorageException {
        List<Integer> out = new ArrayList<>();
        String text = values.get(key);
        if (text.isBlank()) {
            return out;
        }
        for (String s : text.split(",", -1)) {
            try {
                out.add(Integer.parseInt(s.trim()) - 1);
            } catch (NumberFormatException e) {
                throw new StorageException("\"" + key + "\" contains a non-number: \"" + s.trim() + "\"", e);
            }
        }
        return out;
    }

    private int parseInt(Map<String, String> values, String key) throws StorageException {
        try {
            return Integer.parseInt(values.get(key).trim());
        } catch (NumberFormatException e) {
            throw new StorageException("\"" + key + "\" is not a number: \"" + values.get(key).trim() + "\"", e);
        }
    }

    private String require(Map<String, String> values, String key) throws StorageException {
        String v = values.get(key);
        if (v == null) {
            throw new StorageException("The file is missing \"" + key + "\".");
        }
        return v;
    }

    private static String codes(List<Card> cards) {
        List<String> out = new ArrayList<>();
        for (Card c : cards) {
            out.add(c.getCode());
        }
        return String.join(",", out);
    }
}
