package dev.manipulator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.entity.effect.StatusEffectInstance;
import java.util.*;
public class HudRender {
  public static final int[] COLORS={2832938,3877406,1052692,4854804,0xF5761A,0xFFFFFF,0xE5484D,0x3FB950,0x3B82F6,0xA855F7,0xFACC15,0xEC4899,0x000000,0xB45CFF};
  private static Config.Hud style=new Config.Hud();
  public static final String[] COLOR_NAMES={"Cloak Green","Leather","Night","Blood Red","Orange","White","Red","Green","Blue","Purple","Yellow","Pink","Black","Solerzy Purple"};
  public static final int HEIGHT=14;
  private static final Deque<Long> left=new ArrayDeque<>(), right=new ArrayDeque<>();
  private static boolean wasL, wasR;
  private static int combo;
  private static long lastHit, lastSound, lastMouse;
  private static float yaw, pitch, dx, dy;
  private static double reach;
  private static long reachAt;
  private static boolean wasCooling;

  public static void addModules(){
    String[] ids={"Reach","CPS","Combo","Keystrokes","Mousestrokes","Armor","Potions","Shield","Lag"};
    int[][] at={{4,84},{4,100},{4,116},{150,4},{150,86},{4,150},{150,112},{150,140},{4,166}};
    Config.INSTANCE.hud.remove("Block");
    String[] more={"Memory","Day","Playtime","Server","Speed","Saturation","Item Count"};
    for(int i=0;i<more.length;i++){ Config.Hud h=new Config.Hud(4+i*16); h.x=90; h.on=false; Config.INSTANCE.hud.putIfAbsent(more[i],h); }
    Config.Hud sp=new Config.Hud(148); sp.on=false; Config.INSTANCE.hud.putIfAbsent("Sprint",sp);
    for(int i=0;i<ids.length;i++){ Config.Hud h=new Config.Hud(at[i][1]); h.x=at[i][0]; Config.INSTANCE.hud.putIfAbsent(ids[i],h); }
  }
  private static boolean held;
  private static final long started=System.currentTimeMillis();
  private static long speedAt;
  private static double lastX, lastZ, speed;
  static void sprint(MinecraftClient mc){
    Config.Hud h=Config.INSTANCE.hud.get("Sprint");
    if(h==null||mc.player==null) return;
    var k=mc.options.sprintKey;
    if(h.on){ if(mc.currentScreen==null&&!k.isPressed()) k.setPressed(true); held=true; }
    else if(held){ k.setPressed(false); held=false; }
  }
  static boolean opt(String id){ return Config.INSTANCE.toggles.getOrDefault(id,true); }

  private static void sample(MinecraftClient mc){
    long now=System.currentTimeMillis();
    boolean l=mc.options.attackKey.isPressed(), r=mc.options.useKey.isPressed();
    if(l&&!wasL){ left.add(now);
      HitResult h=mc.crosshairTarget;
      if(h!=null&&h.getType()==HitResult.Type.ENTITY){ combo++; lastHit=now;
        if(mc.player!=null){ reach=mc.player.getEyePos().distanceTo(h.getPos()); reachAt=now; } } }
    if(r&&!wasR) right.add(now);
    wasL=l; wasR=r;
    while(!left.isEmpty()&&now-left.peek()>1000) left.poll();
    while(!right.isEmpty()&&now-right.peek()>1000) right.poll();
    if(now-lastHit>3000||(mc.player!=null&&mc.player.hurtTime>0)) combo=0;
  }

  public static String text(String id){
    MinecraftClient mc=MinecraftClient.getInstance(); ClientPlayerEntity p=mc.player;
    boolean none=p==null;
    switch(id){
      case "FPS": return "FPS "+mc.getCurrentFps();
      case "XYZ": return none?"XYZ 0 64 0":"XYZ "+p.getBlockX()+" "+p.getBlockY()+" "+p.getBlockZ();
      case "Facing": return none?"Facing north":"Facing "+p.getHorizontalFacing().asString();
      case "Ping": {
        PlayerListEntry e=none||mc.getNetworkHandler()==null?null:mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
        return "Ping "+(e==null?0:e.getLatency())+" ms"; }
      case "Reach": {
        sample(mc);
        if(System.currentTimeMillis()-reachAt<3000) return "Reach "+String.format("%.2f",reach);
        return mc.currentScreen!=null?"Reach 3.00":""; }
      case "Shield": {
        if(none) return "Shield ready";
        float left=p.getItemCooldownManager().getCooldownProgress(p.getOffHandStack(),0f);
        return left>0?"Shield cooldown "+(int)Math.ceil(left*100)+"%":"Shield ready"; }
      case "Lag": { String s=LagGuard.status(); return s.isEmpty()&&mc.currentScreen!=null?"Lag Guard idle":s; }
      case "CPS": sample(mc); return "CPS "+left.size()+" | "+right.size();
      case "Combo": sample(mc); return "Combo "+combo;
      case "Memory": { Runtime r=Runtime.getRuntime(); return "RAM "+(r.totalMemory()-r.freeMemory())/1048576+" MB"; }
      case "Day": return "Day "+(mc.world==null?1:mc.world.getTimeOfDay()/24000L+1);
      case "Playtime": { long s=(System.currentTimeMillis()-started)/1000; return String.format("Played %d:%02d:%02d",s/3600,s/60%60,s%60); }
      case "Server": { var e=mc.getCurrentServerEntry(); return e!=null?e.address:mc.currentScreen!=null?"Server address":""; }
      case "Speed": {
        long now=System.currentTimeMillis();
        if(p!=null&&now-speedAt>=250){ double mx=p.getX()-lastX, mz=p.getZ()-lastZ; speed=Math.sqrt(mx*mx+mz*mz)*1000/(now-speedAt); lastX=p.getX(); lastZ=p.getZ(); speedAt=now; }
        return String.format("Speed %.1f b/s",speed); }
      case "Saturation": return String.format("Saturation %.1f",none?5f:p.getHungerManager().getSaturationLevel());
      case "Item Count": {
        if(none||p.getMainHandStack().isEmpty()) return mc.currentScreen!=null?"Items 64":"";
        return "Items "+p.getInventory().count(p.getMainHandStack().getItem()); }
      default: return java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    }
  }

