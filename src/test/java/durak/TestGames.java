package durak;

import durak.logic.DurakGame;
import durak.model.Card;
import durak.model.Deck;
import durak.model.Player;
import durak.model.StandardDefenseRule;
import durak.model.TablePair;
import durak.model.ThrowInRule;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Test helper: builds a game in an exact situation; every card not mentioned goes to the discard pile. */
final class TestGames {
    private TestGames() {
    }

    static List<Card> cards(String text) {
        List<Card> out = new ArrayList<>();
        if (text.isBlank()) {
            return out;
        }
        for (String code : text.trim().split("\\s+")) {
            out.add(Card.parse(code));
        }
        return out;
    }

    /** "7H/8H 9C" -> 7H beaten by 8H, 9C not beaten. */
    static List<TablePair> table(String text) {
        List<TablePair> out = new ArrayList<>();
        if (text.isBlank()) {
            return out;
        }
        for (String item : text.trim().split("\\s+")) {
            String[] parts = item.split("/");
            out.add(new TablePair(Card.parse(parts[0]), parts.length > 1 ? Card.parse(parts[1]) : null));
        }
        return out;
    }

    /**
     * @param talonTop      talon cards above the trump card (drawn first)
     * @param trumpInTalon  true: the trump card is the last talon card; false: talon = talonTop only
     */
    static DurakGame build(List<Player> players, ThrowInRule rule, String[] hands, String tableText,
                           String talonTop, String trump, boolean trumpInTalon,
                           int attacker, int defender, int limit, String passed, boolean taking) {
        List<Card> used = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            List<Card> h = cards(hands[i]);
            players.get(i).setHand(h);
            used.addAll(h);
        }
        List<TablePair> pairs = table(tableText);
        for (TablePair p : pairs) {
            used.addAll(p.cards());
        }
        Card trumpCard = Card.parse(trump);
        List<Card> talon = cards(talonTop);
        if (trumpInTalon) {
            talon.add(trumpCard);
        }
        used.addAll(talon);
        List<Card> discard = Deck.standard();
        discard.removeAll(used);
        Set<Integer> passedSet = new HashSet<>();
        if (!passed.isBlank()) {
            for (String s : passed.trim().split("\\s+")) {
                passedSet.add(Integer.parseInt(s));
            }
        }
        return DurakGame.restore(players, new StandardDefenseRule(), rule, talon, trumpCard, discard, pairs,
                attacker, defender, limit, passedSet, taking);
    }

    /** Text snapshot of the whole game, to check that a rejected action changed nothing. */
    static String snapshot(DurakGame g) {
        StringBuilder sb = new StringBuilder();
        sb.append(g.getTalonCards()).append('|').append(g.getDiscard()).append('|').append(g.getTable())
          .append('|').append(g.getMainAttackerIndex()).append(g.getDefenderIndex()).append(g.isDefenderTaking())
          .append(g.getPassed()).append(g.getBoutLimit());
        for (Player p : g.getPlayers()) {
            sb.append('|').append(p.getHand());
        }
        return sb.toString();
    }
}
