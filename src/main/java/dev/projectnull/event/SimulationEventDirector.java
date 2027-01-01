package dev.projectnull.event;

import dev.projectnull.ProjectNull;
import dev.projectnull.event.SimulationState;
import dev.projectnull.sanity.SanityManager;
import dev.projectnull.entity.DistortedEntity;
import dev.projectnull.entity.ModEntities;
import dev.projectnull.entity.ObserverEntity;
import dev.projectnull.data.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.Difficulty;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative director for occasional survival anomalies. */
public final class SimulationEventDirector {
    private static final long FIRST_EVENT_DELAY = 2_400L; // 2 minutes of quiet at the start
    private static final long MIN_EVENT_GAP = 3_600L; // at least 3 minutes between regular events
    private static final long FIRST_ENTITY_DELAY = 4_800L; // guarantee a first creature by around minute four
    private static final long ENTITY_RETRY_INTERVAL = 400L; // retry every 20 seconds until a creature can spawn
    private static long lastEntityAttemptAt = 0L;
    private static boolean firstEntitySpawned = false;
    private static final int ROLL_INTERVAL = 20;
    private static final int EVENT_CHANCE = 600;
    private static long lastEventAt = 0L;
    private static final long ZERO_SANITY_VISION_INTERVAL = 300L;
    private static final Map<UUID, Long> lastZeroSanityVision = new HashMap<>();

