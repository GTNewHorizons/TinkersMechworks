package tmechworks.blocks.logic;

import java.util.Arrays;
import java.util.Objects;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Remembers which block variant a drawbridge placed at each extension. */
class PlacedBlocks {

    private static final String VARIANTS_TAG = "PlacedVariants";
    private static final String METADATA_TAG = "PlacedMetadata";
    private static final int UNKNOWN = Integer.MIN_VALUE;
    private static final int NOT_PLACED = UNKNOWN + 1;

    // Extensions 1 to 64
    private final int[] variants = new int[65];
    private final int[] metadata = new int[65];

    PlacedBlocks() {
        Arrays.fill(variants, UNKNOWN);
    }

    void record(int extension, ItemStack stack, World world, int x, int y, int z) {
        if (world.isAirBlock(x, y, z)) {
            variants[extension] = NOT_PLACED;
        } else if (Item.getItemFromBlock(world.getBlock(x, y, z)) == stack.getItem()) {
            variants[extension] = getVariant(stack, getOwnDrop(stack, world, x, y, z), world, x, y, z);
        } else {
            // Some blocks turn into another one for a while, such as a powered redstone lamp
            variants[extension] = UNKNOWN;
        }
        metadata[extension] = world.getBlockMetadata(x, y, z);
    }

    /** Expects a block that belongs to the item in the stack. */
    boolean matches(int extension, ItemStack stack, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        ItemStack drop = getOwnDrop(stack, world, x, y, z);
        int variant = variants[extension];
        if (te != null && stack.hasTagCompound()) {
            if (drop == null || !drop.hasTagCompound()) return false;
            if (variant == UNKNOWN && !ItemStack.areItemStackTagsEqual(drop, stack)) return false;
        }

        if (variant == NOT_PLACED) return false;
        if (variant != UNKNOWN) {
            if (te == null && metadata[extension] == world.getBlockMetadata(x, y, z)) return true;
            return variant == getVariant(stack, drop, world, x, y, z);
        }

        // Not recorded, or placed before variants were saved
        if (!stack.getHasSubtypes()) return true;
        int placedMetadata = stack.getItem().getMetadata(stack.getItemDamage());
        if (te == null && world.getBlockMetadata(x, y, z) == placedMetadata) return true;
        if (world.getBlock(x, y, z).getDamageValue(world, x, y, z) == stack.getItemDamage()) return true;
        return drop != null && drop.getItemDamage() == stack.getItemDamage();
    }

    /**
     * Unlike raw metadata, these values ignore rotation and other block states. Metadata only counts when none of them
     * identify the item. The drop covers blocks that keep their type in a tile entity.
     */
    private static int getVariant(ItemStack stack, ItemStack drop, World world, int x, int y, int z) {
        int picked = world.getBlock(x, y, z).getDamageValue(world, x, y, z);
        int dropped = drop == null ? picked : drop.getItemDamage();
        String name = (drop == null ? stack : drop).getUnlocalizedName();
        NBTTagCompound tag = drop != null && stack.hasTagCompound() ? drop.getTagCompound() : null;
        boolean identified = picked == stack.getItemDamage() || dropped == stack.getItemDamage();
        return Objects.hash(picked, dropped, name, tag, identified ? 0 : world.getBlockMetadata(x, y, z));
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
        Arrays.fill(variants, UNKNOWN);
        int[] savedVariants = tags.getIntArray(VARIANTS_TAG);
        int[] savedMetadata = tags.getIntArray(METADATA_TAG);
        if (savedVariants.length != variants.length || savedMetadata.length != metadata.length) return;
        System.arraycopy(savedVariants, 0, variants, 0, variants.length);
        System.arraycopy(savedMetadata, 0, metadata, 0, metadata.length);
    }

    void writeToNBT(NBTTagCompound tags) {
        tags.setIntArray(VARIANTS_TAG, variants.clone());
        tags.setIntArray(METADATA_TAG, metadata.clone());
    }
}
