package net.minecraft.entity.ai.attributes;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import java.util.Collection;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.server.management.LowerStringMap;

public abstract class BaseAttributeMap
{
    protected final Map<IAttribute, IAttributeInstance> attributes = Maps.newHashMap();
    protected final Map<String, IAttributeInstance> attributesByName = new LowerStringMap<>();
    protected final Multimap<IAttribute, IAttribute> descendantsByParent = HashMultimap.create();

    public IAttributeInstance getAttributeInstance(IAttribute attribute)
    {
        return this.attributes.get(attribute);
    }

    public IAttributeInstance getAttributeInstanceByName(String attributeName)
    {
        return this.attributesByName.get(attributeName);
    }

    public IAttributeInstance registerAttribute(IAttribute attribute)
    {
        if (this.attributesByName.containsKey(attribute.getAttributeUnlocalizedName()))
        {
            throw new IllegalArgumentException("Attribute is already registered!");
        }

        IAttributeInstance attributeInstance = this.createInstance(attribute);
        this.attributesByName.put(attribute.getAttributeUnlocalizedName(), attributeInstance);
        this.attributes.put(attribute, attributeInstance);

        for (IAttribute parent = attribute.getParent(); parent != null; parent = parent.getParent())
        {
            this.descendantsByParent.put(parent, attribute);
        }

        return attributeInstance;
    }

    protected abstract IAttributeInstance createInstance(IAttribute attribute);

    public Collection<IAttributeInstance> getAllAttributes()
    {
        return this.attributesByName.values();
    }

    public void onAttributeModified(IAttributeInstance instance)
    {
    }

    public void removeAttributeModifiers(Multimap<String, AttributeModifier> modifiers)
    {
        for (Entry<String, AttributeModifier> entry : modifiers.entries())
        {
            IAttributeInstance attributeInstance = this.getAttributeInstanceByName(entry.getKey());

            if (attributeInstance != null)
            {
                attributeInstance.removeModifier(entry.getValue());
            }
        }
    }

    public void applyAttributeModifiers(Multimap<String, AttributeModifier> modifiers)
    {
        for (Entry<String, AttributeModifier> entry : modifiers.entries())
        {
            IAttributeInstance attributeInstance = this.getAttributeInstanceByName(entry.getKey());

            if (attributeInstance != null)
            {
                attributeInstance.removeModifier(entry.getValue());
                attributeInstance.applyModifier(entry.getValue());
            }
        }
    }
}
