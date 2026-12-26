package tmechworks.network.packet;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import mantle.common.network.AbstractPacket;
import tmechworks.blocks.logic.AdvancedDrawbridgeLogic;
import tmechworks.blocks.logic.DrawbridgeLogic;
import tmechworks.inventory.AdvancedDrawbridgeContainer;
import tmechworks.inventory.DrawbridgeContainer;

public class PacketDrawbridge extends AbstractPacket {

    public byte direction;

    public PacketDrawbridge() {

    }

    public PacketDrawbridge(byte direction) {
        this.direction = direction;
    }

    @Override
    public void encodeInto(ChannelHandlerContext ctx, ByteBuf buffer) {
        buffer.writeByte(direction);
    }

    @Override
    public void decodeInto(ChannelHandlerContext ctx, ByteBuf buffer) {
        // -1 is ignored by the handler
        direction = buffer.readableBytes() == 1 ? buffer.readByte() : -1;
    }

    @Override
    public void handleClientSide(EntityPlayer player) {

    }

    @Override
    public void handleServerSide(EntityPlayer player) {
        // Ask the same way vanilla does, other mods can keep a screen open from further away
        if (direction < 0 || direction > 4 || !ForgeHooks.canInteractWith(player, player.openContainer)) {
            return;
        }

        if (player.openContainer instanceof DrawbridgeContainer) {
            DrawbridgeLogic logic = ((DrawbridgeContainer) player.openContainer).logic;
            if (isStillThere(player.worldObj, logic)) {
                logic.setPlacementDirection(direction);
                logic.markDirty();
            }
        } else if (player.openContainer instanceof AdvancedDrawbridgeContainer) {
            AdvancedDrawbridgeLogic logic = ((AdvancedDrawbridgeContainer) player.openContainer).logic;
            if (isStillThere(player.worldObj, logic)) {
                logic.setPlacementDirection(direction);
            }
        }
    }

    private static boolean isStillThere(World world, TileEntity tile) {
        return world.blockExists(tile.xCoord, tile.yCoord, tile.zCoord)
                && world.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) == tile;
    }

}
