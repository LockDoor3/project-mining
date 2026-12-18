package com.sss.mining;

import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import java.util.List;

final class Gpu extends Item {
    private static final ChatFormatting[] TIER_COLORS={
        ChatFormatting.GREEN,ChatFormatting.GOLD,ChatFormatting.GOLD,
        ChatFormatting.BLUE,ChatFormatting.BLUE,ChatFormatting.LIGHT_PURPLE
    };
    final int index;
    final int multiplier;
    final boolean module;
    Gpu(int index){this(index,1,false);}
    Gpu(int index,int multiplier,boolean module){
        super(new Properties().stacksTo(1).setNoRepair());
        this.index=index;this.multiplier=multiplier;this.module=module;
    }
    int hashRate(){return Rules.hash[index].get()*multiplier;}
    int energyRate(){return Rules.fe[index].get()*multiplier;}
    @Override public Component getName(ItemStack stack){
        return super.getName(stack).copy().withStyle(TIER_COLORS[index]);
    }
    static long wear(ItemStack s){return Math.max(0,s.hasTag()?s.getTag().getLong("Work"):0);}
    long max(){return 2000L*Rules.life[index].get();}
    boolean good(ItemStack s){return wear(s)<max();}
    // Never use vanilla damage, repair recipes or break callbacks.
    @Override public boolean isBarVisible(ItemStack s){return wear(s)>0;}
    @Override public int getBarWidth(ItemStack s){return (int)Math.round(13.0*Math.max(0,max()-wear(s))/max());}
    @Override public int getBarColor(ItemStack s){return net.minecraft.util.Mth.hsvToRgb(getBarWidth(s)/39f,1,1);}
    @Override public boolean isEnchantable(ItemStack s){return false;}
    @Override public boolean isBookEnchantable(ItemStack s,ItemStack book){return false;}
    @Override public boolean canApplyAtEnchantingTable(ItemStack s,net.minecraft.world.item.enchantment.Enchantment e){return false;}
    @Override public void appendHoverText(ItemStack s,Level level,List<Component> out,TooltipFlag f){
        if(level==null||!Rules.SPEC.isLoaded())return;
        long left=Math.max(0,max()-wear(s));
        int mh=hashRate();
        if(left==0)out.add(Mining.tr("broken").copy().withStyle(ChatFormatting.RED));
        out.add(Component.literal(mh+" MH/s   "+energyRate()+" FE/t"));
        out.add(Mining.tr("life",100*left/max(),(left+1999)/2000));
        if(level.isClientSide)Client.details(out,mh);
    }
}
