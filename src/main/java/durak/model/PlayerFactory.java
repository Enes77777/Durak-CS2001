package durak.model;

/** Creates players from the type codes used by the GUI and the save file. */
public final class PlayerFactory {
    private PlayerFactory() {
    }

    public static Player create(String code, String name, int computerDelayMs) {
        if (HumanPlayer.CODE.equals(code)) {
            return new HumanPlayer(name);
        }
        if (ComputerPlayer.CODE.equals(code)) {
            return new ComputerPlayer(name, computerDelayMs);
        }
        throw new IllegalArgumentException("Unknown player type: " + code);
    }
}
