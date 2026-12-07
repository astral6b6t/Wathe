package dev.doctor4t.wathe.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class ForceRoleCommand {
    public static void register(@NotNull CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("wathe:forceRole").requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("killer").then(CommandManager.argument("players", EntityArgumentType.players())
                        .executes(context -> forceKiller(context.getSource(), EntityArgumentType.getPlayers(context, "players")))
                )).then(CommandManager.literal("vigilante").then(CommandManager.argument("players", EntityArgumentType.players())
                        .executes(context -> forceVigilante(context.getSource(), EntityArgumentType.getPlayers(context, "players")))
                )).then(CommandManager.literal("jester").then(CommandManager.argument("players", EntityArgumentType.players())
                        .executes(context -> forceJester(context.getSource(), EntityArgumentType.getPlayers(context, "players")))
                )).then(CommandManager.literal("accomplice").then(CommandManager.argument("players", EntityArgumentType.players())
                        .executes(context -> forceAccomplice(context.getSource(), EntityArgumentType.getPlayers(context, "players")))
                ))
        );
    }

    private static int forceKiller(@NotNull ServerCommandSource source, @NotNull Collection<ServerPlayerEntity> players) {
        return Wathe.executeSupporterCommand(source,
                () -> {
                    ScoreboardRoleSelectorComponent component = ScoreboardRoleSelectorComponent.KEY.get(source.getServer().getScoreboard());
                    for (ServerPlayerEntity player : players) component.forcedKillers.add(player.getUuid());
                }
        );
    }

    private static int forceVigilante(@NotNull ServerCommandSource source, @NotNull Collection<ServerPlayerEntity> players) {
        return Wathe.executeSupporterCommand(source,
                () -> {
                    ScoreboardRoleSelectorComponent component = ScoreboardRoleSelectorComponent.KEY.get(source.getServer().getScoreboard());
                    for (ServerPlayerEntity player : players) component.forcedVigilantes.add(player.getUuid());
                }
        );
    }

    private static int forceJester(@NotNull ServerCommandSource source, @NotNull Collection<ServerPlayerEntity> players) {
        return Wathe.executeSupporterCommand(source, () -> addForced(players, ScoreboardRoleSelectorComponent.KEY.get(source.getServer().getScoreboard()).forcedJesters));
    }

    private static int forceAccomplice(@NotNull ServerCommandSource source, @NotNull Collection<ServerPlayerEntity> players) {
        return Wathe.executeSupporterCommand(source, () -> addForced(players, ScoreboardRoleSelectorComponent.KEY.get(source.getServer().getScoreboard()).forcedAccomplices));
    }

    private static void addForced(Collection<ServerPlayerEntity> players, List<UUID> forced) {
        for (ServerPlayerEntity player : players) forced.add(player.getUuid());
    }
}
