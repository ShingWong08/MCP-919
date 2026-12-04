package net.minecraft.pathfinding;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;

public abstract class PathNavigate
{
    protected EntityLiving theEntity;
    protected World worldObj;
    protected PathEntity currentPath;
    protected double speed;
    private final IAttributeInstance pathSearchRange;
    private int totalTicks;
    private int ticksAtLastPos;
    private Vec3 lastPosCheck = new Vec3(0.0, 0.0, 0.0);
    private float heightRequirement = 1.0F;
    private final PathFinder pathFinder;

    public PathNavigate(EntityLiving entitylivingIn, World worldIn)
    {
        this.theEntity = entitylivingIn;
        this.worldObj = worldIn;
        this.pathSearchRange = entitylivingIn.getEntityAttribute(SharedMonsterAttributes.followRange);
        this.pathFinder = this.getPathFinder();
    }

    protected abstract PathFinder getPathFinder();

    public void setSpeed(double speedIn)
    {
        this.speed = speedIn;
    }

    public float getPathSearchRange()
    {
        return (float)this.pathSearchRange.getAttributeValue();
    }

    public final PathEntity getPathToXYZ(double x, double y, double z)
    {
        return this.getPathToPos(new BlockPos(MathHelper.floor_double(x), (int)y, MathHelper.floor_double(z)));
    }

    public PathEntity getPathToPos(BlockPos pos)
    {
        if (!this.canNavigate())
        {
            return null;
        }

        float pathSearchRange = this.getPathSearchRange();
        this.worldObj.theProfiler.startSection("pathfind");
        BlockPos blockPos = new BlockPos(this.theEntity);
        int x = (int)(pathSearchRange + 8.0F);
        ChunkCache chunkCache = new ChunkCache(this.worldObj, blockPos.add(-x, -x, -x), blockPos.add(x, x, x), 0);
        PathEntity pathEntity = this.pathFinder.createEntityPathTo(chunkCache, this.theEntity, pos, pathSearchRange);
        this.worldObj.theProfiler.endSection();
        return pathEntity;
    }

    public boolean tryMoveToXYZ(double x, double y, double z, double speedIn)
    {
        PathEntity pathToXYZ = this.getPathToXYZ(MathHelper.floor_double(x), (int)y, MathHelper.floor_double(z));
        return this.setPath(pathToXYZ, speedIn);
    }

    public void setHeightRequirement(float jumpHeight)
    {
        this.heightRequirement = jumpHeight;
    }

    public PathEntity getPathToEntityLiving(Entity entityIn)
    {
        if (!this.canNavigate())
        {
            return null;
        }

        float pathSearchRange = this.getPathSearchRange();
        this.worldObj.theProfiler.startSection("pathfind");
        BlockPos blockPos = new BlockPos(this.theEntity).up();
        int x = (int)(pathSearchRange + 16.0F);
        ChunkCache chunkCache = new ChunkCache(this.worldObj, blockPos.add(-x, -x, -x), blockPos.add(x, x, x), 0);
        PathEntity pathEntity = this.pathFinder.createEntityPathTo(chunkCache, this.theEntity, entityIn, pathSearchRange);
        this.worldObj.theProfiler.endSection();
        return pathEntity;
    }

    public boolean tryMoveToEntityLiving(Entity entityIn, double speedIn)
    {
        PathEntity pathToEntityLiving = this.getPathToEntityLiving(entityIn);
        return pathToEntityLiving != null ? this.setPath(pathToEntityLiving, speedIn) : false;
    }

    public boolean setPath(PathEntity pathentityIn, double speedIn)
    {
        if (pathentityIn == null)
        {
            this.currentPath = null;
            return false;
        }

        if (!pathentityIn.isSamePath(this.currentPath))
        {
            this.currentPath = pathentityIn;
        }

        this.removeSunnyPath();

        if (this.currentPath.getCurrentPathLength() == 0)
        {
            return false;
        }

        this.speed = speedIn;
        Vec3 vec3 = this.getEntityPosition();
        this.ticksAtLastPos = this.totalTicks;
        this.lastPosCheck = vec3;
        return true;
    }

    public PathEntity getPath()
    {
        return this.currentPath;
    }

