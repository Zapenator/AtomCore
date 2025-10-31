package org.zapenator.atom.Blocks;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.zapenator.atom.Atom;

import java.util.*;

/**
 * Manager for all custom blocks
 */
public class CustomBlockManager implements Listener {

    private final Atom plugin;
    private final CustomBlockRegistry registry;
    private final NamespacedKey wrenchKey;
    private final List<CustomBlock> blocks;
    private final CustomBlockDataManager dataManager;
    private BukkitTask globalUpdateTask;
    private float globalAngle = 0;

    public CustomBlockManager(Atom plugin) {
        this.plugin = plugin;
        this.registry = new CustomBlockRegistry(plugin);
        this.wrenchKey = new NamespacedKey(plugin, "wrench");
        this.blocks = new ArrayList<>();
        this.dataManager = new CustomBlockDataManager(plugin, registry);

        // Register block types
        registerBlockTypes();

        // Register event listener
        Bukkit.getPluginManager().registerEvents(this, plugin);

        // Load existing blocks
        loadBlocks();
        
        // Start global update timer
        startGlobalUpdate();
    }

    /**
     * Registers all block types
     */
    private void registerBlockTypes() {
        registry.register(new CogBlockType(plugin));
        // Future block types can be registered here:
        // registry.register(new ConveyorBlockType(plugin));
    }

