package net.minecraft.util;

public class RegistryDefaulted<K, V> extends RegistrySimple<K, V>
{
    private final V defaultObject;

    public RegistryDefaulted(V defaultObjectIn)
    {
        this.defaultObject = defaultObjectIn;
    }

    @Override
    public V getObject(K name)
    {
        V object = super.getObject(name);
        return object == null ? this.defaultObject : object;
    }
}