    public void onUpdateNavigation()
    {
        this.totalTicks++;

        if (!this.noPath())
        {
            if (this.canNavigate())
            {
                this.pathFollow();
            }
            else if (this.currentPath != null && this.currentPath.getCurrentPathIndex() < this.currentPath.getCurrentPathLength())
            {
                Vec3 vec3 = this.getEntityPosition();
                Vec3 vec31 = this.currentPath.getVectorFromIndex(this.theEntity, this.currentPath.getCurrentPathIndex());

                if (vec3.yCoord > vec31.yCoord
                        && !this.theEntity.onGround
                        && MathHelper.floor_double(vec3.xCoord) == MathHelper.floor_double(vec31.xCoord)
                        && MathHelper.floor_double(vec3.zCoord) == MathHelper.floor_double(vec31.zCoord))
                {
                    this.currentPath.setCurrentPathIndex(this.currentPath.getCurrentPathIndex() + 1);
                }
            }

            if (!this.noPath())
            {
                Vec3 vec32 = this.currentPath.getPosition(this.theEntity);

                if (vec32 != null)
                {
                    AxisAlignedBB axisAlignedBB = new AxisAlignedBB(
                        vec32.xCoord, vec32.yCoord, vec32.zCoord, vec32.xCoord, vec32.yCoord, vec32.zCoord
                    )
                    .expand(0.5, 0.5, 0.5);
                    List<AxisAlignedBB> collidingBoundingBoxes = this.worldObj.getCollidingBoundingBoxes(this.theEntity, axisAlignedBB.addCoord(0.0, -1.0, 0.0));
                    double offsetY = -1.0;
                    axisAlignedBB = axisAlignedBB.offset(0.0, 1.0, 0.0);

                    for (AxisAlignedBB collidingBox : collidingBoundingBoxes)
                    {
                        offsetY = collidingBox.calculateYOffset(axisAlignedBB, offsetY);
                    }

                    this.theEntity.getMoveHelper().setMoveTo(vec32.xCoord, vec32.yCoord + offsetY, vec32.zCoord, this.speed);
                }
            }
        }
    }

    protected void pathFollow()
    {
        Vec3 vec3 = this.getEntityPosition();
        int currentPathLength = this.currentPath.getCurrentPathLength();

        for (int index = this.currentPath.getCurrentPathIndex(); index < this.currentPath.getCurrentPathLength(); index++)
        {
            if (this.currentPath.getPathPointFromIndex(index).yCoord != (int)vec3.yCoord)
            {
                currentPathLength = index;
                break;
            }
        }

        float reachDistanceSq = this.theEntity.width * this.theEntity.width * this.heightRequirement;

        for (int pointIndex = this.currentPath.getCurrentPathIndex(); pointIndex < currentPathLength; pointIndex++)
        {
            Vec3 vec31 = this.currentPath.getVectorFromIndex(this.theEntity, pointIndex);

            if (vec3.squareDistanceTo(vec31) < reachDistanceSq)
            {
                this.currentPath.setCurrentPathIndex(pointIndex + 1);
            }
        }

        int sizeX = MathHelper.ceiling_float_int(this.theEntity.width);
        int sizeY = (int)this.theEntity.height + 1;
        int sizeZ = sizeX;

        for (int candidateIndex = currentPathLength - 1; candidateIndex >= this.currentPath.getCurrentPathIndex(); candidateIndex--)
        {
            if (this.isDirectPathBetweenPoints(vec3, this.currentPath.getVectorFromIndex(this.theEntity, candidateIndex), sizeX, sizeY, sizeZ))
            {
                this.currentPath.setCurrentPathIndex(candidateIndex);
                break;
            }
        }

        this.checkForStuck(vec3);
    }

    protected void checkForStuck(Vec3 positionVec3)
    {
        if (this.totalTicks - this.ticksAtLastPos > 100)
        {
            if (positionVec3.squareDistanceTo(this.lastPosCheck) < 2.25)
            {
                this.clearPathEntity();
            }

            this.ticksAtLastPos = this.totalTicks;
            this.lastPosCheck = positionVec3;
        }
    }

    public boolean noPath()
    {
        return this.currentPath == null || this.currentPath.isFinished();
    }

    public void clearPathEntity()
    {
        this.currentPath = null;
    }

    protected abstract Vec3 getEntityPosition();

    protected abstract boolean canNavigate();

    protected boolean isInLiquid()
    {
        return this.theEntity.isInWater() || this.theEntity.isInLava();
    }

    protected void removeSunnyPath()
    {
    }

    protected abstract boolean isDirectPathBetweenPoints(Vec3 posVec31, Vec3 posVec32, int sizeX, int sizeY, int sizeZ);
}
