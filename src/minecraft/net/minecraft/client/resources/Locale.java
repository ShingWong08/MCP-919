package net.minecraft.client.resources;

import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Maps;
import java.io.IOException;
import java.io.InputStream;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.Charsets;
import org.apache.commons.io.IOUtils;

public class Locale
{
    private static final Splitter splitter = Splitter.on('=').limit(2);
    private static final Pattern pattern = Pattern.compile("%(\\d+\\$)?[\\d\\.]*[df]");
    Map<String, String> properties = Maps.newHashMap();
    private boolean unicode;

    public synchronized void loadLocaleDataFiles(IResourceManager resourceManager, List<String> languageList)
    {
        this.properties.clear();

        for (String string : languageList)
        {
            String resourcePathIn = String.format("lang/%s.lang", string);

            for (String resourceDomainIn : resourceManager.getResourceDomains())
            {
                try
                {
                    this.loadLocaleData(resourceManager.getAllResources(new ResourceLocation(resourceDomainIn, resourcePathIn)));
                }
                catch (IOException ioException)
                {
                }
            }
        }

        this.checkUnicode();
    }

    public boolean isUnicode()
    {
        return this.unicode;
    }

    private void checkUnicode()
    {
        this.unicode = false;
        int unicodeCharCount = 0;
        int totalCharCount = 0;

        for (String string : this.properties.values())
        {
            int stringLength = string.length();
            totalCharCount += stringLength;

            for (int index = 0; index < stringLength; index++)
            {
                if (string.charAt(index) >= 256)
                {
                    unicodeCharCount++;
                }
            }
        }

        float unicodeRatio = (float)unicodeCharCount / totalCharCount;
        this.unicode = unicodeRatio > 0.1;
    }

    private void loadLocaleData(List<IResource> resourcesList) throws IOException
    {
        for (IResource resource : resourcesList)
        {
            InputStream inputStream = resource.getInputStream();

            try
            {
                this.loadLocaleData(inputStream);
            }
            finally
            {
                IOUtils.closeQuietly(inputStream);
            }
        }
    }

    private void loadLocaleData(InputStream inputStreamIn) throws IOException
    {
        for (String string : IOUtils.readLines(inputStreamIn, Charsets.UTF_8))
        {
            if (!string.isEmpty() && string.charAt(0) != '#')
            {
                String[] strings = Iterables.toArray(splitter.split(string), String.class);

                if (strings != null && strings.length == 2)
                {
                    String translationKey = strings[0];
                    String translation = pattern.matcher(strings[1]).replaceAll("%$1s");
                    this.properties.put(translationKey, translation);
                }
            }
        }
    }

    private String translateKeyPrivate(String translateKey)
    {
        String string = this.properties.get(translateKey);
        return string == null ? translateKey : string;
    }

    public String formatMessage(String translateKey, Object[] parameters)
    {
        String string = this.translateKeyPrivate(translateKey);

        try
        {
            return String.format(string, parameters);
        }
        catch (IllegalFormatException illegalFormatException)
        {
            return "Format error: " + string;
        }
    }
}
