package durak.logic;

import durak.model.Card;
import durak.model.DefenseRule;
import durak.model.Deck;
import durak.model.GameView;
import durak.model.NoTransferRule;
import durak.model.Player;
import durak.model.Suit;
import durak.model.TablePair;
import durak.model.ThrowInRule;
import durak.model.TransferRule;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * One game of Durak (rules: docs/RULES.md). No Swing code here, so every rule is testable.
 *
 * A game is a series of bouts. In each bout one main attacker attacks the next
 * player (the defender). Other players may throw in cards, depending on the ThrowInRule.
 * The bout ends when all attack cards are beaten and nobody adds more (cards are
 * discarded), or when the defender takes the cards.
 */
public class DurakGame implements GameView {
    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;
    public static final int MAX_ATTACK_CARDS = 6;

    private final List<Player> players;
    private final DefenseRule defenseRule;
    private final ThrowInRule throwInRule;
    private final TransferRule transferRule;
    private final Deque<Card> talon = new ArrayDeque<>();     // first = next card drawn, last = trump card
    private final List<Card> discard = new ArrayList<>();
    private final List<TablePair> table = new ArrayList<>();
    private final Set<Integer> passed = new HashSet<>();
    private final TurnRole attackerRole = new AttackerRole();
    private final TurnRole defenderRole = new DefenderRole();

    private Card trumpCard;
    private int mainAttacker;
    private int defender;
    private int boutLimit;
    private boolean taking;
    private boolean finished;
    private Player loser;
    private String endReason = "";

    private DurakGame(List<Player> players, DefenseRule defenseRule, ThrowInRule throwInRule,
                      TransferRule transferRule) {
        Objects.requireNonNull(players, "players");
        if (players.size() < MIN_PLAYERS || players.size() > MAX_PLAYERS) {
            throw new IllegalArgumentException("Durak needs " + MIN_PLAYERS + " to " + MAX_PLAYERS + " players.");
        }
        Set<String> names = new HashSet<>();
        for (Player p : players) {
            Objects.requireNonNull(p, "player");
            if (!names.add(p.getName().toLowerCase())) {
                throw new IllegalArgumentException("Every player needs a different name (\"" + p.getName() + "\").");
            }
        }
        this.players = new ArrayList<>(players);
        this.defenseRule = Objects.requireNonNull(defenseRule, "defense rule");
        this.throwInRule = Objects.requireNonNull(throwInRule, "throw-in rule");
        this.transferRule = Objects.requireNonNull(transferRule, "transfer rule");
    }

    /** Deals a classic game without transferring. */
    public static DurakGame deal(List<Player> players, DefenseRule defenseRule, ThrowInRule throwInRule, Random random) {
        return deal(players, defenseRule, throwInRule, new NoTransferRule(), random);
    }

    /** Shuffles, deals 6 cards each, turns up the trump and starts the first bout. */
    public static DurakGame deal(List<Player> players, DefenseRule defenseRule, ThrowInRule throwInRule,
                                 TransferRule transferRule, Random random) {
        DurakGame g = new DurakGame(players, defenseRule, throwInRule, transferRule);
        List<Card> deck = Deck.shuffled(Objects.requireNonNull(random, "random"));
        for (Player p : g.players) {
            p.setHand(List.of());
        }
        int i = 0;
        for (int round = 0; round < Player.HAND_SIZE; round++) {
            for (Player p : g.players) {
                p.addCards(List.of(deck.get(i++)));
            }
        }
        g.trumpCard = deck.get(i++);
        g.talon.addAll(deck.subList(i, deck.size()));
        g.talon.addLast(g.trumpCard);          // the trump card lies face up under the talon and is drawn last
        g.mainAttacker = g.lowestTrumpHolder();
        g.defender = g.nextActive(g.mainAttacker);
        g.startBout();
        return g;
    }

