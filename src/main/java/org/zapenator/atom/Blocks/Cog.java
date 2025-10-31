package org.zapenator.atom.Blocks;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.zapenator.atom.Atom;

import java.util.UUID;

public class Cog {
    private final Location spawnLocation;  // Where entities spawn (center of block)
    private final Location blockLocation;  // Exact block coordinates for barrier
    private final BlockFace blockFace;
    private UUID interactionUUID;
    private UUID displayUUID;
    private boolean isPowerSource;  // Whether this cog is a power source
    private boolean isPowered;      // Whether this cog is currently powered (by adjacent cogs or as source)
    private int rotationDirection;  // 1 for clockwise, -1 for counter-clockwise

    // Constructor for initial placement
    public Cog(Location spawnLocation, Location blockLocation, BlockFace blockFace) {
        this.spawnLocation = spawnLocation.clone();
        this.blockLocation = blockLocation.clone();
        this.blockFace = blockFace;
        this.isPowerSource = false;
        this.isPowered = false;
        this.rotationDirection = 1;  // Default clockwise
    }
    
    // Constructor for loading from file
    public Cog(Location spawnLocation, BlockFace blockFace, boolean isPowerSource) {
        this.spawnLocation = spawnLocation.clone();
        // Calculate block location from spawn location
        this.blockLocation = new Location(
            spawnLocation.getWorld(),
            spawnLocation.getBlockX(),
            spawnLocation.getBlockY(),
            spawnLocation.getBlockZ()
        );
        this.blockFace = blockFace;
        this.isPowerSource = isPowerSource;
        this.isPowered = isPowerSource;  // Power sources are always powered
        this.rotationDirection = 1;  // Default clockwise
    }

    /**
     * Spawns the cog entities in the world
     */
    public void spawn(Atom plugin) {
        // First, remove any existing entities at this location
        cleanupExistingEntities();
        
        // Place barrier block using the exact block location with a 1-tick delay
        // This ensures the BlockPlaceEvent is fully cancelled first
        new BukkitRunnable() {
            @Override
            public void run() {
                blockLocation.getBlock().setType(Material.BARRIER);
            }
        }.runTaskLater(plugin, 1L);

        // Create ItemDisplay at spawn location (center of block)
        ItemDisplay display = (ItemDisplay) spawnLocation.getWorld().spawnEntity(spawnLocation, EntityType.ITEM_DISPLAY);

        // Create diamond item with custom model data
        ItemStack diamondItem = new ItemStack(Material.DIAMOND);
        ItemMeta diamondMeta = diamondItem.getItemMeta();
        if (diamondMeta != null) {
            org.bukkit.inventory.meta.components.CustomModelDataComponent component = diamondMeta.getCustomModelDataComponent();
            component.setStrings(java.util.List.of(isPowerSource ? "cog_small_powered" : "cog_small"));
            diamondMeta.setCustomModelDataComponent(component);
            diamondItem.setItemMeta(diamondMeta);
        }

        display.setItemStack(diamondItem);

        // Get the initial orientation based on the face
        AxisAngle4f initialRotation = getInitialRotationFromFace(blockFace);

        display.setTransformation(new Transformation(
                new Vector3f(0, 0.5f, 0),
                initialRotation,
                new Vector3f(1, 1, 1),
                new AxisAngle4f()
        ));

        // Create Interaction entity at spawn location
        Interaction interaction = (Interaction) spawnLocation.getWorld().spawnEntity(spawnLocation, EntityType.INTERACTION);
        interaction.setInteractionWidth(1f);
        interaction.setInteractionHeight(1f);
        interaction.setResponsive(true);
        interaction.setInvulnerable(true);
        interaction.setGravity(false);
        interaction.addPassenger(display);

        // Store UUIDs
        this.interactionUUID = interaction.getUniqueId();
        this.displayUUID = display.getUniqueId();
    }

    /**
     * Updates the cog's rotation based on a global angle
     */
    public void updateRotation(float globalAngle) {
        if (!isPowered) return;  // Don't rotate if not powered
        
        Entity entity = Bukkit.getEntity(displayUUID);
        if (!(entity instanceof ItemDisplay)) return;
        
        ItemDisplay display = (ItemDisplay) entity;
        if (display.isDead() || !display.isValid()) return;

        AxisAngle4f baseRotation = getInitialRotationFromFace(blockFace);
        // Apply rotation direction (negative angle for counter-clockwise)
        AxisAngle4f spinRotation = new AxisAngle4f(globalAngle * rotationDirection, 0, 1, 0);
        AxisAngle4f combinedRotation = combineRotations(baseRotation, spinRotation);

        Transformation transformation = new Transformation(
                new Vector3f(0, 0.5f, 0),
                combinedRotation,
                new Vector3f(1, 1, 1),
                new AxisAngle4f()
        );

        display.setTransformation(transformation);
    }

    /**
     * Toggles this cog as a power source
     */
    public void togglePowerSource() {
        this.isPowerSource = !this.isPowerSource;
        this.isPowered = this.isPowerSource;  // Power sources are always powered
        
        // Update the model while preserving transformation
        Entity entity = Bukkit.getEntity(displayUUID);
        if (entity instanceof ItemDisplay) {
            ItemDisplay display = (ItemDisplay) entity;
            
            // Store the current transformation
            Transformation currentTransform = display.getTransformation();
            
            // Update the item stack
            ItemStack diamondItem = new ItemStack(Material.DIAMOND);
            ItemMeta diamondMeta = diamondItem.getItemMeta();
            if (diamondMeta != null) {
                org.bukkit.inventory.meta.components.CustomModelDataComponent component = diamondMeta.getCustomModelDataComponent();
                component.setStrings(java.util.List.of(isPowerSource ? "cog_small_powered" : "cog_small"));
                diamondMeta.setCustomModelDataComponent(component);
                diamondItem.setItemMeta(diamondMeta);
            }
            display.setItemStack(diamondItem);
            
            // Restore the transformation
            display.setTransformation(currentTransform);
        }
    }

