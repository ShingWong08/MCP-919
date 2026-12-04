package net.minecraft.item;

import java.util.List;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.BlockWallSign;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

public class ItemBanner extends ItemBlock
{
    public ItemBanner()
    {
        super(Blocks.standing_banner);
        this.maxStackSize = 16;
        this.setCreativeTab(CreativeTabs.tabDecorations);
        this.setHasSubtypes(true);
        this.setMaxDamage(0);
    }

    @Override
    public boolean onItemUse(
        ItemStack stack,
        EntityPlayer playerIn,
        World worldIn,
        BlockPos pos,
        EnumFacing side,
        float hitX,
        float hitY,
        float hitZ
    )
    {
        if (side == EnumFacing.DOWN)
        {
            return false;
        }

        if (!worldIn.getBlockState(pos).getBlock().getMaterial().isSolid())
        {
            return false;
        }

        pos = pos.offset(side);

        if (!playerIn.canPlayerEdit(pos, side, stack))
        {
            return false;
        }

        if (!Blocks.standing_banner.canPlaceBlockAt(worldIn, pos))
        {
            return false;
        }

        if (worldIn.isRemote)
        {
            return true;
        }

        if (side == EnumFacing.UP)
        {
            int value = MathHelper.floor_double((playerIn.rotationYaw + 180.0F) * 16.0F / 360.0F + 0.5) & 15;
            worldIn.setBlockState(pos, Blocks.standing_banner.getDefaultState().withProperty(BlockStandingSign.ROTATION, value), 3);
        }
        else
        {
            worldIn.setBlockState(pos, Blocks.wall_banner.getDefaultState().withProperty(BlockWallSign.FACING, side), 3);
        }

        stack.stackSize--;
        TileEntity tileEntity = worldIn.getTileEntity(pos);

        if (tileEntity instanceof TileEntityBanner)
        {
            ((TileEntityBanner)tileEntity).setItemValues(stack);
        }

        return true;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack)
    {
        String key = "item.banner.";
        EnumDyeColor baseColor = this.getBaseColor(stack);
        key = key + baseColor.getUnlocalizedName() + ".name";
        return StatCollector.translateToLocal(key);
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer playerIn, List<String> tooltip, boolean advanced)
    {
        NBTTagCompound subCompound = stack.getSubCompound("BlockEntityTag", false);

        if (subCompound != null && subCompound.hasKey("Patterns"))
        {
            NBTTagList tagList = subCompound.getTagList("Patterns", 10);

            for (int index = 0; index < tagList.tagCount() && index < 6; index++)
            {
                NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
                EnumDyeColor dyeColor = EnumDyeColor.byDyeDamage(compoundTagAt.getInteger("Color"));
                TileEntityBanner.EnumBannerPattern tileentitybanner$enumbannerpattern = TileEntityBanner.EnumBannerPattern.getPatternByID(
                        compoundTagAt.getString("Pattern")
                    );

                if (tileentitybanner$enumbannerpattern != null)
                {
                    tooltip.add(
                        StatCollector.translateToLocal("item.banner." + tileentitybanner$enumbannerpattern.getPatternName() + "." + dyeColor.getUnlocalizedName())
                    );
                }
            }
        }
    }

    @Override
    public int getColorFromItemStack(ItemStack stack, int renderPass)
    {
        if (renderPass == 0)
        {
            return 16777215;
        }

        EnumDyeColor baseColor = this.getBaseColor(stack);
        return baseColor.getMapColor().colorValue;
    }

    @Override
    public void getSubItems(Item itemIn, CreativeTabs tab, List<ItemStack> subItems)
    {
        for (EnumDyeColor dyeColor : EnumDyeColor.values())
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            TileEntityBanner.setBaseColorAndPatterns(nbtTagCompound, dyeColor.getDyeDamage(), null);
            NBTTagCompound stackTag = new NBTTagCompound();
            stackTag.setTag("BlockEntityTag", nbtTagCompound);
            ItemStack itemStack = new ItemStack(itemIn, 1, dyeColor.getDyeDamage());
            itemStack.setTagCompound(stackTag);
            subItems.add(itemStack);
        }
    }

    @Override
    public CreativeTabs getCreativeTab()
    {
        return CreativeTabs.tabDecorations;
    }

    private EnumDyeColor getBaseColor(ItemStack stack)
    {
        NBTTagCompound subCompound = stack.getSubCompound("BlockEntityTag", false);
        EnumDyeColor dyeColor = null;

        if (subCompound != null && subCompound.hasKey("Base"))
        {
            dyeColor = EnumDyeColor.byDyeDamage(subCompound.getInteger("Base"));
        }
        else
        {
            dyeColor = EnumDyeColor.byDyeDamage(stack.getMetadata());
        }

        return dyeColor;
    }
}
