package dev.projectnull.sanity;

/**
 * Server-authoritative mental-state value model.
 * Gameplay event hooks, persistence, and networking are added in the next milestone.
 */
public final class SanityState {
    public static final float MIN_VALUE = 0.0F;
    public static final float MAX_VALUE = 100.0F;
    public static final float DEFAULT_VALUE = 100.0F;

    private float value;

    public SanityState() {
        this(DEFAULT_VALUE);
    }

    public SanityState(float initialValue) {
        this.value = clamp(initialValue);
    }

    public float getValue() {
        return value;
    }

    public void decrease(float amount) {
        if (Float.isFinite(amount) && amount > 0.0F) {
            value = clamp(value - amount);
        }
    }

    public void restore(float amount) {
        if (Float.isFinite(amount) && amount > 0.0F) {
            value = clamp(value + amount);
        }
    }

    public void setValue(float newValue) {
        value = clamp(newValue);
    }

    public Stage getStage() {
        if (value >= 75.0F) return Stage.STABLE;
        if (value >= 50.0F) return Stage.STRESSED;
        if (value >= 25.0F) return Stage.UNSTABLE;
        return Stage.CRITICAL;
    }

    private static float clamp(float input) {
        if (!Float.isFinite(input)) return DEFAULT_VALUE;
        return Math.max(MIN_VALUE, Math.min(MAX_VALUE, input));
    }

    public enum Stage {
        STABLE,
        STRESSED,
        UNSTABLE,
        CRITICAL
    }
}
