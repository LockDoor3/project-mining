package com.sss.mining;

import java.lang.reflect.*;
import java.util.*;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.MinecraftServer;

// Project Crypto Exchange 1.0.1. All mutable accounting stays on its own journal worker.
final class Payout {
    static final String PKG="com.sss.projectecrypto.economy.";
    static UUID id(String key){return UUID.nameUUIDFromBytes(("project_mining:"+key).getBytes(StandardCharsets.UTF_8));}
    static CompletableFuture<BigDecimal> submit(MinecraftServer server,UUID user,String symbol,BigDecimal paid,BigDecimal due){
        try {
            var get=Class.forName(PKG+"EconomyLifecycle").getDeclaredMethod("get",MinecraftServer.class);
            get.setAccessible(true);
            Object world=get.invoke(null,server);
            if(world==null)throw new IllegalStateException("Exchange offline");
            Class<?> task=Class.forName(PKG+"WorldEconomy$Task");
            Object job=Proxy.newProxyInstance(task.getClassLoader(),new Class<?>[]{task},(p,m,a)->{
                if(!m.getName().equals("run"))return switch(m.getName()){
                    case "equals"->p==a[0];case "hashCode"->System.identityHashCode(p);default->"Project Mining";};
                var markets=world.getClass().getDeclaredField("markets");
                markets.setAccessible(true);
                Object market=markets.get(world);
                var type=Class.forName(PKG+"MarketAsset");
                Object supply=market.getClass().getMethod("supply",type).invoke(market,type.getField(symbol).get(null));
                BigDecimal limit=supply==null?null:(BigDecimal)supply.getClass().getMethod("circulating").invoke(supply);
                return credit(a[0],user,symbol,paid,due,limit);
            });
            return ((CompletableFuture<?>)world.getClass().getMethod("submit",task).invoke(world,job)).thenApply(BigDecimal.class::cast);
        } catch(Exception e){return CompletableFuture.failedFuture(e);}
    }

    // One idempotent transfer per cumulative checkpoint. No changes to the recipient's USDT.
    static BigDecimal credit(Object book,UUID user,String symbol,BigDecimal paid,BigDecimal due,BigDecimal limit)throws Exception{
        var cls=book.getClass();
        var assetType=Class.forName(PKG+"MarketAsset");
        Object asset=assetType.getField(symbol).get(null);
        var op=Class.forName(PKG+"UsdtLedger$Operation");
        var uuid=UUID.class;var money=BigDecimal.class;
        var apply=cls.getMethod("apply",uuid,op,uuid,uuid,money);
        var buy=cls.getDeclaredMethod("spotTrade",uuid,uuid,assetType,boolean.class,money,money,money);
        var send=cls.getDeclaredMethod("transferAsset",uuid,uuid,uuid,assetType,money);
        var supply=cls.getDeclaredMethod("requireSpotSupply",assetType,money,money);
        var entries=cls.getDeclaredField("entries");
        buy.setAccessible(true);send.setAccessible(true);supply.setAccessible(true);entries.setAccessible(true);
        UUID issuer=id("issuer:"+user+":"+symbol);
        if(issuer.equals(user))throw new IllegalStateException("Invalid issuer");
        String base=user+":"+symbol+":"+paid.stripTrailingZeros().toPlainString();
        UUID fund=id(base+":fund"),purchase=id(base+":issue"),transfer=id(base+":send");
        synchronized(book){
            Map<?,?> journal=(Map<?,?>)entries.get(book);
            Object sent=journal.get(transfer);
            if(sent!=null)return (BigDecimal)sent.getClass().getMethod("amount").invoke(sent);
            Object bought=journal.get(purchase);
            if(bought!=null){
                String detail=(String)bought.getClass().getMethod("details").invoke(bought);
                due=new BigDecimal(detail.split(":")[1]);
            }else{
                // Exchange has no mint operation. Fund only the technical account at the trade minimum.
                // Five USDT plus the smallest rounding unit, consumed entirely by the matching purchase.
                BigDecimal cost=new BigDecimal("5.00000001");
                BigDecimal price=new BigDecimal("5.000000005").divide(due,32,RoundingMode.DOWN);
                if(price.multiply(due).setScale(8,RoundingMode.CEILING).compareTo(cost)!=0)throw new ArithmeticException();
                supply.invoke(book,asset,due,limit);
                apply.invoke(book,fund,op.getField("GIVE").get(null),issuer,null,cost);
                buy.invoke(book,purchase,issuer,asset,true,due,price,limit);
            }
            send.invoke(book,transfer,issuer,user,asset,due);
            return due;
        }
    }
}
