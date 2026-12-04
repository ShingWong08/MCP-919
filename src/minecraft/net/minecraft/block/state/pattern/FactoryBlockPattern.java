package net.minecraft.block.state.pattern;

import com.google.common.base.Joiner;
import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.lang.reflect.Array;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.block.state.BlockWorldState;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;

public class FactoryBlockPattern
{
    private static final Joiner COMMA_JOIN = Joiner.on(",");
    private final List<String[]> depth = Lists.newArrayList();
    private final Map<Character, Predicate<BlockWorldState>> symbolMap = Maps.newHashMap();
    private int aisleHeight;
    private int rowWidth;

    private FactoryBlockPattern()
    {
        this.symbolMap.put(' ', Predicates.alwaysTrue());
    }

    public FactoryBlockPattern aisle(String... aisle)
    {
        if (!ArrayUtils.isEmpty(aisle) && !StringUtils.isEmpty(aisle[0]))
        {
            if (this.depth.isEmpty())
            {
                this.aisleHeight = aisle.length;
                this.rowWidth = aisle[0].length();
            }

            if (aisle.length != this.aisleHeight)
            {
                throw new IllegalArgumentException(
                    "Expected aisle with height of " + this.aisleHeight + ", but was given one with a height of " + aisle.length + ")"
                );
            }

            for (String string : aisle)
            {
                if (string.length() != this.rowWidth)
                {
                    throw new IllegalArgumentException(
                        "Not all rows in the given aisle are the correct width (expected " + this.rowWidth + ", found one with " + string.length() + ")"
                    );
                }

                for (char symbol : string.toCharArray())
                {
                    if (!this.symbolMap.containsKey(symbol))
                    {
                        this.symbolMap.put(symbol, null);
                    }
                }
            }

            this.depth.add(aisle);
            return this;
        }
        else
        {
            throw new IllegalArgumentException("Empty pattern for aisle");
        }
    }

    public static FactoryBlockPattern start()
    {
        return new FactoryBlockPattern();
    }

    public FactoryBlockPattern where(char symbol, Predicate<BlockWorldState> blockMatcher)
    {
        this.symbolMap.put(symbol, blockMatcher);
        return this;
    }

    public BlockPattern build()
    {
        return new BlockPattern(this.makePredicateArray());
    }

    private Predicate<BlockWorldState>[][][] makePredicateArray()
    {
        this.checkMissingPredicates();
        Predicate<BlockWorldState>[][][] predicate = (Predicate<BlockWorldState>[][][])Array.newInstance(
                Predicate.class, this.depth.size(), this.aisleHeight, this.rowWidth
            );

        for (int index = 0; index < this.depth.size(); index++)
        {
            for (int rowIndex = 0; rowIndex < this.aisleHeight; rowIndex++)
            {
                for (int columnIndex = 0; columnIndex < this.rowWidth; columnIndex++)
                {
                    predicate[index][rowIndex][columnIndex] = this.symbolMap.get(this.depth.get(index)[rowIndex].charAt(columnIndex));
                }
            }
        }

        return predicate;
    }

    private void checkMissingPredicates()
    {
        List<Character> list = Lists.newArrayList();

        for (Entry<Character, Predicate<BlockWorldState>> entry : this.symbolMap.entrySet())
        {
            if (entry.getValue() == null)
            {
                list.add(entry.getKey());
            }
        }

        if (!list.isEmpty())
        {
            throw new IllegalStateException("Predicates for character(s) " + COMMA_JOIN.join(list) + " are missing");
        }
    }
}
