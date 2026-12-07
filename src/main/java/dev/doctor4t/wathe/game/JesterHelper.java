package dev.doctor4t.wathe.game;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.util.Scheduler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.UUID;

public final class JesterHelper {
    public static final int JESTER_COLOR = 0xE51BA8;
    private static final String WINNER_TEAM = "wathe_jester_winner";
    private static final int WELCOME_DELAY = 200 + GameConstants.FADE_TIME * 2 + 10;
    private static final Text TITLE = Text.literal("You are secretly the Jester!").withColor(JESTER_COLOR);
    private static final Text SUBTITLE = Text.literal("Get a passenger to shoot you. Any other death is a loss.").withColor(0xF0F0F0);
    private static final Text LOST = Text.literal("You were the Jester, so you lose this round.").withColor(JESTER_COLOR);

    private JesterHelper() {
    }

    public static void announceJesters(ServerWorld world, GameWorldComponent game) {
        for (UUID uuid : game.getJesters()) {
            Scheduler.schedule(() -> showRoleTitle(world, game, uuid), WELCOME_DELAY);
        }
    }

    public static void revealAtRoundEnd(ServerWorld world, GameWorldComponent game) {
        MutableText names = jesterNames(world, game);
        if (names == null) return;
        markWinner(world, game);
        String suffix = game.getJesterWinner() != null ? " was the Jester and got shot by a passenger!" : " was the Jester.";
        Text message = Text.empty().append(names).append(Text.literal(suffix)).withColor(JESTER_COLOR);
        for (ServerPlayerEntity player : world.getPlayers()) {
            boolean lostJester = game.isJester(player) && !player.getUuid().equals(game.getJesterWinner());
            player.sendMessage(lostJester ? LOST : message, true);
            player.sendMessage(message, false);
        }
    }

    public static void clearWinner(ServerWorld world) {
        Scoreboard scoreboard = world.getScoreboard();
        Team team = scoreboard.getTeam(WINNER_TEAM);
        if (team != null) scoreboard.removeTeam(team);
    }

    private static void markWinner(ServerWorld world, GameWorldComponent game) {
        if (game.getJesterWinner() == null) return;
        PlayerEntity winner = world.getPlayerByUuid(game.getJesterWinner());
        if (winner == null) return;
        Scoreboard scoreboard = world.getScoreboard();
        Team team = scoreboard.getTeam(WINNER_TEAM);
        if (team == null) team = scoreboard.addTeam(WINNER_TEAM);
        team.setPrefix(Text.literal("Jester ").withColor(JESTER_COLOR));
        scoreboard.addScoreHolderToTeam(winner.getNameForScoreboard(), team);
    }

    private static void showRoleTitle(ServerWorld world, GameWorldComponent game, UUID uuid) {
        if (!game.isRunning()) return;
        if (!(world.getPlayerByUuid(uuid) instanceof ServerPlayerEntity jester)) return;
        if (!game.isJester(jester) || !GameFunctions.isPlayerAliveAndSurvival(jester)) return;
        jester.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 100, 20));
        jester.networkHandler.sendPacket(new SubtitleS2CPacket(SUBTITLE));
        jester.networkHandler.sendPacket(new TitleS2CPacket(TITLE));
    }

    private static MutableText jesterNames(ServerWorld world, GameWorldComponent game) {
        MutableText names = null;
        for (UUID uuid : game.getJesters()) {
            PlayerEntity player = world.getPlayerByUuid(uuid);
            if (player == null) continue;
            names = names == null ? Text.empty().append(player.getDisplayName()) : names.append(Text.literal(", ")).append(player.getDisplayName());
        }
        return names;
    }
}
