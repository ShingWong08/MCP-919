package net.minecraft.client.shader;

import com.google.common.collect.Maps;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.util.JsonException;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.lang3.StringUtils;

public class ShaderLoader
{
    private final ShaderLoader.ShaderType shaderType;
    private final String shaderFilename;
    private int shader;
    private int shaderAttachCount = 0;

    private ShaderLoader(ShaderLoader.ShaderType type, int shaderId, String filename)
    {
        this.shaderType = type;
        this.shader = shaderId;
        this.shaderFilename = filename;
    }

    public void attachShader(ShaderManager manager)
    {
        this.shaderAttachCount++;
        OpenGlHelper.glAttachShader(manager.getProgram(), this.shader);
    }

    public void deleteShader(ShaderManager manager)
    {
        this.shaderAttachCount--;

        if (this.shaderAttachCount <= 0)
        {
            OpenGlHelper.glDeleteShader(this.shader);
            this.shaderType.getLoadedShaders().remove(this.shaderFilename);
        }
    }

    public String getShaderFilename()
    {
        return this.shaderFilename;
    }

    public static ShaderLoader loadShader(IResourceManager resourceManager, ShaderLoader.ShaderType type, String filename) throws IOException
    {
        ShaderLoader shaderLoader = type.getLoadedShaders().get(filename);

        if (shaderLoader == null)
        {
            ResourceLocation resourceLocation = new ResourceLocation("shaders/program/" + filename + type.getShaderExtension());
            String source;

            try (InputStream inputStream = resourceManager.getResource(resourceLocation).getInputStream())
            {
                source = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }

            int shaderIn = OpenGlHelper.glCreateShader(type.getShaderMode());
            OpenGlHelper.glShaderSource(shaderIn, source);
            OpenGlHelper.glCompileShader(shaderIn);

            if (OpenGlHelper.glGetShaderi(shaderIn, OpenGlHelper.GL_COMPILE_STATUS) == 0)
            {
                String string = StringUtils.trim(OpenGlHelper.glGetShaderInfoLog(shaderIn, 32768));
                JsonException jsonException = new JsonException("Couldn't compile " + type.getShaderName() + " program: " + string);
                jsonException.setFilenameAndFlush(resourceLocation.getResourcePath());
                throw jsonException;
            }

            shaderLoader = new ShaderLoader(type, shaderIn, filename);
            type.getLoadedShaders().put(filename, shaderLoader);
        }

        return shaderLoader;
    }

    public enum ShaderType
    {
        VERTEX("vertex", ".vsh", OpenGlHelper.GL_VERTEX_SHADER),
        FRAGMENT("fragment", ".fsh", OpenGlHelper.GL_FRAGMENT_SHADER);

        private final String shaderName;
        private final String shaderExtension;
        private final int shaderMode;
        private final Map<String, ShaderLoader> loadedShaders = Maps.newHashMap();

        ShaderType(String shaderNameIn, String shaderExtensionIn, int shaderModeIn)
        {
            this.shaderName = shaderNameIn;
            this.shaderExtension = shaderExtensionIn;
            this.shaderMode = shaderModeIn;
        }

        public String getShaderName()
        {
            return this.shaderName;
        }

        protected String getShaderExtension()
        {
            return this.shaderExtension;
        }

        protected int getShaderMode()
        {
            return this.shaderMode;
        }

        protected Map<String, ShaderLoader> getLoadedShaders()
        {
            return this.loadedShaders;
        }
    }
}
