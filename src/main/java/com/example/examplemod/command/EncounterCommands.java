package com.example.examplemod.command;

import com.example.examplemod.encounter.EncounterManager;
import com.example.examplemod.encounter.TanukiEncounter;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** Inherits the operator permission gate on /crossroads. */
final class EncounterCommands {
    private EncounterCommands() {}
    static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("encounter")
                .then(Commands.literal("tanuki").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    try {
                        var id = TanukiEncounter.start(player);
                        c.getSource().sendSuccess(() -> Component.literal("Tanuki hamlet active: " + id + ". Use /crossroads encounter complete or fail."), false);
                        return 1;
                    } catch (IllegalStateException error) {
                        c.getSource().sendFailure(Component.literal(error.getMessage())); return 0;
                    }
                }))
                .then(Commands.literal("start").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    try {
                        var id = EncounterManager.startDebug(player);
                        c.getSource().sendSuccess(() -> Component.literal("Test encounter active: " + id + " (marker two blocks ahead)."), false);
                        return 1;
                    } catch (IllegalStateException error) {
                        c.getSource().sendFailure(Component.literal(error.getMessage())); return 0;
                    }
                }))
                .then(Commands.literal("complete").executes(c -> finish(c.getSource(), true)))
                .then(Commands.literal("fail").executes(c -> finish(c.getSource(), false))));
    }
    private static int finish(CommandSourceStack source, boolean completed) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrException();
        var id = EncounterManager.debugFor(source.getServer(), player.getUUID());
        if (id == null) { source.sendFailure(Component.literal("You have no debug encounter.")); return 0; }
        EncounterManager.finish(source.getServer(), id, completed);
        boolean pending = EncounterManager.debugFor(source.getServer(), player.getUUID()) != null;
        source.sendSuccess(() -> Component.literal((completed ? "Completed" : "Failed") + ". "
                + (pending ? "Unloaded owned content will clean up when it loads." : "Owned content cleanup finished.")), false);
        return 1;
    }
}
