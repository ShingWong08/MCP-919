package net.minecraft.entity.item;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityXPOrb extends Entity
{
    public int xpColor;
    public int xpOrbAge;
    public int delayBeforeCanPickup;
    private int xpOrbHealth = 5;
    private int xpValue;
    private EntityPlayer closestPlayer;
    private int xpTargetColor;

    public EntityXPOrb(World worldIn, double x, double y, double z, int expValue)
    {
        super(worldIn);
        this.setSize(0.5F, 0.5F);
        this.setPosition(x, y, z);
        this.rotationYaw = (float)(Math.random() * 360.0);
        this.motionX = (float)(Math.random() * 0.2F - 0.1F) * 2.0F;
        this.motionY = (float)(Math.random() * 0.2) * 2.0F;
        this.motionZ = (float)(Math.random() * 0.2F - 0.1F) * 2.0F;
        this.xpValue = expValue;
    }

    @Override
    protected boolean canTriggerWalking()
    {
        return false;
    }

    public EntityXPOrb(World worldIn)
    {
        super(worldIn);
        this.setSize(0.25F, 0.25F);
    }

    @Override
    protected void entityInit()
    {
    }

    @Override
    public int getBrightnessForRender(float partialTicks)
    {
        float glow = 0.5F;
        glow = MathHelper.clamp_float(glow, 0.0F, 1.0F);
        int brightness = super.getBrightnessForRender(partialTicks);
        int blockLight = brightness & 0xFF;
        int skyLight = brightness >> 16 & 0xFF;
        blockLight += (int)(glow * 15.0F * 16.0F);

        if (blockLight > 240)
        {
            blockLight = 240;
        }

        return blockLight | skyLight << 16;
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (this.delayBeforeCanPickup > 0)
        {
            this.delayBeforeCanPickup--;
        }

        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.motionY -= 0.03F;

        if (this.worldObj.getBlockState(new BlockPos(this)).getBlock().getMaterial() == Material.lava)
        {
            this.motionY = 0.2F;
            this.motionX = (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F;
            this.motionZ = (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F;
            this.playSound("random.fizz", 0.4F, 2.0F + this.rand.nextFloat() * 0.4F);
        }

        this.pushOutOfBlocks(this.posX, (this.getEntityBoundingBox().minY + this.getEntityBoundingBox().maxY) / 2.0, this.posZ);
        double distance = 8.0;

        if (this.xpTargetColor < this.xpColor - 20 + this.getEntityId() % 100)
        {
            if (this.closestPlayer == null || this.closestPlayer.getDistanceSqToEntity(this) > distance * distance)
            {
                this.closestPlayer = this.worldObj.getClosestPlayerToEntity(this, distance);
            }

            this.xpTargetColor = this.xpColor;
        }

        if (this.closestPlayer != null && this.closestPlayer.isSpectator())
        {
            this.closestPlayer = null;
        }

        if (this.closestPlayer != null)
        {
            double toPlayerX = (this.closestPlayer.posX - this.posX) / distance;
            double toPlayerY = (this.closestPlayer.posY + this.closestPlayer.getEyeHeight() - this.posY) / distance;
            double toPlayerZ = (this.closestPlayer.posZ - this.posZ) / distance;
            double relativeDistance = Math.sqrt(toPlayerX * toPlayerX + toPlayerY * toPlayerY + toPlayerZ * toPlayerZ);
            double pullStrength = 1.0 - relativeDistance;

            if (pullStrength > 0.0)
            {
                pullStrength *= pullStrength;
                this.motionX += toPlayerX / relativeDistance * pullStrength * 0.1;
                this.motionY += toPlayerY / relativeDistance * pullStrength * 0.1;
                this.motionZ += toPlayerZ / relativeDistance * pullStrength * 0.1;
            }
        }

        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        float frictionFactor = 0.98F;

        if (this.onGround)
        {
            frictionFactor = this.worldObj
                .getBlockState(
                    new BlockPos(
                        MathHelper.floor_double(this.posX),
                        MathHelper.floor_double(this.getEntityBoundingBox().minY) - 1,
                        MathHelper.floor_double(this.posZ)
                    )
                )
                .getBlock()
                .slipperiness
                * 0.98F;
        }

        this.motionX *= frictionFactor;
        this.motionY *= 0.98F;
        this.motionZ *= frictionFactor;

        if (this.onGround)
        {
            this.motionY *= -0.9F;
        }

        this.xpColor++;
        this.xpOrbAge++;

        if (this.xpOrbAge >= 6000)
        {
            this.setDead();
        }
    }

    @Override
    public boolean handleWaterMovement()
    {
        return this.worldObj.handleMaterialAcceleration(this.getEntityBoundingBox(), Material.water, this);
    }

    @Override
    protected void dealFireDamage(int amount)
    {
        this.attackEntityFrom(DamageSource.inFire, amount);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.isEntityInvulnerable(source))
        {
            return false;
        }

        this.setBeenAttacked();
        this.xpOrbHealth = (int)(this.xpOrbHealth - amount);

        if (this.xpOrbHealth <= 0)
        {
            this.setDead();
        }

        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        tagCompound.setShort("Health", (byte)this.xpOrbHealth);
        tagCompound.setShort("Age", (short)this.xpOrbAge);
        tagCompound.setShort("Value", (short)this.xpValue);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        this.xpOrbHealth = tagCompund.getShort("Health") & 255;
        this.xpOrbAge = tagCompund.getShort("Age");
        this.xpValue = tagCompund.getShort("Value");
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer entityIn)
    {
        if (!this.worldObj.isRemote)
        {
            if (this.delayBeforeCanPickup == 0 && entityIn.xpCooldown == 0)
            {
                entityIn.xpCooldown = 2;
                this.worldObj
                .playSoundAtEntity(entityIn, "random.orb", 0.1F, 0.5F * ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.7F + 1.8F));
                entityIn.onItemPickup(this, 1);
                entityIn.addExperience(this.xpValue);
                this.setDead();
            }
        }
    }

    public int getXpValue()
    {
        return this.xpValue;
    }

    public int getTextureByXP()
    {
        if (this.xpValue >= 2477)
        {
            return 10;
        }
        else if (this.xpValue >= 1237)
        {
            return 9;
        }
        else if (this.xpValue >= 617)
        {
            return 8;
        }
        else if (this.xpValue >= 307)
        {
            return 7;
        }
        else if (this.xpValue >= 149)
        {
            return 6;
        }
        else if (this.xpValue >= 73)
        {
            return 5;
        }
        else if (this.xpValue >= 37)
        {
            return 4;
        }
        else if (this.xpValue >= 17)
        {
            return 3;
        }
        else if (this.xpValue >= 7)
        {
            return 2;
        }
        else
        {
            return this.xpValue >= 3 ? 1 : 0;
        }
    }

    public static int getXPSplit(int expValue)
    {
        if (expValue >= 2477)
        {
            return 2477;
        }
        else if (expValue >= 1237)
        {
            return 1237;
        }
        else if (expValue >= 617)
        {
            return 617;
        }
        else if (expValue >= 307)
        {
            return 307;
        }
        else if (expValue >= 149)
        {
            return 149;
        }
        else if (expValue >= 73)
        {
            return 73;
        }
        else if (expValue >= 37)
        {
            return 37;
        }
        else if (expValue >= 17)
        {
            return 17;
        }
        else if (expValue >= 7)
        {
            return 7;
        }
        else
        {
            return expValue >= 3 ? 3 : 1;
        }
    }

    @Override
    public boolean canAttackWithItem()
    {
        return false;
    }
}
