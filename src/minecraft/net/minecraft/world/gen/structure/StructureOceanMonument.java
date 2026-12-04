package net.minecraft.world.gen.structure;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

public class StructureOceanMonument extends MapGenStructure
{
    private int spacing = 32;
    private int separation = 5;
    public static final List<BiomeGenBase> WATER_BIOMES = Arrays.asList(
            BiomeGenBase.ocean, BiomeGenBase.deepOcean, BiomeGenBase.river, BiomeGenBase.frozenOcean, BiomeGenBase.frozenRiver
        );
    private static final List<BiomeGenBase.SpawnListEntry> MONUMENT_ENEMIES = Lists.newArrayList();

    public StructureOceanMonument()
    {
    }

    public StructureOceanMonument(Map<String, String> map)
    {
        this();

        for (Entry<String, String> entry : map.entrySet())
        {
            if (entry.getKey().equals("spacing"))
            {
                this.spacing = MathHelper.parseIntWithDefaultAndMax(entry.getValue(), this.spacing, 1);
            }
            else if (entry.getKey().equals("separation"))
            {
                this.separation = MathHelper.parseIntWithDefaultAndMax(entry.getValue(), this.separation, 1);
            }
        }
    }

    @Override
    public String getStructureName()
    {
        return "Monument";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ)
    {
        int originalChunkX = chunkX;
        int originalChunkZ = chunkZ;

        if (chunkX < 0)
        {
            chunkX -= this.spacing - 1;
        }

        if (chunkZ < 0)
        {
            chunkZ -= this.spacing - 1;
        }

        int seedX = chunkX / this.spacing;
        int seedY = chunkZ / this.spacing;
        Random random = this.worldObj.setRandomSeed(seedX, seedY, 10387313);
        seedX *= this.spacing;
        seedY *= this.spacing;
        seedX += (random.nextInt(this.spacing - this.separation) + random.nextInt(this.spacing - this.separation)) / 2;
        seedY += (random.nextInt(this.spacing - this.separation) + random.nextInt(this.spacing - this.separation)) / 2;
        chunkX = originalChunkX;
        chunkZ = originalChunkZ;

        if (chunkX == seedX && chunkZ == seedY)
        {
            if (this.worldObj.getWorldChunkManager().getBiomeGenerator(new BlockPos(chunkX * 16 + 8, 64, chunkZ * 16 + 8), null) != BiomeGenBase.deepOcean)
            {
                return false;
            }

            boolean isSurroundedByWater = this.worldObj.getWorldChunkManager().areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 29, WATER_BIOMES);

            if (isSurroundedByWater)
            {
                return true;
            }
        }

        return false;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ)
    {
        return new StructureOceanMonument.StartMonument(this.worldObj, this.rand, chunkX, chunkZ);
    }

    public List<BiomeGenBase.SpawnListEntry> getScatteredFeatureSpawnList()
    {
        return MONUMENT_ENEMIES;
    }

    static
    {
        MONUMENT_ENEMIES.add(new BiomeGenBase.SpawnListEntry(EntityGuardian.class, 1, 2, 4));
    }

    public static class StartMonument extends StructureStart
    {
        private Set<ChunkCoordIntPair> processed = Sets.newHashSet();
        private boolean wasCreated;

        public StartMonument()
        {
        }

        public StartMonument(World worldIn, Random random, int chunkX, int chunkZ)
        {
            super(chunkX, chunkZ);
            this.create(worldIn, random, chunkX, chunkZ);
        }

        private void create(World worldIn, Random random, int chunkX, int chunkZ)
        {
            random.setSeed(worldIn.getSeed());
            long seedFactorX = random.nextLong();
            long seedFactorZ = random.nextLong();
            long seedPartX = chunkX * seedFactorX;
            long seedPartZ = chunkZ * seedFactorZ;
            random.setSeed(seedPartX ^ seedPartZ ^ worldIn.getSeed());
            int monumentMinX = chunkX * 16 + 8 - 29;
            int monumentMinZ = chunkZ * 16 + 8 - 29;
            EnumFacing facing = EnumFacing.Plane.HORIZONTAL.random(random);
            this.components.add(new StructureOceanMonumentPieces.MonumentBuilding(random, monumentMinX, monumentMinZ, facing));
            this.updateBoundingBox();
            this.wasCreated = true;
        }

        @Override
        public void generateStructure(World worldIn, Random rand, StructureBoundingBox structurebb)
        {
            if (!this.wasCreated)
            {
                this.components.clear();
                this.create(worldIn, rand, this.getChunkPosX(), this.getChunkPosZ());
            }

            super.generateStructure(worldIn, rand, structurebb);
        }

        @Override
        public boolean isValidForPostProcess(ChunkCoordIntPair pair)
        {
            return this.processed.contains(pair) ? false : super.isValidForPostProcess(pair);
        }

        @Override
        public void notifyPostProcessAt(ChunkCoordIntPair pair)
        {
            super.notifyPostProcessAt(pair);
            this.processed.add(pair);
        }

        @Override
        public void writeToNBT(NBTTagCompound tagCompound)
        {
            super.writeToNBT(tagCompound);
            NBTTagList nbtTagList = new NBTTagList();

            for (ChunkCoordIntPair chunkCoordIntPair : this.processed)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setInteger("X", chunkCoordIntPair.chunkXPos);
                nbtTagCompound.setInteger("Z", chunkCoordIntPair.chunkZPos);
                nbtTagList.appendTag(nbtTagCompound);
            }

            tagCompound.setTag("Processed", nbtTagList);
        }

        @Override
        public void readFromNBT(NBTTagCompound tagCompound)
        {
            super.readFromNBT(tagCompound);

            if (tagCompound.hasKey("Processed", 9))
            {
                NBTTagList tagList = tagCompound.getTagList("Processed", 10);

                for (int index = 0; index < tagList.tagCount(); index++)
                {
                    NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
                    this.processed.add(new ChunkCoordIntPair(compoundTagAt.getInteger("X"), compoundTagAt.getInteger("Z")));
                }
            }
        }
    }
}
