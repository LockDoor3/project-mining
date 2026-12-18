package com.sss.mining;

import net.minecraftforge.common.ForgeConfigSpec;
import java.math.*;

final class Rules {
    static final int ASIC_FE=200;
    static int asicHash(){return hash[3].get()+20;}
    static final String[] GPUS={"rtx_2060_ti","rtx_3060_ti","rtx_3090_ti","rtx_4090_ti","rtx_5090_ti","cmp_170hx"};
    static final String[] COINS={"BTC","ETH","BNB","SOL","XRP","DOGE","TRX","ADA","AVAX"};
    static final String[] UPGRADES={"upgrade_speed","upgrade_energy","upgrade_muffling"};
    private static final ForgeConfigSpec.Builder B=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.IntValue[] hash=new ForgeConfigSpec.IntValue[6],fe=hash.clone(),life=hash.clone();
    static final ForgeConfigSpec.ConfigValue<?>[] rates=new ForgeConfigSpec.ConfigValue<?>[9];
    static ForgeConfigSpec.IntValue val(String k,int d,int min,int max){return B.defineInRange(k,d,min,max);}
    static final ForgeConfigSpec.IntValue buffer=val("buffer",10000,1,1000000000),base=val("rigFE",20,0,100000),
        seconds=val("intervalSeconds",10,1,3600),spread=val("variationPercent",5,0,50),
        speed=val("speedPercent",1,0,10),saving=val("savingPercent",1,0,10),
        maxSpeed=val("speedLimit",64,0,64),maxEnergy=val("energyLimit",64,0,64);
    static final ForgeConfigSpec SPEC;
    static {
        int[] h={32,48,72,108,162,243},w={100,150,225,330,550,750},hours={6,12,24,48,72,168};
        for(int i=0;i<6;i++){
            B.push(GPUS[i]);
            hash[i]=val("mh",h[i],1,100000);
            fe[i]=val("fe",w[i],1,1000000);
            life[i]=val("seconds",hours[i]*3600,1,100000000);
            B.pop();
        }
        B.push("coinsPerHourAt32MH");
        String[] defaults={"0.01","0.333333333333333333","1.666666666666666667","6.666666666666666667","500","5000","4000","1666.666666666666666667","40"};
        for(int i=0;i<9;i++)rates[i]=B.define(COINS[i],defaults[i],x->x instanceof String s &&
            s.matches("[0-9]{1,8}([.][0-9]{1,18})?") && new BigDecimal(s).signum()>0);
        B.pop();
        SPEC=B.build();
    }
    static BigDecimal rate(int coin){return new BigDecimal((String)rates[coin].get());}
    static int limit(int slot){return slot<6?1:slot==6?maxSpeed.get():slot==7?maxEnergy.get():1;}
}