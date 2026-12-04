package net.minecraft.entity;

import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockWall;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentProtection;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.event.HoverEvent;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ReportedException;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public abstract class Entity implements ICommandSender
{
    private static final AxisAlignedBB ZERO_AABB = new AxisAlignedBB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
    private static int nextEntityID;
    private int entityId;
    public double renderDistanceWeight;
    public boolean preventEntitySpawning;
    public Entity riddenByEntity;
    public Entity ridingEntity;
    public boolean forceSpawn;
    public World worldObj;
    public double prevPosX;
    public double prevPosY;
    public double prevPosZ;
    public double posX;
    public double posY;
    public double posZ;
    public double motionX;
    public double motionY;
    public double motionZ;
    public float rotationYaw;
    public float rotationPitch;
    public float prevRotationYaw;
    public float prevRotationPitch;
    private AxisAlignedBB boundingBox;
    public boolean onGround;
    public boolean isCollidedHorizontally;
    public boolean isCollidedVertically;
    public boolean isCollided;
    public boolean velocityChanged;
    protected boolean isInWeb;
    private boolean isOutsideBorder;
    public boolean isDead;
    public float width;
    public float height;
    public float prevDistanceWalkedModified;
    public float distanceWalkedModified;
    public float distanceWalkedOnStepModified;
    public float fallDistance;
    private int nextStepDistance;
    public double lastTickPosX;
    public double lastTickPosY;
    public double lastTickPosZ;
    public float stepHeight;
    public boolean noClip;
    public float entityCollisionReduction;
    protected Random rand;
    public int ticksExisted;
    public int fireResistance;
    private int fire;
    protected boolean inWater;
    public int hurtResistantTime;
    protected boolean firstUpdate;
    protected boolean isImmuneToFire;
    protected DataWatcher dataWatcher;
    private double entityRiderPitchDelta;
    private double entityRiderYawDelta;
    public boolean addedToChunk;
    public int chunkCoordX;
    public int chunkCoordY;
    public int chunkCoordZ;
    public int serverPosX;
    public int serverPosY;
    public int serverPosZ;
    public boolean ignoreFrustumCheck;
    public boolean isAirBorne;
    public int timeUntilPortal;
    protected boolean inPortal;
    protected int portalCounter;
    public int dimension;
    protected BlockPos lastPortalPos;
    protected Vec3 lastPortalVec;
    protected EnumFacing teleportDirection;
    private boolean invulnerable;
    protected UUID entityUniqueID;
    private final CommandResultStats cmdResultStats;

    public int getEntityId()
    {
        return this.entityId;
    }

    public void setEntityId(int id)
    {
        this.entityId = id;
    }

    public void onKillCommand()
    {
        this.setDead();
    }

    public Entity(World worldIn)
    {
        this.entityId = nextEntityID++;
        this.renderDistanceWeight = 1.0;
        this.boundingBox = ZERO_AABB;
        this.width = 0.6F;
        this.height = 1.8F;
        this.nextStepDistance = 1;
        this.rand = new Random();
        this.fireResistance = 1;
        this.firstUpdate = true;
        this.entityUniqueID = MathHelper.getRandomUuid(this.rand);
        this.cmdResultStats = new CommandResultStats();
        this.worldObj = worldIn;
        this.setPosition(0.0, 0.0, 0.0);

        if (worldIn != null)
        {
            this.dimension = worldIn.provider.getDimensionId();
        }

        this.dataWatcher = new DataWatcher(this);
        this.dataWatcher.addObject(0, (byte)0);
        this.dataWatcher.addObject(1, (short)300);
        this.dataWatcher.addObject(3, (byte)0);
        this.dataWatcher.addObject(2, "");
        this.dataWatcher.addObject(4, (byte)0);
        this.entityInit();
    }

    protected abstract void entityInit();

    public DataWatcher getDataWatcher()
    {
        return this.dataWatcher;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        return p_equals_1_ instanceof Entity ? ((Entity)p_equals_1_).entityId == this.entityId : false;
    }

    @Override
    public int hashCode()
    {
        return this.entityId;
    }

    protected void preparePlayerToSpawn()
    {
        if (this.worldObj != null)
        {
            while (this.posY > 0.0 && this.posY < 256.0)
            {
                this.setPosition(this.posX, this.posY, this.posZ);

                if (this.worldObj.getCollidingBoundingBoxes(this, this.getEntityBoundingBox()).isEmpty())
                {
                    break;
                }

                this.posY++;
            }

            this.motionX = this.motionY = this.motionZ = 0.0;
            this.rotationPitch = 0.0F;
        }
    }

    public void setDead()
    {
        this.isDead = true;
    }

    protected void setSize(float width, float height)
    {
        if (width != this.width || height != this.height)
        {
            float oldWidth = this.width;
            this.width = width;
            this.height = height;
            this.setEntityBoundingBox(
                new AxisAlignedBB(
                    this.getEntityBoundingBox().minX,
                    this.getEntityBoundingBox().minY,
                    this.getEntityBoundingBox().minZ,
                    this.getEntityBoundingBox().minX + this.width,
                    this.getEntityBoundingBox().minY + this.height,
                    this.getEntityBoundingBox().minZ + this.width
                )
            );

            if (this.width > oldWidth && !this.firstUpdate && !this.worldObj.isRemote)
            {
                this.moveEntity(oldWidth - this.width, 0.0, oldWidth - this.width);
            }
        }
    }

    protected void setRotation(float yaw, float pitch)
    {
        this.rotationYaw = yaw % 360.0F;
        this.rotationPitch = pitch % 360.0F;
    }

    public void setPosition(double x, double y, double z)
    {
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        float halfWidth = this.width / 2.0F;
        float height = this.height;
        this.setEntityBoundingBox(new AxisAlignedBB(x - halfWidth, y, z - halfWidth, x + halfWidth, y + height, z + halfWidth));
    }

    public void setAngles(float yaw, float pitch)
    {
        float rotationPitch = this.rotationPitch;
        float rotationYaw = this.rotationYaw;
        this.rotationYaw = (float)(this.rotationYaw + yaw * 0.15);
        this.rotationPitch = (float)(this.rotationPitch - pitch * 0.15);
        this.rotationPitch = MathHelper.clamp_float(this.rotationPitch, -90.0F, 90.0F);
        this.prevRotationPitch = this.prevRotationPitch + (this.rotationPitch - rotationPitch);
        this.prevRotationYaw = this.prevRotationYaw + (this.rotationYaw - rotationYaw);
    }

    public void onUpdate()
    {
        this.onEntityUpdate();
    }

    public void onEntityUpdate()
    {
        this.worldObj.theProfiler.startSection("entityBaseTick");

        if (this.ridingEntity != null && this.ridingEntity.isDead)
        {
            this.ridingEntity = null;
        }

        this.prevDistanceWalkedModified = this.distanceWalkedModified;
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.prevRotationPitch = this.rotationPitch;
        this.prevRotationYaw = this.rotationYaw;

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

        this.spawnRunningParticles();
        this.handleWaterMovement();

        if (this.worldObj.isRemote)
        {
            this.fire = 0;
        }
        else if (this.fire > 0)
        {
            if (this.isImmuneToFire)
            {
                this.fire -= 4;

                if (this.fire < 0)
                {
                    this.fire = 0;
                }
            }
            else
            {
                if (this.fire % 20 == 0)
                {
                    this.attackEntityFrom(DamageSource.onFire, 1.0F);
                }

                this.fire--;
            }
        }

        if (this.isInLava())
        {
            this.setOnFireFromLava();
            this.fallDistance *= 0.5F;
        }

        if (this.posY < -64.0)
        {
            this.kill();
        }

        if (!this.worldObj.isRemote)
        {
            this.setFlag(0, this.fire > 0);
        }

        this.firstUpdate = false;
        this.worldObj.theProfiler.endSection();
    }

    public int getMaxInPortalTime()
    {
        return 0;
    }

    protected void setOnFireFromLava()
    {
        if (!this.isImmuneToFire)
        {
            this.attackEntityFrom(DamageSource.lava, 4.0F);
            this.setFire(15);
        }
    }

    public void setFire(int seconds)
    {
        int level = seconds * 20;
        level = EnchantmentProtection.getFireTimeForEntity(this, level);

        if (this.fire < level)
        {
            this.fire = level;
        }
    }

    public void extinguish()
    {
        this.fire = 0;
    }

    protected void kill()
    {
        this.setDead();
    }

    public boolean isOffsetPositionInLiquid(double x, double y, double z)
    {
        AxisAlignedBB axisAlignedBB = this.getEntityBoundingBox().offset(x, y, z);
        return this.isLiquidPresentInAABB(axisAlignedBB);
    }

    private boolean isLiquidPresentInAABB(AxisAlignedBB bb)
    {
        return this.worldObj.getCollidingBoundingBoxes(this, bb).isEmpty() && !this.worldObj.isAnyLiquid(bb);
    }

    public void moveEntity(double x, double y, double z)
    {
        if (this.noClip)
        {
            this.setEntityBoundingBox(this.getEntityBoundingBox().offset(x, y, z));
            this.resetPositionToBB();
        }
        else
        {
            this.worldObj.theProfiler.startSection("move");
            double posX = this.posX;
            double posY = this.posY;
            double posZ = this.posZ;

            if (this.isInWeb)
            {
                this.isInWeb = false;
                x *= 0.25;
                y *= 0.05F;
                z *= 0.25;
                this.motionX = 0.0;
                this.motionY = 0.0;
                this.motionZ = 0.0;
            }

            double requestedX = x;
            double requestedY = y;
            double requestedZ = z;
            boolean isPlayerSneakingOnGround = this.onGround && this.isSneaking() && this instanceof EntityPlayer;

            if (isPlayerSneakingOnGround)
            {
                double sneakStepSize = 0.05;

                while (x != 0.0 && this.worldObj.getCollidingBoundingBoxes(this, this.getEntityBoundingBox().offset(x, -1.0, 0.0)).isEmpty())
                {
                    if (x < sneakStepSize && x >= -sneakStepSize)
                    {
                        x = 0.0;
                    }
                    else if (x > 0.0)
                    {
                        x -= sneakStepSize;
                    }
                    else
                    {
                        x += sneakStepSize;
                    }

                    requestedX = x;
                }

                for (;
                        z != 0.0 && this.worldObj.getCollidingBoundingBoxes(this, this.getEntityBoundingBox().offset(0.0, -1.0, z)).isEmpty();
                        requestedZ = z
                    )
                {
                    if (z < sneakStepSize && z >= -sneakStepSize)
                    {
                        z = 0.0;
                    }
                    else if (z > 0.0)
                    {
                        z -= sneakStepSize;
                    }
                    else
                    {
                        z += sneakStepSize;
                    }
                }

                for (;
                        x != 0.0
                        && z != 0.0
                        && this.worldObj.getCollidingBoundingBoxes(this, this.getEntityBoundingBox().offset(x, -1.0, z)).isEmpty();
                        requestedZ = z
                    )
                {
                    if (x < sneakStepSize && x >= -sneakStepSize)
                    {
                        x = 0.0;
                    }
                    else if (x > 0.0)
                    {
                        x -= sneakStepSize;
                    }
                    else
                    {
                        x += sneakStepSize;
                    }

                    requestedX = x;

                    if (z < sneakStepSize && z >= -sneakStepSize)
                    {
                        z = 0.0;
                    }
                    else if (z > 0.0)
                    {
                        z -= sneakStepSize;
                    }
                    else
                    {
                        z += sneakStepSize;
                    }
                }
            }

            List<AxisAlignedBB> collidingBoundingBoxes = this.worldObj.getCollidingBoundingBoxes(this, this.getEntityBoundingBox().addCoord(x, y, z));
            AxisAlignedBB entityBoundingBox = this.getEntityBoundingBox();

            for (AxisAlignedBB axisAlignedBB : collidingBoundingBoxes)
            {
                y = axisAlignedBB.calculateYOffset(this.getEntityBoundingBox(), y);
            }

            this.setEntityBoundingBox(this.getEntityBoundingBox().offset(0.0, y, 0.0));
            boolean canStepUp = this.onGround || requestedY != y && requestedY < 0.0;

            for (AxisAlignedBB collisionBoxX : collidingBoundingBoxes)
            {
                x = collisionBoxX.calculateXOffset(this.getEntityBoundingBox(), x);
            }

            this.setEntityBoundingBox(this.getEntityBoundingBox().offset(x, 0.0, 0.0));

            for (AxisAlignedBB collisionBoxZ : collidingBoundingBoxes)
            {
                z = collisionBoxZ.calculateZOffset(this.getEntityBoundingBox(), z);
            }

            this.setEntityBoundingBox(this.getEntityBoundingBox().offset(0.0, 0.0, z));

            if (this.stepHeight > 0.0F && canStepUp && (requestedX != x || requestedZ != z))
            {
                double unsteppedX = x;
                double unsteppedY = y;
                double unsteppedZ = z;
                AxisAlignedBB unsteppedBoundingBox = this.getEntityBoundingBox();
                this.setEntityBoundingBox(entityBoundingBox);
                x = requestedX;
                y = this.stepHeight;
                z = requestedZ;
                List<AxisAlignedBB> stepCollisionBoxes = this.worldObj.getCollidingBoundingBoxes(this, this.getEntityBoundingBox().addCoord(x, y, z));
                AxisAlignedBB sweptStepBoundingBox = this.getEntityBoundingBox();
                AxisAlignedBB horizontalSweepBox = sweptStepBoundingBox.addCoord(x, 0.0, z);
                double offsetY = y;

                for (AxisAlignedBB sweptCollisionBoxY : stepCollisionBoxes)
                {
                    offsetY = sweptCollisionBoxY.calculateYOffset(horizontalSweepBox, offsetY);
                }

                sweptStepBoundingBox = sweptStepBoundingBox.offset(0.0, offsetY, 0.0);
                double offsetX = x;

                for (AxisAlignedBB sweptCollisionBoxX : stepCollisionBoxes)
                {
                    offsetX = sweptCollisionBoxX.calculateXOffset(sweptStepBoundingBox, offsetX);
                }

                sweptStepBoundingBox = sweptStepBoundingBox.offset(offsetX, 0.0, 0.0);
                double offsetZ = z;

                for (AxisAlignedBB sweptCollisionBoxZ : stepCollisionBoxes)
                {
                    offsetZ = sweptCollisionBoxZ.calculateZOffset(sweptStepBoundingBox, offsetZ);
                }

                sweptStepBoundingBox = sweptStepBoundingBox.offset(0.0, 0.0, offsetZ);
                AxisAlignedBB directStepBoundingBox = this.getEntityBoundingBox();
                double directOffsetY = y;

                for (AxisAlignedBB directCollisionBoxY : stepCollisionBoxes)
                {
                    directOffsetY = directCollisionBoxY.calculateYOffset(directStepBoundingBox, directOffsetY);
                }

                directStepBoundingBox = directStepBoundingBox.offset(0.0, directOffsetY, 0.0);
                double directOffsetX = x;

                for (AxisAlignedBB directCollisionBoxX : stepCollisionBoxes)
                {
                    directOffsetX = directCollisionBoxX.calculateXOffset(directStepBoundingBox, directOffsetX);
                }

                directStepBoundingBox = directStepBoundingBox.offset(directOffsetX, 0.0, 0.0);
                double directOffsetZ = z;

                for (AxisAlignedBB directCollisionBoxZ : stepCollisionBoxes)
                {
                    directOffsetZ = directCollisionBoxZ.calculateZOffset(directStepBoundingBox, directOffsetZ);
                }

                directStepBoundingBox = directStepBoundingBox.offset(0.0, 0.0, directOffsetZ);
                double sweptDistanceSq = offsetX * offsetX + offsetZ * offsetZ;
                double directDistanceSq = directOffsetX * directOffsetX + directOffsetZ * directOffsetZ;

                if (sweptDistanceSq > directDistanceSq)
                {
                    x = offsetX;
                    z = offsetZ;
                    y = -offsetY;
                    this.setEntityBoundingBox(sweptStepBoundingBox);
                }
                else
                {
                    x = directOffsetX;
                    z = directOffsetZ;
                    y = -directOffsetY;
                    this.setEntityBoundingBox(directStepBoundingBox);
                }

                for (AxisAlignedBB settleCollisionBoxY : stepCollisionBoxes)
                {
                    y = settleCollisionBoxY.calculateYOffset(this.getEntityBoundingBox(), y);
                }

                this.setEntityBoundingBox(this.getEntityBoundingBox().offset(0.0, y, 0.0));

                if (unsteppedX * unsteppedX + unsteppedZ * unsteppedZ >= x * x + z * z)
                {
                    x = unsteppedX;
                    y = unsteppedY;
                    z = unsteppedZ;
                    this.setEntityBoundingBox(unsteppedBoundingBox);
                }
            }

            this.worldObj.theProfiler.endSection();
            this.worldObj.theProfiler.startSection("rest");
            this.resetPositionToBB();
            this.isCollidedHorizontally = requestedX != x || requestedZ != z;
            this.isCollidedVertically = requestedY != y;
            this.onGround = this.isCollidedVertically && requestedY < 0.0;
            this.isCollided = this.isCollidedHorizontally || this.isCollidedVertically;
            int blockX = MathHelper.floor_double(this.posX);
            int blockY = MathHelper.floor_double(this.posY - 0.2F);
            int blockZ = MathHelper.floor_double(this.posZ);
            BlockPos blockPos = new BlockPos(blockX, blockY, blockZ);
            Block groundBlock = this.worldObj.getBlockState(blockPos).getBlock();

            if (groundBlock.getMaterial() == Material.air)
            {
                Block block = this.worldObj.getBlockState(blockPos.down()).getBlock();

                if (block instanceof BlockFence || block instanceof BlockWall || block instanceof BlockFenceGate)
                {
                    groundBlock = block;
                    blockPos = blockPos.down();
                }
            }

            this.updateFallState(y, this.onGround, groundBlock, blockPos);

            if (requestedX != x)
            {
                this.motionX = 0.0;
            }

            if (requestedZ != z)
            {
                this.motionZ = 0.0;
            }

            if (requestedY != y)
            {
                groundBlock.onLanded(this.worldObj, this);
            }

            if (this.canTriggerWalking() && !isPlayerSneakingOnGround && this.ridingEntity == null)
            {
                double movedX = this.posX - posX;
                double movedY = this.posY - posY;
                double movedZ = this.posZ - posZ;

                if (groundBlock != Blocks.ladder)
                {
                    movedY = 0.0;
                }

                if (groundBlock != null && this.onGround)
                {
                    groundBlock.onEntityCollidedWithBlock(this.worldObj, blockPos, this);
                }

                this.distanceWalkedModified = (float)(this.distanceWalkedModified + MathHelper.sqrt_double(movedX * movedX + movedZ * movedZ) * 0.6);
                this.distanceWalkedOnStepModified = (float)(this.distanceWalkedOnStepModified + MathHelper.sqrt_double(movedX * movedX + movedY * movedY + movedZ * movedZ) * 0.6);

                if (this.distanceWalkedOnStepModified > this.nextStepDistance && groundBlock.getMaterial() != Material.air)
                {
                    this.nextStepDistance = (int)this.distanceWalkedOnStepModified + 1;

                    if (this.isInWater())
                    {
                        float volume = MathHelper.sqrt_double(
                                      this.motionX * this.motionX * 0.2F
                                      + this.motionY * this.motionY
                                      + this.motionZ * this.motionZ * 0.2F
                                  )
                                  * 0.35F;

                        if (volume > 1.0F)
                        {
                            volume = 1.0F;
                        }

                        this.playSound(this.getSwimSound(), volume, 1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.4F);
                    }

                    this.playStepSound(blockPos, groundBlock);
                }
            }

            try
            {
                this.doBlockCollisions();
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Checking entity block collision");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Entity being checked for collision");
                this.addEntityCrashInfo(crashReportCategory);
                throw new ReportedException(crashReport);
            }

            boolean isWet = this.isWet();

            if (this.worldObj.isFlammableWithin(this.getEntityBoundingBox().contract(0.001, 0.001, 0.001)))
            {
                this.dealFireDamage(1);

                if (!isWet)
                {
                    this.fire++;

                    if (this.fire == 0)
                    {
                        this.setFire(8);
                    }
                }
            }
            else if (this.fire <= 0)
            {
                this.fire = -this.fireResistance;
            }

            if (isWet && this.fire > 0)
            {
                this.playSound("random.fizz", 0.7F, 1.6F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.4F);
                this.fire = -this.fireResistance;
            }

            this.worldObj.theProfiler.endSection();
        }
    }

    private void resetPositionToBB()
    {
        this.posX = (this.getEntityBoundingBox().minX + this.getEntityBoundingBox().maxX) / 2.0;
        this.posY = this.getEntityBoundingBox().minY;
        this.posZ = (this.getEntityBoundingBox().minZ + this.getEntityBoundingBox().maxZ) / 2.0;
    }

    protected String getSwimSound()
    {
        return "game.neutral.swim";
    }

    protected void doBlockCollisions()
    {
        BlockPos blockPos = new BlockPos(
            this.getEntityBoundingBox().minX + 0.001, this.getEntityBoundingBox().minY + 0.001, this.getEntityBoundingBox().minZ + 0.001
        );
        BlockPos maxBlockPos = new BlockPos(
            this.getEntityBoundingBox().maxX - 0.001, this.getEntityBoundingBox().maxY - 0.001, this.getEntityBoundingBox().maxZ - 0.001
        );

        if (this.worldObj.isAreaLoaded(blockPos, maxBlockPos))
        {
            for (int index = blockPos.getX(); index <= maxBlockPos.getX(); index++)
            {
                for (int blockY = blockPos.getY(); blockY <= maxBlockPos.getY(); blockY++)
                {
                    for (int blockZ = blockPos.getZ(); blockZ <= maxBlockPos.getZ(); blockZ++)
                    {
                        BlockPos checkPos = new BlockPos(index, blockY, blockZ);
                        IBlockState blockState = this.worldObj.getBlockState(checkPos);

                        try
                        {
                            blockState.getBlock().onEntityCollidedWithBlock(this.worldObj, checkPos, blockState, this);
                        }
                        catch (Throwable throwable)
                        {
                            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Colliding entity with block");
                            CrashReportCategory crashReportCategory = crashReport.makeCategory("Block being collided with");
                            CrashReportCategory.addBlockInfo(crashReportCategory, checkPos, blockState);
                            throw new ReportedException(crashReport);
                        }
                    }
                }
            }
        }
    }

    protected void playStepSound(BlockPos pos, Block blockIn)
    {
        Block.SoundType block$soundtype = blockIn.stepSound;

        if (this.worldObj.getBlockState(pos.up()).getBlock() == Blocks.snow_layer)
        {
            block$soundtype = Blocks.snow_layer.stepSound;
            this.playSound(block$soundtype.getStepSound(), block$soundtype.getVolume() * 0.15F, block$soundtype.getFrequency());
        }
        else if (!blockIn.getMaterial().isLiquid())
        {
            this.playSound(block$soundtype.getStepSound(), block$soundtype.getVolume() * 0.15F, block$soundtype.getFrequency());
        }
    }

    public void playSound(String name, float volume, float pitch)
    {
        if (!this.isSilent())
        {
            this.worldObj.playSoundAtEntity(this, name, volume, pitch);
        }
    }

    public boolean isSilent()
    {
        return this.dataWatcher.getWatchableObjectByte(4) == 1;
    }

    public void setSilent(boolean isSilent)
    {
        this.dataWatcher.updateObject(4, Byte.valueOf((byte)(isSilent ? 1 : 0)));
    }

    protected boolean canTriggerWalking()
    {
        return true;
    }

    protected void updateFallState(double y, boolean onGroundIn, Block blockIn, BlockPos pos)
    {
        if (onGroundIn)
        {
            if (this.fallDistance > 0.0F)
            {
                if (blockIn != null)
                {
                    blockIn.onFallenUpon(this.worldObj, pos, this, this.fallDistance);
                }
                else
                {
                    this.fall(this.fallDistance, 1.0F);
                }

                this.fallDistance = 0.0F;
            }
        }
        else if (y < 0.0)
        {
            this.fallDistance = (float)(this.fallDistance - y);
        }
    }

    public AxisAlignedBB getCollisionBoundingBox()
    {
        return null;
    }

    protected void dealFireDamage(int amount)
    {
        if (!this.isImmuneToFire)
        {
            this.attackEntityFrom(DamageSource.inFire, amount);
        }
    }

    public final boolean isImmuneToFire()
    {
        return this.isImmuneToFire;
    }

    public void fall(float distance, float damageMultiplier)
    {
        if (this.riddenByEntity != null)
        {
            this.riddenByEntity.fall(distance, damageMultiplier);
        }
    }

    public boolean isWet()
    {
        return this.inWater
               || this.worldObj.isRainingAt(new BlockPos(this.posX, this.posY, this.posZ))
               || this.worldObj.isRainingAt(new BlockPos(this.posX, this.posY + this.height, this.posZ));
    }

    public boolean isInWater()
    {
        return this.inWater;
    }

    public boolean handleWaterMovement()
    {
        if (this.worldObj.handleMaterialAcceleration(this.getEntityBoundingBox().expand(0.0, -0.4F, 0.0).contract(0.001, 0.001, 0.001), Material.water, this)
           )
        {
            if (!this.inWater && !this.firstUpdate)
            {
                this.resetHeight();
            }

            this.fallDistance = 0.0F;
            this.inWater = true;
            this.fire = 0;
        }
        else
        {
            this.inWater = false;
        }

        return this.inWater;
    }

    protected void resetHeight()
    {
        float volume = MathHelper.sqrt_double(
                      this.motionX * this.motionX * 0.2F + this.motionY * this.motionY + this.motionZ * this.motionZ * 0.2F
                  )
                  * 0.2F;

        if (volume > 1.0F)
        {
            volume = 1.0F;
        }

        this.playSound(this.getSplashSound(), volume, 1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.4F);
        float surfaceY = MathHelper.floor_double(this.getEntityBoundingBox().minY);

        for (int index = 0; index < 1.0F + this.width * 20.0F; index++)
        {
            float bubbleOffsetX = (this.rand.nextFloat() * 2.0F - 1.0F) * this.width;
            float bubbleOffsetZ = (this.rand.nextFloat() * 2.0F - 1.0F) * this.width;
            this.worldObj
            .spawnParticle(
                EnumParticleTypes.WATER_BUBBLE,
                this.posX + bubbleOffsetX,
                surfaceY + 1.0F,
                this.posZ + bubbleOffsetZ,
                this.motionX,
                this.motionY - this.rand.nextFloat() * 0.2F,
                this.motionZ
            );
        }

        for (int splashParticle = 0; splashParticle < 1.0F + this.width * 20.0F; splashParticle++)
        {
            float splashOffsetX = (this.rand.nextFloat() * 2.0F - 1.0F) * this.width;
            float splashOffsetZ = (this.rand.nextFloat() * 2.0F - 1.0F) * this.width;
            this.worldObj
            .spawnParticle(
                EnumParticleTypes.WATER_SPLASH,
                this.posX + splashOffsetX,
                surfaceY + 1.0F,
                this.posZ + splashOffsetZ,
                this.motionX,
                this.motionY,
                this.motionZ
            );
        }
    }

    public void spawnRunningParticles()
    {
        if (this.isSprinting() && !this.isInWater())
        {
            this.createRunningParticles();
        }
    }

    protected void createRunningParticles()
    {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.posY - 0.2F);
        int z = MathHelper.floor_double(this.posZ);
        BlockPos blockPos = new BlockPos(x, y, z);
        IBlockState blockState = this.worldObj.getBlockState(blockPos);
        Block block = blockState.getBlock();

        if (block.getRenderType() != -1)
        {
            this.worldObj
            .spawnParticle(
                EnumParticleTypes.BLOCK_CRACK,
                this.posX + (this.rand.nextFloat() - 0.5) * this.width,
                this.getEntityBoundingBox().minY + 0.1,
                this.posZ + (this.rand.nextFloat() - 0.5) * this.width,
                -this.motionX * 4.0,
                1.5,
                -this.motionZ * 4.0,
                Block.getStateId(blockState)
            );
        }
    }

    protected String getSplashSound()
    {
        return "game.neutral.swim.splash";
    }

    public boolean isInsideOfMaterial(Material materialIn)
    {
        double y = this.posY + this.getEyeHeight();
        BlockPos blockPos = new BlockPos(this.posX, y, this.posZ);
        IBlockState blockState = this.worldObj.getBlockState(blockPos);
        Block block = blockState.getBlock();

        if (block.getMaterial() == materialIn)
        {
            float unfilledFraction = BlockLiquid.getLiquidHeightPercent(blockState.getBlock().getMetaFromState(blockState)) - 0.11111111F;
            float surfaceY = blockPos.getY() + 1 - unfilledFraction;
            boolean isBelowSurface = y < surfaceY;
            return !isBelowSurface && this instanceof EntityPlayer ? false : isBelowSurface;
        }
        else
        {
            return false;
        }
    }

    public boolean isInLava()
    {
        return this.worldObj.isMaterialInBB(this.getEntityBoundingBox().expand(-0.1F, -0.4F, -0.1F), Material.lava);
    }

    public void moveFlying(float strafe, float forward, float friction)
    {
        float inputScale = strafe * strafe + forward * forward;

        if (!(inputScale < 1.0E-4F))
        {
            inputScale = MathHelper.sqrt_float(inputScale);

            if (inputScale < 1.0F)
            {
                inputScale = 1.0F;
            }

            inputScale = friction / inputScale;
            strafe *= inputScale;
            forward *= inputScale;
            float sinYaw = MathHelper.sin(this.rotationYaw * (float) Math.PI / 180.0F);
            float cosYaw = MathHelper.cos(this.rotationYaw * (float) Math.PI / 180.0F);
            this.motionX += strafe * cosYaw - forward * sinYaw;
            this.motionZ += forward * cosYaw + strafe * sinYaw;
        }
    }

    public int getBrightnessForRender(float partialTicks)
    {
        BlockPos blockPos = new BlockPos(this.posX, this.posY + this.getEyeHeight(), this.posZ);
        return this.worldObj.isBlockLoaded(blockPos) ? this.worldObj.getCombinedLight(blockPos, 0) : 0;
    }

    public float getBrightness(float partialTicks)
    {
        BlockPos blockPos = new BlockPos(this.posX, this.posY + this.getEyeHeight(), this.posZ);
        return this.worldObj.isBlockLoaded(blockPos) ? this.worldObj.getLightBrightness(blockPos) : 0.0F;
    }

    public void setWorld(World worldIn)
    {
        this.worldObj = worldIn;
    }

    public void setPositionAndRotation(double x, double y, double z, float yaw, float pitch)
    {
        this.prevPosX = this.posX = x;
        this.prevPosY = this.posY = y;
        this.prevPosZ = this.posZ = z;
        this.prevRotationYaw = this.rotationYaw = yaw;
        this.prevRotationPitch = this.rotationPitch = pitch;
        double yawDifference = this.prevRotationYaw - yaw;

        if (yawDifference < -180.0)
        {
            this.prevRotationYaw += 360.0F;
        }

        if (yawDifference >= 180.0)
        {
            this.prevRotationYaw -= 360.0F;
        }

        this.setPosition(this.posX, this.posY, this.posZ);
        this.setRotation(yaw, pitch);
    }

    public void moveToBlockPosAndAngles(BlockPos pos, float rotationYawIn, float rotationPitchIn)
    {
        this.setLocationAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rotationYawIn, rotationPitchIn);
    }

    public void setLocationAndAngles(double x, double y, double z, float yaw, float pitch)
    {
        this.lastTickPosX = this.prevPosX = this.posX = x;
        this.lastTickPosY = this.prevPosY = this.posY = y;
        this.lastTickPosZ = this.prevPosZ = this.posZ = z;
        this.rotationYaw = yaw;
        this.rotationPitch = pitch;
        this.setPosition(this.posX, this.posY, this.posZ);
    }

    public float getDistanceToEntity(Entity entityIn)
    {
        float deltaX = (float)(this.posX - entityIn.posX);
        float deltaY = (float)(this.posY - entityIn.posY);
        float deltaZ = (float)(this.posZ - entityIn.posZ);
        return MathHelper.sqrt_float(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
    }

    public double getDistanceSq(double x, double y, double z)
    {
        double deltaX = this.posX - x;
        double deltaY = this.posY - y;
        double deltaZ = this.posZ - z;
        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
    }

    public double getDistanceSq(BlockPos pos)
    {
        return pos.distanceSq(this.posX, this.posY, this.posZ);
    }

    public double getDistanceSqToCenter(BlockPos pos)
    {
        return pos.distanceSqToCenter(this.posX, this.posY, this.posZ);
    }

    public double getDistance(double x, double y, double z)
    {
        double deltaX = this.posX - x;
        double deltaY = this.posY - y;
        double deltaZ = this.posZ - z;
        return MathHelper.sqrt_double(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
    }

    public double getDistanceSqToEntity(Entity entityIn)
    {
        double deltaX = this.posX - entityIn.posX;
        double deltaY = this.posY - entityIn.posY;
        double deltaZ = this.posZ - entityIn.posZ;
        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
    }

    public void onCollideWithPlayer(EntityPlayer entityIn)
    {
    }

    public void applyEntityCollision(Entity entityIn)
    {
        if (entityIn.riddenByEntity != this && entityIn.ridingEntity != this)
        {
            if (!entityIn.noClip && !this.noClip)
            {
                double x = entityIn.posX - this.posX;
                double z = entityIn.posZ - this.posZ;
                double separation = MathHelper.abs_max(x, z);

                if (separation >= 0.01F)
                {
                    separation = MathHelper.sqrt_double(separation);
                    x /= separation;
                    z /= separation;
                    double pushStrength = 1.0 / separation;

                    if (pushStrength > 1.0)
                    {
                        pushStrength = 1.0;
                    }

                    x *= pushStrength;
                    z *= pushStrength;
                    x *= 0.05F;
                    z *= 0.05F;
                    x *= 1.0F - this.entityCollisionReduction;
                    z *= 1.0F - this.entityCollisionReduction;

                    if (this.riddenByEntity == null)
                    {
                        this.addVelocity(-x, 0.0, -z);
                    }

                    if (entityIn.riddenByEntity == null)
                    {
                        entityIn.addVelocity(x, 0.0, z);
                    }
                }
            }
        }
    }

    public void addVelocity(double x, double y, double z)
    {
        this.motionX += x;
        this.motionY += y;
        this.motionZ += z;
        this.isAirBorne = true;
    }

    protected void setBeenAttacked()
    {
        this.velocityChanged = true;
    }

    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.isEntityInvulnerable(source))
        {
            return false;
        }

        this.setBeenAttacked();
        return false;
    }

    public Vec3 getLook(float partialTicks)
    {
        if (partialTicks == 1.0F)
        {
            return this.getVectorForRotation(this.rotationPitch, this.rotationYaw);
        }

        float pitch = this.prevRotationPitch + (this.rotationPitch - this.prevRotationPitch) * partialTicks;
        float yaw = this.prevRotationYaw + (this.rotationYaw - this.prevRotationYaw) * partialTicks;
        return this.getVectorForRotation(pitch, yaw);
    }

    protected final Vec3 getVectorForRotation(float pitch, float yaw)
    {
        float cosYaw = MathHelper.cos(-yaw * (float)(Math.PI / 180.0) - (float) Math.PI);
        float sinYaw = MathHelper.sin(-yaw * (float)(Math.PI / 180.0) - (float) Math.PI);
        float horizontalFactor = -MathHelper.cos(-pitch * (float)(Math.PI / 180.0));
        float y = MathHelper.sin(-pitch * (float)(Math.PI / 180.0));
        return new Vec3(sinYaw * horizontalFactor, y, cosYaw * horizontalFactor);
    }

    public Vec3 getPositionEyes(float partialTicks)
    {
        if (partialTicks == 1.0F)
        {
            return new Vec3(this.posX, this.posY + this.getEyeHeight(), this.posZ);
        }

        double x = this.prevPosX + (this.posX - this.prevPosX) * partialTicks;
        double y = this.prevPosY + (this.posY - this.prevPosY) * partialTicks + this.getEyeHeight();
        double z = this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks;
        return new Vec3(x, y, z);
    }

    public MovingObjectPosition rayTrace(double blockReachDistance, float partialTicks)
    {
        Vec3 vec3 = this.getPositionEyes(partialTicks);
        Vec3 vec31 = this.getLook(partialTicks);
        Vec3 vec32 = vec3.addVector(vec31.xCoord * blockReachDistance, vec31.yCoord * blockReachDistance, vec31.zCoord * blockReachDistance);
        return this.worldObj.rayTraceBlocks(vec3, vec32, false, false, true);
    }

    public boolean canBeCollidedWith()
    {
        return false;
    }

    public boolean canBePushed()
    {
        return false;
    }

    public void addToPlayerScore(Entity entityIn, int amount)
    {
    }

    public boolean isInRangeToRender3d(double x, double y, double z)
    {
        double deltaX = this.posX - x;
        double deltaY = this.posY - y;
        double deltaZ = this.posZ - z;
        double distance = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
        return this.isInRangeToRenderDist(distance);
    }

    public boolean isInRangeToRenderDist(double distance)
    {
        double averageEdgeLength = this.getEntityBoundingBox().getAverageEdgeLength();

        if (Double.isNaN(averageEdgeLength))
        {
            averageEdgeLength = 1.0;
        }

        averageEdgeLength *= 64.0 * this.renderDistanceWeight;
        return distance < averageEdgeLength * averageEdgeLength;
    }

    public boolean writeMountToNBT(NBTTagCompound tagCompund)
    {
        String entityString = this.getEntityString();

        if (!this.isDead && entityString != null)
        {
            tagCompund.setString("id", entityString);
            this.writeToNBT(tagCompund);
            return true;
        }
        else
        {
            return false;
        }
    }

    public boolean writeToNBTOptional(NBTTagCompound tagCompund)
    {
        String entityString = this.getEntityString();

        if (!this.isDead && entityString != null && this.riddenByEntity == null)
        {
            tagCompund.setString("id", entityString);
            this.writeToNBT(tagCompund);
            return true;
        }
        else
        {
            return false;
        }
    }

    public void writeToNBT(NBTTagCompound tagCompund)
    {
        try
        {
            tagCompund.setTag("Pos", this.newDoubleNBTList(this.posX, this.posY, this.posZ));
            tagCompund.setTag("Motion", this.newDoubleNBTList(this.motionX, this.motionY, this.motionZ));
            tagCompund.setTag("Rotation", this.newFloatNBTList(this.rotationYaw, this.rotationPitch));
            tagCompund.setFloat("FallDistance", this.fallDistance);
            tagCompund.setShort("Fire", (short)this.fire);
            tagCompund.setShort("Air", (short)this.getAir());
            tagCompund.setBoolean("OnGround", this.onGround);
            tagCompund.setInteger("Dimension", this.dimension);
            tagCompund.setBoolean("Invulnerable", this.invulnerable);
            tagCompund.setInteger("PortalCooldown", this.timeUntilPortal);
            tagCompund.setLong("UUIDMost", this.getUniqueID().getMostSignificantBits());
            tagCompund.setLong("UUIDLeast", this.getUniqueID().getLeastSignificantBits());

            if (this.getCustomNameTag() != null && this.getCustomNameTag().length() > 0)
            {
                tagCompund.setString("CustomName", this.getCustomNameTag());
                tagCompund.setBoolean("CustomNameVisible", this.getAlwaysRenderNameTag());
            }

            this.cmdResultStats.writeStatsToNBT(tagCompund);

            if (this.isSilent())
            {
                tagCompund.setBoolean("Silent", this.isSilent());
            }

            this.writeEntityToNBT(tagCompund);

            if (this.ridingEntity != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();

                if (this.ridingEntity.writeMountToNBT(nbtTagCompound))
                {
                    tagCompund.setTag("Riding", nbtTagCompound);
                }
            }
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Saving entity NBT");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("Entity being saved");
            this.addEntityCrashInfo(crashReportCategory);
            throw new ReportedException(crashReport);
        }
    }

    public void readFromNBT(NBTTagCompound tagCompund)
    {
        try
        {
            NBTTagList tagList = tagCompund.getTagList("Pos", 6);
            NBTTagList motionList = tagCompund.getTagList("Motion", 6);
            NBTTagList rotationList = tagCompund.getTagList("Rotation", 5);
            this.motionX = motionList.getDoubleAt(0);
            this.motionY = motionList.getDoubleAt(1);
            this.motionZ = motionList.getDoubleAt(2);

            if (Math.abs(this.motionX) > 10.0)
            {
                this.motionX = 0.0;
            }

            if (Math.abs(this.motionY) > 10.0)
            {
                this.motionY = 0.0;
            }

            if (Math.abs(this.motionZ) > 10.0)
            {
                this.motionZ = 0.0;
            }

            this.prevPosX = this.lastTickPosX = this.posX = tagList.getDoubleAt(0);
            this.prevPosY = this.lastTickPosY = this.posY = tagList.getDoubleAt(1);
            this.prevPosZ = this.lastTickPosZ = this.posZ = tagList.getDoubleAt(2);
            this.prevRotationYaw = this.rotationYaw = rotationList.getFloatAt(0);
            this.prevRotationPitch = this.rotationPitch = rotationList.getFloatAt(1);
            this.setRotationYawHead(this.rotationYaw);
            this.setRenderYawOffset(this.rotationYaw);
            this.fallDistance = tagCompund.getFloat("FallDistance");
            this.fire = tagCompund.getShort("Fire");
            this.setAir(tagCompund.getShort("Air"));
            this.onGround = tagCompund.getBoolean("OnGround");
            this.dimension = tagCompund.getInteger("Dimension");
            this.invulnerable = tagCompund.getBoolean("Invulnerable");
            this.timeUntilPortal = tagCompund.getInteger("PortalCooldown");

            if (tagCompund.hasKey("UUIDMost", 4) && tagCompund.hasKey("UUIDLeast", 4))
            {
                this.entityUniqueID = new UUID(tagCompund.getLong("UUIDMost"), tagCompund.getLong("UUIDLeast"));
            }
            else if (tagCompund.hasKey("UUID", 8))
            {
                this.entityUniqueID = UUID.fromString(tagCompund.getString("UUID"));
            }

            this.setPosition(this.posX, this.posY, this.posZ);
            this.setRotation(this.rotationYaw, this.rotationPitch);

            if (tagCompund.hasKey("CustomName", 8) && tagCompund.getString("CustomName").length() > 0)
            {
                this.setCustomNameTag(tagCompund.getString("CustomName"));
            }

            this.setAlwaysRenderNameTag(tagCompund.getBoolean("CustomNameVisible"));
            this.cmdResultStats.readStatsFromNBT(tagCompund);
            this.setSilent(tagCompund.getBoolean("Silent"));
            this.readEntityFromNBT(tagCompund);

            if (this.shouldSetPosAfterLoading())
            {
                this.setPosition(this.posX, this.posY, this.posZ);
            }
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Loading entity NBT");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("Entity being loaded");
            this.addEntityCrashInfo(crashReportCategory);
            throw new ReportedException(crashReport);
        }
    }

    protected boolean shouldSetPosAfterLoading()
    {
        return true;
    }

    protected final String getEntityString()
    {
        return EntityList.getEntityString(this);
    }

    protected abstract void readEntityFromNBT(NBTTagCompound tagCompund);

    protected abstract void writeEntityToNBT(NBTTagCompound tagCompound);

    public void onChunkLoad()
    {
    }

    protected NBTTagList newDoubleNBTList(double... numbers)
    {
        NBTTagList nbtTagList = new NBTTagList();

        for (double data : numbers)
        {
            nbtTagList.appendTag(new NBTTagDouble(data));
        }

        return nbtTagList;
    }

    protected NBTTagList newFloatNBTList(float... numbers)
    {
        NBTTagList nbtTagList = new NBTTagList();

        for (float data : numbers)
        {
            nbtTagList.appendTag(new NBTTagFloat(data));
        }

        return nbtTagList;
    }

    public EntityItem dropItem(Item itemIn, int size)
    {
        return this.dropItemWithOffset(itemIn, size, 0.0F);
    }

    public EntityItem dropItemWithOffset(Item itemIn, int size, float offsetY)
    {
        return this.entityDropItem(new ItemStack(itemIn, size, 0), offsetY);
    }

    public EntityItem entityDropItem(ItemStack itemStackIn, float offsetY)
    {
        if (itemStackIn.stackSize != 0 && itemStackIn.getItem() != null)
        {
            EntityItem entityItem = new EntityItem(this.worldObj, this.posX, this.posY + offsetY, this.posZ, itemStackIn);
            entityItem.setDefaultPickupDelay();
            this.worldObj.spawnEntityInWorld(entityItem);
            return entityItem;
        }
        else
        {
            return null;
        }
    }

    public boolean isEntityAlive()
    {
        return !this.isDead;
    }

    public boolean isEntityInsideOpaqueBlock()
    {
        if (this.noClip)
        {
            return false;
        }

        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);

        for (int index = 0; index < 8; index++)
        {
            int yIn = MathHelper.floor_double(this.posY + ((index >> 0) % 2 - 0.5F) * 0.1F + this.getEyeHeight());
            int xIn = MathHelper.floor_double(this.posX + ((index >> 1) % 2 - 0.5F) * this.width * 0.8F);
            int zIn = MathHelper.floor_double(this.posZ + ((index >> 2) % 2 - 0.5F) * this.width * 0.8F);

            if (blockpos$mutableblockpos.getX() != xIn || blockpos$mutableblockpos.getY() != yIn || blockpos$mutableblockpos.getZ() != zIn)
            {
                blockpos$mutableblockpos.set(xIn, yIn, zIn);

                if (this.worldObj.getBlockState(blockpos$mutableblockpos).getBlock().isVisuallyOpaque())
                {
                    return true;
                }
            }
        }

        return false;
    }

    public boolean interactFirst(EntityPlayer playerIn)
    {
        return false;
    }

    public AxisAlignedBB getCollisionBox(Entity entityIn)
    {
        return null;
    }

    public void updateRidden()
    {
        if (this.ridingEntity.isDead)
        {
            this.ridingEntity = null;
        }
        else
        {
            this.motionX = 0.0;
            this.motionY = 0.0;
            this.motionZ = 0.0;
            this.onUpdate();

            if (this.ridingEntity != null)
            {
                this.ridingEntity.updateRiderPosition();
                this.entityRiderYawDelta = this.entityRiderYawDelta + (this.ridingEntity.rotationYaw - this.ridingEntity.prevRotationYaw);
                this.entityRiderPitchDelta = this.entityRiderPitchDelta + (this.ridingEntity.rotationPitch - this.ridingEntity.prevRotationPitch);

                while (this.entityRiderYawDelta >= 180.0)
                {
                    this.entityRiderYawDelta -= 360.0;
                }

                while (this.entityRiderYawDelta < -180.0)
                {
                    this.entityRiderYawDelta += 360.0;
                }

                while (this.entityRiderPitchDelta >= 180.0)
                {
                    this.entityRiderPitchDelta -= 360.0;
                }

                while (this.entityRiderPitchDelta < -180.0)
                {
                    this.entityRiderPitchDelta += 360.0;
                }

                double yawStep = this.entityRiderYawDelta * 0.5;
                double pitchStep = this.entityRiderPitchDelta * 0.5;
                float maxStep = 10.0F;

                if (yawStep > maxStep)
                {
                    yawStep = maxStep;
                }

                if (yawStep < -maxStep)
                {
                    yawStep = -maxStep;
                }

                if (pitchStep > maxStep)
                {
                    pitchStep = maxStep;
                }

                if (pitchStep < -maxStep)
                {
                    pitchStep = -maxStep;
                }

                this.entityRiderYawDelta -= yawStep;
                this.entityRiderPitchDelta -= pitchStep;
            }
        }
    }

    public void updateRiderPosition()
    {
        if (this.riddenByEntity != null)
        {
            this.riddenByEntity.setPosition(this.posX, this.posY + this.getMountedYOffset() + this.riddenByEntity.getYOffset(), this.posZ);
        }
    }

    public double getYOffset()
    {
        return 0.0;
    }

    public double getMountedYOffset()
    {
        return this.height * 0.75;
    }

    public void mountEntity(Entity entityIn)
    {
        this.entityRiderPitchDelta = 0.0;
        this.entityRiderYawDelta = 0.0;

        if (entityIn == null)
        {
            if (this.ridingEntity != null)
            {
                this.setLocationAndAngles(
                    this.ridingEntity.posX,
                    this.ridingEntity.getEntityBoundingBox().minY + this.ridingEntity.height,
                    this.ridingEntity.posZ,
                    this.rotationYaw,
                    this.rotationPitch
                );
                this.ridingEntity.riddenByEntity = null;
            }

            this.ridingEntity = null;
        }
        else
        {
            if (this.ridingEntity != null)
            {
                this.ridingEntity.riddenByEntity = null;
            }

            if (entityIn != null)
            {
                for (Entity ridingEntity = entityIn.ridingEntity; ridingEntity != null; ridingEntity = ridingEntity.ridingEntity)
                {
                    if (ridingEntity == this)
                    {
                        return;
                    }
                }
            }

            this.ridingEntity = entityIn;
            entityIn.riddenByEntity = this;
        }
    }

    public void setPositionAndRotation2(
        double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport
    )
    {
        this.setPosition(x, y, z);
        this.setRotation(yaw, pitch);
        List<AxisAlignedBB> collidingBoundingBoxes = this.worldObj.getCollidingBoundingBoxes(this, this.getEntityBoundingBox().contract(0.03125, 0.0, 0.03125));

        if (!collidingBoundingBoxes.isEmpty())
        {
            double highestCollisionY = 0.0;

            for (AxisAlignedBB axisAlignedBB : collidingBoundingBoxes)
            {
                if (axisAlignedBB.maxY > highestCollisionY)
                {
                    highestCollisionY = axisAlignedBB.maxY;
                }
            }

            y += highestCollisionY - this.getEntityBoundingBox().minY;
            this.setPosition(x, y, z);
        }
    }

    public float getCollisionBorderSize()
    {
        return 0.1F;
    }

    public Vec3 getLookVec()
    {
        return null;
    }

    public void setPortal(BlockPos pos)
    {
        if (this.timeUntilPortal > 0)
        {
            this.timeUntilPortal = this.getPortalCooldown();
        }
        else
        {
            if (!this.worldObj.isRemote && !pos.equals(this.lastPortalPos))
            {
                this.lastPortalPos = pos;
                BlockPattern.PatternHelper blockpattern$patternhelper = Blocks.portal.createPatternHelper(this.worldObj, pos);
                double portalCornerCoord = blockpattern$patternhelper.getFinger().getAxis() == EnumFacing.Axis.X
                            ? blockpattern$patternhelper.getPos().getZ()
                            : blockpattern$patternhelper.getPos().getX();
                double x = blockpattern$patternhelper.getFinger().getAxis() == EnumFacing.Axis.X ? this.posZ : this.posX;
                x = Math.abs(
                         MathHelper.pct(
                             x - (blockpattern$patternhelper.getFinger().rotateY().getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE ? 1 : 0),
                             portalCornerCoord,
                             portalCornerCoord - blockpattern$patternhelper.getWidth()
                         )
                     );
                double y = MathHelper.pct(
                                this.posY - 1.0,
                                blockpattern$patternhelper.getPos().getY(),
                                blockpattern$patternhelper.getPos().getY() - blockpattern$patternhelper.getHeight()
                            );
                this.lastPortalVec = new Vec3(x, y, 0.0);
                this.teleportDirection = blockpattern$patternhelper.getFinger();
            }

            this.inPortal = true;
        }
    }

    public int getPortalCooldown()
    {
        return 300;
    }

    public void setVelocity(double x, double y, double z)
    {
        this.motionX = x;
        this.motionY = y;
        this.motionZ = z;
    }

    public void handleStatusUpdate(byte id)
    {
    }

    public void performHurtAnimation()
    {
    }

    public ItemStack[] getInventory()
    {
        return null;
    }

    public void setCurrentItemOrArmor(int slotIn, ItemStack stack)
    {
    }

    public boolean isBurning()
    {
        boolean isClientSide = this.worldObj != null && this.worldObj.isRemote;
        return !this.isImmuneToFire && (this.fire > 0 || isClientSide && this.getFlag(0));
    }

    public boolean isRiding()
    {
        return this.ridingEntity != null;
    }

    public boolean isSneaking()
    {
        return this.getFlag(1);
    }

    public void setSneaking(boolean sneaking)
    {
        this.setFlag(1, sneaking);
    }

    public boolean isSprinting()
    {
        return this.getFlag(3);
    }

    public void setSprinting(boolean sprinting)
    {
        this.setFlag(3, sprinting);
    }

    public boolean isInvisible()
    {
        return this.getFlag(5);
    }

    public boolean isInvisibleToPlayer(EntityPlayer player)
    {
        return player.isSpectator() ? false : this.isInvisible();
    }

    public void setInvisible(boolean invisible)
    {
        this.setFlag(5, invisible);
    }

    public boolean isEating()
    {
        return this.getFlag(4);
    }

    public void setEating(boolean eating)
    {
        this.setFlag(4, eating);
    }

    protected boolean getFlag(int flag)
    {
        return (this.dataWatcher.getWatchableObjectByte(0) & 1 << flag) != 0;
    }

    protected void setFlag(int flag, boolean set)
    {
        byte watchableObjectByte = this.dataWatcher.getWatchableObjectByte(0);

        if (set)
        {
            this.dataWatcher.updateObject(0, (byte)(watchableObjectByte | 1 << flag));
        }
        else
        {
            this.dataWatcher.updateObject(0, (byte)(watchableObjectByte & ~(1 << flag)));
        }
    }

    public int getAir()
    {
        return this.dataWatcher.getWatchableObjectShort(1);
    }

    public void setAir(int air)
    {
        this.dataWatcher.updateObject(1, (short)air);
    }

    public void onStruckByLightning(EntityLightningBolt lightningBolt)
    {
        this.attackEntityFrom(DamageSource.lightningBolt, 5.0F);
        this.fire++;

        if (this.fire == 0)
        {
            this.setFire(8);
        }
    }

    public void onKillEntity(EntityLivingBase entityLivingIn)
    {
    }

    protected boolean pushOutOfBlocks(double x, double y, double z)
    {
        BlockPos blockPos = new BlockPos(x, y, z);
        double offsetInBlockX = x - blockPos.getX();
        double offsetInBlockY = y - blockPos.getY();
        double offsetInBlockZ = z - blockPos.getZ();
        List<AxisAlignedBB> collisionBoxes = this.worldObj.getCollisionBoxes(this.getEntityBoundingBox());

        if (collisionBoxes.isEmpty() && !this.worldObj.isBlockFullCube(blockPos))
        {
            return false;
        }

        int pushDirection = 3;
        double nearestFaceDistance = 9999.0;

        if (!this.worldObj.isBlockFullCube(blockPos.west()) && offsetInBlockX < nearestFaceDistance)
        {
            nearestFaceDistance = offsetInBlockX;
            pushDirection = 0;
        }

        if (!this.worldObj.isBlockFullCube(blockPos.east()) && 1.0 - offsetInBlockX < nearestFaceDistance)
        {
            nearestFaceDistance = 1.0 - offsetInBlockX;
            pushDirection = 1;
        }

        if (!this.worldObj.isBlockFullCube(blockPos.up()) && 1.0 - offsetInBlockY < nearestFaceDistance)
        {
            nearestFaceDistance = 1.0 - offsetInBlockY;
            pushDirection = 3;
        }

        if (!this.worldObj.isBlockFullCube(blockPos.north()) && offsetInBlockZ < nearestFaceDistance)
        {
            nearestFaceDistance = offsetInBlockZ;
            pushDirection = 4;
        }

        if (!this.worldObj.isBlockFullCube(blockPos.south()) && 1.0 - offsetInBlockZ < nearestFaceDistance)
        {
            nearestFaceDistance = 1.0 - offsetInBlockZ;
            pushDirection = 5;
        }

        float motionX = this.rand.nextFloat() * 0.2F + 0.1F;

        if (pushDirection == 0)
        {
            this.motionX = -motionX;
        }

        if (pushDirection == 1)
        {
            this.motionX = motionX;
        }

        if (pushDirection == 3)
        {
            this.motionY = motionX;
        }

        if (pushDirection == 4)
        {
            this.motionZ = -motionX;
        }

        if (pushDirection == 5)
        {
            this.motionZ = motionX;
        }

        return true;
    }

    public void setInWeb()
    {
        this.isInWeb = true;
        this.fallDistance = 0.0F;
    }

    @Override
    public String getName()
    {
        if (this.hasCustomName())
        {
            return this.getCustomNameTag();
        }

        String entityString = EntityList.getEntityString(this);

        if (entityString == null)
        {
            entityString = "generic";
        }

        return StatCollector.translateToLocal("entity." + entityString + ".name");
    }

    public Entity[] getParts()
    {
        return null;
    }

    public boolean isEntityEqual(Entity entityIn)
    {
        return this == entityIn;
    }

    public float getRotationYawHead()
    {
        return 0.0F;
    }

    public void setRotationYawHead(float rotation)
    {
    }

    public void setRenderYawOffset(float offset)
    {
    }

    public boolean canAttackWithItem()
    {
        return true;
    }

    public boolean hitByEntity(Entity entityIn)
    {
        return false;
    }

    @Override
    public String toString()
    {
        return String.format(
                   "%s['%s'/%d, l='%s', x=%.2f, y=%.2f, z=%.2f]",
                   this.getClass().getSimpleName(),
                   this.getName(),
                   this.entityId,
                   this.worldObj == null ? "~NULL~" : this.worldObj.getWorldInfo().getWorldName(),
                   this.posX,
                   this.posY,
                   this.posZ
               );
    }

    public boolean isEntityInvulnerable(DamageSource source)
    {
        return this.invulnerable && source != DamageSource.outOfWorld && !source.isCreativePlayer();
    }

    public void copyLocationAndAnglesFrom(Entity entityIn)
    {
        this.setLocationAndAngles(entityIn.posX, entityIn.posY, entityIn.posZ, entityIn.rotationYaw, entityIn.rotationPitch);
    }

    public void copyDataFromOld(Entity entityIn)
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        entityIn.writeToNBT(nbtTagCompound);
        this.readFromNBT(nbtTagCompound);
        this.timeUntilPortal = entityIn.timeUntilPortal;
        this.lastPortalPos = entityIn.lastPortalPos;
        this.lastPortalVec = entityIn.lastPortalVec;
        this.teleportDirection = entityIn.teleportDirection;
    }

    public void travelToDimension(int dimensionId)
    {
        if (!this.worldObj.isRemote && !this.isDead)
        {
            this.worldObj.theProfiler.startSection("changeDimension");
            MinecraftServer server = MinecraftServer.getServer();
            int dimension = this.dimension;
            WorldServer worldServer = server.worldServerForDimension(dimension);
            WorldServer targetWorld = server.worldServerForDimension(dimensionId);
            this.dimension = dimensionId;

            if (dimension == 1 && dimensionId == 1)
            {
                targetWorld = server.worldServerForDimension(0);
                this.dimension = 0;
            }

            this.worldObj.removeEntity(this);
            this.isDead = false;
            this.worldObj.theProfiler.startSection("reposition");
            server.getConfigurationManager().transferEntityToWorld(this, dimension, worldServer, targetWorld);
            this.worldObj.theProfiler.endStartSection("reloading");
            Entity entity = EntityList.createEntityByName(EntityList.getEntityString(this), targetWorld);

            if (entity != null)
            {
                entity.copyDataFromOld(this);

                if (dimension == 1 && dimensionId == 1)
                {
                    BlockPos topSolidOrLiquidBlock = this.worldObj.getTopSolidOrLiquidBlock(targetWorld.getSpawnPoint());
                    entity.moveToBlockPosAndAngles(topSolidOrLiquidBlock, entity.rotationYaw, entity.rotationPitch);
                }

                targetWorld.spawnEntityInWorld(entity);
            }

            this.isDead = true;
            this.worldObj.theProfiler.endSection();
            worldServer.resetUpdateEntityTick();
            targetWorld.resetUpdateEntityTick();
            this.worldObj.theProfiler.endSection();
        }
    }

    public float getExplosionResistance(Explosion explosionIn, World worldIn, BlockPos pos, IBlockState blockStateIn)
    {
        return blockStateIn.getBlock().getExplosionResistance(this);
    }

    public boolean verifyExplosion(Explosion explosionIn, World worldIn, BlockPos pos, IBlockState blockStateIn, float explosionPower)
    {
        return true;
    }

    public int getMaxFallHeight()
    {
        return 3;
    }

    public Vec3 getLastPortalVec()
    {
        return this.lastPortalVec;
    }

    public EnumFacing getTeleportDirection()
    {
        return this.teleportDirection;
    }

    public boolean doesEntityNotTriggerPressurePlate()
    {
        return false;
    }

    public void addEntityCrashInfo(CrashReportCategory category)
    {
        category.addCrashSectionCallable("Entity Type", new Callable<String>()
        {
            public String call() throws Exception
            {
                return EntityList.getEntityString(Entity.this) + " (" + Entity.this.getClass().getCanonicalName() + ")";
            }
        });
        category.addCrashSection("Entity ID", this.entityId);
        category.addCrashSectionCallable("Entity Name", new Callable<String>()
        {
            public String call() throws Exception
            {
                return Entity.this.getName();
            }
        });
        category.addCrashSection("Entity's Exact location", String.format("%.2f, %.2f, %.2f", this.posX, this.posY, this.posZ));
        category.addCrashSection(
            "Entity's Block location",
            CrashReportCategory.getCoordinateInfo(
                MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ)
            )
        );
        category.addCrashSection("Entity's Momentum", String.format("%.2f, %.2f, %.2f", this.motionX, this.motionY, this.motionZ));
        category.addCrashSectionCallable("Entity's Rider", new Callable<String>()
        {
            public String call() throws Exception
            {
                return Entity.this.riddenByEntity.toString();
            }
        });
        category.addCrashSectionCallable("Entity's Vehicle", new Callable<String>()
        {
            public String call() throws Exception
            {
                return Entity.this.ridingEntity.toString();
            }
        });
    }

    public boolean canRenderOnFire()
    {
        return this.isBurning();
    }

    public UUID getUniqueID()
    {
        return this.entityUniqueID;
    }

    public boolean isPushedByWater()
    {
        return true;
    }

    @Override
    public IChatComponent getDisplayName()
    {
        ChatComponentText chatComponentText = new ChatComponentText(this.getName());
        chatComponentText.getChatStyle().setChatHoverEvent(this.getHoverEvent());
        chatComponentText.getChatStyle().setInsertion(this.getUniqueID().toString());
        return chatComponentText;
    }

    public void setCustomNameTag(String name)
    {
        this.dataWatcher.updateObject(2, name);
    }

    public String getCustomNameTag()
    {
        return this.dataWatcher.getWatchableObjectString(2);
    }

    public boolean hasCustomName()
    {
        return this.dataWatcher.getWatchableObjectString(2).length() > 0;
    }

    public void setAlwaysRenderNameTag(boolean alwaysRenderNameTag)
    {
        this.dataWatcher.updateObject(3, Byte.valueOf((byte)(alwaysRenderNameTag ? 1 : 0)));
    }

    public boolean getAlwaysRenderNameTag()
    {
        return this.dataWatcher.getWatchableObjectByte(3) == 1;
    }

    public void setPositionAndUpdate(double x, double y, double z)
    {
        this.setLocationAndAngles(x, y, z, this.rotationYaw, this.rotationPitch);
    }

    public boolean getAlwaysRenderNameTagForRender()
    {
        return this.getAlwaysRenderNameTag();
    }

    public void onDataWatcherUpdate(int dataID)
    {
    }

    public EnumFacing getHorizontalFacing()
    {
        return EnumFacing.getHorizontal(MathHelper.floor_double(this.rotationYaw * 4.0F / 360.0F + 0.5) & 3);
    }

    protected HoverEvent getHoverEvent()
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        String entityString = EntityList.getEntityString(this);
        nbtTagCompound.setString("id", this.getUniqueID().toString());

        if (entityString != null)
        {
            nbtTagCompound.setString("type", entityString);
        }

        nbtTagCompound.setString("name", this.getName());
        return new HoverEvent(HoverEvent.Action.SHOW_ENTITY, new ChatComponentText(nbtTagCompound.toString()));
    }

    public boolean isSpectatedByPlayer(EntityPlayerMP player)
    {
        return true;
    }

    public AxisAlignedBB getEntityBoundingBox()
    {
        return this.boundingBox;
    }

    public void setEntityBoundingBox(AxisAlignedBB bb)
    {
        this.boundingBox = bb;
    }

    public float getEyeHeight()
    {
        return this.height * 0.85F;
    }

    public boolean isOutsideBorder()
    {
        return this.isOutsideBorder;
    }

    public void setOutsideBorder(boolean outsideBorder)
    {
        this.isOutsideBorder = outsideBorder;
    }

    public boolean replaceItemInInventory(int inventorySlot, ItemStack itemStackIn)
    {
        return false;
    }

    @Override
    public void addChatMessage(IChatComponent component)
    {
    }

    @Override
    public boolean canCommandSenderUseCommand(int permLevel, String commandName)
    {
        return true;
    }

    @Override
    public BlockPos getPosition()
    {
        return new BlockPos(this.posX, this.posY + 0.5, this.posZ);
    }

    @Override
    public Vec3 getPositionVector()
    {
        return new Vec3(this.posX, this.posY, this.posZ);
    }

    @Override
    public World getEntityWorld()
    {
        return this.worldObj;
    }

    @Override
    public Entity getCommandSenderEntity()
    {
        return this;
    }

    @Override
    public boolean sendCommandFeedback()
    {
        return false;
    }

    @Override
    public void setCommandStat(CommandResultStats.Type type, int amount)
    {
        this.cmdResultStats.setCommandStatScore(this, type, amount);
    }

    public CommandResultStats getCommandStats()
    {
        return this.cmdResultStats;
    }

    public void setCommandStats(Entity entityIn)
    {
        this.cmdResultStats.addAllStats(entityIn.getCommandStats());
    }

    public NBTTagCompound getNBTTagCompound()
    {
        return null;
    }

    public void clientUpdateEntityNBT(NBTTagCompound compound)
    {
    }

    public boolean interactAt(EntityPlayer player, Vec3 targetVec3)
    {
        return false;
    }

    public boolean isImmuneToExplosions()
    {
        return false;
    }

    protected void applyEnchantments(EntityLivingBase entityLivingBaseIn, Entity entityIn)
    {
        if (entityIn instanceof EntityLivingBase)
        {
            EnchantmentHelper.applyThornEnchantments((EntityLivingBase)entityIn, entityLivingBaseIn);
        }

        EnchantmentHelper.applyArthropodEnchantments(entityLivingBaseIn, entityIn);
    }
}
