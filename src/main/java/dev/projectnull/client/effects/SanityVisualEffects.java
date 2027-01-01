package dev.projectnull.client.effects;

/**
 * Converts the authoritative sanity value into a cosmetic client-side effect
 * profile. This class has no Minecraft client dependencies so it can be
 * unit-tested independently and safely consumed by HUD/render hooks.
 *
 * The profile never changes gameplay, camera direction, input, or world state.
 */
public final class SanityVisualEffects {
    private SanityVisualEffects() {
    }

    /**
     * @param sanity current sanity in the inclusive range 0..100
     * @param gameTime client world game time, used only for subtle periodic modulation
     * @param masterIntensity user-selected effect strength in the range 0..1
     * @param reducedMotion whether motion effects should be suppressed
     */
    public static Profile sample(float sanity, long gameTime,
                                 float masterIntensity, boolean reducedMotion) {
        float value = Float.isFinite(sanity) ? clamp(sanity, 0.0F, 100.0F) : 100.0F;
        float master = Float.isFinite(masterIntensity) ? clamp(masterIntensity, 0.0F, 1.0F) : 0.0F;

        // Distortion ramps in gradually instead of appearing at a hard threshold.
        float unease = smoothstep(65.0F, 35.0F, value);
        float critical = smoothstep(30.0F, 5.0F, value);

        // A low-amplitude, deterministic pulse avoids random per-frame flicker.
        float pulse = 0.82F + 0.18F * (float) Math.sin(gameTime * 0.11D);
        float vignette = clamp(0.78F * unease * master, 0.0F, 0.9F);
        float staticNoise = clamp(0.68F * unease * master * pulse, 0.0F, 0.75F);
        float chromaticAberration = clamp(0.12F * critical * master, 0.0F, 0.12F);
        float flicker = clamp(0.32F * critical * master * pulse, 0.0F, 0.32F);
        float cameraShake = reducedMotion ? 0.0F
                : clamp(0.035F * critical * master * pulse, 0.0F, 0.035F);

        return new Profile(vignette, staticNoise, chromaticAberration, flicker, cameraShake,
                unease, critical);
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float clamp(float value, float min, float max) {
        if (!Float.isFinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    public record Profile(
            float vignette,
            float staticNoise,
            float chromaticAberration,
            float flicker,
            float cameraShake,
            float unease,
            float critical
    ) {
        public Profile {
            vignette = clamp(vignette, 0.0F, 1.0F);
            staticNoise = clamp(staticNoise, 0.0F, 1.0F);
            chromaticAberration = clamp(chromaticAberration, 0.0F, 1.0F);
            flicker = clamp(flicker, 0.0F, 1.0F);
            cameraShake = clamp(cameraShake, 0.0F, 1.0F);
            unease = clamp(unease, 0.0F, 1.0F);
            critical = clamp(critical, 0.0F, 1.0F);
        }
    }
}
