package dev.manipulator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.entity.player.PlayerEntity;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;

/** Marks Manipulator users from a shared username list. Nothing about the player is sent anywhere. */
public class Badge {
  private static final Set<String> local=ConcurrentHashMap.newKeySet();
  private static volatile Set<String> online=Set.of();
  private static String url;
  private static long nextFetch;
  private static boolean loaded;

  private static void read(Reader source) throws IOException {
    BufferedReader in=new BufferedReader(source); String line;
    while((line=in.readLine())!=null){
      line=line.trim();
      if(line.startsWith("url=https://")) url=line.substring(4);
      else if(line.matches("[A-Za-z0-9_]{2,16}")) local.add(line.toLowerCase(Locale.ROOT));
    }
  }
  private static synchronized void load(){
    if(loaded) return; loaded=true;
    try(Reader r=new InputStreamReader(Badge.class.getResourceAsStream("/assets/manipulator/users.txt"),StandardCharsets.UTF_8)){ read(r); }catch(Exception ignored){}
    try{
      Path file=FabricLoader.getInstance().getConfigDir().resolve("manipulator-users.txt");
      if(!Files.exists(file)) Files.writeString(file,"# One Minecraft username per line.\n# Optional shared online list: url=https://...\n");
      try(Reader r=Files.newBufferedReader(file)){ read(r); }
    }catch(Exception ignored){}
  }
  private static void refresh(){
    long now=System.currentTimeMillis();
    if(url==null||now<nextFetch) return;
    nextFetch=now+300000;
    Thread t=new Thread(()->{
      try{
        URLConnection c=URI.create(url).toURL().openConnection();
        c.setConnectTimeout(5000); c.setReadTimeout(5000);
        Set<String> names=new HashSet<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
          String line; while((line=in.readLine())!=null&&names.size()<5000){
            line=line.trim(); if(line.matches("[A-Za-z0-9_]{2,16}")) names.add(line.toLowerCase(Locale.ROOT)); }
        }
        online=names;
      }catch(Exception ignored){}
    },"manipulator-users");
    t.setDaemon(true); t.start();
  }
  private static Text tag(String name,Text shown){
    if(name==null||!HudRender.opt("User Badges")) return shown;
    load(); refresh();
    String key=name.toLowerCase(Locale.ROOT);
    MinecraftClient mc=MinecraftClient.getInstance();
    boolean self=mc.player!=null&&name.equals(mc.player.getName().getString());
    if(!self&&!local.contains(key)&&!online.contains(key)) return shown;
    return Text.literal("\ue5a1 ").append(shown);
  }
  public static Text tab(PlayerListEntry entry,Text shown){
    try{ return tag(entry.getProfile().name(),shown); }catch(Throwable t){ return shown; }
  }
  public static Text nametag(PlayerEntity player,Text shown){
    try{ return tag(player.getName().getString(),shown); }catch(Throwable t){ return shown; }
  }
}
