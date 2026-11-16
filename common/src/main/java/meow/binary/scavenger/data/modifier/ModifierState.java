package meow.binary.scavenger.data.modifier;

public final class ModifierState {
    private static volatile boolean singularityActive;

    private ModifierState() {
    }

    public static boolean isSingularityActive() {
        return singularityActive;
    }

    public static void setSingularityActive(boolean active) {
        singularityActive = active;
    }
}
