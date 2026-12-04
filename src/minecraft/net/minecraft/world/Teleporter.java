package net.minecraft.world;

import com.google.common.collect.Lists;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.LongHashMap;
import net.minecraft.util.MathHelper;

public class Teleporter
{
    private final WorldServer worldServerInstance;
    private final Random random;
    private final LongHashMap<Teleporter.PortalPosition> destinationCoordinateCache = new LongHashMap<>();
    private final List<Long> destinationCoordinateKeys = Lists.newArrayList();

    public Teleporter(WorldServer worldIn)
    {
        this.worldServerInstance = worldIn;
        this.random = new Random(worldIn.getSeed());
    }

    public void placeInPortal(Entity entityIn, float rotationYaw)
    {
        if (this.worldServerInstance.provider.getDimensionId() != 1)
        {
            if (!this.placeInExistingPortal(entityIn, rotationYaw))
            {
                this.makePortal(entityIn);
                this.placeInExistingPortal(entityIn, rotationYaw);
            }
        }
        else
        {
            int x = MathHelper.floor_double(entityIn.posX);
            int y = MathHelper.floor_double(entityIn.posY) - 1;
            int z = MathHelper.floor_double(entityIn.posZ);
            int directionX = 1;
            int directionZ = 0;

            for (int index = -2; index <= 2; index++)
            {
                for (int widthOffset = -2; widthOffset <= 2; widthOffset++)
                {
                    for (int heightOffset = -1; heightOffset < 3; heightOffset++)
                    {
                        int blockX = x + widthOffset * directionX + index * directionZ;
                        int blockY = y + heightOffset;
                        int blockZ = z + widthOffset * directionZ - index * directionX;
                        boolean isFloor = heightOffset < 0;
                        this.worldServerInstance
                        .setBlockState(new BlockPos(blockX, blockY, blockZ), isFloor ? Blocks.obsidian.getDefaultState() : Blocks.air.getDefaultState());
                    }
                }
            }

            entityIn.setLocationAndAngles(x, y, z, entityIn.rotationYaw, 0.0F);
            entityIn.motionX = entityIn.motionY = entityIn.motionZ = 0.0;
        }
    }

