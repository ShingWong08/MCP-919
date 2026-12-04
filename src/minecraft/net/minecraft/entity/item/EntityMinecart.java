package net.minecraft.entity.item;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRailPowered;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityMinecartCommandBlock;
import net.minecraft.entity.ai.EntityMinecartMobSpawner;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.IWorldNameable;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public abstract class EntityMinecart extends Entity implements IWorldNameable
{
    private boolean isInReverse;
    private String entityName;
    private static final int[][][] matrix = new int[][][]
    {
        {{0, 0, -1}, {0, 0, 1}},
        {{-1, 0, 0}, {1, 0, 0}},
        {{-1, -1, 0}, {1, 0, 0}},
        {{-1, 0, 0}, {1, -1, 0}},
        {{0, 0, -1}, {0, -1, 1}},
        {{0, -1, -1}, {0, 0, 1}},
        {{0, 0, 1}, {1, 0, 0}},
        {{0, 0, 1}, {-1, 0, 0}},
        {{0, 0, -1}, {-1, 0, 0}},
        {{0, 0, -1}, {1, 0, 0}}
    };
    private int turnProgress;
    private double minecartX;
    private double minecartY;
    private double minecartZ;
    private double minecartYaw;
    private double minecartPitch;
    private double velocityX;
    private double velocityY;
    private double velocityZ;

    public EntityMinecart(World worldIn)
    {
        super(worldIn);
        this.preventEntitySpawning = true;
        this.setSize(0.98F, 0.7F);
    }

    public static EntityMinecart getMinecart(
        World worldIn, double x, double y, double z, EntityMinecart.EnumMinecartType type
    )
    {
        switch (type)
        {
            case CHEST:
                return new EntityMinecartChest(worldIn, x, y, z);

            case FURNACE:
                return new EntityMinecartFurnace(worldIn, x, y, z);

            case TNT:
                return new EntityMinecartTNT(worldIn, x, y, z);

            case SPAWNER:
                return new EntityMinecartMobSpawner(worldIn, x, y, z);

            case HOPPER:
                return new EntityMinecartHopper(worldIn, x, y, z);

            case COMMAND_BLOCK:
                return new EntityMinecartCommandBlock(worldIn, x, y, z);

            default:
                return new EntityMinecartEmpty(worldIn, x, y, z);
        }
    }

    @Override
    protected boolean canTriggerWalking()
    {
        return false;
    }

    @Override
    protected void entityInit()
    {
        this.dataWatcher.addObject(17, new Integer(0));
        this.dataWatcher.addObject(18, new Integer(1));
        this.dataWatcher.addObject(19, new Float(0.0F));
        this.dataWatcher.addObject(20, new Integer(0));
        this.dataWatcher.addObject(21, new Integer(6));
        this.dataWatcher.addObject(22, (byte)0);
    }

    @Override
    public AxisAlignedBB getCollisionBox(Entity entityIn)
    {
        return entityIn.canBePushed() ? entityIn.getEntityBoundingBox() : null;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox()
    {
        return null;
    }

    @Override
    public boolean canBePushed()
    {
        return true;
    }

    public EntityMinecart(World worldIn, double x, double y, double z)
    {
        this(worldIn);
        this.setPosition(x, y, z);
        this.motionX = 0.0;
        this.motionY = 0.0;
        this.motionZ = 0.0;
        this.prevPosX = x;
        this.prevPosY = y;
        this.prevPosZ = z;
    }

    @Override
    public double getMountedYOffset()
    {
        return 0.0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.worldObj.isRemote || this.isDead)
        {
            return true;
        }

        if (this.isEntityInvulnerable(source))
        {
            return false;
        }

        this.setRollingDirection(-this.getRollingDirection());
        this.setRollingAmplitude(10);
        this.setBeenAttacked();
        this.setDamage(this.getDamage() + amount * 10.0F);
        boolean isCreativeAttacker = source.getEntity() instanceof EntityPlayer && ((EntityPlayer)source.getEntity()).capabilities.isCreativeMode;

        if (isCreativeAttacker || this.getDamage() > 40.0F)
        {
            if (this.riddenByEntity != null)
            {
                this.riddenByEntity.mountEntity(null);
            }

            if (isCreativeAttacker && !this.hasCustomName())
            {
                this.setDead();
            }
            else
            {
                this.killMinecart(source);
            }
        }

        return true;
    }

    public void killMinecart(DamageSource source)
    {
        this.setDead();

        if (this.worldObj.getGameRules().getBoolean("doEntityDrops"))
        {
            ItemStack itemStack = new ItemStack(Items.minecart, 1);

            if (this.entityName != null)
            {
                itemStack.setStackDisplayName(this.entityName);
            }

            this.entityDropItem(itemStack, 0.0F);
        }
    }

    @Override
    public void performHurtAnimation()
    {
        this.setRollingDirection(-this.getRollingDirection());
        this.setRollingAmplitude(10);
        this.setDamage(this.getDamage() + this.getDamage() * 10.0F);
    }

    @Override
    public boolean canBeCollidedWith()
    {
        return !this.isDead;
    }

    @Override
    public void setDead()
    {
        super.setDead();
    }

    @Override
    public void onUpdate()
    {
        if (this.getRollingAmplitude() > 0)
        {
            this.setRollingAmplitude(this.getRollingAmplitude() - 1);
        }

        if (this.getDamage() > 0.0F)
        {
            this.setDamage(this.getDamage() - 1.0F);
        }

        if (this.posY < -64.0)
        {
            this.kill();
        }

        if (!this.worldObj.isRemote && this.worldObj instanceof WorldServer)
        {
            this.worldObj.theProfiler.startSection("portal");
            MinecraftServer minecraftServer = ((WorldServer)this.worldObj).getMinecraftServer();
            int maxInPortalTime = this.getMaxInPortalTime();

            if (this.inPortal)
            {
                if (minecraftServer.getAllowNether())
                {
                    if (this.ridingEntity == null && this.portalCounter++ >= maxInPortalTime)
                    {
                        this.portalCounter = maxInPortalTime;
                        this.timeUntilPortal = this.getPortalCooldown();
                        int dimensionId;

                        if (this.worldObj.provider.getDimensionId() == -1)
                        {
                            dimensionId = 0;
                        }
                        else
                        {
                            dimensionId = -1;
                        }

                        this.travelToDimension(dimensionId);
                    }

                    this.inPortal = false;
                }
            }
            else
            {
                if (this.portalCounter > 0)
                {
                    this.portalCounter -= 4;
                }

                if (this.portalCounter < 0)
                {
                    this.portalCounter = 0;
                }
            }

            if (this.timeUntilPortal > 0)
            {
                this.timeUntilPortal--;
            }

            this.worldObj.theProfiler.endSection();
        }

        if (this.worldObj.isRemote)
        {
            if (this.turnProgress > 0)
            {
                double x = this.posX + (this.minecartX - this.posX) / this.turnProgress;
                double y = this.posY + (this.minecartY - this.posY) / this.turnProgress;
                double z = this.posZ + (this.minecartZ - this.posZ) / this.turnProgress;
                double yawDifference = MathHelper.wrapAngleTo180_double(this.minecartYaw - this.rotationYaw);
                this.rotationYaw = (float)(this.rotationYaw + yawDifference / this.turnProgress);
                this.rotationPitch = (float)(this.rotationPitch + (this.minecartPitch - this.rotationPitch) / this.turnProgress);
                this.turnProgress--;
                this.setPosition(x, y, z);
                this.setRotation(this.rotationYaw, this.rotationPitch);
            }
            else
            {
                this.setPosition(this.posX, this.posY, this.posZ);
                this.setRotation(this.rotationYaw, this.rotationPitch);
            }
        }
        else
        {
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
            this.motionY -= 0.04F;
            int blockX = MathHelper.floor_double(this.posX);
            int blockY = MathHelper.floor_double(this.posY);
            int blockZ = MathHelper.floor_double(this.posZ);

            if (BlockRailBase.isRailBlock(this.worldObj, new BlockPos(blockX, blockY - 1, blockZ)))
            {
                blockY--;
            }

            BlockPos blockPos = new BlockPos(blockX, blockY, blockZ);
            IBlockState blockState = this.worldObj.getBlockState(blockPos);

            if (BlockRailBase.isRailBlock(blockState))
            {
                this.moveAlongTrack(blockPos, blockState);

                if (blockState.getBlock() == Blocks.activator_rail)
                {
                    this.onActivatorRailPass(blockX, blockY, blockZ, blockState.getValue(BlockRailPowered.POWERED));
                }
            }
            else
            {
                this.moveDerailedMinecart();
            }

            this.doBlockCollisions();
            this.rotationPitch = 0.0F;
            double deltaX = this.prevPosX - this.posX;
            double deltaZ = this.prevPosZ - this.posZ;

            if (deltaX * deltaX + deltaZ * deltaZ > 0.001)
            {
                this.rotationYaw = (float)(MathHelper.atan2(deltaZ, deltaX) * 180.0 / Math.PI);

                if (this.isInReverse)
                {
                    this.rotationYaw += 180.0F;
                }
            }

            double yawChange = MathHelper.wrapAngleTo180_float(this.rotationYaw - this.prevRotationYaw);

            if (yawChange < -170.0 || yawChange >= 170.0)
            {
                this.rotationYaw += 180.0F;
                this.isInReverse = !this.isInReverse;
            }

            this.setRotation(this.rotationYaw, this.rotationPitch);

            for (Entity entity : this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.getEntityBoundingBox().expand(0.2F, 0.0, 0.2F)))
            {
                if (entity != this.riddenByEntity && entity.canBePushed() && entity instanceof EntityMinecart)
                {
                    entity.applyEntityCollision(this);
                }
            }

            if (this.riddenByEntity != null && this.riddenByEntity.isDead)
            {
                if (this.riddenByEntity.ridingEntity == this)
                {
                    this.riddenByEntity.ridingEntity = null;
                }

                this.riddenByEntity = null;
            }

            this.handleWaterMovement();
        }
    }

    protected double getMaximumSpeed()
    {
        return 0.4;
    }

    public void onActivatorRailPass(int x, int y, int z, boolean receivingPower)
    {
    }

    protected void moveDerailedMinecart()
    {
        double maximumSpeed = this.getMaximumSpeed();
        this.motionX = MathHelper.clamp_double(this.motionX, -maximumSpeed, maximumSpeed);
        this.motionZ = MathHelper.clamp_double(this.motionZ, -maximumSpeed, maximumSpeed);

        if (this.onGround)
        {
            this.motionX *= 0.5;
            this.motionY *= 0.5;
            this.motionZ *= 0.5;
        }

        this.moveEntity(this.motionX, this.motionY, this.motionZ);

        if (!this.onGround)
        {
            this.motionX *= 0.95F;
            this.motionY *= 0.95F;
            this.motionZ *= 0.95F;
        }
    }

    protected void moveAlongTrack(BlockPos pos, IBlockState state)
    {
        this.fallDistance = 0.0F;
        Vec3 vec3 = this.getPos(this.posX, this.posY, this.posZ);
        this.posY = pos.getY();
        boolean isPoweredRail = false;
        boolean shouldBrake = false;
        BlockRailBase blockRailBase = (BlockRailBase)state.getBlock();

        if (blockRailBase == Blocks.golden_rail)
        {
            isPoweredRail = state.getValue(BlockRailPowered.POWERED);
            shouldBrake = !isPoweredRail;
        }

        double slopeAcceleration = 0.0078125;
        BlockRailBase.EnumRailDirection blockrailbase$enumraildirection = state.getValue(blockRailBase.getShapeProperty());

        switch (blockrailbase$enumraildirection)
        {
            case ASCENDING_EAST:
                this.motionX -= 0.0078125;
                this.posY++;
                break;

            case ASCENDING_WEST:
                this.motionX += 0.0078125;
                this.posY++;
                break;

            case ASCENDING_NORTH:
                this.motionZ += 0.0078125;
                this.posY++;
                break;

            case ASCENDING_SOUTH:
                this.motionZ -= 0.0078125;
                this.posY++;
        }

        int[][] aint = matrix[blockrailbase$enumraildirection.getMetadata()];
        double railDirX = aint[1][0] - aint[0][0];
        double railDirZ = aint[1][2] - aint[0][2];
        double railLength = Math.sqrt(railDirX * railDirX + railDirZ * railDirZ);
        double motionAlongRail = this.motionX * railDirX + this.motionZ * railDirZ;

        if (motionAlongRail < 0.0)
        {
            railDirX = -railDirX;
            railDirZ = -railDirZ;
        }

        double horizontalSpeed = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);

        if (horizontalSpeed > 2.0)
        {
            horizontalSpeed = 2.0;
        }

        this.motionX = horizontalSpeed * railDirX / railLength;
        this.motionZ = horizontalSpeed * railDirZ / railLength;

        if (this.riddenByEntity instanceof EntityLivingBase)
        {
            double moveForward = ((EntityLivingBase)this.riddenByEntity).moveForward;

            if (moveForward > 0.0)
            {
                double riderLookX = -Math.sin(this.riddenByEntity.rotationYaw * (float) Math.PI / 180.0F);
                double riderLookZ = Math.cos(this.riddenByEntity.rotationYaw * (float) Math.PI / 180.0F);
                double horizontalSpeedSq = this.motionX * this.motionX + this.motionZ * this.motionZ;

                if (horizontalSpeedSq < 0.01)
                {
                    this.motionX += riderLookX * 0.1;
                    this.motionZ += riderLookZ * 0.1;
                    shouldBrake = false;
                }
            }
        }

        if (shouldBrake)
        {
            double speedBeforeBraking = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);

            if (speedBeforeBraking < 0.03)
            {
                this.motionX *= 0.0;
                this.motionY *= 0.0;
                this.motionZ *= 0.0;
            }
            else
            {
                this.motionX *= 0.5;
                this.motionY *= 0.0;
                this.motionZ *= 0.5;
            }
        }

        double railProgress = 0.0;
        double railStartX = pos.getX() + 0.5 + aint[0][0] * 0.5;
        double railStartZ = pos.getZ() + 0.5 + aint[0][2] * 0.5;
        double railEndX = pos.getX() + 0.5 + aint[1][0] * 0.5;
        double railEndZ = pos.getZ() + 0.5 + aint[1][2] * 0.5;
        railDirX = railEndX - railStartX;
        railDirZ = railEndZ - railStartZ;

        if (railDirX == 0.0)
        {
            this.posX = pos.getX() + 0.5;
            railProgress = this.posZ - pos.getZ();
        }
        else if (railDirZ == 0.0)
        {
            this.posZ = pos.getZ() + 0.5;
            railProgress = this.posX - pos.getX();
        }
        else
        {
            double offsetFromStartX = this.posX - railStartX;
            double offsetFromStartZ = this.posZ - railStartZ;
            railProgress = (offsetFromStartX * railDirX + offsetFromStartZ * railDirZ) * 2.0;
        }

        this.posX = railStartX + railDirX * railProgress;
        this.posZ = railStartZ + railDirZ * railProgress;
        this.setPosition(this.posX, this.posY, this.posZ);
        double motionX = this.motionX;
        double motionZ = this.motionZ;

        if (this.riddenByEntity != null)
        {
            motionX *= 0.75;
            motionZ *= 0.75;
        }

        double maximumSpeed = this.getMaximumSpeed();
        motionX = MathHelper.clamp_double(motionX, -maximumSpeed, maximumSpeed);
        motionZ = MathHelper.clamp_double(motionZ, -maximumSpeed, maximumSpeed);
        this.moveEntity(motionX, 0.0, motionZ);

        if (aint[0][1] != 0
                && MathHelper.floor_double(this.posX) - pos.getX() == aint[0][0]
                && MathHelper.floor_double(this.posZ) - pos.getZ() == aint[0][2])
        {
            this.setPosition(this.posX, this.posY + aint[0][1], this.posZ);
        }
        else if (aint[1][1] != 0
                 && MathHelper.floor_double(this.posX) - pos.getX() == aint[1][0]
                 && MathHelper.floor_double(this.posZ) - pos.getZ() == aint[1][2])
        {
            this.setPosition(this.posX, this.posY + aint[1][1], this.posZ);
        }

        this.applyDrag();
        Vec3 vec31 = this.getPos(this.posX, this.posY, this.posZ);

        if (vec31 != null && vec3 != null)
        {
            double slopeSpeedBoost = (vec3.yCoord - vec31.yCoord) * 0.05;
            horizontalSpeed = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);

            if (horizontalSpeed > 0.0)
            {
                this.motionX = this.motionX / horizontalSpeed * (horizontalSpeed + slopeSpeedBoost);
                this.motionZ = this.motionZ / horizontalSpeed * (horizontalSpeed + slopeSpeedBoost);
            }

            this.setPosition(this.posX, vec31.yCoord, this.posZ);
        }

        int currentBlockX = MathHelper.floor_double(this.posX);
        int currentBlockZ = MathHelper.floor_double(this.posZ);

        if (currentBlockX != pos.getX() || currentBlockZ != pos.getZ())
        {
            horizontalSpeed = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
            this.motionX = horizontalSpeed * (currentBlockX - pos.getX());
            this.motionZ = horizontalSpeed * (currentBlockZ - pos.getZ());
        }

        if (isPoweredRail)
        {
            double speedOnPoweredRail = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);

            if (speedOnPoweredRail > 0.01)
            {
                double boostAmount = 0.06;
                this.motionX = this.motionX + this.motionX / speedOnPoweredRail * boostAmount;
                this.motionZ = this.motionZ + this.motionZ / speedOnPoweredRail * boostAmount;
            }
            else if (blockrailbase$enumraildirection == BlockRailBase.EnumRailDirection.EAST_WEST)
            {
                if (this.worldObj.getBlockState(pos.west()).getBlock().isNormalCube())
                {
                    this.motionX = 0.02;
                }
                else if (this.worldObj.getBlockState(pos.east()).getBlock().isNormalCube())
                {
                    this.motionX = -0.02;
                }
            }
            else if (blockrailbase$enumraildirection == BlockRailBase.EnumRailDirection.NORTH_SOUTH)
            {
                if (this.worldObj.getBlockState(pos.north()).getBlock().isNormalCube())
                {
                    this.motionZ = 0.02;
                }
                else if (this.worldObj.getBlockState(pos.south()).getBlock().isNormalCube())
                {
                    this.motionZ = -0.02;
                }
            }
        }
    }

    protected void applyDrag()
    {
        if (this.riddenByEntity != null)
        {
            this.motionX *= 0.997F;
            this.motionY *= 0.0;
            this.motionZ *= 0.997F;
        }
        else
        {
            this.motionX *= 0.96F;
            this.motionY *= 0.0;
            this.motionZ *= 0.96F;
        }
    }

    @Override
    public void setPosition(double x, double y, double z)
    {
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        float halfWidth = this.width / 2.0F;
        float height = this.height;
        this.setEntityBoundingBox(new AxisAlignedBB(x - halfWidth, y, z - halfWidth, x + halfWidth, y + height, z + halfWidth));
    }

    /**
     * Returns the track position reached by moving the given distance along the rail direction from the given point, or
     * null when not on a rail.
     */
    public Vec3 getPosOffset(double x, double y, double z, double offsetDistance)
    {
        int blockX = MathHelper.floor_double(x);
        int blockY = MathHelper.floor_double(y);
        int blockZ = MathHelper.floor_double(z);

        if (BlockRailBase.isRailBlock(this.worldObj, new BlockPos(blockX, blockY - 1, blockZ)))
        {
            blockY--;
        }

        IBlockState blockState = this.worldObj.getBlockState(new BlockPos(blockX, blockY, blockZ));

        if (BlockRailBase.isRailBlock(blockState))
        {
            BlockRailBase.EnumRailDirection blockrailbase$enumraildirection = blockState.getValue(
                    ((BlockRailBase)blockState.getBlock()).getShapeProperty()
                );
            y = blockY;

            if (blockrailbase$enumraildirection.isAscending())
            {
                y = blockY + 1;
            }

            int[][] aint = matrix[blockrailbase$enumraildirection.getMetadata()];
            double railDirX = aint[1][0] - aint[0][0];
            double railDirZ = aint[1][2] - aint[0][2];
            double railLength = Math.sqrt(railDirX * railDirX + railDirZ * railDirZ);
            railDirX /= railLength;
            railDirZ /= railLength;
            x += railDirX * offsetDistance;
            z += railDirZ * offsetDistance;

            if (aint[0][1] != 0 && MathHelper.floor_double(x) - blockX == aint[0][0] && MathHelper.floor_double(z) - blockZ == aint[0][2])
            {
                y += aint[0][1];
            }
            else if (aint[1][1] != 0 && MathHelper.floor_double(x) - blockX == aint[1][0] && MathHelper.floor_double(z) - blockZ == aint[1][2])
            {
                y += aint[1][1];
            }

            return this.getPos(x, y, z);
        }
        else
        {
            return null;
        }
    }

    public Vec3 getPos(double x, double y, double z)
    {
        int blockX = MathHelper.floor_double(x);
        int blockY = MathHelper.floor_double(y);
        int blockZ = MathHelper.floor_double(z);

        if (BlockRailBase.isRailBlock(this.worldObj, new BlockPos(blockX, blockY - 1, blockZ)))
        {
            blockY--;
        }

        IBlockState blockState = this.worldObj.getBlockState(new BlockPos(blockX, blockY, blockZ));

        if (BlockRailBase.isRailBlock(blockState))
        {
            BlockRailBase.EnumRailDirection blockrailbase$enumraildirection = blockState.getValue(
                    ((BlockRailBase)blockState.getBlock()).getShapeProperty()
                );
            int[][] aint = matrix[blockrailbase$enumraildirection.getMetadata()];
            double railProgress = 0.0;
            double railStartX = blockX + 0.5 + aint[0][0] * 0.5;
            double railStartY = blockY + 0.0625 + aint[0][1] * 0.5;
            double railStartZ = blockZ + 0.5 + aint[0][2] * 0.5;
            double railEndX = blockX + 0.5 + aint[1][0] * 0.5;
            double railEndY = blockY + 0.0625 + aint[1][1] * 0.5;
            double railEndZ = blockZ + 0.5 + aint[1][2] * 0.5;
            double railDeltaX = railEndX - railStartX;
            double railDeltaY = (railEndY - railStartY) * 2.0;
            double railDeltaZ = railEndZ - railStartZ;

            if (railDeltaX == 0.0)
            {
                x = blockX + 0.5;
                railProgress = z - blockZ;
            }
            else if (railDeltaZ == 0.0)
            {
                z = blockZ + 0.5;
                railProgress = x - blockX;
            }
            else
            {
                double offsetFromStartX = x - railStartX;
                double offsetFromStartZ = z - railStartZ;
                railProgress = (offsetFromStartX * railDeltaX + offsetFromStartZ * railDeltaZ) * 2.0;
            }

            x = railStartX + railDeltaX * railProgress;
            y = railStartY + railDeltaY * railProgress;
            z = railStartZ + railDeltaZ * railProgress;

            if (railDeltaY < 0.0)
            {
                y++;
            }

            if (railDeltaY > 0.0)
            {
                y += 0.5;
            }

            return new Vec3(x, y, z);
        }
        else
        {
            return null;
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        if (tagCompund.getBoolean("CustomDisplayTile"))
        {
            int integer = tagCompund.getInteger("DisplayData");

            if (tagCompund.hasKey("DisplayTile", 8))
            {
                Block block = Block.getBlockFromName(tagCompund.getString("DisplayTile"));

                if (block == null)
                {
                    this.setDisplayTile(Blocks.air.getDefaultState());
                }
                else
                {
                    this.setDisplayTile(block.getStateFromMeta(integer));
                }
            }
            else
            {
                Block blockById = Block.getBlockById(tagCompund.getInteger("DisplayTile"));

                if (blockById == null)
                {
                    this.setDisplayTile(Blocks.air.getDefaultState());
                }
                else
                {
                    this.setDisplayTile(blockById.getStateFromMeta(integer));
                }
            }

            this.setDisplayTileOffset(tagCompund.getInteger("DisplayOffset"));
        }

        if (tagCompund.hasKey("CustomName", 8) && tagCompund.getString("CustomName").length() > 0)
        {
            this.entityName = tagCompund.getString("CustomName");
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        if (this.hasDisplayTile())
        {
            tagCompound.setBoolean("CustomDisplayTile", true);
            IBlockState displayTile = this.getDisplayTile();
            ResourceLocation name = Block.blockRegistry.getNameForObject(displayTile.getBlock());
            tagCompound.setString("DisplayTile", name == null ? "" : name.toString());
            tagCompound.setInteger("DisplayData", displayTile.getBlock().getMetaFromState(displayTile));
            tagCompound.setInteger("DisplayOffset", this.getDisplayTileOffset());
        }

        if (this.entityName != null && this.entityName.length() > 0)
        {
            tagCompound.setString("CustomName", this.entityName);
        }
    }

    @Override
    public void applyEntityCollision(Entity entityIn)
    {
        if (!this.worldObj.isRemote)
        {
            if (!entityIn.noClip && !this.noClip)
            {
                if (entityIn != this.riddenByEntity)
                {
                    if (entityIn instanceof EntityLivingBase
                            && !(entityIn instanceof EntityPlayer)
                            && !(entityIn instanceof EntityIronGolem)
                            && this.getMinecartType() == EntityMinecart.EnumMinecartType.RIDEABLE
                            && this.motionX * this.motionX + this.motionZ * this.motionZ > 0.01
                            && this.riddenByEntity == null
                            && entityIn.ridingEntity == null)
                    {
                        entityIn.mountEntity(this);
                    }

                    double repelX = entityIn.posX - this.posX;
                    double repelZ = entityIn.posZ - this.posZ;
                    double distance = repelX * repelX + repelZ * repelZ;

                    if (distance >= 1.0E-4F)
                    {
                        distance = MathHelper.sqrt_double(distance);
                        repelX /= distance;
                        repelZ /= distance;
                        double proximityFactor = 1.0 / distance;

                        if (proximityFactor > 1.0)
                        {
                            proximityFactor = 1.0;
                        }

                        repelX *= proximityFactor;
                        repelZ *= proximityFactor;
                        repelX *= 0.1F;
                        repelZ *= 0.1F;
                        repelX *= 1.0F - this.entityCollisionReduction;
                        repelZ *= 1.0F - this.entityCollisionReduction;
                        repelX *= 0.5;
                        repelZ *= 0.5;

                        if (entityIn instanceof EntityMinecart)
                        {
                            double x = entityIn.posX - this.posX;
                            double z = entityIn.posZ - this.posZ;
                            Vec3 vec3 = new Vec3(x, 0.0, z).normalize();
                            Vec3 vec31 = new Vec3(
                                MathHelper.cos(this.rotationYaw * (float) Math.PI / 180.0F),
                                0.0,
                                MathHelper.sin(this.rotationYaw * (float) Math.PI / 180.0F)
                            )
                            .normalize();
                            double directionAlignment = Math.abs(vec3.dotProduct(vec31));

                            if (directionAlignment < 0.8F)
                            {
                                return;
                            }

                            double combinedMotionX = entityIn.motionX + this.motionX;
                            double combinedMotionZ = entityIn.motionZ + this.motionZ;

                            if (((EntityMinecart)entityIn).getMinecartType() == EntityMinecart.EnumMinecartType.FURNACE
                                    && this.getMinecartType() != EntityMinecart.EnumMinecartType.FURNACE)
                            {
                                this.motionX *= 0.2F;
                                this.motionZ *= 0.2F;
                                this.addVelocity(entityIn.motionX - repelX, 0.0, entityIn.motionZ - repelZ);
                                entityIn.motionX *= 0.95F;
                                entityIn.motionZ *= 0.95F;
                            }
                            else if (((EntityMinecart)entityIn).getMinecartType() != EntityMinecart.EnumMinecartType.FURNACE
                                     && this.getMinecartType() == EntityMinecart.EnumMinecartType.FURNACE)
                            {
                                entityIn.motionX *= 0.2F;
                                entityIn.motionZ *= 0.2F;
                                entityIn.addVelocity(this.motionX + repelX, 0.0, this.motionZ + repelZ);
                                this.motionX *= 0.95F;
                                this.motionZ *= 0.95F;
                            }
                            else
                            {
                                combinedMotionX /= 2.0;
                                combinedMotionZ /= 2.0;
                                this.motionX *= 0.2F;
                                this.motionZ *= 0.2F;
                                this.addVelocity(combinedMotionX - repelX, 0.0, combinedMotionZ - repelZ);
                                entityIn.motionX *= 0.2F;
                                entityIn.motionZ *= 0.2F;
                                entityIn.addVelocity(combinedMotionX + repelX, 0.0, combinedMotionZ + repelZ);
                            }
                        }
                        else
                        {
                            this.addVelocity(-repelX, 0.0, -repelZ);
                            entityIn.addVelocity(repelX / 4.0, 0.0, repelZ / 4.0);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void setPositionAndRotation2(
        double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport
    )
    {
        this.minecartX = x;
        this.minecartY = y;
        this.minecartZ = z;
        this.minecartYaw = yaw;
        this.minecartPitch = pitch;
        this.turnProgress = posRotationIncrements + 2;
        this.motionX = this.velocityX;
        this.motionY = this.velocityY;
        this.motionZ = this.velocityZ;
    }

    @Override
    public void setVelocity(double x, double y, double z)
    {
        this.velocityX = this.motionX = x;
        this.velocityY = this.motionY = y;
        this.velocityZ = this.motionZ = z;
    }

    public void setDamage(float damage)
    {
        this.dataWatcher.updateObject(19, damage);
    }

    public float getDamage()
    {
        return this.dataWatcher.getWatchableObjectFloat(19);
    }

    public void setRollingAmplitude(int rollingAmplitude)
    {
        this.dataWatcher.updateObject(17, rollingAmplitude);
    }

    public int getRollingAmplitude()
    {
        return this.dataWatcher.getWatchableObjectInt(17);
    }

    public void setRollingDirection(int rollingDirection)
    {
        this.dataWatcher.updateObject(18, rollingDirection);
    }

    public int getRollingDirection()
    {
        return this.dataWatcher.getWatchableObjectInt(18);
    }

    public abstract EntityMinecart.EnumMinecartType getMinecartType();

    public IBlockState getDisplayTile()
    {
        return !this.hasDisplayTile() ? this.getDefaultDisplayTile() : Block.getStateById(this.getDataWatcher().getWatchableObjectInt(20));
    }

    public IBlockState getDefaultDisplayTile()
    {
        return Blocks.air.getDefaultState();
    }

    public int getDisplayTileOffset()
    {
        return !this.hasDisplayTile() ? this.getDefaultDisplayTileOffset() : this.getDataWatcher().getWatchableObjectInt(21);
    }

    public int getDefaultDisplayTileOffset()
    {
        return 6;
    }

    public void setDisplayTile(IBlockState displayTile)
    {
        this.getDataWatcher().updateObject(20, Block.getStateId(displayTile));
        this.setHasDisplayTile(true);
    }

    public void setDisplayTileOffset(int displayTileOffset)
    {
        this.getDataWatcher().updateObject(21, displayTileOffset);
        this.setHasDisplayTile(true);
    }

    public boolean hasDisplayTile()
    {
        return this.getDataWatcher().getWatchableObjectByte(22) == 1;
    }

    public void setHasDisplayTile(boolean showBlock)
    {
        this.getDataWatcher().updateObject(22, (byte)(showBlock ? 1 : 0));
    }

    @Override
    public void setCustomNameTag(String name)
    {
        this.entityName = name;
    }

    @Override
    public String getName()
    {
        return this.entityName != null ? this.entityName : super.getName();
    }

    @Override
    public boolean hasCustomName()
    {
        return this.entityName != null;
    }

    @Override
    public String getCustomNameTag()
    {
        return this.entityName;
    }

    @Override
    public IChatComponent getDisplayName()
    {
        if (this.hasCustomName())
        {
            ChatComponentText chatComponentText = new ChatComponentText(this.entityName);
            chatComponentText.getChatStyle().setChatHoverEvent(this.getHoverEvent());
            chatComponentText.getChatStyle().setInsertion(this.getUniqueID().toString());
            return chatComponentText;
        }
        else
        {
            ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation(this.getName());
            chatComponentTranslation.getChatStyle().setChatHoverEvent(this.getHoverEvent());
            chatComponentTranslation.getChatStyle().setInsertion(this.getUniqueID().toString());
            return chatComponentTranslation;
        }
    }

    public enum EnumMinecartType
    {
        RIDEABLE(0, "MinecartRideable"),
        CHEST(1, "MinecartChest"),
        FURNACE(2, "MinecartFurnace"),
        TNT(3, "MinecartTNT"),
        SPAWNER(4, "MinecartSpawner"),
        HOPPER(5, "MinecartHopper"),
        COMMAND_BLOCK(6, "MinecartCommandBlock");

        private static final Map<Integer, EntityMinecart.EnumMinecartType> ID_LOOKUP = Maps.newHashMap();
        private final int networkID;
        private final String name;

        EnumMinecartType(int networkID, String name)
        {
            this.networkID = networkID;
            this.name = name;
        }

        public int getNetworkID()
        {
            return this.networkID;
        }

        public String getName()
        {
            return this.name;
        }

        public static EntityMinecart.EnumMinecartType byNetworkID(int id)
        {
            EntityMinecart.EnumMinecartType entityminecart$enumminecarttype = ID_LOOKUP.get(id);
            return entityminecart$enumminecarttype == null ? RIDEABLE : entityminecart$enumminecarttype;
        }

        static {
            for (EntityMinecart.EnumMinecartType entityminecart$enumminecarttype : values())
            {
                ID_LOOKUP.put(entityminecart$enumminecarttype.getNetworkID(), entityminecart$enumminecarttype);
            }
        }
    }
}