    /**
     * Starts the global update timer
     */
    private void startGlobalUpdate() {
        globalUpdateTask = new BukkitRunnable() {
            @Override
            public void run() {
                globalAngle += 0.1f;
                if (globalAngle > Math.PI * 2) {
                    globalAngle = 0;
                }

                // Update all blocks that need updates
                for (CustomBlock block : blocks) {
                    BlockType type = registry.getBlockType(block.getBlockType());
                    if (type != null && type.requiresUpdate()) {
                        block.update(globalAngle);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void stopGlobalUpdate() {
        if (globalUpdateTask != null) {
            globalUpdateTask.cancel();
        }
    }

    private void loadBlocks() {
        List<CustomBlock> loadedBlocks = dataManager.loadBlocks();
        for (CustomBlock block : loadedBlocks) {
            block.spawn(plugin);
            blocks.add(block);
        }
        plugin.getLogger().info("Loaded " + loadedBlocks.size() + " block(s)");
        
        recalculateCogPower();
    }

    /**
     * Recalculates cog power (cog-specific logic)
     */
    private void recalculateCogPower() {
        List<Cog> cogs = new ArrayList<>();
        for (CustomBlock block : blocks) {
            if (block instanceof Cog) {
                cogs.add((Cog) block);
            }
        }

        plugin.getLogger().info("=== RECALCULATING POWER ===");
        
        for (Cog cog : cogs) {
            if (!cog.isPowerSource()) {
                cog.setPowered(false);
                cog.setRotationDirection(1);
            } else {
                cog.setRotationDirection(1);
            }
        }

        Set<Cog> visited = new HashSet<>();
        Queue<CogPowerInfo> queue = new LinkedList<>();

        for (Cog cog : cogs) {
            if (cog.isPowerSource()) {
                queue.add(new CogPowerInfo(cog, 1));
                visited.add(cog);
                cog.setPowered(true);
                cog.setRotationDirection(1);
            }
        }

        while (!queue.isEmpty()) {
            CogPowerInfo current = queue.poll();
            Cog currentCog = current.cog;
            int currentDirection = current.direction;
            
            for (Cog adjacent : getAdjacentCogs(currentCog, cogs)) {
                if (!visited.contains(adjacent)) {
                    visited.add(adjacent);
                    adjacent.setPowered(true);
                    
                    int newDirection;
                    boolean sameAxis = currentCog.isSameAxisAs(adjacent);
                    boolean alongAxis = currentCog.isConnectedAlongAxis(adjacent);
                    
                    if (sameAxis && alongAxis) {
                        newDirection = currentDirection;
                    } else if (sameAxis && !alongAxis) {
                        newDirection = -currentDirection;
                    } else {
                        newDirection = currentDirection;
                    }
                    
                    adjacent.setRotationDirection(newDirection);
                    queue.add(new CogPowerInfo(adjacent, newDirection));
                }
            }
        }
        
        plugin.getLogger().info("=== POWER CALCULATION COMPLETE ===");
    }

    private static class CogPowerInfo {
        Cog cog;
        int direction;
        
        CogPowerInfo(Cog cog, int direction) {
            this.cog = cog;
            this.direction = direction;
        }
    }

    private List<Cog> getAdjacentCogs(Cog cog, List<Cog> allCogs) {
        List<Cog> adjacent = new ArrayList<>();
        Location loc = cog.getBlockLocation();
        
        Location[] adjacentLocations = {
            loc.clone().add(1, 0, 0),
            loc.clone().add(-1, 0, 0),
            loc.clone().add(0, 1, 0),
            loc.clone().add(0, -1, 0),
            loc.clone().add(0, 0, 1),
            loc.clone().add(0, 0, -1)
        };

        for (Location adjLoc : adjacentLocations) {
            for (Cog otherCog : allCogs) {
                Location otherLoc = otherCog.getBlockLocation();
                if (otherLoc.getBlockX() == adjLoc.getBlockX() &&
                    otherLoc.getBlockY() == adjLoc.getBlockY() &&
                    otherLoc.getBlockZ() == adjLoc.getBlockZ() &&
                    otherLoc.getWorld().equals(adjLoc.getWorld())) {
                    adjacent.add(otherCog);
                    break;
                }
            }
        }

        return adjacent;
    }

    public void saveBlocks() {
        blocks.removeIf(block -> !block.isValid());
        dataManager.saveBlocks(blocks);
        plugin.getLogger().info("Saved " + blocks.size() + " block(s)");
    }

    public void removeAllBlocks() {
        for (CustomBlock block : blocks) {
            block.remove();
        }
        blocks.clear();
        dataManager.saveBlocks(blocks);
        plugin.getLogger().info("Removed all blocks");
    }

    public ItemStack createWrench() {
        ItemStack wrench = new ItemStack(Material.WOODEN_HOE);
        ItemMeta meta = wrench.getItemMeta();

        if (meta != null) {
            meta.setDisplayName("§e🔧 Mechanical Wrench");
            meta.setLore(Arrays.asList(
                "§7A tool for working with blocks",
                "§8• Right-click: Interact",
                "§8• Shift + Right-click: Remove",
                "§8[Engineering Tool]"
            ));

            meta.getPersistentDataContainer().set(wrenchKey, PersistentDataType.BYTE, (byte) 1);
            meta.setUnbreakable(true);
            wrench.setItemMeta(meta);
        }

        return wrench;
    }

    public void giveBlockItem(Player player, String blockTypeId) {
        BlockType blockType = registry.getBlockType(blockTypeId);
        if (blockType == null) {
            player.sendMessage("§cUnknown block type: " + blockTypeId);
            return;
        }

        ItemStack item = new ItemStack(blockType.getItemMaterial());
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName(blockType.getDisplayName());
            meta.setLore(Arrays.asList(blockType.getLore()));
            
            NamespacedKey key = registry.getKey(blockTypeId);
            meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
            
            item.setItemMeta(meta);
        }

        player.getInventory().addItem(item);
        player.sendMessage("§aYou received a " + blockType.getDisplayName() + "!");
    }

    public void giveWrench(Player player) {
        ItemStack wrench = createWrench();
        player.getInventory().addItem(wrench);
        player.sendMessage("§aYou received a Mechanical Wrench!");
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        // Check all registered block types
        for (Map.Entry<String, BlockType> entry : registry.getAllBlockTypes().entrySet()) {
            BlockType blockType = entry.getValue();
            if (item.getType() != blockType.getItemMaterial()) continue;

            NamespacedKey key = registry.getKey(entry.getKey());
            if (!meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE)) continue;

            event.setCancelled(true);

            Location blockLocation = event.getBlock().getLocation();
            Location spawnLocation = blockLocation.clone().add(0.5, 0, 0.5);
            
            CustomBlock customBlock = blockType.createBlock(
                spawnLocation,
                blockLocation,
                event.getBlockAgainst().getFace(event.getBlock())
            );
            customBlock.spawn(plugin);
            blocks.add(customBlock);

            if (customBlock instanceof Cog) {
                recalculateCogPower();
            }

            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                event.getPlayer().getInventory().setItem(event.getHand(), new ItemStack(Material.AIR));
            }
            return;
        }
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Entity entity = event.getRightClicked();
        Player player = event.getPlayer();

        if (!(entity instanceof Interaction)) return;

        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        if (itemInHand.getType() != Material.WOODEN_HOE) return;

        ItemMeta meta = itemInHand.getItemMeta();
        if (meta == null || !meta.getPersistentDataContainer().has(wrenchKey, PersistentDataType.BYTE)) {
            return;
        }

        if (player.isSneaking()) {
            for (int i = 0; i < blocks.size(); i++) {
                CustomBlock block = blocks.get(i);
                if (block.getInteractionUUID().equals(entity.getUniqueId())) {
                    block.remove();
                    blocks.remove(i);
                    player.sendMessage("§cBlock removed!");
                    event.setCancelled(true);
                    
                    if (block instanceof Cog) {
                        recalculateCogPower();
                    }
                    return;
                }
            }
        } else {
            for (CustomBlock block : blocks) {
                if (block.getInteractionUUID().equals(entity.getUniqueId())) {
                    if (block instanceof Cog) {
                        Cog cog = (Cog) block;
                        cog.togglePowerSource();
                        player.sendMessage(cog.isPowerSource() ? 
                            "§aCog is now a power source!" : 
                            "§7Cog is no longer a power source");
                        recalculateCogPower();
                    }
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    public CustomBlockRegistry getRegistry() {
        return registry;
    }

    public List<CustomBlock> getBlocks() {
        return blocks;
    }
}
