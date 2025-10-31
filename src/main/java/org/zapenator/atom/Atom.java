package org.zapenator.atom;

import org.bukkit.plugin.java.JavaPlugin;
import org.zapenator.atom.Blocks.CustomBlockManager;
import org.zapenator.atom.Commands.CogCommand;
import org.zapenator.atom.Commands.RemoveCogsCommand;
import org.zapenator.atom.Commands.WrenchCommand;

public final class Atom extends JavaPlugin {

    private static Atom instance;
    private CustomBlockManager blockManager;

    @Override
    public void onEnable() {
        instance = this;
        
        // Initialize managers
        blockManager = new CustomBlockManager(this);
        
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
        if (blockManager != null) {
            blockManager.stopGlobalUpdate();
            blockManager.saveBlocks();
        }
        
        getLogger().info("Atom plugin has been disabled!");
    }
    
    public static Atom getInstance() {
        return instance;
    }
    
    public CustomBlockManager getBlockManager() {
        return blockManager;
    }
}
