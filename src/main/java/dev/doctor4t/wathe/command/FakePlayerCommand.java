package dev.doctor4t.wathe.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.doctor4t.wathe.fake.FakePlayers;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.PosArgument;
import net.minecraft.command.argument.Vec3ArgumentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class FakePlayerCommand {
    private static final int MAX_FILL = 32;

    public static void register(@NotNull CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("wathe:fakePlayer").requires(source -> source.hasPermissionLevel(2));
        root.then(addNode());
        root.then(fillNode());
        root.then(removeNode());
        root.then(CommandManager.literal("removeAll").executes(context -> removeAll(context.getSource())));
        root.then(CommandManager.literal("list").executes(context -> list(context.getSource())));
        dispatcher.register(root);
    }

    private static LiteralArgumentBuilder<ServerCommandSource> addNode() {
        RequiredArgumentBuilder<ServerCommandSource, String> name = CommandManager.argument("name", StringArgumentType.word());
        RequiredArgumentBuilder<ServerCommandSource, PosArgument> pos = CommandManager.argument("pos", Vec3ArgumentType.vec3());
        name.executes(context -> add(context.getSource(), StringArgumentType.getString(context, "name"), null));
        name.then(pos.executes(context -> add(context.getSource(), StringArgumentType.getString(context, "name"), Vec3ArgumentType.getVec3(context, "pos"))));
        return CommandManager.literal("add").then(name);
    }

    private static LiteralArgumentBuilder<ServerCommandSource> fillNode() {
        RequiredArgumentBuilder<ServerCommandSource, Integer> count = CommandManager.argument("count", IntegerArgumentType.integer(1, MAX_FILL));
        count.executes(context -> fill(context.getSource(), IntegerArgumentType.getInteger(context, "count")));
        return CommandManager.literal("fill").then(count);
    }

    private static LiteralArgumentBuilder<ServerCommandSource> removeNode() {
        RequiredArgumentBuilder<ServerCommandSource, String> name = CommandManager.argument("name", StringArgumentType.word());
        name.suggests((context, builder) -> CommandSource.suggestMatching(FakePlayers.names(context.getSource().getServer()), builder));
        name.executes(context -> remove(context.getSource(), StringArgumentType.getString(context, "name")));
        return CommandManager.literal("remove").then(name);
    }

    private static int add(ServerCommandSource source, String name, @Nullable Vec3d pos) {
        MinecraftServer server = source.getServer();
        if (!FakePlayers.isValidName(name)) return fail(source, "Names must be 3-16 letters, digits or underscores.");
        if (server.getPlayerManager().getPlayer(name) != null) return fail(source, name + " is already online.");
        FakePlayers.spawn(server, source.getWorld(), name, pos);
        source.sendFeedback(() -> Text.literal("Added fake player " + name + "."), true);
        return 1;
    }

    private static int fill(ServerCommandSource source, int count) {
        MinecraftServer server = source.getServer();
        for (int i = 0; i < count; i++) FakePlayers.spawn(server, source.getWorld(), FakePlayers.nextFreeName(server), null);
        source.sendFeedback(() -> Text.literal("Added " + count + " fake players."), true);
        return count;
    }

    private static int remove(ServerCommandSource source, String name) {
        if (!FakePlayers.remove(source.getServer(), name)) return fail(source, name + " is not a fake player.");
        source.sendFeedback(() -> Text.literal("Removed fake player " + name + "."), true);
        return 1;
    }

    private static int removeAll(ServerCommandSource source) {
        int removed = FakePlayers.removeAll(source.getServer());
        source.sendFeedback(() -> Text.literal("Removed " + removed + " fake players."), true);
        return removed;
    }

    private static int list(ServerCommandSource source) {
        List<String> names = FakePlayers.names(source.getServer());
        source.sendFeedback(() -> Text.literal(names.isEmpty() ? "No fake players." : "Fake players: " + String.join(", ", names)), false);
        return names.size();
    }

    private static int fail(ServerCommandSource source, String message) {
        source.sendError(Text.literal(message));
        return 0;
    }
}
