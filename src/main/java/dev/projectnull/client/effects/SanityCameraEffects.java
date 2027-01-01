package dev.projectnull.client.effects;

import dev.projectnull.ProjectNull;
import dev.projectnull.data.ModAttachments;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Applies the cosmetic sanity shake to the local player's camera only. */
@EventBusSubscriber(modid = ProjectNull.MOD_ID, value = Dist.CLIENT)
public final class SanityCameraEffects {
    private SanityCameraEffects() {
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        double configuredScale = minecraft.options.screenEffectScale().get();
        float intensity = (float) Math.max(0.0D, Math.min(1.0D, configuredScale));
        if (intensity <= 0.01F) {
            return;
        }

        float sanity = minecraft.player.getData(ModAttachments.SANITY);
        if (!Float.isFinite(sanity)) {
            sanity = 100.0F;
        }

        SanityVisualEffects.Profile profile = SanityVisualEffects.sample(
                sanity,
                minecraft.level.getGameTime(),
                intensity,
                false
        );
        float shake = profile.cameraShake();
        if (shake <= 0.0001F) {
            return;
        }

        double time = minecraft.level.getGameTime() + event.getPartialTick();
        event.setYaw(event.getYaw() + (float) Math.sin(time * 0.73D) * shake * 12.0F);
        event.setPitch(event.getPitch() + (float) Math.cos(time * 0.91D) * shake * 9.0F);
        event.setRoll(event.getRoll() + (float) Math.sin(time * 0.57D) * shake * 10.0F);
    }
}
