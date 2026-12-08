package dev.doctor4t.wathe.backrooms;

import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import dev.doctor4t.wathe.cca.TrainWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public final class BackroomsMap {
    private static final int ARRIVAL_X = 100;
    private static final int ARRIVAL_Z = 0;
    private static final int STAND_Y = 49;
    private static final int GATHER_SPREAD = 8;
    private static final int SCATTER_MIN = 40;
    private static final int SCATTER_MAX = 200;
    private static final int SCATTER_ATTEMPTS = 40;
    private static final int WORLD_EDGE = 30_000_000;
    private static final Vec3d ARRIVAL = new Vec3d(ARRIVAL_X + 0.5, STAND_Y, ARRIVAL_Z + 0.5);
    private static final Box ARRIVAL_ROOM = new Box(ARRIVAL_X - 12, STAND_Y - 1, ARRIVAL_Z - 12, ARRIVAL_X + 13, STAND_Y + 4, ARRIVAL_Z + 13);
    private static final Box NOWHERE = new Box(0, 10_000, 0, 1, 10_001, 1);

    private BackroomsMap() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(BackroomsMap::disarmOnStart);
    }

    public static boolean isWorld(World world) {
        return world.getRegistryKey() == World.END;
    }

    public static ServerWorld world(MinecraftServer server) {
        return server.getWorld(World.END);
    }

    public static void arm(ServerWorld end) {
        MapVariablesWorldComponent areas = MapVariablesWorldComponent.KEY.get(end);
        MapVariablesWorldComponent.PosWithOrientation arrival = new MapVariablesWorldComponent.PosWithOrientation(ARRIVAL, 90f, 0f);
        areas.setSpawnPos(arrival);
        areas.setSpectatorSpawnPos(arrival);
        areas.setReadyArea(ARRIVAL_ROOM);
        areas.setPlayAreaOffset(Vec3i.ZERO);
        areas.setPlayArea(new Box(-WORLD_EDGE, -64, -WORLD_EDGE, WORLD_EDGE, 320, WORLD_EDGE));
        TrainWorldComponent.KEY.get(end).setHud(true);
    }

    public static void disarm(ServerWorld end) {
        MapVariablesWorldComponent areas = MapVariablesWorldComponent.KEY.get(end);
        areas.setReadyArea(NOWHERE);
        areas.setPlayArea(NOWHERE);
        TrainWorldComponent.KEY.get(end).setHud(false);
    }

    public static int gather(MinecraftServer server, ServerWorld end) {
        ServerWorld overworld = server.getOverworld();
        Box lobby = MapVariablesWorldComponent.KEY.get(overworld).getReadyArea();
        List<ServerPlayerEntity> players = new ArrayList<>(overworld.getPlayers(player -> GameFunctions.isPlayerAliveAndSurvival(player) && lobby.contains(player.getPos())));
        players.addAll(end.getPlayers(GameFunctions::isPlayerAliveAndSurvival));
        Random random = end.getRandom();
        for (ServerPlayerEntity player : players) {
            double x = ARRIVAL.x + random.nextBetween(-GATHER_SPREAD, GATHER_SPREAD);
            double z = ARRIVAL.z + random.nextBetween(-GATHER_SPREAD, GATHER_SPREAD);
            player.teleport(end, x, STAND_Y, z, 90f, 0f);
        }
        return players.size();
    }

    public static void scatter(ServerWorld end, List<ServerPlayerEntity> players) {
        for (ServerPlayerEntity player : players) {
            BlockPos spot = findSpot(end);
            player.requestTeleport(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        }
    }

    public static void returnToLobby(ServerWorld end) {
        ServerWorld overworld = end.getServer().getOverworld();
        MapVariablesWorldComponent.PosWithOrientation spawn = MapVariablesWorldComponent.KEY.get(overworld).getSpawnPos();
        for (ServerPlayerEntity player : new ArrayList<>(end.getPlayers())) player.teleport(overworld, spawn.pos.getX(), spawn.pos.getY(), spawn.pos.getZ(), spawn.yaw, spawn.pitch);
        disarm(end);
    }

    private static BlockPos findSpot(ServerWorld end) {
        Random random = end.getRandom();
        for (int attempt = 0; attempt < SCATTER_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = random.nextBetween(SCATTER_MIN, SCATTER_MAX);
            BlockPos pos = new BlockPos(ARRIVAL_X + (int) (Math.cos(angle) * distance), STAND_Y, ARRIVAL_Z + (int) (Math.sin(angle) * distance));
            if (isSafe(end, pos)) return pos;
        }
        return BlockPos.ofFloored(ARRIVAL);
    }

    private static boolean isSafe(ServerWorld end, BlockPos pos) {
        BlockPos below = pos.down();
        return end.getBlockState(below).isSolidBlock(end, below) && end.getBlockState(pos).isAir() && end.getBlockState(pos.up()).isAir();
    }

    private static void disarmOnStart(MinecraftServer server) {
        ServerWorld end = world(server);
        if (end != null) disarm(end);
    }
}
