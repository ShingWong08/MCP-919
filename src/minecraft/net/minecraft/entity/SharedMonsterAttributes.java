package net.minecraft.entity;

import java.util.Collection;
import java.util.UUID;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SharedMonsterAttributes
{
    private static final Logger logger = LogManager.getLogger();
    public static final IAttribute maxHealth = new RangedAttribute(null, "generic.maxHealth", 20.0, 0.0, 1024.0)
    .setDescription("Max Health")
    .setShouldWatch(true);
    public static final IAttribute followRange = new RangedAttribute(null, "generic.followRange", 32.0, 0.0, 2048.0).setDescription("Follow Range");
    public static final IAttribute knockbackResistance = new RangedAttribute(null, "generic.knockbackResistance", 0.0, 0.0, 1.0)
    .setDescription("Knockback Resistance");
    public static final IAttribute movementSpeed = new RangedAttribute(null, "generic.movementSpeed", 0.7F, 0.0, 1024.0)
    .setDescription("Movement Speed")
    .setShouldWatch(true);
    public static final IAttribute attackDamage = new RangedAttribute(null, "generic.attackDamage", 2.0, 0.0, 2048.0);

    public static NBTTagList writeBaseAttributeMapToNBT(BaseAttributeMap map)
    {
        NBTTagList nbtTagList = new NBTTagList();

        for (IAttributeInstance attributeInstance : map.getAllAttributes())
        {
            nbtTagList.appendTag(writeAttributeInstanceToNBT(attributeInstance));
        }

        return nbtTagList;
    }

    private static NBTTagCompound writeAttributeInstanceToNBT(IAttributeInstance instance)
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        IAttribute attribute = instance.getAttribute();
        nbtTagCompound.setString("Name", attribute.getAttributeUnlocalizedName());
        nbtTagCompound.setDouble("Base", instance.getBaseValue());
        Collection<AttributeModifier> modifiers = instance.getModifiers();

        if (modifiers != null && !modifiers.isEmpty())
        {
            NBTTagList nbtTagList = new NBTTagList();

            for (AttributeModifier attributeModifier : modifiers)
            {
                if (attributeModifier.isSaved())
                {
                    nbtTagList.appendTag(writeAttributeModifierToNBT(attributeModifier));
                }
            }

            nbtTagCompound.setTag("Modifiers", nbtTagList);
        }

        return nbtTagCompound;
    }

    private static NBTTagCompound writeAttributeModifierToNBT(AttributeModifier modifier)
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        nbtTagCompound.setString("Name", modifier.getName());
        nbtTagCompound.setDouble("Amount", modifier.getAmount());
        nbtTagCompound.setInteger("Operation", modifier.getOperation());
        nbtTagCompound.setLong("UUIDMost", modifier.getID().getMostSignificantBits());
        nbtTagCompound.setLong("UUIDLeast", modifier.getID().getLeastSignificantBits());
        return nbtTagCompound;
    }

    public static void setAttributeModifiers(BaseAttributeMap map, NBTTagList list)
    {
        for (int index = 0; index < list.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = list.getCompoundTagAt(index);
            IAttributeInstance attributeInstance = map.getAttributeInstanceByName(compoundTagAt.getString("Name"));

            if (attributeInstance != null)
            {
                applyModifiersToAttributeInstance(attributeInstance, compoundTagAt);
            }
            else
            {
                logger.warn("Ignoring unknown attribute '" + compoundTagAt.getString("Name") + "'");
            }
        }
    }

    private static void applyModifiersToAttributeInstance(IAttributeInstance instance, NBTTagCompound compound)
    {
        instance.setBaseValue(compound.getDouble("Base"));

        if (compound.hasKey("Modifiers", 9))
        {
            NBTTagList tagList = compound.getTagList("Modifiers", 10);

            for (int index = 0; index < tagList.tagCount(); index++)
            {
                AttributeModifier attributeModifier = readAttributeModifierFromNBT(tagList.getCompoundTagAt(index));

                if (attributeModifier != null)
                {
                    AttributeModifier modifier = instance.getModifier(attributeModifier.getID());

                    if (modifier != null)
                    {
                        instance.removeModifier(modifier);
                    }

                    instance.applyModifier(attributeModifier);
                }
            }
        }
    }

    public static AttributeModifier readAttributeModifierFromNBT(NBTTagCompound compound)
    {
        UUID uuid = new UUID(compound.getLong("UUIDMost"), compound.getLong("UUIDLeast"));

        try
        {
            return new AttributeModifier(uuid, compound.getString("Name"), compound.getDouble("Amount"), compound.getInteger("Operation"));
        }
        catch (Exception exception)
        {
            logger.warn("Unable to create attribute: " + exception.getMessage());
            return null;
        }
    }
}
