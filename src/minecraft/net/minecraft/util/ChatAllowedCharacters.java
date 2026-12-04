package net.minecraft.util;

public class ChatAllowedCharacters
{
    public static final char[] allowedCharactersArray = new char[] {'/', '\n', '\r', '\t', '\u0000', '\f', '`', '?', '*', '\\', '<', '>', '|', '"', ':'};

    public static boolean isAllowedCharacter(char character)
    {
        return character != 167 && character >= ' ' && character != 127;
    }

    public static String filterAllowedCharacters(String input)
    {
        StringBuilder stringBuilder = new StringBuilder();

        for (char character : input.toCharArray())
        {
            if (isAllowedCharacter(character))
            {
                stringBuilder.append(character);
            }
        }

        return stringBuilder.toString();
    }
}
