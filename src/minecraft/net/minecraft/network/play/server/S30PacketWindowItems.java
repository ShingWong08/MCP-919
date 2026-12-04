package net.minecraft.network.play.server;

import java.io.IOException;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.INetHandlerPlayClient;

public class S30PacketWindowItems implements Packet<INetHandlerPlayClient>
{
    private int windowId;
    private ItemStack[] itemStacks;

    public S30PacketWindowItems()
    {
    }

    public S30PacketWindowItems(int windowIdIn, List<ItemStack> list)
    {
        this.windowId = windowIdIn;
        this.itemStacks = new ItemStack[list.size()];

        for (int index = 0; index < this.itemStacks.length; index++)
        {
            ItemStack itemStack = list.get(index);
            this.itemStacks[index] = itemStack == null ? null : itemStack.copy();
        }
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException
    {
        this.windowId = buf.readUnsignedByte();
        int itemCount = buf.readShort();
        this.itemStacks = new ItemStack[itemCount];

        for (int index = 0; index < itemCount; index++)
        {
            this.itemStacks[index] = buf.readItemStackFromBuffer();
        }
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException
    {
        buf.writeByte(this.windowId);
        buf.writeShort(this.itemStacks.length);

        for (ItemStack itemStack : this.itemStacks)
        {
            buf.writeItemStackToBuffer(itemStack);
        }
    }

    public void processPacket(INetHandlerPlayClient handler)
    {
        handler.handleWindowItems(this);
    }

    /**
     * Returns the ID of the window whose items are sent.
     */
    public int getWindowId()
    {
        return this.windowId;
    }

    public ItemStack[] getItemStacks()
    {
        return this.itemStacks;
    }
}
