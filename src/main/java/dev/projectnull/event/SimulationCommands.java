package dev.projectnull.event;

import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import dev.projectnull.data.ModSounds;

public final class SimulationCommands {
    private SimulationCommands() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SimulationCommands::onRegisterCommands);
    }

    private static int runEvent(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> context, int anomaly) {
        var source = context.getSource();
        if (!(source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) {
            source.sendFailure(Component.literal("Эту команду может выполнить только игрок."));
            return 0;
        }
        if (!source.getServer().getPlayerList().isOp(player.nameAndId())) {
            source.sendFailure(Component.literal("Для этой команды нужны права оператора."));
            return 0;
        }
        if (!SimulationState.isActive(source.getServer())) {
            source.sendFailure(Component.literal("Сначала запусти эксперимент: /simulation start"));
            return 0;
        }
        if (!SimulationEventDirector.runTestEvent(player, anomaly)) {
            source.sendFailure(Component.literal("Не удалось запустить тестовое событие."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("§aТестовое событие запущено: " + anomalyName(anomaly)), false);
        return Command.SINGLE_SUCCESS;
    }

    private static String anomalyName(int anomaly) {
        return switch (anomaly) {
            case 0 -> "static";
            case 1 -> "observer";
            case 2 -> "error";
            case 3 -> "warning";
            case 4 -> "breakdown";
            case 5 -> "voice";
            case 6 -> "footsteps";
            case 7 -> "observer_behind";
            case 8 -> "world_distortion";
            case 9 -> "phantom_player";
            default -> "doppelganger";
        };
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("simulation")
                .then(Commands.literal("start")
                        .executes(context -> {
                            var server = context.getSource().getServer();
                            if (!SimulationState.start(server)) {
                                context.getSource().sendFailure(Component.literal("Эксперимент уже запущен."));
                                return 0;
                            }
                            var players = server.getPlayerList().getPlayers();
                            server.getPlayerList().broadcastSystemMessage(
                                    Component.literal("§c[PROJECT NULL] §fЭксперимент запущен. Добро пожаловать в симуляцию."), false);
                            // Dialogue is delivered directly to every connected player, independent of distance.
                            players.forEach(player -> player.connection.send(new ClientboundSoundPacket(
                                    Holder.direct(ModSounds.INTRO_01.get()), SoundSource.AMBIENT,
                                    player.getX(), player.getY(), player.getZ(), 0.9F, 1.0F,
                                    player.getRandom().nextLong())));
                            return Command.SINGLE_SUCCESS;
                        }))
                .then(Commands.literal("run")
                        .then(Commands.literal("event")
                                .then(Commands.literal("static").executes(context -> runEvent(context, 0)))
                                .then(Commands.literal("observer").executes(context -> runEvent(context, 1)))
                                .then(Commands.literal("error").executes(context -> runEvent(context, 2)))
                                .then(Commands.literal("warning").executes(context -> runEvent(context, 3)))
                                .then(Commands.literal("breakdown").executes(context -> runEvent(context, 4)))
                                .then(Commands.literal("voice").executes(context -> runEvent(context, 5)))
                                .then(Commands.literal("footsteps").executes(context -> runEvent(context, 6)))
                                .then(Commands.literal("observer_behind").executes(context -> runEvent(context, 7)))
                                .then(Commands.literal("world_distortion").executes(context -> runEvent(context, 8)))
                                .then(Commands.literal("phantom_player").executes(context -> runEvent(context, 9)))
                                .then(Commands.literal("doppelganger").executes(context -> runEvent(context, 10)))) )
                .then(Commands.literal("stop")
                        .executes(context -> {
                            if (!SimulationState.stop(context.getSource().getServer())) {
                                context.getSource().sendFailure(Component.literal("Эксперимент ещё не запущен."));
                                return 0;
                            }
                            context.getSource().getServer().getPlayerList().broadcastSystemMessage(
                                    Component.literal("§c[PROJECT NULL] §fЭксперимент остановлен."), false);
                            return Command.SINGLE_SUCCESS;
                        })));
    }
}
