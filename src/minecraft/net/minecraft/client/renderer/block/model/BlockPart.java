package net.minecraft.client.renderer.block.model;

import com.google.common.collect.Maps;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.MathHelper;
import org.joml.Vector3f;

public class BlockPart
{
    public final Vector3f positionFrom;
    public final Vector3f positionTo;
    public final Map<EnumFacing, BlockPartFace> mapFaces;
    public final BlockPartRotation partRotation;
    public final boolean shade;

    public BlockPart(Vector3f positionFromIn, Vector3f positionToIn, Map<EnumFacing, BlockPartFace> mapFacesIn, BlockPartRotation partRotationIn, boolean shadeIn)
    {
        this.positionFrom = positionFromIn;
        this.positionTo = positionToIn;
        this.mapFaces = mapFacesIn;
        this.partRotation = partRotationIn;
        this.shade = shadeIn;
        this.setDefaultUvs();
    }

    private void setDefaultUvs()
    {
        for (Entry<EnumFacing, BlockPartFace> entry : this.mapFaces.entrySet())
        {
            float[] faceUvs = this.getFaceUvs(entry.getKey());
            entry.getValue().blockFaceUV.setUvs(faceUvs);
        }
    }

    private float[] getFaceUvs(EnumFacing facing)
    {
        float[] floats;

        switch (facing)
        {
            case DOWN:
            case UP:
                floats = new float[] {this.positionFrom.x, this.positionFrom.z, this.positionTo.x, this.positionTo.z};
                break;
            case NORTH:
            case SOUTH:
                floats = new float[] {this.positionFrom.x, 16.0F - this.positionTo.y, this.positionTo.x, 16.0F - this.positionFrom.y};
                break;
            case WEST:
            case EAST:
                floats = new float[] {this.positionFrom.z, 16.0F - this.positionTo.y, this.positionTo.z, 16.0F - this.positionFrom.y};
                break;
            default:
                throw new NullPointerException();
        }

        return floats;
    }

    static class Deserializer implements JsonDeserializer<BlockPart>
    {
        public BlockPart deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
            Vector3f vector3f = this.parsePositionFrom(asJsonObject);
            Vector3f vector3f1 = this.parsePositionTo(asJsonObject);
            BlockPartRotation blockPartRotation = this.parseRotation(asJsonObject);
            Map<EnumFacing, BlockPartFace> map = this.parseFacesCheck(p_deserialize_3_, asJsonObject);

            if (asJsonObject.has("shade") && !JsonUtils.isBoolean(asJsonObject, "shade"))
            {
                throw new JsonParseException("Expected shade to be a Boolean");
            }

            boolean shadeIn = JsonUtils.getBoolean(asJsonObject, "shade", true);
            return new BlockPart(vector3f, vector3f1, map, blockPartRotation, shadeIn);
        }

        private BlockPartRotation parseRotation(JsonObject object)
        {
            BlockPartRotation blockPartRotation = null;

            if (object.has("rotation"))
            {
                JsonObject jsonObject = JsonUtils.getJsonObject(object, "rotation");
                Vector3f vector3f = this.parsePosition(jsonObject, "origin");
                vector3f.mul(0.0625F);
                EnumFacing.Axis enumfacing$axis = this.parseAxis(jsonObject);
                float angleIn = this.parseAngle(jsonObject);
                boolean rescaleIn = JsonUtils.getBoolean(jsonObject, "rescale", false);
                blockPartRotation = new BlockPartRotation(vector3f, enumfacing$axis, angleIn, rescaleIn);
            }

            return blockPartRotation;
        }

        private float parseAngle(JsonObject object)
        {
            float angle = JsonUtils.getFloat(object, "angle");

            if (angle != 0.0F && MathHelper.abs(angle) != 22.5F && MathHelper.abs(angle) != 45.0F)
            {
                throw new JsonParseException("Invalid rotation " + angle + " found, only -45/-22.5/0/22.5/45 allowed");
            }
            else
            {
                return angle;
            }
        }

        private EnumFacing.Axis parseAxis(JsonObject object)
        {
            String string = JsonUtils.getString(object, "axis");
            EnumFacing.Axis enumfacing$axis = EnumFacing.Axis.byName(string.toLowerCase());

            if (enumfacing$axis == null)
            {
                throw new JsonParseException("Invalid rotation axis: " + string);
            }
            else
            {
                return enumfacing$axis;
            }
        }

        private Map<EnumFacing, BlockPartFace> parseFacesCheck(JsonDeserializationContext deserializationContext, JsonObject object)
        {
            Map<EnumFacing, BlockPartFace> map = this.parseFaces(deserializationContext, object);

            if (map.isEmpty())
            {
                throw new JsonParseException("Expected between 1 and 6 unique faces, got 0");
            }
            else
            {
                return map;
            }
        }

        private Map<EnumFacing, BlockPartFace> parseFaces(JsonDeserializationContext deserializationContext, JsonObject object)
        {
            Map<EnumFacing, BlockPartFace> map = Maps.newEnumMap(EnumFacing.class);
            JsonObject jsonObject = JsonUtils.getJsonObject(object, "faces");

            for (Entry<String, JsonElement> entry : jsonObject.entrySet())
            {
                EnumFacing facing = this.parseEnumFacing(entry.getKey());
                map.put(facing, deserializationContext.deserialize(entry.getValue(), BlockPartFace.class));
            }

            return map;
        }

        private EnumFacing parseEnumFacing(String name)
        {
            EnumFacing facing = EnumFacing.byName(name);

            if (facing == null)
            {
                throw new JsonParseException("Unknown facing: " + name);
            }
            else
            {
                return facing;
            }
        }

        private Vector3f parsePositionTo(JsonObject object)
        {
            Vector3f vector3f = this.parsePosition(object, "to");

            if (!(vector3f.x < -16.0F)
                    && !(vector3f.y < -16.0F)
                    && !(vector3f.z < -16.0F)
                    && !(vector3f.x > 32.0F)
                    && !(vector3f.y > 32.0F)
                    && !(vector3f.z > 32.0F))
            {
                return vector3f;
            }
            else
            {
                throw new JsonParseException("'to' specifier exceeds the allowed boundaries: " + vector3f);
            }
        }

        private Vector3f parsePositionFrom(JsonObject object)
        {
            Vector3f vector3f = this.parsePosition(object, "from");

            if (!(vector3f.x < -16.0F)
                    && !(vector3f.y < -16.0F)
                    && !(vector3f.z < -16.0F)
                    && !(vector3f.x > 32.0F)
                    && !(vector3f.y > 32.0F)
                    && !(vector3f.z > 32.0F))
            {
                return vector3f;
            }
            else
            {
                throw new JsonParseException("'from' specifier exceeds the allowed boundaries: " + vector3f);
            }
        }

        private Vector3f parsePosition(JsonObject object, String memberName)
        {
            JsonArray jsonArray = JsonUtils.getJsonArray(object, memberName);

            if (jsonArray.size() != 3)
            {
                throw new JsonParseException("Expected 3 " + memberName + " values, found: " + jsonArray.size());
            }

            float[] floats = new float[3];

            for (int index = 0; index < floats.length; index++)
            {
                floats[index] = JsonUtils.getFloat(jsonArray.get(index), memberName + "[" + index + "]");
            }

            return new Vector3f(floats[0], floats[1], floats[2]);
        }
    }
}
