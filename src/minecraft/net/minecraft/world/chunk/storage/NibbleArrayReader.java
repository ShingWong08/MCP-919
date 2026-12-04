package net.minecraft.world.chunk.storage;

public class NibbleArrayReader
{
    public final byte[] data;
    private final int depthBits;
    private final int depthBitsPlusFour;

    public NibbleArrayReader(byte[] dataIn, int depthBitsIn)
    {
        this.data = dataIn;
        this.depthBits = depthBitsIn;
        this.depthBitsPlusFour = depthBitsIn + 4;
    }

    public int get(int x, int y, int z)
    {
        int nibbleIndex = x << this.depthBitsPlusFour | z << this.depthBits | y;
        int byteIndex = nibbleIndex >> 1;
        int nibbleHalf = nibbleIndex & 1;
        return nibbleHalf == 0 ? this.data[byteIndex] & 15 : this.data[byteIndex] >> 4 & 15;
    }
}
