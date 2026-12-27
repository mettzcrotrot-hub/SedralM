package dev.manipulator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import java.util.*;
/** When FPS stays low, finds the most crowded kind of harmless clutter and stops drawing it for a while. */
public class LagGuard {
  private static Object hidden;
  private static String label="";
  private static int count, ticks, slow;
  private static long until;

  private static boolean clutter(Entity e){
    return e instanceof AnimalEntity||e instanceof ItemEntity||e instanceof ExperienceOrbEntity||e instanceof ArmorStandEntity;
  }
  public static boolean hide(Entity e,double distanceSq){
    return hidden!=null&&distanceSq>64&&System.currentTimeMillis()<until&&clutter(e)&&e.getType()==hidden;
  }
  public static String status(){
    long left=(until-System.currentTimeMillis()+999)/1000;
    return hidden!=null&&left>0?"Hiding "+count+" x "+label+" ("+left+"s)":"";
  }
  public static void tick(MinecraftClient mc){
    if(++ticks%20!=0) return;
    try{
      if(!Config.on("Lag Guard")||mc.world==null){ hidden=null; slow=0; return; }
      if(System.currentTimeMillis()<until&&hidden!=null) return;
      hidden=null;
      slow=mc.getCurrentFps()<Config.INSTANCE.lagFps?slow+1:0;
      if(slow<3) return;
      Map<Object,Integer> totals=new HashMap<>(); Map<Object,Entity> sample=new HashMap<>();
      for(Entity e:mc.world.getEntities()) if(clutter(e)){
        Object type=e.getType(); totals.merge(type,1,Integer::sum); sample.putIfAbsent(type,e);
      }
      int best=19; Object worst=null;
      for(var entry:totals.entrySet()) if(entry.getValue()>best){ best=entry.getValue(); worst=entry.getKey(); }
      if(worst==null) return;
      label=sample.get(worst).getType().getName().getString();
      count=best; hidden=worst; slow=0;
      until=System.currentTimeMillis()+Config.INSTANCE.lagSeconds*1000L;
    }catch(Throwable t){ hidden=null; }
  }
}
