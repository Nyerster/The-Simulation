package dev.projectnull.event;

import dev.projectnull.data.ModSounds;
import dev.projectnull.entity.DistortedEntity;
import dev.projectnull.entity.ObserverEntity;
import dev.projectnull.sanity.SanityManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side gameplay hooks for the simulation's mental-state system. */
public final class SanityEvents {
    private static final float ANIMAL_LOSS = 4.5F;
    private static final float TAME_ANIMAL_LOSS = 12.0F;
    private static final float DARKNESS_LOSS = 1.5F;
    private static final float DEEP_CAVE_LOSS = 0.75F;
    private static final float UNSLEPT_NIGHT_LOSS = 1.0F;
    private static final long DARKNESS_INTERVAL = 1_200L;
    private static final float DAMAGE_SANITY_MULTIPLIER = 1.5F;

    // A completed sleep restores sanity once, rather than once per tick.
    private static final long MINIMUM_SLEEP_TICKS = 100L;
    private static final float SLEEP_RECOVERY_OUTSIDE = 10.0F;
    private static final float SLEEP_RECOVERY_INSIDE = 25.0F;
    private static final float FOOD_RECOVERY = 0.5F;
    private static final float TAME_RECOVERY = 12.0F;
    private static final Map<UUID, Long> SLEEP_STARTED_AT = new HashMap<>();
    private static final Map<UUID, Boolean> SLEEP_INDOORS = new HashMap<>();
    private static final Map<UUID, Long> LAST_PHANTOM_SOUND = new HashMap<>();