    /** Rebuilds a classic game without transferring. */
    public static DurakGame restore(List<Player> players, DefenseRule defenseRule, ThrowInRule throwInRule,
                                    List<Card> talon, Card trumpCard, List<Card> discard, List<TablePair> table,
                                    int mainAttacker, int defender, int boutLimit, Set<Integer> passed,
                                    boolean taking) {
        return restore(players, defenseRule, throwInRule, new NoTransferRule(), talon, trumpCard, discard, table,
                mainAttacker, defender, boutLimit, passed, taking);
    }

    /** Rebuilds a game from saved data (players already hold their hands). Checks all 36 cards. */
    public static DurakGame restore(List<Player> players, DefenseRule defenseRule, ThrowInRule throwInRule,
                                    TransferRule transferRule,
                                    List<Card> talon, Card trumpCard, List<Card> discard, List<TablePair> table,
                                    int mainAttacker, int defender, int boutLimit, Set<Integer> passed,
                                    boolean taking) {
        DurakGame g = new DurakGame(players, defenseRule, throwInRule, transferRule);
        int n = g.players.size();
        g.trumpCard = Objects.requireNonNull(trumpCard, "trump card");
        if (!talon.isEmpty() && !talon.get(talon.size() - 1).equals(trumpCard)) {
            throw new IllegalArgumentException("The trump card must be the last card of the talon.");
        }
        if (mainAttacker < 0 || mainAttacker >= n || defender < 0 || defender >= n || mainAttacker == defender) {
            throw new IllegalArgumentException("Invalid attacker/defender positions.");
        }
        if (boutLimit < 1 || boutLimit > MAX_ATTACK_CARDS) {
            throw new IllegalArgumentException("The bout limit must be between 1 and " + MAX_ATTACK_CARDS + ".");
        }
        if (table.size() > boutLimit) {
            throw new IllegalArgumentException("More attack cards on the table than the bout limit allows.");
        }
        for (int p : passed) {
            if (p < 0 || p >= n || p == defender) {
                throw new IllegalArgumentException("Invalid player in the passed list: " + (p + 1));
            }
        }
        g.talon.addAll(talon);
        g.discard.addAll(discard);
        g.table.addAll(table);
        g.mainAttacker = mainAttacker;
        g.defender = defender;
        g.boutLimit = boutLimit;
        g.passed.addAll(passed);
        g.taking = taking;
        if (taking && g.undefendedCount() == 0) {
            throw new IllegalArgumentException("The defender can only be taking while some cards are not beaten.");
        }
        g.checkAllCardsPresentOnce();
        if (g.table.isEmpty() && !(g.players.get(mainAttacker).hasCards() && g.players.get(defender).hasCards())) {
            g.checkGameOver();
            if (!g.finished) {
                throw new IllegalArgumentException("Attacker and defender must hold cards at the start of a bout.");
            }
        } else {
            g.checkBoutEnd();
        }
        return g;
    }

    private void checkAllCardsPresentOnce() {
        List<Card> all = new ArrayList<>(talon);
        all.addAll(discard);
        for (TablePair p : table) {
            all.addAll(p.cards());
        }
        for (Player p : players) {
            all.addAll(p.getHand());
        }
        Set<Card> seen = new HashSet<>();
        for (Card c : all) {
            if (!seen.add(c)) {
                throw new IllegalArgumentException("Card " + c.getCode() + " appears more than once.");
            }
        }
        if (seen.size() != Deck.SIZE) {
            throw new IllegalArgumentException((Deck.SIZE - seen.size()) + " card(s) are missing; Durak needs all 36.");
        }
    }

    // ------------------------------------------------------------------ public actions (through the role)

    /** The role decides what a played card means: attack/throw-in or defense. */
    public TurnRole roleOf(int playerIndex) {
        return playerIndex == defender ? defenderRole : attackerRole;
    }

    /** @param targetPair index of the attack card to beat (defender only); -1 = choose automatically */
    public ActionResult playCard(int playerIndex, Card card, int targetPair) {
        if (!validIndex(playerIndex)) {
            return ActionResult.rejected("Unknown player.");
        }
        return roleOf(playerIndex).playCard(this, playerIndex, card, targetPair);
    }

