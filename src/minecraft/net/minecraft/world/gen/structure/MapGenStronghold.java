package net.minecraft.world.gen.structure;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

public class MapGenStronghold extends MapGenStructure
{
    private List<BiomeGenBase> allowedBiomes;
    private boolean ranBiomeCheck;
    private ChunkCoordIntPair[] structureCoords = new ChunkCoordIntPair[3];
    private double distance = 32.0;
    private int spread = 3;

    public MapGenStronghold()
    {
        this.allowedBiomes = Lists.newArrayList();

        for (BiomeGenBase biomeGenBase : BiomeGenBase.getBiomeGenArray())
        {
            if (biomeGenBase != null && biomeGenBase.minHeight > 0.0F)
            {
                this.allowedBiomes.add(biomeGenBase);
            }
        }
    }

    public MapGenStronghold(Map<String, String> map)
    {
        this();

        for (Entry<String, String> entry : map.entrySet())
        {
            if (entry.getKey().equals("distance"))
            {
                this.distance = MathHelper.parseDoubleWithDefaultAndMax(entry.getValue(), this.distance, 1.0);
            }
            else if (entry.getKey().equals("count"))
            {
                this.structureCoords = new ChunkCoordIntPair[MathHelper.parseIntWithDefaultAndMax(entry.getValue(), this.structureCoords.length, 1)];
            }
            else if (entry.getKey().equals("spread"))
            {
                this.spread = MathHelper.parseIntWithDefaultAndMax(entry.getValue(), this.spread, 1);
            }
        }
    }

    @Override
    public String getStructureName()
    {
        return "Stronghold";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ)
    {
        if (!this.ranBiomeCheck)
        {
            Random random = new Random();
            random.setSeed(this.worldObj.getSeed());
            double angle = random.nextDouble() * Math.PI * 2.0;
            int ring = 1;

            for (int index = 0; index < this.structureCoords.length; index++)
            {
                double radius = (1.25 * ring + random.nextDouble()) * (this.distance * ring);
                int x = (int)Math.round(Math.cos(angle) * radius);
                int z = (int)Math.round(Math.sin(angle) * radius);
                BlockPos blockPos = this.worldObj.getWorldChunkManager().findBiomePosition((x << 4) + 8, (z << 4) + 8, 112, this.allowedBiomes, random);

                if (blockPos != null)
                {
                    x = blockPos.getX() >> 4;
                    z = blockPos.getZ() >> 4;
                }

                this.structureCoords[index] = new ChunkCoordIntPair(x, z);
                angle += (Math.PI * 2) * ring / this.spread;

                if (index == this.spread)
                {
                    ring += 2 + random.nextInt(5);
                    this.spread = this.spread + 1 + random.nextInt(2);
                }
            }

            this.ranBiomeCheck = true;
        }

        for (ChunkCoordIntPair chunkCoordIntPair : this.structureCoords)
        {
            if (chunkX == chunkCoordIntPair.chunkXPos && chunkZ == chunkCoordIntPair.chunkZPos)
            {
                return true;
            }
        }

        return false;
    }

    @Override
    protected List<BlockPos> getCoordList()
    {
        List<BlockPos> list = Lists.newArrayList();

        for (ChunkCoordIntPair chunkCoordIntPair : this.structureCoords)
        {
            if (chunkCoordIntPair != null)
            {
                list.add(chunkCoordIntPair.getCenterBlock(64));
            }
        }

        return list;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ)
    {
        MapGenStronghold.Start mapgenstronghold$start = new MapGenStronghold.Start(this.worldObj, this.rand, chunkX, chunkZ);

        while (
            mapgenstronghold$start.getComponents().isEmpty()
            || ((StructureStrongholdPieces.Stairs2)mapgenstronghold$start.getComponents().get(0)).strongholdPortalRoom == null
        )
        {
            mapgenstronghold$start = new MapGenStronghold.Start(this.worldObj, this.rand, chunkX, chunkZ);
        }

        return mapgenstronghold$start;
    }

    public static class Start extends StructureStart
    {
        public Start()
        {
        }

        public Start(World worldIn, Random random, int chunkX, int chunkZ)
        {
            super(chunkX, chunkZ);
            StructureStrongholdPieces.prepareStructurePieces();
            StructureStrongholdPieces.Stairs2 structurestrongholdpieces$stairs2 = new StructureStrongholdPieces.Stairs2(
                0, random, (chunkX << 4) + 2, (chunkZ << 4) + 2
            );
            this.components.add(structurestrongholdpieces$stairs2);
            structurestrongholdpieces$stairs2.buildComponent(structurestrongholdpieces$stairs2, this.components, random);
            List<StructureComponent> pendingChildren = structurestrongholdpieces$stairs2.pendingChildren;

            while (!pendingChildren.isEmpty())
            {
                int childIndex = random.nextInt(pendingChildren.size());
                StructureComponent structureComponent = pendingChildren.remove(childIndex);
                structureComponent.buildComponent(structurestrongholdpieces$stairs2, this.components, random);
            }

            this.updateBoundingBox();
            this.markAvailableHeight(worldIn, random, 10);
        }
    }
}