    private SimulationEventDirector() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SimulationEventDirector::onServerTick);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!SimulationState.isActive(server)) return;
        long gameTime = server.overworld().getGameTime();
        if (lastEventAt > gameTime) lastEventAt = 0L;

        if (gameTime % ROLL_INTERVAL != 0L) return;
        long elapsed = gameTime - SimulationState.startedAt(server);
        if (elapsed <= ROLL_INTERVAL) {
            lastEventAt = 0L;
            lastEntityAttemptAt = 0L;
            firstEntitySpawned = false;
            lastZeroSanityVision.clear();
        }
        List<ServerPlayer> players = server.getPlayerList().getPlayers().stream()
                .filter(player -> !player.isSpectator() && !player.isCreative())
                .toList();
        if (players.isEmpty()) return;

        // No scare effects during the opening two minutes, including zero-sanity visions.
        if (elapsed < FIRST_EVENT_DELAY) return;

        // At zero sanity, deliver a real 3D apparition independently of the
        // normal random anomaly roll and its global cooldown.
        for (ServerPlayer player : players) {
            if (SanityManager.get(player) > 0.0F) continue;
            long previous = lastZeroSanityVision.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2L);
            if (gameTime - previous < ZERO_SANITY_VISION_INTERVAL) continue;
            int apparition = player.getRandom().nextBoolean() ? 1 : 4;
            spawnEntityAnomaly(player, apparition);
            lastZeroSanityVision.put(player.getUUID(), gameTime);
        }

        // Ensure the first actual creature appears even if random anomaly rolls are unlucky.
        if (!firstEntitySpawned && elapsed >= FIRST_ENTITY_DELAY
                && (lastEntityAttemptAt == 0L || gameTime - lastEntityAttemptAt >= ENTITY_RETRY_INTERVAL)) {
            ServerPlayer creatureTarget = players.get(server.overworld().getRandom().nextInt(players.size()));
            lastEntityAttemptAt = gameTime;
            firstEntitySpawned = spawnEntityAnomaly(creatureTarget, server.overworld().getRandom().nextBoolean() ? 1 : 4);
        }

        ServerPlayer target = players.get(server.overworld().getRandom().nextInt(players.size()));
        float sanity = SanityManager.get(target);
        int eventChance = sanity <= 10.0F ? 240 : sanity <= 25.0F ? 300
                : sanity <= 50.0F ? 420 : sanity <= 75.0F ? 540 : 660;
        long eventGap = sanity <= 10.0F ? 1_800L : sanity <= 25.0F ? 2_400L
                : sanity <= 50.0F ? 3_000L : MIN_EVENT_GAP;
        if (lastEventAt != 0L && gameTime - lastEventAt < eventGap) return;
        if (server.overworld().getRandom().nextInt(eventChance) != 0) return;

        int[] anomalyPool = sanity <= 10.0F ? new int[]{1, 2, 3, 4, 1, 4, 5, 7, 8, 9, 10}
                : sanity <= 25.0F ? new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10}
                : sanity <= 50.0F ? new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10}
                : new int[]{0, 2, 5, 6, 8, 9, 10};
        int anomaly = anomalyPool[server.overworld().getRandom().nextInt(anomalyPool.length)];
        // Shared anomaly notices are broadcast; personal screen effects remain on the selected player.
        server.getPlayerList().broadcastSystemMessage(
                Component.translatable("event.project_null.anomaly." + anomaly), false);
        showVisualAnomaly(target, anomaly);
        SoundEvent cue = switch (anomaly) {
            case 0 -> ModSounds.SIMULATION_STATIC.get();
            case 1 -> ModSounds.OBSERVER_NEARBY.get();
            case 2 -> ModSounds.SIMULATION_ERROR.get();
            case 3 -> ModSounds.SIMULATION_WARNING.get();
            case 4 -> ModSounds.SIMULATION_BREAKDOWN.get();
            case 5 -> ModSounds.SYSTEM_UNKNOWN.get();
            case 6 -> ModSounds.OBSERVER_FOOTSTEPS.get();
            case 7 -> ModSounds.OBSERVER_NEARBY.get();
            case 9 -> ModSounds.OBSERVER_APPEAR.get();
            case 10 -> ModSounds.DISTORTED_GLITCH.get();
            default -> ModSounds.SIMULATION_STATIC.get();
        };
        target.level().playSound(null, target.blockPosition(), cue, SoundSource.AMBIENT, 0.8F, 1.0F);
        if (anomaly >= 2 && anomaly <= 4 && target.getRandom().nextInt(3) == 0) {
            SoundEvent voice = switch (anomaly) {
                case 2 -> ModSounds.RESEARCHER_01.get();
                case 3 -> ModSounds.RESEARCHER_02.get();
                default -> ModSounds.RESEARCHER_03.get();
            };
            broadcastDialogue(server, voice, 0.85F, 1.0F);
        }
        if (anomaly == 7) spawnObserverBehind(target);
        else if (anomaly == 9) spawnPhantomPlayer(target);
        else if (anomaly == 10) spawnDoppelganger(target);
        else spawnEntityAnomaly(target, anomaly);
        if (anomaly == 8) target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, 160));
        if (anomaly <= 4) SanityManager.remove(target, anomaly == 4 ? 6.0F : 2.25F);
        lastEventAt = gameTime;
        ProjectNull.LOGGER.debug("A simulation anomaly was delivered to {}.", target.getScoreboardName());
    }


    /** Runs the explicitly selected anomaly immediately for command-driven testing. */
    public static boolean runTestEvent(ServerPlayer target, int anomaly) {
        MinecraftServer server = target.level().getServer();
        if (server == null || !SimulationState.isActive(server)
                || anomaly < 0 || anomaly > 10) {
            return false;
        }

        server.getPlayerList().broadcastSystemMessage(
                Component.translatable("event.project_null.anomaly." + anomaly), false);
        showVisualAnomaly(target, anomaly);
        SoundEvent cue = switch (anomaly) {
            case 0 -> ModSounds.SIMULATION_STATIC.get();
            case 1 -> ModSounds.OBSERVER_NEARBY.get();
            case 2 -> ModSounds.SIMULATION_ERROR.get();
            case 3 -> ModSounds.SIMULATION_WARNING.get();
            case 4 -> ModSounds.SIMULATION_BREAKDOWN.get();
            case 5 -> ModSounds.RESEARCHER_01.get();
            case 6 -> ModSounds.OBSERVER_FOOTSTEPS.get();
            case 7 -> ModSounds.OBSERVER_NEARBY.get();
            case 9 -> ModSounds.OBSERVER_APPEAR.get();
            case 10 -> ModSounds.DISTORTED_GLITCH.get();
            default -> ModSounds.SIMULATION_STATIC.get();
        };
        target.level().playSound(null, target.blockPosition(), cue, SoundSource.AMBIENT, 0.8F, 1.0F);
        if (anomaly == 5) {
            broadcastDialogue(server, ModSounds.RESEARCHER_01.get(), 0.85F, 1.0F);
        }
        if (anomaly == 7) spawnObserverBehind(target);
        else if (anomaly == 9) spawnPhantomPlayer(target);
        else if (anomaly == 10) spawnDoppelganger(target);
        else spawnEntityAnomaly(target, anomaly);
        if (anomaly == 8) target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, 160));
        if (anomaly <= 4) SanityManager.remove(target, anomaly == 4 ? 6.0F : 2.25F);
        lastEventAt = target.level().getGameTime();
        ProjectNull.LOGGER.info("Manual test anomaly {} triggered for {}.", anomaly, target.getScoreboardName());
        return true;
    }

    private static void broadcastDialogue(MinecraftServer server, SoundEvent sound, float volume, float pitch) {
        for (ServerPlayer listener : server.getPlayerList().getPlayers()) {
            listener.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.AMBIENT,
                    listener.getX(), listener.getY(), listener.getZ(), volume, pitch, listener.getRandom().nextLong()));
        }
    }

    /** Some anomalies leave a real entity behind instead of only a visual trace. */
    private static boolean spawnEntityAnomaly(ServerPlayer target, int anomaly) {
        if ((anomaly != 1 && anomaly != 4) || target.level().getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }

        ServerLevel level = (ServerLevel) target.level();
        double angle = target.getRandom().nextDouble() * Math.PI * 2.0D;
        double distance = anomaly == 1 ? 10.0D + target.getRandom().nextDouble() * 4.0D
                : 13.0D + target.getRandom().nextDouble() * 4.0D;
        BlockPos around = BlockPos.containing(
                target.getX() + Math.cos(angle) * distance,
                target.getY(),
                target.getZ() + Math.sin(angle) * distance);
        BlockPos spawnPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, around);

        if (!level.getBlockState(spawnPos).isAir()
                || !level.getBlockState(spawnPos.below()).blocksMotion()) {
            return false;
        }

        if (anomaly == 1) {
            if (!level.getEntitiesOfClass(ObserverEntity.class, target.getBoundingBox().inflate(48.0D)).isEmpty()) {
                return false;
            }
            ObserverEntity observer = ModEntities.OBSERVER.get().spawn(level, spawnPos, EntitySpawnReason.EVENT);
            if (observer != null) {
                observer.triggerAnim("movement", "appear");
                level.playSound(null, spawnPos, ModSounds.OBSERVER_APPEAR.get(), SoundSource.AMBIENT, 0.8F, 1.0F);
                return true;
            }
            return false;
        } else {
            if (!level.getEntitiesOfClass(DistortedEntity.class, target.getBoundingBox().inflate(48.0D)).isEmpty()) {
                return false;
            }
            DistortedEntity distorted = ModEntities.DISTORTED.get().spawn(level, spawnPos, EntitySpawnReason.EVENT);
            if (distorted != null) {
                distorted.triggerAnim("movement", "glitch");
                level.playSound(null, spawnPos, ModSounds.DISTORTED_APPEAR.get(), SoundSource.AMBIENT, 0.9F, 0.9F);
                return true;
            }
            return false;
        }
    }

    private static void showVisualAnomaly(ServerPlayer target, int anomaly) {
        ServerLevel level = (ServerLevel) target.level();
        double x = target.getX();
        double y = target.getY();
        double z = target.getZ();

        switch (anomaly) {
            case 0 -> level.sendParticles(ParticleTypes.END_ROD,
                    x, y + 1.0D, z, 10, 0.45D, 0.55D, 0.45D, 0.015D);
            case 1 -> {
                double angle = target.getRandom().nextDouble() * Math.PI * 2.0D;
                double distance = 8.0D + target.getRandom().nextDouble() * 5.0D;
                level.sendParticles(ParticleTypes.PORTAL,
                        x + Math.cos(angle) * distance, y + 1.0D,
                        z + Math.sin(angle) * distance, 18, 0.5D, 0.8D, 0.5D, 0.05D);
            }
            case 2 -> level.sendParticles(ParticleTypes.ASH,
                    x, y + 2.0D, z, 24, 0.8D, 0.6D, 0.8D, 0.005D);
            case 3 -> level.sendParticles(ParticleTypes.WITCH,
                    x, y + 1.0D, z, 14, 0.6D, 0.7D, 0.6D, 0.02D);
            case 4 -> level.sendParticles(ParticleTypes.SMOKE,
                    x, y + 0.2D, z, 12, 0.35D, 0.15D, 0.35D, 0.01D);
            case 5 -> level.sendParticles(ParticleTypes.ASH,
                    x, y + 1.5D, z, 8, 0.2D, 0.3D, 0.2D, 0.002D);
            case 6 -> {
                double angle = target.getYRot() * Math.PI / 180.0D + Math.PI;
                double px = x + Math.sin(angle) * 2.0D;
                double pz = z - Math.cos(angle) * 2.0D;
                level.sendParticles(ParticleTypes.SMOKE,
                        px, y + 0.1D, pz, 5, 0.15D, 0.1D, 0.15D, 0.002D);
            }
            case 7, 8, 9, 10 -> level.sendParticles(ParticleTypes.ASH, x, y + 1.0D, z, 28, 1.2D, 0.8D, 1.2D, 0.015D);
            default -> { }
        }
    }

    /** A distant human-shaped watcher that retreats into the dark when noticed. */
    private static void spawnPhantomPlayer(ServerPlayer target) {
        ServerLevel level = (ServerLevel) target.level();
        double yaw = Math.toRadians(target.getYRot());
        double distance = 15.0D + target.getRandom().nextDouble() * 5.0D;
        BlockPos around = BlockPos.containing(target.getX() - Math.sin(yaw) * distance,
                target.getY(), target.getZ() + Math.cos(yaw) * distance);
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, around);
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).blocksMotion()) return;
        ObserverEntity phantom = ModEntities.OBSERVER.get().spawn(level, pos, EntitySpawnReason.EVENT);
        if (phantom != null) {
            phantom.setWatchedPlayer(target.getUUID());
            phantom.triggerAnim("movement", "appear");
            level.playSound(null, pos, ModSounds.OBSERVER_APPEAR.get(), SoundSource.AMBIENT, 0.65F, 0.75F);
        }
    }

    /** A hostile-looking copy anomaly: a distorted entity stalks the selected player. */
    private static void spawnDoppelganger(ServerPlayer target) {
        ServerLevel level = (ServerLevel) target.level();
        double yaw = Math.toRadians(target.getYRot());
        double distance = 7.0D + target.getRandom().nextDouble() * 3.0D;
        BlockPos around = BlockPos.containing(target.getX() + Math.sin(yaw) * distance,
                target.getY(), target.getZ() - Math.cos(yaw) * distance);
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, around);
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).blocksMotion()) return;
        if (!level.getEntitiesOfClass(DistortedEntity.class, target.getBoundingBox().inflate(48.0D)).isEmpty()) return;
        DistortedEntity doubleEntity = ModEntities.DISTORTED.get().spawn(level, pos, EntitySpawnReason.EVENT);
        if (doubleEntity != null) {
            doubleEntity.setTarget(target);
            doubleEntity.triggerAnim("movement", "glitch");
            level.playSound(null, pos, ModSounds.DISTORTED_APPEAR.get(), SoundSource.AMBIENT, 0.8F, 0.7F);
        }
    }

    private static void spawnObserverBehind(ServerPlayer target) {
        ServerLevel level = (ServerLevel) target.level();
        double yaw = Math.toRadians(target.getYRot());
        double distance = 9.0D + target.getRandom().nextDouble() * 3.0D;
        BlockPos around = BlockPos.containing(target.getX() + Math.sin(yaw) * distance,
                target.getY(), target.getZ() - Math.cos(yaw) * distance);
        BlockPos spawnPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, around);
        if (!level.getBlockState(spawnPos).isAir() || !level.getBlockState(spawnPos.below()).blocksMotion()) return;
        if (!level.getEntitiesOfClass(ObserverEntity.class, target.getBoundingBox().inflate(48.0D)).isEmpty()) return;
        ObserverEntity observer = ModEntities.OBSERVER.get().spawn(level, spawnPos, EntitySpawnReason.EVENT);
        if (observer != null) {
            observer.setWatchedPlayer(target.getUUID());
            observer.triggerAnim("movement", "appear");
            level.playSound(null, spawnPos, ModSounds.OBSERVER_APPEAR.get(), SoundSource.AMBIENT, 0.8F, 1.0F);
        }
    }
}
