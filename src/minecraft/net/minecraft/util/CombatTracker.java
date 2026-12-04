package net.minecraft.util;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

public class CombatTracker
{
    private final List<CombatEntry> combatEntries = Lists.newArrayList();
    private final EntityLivingBase fighter;
    private int lastDamageTime;
    private int combatStartTime;
    private int combatEndTime;
    private boolean inCombat;
    private boolean takingDamage;
    private String fallSuffix;

    public CombatTracker(EntityLivingBase fighterIn)
    {
        this.fighter = fighterIn;
    }

    public void calculateFallSuffix()
    {
        this.resetFallSuffix();

        if (this.fighter.isOnLadder())
        {
            Block block = this.fighter
                          .worldObj
                          .getBlockState(new BlockPos(this.fighter.posX, this.fighter.getEntityBoundingBox().minY, this.fighter.posZ))
                          .getBlock();

            if (block == Blocks.ladder)
            {
                this.fallSuffix = "ladder";
            }
            else if (block == Blocks.vine)
            {
                this.fallSuffix = "vines";
            }
        }
        else if (this.fighter.isInWater())
        {
            this.fallSuffix = "water";
        }
    }

    public void trackDamage(DamageSource damageSrc, float healthIn, float damageAmount)
    {
        this.reset();
        this.calculateFallSuffix();
        CombatEntry combatEntry = new CombatEntry(
            damageSrc, this.fighter.ticksExisted, healthIn, damageAmount, this.fallSuffix, this.fighter.fallDistance
        );
        this.combatEntries.add(combatEntry);
        this.lastDamageTime = this.fighter.ticksExisted;
        this.takingDamage = true;

        if (combatEntry.isLivingDamageSrc() && !this.inCombat && this.fighter.isEntityAlive())
        {
            this.inCombat = true;
            this.combatStartTime = this.fighter.ticksExisted;
            this.combatEndTime = this.combatStartTime;
            this.fighter.sendEnterCombat();
        }
    }

    public IChatComponent getDeathMessage()
    {
        if (this.combatEntries.size() == 0)
        {
            return new ChatComponentTranslation("death.attack.generic", this.fighter.getDisplayName());
        }

        CombatEntry bestCombatEntry = this.getBestCombatEntry();
        CombatEntry combatEntry = this.combatEntries.get(this.combatEntries.size() - 1);
        IChatComponent damageSrcDisplayName = combatEntry.getDamageSrcDisplayName();
        Entity entity = combatEntry.getDamageSrc().getEntity();
        IChatComponent chatComponent;

        if (bestCombatEntry != null && combatEntry.getDamageSrc() == DamageSource.fall)
        {
            IChatComponent fallCauseSourceName = bestCombatEntry.getDamageSrcDisplayName();

            if (bestCombatEntry.getDamageSrc() == DamageSource.fall || bestCombatEntry.getDamageSrc() == DamageSource.outOfWorld)
            {
                chatComponent = new ChatComponentTranslation("death.fell.accident." + this.getFallSuffix(bestCombatEntry), this.fighter.getDisplayName());
            }
            else if (fallCauseSourceName != null && (damageSrcDisplayName == null || !fallCauseSourceName.equals(damageSrcDisplayName)))
            {
                Entity fallCauseEntity = bestCombatEntry.getDamageSrc().getEntity();
                ItemStack itemStack = fallCauseEntity instanceof EntityLivingBase ? ((EntityLivingBase)fallCauseEntity).getHeldItem() : null;

                if (itemStack != null && itemStack.hasDisplayName())
                {
                    chatComponent = new ChatComponentTranslation(
                        "death.fell.assist.item", this.fighter.getDisplayName(), fallCauseSourceName, itemStack.getChatComponent()
                    );
                }
                else
                {
                    chatComponent = new ChatComponentTranslation("death.fell.assist", this.fighter.getDisplayName(), fallCauseSourceName);
                }
            }
            else if (damageSrcDisplayName != null)
            {
                ItemStack killerHeldItem = entity instanceof EntityLivingBase ? ((EntityLivingBase)entity).getHeldItem() : null;

                if (killerHeldItem != null && killerHeldItem.hasDisplayName())
                {
                    chatComponent = new ChatComponentTranslation(
                        "death.fell.finish.item", this.fighter.getDisplayName(), damageSrcDisplayName, killerHeldItem.getChatComponent()
                    );
                }
                else
                {
                    chatComponent = new ChatComponentTranslation("death.fell.finish", this.fighter.getDisplayName(), damageSrcDisplayName);
                }
            }
            else
            {
                chatComponent = new ChatComponentTranslation("death.fell.killer", this.fighter.getDisplayName());
            }
        }
        else
        {
            chatComponent = combatEntry.getDamageSrc().getDeathMessage(this.fighter);
        }

        return chatComponent;
    }

