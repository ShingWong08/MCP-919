package net.minecraft.client.renderer.block.statemap;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.model.ModelResourceLocation;

public class StateMap extends StateMapperBase
{
    private final IProperty<?> name;
    private final String suffix;
    private final List<IProperty<?>> ignored;

    private StateMap(IProperty<?> name, String suffix, List<IProperty<?>> ignored)
    {
        this.name = name;
        this.suffix = suffix;
        this.ignored = ignored;
    }

    @Override
    protected ModelResourceLocation getModelResourceLocation(IBlockState state)
    {
        Map<IProperty, Comparable> map = Maps.newLinkedHashMap(state.getProperties());
        String location;

        if (this.name == null)
        {
            location = Block.blockRegistry.getNameForObject(state.getBlock()).toString();
        }
        else
        {
            location = ((IProperty)this.name).getName((Comparable)map.remove(this.name));
        }

        if (this.suffix != null)
        {
            location = location + this.suffix;
        }

        for (IProperty<?> property : this.ignored)
        {
            map.remove(property);
        }

        return new ModelResourceLocation(location, this.getPropertyString(map));
    }

    public static class Builder
    {
        private IProperty<?> name;
        private String suffix;
        private final List<IProperty<?>> ignored = Lists.newArrayList();

        public StateMap.Builder withName(IProperty<?> builderPropertyIn)
        {
            this.name = builderPropertyIn;
            return this;
        }

        public StateMap.Builder withSuffix(String builderSuffixIn)
        {
            this.suffix = builderSuffixIn;
            return this;
        }

        public StateMap.Builder ignore(IProperty<?>... ignores)
        {
            Collections.addAll(this.ignored, ignores);
            return this;
        }

        public StateMap build()
        {
            return new StateMap(this.name, this.suffix, this.ignored);
        }
    }
}
