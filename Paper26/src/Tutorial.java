package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.Player;

/** A friendly first-time tour with Lumi: walk, use your animal power, open the travel wheel, say hi to Lumi,
 *  then learn what there is to find (new lands, chests and music boxes). Starts on its own the first time
 *  you have an animal; replay it from the travel wheel. */
final class Tutorial {
 final Hop h;
 Tutorial(Hop h){this.h=h;}
 static final String[] TITLES={"","Walk around","Use your animal power","Open the travel wheel","Say hi to Lumi","Explore the island"};
 static final String[] HELP={"",
    "§fUse §eW A S D§f to walk and §eSpace§f to jump",
    "§fHold slot §e1§f and §eright-click§f • aim where you want to go",
    "§fHold the §bcompass§f (slot §e3§f) and §eright-click§f • look at a choice and click",
    "§fHold §bLumi§f (slot §e7§f) and §eright-click§f to chat with your buddy",
    "§fFind §a7 new lands§f, hidden §6chests§f (caves and treetops) and §dmusic boxes§f"};
 static final String[] LUMI={"",
    "Hi! I'm Lumi, your buddy! Let's take a little walk together.",
    "Every animal has a special power. Try yours!",
    "The compass takes you anywhere: home, the arcade, the café and more.",
    "You can talk to me anytime. I have ideas for fun things to do!",
    "The island is full of secrets: new lands, chests up in the trees and down in caves, and music boxes. Let's find them all!"};
 final Map<UUID,BossBar> bars=new HashMap<>();
 final Map<UUID,Location> walkFrom=new HashMap<>();
 final Map<UUID,Integer> stepAt=new HashMap<>();
 int step(Player p){return h.stat(p,"tutorial");}
 void start(Player p){h.put(p,"tutorial",1);go(p,1);}
 void go(Player p,int n){
    h.put(p,"tutorial",n);stepAt.put(p.getUniqueId(),h.t);
    if(n==1)walkFrom.put(p.getUniqueId(),p.getLocation());
    BossBar bar=bars.computeIfAbsent(p.getUniqueId(),k->{BossBar b=Bukkit.createBossBar("",BarColor.YELLOW,BarStyle.SEGMENTED_6);b.addPlayer(p);return b;});
    bar.setTitle("§e§lTutorial "+n+"/5 §7• §f"+TITLES[n]);bar.setProgress((n-1)/5.0);
    p.sendTitle("§e"+TITLES[n],HELP[n],5,70,10);
    p.sendMessage("§bLumi » §f"+LUMI[n]);
    p.sendMessage("§7  "+HELP[n]);
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1.3f);
    h.life.react(p,"§b♪");
 }
 void done(Player p){
    h.put(p,"tutorial",99);h.earn(p,25);h.saveConfig();
    BossBar b=bars.remove(p.getUniqueId());if(b!=null)b.removeAll();
    p.sendTitle("§a§lYou're ready!","§fHave fun exploring • +25 Acorns",5,80,10);
    p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,1,1.2f);
    p.spawnParticle(Particle.TOTEM_OF_UNDYING,p.getLocation().add(0,1,0),40,.5,.6,.5,.2);
    p.sendMessage("§bLumi » §fYou can replay this tour any time from the compass wheel. Let's go!");
 }
 /** Something happened that a step may be waiting for: "power", "wheel" or "lumi". */
 void event(Player p,String what){
    int n=step(p);
    if(n==2&&what.equals("power")||n==3&&what.equals("wheel")||n==4&&what.equals("lumi"))
        Bukkit.getScheduler().runTaskLater(h,()->{if(step(p)==n)go(p,n+1);},n==3||n==4?40:15);
 }
 void tick(){
    if(h.t%10!=0)return;
    for(Player p:h.users.keySet()){
        Hop.Run r=h.users.get(p);if(r==null)continue;
        int n=step(p);
        if(n==0&&h.chosen(p)&&(h.stat(p,"xp")>40||h.stat(p,"acorns")>60)){h.put(p,"tutorial",99);continue;}   // not new
        if(n==0&&h.chosen(p)&&!r.mirror&&r.match==null&&!r.flat){start(p);continue;}
        if(n<1||n>5)continue;
        BossBar b=bars.get(p.getUniqueId());if(b==null){go(p,n);continue;}
        if(h.t%100==0&&r.wheel==null)h.toast(p,HELP[n]);
        if(n==1){Location from=walkFrom.get(p.getUniqueId());
            if(from==null||from.getWorld()!=p.getWorld()){walkFrom.put(p.getUniqueId(),p.getLocation());continue;}
            double d=from.distance(p.getLocation());b.setProgress(Math.min(.2,d/10*.2));
            if(d>10)go(p,2);}
        if(n==5&&h.t-stepAt.getOrDefault(p.getUniqueId(),h.t)>200)done(p);
    }
    for(UUID id:new ArrayList<>(bars.keySet()))if(Bukkit.getPlayer(id)==null){bars.remove(id).removeAll();}
 }
}
