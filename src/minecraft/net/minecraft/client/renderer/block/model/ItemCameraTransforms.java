package net.minecraft.client.renderer.block.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import net.minecraft.client.renderer.GlStateManager;

public class ItemCameraTransforms
{
    public static final ItemCameraTransforms DEFAULT = new ItemCameraTransforms();
    public static float offsetTranslateX = 0.0F;
    public static float offsetTranslateY = 0.0F;
    public static float offsetTranslateZ = 0.0F;
    public static float offsetRotationX = 0.0F;
    public static float offsetRotationY = 0.0F;
    public static float offsetRotationZ = 0.0F;
    public static float offsetScaleX = 0.0F;
    public static float offsetScaleY = 0.0F;
    public static float offsetScaleZ = 0.0F;
    public final ItemTransformVec3f thirdPerson;
    public final ItemTransformVec3f firstPerson;
    public final ItemTransformVec3f head;
    public final ItemTransformVec3f gui;
    public final ItemTransformVec3f ground;
    public final ItemTransformVec3f fixed;

    private ItemCameraTransforms()
    {
        this(
            ItemTransformVec3f.DEFAULT,
            ItemTransformVec3f.DEFAULT,
            ItemTransformVec3f.DEFAULT,
            ItemTransformVec3f.DEFAULT,
            ItemTransformVec3f.DEFAULT,
            ItemTransformVec3f.DEFAULT
        );
    }

    public ItemCameraTransforms(ItemCameraTransforms transforms)
    {
        this.thirdPerson = transforms.thirdPerson;
        this.firstPerson = transforms.firstPerson;
        this.head = transforms.head;
        this.gui = transforms.gui;
        this.ground = transforms.ground;
        this.fixed = transforms.fixed;
    }

    public ItemCameraTransforms(
        ItemTransformVec3f thirdPersonIn,
        ItemTransformVec3f firstPersonIn,
        ItemTransformVec3f headIn,
        ItemTransformVec3f guiIn,
        ItemTransformVec3f groundIn,
        ItemTransformVec3f fixedIn
    )
    {
        this.thirdPerson = thirdPersonIn;
        this.firstPerson = firstPersonIn;
        this.head = headIn;
        this.gui = guiIn;
        this.ground = groundIn;
        this.fixed = fixedIn;
    }

    public void applyTransform(ItemCameraTransforms.TransformType type)
    {
        ItemTransformVec3f transform = this.getTransform(type);

        if (transform != ItemTransformVec3f.DEFAULT)
        {
            GlStateManager.translate(
                transform.translation.x + offsetTranslateX,
                transform.translation.y + offsetTranslateY,
                transform.translation.z + offsetTranslateZ
            );
            GlStateManager.rotate(transform.rotation.y + offsetRotationY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(transform.rotation.x + offsetRotationX, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(transform.rotation.z + offsetRotationZ, 0.0F, 0.0F, 1.0F);
            GlStateManager.scale(
                transform.scale.x + offsetScaleX,
                transform.scale.y + offsetScaleY,
                transform.scale.z + offsetScaleZ
            );
        }
    }

    public ItemTransformVec3f getTransform(ItemCameraTransforms.TransformType type)
    {
        switch (type)
        {
            case THIRD_PERSON:
                return this.thirdPerson;

            case FIRST_PERSON:
                return this.firstPerson;

            case HEAD:
                return this.head;

            case GUI:
                return this.gui;

            case GROUND:
                return this.ground;

            case FIXED:
                return this.fixed;

            default:
                return ItemTransformVec3f.DEFAULT;
        }
    }

    public boolean hasCustomTransform(ItemCameraTransforms.TransformType type)
    {
        return !this.getTransform(type).equals(ItemTransformVec3f.DEFAULT);
    }

    static class Deserializer implements JsonDeserializer<ItemCameraTransforms>
    {
        public ItemCameraTransforms deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
            ItemTransformVec3f transform = this.getTransform(p_deserialize_3_, asJsonObject, "thirdperson");
            ItemTransformVec3f firstPersonTransform = this.getTransform(p_deserialize_3_, asJsonObject, "firstperson");
            ItemTransformVec3f headTransform = this.getTransform(p_deserialize_3_, asJsonObject, "head");
            ItemTransformVec3f guiTransform = this.getTransform(p_deserialize_3_, asJsonObject, "gui");
            ItemTransformVec3f groundTransform = this.getTransform(p_deserialize_3_, asJsonObject, "ground");
            ItemTransformVec3f fixedTransform = this.getTransform(p_deserialize_3_, asJsonObject, "fixed");
            return new ItemCameraTransforms(
                       transform, firstPersonTransform, headTransform, guiTransform, groundTransform, fixedTransform
                   );
        }

        private ItemTransformVec3f getTransform(JsonDeserializationContext context, JsonObject json, String name)
        {
            return json.has(name)
                   ? context.deserialize(json.get(name), ItemTransformVec3f.class)
                   : ItemTransformVec3f.DEFAULT;
        }
    }

    public enum TransformType
    {
        NONE,
        THIRD_PERSON,
        FIRST_PERSON,
        HEAD,
        GUI,
        GROUND,
        FIXED;
    }
}
