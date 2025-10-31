package org.zapenator.atom;

import org.bukkit.plugin.java.JavaPlugin;
import org.zapenator.atom.Blocks.BlockManager;
import org.zapenator.atom.Commands.CogCommand;
import org.zapenator.atom.Commands.RemoveCogsCommand;
import org.zapenator.atom.Commands.WrenchCommand;

public final class Atom extends JavaPlugin {

    private static Atom instance;
    private BlockManager blockManager;

    @Override
    public void onEnable() {
        instance = this;
        
        // Initialize managers
        blockManager = new BlockManager(this);
        
        // Register commands
        CogCommand cogCommand = new CogCommand(this);
        getCommand("cog").setExecutor(cogCommand);
        
        WrenchCommand wrenchCommand = new WrenchCommand(this);
        getCommand("wrench").setExecutor(wrenchCommand);
        
        RemoveCogsCommand removeCogsCommand = new RemoveCogsCommand(this);
        getCommand("removecogs").setExecutor(removeCogsCommand);
        
        getLogger().info("Atom plugin has been enabled!");
    }

    @Override
    public void onDisable() {
        // Stop global rotation timer
        if (blockManager != null) {
            blockManager.stopGlobalRotation();
            blockManager.saveCogs();
        }
        
        getLogger().info("Atom plugin has been disabled!");
    }
    
    public static Atom getInstance() {
        return instance;
    }
    
    public BlockManager getBlockManager() {
        return blockManager;
    }
}
