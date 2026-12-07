package dev.doctor4t.wathe.game;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.util.PlayerNames;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

public final class RoundEndReveal {
    private static final Text JESTER_LOST = Text.literal("You were the Jester, so you lose this round.").withColor(JesterHelper.JESTER_COLOR);
    private static final Text ACCOMPLICE_WON = Text.literal("You were the Accomplice and the killers won, so you win!").withColor(AccompliceHelper.ACCOMPLICE_COLOR);
    private static final Text ACCOMPLICE_LOST = Text.literal("You were the Accomplice, so you lose this round.").withColor(AccompliceHelper.ACCOMPLICE_COLOR);

    private RoundEndReveal() {
    }

    public static void send(ServerWorld world, GameWorldComponent game, GameFunctions.WinStatus status) {
        JesterHelper.markWinner(world, game);
        Text reveal = revealLine(world, game);
        if (reveal == null) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            player.sendMessage(personalLine(game, player, status, reveal), true);
            player.sendMessage(reveal, false);
        }
    }

    private static Text personalLine(GameWorldComponent game, PlayerEntity player, GameFunctions.WinStatus status, Text reveal) {
        if (game.isAccomplice(player)) return status == GameFunctions.WinStatus.KILLERS ? ACCOMPLICE_WON : ACCOMPLICE_LOST;
        if (game.isJester(player) && !player.getUuid().equals(game.getJesterWinner())) return JESTER_LOST;
        return reveal;
    }

    private static @Nullable Text revealLine(World world, GameWorldComponent game) {
        String jesterSuffix = game.getJesterWinner() != null ? " was the Jester and got shot by a passenger!" : " was the Jester.";
        MutableText jester = describe(world, game.getJesters(), jesterSuffix, JesterHelper.JESTER_COLOR);
        MutableText accomplice = describe(world, game.getAccomplices(), " was the Accomplice.", AccompliceHelper.ACCOMPLICE_COLOR);
        if (jester == null) return accomplice;
        if (accomplice == null) return jester;
        return jester.append(Text.literal(" ")).append(accomplice);
    }

    private static @Nullable MutableText describe(World world, Set<UUID> uuids, String suffix, int color) {
        MutableText names = PlayerNames.join(world, uuids);
        if (names == null) return null;
        return Text.empty().append(names).append(Text.literal(suffix)).withColor(color);
    }
}
