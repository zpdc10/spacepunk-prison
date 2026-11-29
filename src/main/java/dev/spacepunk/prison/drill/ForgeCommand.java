package dev.spacepunk.prison.drill;

import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** /forge: open the Drill Forge (special drills and the hangar). */
public final class ForgeCommand implements BasicCommand {
    private final DrillModule module;

    public ForgeCommand(DrillModule module) { this.module = module; }

    @Override
    public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
        if (!(src.getSender() instanceof Player p)) {
            Text.send(src.getSender(), "<red>Players only.");
            return;
        }
        module.forge().open(p);
    }
}
