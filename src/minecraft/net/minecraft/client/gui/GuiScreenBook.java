package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import com.google.gson.JsonParseException;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.init.Items;
import net.minecraft.item.ItemEditableBook;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.client.platform.Keyboard;

public class GuiScreenBook extends GuiScreen
{
    private static final Logger logger = LogManager.getLogger();
    private static final ResourceLocation bookGuiTextures = new ResourceLocation("textures/gui/book.png");
    private final EntityPlayer editingPlayer;
    private final ItemStack bookObj;
    private final boolean bookIsUnsigned;
    private boolean bookIsModified;
    private boolean bookGettingSigned;
    private int updateCount;
    private int bookImageWidth = 192;
    private int bookImageHeight = 192;
    private int bookTotalPages = 1;
    private int currPage;
    private NBTTagList bookPages;
    private String bookTitle = "";
    private List<IChatComponent> cachedComponents;
    private int cachedPage = -1;
    private GuiScreenBook.NextPageButton buttonNextPage;
    private GuiScreenBook.NextPageButton buttonPreviousPage;
    private GuiButton buttonDone;
    private GuiButton buttonSign;
    private GuiButton buttonFinalize;
    private GuiButton buttonCancel;

    public GuiScreenBook(EntityPlayer player, ItemStack book, boolean isUnsigned)
    {
        this.editingPlayer = player;
        this.bookObj = book;
        this.bookIsUnsigned = isUnsigned;

        if (book.hasTagCompound())
        {
            NBTTagCompound tagCompound = book.getTagCompound();
            this.bookPages = tagCompound.getTagList("pages", 8);

            if (this.bookPages != null)
            {
                this.bookPages = (NBTTagList)this.bookPages.copy();
                this.bookTotalPages = this.bookPages.tagCount();

                if (this.bookTotalPages < 1)
                {
                    this.bookTotalPages = 1;
                }
            }
        }

        if (this.bookPages == null && isUnsigned)
        {
            this.bookPages = new NBTTagList();
            this.bookPages.appendTag(new NBTTagString(""));
            this.bookTotalPages = 1;
        }
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();
        this.updateCount++;
    }

    @Override
    public void initGui()
    {
        this.buttonList.clear();
        Keyboard.enableRepeatEvents(true);

        if (this.bookIsUnsigned)
        {
            this.buttonList
            .add(this.buttonSign = new GuiButton(3, this.width / 2 - 100, 4 + this.bookImageHeight, 98, 20, I18n.format("book.signButton")));
            this.buttonList
            .add(this.buttonDone = new GuiButton(0, this.width / 2 + 2, 4 + this.bookImageHeight, 98, 20, I18n.format("gui.done")));
            this.buttonList
            .add(
                this.buttonFinalize = new GuiButton(5, this.width / 2 - 100, 4 + this.bookImageHeight, 98, 20, I18n.format("book.finalizeButton"))
            );
            this.buttonList
            .add(this.buttonCancel = new GuiButton(4, this.width / 2 + 2, 4 + this.bookImageHeight, 98, 20, I18n.format("gui.cancel")));
        }
        else
        {
            this.buttonList
            .add(this.buttonDone = new GuiButton(0, this.width / 2 - 100, 4 + this.bookImageHeight, 200, 20, I18n.format("gui.done")));
        }

        int bookLeft = (this.width - this.bookImageWidth) / 2;
        int bookTop = 2;
        this.buttonList.add(this.buttonNextPage = new GuiScreenBook.NextPageButton(1, bookLeft + 120, bookTop + 154, true));
        this.buttonList.add(this.buttonPreviousPage = new GuiScreenBook.NextPageButton(2, bookLeft + 38, bookTop + 154, false));
        this.updateButtons();
    }

    @Override
    public void onGuiClosed()
    {
        Keyboard.enableRepeatEvents(false);
    }

    private void updateButtons()
    {
        this.buttonNextPage.visible = !this.bookGettingSigned && (this.currPage < this.bookTotalPages - 1 || this.bookIsUnsigned);
        this.buttonPreviousPage.visible = !this.bookGettingSigned && this.currPage > 0;
        this.buttonDone.visible = !this.bookIsUnsigned || !this.bookGettingSigned;

        if (this.bookIsUnsigned)
        {
            this.buttonSign.visible = !this.bookGettingSigned;
            this.buttonCancel.visible = this.bookGettingSigned;
            this.buttonFinalize.visible = this.bookGettingSigned;
            this.buttonFinalize.enabled = this.bookTitle.trim().length() > 0;
        }
    }

