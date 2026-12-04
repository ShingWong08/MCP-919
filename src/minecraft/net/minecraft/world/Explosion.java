package net.minecraft.world;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

public class Explosion
{
    private final boolean isFlaming;
    private final boolean isSmoking;
    private final Random explosionRNG = new Random();
    private final World worldObj;
    private final double explosionX;
    private final double explosionY;
    private final double explosionZ;
    private final Entity exploder;
    private final float explosionSize;
    private final List<BlockPos> affectedBlockPositions = Lists.newArrayList();
    private final Map<EntityPlayer, Vec3> playerKnockbackMap = Maps.newHashMap();

    public Explosion(
        World worldIn, Entity entityIn, double x, double y, double z, float size, List<BlockPos> affectedPositions
    )
    {
        this(worldIn, entityIn, x, y, z, size, false, true, affectedPositions);
    }

    public Explosion(
        World worldIn,
        Entity entityIn,
        double x,
        double y,
        double z,
        float size,
        boolean flaming,
        boolean smoking,
        List<BlockPos> affectedPositions
    )
    {
        this(worldIn, entityIn, x, y, z, size, flaming, smoking);
        this.affectedBlockPositions.addAll(affectedPositions);
    }

    public Explosion(
        World worldIn,
        Entity entityIn,
        double x,
        double y,
        double z,
        float size,
        boolean flaming,
        boolean smoking
    )
    {
        this.worldObj = worldIn;
        this.exploder = entityIn;
        this.explosionSize = size;
        this.explosionX = x;
        this.explosionY = y;
        this.explosionZ = z;
        this.isFlaming = flaming;
        this.isSmoking = smoking;
    }

    public void doExplosionA()
    {
        Set<BlockPos> set = Sets.newHashSet();
        int raysPerAxis = 16;

        for (int index = 0; index < 16; index++)
        {
            for (int gridY = 0; gridY < 16; gridY++)
            {
                for (int gridZ = 0; gridZ < 16; gridZ++)
                {
                    if (index == 0 || index == 15 || gridY == 0 || gridY == 15 || gridZ == 0 || gridZ == 15)
                    {
                        double rayDirX = index / 15.0F * 2.0F - 1.0F;
                        double rayDirY = gridY / 15.0F * 2.0F - 1.0F;
                        double rayDirZ = gridZ / 15.0F * 2.0F - 1.0F;
                        double rayLength = Math.sqrt(rayDirX * rayDirX + rayDirY * rayDirY + rayDirZ * rayDirZ);
                        rayDirX /= rayLength;
                        rayDirY /= rayLength;
                        rayDirZ /= rayLength;
                        float explosionPower = this.explosionSize * (0.7F + this.worldObj.rand.nextFloat() * 0.6F);
                        double explosionX = this.explosionX;
                        double explosionY = this.explosionY;
                        double explosionZ = this.explosionZ;
                        float stepSize = 0.3F;

                        while (explosionPower > 0.0F)
                        {
                            BlockPos blockPos = new BlockPos(explosionX, explosionY, explosionZ);
                            IBlockState blockState = this.worldObj.getBlockState(blockPos);

                            if (blockState.getBlock().getMaterial() != Material.air)
                            {
                                float resistance = this.exploder != null
                                           ? this.exploder.getExplosionResistance(this, this.worldObj, blockPos, blockState)
                                           : blockState.getBlock().getExplosionResistance(null);
                                explosionPower -= (resistance + 0.3F) * 0.3F;
                            }

                            if (explosionPower > 0.0F && (this.exploder == null || this.exploder.verifyExplosion(this, this.worldObj, blockPos, blockState, explosionPower)))
                            {
                                set.add(blockPos);
                            }

                            explosionX += rayDirX * 0.3F;
                            explosionY += rayDirY * 0.3F;
                            explosionZ += rayDirZ * 0.3F;
                            explosionPower -= 0.22500001F;
                        }
                    }
                }
            }
        }

        this.affectedBlockPositions.addAll(set);
        float damageRadius = this.explosionSize * 2.0F;
        int minX = MathHelper.floor_double(this.explosionX - damageRadius - 1.0);
        int maxX = MathHelper.floor_double(this.explosionX + damageRadius + 1.0);
        int minY = MathHelper.floor_double(this.explosionY - damageRadius - 1.0);
        int maxY = MathHelper.floor_double(this.explosionY + damageRadius + 1.0);
        int minZ = MathHelper.floor_double(this.explosionZ - damageRadius - 1.0);
        int maxZ = MathHelper.floor_double(this.explosionZ + damageRadius + 1.0);
        List<Entity> entities = this.worldObj.getEntitiesWithinAABBExcludingEntity(this.exploder, new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ));
        Vec3 vec3 = new Vec3(this.explosionX, this.explosionY, this.explosionZ);

