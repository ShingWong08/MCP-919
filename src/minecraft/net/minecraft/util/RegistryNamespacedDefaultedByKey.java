package net.minecraft.util;

import org.apache.commons.lang3.Validate;

public class RegistryNamespacedDefaultedByKey<K, V> extends RegistryNamespaced<K, V>
{
    private final K defaultValueKey;
    private V defaultValue;

    public RegistryNamespacedDefaultedByKey(K defaultValueKeyIn)
    {
        this.defaultValueKey = defaultValueKeyIn;
    }

    @Override
    public void register(int id, K key, V value)
    {
        if (this.defaultValueKey.equals(key))
        {
            this.defaultValue = value;
        }

        super.register(id, key, value);
    }

    public void validateKey()
    {
        Validate.notNull(this.defaultValueKey);
    }

    @Override
    public V getObject(K name)
    {
        V object = super.getObject(name);
        return object == null ? this.defaultValue : object;
    }

    @Override
    public V getObjectById(int id)
    {
        V object = super.getObjectById(id);
        return object == null ? this.defaultValue : object;
    }
}
