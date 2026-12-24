package durak.logic;

import durak.model.Card;
import durak.model.Player;

/**
 * Abstract role a player has in the current bout. The GUI and the computer timer
 * call playCard() / finish() on the role without knowing which subclass it is:
 * - AttackerRole: a card is an attack or throw-in, finishing means "Done";
 * - DefenderRole: a card beats an attack card, finishing means "Take the cards".
 */
public abstract class TurnRole {

    public abstract String getName();

    /** Text of the finish button for this role. */
    public abstract String getFinishLabel();

    public abstract ActionResult playCard(DurakGame game, int playerIndex, Card card, int targetPair);

    public abstract ActionResult finish(DurakGame game, int playerIndex);

    /** Pass the attack on to the next player. Only the defender can; DefenderRole overrides this. */
    public ActionResult transfer(DurakGame game, int playerIndex, Card card) {
        ActionResult problem = checkCommon(game, playerIndex, card);
        return problem != null ? problem : ActionResult.rejected("Only the defender can transfer an attack.");
    }

    /** Checks shared by both roles. Returns a rejection, or null if the action may continue. */
    protected ActionResult checkCommon(DurakGame game, int playerIndex, Card card) {
        if (game.isFinished()) {
            return ActionResult.rejected("The game is over. Start a new game to play again.");
        }
        Player p = game.getPlayer(playerIndex);
        if (card != null && !p.holds(card)) {
            return ActionResult.rejected(p.getName() + ": " + card + " is not in your hand.");
        }
        return null;
    }
}
