package net.minecraft.item;

import com.google.common.collect.HashMultiset;
import com.google.common.collect.Iterables;
import com.google.common.collect.Multiset;
import com.google.common.collect.Multisets;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockStone;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.network.Packet;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.MapData;

public class ItemMap extends ItemMapBase
{
    protected ItemMap()
    {
        this.setHasSubtypes(true);
    }

    public static MapData loadMapData(int mapId, World worldIn)
    {
        String dataID = "map_" + mapId;
        MapData mapData = (MapData)worldIn.loadItemData(MapData.class, dataID);

        if (mapData == null)
        {
            mapData = new MapData(dataID);
            worldIn.setItemData(dataID, mapData);
        }

        return mapData;
    }

    public MapData getMapData(ItemStack stack, World worldIn)
    {
        String dataID = "map_" + stack.getMetadata();
        MapData mapData = (MapData)worldIn.loadItemData(MapData.class, dataID);

        if (mapData == null && !worldIn.isRemote)
        {
            stack.setItemDamage(worldIn.getUniqueDataId("map"));
            dataID = "map_" + stack.getMetadata();
            mapData = new MapData(dataID);
            mapData.scale = 3;
            mapData.calculateMapCenter(worldIn.getWorldInfo().getSpawnX(), worldIn.getWorldInfo().getSpawnZ(), mapData.scale);
            mapData.dimension = (byte)worldIn.provider.getDimensionId();
            mapData.markDirty();
            worldIn.setItemData(dataID, mapData);
        }

        return mapData;
    }

