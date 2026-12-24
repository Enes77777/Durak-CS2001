package durak.logic;

import durak.model.Card;

/** The player who is attacked in this bout. */
public class DefenderRole extends TurnRole {

    @Override
    public String getName() {
        return "Defender";
    }

    @Override
    public String getFinishLabel() {
        return "Take the cards";
    }

    @Override
    public ActionResult playCard(DurakGame game, int playerIndex, Card card, int targetPair) {
        ActionResult problem = checkCommon(game, playerIndex, card);
        return problem != null ? problem : game.defend(playerIndex, card, targetPair);
    }

    @Override
    public ActionResult transfer(DurakGame game, int playerIndex, Card card) {
        ActionResult problem = checkCommon(game, playerIndex, card);
        return problem != null ? problem : game.transferAttack(playerIndex, card);
    }

    @Override
    public ActionResult finish(DurakGame game, int playerIndex) {
        ActionResult problem = checkCommon(game, playerIndex, null);
        return problem != null ? problem : game.take(playerIndex);
    }
}
