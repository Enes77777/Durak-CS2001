package durak.model;

/** The four suits. One of them becomes the trump suit in each game. */
public enum Suit {
    CLUBS('C', "\u2663", false),
    DIAMONDS('D', "\u2666", true),
    HEARTS('H', "\u2665", true),
    SPADES('S', "\u2660", false);

    private final char code;
    private final String symbol;
    private final boolean red;

    Suit(char code, String symbol, boolean red) {
        this.code = code;
        this.symbol = symbol;
        this.red = red;
    }

    public char getCode() {
        return code;
    }

    public String getSymbol() {
        return symbol;
    }

    public boolean isRed() {
        return red;
    }

    public static Suit fromCode(char c) {
        for (Suit s : values()) {
            if (s.code == Character.toUpperCase(c)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown suit: " + c);
    }
}
