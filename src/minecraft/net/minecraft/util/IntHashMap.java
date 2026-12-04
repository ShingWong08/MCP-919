package net.minecraft.util;

public class IntHashMap<V>
{
    private transient IntHashMap.Entry<V>[] slots;
    private transient int count;
    private int threshold;
    private final float growFactor = 0.75F;

    public IntHashMap()
    {
        this.threshold = 12;
        this.slots = new IntHashMap.Entry[16];
    }

    private static int computeHash(int integer)
    {
        integer ^= integer >>> 20 ^ integer >>> 12;
        return integer ^ integer >>> 7 ^ integer >>> 4;
    }

    private static int getSlotIndex(int hash, int slotCount)
    {
        return hash & slotCount - 1;
    }

    public V lookup(int hashEntry)
    {
        int hash = computeHash(hashEntry);

        for (IntHashMap.Entry<V> entry = this.slots[getSlotIndex(hash, this.slots.length)]; entry != null; entry = entry.nextEntry)
        {
            if (entry.hashEntry == hashEntry)
            {
                return entry.valueEntry;
            }
        }

        return null;
    }

    public boolean containsItem(int hashEntry)
    {
        return this.lookupEntry(hashEntry) != null;
    }

    final IntHashMap.Entry<V> lookupEntry(int hashEntry)
    {
        int hash = computeHash(hashEntry);

        for (IntHashMap.Entry<V> entry = this.slots[getSlotIndex(hash, this.slots.length)]; entry != null; entry = entry.nextEntry)
        {
            if (entry.hashEntry == hashEntry)
            {
                return entry;
            }
        }

        return null;
    }

    public void addKey(int hashEntry, V valueEntry)
    {
        int hash = computeHash(hashEntry);
        int slotIndex = getSlotIndex(hash, this.slots.length);

        for (IntHashMap.Entry<V> entry = this.slots[slotIndex]; entry != null; entry = entry.nextEntry)
        {
            if (entry.hashEntry == hashEntry)
            {
                entry.valueEntry = valueEntry;
                return;
            }
        }

        this.insert(hash, hashEntry, valueEntry, slotIndex);
    }

    private void grow(int newCapacity)
    {
        IntHashMap.Entry<V>[] entry = this.slots;
        int length = entry.length;

        if (length == 1073741824)
        {
            this.threshold = Integer.MAX_VALUE;
        }
        else
        {
            IntHashMap.Entry<V>[] entry1 = new IntHashMap.Entry[newCapacity];
            this.copyTo(entry1);
            this.slots = entry1;
            this.threshold = (int)(newCapacity * this.growFactor);
        }
    }

    private void copyTo(IntHashMap.Entry<V>[] entries)
    {
        IntHashMap.Entry<V>[] entry = this.slots;
        int length = entries.length;

        for (int index = 0; index < entry.length; index++)
        {
            IntHashMap.Entry<V> currentEntry = entry[index];

            if (currentEntry != null)
            {
                entry[index] = null;

                while (true)
                {
                    IntHashMap.Entry<V> nextEntry = currentEntry.nextEntry;
                    int slotIndex = getSlotIndex(currentEntry.slotHash, length);
                    currentEntry.nextEntry = entries[slotIndex];
                    entries[slotIndex] = currentEntry;
                    currentEntry = nextEntry;

                    if (currentEntry == null)
                    {
                        break;
                    }
                }
            }
        }
    }

    public V removeObject(int o)
    {
        IntHashMap.Entry<V> entry = this.removeEntry(o);
        return entry == null ? null : entry.valueEntry;
    }

    final IntHashMap.Entry<V> removeEntry(int integer)
    {
        int hash = computeHash(integer);
        int slotIndex = getSlotIndex(hash, this.slots.length);
        IntHashMap.Entry<V> entry = this.slots[slotIndex];
        IntHashMap.Entry<V> currentEntry = entry;

        while (currentEntry != null)
        {
            IntHashMap.Entry<V> nextEntry = currentEntry.nextEntry;

            if (currentEntry.hashEntry == integer)
            {
                this.count--;

                if (entry == currentEntry)
                {
                    this.slots[slotIndex] = nextEntry;
                }
                else
                {
                    entry.nextEntry = nextEntry;
                }

                return currentEntry;
            }

            entry = currentEntry;
            currentEntry = nextEntry;
        }

        return currentEntry;
    }

    public void clearMap()
    {
        IntHashMap.Entry<V>[] entry = this.slots;

        for (int index = 0; index < entry.length; index++)
        {
            entry[index] = null;
        }

        this.count = 0;
    }

    private void insert(int keyHash, int key, V value, int slotIndex)
    {
        IntHashMap.Entry<V> entry = this.slots[slotIndex];
        this.slots[slotIndex] = new IntHashMap.Entry<>(keyHash, key, value, entry);

        if (this.count++ >= this.threshold)
        {
            this.grow(2 * this.slots.length);
        }
    }

    static class Entry<V>
    {
        final int hashEntry;
        V valueEntry;
        IntHashMap.Entry<V> nextEntry;
        final int slotHash;

        Entry(int slotHash, int hashEntry, V value, IntHashMap.Entry<V> entry)
        {
            this.valueEntry = value;
            this.nextEntry = entry;
            this.hashEntry = hashEntry;
            this.slotHash = slotHash;
        }

        public final int getHash()
        {
            return this.hashEntry;
        }

        public final V getValue()
        {
            return this.valueEntry;
        }

        @Override
        public final boolean equals(Object p_equals_1_)
        {
            if (!(p_equals_1_ instanceof IntHashMap.Entry))
            {
                return false;
            }

            IntHashMap.Entry<V> entry = (IntHashMap.Entry<V>)p_equals_1_;
            Object hash = this.getHash();
            Object otherHash = entry.getHash();

            if (hash == otherHash || hash != null && hash.equals(otherHash))
            {
                Object value = this.getValue();
                Object otherValue = entry.getValue();

                if (value == otherValue || value != null && value.equals(otherValue))
                {
                    return true;
                }
            }

            return false;
        }

        @Override
        public final int hashCode()
        {
            return IntHashMap.computeHash(this.hashEntry);
        }

        @Override
        public final String toString()
        {
            return this.getHash() + "=" + this.getValue();
        }
    }
}
