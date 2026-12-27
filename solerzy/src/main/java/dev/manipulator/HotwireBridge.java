package dev.manipulator;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletionStage;
import net.fabricmc.loader.api.FabricLoader;

/** Talks to Hotwire's public API by reflection, so the client still loads without Hotwire. */
public class HotwireBridge {
  public static class Mod { String id, name, blocked; boolean switchable; Boolean on; }
  static volatile String status="";
  static volatile boolean busy, stale=true;
  private static Class<?> type;
  private static List<Mod> cache=new ArrayList<>();
  private static long loadedAt;

  static boolean present(){ return FabricLoader.getInstance().isModLoaded("hotwire"); }

  static Class<?> type() throws Exception {
    if(type!=null) return type;
    for(var mod:FabricLoader.getInstance().getAllMods()){
      if(!mod.getMetadata().getId().contains("hotwire")) continue;
      for(Path root:mod.getRootPaths()){
        try(var files=Files.walk(root)){
          var hit=files.filter(f->f.toString().endsWith("/HotwireApi.class")).findFirst();
          if(hit.isPresent()){
            String n=root.relativize(hit.get()).toString().replace('/','.');
            return type=Class.forName(n.substring(0,n.length()-6));
          }
        }
      }
    }
    throw new ClassNotFoundException("HotwireApi");
  }
  static Object api() throws Exception { return type().getMethod("getInstance").invoke(null); }
  static Object get(Object o,String... names){
    for(String n:names) try{ Method m=o.getClass().getMethod(n); m.setAccessible(true); return m.invoke(o); }catch(Exception ignored){}
    return null;
  }

  static List<Mod> mods(){
    long now=System.currentTimeMillis();
    if(!stale&&now-loadedAt<2000) return cache;
    stale=false; loadedAt=now;
    try{
      List<Mod> out=new ArrayList<>();
      for(Object o:(Iterable<?>)type().getMethod("getMods").invoke(api())){
        Mod m=new Mod();
        Object id=get(o,"getId","id"), name=get(o,"getName","name"), why=get(o,"getBlocked","blocked");
        if(id==null) continue;
        m.id=id.toString(); m.name=name==null?m.id:name.toString(); m.blocked=why==null?"":why.toString();
        m.switchable=!Boolean.FALSE.equals(get(o,"isSwitchable","switchable","getSwitchable"));
        if(get(o,"isOn","on","isEnabled","enabled") instanceof Boolean b) m.on=b;
        else if(get(o,"isOff","off","isDisabled","disabled") instanceof Boolean b) m.on=!b;
        out.add(m);
      }
      out.sort((a,b)->a.name.compareToIgnoreCase(b.name));
      cache=out;
    }catch(Throwable t){ status="Could not read Hotwire's mod list"; }
    return cache;
  }

  static void set(Mod mod,boolean on){
    if(busy) return;
    try{
      Object api=api();
      type().getMethod("showPrompt").invoke(api);
      if(type().getMethod("findOpeningPrompt").invoke(api)!=null){ status="Accept Hotwire's prompt, then click again"; return; }
      Object future=type().getMethod(on?"turnOn":"turnOff",List.class).invoke(api,List.of(mod.id));
      busy=true; status="Switching "+mod.name+"...";
      ((CompletionStage<?>)future).whenComplete((r,e)->{
        busy=false; stale=true;
        Object msg=r==null?null:get(r,"message","getMessage");
        status=e!=null?"Switch failed, check the log":msg!=null&&!msg.toString().isEmpty()?msg.toString():String.valueOf(r==null?"":get(r,"kind","getKind"));
      });
    }catch(Throwable t){ busy=false; status="Hotwire call failed: "+t.getClass().getSimpleName(); }
  }

  static void open(){
    try{ type().getMethod("openScreen").invoke(api()); }
    catch(Throwable t){ status="Could not open Hotwire"; }
  }
}