  private static List<String> potions(){
    List<String> out=new ArrayList<>(); ClientPlayerEntity p=MinecraftClient.getInstance().player;
    if(p!=null) for(StatusEffectInstance e:p.getStatusEffects()){
      int s=e.getDuration()/20;
      String time=s<0?"\u221e":s/60+":"+String.format("%02d",s%60);
      out.add(Text.translatable(e.getTranslationKey()).getString()+" "+(e.getAmplifier()+1)+"  "+time);
    }
    if(out.isEmpty()&&MinecraftClient.getInstance().currentScreen!=null) out.add("Potion Effects");
    return out;
  }

  public static int width(String id){
    MinecraftClient mc=MinecraftClient.getInstance();
    try{
      switch(id){
        case "Keystrokes": return 58;
        case "Mousestrokes": return 40;
        case "Armor": return opt("Armor Horizontal")?116:34;
        case "Potions": { int w=0; for(String s:potions()) w=Math.max(w,mc.textRenderer.getWidth(s)); return w+10; }
        default: { String t=text(id); return mc.textRenderer.getWidth(t.isEmpty()?"Reach 3.00":t)+8; }
      }
    }catch(Throwable t){ return 60; }
  }
  public static int height(String id){
    try{
      switch(id){
        case "Keystrokes": return 72;
        case "Mousestrokes": return 40;
        case "Armor": return opt("Armor Horizontal")?28:112;
        case "Potions": return potions().size()*11+4;
        default: return HEIGHT;
      }
    }catch(Throwable t){ return HEIGHT; }
  }

  static int rgb(int index){ return COLORS[Math.floorMod(index,COLORS.length)]; }
  static int accent(){ return 0xFF000000|rgb(Config.INSTANCE.accent); }
  private static boolean back(){ return style.bg<0?Config.INSTANCE.hudBackground:style.bg==1; }
  private static boolean bar(){ return style.bar<0?Config.INSTANCE.hudBar:style.bar==1; }
  private static int ink(){
    Config c=Config.INSTANCE;
    int custom=style.textRgb>=0?style.textRgb:style.textColor<0?c.textRgb:-1;
    return 0xFF000000|(custom>=0?custom:rgb(style.textColor<0?c.textColor:style.textColor));
  }
  private static int bg(){
    if(!back()) return 0;
    Config c=Config.INSTANCE;
    int opacity=style.opacity<0?c.hudOpacity:style.opacity;
    return (opacity*255/100)<<24|0x0C0C10;
  }
  private static int radius(){ return Math.round((style.round<0?Config.INSTANCE.hudRound:style.round)*7/100f); }
  private static void box(DrawContext g,int x,int y,int w,int h,int color){
    if((color>>>24)==0) return;
    if(radius()==0) g.fill(x,y,x+w,y+h,color); else Ui.round(g,x,y,w,h,radius(),color);
  }
  /* Lunar-style key: dark when up, light with dark lettering while held. A null label draws the space bar line. */
  private static void key(DrawContext g,String label,int x,int y,int w,int h,boolean down){
    box(g,x,y,w,h,down?0xD0FFFFFF:bg());
    int color=down?0xFF15171C:ink();
    if(label==null){ g.fill(x+w/2-10,y+h/2-1,x+w/2+10,y+h/2+1,color); return; }
    var f=MinecraftClient.getInstance().textRenderer;
    g.drawText(f,label,x+(w-f.getWidth(label))/2+1,y+(h-7)/2,color,!down);
  }

  public static void draw(DrawContext g,String id,Config.Hud h){
    var m=g.getMatrices(); m.pushMatrix(); m.translate((float)h.x,(float)h.y); m.scale(h.scale,h.scale);
    style=h;
    try{ body(g,id); }
    catch(Throwable t){ g.drawTextWithShadow(MinecraftClient.getInstance().textRenderer,id+" error",0,0,0xFFFF5555); }
    m.popMatrix();
  }

