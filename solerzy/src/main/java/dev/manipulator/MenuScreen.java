package dev.manipulator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import java.util.*;

public class MenuScreen extends Screen {
  private record Mod(String id,String name,String cat,Item icon,boolean hud){}
  private static Mod h(String id,String name,Item i){ return new Mod(id,name,"HUD",i,true); }
  private static Mod t(String id,String cat,Item i){ return new Mod(id,id,cat,i,false); }
  private static final List<Mod> MODS=List.of(
    h("FPS","FPS",Items.REDSTONE), h("XYZ","Coordinates",Items.MAP), h("Facing","Direction",Items.COMPASS),
    h("Ping","Ping",Items.ENDER_PEARL), h("Clock","Clock",Items.CLOCK), h("Sprint","Toggle Sprint",Items.LEATHER_BOOTS),
    h("Reach","Reach Display",Items.BOW), h("CPS","CPS",Items.LEVER), h("Combo","Combo",Items.DIAMOND_SWORD),
    h("Keystrokes","Keystrokes",Items.WHITE_WOOL),
    h("Mousestrokes","Mousestrokes",Items.FEATHER), h("Armor","Armor Status",Items.DIAMOND_CHESTPLATE),
    h("Potions","Potion Effects",Items.POTION), h("Shield","Shield Timer",Items.SHIELD), h("Lag","Lag Status",Items.COBWEB),
    h("Memory","Memory Usage",Items.REPEATER), h("Day","Day Counter",Items.SUNFLOWER), h("Playtime","Playtime",Items.BOOK),
    h("Server","Server Address",Items.OAK_SIGN), h("Speed","Speed",Items.SUGAR), h("Saturation","Saturation",Items.BREAD),
    h("Item Count","Item Count",Items.CHEST),
    t("Zoom","PVP",Items.SPYGLASS), t("Toggle Sneak","PVP",Items.LEATHER_BOOTS), t("No View Bobbing","PVP",Items.FEATHER),
    t("No FOV Effects","PVP",Items.ENDER_PEARL), t("No Distortion","PVP",Items.ENDER_EYE),
    t("No Darkness Pulse","PVP",Items.TORCH), t("No Lightning Flash","PVP",Items.LIGHTNING_ROD),
    t("Low Fire","PVP",Items.CAMPFIRE), t("Low Shield","PVP",Items.SHIELD), t("No Hurt Cam","PVP",Items.APPLE),
    t("Fullbright","PVP",Items.TORCH), t("Entity Cull","BOOST",Items.ZOMBIE_HEAD), t("Block Entity Cull","BOOST",Items.CHEST),
    t("Low Particles","BOOST",Items.FIREWORK_ROCKET), t("No Shadows","BOOST",Items.ENDER_EYE),
    t("No Clouds","BOOST",Items.SUNFLOWER), t("Lag Guard","BOOST",Items.COBWEB), t("Fast Items","BOOST",Items.SPYGLASS));
  private static final String[] CATS={"ALL","HUD","PVP","BOOST"};
  private static final int BG=0xF20F1014, SIDE=0xFF15171C, CARD=0xFF1C1F26, HOVER=0xFF2A2E38,
      GREEN=0xFF2FA866, RED=0xFF8F3440, GREY=0xFF9A9DA6, WHITE=0xFFFFFFFF;
  private static int cat, page;
  private Mod editing;
  private boolean theme;
  private int mx,my,pages=1;
  private final Screen parent;
  private final List<int[]> boxes=new ArrayList<>();
  private final List<Runnable> actions=new ArrayList<>();
  public MenuScreen(Screen parent){ super(Text.literal("Solerzy Client")); this.parent=parent; }