    public EntityLivingBase getBestAttacker()
    {
        EntityLivingBase entityLivingBase = null;
        EntityPlayer entityPlayer = null;
        float maxLivingDamage = 0.0F;
        float maxPlayerDamage = 0.0F;

        for (CombatEntry combatEntry : this.combatEntries)
        {
            if (combatEntry.getDamageSrc().getEntity() instanceof EntityPlayer && (entityPlayer == null || combatEntry.getDamage() > maxPlayerDamage))
            {
                maxPlayerDamage = combatEntry.getDamage();
                entityPlayer = (EntityPlayer)combatEntry.getDamageSrc().getEntity();
            }

            if (combatEntry.getDamageSrc().getEntity() instanceof EntityLivingBase && (entityLivingBase == null || combatEntry.getDamage() > maxLivingDamage))
            {
                maxLivingDamage = combatEntry.getDamage();
                entityLivingBase = (EntityLivingBase)combatEntry.getDamageSrc().getEntity();
            }
        }

        return entityPlayer != null && maxPlayerDamage >= maxLivingDamage / 3.0F ? entityPlayer : entityLivingBase;
    }

    private CombatEntry getBestCombatEntry()
    {
        CombatEntry combatEntry = null;
        CombatEntry bestSuffixEntry = null;
        int bestSuffixDamage = 0;
        float bestFallDamage = 0.0F;

        for (int index = 0; index < this.combatEntries.size(); index++)
        {
            CombatEntry currentEntry = this.combatEntries.get(index);
            CombatEntry previousEntry = index > 0 ? this.combatEntries.get(index - 1) : null;

            if ((currentEntry.getDamageSrc() == DamageSource.fall || currentEntry.getDamageSrc() == DamageSource.outOfWorld)
                    && currentEntry.getDamageAmount() > 0.0F
                    && (combatEntry == null || currentEntry.getDamageAmount() > bestFallDamage))
            {
                if (index > 0)
                {
                    combatEntry = previousEntry;
                }
                else
                {
                    combatEntry = currentEntry;
                }

                bestFallDamage = currentEntry.getDamageAmount();
            }

            if (currentEntry.getFallSuffix() != null && (bestSuffixEntry == null || currentEntry.getDamage() > bestSuffixDamage))
            {
                bestSuffixEntry = currentEntry;
            }
        }

        if (bestFallDamage > 5.0F && combatEntry != null)
        {
            return combatEntry;
        }
        else
        {
            return bestSuffixDamage > 5 && bestSuffixEntry != null ? bestSuffixEntry : null;
        }
    }

    private String getFallSuffix(CombatEntry entry)
    {
        return entry.getFallSuffix() == null ? "generic" : entry.getFallSuffix();
    }

    public int getCombatDuration()
    {
        return this.inCombat ? this.fighter.ticksExisted - this.combatStartTime : this.combatEndTime - this.combatStartTime;
    }

    private void resetFallSuffix()
    {
        this.fallSuffix = null;
    }

    public void reset()
    {
        int timeoutTicks = this.inCombat ? 300 : 100;

        if (this.takingDamage && (!this.fighter.isEntityAlive() || this.fighter.ticksExisted - this.lastDamageTime > timeoutTicks))
        {
            boolean inCombat = this.inCombat;
            this.takingDamage = false;
            this.inCombat = false;
            this.combatEndTime = this.fighter.ticksExisted;

            if (inCombat)
            {
                this.fighter.sendEndCombat();
            }

            this.combatEntries.clear();
        }
    }

    public EntityLivingBase getFighter()
    {
        return this.fighter;
    }
}
