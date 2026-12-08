package dev.doctor4t.wathe.backrooms;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import dev.doctor4t.wathe.api.WatheGameModes;
import dev.doctor4t.wathe.api.WatheMapEffects;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import org.jetbrains.annotations.NotNull;

public class BackroomsCommand {
    public static void register(@NotNull CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("wathe:backrooms").requires(source -> source.hasPermissionLevel(2));
        RequiredArgumentBuilder<ServerCommandSource, Integer> minutes = CommandManager.argument("minutes", IntegerArgumentType.integer(1));
        minutes.executes(context -> start(context.getSource(), IntegerArgumentType.getInteger(context, "minutes")));
        root.then(CommandManager.literal("start").executes(context -> start(context.getSource(), WatheGameModes.MURDER.defaultStartTime)).then(minutes));
        root.then(CommandManager.literal("stop").executes(context -> stop(context.getSource())));
        dispatcher.register(root);
    }

    private static int start(ServerCommandSource source, int minutes) {
        ServerWorld end = BackroomsMap.world(source.getServer());
        if (end == null) return fail(source, "The End is not loaded.");
        if (GameWorldComponent.KEY.get(end).isRunning()) return fail(source, "A backrooms round is already running.");
        BackroomsMap.arm(end);
        int gathered = BackroomsMap.gather(source.getServer(), end);
        GameFunctions.startGame(end, WatheGameModes.MURDER, WatheMapEffects.GENERIC, GameConstants.getInTicks(minutes, 0));
        source.sendFeedback(() -> Text.literal("Sent " + gathered + " players to the backrooms."), true);
        return gathered;
    }

    private static int stop(ServerCommandSource source) {
        ServerWorld end = BackroomsMap.world(source.getServer());
        if (end == null || !GameWorldComponent.KEY.get(end).isRunning()) return fail(source, "No backrooms round is running.");
        GameFunctions.stopGame(end);
        source.sendFeedback(() -> Text.literal("Stopping the backrooms round."), true);
        return 1;
    }

    private static int fail(ServerCommandSource source, String message) {
        source.sendError(Text.literal(message));
        return 0;
    }
}
