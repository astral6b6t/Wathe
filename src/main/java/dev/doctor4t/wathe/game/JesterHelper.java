package dev.doctor4t.wathe.game;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.util.Scheduler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.UUID;

/**
 * Server-only Jester messaging. Uses only vanilla title / action bar packets and literal text,
 * so players running an unmodified Wathe client still see everything.
 * (Wathe hides chat for living players during a round, so chat is not used for the jester.)
 */
public final class JesterHelper {
    public static final int JESTER_COLOR = 0xE51BA8;

    // the client's own role announcement lasts 200 ticks + two fades; show ours right after it
    private static final int WELCOME_DELAY = 200 + GameConstants.FADE_TIME * 2 + 10;

    private JesterHelper() {
    }

    /**
     * Privately tells the jester their real role, once Wathe's own "Welcome aboard Civilian!" intro has finished.
     */
    public static void announceJesters(ServerWorld world, GameWorldComponent game) {
        for (UUID uuid : game.getJesters()) {
            Scheduler.schedule(() -> {
                if (!game.isRunning()) return;
                if (!(world.getPlayerByUuid(uuid) instanceof ServerPlayerEntity jester)) return;
                if (!game.isJester(jester) || !GameFunctions.isPlayerAliveAndSurvival(jester)) return;

                jester.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 100, 20));
                jester.networkHandler.sendPacket(new SubtitleS2CPacket(
                        Text.literal("Get a passenger to shoot you. Any other death is a loss.").withColor(0xF0F0F0)));
                jester.networkHandler.sendPacket(new TitleS2CPacket(
                        Text.literal("You are secretly the Jester!").withColor(JESTER_COLOR)));
            }, WELCOME_DELAY);
        }
    }

    /**
     * Tells everyone who the jester was, since unmodified clients list them as a civilian on the end screen.
     */
    public static void revealAtRoundEnd(ServerWorld world, GameWorldComponent game) {
        if (game.getJesters().isEmpty()) return;

        MutableText names = Text.empty();
        boolean first = true;
        for (UUID uuid : game.getJesters()) {
            PlayerEntity player = world.getPlayerByUuid(uuid);
            if (player == null) continue;
            if (!first) names.append(Text.literal(", "));
            names.append(player.getDisplayName());
            first = false;
        }
        if (first) return;

        Text message = game.getJesterWinner() != null
                ? Text.empty().append(names).append(Text.literal(" was the Jester and got shot by a passenger!")).withColor(JESTER_COLOR)
                : Text.empty().append(names).append(Text.literal(" was the Jester.")).withColor(JESTER_COLOR);

        // unmodified clients think the jester is a civilian, so on a passenger win their own screen says they won
        Text lostText = Text.literal("You were the Jester, so you lose this round.").withColor(JESTER_COLOR);

        for (ServerPlayerEntity player : world.getPlayers()) {
            boolean lostJester = game.isJester(player) && !player.getUuid().equals(game.getJesterWinner());
            player.sendMessage(lostJester ? lostText : message, true); // action bar: visible to everyone, alive or dead
            player.sendMessage(message, false);                        // chat: kept in the log for later
        }
    }
}
