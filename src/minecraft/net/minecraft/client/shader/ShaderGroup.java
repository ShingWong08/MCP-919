package net.minecraft.client.shader;

import com.google.common.base.Charsets;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.util.JsonException;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.lwjgl.opengl.GL11;
import org.joml.Matrix4f;

public class ShaderGroup
{
    private Framebuffer mainFramebuffer;
    private IResourceManager resourceManager;
    private String shaderGroupName;
    private final List<Shader> listShaders = Lists.newArrayList();
    private final Map<String, Framebuffer> mapFramebuffers = Maps.newHashMap();
    private final List<Framebuffer> listFramebuffers = Lists.newArrayList();
    private Matrix4f projectionMatrix;
    private int mainFramebufferWidth;
    private int mainFramebufferHeight;
    private float time;
    private float lastStamp;

    public ShaderGroup(TextureManager textureManager, IResourceManager resourceManagerIn, Framebuffer mainFramebufferIn, ResourceLocation resourceLocation) throws JsonSyntaxException, IOException, JsonException
    {
        this.resourceManager = resourceManagerIn;
        this.mainFramebuffer = mainFramebufferIn;
        this.time = 0.0F;
        this.lastStamp = 0.0F;
        this.mainFramebufferWidth = mainFramebufferIn.framebufferWidth;
        this.mainFramebufferHeight = mainFramebufferIn.framebufferHeight;
        this.shaderGroupName = resourceLocation.toString();
        this.resetProjectionMatrix();
        this.parseGroup(textureManager, resourceLocation);
    }

    public void parseGroup(TextureManager textureManager, ResourceLocation resourceLocation) throws JsonSyntaxException, IOException, JsonException
    {
        JsonParser jsonParser = new JsonParser();
        InputStream inputStream = null;

        try
        {
            IResource resource = this.resourceManager.getResource(resourceLocation);
            inputStream = resource.getInputStream();
            JsonObject asJsonObject = jsonParser.parse(IOUtils.toString(inputStream, Charsets.UTF_8)).getAsJsonObject();

            if (JsonUtils.isJsonArray(asJsonObject, "targets"))
            {
                JsonArray asJsonArray = asJsonObject.getAsJsonArray("targets");
                int targetIndex = 0;

                for (JsonElement jsonElement : asJsonArray)
                {
                    try
                    {
                        this.initTarget(jsonElement);
                    }
                    catch (Exception targetError)
                    {
                        JsonException jsonException = JsonException.forException(targetError);
                        jsonException.prependJsonKey("targets[" + targetIndex + "]");
                        throw jsonException;
                    }

                    targetIndex++;
                }
            }

            if (JsonUtils.isJsonArray(asJsonObject, "passes"))
            {
                JsonArray passArray = asJsonObject.getAsJsonArray("passes");
                int passIndex = 0;

                for (JsonElement passElement : passArray)
                {
                    try
                    {
                        this.parsePass(textureManager, passElement);
                    }
                    catch (Exception exception)
                    {
                        JsonException passException = JsonException.forException(exception);
                        passException.prependJsonKey("passes[" + passIndex + "]");
                        throw passException;
                    }

                    passIndex++;
                }
            }
        }
        catch (Exception groupError)
        {
            JsonException groupException = JsonException.forException(groupError);
            groupException.setFilenameAndFlush(resourceLocation.getResourcePath());
            throw groupException;
        }
        finally
        {
            IOUtils.closeQuietly(inputStream);
        }
    }

    private void initTarget(JsonElement jsonElement) throws JsonException
    {
        if (JsonUtils.isString(jsonElement))
        {
            this.addFramebuffer(jsonElement.getAsString(), this.mainFramebufferWidth, this.mainFramebufferHeight);
        }
        else
        {
            JsonObject jsonObject = JsonUtils.getJsonObject(jsonElement, "target");
            String string = JsonUtils.getString(jsonObject, "name");
            int width = JsonUtils.getInt(jsonObject, "width", this.mainFramebufferWidth);
            int height = JsonUtils.getInt(jsonObject, "height", this.mainFramebufferHeight);

            if (this.mapFramebuffers.containsKey(string))
            {
                throw new JsonException(string + " is already defined");
            }

            this.addFramebuffer(string, width, height);
        }
    }

