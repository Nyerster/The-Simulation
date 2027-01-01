package dev.projectnull.event;

import net.minecraft.server.MinecraftServer;

/** Runtime state of the experiment, scoped to the current server instance. */
public final class SimulationState {
    private static MinecraftServer activeServer;
    private static boolean active;
    private static long startedAt;

    private SimulationState() {}

    public static boolean isActive(MinecraftServer server) {
        return active && activeServer == server;
    }

    public static boolean isActive(net.minecraft.server.level.ServerPlayer player) {
        return isActive(player.level().getServer());
    }

    public static boolean start(MinecraftServer server) {
        if (isActive(server)) return false;
        activeServer = server;
        startedAt = server.overworld().getGameTime();
        active = true;
        return true;
    }

    public static long startedAt(MinecraftServer server) { return activeServer == server ? startedAt : 0L; }

    public static boolean stop(MinecraftServer server) {
        if (!isActive(server)) return false;
        active = false;
        return true;
    }
}
