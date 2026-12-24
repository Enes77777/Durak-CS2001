package durak.model;

/** A player who acts with the mouse. */
public class HumanPlayer extends Player {
    public static final String CODE = "HUMAN";

    public HumanPlayer(String name) {
        super(name);
    }

    @Override
    public boolean isAutomatic() {
        return false;
    }

    @Override
    public String getTypeName() {
        return "Human";
    }

    @Override
    public String getStorageCode() {
        return CODE;
    }
}
