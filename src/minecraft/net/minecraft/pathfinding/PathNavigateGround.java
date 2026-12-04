package net.minecraft.pathfinding;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.pathfinder.WalkNodeProcessor;

public class PathNavigateGround extends PathNavigate
{
    protected WalkNodeProcessor nodeProcessor;
    private boolean shouldAvoidSun;

    public PathNavigateGround(EntityLiving entitylivingIn, World worldIn)
    {
        super(entitylivingIn, worldIn);
    }

    @Override
    protected PathFinder getPathFinder()
    {
        this.nodeProcessor = new WalkNodeProcessor();
        this.nodeProcessor.setEnterDoors(true);
        return new PathFinder(this.nodeProcessor);
    }

    @Override
    protected boolean canNavigate()
    {
        return this.theEntity.onGround
               || this.getCanSwim() && this.isInLiquid()
               || this.theEntity.isRiding() && this.theEntity instanceof EntityZombie && this.theEntity.ridingEntity instanceof EntityChicken;
    }

    @Override
    protected Vec3 getEntityPosition()
    {
        return new Vec3(this.theEntity.posX, this.getPathablePosY(), this.theEntity.posZ);
    }

    private int getPathablePosY()
    {
        if (this.theEntity.isInWater() && this.getCanSwim())
        {
            int minY = (int)this.theEntity.getEntityBoundingBox().minY;
            Block block = this.worldObj
                          .getBlockState(
                              new BlockPos(MathHelper.floor_double(this.theEntity.posX), minY, MathHelper.floor_double(this.theEntity.posZ))
                          )
                          .getBlock();
            int waterDepth = 0;

            while (block == Blocks.flowing_water || block == Blocks.water)
            {
                block = this.worldObj
                        .getBlockState(
                            new BlockPos(MathHelper.floor_double(this.theEntity.posX), ++minY, MathHelper.floor_double(this.theEntity.posZ))
                        )
                        .getBlock();

                if (++waterDepth > 16)
                {
                    return (int)this.theEntity.getEntityBoundingBox().minY;
                }
            }

            return minY;
        }
        else
        {
            return (int)(this.theEntity.getEntityBoundingBox().minY + 0.5);
        }
    }

    @Override
    protected void removeSunnyPath()
    {
        super.removeSunnyPath();

        if (this.shouldAvoidSun)
        {
            if (this.worldObj
                    .canSeeSky(
                        new BlockPos(
                            MathHelper.floor_double(this.theEntity.posX),
                            (int)(this.theEntity.getEntityBoundingBox().minY + 0.5),
                            MathHelper.floor_double(this.theEntity.posZ)
                        )
                    ))
            {
                return;
            }

            for (int index = 0; index < this.currentPath.getCurrentPathLength(); index++)
            {
                PathPoint pathPoint = this.currentPath.getPathPointFromIndex(index);

                if (this.worldObj.canSeeSky(new BlockPos(pathPoint.xCoord, pathPoint.yCoord, pathPoint.zCoord)))
                {
                    this.currentPath.setCurrentPathLength(index - 1);
                    return;
                }
            }
        }
    }

