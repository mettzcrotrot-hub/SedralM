package dev.manipulator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;
import java.util.*;
import org.lwjgl.glfw.GLFW;

public class HotwireScreen extends Screen {
  static final String[] PAGES={"MODS","STORE","UPDATES","PENDING"};
  static final int CARD=0xFF1D1F26, HOVER=0xFF2C2F39, GREY=0xFF9A9DA6, WHITE=0xFFFFFFFF, GREEN=0xFF3F9B4B, RED=0xFFA83A3A;
  private static int page;
  private static String words="";
  private int scroll, mx, my;
  private final Screen parent;
  private final List<int[]> boxes=new ArrayList<>();
  private final List<Runnable> actions=new ArrayList<>();
  public HotwireScreen(Screen parent){ super(Text.literal("Hotwire")); this.parent=parent; }
  private void text(DrawContext g,String s,int x,int y,int c){ g.drawTextWithShadow(textRenderer,s,x,y,c); }
  private static String cut(String s,int n){ return s.length()>n?s.substring(0,n-1)+".":s; }
  private void button(DrawContext g,String s,int x,int y,int w,int h,int color,Runnable r){
    boxes.add(new int[]{x,y,w,h}); actions.add(r);
    boolean over=mx>=x&&mx<x+w&&my>=y&&my<y+h;
    Ui.round(g,x,y,w,h,5,over?Ui.mix(color,WHITE,0.12f):color);
    g.drawCenteredTextWithShadow(textRenderer,s,x+w/2,y+(h-8)/2,WHITE);
  }
  public void renderBackground(DrawContext g,int x,int y,float d){ g.fill(0,0,width,height,0x99000000); }
  public void render(DrawContext g,int mouseX,int mouseY,float d){
    mx=mouseX; my=mouseY; boxes.clear(); actions.clear();
    int w=Math.min(440,width-12), h=Math.min(250,height-12);
    int x=(width-w)/2, y=(height-h)/2, accent=HudRender.accent();
    Ui.round(g,x,y,w,h,10,0xF5121318);
    Ui.logo(g,x+8,y+6);
    text(g,"\u00a7lSOLERZY",x+33,y+8,WHITE);
    text(g,"HOTWIRE",x+33,y+18,accent);
    for(int i=0;i<PAGES.length;i++){ int p=i; button(g,PAGES[i],x+w-278+i*62,y+7,60,18,page==i?accent:CARD,()->open(p)); }
    button(g,"X",x+w-26,y+7,18,18,CARD,this::close);
    if(!HotwireBridge.present()){ text(g,"Install Hotwire to use this screen",x+12,y+44,GREY); return; }
    String status=!HotwireApiCalls.message.isEmpty()?HotwireApiCalls.message:HotwireBridge.status;
    text(g,cut(status,62),x+10,y+h-16,GREY);
    int top=y+34, bottom=y+h-24;
    if(HotwireApiCalls.pending!=null){ confirm(g,x+10,top,w-20,bottom-top); return; }
    if(page==1){
      button(g,"Paste search",x+8,top,84,16,CARD,()->{
        String clip=GLFW.glfwGetClipboardString(0L); words=clip==null?"":cut(clip.trim(),40); HotwireApiCalls.search(words); });
      button(g,"Popular",x+96,top,56,16,CARD,()->{ words=""; HotwireApiCalls.search(""); });
      text(g,cut(words,36),x+160,top+4,WHITE); top+=20;
    }
    if(page==2){
      button(g,"Check",x+8,top,56,16,CARD,HotwireApiCalls::check);
      button(g,"Update all",x+68,top,72,16,CARD,()->{ List<String> ids=new ArrayList<>(); for(var r:HotwireApiCalls.updates) ids.add(r.id); HotwireApiCalls.update(ids); });
      top+=20;
    }
    int visible=Math.max(1,(bottom-top)/22);
    if(page==0){
      List<HotwireBridge.Mod> list=HotwireBridge.mods(); limit(list.size(),visible);
      for(int i=scroll;i<list.size()&&i<scroll+visible;i++){
        HotwireBridge.Mod m=list.get(i); int ry=top+(i-scroll)*22;
        line(g,m.name,x+8,ry,w-16);
        if(!m.switchable) text(g,cut(m.blocked.isEmpty()?"Locked":m.blocked,30),x+w-190,ry+6,GREY);
        else if(m.on!=null) button(g,m.on?"ON":"OFF",x+w-60,ry+2,46,16,m.on?GREEN:RED,()->HotwireBridge.set(m,!m.on));
        else { button(g,"ON",x+w-90,ry+2,38,16,GREEN,()->HotwireBridge.set(m,true));
               button(g,"OFF",x+w-50,ry+2,38,16,RED,()->HotwireBridge.set(m,false)); }
      }
    } else {
      List<HotwireApiCalls.Row> rows=page==1?HotwireApiCalls.store:page==2?HotwireApiCalls.updates:HotwireApiCalls.waitingTasks();
      limit(rows.size(),visible);
      if(rows.isEmpty()&&page==3) text(g,"Nothing is waiting for the next start",x+12,top+6,GREY);
      for(int i=scroll;i<rows.size()&&i<scroll+visible;i++){
        var r=rows.get(i); int ry=top+(i-scroll)*22;
        line(g,r.note.isEmpty()?r.title:r.title+"  "+r.note,x+8,ry,w-16);
        if(page==1) button(g,"Add",x+w-60,ry+2,46,16,GREEN,()->HotwireApiCalls.add(r.id));
        else if(page==2) button(g,"Update",x+w-68,ry+2,54,16,GREEN,()->HotwireApiCalls.update(List.of(r.id)));
        else button(g,"Cancel",x+w-68,ry+2,54,16,RED,()->HotwireApiCalls.cancel(r.id));
      }
    }
    button(g,"Original",x+w-68,y+h-20,60,16,CARD,HotwireBridge::open);
  }
  private void line(DrawContext g,String s,int x,int y,int w){ Ui.round(g,x,y,w,20,6,CARD); text(g,cut(s,40),x+8,y+6,WHITE); }
  private void limit(int size,int visible){ scroll=Math.max(0,Math.min(scroll,size-visible)); }
  private void open(int p){
    page=p; scroll=0; HotwireApiCalls.message=""; HotwireBridge.status="";
    if(p==1&&HotwireApiCalls.store.isEmpty()) HotwireApiCalls.search(words);
  }
  /** Shows exactly what Hotwire says will happen; nothing changes until the player accepts. */
  private void confirm(DrawContext g,int x,int y,int w,int h){
    Object waiting=HotwireApiCalls.pending; if(waiting==null) return;
    Ui.round(g,x,y,w,h,8,CARD);
    String title=HotwireApiCalls.read(waiting,"getTitle");
    text(g,title.isEmpty()?"Confirm change":cut(title,56),x+8,y+6,HudRender.accent());
    List<String> lines=new ArrayList<>();
    if(HotwireBridge.get(waiting,"getLines") instanceof List<?> all)
      for(Object o:all){ String s=String.valueOf(o); while(s.length()>64){ lines.add(s.substring(0,64)); s=s.substring(64); } lines.add(s); }
    int visible=Math.max(1,(h-44)/11); limit(lines.size(),visible);
    for(int i=scroll;i<lines.size()&&i<scroll+visible;i++) text(g,lines.get(i),x+8,y+20+(i-scroll)*11,WHITE);
    boolean can=!Boolean.FALSE.equals(HotwireBridge.get(waiting,"canApply"));
    boolean later=Boolean.TRUE.equals(HotwireBridge.get(waiting,"canWaitForNextStart"));
    if(can) button(g,"Accept",x+8,y+h-20,60,16,GREEN,()->HotwireApiCalls.answer("accept"));
    if(later) button(g,"At next start",x+72,y+h-20,90,16,CARD,()->HotwireApiCalls.answer("acceptAtNextStart"));
    button(g,"Cancel",x+w-68,y+h-20,60,16,RED,()->HotwireApiCalls.answer("cancel"));
  }
  public boolean mouseClicked(Click click,boolean dbl){
    double a=click.x(), b=click.y();
    for(int i=0;i<boxes.size();i++){
      int[] r=boxes.get(i);
      if(a>=r[0]&&a<r[0]+r[2]&&b>=r[1]&&b<r[1]+r[3]){ actions.get(i).run(); return true; }
    }
    return super.mouseClicked(click,dbl);
  }
  public boolean mouseScrolled(double a,double b,double c,double d){ scroll-=(int)Math.signum(d); return true; }
  public void close(){ client.setScreen(parent); }
  public boolean shouldPause(){ return false; }
}