    private SanityEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SanityEvents::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(SanityEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(SanityEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SanityEvents::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(SanityEvents::onPlayerLogout);
        NeoForge.EVENT_BUS.addListener(SanityEvents::onFoodEaten);
        NeoForge.EVENT_BUS.addListener(SanityEvents::onAnimalTamed);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof DistortedEntity || event.getEntity() instanceof ObserverEntity) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !SimulationState.isActive(player)
                || player.isCreative() || player.isSpectator()) {
            return;
        }
        float damage = event.getAmount();
        if (damage > 0.0F) {
            SanityManager.remove(player, damage * DAMAGE_SANITY_MULTIPLIER);
        }
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer deadPlayer && SimulationState.isActive(deadPlayer)) {
            deadPlayer.level().playSound(null, deadPlayer.blockPosition(), ModSounds.SIMULATION_SHUTDOWN.get(), SoundSource.AMBIENT, 0.9F, 1.0F);
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !SimulationState.isActive(player)) return;
        if (!(event.getEntity() instanceof Animal animal)) return;

        float loss = animal instanceof TamableAnimal tameable && tameable.isTame()
                ? TAME_ANIMAL_LOSS : ANIMAL_LOSS;
        SanityManager.remove(player, loss);
    }

    private static void onFoodEaten(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !SimulationState.isActive(player)) return;
        if (event.getItem().get(DataComponents.FOOD) == null) return;
        SanityManager.add(player, FOOD_RECOVERY);
    }

    private static void onAnimalTamed(AnimalTameEvent event) {
        if (!(event.getTamer() instanceof ServerPlayer player) || !SimulationState.isActive(player)) return;
        SanityManager.add(player, TAME_RECOVERY);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§aРассудок восстановлен: §fвы приручили животное (+12)."));
    }

    private static void broadcastDialogue(ServerPlayer source, SoundEvent sound, float volume, float pitch) {
        for (ServerPlayer listener : source.level().getServer().getPlayerList().getPlayers()) {
            listener.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.AMBIENT,
                    listener.getX(), listener.getY(), listener.getZ(), volume, pitch, listener.getRandom().nextLong()));
        }
    }

    /** Gives every joining player the basic controls and sanity recovery hint. */
    private static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§c[EMPTY SIMULATION] §fИнструкция игрока"));
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§eКак начать: §fвведите §a/simulation start §fв чат. Остановить эксперимент: §a/simulation stop§f."));
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§eВосстановление рассудка: §fспите, ешьте и приручайте животных. Таблетки не восстанавливают рассудок — они временно ослабляют его потерю."));
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§7Чем ниже рассудок, тем опаснее и чаще становятся аномалии."));
    }

    private static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SLEEP_STARTED_AT.remove(player.getUUID());
            SLEEP_INDOORS.remove(player.getUUID());
            LAST_PHANTOM_SOUND.remove(player.getUUID());
            SanityManager.clearTemporaryEffects(player);
        }
    }

    /** Rare, player-local audio hallucinations at low sanity. */
    private static void tickPhantomSound(ServerPlayer player, long gameTime) {
        float sanity = SanityManager.get(player);
        if (sanity > 25.0F) return;
        UUID id = player.getUUID();
        long previous = LAST_PHANTOM_SOUND.getOrDefault(id, Long.MIN_VALUE / 2L);
        long cooldown = sanity <= 10.0F ? 1_200L : 1_800L;
        if (gameTime - previous < cooldown || player.getRandom().nextInt(40) != 0) return;
        LAST_PHANTOM_SOUND.put(id, gameTime);
        SoundEvent sound = switch (player.getRandom().nextInt(4)) {
            case 0 -> ModSounds.SIMULATION_STATIC.get();
            case 1 -> ModSounds.OBSERVER_WATCH.get();
            case 2 -> ModSounds.DISTORTED_GLITCH.get();
            default -> ModSounds.OBSERVER_FOOTSTEPS.get();
        };
        player.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.AMBIENT,
                player.getX() + player.getRandom().nextInt(13) - 6,
                player.getY() + player.getRandom().nextInt(5) - 2,
                player.getZ() + player.getRandom().nextInt(13) - 6,
                0.28F, 0.75F + player.getRandom().nextFloat() * 0.5F, player.getRandom().nextLong()));
    }

    /** Tracks completed sleep and applies darkness/night pressure independently per player. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        SanityManager.tickTemporaryEffects(player);
        if (!SimulationState.isActive(player)) return;
        if (player.isSpectator() || player.isCreative()) return;

        UUID id = player.getUUID();
        long gameTime = player.level().getGameTime();
        if (player.isSleeping()) {
            if (!SLEEP_STARTED_AT.containsKey(id)) {
                SLEEP_STARTED_AT.put(id, gameTime);
                SLEEP_INDOORS.put(id, !player.level().canSeeSky(player.blockPosition()));
            }
        } else {
            Long sleepStarted = SLEEP_STARTED_AT.remove(id);
            if (sleepStarted != null && gameTime - sleepStarted >= MINIMUM_SLEEP_TICKS) {
                boolean indoors = SLEEP_INDOORS.getOrDefault(id, false);
                float recovery = indoors ? SLEEP_RECOVERY_INSIDE : SLEEP_RECOVERY_OUTSIDE;
                SanityManager.add(player, recovery);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§aРассудок восстановлен: §fсон " + (indoors ? "в помещении (+25)." : "под открытым небом (+10).")));
                SLEEP_INDOORS.remove(id);
            }
        }

        tickPhantomSound(player, gameTime);

        if (gameTime < DARKNESS_INTERVAL || gameTime % DARKNESS_INTERVAL != 0L) return;
        int brightness = player.level().getMaxLocalRawBrightness(player.blockPosition());
        float loss = 0.0F;
        if (brightness <= 4) loss += DARKNESS_LOSS;
        if (player.getY() < 0.0D && brightness <= 8) loss += DEEP_CAVE_LOSS;
        boolean night = player.level().isDarkOutside();
        if (!player.isSleeping() && night) loss += UNSLEPT_NIGHT_LOSS;
        if (loss > 0.0F) {
            float before = SanityManager.get(player);
            float after = SanityManager.remove(player, loss);
            if (before > 20.0F && after <= 20.0F) {
                player.level().playSound(null, player.blockPosition(), ModSounds.SIMULATION_BREAKDOWN.get(), SoundSource.AMBIENT, 0.9F, 0.9F);
                broadcastDialogue(player, ModSounds.SYSTEM_WARNING.get(), 0.8F, 1.0F);
            }
            if (before > 5.0F && after <= 5.0F) {
                broadcastDialogue(player, ModSounds.SYSTEM_FINAL.get(), 0.9F, 1.0F);
                broadcastDialogue(player, ModSounds.RESEARCHER_FINAL.get(), 0.9F, 1.0F);
            }
        }
    }
}