    public void updateMapData(World worldIn, Entity viewer, MapData data)
    {
        if (worldIn.provider.getDimensionId() == data.dimension && viewer instanceof EntityPlayer)
        {
            int blocksPerPixel = 1 << data.scale;
            int xCenter = data.xCenter;
            int zCenter = data.zCenter;
            int viewerPixelX = MathHelper.floor_double(viewer.posX - xCenter) / blocksPerPixel + 64;
            int viewerPixelZ = MathHelper.floor_double(viewer.posZ - zCenter) / blocksPerPixel + 64;
            int viewRadius = 128 / blocksPerPixel;

            if (worldIn.provider.getHasNoSky())
            {
                viewRadius /= 2;
            }

            MapData.MapInfo mapdata$mapinfo = data.getMapInfo((EntityPlayer)viewer);
            mapdata$mapinfo.step++;
            boolean hasChanged = false;

            for (int index = viewerPixelX - viewRadius + 1; index < viewerPixelX + viewRadius; index++)
            {
                if ((index & 15) == (mapdata$mapinfo.step & 15) || hasChanged)
                {
                    hasChanged = false;
                    double previousHeight = 0.0;

                    for (int pixelZ = viewerPixelZ - viewRadius - 1; pixelZ < viewerPixelZ + viewRadius; pixelZ++)
                    {
                        if (index >= 0 && pixelZ >= -1 && index < 128 && pixelZ < 128)
                        {
                            int pixelDistanceX = index - viewerPixelX;
                            int pixelDistanceZ = pixelZ - viewerPixelZ;
                            boolean isNearEdge = pixelDistanceX * pixelDistanceX + pixelDistanceZ * pixelDistanceZ > (viewRadius - 2) * (viewRadius - 2);
                            int x = (xCenter / blocksPerPixel + index - 64) * blocksPerPixel;
                            int z = (zCenter / blocksPerPixel + pixelZ - 64) * blocksPerPixel;
                            Multiset<MapColor> multiset = HashMultiset.create();
                            Chunk chunk = worldIn.getChunkFromBlockCoords(new BlockPos(x, 0, z));

                            if (!chunk.isEmpty())
                            {
                                int chunkLocalX = x & 15;
                                int chunkLocalZ = z & 15;
                                int liquidDepth = 0;
                                double averageHeight = 0.0;

                                if (worldIn.provider.getHasNoSky())
                                {
                                    int positionHash = x + z * 231871;
                                    positionHash = positionHash * positionHash * 31287121 + positionHash * 11;

                                    if ((positionHash >> 20 & 1) == 0)
                                    {
                                        multiset.add(
                                            Blocks.dirt
                                            .getMapColor(Blocks.dirt.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.DIRT)),
                                            10
                                        );
                                    }
                                    else
                                    {
                                        multiset.add(
                                            Blocks.stone
                                            .getMapColor(Blocks.stone.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.STONE)),
                                            100
                                        );
                                    }

                                    averageHeight = 100.0;
                                }
                                else
                                {
                                    BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

                                    for (int sampleX = 0; sampleX < blocksPerPixel; sampleX++)
                                    {
                                        for (int sampleZ = 0; sampleZ < blocksPerPixel; sampleZ++)
                                        {
                                            int surfaceY = chunk.getHeightValue(sampleX + chunkLocalX, sampleZ + chunkLocalZ) + 1;
                                            IBlockState defaultState = Blocks.air.getDefaultState();

                                            if (surfaceY > 1)
                                            {
                                                do
                                                {
                                                    defaultState = chunk.getBlockState(blockpos$mutableblockpos.set(sampleX + chunkLocalX, --surfaceY, sampleZ + chunkLocalZ));
                                                }
                                                while (defaultState.getBlock().getMapColor(defaultState) == MapColor.airColor && surfaceY > 0);

                                                if (surfaceY > 0 && defaultState.getBlock().getMaterial().isLiquid())
                                                {
                                                    int liquidY = surfaceY - 1;
                                                    Block block;

                                                    do
                                                    {
                                                        block = chunk.getBlock(sampleX + chunkLocalX, liquidY--, sampleZ + chunkLocalZ);
                                                        liquidDepth++;
                                                    }
                                                    while (liquidY > 0 && block.getMaterial().isLiquid());
                                                }
                                            }

                                            averageHeight += (double)surfaceY / (blocksPerPixel * blocksPerPixel);
                                            multiset.add(defaultState.getBlock().getMapColor(defaultState));
                                        }
                                    }
                                }

                                liquidDepth /= blocksPerPixel * blocksPerPixel;
                                double shadeValue = (averageHeight - previousHeight) * 4.0 / (blocksPerPixel + 4) + ((index + pixelZ & 1) - 0.5) * 0.4;
                                int brightness = 1;

                                if (shadeValue > 0.6)
                                {
                                    brightness = 2;
                                }

                                if (shadeValue < -0.6)
                                {
                                    brightness = 0;
                                }

                                MapColor first = Iterables.getFirst(Multisets.copyHighestCountFirst(multiset), MapColor.airColor);

                                if (first == MapColor.waterColor)
                                {
                                    shadeValue = liquidDepth * 0.1 + (index + pixelZ & 1) * 0.2;
                                    brightness = 1;

                                    if (shadeValue < 0.5)
                                    {
                                        brightness = 2;
                                    }

                                    if (shadeValue > 0.9)
                                    {
                                        brightness = 0;
                                    }
                                }

                                previousHeight = averageHeight;

                                if (pixelZ >= 0 && pixelDistanceX * pixelDistanceX + pixelDistanceZ * pixelDistanceZ < viewRadius * viewRadius && (!isNearEdge || (index + pixelZ & 1) != 0))
                                {
                                    byte oldColor = data.colors[index + pixelZ * 128];
                                    byte newColor = (byte)(first.colorIndex * 4 + brightness);

                                    if (oldColor != newColor)
                                    {
                                        data.colors[index + pixelZ * 128] = newColor;
                                        data.updateMapData(index, pixelZ);
                                        hasChanged = true;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void onUpdate(ItemStack stack, World worldIn, Entity entityIn, int itemSlot, boolean isSelected)
    {
        if (!worldIn.isRemote)
        {
            MapData mapData = this.getMapData(stack, worldIn);

            if (entityIn instanceof EntityPlayer)
            {
                EntityPlayer entityPlayer = (EntityPlayer)entityIn;
                mapData.updateVisiblePlayers(entityPlayer, stack);
            }

            if (isSelected)
            {
                this.updateMapData(worldIn, entityIn, mapData);
            }
        }
    }

    @Override
    public Packet createMapDataPacket(ItemStack stack, World worldIn, EntityPlayer player)
    {
        return this.getMapData(stack, worldIn).getMapPacket(stack, worldIn, player);
    }

    @Override
    public void onCreated(ItemStack stack, World worldIn, EntityPlayer playerIn)
    {
        if (stack.hasTagCompound() && stack.getTagCompound().getBoolean("map_is_scaling"))
        {
            MapData mapData = Items.filled_map.getMapData(stack, worldIn);
            stack.setItemDamage(worldIn.getUniqueDataId("map"));
            MapData scaledMapData = new MapData("map_" + stack.getMetadata());
            scaledMapData.scale = (byte)(mapData.scale + 1);

            if (scaledMapData.scale > 4)
            {
                scaledMapData.scale = 4;
            }

            scaledMapData.calculateMapCenter(mapData.xCenter, mapData.zCenter, scaledMapData.scale);
            scaledMapData.dimension = mapData.dimension;
            scaledMapData.markDirty();
            worldIn.setItemData("map_" + stack.getMetadata(), scaledMapData);
        }
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer playerIn, List<String> tooltip, boolean advanced)
    {
        MapData mapData = this.getMapData(stack, playerIn.worldObj);

        if (advanced)
        {
            if (mapData == null)
            {
                tooltip.add("Unknown map");
            }
            else
            {
                tooltip.add("Scaling at 1:" + (1 << mapData.scale));
                tooltip.add("(Level " + mapData.scale + "/" + 4 + ")");
            }
        }
    }
}
