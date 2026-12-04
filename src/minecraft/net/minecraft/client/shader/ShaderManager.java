package net.minecraft.client.shader;

import com.google.common.base.Charsets;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.util.JsonBlendingMode;
import net.minecraft.client.util.JsonException;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ShaderManager
{
    private static final Logger logger = LogManager.getLogger();
    private static final ShaderDefault defaultShaderUniform = new ShaderDefault();
    private static ShaderManager staticShaderManager = null;
    private static int currentProgram = -1;
    private static boolean lastCull = true;
    private final Map<String, Object> shaderSamplers = Maps.newHashMap();
    private final List<String> samplerNames = Lists.newArrayList();
    private final List<Integer> shaderSamplerLocations = Lists.newArrayList();
    private final List<ShaderUniform> shaderUniforms = Lists.newArrayList();
    private final List<Integer> shaderUniformLocations = Lists.newArrayList();
    private final Map<String, ShaderUniform> mappedShaderUniforms = Maps.newHashMap();
    private final int program;
    private final String programFilename;
    private final boolean useFaceCulling;
    private boolean isDirty;
    private final JsonBlendingMode blendingMode;
    private final List<Integer> attribLocations;
    private final List<String> attributes;
    private final ShaderLoader vertexShaderLoader;
    private final ShaderLoader fragmentShaderLoader;

    public ShaderManager(IResourceManager resourceManager, String programName) throws IOException, JsonException
    {
        JsonParser jsonParser = new JsonParser();
        ResourceLocation resourceLocation = new ResourceLocation("shaders/program/" + programName + ".json");
        this.programFilename = programName;
        InputStream inputStream = null;

        try
        {
            inputStream = resourceManager.getResource(resourceLocation).getInputStream();
            JsonObject asJsonObject = jsonParser.parse(IOUtils.toString(inputStream, Charsets.UTF_8)).getAsJsonObject();
            String string = JsonUtils.getString(asJsonObject, "vertex");
            String fragmentShaderName = JsonUtils.getString(asJsonObject, "fragment");
            JsonArray jsonArray = JsonUtils.getJsonArray(asJsonObject, "samplers", null);

            if (jsonArray != null)
            {
                int samplerIndex = 0;

                for (JsonElement jsonElement : jsonArray)
                {
                    try
                    {
                        this.parseSampler(jsonElement);
                    }
                    catch (Exception samplerError)
                    {
                        JsonException jsonException = JsonException.forException(samplerError);
                        jsonException.prependJsonKey("samplers[" + samplerIndex + "]");
                        throw jsonException;
                    }

                    samplerIndex++;
                }
            }

            JsonArray attributeArray = JsonUtils.getJsonArray(asJsonObject, "attributes", null);

            if (attributeArray != null)
            {
                int attributeIndex = 0;
                this.attribLocations = Lists.newArrayListWithCapacity(attributeArray.size());
                this.attributes = Lists.newArrayListWithCapacity(attributeArray.size());

                for (JsonElement attributeElement : attributeArray)
                {
                    try
                    {
                        this.attributes.add(JsonUtils.getString(attributeElement, "attribute"));
                    }
                    catch (Exception attributeError)
                    {
                        JsonException attributeException = JsonException.forException(attributeError);
                        attributeException.prependJsonKey("attributes[" + attributeIndex + "]");
                        throw attributeException;
                    }

                    attributeIndex++;
                }
            }
            else
            {
                this.attribLocations = null;
                this.attributes = null;
            }

            JsonArray uniformArray = JsonUtils.getJsonArray(asJsonObject, "uniforms", null);

            if (uniformArray != null)
            {
                int uniformIndex = 0;

                for (JsonElement uniformElement : uniformArray)
                {
                    try
                    {
                        this.parseUniform(uniformElement);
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

            this.blendingMode = JsonBlendingMode.parseBlendNode(JsonUtils.getJsonObject(asJsonObject, "blend", null));
            this.useFaceCulling = JsonUtils.getBoolean(asJsonObject, "cull", true);
            this.vertexShaderLoader = ShaderLoader.loadShader(resourceManager, ShaderLoader.ShaderType.VERTEX, string);
            this.fragmentShaderLoader = ShaderLoader.loadShader(resourceManager, ShaderLoader.ShaderType.FRAGMENT, fragmentShaderName);
            this.program = ShaderLinkHelper.getStaticShaderLinkHelper().createProgram();
            ShaderLinkHelper.getStaticShaderLinkHelper().linkProgram(this);
            this.setupUniforms();

            if (this.attributes != null)
            {
                for (String name : this.attributes)
                {
                    int attribLocation = OpenGlHelper.glGetAttribLocation(this.program, name);
                    this.attribLocations.add(attribLocation);
                }
            }
        }
        catch (Exception programError)
        {
            JsonException programException = JsonException.forException(programError);
            programException.setFilenameAndFlush(resourceLocation.getResourcePath());
            throw programException;
        }
        finally
        {
            IOUtils.closeQuietly(inputStream);
        }

        this.markDirty();
    }

    public void deleteShader()
    {
        ShaderLinkHelper.getStaticShaderLinkHelper().deleteShader(this);
    }

    public void endShader()
    {
        OpenGlHelper.glUseProgram(0);
        currentProgram = -1;
        staticShaderManager = null;
        lastCull = true;

        for (int index = 0; index < this.shaderSamplerLocations.size(); index++)
        {
            if (this.shaderSamplers.get(this.samplerNames.get(index)) != null)
            {
                GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit + index);
                GlStateManager.bindTexture(0);
            }
        }
    }

    public void useShader()
    {
        this.isDirty = false;
        staticShaderManager = this;
        this.blendingMode.apply();

        if (this.program != currentProgram)
        {
            OpenGlHelper.glUseProgram(this.program);
            currentProgram = this.program;
        }

        if (this.useFaceCulling)
        {
            GlStateManager.enableCull();
        }
        else
        {
            GlStateManager.disableCull();
        }

        for (int index = 0; index < this.shaderSamplerLocations.size(); index++)
        {
            if (this.shaderSamplers.get(this.samplerNames.get(index)) != null)
            {
                GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit + index);
                GlStateManager.enableTexture2D();
                Object object = this.shaderSamplers.get(this.samplerNames.get(index));
                int texture = -1;

                if (object instanceof Framebuffer)
                {
                    texture = ((Framebuffer)object).framebufferTexture;
                }
                else if (object instanceof ITextureObject)
                {
                    texture = ((ITextureObject)object).getGlTextureId();
                }
                else if (object instanceof Integer)
                {
                    texture = (Integer)object;
                }

                if (texture != -1)
                {
                    GlStateManager.bindTexture(texture);
                    OpenGlHelper.glUniform1i(OpenGlHelper.glGetUniformLocation(this.program, this.samplerNames.get(index)), index);
                }
            }
        }

        for (ShaderUniform shaderUniform : this.shaderUniforms)
        {
            shaderUniform.upload();
        }
    }

    public void markDirty()
    {
        this.isDirty = true;
    }

    public ShaderUniform getShaderUniform(String name)
    {
        return this.mappedShaderUniforms.containsKey(name) ? this.mappedShaderUniforms.get(name) : null;
    }

    public ShaderUniform getShaderUniformOrDefault(String name)
    {
        return this.mappedShaderUniforms.containsKey(name) ? this.mappedShaderUniforms.get(name) : defaultShaderUniform;
    }

    private void setupUniforms()
    {
        int samplerIndex = 0;

        for (int index = 0; samplerIndex < this.samplerNames.size(); index++)
        {
            String name = this.samplerNames.get(samplerIndex);
            int samplerLocation = OpenGlHelper.glGetUniformLocation(this.program, name);

            if (samplerLocation == -1)
            {
                logger.warn("Shader " + this.programFilename + "could not find sampler named " + name + " in the specified shader program.");
                this.shaderSamplers.remove(name);
                this.samplerNames.remove(index);
                index--;
            }
            else
            {
                this.shaderSamplerLocations.add(samplerLocation);
            }

            samplerIndex++;
        }

        for (ShaderUniform shaderUniform : this.shaderUniforms)
        {
            String shaderName = shaderUniform.getShaderName();
            int uniformLocationIn = OpenGlHelper.glGetUniformLocation(this.program, shaderName);

            if (uniformLocationIn == -1)
            {
                logger.warn("Could not find uniform named " + shaderName + " in the specified" + " shader program.");
            }
            else
            {
                this.shaderUniformLocations.add(uniformLocationIn);
                shaderUniform.setUniformLocation(uniformLocationIn);
                this.mappedShaderUniforms.put(shaderName, shaderUniform);
            }
        }
    }

    private void parseSampler(JsonElement element) throws JsonException
    {
        JsonObject jsonObject = JsonUtils.getJsonObject(element, "sampler");
        String string = JsonUtils.getString(jsonObject, "name");

        if (!JsonUtils.isString(jsonObject, "file"))
        {
            this.shaderSamplers.put(string, null);
            this.samplerNames.add(string);
        }
        else
        {
            this.samplerNames.add(string);
        }
    }

    public void addSamplerTexture(String name, Object samplerTexture)
    {
        if (this.shaderSamplers.containsKey(name))
        {
            this.shaderSamplers.remove(name);
        }

        this.shaderSamplers.put(name, samplerTexture);
        this.markDirty();
    }

    private void parseUniform(JsonElement element) throws JsonException
    {
        JsonObject jsonObject = JsonUtils.getJsonObject(element, "uniform");
        String string = JsonUtils.getString(jsonObject, "name");
        int uniformType = ShaderUniform.parseType(JsonUtils.getString(jsonObject, "type"));
        int count = JsonUtils.getInt(jsonObject, "count");
        float[] floats = new float[Math.max(count, 16)];
        JsonArray jsonArray = JsonUtils.getJsonArray(jsonObject, "values");

        if (jsonArray.size() != count && jsonArray.size() > 1)
        {
            throw new JsonException("Invalid amount of values specified (expected " + count + ", found " + jsonArray.size() + ")");
        }

        int valueIndex = 0;

        for (JsonElement jsonElement : jsonArray)
        {
            try
            {
                floats[valueIndex] = JsonUtils.getFloat(jsonElement, "value");
            }
            catch (Exception exception)
            {
                JsonException jsonException = JsonException.forException(exception);
                jsonException.prependJsonKey("values[" + valueIndex + "]");
                throw jsonException;
            }

            valueIndex++;
        }

        if (count > 1 && jsonArray.size() == 1)
        {
            while (valueIndex < count)
            {
                floats[valueIndex] = floats[0];
                valueIndex++;
            }
        }

        int componentTypeOffset = count > 1 && count <= 4 && uniformType < 8 ? count - 1 : 0;
        ShaderUniform shaderUniform = new ShaderUniform(string, uniformType + componentTypeOffset, count, this);

        if (uniformType <= 3)
        {
            shaderUniform.set((int)floats[0], (int)floats[1], (int)floats[2], (int)floats[3]);
        }
        else if (uniformType <= 7)
        {
            shaderUniform.setSafe(floats[0], floats[1], floats[2], floats[3]);
        }
        else
        {
            shaderUniform.set(floats);
        }

        this.shaderUniforms.add(shaderUniform);
    }

    public ShaderLoader getVertexShaderLoader()
    {
        return this.vertexShaderLoader;
    }

    public ShaderLoader getFragmentShaderLoader()
    {
        return this.fragmentShaderLoader;
    }

    public int getProgram()
    {
        return this.program;
    }
}