    private void parsePass(TextureManager textureManager, JsonElement json) throws IOException, JsonException
    {
        JsonObject jsonObject = JsonUtils.getJsonObject(json, "pass");
        String string = JsonUtils.getString(jsonObject, "name");
        String inputTargetName = JsonUtils.getString(jsonObject, "intarget");
        String outputTargetName = JsonUtils.getString(jsonObject, "outtarget");
        Framebuffer framebuffer = this.getFramebuffer(inputTargetName);
        Framebuffer outputFramebuffer = this.getFramebuffer(outputTargetName);

        if (framebuffer == null)
        {
            throw new JsonException("Input target '" + inputTargetName + "' does not exist");
        }

        if (outputFramebuffer == null)
        {
            throw new JsonException("Output target '" + outputTargetName + "' does not exist");
        }

        Shader shader = this.addShader(string, framebuffer, outputFramebuffer);
        JsonArray jsonArray = JsonUtils.getJsonArray(jsonObject, "auxtargets", null);

        if (jsonArray != null)
        {
            int auxTargetIndex = 0;

            for (JsonElement jsonElement : jsonArray)
            {
                try
                {
                    JsonObject auxTargetObject = JsonUtils.getJsonObject(jsonElement, "auxtarget");
                    String samplerName = JsonUtils.getString(auxTargetObject, "name");
                    String auxTargetId = JsonUtils.getString(auxTargetObject, "id");
                    Framebuffer auxFramebuffer = this.getFramebuffer(auxTargetId);

                    if (auxFramebuffer == null)
                    {
                        ResourceLocation resourceLocation = new ResourceLocation("textures/effect/" + auxTargetId + ".png");

                        try
                        {
                            this.resourceManager.getResource(resourceLocation);
                        }
                        catch (FileNotFoundException fileNotFoundException)
                        {
                            throw new JsonException("Render target or texture '" + auxTargetId + "' does not exist");
                        }

                        textureManager.bindTexture(resourceLocation);
                        ITextureObject texture = textureManager.getTexture(resourceLocation);
                        int width = JsonUtils.getInt(auxTargetObject, "width");
                        int height = JsonUtils.getInt(auxTargetObject, "height");
                        boolean isBilinear = JsonUtils.getBoolean(auxTargetObject, "bilinear");

                        if (isBilinear)
                        {
                            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
                            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
                        }
                        else
                        {
                            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                        }

                        shader.addAuxFramebuffer(samplerName, texture.getGlTextureId(), width, height);
                    }
                    else
                    {
                        shader.addAuxFramebuffer(samplerName, auxFramebuffer, auxFramebuffer.framebufferTextureWidth, auxFramebuffer.framebufferTextureHeight);
                    }
                }
                catch (Exception auxTargetError)
                {
                    JsonException jsonException = JsonException.forException(auxTargetError);
                    jsonException.prependJsonKey("auxtargets[" + auxTargetIndex + "]");
                    throw jsonException;
                }

                auxTargetIndex++;
            }
        }

        JsonArray uniformArray = JsonUtils.getJsonArray(jsonObject, "uniforms", null);

        if (uniformArray != null)
        {
            int uniformIndex = 0;

            for (JsonElement uniformElement : uniformArray)
            {
                try
                {
                    this.initUniform(uniformElement);
                }
                catch (Exception exception)
                {
                    JsonException uniformException = JsonException.forException(exception);
                    uniformException.prependJsonKey("uniforms[" + uniformIndex + "]");
                    throw uniformException;
                }

                uniformIndex++;
            }
        }
    }