    public boolean placeInExistingPortal(Entity entityIn, float rotationYaw)
    {
        int searchRadius = 128;
        double nearestDistanceSq = -1.0;
        int x = MathHelper.floor_double(entityIn.posX);
        int z = MathHelper.floor_double(entityIn.posZ);
        boolean shouldCache = true;
        BlockPos blockPos = BlockPos.ORIGIN;
        long cacheKey = ChunkCoordIntPair.chunkXZ2Int(x, z);

        if (this.destinationCoordinateCache.containsItem(cacheKey))
        {
            Teleporter.PortalPosition teleporter$portalposition = this.destinationCoordinateCache.getValueByKey(cacheKey);
            nearestDistanceSq = 0.0;
            blockPos = teleporter$portalposition;
            teleporter$portalposition.lastUpdateTime = this.worldServerInstance.getTotalWorldTime();
            shouldCache = false;
        }
        else
        {
            BlockPos entityPos = new BlockPos(entityIn);

            for (int index = -128; index <= 128; index++)
            {
                for (int offsetZ = -128; offsetZ <= 128; offsetZ++)
                {
                    BlockPos searchPos = entityPos.add(index, this.worldServerInstance.getActualHeight() - 1 - entityPos.getY(), offsetZ);

                    while (searchPos.getY() >= 0)
                    {
                        BlockPos belowPos = searchPos.down();

                        if (this.worldServerInstance.getBlockState(searchPos).getBlock() == Blocks.portal)
                        {
                            while (this.worldServerInstance.getBlockState(belowPos = searchPos.down()).getBlock() == Blocks.portal)
                            {
                                searchPos = belowPos;
                            }

                            double distanceSq = searchPos.distanceSq(entityPos);

                            if (nearestDistanceSq < 0.0 || distanceSq < nearestDistanceSq)
                            {
                                nearestDistanceSq = distanceSq;
                                blockPos = searchPos;
                            }
                        }

                        searchPos = belowPos;
                    }
                }
            }
        }

        if (nearestDistanceSq >= 0.0)
        {
            if (shouldCache)
            {
                this.destinationCoordinateCache.add(cacheKey, new Teleporter.PortalPosition(blockPos, this.worldServerInstance.getTotalWorldTime()));
                this.destinationCoordinateKeys.add(cacheKey);
            }

            double targetX = blockPos.getX() + 0.5;
            double y = blockPos.getY() + 0.5;
            double targetZ = blockPos.getZ() + 0.5;
            BlockPattern.PatternHelper blockpattern$patternhelper = Blocks.portal.createPatternHelper(this.worldServerInstance, blockPos);
            boolean isNegativeDirection = blockpattern$patternhelper.getFinger().rotateY().getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE;
            double widthAxisPos = blockpattern$patternhelper.getFinger().getAxis() == EnumFacing.Axis.X
                        ? blockpattern$patternhelper.getPos().getZ()
                        : blockpattern$patternhelper.getPos().getX();
            y = blockpattern$patternhelper.getPos().getY() + 1
                 - entityIn.getLastPortalVec().yCoord * blockpattern$patternhelper.getHeight();

            if (isNegativeDirection)
            {
                widthAxisPos++;
            }

            if (blockpattern$patternhelper.getFinger().getAxis() == EnumFacing.Axis.X)
            {
                targetZ = widthAxisPos
                     + (1.0 - entityIn.getLastPortalVec().xCoord)
                     * blockpattern$patternhelper.getWidth()
                     * blockpattern$patternhelper.getFinger().rotateY().getAxisDirection().getOffset();
            }
            else
            {
                targetX = widthAxisPos
                     + (1.0 - entityIn.getLastPortalVec().xCoord)
                     * blockpattern$patternhelper.getWidth()
                     * blockpattern$patternhelper.getFinger().rotateY().getAxisDirection().getOffset();
            }

            float xToXFactor = 0.0F;
            float zToZFactor = 0.0F;
            float xToZFactor = 0.0F;
            float zToXFactor = 0.0F;

            if (blockpattern$patternhelper.getFinger().getOpposite() == entityIn.getTeleportDirection())
            {
                xToXFactor = 1.0F;
                zToZFactor = 1.0F;
            }
            else if (blockpattern$patternhelper.getFinger().getOpposite() == entityIn.getTeleportDirection().getOpposite())
            {
                xToXFactor = -1.0F;
                zToZFactor = -1.0F;
            }
            else if (blockpattern$patternhelper.getFinger().getOpposite() == entityIn.getTeleportDirection().rotateY())
            {
                xToZFactor = 1.0F;
                zToXFactor = -1.0F;
            }
            else
            {
                xToZFactor = -1.0F;
                zToXFactor = 1.0F;
            }

            double motionX = entityIn.motionX;
            double motionZ = entityIn.motionZ;
            entityIn.motionX = motionX * xToXFactor + motionZ * zToXFactor;
            entityIn.motionZ = motionX * xToZFactor + motionZ * zToZFactor;
            entityIn.rotationYaw = rotationYaw
                                        - entityIn.getTeleportDirection().getOpposite().getHorizontalIndex() * 90
                                        + blockpattern$patternhelper.getFinger().getHorizontalIndex() * 90;
            entityIn.setLocationAndAngles(targetX, y, targetZ, entityIn.rotationYaw, entityIn.rotationPitch);
            return true;
        }
        else
        {
            return false;
        }
    }

