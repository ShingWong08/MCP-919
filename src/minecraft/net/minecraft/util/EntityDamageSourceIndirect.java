package net.minecraft.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

public class EntityDamageSourceIndirect extends EntityDamageSource
{
    private Entity indirectEntity;

    public EntityDamageSourceIndirect(String damageTypeIn, Entity source, Entity indirectEntityIn)
    {
        super(damageTypeIn, source);
        this.indirectEntity = indirectEntityIn;
    }

    @Override
    public Entity getSourceOfDamage()
    {
        return this.damageSourceEntity;
    }

    @Override
    public Entity getEntity()
    {
        return this.indirectEntity;
    }

    @Override
    public IChatComponent getDeathMessage(EntityLivingBase entityLivingBaseIn)
    {
        IChatComponent chatComponent = this.indirectEntity == null ? this.damageSourceEntity.getDisplayName() : this.indirectEntity.getDisplayName();
        ItemStack itemStack = this.indirectEntity instanceof EntityLivingBase ? ((EntityLivingBase)this.indirectEntity).getHeldItem() : null;
        String translationKey = "death.attack." + this.damageType;
        String key = translationKey + ".item";
        return itemStack != null && itemStack.hasDisplayName() && StatCollector.canTranslate(key)
               ? new ChatComponentTranslation(key, entityLivingBaseIn.getDisplayName(), chatComponent, itemStack.getChatComponent())
               : new ChatComponentTranslation(translationKey, entityLivingBaseIn.getDisplayName(), chatComponent);
    }
}
