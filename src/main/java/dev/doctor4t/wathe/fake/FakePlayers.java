package dev.doctor4t.wathe.fake;

import com.mojang.authlib.GameProfile;
import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.network.packet.c2s.common.SyncedClientOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

public final class FakePlayers {
    private static final Pattern VALID_NAME = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
    private static final Set<UUID> FAKES = new HashSet<>();

    private FakePlayers() {
    }

    public static boolean isValidName(String name) {
        return VALID_NAME.matcher(name).matches();
    }

    public static boolean isFake(UUID uuid) {
        return FAKES.contains(uuid);
    }

    public static ServerPlayerEntity spawn(MinecraftServer server, ServerWorld world, String name, @Nullable Vec3d pos) {
        GameProfile profile = new GameProfile(Uuids.getOfflinePlayerUuid(name), name);
        ServerPlayerEntity player = new ServerPlayerEntity(server, world, profile, SyncedClientOptions.createDefault());
        ConnectedClientData clientData = new ConnectedClientData(profile, 0, player.getClientOptions(), false);
        server.getPlayerManager().onPlayerConnect(new FakeConnection(), player, clientData);
        Vec3d target = pos != null ? pos : randomReadyPosition(world);
        player.teleport(world, target.x, target.y, target.z, 0f, 0f);
        FAKES.add(player.getUuid());
        return player;
    }

    public static boolean remove(MinecraftServer server, String name) {
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(name);
        if (player == null || !FAKES.remove(player.getUuid())) return false;
        player.networkHandler.onDisconnected(new DisconnectionInfo(Text.literal("Fake player removed")));
        return true;
    }

    public static int removeAll(MinecraftServer server) {
        int removed = 0;
        for (String name : names(server)) {
            if (remove(server, name)) removed++;
        }
        return removed;
    }

    public static List<String> names(MinecraftServer server) {
        List<String> names = new ArrayList<>();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (isFake(player.getUuid())) names.add(player.getGameProfile().getName());
        }
        return names;
    }

    public static String nextFreeName(MinecraftServer server) {
        int index = 1;
        while (server.getPlayerManager().getPlayer("Fake" + index) != null) index++;
        return "Fake" + index;
    }

    private static Vec3d randomReadyPosition(ServerWorld world) {
        Box area = MapVariablesWorldComponent.KEY.get(world).getReadyArea();
        Vec3d center = area.getCenter();
        double x = center.x + (world.getRandom().nextDouble() - 0.5) * Math.min(4, area.getLengthX());
        double z = center.z + (world.getRandom().nextDouble() - 0.5) * Math.min(2, area.getLengthZ());
        return new Vec3d(x, area.minY + 1, z);
    }
}
