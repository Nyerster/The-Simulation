package dev.projectnull.client;

import dev.projectnull.ProjectNull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Shared analog-research visual identity for the title, pause, and other menu screens.
 */
@EventBusSubscriber(modid = ProjectNull.MOD_ID, value = Dist.CLIENT)
public final class SimulationMenuOverlay {
    private static final int PANEL = 0xD0080B10;
    private static final int PANEL_SOFT = 0x88080B10;
    private static final int ACCENT = 0xFFE0A4A4;
    private static final int TEXT = 0xFFE4E1DC;
    private static final int MUTED = 0xFF9A9A9A;
    private static final Identifier BACKGROUND =
            Identifier.fromNamespaceAndPath(ProjectNull.MOD_ID, "textures/gui/simulation_background.png");

    private SimulationMenuOverlay() {
    }

    /**
     * Replaces the panorama/menu blur on the title and pause screens with the mod's facility artwork.
     * This event runs between background extraction and screen widgets.
     */
    @SubscribeEvent
    public static void renderBackground(ScreenEvent.Render.Background event) {
        if (!(event.getScreen() instanceof TitleScreen) && !(event.getScreen() instanceof PauseScreen)) {
            return;
        }

        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        if (width < 240 || height < 120) return;

        // Draw the complete 480x270 source image once, scaled to the current GUI size.
        // The 12-argument overload separates destination size from source-region size.
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND,
                0, 0, 0.0F, 0.0F, width, height, 480, 270, 480, 270);
        graphics.fill(0, 0, width, height, 0x58040A10);
        graphics.fill(0, height - 96, width, height, 0x7802070C);
        graphics.fill(0, 0, 5, height, 0xB0000000);
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        Minecraft minecraft = Minecraft.getInstance();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        if (width < 240 || height < 120) return;

        if (event.getScreen() instanceof TitleScreen) {
            graphics.fill(0, 0, width, 27, PANEL);
            graphics.fill(0, 27, width, 28, ACCENT);
            graphics.text(minecraft.font, Component.translatable("menu.project_null.title"),
                    12, 8, TEXT, true);
            Component status = Component.literal("PROJECT NULL  //  RESEARCH DIVISION");
            graphics.text(minecraft.font, status,
                    width - minecraft.font.width(status) - 12, 8, MUTED, true);

            graphics.fill(18, height - 63, 180, height - 62, ACCENT);
            graphics.text(minecraft.font, Component.translatable("menu.project_null.title"),
                    18, height - 54, TEXT, true);
            graphics.text(minecraft.font, Component.translatable("menu.project_null.subtitle"),
                    18, height - 39, MUTED, true);
            graphics.text(minecraft.font, Component.literal("BUILD 0.1.0  //  CONNECTION: UNSTABLE"),
                    18, height - 19, 0xFF777D83, false);
        } else if (event.getScreen() instanceof PauseScreen) {
            graphics.fill(0, 0, width, 25, PANEL);
            graphics.fill(0, 25, width, 26, ACCENT);
            graphics.text(minecraft.font, Component.translatable("menu.project_null.title"),
                    12, 7, TEXT, true);
            Component paused = Component.translatable("menu.project_null.paused");
            graphics.text(minecraft.font, paused,
                    width - minecraft.font.width(paused) - 12, 7, MUTED, true);
            graphics.fill(0, height - 20, width, height, PANEL_SOFT);
            graphics.text(minecraft.font, Component.translatable("menu.project_null.footer"),
                    10, height - 13, MUTED, false);
        } else {
            graphics.fill(0, 0, width, 18, PANEL_SOFT);
            graphics.fill(0, 18, width, 19, 0xA0A64A4A);
            graphics.text(minecraft.font, Component.translatable("menu.project_null.title"),
                    8, 5, MUTED, false);
            graphics.text(minecraft.font, Component.translatable("menu.project_null.footer"),
                    8, height - 12, 0x887E858B, false);
        }
    }
}
