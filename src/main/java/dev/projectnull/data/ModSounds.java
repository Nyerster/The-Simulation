package dev.projectnull.data;

import dev.projectnull.ProjectNull;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registered custom audio cues supplied for Empty Simulation. */
public final class ModSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, ProjectNull.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SIMULATION_AMBIENT = sound("ambient.simulation_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIMULATION_BREAKDOWN = sound("ambient.simulation_breakdown");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIMULATION_ERROR = sound("ambient.simulation_error");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIMULATION_SHUTDOWN = sound("ambient.simulation_shutdown");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIMULATION_STATIC = sound("ambient.simulation_static");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIMULATION_WARNING = sound("ambient.simulation_warning");

    public static final DeferredHolder<SoundEvent, SoundEvent> INTRO_01 = sound("dialogue.intro_01");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESEARCHER_01 = sound("dialogue.researcher_01");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESEARCHER_02 = sound("dialogue.researcher_02");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESEARCHER_03 = sound("dialogue.researcher_03");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESEARCHER_FINAL = sound("dialogue.researcher_final");
    public static final DeferredHolder<SoundEvent, SoundEvent> SYSTEM_CONNECT = sound("dialogue.system_connect");
    public static final DeferredHolder<SoundEvent, SoundEvent> SYSTEM_ERROR = sound("dialogue.system_error");
    public static final DeferredHolder<SoundEvent, SoundEvent> SYSTEM_FINAL = sound("dialogue.system_final");
    public static final DeferredHolder<SoundEvent, SoundEvent> SYSTEM_UNKNOWN = sound("dialogue.system_unknown");
    public static final DeferredHolder<SoundEvent, SoundEvent> SYSTEM_WARNING = sound("dialogue.system_warning");

    public static final DeferredHolder<SoundEvent, SoundEvent> DISTORTED_APPEAR = sound("entity.distorted_appear");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISTORTED_ATTACK = sound("entity.distorted_attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISTORTED_DISAPPEAR = sound("entity.distorted_disappear");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISTORTED_GLITCH = sound("entity.distorted_glitch");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISTORTED_MOVE = sound("entity.distorted_move");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISTORTED_TELEPORT = sound("entity.distorted_teleport");

    public static final DeferredHolder<SoundEvent, SoundEvent> OBSERVER_APPEAR = sound("entity.observer_appear");
    public static final DeferredHolder<SoundEvent, SoundEvent> OBSERVER_ATTACK = sound("entity.observer_attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> OBSERVER_DISAPPEAR = sound("entity.observer_disappear");
    public static final DeferredHolder<SoundEvent, SoundEvent> OBSERVER_FOOTSTEPS = sound("entity.observer_footsteps");
    public static final DeferredHolder<SoundEvent, SoundEvent> OBSERVER_NEARBY = sound("entity.observer_nearby");
    public static final DeferredHolder<SoundEvent, SoundEvent> OBSERVER_WATCH = sound("entity.observer_watch");

    public static final DeferredHolder<SoundEvent, SoundEvent> STABILIZER_USE = sound("item.stabilizer_use");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(ProjectNull.MOD_ID, name)));
    }

    public static void register(IEventBus modEventBus) {
        SOUNDS.register(modEventBus);
    }
}
