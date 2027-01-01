package dev.projectnull.data;

import com.mojang.serialization.Codec;
import dev.projectnull.ProjectNull;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Persistent, server-authoritative player data used by the simulation.
 * The attachment is synchronized to the owning player's client.
 */
public final class ModAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ProjectNull.MOD_ID);

    public static final Supplier<AttachmentType<Float>> SANITY = ATTACHMENTS.register(
            "sanity",
            () -> AttachmentType.builder(() -> 100.0F)
                    .serialize(Codec.FLOAT.fieldOf("sanity"))
                    .sync((holder, toPlayer) -> holder == toPlayer, ByteBufCodecs.FLOAT)
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<Integer>> STABILIZER_TICKS = ATTACHMENTS.register(
            "stabilizer_ticks",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT.fieldOf("stabilizer_ticks"))
                    .sync((holder, toPlayer) -> holder == toPlayer, ByteBufCodecs.VAR_INT)
                    .build()
    );

    public static final Supplier<AttachmentType<Integer>> HEALTH_REBOUND_TICKS = ATTACHMENTS.register(
            "health_rebound_ticks",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT.fieldOf("health_rebound_ticks"))
                    .sync((holder, toPlayer) -> holder == toPlayer, ByteBufCodecs.VAR_INT)
                    .build()
    );

    public static final Supplier<AttachmentType<Boolean>> INTRO_SEEN = ATTACHMENTS.register(
            "intro_seen",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL.fieldOf("intro_seen"))
                    .copyOnDeath()
                    .build()
    );

    private ModAttachments() {
    }

    public static void register(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
    }
}
