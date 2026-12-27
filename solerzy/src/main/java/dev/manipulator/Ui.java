package dev.manipulator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
/** Rounded shapes drawn at real screen pixels with soft edges, so corners stay smooth at any GUI scale. */
public class Ui {
  public static void round(DrawContext g,int x,int y,int w,int h,int r,int color){
    MinecraftClient mc=MinecraftClient.getInstance();
    int s=Math.max(1,Math.round(mc.getWindow().getFramebufferWidth()/(float)mc.getWindow().getScaledWidth()));
    var m=g.getMatrices(); m.pushMatrix(); m.scale(1f/s,1f/s);
    int px=x*s, py=y*s, pw=w*s, ph=h*s, pr=Math.min(r*s,Math.min(pw,ph)/2);
    g.fill(px,py+pr,px+pw,py+ph-pr,color);
    int alpha=color>>>24, rgb=color&0xFFFFFF;
    for(int j=0;j<pr;j++){
      double d=pr-j-0.5, inset=pr-Math.sqrt(pr*(double)pr-d*d);
      int whole=(int)Math.ceil(inset);
      int edge=((int)(alpha*(whole-inset))<<24)|rgb;
      for(int row:new int[]{py+j,py+ph-1-j}){
        g.fill(px+whole,row,px+pw-whole,row+1,color);
        if(whole>0){
          g.fill(px+whole-1,row,px+whole,row+1,edge);
          g.fill(px+pw-whole,row,px+pw-whole+1,row+1,edge);
        }
      }
    }
    m.popMatrix();
  }
  private static final Identifier ICON=Identifier.of("manipulator","icon.png");
  private static final Identifier WORD=Identifier.of("manipulator","textures/wordmark.png");
  public static void logo(DrawContext g,int x,int y){ logo(g,x,y,20); }
  public static void logo(DrawContext g,int x,int y,int size){
    g.drawTexture(RenderPipelines.GUI_TEXTURED,ICON,x,y,0f,0f,size,size,256,256,256,256);
  }
  /** The Solerzy lettering, four times as wide as it is tall. */
  public static void wordmark(DrawContext g,int x,int y,int h){
    g.drawTexture(RenderPipelines.GUI_TEXTURED,WORD,x,y,0f,0f,h*4,h,512,128,512,128);
  }
  public static int mix(int a,int b,float t){
    int out=0;
    for(int shift=0;shift<32;shift+=8){
      int from=(a>>>shift)&255, to=(b>>>shift)&255;
      out|=Math.round(from+(to-from)*t)<<shift;
    }
    return out;
  }
}