    /** The defender passes the attack on to the next player (only if the transfer rule is enabled). */
    public ActionResult transfer(int playerIndex, Card card) {
        if (!validIndex(playerIndex)) {
            return ActionResult.rejected("Unknown player.");
        }
        return roleOf(playerIndex).transfer(this, playerIndex, card);
    }

    /** "Done" for attackers, "Take the cards" for the defender. */
    public ActionResult finish(int playerIndex) {
        if (!validIndex(playerIndex)) {
            return ActionResult.rejected("Unknown player.");
        }
        return roleOf(playerIndex).finish(this, playerIndex);
    }

    // ------------------------------------------------------------------ rule implementation (used by the roles)

    /** Returns why this attack/throw-in is not allowed, or null if it is allowed. */
    String attackProblem(int p, Card card) {
        if (finished) {
            return "The game is over.";
        }
        if (!validIndex(p)) {
            return "Unknown player.";
        }
        Player pl = players.get(p);
        if (p == defender) {
            return pl.getName() + " is defending and cannot attack.";
        }
        if (card == null || !pl.holds(card)) {
            return pl.getName() + ": that card is not in your hand.";
        }
        if (table.isEmpty()) {
            return p == mainAttacker ? null : players.get(mainAttacker).getName() + " starts this attack.";
        }
        if (!throwInRule.mayThrowIn(p, mainAttacker, defender)) {
            return "Rule \"" + throwInRule.getDisplayName() + "\": " + pl.getName() + " may not add cards.";
        }
        if (table.size() >= boutLimit) {
            return "No more cards: the limit for this bout is " + boutLimit + " attack cards.";
        }
        if (undefendedCount() >= players.get(defender).handSize()) {
            return players.get(defender).getName() + " cannot be given more cards than they hold.";
        }
        if (!throwInRule.rankAllowed(card, table)) {
            return card + " cannot be added: " + throwInRule.describe() + ".";
        }
        return null;
    }

    ActionResult attack(int p, Card card) {
        String problem = attackProblem(p, card);
        if (problem != null) {
            return ActionResult.rejected(problem);
        }
        Player pl = players.get(p);
        pl.removeCard(card);
        table.add(new TablePair(card, null));
        passed.clear();   // a new card gives everybody a new chance to add more
        String msg = pl.getName() + (table.size() == 1 ? " attacks " + players.get(defender).getName() + " with "
                : " throws in ") + card + ".";
        return ActionResult.accepted(msg + checkBoutEnd());
    }

    ActionResult defend(int p, Card card, int targetPair) {
        Player def = players.get(defender);
        if (p != defender) {
            return ActionResult.rejected(players.get(p).getName() + " is not the defender.");
        }
        if (taking) {
            return ActionResult.rejected(def.getName() + " has decided to take the cards.");
        }
        if (table.isEmpty()) {
            return ActionResult.rejected("There is nothing to beat yet. Wait for the attack.");
        }
        int t = targetPair >= 0 ? targetPair : autoTarget(card);
        if (t < 0) {
            return ActionResult.rejected("All cards on the table are already beaten.");
        }
        if (t >= table.size()) {
            return ActionResult.rejected("There is no attack card at position " + (t + 1) + ".");
        }
        TablePair pair = table.get(t);
        if (pair.isDefended()) {
            return ActionResult.rejected(pair.getAttack() + " is already beaten.");
        }
        if (!canBeat(pair.getAttack(), card)) {
            return ActionResult.rejected(card + " cannot beat " + pair.getAttack() + " ("
                    + defenseRule.describe() + "; trump is " + getTrumpSuit().getSymbol() + ").");
        }
        def.removeCard(card);
        table.set(t, pair.withDefense(card));
        return ActionResult.accepted(def.getName() + " beats " + pair.getAttack() + " with " + card + "." + checkBoutEnd());
    }

