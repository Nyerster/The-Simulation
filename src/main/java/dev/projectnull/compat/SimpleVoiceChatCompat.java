package dev.projectnull.compat;

import dev.projectnull.ProjectNull;
import net.neoforged.fml.ModList;

/**
 * Optional bridge point for future Simple Voice Chat features.
 * No Voice Chat classes are linked yet, so the mod remains safe to load without it.
 */
public final class SimpleVoiceChatCompat {
    private static final boolean PRESENT = ModList.get().isLoaded("voicechat_api")
            || ModList.get().isLoaded("voicechat");

    private SimpleVoiceChatCompat() {}

    public static boolean isPresent() {
        return PRESENT;
    }

    public static void logDetection() {
        if (PRESENT) {
            ProjectNull.LOGGER.info("Simple Voice Chat detected. Voice integration is ready for future features.");
        } else {
            ProjectNull.LOGGER.info("Simple Voice Chat not detected. Optional voice integration remains disabled.");
        }
    }
}
