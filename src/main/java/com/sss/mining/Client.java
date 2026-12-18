package com.sss.mining;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import java.math.BigDecimal;
import java.util.*;

@Mod.EventBusSubscriber(modid=Mining.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class Client {
    static CompoundTag prices=new CompoundTag();
    @SubscribeEvent public static void menus(FMLClientSetupEvent e){
        e.enqueueWork(()->MenuScreens.register(Mining.MENU.get(),RigScreen::new));
    }
    @SubscribeEvent public static void extraModels(ModelEvent.RegisterAdditional event){
        for(String gpu:Rules.GPUS)event.register(Mining.id("running/"+gpu));
        event.register(Mining.id("item/gpu_module_170hx_mounted"));
        event.register(Mining.id("item/gpu_module_170hx_mounted_on"));
        event.register(Mining.id("block/server_cassette_off"));
        event.register(Mining.id("block/server_cassette_on"));
    }
    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event){
        RackBakedModel.bake(event.getModels());
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerBlockEntityRenderer(Mining.TYPE.get(),context->new Display());
    }
    static void receive(Wire.Update msg){
        var mc=Minecraft.getInstance();
        var t=msg.data();
        if(t==null)return;
        if(msg.menu()==-2){prices=t;return;}
        if(msg.menu()==-1){Profile.open(t);return;}
        if(mc.player==null||!(mc.player.containerMenu instanceof Panel m)||m.containerId!=msg.menu())return;
        Rig r=m.rig;
        r.io.energy=t.getInt("Energy");r.status=t.getInt("Status");r.progress=t.getInt("Ticks");
        r.enabled=t.getBoolean("On");r.mode=t.getInt("Mode");r.coin=t.getInt("Coin");
        r.name=t.getString("Name");m.online=t.getInt("Online");
        r.power=t.getInt("Power");r.count=t.getInt("Count");r.hash=t.getLong("Hash");
        m.progress=t.getInt("Install");m.queued=t.getBoolean("Queued");m.canManageSecurity=t.getBoolean("OwnerAccess");r.publicAccess=t.getBoolean("Public");m.upgrades=t.getBoolean("Upgrades");
        if(mc.screen instanceof RigScreen screen)screen.update();
    }
    static String usd(int i,BigDecimal value){
        String p=prices.getString(Rules.COINS[i]);
        return p.isEmpty()?"—":value.multiply(new BigDecimal(p)).setScale(2,java.math.RoundingMode.HALF_UP).toPlainString();
    }
    static void details(List<Component> out,int mh){
        var gray=net.minecraft.ChatFormatting.GRAY;
        if(!Screen.hasShiftDown()){out.add(Mining.tr("shift").copy().withStyle(gray));return;}
        var font=Minecraft.getInstance().font;
        String coin=Mining.tr("tooltip.coin").getString(), mined=Mining.tr("tooltip.mined").getString();
        String profit=Mining.tr("tooltip.profit").getString();
        String[] qty=new String[9], revenue=new String[9];
        int coinWidth=font.width(coin), qtyWidth=font.width(mined), profitWidth=font.width(profit);
        for(int i=0;i<9;i++){
            var n=Yield.hourly(Rules.rate(i),mh*100L);
            qty[i]=Yield.show(n,i);revenue[i]=usd(i,n);
            coinWidth=Math.max(coinWidth,font.width(Rules.COINS[i]));
            qtyWidth=Math.max(qtyWidth,font.width(qty[i]));
            profitWidth=Math.max(profitWidth,font.width(revenue[i]));
        }
        int gap=font.width("   "), space=Math.max(1,font.width(" "));
        out.add(Component.empty());
        out.add(Component.literal(coin+pad(coinWidth+gap-font.width(coin),space)
            +pad(qtyWidth-font.width(mined),space)+mined+"   "
            +pad(profitWidth-font.width(profit),space)+profit).withStyle(gray));
        for(int i=0;i<9;i++){
            out.add(Component.literal(Rules.COINS[i]).withStyle(net.minecraft.ChatFormatting.AQUA)
                .append(Component.literal(pad(coinWidth+gap-font.width(Rules.COINS[i])+qtyWidth-font.width(qty[i]),space)+qty[i]).withStyle(net.minecraft.ChatFormatting.WHITE))
                .append(Component.literal("   "+pad(profitWidth-font.width(revenue[i]),space)+revenue[i])
                    .withStyle(revenue[i].equals("—")?net.minecraft.ChatFormatting.DARK_GRAY:net.minecraft.ChatFormatting.GREEN)));
        }
    }
    private static String pad(int pixels,int space){
        return " ".repeat(Math.max(0,(pixels+space/2)/space));
    }
    static class Display implements BlockEntityRenderer<Rig> {
        private static final float[] BLADES=new float[40];

        static {
            float[] blade={.47f,-.21f,1.77f,-.88f,2.14f,.02f,.60f,.30f};
            for(int i=0;i<5;i++){
                double angle=i*Math.PI*2/5,cs=Math.cos(angle),sn=Math.sin(angle);
                for(int j=0;j<8;j+=2){
                    BLADES[8*i+j]=(float)(blade[j]*cs-blade[j+1]*sn);
                    BLADES[8*i+j+1]=(float)(blade[j]*sn+blade[j+1]*cs);
                }
            }
        }

        private void fans(PoseStack pose,VertexConsumer consumer,int light,int overlay,
                          TextureAtlasSprite sprite,float angle,int side){
            float bladeU=sprite.getU(8.5),bladeV=sprite.getV(.5);
            float darkU=sprite.getU(8.375),darkV=sprite.getV(8.125);
            pose.pushPose();
            pose.scale(1/16f,1/16f,1/16f);
            for(int rotor=-1;rotor<=1;rotor+=2){
                pose.pushPose();
                pose.translate(rotor*3.5,.5,side*2.03);
                if(side<0)pose.mulPose(Axis.YP.rotationDegrees(180));
                var frame=pose.last();
                // Conceal only the stationary blades. The colored housing remains in the chunk mesh.
                emit(consumer,frame,-2.5f,-1.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame, 2.5f,-1.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame, 2.5f, 1.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame,-2.5f, 1.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame,-1.5f,-2.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame, 1.5f,-2.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame, 1.5f,-1.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame,-1.5f,-1.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame,-1.5f, 1.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame, 1.5f, 1.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame, 1.5f, 2.5f,0,darkU,darkV,255,light,overlay);
                emit(consumer,frame,-1.5f, 2.5f,0,darkU,darkV,255,light,overlay);
                pose.mulPose(Axis.ZP.rotationDegrees(angle));
                var spinning=pose.last();
                for(int j=0;j<BLADES.length;j+=2)
                    emit(consumer,spinning,BLADES[j],BLADES[j+1],.01f,bladeU,bladeV,j%8<4?195:245,light,overlay);
                pose.popPose();
            }
            pose.popPose();
        }

        private void emit(VertexConsumer target,PoseStack.Pose matrix,float x,float y,float z,
                          float u,float v,int shade,int light,int overlay){
            target.vertex(matrix.pose(),x,y,z).color(shade,shade,shade,255)
                .uv(u,v).overlayCoords(overlay).uv2(light).normal(matrix.normal(),0,0,1).endVertex();
        }

        private void cassetteFans(PoseStack pose,VertexConsumer target,TextureAtlasSprite sprite,float angle,int light,int overlay){
            float u=sprite.getU(7.5),v=sprite.getV(6.5);
            for(int fan=0;fan<2;fan++){
                pose.pushPose();
                pose.translate((fan==0?-2.5:2.5)/16.0,.5/16.0,1.0/512);
                pose.scale(1/16f,1/16f,1/16f);
                pose.mulPose(Axis.ZP.rotationDegrees(angle));
                for(int blade=0;blade<5;blade++){
                    var frame=pose.last();
                    emit(target,frame,.10f,-.21f,0,u,v,235,light,overlay);
                    emit(target,frame,1.37f,-.43f,0,u,v,235,light,overlay);
                    emit(target,frame,1.23f,.22f,0,u,v,255,light,overlay);
                    emit(target,frame,.13f,.29f,0,u,v,255,light,overlay);
                    pose.mulPose(Axis.ZP.rotationDegrees(72));
                }
                var hub=pose.last();
                emit(target,hub,-.30f,-.30f,.02f,u,v,245,light,overlay);
                emit(target,hub, .30f,-.30f,.02f,u,v,245,light,overlay);
                emit(target,hub, .30f, .30f,.02f,u,v,245,light,overlay);
                emit(target,hub,-.30f, .30f,.02f,u,v,245,light,overlay);
                pose.popPose();
            }
        }
        private void positionCard(PoseStack pose,int slot){
            pose.translate((slot%3-1)*5/16.0,(slot<3?11:4)/16.0,1/16.0);
            pose.mulPose(Axis.YP.rotationDegrees(90));
        }

        @Override public boolean shouldRender(Rig rig,Vec3 camera){
            return (rig.asic()||rig.renderedCards!=0) && BlockEntityRenderer.super.shouldRender(rig,camera);
        }

        @Override public int getViewDistance(){return 12;}

        @Override public void render(Rig rig,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
            var world=rig.getLevel();
            double now=world==null?0:world.getGameTime()+partial;
            double elapsed=rig.fanClock<0?0:now-rig.fanClock;
            rig.fanClock=now;
            // Skip catch-up after the rig was out of view. Speed changes never reset the blade phase.
            float spin=(elapsed>0&&elapsed<=5?(float)elapsed:0)*rig.fanSpeedMultiplier;
            if(rig.asic()){
                var sprite=RackBakedModel.fanTexture(6);
                if(sprite==null)return;
                if(rig.getBlockState().getValue(Rack.LED)==2&&rig.getLevel()!=null)
                    rig.fanAngles[0]=(rig.fanAngles[0]+spin*7)%360;
                pose.pushPose();pose.translate(.5,0,.5);
                pose.mulPose(Axis.YP.rotationDegrees(-rig.getBlockState().getValue(Rack.FACE).toYRot()));
                pose.translate(0,7.5/16.0,.502-2.03/16.0);
                fans(pose,buffers.getBuffer(Sheets.cutoutBlockSheet()),light,overlay,sprite,rig.fanAngles[0],1);
                pose.popPose();return;
            }
            if(rig.serverRack()){
                if(rig.renderedCards==0)return;
                var mc=Minecraft.getInstance();
                var atlas=mc.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS);
                var idle=atlas.apply(Mining.id("item/gpu_module_170hx_mounted_off"));
                var active=atlas.apply(Mining.id("item/gpu_module_170hx_mounted_on"));
                var facing=rig.getBlockState().getValue(Rack.FACE);
                var target=buffers.getBuffer(Sheets.cutoutBlockSheet());
                pose.pushPose();pose.translate(.5,0,.5);
                pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
                for(int i=0;i<6;i++)if(RackModelData.card(rig.renderedCards,i)==7){
                    boolean mining=(rig.runningFans&(1<<i))!=0;
                    var sprite=mining?active:idle;
                    if(mining)rig.fanAngles[i]=(rig.fanAngles[i]+spin*11)%360;
                    var p=rig.getBlockPos().relative(facing).above(i<3?1:0);
                    int socketLight=world==null?light:LevelRenderer.getLightColor(world,p);
                    pose.pushPose();
                    pose.translate(0,(i<3?1:0)+(13-(i%3)*5)/16.0,.3125);
                    if(world==null){
                        var matrix=pose.last();
                        emit(target,matrix,-.5f,-.5f,0,sprite.getU0(),sprite.getV1(),255,socketLight,overlay);
                        emit(target,matrix,.5f,-.5f,0,sprite.getU1(),sprite.getV1(),255,socketLight,overlay);
                        emit(target,matrix,.5f,.5f,0,sprite.getU1(),sprite.getV0(),255,socketLight,overlay);
                        emit(target,matrix,-.5f,.5f,0,sprite.getU0(),sprite.getV0(),255,socketLight,overlay);
                    }
                    cassetteFans(pose,target,sprite,rig.fanAngles[i],socketLight,overlay);
                    pose.popPose();
                }
                pose.popPose();return;
            }
            int visible=0;
            for(int i=0;i<6;i++)if(RackModelData.card(rig.renderedCards,i)>0)visible|=1<<i;
            if(visible==0)return;
            var facing=rig.getBlockState().getValue(Rack.FACE);
            var fanNormal=facing.getCounterClockWise();
            var camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            var pos=rig.getBlockPos();
            double cameraAxis=(camera.x-pos.getX()-.5)*fanNormal.getStepX()
                +(camera.z-pos.getZ()-.5)*fanNormal.getStepZ();
            boolean preview=world==null;

            var target=buffers.getBuffer(Sheets.cutoutBlockSheet());
            pose.pushPose();
            pose.translate(.5,0,.5);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            while(visible!=0){
                int slot=Integer.numberOfTrailingZeros(visible);
                visible &= visible-1;
                if((rig.runningFans & (1<<slot))!=0)rig.fanAngles[slot]=(rig.fanAngles[slot]+spin*7)%360;
                float angle=rig.fanAngles[slot];
                var sprite=RackBakedModel.fanTexture(RackModelData.card(rig.renderedCards,slot));
                if(sprite==null)continue;
                int side=cameraAxis>=(slot%3-1)*5/16.0?1:-1;
                pose.pushPose();
                positionCard(pose,slot);
                fans(pose,target,light,overlay,sprite,angle,side);
                if(preview)fans(pose,target,light,overlay,sprite,angle,-side);
                pose.popPose();
            }
            pose.popPose();
        }

    }
    private static final Map<Rig,Loop> sounds=new IdentityHashMap<>();
    static void sound(Rig r){
        var mc=Minecraft.getInstance();
        if(r.volume>0&&!sounds.containsKey(r)&&mc.player!=null&&mc.player.distanceToSqr(r.getBlockPos().getCenter())<256){
            Loop loop=new Loop(r);sounds.put(r,loop);mc.getSoundManager().play(loop);
        }
    }
    static class Loop extends AbstractTickableSoundInstance {
        final Rig rig;
        Loop(Rig r){
            super(Mining.HUM.get(),SoundSource.BLOCKS,net.minecraft.util.RandomSource.create());
            rig=r;looping=true;volume=r.volume*.1f;
            var center=r.getBlockPos().getCenter();x=center.x;y=center.y;z=center.z;
        }
        public void tick(){
            var mc=Minecraft.getInstance();
            if(rig.isRemoved()||rig.volume==0||mc.level!=rig.getLevel()||mc.player==null||mc.player.distanceToSqr(x,y,z)>256){
                sounds.remove(rig);stop();
            }else volume=rig.volume*.1f;
        }
    }
}