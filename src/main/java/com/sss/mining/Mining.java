package com.sss.mining;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.registries.*;
import net.minecraft.core.registries.Registries;
import java.util.*;

@Mod(Mining.ID)
public final class Mining {
    public static final String ID="project_mining";
    static ResourceLocation id(String key){return new ResourceLocation(ID,key);}
    static Component tr(String key,Object... values){return Component.translatable(ID+"."+key,values);}
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,ID);
    static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(ForgeRegistries.MENU_TYPES,ID);
    static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
    static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPES=DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,ID);
    static final RegistryObject<net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<ModuleRecipe>> MODULE_RECIPE=
        RECIPES.register("gpu_module_170hx",()->new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(ModuleRecipe::new));
    static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
    static final RegistryObject<Rack> RACK=BLOCKS.register("basic_mining_rig",Rack::new);
    static final RegistryObject<ServerRack> SERVER_RACK=BLOCKS.register("server_mining_rig",ServerRack::new);
    static final RegistryObject<Gpu> MODULE=ITEMS.register("gpu_module_170hx",()->new Gpu(5,3,true));
    static final RegistryObject<Rack> ASIC=BLOCKS.register("asic_rock",()->new Rack(true));
    static final RegistryObject<BlockEntityType<Rig>> TYPE=TYPES.register("basic_mining_rig",
        ()->BlockEntityType.Builder.of(Rig::new,RACK.get(),ASIC.get(),SERVER_RACK.get()).build(null));
    static final RegistryObject<MenuType<Panel>> MENU=MENUS.register("rig",()->IForgeMenuType.create((id,inv,b)->new Panel(id,inv,(Rig)inv.player.level().getBlockEntity(b.readBlockPos()))));
    static final RegistryObject<SoundEvent> HUM=SOUNDS.register("hum",()->SoundEvent.createVariableRangeEvent(id("hum")));
    public Mining(){
        for(int i=0;i<Rules.GPUS.length;i++){
            int index=i;
            ITEMS.register(Rules.GPUS[i],()->new Gpu(index));
        }
        for(String s:List.of("rtx_20","rtx_30","rtx_40","rtx_50","cmp"))
            ITEMS.register(s+"_housing",()->new Item(new Item.Properties()));
        ITEMS.register("basic_mining_rig",()->rackItem(RACK.get()));
        ITEMS.register("server_mining_rig",()->rackItem(SERVER_RACK.get()));
        ITEMS.register("asic_rock",()->rackItem(ASIC.get()));
        TABS.register("equipment",()->CreativeModeTab.builder().title(tr("tab"))
            .icon(()->new ItemStack(RACK.get())).displayItems((p,out)->ITEMS.getEntries().forEach(x->out.accept(x.get()))).build());
        var bus=FMLJavaModLoadingContext.get().getModEventBus();
        List.of(ITEMS,BLOCKS,TYPES,MENUS,TABS,SOUNDS,RECIPES).forEach(r->r.register(bus));
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER,Rules.SPEC);
        Wire.init();
    }
    private static BlockItem rackItem(Rack rack){
        return new BlockItem(rack,new Item.Properties().stacksTo(1)){
            @Override public Component getName(ItemStack stack){return rack.getName();}
        };
    }
}