    /** Returns why this transfer is not allowed, or null if it is allowed. */
    private String transferProblem(int p, Card card) {
        if (finished) {
            return "The game is over.";
        }
        if (!transferRule.isEnabled()) {
            return "Transferring is not allowed in this game.";
        }
        if (p != defender) {
            return "Only the defender can transfer an attack.";
        }
        if (card == null || !players.get(p).holds(card)) {
            return players.get(p).getName() + ": that card is not in your hand.";
        }
        if (taking) {
            return players.get(p).getName() + " has decided to take the cards.";
        }
        if (table.isEmpty()) {
            return "There is no attack to transfer yet.";
        }
        if (undefendedCount() < table.size()) {
            return "The attack cannot be transferred after a card has been beaten.";
        }
        if (!transferRule.canTransfer(card, table)) {
            return card + " cannot transfer the attack: it needs the same rank as the attack cards.";
        }
        int next = nextWithCards(p);
        if (next < 0) {
            return "There is no other player with cards.";
        }
        if (table.size() + 1 > Math.min(MAX_ATTACK_CARDS, players.get(next).handSize())) {
            return players.get(next).getName() + " does not hold enough cards to receive this attack.";
        }
        return null;
    }

    /**
     * The defender adds a card of the same rank. The next player becomes the defender and the
     * old defender becomes the main attacker of this bout.
     */
    ActionResult transferAttack(int p, Card card) {
        String problem = transferProblem(p, card);
        if (problem != null) {
            return ActionResult.rejected(problem);
        }
        int next = nextWithCards(p);
        Player from = players.get(p);
        from.removeCard(card);
        table.add(new TablePair(card, null));
        mainAttacker = p;
        defender = next;
        boutLimit = Math.min(MAX_ATTACK_CARDS, players.get(next).handSize());
        passed.clear();
        return ActionResult.accepted(from.getName() + " transfers the attack to " + players.get(next).getName()
                + " with " + card + "." + checkBoutEnd());
    }

    /** Next player clockwise who holds cards, or -1. */
    private int nextWithCards(int from) {
        for (int k = 1; k < players.size(); k++) {
            int p = (from + k) % players.size();
            if (players.get(p).hasCards()) {
                return p;
            }
        }
        return -1;
    }

    /** First unbeaten attack card this card can beat; else the first unbeaten one (for the error message); else -1. */
    private int autoTarget(Card card) {
        int firstOpen = -1;
        for (int i = 0; i < table.size(); i++) {
            TablePair pair = table.get(i);
            if (!pair.isDefended()) {
                if (canBeat(pair.getAttack(), card)) {
                    return i;
                }
                if (firstOpen < 0) {
                    firstOpen = i;
                }
            }
        }
        return firstOpen;
    }

    ActionResult pass(int p) {
        Player pl = players.get(p);
        if (table.isEmpty()) {
            return ActionResult.rejected(p == mainAttacker
                    ? pl.getName() + ": start the attack with a card first."
                    : "Wait until " + players.get(mainAttacker).getName() + " attacks.");
        }
        if (passed.contains(p)) {
            return ActionResult.rejected(pl.getName() + " is already done.");
        }
        passed.add(p);
        return ActionResult.accepted(pl.getName() + " is done adding cards." + checkBoutEnd());
    }

    ActionResult take(int p) {
        Player def = players.get(p);
        if (table.isEmpty()) {
            return ActionResult.rejected("There is nothing to take yet.");
        }
        if (taking) {
            return ActionResult.rejected(def.getName() + " is already taking the cards.");
        }
        if (undefendedCount() == 0) {
            return ActionResult.rejected("All cards are beaten - there is no need to take them.");
        }
        taking = true;
        passed.clear();
        return ActionResult.accepted(def.getName() + " gives up and will take the cards." + checkBoutEnd());
    }

    /** Can this attacker still legally add at least one card? */
    public boolean canStillAdd(int p) {
        if (table.isEmpty() || p == defender || !validIndex(p)) {
            return false;
        }
        for (Card c : players.get(p).getHand()) {
            if (attackProblem(p, c) == null) {
                return true;
            }
        }
        return false;
    }

