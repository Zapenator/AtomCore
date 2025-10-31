package org.zapenator.atom.Commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.zapenator.atom.Atom;

public class WrenchCommand implements CommandExecutor {

    private final Atom plugin;

    public WrenchCommand(Atom plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;
        plugin.getBlockManager().giveWrench(player);

        return true;
    }
}
