package durak.logic;

import durak.model.Card;

/** Main attacker or a player who throws in. */
public class AttackerRole extends TurnRole {

    @Override
    public String getName() {
        return "Attacker";
    }

    @Override
    public String getFinishLabel() {
        return "Done (no more cards)";
    }

    @Override
    public ActionResult playCard(DurakGame game, int playerIndex, Card card, int targetPair) {
        ActionResult problem = checkCommon(game, playerIndex, card);
        return problem != null ? problem : game.attack(playerIndex, card);
    }

    @Override
    public ActionResult finish(DurakGame game, int playerIndex) {
        ActionResult problem = checkCommon(game, playerIndex, null);
        return problem != null ? problem : game.pass(playerIndex);
    }
}
