package net.minecraft.entity.projectile;

import java.util.Arrays;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemFishFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.StatList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.util.WeightedRandom;
import net.minecraft.util.WeightedRandomFishable;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityFishHook extends Entity
{
    private static final List<WeightedRandomFishable> JUNK = Arrays.asList(
            new WeightedRandomFishable(new ItemStack(Items.leather_boots), 10).setMaxDamagePercent(0.9F),
            new WeightedRandomFishable(new ItemStack(Items.leather), 10),
            new WeightedRandomFishable(new ItemStack(Items.bone), 10),
            new WeightedRandomFishable(new ItemStack(Items.potionitem), 10),
            new WeightedRandomFishable(new ItemStack(Items.string), 5),
            new WeightedRandomFishable(new ItemStack(Items.fishing_rod), 2).setMaxDamagePercent(0.9F),
            new WeightedRandomFishable(new ItemStack(Items.bowl), 10),
            new WeightedRandomFishable(new ItemStack(Items.stick), 5),
            new WeightedRandomFishable(new ItemStack(Items.dye, 10, EnumDyeColor.BLACK.getDyeDamage()), 1),
            new WeightedRandomFishable(new ItemStack(Blocks.tripwire_hook), 10),
            new WeightedRandomFishable(new ItemStack(Items.rotten_flesh), 10)
        );
    private static final List<WeightedRandomFishable> TREASURE = Arrays.asList(
            new WeightedRandomFishable(new ItemStack(Blocks.waterlily), 1),
            new WeightedRandomFishable(new ItemStack(Items.name_tag), 1),
            new WeightedRandomFishable(new ItemStack(Items.saddle), 1),
            new WeightedRandomFishable(new ItemStack(Items.bow), 1).setMaxDamagePercent(0.25F).setEnchantable(),
            new WeightedRandomFishable(new ItemStack(Items.fishing_rod), 1).setMaxDamagePercent(0.25F).setEnchantable(),
            new WeightedRandomFishable(new ItemStack(Items.book), 1).setEnchantable()
        );
    private static final List<WeightedRandomFishable> FISH = Arrays.asList(
            new WeightedRandomFishable(new ItemStack(Items.fish, 1, ItemFishFood.FishType.COD.getMetadata()), 60),
            new WeightedRandomFishable(new ItemStack(Items.fish, 1, ItemFishFood.FishType.SALMON.getMetadata()), 25),
            new WeightedRandomFishable(new ItemStack(Items.fish, 1, ItemFishFood.FishType.CLOWNFISH.getMetadata()), 2),
            new WeightedRandomFishable(new ItemStack(Items.fish, 1, ItemFishFood.FishType.PUFFERFISH.getMetadata()), 13)
        );
    private int xTile = -1;
    private int yTile = -1;
    private int zTile = -1;
    private Block inTile;
    private boolean inGround;
    public int shake;
    public EntityPlayer angler;
    private int ticksInGround;
    private int ticksInAir;
    private int ticksCatchable;
    private int ticksCaughtDelay;
    private int ticksCatchableDelay;
    private float fishApproachAngle;
    public Entity caughtEntity;
    private int fishPosRotationIncrements;
    private double fishX;
    private double fishY;
    private double fishZ;
    private double fishYaw;
    private double fishPitch;
    private double clientMotionX;
    private double clientMotionY;
    private double clientMotionZ;

    public static List<WeightedRandomFishable> getFishList()
    {
        return FISH;
    }

    public EntityFishHook(World worldIn)
    {
        super(worldIn);
        this.setSize(0.25F, 0.25F);
        this.ignoreFrustumCheck = true;
    }

    public EntityFishHook(World worldIn, double x, double y, double z, EntityPlayer anglerIn)
    {
        this(worldIn);
        this.setPosition(x, y, z);
        this.ignoreFrustumCheck = true;
        this.angler = anglerIn;
        anglerIn.fishEntity = this;
    }

    public EntityFishHook(World worldIn, EntityPlayer fishingPlayer)
    {
        super(worldIn);
        this.ignoreFrustumCheck = true;
        this.angler = fishingPlayer;
        this.angler.fishEntity = this;
        this.setSize(0.25F, 0.25F);
        this.setLocationAndAngles(
            fishingPlayer.posX,
            fishingPlayer.posY + fishingPlayer.getEyeHeight(),
            fishingPlayer.posZ,
            fishingPlayer.rotationYaw,
            fishingPlayer.rotationPitch
        );
        this.posX = this.posX - MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F;
        this.posY -= 0.1F;
        this.posZ = this.posZ - MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F;
        this.setPosition(this.posX, this.posY, this.posZ);
        float initialSpeed = 0.4F;
        this.motionX = -MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI)
                             * MathHelper.cos(this.rotationPitch / 180.0F * (float) Math.PI)
                             * initialSpeed;
        this.motionZ = MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI)
                             * MathHelper.cos(this.rotationPitch / 180.0F * (float) Math.PI)
                             * initialSpeed;
        this.motionY = -MathHelper.sin(this.rotationPitch / 180.0F * (float) Math.PI) * initialSpeed;
        this.handleHookCasting(this.motionX, this.motionY, this.motionZ, 1.5F, 1.0F);
    }

    @Override
    protected void entityInit()
    {
    }

    @Override
    public boolean isInRangeToRenderDist(double distance)
    {
        double maxRenderDistance = this.getEntityBoundingBox().getAverageEdgeLength() * 4.0;

        if (Double.isNaN(maxRenderDistance))
        {
            maxRenderDistance = 4.0;
        }

        maxRenderDistance *= 64.0;
        return distance < maxRenderDistance * maxRenderDistance;
    }

    public void handleHookCasting(double motionX, double motionY, double motionZ, float velocity, float inaccuracy)
    {
        float motionLength = MathHelper.sqrt_double(motionX * motionX + motionY * motionY + motionZ * motionZ);
        motionX /= motionLength;
        motionY /= motionLength;
        motionZ /= motionLength;
        motionX += this.rand.nextGaussian() * 0.0075F * inaccuracy;
        motionY += this.rand.nextGaussian() * 0.0075F * inaccuracy;
        motionZ += this.rand.nextGaussian() * 0.0075F * inaccuracy;
        motionX *= velocity;
        motionY *= velocity;
        motionZ *= velocity;
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
        float horizontalSpeed = MathHelper.sqrt_double(motionX * motionX + motionZ * motionZ);
        this.prevRotationYaw = this.rotationYaw = (float)(MathHelper.atan2(motionX, motionZ) * 180.0 / (float) Math.PI);
        this.prevRotationPitch = this.rotationPitch = (float)(MathHelper.atan2(motionY, horizontalSpeed) * 180.0 / (float) Math.PI);
        this.ticksInGround = 0;
    }

    @Override
    public void setPositionAndRotation2(
        double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport
    )
    {
        this.fishX = x;
        this.fishY = y;
        this.fishZ = z;
        this.fishYaw = yaw;
        this.fishPitch = pitch;
        this.fishPosRotationIncrements = posRotationIncrements;
        this.motionX = this.clientMotionX;
        this.motionY = this.clientMotionY;
        this.motionZ = this.clientMotionZ;
    }

    @Override
    public void setVelocity(double x, double y, double z)
    {
        this.clientMotionX = this.motionX = x;
        this.clientMotionY = this.motionY = y;
        this.clientMotionZ = this.motionZ = z;
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (this.fishPosRotationIncrements > 0)
        {
            double x = this.posX + (this.fishX - this.posX) / this.fishPosRotationIncrements;
            double y = this.posY + (this.fishY - this.posY) / this.fishPosRotationIncrements;
            double z = this.posZ + (this.fishZ - this.posZ) / this.fishPosRotationIncrements;
            double yawDelta = MathHelper.wrapAngleTo180_double(this.fishYaw - this.rotationYaw);
            this.rotationYaw = (float)(this.rotationYaw + yawDelta / this.fishPosRotationIncrements);
            this.rotationPitch = (float)(this.rotationPitch + (this.fishPitch - this.rotationPitch) / this.fishPosRotationIncrements);
            this.fishPosRotationIncrements--;
            this.setPosition(x, y, z);
            this.setRotation(this.rotationYaw, this.rotationPitch);
        }
        else
        {
            if (!this.worldObj.isRemote)
            {
                ItemStack currentEquippedItem = this.angler.getCurrentEquippedItem();

                if (this.angler.isDead
                        || !this.angler.isEntityAlive()
                        || currentEquippedItem == null
                        || currentEquippedItem.getItem() != Items.fishing_rod
                        || this.getDistanceSqToEntity(this.angler) > 1024.0)
                {
                    this.setDead();
                    this.angler.fishEntity = null;
                    return;
                }

                if (this.caughtEntity != null)
                {
                    if (!this.caughtEntity.isDead)
                    {
                        this.posX = this.caughtEntity.posX;
                        double height = this.caughtEntity.height;
                        this.posY = this.caughtEntity.getEntityBoundingBox().minY + height * 0.8;
                        this.posZ = this.caughtEntity.posZ;
                        return;
                    }

                    this.caughtEntity = null;
                }
            }

            if (this.shake > 0)
            {
                this.shake--;
            }

            if (this.inGround)
            {
                if (this.worldObj.getBlockState(new BlockPos(this.xTile, this.yTile, this.zTile)).getBlock()
                        == this.inTile)
                {
                    this.ticksInGround++;

                    if (this.ticksInGround == 1200)
                    {
                        this.setDead();
                    }

                    return;
                }

                this.inGround = false;
                this.motionX = this.motionX * (this.rand.nextFloat() * 0.2F);
                this.motionY = this.motionY * (this.rand.nextFloat() * 0.2F);
                this.motionZ = this.motionZ * (this.rand.nextFloat() * 0.2F);
                this.ticksInGround = 0;
                this.ticksInAir = 0;
            }
            else
            {
                this.ticksInAir++;
            }

            Vec3 vec31 = new Vec3(this.posX, this.posY, this.posZ);
            Vec3 vec3 = new Vec3(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
            MovingObjectPosition movingObjectPosition = this.worldObj.rayTraceBlocks(vec31, vec3);
            vec31 = new Vec3(this.posX, this.posY, this.posZ);
            vec3 = new Vec3(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);

            if (movingObjectPosition != null)
            {
                vec3 = new Vec3(
                    movingObjectPosition.hitVec.xCoord,
                    movingObjectPosition.hitVec.yCoord,
                    movingObjectPosition.hitVec.zCoord
                );
            }

            Entity entity = null;
            List<Entity> entities = this.worldObj
                                .getEntitiesWithinAABBExcludingEntity(this, this.getEntityBoundingBox().addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0, 1.0, 1.0));
            double closestDistanceSq = 0.0;

            for (int index = 0; index < entities.size(); index++)
            {
                Entity candidateEntity = entities.get(index);

                if (candidateEntity.canBeCollidedWith() && (candidateEntity != this.angler || this.ticksInAir >= 5))
                {
                    float hitboxExpansion = 0.3F;
                    AxisAlignedBB axisAlignedBB = candidateEntity.getEntityBoundingBox().expand(hitboxExpansion, hitboxExpansion, hitboxExpansion);
                    MovingObjectPosition entityIntercept = axisAlignedBB.calculateIntercept(vec31, vec3);

                    if (entityIntercept != null)
                    {
                        double hitDistanceSq = vec31.squareDistanceTo(entityIntercept.hitVec);

                        if (hitDistanceSq < closestDistanceSq || closestDistanceSq == 0.0)
                        {
                            entity = candidateEntity;
                            closestDistanceSq = hitDistanceSq;
                        }
                    }
                }
            }

            if (entity != null)
            {
                movingObjectPosition = new MovingObjectPosition(entity);
            }

            if (movingObjectPosition != null)
            {
                if (movingObjectPosition.entityHit != null)
                {
                    if (movingObjectPosition.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, this.angler), 0.0F))
                    {
                        this.caughtEntity = movingObjectPosition.entityHit;
                    }
                }
                else
                {
                    this.inGround = true;
                }
            }

            if (!this.inGround)
            {
                this.moveEntity(this.motionX, this.motionY, this.motionZ);
                float horizontalSpeed = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
                this.rotationYaw = (float)(MathHelper.atan2(this.motionX, this.motionZ) * 180.0 / (float) Math.PI);
                this.rotationPitch = (float)(MathHelper.atan2(this.motionY, horizontalSpeed) * 180.0 / (float) Math.PI);

                while (this.rotationPitch - this.prevRotationPitch < -180.0F)
                {
                    this.prevRotationPitch -= 360.0F;
                }

                while (this.rotationPitch - this.prevRotationPitch >= 180.0F)
                {
                    this.prevRotationPitch += 360.0F;
                }

                while (this.rotationYaw - this.prevRotationYaw < -180.0F)
                {
                    this.prevRotationYaw -= 360.0F;
                }

                while (this.rotationYaw - this.prevRotationYaw >= 180.0F)
                {
                    this.prevRotationYaw += 360.0F;
                }

                this.rotationPitch = this.prevRotationPitch + (this.rotationPitch - this.prevRotationPitch) * 0.2F;
                this.rotationYaw = this.prevRotationYaw + (this.rotationYaw - this.prevRotationYaw) * 0.2F;
                float motionMultiplier = 0.92F;

                if (this.onGround || this.isCollidedHorizontally)
                {
                    motionMultiplier = 0.5F;
                }

                int sliceCount = 5;
                double submergedFraction = 0.0;

                for (int slice = 0; slice < sliceCount; slice++)
                {
                    AxisAlignedBB entityBoundingBox = this.getEntityBoundingBox();
                    double boxHeight = entityBoundingBox.maxY - entityBoundingBox.minY;
                    double sliceMinY = entityBoundingBox.minY + boxHeight * slice / sliceCount;
                    double sliceMaxY = entityBoundingBox.minY + boxHeight * (slice + 1) / sliceCount;
                    AxisAlignedBB sliceBox = new AxisAlignedBB(
                        entityBoundingBox.minX, sliceMinY, entityBoundingBox.minZ, entityBoundingBox.maxX, sliceMaxY, entityBoundingBox.maxZ
                    );

                    if (this.worldObj.isAABBInMaterial(sliceBox, Material.water))
                    {
                        submergedFraction += 1.0 / sliceCount;
                    }
                }

                if (!this.worldObj.isRemote && submergedFraction > 0.0)
                {
                    WorldServer worldServer = (WorldServer)this.worldObj;
                    int countdownStep = 1;
                    BlockPos blockPos = new BlockPos(this).up();

                    if (this.rand.nextFloat() < 0.25F && this.worldObj.isRainingAt(blockPos))
                    {
                        countdownStep = 2;
                    }

                    if (this.rand.nextFloat() < 0.5F && !this.worldObj.canSeeSky(blockPos))
                    {
                        countdownStep--;
                    }

                    if (this.ticksCatchable > 0)
                    {
                        this.ticksCatchable--;

                        if (this.ticksCatchable <= 0)
                        {
                            this.ticksCaughtDelay = 0;
                            this.ticksCatchableDelay = 0;
                        }
                    }
                    else if (this.ticksCatchableDelay > 0)
                    {
                        this.ticksCatchableDelay -= countdownStep;

                        if (this.ticksCatchableDelay <= 0)
                        {
                            this.motionY -= 0.2F;
                            this.playSound("random.splash", 0.25F, 1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.4F);
                            float hookBlockY = MathHelper.floor_double(this.getEntityBoundingBox().minY);
                            worldServer.spawnParticle(
                                EnumParticleTypes.WATER_BUBBLE,
                                this.posX,
                                hookBlockY + 1.0F,
                                this.posZ,
                                (int)(1.0F + this.width * 20.0F),
                                this.width,
                                0.0,
                                this.width,
                                0.2F
                            );
                            worldServer.spawnParticle(
                                EnumParticleTypes.WATER_WAKE,
                                this.posX,
                                hookBlockY + 1.0F,
                                this.posZ,
                                (int)(1.0F + this.width * 20.0F),
                                this.width,
                                0.0,
                                this.width,
                                0.2F
                            );
                            this.ticksCatchable = MathHelper.getRandomIntegerInRange(this.rand, 10, 30);
                        }
                        else
                        {
                            this.fishApproachAngle = (float)(this.fishApproachAngle + this.rand.nextGaussian() * 4.0);
                            float approachAngleRadians = this.fishApproachAngle * (float)(Math.PI / 180.0);
                            float xOffset = MathHelper.sin(approachAngleRadians);
                            float zOffset = MathHelper.cos(approachAngleRadians);
                            double xCoord = this.posX + xOffset * this.ticksCatchableDelay * 0.1F;
                            double yCoord = MathHelper.floor_double(this.getEntityBoundingBox().minY) + 1.0F;
                            double zCoord = this.posZ + zOffset * this.ticksCatchableDelay * 0.1F;
                            Block approachBlock = worldServer.getBlockState(new BlockPos((int)xCoord, (int)yCoord - 1, (int)zCoord)).getBlock();

                            if (approachBlock == Blocks.water || approachBlock == Blocks.flowing_water)
                            {
                                if (this.rand.nextFloat() < 0.15F)
                                {
                                    worldServer.spawnParticle(EnumParticleTypes.WATER_BUBBLE, xCoord, yCoord - 0.1F, zCoord, 1, xOffset, 0.1, zOffset, 0.0);
                                }

                                float wakeSpeedZ = xOffset * 0.04F;
                                float wakeSpeedX = zOffset * 0.04F;
                                worldServer.spawnParticle(EnumParticleTypes.WATER_WAKE, xCoord, yCoord, zCoord, 0, wakeSpeedX, 0.01, -wakeSpeedZ, 1.0);
                                worldServer.spawnParticle(EnumParticleTypes.WATER_WAKE, xCoord, yCoord, zCoord, 0, -wakeSpeedX, 0.01, wakeSpeedZ, 1.0);
                            }
                        }
                    }
                    else if (this.ticksCaughtDelay > 0)
                    {
                        this.ticksCaughtDelay -= countdownStep;
                        float splashChance = 0.15F;

                        if (this.ticksCaughtDelay < 20)
                        {
                            splashChance = (float)(splashChance + (20 - this.ticksCaughtDelay) * 0.05);
                        }
                        else if (this.ticksCaughtDelay < 40)
                        {
                            splashChance = (float)(splashChance + (40 - this.ticksCaughtDelay) * 0.02);
                        }
                        else if (this.ticksCaughtDelay < 60)
                        {
                            splashChance = (float)(splashChance + (60 - this.ticksCaughtDelay) * 0.01);
                        }

                        if (this.rand.nextFloat() < splashChance)
                        {
                            float splashAngle = MathHelper.randomFloatClamp(this.rand, 0.0F, 360.0F) * (float)(Math.PI / 180.0);
                            float splashDistance = MathHelper.randomFloatClamp(this.rand, 25.0F, 60.0F);
                            double splashX = this.posX + MathHelper.sin(splashAngle) * splashDistance * 0.1F;
                            double splashY = MathHelper.floor_double(this.getEntityBoundingBox().minY) + 1.0F;
                            double splashZ = this.posZ + MathHelper.cos(splashAngle) * splashDistance * 0.1F;
                            Block block = worldServer.getBlockState(new BlockPos((int)splashX, (int)splashY - 1, (int)splashZ)).getBlock();

                            if (block == Blocks.water || block == Blocks.flowing_water)
                            {
                                worldServer.spawnParticle(EnumParticleTypes.WATER_SPLASH, splashX, splashY, splashZ, 2 + this.rand.nextInt(2), 0.1F, 0.0, 0.1F, 0.0);
                            }
                        }

                        if (this.ticksCaughtDelay <= 0)
                        {
                            this.fishApproachAngle = MathHelper.randomFloatClamp(this.rand, 0.0F, 360.0F);
                            this.ticksCatchableDelay = MathHelper.getRandomIntegerInRange(this.rand, 20, 80);
                        }
                    }
                    else
                    {
                        this.ticksCaughtDelay = MathHelper.getRandomIntegerInRange(this.rand, 100, 900);
                        this.ticksCaughtDelay = this.ticksCaughtDelay - EnchantmentHelper.getLureModifier(this.angler) * 20 * 5;
                    }

                    if (this.ticksCatchable > 0)
                    {
                        this.motionY = this.motionY
                                             - this.rand.nextFloat() * this.rand.nextFloat() * this.rand.nextFloat() * 0.2;
                    }
                }

                double buoyancy = submergedFraction * 2.0 - 1.0;
                this.motionY += 0.04F * buoyancy;

                if (submergedFraction > 0.0)
                {
                    motionMultiplier = (float)(motionMultiplier * 0.9);
                    this.motionY *= 0.8;
                }

                this.motionX *= motionMultiplier;
                this.motionY *= motionMultiplier;
                this.motionZ *= motionMultiplier;
                this.setPosition(this.posX, this.posY, this.posZ);
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        tagCompound.setShort("xTile", (short)this.xTile);
        tagCompound.setShort("yTile", (short)this.yTile);
        tagCompound.setShort("zTile", (short)this.zTile);
        ResourceLocation name = Block.blockRegistry.getNameForObject(this.inTile);
        tagCompound.setString("inTile", name == null ? "" : name.toString());
        tagCompound.setByte("shake", (byte)this.shake);
        tagCompound.setByte("inGround", (byte)(this.inGround ? 1 : 0));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        this.xTile = tagCompund.getShort("xTile");
        this.yTile = tagCompund.getShort("yTile");
        this.zTile = tagCompund.getShort("zTile");

        if (tagCompund.hasKey("inTile", 8))
        {
            this.inTile = Block.getBlockFromName(tagCompund.getString("inTile"));
        }
        else
        {
            this.inTile = Block.getBlockById(tagCompund.getByte("inTile") & 255);
        }

        this.shake = tagCompund.getByte("shake") & 255;
        this.inGround = tagCompund.getByte("inGround") == 1;
    }

    public int handleHookRetraction()
    {
        if (this.worldObj.isRemote)
        {
            return 0;
        }

        int rodDamage = 0;

        if (this.caughtEntity != null)
        {
            double entityDeltaX = this.angler.posX - this.posX;
            double entityDeltaY = this.angler.posY - this.posY;
            double entityDeltaZ = this.angler.posZ - this.posZ;
            double entityDistance = MathHelper.sqrt_double(entityDeltaX * entityDeltaX + entityDeltaY * entityDeltaY + entityDeltaZ * entityDeltaZ);
            double entityPullStrength = 0.1;
            this.caughtEntity.motionX += entityDeltaX * entityPullStrength;
            this.caughtEntity.motionY = this.caughtEntity.motionY + (entityDeltaY * entityPullStrength + MathHelper.sqrt_double(entityDistance) * 0.08);
            this.caughtEntity.motionZ += entityDeltaZ * entityPullStrength;
            rodDamage = 3;
        }
        else if (this.ticksCatchable > 0)
        {
            EntityItem entityItem = new EntityItem(this.worldObj, this.posX, this.posY, this.posZ, this.getFishingResult());
            double itemDeltaX = this.angler.posX - this.posX;
            double itemDeltaY = this.angler.posY - this.posY;
            double itemDeltaZ = this.angler.posZ - this.posZ;
            double itemDistance = MathHelper.sqrt_double(itemDeltaX * itemDeltaX + itemDeltaY * itemDeltaY + itemDeltaZ * itemDeltaZ);
            double itemPullStrength = 0.1;
            entityItem.motionX = itemDeltaX * itemPullStrength;
            entityItem.motionY = itemDeltaY * itemPullStrength + MathHelper.sqrt_double(itemDistance) * 0.08;
            entityItem.motionZ = itemDeltaZ * itemPullStrength;
            this.worldObj.spawnEntityInWorld(entityItem);
            this.angler
            .worldObj
            .spawnEntityInWorld(
                new EntityXPOrb(
                    this.angler.worldObj,
                    this.angler.posX,
                    this.angler.posY + 0.5,
                    this.angler.posZ + 0.5,
                    this.rand.nextInt(6) + 1
                )
            );
            rodDamage = 1;
        }

        if (this.inGround)
        {
            rodDamage = 2;
        }

        this.setDead();
        this.angler.fishEntity = null;
        return rodDamage;
    }

    private ItemStack getFishingResult()
    {
        float roll = this.worldObj.rand.nextFloat();
        int luckOfSeaModifier = EnchantmentHelper.getLuckOfSeaModifier(this.angler);
        int lureModifier = EnchantmentHelper.getLureModifier(this.angler);
        float junkChance = 0.1F - luckOfSeaModifier * 0.025F - lureModifier * 0.01F;
        float treasureChance = 0.05F + luckOfSeaModifier * 0.01F - lureModifier * 0.01F;
        junkChance = MathHelper.clamp_float(junkChance, 0.0F, 1.0F);
        treasureChance = MathHelper.clamp_float(treasureChance, 0.0F, 1.0F);

        if (roll < junkChance)
        {
            this.angler.triggerAchievement(StatList.junkFishedStat);
            return WeightedRandom.getRandomItem(this.rand, JUNK).getItemStack(this.rand);
        }
        else
        {
            roll -= junkChance;

            if (roll < treasureChance)
            {
                this.angler.triggerAchievement(StatList.treasureFishedStat);
                return WeightedRandom.getRandomItem(this.rand, TREASURE).getItemStack(this.rand);
            }
            else
            {
                roll -= treasureChance;
                this.angler.triggerAchievement(StatList.fishCaughtStat);
                return WeightedRandom.getRandomItem(this.rand, FISH).getItemStack(this.rand);
            }
        }
    }

    @Override
    public void setDead()
    {
        super.setDead();

        if (this.angler != null)
        {
            this.angler.fishEntity = null;
        }
    }
}
