package net.minecraft.client.util;

import com.google.gson.JsonObject;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.JsonUtils;
import org.lwjgl.opengl.GL14;

public class JsonBlendingMode
{
    private static JsonBlendingMode lastApplied = null;
    private final int srcColorFactor;
    private final int srcAlphaFactor;
    private final int destColorFactor;
    private final int destAlphaFactor;
    private final int blendFunction;
    private final boolean separateBlend;
    private final boolean opaque;

    private JsonBlendingMode(boolean separateBlendIn, boolean opaqueIn, int srcColorFactorIn, int destColorFactorIn, int srcAlphaFactorIn, int destAlphaFactorIn, int blendFunctionIn)
    {
        this.separateBlend = separateBlendIn;
        this.srcColorFactor = srcColorFactorIn;
        this.destColorFactor = destColorFactorIn;
        this.srcAlphaFactor = srcAlphaFactorIn;
        this.destAlphaFactor = destAlphaFactorIn;
        this.opaque = opaqueIn;
        this.blendFunction = blendFunctionIn;
    }

    public JsonBlendingMode()
    {
        this(false, true, 1, 0, 1, 0, 32774);
    }

    public JsonBlendingMode(int srcFactor, int dstFactor, int blendFunctionIn)
    {
        this(false, false, srcFactor, dstFactor, srcFactor, dstFactor, blendFunctionIn);
    }

    public JsonBlendingMode(int srcColorFactorIn, int destColorFactorIn, int srcAlphaFactorIn, int destAlphaFactorIn, int blendFunctionIn)
    {
        this(true, false, srcColorFactorIn, destColorFactorIn, srcAlphaFactorIn, destAlphaFactorIn, blendFunctionIn);
    }

