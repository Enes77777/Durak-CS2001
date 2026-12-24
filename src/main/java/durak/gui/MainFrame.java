package durak.gui;

import durak.io.GameFileStore;
import durak.io.StorageException;
import durak.logic.ActionResult;
import durak.logic.DurakGame;
import durak.model.ComputerPlayer;
import durak.model.Decision;
import durak.model.HumanPlayer;
import durak.model.OpenThrowInRule;
import durak.model.Player;
import durak.model.StandardDefenseRule;
import durak.model.TablePair;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

/**
 * Main window. Mouse clicks and the computer timer only call DurakGame.playCard()/finish();
 * all rule checks happen in the logic package.
 */
public class MainFrame extends JFrame {
    private static final String CMD_NEW = "new";
    private static final String CMD_OPEN = "open";
    private static final String CMD_SAVE = "save";
    private static final String CMD_SAVE_AS = "saveAs";
    private static final String CMD_FINISH = "finish";
    private static final String CMD_TRANSFER = "transfer";
    private static final String CMD_RULES = "rules";

    private final GameFileStore store = new GameFileStore();
    private final TablePanel table = new TablePanel();
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel messageLabel = new JLabel(" ");
    private final JLabel infoLabel = new JLabel();
    private final DefaultListModel<String> logModel = new DefaultListModel<>();
    private final JList<String> logList = new JList<>(logModel);
    private final JButton finishButton = new JButton("Done");
    private final JButton transferButton = new JButton("Transfer");
    private final Timer computerTimer;

    private DurakGame game;
    private Path currentFile;
    private boolean unsavedChanges;
    private boolean resultShown;
    private int activeHuman;
    private int selectedTarget = -1;
    private boolean transferArmed;
    private int pauseDepth;

