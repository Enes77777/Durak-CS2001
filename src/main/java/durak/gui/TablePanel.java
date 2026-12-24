package durak.gui;

import durak.logic.DurakGame;
import durak.model.Card;
import durak.model.Player;
import durak.model.Suit;
import durak.model.TablePair;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Custom JPanel that draws the Durak table and scales with the window.
 * Seats: player 1 at the bottom, the others clockwise (left, top, right).
 * computeSpots() is used both for painting and for mouse hit-testing, so they always agree.
 */
public class TablePanel extends JPanel {
    private static final Color FELT = new Color(28, 95, 70);
    private static final Color FACE = new Color(252, 252, 248);
    private static final Color BACK = new Color(150, 40, 45);
    private static final Color RED = new Color(200, 30, 40);
    private static final Color BLACK = new Color(25, 25, 30);
    private static final Color SELECT = new Color(255, 200, 40);
    private static final Color PLAYABLE = new Color(120, 230, 140);
    private static final Color TRANSFERABLE = new Color(90, 160, 255);
    private static final Color LABEL = new Color(235, 245, 238);

    /** What a drawn card is, for painting and clicking. */
    public enum Kind { HAND, ATTACK, DEFENSE, TALON, TRUMP, DISCARD }

    /** One card (or pile) on screen. */
    public static final class Spot {
        public final Rectangle rect;
        public final Card card;
        public final Kind kind;
        public final int owner;      // player index for HAND, else -1
        public final int pair;       // table position for ATTACK/DEFENSE, else -1
        public final boolean faceUp;

        Spot(Rectangle rect, Card card, Kind kind, int owner, int pair, boolean faceUp) {
            this.rect = rect;
            this.card = card;
            this.kind = kind;
            this.owner = owner;
            this.pair = pair;
            this.faceUp = faceUp;
        }
    }

    private enum Seat { BOTTOM, LEFT, TOP, RIGHT }

    private DurakGame game;
    private int selectedTarget = -1;

    public TablePanel() {
        setPreferredSize(new Dimension(820, 640));
        setMinimumSize(new Dimension(560, 480));
        setBackground(FELT);
    }

    public void setGame(DurakGame game, int selectedTarget) {
        this.game = game;
        this.selectedTarget = selectedTarget;
        repaint();
    }

    // ------------------------------------------------------------------ geometry

    private int cw() {
        int byW = (int) ((getWidth() - 60) / 9.5);
        int byH = (int) ((getHeight() - 100) / 6.3);
        return Math.max(30, Math.min(92, Math.min(byW, byH)));
    }

    private int ch() {
        return (int) (cw() * 1.4);
    }

    private Seat seatOf(int player) {
        int n = game.getPlayerCount();
        if (n == 2) {
            return player == 0 ? Seat.BOTTOM : Seat.TOP;
        }
        if (n == 3) {
            return new Seat[] {Seat.BOTTOM, Seat.LEFT, Seat.RIGHT}[player];
        }
        return new Seat[] {Seat.BOTTOM, Seat.LEFT, Seat.TOP, Seat.RIGHT}[player];
    }

    /** Hand in display order: non-trump suits first, then trumps; low to high. */
    private List<Card> displayHand(Player p) {
        Suit trump = game.getTrumpSuit();
        List<Card> cards = new ArrayList<>(p.getHand());
        cards.sort(Comparator.comparing((Card c) -> c.getSuit() == trump)
                .thenComparing(c -> c.getSuit().ordinal())
                .thenComparing(c -> c.getRank().getValue()));
        return cards;
    }

    private Rectangle tableGrid() {
        int cellW = (int) (cw() * 1.45);
        int cellH = (int) (ch() * 1.3);
        int w = 3 * cellW;
        int h = 2 * cellH;
        int x = (getWidth() - w) / 2 + cw() / 2;
        int y = (getHeight() - h) / 2;
        return new Rectangle(x, y, w, h);
    }