    /**
     * Removes any existing ItemDisplay or Interaction entities at this location
     */
    private void cleanupExistingEntities() {
        // Check in a small radius around the spawn location for existing cog entities
        for (Entity entity : spawnLocation.getWorld().getNearbyEntities(spawnLocation, 0.5, 0.5, 0.5)) {
            if (entity instanceof ItemDisplay || entity instanceof Interaction) {
                // Check if it's at the exact same location
                if (entity.getLocation().distance(spawnLocation) < 0.1) {
                    entity.remove();
                }
            }
        }
    }

    /**
     * Removes the cog from the world
     */
    public void remove() {
        // Remove entities
        Entity interaction = Bukkit.getEntity(interactionUUID);
        if (interaction != null) {
            interaction.remove();
        }

        Entity display = Bukkit.getEntity(displayUUID);
        if (display != null) {
            display.remove();
        }

        // Remove barrier block using exact block location
        if (blockLocation.getBlock().getType() == Material.BARRIER) {
            blockLocation.getBlock().setType(Material.AIR);
        }
    }

    /**
     * Checks if the cog's entities are still valid
     */
    public boolean isValid() {
        Entity interaction = Bukkit.getEntity(interactionUUID);
        Entity display = Bukkit.getEntity(displayUUID);
        return interaction != null && display != null && !interaction.isDead() && !display.isDead();
    }

    private AxisAngle4f getInitialRotationFromFace(BlockFace face) {
        switch (face) {
            case UP, DOWN:
                return new AxisAngle4f();
            case NORTH, SOUTH:
                return new AxisAngle4f((float) Math.PI / 2, 1, 0, 0);
            case WEST, EAST:
                return new AxisAngle4f((float) Math.PI / 2, 0, 0, 1);
            default:
                return new AxisAngle4f();
        }
    }

    private AxisAngle4f combineRotations(AxisAngle4f first, AxisAngle4f second) {
        Quaternionf q1 = new Quaternionf().rotateAxis(first.angle, first.x, first.y, first.z);
        Quaternionf q2 = new Quaternionf().rotateAxis(second.angle, second.x, second.y, second.z);
        q1.mul(q2);

        AxisAngle4f result = new AxisAngle4f();
        q1.get(result);
        return result;
    }

    // Getters and setters
    public Location getLocation() {
        return spawnLocation;
    }

    public Location getBlockLocation() {
        return blockLocation;
    }

    public BlockFace getBlockFace() {
        return blockFace;
    }

    public UUID getInteractionUUID() {
        return interactionUUID;
    }

    public UUID getDisplayUUID() {
        return displayUUID;
    }

    public boolean isPowerSource() {
        return isPowerSource;
    }

    public void setPowerSource(boolean powerSource) {
        this.isPowerSource = powerSource;
        if (powerSource) {
            this.isPowered = true;
        }
    }

    public boolean isPowered() {
        return isPowered;
    }

    public void setPowered(boolean powered) {
        // Power sources are always powered
        if (isPowerSource) {
            this.isPowered = true;
        } else {
            this.isPowered = powered;
        }
    }

    public int getRotationDirection() {
        return rotationDirection;
    }

    public void setRotationDirection(int direction) {
        this.rotationDirection = direction;
    }

    /**
     * Checks if this cog is on the same axis as another cog (beam connection)
     * Same axis means they share the same orientation (both UP/DOWN, both NORTH/SOUTH, or both EAST/WEST)
     */
    public boolean isSameAxisAs(Cog other) {
        return getAxis(this.blockFace).equals(getAxis(other.blockFace));
    }

    /**
     * Gets the axis of a block face
     */
    private String getAxis(BlockFace face) {
        switch (face) {
            case UP:
            case DOWN:
                return "Y";
            case NORTH:
            case SOUTH:
                return "Z";
            case EAST:
            case WEST:
                return "X";
            default:
                return "UNKNOWN";
        }
    }

    /**
     * Checks if the connection to another cog is along this cog's rotation axis
     * @param other The other cog
     * @return true if connected along the rotation axis (shaft connection)
     */
    public boolean isConnectedAlongAxis(Cog other) {
        Location thisLoc = this.getBlockLocation();
        Location otherLoc = other.getBlockLocation();
        
        int dx = Math.abs(thisLoc.getBlockX() - otherLoc.getBlockX());
        int dy = Math.abs(thisLoc.getBlockY() - otherLoc.getBlockY());
        int dz = Math.abs(thisLoc.getBlockZ() - otherLoc.getBlockZ());
        
        String axis = getAxis(this.blockFace);
        
        // Check if the connection is along the rotation axis
        switch (axis) {
            case "Y":
                // UP/DOWN cogs: connected along Y-axis if dy > 0 and dx=0, dz=0
                return dy > 0 && dx == 0 && dz == 0;
            case "Z":
                // NORTH/SOUTH cogs: connected along Z-axis if dz > 0 and dx=0, dy=0
                return dz > 0 && dx == 0 && dy == 0;
            case "X":
                // EAST/WEST cogs: connected along X-axis if dx > 0 && dy=0, dz=0
                return dx > 0 && dy == 0 && dz == 0;
            default:
                return false;
        }
    }
}
