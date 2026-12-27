package dev.manipulator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import java.util.*;
/** Draws fewer dropped items: hidden past 9 blocks, back inside 7, and at most 3 of a kind per block. */
public class FastItems {
  private static final Set<Entity> far=Collections.newSetFromMap(new WeakHashMap<>());
  private static Set<Entity> extra=Set.of();
  private static int ticks;

  public static boolean hide(Entity e,double distanceSq){
    if(!(e instanceof ItemEntity)||!Config.on("Fast Items")) return false;
    if(distanceSq>81) far.add(e); else if(distanceSq<49) far.remove(e);
    return far.contains(e)||extra.contains(e);
  }
  public static void tick(MinecraftClient mc){
    if(++ticks%10!=0) return;
    try{
      if(!Config.on("Fast Items")||mc.world==null){ extra=Set.of(); return; }
      Map<String,Integer> seen=new HashMap<>(); Set<Entity> out=new HashSet<>();
      for(Entity e:mc.world.getEntities()){
        if(!(e instanceof ItemEntity item)) continue;
        String key=e.getBlockX()+","+e.getBlockY()+","+e.getBlockZ()+","+System.identityHashCode(item.getStack().getItem());
        if(seen.merge(key,1,Integer::sum)>3) out.add(e);
      }
      extra=out;
    }catch(Throwable t){ extra=Set.of(); }
  }
}
