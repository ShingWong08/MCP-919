package net.minecraft.util;

import java.lang.reflect.Array;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ThreadSafeBoundList<T>
{
    /**
     * The fixed-size backing array used as a ring buffer of stored elements.
     */
    private final T[] elements;
    private final Class<? extends T> elementClass;

    /** Read-write lock guarding access to the ring buffer. */
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    /** Number of elements currently stored, at most the capacity. */
    private int size;

    /** Ring buffer position where the next appended element is written. */
    private int nextIndex;

    public ThreadSafeBoundList(Class<? extends T> elementClassIn, int capacity)
    {
        this.elementClass = elementClassIn;
        this.elements = (T[])((Object[])Array.newInstance(elementClassIn, capacity));
    }

    /**
     * Writes an element into the ring buffer, overwriting the oldest once full, and returns it.
     */
    public T append(T element)
    {
        this.lock.writeLock().lock();
        this.elements[this.nextIndex] = element;
        this.nextIndex = (this.nextIndex + 1) % this.getCapacity();

        if (this.size < this.getCapacity())
        {
            this.size++;
        }

        this.lock.writeLock().unlock();
        return element;
    }

    /**
     * Returns the maximum number of elements the list can hold.
     */
    public int getCapacity()
    {
        this.lock.readLock().lock();
        int length = this.elements.length;
        this.lock.readLock().unlock();
        return length;
    }

    /**
     * Returns a new array of the stored elements in order from oldest to newest.
     */
    public T[] getElements()
    {
        T[] at = (T[])((Object[])Array.newInstance(this.elementClass, this.size));
        this.lock.readLock().lock();

        for (int index = 0; index < this.size; index++)
        {
            int bufferIndex = (this.nextIndex - this.size + index) % this.getCapacity();

            if (bufferIndex < 0)
            {
                bufferIndex += this.getCapacity();
            }

            at[index] = this.elements[bufferIndex];
        }

        this.lock.readLock().unlock();
        return at;
    }
}