    private void initUniform(JsonElement json) throws JsonException
    {
        JsonObject jsonObject = JsonUtils.getJsonObject(json, "uniform");
        String string = JsonUtils.getString(jsonObject, "name");
        ShaderUniform shaderUniform = this.listShaders.get(this.listShaders.size() - 1).getShaderManager().getShaderUniform(string);

        if (shaderUniform == null)
        {
            throw new JsonException("Uniform '" + string + "' does not exist");
        }

        float[] floats = new float[4];
        int valueCount = 0;

        for (JsonElement jsonElement : JsonUtils.getJsonArray(jsonObject, "values"))
        {
            try
            {
                floats[valueCount] = JsonUtils.getFloat(jsonElement, "value");
            }
            catch (Exception exception)
            {
                JsonException jsonException = JsonException.forException(exception);
                jsonException.prependJsonKey("values[" + valueCount + "]");
                throw jsonException;
            }

            valueCount++;
        }

        switch (valueCount)
        {
            case 0:
            default:
                break;

            case 1:
                shaderUniform.set(floats[0]);
                break;

            case 2:
                shaderUniform.set(floats[0], floats[1]);
                break;

            case 3:
                shaderUniform.set(floats[0], floats[1], floats[2]);
                break;

            case 4:
                shaderUniform.set(floats[0], floats[1], floats[2], floats[3]);
        }
    }

    public Framebuffer getFramebufferRaw(String attributeName)
    {
        return this.mapFramebuffers.get(attributeName);
    }

    public void addFramebuffer(String name, int width, int height)
    {
        Framebuffer framebuffer = new Framebuffer(width, height, true);
        framebuffer.setFramebufferColor(0.0F, 0.0F, 0.0F, 0.0F);
        this.mapFramebuffers.put(name, framebuffer);

        if (width == this.mainFramebufferWidth && height == this.mainFramebufferHeight)
        {
            this.listFramebuffers.add(framebuffer);
        }
    }

    public void deleteShaderGroup()
    {
        for (Framebuffer framebuffer : this.mapFramebuffers.values())
        {
            framebuffer.deleteFramebuffer();
        }

        for (Shader shader : this.listShaders)
        {
            shader.deleteShader();
        }

        this.listShaders.clear();
    }

    public Shader addShader(String programName, Framebuffer framebufferIn, Framebuffer framebufferOut) throws IOException, JsonException
    {
        Shader shader = new Shader(this.resourceManager, programName, framebufferIn, framebufferOut);
        this.listShaders.add(this.listShaders.size(), shader);
        return shader;
    }

    private void resetProjectionMatrix()
    {
        this.projectionMatrix = new Matrix4f()
        .m00(2.0F / this.mainFramebuffer.framebufferTextureWidth)
        .m11(2.0F / -this.mainFramebuffer.framebufferTextureHeight)
        .m22(-0.0020001999F)
        .m03(-1.0F)
        .m13(1.0F)
        .m23(-1.0001999F);
    }

    public void createBindFramebuffers(int width, int height)
    {
        this.mainFramebufferWidth = this.mainFramebuffer.framebufferTextureWidth;
        this.mainFramebufferHeight = this.mainFramebuffer.framebufferTextureHeight;
        this.resetProjectionMatrix();

        for (Shader shader : this.listShaders)
        {
            shader.setProjectionMatrix(this.projectionMatrix);
        }

        for (Framebuffer framebuffer : this.listFramebuffers)
        {
            framebuffer.createBindFramebuffer(width, height);
        }
    }

    public void loadShaderGroup(float partialTicks)
    {
        if (partialTicks < this.lastStamp)
        {
            this.time = this.time + (1.0F - this.lastStamp);
            this.time += partialTicks;
        }
        else
        {
            this.time = this.time + (partialTicks - this.lastStamp);
        }

        this.lastStamp = partialTicks;

        while (this.time > 20.0F)
        {
            this.time -= 20.0F;
        }

        for (Shader shader : this.listShaders)
        {
            shader.loadShader(this.time / 20.0F);
        }
    }

    public final String getShaderGroupName()
    {
        return this.shaderGroupName;
    }

    private Framebuffer getFramebuffer(String string)
    {
        if (string == null)
        {
            return null;
        }
        else
        {
            return string.equals("minecraft:main") ? this.mainFramebuffer : this.mapFramebuffers.get(string);
        }
    }
}
