package dev.doctor4t.wathe.game;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.util.Scheduler;
import dev.doctor4t.wathe.util.Titles;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.UUID;

public final class JesterHelper {
    public static final int JESTER_COLOR = 0xE51BA8;
    private static final String WINNER_TEAM = "wathe_jester_winner";
    private static final Text TITLE = Text.literal("You are secretly the Jester!").withColor(JESTER_COLOR);
    private static final Text SUBTITLE = Text.literal("Get a passenger to shoot you. Any other death is a loss.").withColor(0xF0F0F0);

    private JesterHelper() {
    }

    public static void announceJesters(ServerWorld world, GameWorldComponent game) {
        for (UUID uuid : game.getJesters()) {
            Scheduler.schedule(() -> showRoleTitle(world, game, uuid), Titles.AFTER_WELCOME_DELAY);
        }
    }

    public static void clearWinner(ServerWorld world) {
        Scoreboard scoreboard = world.getScoreboard();
        Team team = scoreboard.getTeam(WINNER_TEAM);
        if (team != null) scoreboard.removeTeam(team);
    }

    public static void markWinner(ServerWorld world, GameWorldComponent game) {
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
        Titles.show(jester, TITLE, SUBTITLE);
    }
}
