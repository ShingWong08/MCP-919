package net.minecraft.entity.ai;

import java.util.Random;
import net.minecraft.entity.EntityCreature;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

public class RandomPositionGenerator
{
    private static Vec3 staticVector = new Vec3(0.0, 0.0, 0.0);

    public static Vec3 findRandomTarget(EntityCreature entitycreatureIn, int xz, int y)
    {
        return findRandomTargetBlock(entitycreatureIn, xz, y, null);
    }

    public static Vec3 findRandomTargetBlockTowards(EntityCreature entitycreatureIn, int xz, int y, Vec3 targetVec3)
    {
        staticVector = targetVec3.subtract(entitycreatureIn.posX, entitycreatureIn.posY, entitycreatureIn.posZ);
        return findRandomTargetBlock(entitycreatureIn, xz, y, staticVector);
    }

    public static Vec3 findRandomTargetBlockAwayFrom(EntityCreature entitycreatureIn, int xz, int y, Vec3 targetVec3)
    {
        staticVector = new Vec3(entitycreatureIn.posX, entitycreatureIn.posY, entitycreatureIn.posZ).subtract(targetVec3);
        return findRandomTargetBlock(entitycreatureIn, xz, y, staticVector);
    }

    private static Vec3 findRandomTargetBlock(EntityCreature entitycreatureIn, int xz, int y, Vec3 targetVec3)
    {
        Random rng = entitycreatureIn.getRNG();
        boolean foundTarget = false;
        int x = 0;
        int bestY = 0;
        int z = 0;
        float bestWeight = -99999.0F;
        boolean isWithinHomeRange;

        if (entitycreatureIn.hasHome())
        {
            double homeDistanceSq = entitycreatureIn.getHomePosition()
                        .distanceSq(
                            MathHelper.floor_double(entitycreatureIn.posX),
                            MathHelper.floor_double(entitycreatureIn.posY),
                            MathHelper.floor_double(entitycreatureIn.posZ)
                        )
                        + 4.0;
            double homeRange = entitycreatureIn.getMaximumHomeDistance() + xz;
            isWithinHomeRange = homeDistanceSq < homeRange * homeRange;
        }
        else
        {
            isWithinHomeRange = false;
        }

        for (int index = 0; index < 10; index++)
        {
            int candidateX = rng.nextInt(2 * xz + 1) - xz;
            int candidateY = rng.nextInt(2 * y + 1) - y;
            int candidateZ = rng.nextInt(2 * xz + 1) - xz;

            if (targetVec3 == null || !(candidateX * targetVec3.xCoord + candidateZ * targetVec3.zCoord < 0.0))
            {
                if (entitycreatureIn.hasHome() && xz > 1)
                {
                    BlockPos homePosition = entitycreatureIn.getHomePosition();

                    if (entitycreatureIn.posX > homePosition.getX())
                    {
                        candidateX -= rng.nextInt(xz / 2);
                    }
                    else
                    {
                        candidateX += rng.nextInt(xz / 2);
                    }

                    if (entitycreatureIn.posZ > homePosition.getZ())
                    {
                        candidateZ -= rng.nextInt(xz / 2);
                    }
                    else
                    {
                        candidateZ += rng.nextInt(xz / 2);
                    }
                }

                candidateX += MathHelper.floor_double(entitycreatureIn.posX);
                candidateY += MathHelper.floor_double(entitycreatureIn.posY);
                candidateZ += MathHelper.floor_double(entitycreatureIn.posZ);
                BlockPos blockPos = new BlockPos(candidateX, candidateY, candidateZ);

                if (!isWithinHomeRange || entitycreatureIn.isWithinHomeDistanceFromPosition(blockPos))
                {
                    float blockPathWeight = entitycreatureIn.getBlockPathWeight(blockPos);

                    if (blockPathWeight > bestWeight)
                    {
                        bestWeight = blockPathWeight;
                        x = candidateX;
                        bestY = candidateY;
                        z = candidateZ;
                        foundTarget = true;
                    }
                }
            }
        }

        return foundTarget ? new Vec3(x, bestY, z) : null;
    }
}
