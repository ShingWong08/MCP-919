package net.minecraft.util;

import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;

public class ChatComponentScore extends ChatComponentStyle
{
    private final String name;
    private final String objective;
    private String value = "";

    public ChatComponentScore(String nameIn, String objectiveIn)
    {
        this.name = nameIn;
        this.objective = objectiveIn;
    }

    public String getName()
    {
        return this.name;
    }

    public String getObjective()
    {
        return this.objective;
    }

    public void setValue(String valueIn)
    {
        this.value = valueIn;
    }

    @Override
    public String getUnformattedTextForChat()
    {
        MinecraftServer server = MinecraftServer.getServer();

        if (server != null && server.isAnvilFileSet() && StringUtils.isNullOrEmpty(this.value))
        {
            Scoreboard scoreboard = server.worldServerForDimension(0).getScoreboard();
            ScoreObjective objective = scoreboard.getObjective(this.objective);

            if (scoreboard.entityHasObjective(this.name, objective))
            {
                Score value = scoreboard.getValueFromObjective(this.name, objective);
                this.setValue(String.format("%d", value.getScorePoints()));
            }
            else
            {
                this.value = "";
            }
        }

        return this.value;
    }

    public ChatComponentScore createCopy()
    {
        ChatComponentScore chatComponentScore = new ChatComponentScore(this.name, this.objective);
        chatComponentScore.setValue(this.value);
        chatComponentScore.setChatStyle(this.getChatStyle().createShallowCopy());

        for (IChatComponent chatComponent : this.getSiblings())
        {
            chatComponentScore.appendSibling(chatComponent.createCopy());
        }

        return chatComponentScore;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }

        if (!(p_equals_1_ instanceof ChatComponentScore))
        {
            return false;
        }

        ChatComponentScore chatComponentScore = (ChatComponentScore)p_equals_1_;
        return this.name.equals(chatComponentScore.name)
               && this.objective.equals(chatComponentScore.objective)
               && super.equals(p_equals_1_);
    }

    @Override
    public String toString()
    {
        return "ScoreComponent{name='"
               + this.name
               + '\''
               + "objective='"
               + this.objective
               + '\''
               + ", siblings="
               + this.siblings
               + ", style="
               + this.getChatStyle()
               + '}';
    }
}
