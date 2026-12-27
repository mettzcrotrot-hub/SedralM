package dev.manipulator;
import java.util.*;
import java.util.concurrent.CompletionStage;
import java.lang.reflect.Method;

/** The store, updates and pending tasks, reached through Hotwire's public API. */
public class HotwireApiCalls {
  public static class Row { String id="", title="", note=""; }
  static volatile List<Row> store=List.of(), updates=List.of();
  static volatile String message="";
  static volatile Object pending; // an add request or change plan waiting for the player's answer

  static Object call(Object target,Class<?> type,String name,Object... args) throws Exception {
    for(Method m:type.getMethods())
      if(m.getName().equals(name)&&m.getParameterCount()==args.length){ m.setAccessible(true); return m.invoke(target,args); }
    throw new NoSuchMethodException(name);
  }
  static Object on(Object o,String name,Object... args) throws Exception { return call(o,o.getClass(),name,args); }
  static Object api(String name,Object... args) throws Exception {
    Class<?> t=HotwireBridge.type(); return call(HotwireBridge.api(),t,name,args);
  }
  static String read(Object o,String... names){ Object v=HotwireBridge.get(o,names); return v==null?"":v.toString(); }
  private static Iterable<?> list(Object o,String... names){
    if(o instanceof Iterable<?> i) return i;
    Object v=HotwireBridge.get(o,names);
    return v instanceof Iterable<?> i?i:List.of();
  }
  private static void fail(Throwable t){ message="Hotwire call failed: "+t.getClass().getSimpleName(); }

  /** Hotwire asks that its prompt is shown before anything is changed. */
  static boolean accepted(){
    try{
      api("showPrompt");
      if(api("findOpeningPrompt")==null) return true;
      message="Accept Hotwire's prompt, then click again";
    }catch(Throwable t){ fail(t); }
    return false;
  }
  private static void then(Object future,java.util.function.Consumer<Object> use){
    ((CompletionStage<?>)future).whenComplete((r,e)->{
      if(e!=null) message="Hotwire could not finish that";
      else try{ use.accept(r); }catch(Throwable t){ fail(t); }
    });
  }
  static void search(String words){
    try{
      message="Searching...";
      Class<?> query=Class.forName(HotwireBridge.type().getPackageName()+".StoreQuery");
      then(api("searchStore",call(null,query,"of",words)),page->{
        List<Row> out=new ArrayList<>();
        for(Object o:list(page,"getProjects","projects","getResults","results","getHits","hits","getEntries","entries")){
          Object p=HotwireBridge.get(o,"getProject","project"); if(p==null) p=o;
          Row r=new Row(); r.id=read(p,"getSlug","slug","getId","id"); r.title=read(p,"getTitle","title","getName","name");
          if(!r.id.isEmpty()) out.add(r);
        }
        store=out; message=out.isEmpty()?"No results to show":"";
      });
    }catch(Throwable t){ fail(t); }
  }
  static void add(String id){
    if(!accepted()) return;
    try{ message="Asking Hotwire..."; then(api("requestAdd",id,""),r->{ pending=r; message=""; }); }catch(Throwable t){ fail(t); }
  }
  static void check(){
    try{
      message="Checking for updates...";
      then(api("checkUpdates"),found->{
        List<Row> out=new ArrayList<>();
        for(Object o:list(found,"updates","getUpdates")){
          Row r=new Row(); r.id=read(o,"id","getId"); r.title=read(o,"name","getName");
          r.note=read(o,"newVersion","getNewVersion"); if(!r.id.isEmpty()) out.add(r);
        }
        updates=out;
        String why=read(found,"failure","getFailure");
        message=!why.isEmpty()?why:out.isEmpty()?"Everything is up to date":"";
      });
    }catch(Throwable t){ fail(t); }
  }
  static void update(List<String> ids){
    if(ids.isEmpty()||!accepted()) return;
    try{
      Class<?> request=Class.forName(HotwireBridge.type().getPackageName()+".ChangeRequest");
      Object change=null;
      for(var c:request.getConstructors()) if(c.getParameterCount()==5) change=c.newInstance(List.of(),List.of(),ids,List.of(),List.of());
      message="Planning...";
      then(api("planChange",change),r->{ pending=r; message=""; });
    }catch(Throwable t){ fail(t); }
  }
  static void answer(String method){
    Object waiting=pending; pending=null;
    try{
      Object result=on(waiting,method);
      if(result instanceof CompletionStage<?>){ message="Working..."; then(result,r->{ message=read(r,"message","getMessage"); HotwireBridge.stale=true; }); }
    }catch(Throwable t){ fail(t); }
  }
  static List<Row> waitingTasks(){
    List<Row> out=new ArrayList<>();
    try{
      for(Object o:(Iterable<?>)api("getPendingTasks")){
        Row r=new Row(); r.id=read(o,"id","getId","modId","getModId");
        r.title=read(o,"name","getName","title","getTitle"); if(r.title.isEmpty()) r.title=o.toString();
        out.add(r);
      }
    }catch(Throwable t){ fail(t); }
    return out;
  }
  static void cancel(String id){ try{ api("cancelPendingTask",id); }catch(Throwable t){ fail(t); } }
}
