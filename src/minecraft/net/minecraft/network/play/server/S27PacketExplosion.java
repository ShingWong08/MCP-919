package net.minecraft.network.play.server;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.List;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.INetHandlerPlayClient;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;

public class S27PacketExplosion implements Packet<INetHandlerPlayClient>
{
    private double posX;
    private double posY;
    private double posZ;
    private float strength;
    private List<BlockPos> affectedBlockPositions;
    private float motionX;
    private float motionY;
    private float motionZ;

    public S27PacketExplosion()
    {
    }

    public S27PacketExplosion(double posX, double y, double z, float strengthIn, List<BlockPos> affectedBlocksIn, Vec3 playerKnockback)
    {
        this.posX = posX;
        this.posY = y;
        this.posZ = z;
        this.strength = strengthIn;
        this.affectedBlockPositions = Lists.newArrayList(affectedBlocksIn);

        if (playerKnockback != null)
        {
            this.motionX = (float)playerKnockback.xCoord;
            this.motionY = (float)playerKnockback.yCoord;
            this.motionZ = (float)playerKnockback.zCoord;
        }
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException
    {
        this.posX = buf.readFloat();
        this.posY = buf.readFloat();
        this.posZ = buf.readFloat();
        this.strength = buf.readFloat();
        int affectedBlockCount = buf.readInt();
        this.affectedBlockPositions = Lists.newArrayListWithCapacity(affectedBlockCount);
        int posX = (int)this.posX;
        int posY = (int)this.posY;
        int posZ = (int)this.posZ;

        for (int index = 0; index < affectedBlockCount; index++)
        {
            int x = buf.readByte() + posX;
            int y = buf.readByte() + posY;
            int z = buf.readByte() + posZ;
            this.affectedBlockPositions.add(new BlockPos(x, y, z));
        }

        this.motionX = buf.readFloat();
        this.motionY = buf.readFloat();
        this.motionZ = buf.readFloat();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException
    {
        buf.writeFloat((float)this.posX);
        buf.writeFloat((float)this.posY);
        buf.writeFloat((float)this.posZ);
        buf.writeFloat(this.strength);
        buf.writeInt(this.affectedBlockPositions.size());
        int posX = (int)this.posX;
        int posY = (int)this.posY;
        int posZ = (int)this.posZ;

        for (BlockPos blockPos : this.affectedBlockPositions)
        {
            int p_writeByte_1_ = blockPos.getX() - posX;
            int p_writeByte_1_2 = blockPos.getY() - posY;
            int p_writeByte_1_3 = blockPos.getZ() - posZ;
            buf.writeByte(p_writeByte_1_);
            buf.writeByte(p_writeByte_1_2);
            buf.writeByte(p_writeByte_1_3);
        }

        buf.writeFloat(this.motionX);
        buf.writeFloat(this.motionY);
        buf.writeFloat(this.motionZ);
    }

    public void processPacket(INetHandlerPlayClient handler)
    {
        handler.handleExplosion(this);
    }

    /**
     * Returns the X knockback motion given to the player by the explosion.
     */
    public float getMotionX()
    {
        return this.motionX;
    }

    /**
     * Returns the Y knockback motion given to the player by the explosion.
     */
    public float getMotionY()
    {
        return this.motionY;
    }

    /**
     * Returns the Z knockback motion given to the player by the explosion.
     */
    public float getMotionZ()
    {
        return this.motionZ;
    }

    public double getX()
    {
        return this.posX;
    }

    public double getY()
    {
        return this.posY;
    }

    public double getZ()
    {
        return this.posZ;
    }

    public float getStrength()
    {
        return this.strength;
    }

    public List<BlockPos> getAffectedBlockPositions()
    {
        return this.affectedBlockPositions;
    }
}
