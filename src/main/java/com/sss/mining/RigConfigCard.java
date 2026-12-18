package com.sss.mining;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid=Mining.ID)
public final class RigConfigCard {
    private static final ResourceLocation CARD=ResourceLocation.tryParse("mekanism:configuration_card");
    private static final int SCHEMA=1, SLOTS=9;
    private static final String MEK_DATA="mekData", CARD_DATA="data", PRESET="ProjectMining";

    private RigConfigCard(){}

    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event){
        var level=event.getLevel();
        BlockPos pos=event.getPos();
        BlockState state=level.getBlockState(pos);
        ItemStack card=event.getItemStack();
        if(!(state.getBlock() instanceof Rack)
            || !CARD.equals(ForgeRegistries.ITEMS.getKey(card.getItem())))return;
        if(state.getBlock() instanceof ServerRack && ServerRack.upper(state))pos=pos.below();
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if(!(event.getEntity() instanceof ServerPlayer player) || !(level.getBlockEntity(pos) instanceof Rig rig))return;
        if(!rig.owns(player)){
            message(player,"denied");
            return;
        }
        if(player.isShiftKeyDown()){
            save(card,rig);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            message(player,"config_copied",rig.getDisplayName());
        }else apply(card,rig,player);
    }

    private static void save(ItemStack card,Rig rig){
        var preset=new CompoundTag();
        preset.putInt("Version",SCHEMA);
        preset.putString("Block",blockId(rig));
        preset.putInt("Coin",rig.coin);
        preset.putInt("Redstone",rig.mode);
        preset.putBoolean("Public",rig.publicAccess);
        if(rig.recipient!=null){
            preset.putUUID("Recipient",rig.recipient);
            preset.putString("Name",rig.name);
        }
        var contents=new CompoundTag();
        for(int i=0;i<SLOTS;i++){
            ItemStack stack=rig.slot(i);
            if(stack.isEmpty())continue;
            var part=new CompoundTag();
            part.putString("Item",ForgeRegistries.ITEMS.getKey(stack.getItem()).toString());
            part.putInt("Count",stack.getCount());
            contents.put(Integer.toString(i),part);
        }
        preset.put("Parts",contents);
        var data=new CompoundTag();
        data.putString("dataName",rig.getBlockState().getBlock().getDescriptionId());
        data.putString("dataType",ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(rig.getType()).toString());
        data.put(PRESET,preset);
        // Match Mekanism's item storage and tooltip schema without a compile-time mod dependency.
        card.getOrCreateTagElement(MEK_DATA).put(CARD_DATA,data);
    }

    private static void apply(ItemStack card,Rig rig,ServerPlayer player){
        var raw=card.getTagElement(MEK_DATA);
        if(raw==null || !raw.getCompound(CARD_DATA).contains(PRESET,Tag.TAG_COMPOUND)){
            message(player,"config_empty");
            return;
        }
        var preset=raw.getCompound(CARD_DATA).getCompound(PRESET);
        if(preset.getInt("Version")!=SCHEMA || !blockId(rig).equals(preset.getString("Block"))){
            message(player,"config_type",rig.getDisplayName());
            return;
        }
        int coin=preset.getInt("Coin"),mode=preset.getInt("Redstone");
        String name=preset.getString("Name");
        if(coin<0 || coin>=Rules.COINS.length || mode<0 || mode>2 || name.length()>16
            || !preset.contains("Parts",Tag.TAG_COMPOUND)){
            message(player,"config_invalid");
            return;
        }
        var recipient=preset.hasUUID("Recipient")?preset.getUUID("Recipient"):null;
        var cfg=preset.getCompound("Parts");
        Item[] item=new Item[SLOTS];
        int[] count=new int[SLOTS];
        ItemStack[] parts=new ItemStack[SLOTS], old=new ItemStack[SLOTS];
        for(int i=0;i<SLOTS;i++){
            parts[i]=ItemStack.EMPTY;
            old[i]=rig.slot(i).copy();
            String key=Integer.toString(i);
            if(!cfg.contains(key))continue;
            var wanted=cfg.getCompound(key);
            var id=ResourceLocation.tryParse(wanted.getString("Item"));
            item[i]=id==null?null:ForgeRegistries.ITEMS.getValue(id);
            count[i]=wanted.getInt("Count");
            if(item[i]==null || count[i]<1 || count[i]>rig.io.slots.getSlotLimit(i)
                || !rig.io.slots.isItemValid(i,new ItemStack(item[i]))
                || count[i]>new ItemStack(item[i]).getMaxStackSize()){
                message(player,"config_invalid");
                return;
            }
            // Keep already fitted components and their original condition.
            if(old[i].is(item[i]))parts[i]=old[i].split(Math.min(count[i],old[i].getCount()));
        }

        // Plan on copies. A failed transfer changes neither real inventory nor machine settings.
        var inventory=player.getInventory();
        ItemStack[] bag=new ItemStack[inventory.items.size()];
        for(int i=0;i<bag.length;i++)bag[i]=inventory.getItem(i).copy();
        for(int i=0;i<SLOTS;i++){
            if(item[i]==null)continue;
            parts[i]=take(item[i],count[i],parts[i],old);
            parts[i]=take(item[i],count[i],parts[i],bag);
            if(parts[i].getCount()<count[i]){
                message(player,"config_missing",new ItemStack(item[i]).getHoverName(),count[i]-parts[i].getCount());
                return;
            }
        }
        for(ItemStack excess:old)if(!store(excess,bag,inventory.getMaxStackSize())){
            message(player,"config_space");
            return;
        }

        for(int i=0;i<bag.length;i++)
            if(!ItemStack.matches(bag[i],inventory.getItem(i)))inventory.setItem(i,bag[i]);
        for(int i=0;i<SLOTS;i++)
            if(!ItemStack.matches(parts[i],rig.slot(i)))rig.io.slots.setStackInSlot(i,parts[i]);
        if(rig.coin!=coin || !java.util.Objects.equals(rig.recipient,recipient))rig.select(recipient,coin);
        rig.name=recipient==null?"":name;
        rig.mode=mode;
        rig.publicAccess=preset.getBoolean("Public");
        rig.changed();
        inventory.setChanged();
        player.containerMenu.broadcastChanges();
        message(player,"config_applied",rig.getDisplayName());
    }

    private static ItemStack take(Item item,int count,ItemStack target,ItemStack[] from){
        for(ItemStack available:from){
            if(target.getCount()>=count)break;
            if(!available.is(item) || !target.isEmpty()&&!ItemStack.isSameItemSameTags(target,available))continue;
            int n=Math.min(count-target.getCount(),available.getCount());
            if(target.isEmpty())target=available.split(n);
            else {target.grow(n);available.shrink(n);}
        }
        return target;
    }

    private static boolean store(ItemStack stack,ItemStack[] bag,int max){
        if(stack.isEmpty())return true;
        int limit=Math.min(max,stack.getMaxStackSize());
        for(ItemStack dest:bag){
            if(ItemStack.isSameItemSameTags(stack,dest) && dest.getCount()<limit){
                int moved=Math.min(stack.getCount(),limit-dest.getCount());
                dest.grow(moved);
                stack.shrink(moved);
                if(stack.isEmpty())return true;
            }
        }
        for(int i=0;i<bag.length;i++)if(bag[i].isEmpty()){
            bag[i]=stack.split(Math.min(limit,stack.getCount()));
            if(stack.isEmpty())return true;
        }
        return false;
    }

    private static String blockId(Rig rig){return ForgeRegistries.BLOCKS.getKey(rig.getBlockState().getBlock()).toString();}
    private static void message(ServerPlayer player,String key,Object... values){
        player.displayClientMessage(Mining.tr(key,values),true);
    }
}
