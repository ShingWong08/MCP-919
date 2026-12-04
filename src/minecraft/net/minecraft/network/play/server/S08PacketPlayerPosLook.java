package net.minecraft.network.play.server;

import java.io.IOException;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.INetHandlerPlayClient;

public class S08PacketPlayerPosLook implements Packet<INetHandlerPlayClient>
{
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private Set<S08PacketPlayerPosLook.EnumFlags> flags;

    public S08PacketPlayerPosLook()
    {
    }

    public S08PacketPlayerPosLook(
        double xIn, double yIn, double zIn, float yawIn, float pitchIn, Set<S08PacketPlayerPosLook.EnumFlags> set
    )
    {
        this.x = xIn;
        this.y = yIn;
        this.z = zIn;
        this.yaw = yawIn;
        this.pitch = pitchIn;
        this.flags = set;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException
    {
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.yaw = buf.readFloat();
        this.pitch = buf.readFloat();
        this.flags = S08PacketPlayerPosLook.EnumFlags.unpackFlags(buf.readUnsignedByte());
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException
    {
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeFloat(this.yaw);
        buf.writeFloat(this.pitch);
        buf.writeByte(S08PacketPlayerPosLook.EnumFlags.packFlags(this.flags));
    }

    public void processPacket(INetHandlerPlayClient handler)
    {
        handler.handlePlayerPosLook(this);
    }

    public double getX()
    {
        return this.x;
    }

    public double getY()
    {
        return this.y;
    }

    public double getZ()
    {
        return this.z;
    }

    public float getYaw()
    {
        return this.yaw;
    }

    public float getPitch()
    {
        return this.pitch;
    }

    public Set<S08PacketPlayerPosLook.EnumFlags> getFlags()
    {
        return this.flags;
    }

    public enum EnumFlags
    {
        X(0),
        Y(1),
        Z(2),
        Y_ROT(3),
        X_ROT(4);

        private int bitIndex;

        EnumFlags(int bitIndex)
        {
            this.bitIndex = bitIndex;
        }

        private int getMask()
        {
            return 1 << this.bitIndex;
        }

        private boolean isSet(int packedFlags)
        {
            return (packedFlags & this.getMask()) == this.getMask();
        }

        public static Set<S08PacketPlayerPosLook.EnumFlags> unpackFlags(int packedFlags)
        {
            Set<S08PacketPlayerPosLook.EnumFlags> set = EnumSet.noneOf(S08PacketPlayerPosLook.EnumFlags.class);

            for (S08PacketPlayerPosLook.EnumFlags s08packetplayerposlook$enumflags : values())
            {
                if (s08packetplayerposlook$enumflags.isSet(packedFlags))
                {
                    set.add(s08packetplayerposlook$enumflags);
                }
            }

            return set;
        }

        public static int packFlags(Set<S08PacketPlayerPosLook.EnumFlags> set)
        {
            int packedFlags = 0;

            for (S08PacketPlayerPosLook.EnumFlags s08packetplayerposlook$enumflags : set)
            {
                packedFlags |= s08packetplayerposlook$enumflags.getMask();
            }

            return packedFlags;
        }
    }
}
