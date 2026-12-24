package durak.model;

/** Application-defined interface: may a card beat an attack card? */
public interface DefenseRule {

    boolean canBeat(Card attack, Card defense, Suit trump);

    /** Explanation used in error messages and the rules dialog. */
    String describe();
}
