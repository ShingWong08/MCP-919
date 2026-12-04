package net.minecraft.world.chunk.storage;

import com.google.common.collect.Lists;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.List;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.server.MinecraftServer;

public class RegionFile
{
    private static final byte[] emptySector = new byte[4096];
    private final File fileName;
    private RandomAccessFile dataFile;
    private final int[] offsets = new int[1024];
    private final int[] chunkTimestamps = new int[1024];
    private List<Boolean> sectorFree;
    private int sizeDelta;
    private long lastModified;

    public RegionFile(File fileNameIn)
    {
        this.fileName = fileNameIn;
        this.sizeDelta = 0;

        try
        {
            if (fileNameIn.exists())
            {
                this.lastModified = fileNameIn.lastModified();
            }

            this.dataFile = new RandomAccessFile(fileNameIn, "rw");

            if (this.dataFile.length() < 4096L)
            {
                for (int index = 0; index < 1024; index++)
                {
                    this.dataFile.writeInt(0);
                }

                for (int timestampEntry = 0; timestampEntry < 1024; timestampEntry++)
                {
                    this.dataFile.writeInt(0);
                }

                this.sizeDelta += 8192;
            }

            if ((this.dataFile.length() & 4095L) != 0L)
            {
                for (int paddingByte = 0; paddingByte < (this.dataFile.length() & 4095L); paddingByte++)
                {
                    this.dataFile.write(0);
                }
            }

            int sectorCount = (int)this.dataFile.length() / 4096;
            this.sectorFree = Lists.newArrayListWithCapacity(sectorCount);

            for (int sectorIndex = 0; sectorIndex < sectorCount; sectorIndex++)
            {
                this.sectorFree.add(true);
            }

            this.sectorFree.set(0, false);
            this.sectorFree.set(1, false);
            this.dataFile.seek(0L);

            for (int chunkSlot = 0; chunkSlot < 1024; chunkSlot++)
            {
                int chunkOffset = this.dataFile.readInt();
                this.offsets[chunkSlot] = chunkOffset;

                if (chunkOffset != 0 && (chunkOffset >> 8) + (chunkOffset & 0xFF) <= this.sectorFree.size())
                {
                    for (int usedSector = 0; usedSector < (chunkOffset & 0xFF); usedSector++)
                    {
                        this.sectorFree.set((chunkOffset >> 8) + usedSector, false);
                    }
                }
            }

            for (int timestampIndex = 0; timestampIndex < 1024; timestampIndex++)
            {
                int timestamp = this.dataFile.readInt();
                this.chunkTimestamps[timestampIndex] = timestamp;
            }
        }
        catch (IOException ioException)
        {
            ioException.printStackTrace();
        }
    }

    public synchronized DataInputStream getChunkDataInputStream(int x, int z)
    {
        if (this.outOfBounds(x, z))
        {
            return null;
        }

        try
        {
            int offset = this.getOffset(x, z);

            if (offset == 0)
            {
                return null;
            }
            else
            {
                int sectorNumber = offset >> 8;
                int sectorCount = offset & 0xFF;

                if (sectorNumber + sectorCount > this.sectorFree.size())
                {
                    return null;
                }
                else
                {
                    this.dataFile.seek(sectorNumber * 4096);
                    int dataLength = this.dataFile.readInt();

                    if (dataLength > 4096 * sectorCount)
                    {
                        return null;
                    }
                    else if (dataLength <= 0)
                    {
                        return null;
                    }
                    else
                    {
                        byte compressionType = this.dataFile.readByte();

                        if (compressionType == 1)
                        {
                            byte[] bytes = new byte[dataLength - 1];
                            this.dataFile.read(bytes);
                            return new DataInputStream(new BufferedInputStream(new GZIPInputStream(new ByteArrayInputStream(bytes))));
                        }
                        else if (compressionType == 2)
                        {
                            byte[] zlibData = new byte[dataLength - 1];
                            this.dataFile.read(zlibData);
                            return new DataInputStream(new BufferedInputStream(new InflaterInputStream(new ByteArrayInputStream(zlibData))));
                        }
                        else
                        {
                            return null;
                        }
                    }
                }
            }
        }
        catch (IOException ioException)
        {
            return null;
        }
    }

