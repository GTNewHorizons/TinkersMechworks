package tmechworks.blocks.logic;

import java.util.Arrays;
import java.util.Objects;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Remembers which block variant a drawbridge placed at each extension. */
class PlacedBlocks {

    private static final String TAG = "PlacedVariants";
    private static final int UNKNOWN = Integer.MIN_VALUE;

    private final int[] variants = new int[65]; // Extensions 1 to 64

    PlacedBlocks() {
        Arrays.fill(variants, UNKNOWN);
    }

    void record(int extension, ItemStack stack, World world, int x, int y, int z) {
        variants[extension] = getVariant(stack, world, x, y, z);
    }

    /** Expects a block that belongs to the item in the stack. */
    boolean matches(int extension, ItemStack stack, World world, int x, int y, int z) {
        if (variants[extension] != UNKNOWN) return variants[extension] == getVariant(stack, world, x, y, z);

        // Placed before variants were saved
        if (!stack.getHasSubtypes()) return true;
        if (world.getBlock(x, y, z).getDamageValue(world, x, y, z) == stack.getItemDamage()) return true;
        ItemStack drop = getOwnDrop(stack, world, x, y, z);
        return drop != null && drop.getItemDamage() == stack.getItemDamage();
    }

    /**
     * Unlike raw metadata, these values ignore rotation and other block states. Metadata only counts when none of them
     * identify the item. The name covers blocks that keep their type in the item's NBT, without comparing the rest of
     * it.
     */
    private static int getVariant(ItemStack stack, World world, int x, int y, int z) {
        int picked = world.getBlock(x, y, z).getDamageValue(world, x, y, z);
        ItemStack drop = getOwnDrop(stack, world, x, y, z);
        int dropped = drop == null ? picked : drop.getItemDamage();
        String name = (drop == null ? stack : drop).getUnlocalizedName();
        boolean identified = picked == stack.getItemDamage() || dropped == stack.getItemDamage();
        return Objects.hash(picked, dropped, name, identified ? 0 : world.getBlockMetadata(x, y, z));
    }

    /** Returns the drop with the same item as the stack, or null. */
    private static ItemStack getOwnDrop(ItemStack stack, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        // Asking for drops can have side effects, such as emptying an inventory, so only do it where it's needed
        if (te == null || te instanceof IInventory) return null;
        for (ItemStack drop : world.getBlock(x, y, z).getDrops(world, x, y, z, world.getBlockMetadata(x, y, z), 0)) {
            if (drop != null && drop.getItem() == stack.getItem()) return drop;
        }
        return null;
    }

    void readFromNBT(NBTTagCompound tags) {
        Arrays.fill(variants, UNKNOWN);
        int[] saved = tags.getIntArray(TAG);
        System.arraycopy(saved, 0, variants, 0, Math.min(saved.length, variants.length));
    }

    void writeToNBT(NBTTagCompound tags) {
        tags.setIntArray(TAG, variants.clone());
    }
}
