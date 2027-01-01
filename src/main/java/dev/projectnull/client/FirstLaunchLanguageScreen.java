package dev.projectnull.client;

import dev.projectnull.ProjectNull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** First-run language selection for The Simulation. */
@EventBusSubscriber(modid = ProjectNull.MOD_ID, value = Dist.CLIENT)
public final class FirstLaunchLanguageScreen extends Screen {
    private static final Path SETTINGS_FILE =
            FMLPaths.CONFIGDIR.get().resolve("project_null-client.properties");
    private static final int PANEL = 0xE0080B10;
    private static final int ACCENT = 0xFFE0A4A4;
    private static final int TEXT = 0xFFE4E1DC;
    private final Screen parent;

    public FirstLaunchLanguageScreen(Screen parent) {
        super(Component.translatable("menu.project_null.language.title"));
        this.parent = parent;
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof TitleScreen && !hasChosenLanguage()) {
            event.setNewScreen(new FirstLaunchLanguageScreen(event.getNewScreen()));
        }
    }

    private static boolean hasChosenLanguage() {
        Properties properties = loadSettings();
        return Boolean.parseBoolean(properties.getProperty("language_selected", "false"));
    }

    private static Properties loadSettings() {
        Properties properties = new Properties();
        if (Files.isRegularFile(SETTINGS_FILE)) {
            try (InputStream input = Files.newInputStream(SETTINGS_FILE)) {
                properties.load(input);
            } catch (IOException exception) {
                ProjectNull.LOGGER.warn("Could not read client settings.", exception);
            }
        }
        return properties;
    }

    private static void saveLanguageChoice() {
        Properties properties = loadSettings();
        properties.setProperty("language_selected", "true");
        try {
            Files.createDirectories(SETTINGS_FILE.getParent());
            try (OutputStream output = Files.newOutputStream(SETTINGS_FILE)) {
                properties.store(output, "The Simulation client settings");
            }
        } catch (IOException exception) {
            ProjectNull.LOGGER.error("Could not save first-launch language selection.", exception);
        }
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(220, this.width / 2 - 24);
        int gap = 14;
        int totalWidth = buttonWidth * 2 + gap;
        int left = (this.width - totalWidth) / 2;
        int top = this.height / 2 + 12;

        this.addRenderableWidget(Button.builder(Component.literal("РУССКИЙ"),
                button -> selectLanguage("ru_ru"))
                .bounds(left, top, buttonWidth, 30).build());
        this.addRenderableWidget(Button.builder(Component.literal("ENGLISH"),
                button -> selectLanguage("en_us"))
                .bounds(left + buttonWidth + gap, top, buttonWidth, 30).build());
    }

    private void selectLanguage(String languageCode) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.options.languageCode = languageCode;
        minecraft.options.save();
        minecraft.getLanguageManager().setSelected(languageCode);
        saveLanguageChoice();
        minecraft.reloadResourcePacks().thenRun(() ->
                minecraft.execute(() -> minecraft.gui.setScreen(parent)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        graphics.fill(0, 0, width, height, 0xE804080D);
        graphics.fill(width / 2 - 190, height / 2 - 66,
                width / 2 + 190, height / 2 + 70, PANEL);
        graphics.fill(width / 2 - 190, height / 2 - 66,
                width / 2 + 190, height / 2 - 64, ACCENT);
        graphics.fill(width / 2 - 190, height / 2 + 69,
                width / 2 + 190, height / 2 + 70, ACCENT);

        Component title = Component.translatable("menu.project_null.language.title");
        Component subtitle = Component.translatable("menu.project_null.language.subtitle");
        graphics.text(this.font, title, (width - this.font.width(title)) / 2,
                height / 2 - 43, TEXT, true);
        graphics.text(this.font, subtitle, (width - this.font.width(subtitle)) / 2,
                height / 2 - 22, 0xFF9A9A9A, false);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
