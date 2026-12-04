package net.minecraft.client.renderer.block.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.JsonUtils;

public class BlockPartFace
{
    public static final EnumFacing FACING_DEFAULT = null;
    public final EnumFacing cullFace;
    public final int tintIndex;
    public final String texture;
    public final BlockFaceUV blockFaceUV;

    public BlockPartFace(EnumFacing cullFaceIn, int tintIndexIn, String textureIn, BlockFaceUV blockFaceUVIn)
    {
        this.cullFace = cullFaceIn;
        this.tintIndex = tintIndexIn;
        this.texture = textureIn;
        this.blockFaceUV = blockFaceUVIn;
    }

    static class Deserializer implements JsonDeserializer<BlockPartFace>
    {
        public BlockPartFace deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
            EnumFacing facing = this.parseCullFace(asJsonObject);
            int tintIndexIn = this.parseTintIndex(asJsonObject);
            String textureIn = this.parseTexture(asJsonObject);
            BlockFaceUV blockFaceUV = p_deserialize_3_.deserialize(asJsonObject, BlockFaceUV.class);
            return new BlockPartFace(facing, tintIndexIn, textureIn, blockFaceUV);
        }

        protected int parseTintIndex(JsonObject object)
        {
            return JsonUtils.getInt(object, "tintindex", -1);
        }

        private String parseTexture(JsonObject object)
        {
            return JsonUtils.getString(object, "texture");
        }

        private EnumFacing parseCullFace(JsonObject object)
        {
            String string = JsonUtils.getString(object, "cullface", "");
            return EnumFacing.byName(string);
        }
    }
}
