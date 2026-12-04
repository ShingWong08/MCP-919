package net.minecraft.nbt;

import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import java.util.Stack;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class JsonToNBT
{
    private static final Logger logger = LogManager.getLogger();

    /**
     * Regex matching a bracketed list of integers, which is parsed as an int array instead of a tag list.
     */
    private static final Pattern INT_ARRAY_PATTERN = Pattern.compile("\\[[-+\\d|,\\s]+\\]");

    public static NBTTagCompound getTagFromJson(String jsonString) throws NBTException
    {
        jsonString = jsonString.trim();

        if (!jsonString.startsWith("{"))
        {
            throw new NBTException("Invalid tag encountered, expected '{' as first char.");
        }
        else if (countTopLevelTags(jsonString) != 1)
        {
            throw new NBTException("Encountered multiple top tags, only one expected");
        }
        else
        {
            return (NBTTagCompound)parseTag("tag", jsonString).parse();
        }
    }

    /**
     * Checks that quotes and brackets are balanced and returns how many top-level tags the string contains.
     */
    static int countTopLevelTags(String string) throws NBTException
    {
        int topLevelTagCount = 0;
        boolean inQuotes = false;
        Stack<Character> stack = new Stack<>();

        for (int index = 0; index < string.length(); index++)
        {
            char currentChar = string.charAt(index);

            if (currentChar == '"')
            {
                if (isCharEscaped(string, index))
                {
                    if (!inQuotes)
                    {
                        throw new NBTException("Illegal use of \\\": " + string);
                    }
                }
                else
                {
                    inQuotes = !inQuotes;
                }
            }
            else if (!inQuotes)
            {
                if (currentChar != '{' && currentChar != '[')
                {
                    if (currentChar == '}' && (stack.isEmpty() || stack.pop() != '{'))
                    {
                        throw new NBTException("Unbalanced curly brackets {}: " + string);
                    }

                    if (currentChar == ']' && (stack.isEmpty() || stack.pop() != '['))
                    {
                        throw new NBTException("Unbalanced square brackets []: " + string);
                    }
                }
                else
                {
                    if (stack.isEmpty())
                    {
                        topLevelTagCount++;
                    }

                    stack.push(currentChar);
                }
            }
        }

        if (inQuotes)
        {
            throw new NBTException("Unbalanced quotation: " + string);
        }

        if (!stack.isEmpty())
        {
            throw new NBTException("Unbalanced brackets: " + string);
        }

        if (topLevelTagCount == 0 && !string.isEmpty())
        {
            topLevelTagCount = 1;
        }

        return topLevelTagCount;
    }

    /**
     * Parses a tag node from a two-element array holding its name and value text.
     */
    static JsonToNBT.Any parseTagFromPair(String... strings) throws NBTException
    {
        return parseTag(strings[0], strings[1]);
    }

    /**
     * Parses a JSON-like string into a compound, list or primitive tag node with the given name.
     */
    static JsonToNBT.Any parseTag(String json, String string) throws NBTException
    {
        string = string.trim();

        if (string.startsWith("{"))
        {
            string = string.substring(1, string.length() - 1);
            JsonToNBT.Compound jsontonbt$compound = new JsonToNBT.Compound(json);

            while (string.length() > 0)
            {
                String compoundEntry = getNextEntry(string, true);

                if (compoundEntry.length() > 0)
                {
                    boolean entryInList = false;
                    jsontonbt$compound.childEntries.add(parseEntry(compoundEntry, entryInList));
                }

                if (string.length() < compoundEntry.length() + 1)
                {
                    break;
                }

                char compoundDelimiter = string.charAt(compoundEntry.length());

                if (compoundDelimiter != ',' && compoundDelimiter != '{' && compoundDelimiter != '}' && compoundDelimiter != '[' && compoundDelimiter != ']')
                {
                    throw new NBTException("Unexpected token '" + compoundDelimiter + "' at: " + string.substring(compoundEntry.length()));
                }

                string = string.substring(compoundEntry.length() + 1);
            }

            return jsontonbt$compound;
        }
        else if (string.startsWith("[") && !INT_ARRAY_PATTERN.matcher(string).matches())
        {
            string = string.substring(1, string.length() - 1);
            JsonToNBT.List jsontonbt$list = new JsonToNBT.List(json);

            while (string.length() > 0)
            {
                String listElement = getNextEntry(string, false);

                if (listElement.length() > 0)
                {
                    boolean elementInList = true;
                    jsontonbt$list.childElements.add(parseEntry(listElement, elementInList));
                }

                if (string.length() < listElement.length() + 1)
                {
                    break;
                }

                char listDelimiter = string.charAt(listElement.length());

                if (listDelimiter != ',' && listDelimiter != '{' && listDelimiter != '}' && listDelimiter != '[' && listDelimiter != ']')
                {
                    throw new NBTException("Unexpected token '" + listDelimiter + "' at: " + string.substring(listElement.length()));
                }

                string = string.substring(listElement.length() + 1);
            }

            return jsontonbt$list;
        }
        else
        {
            return new JsonToNBT.Primitive(json, string);
        }
    }

    /**
     * Splits an entry into its name and value and parses it into a tag node.
     */
    private static JsonToNBT.Any parseEntry(String string, boolean isListElement) throws NBTException
    {
        String entryName = getEntryName(string, isListElement);
        String entryValue = getEntryValue(string, isListElement);
        return parseTagFromPair(entryName, entryValue);
    }

    /**
     * Returns the next complete entry at the start of the string after checking its name/value separator.
     */
    private static String getNextEntry(String string, boolean isCompoundEntry) throws NBTException
    {
        int colonIndex = findUnquotedCharIndex(string, ':');
        int commaIndex = findUnquotedCharIndex(string, ',');

        if (isCompoundEntry)
        {
            if (colonIndex == -1)
            {
                throw new NBTException("Unable to locate name/value separator for string: " + string);
            }

            if (commaIndex != -1 && commaIndex < colonIndex)
            {
                throw new NBTException("Name error at: " + string);
            }
        }
        else if (colonIndex == -1 || colonIndex > commaIndex)
        {
            colonIndex = -1;
        }

        return extractEntry(string, colonIndex);
    }

    /**
     * Returns the start of the string up to the end of the value that begins after the given separator index.
     */
    private static String extractEntry(String string, int separatorIndex) throws NBTException
    {
        Stack<Character> stack = new Stack<>();
        int charIndex = separatorIndex + 1;
        boolean inQuotes = false;
        boolean isQuotedValue = false;
        boolean seenNonWhitespace = false;
        int closingQuoteIndex = 0;

        while (charIndex < string.length())
        {
            char currentChar = string.charAt(charIndex);

            if (currentChar == '"')
            {
                if (isCharEscaped(string, charIndex))
                {
                    if (!inQuotes)
                    {
                        throw new NBTException("Illegal use of \\\": " + string);
                    }
                }
                else
                {
                    inQuotes = !inQuotes;

                    if (inQuotes && !seenNonWhitespace)
                    {
                        isQuotedValue = true;
                    }

                    if (!inQuotes)
                    {
                        closingQuoteIndex = charIndex;
                    }
                }
            }
            else if (!inQuotes)
            {
                if (currentChar != '{' && currentChar != '[')
                {
                    if (currentChar == '}' && (stack.isEmpty() || stack.pop() != '{'))
                    {
                        throw new NBTException("Unbalanced curly brackets {}: " + string);
                    }

                    if (currentChar == ']' && (stack.isEmpty() || stack.pop() != '['))
                    {
                        throw new NBTException("Unbalanced square brackets []: " + string);
                    }

                    if (currentChar == ',' && stack.isEmpty())
                    {
                        return string.substring(0, charIndex);
                    }
                }
                else
                {
                    stack.push(currentChar);
                }
            }

            if (!Character.isWhitespace(currentChar))
            {
                if (!inQuotes && isQuotedValue && closingQuoteIndex != charIndex)
                {
                    return string.substring(0, closingQuoteIndex + 1);
                }

                seenNonWhitespace = true;
            }

            charIndex++;
        }

        return string.substring(0, charIndex);
    }

    /**
     * Returns the name part of a name:value entry, or an empty string for an unnamed list element.
     */
    private static String getEntryName(String string, boolean isListElement) throws NBTException
    {
        if (isListElement)
        {
            string = string.trim();

            if (string.startsWith("{") || string.startsWith("["))
            {
                return "";
            }
        }

        int separatorIndex = findUnquotedCharIndex(string, ':');

        if (separatorIndex != -1)
        {
            return string.substring(0, separatorIndex).trim();
        }
        else if (isListElement)
        {
            return "";
        }
        else
        {
            throw new NBTException("Unable to locate name/value separator for string: " + string);
        }
    }

    /**
     * Returns the value part of a name:value entry, or the whole string for an unnamed list element.
     */
    private static String getEntryValue(String string, boolean isListElement) throws NBTException
    {
        if (isListElement)
        {
            string = string.trim();

            if (string.startsWith("{") || string.startsWith("["))
            {
                return string;
            }
        }

        int separatorIndex = findUnquotedCharIndex(string, ':');

        if (separatorIndex != -1)
        {
            return string.substring(separatorIndex + 1).trim();
        }
        else if (isListElement)
        {
            return string;
        }
        else
        {
            throw new NBTException("Unable to locate name/value separator for string: " + string);
        }
    }

    /**
     * Returns the index of the given character outside quotes and before any opening bracket, or -1 if not found.
     */
    private static int findUnquotedCharIndex(String string, char targetChar)
    {
        int charIndex = 0;
        boolean outsideQuotes = true;

        while (charIndex < string.length())
        {
            char currentChar = string.charAt(charIndex);

            if (currentChar == '"')
            {
                if (!isCharEscaped(string, charIndex))
                {
                    outsideQuotes = !outsideQuotes;
                }
            }
            else if (outsideQuotes)
            {
                if (currentChar == targetChar)
                {
                    return charIndex;
                }

                if (currentChar == '{' || currentChar == '[')
                {
                    return -1;
                }
            }

            charIndex++;
        }

        return -1;
    }

    /**
     * Returns whether the character at the given index is escaped by an unescaped backslash.
     */
    private static boolean isCharEscaped(String string, int charIndex)
    {
        return charIndex > 0 && string.charAt(charIndex - 1) == '\\' && !isCharEscaped(string, charIndex - 1);
    }

    abstract static class Any
    {
        protected String json;

        public abstract NBTBase parse() throws NBTException;
    }

    static class Compound extends JsonToNBT.Any
    {
        protected java.util.List<JsonToNBT.Any> childEntries = Lists.newArrayList();

        public Compound(String json)
        {
            this.json = json;
        }

        @Override
        public NBTBase parse() throws NBTException
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();

            for (JsonToNBT.Any jsontonbt$any : this.childEntries)
            {
                nbtTagCompound.setTag(jsontonbt$any.json, jsontonbt$any.parse());
            }

            return nbtTagCompound;
        }
    }

    static class List extends JsonToNBT.Any
    {
        protected java.util.List<JsonToNBT.Any> childElements = Lists.newArrayList();

        public List(String json)
        {
            this.json = json;
        }

        @Override
        public NBTBase parse() throws NBTException
        {
            NBTTagList nbtTagList = new NBTTagList();

            for (JsonToNBT.Any jsontonbt$any : this.childElements)
            {
                nbtTagList.appendTag(jsontonbt$any.parse());
            }

            return nbtTagList;
        }
    }

    static class Primitive extends JsonToNBT.Any
    {
        private static final Pattern DOUBLE = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+[d|D]");
        private static final Pattern FLOAT = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+[f|F]");
        private static final Pattern BYTE = Pattern.compile("[-+]?[0-9]+[b|B]");
        private static final Pattern LONG = Pattern.compile("[-+]?[0-9]+[l|L]");
        private static final Pattern SHORT = Pattern.compile("[-+]?[0-9]+[s|S]");
        private static final Pattern INTEGER = Pattern.compile("[-+]?[0-9]+");
        private static final Pattern DOUBLE_UNTYPED = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+");
        private static final Splitter SPLITTER = Splitter.on(',').omitEmptyStrings();
        protected String jsonValue;

        public Primitive(String json, String jsonValue)
        {
            this.json = json;
            this.jsonValue = jsonValue;
        }

        @Override
        public NBTBase parse() throws NBTException
        {
            try
            {
                if (DOUBLE.matcher(this.jsonValue).matches())
                {
                    return new NBTTagDouble(Double.parseDouble(this.jsonValue.substring(0, this.jsonValue.length() - 1)));
                }

                if (FLOAT.matcher(this.jsonValue).matches())
                {
                    return new NBTTagFloat(Float.parseFloat(this.jsonValue.substring(0, this.jsonValue.length() - 1)));
                }

                if (BYTE.matcher(this.jsonValue).matches())
                {
                    return new NBTTagByte(Byte.parseByte(this.jsonValue.substring(0, this.jsonValue.length() - 1)));
                }

                if (LONG.matcher(this.jsonValue).matches())
                {
                    return new NBTTagLong(Long.parseLong(this.jsonValue.substring(0, this.jsonValue.length() - 1)));
                }

                if (SHORT.matcher(this.jsonValue).matches())
                {
                    return new NBTTagShort(Short.parseShort(this.jsonValue.substring(0, this.jsonValue.length() - 1)));
                }

                if (INTEGER.matcher(this.jsonValue).matches())
                {
                    return new NBTTagInt(Integer.parseInt(this.jsonValue));
                }

                if (DOUBLE_UNTYPED.matcher(this.jsonValue).matches())
                {
                    return new NBTTagDouble(Double.parseDouble(this.jsonValue));
                }

                if (this.jsonValue.equalsIgnoreCase("true") || this.jsonValue.equalsIgnoreCase("false"))
                {
                    return new NBTTagByte((byte)(Boolean.parseBoolean(this.jsonValue) ? 1 : 0));
                }
            }
            catch (NumberFormatException numberFormatException)
            {
                this.jsonValue = this.jsonValue.replaceAll("\\\\\"", "\"");
                return new NBTTagString(this.jsonValue);
            }

            if (this.jsonValue.startsWith("[") && this.jsonValue.endsWith("]"))
            {
                String string = this.jsonValue.substring(1, this.jsonValue.length() - 1);
                String[] strings = Iterables.toArray(SPLITTER.split(string), String.class);

                try
                {
                    int[] ints = new int[strings.length];

                    for (int index = 0; index < strings.length; index++)
                    {
                        ints[index] = Integer.parseInt(strings[index].trim());
                    }

                    return new NBTTagIntArray(ints);
                }
                catch (NumberFormatException intParseException)
                {
                    return new NBTTagString(this.jsonValue);
                }
            }
            else
            {
                if (this.jsonValue.startsWith("\"") && this.jsonValue.endsWith("\""))
                {
                    this.jsonValue = this.jsonValue.substring(1, this.jsonValue.length() - 1);
                }

                this.jsonValue = this.jsonValue.replaceAll("\\\\\"", "\"");
                StringBuilder stringBuilder = new StringBuilder();

                for (int charIndex = 0; charIndex < this.jsonValue.length(); charIndex++)
                {
                    if (charIndex < this.jsonValue.length() - 1 && this.jsonValue.charAt(charIndex) == '\\' && this.jsonValue.charAt(charIndex + 1) == '\\')
                    {
                        stringBuilder.append('\\');
                        charIndex++;
                    }
                    else
                    {
                        stringBuilder.append(this.jsonValue.charAt(charIndex));
                    }
                }

                return new NBTTagString(stringBuilder.toString());
            }
        }
    }
}