    public boolean makePortal(Entity entityIn)
    {
        int searchRadius = 16;
        double bestDistanceSq = -1.0;
        int entityX = MathHelper.floor_double(entityIn.posX);
        int entityY = MathHelper.floor_double(entityIn.posY);
        int entityZ = MathHelper.floor_double(entityIn.posZ);
        int bestX = entityX;
        int bestY = entityY;
        int bestZ = entityZ;
        int bestDirection = 0;
        int startDirection = this.random.nextInt(4);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = entityX - searchRadius; index <= entityX + searchRadius; index++)
        {
            double deltaX = index + 0.5 - entityIn.posX;

            for (int searchZ = entityZ - searchRadius; searchZ <= entityZ + searchRadius; searchZ++)
            {
                double deltaZ = searchZ + 0.5 - entityIn.posZ;
                label296:

                for (int searchY = this.worldServerInstance.getActualHeight() - 1; searchY >= 0; searchY--)
                {
                    if (this.worldServerInstance.isAirBlock(blockpos$mutableblockpos.set(index, searchY, searchZ)))
                    {
                        while (searchY > 0 && this.worldServerInstance.isAirBlock(blockpos$mutableblockpos.set(index, searchY - 1, searchZ)))
                        {
                            searchY--;
                        }

                        for (int direction = startDirection; direction < startDirection + 4; direction++)
                        {
                            int candidateStepX = direction % 2;
                            int candidateStepZ = 1 - candidateStepX;

                            if (direction % 4 >= 2)
                            {
                                candidateStepX = -candidateStepX;
                                candidateStepZ = -candidateStepZ;
                            }

                            for (int depthOffset = 0; depthOffset < 3; depthOffset++)
                            {
                                for (int widthOffset = 0; widthOffset < 4; widthOffset++)
                                {
                                    for (int heightOffset = -1; heightOffset < 4; heightOffset++)
                                    {
                                        int xIn = index + (widthOffset - 1) * candidateStepX + depthOffset * candidateStepZ;
                                        int yIn = searchY + heightOffset;
                                        int zIn = searchZ + (widthOffset - 1) * candidateStepZ - depthOffset * candidateStepX;
                                        blockpos$mutableblockpos.set(xIn, yIn, zIn);

                                        if (heightOffset < 0 && !this.worldServerInstance.getBlockState(blockpos$mutableblockpos).getBlock().getMaterial().isSolid()
                                                || heightOffset >= 0 && !this.worldServerInstance.isAirBlock(blockpos$mutableblockpos))
                                        {
                                            continue label296;
                                        }
                                    }
                                }
                            }

                            double deltaY = searchY + 0.5 - entityIn.posY;
                            double distanceSq = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;

                            if (bestDistanceSq < 0.0 || distanceSq < bestDistanceSq)
                            {
                                bestDistanceSq = distanceSq;
                                bestX = index;
                                bestY = searchY;
                                bestZ = searchZ;
                                bestDirection = direction % 4;
                            }
                        }
                    }
                }
            }
        }

        if (bestDistanceSq < 0.0)
        {
            for (int fallbackX = entityX - searchRadius; fallbackX <= entityX + searchRadius; fallbackX++)
            {
                double fallbackDeltaX = fallbackX + 0.5 - entityIn.posX;

                for (int fallbackZ = entityZ - searchRadius; fallbackZ <= entityZ + searchRadius; fallbackZ++)
                {
                    double fallbackDeltaZ = fallbackZ + 0.5 - entityIn.posZ;
                    label233:

                    for (int fallbackY = this.worldServerInstance.getActualHeight() - 1; fallbackY >= 0; fallbackY--)
                    {
                        if (this.worldServerInstance.isAirBlock(blockpos$mutableblockpos.set(fallbackX, fallbackY, fallbackZ)))
                        {
                            while (fallbackY > 0 && this.worldServerInstance.isAirBlock(blockpos$mutableblockpos.set(fallbackX, fallbackY - 1, fallbackZ)))
                            {
                                fallbackY--;
                            }

                            for (int fallbackDirection = startDirection; fallbackDirection < startDirection + 2; fallbackDirection++)
                            {
                                int fallbackStepX = fallbackDirection % 2;
                                int fallbackStepZ = 1 - fallbackStepX;

                                for (int fallbackWidthOffset = 0; fallbackWidthOffset < 4; fallbackWidthOffset++)
                                {
                                    for (int fallbackHeightOffset = -1; fallbackHeightOffset < 4; fallbackHeightOffset++)
                                    {
                                        int fallbackCheckX = fallbackX + (fallbackWidthOffset - 1) * fallbackStepX;
                                        int fallbackCheckY = fallbackY + fallbackHeightOffset;
                                        int fallbackCheckZ = fallbackZ + (fallbackWidthOffset - 1) * fallbackStepZ;
                                        blockpos$mutableblockpos.set(fallbackCheckX, fallbackCheckY, fallbackCheckZ);

                                        if (fallbackHeightOffset < 0 && !this.worldServerInstance.getBlockState(blockpos$mutableblockpos).getBlock().getMaterial().isSolid()
                                                || fallbackHeightOffset >= 0 && !this.worldServerInstance.isAirBlock(blockpos$mutableblockpos))
                                        {
                                            continue label233;
                                        }
                                    }
                                }

                                double fallbackDeltaY = fallbackY + 0.5 - entityIn.posY;
                                double fallbackDistanceSq = fallbackDeltaX * fallbackDeltaX + fallbackDeltaY * fallbackDeltaY + fallbackDeltaZ * fallbackDeltaZ;

                                if (bestDistanceSq < 0.0 || fallbackDistanceSq < bestDistanceSq)
                                {
                                    bestDistanceSq = fallbackDistanceSq;
                                    bestX = fallbackX;
                                    bestY = fallbackY;
                                    bestZ = fallbackZ;
                                    bestDirection = fallbackDirection % 2;
                                }
                            }
                        }
                    }
                }
            }
        }