    private boolean waitingForAttackers() {
        for (int p = 0; p < players.size(); p++) {
            if (p != defender && !passed.contains(p) && canStillAdd(p)) {
                return true;
            }
        }
        return false;
    }

    /** Ends the bout if nothing more can happen. Returns text for the log ("" if the bout goes on). */
    private String checkBoutEnd() {
        if (finished || table.isEmpty()) {
            return "";
        }
        if (taking) {
            return waitingForAttackers() ? "" : endBoutTaken();
        }
        if (undefendedCount() == 0 && !waitingForAttackers()) {
            return endBoutDefended();
        }
        return "";
    }

    private String endBoutDefended() {
        List<Card> cards = tableCards();
        discard.addAll(cards);
        table.clear();
        String msg = " " + players.get(defender).getName() + " beat everything; " + cards.size()
                + " cards go to the discard pile.";
        refill();
        return msg + afterBout(defender);
    }

    private String endBoutTaken() {
        List<Card> cards = tableCards();
        players.get(defender).addCards(cards);
        table.clear();
        String msg = " " + players.get(defender).getName() + " picks up " + cards.size() + " cards.";
        refill();
        return msg + afterBout((defender + 1) % players.size());
    }

    /** Draw up to 6: main attacker first, then the other attackers clockwise, the defender last. */
    private void refill() {
        int n = players.size();
        List<Integer> order = new ArrayList<>();
        order.add(mainAttacker);
        for (int k = 1; k < n; k++) {
            int p = (mainAttacker + k) % n;
            if (p != defender) {
                order.add(p);
            }
        }
        order.add(defender);
        for (int p : order) {
            Player pl = players.get(p);
            while (pl.handSize() < Player.HAND_SIZE && !talon.isEmpty()) {
                pl.addCards(List.of(talon.pollFirst()));
            }
        }
    }

    private String afterBout(int nextAttackerCandidate) {
        checkGameOver();
        if (finished) {
            return " " + endReason;
        }
        mainAttacker = firstActiveFrom(nextAttackerCandidate);
        defender = nextActive(mainAttacker);
        startBout();
        return "";
    }

    private void checkGameOver() {
        if (!talon.isEmpty()) {
            return;
        }
        List<Player> active = new ArrayList<>();
        for (Player p : players) {
            if (p.hasCards()) {
                active.add(p);
            }
        }
        if (active.size() >= 2) {
            return;
        }
        finished = true;
        if (active.size() == 1) {
            loser = active.get(0);
            endReason = loser.getName() + " is left holding cards and is the durak (the fool)!";
        } else {
            loser = null;
            endReason = "The last cards were played at the same time: the game is a draw.";
        }
    }

    private void startBout() {
        table.clear();
        passed.clear();
        taking = false;
        boutLimit = Math.min(MAX_ATTACK_CARDS, players.get(defender).handSize());
    }

    private int lowestTrumpHolder() {
        int best = 0;
        int bestValue = Integer.MAX_VALUE;
        for (int p = 0; p < players.size(); p++) {
            for (Card c : players.get(p).getHand()) {
                if (c.getSuit() == trumpCard.getSuit() && c.getRank().getValue() < bestValue) {
                    bestValue = c.getRank().getValue();
                    best = p;
                }
            }
        }
        return best;
    }

    private int firstActiveFrom(int start) {
        int n = players.size();
        for (int k = 0; k < n; k++) {
            int p = (start + k) % n;
            if (players.get(p).hasCards()) {
                return p;
            }
        }
        throw new IllegalStateException("No player has cards.");
    }

    private int nextActive(int from) {
        int p = nextWithCards(from);
        if (p < 0) {
            throw new IllegalStateException("No other player has cards.");
        }
        return p;
    }

    private List<Card> tableCards() {
        List<Card> cards = new ArrayList<>();
        for (TablePair p : table) {
            cards.addAll(p.cards());
        }
        return cards;
    }

    private boolean validIndex(int p) {
        return p >= 0 && p < players.size();
    }

    // ------------------------------------------------------------------ helpers for the GUI / computer timer

