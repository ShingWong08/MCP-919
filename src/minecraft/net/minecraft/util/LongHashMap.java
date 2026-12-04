package net.minecraft.util;

public class LongHashMap<V>
{
    private transient LongHashMap.Entry<V>[] hashArray;
    private transient int numHashElements;
    private int mask;
    private int capacity;
    private final float percentUseable = 0.75F;
    private transient volatile int modCount;

    public LongHashMap()
    {
        this.capacity = 3072;
        this.hashArray = new LongHashMap.Entry[4096];
        this.mask = this.hashArray.length - 1;
    }

    private static int getHashedKey(long originalKey)
    {
        return hash((int)(originalKey ^ originalKey >>> 32));
    }

    private static int hash(int integer)
    {
        integer ^= integer >>> 20 ^ integer >>> 12;
        return integer ^ integer >>> 7 ^ integer >>> 4;
    }

    private static int getHashIndex(int keyHash, int indexMask)
    {
        return keyHash & indexMask;
    }

    public int getNumHashElements()
    {
        return this.numHashElements;
    }

    public V getValueByKey(long originalKey)
    {
        int hashedKey = getHashedKey(originalKey);

        for (LongHashMap.Entry<V> entry = this.hashArray[getHashIndex(hashedKey, this.mask)]; entry != null; entry = entry.nextEntry)
        {
            if (entry.key == originalKey)
            {
                return entry.value;
            }
        }

        return null;
    }

    public boolean containsItem(long originalKey)
    {
        return this.getEntry(originalKey) != null;
    }

    final LongHashMap.Entry<V> getEntry(long originalKey)
    {
        int hashedKey = getHashedKey(originalKey);

        for (LongHashMap.Entry<V> entry = this.hashArray[getHashIndex(hashedKey, this.mask)]; entry != null; entry = entry.nextEntry)
        {
            if (entry.key == originalKey)
            {
                return entry;
            }
        }

        return null;
    }

    public void add(long originalKey, V value)
    {
        int hashedKey = getHashedKey(originalKey);
        int hashIndex = getHashIndex(hashedKey, this.mask);

        for (LongHashMap.Entry<V> entry = this.hashArray[hashIndex]; entry != null; entry = entry.nextEntry)
        {
            if (entry.key == originalKey)
            {
                entry.value = value;
                return;
            }
        }

        this.modCount++;
        this.createKey(hashedKey, originalKey, value, hashIndex);
    }

    private void resizeTable(int newTableSize)
    {
        LongHashMap.Entry<V>[] entry = this.hashArray;
        int length = entry.length;

        if (length == 1073741824)
        {
            this.capacity = Integer.MAX_VALUE;
        }
        else
        {
            LongHashMap.Entry<V>[] entry1 = new LongHashMap.Entry[newTableSize];
            this.copyHashTableTo(entry1);
            this.hashArray = entry1;
            this.mask = this.hashArray.length - 1;
            this.capacity = (int)(newTableSize * this.percentUseable);
        }
    }

    private void copyHashTableTo(LongHashMap.Entry<V>[] entries)
    {
        LongHashMap.Entry<V>[] entry = this.hashArray;
        int length = entries.length;

        for (int index = 0; index < entry.length; index++)
        {
            LongHashMap.Entry<V> currentEntry = entry[index];

            if (currentEntry != null)
            {
                entry[index] = null;

                while (true)
                {
                    LongHashMap.Entry<V> nextEntry = currentEntry.nextEntry;
                    int hashIndex = getHashIndex(currentEntry.hash, length - 1);
                    currentEntry.nextEntry = entries[hashIndex];
                    entries[hashIndex] = currentEntry;
                    currentEntry = nextEntry;

                    if (currentEntry == null)
                    {
                        break;
                    }
                }
            }
        }
    }

    public V remove(long originalKey)
    {
        LongHashMap.Entry<V> entry = this.removeKey(originalKey);
        return entry == null ? null : entry.value;
    }

    final LongHashMap.Entry<V> removeKey(long originalKey)
    {
        int hashedKey = getHashedKey(originalKey);
        int hashIndex = getHashIndex(hashedKey, this.mask);
        LongHashMap.Entry<V> entry = this.hashArray[hashIndex];
        LongHashMap.Entry<V> currentEntry = entry;

        while (currentEntry != null)
        {
            LongHashMap.Entry<V> nextEntry = currentEntry.nextEntry;

            if (currentEntry.key == originalKey)
            {
                this.modCount++;
                this.numHashElements--;

                if (entry == currentEntry)
                {
                    this.hashArray[hashIndex] = nextEntry;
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

    private void createKey(int hashedKey, long originalKey, V value, int hashIndex)
    {
        LongHashMap.Entry<V> entry = this.hashArray[hashIndex];
        this.hashArray[hashIndex] = new LongHashMap.Entry<>(hashedKey, originalKey, value, entry);

        if (this.numHashElements++ >= this.capacity)
        {
            this.resizeTable(2 * this.hashArray.length);
        }
    }

    static class Entry<V>
    {
        final long key;
        V value;
        LongHashMap.Entry<V> nextEntry;
        final int hash;

        Entry(int hash, long key, V value, LongHashMap.Entry<V> entry)
        {
            this.value = value;
            this.nextEntry = entry;
            this.key = key;
            this.hash = hash;
        }

        public final long getKey()
        {
            return this.key;
        }

        public final V getValue()
        {
            return this.value;
        }

        @Override
        public final boolean equals(Object p_equals_1_)
        {
            if (!(p_equals_1_ instanceof LongHashMap.Entry))
            {
                return false;
            }

            LongHashMap.Entry<V> entry = (LongHashMap.Entry<V>)p_equals_1_;
            Object key = this.getKey();
            Object otherKey = entry.getKey();

            if (key == otherKey || key != null && key.equals(otherKey))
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
            return LongHashMap.getHashedKey(this.key);
        }

        @Override
        public final String toString()
        {
            return this.getKey() + "=" + this.getValue();
        }
    }
}
