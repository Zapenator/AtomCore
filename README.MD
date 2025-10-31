# Custom Block System Guide

##  How It Works

The Atom plugin uses a simple pattern to let you add custom blocks (like cogs, conveyors, drills, etc.). Think of it like building with LEGO: you create two pieces that snap together.

---

## The Two Components

### 1. **Your Block** (extends `CustomBlock`)
This is the actual block with its behavior - how it spawns, updates, and what it does.

**What you define:**
- What happens when the block is placed
- What happens every tick (rotation, animation, etc.)
- How the block is saved/loaded
- What happens when it's removed

### 2. **Block Type** (implements `BlockType`)
This is the "recipe card" that tells the system how to create your block.

**What you define:**
- Block identifier (e.g., "cog", "conveyor")
- Item appearance (material, name, lore)
- How to create a new instance
- How to load it from saved data

---

##  The Flow

```
1. Player places item
         ↓
2. CustomBlockManager checks if it's a custom block
         ↓
3. Finds the BlockType from the registry
         ↓
4. BlockType creates your CustomBlock instance
         ↓
5. CustomBlock spawns entities in the world
         ↓
6. Every tick: CustomBlock.update() is called (if needed)
         ↓
7. On server shutdown: CustomBlock.serialize() saves data
         ↓
8. On server startup: BlockType.deserialize() recreates blocks
```


---

## ✨ Adding a New Block (Simple Version)

### Step 1: Create Your Block Class
```java
public class MyBlock extends CustomBlock {
    // Constructor for placing
    public MyBlock(Location spawn, Location block, BlockFace face) {
        super(spawn, block, face);
    }
    
    // Constructor for loading
    public MyBlock(Location spawn, BlockFace face) {
        super(spawn, face);
    }

    @Override
    public String getBlockType() {
        return "myblock";  // Unique identifier
    }

    @Override
    public void spawn(Atom plugin) {
        // Create your entities here (ItemDisplay, Interaction, etc.)
    }

    @Override
    public void update(float globalAngle) {
        // What happens every tick (optional)
    }

    @Override
    public void remove() {
        // Clean up entities
    }

    @Override
    public boolean isValid() {
        // Check if entities still exist
    }

    @Override
    public String serialize() {
        // Convert to string for saving
        return "world;x;y;z;face";
    }
}
```


### Step 2: Create Your Block Type
```java
public class MyBlockType implements BlockType {
    private final Atom plugin;

    public MyBlockType(Atom plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "myblock";  // Must match getBlockType()
    }

    @Override
    public String getDisplayName() {
        return "§6My Awesome Block";
    }

    @Override
    public Material getItemMaterial() {
        return Material.IRON_BLOCK;  // What item to use
    }

    @Override
    public String[] getLore() {
        return new String[]{"§7A cool custom block"};
    }

    @Override
    public CustomBlock createBlock(Location spawn, Location block, BlockFace face) {
        return new MyBlock(spawn, block, face);
    }

    @Override
    public CustomBlock deserialize(String data) {
        // Parse your serialized data and return a new MyBlock
    }

    @Override
    public boolean requiresUpdate() {
        return true;  // Does it need to update every tick?
    }
}
```


### Step 3: Register It
In `CustomBlockManager.java`, add this line to `registerBlockTypes()`:
```java
registry.register(new MyBlockType(plugin));
```


### Step 4: (Optional) Add a Command
In `CogCommand.java`, just change `"cog"` to your block's identifier:
```java
plugin.getBlockManager().giveBlockItem(player, "myblock");
```


---

## Key Concepts

### **CustomBlock** 
- Lives in the world
- Has behavior and state
- Can be saved and loaded

### **BlockType** 
- Creates new blocks
- Defines how the block looks as an item
- Handles serialization

### **CustomBlockRegistry** 
- Keeps track of all block types
- Looks up blocks by identifier

### **CustomBlockManager** 
- Handles placement events
- Updates all blocks every tick
- Manages interactions

### **CustomBlockDataManager** 
- Saves blocks to `blocks.yml`
- Loads blocks on server start

---

## 📝 Summary

**To add a new custom block:**
1. Create a class extending `CustomBlock` (the block's behavior)
2. Create a class implementing `BlockType` (how to create it)
3. Register it in `CustomBlockManager`
4. Done! 🎉

The system handles everything else automatically:
- ✅ Item creation
- ✅ Placement detection
- ✅ Saving/loading
- ✅ Tick updates
- ✅ Removal

**That's it!** Look at `Cog.java` and `CogBlockType.java` for a complete example.