    /** All cards to draw, in painting order (later spots lie on top). */
    public List<Spot> computeSpots() {
        List<Spot> spots = new ArrayList<>();
        if (game == null) {
            return spots;
        }
        int cw = cw();
        int ch = ch();
        int n = game.getPlayerCount();
        boolean sides = n >= 3;

        for (int p = 0; p < n; p++) {
            Player pl = game.getPlayer(p);
            boolean faceUp = !pl.isAutomatic() || game.isFinished();
            List<Card> hand = displayHand(pl);
            int k = hand.size();
            Seat seat = seatOf(p);
            if (seat == Seat.BOTTOM || seat == Seat.TOP) {
                int margin = sides ? (int) (cw * 0.72) + 40 : 20;
                int avail = getWidth() - 2 * margin;
                int step = k <= 1 ? 0 : Math.min(cw + cw / 8, (avail - cw) / (k - 1));
                int total = cw + step * Math.max(0, k - 1);
                int x0 = (getWidth() - total) / 2;
                int y = seat == Seat.BOTTOM ? getHeight() - ch - 14 : 30;
                for (int i = 0; i < k; i++) {
                    spots.add(new Spot(new Rectangle(x0 + i * step, y, cw, ch), hand.get(i), Kind.HAND, p, -1, faceUp));
                }
            } else {
                int sw = (int) (cw * 0.72);
                int sh = (int) (ch * 0.72);
                int top = (int) (getHeight() * 0.2);
                int range = (int) (getHeight() * 0.6);
                int step = k <= 1 ? 0 : Math.min(sh / 3, (range - sh) / (k - 1));
                int x = seat == Seat.LEFT ? 14 : getWidth() - sw - 14;
                for (int i = 0; i < k; i++) {
                    spots.add(new Spot(new Rectangle(x, top + i * step, sw, sh), hand.get(i), Kind.HAND, p, -1, faceUp));
                }
            }
        }

        Rectangle grid = tableGrid();
        int midY = grid.y + grid.height / 2 - ch / 2;
        int talonX = grid.x - (int) (cw * 1.9);
        int talonSize = game.getTalonSize();
        if (talonSize > 0) {
            // trump card sticks out to the left of the talon so its rank and suit stay visible
            spots.add(new Spot(new Rectangle(talonX - cw / 2, midY + ch / 8, cw, ch), game.getTrumpCard(),
                    Kind.TRUMP, -1, -1, true));
            if (talonSize > 1) {
                spots.add(new Spot(new Rectangle(talonX, midY - ch / 8, cw, ch), null, Kind.TALON, -1, -1, false));
            }
        }
        if (!game.getDiscard().isEmpty()) {
            int dx = grid.x + grid.width + cw / 3;
            spots.add(new Spot(new Rectangle(dx, midY, cw, ch), null, Kind.DISCARD, -1, -1, false));
        }

        List<TablePair> table = game.getTable();
        int cellW = grid.width / 3;
        int cellH = grid.height / 2;
        for (int i = 0; i < table.size(); i++) {
            int x = grid.x + (i % 3) * cellW + 4;
            int y = grid.y + (i / 3) * cellH + 4;
            TablePair pair = table.get(i);
            spots.add(new Spot(new Rectangle(x, y, cw, ch), pair.getAttack(), Kind.ATTACK, -1, i, true));
            if (pair.isDefended()) {
                spots.add(new Spot(new Rectangle(x + (int) (cw * 0.3), y + (int) (ch * 0.22), cw, ch),
                        pair.getDefense(), Kind.DEFENSE, -1, i, true));
            }
        }
        return spots;
    }

