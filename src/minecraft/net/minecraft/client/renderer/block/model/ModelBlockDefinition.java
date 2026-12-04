package net.minecraft.client.renderer.block.model;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.resources.model.ModelRotation;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;

public class ModelBlockDefinition
{
    static final Gson GSON = new GsonBuilder()
    .registerTypeAdapter(ModelBlockDefinition.class, new ModelBlockDefinition.Deserializer())
    .registerTypeAdapter(ModelBlockDefinition.Variant.class, new ModelBlockDefinition.Variant.Deserializer())
    .create();
    private final Map<String, ModelBlockDefinition.Variants> mapVariants = Maps.newHashMap();

    public static ModelBlockDefinition parseFromReader(Reader reader)
    {
        return GSON.fromJson(reader, ModelBlockDefinition.class);
    }

    public ModelBlockDefinition(Collection<ModelBlockDefinition.Variants> collection)
    {
        for (ModelBlockDefinition.Variants modelblockdefinition$variants : collection)
        {
            this.mapVariants.put(modelblockdefinition$variants.name, modelblockdefinition$variants);
        }
    }

    public ModelBlockDefinition(List<ModelBlockDefinition> definitions)
    {
        for (ModelBlockDefinition modelBlockDefinition : definitions)
        {
            this.mapVariants.putAll(modelBlockDefinition.mapVariants);
        }
    }

