package dev.projectnull;

import com.mojang.logging.LogUtils;
import dev.projectnull.data.ModAttachments;
import dev.projectnull.event.SanityEvents;
import dev.projectnull.event.SimulationCommands;
import dev.projectnull.event.SimulationEventDirector;
import dev.projectnull.data.ModDataComponents;
import dev.projectnull.data.ModSounds;
import dev.projectnull.item.ModItems;
import dev.projectnull.compat.SimpleVoiceChatCompat;
import dev.projectnull.entity.ModEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(ProjectNull.MOD_ID)
public final class ProjectNull {
    public static final String MOD_ID = "project_null";
    public static final String MOD_NAME = "The Simulation";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ProjectNull(IEventBus modEventBus, ModContainer modContainer) {
        ModAttachments.register(modEventBus);
        ModDataComponents.register(modEventBus);
        ModSounds.register(modEventBus);
        ModItems.register(modEventBus);
        ModEntities.register(modEventBus);
        SanityEvents.register();
        SimulationCommands.register();
        SimulationEventDirector.register();
        SimpleVoiceChatCompat.logDetection();

        LOGGER.info("{} initialized. Simulation status: STANDBY.", MOD_NAME);
    }
}
