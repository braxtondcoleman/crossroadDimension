package com.example.examplemod.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Permanent root for operator-facing Crossroads command modules. */
public final class CrossroadsCommands {
    @SubscribeEvent
    public void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("crossroads")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        GuildCommands.register(root);
        event.getDispatcher().register(root);
    }
}