    /** Next computer player that should act, or -1 if the game waits for a human (or is over). */
    public int nextComputerToAct() {
        if (finished) {
            return -1;
        }
        if (table.isEmpty()) {
            return players.get(mainAttacker).isAutomatic() ? mainAttacker : -1;
        }
        if (players.get(defender).isAutomatic() && !taking && undefendedCount() > 0) {
            return defender;
        }
        for (int k = 0; k < players.size(); k++) {
            int p = (mainAttacker + k) % players.size();
            if (p != defender && players.get(p).isAutomatic() && !passed.contains(p) && canStillAdd(p)) {
                return p;
            }
        }
        return -1;
    }

    /** True if this player's finish button ("Done" / "Take") makes sense right now. */
    public boolean canFinish(int p) {
        if (finished || !validIndex(p) || table.isEmpty()) {
            return false;
        }
        if (p == defender) {
            return !taking && undefendedCount() > 0;
        }
        return !passed.contains(p) && canStillAdd(p);
    }

    /** One sentence describing what has to happen now. */
    public String getStatusText() {
        if (finished) {
            return endReason;
        }
        String att = players.get(mainAttacker).getName();
        String def = players.get(defender).getName();
        if (table.isEmpty()) {
            return att + " attacks " + def + ": play any card.";
        }
        if (taking) {
            return def + " takes the cards. Attackers may throw in matching cards, then press Done.";
        }
        if (undefendedCount() > 0) {
            return def + " must beat " + undefendedCount() + " card(s) or take them.";
        }
        return "All cards are beaten. Attackers may throw in matching cards or press Done.";
    }

    // ------------------------------------------------------------------ GameView and getters

    @Override
    public Suit getTrumpSuit() {
        return trumpCard.getSuit();
    }

    @Override
    public List<TablePair> getTable() {
        return List.copyOf(table);
    }

    @Override
    public int getMainAttackerIndex() {
        return mainAttacker;
    }

    @Override
    public int getDefenderIndex() {
        return defender;
    }

    @Override
    public boolean isDefenderTaking() {
        return taking;
    }

    @Override
    public int getTalonSize() {
        return talon.size();
    }

    @Override
    public boolean canAttackWith(int playerIndex, Card card) {
        return attackProblem(playerIndex, card) == null;
    }

    @Override
    public boolean canTransferWith(int playerIndex, Card card) {
        return validIndex(playerIndex) && transferProblem(playerIndex, card) == null;
    }

    @Override
    public boolean canBeat(Card attack, Card defense) {
        return defenseRule.canBeat(attack, defense, getTrumpSuit());
    }

    public Card getTrumpCard() {
        return trumpCard;
    }

    /** Talon from the next card to be drawn to the trump card (a copy). */
    public List<Card> getTalonCards() {
        return new ArrayList<>(talon);
    }

    public List<Card> getDiscard() {
        return Collections.unmodifiableList(discard);
    }

    public List<Player> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    public Player getPlayer(int index) {
        if (!validIndex(index)) {
            throw new IllegalArgumentException("No player at position " + index + ".");
        }
        return players.get(index);
    }

    public int getPlayerCount() {
        return players.size();
    }

    public int getBoutLimit() {
        return boutLimit;
    }

    public boolean hasPassed(int p) {
        return passed.contains(p);
    }

    public Set<Integer> getPassed() {
        return new HashSet<>(passed);
    }

    public int undefendedCount() {
        int n = 0;
        for (TablePair p : table) {
            if (!p.isDefended()) {
                n++;
            }
        }
        return n;
    }

    public boolean isFinished() {
        return finished;
    }

    /** The durak (loser), or null while playing or after a draw. */
    public Player getLoser() {
        return loser;
    }

    public String getEndReason() {
        return endReason;
    }

    public ThrowInRule getThrowInRule() {
        return throwInRule;
    }

    public TransferRule getTransferRule() {
        return transferRule;
    }

    public DefenseRule getDefenseRule() {
        return defenseRule;
    }
}