    private void sendBookToServer(boolean publish) throws IOException
    {
        if (this.bookIsUnsigned && this.bookIsModified)
        {
            if (this.bookPages != null)
            {
                while (this.bookPages.tagCount() > 1)
                {
                    String stringTagAt = this.bookPages.getStringTagAt(this.bookPages.tagCount() - 1);

                    if (stringTagAt.length() != 0)
                    {
                        break;
                    }

                    this.bookPages.removeTag(this.bookPages.tagCount() - 1);
                }

                if (this.bookObj.hasTagCompound())
                {
                    NBTTagCompound tagCompound = this.bookObj.getTagCompound();
                    tagCompound.setTag("pages", this.bookPages);
                }
                else
                {
                    this.bookObj.setTagInfo("pages", this.bookPages);
                }

                String channelIn = "MC|BEdit";

                if (publish)
                {
                    channelIn = "MC|BSign";
                    this.bookObj.setTagInfo("author", new NBTTagString(this.editingPlayer.getName()));
                    this.bookObj.setTagInfo("title", new NBTTagString(this.bookTitle.trim()));

                    for (int index = 0; index < this.bookPages.tagCount(); index++)
                    {
                        String pageText = this.bookPages.getStringTagAt(index);
                        IChatComponent chatComponent = new ChatComponentText(pageText);
                        pageText = IChatComponent.Serializer.componentToJson(chatComponent);
                        this.bookPages.set(index, new NBTTagString(pageText));
                    }

                    this.bookObj.setItem(Items.written_book);
                }

                PacketBuffer packetBuffer = new PacketBuffer(Unpooled.buffer());
                packetBuffer.writeItemStackToBuffer(this.bookObj);
                this.mc.getNetHandler().addToSendQueue(new C17PacketCustomPayload(channelIn, packetBuffer));
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.enabled)
        {
            if (button.id == 0)
            {
                this.mc.displayGuiScreen(null);
                this.sendBookToServer(false);
            }
            else if (button.id == 3 && this.bookIsUnsigned)
            {
                this.bookGettingSigned = true;
            }
            else if (button.id == 1)
            {
                if (this.currPage < this.bookTotalPages - 1)
                {
                    this.currPage++;
                }
                else if (this.bookIsUnsigned)
                {
                    this.addNewPage();

                    if (this.currPage < this.bookTotalPages - 1)
                    {
                        this.currPage++;
                    }
                }
            }
            else if (button.id == 2)
            {
                if (this.currPage > 0)
                {
                    this.currPage--;
                }
            }
            else if (button.id == 5 && this.bookGettingSigned)
            {
                this.sendBookToServer(true);
                this.mc.displayGuiScreen(null);
            }
            else if (button.id == 4 && this.bookGettingSigned)
            {
                this.bookGettingSigned = false;
            }

            this.updateButtons();
        }
    }

    private void addNewPage()
    {
        if (this.bookPages != null && this.bookPages.tagCount() < 50)
        {
            this.bookPages.appendTag(new NBTTagString(""));
            this.bookTotalPages++;
            this.bookIsModified = true;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        super.keyTyped(typedChar, keyCode);

        if (this.bookIsUnsigned)
        {
            if (this.bookGettingSigned)
            {
                this.keyTypedInTitle(typedChar, keyCode);
            }
            else
            {
                this.keyTypedInBook(typedChar, keyCode);
            }
        }
    }

    private void keyTypedInBook(char typedChar, int keyCode)
    {
        if (GuiScreen.isKeyComboCtrlV(keyCode))
        {
            this.pageInsertIntoCurrent(GuiScreen.getClipboardString());
        }
        else
        {
            switch (keyCode)
            {
                case 14:
                    String string = this.pageGetCurrent();

                    if (string.length() > 0)
                    {
                        this.pageSetCurrent(string.substring(0, string.length() - 1));
                    }

                    return;

                case 28:
                case 156:
                    this.pageInsertIntoCurrent("\n");
                    return;

                default:
                    if (ChatAllowedCharacters.isAllowedCharacter(typedChar))
                    {
                        this.pageInsertIntoCurrent(Character.toString(typedChar));
                    }
            }
        }
    }

    private void keyTypedInTitle(char typedChar, int keyCode) throws IOException
    {
        switch (keyCode)
        {
            case 14:
                if (!this.bookTitle.isEmpty())
                {
                    this.bookTitle = this.bookTitle.substring(0, this.bookTitle.length() - 1);
                    this.updateButtons();
                }

                return;

            case 28:
            case 156:
                if (!this.bookTitle.isEmpty())
                {
                    this.sendBookToServer(true);
                    this.mc.displayGuiScreen(null);
                }

                return;

            default:
                if (this.bookTitle.length() < 16 && ChatAllowedCharacters.isAllowedCharacter(typedChar))
                {
                    this.bookTitle = this.bookTitle + Character.toString(typedChar);
                    this.updateButtons();
                    this.bookIsModified = true;
                }
        }
    }

    private String pageGetCurrent()
    {
        return this.bookPages != null && this.currPage >= 0 && this.currPage < this.bookPages.tagCount()
               ? this.bookPages.getStringTagAt(this.currPage)
               : "";
    }

    private void pageSetCurrent(String data)
    {
        if (this.bookPages != null && this.currPage >= 0 && this.currPage < this.bookPages.tagCount())
        {
            this.bookPages.set(this.currPage, new NBTTagString(data));
            this.bookIsModified = true;
        }
    }

    private void pageInsertIntoCurrent(String string)
    {
        String currentPageText = this.pageGetCurrent();
        String combinedText = currentPageText + string;
        int wrappedTextHeight = this.fontRendererObj.splitStringWidth(combinedText + "" + EnumChatFormatting.BLACK + "_", 118);

        if (wrappedTextHeight <= 128 && combinedText.length() < 256)
        {
            this.pageSetCurrent(combinedText);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(bookGuiTextures);
        int x = (this.width - this.bookImageWidth) / 2;
        int y = 2;
        this.drawTexturedModalRect(x, y, 0, 0, this.bookImageWidth, this.bookImageHeight);

        if (this.bookGettingSigned)
        {
            String bookTitle = this.bookTitle;

            if (this.bookIsUnsigned)
            {
                if (this.updateCount / 6 % 2 == 0)
                {
                    bookTitle = bookTitle + "" + EnumChatFormatting.BLACK + "_";
                }
                else
                {
                    bookTitle = bookTitle + "" + EnumChatFormatting.GRAY + "_";
                }
            }

            String text = I18n.format("book.editTitle");
            int stringWidth = this.fontRendererObj.getStringWidth(text);
            this.fontRendererObj.drawString(text, x + 36 + (116 - stringWidth) / 2, y + 16 + 16, 0);
            int bookTitleWidth = this.fontRendererObj.getStringWidth(bookTitle);
            this.fontRendererObj.drawString(bookTitle, x + 36 + (116 - bookTitleWidth) / 2, y + 48, 0);
            String authorText = I18n.format("book.byAuthor", this.editingPlayer.getName());
            int authorWidth = this.fontRendererObj.getStringWidth(authorText);
            this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY + authorText, x + 36 + (116 - authorWidth) / 2, y + 48 + 10, 0);
            String str = I18n.format("book.finalizeWarning");
            this.fontRendererObj.drawSplitString(str, x + 36, y + 80, 116, 0);
        }
        else
        {
            String pageIndicator = I18n.format("book.pageIndicator", this.currPage + 1, this.bookTotalPages);
            String json = "";

            if (this.bookPages != null && this.currPage >= 0 && this.currPage < this.bookPages.tagCount())
            {
                json = this.bookPages.getStringTagAt(this.currPage);
            }

            if (this.bookIsUnsigned)
            {
                if (this.fontRendererObj.getBidiFlag())
                {
                    json = json + "_";
                }
                else if (this.updateCount / 6 % 2 == 0)
                {
                    json = json + "" + EnumChatFormatting.BLACK + "_";
                }
                else
                {
                    json = json + "" + EnumChatFormatting.GRAY + "_";
                }
            }
            else if (this.cachedPage != this.currPage)
            {
                if (ItemEditableBook.validBookTagContents(this.bookObj.getTagCompound()))
                {
                    try
                    {
                        IChatComponent chatComponent = IChatComponent.Serializer.jsonToComponent(json);
                        this.cachedComponents = chatComponent != null
                                              ? GuiUtilRenderComponents.splitText(chatComponent, 116, this.fontRendererObj, true, true)
                                              : null;
                    }
                    catch (JsonParseException jsonParseException)
                    {
                        this.cachedComponents = null;
                    }
                }
                else
                {
                    ChatComponentText chatComponentText = new ChatComponentText(EnumChatFormatting.DARK_RED.toString() + "* Invalid book tag *");
                    this.cachedComponents = Lists.newArrayList(chatComponentText);
                }

                this.cachedPage = this.currPage;
            }

            int pageIndicatorWidth = this.fontRendererObj.getStringWidth(pageIndicator);
            this.fontRendererObj.drawString(pageIndicator, x - pageIndicatorWidth + this.bookImageWidth - 44, y + 16, 0);

            if (this.cachedComponents == null)
            {
                this.fontRendererObj.drawSplitString(json, x + 36, y + 16 + 16, 116, 0);
            }
            else
            {
                int visibleLineCount = Math.min(128 / this.fontRendererObj.FONT_HEIGHT, this.cachedComponents.size());

                for (int index = 0; index < visibleLineCount; index++)
                {
                    IChatComponent lineComponent = this.cachedComponents.get(index);
                    this.fontRendererObj.drawString(lineComponent.getUnformattedText(), x + 36, y + 16 + 16 + index * this.fontRendererObj.FONT_HEIGHT, 0);
                }

                IChatComponent clickedComponentAt = this.getClickedComponentAt(mouseX, mouseY);

                if (clickedComponentAt != null)
                {
                    this.handleComponentHover(clickedComponentAt, mouseX, mouseY);
                }
            }
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        if (mouseButton == 0)
        {
            IChatComponent clickedComponentAt = this.getClickedComponentAt(mouseX, mouseY);

            if (this.handleComponentClick(clickedComponentAt))
            {
                return;
            }
        }

        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected boolean handleComponentClick(IChatComponent component)
    {
        ClickEvent clickEvent = component == null ? null : component.getChatStyle().getChatClickEvent();

        if (clickEvent == null)
        {
            return false;
        }

        if (clickEvent.getAction() == ClickEvent.Action.CHANGE_PAGE)
        {
            String value = clickEvent.getValue();

            try
            {
                int currPage = Integer.parseInt(value) - 1;

                if (currPage >= 0 && currPage < this.bookTotalPages && currPage != this.currPage)
                {
                    this.currPage = currPage;
                    this.updateButtons();
                    return true;
                }
            }
            catch (Throwable throwable)
            {
            }

            return false;
        }
        else
        {
            boolean wasHandled = super.handleComponentClick(component);

            if (wasHandled && clickEvent.getAction() == ClickEvent.Action.RUN_COMMAND)
            {
                this.mc.displayGuiScreen(null);
            }

            return wasHandled;
        }
    }

    public IChatComponent getClickedComponentAt(int mouseX, int mouseY)
    {
        if (this.cachedComponents == null)
        {
            return null;
        }

        int pageX = mouseX - (this.width - this.bookImageWidth) / 2 - 36;
        int pageY = mouseY - 2 - 16 - 16;

        if (pageX >= 0 && pageY >= 0)
        {
            int visibleLineCount = Math.min(128 / this.fontRendererObj.FONT_HEIGHT, this.cachedComponents.size());

            if (pageX <= 116 && pageY < this.mc.fontRendererObj.FONT_HEIGHT * visibleLineCount + visibleLineCount)
            {
                int lineIndex = pageY / this.mc.fontRendererObj.FONT_HEIGHT;

                if (lineIndex >= 0 && lineIndex < this.cachedComponents.size())
                {
                    IChatComponent chatComponent = this.cachedComponents.get(lineIndex);
                    int segmentEndX = 0;

                    for (IChatComponent segment : chatComponent)
                    {
                        if (segment instanceof ChatComponentText)
                        {
                            segmentEndX += this.mc.fontRendererObj.getStringWidth(((ChatComponentText)segment).getChatComponentText_TextValue());

                            if (segmentEndX > pageX)
                            {
                                return segment;
                            }
                        }
                    }
                }

                return null;
            }
            else
            {
                return null;
            }
        }
        else
        {
            return null;
        }
    }

    static class NextPageButton extends GuiButton
    {
        private final boolean isForward;

        public NextPageButton(int buttonId, int x, int y, boolean isForwardIn)
        {
            super(buttonId, x, y, 23, 13, "");
            this.isForward = isForwardIn;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY)
        {
            if (this.visible)
            {
                boolean isHovering = mouseX >= this.xPosition
                               && mouseY >= this.yPosition
                               && mouseX < this.xPosition + this.width
                               && mouseY < this.yPosition + this.height;
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                mc.getTextureManager().bindTexture(GuiScreenBook.bookGuiTextures);
                int textureX = 0;
                int textureY = 192;

                if (isHovering)
                {
                    textureX += 23;
                }

                if (!this.isForward)
                {
                    textureY += 13;
                }

                this.drawTexturedModalRect(this.xPosition, this.yPosition, textureX, textureY, 23, 13);
            }
        }
    }
}
