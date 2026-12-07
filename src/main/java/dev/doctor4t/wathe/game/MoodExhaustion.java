package dev.doctor4t.wathe.game;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;

public final class MoodExhaustion {
    private static final int AMPLIFIER = 1;
    private static final int DURATION = 60;
    private static final int REFRESH_BELOW = 20;

    private MoodExhaustion() {
    }

    public static void tick(ServerPlayerEntity player, float mood) {
        if (mood > 0f || !canBeExhausted(player)) return;
        StatusEffectInstance current = player.getStatusEffect(StatusEffects.SLOWNESS);
        if (current != null && current.getDuration() > REFRESH_BELOW) return;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, DURATION, AMPLIFIER, false, false, true));
    }

    private static boolean canBeExhausted(ServerPlayerEntity player) {
        Role role = GameWorldComponent.KEY.get(player.getWorld()).getRole(player);
        return role != null && role.getMoodType() == Role.MoodType.REAL;
    }
}
