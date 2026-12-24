package durak.model;

/** Podkidnoy (default): every player except the defender may throw in matching cards. */
public class OpenThrowInRule implements ThrowInRule {
    public static final String CODE = "OPEN";

    @Override
    public boolean mayThrowIn(int playerIndex, int mainAttackerIndex, int defenderIndex) {
        return playerIndex != defenderIndex;
    }

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public String getDisplayName() {
        return "Everyone throws in";
    }

    @Override
    public String describe() {
        return "every player except the defender may add cards whose rank is already on the table";
    }
}
