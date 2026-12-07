package dev.doctor4t.wathe.util;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.UUID;

public final class PlayerNames {
    private PlayerNames() {
    }

    public static @Nullable MutableText join(World world, Collection<UUID> uuids) {
        MutableText names = null;
        for (UUID uuid : uuids) {
            PlayerEntity player = world.getPlayerByUuid(uuid);
            if (player == null) continue;
            names = names == null ? Text.empty().append(player.getDisplayName()) : names.append(Text.literal(", ")).append(player.getDisplayName());
        }
        return names;
    }
}
