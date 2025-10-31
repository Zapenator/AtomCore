package org.zapenator.atom.Commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.zapenator.atom.Atom;

public class RemoveCogsCommand implements CommandExecutor {

    private final Atom plugin;

    public RemoveCogsCommand(Atom plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        plugin.getBlockManager().removeAllBlocks();
        sender.sendMessage("§aAll blocks have been removed!");
        return true;
    }
}