        for (int entityIndex = 0; entityIndex < entities.size(); entityIndex++)
        {
            Entity entity = entities.get(entityIndex);

            if (!entity.isImmuneToExplosions())
            {
                double distanceRatio = entity.getDistance(this.explosionX, this.explosionY, this.explosionZ) / damageRadius;

                if (distanceRatio <= 1.0)
                {
                    double deltaX = entity.posX - this.explosionX;
                    double deltaY = entity.posY + entity.getEyeHeight() - this.explosionY;
                    double deltaZ = entity.posZ - this.explosionZ;
                    double distance = MathHelper.sqrt_double(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);

                    if (distance != 0.0)
                    {
                        deltaX /= distance;
                        deltaY /= distance;
                        deltaZ /= distance;
                        double blockDensity = this.worldObj.getBlockDensity(vec3, entity.getEntityBoundingBox());
                        double damage = (1.0 - distanceRatio) * blockDensity;
                        entity.attackEntityFrom(DamageSource.setExplosionSource(this), (int)((damage * damage + damage) / 2.0 * 8.0 * damageRadius + 1.0));
                        double blastDamageReduction = EnchantmentProtection.getBlastDamageReduction(entity, damage);
                        entity.motionX += deltaX * blastDamageReduction;
                        entity.motionY += deltaY * blastDamageReduction;
                        entity.motionZ += deltaZ * blastDamageReduction;

                        if (entity instanceof EntityPlayer && !((EntityPlayer)entity).capabilities.disableDamage)
                        {
                            this.playerKnockbackMap.put((EntityPlayer)entity, new Vec3(deltaX * damage, deltaY * damage, deltaZ * damage));
                        }
                    }
                }
            }
        }
    }

    public void doExplosionB(boolean spawnParticles)
    {
        this.worldObj
        .playSoundEffect(
            this.explosionX,
            this.explosionY,
            this.explosionZ,
            "random.explode",
            4.0F,
            (1.0F + (this.worldObj.rand.nextFloat() - this.worldObj.rand.nextFloat()) * 0.2F) * 0.7F
        );

        if (!(this.explosionSize < 2.0F) && this.isSmoking)
        {
            this.worldObj.spawnParticle(EnumParticleTypes.EXPLOSION_HUGE, this.explosionX, this.explosionY, this.explosionZ, 1.0, 0.0, 0.0);
        }
        else
        {
            this.worldObj.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, this.explosionX, this.explosionY, this.explosionZ, 1.0, 0.0, 0.0);
        }

        if (this.isSmoking)
        {
            for (BlockPos blockPos : this.affectedBlockPositions)
            {
                Block block = this.worldObj.getBlockState(blockPos).getBlock();

                if (spawnParticles)
                {
                    double xCoord = blockPos.getX() + this.worldObj.rand.nextFloat();
                    double yCoord = blockPos.getY() + this.worldObj.rand.nextFloat();
                    double zCoord = blockPos.getZ() + this.worldObj.rand.nextFloat();
                    double xOffset = xCoord - this.explosionX;
                    double yOffset = yCoord - this.explosionY;
                    double zOffset = zCoord - this.explosionZ;
                    double distance = MathHelper.sqrt_double(xOffset * xOffset + yOffset * yOffset + zOffset * zOffset);
                    xOffset /= distance;
                    yOffset /= distance;
                    zOffset /= distance;
                    double speedFactor = 0.5 / (distance / this.explosionSize + 0.1);
                    speedFactor *= this.worldObj.rand.nextFloat() * this.worldObj.rand.nextFloat() + 0.3F;
                    xOffset *= speedFactor;
                    yOffset *= speedFactor;
                    zOffset *= speedFactor;
                    this.worldObj
                    .spawnParticle(
                        EnumParticleTypes.EXPLOSION_NORMAL,
                        (xCoord + this.explosionX * 1.0) / 2.0,
                        (yCoord + this.explosionY * 1.0) / 2.0,
                        (zCoord + this.explosionZ * 1.0) / 2.0,
                        xOffset,
                        yOffset,
                        zOffset
                    );
                    this.worldObj.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset);
                }

                if (block.getMaterial() != Material.air)
                {
                    if (block.canDropFromExplosion(this))
                    {
                        block.dropBlockAsItemWithChance(this.worldObj, blockPos, this.worldObj.getBlockState(blockPos), 1.0F / this.explosionSize, 0);
                    }

                    this.worldObj.setBlockState(blockPos, Blocks.air.getDefaultState(), 3);
                    block.onBlockDestroyedByExplosion(this.worldObj, blockPos, this);
                }
            }
        }

        if (this.isFlaming)
        {
            for (BlockPos firePos : this.affectedBlockPositions)
            {
                if (this.worldObj.getBlockState(firePos).getBlock().getMaterial() == Material.air
                        && this.worldObj.getBlockState(firePos.down()).getBlock().isFullBlock()
                        && this.explosionRNG.nextInt(3) == 0)
                {
                    this.worldObj.setBlockState(firePos, Blocks.fire.getDefaultState());
                }
            }
        }
    }

    public Map<EntityPlayer, Vec3> getPlayerKnockbackMap()
    {
        return this.playerKnockbackMap;
    }

    public EntityLivingBase getExplosivePlacedBy()
    {
        if (this.exploder == null)
        {
            return null;
        }
        else if (this.exploder instanceof EntityTNTPrimed)
        {
            return ((EntityTNTPrimed)this.exploder).getTntPlacedBy();
        }
        else
        {
            return this.exploder instanceof EntityLivingBase ? (EntityLivingBase)this.exploder : null;
        }
    }

    public void clearAffectedBlockPositions()
    {
        this.affectedBlockPositions.clear();
    }

    public List<BlockPos> getAffectedBlockPositions()
    {
        return this.affectedBlockPositions;
    }
}
