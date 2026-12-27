package dev.manipulator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import java.io.*;
import java.util.*;
/** Smooth lettering and the branded screens. Text is resampled to real screen pixels, so it needs no game font. */
public class Brand {
  public static final int NAME=0, CLIENT=1, LOADING=2;
  private static final List<byte[]> art=new ArrayList<>();
  private static final List<int[]> size=new ArrayList<>();
  private static final Map<Long,List<int[]>> cache=new HashMap<>();

  private static void load(){
    if(!art.isEmpty()) return;
    try(DataInputStream in=new DataInputStream(Brand.class.getResourceAsStream("/assets/manipulator/brand.bin"))){
      for(int i=0;i<3;i++){
        int w=in.readUnsignedShort(), h=in.readUnsignedShort();
        byte[] data=new byte[w*h]; in.readFully(data);
        size.add(new int[]{w,h}); art.add(data);
      }
    }catch(Exception e){ e.printStackTrace(); }
  }
  private static List<int[]> runs(int id,int w,int h){
    return cache.computeIfAbsent(((long)id<<40)|((long)w<<20)|h,k->{
      int sw=size.get(id)[0], sh=size.get(id)[1]; byte[] d=art.get(id);
      List<int[]> out=new ArrayList<>();
      for(int y=0;y<h;y++){
        int start=0, last=0;
        for(int x=0;x<=w;x++){
          int a=0;
          if(x<w){
            int x0=x*sw/w, x1=Math.max(x0+1,(x+1)*sw/w), y0=y*sh/h, y1=Math.max(y0+1,(y+1)*sh/h), sum=0;
            for(int j=y0;j<y1;j++) for(int i=x0;i<x1;i++) sum+=d[j*sw+i]&255;
            a=(sum/((x1-x0)*(y1-y0)))>>4;
          }
          if(a!=last){ if(last>0) out.add(new int[]{start,y,x-start,last*17}); start=x; last=a; }
        }
      }
      return out;
    });
  }
  /** Draws a word centred on cx, textHeight GUI units tall. */
  static void word(DrawContext g,int id,int cx,int y,int textHeight,int rgb){
    load(); if(art.size()<3) return;
    MinecraftClient mc=MinecraftClient.getInstance();
    int s=Math.max(1,Math.round(mc.getWindow().getFramebufferWidth()/(float)mc.getWindow().getScaledWidth()));
    int h=textHeight*s, w=h*size.get(id)[0]/size.get(id)[1];
    var m=g.getMatrices(); m.pushMatrix(); m.scale(1f/s,1f/s);
    int left=cx*s-w/2, top=y*s;
    for(int[] r:runs(id,w,h)) g.fill(left+r[0],top+r[1],left+r[0]+r[2],top+r[1]+1,(r[3]<<24)|rgb);
    m.popMatrix();
  }
  public static void loading(DrawContext g){
    try{
      MinecraftClient mc=MinecraftClient.getInstance();
      int w=mc.getWindow().getScaledWidth(), h=mc.getWindow().getScaledHeight();
      g.fill(0,0,w,h,0xFF0E0F13);
      Ui.logo(g,w/2-30,h/2-66,60);
      word(g,NAME,w/2,h/2+4,22,0xFFFFFF);
      word(g,LOADING,w/2,h/2+36,11,0x9A9DA6);
      int lit=(int)(System.currentTimeMillis()/180%6);
      for(int i=0;i<5;i++) Ui.round(g,w/2-38+i*16,h/2+54,12,3,1,i<lit?0xFFB45CFF:0xFF2C2F39);
    }catch(Throwable ignored){}
  }
  private static final net.minecraft.util.Identifier INVENTORY=net.minecraft.util.Identifier.of("manipulator","textures/inventory_brand.png");
  /** Gem and name, shown only while the inventory is open. */
  public static void inventory(DrawContext g){
    MinecraftClient mc=MinecraftClient.getInstance();
    int w=mc.getWindow().getScaledWidth(), h=mc.getWindow().getScaledHeight();
    g.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,INVENTORY,w-100,h-20,0f,0f,96,16,384,64,384,64);
  }
}
