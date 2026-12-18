package com.sss.mining;

import java.math.BigDecimal;
import java.util.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.*;

// Unsettled production only. No spending, exchange orders or independent wallets.
final class Claims extends SavedData {
    private final CompoundTag data;
    private record Key(UUID user,String asset){}
    private final Set<Key> busy=new HashSet<>();
    private final Set<Key> failed=new HashSet<>();
    private final Map<Key,Long> retry=new LinkedHashMap<>();
    private Claims(CompoundTag t){
        data=t;
        for(String name:t.getAllKeys())if(t.contains(name,10)){
            try{
                UUID id=UUID.fromString(name);
                for(String coin:Rules.COINS)enqueue(new Key(id,coin));
            }catch(IllegalArgumentException ignored){}
        }
    }
    private BigDecimal number(Key k,String prefix){
        return Rig.decimal(data.getCompound(k.user.toString()).getString(prefix+k.asset));
    }
    private BigDecimal pending(Key k){return number(k,"").subtract(number(k,"Paid_"));}
    boolean pending(UUID user,String asset){return user!=null&&pending(new Key(user,asset)).signum()>0;}
    private void enqueue(Key k){
        if(!busy.contains(k)&&pending(k).signum()>0)retry.putIfAbsent(k,0L);
    }
    void flush(MinecraftServer server){
        long tick=server.overworld().getGameTime();
        var jobs=new ArrayList<Key>();
        for(var e:retry.entrySet()){
            if(jobs.size()+busy.size()>=16)break;
            if(tick>=e.getValue())jobs.add(e.getKey());
        }
        for(Key k:jobs){
            retry.remove(k);busy.add(k);
            BigDecimal paid=number(k,"Paid_");
            Payout.submit(server,k.user,k.asset,paid,pending(k)).whenComplete((sent,error)->server.execute(()->{
                busy.remove(k);
                if(error!=null){
                    if(failed.add(k))com.mojang.logging.LogUtils.getLogger().warn("Mining payout queued for {} {}",k.user,k.asset,error);
                    retry.put(k,tick+600);return;
                }
                failed.remove(k);
                data.getCompound(k.user.toString()).putString("Paid_"+k.asset,paid.add(sent).toPlainString());
                setDirty();enqueue(k);
            }));
        }
    }
    static Claims get(MinecraftServer s){
        return s.overworld().getDataStorage().computeIfAbsent(Claims::new,()->new Claims(new CompoundTag()),Mining.ID+"_claims");
    }
    public CompoundTag save(CompoundTag out){return out.merge(data);}
    void remember(com.mojang.authlib.GameProfile p){
        data.putUUID("user_"+p.getName().toLowerCase(java.util.Locale.ROOT),p.getId());setDirty();
    }
    UUID known(String name){
        String key="user_"+name.toLowerCase(java.util.Locale.ROOT);
        return data.hasUUID(key)?data.getUUID(key):null;
    }
    void record(UUID rig,long seq,UUID payee,int coin,BigDecimal value){
        String key="rig_"+rig;
        if(seq<=data.getLong(key))return;
        var t=data.getCompound(payee.toString());
        String asset=Rules.COINS[coin];
        t.putString(asset,Rig.decimal(t.getString(asset)).add(value).toPlainString());
        var history=t.getList("History",10);
        var row=new CompoundTag();
        row.putLong("Time",System.currentTimeMillis());row.putInt("Coin",coin);row.putString("Amount",value.toPlainString());
        history.add(0,row);
        if(history.size()>100)history.remove(100);
        t.put("History",history);data.put(payee.toString(),t);data.putLong(key,seq);enqueue(new Key(payee,asset));
        setDirty();
    }
    CompoundTag view(UUID user){var t=data.getCompound(user.toString()).copy();
        for(String asset:Rules.COINS)if(pending(user,asset))t.putBoolean("Queued",true);
        return t;}
}