    /** Topmost spot under the point, or null. */
    public Spot spotAt(Point p) {
        List<Spot> spots = computeSpots();
        for (int i = spots.size() - 1; i >= 0; i--) {
            if (spots.get(i).rect.contains(p)) {
                return spots.get(i);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ painting

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (game == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        paintTableArea(g2);
        for (Spot s : computeSpots()) {
            paintSpot(g2, s);
        }
        paintSeatLabels(g2);
        paintCenterLabels(g2);
        if (game.isFinished()) {
            paintBanner(g2, game.getLoser() == null ? "Draw!" : game.getLoser().getName() + " is the durak!");
        }
        g2.dispose();
    }

    private void paintTableArea(Graphics2D g2) {
        Rectangle grid = tableGrid();
        g2.setColor(new Color(255, 255, 255, 25));
        g2.fillRoundRect(grid.x - 8, grid.y - 8, grid.width + 16, grid.height + 16, 24, 24);
    }

    private void paintSpot(Graphics2D g2, Spot s) {
        if (!s.faceUp) {
            paintBack(g2, s.rect);
        } else {
            paintFace(g2, s.rect, s.card);
        }
        if (s.kind == Kind.HAND && s.faceUp && !game.isFinished() && isPlayableNow(s.owner, s.card)) {
            int d = Math.max(8, s.rect.width / 6);
            g2.setColor(PLAYABLE);
            g2.fillOval(s.rect.x + s.rect.width - d - 4, s.rect.y + 4, d, d);
        }
        if (s.kind == Kind.HAND && s.faceUp && !game.getPlayer(s.owner).isAutomatic()
                && game.canTransferWith(s.owner, s.card)) {
            int d = Math.max(8, s.rect.width / 6);
            g2.setColor(TRANSFERABLE);
            g2.fillOval(s.rect.x + s.rect.width - d - 4, s.rect.y + d + 8, d, d);
        }
        if (s.kind == Kind.ATTACK && s.pair == selectedTarget) {
            g2.setColor(SELECT);
            g2.setStroke(new BasicStroke(Math.max(3f, s.rect.width / 22f)));
            g2.drawRoundRect(s.rect.x - 3, s.rect.y - 3, s.rect.width + 6, s.rect.height + 6, 14, 14);
        }
    }

    /** Green dot: this human's card can be used right now. */
    private boolean isPlayableNow(int owner, Card card) {
        if (game.getPlayer(owner).isAutomatic()) {
            return false;
        }
        if (owner == game.getDefenderIndex()) {
            if (game.isDefenderTaking()) {
                return false;
            }
            for (TablePair p : game.getTable()) {
                if (!p.isDefended() && game.canBeat(p.getAttack(), card)) {
                    return true;
                }
            }
            return false;
        }
        return game.canAttackWith(owner, card);
    }

    private void paintSeatLabels(Graphics2D g2) {
        int cw = cw();
        int ch = ch();
        int fs = Math.max(11, cw / 7);
        for (int p = 0; p < game.getPlayerCount(); p++) {
            Player pl = game.getPlayer(p);
            String tag = roleTag(p);
            String text = (p + 1) + ". " + pl.getName() + " (" + pl.handSize() + ")";
            Seat seat = seatOf(p);
            int x;
            int y;
            switch (seat) {
                case BOTTOM -> {
                    x = 20;
                    y = getHeight() - ch - 24;
                }
                case TOP -> {
                    x = 20;
                    y = 22;
                }
                case LEFT -> {
                    x = 14;
                    y = (int) (getHeight() * 0.2) - 12;
                }
                default -> {
                    g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fs));
                    int w = Math.max(g2.getFontMetrics().stringWidth(text), g2.getFontMetrics().stringWidth(tag) + 12);
                    x = getWidth() - w - 14;
                    y = (int) (getHeight() * 0.2) - 12;
                }
            }
            if (seat == Seat.LEFT || seat == Seat.RIGHT) {
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fs));
                g2.setColor(LABEL);
                g2.drawString(text, x, y - fs - 6);
                paintTag(g2, tag, x, y - 2, fs, p);
            } else {
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fs + 1));
                g2.setColor(LABEL);
                g2.drawString(text, x, y);
                int tx = x + g2.getFontMetrics().stringWidth(text) + 10;
                paintTag(g2, tag, tx, y, fs, p);
            }
        }
    }

    private String roleTag(int p) {
        if (game.isFinished()) {
            return game.getLoser() == game.getPlayer(p) ? "DURAK" : (game.getPlayer(p).hasCards() ? "" : "out");
        }
        if (!game.getPlayer(p).hasCards() && game.getTalonSize() == 0) {
            return "out";
        }
        if (p == game.getDefenderIndex()) {
            return game.isDefenderTaking() ? "DEFENDS - taking" : "DEFENDS";
        }
        if (p == game.getMainAttackerIndex()) {
            return game.hasPassed(p) ? "ATTACKS - done" : "ATTACKS";
        }
        return game.hasPassed(p) ? "done" : "";
    }

    private void paintTag(Graphics2D g2, String tag, int x, int baseline, int fs, int p) {
        if (tag.isEmpty()) {
            return;
        }
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fs - 1));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(tag) + 12;
        int h = fm.getHeight();
        Color bg = tag.startsWith("DEFENDS") ? new Color(40, 90, 170)
                : tag.startsWith("ATTACKS") ? new Color(190, 70, 40)
                : tag.equals("DURAK") ? new Color(160, 20, 20) : new Color(90, 90, 90);
        g2.setColor(bg);
        g2.fillRoundRect(x, baseline - fm.getAscent() - 2, w, h, 10, 10);
        g2.setColor(Color.WHITE);
        g2.drawString(tag, x + 6, baseline - 2);
    }

    private void paintCenterLabels(Graphics2D g2) {
        int cw = cw();
        int ch = ch();
        int fs = Math.max(11, cw / 7);
        Rectangle grid = tableGrid();
        int midY = grid.y + grid.height / 2 - ch / 2;
        int talonX = grid.x - (int) (cw * 1.9);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fs));
        g2.setColor(LABEL);
        Suit trump = game.getTrumpSuit();
        drawCentered(g2, "Trump " + trump.getSymbol(), talonX + cw / 4, midY - ch / 8 - 8);
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, fs));
        drawCentered(g2, "Talon " + game.getTalonSize(), talonX + cw / 4, midY + ch / 8 + ch + fs + 4);
        if (game.getTalonSize() == 0) {
            paintEmpty(g2, new Rectangle(talonX, midY, cw, ch));
        }
        int dx = grid.x + grid.width + cw / 3;
        drawCentered(g2, "Discard " + game.getDiscard().size(), dx + cw / 2, midY + ch + fs + 4);
        drawCentered(g2, "Table " + game.getTable().size() + " / " + game.getBoutLimit(),
                grid.x + grid.width / 2, grid.y + grid.height + fs + 10);
    }

    private void paintBanner(Graphics2D g2, String text) {
        int fs = Math.max(16, cw() / 4);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fs));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(text) + 40;
        int h = fm.getHeight() + 20;
        int x = (getWidth() - w) / 2;
        int y = (getHeight() - h) / 2;
        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRoundRect(x, y, w, h, 18, 18);
        g2.setColor(Color.WHITE);
        drawCentered(g2, text, getWidth() / 2, y + h / 2 + fm.getAscent() / 2 - 3);
    }

    private void paintFace(Graphics2D g2, Rectangle r, Card c) {
        int arc = Math.max(8, r.width / 7);
        g2.setColor(FACE);
        g2.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g2.setColor(new Color(140, 140, 140));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        if (c == null) {
            return;
        }
        boolean trump = c.getSuit() == game.getTrumpSuit();
        if (trump) {
            g2.setColor(new Color(255, 215, 0, 70));
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, arc, arc);
        }
        g2.setColor(c.getSuit().isRed() ? RED : BLACK);
        int small = Math.max(9, r.width / 4);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, small));
        g2.drawString(c.getRank().getLabel(), r.x + r.width / 12, r.y + small + 1);
        g2.drawString(c.getSuit().getSymbol(), r.x + r.width / 12, r.y + 2 * small + 1);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, r.width / 2));
        drawCentered(g2, c.getSuit().getSymbol(), r.x + r.width / 2 + r.width / 10, r.y + r.height * 3 / 4);
    }

    private void paintBack(Graphics2D g2, Rectangle r) {
        int arc = Math.max(8, r.width / 7);
        g2.setColor(BACK);
        g2.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g2.setColor(new Color(255, 255, 255, 130));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(r.x + 4, r.y + 4, r.width - 8, r.height - 8, arc, arc);
        g2.setColor(new Color(60, 10, 15));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);
    }

    private void paintEmpty(Graphics2D g2, Rectangle r) {
        int arc = Math.max(8, r.width / 7);
        g2.setColor(new Color(255, 255, 255, 70));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {6f, 5f}, 0f));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);
    }

    private void drawCentered(Graphics2D g2, String s, int cx, int baseline) {
        g2.drawString(s, cx - g2.getFontMetrics().stringWidth(s) / 2, baseline);
    }
}