    public ModelBlockDefinition.Variants getVariants(String string)
    {
        ModelBlockDefinition.Variants modelblockdefinition$variants = this.mapVariants.get(string);

        if (modelblockdefinition$variants == null)
        {
            throw new ModelBlockDefinition.MissingVariantException();
        }
        else
        {
            return modelblockdefinition$variants;
        }
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }
        else if (p_equals_1_ instanceof ModelBlockDefinition)
        {
            ModelBlockDefinition modelBlockDefinition = (ModelBlockDefinition)p_equals_1_;
            return this.mapVariants.equals(modelBlockDefinition.mapVariants);
        }
        else
        {
            return false;
        }
    }

    @Override
    public int hashCode()
    {
        return this.mapVariants.hashCode();
    }

    public static class Deserializer implements JsonDeserializer<ModelBlockDefinition>
    {
        public ModelBlockDefinition deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
            List<ModelBlockDefinition.Variants> list = this.parseVariantsList(p_deserialize_3_, asJsonObject);
            return new ModelBlockDefinition((Collection<ModelBlockDefinition.Variants>)list);
        }

        protected List<ModelBlockDefinition.Variants> parseVariantsList(JsonDeserializationContext jsonDeserializationContext, JsonObject jsonObject)
        {
            JsonObject variantsObject = JsonUtils.getJsonObject(jsonObject, "variants");
            List<ModelBlockDefinition.Variants> list = Lists.newArrayList();

            for (Entry<String, JsonElement> entry : variantsObject.entrySet())
            {
                list.add(this.parseVariants(jsonDeserializationContext, entry));
            }

            return list;
        }

        protected ModelBlockDefinition.Variants parseVariants(JsonDeserializationContext jsonDeserializationContext, Entry<String, JsonElement> entry)
        {
            String key = entry.getKey();
            List<ModelBlockDefinition.Variant> list = Lists.newArrayList();
            JsonElement value = entry.getValue();

            if (value.isJsonArray())
            {
                for (JsonElement jsonElement : value.getAsJsonArray())
                {
                    list.add(jsonDeserializationContext.deserialize(jsonElement, ModelBlockDefinition.Variant.class));
                }
            }
            else
            {
                list.add(jsonDeserializationContext.deserialize(value, ModelBlockDefinition.Variant.class));
            }

            return new ModelBlockDefinition.Variants(key, list);
        }
    }

    public class MissingVariantException extends RuntimeException
    {
        protected MissingVariantException()
        {
        }
    }

    public static class Variant
    {
        private final ResourceLocation modelLocation;
        private final ModelRotation modelRotation;
        private final boolean uvLock;
        private final int weight;

        public Variant(ResourceLocation modelLocationIn, ModelRotation modelRotationIn, boolean uvLockIn, int weightIn)
        {
            this.modelLocation = modelLocationIn;
            this.modelRotation = modelRotationIn;
            this.uvLock = uvLockIn;
            this.weight = weightIn;
        }

        public ResourceLocation getModelLocation()
        {
            return this.modelLocation;
        }

        public ModelRotation getRotation()
        {
            return this.modelRotation;
        }

        public boolean isUvLocked()
        {
            return this.uvLock;
        }

        public int getWeight()
        {
            return this.weight;
        }

        @Override
        public boolean equals(Object p_equals_1_)
        {
            if (this == p_equals_1_)
            {
                return true;
            }

            if (!(p_equals_1_ instanceof ModelBlockDefinition.Variant))
            {
                return false;
            }

            ModelBlockDefinition.Variant modelblockdefinition$variant = (ModelBlockDefinition.Variant)p_equals_1_;
            return this.modelLocation.equals(modelblockdefinition$variant.modelLocation)
                   && this.modelRotation == modelblockdefinition$variant.modelRotation
                   && this.uvLock == modelblockdefinition$variant.uvLock;
        }

        @Override
        public int hashCode()
        {
            int hash = this.modelLocation.hashCode();
            hash = 31 * hash + (this.modelRotation != null ? this.modelRotation.hashCode() : 0);
            return 31 * hash + (this.uvLock ? 1 : 0);
        }

        public static class Deserializer implements JsonDeserializer<ModelBlockDefinition.Variant>
        {
            public ModelBlockDefinition.Variant deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
            {
                JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
                String string = this.parseModel(asJsonObject);
                ModelRotation modelRotation = this.parseRotation(asJsonObject);
                boolean uvLockIn = this.parseUvLock(asJsonObject);
                int weightIn = this.parseWeight(asJsonObject);
                return new ModelBlockDefinition.Variant(this.makeModelLocation(string), modelRotation, uvLockIn, weightIn);
            }

            private ResourceLocation makeModelLocation(String resourceName)
            {
                ResourceLocation resourceLocation = new ResourceLocation(resourceName);
                return new ResourceLocation(resourceLocation.getResourceDomain(), "block/" + resourceLocation.getResourcePath());
            }

            private boolean parseUvLock(JsonObject jsonObject)
            {
                return JsonUtils.getBoolean(jsonObject, "uvlock", false);
            }

            protected ModelRotation parseRotation(JsonObject jsonObject)
            {
                int x = JsonUtils.getInt(jsonObject, "x", 0);
                int y = JsonUtils.getInt(jsonObject, "y", 0);
                ModelRotation modelRotation = ModelRotation.getModelRotation(x, y);

                if (modelRotation == null)
                {
                    throw new JsonParseException("Invalid BlockModelRotation x: " + x + ", y: " + y);
                }
                else
                {
                    return modelRotation;
                }
            }

            protected String parseModel(JsonObject jsonObject)
            {
                return JsonUtils.getString(jsonObject, "model");
            }

            protected int parseWeight(JsonObject jsonObject)
            {
                return JsonUtils.getInt(jsonObject, "weight", 1);
            }
        }
    }

    public static class Variants
    {
        private final String name;
        private final List<ModelBlockDefinition.Variant> listVariants;

        public Variants(String nameIn, List<ModelBlockDefinition.Variant> listVariantsIn)
        {
            this.name = nameIn;
            this.listVariants = listVariantsIn;
        }

        public List<ModelBlockDefinition.Variant> getVariants()
        {
            return this.listVariants;
        }

        @Override
        public boolean equals(Object p_equals_1_)
        {
            if (this == p_equals_1_)
            {
                return true;
            }

            if (!(p_equals_1_ instanceof ModelBlockDefinition.Variants))
            {
                return false;
            }

            ModelBlockDefinition.Variants modelblockdefinition$variants = (ModelBlockDefinition.Variants)p_equals_1_;
            return !this.name.equals(modelblockdefinition$variants.name)
                   ? false
                   : this.listVariants.equals(modelblockdefinition$variants.listVariants);
        }

        @Override
        public int hashCode()
        {
            int hash = this.name.hashCode();
            return 31 * hash + this.listVariants.hashCode();
        }
    }
}
