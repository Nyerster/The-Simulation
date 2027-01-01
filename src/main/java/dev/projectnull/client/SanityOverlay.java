package dev.projectnull.client;

import dev.projectnull.ProjectNull;
import dev.projectnull.client.effects.SanityVisualEffects;
import dev.projectnull.data.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = ProjectNull.MOD_ID, value = Dist.CLIENT)
public final class SanityOverlay {
    private static final Identifier LAYER_ID =
            Identifier.fromNamespaceAndPath(ProjectNull.MOD_ID, "sanity_overlay");
    private static final float DEFAULT_INTENSITY = 0.9F;
    private static final Identifier GRAYSCALE_EFFECT =
            Identifier.fromNamespaceAndPath(ProjectNull.MOD_ID, "grayscale");

    private SanityOverlay() {}

    @SubscribeEvent
    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, SanityOverlay::render);
    }

    private static void render(GuiGraphicsExtractor graphics,
                               net.minecraft.client.DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        syncGrayscaleEffect(minecraft);
        if (minecraft.player == null || minecraft.level == null) return;
        if (minecraft.gui.screen() != null && !(minecraft.gui.screen() instanceof ChatScreen)) return;

        float sanity = minecraft.player.getData(ModAttachments.SANITY);
        long gameTime = minecraft.level.getGameTime();
        double screenEffectScale = minecraft.options.screenEffectScale().get();
        float effectIntensity = DEFAULT_INTENSITY
                * (float) Math.max(0.0D, Math.min(1.0D, screenEffectScale));
        boolean reducedMotion = screenEffectScale <= 0.01D;
        boolean stabilizerGlitch = minecraft.player.hasEffect(MobEffects.NAUSEA);

        SanityVisualEffects.Profile profile = SanityVisualEffects.sample(
                sanity, gameTime, effectIntensity, reducedMotion);

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        if (width <= 0 || height <= 0) return;

        renderSanityMeter(graphics, width, height, sanity);
        renderBonusPanel(graphics, minecraft, width, height);
        renderVignette(graphics, width, height,
                Math.max(profile.vignette(), stabilizerGlitch ? 0.45F * effectIntensity : 0.0F));
        renderChromaticFringe(graphics, width, height, profile.chromaticAberration());
        renderStatic(graphics, width, height, gameTime,
                Math.max(profile.staticNoise(), stabilizerGlitch ? 0.85F * effectIntensity : 0.0F));
        renderFlicker(graphics, width, height,
                Math.max(profile.flicker(), stabilizerGlitch ? 0.72F * effectIntensity : 0.0F));
        if (stabilizerGlitch && effectIntensity > 0.01F) {
            renderSevereGlitch(graphics, width, height, gameTime, effectIntensity);
        }
        if (sanity <= 0.0F && effectIntensity > 0.01F) {
            renderZeroSanityVisions(graphics, width, height, gameTime, effectIntensity);
        }
    }

    /**
     * Applies a real world post-processing pass once sanity becomes critical.
     * The post effect runs before the HUD, so the sanity meter remains readable.
     */
    private static void syncGrayscaleEffect(Minecraft minecraft) {
        boolean hasWorld = minecraft.player != null && minecraft.level != null;
        boolean shouldBeGrayscale = hasWorld
                && (minecraft.gui.screen() == null || minecraft.gui.screen() instanceof ChatScreen)
                && Float.isFinite(minecraft.player.getData(ModAttachments.SANITY))
                && (minecraft.player.getData(ModAttachments.SANITY) <= 35.0F
                    || minecraft.player.hasEffect(MobEffects.NAUSEA))
                && minecraft.options.screenEffectScale().get() > 0.01D;

        Identifier activeEffect = minecraft.gameRenderer.currentPostEffect();
        if (shouldBeGrayscale) {
            if (activeEffect == null || GRAYSCALE_EFFECT.equals(activeEffect)) {
                if (!GRAYSCALE_EFFECT.equals(activeEffect)) {
                    minecraft.gameRenderer.setPostEffect(GRAYSCALE_EFFECT);
                }
            }
        } else if (GRAYSCALE_EFFECT.equals(activeEffect)) {
            minecraft.gameRenderer.clearPostEffect();
        }
    }

    private static void renderSanityMeter(GuiGraphicsExtractor graphics,
                                          int width, int height, float sanity) {
        float value = Float.isFinite(sanity) ? Math.max(0.0F, Math.min(100.0F, sanity)) : 100.0F;
        int segmentWidth = 24, segmentGap = 2, meterHeight = 6;
        int meterWidth = segmentWidth * 4 + segmentGap * 3;
        int x = (width - meterWidth) / 2, y = height - 58;
        graphics.fill(x - 2, y - 2, x + meterWidth + 2, y + meterHeight + 2, argb(185, 8, 9, 12));
        int[] colors = {argb(245, 215, 65, 65), argb(245, 235, 190, 55),
                argb(245, 155, 235, 65), argb(245, 55, 190, 105)};
        for (int i = 0; i < 4; i++) {
            int sx = x + i * (segmentWidth + segmentGap);
            graphics.fill(sx, y, sx + segmentWidth, y + meterHeight, argb(190, 35, 37, 42));
            float segmentFill = Math.max(0.0F, Math.min(1.0F, (value - i * 25.0F) / 25.0F));
            int filled = Math.round(segmentWidth * segmentFill);
            if (filled > 0) graphics.fill(sx, y, sx + filled, y + meterHeight, colors[i]);
        }
    }

    /** Shows active gameplay bonuses and temporary tablet effects without using the action bar. */
    private static void renderBonusPanel(GuiGraphicsExtractor graphics, Minecraft minecraft,
                                         int width, int height) {
        var player = minecraft.player;
        boolean petBonus = !minecraft.level.getEntitiesOfClass(TamableAnimal.class,
                player.getBoundingBox().inflate(12.0D),
                animal -> animal.isTame() && animal.getOwner() == player).isEmpty();
        int stabilizerTicks = player.getData(ModAttachments.STABILIZER_TICKS);
        int reboundTicks = player.getData(ModAttachments.HEALTH_REBOUND_TICKS);

        Component title = Component.translatable("hud.project_null.bonuses");
        Component petText = Component.translatable("hud.project_null.pet");
        Component stabilizerText = Component.translatable(
                "hud.project_null.stabilizer", secondsLeft(stabilizerTicks));
        Component reboundText = Component.translatable(
                "hud.project_null.rebound", secondsLeft(reboundTicks));
        Component emptyText = Component.translatable("hud.project_null.none");

        int rows = (petBonus ? 1 : 0) + (stabilizerTicks > 0 ? 1 : 0)
                + (reboundTicks > 0 ? 1 : 0);
        int contentWidth = minecraft.font.width(title);
        if (petBonus) contentWidth = Math.max(contentWidth, minecraft.font.width(petText));
        if (stabilizerTicks > 0) contentWidth = Math.max(contentWidth, minecraft.font.width(stabilizerText));
        if (reboundTicks > 0) contentWidth = Math.max(contentWidth, minecraft.font.width(reboundText));
        if (rows == 0) contentWidth = Math.max(contentWidth, minecraft.font.width(emptyText));

        int horizontalPadding = 14;
        int panelWidth = Math.min(Math.max(48, contentWidth + horizontalPadding),
                Math.max(48, width - 16));
        int panelHeight = 17 + Math.max(1, rows) * 11;
        int x = width - panelWidth - 8;
        int y = Math.max(8, height - 58 - panelHeight - 8);

        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xC9080B10);
        graphics.fill(x + panelWidth - 2, y, x + panelWidth, y + panelHeight, 0xFFE0A4A4);
        graphics.text(minecraft.font, title, x + 7, y + 5, 0xFFE4E1DC, true);

        int lineY = y + 17;
        if (petBonus) {
            graphics.text(minecraft.font, petText, x + 7, lineY, 0xFF9FE0A4, false);
            lineY += 11;
        }
        if (stabilizerTicks > 0) {
            graphics.text(minecraft.font, stabilizerText, x + 7, lineY, 0xFF9ED7E8, false);
            lineY += 11;
        }
        if (reboundTicks > 0) {
            graphics.text(minecraft.font, reboundText, x + 7, lineY, 0xFFE8C78D, false);
            lineY += 11;
        }
        if (rows == 0) {
            graphics.text(minecraft.font, emptyText, x + 7, lineY, 0xFF92969C, false);
        }
    }

    private static int secondsLeft(int ticks) {
        return Math.max(0, (ticks + 19) / 20);
    }

    private static void renderVignette(GuiGraphicsExtractor graphics, int width, int height, float intensity) {
        if (intensity <= 0.001F) return;
        int bandWidth = Math.max(3, width / 24), bandHeight = Math.max(3, height / 20);
        for (int band = 0; band < 5; band++) {
            float falloff = (5 - band) / 5.0F;
            int alpha = Math.min(120, Math.round(intensity * falloff * 120.0F));
            if (alpha <= 0) continue;
            int color = argb(alpha, 3, 4, 8);
            int insetX = band * bandWidth, insetY = band * bandHeight;
            graphics.fill(insetX, 0, insetX + bandWidth, height, color);
            graphics.fill(width - insetX - bandWidth, 0, width - insetX, height, color);
            graphics.fill(0, insetY, width, insetY + bandHeight, color);
            graphics.fill(0, height - insetY - bandHeight, width, height - insetY, color);
        }
    }

    private static void renderChromaticFringe(GuiGraphicsExtractor graphics, int width, int height,
                                              float intensity) {
        if (intensity <= 0.001F) return;
        int band = Math.max(1, Math.round(width * intensity * 0.05F));
        int alpha = Math.min(28, Math.round(intensity * 230.0F));
        graphics.fill(0, 0, band, height, argb(alpha, 190, 35, 55));
        graphics.fill(width - band, 0, width, height, argb(alpha, 35, 95, 205));
    }

    private static void renderStatic(GuiGraphicsExtractor graphics, int width, int height,
                                     long gameTime, float intensity) {
        if (intensity <= 0.005F) return;
        int alpha = Math.min(78, Math.round(intensity * 78.0F));
        int color = argb(alpha, 190, 205, 215);
        long frameSeed = gameTime / 2L;
        int lineCount = 3 + Math.round(intensity * 18.0F);
        for (int i = 0; i < lineCount; i++) {
            long mixed = mix(frameSeed + i * 0x9E3779B97F4A7C15L);
            int y = (int) Math.floorMod(mixed, Math.max(1, height));
            int x = (int) Math.floorMod(mix(mixed), Math.max(1, width));
            int lineWidth = Math.max(5, width / (intensity > 0.5F ? 5 : 8));
            graphics.fill(x, y, Math.min(width, x + lineWidth), Math.min(height, y + 1), color);
        }
        if (intensity > 0.45F) {
            int bandY = (int) Math.floorMod(mix(frameSeed * 17L), Math.max(1, height));
            graphics.fill(0, bandY, width, Math.min(height, bandY + 2), argb(55, 190, 205, 220));
        }
    }

    private static void renderFlicker(GuiGraphicsExtractor graphics, int width, int height, float intensity) {
        if (intensity <= 0.001F) return;
        int alpha = Math.min(42, Math.round(intensity * 42.0F));
        graphics.fill(0, 0, width, height, argb(alpha, 8, 10, 14));
    }

    /**
     * Short, varied hallucination flashes at zero sanity. These are local-only
     * screen overlays: they never create fake entities or alter server state.
     */
    private static void renderZeroSanityVisions(GuiGraphicsExtractor graphics,
                                                int width, int height,
                                                long gameTime, float intensity) {
        long cycle = Math.floorMod(gameTime, 240L);
        long seed = mix(gameTime / 2L);
        int alpha = Math.round(220.0F * intensity);

        // A tall figure briefly appears at the edge of the player's vision.
        if (cycle < 14L || (cycle >= 78L && cycle < 91L)) {
            boolean rightSide = cycle >= 78L;
            int figureWidth = Math.max(24, width / 13);
            int x = rightSide ? width - figureWidth - width / 18 : width / 18;
            int jitter = (int) Math.floorMod(seed, 5L) - 2;
            renderShadowFigure(graphics, width, height, x + jitter,
                    Math.max(1, height / 240), alpha);
        }

        // A sudden, almost total blackout with only a pair of eyes remaining.
        if (cycle >= 116L && cycle < 122L) {
            graphics.fill(0, 0, width, height, argb(Math.round(238.0F * intensity), 0, 0, 0));
            int eyeY = height / 2 - Math.max(2, height / 100);
            int eyeGap = Math.max(8, width / 70);
            int eyeSize = Math.max(2, width / 240);
            int eyeX = width / 2;
            int eyeColor = argb(Math.round(235.0F * intensity), 220, 220, 215);
            graphics.fill(eyeX - eyeGap - eyeSize, eyeY, eyeX - eyeGap + eyeSize, eyeY + eyeSize, eyeColor);
            graphics.fill(eyeX + eyeGap - eyeSize, eyeY, eyeX + eyeGap + eyeSize, eyeY + eyeSize, eyeColor);
        }

        // A second, closer silhouette flashes in the center with horizontal tearing.
        if (cycle >= 174L && cycle < 190L) {
            int figureWidth = Math.max(42, width / 7);
            int x = (width - figureWidth) / 2 + (int) Math.floorMod(seed, 9L) - 4;
            renderShadowFigure(graphics, width, height, x,
                    Math.max(2, height / 150), Math.round(245.0F * intensity));
            for (int i = 0; i < 7; i++) {
                long lineSeed = mix(seed + i * 31L);
                int y = (int) Math.floorMod(lineSeed, Math.max(1, height));
                int lineX = (int) Math.floorMod(mix(lineSeed), Math.max(1, width));
                int lineWidth = Math.max(12, width / 3);
                graphics.fill(lineX, y, Math.min(width, lineX + lineWidth), y + 2,
                        argb(Math.round(105.0F * intensity), 205, 205, 205));
            }
        }

        // A face-like apparition abruptly fills the center of the screen.
        if (cycle >= 48L && cycle < 61L) {
            int faceWidth = Math.max(70, width / 4);
            int faceHeight = Math.max(90, height / 2);
            int left = (width - faceWidth) / 2 + (int) Math.floorMod(seed, 13L) - 6;
            int topFace = (height - faceHeight) / 2;
            int dark = argb(Math.round(235.0F * intensity), 0, 0, 2);
            graphics.fill(left, topFace, left + faceWidth, topFace + faceHeight, dark);
            int eyeY = topFace + faceHeight / 3;
            int eyeGap = faceWidth / 5;
            int eyeW = Math.max(5, faceWidth / 14);
            graphics.fill(width / 2 - eyeGap - eyeW, eyeY, width / 2 - eyeGap + eyeW, eyeY + eyeW, argb(245, 230, 230, 225));
            graphics.fill(width / 2 + eyeGap - eyeW, eyeY, width / 2 + eyeGap + eyeW, eyeY + eyeW, argb(245, 230, 230, 225));
            graphics.fill(width / 2 - faceWidth / 8, topFace + faceHeight * 2 / 3,
                    width / 2 + faceWidth / 8, topFace + faceHeight * 2 / 3 + Math.max(4, faceHeight / 18),
                    argb(230, 105, 0, 8));
        }

        // Rapid screen tearing and a bright negative-like flash.
        if (cycle >= 204L && cycle < 216L) {
            if ((cycle & 1L) == 0L) {
                graphics.fill(0, 0, width, height, argb(Math.round(110.0F * intensity), 225, 225, 225));
            }
            for (int i = 0; i < 12; i++) {
                long lineSeed = mix(seed + i * 0x9E3779B97F4A7C15L);
                int y = (int) Math.floorMod(lineSeed, Math.max(1, height));
                int x = (int) Math.floorMod(mix(lineSeed), Math.max(1, width));
                int lineWidth = Math.max(18, width / 2);
                graphics.fill(x, y, Math.min(width, x + lineWidth), Math.min(height, y + 3),
                        argb(Math.round(175.0F * intensity), 0, 0, 0));
            }
        }

        // Brief, uneven dark pulses interrupt the normal view between apparitions.
        if (cycle >= 32L && cycle < 36L || cycle >= 150L && cycle < 153L) {
            graphics.fill(0, 0, width, height, argb(Math.round(95.0F * intensity), 0, 0, 0));
        }
    }

    /** Dense, high-contrast interference immediately after stabilizer use. */
    private static void renderSevereGlitch(GuiGraphicsExtractor graphics, int width, int height,
                                            long gameTime, float intensity) {
        long frame = gameTime * 7L;
        int alpha = Math.round(115.0F * intensity);
        // Dense scanlines and several independently shifting tear bands.
        for (int i = 0; i < 34; i++) {
            long seed = mix(frame + i * 0x9E3779B97F4A7C15L);
            int y = (int) Math.floorMod(seed, Math.max(1, height));
            int x = (int) Math.floorMod(mix(seed), Math.max(1, width));
            int lineWidth = Math.max(8, width / (i % 3 == 0 ? 2 : 5));
            int lineHeight = i % 7 == 0 ? 4 : 1;
            graphics.fill(x, y, Math.min(width, x + lineWidth), Math.min(height, y + lineHeight),
                    argb(alpha, i % 2 == 0 ? 225 : 35, 225, 235));
        }
        for (int band = 0; band < 4; band++) {
            long seed = mix(frame + band * 97L);
            int y = (int) Math.floorMod(seed, Math.max(1, height));
            int bandHeight = Math.max(3, height / 36);
            int shift = (int) Math.floorMod(mix(seed), Math.max(1, width / 3));
            graphics.fill(0, y, width, Math.min(height, y + bandHeight),
                    argb(Math.round(95.0F * intensity), 0, 0, 0));
            graphics.fill(shift, y, Math.min(width, shift + width * 2 / 3),
                    Math.min(height, y + Math.max(1, bandHeight / 2)),
                    argb(Math.round(145.0F * intensity), 220, 225, 230));
        }
        // Irregular full-screen pulses make the medicine effect unmistakable.
        if (Math.floorMod(gameTime, 9L) < 2L) {
            graphics.fill(0, 0, width, height, argb(Math.round(48.0F * intensity), 225, 230, 235));
        }
    }

    private static void renderShadowFigure(GuiGraphicsExtractor graphics,
                                           int screenWidth, int screenHeight,
                                           int x, int scale, int alpha) {
        int unit = Math.max(1, scale);
        int center = x + Math.max(12, screenWidth / 26);
        int headWidth = Math.max(12, screenWidth / 48);
        int headHeight = Math.max(15, screenHeight / 15);
        int top = screenHeight / 5;
        int shadow = argb(Math.min(245, alpha), 1, 2, 5);
        int eye = argb(Math.min(235, alpha), 190, 195, 205);

        graphics.fill(center - headWidth / 2, top,
                center + headWidth / 2, top + headHeight, shadow);
        int shoulderY = top + headHeight - 2 * unit;
        int bodyWidth = Math.max(headWidth + 8 * unit, screenWidth / 30);
        int bodyBottom = Math.min(screenHeight - screenHeight / 12,
                shoulderY + screenHeight / 3);
        graphics.fill(center - bodyWidth / 2, shoulderY,
                center + bodyWidth / 2, bodyBottom, shadow);
        graphics.fill(center - bodyWidth / 2 - 5 * unit, shoulderY + 2 * unit,
                center - bodyWidth / 2 + 2 * unit, bodyBottom - screenHeight / 10, shadow);
        graphics.fill(center + bodyWidth / 2 - 2 * unit, shoulderY + 2 * unit,
                center + bodyWidth / 2 + 5 * unit, bodyBottom - screenHeight / 10, shadow);
        graphics.fill(center - bodyWidth / 3, bodyBottom - 2 * unit,
                center - bodyWidth / 8, screenHeight - screenHeight / 20, shadow);
        graphics.fill(center + bodyWidth / 8, bodyBottom - 2 * unit,
                center + bodyWidth / 3, screenHeight - screenHeight / 20, shadow);

        if (alpha > 90) {
            int eyeY = top + headHeight / 2;
            int eyeX = Math.max(2, headWidth / 5);
            graphics.fill(center - eyeX - unit, eyeY, center - eyeX + unit, eyeY + unit, eye);
            graphics.fill(center + eyeX - unit, eyeY, center + eyeX + unit, eyeY + unit, eye);
        }
    }

    private static int argb(int alpha, int red, int green, int blue) {
        return (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | (blue & 0xFF);
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
