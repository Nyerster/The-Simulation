package dev.projectnull.client.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SanityVisualEffectsTest {
    @Test
    void effectsFadeOutAtFullSanity() {
        SanityVisualEffects.Profile profile =
                SanityVisualEffects.sample(100.0F, 0L, 1.0F, false);

        assertEquals(0.0F, profile.unease());
        assertEquals(0.0F, profile.critical());
        assertEquals(0.0F, profile.vignette());
        assertEquals(0.0F, profile.staticNoise());
        assertEquals(0.0F, profile.chromaticAberration());
        assertEquals(0.0F, profile.cameraShake());
    }

    @Test
    void criticalSanityProducesVisibleEffects() {
        SanityVisualEffects.Profile profile =
                SanityVisualEffects.sample(0.0F, 50L, 1.0F, false);

        assertTrue(profile.vignette() > 0.0F);
        assertTrue(profile.staticNoise() > 0.0F);
        assertTrue(profile.flicker() > 0.0F);
        assertTrue(profile.cameraShake() > 0.0F);
    }

    @Test
    void reducedMotionDisablesCameraShake() {
        SanityVisualEffects.Profile normal =
                SanityVisualEffects.sample(0.0F, 50L, 1.0F, false);
        SanityVisualEffects.Profile reduced =
                SanityVisualEffects.sample(0.0F, 50L, 1.0F, true);

        assertTrue(normal.cameraShake() > 0.0F);
        assertEquals(0.0F, reduced.cameraShake());
        assertEquals(normal.vignette(), reduced.vignette());
    }

    @Test
    void zeroIntensityDisablesAllEffects() {
        SanityVisualEffects.Profile profile =
                SanityVisualEffects.sample(0.0F, 120L, 0.0F, false);

        assertEquals(0.0F, profile.vignette());
        assertEquals(0.0F, profile.staticNoise());
        assertEquals(0.0F, profile.chromaticAberration());
        assertEquals(0.0F, profile.flicker());
        assertEquals(0.0F, profile.cameraShake());
    }

    @Test
    void invalidInputsAreClampedToSafeDefaults() {
        SanityVisualEffects.Profile profile =
                SanityVisualEffects.sample(Float.NaN, 0L, Float.NaN, false);

        assertEquals(0.0F, profile.unease());
        assertEquals(0.0F, profile.critical());
        assertEquals(0.0F, profile.vignette());
    }
}
