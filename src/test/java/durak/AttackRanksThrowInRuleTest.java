package durak;

import durak.logic.ActionResult;
import durak.logic.DurakGame;
import durak.model.AttackRanksThrowInRule;
import durak.model.Card;
import durak.model.HumanPlayer;
import durak.model.OpenThrowInRule;
import durak.model.Player;
import durak.model.ThrowInRule;
import durak.model.ThrowInRules;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Tests written for the design-evaluation exercise. */
public class AttackRanksThrowInRuleTest {

    /** 7H was beaten by 9H; Ann holds a 7 and a 9. */
    private DurakGame game(ThrowInRule rule) {
        List<Player> players = new ArrayList<>(List.of(new HumanPlayer("Ann"), new HumanPlayer("Ben")));
        return TestGames.build(players, rule, new String[] {"7C 9C KC", "10S JS QS KS"},
                "7H/9H", "", "AD", false, 0, 1, 6, "", false);
    }

    @Test
    public void rankOfADefenseCardIsRejected() {
        DurakGame g = game(new AttackRanksThrowInRule());
        String before = TestGames.snapshot(g);
        ActionResult r = g.playCard(0, Card.parse("9C"), -1);
        assertFalse(r.isAccepted());
        assertTrue(r.getMessage(), r.getMessage().contains("rank of an attack card"));
        assertEquals(before, TestGames.snapshot(g));
        // the same card is legal under the original rule
        assertTrue(game(new OpenThrowInRule()).playCard(0, Card.parse("9C"), -1).isAccepted());
    }

    @Test
    public void rankOfAnAttackCardIsAccepted() {
        DurakGame g = game(new AttackRanksThrowInRule());
        assertTrue(g.playCard(0, Card.parse("7C"), -1).isAccepted());
        assertEquals(2, g.getTable().size());
    }

    @Test
    public void ruleIsCreatedFromItsSavedCode() {
        assertTrue(ThrowInRules.fromCode("ATTACK_RANKS") instanceof AttackRanksThrowInRule);
    }
}
