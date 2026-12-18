package com.sss.mining;

import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.systems.RenderSystem;
import static com.sss.mining.Mining.tr;

final class RigScreen extends AbstractContainerScreen<Panel> {
    final Rig r;
    Button run,coin,mods,red,apply;
    EditBox name;
    boolean drop,initial;
    private static final int COIN_X=28,COIN_Y=16,COIN_WIDTH=56,COIN_BUTTON_HEIGHT=18,COIN_ROW_HEIGHT=14;
    private static final int COIN_LIST_Y=COIN_Y+COIN_BUTTON_HEIGHT;
    private int coinAt(double x,double y){
        double px=x-leftPos-COIN_X,py=y-topPos-COIN_LIST_Y;
        return px>=0&&px<COIN_WIDTH&&py>=0&&py<COIN_ROW_HEIGHT*Rules.COINS.length?(int)(py/COIN_ROW_HEIGHT):-1;
    }
    int selected=-1;
    int screenTicks, progressTick, progressSample;
    float renderPartial;
    Button security;
    static final ResourceLocation CLOSE=gui("button/close"),IN=gui("progress/installing"),
        OUT=gui("progress/uninstalling"),SLOT=gui("slot/overlay_upgrade"),
        ROW=gui("upgrade_selection"), HOLDER_PANEL=gui("element_holder"), INNER_SCREEN=gui("inner_screen"),
        SHADOW=gui("shadow"), DIGITAL=gui("button_digital");
    String mek(String id){return Component.translatable("gui.mekanism."+id).getString();}
    net.minecraft.world.item.ItemStack upgrade(int i){
        var id=new ResourceLocation("mekanism",Rules.UPGRADES[i]);
        return new net.minecraft.world.item.ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(id));
    }
    private static final int WINDOW_W=156, WINDOW_H=100;
    private static int rememberedWindowX=42,rememberedWindowY=24;
    private int windowX=42,windowY=24;
    private boolean movingWindow;
    private double dragX,dragY;
    private void moveUpgradeWindow(int x,int y){
        windowX=Math.max(-leftPos,Math.min(x,width-leftPos-WINDOW_W));
        windowY=Math.max(-topPos,Math.min(y,height-topPos-WINDOW_H));
        menu.positionUpgradeSlots(windowX,windowY);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(movingWindow&&menu.upgrades&&button==0){
            moveUpgradeWindow((int)Math.round(x-leftPos-dragX),(int)Math.round(y-topPos-dragY));
            rememberedWindowX=windowX;rememberedWindowY=windowY;
            return true;
        }
        return super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button){
        if(movingWindow&&button==0){movingWindow=false;return true;}
        return super.mouseReleased(x,y,button);
    }
    private static final int CLOSE_X=6,CLOSE_Y=6,CLOSE_SIZE=8;
    private static final String[] MEK_UPGRADES={"speed","energy","filter","gas","muffling","anchor","stone_generator"};
    private static final int ROW_TOP=19, ROW_HEIGHT=12;
    private static final int[] UPGRADE_COLORS={0xff383c,0x7de056,0x8e8ce8};
    private static final String[] UPGRADE_TYPES={"speed","energy","muffling"};
    private Component accessName(){
        return Component.translatableWithFallback(r.publicAccess?"security.mekanism.public":"security.mekanism.private",
            r.publicAccess?"Public":"Private");
    }
    private String upgradeName(int i){return Component.translatable("upgrade.mekanism."+UPGRADE_TYPES[i]).getString();}
    private void panel(GuiGraphics g,int width,int height){
        for(int i=0;i<2;i++)for(int j=0;j<2;j++)
            g.blit(BASE,i*width/2,j*height/2,i*(256-width/2),j*(256-height/2),width/2,height/2,256,256);
    }
    private void windowTexture(GuiGraphics g,ResourceLocation tex,int x,int y,int w,int h,int corner){
        for(int ix=0;ix<3;ix++)for(int iy=0;iy<3;iy++){
            int dx=ix==0?0:ix==1?corner:w-corner, dy=iy==0?0:iy==1?corner:h-corner;
            int dw=ix==1?w-2*corner:corner, dh=iy==1?h-2*corner:corner;
            float u=ix==0?0:ix==1?corner:256-corner, v=iy==0?0:iy==1?corner:256-corner;
            int sw=ix==1?256-2*corner:corner, sh=iy==1?256-2*corner:corner;
            g.blit(tex,x+dx,y+dy,dw,dh,u,v,sw,sh,256,256);
        }
    }
    private void popupButton(GuiGraphics g,ResourceLocation tex,int x,int y,int w,int h,int state){
        for(int ix=0;ix<2;ix++)for(int iy=0;iy<2;iy++)
            g.blit(tex,x+ix*w/2,y+iy*h/2,ix*(200-w/2),state*20+iy*(20-h/2),w/2,h/2,200,60);
    }
    private boolean closeButton(double x,double y){return x>=CLOSE_X&&x<CLOSE_X+CLOSE_SIZE&&y>=CLOSE_Y&&y<CLOSE_Y+CLOSE_SIZE;}
    private int supportedX(int i){return i<5?62+i*12:7+(i-5)*12;}
    private int supportedY(int i){return i<5?69:81;}
    private boolean supportedUpgrade(net.minecraft.world.item.ItemStack item){return r.upgradeType(item)>=6;}
    private net.minecraft.world.item.ItemStack supportedItem(int i){
        var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation("mekanism","upgrade_"+MEK_UPGRADES[i]));
        return item==null?net.minecraft.world.item.ItemStack.EMPTY:new net.minecraft.world.item.ItemStack(item);
    }
    private void installArrow(GuiGraphics g){
        final int x=134,y=37,w=10,h=14;
        g.blit(IN,x,y,0,0,w,h,30,14);
        if(progressSample<=0)return;
        float p=Math.min(1f,(progressSample+Math.min(1f,screenTicks-progressTick+renderPartial))/20f);
        float pixels=p*h;
        int completeRows=(int)pixels;
        if(completeRows>0)g.blit(IN,x,y,10,0,w,completeRows,30,14);
        float nextRow=pixels-completeRows;
        if(nextRow>0&&completeRows<h){
            g.pose().pushPose();
            g.pose().translate(x,y+completeRows,0);
            g.pose().scale(1,nextRow,1);
            g.blit(IN,0,0,10,completeRows,w,1,30,14);
            g.pose().popPose();
        }
    }
    void window(GuiGraphics g,int mx,int my){
        g.pose().pushPose();
        // Raise the window above base slots, but keep its contents below carried items and tooltips.
        g.pose().translate(windowX,windowY,320);
        g.pose().scale(1,1,.25f);
        RenderSystem.enableBlend();
        windowTexture(g,SHADOW,-3,-3,WINDOW_W+6,WINDOW_H+6,4);
        panel(g,WINDOW_W,WINDOW_H);
        popupButton(g,BUTTON,CLOSE_X,CLOSE_Y,CLOSE_SIZE,CLOSE_SIZE,closeButton(mx,my)?2:1);
        g.blit(CLOSE,CLOSE_X,CLOSE_Y,0,0,CLOSE_SIZE,CLOSE_SIZE,CLOSE_SIZE,CLOSE_SIZE);
        installArrow(g);
        g.blit(OUT,134,59,0,0,12,12,36,12);
        RenderSystem.disableBlend();
        String title=mek("upgrades");
        fit(g,title,Math.max(18,78-font.width(title)/2),6,118,0xff404040);
        windowTexture(g,HOLDER_PANEL,6,18,66,50,4);
        windowTexture(g,INNER_SCREEN,72,18,59,50,4);
        windowTexture(g,HOLDER_PANEL,6,68,125,26,4);
        g.fill(67,20,71,67,0xff4a4a4a);
        g.fill(68,21,70,26,0xffa4a4a4);
        fit(g,mek("upgrades.supported"),8,71,54,0xff303030);
        for(int i=0;i<MEK_UPGRADES.length;i++){
            int x=supportedX(i), y=supportedY(i);
            g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(.75f,.75f,1);
            var shown=supportedItem(i);
            g.renderItem(shown,0,0);g.pose().popPose();
            if(!supportedUpgrade(shown)){
                g.pose().pushPose();g.pose().translate(0,0,180);
                g.fill(x,y,x+12,y+12,0x805a5a5a);
                g.pose().popPose();
            }
        }
        int row=0;
        if(selected>=0&&r.slot(selected+6).isEmpty())selected=-1;
        for(int i=0;i<3;i++){
            var stack=r.slot(6+i);
            if(stack.isEmpty())continue;
            int y=ROW_TOP+ROW_HEIGHT*row++;
            boolean hovered=mx>=7&&mx<65&&my>=y&&my<y+ROW_HEIGHT;
            int style=i==selected?2:hovered?0:1;
            int color=UPGRADE_COLORS[i];
            RenderSystem.enableBlend();
            g.setColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,1);
            g.blit(ROW,7,y,0,style*ROW_HEIGHT,58,ROW_HEIGHT,58,36);
            g.setColor(1,1,1,1);
            RenderSystem.disableBlend();
            g.pose().pushPose();
            g.pose().translate(9,y+2,0);
            g.pose().scale(.5f,.5f,1);
            g.renderItem(stack,0,0);
            g.pose().popPose();
            fit(g,upgradeName(i),19,y+2,44,i==selected?0xffffffff:0xff171717);
        }
        if(selected<0)fit(g,mek("upgrades.no_selection"),74,21,54,0xff4fffa0);
        else{
            int slot=6+selected;
            fit(g,upgradeName(selected),74,21,54,0xff4fffa0);
            fit(g,Component.translatableWithFallback("gui.mekanism.upgrade.count","Amount: %s/%s",r.slot(slot).getCount(),Rules.limit(slot)).getString(),74,30,54,0xff4fffa0);
            String multiplier=upgradeEffect(selected);
            if(!multiplier.isEmpty())fit(g,Component.translatableWithFallback("gui.mekanism.upgrade.effect","Effect: %s",multiplier).getString(),74,39,54,0xff4fffa0);
        }
        boolean hot=mx>=73&&mx<129&&my>=54&&my<66;
        int green=selected<0?0xff237449:hot?0xff9affbf:0xff32ff85;
        popupButton(g,DIGITAL,73,54,56,12,selected<0?0:hot?2:1);
        fit(g,mek("upgrade.uninstall"),76,56,50,green);
        for(int i=0;i<2;i++){
            int y=19+i*55;
            box(g,134,y-1,18,18,0xff777777,true);
            var stack=menu.slots.get(9+i).getItem();
            if(stack.isEmpty()){
                RenderSystem.enableBlend();
                g.blit(SLOT,134,y-1,0,0,18,18,18,18);
                RenderSystem.disableBlend();
            }else{
                g.renderItem(stack,135,y);
                g.renderItemDecorations(font,stack,135,y);
            }
        }
        g.pose().popPose();
    }
    RigScreen(Panel m,Inventory inv,Component title){
        super(m,inv,title);r=m.rig;imageWidth=240;imageHeight=218;
    }
    void request(int action){Wire.NET.sendToServer(new Wire.Request(menu.containerId,action,name.getValue()));}
    static ResourceLocation gui(String path){return new ResourceLocation("mekanism","gui/"+path+".png");}
    static final ResourceLocation HOLDER=gui("holder_right"),BUTTON=gui("button"),BASE=gui("base");
    static final ResourceLocation[] RED={gui("redstone_control_disabled"),gui("redstone_control_high"),gui("redstone_control_low")};
    static final ResourceLocation PUBLIC=gui("public"),PRIVATE=gui("private");
    static final ResourceLocation UP=gui("upgrade"),CHECK=gui("button/checkmark"),DOWN=gui("button/down"),
        ON=gui("button/toggle"),OFF=gui("button/toggle_flipped");
    Button add(int x,int y,int w,int a){
        return addRenderableWidget(new Button(leftPos+x,topPos+y,w,18,Component.empty(),
            b->{if(a==-1)drop=!drop;else request(a);},label->label.get()){
            public void renderWidget(GuiGraphics g,int mx,int my,float pt){
                boolean lit=a==12?isHovered:isHoveredOrFocused();
                int bx=getX(),by=getY(),v=!active&&a!=21?0:lit?40:20;
                RenderSystem.enableBlend();
                if(a==1||a==2||a==21){
                    if(a==1)g.setColor(1f,.22f,.30f,1);
                    if(a==21)g.setColor(1f,.68f,.44f,1);
                    g.blit(HOLDER,bx-4,by-4,0,0,26,4,26,9);
                    g.blit(HOLDER,bx-4,by,26,18,0f,4f,26,1,26,9);
                    g.blit(HOLDER,bx-4,by+18,0,5,26,4,26,9);
                    g.setColor(1,1,1,1);
                }
                for(int i=0;i<2;i++)for(int j=0;j<2;j++)
                    g.blit(BUTTON,bx+i*w/2,by+j*9,i*(200-w/2),v+j*11,w/2,9,200,60);
                var icon=switch(a){
                    case 1->RED[r.mode];case 2->UP;case 21->r.publicAccess?PUBLIC:PRIVATE;case 12->CHECK;case -1->DOWN;
                    default->r.enabled?ON:OFF;
                };
                int size=a==12?12:a==-1?14:18;
                if(a==2&&menu.upgrades)g.setColor(.42f,.42f,.42f,1);
                if(a==12&&!isHovered)g.setColor(.60f,.70f,.68f,1);
                g.blit(icon,bx+(a==-1?w-16:(w-size)/2),by+(18-size)/2,0,0,size,size,size,size);
                g.setColor(1,1,1,1);
                RenderSystem.disableBlend();
                if(a==-1)g.drawString(font,getMessage(),bx+6,by+5,active?0xffffffff:0xffaaaaaa);
            }
        });
    }
    protected void init(){
        super.init();
        moveUpgradeWindow(rememberedWindowX,rememberedWindowY);
        name=addRenderableWidget(new EditBox(font,leftPos+10,topPos+90,104,14,tr("recipient","")));
        name.setMaxLength(16);name.setHint(tr("recipient",""));
        coin=add(COIN_X,COIN_Y,COIN_WIDTH,-1);run=add(214,88,18,0);
        mods=add(244,10,18,2);security=add(244,37,18,21);red=add(244,182,18,1);apply=add(117,88,18,12);
        apply.setMessage(tr("apply"));
        mods.setMessage(tr("upgrades"));
        initial=true;update();
    }
    void update(){
        if(initial&&!r.name.isEmpty()){name.setValue(r.name);initial=false;}
        if(progressSample!=menu.progress){progressSample=menu.progress;progressTick=screenTicks;}
        mods.visible=true;
        security.setMessage(accessName());
        security.setTooltip(Tooltip.create(Component.translatable("tooltip.mekanism.security",
            accessName().copy().withStyle(r.publicAccess?net.minecraft.ChatFormatting.GREEN:net.minecraft.ChatFormatting.RED))));
        security.active=menu.canManageSecurity&&!menu.upgrades;
        run.setMessage(tr(r.enabled?"stop":"start"));
        run.setTooltip(Tooltip.create(run.getMessage()));
        coin.setMessage(Component.literal(Rules.COINS[r.coin]));
        red.setMessage(tr("mode"+r.mode));
        red.setTooltip(Tooltip.create(tr("mode"+r.mode)));
        mods.active=!menu.upgrades;
        mods.setTooltip(menu.upgrades?null:Tooltip.create(tr("upgrades")));
        apply.visible=!menu.upgrades;
        if(menu.upgrades){
            security.setTooltip(null);run.setTooltip(null);red.setTooltip(null);
        }
        if(r.enabled||menu.upgrades)drop=false;
        if(menu.upgrades){name.setFocused(false);setFocused(null);}
        else{selected=-1;movingWindow=false;}
        run.active=red.active=!menu.upgrades;
        name.setEditable(!r.enabled&&!menu.upgrades);
        coin.active=apply.active=!r.enabled&&!menu.upgrades;
    }
    protected void containerTick(){screenTicks++;name.tick();}
    public boolean keyPressed(int key,int scan,int mods){
        if(menu.upgrades&&key==256){request(2);return true;}
        if(name.isFocused()&&key!=256){
            if(key==257)request(12);
            else name.keyPressed(key,scan,mods);
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    private String upgradeEffect(int type){
        int n=r.upgrades(6+type);
        int percent=switch(type){
            case 0->100+n*Rules.speed.get();
            case 1->Math.max(1,100-n*Rules.saving.get());
            default->0;
        };
        return type==2?"":java.math.BigDecimal.valueOf(percent,2).stripTrailingZeros().toPlainString()+"x";
    }
    private int upgradeAt(double x,double y){
        if(x<7||x>=65||y<ROW_TOP||y>=ROW_TOP+3*ROW_HEIGHT)return -1;
        int row=(int)(y-ROW_TOP)/ROW_HEIGHT;
        for(int i=0;i<3;i++)if(!r.slot(i+6).isEmpty()&&row--==0)return i;
        return -1;
    }
    public boolean mouseClicked(double x,double y,int b){
        if(menu.upgrades){
            double u=x-leftPos-windowX,v=y-topPos-windowY;
            if(closeButton(u,v)){if(b==0)request(2);return true;}
            if(b==0&&u>=0&&u<WINDOW_W&&v>=0&&v<18){movingWindow=true;dragX=u;dragY=v;return true;}
            if(u>=73&&u<129&&v>=54&&v<66&&selected>=0){
                if(b==0)request((hasShiftDown()?33:30)+selected);return true;
            }
            if(u>=6&&u<72&&v>=18&&v<68){
                if(b==0)selected=upgradeAt(u,v);
                return true;
            }
            if(u>=0&&u<WINDOW_W&&v>=0&&v<WINDOW_H
                &&!(u>=134&&u<152&&(v>=18&&v<36||v>=73&&v<91)))return true;
        }
        if(drop){
            int i=coinAt(x,y);
            if(b==0&&i>=0)request(3+i);
            drop=false;return true;
        }
        return super.mouseClicked(x,y,b);
    }
    void box(GuiGraphics g,int x,int y,int w,int h,int fill,boolean inset){
        g.fill(x,y,x+w,y+h,inset?0xff444b54:0xfff0f3f5);
        g.fill(x+1,y+1,x+w,y+h,inset?0xffeff5f5:0xff424952);
        g.fill(x+1,y+1,x+w-1,y+h-1,fill);
    }
    protected void renderBg(GuiGraphics g,float pt,int mx,int my){
        g.pose().pushPose();g.pose().translate(leftPos,topPos,0);
        RenderSystem.enableBlend();
        panel(g,240,218);
        RenderSystem.disableBlend();
        box(g,7,16,10,61,0xff15242b,true);
        int height=(int)Math.min(57,57L*r.io.energy/r.capacity());
        g.fill(9,75-height,15,75,0xff42d780);g.fill(10,75-height,11,75,0xff9bf3ab);
        for(int y=23;y<75;y+=7)g.fill(9,y,12,y+1,0x990c2424);
        box(g,89,16,144,61,0xff152329,true);
        for(var slot:menu.slots)if(slot.isActive()&&slot.index!=9&&slot.index!=10)box(g,slot.x-1,slot.y-1,18,18,0xff777777,true);
        g.pose().popPose();
    }
    void fit(GuiGraphics g,String text,int x,int y,int max,int color){
        float scale=Math.min(1f,(float)max/Math.max(1,font.width(text)));
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(scale,scale,1);
        g.drawString(font,text,0,0,color,false);g.pose().popPose();
    }
    protected void renderLabels(GuiGraphics g,int x,int y){
        String heading=title.getString();
        fit(g,heading,Math.max(8,(imageWidth-font.width(heading))/2),5,224,r.asic()?0xff805817:0xff21633d);
        fit(g,playerInventoryTitle.getString(),39,127,155,0xff454545);
        int color=r.status==5?0xff095b38:r.status>=3?0xff885100:0xff872424;
        fit(g,tr("state"+Math.max(0,r.status)).getString(),9,108,220,color);
        if(menu.queued)fit(g,tr("pending").getString(),9,117,220,0xff543e26);
        int count=r.count;
        var rate=Yield.hourly(Rules.rate(r.coin),r.hash);
        String hour=tr("hour").getString();
        String[] lines={java.math.BigDecimal.valueOf(r.hash,2).stripTrailingZeros().toPlainString()+" MH/s"+(r.asic()?"":"     "+count+"/6 "+(r.serverRack()?tr("modules").getString():"GPU")),
            (r.status==5?r.power:0)+" FE/t",
            Yield.show(rate,r.coin)+" "+Rules.COINS[r.coin]+hour,
            Client.usd(r.coin,rate)+" USDT"+hour,tr("next",Math.max(0,Rules.seconds.get()-r.progress/20)).getString()};
        for(int i=0;i<5;i++)fit(g,lines[i],95,20+11*i,132,i==2?0xff73f5b1:0xffcee0ea);
        int c=!name.getValue().equalsIgnoreCase(r.name)?0xff606a72:new int[]{0xffbb2626,0xffecbd38,0xff149955}[menu.online];
        fit(g,run.getMessage().getString(),150,93,61,0xff29333f);
        g.fill(138,94,144,100,c);
        if(r.asic()){
            g.pose().pushPose();
            g.pose().translate(42,41,0);
            g.pose().scale(1.75f,1.75f,1);
            g.renderItem(new net.minecraft.world.item.ItemStack(r.getBlockState().getBlock()),0,0);
            g.pose().popPose();
        }
        if(menu.upgrades)window(g,x-leftPos-windowX,y-topPos-windowY);
    }
    public void render(GuiGraphics g,int mx,int my,float pt){
        renderPartial=pt;
        renderBackground(g);super.render(g,mx,my,pt);
        if(menu.upgrades){
            int u=mx-leftPos-windowX,v=my-topPos-windowY;
            int index=upgradeAt(u,v);
            if(index>=0){
                int slot=6+index;
                g.renderComponentTooltip(font,List.of(Component.literal(upgradeName(index)),
                    Component.translatable("gui.mekanism.upgrades.amount",r.slot(slot).getCount(),Rules.limit(slot))),mx,my);
            }else if(closeButton(u,v)){
                g.renderTooltip(font,Component.translatableWithFallback("gui.mekanism.close","Close"),mx,my);
            }else if(u>=7&&u<122&&v>=69&&v<93){
                for(int i=0;i<MEK_UPGRADES.length;i++)if(u>=supportedX(i)&&u<supportedX(i)+12&&v>=supportedY(i)&&v<supportedY(i)+12){
                    var shown=supportedItem(i);
                    var title=shown.getHoverName().copy().withStyle(net.minecraft.ChatFormatting.YELLOW);
                    Component heading=supportedUpgrade(shown)?title:Component.translatableWithFallback(
                        "gui.mekanism.upgrade.not_supported","%s (Not Supported)",title).withStyle(net.minecraft.ChatFormatting.RED);
                    var desc=Component.translatable("upgrade.mekanism."+MEK_UPGRADES[i]+".description");
                    g.renderComponentTooltip(font,List.of(heading,desc),mx,my);break;
                }
            }
            else if(u>=73&&u<129&&v>=54&&v<66)g.renderTooltip(font,Component.translatable("gui.mekanism.upgrade.uninstall.tooltip"),mx,my);
            else renderTooltip(g,mx,my);
        }else if(drop){
            g.pose().pushPose();g.pose().translate(leftPos+COIN_X,topPos+COIN_LIST_Y,450);
            int hot=coinAt(mx,my),listHeight=COIN_ROW_HEIGHT*Rules.COINS.length;
            for(int i=0;i<Rules.COINS.length;i++){
                int y=i*COIN_ROW_HEIGHT;
                g.fill(0,y,COIN_WIDTH,y+COIN_ROW_HEIGHT,i==hot?0xff31535b:i==r.coin?0xff223d43:0xff17242b);
                g.drawString(font,Rules.COINS[i],6,y+3,i==r.coin?0xff95e6ce:0xffe6f4fb,false);
            }
            g.renderOutline(0,0,COIN_WIDTH,listHeight,0xff427a70);
            g.pose().popPose();
        }else if(isHovering(7,16,10,61,mx,my)){
            int cap=r.capacity(),e=r.io.energy;
            g.renderComponentTooltip(font,List.of(Component.literal(e+" / "+cap+" FE"),Component.literal((r.status==5?r.power:0)+" FE/t"),Component.literal(100L*e/cap+"%")),mx,my);
        }else renderTooltip(g,mx,my);
    }
}