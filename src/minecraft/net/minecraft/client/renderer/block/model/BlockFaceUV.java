package net.minecraft.client.renderer.block.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import net.minecraft.util.JsonUtils;

public class BlockFaceUV
{
    public float[] uvs;
    public final int rotation;

    public BlockFaceUV(float[] uvsIn, int rotationIn)
    {
        this.uvs = uvsIn;
        this.rotation = rotationIn;
    }

    public float getVertexU(int indexIn)
    {
        if (this.uvs == null)
        {
            throw new NullPointerException("uvs");
        }

        int vertexRotated = this.getVertexRotated(indexIn);
        return vertexRotated != 0 && vertexRotated != 1 ? this.uvs[2] : this.uvs[0];
    }

    public float getVertexV(int indexIn)
    {
        if (this.uvs == null)
        {
            throw new NullPointerException("uvs");
        }

        int vertexRotated = this.getVertexRotated(indexIn);
        return vertexRotated != 0 && vertexRotated != 3 ? this.uvs[3] : this.uvs[1];
    }

    private int getVertexRotated(int indexIn)
    {
        return (indexIn + this.rotation / 90) % 4;
    }

    public int getVertexRotatedRev(int indexIn)
    {
        return (indexIn + (4 - this.rotation / 90)) % 4;
    }

    public void setUvs(float[] uvsIn)
    {
        if (this.uvs == null)
        {
            this.uvs = uvsIn;
        }
    }

    static class Deserializer implements JsonDeserializer<BlockFaceUV>
    {
        public BlockFaceUV deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
            float[] floats = this.parseUV(asJsonObject);
            int rotationIn = this.parseRotation(asJsonObject);
            return new BlockFaceUV(floats, rotationIn);
        }

        protected int parseRotation(JsonObject object)
        {
            int rotationDegrees = JsonUtils.getInt(object, "rotation", 0);

            if (rotationDegrees >= 0 && rotationDegrees % 90 == 0 && rotationDegrees / 90 <= 3)
            {
                return rotationDegrees;
            }
            else
            {
                throw new JsonParseException("Invalid rotation " + rotationDegrees + " found, only 0/90/180/270 allowed");
            }
        }

        private float[] parseUV(JsonObject object)
        {
            if (!object.has("uv"))
            {
                return null;
            }

            JsonArray jsonArray = JsonUtils.getJsonArray(object, "uv");

            if (jsonArray.size() != 4)
            {
                throw new JsonParseException("Expected 4 uv values, found: " + jsonArray.size());
            }

            float[] floats = new float[4];

            for (int index = 0; index < floats.length; index++)
            {
                floats[index] = JsonUtils.getFloat(jsonArray.get(index), "uv[" + index + "]");
            }

            return floats;
        }
    }
}
