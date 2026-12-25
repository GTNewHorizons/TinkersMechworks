package tmechworks.blocks.logic;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Remembers which block variant a drawbridge placed at each extension. */
class PlacedBlocks {

    private static final String TAG = "PlacedVariants";
    private static final int UNKNOWN = Integer.MIN_VALUE;

    private final int[] variants = new int[16];

    PlacedBlocks() {
        Arrays.fill(variants, UNKNOWN);
    }

    void record(int extension, ItemStack stack, World world, int x, int y, int z) {
        variants[extension] = getVariant(stack, world, x, y, z);
    }

    /** Expects a block that belongs to the item in the stack. */
    boolean matches(int extension, ItemStack stack, World world, int x, int y, int z) {
        int variant = getVariant(stack, world, x, y, z);
        if (variants[extension] != UNKNOWN) return variant == variants[extension];

        // Placed before variants were saved
        if (!stack.getHasSubtypes()) return true;
        short damage = (short) stack.getItemDamage();
        return (short) (variant >> 16) == damage || (short) variant == damage;
    }

    /**
     * Combines the pick block damage with the dropped damage. Unlike raw metadata, these ignore rotation and other
     * block states, and blocks that keep their type in a tile entity report it in at least one of them.
     */
    private static int getVariant(ItemStack stack, World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int picked = block.getDamageValue(world, x, y, z);
        int dropped = picked;
        for (ItemStack drop : block.getDrops(world, x, y, z, world.getBlockMetadata(x, y, z), 0)) {
            if (drop != null && drop.getItem() == stack.getItem()) {
                dropped = drop.getItemDamage();
                break;
            }
        }
        return picked << 16 | dropped & 0xFFFF;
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
