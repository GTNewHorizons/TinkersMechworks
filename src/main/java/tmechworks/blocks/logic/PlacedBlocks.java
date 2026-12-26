package tmechworks.blocks.logic;

import java.util.Arrays;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Remembers which block variant a drawbridge placed at each extension. */
class PlacedBlocks {

    /** Only used on the server. */
    static final String TAG = "PlacedBlocks";

    // Extensions 1 to 64. Null when unknown, empty when nothing was placed.
    private final NBTTagCompound[] placed = new NBTTagCompound[65];

    void record(int extension, ItemStack stack, World world, int x, int y, int z) {
        placed[extension] = null;
        if (world.isAirBlock(x, y, z)) {
            placed[extension] = new NBTTagCompound();
        } else if (Item.getItemFromBlock(world.getBlock(x, y, z)) == stack.getItem()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag("Item", getItemData(stack));
            tag.setTag("Variant", getVariant(stack, getOwnDrop(stack, world, x, y, z), world, x, y, z));
            tag.setInteger("Metadata", world.getBlockMetadata(x, y, z));
            placed[extension] = tag;
        }
        // Some blocks turn into another one for a while, such as a powered redstone lamp. Those stay unknown.
    }

    /** Expects a block that belongs to the item in the stack. */
    boolean matches(int extension, ItemStack stack, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        ItemStack drop = getOwnDrop(stack, world, x, y, z);
        NBTTagCompound tag = placed[extension];
        if (te != null && stack.hasTagCompound()) {
            if (drop == null || !drop.hasTagCompound()) return false;
            if (tag == null && !ItemStack.areItemStackTagsEqual(drop, stack)) return false;
        }

        int metadata = world.getBlockMetadata(x, y, z);
        if (tag != null) {
            if (!tag.getCompoundTag("Item").equals(getItemData(stack))) return false;
            if (te == null && tag.getInteger("Metadata") == metadata) return true;
            return tag.getCompoundTag("Variant").equals(getVariant(stack, drop, world, x, y, z));
        }

        // Unknown, or placed before variants were saved
        if (!stack.getHasSubtypes()) return true;
        if (te == null && metadata == stack.getItem().getMetadata(stack.getItemDamage())) return true;
        if (world.getBlock(x, y, z).getDamageValue(world, x, y, z) == stack.getItemDamage()) return true;
        return drop != null && drop.getItemDamage() == stack.getItemDamage();
    }

    /** Whether the slot can take the stack back. */
    static boolean fits(ItemStack slot, ItemStack stack) {
        return slot == null || slot.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(slot, stack);
    }

    private static NBTTagCompound getItemData(ItemStack stack) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("Name", Item.itemRegistry.getNameForObject(stack.getItem()));
        data.setInteger("Damage", stack.getItemDamage());
        if (stack.hasTagCompound()) data.setTag("Tag", stack.getTagCompound().copy());
        return data;
    }

    /**
     * Unlike raw metadata, these values ignore rotation and other block states. Metadata only counts when none of them
     * identify the item. The drop covers blocks that keep their type in a tile entity.
     */
    private static NBTTagCompound getVariant(ItemStack stack, ItemStack drop, World world, int x, int y, int z) {
        int picked = world.getBlock(x, y, z).getDamageValue(world, x, y, z);
        int dropped = drop == null ? picked : drop.getItemDamage();
        NBTTagCompound variant = new NBTTagCompound();
        variant.setInteger("Picked", picked);
        variant.setInteger("Dropped", dropped);
        if (drop != null) variant.setString("Name", drop.getUnlocalizedName());
        if (drop != null && drop.hasTagCompound() && stack.hasTagCompound()) {
            variant.setTag("Tag", drop.getTagCompound().copy());
        }
        if (picked != stack.getItemDamage() && dropped != stack.getItemDamage()) {
            variant.setInteger("Metadata", world.getBlockMetadata(x, y, z));
        }
        return variant;
    }

    /** Returns the drop with the same item as the stack, or null. */
    private static ItemStack getOwnDrop(ItemStack stack, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        // Asking for drops can have side effects, so only do it where it's needed
        if (te == null || te instanceof IInventory) return null;
        for (ItemStack drop : world.getBlock(x, y, z).getDrops(world, x, y, z, world.getBlockMetadata(x, y, z), 0)) {
            if (drop != null && drop.getItem() == stack.getItem()) return drop;
        }
        return null;
    }

    void readFromNBT(NBTTagCompound tags) {
        Arrays.fill(placed, null);
        NBTTagList list = tags.getTagList(TAG, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int extension = entry.getByte("Extension");
            if (extension > 0 && extension < placed.length) placed[extension] = entry.getCompoundTag("Placed");
        }
    }

    void writeToNBT(NBTTagCompound tags) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < placed.length; i++) {
            if (placed[i] == null) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Extension", (byte) i);
            entry.setTag("Placed", placed[i]);
            list.appendTag(entry);
        }
        tags.setTag(TAG, list);
    }
}
