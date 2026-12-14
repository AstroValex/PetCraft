package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.*;

// A shared, non-destructive plaza event. No block edits, hostile AI or player damage.
final class RootWatch {
 final Hop h;
 RootWatch(Hop plugin){h=plugin;}
 BossBar bar;
 final List<Slime> pests=new ArrayList<>();
 final Map<UUID,Integer> punches=new HashMap<>();
 int next=20*60*30,begin,health;
 long until;
 boolean nearby(Player p){
    Hop.Run r=h.users.get(p);
    return r!=null&&h.chosen(p)&&r.match==null&&r.home==null&&r.ride<0&&!r.mirror
        &&p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(0,0,25))<55*55;
 }
 boolean start(){
    if(bar!=null||until>System.currentTimeMillis()||h.users.keySet().stream().noneMatch(this::nearby))return false;
    health=100;begin=h.t;
    bar=Bukkit.createBossBar("Heartwood • punch the root slimes!",BarColor.GREEN,BarStyle.SEGMENTED_10);
    for(Player p:h.users.keySet())if(nearby(p))p.sendTitle("§aProtect Heartwood!","South gate • go out past the wooden arch",4,64,8);
    return true;
 }
 void hit(Player p){
    if(bar==null||!nearby(p)||h.t-punches.getOrDefault(p.getUniqueId(),-20)<5)return;
    Location here=p.getEyeLocation();
    Slime target=null;double best=3.25;
    for(Slime m:pests){
        var diff=m.getLocation().add(0,.46,0).toVector().subtract(here.toVector());
        double d=diff.length();
        if(d<best&&(d<1||diff.normalize().dot(here.getDirection())>.65)){best=d;target=m;}
    }
    if(target==null)return;
    punches.put(p.getUniqueId(),h.t);
    h.w.spawnParticle(Particle.HAPPY_VILLAGER,target.getLocation(),19,.32,.42,.32,.03);
    h.w.playSound(target.getLocation(),Sound.ENTITY_SLIME_SQUISH,1,1.5f);
    pests.remove(target);target.remove();
 }
 static boolean wave(int age){return age>=140&&age<1340&&(age-140)%60==0;}
 static int batch(int count){return Math.min(5,1+(count-1)/2);}
 void tick(){
    if(h.t%40==0){
        if(until>0&&System.currentTimeMillis()>=until){
            until=0;h.getConfig().set("sillyUntil",0);h.dirty=true;
            for(Mob m:h.village.animals.values())if("Dinnerbone".equals(m.getCustomName())){m.setCustomName(null);h.models.getScoreboard().getTeam("pcTumble").removeEntry(m.getUniqueId().toString());}
        }
        if(until>0)for(Mob m:h.village.animals.values())if((m.getEntityId()&1)==0){m.setCustomNameVisible(false);h.models.getScoreboard().getTeam("pcTumble").addEntry(m.getUniqueId().toString());m.setCustomName("Dinnerbone");}
    }
    if(bar==null){
        if(h.t>=next&&h.t%200==0)start();
        return;
    }
    if(h.t%2!=0)return;
    int age=h.t-begin,count=0;
    for(Player p:h.users.keySet()){
        if(nearby(p))count++;
        if(h.users.get(p).match==null){if(!bar.getPlayers().contains(p))bar.addPlayer(p);}
        else if(bar.getPlayers().contains(p))bar.removePlayer(p);
    }
    if(h.users.isEmpty()){stop();return;}
    if(wave(age)){
        int batch=batch(count);
        for(int i=0;i<batch;i++){
            int x=((age-140)/60+i)%3*6-6;
            Slime s=h.actor(h.at(x,0,33),Slime.class,.78);s.setSize(2);
            s.setGlowing(true);pests.add(s);
        }
    }
    for(var it=pests.iterator();it.hasNext();){
        Slime s=it.next();Location l=s.getLocation();
        if(!s.isValid()){it.remove();health=Math.max(0,health-10);continue;}
        if(l.getZ()<20){
            it.remove();s.remove();health=Math.max(0,health-10);
            h.w.playSound(l,Sound.BLOCK_WOOD_BREAK,1,.7f);
        }else{
            l.setZ(l.getZ()-.16);l.setX(l.getX()+(.5-l.getX())*.016);
            l.setY(100+.48*Math.abs(Math.sin((age+s.getEntityId())*.15)));l.setYaw(180);s.teleport(l);
        }
    }
    bar.setProgress(health*.01);bar.setColor(health>40?BarColor.GREEN:BarColor.RED);
    bar.setTitle("Heartwood "+health+"% • "+(age<140?"South gate • starts in "+((140-age+19)/20):"Punch slimes at south gate")+" • "+Math.max(0,(1520-age)/20)+"s");
    if(health==0||age>=1520){
        if(health==0){
            until=System.currentTimeMillis()+3600000L;h.getConfig().set("sillyUntil",until);h.dirty=true;
        }
        for(Player p:h.users.keySet()){
            if(health==0)p.sendMessage("§dTopsy-turvy hour! The woodland animals forgot which way is up.");
            else if(punches.containsKey(p.getUniqueId())){h.earn(p,20);p.sendTitle("§aTree saved!","+20 Acorns",4,42,6);}
        }
        stop();
    }
 }
 void stop(){
    for(var m:pests)m.remove();pests.clear();punches.clear();
    if(bar!=null)bar.removeAll();bar=null;next=h.t+36000;
 }
}
