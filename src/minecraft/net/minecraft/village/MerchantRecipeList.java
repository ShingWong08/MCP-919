package net.minecraft.village;

import java.io.IOException;
import java.util.ArrayList;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.network.PacketBuffer;

public class MerchantRecipeList extends ArrayList<MerchantRecipe>
{
    public MerchantRecipeList()
    {
    }

    public MerchantRecipeList(NBTTagCompound compound)
    {
        this.readRecipiesFromTags(compound);
    }

    public MerchantRecipe canRecipeBeUsed(ItemStack stack0, ItemStack stack1, int index)
    {
        if (index > 0 && index < this.size())
        {
            MerchantRecipe merchantRecipe = this.get(index);
            return !this.areItemStacksExactlyEqual(stack0, merchantRecipe.getItemToBuy())
                   || (stack1 != null || merchantRecipe.hasSecondItemToBuy())
                   && (!merchantRecipe.hasSecondItemToBuy() || !this.areItemStacksExactlyEqual(stack1, merchantRecipe.getSecondItemToBuy()))
                   || stack0.stackSize < merchantRecipe.getItemToBuy().stackSize
                   || merchantRecipe.hasSecondItemToBuy() && stack1.stackSize < merchantRecipe.getSecondItemToBuy().stackSize
                   ? null
                   : merchantRecipe;
        }

        for (int recipeIndex = 0; recipeIndex < this.size(); recipeIndex++)
        {
            MerchantRecipe candidateRecipe = this.get(recipeIndex);

            if (this.areItemStacksExactlyEqual(stack0, candidateRecipe.getItemToBuy())
                    && stack0.stackSize >= candidateRecipe.getItemToBuy().stackSize
                    && (
                        !candidateRecipe.hasSecondItemToBuy() && stack1 == null
                        || candidateRecipe.hasSecondItemToBuy()
                        && this.areItemStacksExactlyEqual(stack1, candidateRecipe.getSecondItemToBuy())
                        && stack1.stackSize >= candidateRecipe.getSecondItemToBuy().stackSize
                    ))
            {
                return candidateRecipe;
            }
        }

        return null;
    }

    private boolean areItemStacksExactlyEqual(ItemStack stack1, ItemStack stack2)
    {
        return ItemStack.areItemsEqual(stack1, stack2)
               && (!stack2.hasTagCompound() || stack1.hasTagCompound() && NBTUtil.areNBTEquals(stack2.getTagCompound(), stack1.getTagCompound(), false));
    }

    public void writeToBuf(PacketBuffer buffer)
    {
        buffer.writeByte((byte)(this.size() & 0xFF));

        for (int index = 0; index < this.size(); index++)
        {
            MerchantRecipe merchantRecipe = this.get(index);
            buffer.writeItemStackToBuffer(merchantRecipe.getItemToBuy());
            buffer.writeItemStackToBuffer(merchantRecipe.getItemToSell());
            ItemStack secondItemToBuy = merchantRecipe.getSecondItemToBuy();
            buffer.writeBoolean(secondItemToBuy != null);

            if (secondItemToBuy != null)
            {
                buffer.writeItemStackToBuffer(secondItemToBuy);
            }

            buffer.writeBoolean(merchantRecipe.isRecipeDisabled());
            buffer.writeInt(merchantRecipe.getToolUses());
            buffer.writeInt(merchantRecipe.getMaxTradeUses());
        }
    }

    public static MerchantRecipeList readFromBuf(PacketBuffer buffer) throws IOException
    {
        MerchantRecipeList merchantRecipeList = new MerchantRecipeList();
        int recipeCount = buffer.readByte() & 255;

        for (int index = 0; index < recipeCount; index++)
        {
            ItemStack itemStack = buffer.readItemStackFromBuffer();
            ItemStack itemToSell = buffer.readItemStackFromBuffer();
            ItemStack secondItemToBuy = null;

            if (buffer.readBoolean())
            {
                secondItemToBuy = buffer.readItemStackFromBuffer();
            }

            boolean isDisabled = buffer.readBoolean();
            int toolUsesIn = buffer.readInt();
            int maxTradeUsesIn = buffer.readInt();
            MerchantRecipe merchantRecipe = new MerchantRecipe(itemStack, secondItemToBuy, itemToSell, toolUsesIn, maxTradeUsesIn);

            if (isDisabled)
            {
                merchantRecipe.compensateToolUses();
            }

            merchantRecipeList.add(merchantRecipe);
        }

        return merchantRecipeList;
    }

    public void readRecipiesFromTags(NBTTagCompound compound)
    {
        NBTTagList tagList = compound.getTagList("Recipes", 10);

        for (int index = 0; index < tagList.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
            this.add(new MerchantRecipe(compoundTagAt));
        }
    }

    public NBTTagCompound getRecipiesAsTags()
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        NBTTagList nbtTagList = new NBTTagList();

        for (int index = 0; index < this.size(); index++)
        {
            MerchantRecipe merchantRecipe = this.get(index);
            nbtTagList.appendTag(merchantRecipe.writeToTags());
        }

        nbtTagCompound.setTag("Recipes", nbtTagList);
        return nbtTagCompound;
    }
}
