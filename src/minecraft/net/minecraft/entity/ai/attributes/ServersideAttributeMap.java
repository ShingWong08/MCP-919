package net.minecraft.entity.ai.attributes;

import com.google.common.collect.Sets;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.management.LowerStringMap;

public class ServersideAttributeMap extends BaseAttributeMap
{
    private final Set<IAttributeInstance> attributeInstanceSet = Sets.newHashSet();
    protected final Map<String, IAttributeInstance> descriptionToAttributeInstanceMap = new LowerStringMap<>();

    public ModifiableAttributeInstance getAttributeInstance(IAttribute attribute)
    {
        return (ModifiableAttributeInstance)super.getAttributeInstance(attribute);
    }

    public ModifiableAttributeInstance getAttributeInstanceByName(String attributeName)
    {
        IAttributeInstance attributeInstance = super.getAttributeInstanceByName(attributeName);

        if (attributeInstance == null)
        {
            attributeInstance = this.descriptionToAttributeInstanceMap.get(attributeName);
        }

        return (ModifiableAttributeInstance)attributeInstance;
    }

    @Override
    public IAttributeInstance registerAttribute(IAttribute attribute)
    {
        IAttributeInstance attributeInstance = super.registerAttribute(attribute);

        if (attribute instanceof RangedAttribute && ((RangedAttribute)attribute).getDescription() != null)
        {
            this.descriptionToAttributeInstanceMap.put(((RangedAttribute)attribute).getDescription(), attributeInstance);
        }

        return attributeInstance;
    }

    @Override
    protected IAttributeInstance createInstance(IAttribute attribute)
    {
        return new ModifiableAttributeInstance(this, attribute);
    }

    @Override
    public void onAttributeModified(IAttributeInstance instance)
    {
        if (instance.getAttribute().getShouldWatch())
        {
            this.attributeInstanceSet.add(instance);
        }

        for (IAttribute attribute : this.descendantsByParent.get(instance.getAttribute()))
        {
            ModifiableAttributeInstance attributeInstance = this.getAttributeInstance(attribute);

            if (attributeInstance != null)
            {
                attributeInstance.flagForUpdate();
            }
        }
    }

    public Set<IAttributeInstance> getAttributeInstanceSet()
    {
        return this.attributeInstanceSet;
    }

    public Collection<IAttributeInstance> getWatchedAttributes()
    {
        Set<IAttributeInstance> set = Sets.newHashSet();

        for (IAttributeInstance attributeInstance : this.getAllAttributes())
        {
            if (attributeInstance.getAttribute().getShouldWatch())
            {
                set.add(attributeInstance);
            }
        }

        return set;
    }
}
