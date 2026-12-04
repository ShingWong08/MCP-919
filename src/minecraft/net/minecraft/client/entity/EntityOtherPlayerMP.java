package net.minecraft.client.entity;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityOtherPlayerMP extends AbstractClientPlayer
{
    private boolean isItemInUse;
    private int otherPlayerMPPosRotationIncrements;
    private double otherPlayerMPX;
    private double otherPlayerMPY;
    private double otherPlayerMPZ;
    private double otherPlayerMPYaw;
    private double otherPlayerMPPitch;

    public EntityOtherPlayerMP(World worldIn, GameProfile gameProfileIn)
    {
        super(worldIn, gameProfileIn);
        this.stepHeight = 0.0F;
        this.noClip = true;
        this.renderOffsetY = 0.25F;
        this.renderDistanceWeight = 10.0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        return true;
    }

    @Override
    public void setPositionAndRotation2(
        double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport
    )
    {
        this.otherPlayerMPX = x;
        this.otherPlayerMPY = y;
        this.otherPlayerMPZ = z;
        this.otherPlayerMPYaw = yaw;
        this.otherPlayerMPPitch = pitch;
        this.otherPlayerMPPosRotationIncrements = posRotationIncrements;
    }

    @Override
    public void onUpdate()
    {
        this.renderOffsetY = 0.0F;
        super.onUpdate();
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double deltaX = this.posX - this.prevPosX;
        double deltaZ = this.posZ - this.prevPosZ;
        float targetLimbSwingAmount = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ) * 4.0F;

        if (targetLimbSwingAmount > 1.0F)
        {
            targetLimbSwingAmount = 1.0F;
        }

        this.limbSwingAmount = this.limbSwingAmount + (targetLimbSwingAmount - this.limbSwingAmount) * 0.4F;
        this.limbSwing = this.limbSwing + this.limbSwingAmount;

        if (!this.isItemInUse && this.isEating() && this.inventory.mainInventory[this.inventory.currentItem] != null)
        {
            ItemStack itemStack = this.inventory.mainInventory[this.inventory.currentItem];
            this.setItemInUse(this.inventory.mainInventory[this.inventory.currentItem], itemStack.getItem().getMaxItemUseDuration(itemStack));
            this.isItemInUse = true;
        }
        else if (this.isItemInUse && !this.isEating())
        {
            this.clearItemInUse();
            this.isItemInUse = false;
        }
    }

    @Override
    public void onLivingUpdate()
    {
        if (this.otherPlayerMPPosRotationIncrements > 0)
        {
            double x = this.posX + (this.otherPlayerMPX - this.posX) / this.otherPlayerMPPosRotationIncrements;
            double y = this.posY + (this.otherPlayerMPY - this.posY) / this.otherPlayerMPPosRotationIncrements;
            double z = this.posZ + (this.otherPlayerMPZ - this.posZ) / this.otherPlayerMPPosRotationIncrements;
            double yawDelta = this.otherPlayerMPYaw - this.rotationYaw;

            while (yawDelta < -180.0)
            {
                yawDelta += 360.0;
            }

            while (yawDelta >= 180.0)
            {
                yawDelta -= 360.0;
            }

            this.rotationYaw = (float)(this.rotationYaw + yawDelta / this.otherPlayerMPPosRotationIncrements);
            this.rotationPitch = (float)(this.rotationPitch + (this.otherPlayerMPPitch - this.rotationPitch) / this.otherPlayerMPPosRotationIncrements);
            this.otherPlayerMPPosRotationIncrements--;
            this.setPosition(x, y, z);
            this.setRotation(this.rotationYaw, this.rotationPitch);
        }

        this.prevCameraYaw = this.cameraYaw;
        this.updateArmSwingProgress();
        float targetCameraYaw = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
        float targetCameraPitch = (float)Math.atan(-this.motionY * 0.2F) * 15.0F;

        if (targetCameraYaw > 0.1F)
        {
            targetCameraYaw = 0.1F;
        }

        if (!this.onGround || this.getHealth() <= 0.0F)
        {
            targetCameraYaw = 0.0F;
        }

        if (this.onGround || this.getHealth() <= 0.0F)
        {
            targetCameraPitch = 0.0F;
        }

        this.cameraYaw = this.cameraYaw + (targetCameraYaw - this.cameraYaw) * 0.4F;
        this.cameraPitch = this.cameraPitch + (targetCameraPitch - this.cameraPitch) * 0.8F;
    }

    @Override
    public void setCurrentItemOrArmor(int slotIn, ItemStack stack)
    {
        if (slotIn == 0)
        {
            this.inventory.mainInventory[this.inventory.currentItem] = stack;
        }
        else
        {
            this.inventory.armorInventory[slotIn - 1] = stack;
        }
    }

    @Override
    public void addChatMessage(IChatComponent component)
    {
        Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(component);
    }

    @Override
    public boolean canCommandSenderUseCommand(int permLevel, String commandName)
    {
        return false;
    }

    @Override
    public BlockPos getPosition()
    {
        return new BlockPos(this.posX + 0.5, this.posY + 0.5, this.posZ + 0.5);
    }
}
