package dev.doctor4t.wathe.game;

import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public final class ReadyCheck {
    private static final int MESSAGE_COLOR = 0xFFAA00;

    private ReadyCheck() {
    }

    public static List<PlayerEntity> getMissingPlayers(World world) {
        Box readyArea = MapVariablesWorldComponent.KEY.get(world).getReadyArea();
        List<PlayerEntity> missing = new ArrayList<>();
        for (PlayerEntity player : world.getPlayers()) {
            if (GameFunctions.isPlayerAliveAndSurvival(player) && !readyArea.contains(player.getPos())) missing.add(player);
        }
        return missing;
    }

    public static boolean isEveryoneReady(World world) {
        return getMissingPlayers(world).isEmpty();
    }

    public static boolean checkOrNotify(ServerWorld world) {
        List<PlayerEntity> missing = getMissingPlayers(world);
        if (missing.isEmpty()) return true;
        Text message = Text.literal("Everyone must be on the train to start. Waiting for: ").append(joinNames(missing)).withColor(MESSAGE_COLOR);
        for (ServerPlayerEntity player : world.getPlayers()) player.sendMessage(message, true);
        return false;
    }

    private static MutableText joinNames(List<PlayerEntity> players) {
        MutableText names = Text.empty();
        for (int i = 0; i < players.size(); i++) {
            if (i > 0) names.append(Text.literal(", "));
            names.append(players.get(i).getDisplayName());
        }
        return names;
    }
}
