package net.minecraft.world.gen.structure;

import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ReportedException;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.MapGenBase;

public abstract class MapGenStructure extends MapGenBase
{
    private MapGenStructureData structureData;
    protected Map<Long, StructureStart> structureMap = Maps.newHashMap();

    public abstract String getStructureName();

    @Override
    protected final void recursiveGenerate(
        World worldIn, final int chunkX, final int chunkZ, int originalX, int originalZ, ChunkPrimer chunkPrimerIn
    )
    {
        this.initializeStructureData(worldIn);

        if (!this.structureMap.containsKey(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ)))
        {
            this.rand.nextInt();

            try
            {
                if (this.canSpawnStructureAtCoords(chunkX, chunkZ))
                {
                    StructureStart structureStart = this.getStructureStart(chunkX, chunkZ);
                    this.structureMap.put(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ), structureStart);
                    this.setStructureStart(chunkX, chunkZ, structureStart);
                }
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Exception preparing structure feature");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Feature being prepared");
                crashReportCategory.addCrashSectionCallable("Is feature chunk", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return MapGenStructure.this.canSpawnStructureAtCoords(chunkX, chunkZ) ? "True" : "False";
                    }
                });
                crashReportCategory.addCrashSection("Chunk location", String.format("%d,%d", chunkX, chunkZ));
                crashReportCategory.addCrashSectionCallable("Chunk pos hash", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return String.valueOf(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ));
                    }
                });
                crashReportCategory.addCrashSectionCallable("Structure type", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return MapGenStructure.this.getClass().getCanonicalName();
                    }
                });
                throw new ReportedException(crashReport);
            }
        }
    }

    public boolean generateStructure(World worldIn, Random randomIn, ChunkCoordIntPair chunkCoord)
    {
        this.initializeStructureData(worldIn);
        int minXIn = (chunkCoord.chunkXPos << 4) + 8;
        int minZIn = (chunkCoord.chunkZPos << 4) + 8;
        boolean generatedAny = false;

        for (StructureStart structureStart : this.structureMap.values())
        {
            if (structureStart.isSizeableStructure() && structureStart.isValidForPostProcess(chunkCoord) && structureStart.getBoundingBox().intersectsWith(minXIn, minZIn, minXIn + 15, minZIn + 15))
            {
                structureStart.generateStructure(worldIn, randomIn, new StructureBoundingBox(minXIn, minZIn, minXIn + 15, minZIn + 15));
                structureStart.notifyPostProcessAt(chunkCoord);
                generatedAny = true;
                this.setStructureStart(structureStart.getChunkPosX(), structureStart.getChunkPosZ(), structureStart);
            }
        }

        return generatedAny;
    }

    public boolean isInsideStructure(BlockPos pos)
    {
        this.initializeStructureData(this.worldObj);
        return this.getStructureAt(pos) != null;
    }

    protected StructureStart getStructureAt(BlockPos pos)
    {
        for (StructureStart structureStart : this.structureMap.values())
        {
            if (structureStart.isSizeableStructure() && structureStart.getBoundingBox().isVecInside(pos))
            {
                for (StructureComponent structureComponent : structureStart.getComponents())
                {
                    if (structureComponent.getBoundingBox().isVecInside(pos))
                    {
                        return structureStart;
                    }
                }
            }
        }

        return null;
    }

    public boolean isPositionInStructure(World worldIn, BlockPos pos)
    {
        this.initializeStructureData(worldIn);

        for (StructureStart structureStart : this.structureMap.values())
        {
            if (structureStart.isSizeableStructure() && structureStart.getBoundingBox().isVecInside(pos))
            {
                return true;
            }
        }

        return false;
    }

    public BlockPos getClosestStrongholdPos(World worldIn, BlockPos pos)
    {
        this.worldObj = worldIn;
        this.initializeStructureData(worldIn);
        this.rand.setSeed(worldIn.getSeed());
        long seedFactorX = this.rand.nextLong();
        long seedFactorZ = this.rand.nextLong();
        long seedPartX = (pos.getX() >> 4) * seedFactorX;
        long seedPartZ = (pos.getZ() >> 4) * seedFactorZ;
        this.rand.setSeed(seedPartX ^ seedPartZ ^ worldIn.getSeed());
        this.recursiveGenerate(worldIn, pos.getX() >> 4, pos.getZ() >> 4, 0, 0, null);
        double closestDistanceSq = Double.MAX_VALUE;
        BlockPos blockPos = null;

        for (StructureStart structureStart : this.structureMap.values())
        {
            if (structureStart.isSizeableStructure())
            {
                StructureComponent structureComponent = structureStart.getComponents().get(0);
                BlockPos boundingBoxCenter = structureComponent.getBoundingBoxCenter();
                double startDistanceSq = boundingBoxCenter.distanceSq(pos);

                if (startDistanceSq < closestDistanceSq)
                {
                    closestDistanceSq = startDistanceSq;
                    blockPos = boundingBoxCenter;
                }
            }
        }

        if (blockPos != null)
        {
            return blockPos;
        }

        List<BlockPos> coordList = this.getCoordList();

        if (coordList != null)
        {
            BlockPos closestCoord = null;

            for (BlockPos coord : coordList)
            {
                double coordDistanceSq = coord.distanceSq(pos);

                if (coordDistanceSq < closestDistanceSq)
                {
                    closestDistanceSq = coordDistanceSq;
                    closestCoord = coord;
                }
            }

            return closestCoord;
        }
        else
        {
            return null;
        }
    }

    protected List<BlockPos> getCoordList()
    {
        return null;
    }

    private void initializeStructureData(World worldIn)
    {
        if (this.structureData == null)
        {
            this.structureData = (MapGenStructureData)worldIn.loadItemData(MapGenStructureData.class, this.getStructureName());

            if (this.structureData == null)
            {
                this.structureData = new MapGenStructureData(this.getStructureName());
                worldIn.setItemData(this.getStructureName(), this.structureData);
            }
            else
            {
                NBTTagCompound tagCompound = this.structureData.getTagCompound();

                for (String key : tagCompound.getKeySet())
                {
                    NBTBase tag = tagCompound.getTag(key);

                    if (tag.getId() == 10)
                    {
                        NBTTagCompound nbtTagCompound = (NBTTagCompound)tag;

                        if (nbtTagCompound.hasKey("ChunkX") && nbtTagCompound.hasKey("ChunkZ"))
                        {
                            int integer = nbtTagCompound.getInteger("ChunkX");
                            int chunkZ = nbtTagCompound.getInteger("ChunkZ");
                            StructureStart structureStart = MapGenStructureIO.getStructureStart(nbtTagCompound, worldIn);

                            if (structureStart != null)
                            {
                                this.structureMap.put(ChunkCoordIntPair.chunkXZ2Int(integer, chunkZ), structureStart);
                            }
                        }
                    }
                }
            }
        }
    }

    private void setStructureStart(int chunkX, int chunkZ, StructureStart start)
    {
        this.structureData.writeInstance(start.writeStructureComponentsToNBT(chunkX, chunkZ), chunkX, chunkZ);
        this.structureData.markDirty();
    }

    protected abstract boolean canSpawnStructureAtCoords(int chunkX, int chunkZ);

    protected abstract StructureStart getStructureStart(int chunkX, int chunkZ);
}
