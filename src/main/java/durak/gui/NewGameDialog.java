package durak.gui;

import durak.logic.DurakGame;
import durak.model.AttackRanksThrowInRule;
import durak.model.AttackerOnlyThrowInRule;
import durak.model.ComputerPlayer;
import durak.model.NoTransferRule;
import durak.model.OpenThrowInRule;
import durak.model.Player;
import durak.model.PlayerFactory;
import durak.model.SameRankTransferRule;
import durak.model.StandardDefenseRule;
import durak.model.ThrowInRule;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Modal form (GridBagLayout): number of players, names, types, computer speed, throw-in variant. */
public class NewGameDialog extends JDialog {
    private static final String[] TYPE_LABELS = {"Human", "Computer"};
    private static final String[] TYPE_CODES = {"HUMAN", "COMPUTER"};
    private static final String[] DEFAULT_NAMES = {"Player 1", "Computer 1", "Computer 2", "Computer 3"};

    private final JSpinner count = new JSpinner(new SpinnerNumberModel(2, DurakGame.MIN_PLAYERS, DurakGame.MAX_PLAYERS, 1));
    private final JTextField[] names = new JTextField[DurakGame.MAX_PLAYERS];
    @SuppressWarnings("unchecked")
    private final JComboBox<String>[] types = new JComboBox[DurakGame.MAX_PLAYERS];
    private final JSpinner delay = new JSpinner(new SpinnerNumberModel(900,
            ComputerPlayer.MIN_DELAY_MS, ComputerPlayer.MAX_DELAY_MS, 100));
    private final ThrowInRule[] rules = {new OpenThrowInRule(), new AttackerOnlyThrowInRule(),
            new AttackRanksThrowInRule()};
    private final JComboBox<String> ruleBox = new JComboBox<>(
            new String[] {rules[0].getDisplayName(), rules[1].getDisplayName(), rules[2].getDisplayName()});
    private final JCheckBox transferBox = new JCheckBox("Defender may transfer the attack (perevodnoy)");
    private DurakGame result;

    public NewGameDialog(JFrame owner) {
        super(owner, "New game", true);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.anchor = GridBagConstraints.WEST;

        addRow(form, gc, 0, "Number of players:", count, null);
        for (int i = 0; i < DurakGame.MAX_PLAYERS; i++) {
            names[i] = new JTextField(DEFAULT_NAMES[i], 14);
            types[i] = new JComboBox<>(TYPE_LABELS);
            types[i].setSelectedIndex(i == 0 ? 0 : 1);
            addRow(form, gc, i + 1, "Player " + (i + 1) + (i == 0 ? " (bottom):" : ":"), names[i], types[i]);
        }
        addRow(form, gc, 5, "Computer thinking time (ms):", delay, null);
        addRow(form, gc, 6, "Throw-in variant:", ruleBox, null);
        addRow(form, gc, 7, "Transfer rule:", transferBox, null);
        count.addChangeListener(e -> updateRows());
        updateRows();

        JButton ok = new JButton("Deal");
        JButton cancel = new JButton("Cancel");
        ok.addActionListener(e -> onDeal());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(ok);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(ok);
        pack();
        setLocationRelativeTo(owner);
    }

    private void addRow(JPanel form, GridBagConstraints gc, int row, String label, Component field, Component extra) {
        gc.gridy = row;
        gc.gridx = 0;
        gc.weightx = 0;
        gc.fill = GridBagConstraints.NONE;
        form.add(new JLabel(label), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, gc);
        if (extra != null) {
            gc.gridx = 2;
            gc.weightx = 0;
            form.add(extra, gc);
        }
    }

    private void updateRows() {
        int n = (Integer) count.getValue();
        for (int i = 0; i < DurakGame.MAX_PLAYERS; i++) {
            names[i].setEnabled(i < n);
            types[i].setEnabled(i < n);
        }
    }

    private void onDeal() {
        try {
            int n = (Integer) count.getValue();
            int ms = (Integer) delay.getValue();
            List<Player> players = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                players.add(PlayerFactory.create(TYPE_CODES[types[i].getSelectedIndex()], names[i].getText(), ms));
            }
            result = DurakGame.deal(players, new StandardDefenseRule(), rules[ruleBox.getSelectedIndex()],
                    transferBox.isSelected() ? new SameRankTransferRule() : new NoTransferRule(), new Random());
            dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** Shows the dialog; returns the new game or null if cancelled. */
    public DurakGame showAndGet() {
        setVisible(true);
        return result;
    }
}