  private static void body(DrawContext g,String id){
    MinecraftClient mc=MinecraftClient.getInstance(); var f=mc.textRenderer; ClientPlayerEntity p=mc.player;
    boolean back=back();
    if(id.equals("Keystrokes")){
      var o=mc.options;
      key(g,"W",20,0,18,18,o.forwardKey.isPressed());
      key(g,"A",0,20,18,18,o.leftKey.isPressed());
      key(g,"S",20,20,18,18,o.backKey.isPressed());
      key(g,"D",40,20,18,18,o.rightKey.isPressed());
      key(g,"LMB",0,40,28,18,o.attackKey.isPressed());
      key(g,"RMB",30,40,28,18,o.useKey.isPressed());
      key(g,null,0,60,58,12,o.jumpKey.isPressed());
    } else if(id.equals("Mousestrokes")){
      long now=System.currentTimeMillis();
      if(p!=null&&now-lastMouse>30){
        dx=Math.max(-16,Math.min(16,p.getYaw()-yaw)); dy=Math.max(-16,Math.min(16,p.getPitch()-pitch));
        yaw=p.getYaw(); pitch=p.getPitch(); lastMouse=now;
      }
      box(g,0,0,40,40,bg());
      int cx=20+(int)dx, cy=20+(int)dy;
      g.fill(cx-2,cy-2,cx+2,cy+2,accent());
    } else if(id.equals("Armor")){
      armor(g,mc,p);
    } else if(id.equals("Potions")){
      List<String> list=potions();
      if(list.isEmpty()) return;
      if(back) box(g,0,0,width(id),height(id),bg());
      for(int i=0;i<list.size();i++) g.drawTextWithShadow(f,list.get(i),5,3+i*11,ink());
    } else {
      String s=text(id);
      if(id.equals("Shield")) ding(mc,p);
      if(s.isEmpty()) return;
      if(back){ box(g,0,0,f.getWidth(s)+8,14,bg()); if(bar()) g.fill(0,Math.min(radius(),5),2,14-Math.min(radius(),5),accent()); }
      g.drawTextWithShadow(f,s,5,3,color(id,s));
    }
  }

  private static int color(String id,String s){
    if(!style.dynamic) return ink();
    int green=0xFF55E06A, yellow=0xFFFFD83D, red=0xFFFF5555;
    MinecraftClient mc=MinecraftClient.getInstance();
    if(id.equals("FPS")){ int fps=mc.getCurrentFps(); return fps>=60?green:fps>=30?yellow:red; }
    if(id.equals("Ping")){
      int ms=Integer.parseInt(s.replaceAll("[^0-9]",""));
      return ms<80?green:ms<150?yellow:red; }
    if(id.equals("Shield")) return s.equals("Shield ready")?green:red;
    return ink();
  }
  private static void ding(MinecraftClient mc,ClientPlayerEntity p){
    if(p==null||p.getOffHandStack().isEmpty()) return;
    boolean cooling=p.getItemCooldownManager().getCooldownProgress(p.getOffHandStack(),0f)>0;
    if(wasCooling&&!cooling&&style.sound&&mc.currentScreen==null)
      p.playSound(SoundEvent.of(Identifier.of("minecraft","block.note_block.chime")),1f,1.6f);
    wasCooling=cooling;
  }
  private static void armor(DrawContext g,MinecraftClient mc,ClientPlayerEntity p){
    EquipmentSlot[] slots={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    String[] demo={"363","528","495","429"};
    boolean flat=opt("Armor Horizontal"), low=false;
    boolean worn=p==null;
    if(!worn) for(EquipmentSlot slot:slots) if(!p.getEquippedStack(slot).isEmpty()) worn=true;
    // the faint box keeps an empty armor HUD findable while moving it
    if(!worn&&!back()&&mc.currentScreen instanceof HudEditScreen) g.fill(0,0,flat?116:34,flat?28:112,0x40FFFFFF);
    if(back()) box(g,0,0,flat?116:34,flat?28:112,bg());
    for(int i=0;i<4;i++){
      int x=flat?i*29:0, y=flat?0:i*28;
      String value=p==null?demo[i]:""; int color=ink();
      ItemStack item=p==null?null:p.getEquippedStack(slots[i]);
      if(item!=null&&!item.isEmpty()){
        if(item.isDamageable()){
          int max=item.getMaxDamage(), leftover=max-item.getDamage();
          value=""+leftover;
          if(leftover*10<=max){ low=true; color=0xFFFF5555; }
        }
        g.drawItem(item,x+(flat?6:9),y+11);
      }
      g.drawCenteredTextWithShadow(mc.textRenderer,value,x+(flat?14:17),y+2,color);
    }
    if(!low) return;
    if(opt("Armor Warning")) g.drawTextWithShadow(mc.textRenderer,"\u26a0 LOW",2,-11,0xFFFF5555);
    long now=System.currentTimeMillis();
    if(opt("Armor Sound")&&mc.currentScreen==null&&now-lastSound>5000){
      lastSound=now;
      p.playSound(SoundEvent.of(Identifier.of("manipulator","armor_warning")),1f,1f);
    }
  }
}
