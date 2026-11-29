package net.goui.cosmicminimap;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.bus.api.Event;

/** Add companion-owned subcommands before the map command is registered. */
public final class MapCommandEvent extends Event {
    private final LiteralArgumentBuilder<CommandSourceStack> root;
    public MapCommandEvent(LiteralArgumentBuilder<CommandSourceStack> root) { this.root = root; }
    public LiteralArgumentBuilder<CommandSourceStack> root() { return root; }
}
