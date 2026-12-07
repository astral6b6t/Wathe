package dev.doctor4t.wathe.game;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.util.PlayerNames;
import dev.doctor4t.wathe.util.Scheduler;
import dev.doctor4t.wathe.util.Titles;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

public final class AccompliceHelper {
    public static final int ACCOMPLICE_COLOR = 0xD9772B;
    private static final int SUBTITLE_COLOR = 0xF0F0F0;
    private static final Text ACCOMPLICE_TITLE = Text.literal("You are secretly the Accomplice!").withColor(ACCOMPLICE_COLOR);
    private static final Text KILLER_TITLE = Text.literal("You have an accomplice!").withColor(ACCOMPLICE_COLOR);

    private AccompliceHelper() {
    }

    public static void announce(ServerWorld world, GameWorldComponent game) {
        if (game.getAccomplices().isEmpty()) return;
        Scheduler.schedule(() -> showTitles(world, game), Titles.AFTER_WELCOME_DELAY);
    }

    private static void showTitles(ServerWorld world, GameWorldComponent game) {
        if (!game.isRunning()) return;
        MutableText killers = PlayerNames.join(world, game.getAllKillerTeamPlayers());
        MutableText accomplices = PlayerNames.join(world, game.getAccomplices());
        if (killers == null || accomplices == null) return;
        Text accompliceSubtitle = Text.literal("Help the killers: ").append(killers).append(Text.literal(". By covering for them.")).withColor(SUBTITLE_COLOR);
        Text killerSubtitle = Text.literal("It's ").append(accomplices).append(Text.literal(". They look like a passenger, so don't kill them.")).withColor(SUBTITLE_COLOR);
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (!GameFunctions.isPlayerAliveAndSurvival(player)) continue;
            if (game.isAccomplice(player)) Titles.show(player, ACCOMPLICE_TITLE, accompliceSubtitle);
            else if (game.canUseKillerFeatures(player)) Titles.show(player, KILLER_TITLE, killerSubtitle);
        }
    }
}