    public DataOutputStream getChunkDataOutputStream(int x, int z)
    {
        return this.outOfBounds(x, z)
               ? null
               : new DataOutputStream(new DeflaterOutputStream(new RegionFile.ChunkBuffer(x, z)));
    }

    protected synchronized void write(int x, int z, byte[] data, int length)
    {
        try
        {
            int offset = this.getOffset(x, z);
            int sectorNumber = offset >> 8;
            int allocatedSectors = offset & 0xFF;
            int sectorsNeeded = (length + 5) / 4096 + 1;

            if (sectorsNeeded >= 256)
            {
                return;
            }

            if (sectorNumber != 0 && allocatedSectors == sectorsNeeded)
            {
                this.write(sectorNumber, data, length);
            }
            else
            {
                for (int index = 0; index < allocatedSectors; index++)
                {
                    this.sectorFree.set(sectorNumber + index, true);
                }

                int freeRunStart = this.sectorFree.indexOf(true);
                int freeRunLength = 0;

                if (freeRunStart != -1)
                {
                    for (int sectorIndex = freeRunStart; sectorIndex < this.sectorFree.size(); sectorIndex++)
                    {
                        if (freeRunLength != 0)
                        {
                            if (this.sectorFree.get(sectorIndex))
                            {
                                freeRunLength++;
                            }
                            else
                            {
                                freeRunLength = 0;
                            }
                        }
                        else if (this.sectorFree.get(sectorIndex))
                        {
                            freeRunStart = sectorIndex;
                            freeRunLength = 1;
                        }

                        if (freeRunLength >= sectorsNeeded)
                        {
                            break;
                        }
                    }
                }

                if (freeRunLength >= sectorsNeeded)
                {
                    sectorNumber = freeRunStart;
                    this.setOffset(x, z, sectorNumber << 8 | sectorsNeeded);

                    for (int claimedSector = 0; claimedSector < sectorsNeeded; claimedSector++)
                    {
                        this.sectorFree.set(sectorNumber + claimedSector, false);
                    }

                    this.write(sectorNumber, data, length);
                }
                else
                {
                    this.dataFile.seek(this.dataFile.length());
                    sectorNumber = this.sectorFree.size();

                    for (int appendedSector = 0; appendedSector < sectorsNeeded; appendedSector++)
                    {
                        this.dataFile.write(emptySector);
                        this.sectorFree.add(false);
                    }

                    this.sizeDelta += 4096 * sectorsNeeded;
                    this.write(sectorNumber, data, length);
                    this.setOffset(x, z, sectorNumber << 8 | sectorsNeeded);
                }
            }

            this.setChunkTimestamp(x, z, (int)(MinecraftServer.getCurrentTimeMillis() / 1000L));
        }
        catch (IOException ioException)
        {
            ioException.printStackTrace();
        }
    }

    private void write(int sectorNumber, byte[] data, int length) throws IOException
    {
        this.dataFile.seek(sectorNumber * 4096);
        this.dataFile.writeInt(length + 1);
        this.dataFile.writeByte(2);
        this.dataFile.write(data, 0, length);
    }

    private boolean outOfBounds(int x, int z)
    {
        return x < 0 || x >= 32 || z < 0 || z >= 32;
    }

    private int getOffset(int x, int z)
    {
        return this.offsets[x + z * 32];
    }

    public boolean isChunkSaved(int x, int z)
    {
        return this.getOffset(x, z) != 0;
    }

    private void setOffset(int x, int z, int offset) throws IOException
    {
        this.offsets[x + z * 32] = offset;
        this.dataFile.seek((x + z * 32) * 4);
        this.dataFile.writeInt(offset);
    }

    private void setChunkTimestamp(int x, int z, int timestamp) throws IOException
    {
        this.chunkTimestamps[x + z * 32] = timestamp;
        this.dataFile.seek(4096 + (x + z * 32) * 4);
        this.dataFile.writeInt(timestamp);
    }

    public void close() throws IOException
    {
        if (this.dataFile != null)
        {
            this.dataFile.close();
        }
    }

    class ChunkBuffer extends ByteArrayOutputStream
    {
        private int chunkX;
        private int chunkZ;

        public ChunkBuffer(int x, int z)
        {
            super(8096);
            this.chunkX = x;
            this.chunkZ = z;
        }

        @Override
        public void close() throws IOException
        {
            RegionFile.this.write(this.chunkX, this.chunkZ, this.buf, this.count);
        }
    }
}
