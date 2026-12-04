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
import java.io.StringReader;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ModelBlock
{
    private static final Logger LOGGER = LogManager.getLogger();
    static final Gson SERIALIZER = new GsonBuilder()
    .registerTypeAdapter(ModelBlock.class, new ModelBlock.Deserializer())
    .registerTypeAdapter(BlockPart.class, new BlockPart.Deserializer())
    .registerTypeAdapter(BlockPartFace.class, new BlockPartFace.Deserializer())
    .registerTypeAdapter(BlockFaceUV.class, new BlockFaceUV.Deserializer())
    .registerTypeAdapter(ItemTransformVec3f.class, new ItemTransformVec3f.Deserializer())
    .registerTypeAdapter(ItemCameraTransforms.class, new ItemCameraTransforms.Deserializer())
    .create();
    private final List<BlockPart> elements;
    private final boolean gui3d;
    private final boolean ambientOcclusion;
    private ItemCameraTransforms cameraTransforms;
    public String name = "";
    protected final Map<String, String> textures;
    protected ModelBlock parent;
    protected ResourceLocation parentLocation;

    public static ModelBlock deserialize(Reader readerIn)
    {
        return SERIALIZER.fromJson(readerIn, ModelBlock.class);
    }

    public static ModelBlock deserialize(String jsonString)
    {
        return deserialize(new StringReader(jsonString));
    }

    protected ModelBlock(
        List<BlockPart> elementsIn, Map<String, String> texturesIn, boolean ambientOcclusionIn, boolean gui3dIn, ItemCameraTransforms cameraTransformsIn
    )
    {
        this(null, elementsIn, texturesIn, ambientOcclusionIn, gui3dIn, cameraTransformsIn);
    }

    protected ModelBlock(
        ResourceLocation parentLocationIn, Map<String, String> texturesIn, boolean ambientOcclusionIn, boolean gui3dIn, ItemCameraTransforms cameraTransformsIn
    )
    {
        this(parentLocationIn, Collections.emptyList(), texturesIn, ambientOcclusionIn, gui3dIn, cameraTransformsIn);
    }

    private ModelBlock(
        ResourceLocation parentLocationIn,
        List<BlockPart> elementsIn,
        Map<String, String> texturesIn,
        boolean ambientOcclusionIn,
        boolean gui3dIn,
        ItemCameraTransforms cameraTransformsIn
    )
    {
        this.elements = elementsIn;
        this.ambientOcclusion = ambientOcclusionIn;
        this.gui3d = gui3dIn;
        this.textures = texturesIn;
        this.parentLocation = parentLocationIn;
        this.cameraTransforms = cameraTransformsIn;
    }

    public List<BlockPart> getElements()
    {
        return this.hasParent() ? this.parent.getElements() : this.elements;
    }

    private boolean hasParent()
    {
        return this.parent != null;
    }

    public boolean isAmbientOcclusion()
    {
        return this.hasParent() ? this.parent.isAmbientOcclusion() : this.ambientOcclusion;
    }

    public boolean isGui3d()
    {
        return this.gui3d;
    }

    public boolean isResolved()
    {
        return this.parentLocation == null || this.parent != null && this.parent.isResolved();
    }

    public void getParentFromMap(Map<ResourceLocation, ModelBlock> map)
    {
        if (this.parentLocation != null)
        {
            this.parent = map.get(this.parentLocation);
        }
    }

    public boolean isTexturePresent(String textureName)
    {
        return !"missingno".equals(this.resolveTextureName(textureName));
    }

    public String resolveTextureName(String textureName)
    {
        if (!this.startsWithHash(textureName))
        {
            textureName = '#' + textureName;
        }

        return this.resolveTextureName(textureName, new ModelBlock.Bookkeep(this));
    }

    private String resolveTextureName(String textureName, ModelBlock.Bookkeep bookkeep)
    {
        if (this.startsWithHash(textureName))
        {
            if (this == bookkeep.modelExt)
            {
                LOGGER.warn("Unable to resolve texture due to upward reference: " + textureName + " in " + this.name);
                return "missingno";
            }

            String hash = this.textures.get(textureName.substring(1));

            if (hash == null && this.hasParent())
            {
                hash = this.parent.resolveTextureName(textureName, bookkeep);
            }

            bookkeep.modelExt = this;

            if (hash != null && this.startsWithHash(hash))
            {
                hash = bookkeep.model.resolveTextureName(hash, bookkeep);
            }

            return hash != null && !this.startsWithHash(hash) ? hash : "missingno";
        }
        else
        {
            return textureName;
        }
    }

    private boolean startsWithHash(String hash)
    {
        return hash.charAt(0) == '#';
    }

    public ResourceLocation getParentLocation()
    {
        return this.parentLocation;
    }

    public ModelBlock getRootModel()
    {
        return this.hasParent() ? this.parent.getRootModel() : this;
    }

    public ItemCameraTransforms getAllTransforms()
    {
        ItemTransformVec3f transform = this.getTransform(ItemCameraTransforms.TransformType.THIRD_PERSON);
        ItemTransformVec3f firstPersonTransform = this.getTransform(ItemCameraTransforms.TransformType.FIRST_PERSON);
        ItemTransformVec3f headTransform = this.getTransform(ItemCameraTransforms.TransformType.HEAD);
        ItemTransformVec3f guiTransform = this.getTransform(ItemCameraTransforms.TransformType.GUI);
        ItemTransformVec3f groundTransform = this.getTransform(ItemCameraTransforms.TransformType.GROUND);
        ItemTransformVec3f fixedTransform = this.getTransform(ItemCameraTransforms.TransformType.FIXED);
        return new ItemCameraTransforms(
                   transform, firstPersonTransform, headTransform, guiTransform, groundTransform, fixedTransform
               );
    }

    private ItemTransformVec3f getTransform(ItemCameraTransforms.TransformType type)
    {
        return this.parent != null && !this.cameraTransforms.hasCustomTransform(type)
               ? this.parent.getTransform(type)
               : this.cameraTransforms.getTransform(type);
    }

    public static void checkModelHierarchy(Map<ResourceLocation, ModelBlock> map)
    {
        for (ModelBlock modelBlock : map.values())
        {
            try
            {
                ModelBlock parent = modelBlock.parent;

                for (ModelBlock fastAncestor = parent.parent; parent != fastAncestor; fastAncestor = fastAncestor.parent.parent)
                {
                    parent = parent.parent;
                }

                throw new ModelBlock.LoopException();
            }
            catch (NullPointerException nullPointerException)
            {
            }
        }
    }

    static final class Bookkeep
    {
        public final ModelBlock model;
        public ModelBlock modelExt;

        private Bookkeep(ModelBlock modelIn)
        {
            this.model = modelIn;
        }
    }

    public static class Deserializer implements JsonDeserializer<ModelBlock>
    {
        public ModelBlock deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
            List<BlockPart> modelElements = this.getModelElements(p_deserialize_3_, asJsonObject);
            String parent = this.getParent(asJsonObject);
            boolean isEmpty = StringUtils.isEmpty(parent);
            boolean hasNoElements = modelElements.isEmpty();

            if (hasNoElements && isEmpty)
            {
                throw new JsonParseException("BlockModel requires either elements or parent, found neither");
            }

            if (!isEmpty && !hasNoElements)
            {
                throw new JsonParseException("BlockModel requires either elements or parent, found both");
            }

            Map<String, String> textures = this.getTextures(asJsonObject);
            boolean ambientOcclusionEnabled = this.getAmbientOcclusionEnabled(asJsonObject);
            ItemCameraTransforms itemCameraTransforms = ItemCameraTransforms.DEFAULT;

            if (asJsonObject.has("display"))
            {
                JsonObject jsonObject = JsonUtils.getJsonObject(asJsonObject, "display");
                itemCameraTransforms = p_deserialize_3_.deserialize(jsonObject, ItemCameraTransforms.class);
            }

            return hasNoElements
                   ? new ModelBlock(new ResourceLocation(parent), textures, ambientOcclusionEnabled, true, itemCameraTransforms)
                   : new ModelBlock(modelElements, textures, ambientOcclusionEnabled, true, itemCameraTransforms);
        }

        private Map<String, String> getTextures(JsonObject object)
        {
            Map<String, String> map = Maps.newHashMap();

            if (object.has("textures"))
            {
                JsonObject asJsonObject = object.getAsJsonObject("textures");

                for (Entry<String, JsonElement> entry : asJsonObject.entrySet())
                {
                    map.put(entry.getKey(), entry.getValue().getAsString());
                }
            }

            return map;
        }

        private String getParent(JsonObject object)
        {
            return JsonUtils.getString(object, "parent", "");
        }

        protected boolean getAmbientOcclusionEnabled(JsonObject object)
        {
            return JsonUtils.getBoolean(object, "ambientocclusion", true);
        }

        protected List<BlockPart> getModelElements(JsonDeserializationContext deserializationContext, JsonObject object)
        {
            List<BlockPart> list = Lists.newArrayList();

            if (object.has("elements"))
            {
                for (JsonElement jsonElement : JsonUtils.getJsonArray(object, "elements"))
                {
                    list.add(deserializationContext.deserialize(jsonElement, BlockPart.class));
                }
            }

            return list;
        }
    }

    public static class LoopException extends RuntimeException
    {
    }
}
