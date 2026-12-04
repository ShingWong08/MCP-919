package net.minecraft.entity.ai.attributes;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ModifiableAttributeInstance implements IAttributeInstance
{
    private final BaseAttributeMap attributeMap;
    private final IAttribute genericAttribute;
    private final Map<Integer, Set<AttributeModifier>> mapByOperation = Maps.newHashMap();
    private final Map<String, Set<AttributeModifier>> mapByName = Maps.newHashMap();
    private final Map<UUID, AttributeModifier> mapByUUID = Maps.newHashMap();
    private double baseValue;
    private boolean needsUpdate = true;
    private double cachedValue;

    public ModifiableAttributeInstance(BaseAttributeMap attributeMapIn, IAttribute genericAttributeIn)
    {
        this.attributeMap = attributeMapIn;
        this.genericAttribute = genericAttributeIn;
        this.baseValue = genericAttributeIn.getDefaultValue();

        for (int index = 0; index < 3; index++)
        {
            this.mapByOperation.put(index, Sets.newHashSet());
        }
    }

    @Override
    public IAttribute getAttribute()
    {
        return this.genericAttribute;
    }

    @Override
    public double getBaseValue()
    {
        return this.baseValue;
    }

    @Override
    public void setBaseValue(double baseValue)
    {
        if (baseValue != this.getBaseValue())
        {
            this.baseValue = baseValue;
            this.flagForUpdate();
        }
    }

    @Override
    public Collection<AttributeModifier> getModifiersByOperation(int operation)
    {
        return this.mapByOperation.get(operation);
    }

    @Override
    public Collection<AttributeModifier> getModifiers()
    {
        Set<AttributeModifier> set = Sets.newHashSet();

        for (int index = 0; index < 3; index++)
        {
            set.addAll(this.getModifiersByOperation(index));
        }

        return set;
    }

    @Override
    public AttributeModifier getModifier(UUID uuid)
    {
        return this.mapByUUID.get(uuid);
    }

    @Override
    public boolean hasModifier(AttributeModifier modifier)
    {
        return this.mapByUUID.get(modifier.getID()) != null;
    }

    @Override
    public void applyModifier(AttributeModifier modifier)
    {
        if (this.getModifier(modifier.getID()) != null)
        {
            throw new IllegalArgumentException("Modifier is already applied on this attribute!");
        }

        Set<AttributeModifier> set = this.mapByName.get(modifier.getName());

        if (set == null)
        {
            set = Sets.newHashSet();
            this.mapByName.put(modifier.getName(), set);
        }

        this.mapByOperation.get(modifier.getOperation()).add(modifier);
        set.add(modifier);
        this.mapByUUID.put(modifier.getID(), modifier);
        this.flagForUpdate();
    }

    protected void flagForUpdate()
    {
        this.needsUpdate = true;
        this.attributeMap.onAttributeModified(this);
    }

    @Override
    public void removeModifier(AttributeModifier modifier)
    {
        for (int index = 0; index < 3; index++)
        {
            Set<AttributeModifier> set = this.mapByOperation.get(index);
            set.remove(modifier);
        }

        Set<AttributeModifier> sameNameModifiers = this.mapByName.get(modifier.getName());

        if (sameNameModifiers != null)
        {
            sameNameModifiers.remove(modifier);

            if (sameNameModifiers.isEmpty())
            {
                this.mapByName.remove(modifier.getName());
            }
        }

        this.mapByUUID.remove(modifier.getID());
        this.flagForUpdate();
    }

    @Override
    public void removeAllModifiers()
    {
        Collection<AttributeModifier> modifiers = this.getModifiers();

        if (modifiers != null)
        {
            for (AttributeModifier attributeModifier : Lists.newArrayList(modifiers))
            {
                this.removeModifier(attributeModifier);
            }
        }
    }

    @Override
    public double getAttributeValue()
    {
        if (this.needsUpdate)
        {
            this.cachedValue = this.computeValue();
            this.needsUpdate = false;
        }

        return this.cachedValue;
    }

    private double computeValue()
    {
        double baseValue = this.getBaseValue();

        for (AttributeModifier attributeModifier : this.getAppliedModifiers(0))
        {
            baseValue += attributeModifier.getAmount();
        }

        double value = baseValue;

        for (AttributeModifier baseMultiplierModifier : this.getAppliedModifiers(1))
        {
            value += baseValue * baseMultiplierModifier.getAmount();
        }

        for (AttributeModifier totalMultiplierModifier : this.getAppliedModifiers(2))
        {
            value *= 1.0 + totalMultiplierModifier.getAmount();
        }

        return this.genericAttribute.clampValue(value);
    }

    private Collection<AttributeModifier> getAppliedModifiers(int operation)
    {
        Set<AttributeModifier> set = Sets.newHashSet(this.getModifiersByOperation(operation));

        for (IAttribute parent = this.genericAttribute.getParent(); parent != null; parent = parent.getParent())
        {
            IAttributeInstance attributeInstance = this.attributeMap.getAttributeInstance(parent);

            if (attributeInstance != null)
            {
                set.addAll(attributeInstance.getModifiersByOperation(operation));
            }
        }

        return set;
    }
}
