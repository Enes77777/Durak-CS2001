package durak.model;

/** Stricter variant: only the player who started the attack may add more cards. */
public class AttackerOnlyThrowInRule implements ThrowInRule {
    public static final String CODE = "ATTACKER_ONLY";

    @Override
    public boolean mayThrowIn(int playerIndex, int mainAttackerIndex, int defenderIndex) {
        return playerIndex == mainAttackerIndex && playerIndex != defenderIndex;
    }

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public String getDisplayName() {
        return "Only the main attacker throws in";
    }

    @Override
    public String describe() {
        return "only the player who started the attack may add cards whose rank is already on the table";
    }
}