    public void apply()
    {
        if (!this.equals(lastApplied))
        {
            if (lastApplied == null || this.opaque != lastApplied.isOpaque())
            {
                lastApplied = this;

                if (this.opaque)
                {
                    GlStateManager.disableBlend();
                    return;
                }

                GlStateManager.enableBlend();
            }

            GL14.glBlendEquation(this.blendFunction);

            if (this.separateBlend)
            {
                GlStateManager.tryBlendFuncSeparate(this.srcColorFactor, this.destColorFactor, this.srcAlphaFactor, this.destAlphaFactor);
            }
            else
            {
                GlStateManager.blendFunc(this.srcColorFactor, this.destColorFactor);
            }
        }
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }
        else if (!(p_equals_1_ instanceof JsonBlendingMode))
        {
            return false;
        }
        else
        {
            JsonBlendingMode jsonBlendingMode = (JsonBlendingMode)p_equals_1_;

            if (this.blendFunction != jsonBlendingMode.blendFunction)
            {
                return false;
            }
            else if (this.destAlphaFactor != jsonBlendingMode.destAlphaFactor)
            {
                return false;
            }
            else if (this.destColorFactor != jsonBlendingMode.destColorFactor)
            {
                return false;
            }
            else if (this.opaque != jsonBlendingMode.opaque)
            {
                return false;
            }
            else if (this.separateBlend != jsonBlendingMode.separateBlend)
            {
                return false;
            }
            else
            {
                return this.srcAlphaFactor != jsonBlendingMode.srcAlphaFactor ? false : this.srcColorFactor == jsonBlendingMode.srcColorFactor;
            }
        }
    }

    @Override
    public int hashCode()
    {
        int srcColorFactor = this.srcColorFactor;
        srcColorFactor = 31 * srcColorFactor + this.srcAlphaFactor;
        srcColorFactor = 31 * srcColorFactor + this.destColorFactor;
        srcColorFactor = 31 * srcColorFactor + this.destAlphaFactor;
        srcColorFactor = 31 * srcColorFactor + this.blendFunction;
        srcColorFactor = 31 * srcColorFactor + (this.separateBlend ? 1 : 0);
        return 31 * srcColorFactor + (this.opaque ? 1 : 0);
    }

    public boolean isOpaque()
    {
        return this.opaque;
    }

    public static JsonBlendingMode parseBlendNode(JsonObject json)
    {
        if (json == null)
        {
            return new JsonBlendingMode();
        }

        int blendFunctionIn = 32774;
        int srcColorFactorIn = 1;
        int destColorFactorIn = 0;
        int srcAlphaFactorIn = 1;
        int destAlphaFactorIn = 0;
        boolean isDefaultBlend = true;
        boolean hasSeparateAlpha = false;

        if (JsonUtils.isString(json, "func"))
        {
            blendFunctionIn = stringToBlendFunction(json.get("func").getAsString());

            if (blendFunctionIn != 32774)
            {
                isDefaultBlend = false;
            }
        }

        if (JsonUtils.isString(json, "srcrgb"))
        {
            srcColorFactorIn = stringToBlendFactor(json.get("srcrgb").getAsString());

            if (srcColorFactorIn != 1)
            {
                isDefaultBlend = false;
            }
        }

        if (JsonUtils.isString(json, "dstrgb"))
        {
            destColorFactorIn = stringToBlendFactor(json.get("dstrgb").getAsString());

            if (destColorFactorIn != 0)
            {
                isDefaultBlend = false;
            }
        }

        if (JsonUtils.isString(json, "srcalpha"))
        {
            srcAlphaFactorIn = stringToBlendFactor(json.get("srcalpha").getAsString());

            if (srcAlphaFactorIn != 1)
            {
                isDefaultBlend = false;
            }

            hasSeparateAlpha = true;
        }

        if (JsonUtils.isString(json, "dstalpha"))
        {
            destAlphaFactorIn = stringToBlendFactor(json.get("dstalpha").getAsString());

            if (destAlphaFactorIn != 0)
            {
                isDefaultBlend = false;
            }

            hasSeparateAlpha = true;
        }

        if (isDefaultBlend)
        {
            return new JsonBlendingMode();
        }
        else
        {
            return hasSeparateAlpha ? new JsonBlendingMode(srcColorFactorIn, destColorFactorIn, srcAlphaFactorIn, destAlphaFactorIn, blendFunctionIn) : new JsonBlendingMode(srcColorFactorIn, destColorFactorIn, blendFunctionIn);
        }
    }

    /**
     * Converts a blend function name to an id, returning add (32774) if not recognized.
     */
    private static int stringToBlendFunction(String funcName)
    {
        String string = funcName.trim().toLowerCase();

        if (string.equals("add"))
        {
            return 32774;
        }
        else if (string.equals("subtract"))
        {
            return 32778;
        }
        else if (string.equals("reversesubtract"))
        {
            return 32779;
        }
        else if (string.equals("reverse_subtract"))
        {
            return 32779;
        }
        else if (string.equals("min"))
        {
            return 32775;
        }
        else
        {
            return string.equals("max") ? 32776 : 32774;
        }
    }

    private static int stringToBlendFactor(String factorName)
    {
        String string = factorName.trim().toLowerCase();
        string = string.replaceAll("_", "");
        string = string.replaceAll("one", "1");
        string = string.replaceAll("zero", "0");
        string = string.replaceAll("minus", "-");

        if (string.equals("0"))
        {
            return 0;
        }
        else if (string.equals("1"))
        {
            return 1;
        }
        else if (string.equals("srccolor"))
        {
            return 768;
        }
        else if (string.equals("1-srccolor"))
        {
            return 769;
        }
        else if (string.equals("dstcolor"))
        {
            return 774;
        }
        else if (string.equals("1-dstcolor"))
        {
            return 775;
        }
        else if (string.equals("srcalpha"))
        {
            return 770;
        }
        else if (string.equals("1-srcalpha"))
        {
            return 771;
        }
        else if (string.equals("dstalpha"))
        {
            return 772;
        }
        else
        {
            return string.equals("1-dstalpha") ? 773 : -1;
        }
    }
}
