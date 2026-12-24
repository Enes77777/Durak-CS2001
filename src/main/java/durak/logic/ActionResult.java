package durak.logic;

/** Outcome of an action: accepted or rejected, with a message for the user. */
public final class ActionResult {
    private final boolean accepted;
    private final String message;

    private ActionResult(boolean accepted, String message) {
        this.accepted = accepted;
        this.message = message;
    }

    public static ActionResult accepted(String message) {
        return new ActionResult(true, message);
    }

    public static ActionResult rejected(String message) {
        return new ActionResult(false, message);
    }

    public boolean isAccepted() {
        return accepted;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return (accepted ? "OK: " : "REJECTED: ") + message;
    }
}