    public MainFrame() {
        super("Durak");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        computerTimer = new Timer(1000, new ComputerTurnHandler());
        computerTimer.setRepeats(false);
        buildLayout();
        table.addMouseListener(new TableMouseHandler());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                pause();
                if (confirmDiscardChanges()) {
                    computerTimer.stop();
                    dispose();
                } else {
                    resume();
                }
            }
        });

        List<Player> players = List.of(new HumanPlayer("Player 1"), new ComputerPlayer("Computer", 900));
        startGame(DurakGame.deal(players, new StandardDefenseRule(), new OpenThrowInRule(), new Random()),
                null, "New game dealt.");

        pack();
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------ layout

    private void buildLayout() {
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 15f));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        messageLabel.setBorder(BorderFactory.createEmptyBorder(4, 10, 0, 10));
        infoLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        infoLabel.setVerticalAlignment(JLabel.TOP);

        JLabel help = new JLabel("<html><b>How to play</b><br>"
                + "Attack: click one of your cards.<br>"
                + "Defend: click a card; it beats the first<br>attack card it can. To choose the target,<br>"
                + "click the attack card first.<br>"
                + "Transfer (if allowed): press Transfer,<br>then click a card of the same rank.<br>"
                + "Green dot = usable now, blue dot = can<br>be transferred. Gold = trump.</html>");
        help.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        JScrollPane logScroll = new JScrollPane(logList);
        logScroll.setBorder(BorderFactory.createTitledBorder("Event log"));

        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(290, 0));
        side.add(infoLabel, BorderLayout.NORTH);
        side.add(logScroll, BorderLayout.CENTER);
        side.add(help, BorderLayout.SOUTH);

        ButtonHandler handler = new ButtonHandler();
        finishButton.setActionCommand(CMD_FINISH);
        finishButton.addActionListener(handler);
        finishButton.setFont(finishButton.getFont().deriveFont(Font.BOLD));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(finishButton);
        transferButton.setActionCommand(CMD_TRANSFER);
        transferButton.addActionListener(handler);
        buttons.add(transferButton);
        buttons.add(makeButton("New game", CMD_NEW, handler));
        buttons.add(makeButton("Open...", CMD_OPEN, handler));
        buttons.add(makeButton("Save", CMD_SAVE, handler));
        buttons.add(makeButton("Save as...", CMD_SAVE_AS, handler));
        buttons.add(makeButton("Rules", CMD_RULES, handler));

        JPanel south = new JPanel(new BorderLayout());
        south.add(messageLabel, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(statusLabel, BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
        add(side, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);
    }

    private JButton makeButton(String text, String cmd, ActionListener handler) {
        JButton b = new JButton(text);
        b.setActionCommand(cmd);
        b.addActionListener(handler);
        return b;
    }

    // ------------------------------------------------------------------ game flow

    private void startGame(DurakGame newGame, Path file, String logLine) {
        computerTimer.stop();
        game = newGame;
        currentFile = file;
        unsavedChanges = false;
        resultShown = game.isFinished();
        selectedTarget = -1;
        transferArmed = false;
        activeHuman = firstHuman();
        logModel.clear();
        log(logLine + " Trump: " + game.getTrumpCard() + ".");
        showMessage(" ", false);
        refreshViews();
        scheduleComputer();
    }

    private int firstHuman() {
        for (int i = 0; i < game.getPlayerCount(); i++) {
            if (!game.getPlayer(i).isAutomatic()) {
                return i;
            }
        }
        return -1;
    }

    /** Applies the result of any action (human or computer) to the window. */
    private void afterAction(ActionResult r) {
        transferArmed = false;
        if (r.isAccepted()) {
            unsavedChanges = true;
            selectedTarget = -1;
            log(r.getMessage());
            showMessage(" ", false);
        } else {
            showMessage(r.getMessage(), true);
        }
        refreshViews();
        if (game.isFinished() && !resultShown) {
            resultShown = true;
            computerTimer.stop();
            String who = game.getLoser() == null ? "Draw!" : game.getLoser().getName() + " is the durak!";
            JOptionPane.showMessageDialog(this, who + "\n" + game.getEndReason(), "Game over",
                    JOptionPane.INFORMATION_MESSAGE);
        }
        scheduleComputer();
    }

    /** Starts the timer for the next computer action, if a computer has to act. */
    private void scheduleComputer() {
        computerTimer.stop();
        if (pauseDepth > 0 || game.isFinished()) {
            return;
        }
        int p = game.nextComputerToAct();
        if (p >= 0) {
            computerTimer.setInitialDelay(game.getPlayer(p).getActionDelayMs());
            computerTimer.start();
        }
    }

    private void refreshViews() {
        table.setGame(game, selectedTarget);
        statusLabel.setText(game.getStatusText());

        StringBuilder sb = new StringBuilder("<html><b>Trump:</b> ").append(game.getTrumpCard())
                .append("<br><b>Talon:</b> ").append(game.getTalonSize())
                .append(" &nbsp; <b>Discard:</b> ").append(game.getDiscard().size())
                .append("<br><b>Throw-in:</b> ").append(game.getThrowInRule().getDisplayName())
                .append("<br><b>Transfer:</b> ").append(game.getTransferRule().isEnabled() ? "allowed" : "off")
                .append("<br><b>Bout limit:</b> ").append(game.getBoutLimit()).append(" cards");
        for (int i = 0; i < game.getPlayerCount(); i++) {
            Player p = game.getPlayer(i);
            sb.append("<br>").append(i + 1).append(". <b>").append(escape(p.getName())).append("</b> (")
              .append(p.getTypeName()).append("): ").append(p.handSize()).append(" cards");
        }
        infoLabel.setText(sb.append("</html>").toString());

        if (activeHuman >= 0 && !game.isFinished()) {
            String label = game.roleOf(activeHuman).getFinishLabel();   // polymorphic: "Done" or "Take the cards"
            boolean manyHumans = countHumans() > 1;
            finishButton.setText(manyHumans ? game.getPlayer(activeHuman).getName() + ": " + label : label);
            finishButton.setEnabled(game.canFinish(activeHuman));
        } else {
            finishButton.setText("Done");
            finishButton.setEnabled(false);
        }
        transferButton.setVisible(game.getTransferRule().isEnabled());
        transferButton.setEnabled(humanDefenderCanTransfer());
        String name = currentFile == null ? "untitled" : currentFile.getFileName().toString();
        setTitle("Durak - " + name + (unsavedChanges ? " *" : ""));
    }

    private boolean humanDefenderCanTransfer() {
        int d = game.getDefenderIndex();
        if (game.isFinished() || game.getPlayer(d).isAutomatic()) {
            return false;
        }
        for (durak.model.Card c : game.getPlayer(d).getHand()) {
            if (game.canTransferWith(d, c)) {
                return true;
            }
        }
        return false;
    }

    /** The next click on a hand card transfers instead of beating. A second press cancels. */
    private void toggleTransfer() {
        transferArmed = !transferArmed;
        showMessage(transferArmed ? "Transfer: click a card with the same rank as the attack cards." : " ", false);
    }

    private int countHumans() {
        int n = 0;
        for (Player p : game.getPlayers()) {
            if (!p.isAutomatic()) {
                n++;
            }
        }
        return n;
    }

    private void log(String line) {
        logModel.addElement(line);
        logList.ensureIndexIsVisible(logModel.size() - 1);
    }

    private void showMessage(String text, boolean error) {
        messageLabel.setForeground(error ? new Color(180, 20, 20) : Color.DARK_GRAY);
        messageLabel.setText(text);
    }

    // ------------------------------------------------------------------ human input

    private void onHandCardClicked(int owner, durak.model.Card card) {
        if (game.isFinished()) {
            showMessage("The game is over. Click \"New game\" to play again.", true);
            return;
        }
        if (game.getPlayer(owner).isAutomatic()) {
            showMessage("That is " + game.getPlayer(owner).getName() + "'s hand.", true);
            return;
        }
        activeHuman = owner;
        if (transferArmed) {
            afterAction(game.transfer(owner, card));
            return;
        }
        int target = owner == game.getDefenderIndex() ? selectedTarget : -1;
        afterAction(game.playCard(owner, card, target));
    }

    private void onAttackCardClicked(int pair) {
        List<TablePair> t = game.getTable();
        if (pair < t.size() && !t.get(pair).isDefended()) {
            selectedTarget = pair;
            showMessage("Now click one of your cards to beat " + t.get(pair).getAttack() + ".", false);
            table.setGame(game, selectedTarget);
        }
    }

    // ------------------------------------------------------------------ commands

    private void pause() {
        pauseDepth++;
        computerTimer.stop();
    }

    private void resume() {
        pauseDepth = Math.max(0, pauseDepth - 1);
        scheduleComputer();
    }

    private void newGame() {
        pause();
        try {
            if (!confirmDiscardChanges()) {
                return;
            }
            DurakGame created = new NewGameDialog(this).showAndGet();
            if (created != null) {
                startGame(created, null, "New game dealt.");
            }
        } finally {
            resume();
        }
    }

    private void openGame() {
        pause();
        try {
            if (!confirmDiscardChanges()) {
                return;
            }
            JFileChooser chooser = createChooser();
            if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            Path file = chooser.getSelectedFile().toPath();
            try {
                DurakGame loaded = store.load(file);   // fully validated before replacing the game
                startGame(loaded, file, "Loaded " + file.getFileName() + ".");
            } catch (StorageException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage() + "\nThe current game was not changed.",
                        "Could not open file", JOptionPane.ERROR_MESSAGE);
            }
        } finally {
            resume();
        }
    }

    private boolean saveGame() {
        if (currentFile == null) {
            return saveGameAs();
        }
        pause();
        try {
            return writeTo(currentFile);
        } finally {
            resume();
        }
    }

    private boolean saveGameAs() {
        pause();
        try {
            JFileChooser chooser = createChooser();
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return false;
            }
            Path file = chooser.getSelectedFile().toPath();
            if (!file.getFileName().toString().toLowerCase().endsWith(GameFileStore.EXTENSION)) {
                file = file.resolveSibling(file.getFileName() + GameFileStore.EXTENSION);
            }
            if (Files.exists(file)) {
                int answer = JOptionPane.showConfirmDialog(this, file.getFileName() + " already exists. Replace it?",
                        "Confirm overwrite", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (answer != JOptionPane.YES_OPTION) {
                    return false;
                }
            }
            return writeTo(file);
        } finally {
            resume();
        }
    }

    private boolean writeTo(Path file) {
        try {
            store.save(game, file);
            currentFile = file;
            unsavedChanges = false;
            refreshViews();
            log("Saved to " + file.getFileName() + ".");
            showMessage("Game saved to " + file.getFileName(), false);
            return true;
        } catch (StorageException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Save failed", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private boolean confirmDiscardChanges() {
        if (!unsavedChanges) {
            return true;
        }
        Object[] options = {"Save", "Discard", "Cancel"};
        int answer = JOptionPane.showOptionDialog(this, "The current game has unsaved changes. Save them first?",
                "Unsaved changes", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[0]);
        if (answer == 0) {
            return saveGame();
        }
        return answer == 1;
    }

    private JFileChooser createChooser() {
        File dir = currentFile != null
                ? currentFile.toAbsolutePath().getParent().toFile()
                : new File(System.getProperty("user.home"));
        JFileChooser chooser = new JFileChooser(dir);
        chooser.setFileFilter(new FileNameExtensionFilter("Durak save (*.durak)", "durak"));
        return chooser;
    }

    private void showRules() {
        pause();
        try {
            JTextArea text = new JTextArea(RULES_TEXT, 20, 54);
            text.setEditable(false);
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            text.setCaretPosition(0);
            JOptionPane.showMessageDialog(this, new JScrollPane(text), "Rules of Durak", JOptionPane.PLAIN_MESSAGE);
        } finally {
            resume();
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final String RULES_TEXT =
            "GOAL\nGet rid of all your cards. The last player still holding cards is the durak (the fool) and loses.\n\n"
            + "DECK AND DEAL\n36 cards (6 to Ace). Everyone gets 6 cards. The next card is turned face up: its suit is "
            + "the trump suit. It lies under the talon and is the last card drawn.\n\n"
            + "BOUTS\nThe player with the lowest trump attacks first. The attacker plays any card against the next "
            + "player clockwise (the defender).\n\n"
            + "DEFENDING\nThe defender beats each attack card with a higher card of the same suit, or with any trump "
            + "(a trump can only be beaten by a higher trump). If the defender cannot or does not want to beat the "
            + "cards, they press 'Take the cards'.\n\n"
            + "THROWING IN\nWhile the bout goes on, attackers may add cards whose rank is already on the table "
            + "(attack or defense cards). Variant 'Everyone throws in': all players except the defender may add. "
            + "Variant 'Only the main attacker throws in': only the player who started. A bout has at most 6 attack "
            + "cards, and never more than the defender held at the start of the bout. When an attacker does not want "
            + "to add more, they press 'Done'.\n\n"
            + "TRANSFER (OPTIONAL)\nIf the transfer rule was switched on for this game, a defender who has not beaten "
            + "any card yet may add a card of the same rank. The whole attack passes to the next player, who must "
            + "hold enough cards for it. The old defender becomes the main attacker.\n\n"
            + "END OF A BOUT\nAll cards beaten and nobody adds more: the cards are discarded and the defender attacks "
            + "next. Defender takes: they pick up all table cards and the player after them attacks next.\n"
            + "Then everybody draws back up to 6 cards: main attacker first, defender last.\n\n"
            + "END OF THE GAME\nWhen the talon is empty, players without cards are out. The last player with cards "
            + "loses. If the last cards go at the same moment, it is a draw.";

    // ------------------------------------------------------------------ inner event handlers

    /** Private inner class implementing ActionListener for all buttons. */
    private class ButtonHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            switch (e.getActionCommand()) {
                case CMD_FINISH -> {
                    if (activeHuman >= 0) {
                        afterAction(game.finish(activeHuman));   // role decides: Done or Take
                    }
                }
                case CMD_TRANSFER -> toggleTransfer();
                case CMD_NEW -> newGame();
                case CMD_OPEN -> openGame();
                case CMD_SAVE -> saveGame();
                case CMD_SAVE_AS -> saveGameAs();
                case CMD_RULES -> showRules();
                default -> throw new IllegalStateException("Unknown command " + e.getActionCommand());
            }
        }
    }

    /** Private inner class implementing ActionListener: performs one computer action when the timer fires. */
    private class ComputerTurnHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            int p = game.nextComputerToAct();
            if (p < 0) {
                return;
            }
            Decision d = game.getPlayer(p).decide(game, p);
            ActionResult r = switch (d.getKind()) {
                case PLAY -> game.playCard(p, d.getCard(), d.getTargetPair());
                case TRANSFER -> game.transfer(p, d.getCard());
                case FINISH -> game.finish(p);
            };
            if (!r.isAccepted()) {
                r = game.finish(p);   // safety net: a computer never blocks the game
            }
            afterAction(r);
        }
    }

    /** Mouse: click a card in a human hand, or an unbeaten attack card to choose the defense target. */
    private class TableMouseHandler extends MouseAdapter {
        @Override
        public void mousePressed(MouseEvent e) {
            TablePanel.Spot s = table.spotAt(e.getPoint());
            if (s == null) {
                return;
            }
            if (s.kind == TablePanel.Kind.HAND) {
                onHandCardClicked(s.owner, s.card);
            } else if (s.kind == TablePanel.Kind.ATTACK) {
                onAttackCardClicked(s.pair);
            }
        }
    }
}