        int portalDirection = bestDirection;
        int portalX = bestX;
        int portalY = bestY;
        int portalZ = bestZ;
        int portalStepX = portalDirection % 2;
        int portalStepZ = 1 - portalStepX;

        if (portalDirection % 4 >= 2)
        {
            portalStepX = -portalStepX;
            portalStepZ = -portalStepZ;
        }

        if (bestDistanceSq < 0.0)
        {
            bestY = MathHelper.clamp_int(bestY, 70, this.worldServerInstance.getActualHeight() - 10);
            portalY = bestY;

            for (int platformDepthOffset = -1; platformDepthOffset <= 1; platformDepthOffset++)
            {
                for (int platformWidthOffset = 1; platformWidthOffset < 3; platformWidthOffset++)
                {
                    for (int platformHeightOffset = -1; platformHeightOffset < 3; platformHeightOffset++)
                    {
                        int x = portalX + (platformWidthOffset - 1) * portalStepX + platformDepthOffset * portalStepZ;
                        int y = portalY + platformHeightOffset;
                        int z = portalZ + (platformWidthOffset - 1) * portalStepZ - platformDepthOffset * portalStepX;
                        boolean isPlatformFloor = platformHeightOffset < 0;
                        this.worldServerInstance
                        .setBlockState(new BlockPos(x, y, z), isPlatformFloor ? Blocks.obsidian.getDefaultState() : Blocks.air.getDefaultState());
                    }
                }
            }
        }

        IBlockState blockState = Blocks.portal
                                  .getDefaultState()
                                  .withProperty(BlockPortal.AXIS, portalStepX != 0 ? EnumFacing.Axis.X : EnumFacing.Axis.Z);

        for (int placementPass = 0; placementPass < 4; placementPass++)
        {
            for (int frameWidthOffset = 0; frameWidthOffset < 4; frameWidthOffset++)
            {
                for (int frameHeightOffset = -1; frameHeightOffset < 4; frameHeightOffset++)
                {
                    int frameX = portalX + (frameWidthOffset - 1) * portalStepX;
                    int frameY = portalY + frameHeightOffset;
                    int frameZ = portalZ + (frameWidthOffset - 1) * portalStepZ;
                    boolean isFrameEdge = frameWidthOffset == 0 || frameWidthOffset == 3 || frameHeightOffset == -1 || frameHeightOffset == 3;
                    this.worldServerInstance.setBlockState(new BlockPos(frameX, frameY, frameZ), isFrameEdge ? Blocks.obsidian.getDefaultState() : blockState, 2);
                }
            }

            for (int notifyWidthOffset = 0; notifyWidthOffset < 4; notifyWidthOffset++)
            {
                for (int notifyHeightOffset = -1; notifyHeightOffset < 4; notifyHeightOffset++)
                {
                    int notifyX = portalX + (notifyWidthOffset - 1) * portalStepX;
                    int notifyY = portalY + notifyHeightOffset;
                    int notifyZ = portalZ + (notifyWidthOffset - 1) * portalStepZ;
                    BlockPos blockPos = new BlockPos(notifyX, notifyY, notifyZ);
                    this.worldServerInstance.notifyNeighborsOfStateChange(blockPos, this.worldServerInstance.getBlockState(blockPos).getBlock());
                }
            }
        }

        return true;
    }

    public void removeStalePortalLocations(long worldTime)
    {
        if (worldTime % 100L == 0L)
        {
            Iterator<Long> iterator = this.destinationCoordinateKeys.iterator();
            long oldestAllowedTime = worldTime - 300L;

            while (iterator.hasNext())
            {
                Long olong = iterator.next();
                Teleporter.PortalPosition teleporter$portalposition = this.destinationCoordinateCache.getValueByKey(olong);

                if (teleporter$portalposition == null || teleporter$portalposition.lastUpdateTime < oldestAllowedTime)
                {
                    iterator.remove();
                    this.destinationCoordinateCache.remove(olong);
                }
            }
        }
    }

    public class PortalPosition extends BlockPos
    {
        public long lastUpdateTime;

        public PortalPosition(BlockPos pos, long lastUpdate)
        {
            super(pos.getX(), pos.getY(), pos.getZ());
            this.lastUpdateTime = lastUpdate;
        }
    }
}