  private void center(DrawContext g,String s,int x,int y,int c){ g.drawCenteredTextWithShadow(textRenderer,s,x,y,c); }
  private void text(DrawContext g,String s,int x,int y,int c){ g.drawTextWithShadow(textRenderer,s,x,y,c); }
  private void button(DrawContext g,String s,int x,int y,int w,int h,int color,Runnable r){
    boxes.add(new int[]{x,y,w,h}); actions.add(r);
    boolean over=mx>=x&&mx<x+w&&my>=y&&my<y+h;
    Ui.round(g,x,y,w,h,5,over?Ui.mix(color,WHITE,0.14f):color);
    center(g,s,x+w/2,y+(h-8)/2,WHITE);
  }
  public void renderBackground(DrawContext g,int x,int y,float d){ g.fill(0,0,width,height,0xA0000000); }
  public void render(DrawContext g,int mouseX,int mouseY,float d){
    mx=mouseX; my=mouseY; boxes.clear(); actions.clear(); sliders.clear();
    int w=Math.min(460,width-8), h=Math.min(270,height-8), x=(width-w)/2, y=(height-h)/2, accent=HudRender.accent();
    Ui.round(g,x,y,w,h,10,BG);
    Ui.round(g,x+4,y+4,78,h-8,8,SIDE);
    Ui.logo(g,x+33,y+9,22);
    Ui.wordmark(g,x+7,y+31,18);
    for(int i=0;i<CATS.length;i++){ int k=i;
      button(g,CATS[i],x+10,y+48+i*20,66,17,cat==i&&editing==null&&!theme?accent:CARD,()->{cat=k;page=0;picked=null;editing=null;theme=false;}); }
    button(g,"   THEME",x+10,y+h-48,66,17,theme?accent:CARD,()->{theme=true;editing=null;picked=null;});
    gear(g,x+17,y+h-44);
    button(g,"HOTWIRE",x+10,y+h-28,66,17,CARD,()->client.setScreen(new HotwireScreen(this)));
    int cx=x+90, cw=w-98;
    text(g,theme?"THEME":editing!=null?editing.name().toUpperCase(Locale.ROOT):"MODS",cx,y+12,WHITE);
    button(g,"X",x+w-24,y+7,17,17,CARD,this::close);
    button(g,"EDIT HUD",x+w-92,y+7,62,17,accent,()->client.setScreen(new HudEditScreen()));
    g.fill(cx,y+29,cx+cw,y+30,HOVER);
    if(picked!=null) picker(g,cx,y+36,cw,y+h-8);
    else if(theme) theme(g,cx,y+36,cw);
    else if(editing!=null) options(g,editing,cx,y+36,cw,y+h-8);
    else grid(g,cx,y+36,cw,h-62,y+h-22);
  }
  private static final Set<String> TUNABLE=Set.of("Zoom","Low Fire","Low Shield","Fullbright","Entity Cull","Block Entity Cull","Low Particles","Lag Guard");
  private static boolean hasOptions(Mod m){ return m.hud()||TUNABLE.contains(m.id()); }
  private void gear(DrawContext g,int x,int y){
    g.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,net.minecraft.util.Identifier.of("manipulator","textures/gear.png"),x,y,0f,0f,10,10,64,64,64,64);
  }
  private boolean isOn(Mod m){ return m.hud()?Config.INSTANCE.hud.get(m.id())!=null&&Config.INSTANCE.hud.get(m.id()).on:Config.on(m.id()); }
  private void flipMod(Mod m){
    if(!m.hud()) ManipulatorClient.toggle(m.id());
    else { Config.Hud u=Config.INSTANCE.hud.get(m.id()); if(u!=null) u.on=!u.on; Config.save(); }
  }
  private void grid(DrawContext g,int x,int y,int w,int h,int navY){
    List<Mod> list=new ArrayList<>();
    for(Mod m:MODS) if(cat==0||m.cat().equals(CATS[cat])) list.add(m);
    int cols=Math.max(2,w/84), rows=Math.max(1,(h+5)/71), cw=(w-(cols-1)*5)/cols, per=cols*rows;
    pages=Math.max(1,(list.size()+per-1)/per); page=Math.max(0,Math.min(page,pages-1));
    for(int i=page*per;i<list.size()&&i<(page+1)*per;i++){
      Mod m=list.get(i); int n=i-page*per, a=x+(n%cols)*(cw+5), b=y+(n/cols)*71;
      boolean on=isOn(m);
      Ui.round(g,a,b,cw,66,7,CARD);
      net.minecraft.util.Identifier art=net.minecraft.util.Identifier.of("manipulator","textures/mod/"+m.id().toLowerCase(Locale.ROOT).replace(' ','_')+".png");
      g.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,art,a+cw/2-9,b+5,0f,0f,18,18,64,64,64,64);
      center(g,textRenderer.trimToWidth(m.name(),cw-4),a+cw/2,b+27,WHITE);
      if(hasOptions(m)) { button(g,"   OPTIONS",a+4,b+38,cw-8,12,HOVER,()->editing=m); gear(g,a+cw/2-28,b+39); }
      button(g,on?"ENABLED":"DISABLED",a+4,b+52,cw-8,11,on?GREEN:RED,()->flipMod(m));
    }
    button(g,"<",x+w/2-44,navY,20,15,CARD,()->page--);
    center(g,(page+1)+" / "+pages,x+w/2,navY+4,GREY);
    button(g,">",x+w/2+24,navY,20,15,CARD,()->page++);
  }
  private void row(DrawContext g,String label,String value,int x,int y,int w,Runnable r){
    Ui.round(g,x,y,w,18,5,CARD);
    text(g,textRenderer.trimToWidth(label,w-72),x+6,y+5,GREY);
    button(g,value,x+w-66,y+2,64,14,HOVER,()->{ r.run(); Config.save(); });
  }
  private static String onOff(boolean b){ return b?"On":"Off"; }
  private static String color(int c){ return c<0?"Default":HudRender.COLOR_NAMES[c]; }
  private static int cycle(int v,int n){ return v+1>=n?-1:v+1; }
  private static int after(int v,int... s){ for(int i:s) if(i>v) return i; return s[0]; }
  private record Slider(int x,int y,int w,int min,int max,java.util.function.IntConsumer set){
    void drag(double mouse){
      double t=Math.max(0,Math.min(1,(mouse-x)/w));
      set.accept((int)Math.round(min+t*(max-min)));
    }
  }
  private final List<Slider> sliders=new ArrayList<>();
  private Slider dragging;
  private void slider(DrawContext g,String label,int value,int min,int max,int x,int y,int w,java.util.function.IntConsumer set){
    Ui.round(g,x,y,w,18,5,CARD);
    text(g,label+" "+value+"%",x+6,y+5,GREY);
    int tx=x+86, tw=Math.max(20,w-94), knob=tx+Math.round(tw*(value-min)/(float)(max-min));
    g.fill(tx,y+8,tx+tw,y+10,HOVER);
    g.fill(tx,y+8,knob,y+10,HudRender.accent());
    Ui.round(g,knob-4,y+5,8,8,4,WHITE);
    sliders.add(new Slider(tx,y,tw,min,max,set));
  }
  private java.util.function.IntConsumer picked;
  private float hue,sat,val;
  private int wheelX,wheelY,wheelSize;
  private boolean turning;
  private void colorRow(DrawContext g,String label,int rgb,int x,int y,int w,Runnable r){
    row(g,label,"",x,y,w,r);
    Ui.round(g,x+w-60,y+5,52,8,3,0xFF000000|rgb);
  }
  private void openPicker(int current,int fallback,java.util.function.IntConsumer set){
    int rgb=current>=0?current:fallback;
    int red=rgb>>16&255, green=rgb>>8&255, blue=rgb&255, max=Math.max(red,Math.max(green,blue)), d=max-Math.min(red,Math.min(green,blue));
    val=max/255f; sat=max==0?0:d/(float)max;
    hue=d==0?0:max==red?((green-blue)/(float)d+6)%6/6f:max==green?((blue-red)/(float)d+2)/6f:((red-green)/(float)d+4)/6f;
    picked=set;
  }
  private int current(){
    float[] out=new float[3]; int[] shift={5,3,1};
    for(int i=0;i<3;i++){ float k=(shift[i]+hue*6)%6; out[i]=val*(1-sat*Math.max(0,Math.min(1,Math.min(k,4-k)))); }
    return Math.round(out[0]*255)<<16|Math.round(out[1]*255)<<8|Math.round(out[2]*255);
  }
  private void turn(double a,double b){
    double r=wheelSize/2.0, dx=a-wheelX-r, dy=b-wheelY-r;
    sat=(float)Math.min(1,Math.sqrt(dx*dx+dy*dy)/r);
    hue=(float)((Math.atan2(dy,dx)/(2*Math.PI)+1)%1);
    if(val<0.05f) val=1;
    picked.accept(current());
  }
  private void picker(DrawContext g,int x,int y,int w,int bottom){
    wheelSize=Math.max(60,Math.min(bottom-y-24,w/2)); wheelX=x+4; wheelY=y;
    g.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,net.minecraft.util.Identifier.of("manipulator","textures/color_wheel.png"),wheelX,wheelY,0f,0f,wheelSize,wheelSize,256,256,256,256);
    double angle=hue*2*Math.PI, r=wheelSize/2.0;
    int px=wheelX+(int)(r+Math.cos(angle)*sat*r), py=wheelY+(int)(r+Math.sin(angle)*sat*r);
    Ui.round(g,px-4,py-4,8,8,4,WHITE); Ui.round(g,px-3,py-3,6,6,3,0xFF000000|current());
    int sx=wheelX+wheelSize+10, sw=x+w-sx;
    Ui.round(g,sx,y,sw,22,6,0xFF000000|current());
    slider(g,"Light",Math.round(val*100),0,100,sx,y+28,sw,v->{ val=v/100f; picked.accept(current()); });
    button(g,"Default",sx,y+52,sw,16,CARD,()->{ picked.accept(-1); picked=null; Config.save(); });
    button(g,"< DONE",x,bottom-16,56,16,CARD,()->{ picked=null; Config.save(); });
  }
  private void flip(String id){ Config.INSTANCE.toggles.put(id,!HudRender.opt(id)); }

  private void options(DrawContext g,Mod m,int x,int y,int w,int bottom){
    Config c=Config.INSTANCE; int col=(w-6)/2, rx=x+col+6, n=HudRender.COLORS.length;
    button(g,"< BACK",x,bottom-16,56,16,CARD,()->editing=null);
    button(g,isOn(m)?"ENABLED":"DISABLED",x+w-76,bottom-16,76,16,isOn(m)?GREEN:RED,()->flipMod(m));
    if(!m.hud()){
      switch(m.id()){
        case "Zoom" -> { row(g,"Zoom FOV",""+c.zoomFov,x,y,w,()->c.zoomFov=after(c.zoomFov,10,20,30,40,50)); text(g,"Hold C to zoom",x,y+26,GREY); }
        case "Low Fire" -> row(g,"Fire lowered",c.fireDrop+"%",x,y,w,()->c.fireDrop=after(c.fireDrop,10,20,30,40,50));
        case "Low Shield" -> row(g,"Shield lowered",c.shieldDrop+"%",x,y,w,()->c.shieldDrop=after(c.shieldDrop,15,25,35,45));
        case "Fullbright" -> row(g,"Brightness",c.brightness+"%",x,y,w,()->{ c.brightness=after(c.brightness,300,500,1000); if(Config.on("Fullbright")) ManipulatorClient.apply("Fullbright",true); });
        case "Entity Cull" -> row(g,"Range",c.entityRange+" blocks",x,y,w,()->c.entityRange=after(c.entityRange,16,24,32,48,64));
        case "Block Entity Cull" -> row(g,"Range",c.blockRange+" blocks",x,y,w,()->c.blockRange=after(c.blockRange,8,16,24,32,48));
        case "Low Particles" -> row(g,"Particles shown","1 in "+c.particleKeep,x,y,w,()->c.particleKeep=after(c.particleKeep,2,4,8));
        case "Lag Guard" -> {
          row(g,"Starts below",c.lagFps+" FPS",x,y,w,()->c.lagFps=after(c.lagFps,20,30,45,60));
          row(g,"Hide for",c.lagSeconds+"s",x,y+21,w,()->c.lagSeconds=c.lagSeconds==30?60:30);
        }
        default -> text(g,"This mod only has on and off.",x,y+5,GREY);
      }
      return;
    }
    Config.Hud u=c.hud.get(m.id()); if(u==null) return;
    slider(g,"BG",(u.bg<0?c.hudBackground:u.bg==1)?(u.opacity<0?c.hudOpacity:u.opacity):0,0,100,x,y,col,v->{u.opacity=v;u.bg=v>0?1:0;});
    slider(g,"Corners",u.round<0?c.hudRound:u.round,0,100,x,y+21,col,v->u.round=v);
    colorRow(g,"Text color",u.textRgb>=0?u.textRgb:c.textRgb>=0?c.textRgb:HudRender.COLORS[c.textColor],rx,y,col,()->openPicker(u.textRgb,c.textRgb>=0?c.textRgb:HudRender.COLORS[c.textColor],v->u.textRgb=v));
    row(g,"Side line",u.bar<0?"Default":onOff(u.bar==1),x,y+42,col,()->u.bar=cycle(u.bar,2));
    slider(g,"Size",Math.round(u.scale*100),50,200,rx,y+21,col,v->u.scale=v/100f);
    row(g,"Reset style","Reset",x,y+63,col,()->{u.bg=u.color=u.textColor=u.opacity=u.bar=u.round=u.textRgb=-1;u.scale=1f;u.dynamic=false;u.sound=true;});
    String id=m.id(); int top=y+84;
    if(id.equals("FPS")||id.equals("Ping")||id.equals("Shield")) row(g,"Text mode",u.dynamic?"Dynamic":"Static",rx,y+63,col,()->u.dynamic=!u.dynamic);
    if(id.equals("Shield")){ row(g,"Ready sound",onOff(u.sound),x,top,col,()->u.sound=!u.sound); top+=21; }
    if(id.equals("Armor")){
      row(g,"Layout",HudRender.opt("Armor Horizontal")?"Horizontal":"Vertical",rx,y+63,col,()->flip("Armor Horizontal"));
      row(g,"Low warning",onOff(HudRender.opt("Armor Warning")),x,top,col,()->flip("Armor Warning"));
      row(g,"Warn sound",onOff(HudRender.opt("Armor Sound")),rx,top,col,()->flip("Armor Sound"));
      top+=21;
    }
    int room=bottom-20-top;
    if(room<18) return;
    Ui.round(g,x,top,w,room,6,0xFF17181D);
    Config.Hud view=new Config.Hud();
    view.bg=u.bg; view.round=u.round; view.textRgb=u.textRgb; view.color=u.color; view.textColor=u.textColor; view.opacity=u.opacity; view.bar=u.bar; view.dynamic=u.dynamic; view.sound=false;
    view.scale=Math.min(1f,(room-6f)/HudRender.height(id));
    view.x=x+w/2-(int)(HudRender.width(id)*view.scale/2); view.y=top+3;
    HudRender.draw(g,id,view);
  }
  private void theme(DrawContext g,int x,int y,int w){
    Config c=Config.INSTANCE; int n=HudRender.COLORS.length;
    row(g,"Accent color",color(c.accent),x,y,w,()->c.accent=(c.accent+1)%n);
    colorRow(g,"HUD text",c.textRgb>=0?c.textRgb:HudRender.COLORS[c.textColor],x,y+21,w,()->openPicker(c.textRgb,HudRender.COLORS[c.textColor],v->{ c.textRgb=v; c.hud.values().forEach(u->u.textRgb=u.textColor=-1); }));
    slider(g,"BG",c.hudBackground?c.hudOpacity:0,0,100,x,y+42,w,v->{ c.hudOpacity=v; c.hudBackground=v>0; c.hud.values().forEach(u->u.bg=u.opacity=-1); });
    slider(g,"Corners",c.hudRound,0,100,x,y+63,w,v->{ c.hudRound=v; c.hud.values().forEach(u->u.round=-1); });
    row(g,"Side line",onOff(c.hudBar),x,y+84,w,()->c.hudBar=!c.hudBar);
    row(g,"User badges",onOff(HudRender.opt("User Badges")),x,y+105,w,()->flip("User Badges"));
  }
  public boolean mouseClicked(Click click,boolean dbl){
    double a=click.x(), b=click.y();
    for(int i=0;i<boxes.size();i++){
      int[] r=boxes.get(i);
      if(a>=r[0]&&a<r[0]+r[2]&&b>=r[1]&&b<r[1]+r[3]){ actions.get(i).run(); return true; }
    }
    if(picked!=null){
      double r=wheelSize/2.0;
      if(Math.hypot(a-wheelX-r,b-wheelY-r)<=r){ turning=true; turn(a,b); return true; }
    }
    for(Slider sl:sliders)
      if(a>=sl.x()-5&&a<=sl.x()+sl.w()+5&&b>=sl.y()&&b<sl.y()+18){ dragging=sl; sl.drag(a); return true; }
    return super.mouseClicked(click,dbl);
  }
  public boolean mouseDragged(Click click,double dx,double dy){
    if(turning&&picked!=null){ turn(click.x(),click.y()); return true; }
    if(dragging==null) return super.mouseDragged(click,dx,dy);
    dragging.drag(click.x()); return true;
  }
  public boolean mouseReleased(Click click){
    if(turning){ turning=false; Config.save(); return true; }
    if(dragging!=null){ dragging=null; Config.save(); return true; }
    return super.mouseReleased(click);
  }
  public boolean mouseScrolled(double a,double b,double c,double d){ page=Math.max(0,Math.min(pages-1,page-(int)Math.signum(d))); return true; }
  public void close(){ Config.save(); client.setScreen(parent); }
  public boolean shouldPause(){ return false; }
}
