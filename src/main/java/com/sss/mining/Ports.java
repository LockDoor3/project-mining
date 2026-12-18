package com.sss.mining;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.*;
import net.minecraftforge.registries.ForgeRegistries;

final class Ports {
    final Rig rig;
    int energy;
    final ItemStackHandler slots=new ItemStackHandler(9){
        public int getSlotLimit(int i){return Rules.limit(i);}
        public boolean isItemValid(int i,ItemStack s){
            if(i<6)return !rig.asic()&&rig.accepts(s);
            return new ResourceLocation("mekanism",Rules.UPGRADES[i-6]).equals(ForgeRegistries.ITEMS.getKey(s.getItem()));
        }
        protected void onContentsChanged(int i){rig.changed();}
    };
    Ports(Rig rig){this.rig=rig;}
    private final class Pipe implements IItemHandler {
        final boolean input;
        Pipe(boolean input){this.input=input;}
        public int getSlots(){return 6;}
        public int getSlotLimit(int i){return 1;}
        public ItemStack getStackInSlot(int i){return i>=0&&i<6?slots.getStackInSlot(i).copy():ItemStack.EMPTY;}
        public boolean isItemValid(int i,ItemStack s){
            return input&&i>=0&&i<6&&rig.accepts(s)&&s.getItem() instanceof Gpu g&&g.good(s);
        }
        public ItemStack insertItem(int i,ItemStack s,boolean simulate){
            if(!live()||!isItemValid(i,s)||s.getCount()!=1)return s;
            for(int j=0;j<i;j++)if(slots.getStackInSlot(j).isEmpty())return s;
            return slots.insertItem(i,s.copy(),simulate);
        }
        public ItemStack extractItem(int i,int amount,boolean simulate){
            var s=getStackInSlot(i);
            return live()&&!input&&amount>0&&s.getItem() instanceof Gpu g&&!g.good(s)
                ?slots.extractItem(i,1,simulate):ItemStack.EMPTY;
        }
    }
    private boolean valid=true;
    boolean live(){return valid&&!rig.isRemoved()&&rig.getLevel()!=null&&!rig.getLevel().isClientSide&&rig.getLevel().getServer().isSameThread();}
    final LazyOptional<IItemHandler> top=LazyOptional.of(()->new Pipe(true)),bottom=LazyOptional.of(()->new Pipe(false));
    final LazyOptional<IEnergyStorage> power=LazyOptional.of(()->new IEnergyStorage(){
        public int receiveEnergy(int n,boolean simulate){
            if(!live()||n<=0)return 0;
            int accept=Math.max(0,Math.min(n,getMaxEnergyStored()-energy));
            if(!simulate&&accept>0){energy+=accept;rig.setChanged();}
            return accept;
        }
        public int extractEnergy(int n,boolean simulate){return 0;}
        public int getEnergyStored(){return energy;}
        public int getMaxEnergyStored(){return rig.capacity();}
        public boolean canExtract(){return false;}
        public boolean canReceive(){return true;}
    });
    void invalidate(){valid=false;power.invalidate();top.invalidate();bottom.invalidate();}
}