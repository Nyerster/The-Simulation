package dev.projectnull.sanity;

import dev.projectnull.data.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative access to a player's simulation sanity.
 * Stabilizer protection is temporary and never changes the stored sanity value.
 */
public final class SanityManager {
    public static final float MIN_SANITY = 0.0F;
    public static final float MAX_SANITY = 100.0F;
    private static final long STABILIZER_DURATION_TICKS = 20L * 150L;
    private static final float STABILIZER_LOSS_MULTIPLIER = 0.25F;
    private static final float PET_LOSS_MULTIPLIER = 0.90F;
    private static final Map<UUID, Long> STABILIZED_UNTIL = new ConcurrentHashMap<>();
    private static final long HEALTH_REBOUND_TICKS = 20L * 30L;
    private static final Map<UUID, Long> PENDING_STABILIZER_AT = new ConcurrentHashMap<>();
    private static final long STABILIZER_ANIMATION_TICKS = 20L * 3L + 8L;
    private static final Map<UUID, Long> HEALTH_REBOUND_UNTIL = new ConcurrentHashMap<>();

    private SanityManager() {
    }

    public static float get(ServerPlayer player) {
        return clamp(player.getData(ModAttachments.SANITY));
    }

    public static float set(ServerPlayer player, float value) {
        float normalized = clamp(value);
        player.setData(ModAttachments.SANITY, normalized);
        return normalized;
    }

    public static float add(ServerPlayer player, float amount) {
        return set(player, get(player) + amount);
    }

    /** Reduces incoming sanity loss while the stabilizer's temporary effect is active. */
    public static float remove(ServerPlayer player, float amount) {
        float safeAmount = Math.max(0.0F, amount);
        Long until = STABILIZED_UNTIL.get(player.getUUID());
        if (until != null) {
            if (player.level().getGameTime() < until) {
                safeAmount *= STABILIZER_LOSS_MULTIPLIER;
            } else {
                STABILIZED_UNTIL.remove(player.getUUID());
            }
        }
        if (hasNearbyPet(player)) safeAmount *= PET_LOSS_MULTIPLIER;
        return add(player, -safeAmount * 1.5F);
    }

    /** Schedules the stabilizer effects for the end of its 3.4-second use animation. */
    public static void scheduleStabilizerActivation(ServerPlayer player) {
        PENDING_STABILIZER_AT.put(player.getUUID(),
                player.level().getGameTime() + STABILIZER_ANIMATION_TICKS);
    }

    /** Activates temporary sanity protection and the temporary health effect. */
    private static void activateStabilizer(ServerPlayer player) {
        long now = player.level().getGameTime();
        STABILIZED_UNTIL.put(player.getUUID(), now + STABILIZER_DURATION_TICKS);
        HEALTH_REBOUND_UNTIL.put(player.getUUID(), now + HEALTH_REBOUND_TICKS);
        player.setHealth(player.getMaxHealth());
        player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0, false, false, false));
        syncTemporaryEffectAttachments(player, now);
    }

    /** Updates temporary effects and synchronizes their remaining time to the player's HUD. */
    public static void tickTemporaryEffects(ServerPlayer player) {
        UUID id = player.getUUID();
        long now = player.level().getGameTime();
        Long activationAt = PENDING_STABILIZER_AT.get(id);
        if (activationAt != null && now >= activationAt) {
            PENDING_STABILIZER_AT.remove(id);
            if (player.isAlive()) activateStabilizer(player);
        }
        Long healthUntil = HEALTH_REBOUND_UNTIL.get(id);
        if (healthUntil != null && now >= healthUntil) {
            HEALTH_REBOUND_UNTIL.remove(id);
            healthUntil = null;
            if (player.isAlive()) player.setHealth(Math.min(1.0F, player.getMaxHealth()));
            player.sendSystemMessage(Component.literal("§cЭффект таблеток закончился. Здоровье резко ослабло."));
        }

        Long sanityUntil = STABILIZED_UNTIL.get(id);
        if (sanityUntil != null && now >= sanityUntil) {
            STABILIZED_UNTIL.remove(id);
            sanityUntil = null;
            player.sendSystemMessage(Component.literal("§cЗащита рассудка от таблеток закончилась."));
        }
        syncTemporaryEffectAttachments(player, now);
    }

    private static void syncTemporaryEffectAttachments(ServerPlayer player, long now) {
        Long sanityUntil = STABILIZED_UNTIL.get(player.getUUID());
        Long healthUntil = HEALTH_REBOUND_UNTIL.get(player.getUUID());
        int sanityTicks = sanityUntil == null ? 0 : (int) Math.max(0L, Math.min(Integer.MAX_VALUE, sanityUntil - now));
        int healthTicks = healthUntil == null ? 0 : (int) Math.max(0L, Math.min(Integer.MAX_VALUE, healthUntil - now));
        if (player.getData(ModAttachments.STABILIZER_TICKS) != sanityTicks) {
            player.setData(ModAttachments.STABILIZER_TICKS, sanityTicks);
        }
        if (player.getData(ModAttachments.HEALTH_REBOUND_TICKS) != healthTicks) {
            player.setData(ModAttachments.HEALTH_REBOUND_TICKS, healthTicks);
        }
    }

    private static long secondsLeft(long ticks) {
        return Math.max(0L, (ticks + 19L) / 20L);
    }

    private static boolean hasNearbyPet(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(net.minecraft.world.entity.TamableAnimal.class,
                player.getBoundingBox().inflate(12.0D),
                animal -> animal.isTame() && animal.getOwner() == player).isEmpty();
    }

    public static boolean isStabilized(ServerPlayer player) {
        Long until = STABILIZED_UNTIL.get(player.getUUID());
        return until != null && player.level().getGameTime() < until;
    }

    public static void clearTemporaryEffects(ServerPlayer player) {
        STABILIZED_UNTIL.remove(player.getUUID());
        HEALTH_REBOUND_UNTIL.remove(player.getUUID());
        PENDING_STABILIZER_AT.remove(player.getUUID());
        player.setData(ModAttachments.STABILIZER_TICKS, 0);
        player.setData(ModAttachments.HEALTH_REBOUND_TICKS, 0);
    }

    public static float clamp(float value) {
        if (!Float.isFinite(value)) {
            return MAX_SANITY;
        }
        return Math.max(MIN_SANITY, Math.min(MAX_SANITY, value));
    }

    public static boolean isCritical(ServerPlayer player) {
        return get(player) <= 20.0F;
    }

    public static boolean isUnstable(ServerPlayer player) {
        return get(player) <= 50.0F;
    }
}