    @Override
    protected boolean isDirectPathBetweenPoints(Vec3 posVec31, Vec3 posVec32, int sizeX, int sizeY, int sizeZ)
    {
        int x = MathHelper.floor_double(posVec31.xCoord);
        int z = MathHelper.floor_double(posVec31.zCoord);
        double deltaX = posVec32.xCoord - posVec31.xCoord;
        double deltaZ = posVec32.zCoord - posVec31.zCoord;
        double distanceSq = deltaX * deltaX + deltaZ * deltaZ;

        if (distanceSq < 1.0E-8)
        {
            return false;
        }

        double inverseDistance = 1.0 / Math.sqrt(distanceSq);
        deltaX *= inverseDistance;
        deltaZ *= inverseDistance;
        sizeX += 2;
        sizeZ += 2;

        if (!this.isSafeToStandAt(x, (int)posVec31.yCoord, z, sizeX, sizeY, sizeZ, posVec31, deltaX, deltaZ))
        {
            return false;
        }

        sizeX -= 2;
        sizeZ -= 2;
        double stepLengthX = 1.0 / Math.abs(deltaX);
        double stepLengthZ = 1.0 / Math.abs(deltaZ);
        double boundaryDistanceX = x * 1 - posVec31.xCoord;
        double boundaryDistanceZ = z * 1 - posVec31.zCoord;

        if (deltaX >= 0.0)
        {
            boundaryDistanceX++;
        }

        if (deltaZ >= 0.0)
        {
            boundaryDistanceZ++;
        }

        boundaryDistanceX /= deltaX;
        boundaryDistanceZ /= deltaZ;
        int stepX = deltaX < 0.0 ? -1 : 1;
        int stepZ = deltaZ < 0.0 ? -1 : 1;
        int targetX = MathHelper.floor_double(posVec32.xCoord);
        int targetZ = MathHelper.floor_double(posVec32.zCoord);
        int remainingX = targetX - x;
        int remainingZ = targetZ - z;

        while (remainingX * stepX > 0 || remainingZ * stepZ > 0)
        {
            if (boundaryDistanceX < boundaryDistanceZ)
            {
                boundaryDistanceX += stepLengthX;
                x += stepX;
                remainingX = targetX - x;
            }
            else
            {
                boundaryDistanceZ += stepLengthZ;
                z += stepZ;
                remainingZ = targetZ - z;
            }

            if (!this.isSafeToStandAt(x, (int)posVec31.yCoord, z, sizeX, sizeY, sizeZ, posVec31, deltaX, deltaZ))
            {
                return false;
            }
        }

        return true;
    }

    private boolean isSafeToStandAt(
        int x,
        int y,
        int z,
        int sizeX,
        int sizeY,
        int sizeZ,
        Vec3 vec31,
        double directionX,
        double directionZ
    )
    {
        int startX = x - sizeX / 2;
        int startZ = z - sizeZ / 2;

        if (!this.isPositionClear(startX, y, startZ, sizeX, sizeY, sizeZ, vec31, directionX, directionZ))
        {
            return false;
        }

        for (int index = startX; index < startX + sizeX; index++)
        {
            for (int blockZ = startZ; blockZ < startZ + sizeZ; blockZ++)
            {
                double offsetX = index + 0.5 - vec31.xCoord;
                double offsetZ = blockZ + 0.5 - vec31.zCoord;

                if (!(offsetX * directionX + offsetZ * directionZ < 0.0))
                {
                    Block block = this.worldObj.getBlockState(new BlockPos(index, y - 1, blockZ)).getBlock();
                    Material material = block.getMaterial();

                    if (material == Material.air)
                    {
                        return false;
                    }

                    if (material == Material.water && !this.theEntity.isInWater())
                    {
                        return false;
                    }

                    if (material == Material.lava)
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private boolean isPositionClear(
        int x,
        int y,
        int z,
        int sizeX,
        int sizeY,
        int sizeZ,
        Vec3 originPos,
        double directionX,
        double directionZ
    )
    {
        for (BlockPos blockPos : BlockPos.getAllInBox(
                    new BlockPos(x, y, z),
                    new BlockPos(x + sizeX - 1, y + sizeY - 1, z + sizeZ - 1)
                ))
        {
            double offsetX = blockPos.getX() + 0.5 - originPos.xCoord;
            double offsetZ = blockPos.getZ() + 0.5 - originPos.zCoord;

            if (!(offsetX * directionX + offsetZ * directionZ < 0.0))
            {
                Block block = this.worldObj.getBlockState(blockPos).getBlock();

                if (!block.isPassable(this.worldObj, blockPos))
                {
                    return false;
                }
            }
        }

        return true;
    }

    public void setAvoidsWater(boolean avoidsWater)
    {
        this.nodeProcessor.setAvoidsWater(avoidsWater);
    }

    public boolean getAvoidsWater()
    {
        return this.nodeProcessor.getAvoidsWater();
    }

    public void setBreakDoors(boolean canBreakDoors)
    {
        this.nodeProcessor.setBreakDoors(canBreakDoors);
    }

    public void setEnterDoors(boolean par1)
    {
        this.nodeProcessor.setEnterDoors(par1);
    }

    public boolean getEnterDoors()
    {
        return this.nodeProcessor.getEnterDoors();
    }

    public void setCanSwim(boolean canSwim)
    {
        this.nodeProcessor.setCanSwim(canSwim);
    }

    public boolean getCanSwim()
    {
        return this.nodeProcessor.getCanSwim();
    }

    public void setAvoidSun(boolean par1)
    {
        this.shouldAvoidSun = par1;
    }
}
