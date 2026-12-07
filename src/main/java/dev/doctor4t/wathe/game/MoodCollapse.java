package dev.doctor4t.wathe.game;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.server.network.ServerPlayerEntity;

public final class MoodCollapse {
    private MoodCollapse() {
    }

    public static void tick(ServerPlayerEntity player, float mood) {
        if (mood <= 0f && canCollapse(player)) GameFunctions.killPlayer(player, true, null, GameConstants.DeathReasons.MOOD);
    }

    private static boolean canCollapse(ServerPlayerEntity player) {
        Role role = GameWorldComponent.KEY.get(player.getWorld()).getRole(player);
        return role != null && role.getMoodType() == Role.MoodType.REAL;
    }
}
