package com.example.examplemod.command;

import com.example.examplemod.hearth.HearthSavedData;
import com.example.examplemod.settlement.SettlementResident;
import com.example.examplemod.settlement.SettlementSavedData;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** Operator-only, executing player's data-only test records. No entity creation. */
final class SettlementCommands {
    private SettlementCommands() {}
    static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("settlement")
                .then(Commands.literal("add").then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("name", StringArgumentType.string())
                                .executes(c -> add(c, ""))
                                .then(Commands.argument("service", StringArgumentType.greedyString())
                                        .executes(c -> add(c, StringArgumentType.getString(c, "service")))))))
                .then(Commands.literal("remove").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                    boolean removed = SettlementSavedData.remove(c.getSource().getPlayerOrException(), "debug:" + StringArgumentType.getString(c, "id"));
                    return result(c, removed, removed ? "Test resident removed. Reopen Hearth to refresh." : "Test resident not found, or Settlement Foundation is locked.");
                })))
                .then(Commands.literal("list").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    if (!HearthSavedData.get(player).foundationUnlocked(player.getUUID())) return result(c, false, "Unlock Settlement Foundation first.");
                    var settlement = SettlementSavedData.snapshot(player);
                    result(c, true, "Residents: " + settlement.residents().size() + "/" + settlement.capacity());
                    for (var r : settlement.residents()) result(c, true, r.id() + " - " + r.name() + (r.service().isBlank() ? "" : " - " + r.service()));
                    return 1;
                })));
    }
    private static int add(CommandContext<CommandSourceStack> c, String service) throws CommandSyntaxException {
        var player = c.getSource().getPlayerOrException();
        try {
            var resident = new SettlementResident("debug:" + StringArgumentType.getString(c, "id"), StringArgumentType.getString(c, "name"), service);
            var outcome = SettlementSavedData.register(player, resident);
            return result(c, outcome == SettlementSavedData.Registration.ADDED, switch (outcome) {
                case ADDED -> "Test resident added (data only). Reopen Hearth to refresh.";
                case FOUNDATION_LOCKED -> "Unlock Settlement Foundation first.";
                case FULL -> "Resident capacity reached.";
                case DUPLICATE -> "That test resident ID is already registered.";
            });
        } catch (IllegalArgumentException e) { return result(c, false, e.getMessage()); }
    }
    private static int result(CommandContext<CommandSourceStack> c, boolean success, String message) {
        if (success) c.getSource().sendSuccess(() -> Component.literal(message), false);
        else c.getSource().sendFailure(Component.literal(message));
        return success ? 1 : 0;
    }
}
