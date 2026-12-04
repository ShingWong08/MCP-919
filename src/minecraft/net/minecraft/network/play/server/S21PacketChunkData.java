package net.minecraft.network.play.server;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.List;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.INetHandlerPlayClient;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

public class S21PacketChunkData implements Packet<INetHandlerPlayClient>
{
    private int chunkX;
    private int chunkZ;
    private S21PacketChunkData.Extracted extractedData;
    private boolean fullChunk;

    public S21PacketChunkData()
    {
    }

    public S21PacketChunkData(Chunk chunkIn, boolean fullChunk, int sectionMask)
    {
        this.chunkX = chunkIn.xPosition;
        this.chunkZ = chunkIn.zPosition;
        this.fullChunk = fullChunk;
        this.extractedData = getExtractedData(chunkIn, fullChunk, !chunkIn.getWorld().provider.getHasNoSky(), sectionMask);
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException
    {
        this.chunkX = buf.readInt();
        this.chunkZ = buf.readInt();
        this.fullChunk = buf.readBoolean();
        this.extractedData = new S21PacketChunkData.Extracted();
        this.extractedData.dataSize = buf.readShort();
        this.extractedData.data = buf.readByteArray();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException
    {
        buf.writeInt(this.chunkX);
        buf.writeInt(this.chunkZ);
        buf.writeBoolean(this.fullChunk);
        buf.writeShort((short)(this.extractedData.dataSize & 65535));
        buf.writeByteArray(this.extractedData.data);
    }

    public void processPacket(INetHandlerPlayClient handler)
    {
        handler.handleChunkData(this);
    }

    public byte[] getExtractedDataBytes()
    {
        return this.extractedData.data;
    }

    /**
     * Returns the byte size of chunk data for the given number of sections, with optional sky light and biome data.
     */
    protected static int calculateDataSize(int sectionCount, boolean hasSkylight, boolean includeBiomes)
    {
        int blockDataSize = sectionCount * 2 * 16 * 16 * 16;
        int blockLightSize = sectionCount * 16 * 16 * 16 / 2;
        int skyLightSize = hasSkylight ? sectionCount * 16 * 16 * 16 / 2 : 0;
        int biomeSize = includeBiomes ? 256 : 0;
        return blockDataSize + blockLightSize + skyLightSize + biomeSize;
    }

    public static S21PacketChunkData.Extracted getExtractedData(Chunk chunk, boolean isFullChunk, boolean hasSkylight, int sectionMask)
    {
        ExtendedBlockStorage[] blockStorageArray = chunk.getBlockStorageArray();
        S21PacketChunkData.Extracted s21packetchunkdata$extracted = new S21PacketChunkData.Extracted();
        List<ExtendedBlockStorage> list = Lists.newArrayList();

        for (int index = 0; index < blockStorageArray.length; index++)
        {
            ExtendedBlockStorage extendedBlockStorage = blockStorageArray[index];

            if (extendedBlockStorage != null && (!isFullChunk || !extendedBlockStorage.isEmpty()) && (sectionMask & 1 << index) != 0)
            {
                s21packetchunkdata$extracted.dataSize |= 1 << index;
                list.add(extendedBlockStorage);
            }
        }

        s21packetchunkdata$extracted.data = new byte[calculateDataSize(
                Integer.bitCount(s21packetchunkdata$extracted.dataSize), hasSkylight, isFullChunk
            )];
        int writeIndex = 0;

        for (ExtendedBlockStorage blockDataSection : list)
        {
            char[] data = blockDataSection.getData();

            for (char blockStateId : data)
            {
                s21packetchunkdata$extracted.data[writeIndex++] = (byte)(blockStateId & 0xFF);
                s21packetchunkdata$extracted.data[writeIndex++] = (byte)(blockStateId >> '\b' & 0xFF);
            }
        }

        for (ExtendedBlockStorage blockLightSection : list)
        {
            writeIndex = appendBytes(blockLightSection.getBlocklightArray().getData(), s21packetchunkdata$extracted.data, writeIndex);
        }

        if (hasSkylight)
        {
            for (ExtendedBlockStorage skyLightSection : list)
            {
                writeIndex = appendBytes(skyLightSection.getSkylightArray().getData(), s21packetchunkdata$extracted.data, writeIndex);
            }
        }

        if (isFullChunk)
        {
            appendBytes(chunk.getBiomeArray(), s21packetchunkdata$extracted.data, writeIndex);
        }

        return s21packetchunkdata$extracted;
    }

    /**
     * Copies a byte array into the destination array at the given offset and returns the offset after it.
     */
    private static int appendBytes(byte[] bytes, byte[] destination, int offset)
    {
        System.arraycopy(bytes, 0, destination, offset, bytes.length);
        return offset + bytes.length;
    }

    public int getChunkX()
    {
        return this.chunkX;
    }

    public int getChunkZ()
    {
        return this.chunkZ;
    }

    public int getExtractedSize()
    {
        return this.extractedData.dataSize;
    }

    /**
     * Returns whether this packet carries a full chunk including biome data.
     */
    public boolean isFullChunk()
    {
        return this.fullChunk;
    }

    public static class Extracted
    {
        public byte[] data;
        public int dataSize;
    }
}
