package dev.manipulator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;
public class HudEditScreen extends Screen {
  private Config.Hud selected;
  private String selectedId;
  private boolean resizing;
  private double grabX, grabY;
  public HudEditScreen(){ super(Text.literal("Edit HUD")); }
  @Override public void render(DrawContext g,int mx,int my,float d){
    Ui.round(g,width/2-50,height/2-12,100,24,8,HudRender.accent());
    Ui.logo(g,width/2-10,height/2-48);
    g.drawCenteredTextWithShadow(textRenderer,"\u00a7lSOLERZY CLIENT",width/2,height/2-24,0xFFFFFFFF);
    g.drawCenteredTextWithShadow(textRenderer,"\u2699 MODS",width/2,height/2-4,0xFFFFFFFF);
    g.drawCenteredTextWithShadow(textRenderer,"Drag to move. Scroll to resize.",width/2,height/2+18,0xFFFFFFFF);
    Config.INSTANCE.hud.forEach((id,h)->{
      if(!h.on) return;
      HudRender.draw(g,id,h);
      int r=edge(id,h), b=base(id,h);
      if(h!=selected&&!(mx>=h.x&&my>=h.y&&mx<=r+5&&my<=b+5)) return;
      int line=HudRender.accent();
      g.fill(h.x-1,h.y-1,r+1,h.y,line);
      g.fill(h.x-1,b,r+1,b+1,line);
      g.fill(h.x-1,h.y,h.x,b,line);
      g.fill(r,h.y,r+1,b,line);
      Ui.round(g,r-4,b-4,8,8,4,line);
    });
  }
  private int edge(String id,Config.Hud h){ return h.x+(int)(HudRender.width(id)*h.scale); }
  private int base(String id,Config.Hud h){ return h.y+(int)(HudRender.height(id)*h.scale); }
  private boolean pick(double mx,double my){
    selected=null;
    Config.INSTANCE.hud.forEach((id,h)->{
      if(h.on&&mx>=h.x&&my>=h.y&&mx<=edge(id,h)+3&&my<=base(id,h)+3){ selected=h; selectedId=id; }
    });
    return selected!=null;
  }
  @Override public boolean mouseClicked(Click c,boolean dbl){
    if(Math.abs(c.x()-width/2)<=50&&Math.abs(c.y()-height/2)<=12){ client.setScreen(new MenuScreen(this)); return true; }
    if(!pick(c.x(),c.y())) return false;
    resizing=c.x()>=edge(selectedId,selected)-5&&c.y()>=base(selectedId,selected)-5;
    grabX=c.x()-selected.x; grabY=c.y()-selected.y;
    return true;
  }
  @Override public boolean mouseDragged(Click c,double a,double b){
    if(selected==null) return false;
    if(resizing) selected.scale=clamp((float)(c.x()-selected.x)/HudRender.width(selectedId));
    else {
      selected.x=Math.max(0,Math.min(width-10,(int)(c.x()-grabX)));
      selected.y=Math.max(0,Math.min(height-10,(int)(c.y()-grabY)));
    }
    return true;
  }
  @Override public boolean mouseReleased(Click c){ selected=null; Config.save(); return true; }
  @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){
    if(!pick(mx,my)) return false;
    selected.scale=clamp(selected.scale+(float)sy*0.1f); selected=null; return true;
  }
  private static float clamp(float s){ return Math.max(0.5f,Math.min(3f,s)); }
  @Override public void close(){ Config.save(); client.setScreen(null); }
  @Override public boolean shouldPause(){ return false; }
}
