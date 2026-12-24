package durak.model;

/** Creates a ThrowInRule from its saved code. */
public final class ThrowInRules {
    private ThrowInRules() {
    }

    public static ThrowInRule fromCode(String code) {
        if (OpenThrowInRule.CODE.equals(code)) {
            return new OpenThrowInRule();
        }
        if (AttackerOnlyThrowInRule.CODE.equals(code)) {
            return new AttackerOnlyThrowInRule();
        }
        if (AttackRanksThrowInRule.CODE.equals(code)) {
            return new AttackRanksThrowInRule();
        }
        throw new IllegalArgumentException("Unknown throw-in variant: " + code);
    }
}
