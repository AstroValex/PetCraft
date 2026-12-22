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
 final List<LivingEntity> pests=new ArrayList<>();
 final Map<UUID,Integer> punches=new HashMap<>();
 int next=20*60*8,begin,health;
 long until;
 boolean nearby(Player p){
    Hop.Run r=h.users.get(p);
    return r!=null&&h.chosen(p)&&!h.tutorial.active(p)&&r.match==null&&r.home==null&&r.ride<0&&!r.mirror
        &&p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(0,0,25))<55*55;
 }
 boolean start(){
    if(bar!=null||until>System.currentTimeMillis()||h.users.keySet().stream().noneMatch(this::nearby))return false;
    health=100;begin=h.t;
    bar=Bukkit.createBossBar("Heartwood • repel the raiders!",BarColor.GREEN,BarStyle.SEGMENTED_10);
    for(Player p:h.users.keySet())if(nearby(p))p.sendTitle("§aProtect Heartwood!","South gate • go out past the wooden arch",4,64,8);
    return true;
 }
 static final String[] names={"Bramble crawler","Honey blob","Spore spinner","Shard skitter","Frost blob","Ember blob","Bog blob","Dune crawler"};
 final LivingEntity[] roaming=new LivingEntity[8];
 final int[] expires=new int[8],hits=new int[8];
 final Map<UUID,Integer> last=new HashMap<>();
 final Random random=new Random();
 static int region(int x,int z){return Wilds.hub(x,z)<10||Math.hypot(x,z)<105?-1:Wilds.dunes(x,z)<36?7:Wilds.area(x,z);}
 LivingEntity spawn(int n,Location l){
    LivingEntity a=switch(n){
        case 0,7->h.actor(l,Spider.class,.5);
        case 2,3->h.actor(l,CaveSpider.class,.7);
        case 5->h.actor(l,MagmaCube.class,.7);
        default->h.actor(l,Slime.class,.7);
    };
    if(a instanceof Slime slime)slime.setSize(2);
    a.setCanPickupItems(false);a.setCustomName("§c"+names[n]);a.setCustomNameVisible(false);return a;
 }
 int progress(Player p){return h.stat(p,"patrolDay")==h.adventure.day()?h.stat(p,"patrol"):0;}
 static boolean drop(int roll){return roll>=0&&roll<2;}
 void reward(Player p,int amount){
    h.plaza.xp(p,amount);h.toast(p,"+"+amount+" XP");
    int n=progress(p);
    if(n<3){
        h.put(p,"patrolDay",h.adventure.day());h.put(p,"patrol",n+1);
        if(n==2){h.earn(p,20);p.sendMessage("§aGrove patrol complete • +20 Acorns");}
    }
    if(h.stat(p,"briar")==0&&drop(random.nextInt(100))){
        h.put(p,"briar",1);p.sendTitle("§6Briar crown!","§fMy Outfit → Head",5,60,10);
    }
 }
 void cleanup(){for(var m:roaming)if(m!=null)m.remove();Arrays.fill(roaming,null);last.clear();}
 void patrol(){
    last.values().removeIf(t->h.t-t>20);
    boolean[] tried=new boolean[8];
    for(int i=0;i<8;i++)if(roaming[i]!=null){
        var a=roaming[i];
        if(!a.isValid()||expires[i]<=h.t){a.remove();roaming[i]=null;continue;}
        Location l=a.getLocation();Player nearest=null;double distance=100;
        for(Player p:h.users.keySet())if(h.festival.free(p)){
            double d=l.distanceSquared(p.getLocation());if(d<distance){nearest=p;distance=d;}
        }
        if(nearest!=null&&distance>2&&a.hasLineOfSight(nearest)){
            var v=nearest.getLocation().subtract(l).toVector().setY(0);
            if(v.lengthSquared()<1)continue;
            l.add(v.normalize().multiply(.32)).setDirection(v);
            if(region(l.getBlockX(),l.getBlockZ())==i&&l.getBlock().isPassable()&&l.clone().add(0,1,0).getBlock().isPassable()
                &&l.clone().subtract(0,.2,0).getBlock().getType().isSolid())a.teleport(l);
        }
    }
    if(h.t%200!=0)return;
    for(Player p:h.users.keySet())if(h.festival.free(p)){
        var l=p.getLocation();int n=region(l.getBlockX(),l.getBlockZ());
        if(n<0||tried[n]||roaming[n]!=null)continue;
        tried[n]=true;if(random.nextDouble()>.55)continue;
        for(int j=0;j<14;j++){
            double a=random.nextDouble()*Math.PI*2,d=10+random.nextInt(11);
            int x=l.getBlockX()+(int)Math.round(Math.cos(a)*d),z=l.getBlockZ()+(int)Math.round(Math.sin(a)*d);
            if(region(x,z)!=n||Math.hypot(x,z)>290||!h.w.isChunkLoaded(x>>4,z>>4))continue;
            int y=Wilds.height(x,z)+1;if(y<=99||Math.abs(y-l.getY())>4)continue;
            Location spot=new Location(h.w,x+.5,y,z+.5);
            if(!spot.clone().subtract(0,1,0).getBlock().getType().isSolid()||!spot.getBlock().getType().isAir()||!spot.clone().add(0,1,0).getBlock().getType().isAir())continue;
            roaming[n]=spawn(n,spot);hits[n]=2;expires[n]=h.t+1800;break;
        }
    }
 }
 /** A real left-click on a critter. Cute but squishy: two bops and it poofs into XP. */
 boolean strike(Player p,Entity e){
    if(!(e instanceof LivingEntity target))return false;
    boolean defense=pests.contains(target);int n=Arrays.asList(roaming).indexOf(target);
    if(!defense&&n<0)return false;
    if(h.t-last.getOrDefault(p.getUniqueId(),-20)<6)return true;
    last.put(p.getUniqueId(),h.t);
    target.playHurtAnimation(p.getLocation().getYaw());
    h.w.playSound(target.getLocation(),target instanceof Slime?Sound.ENTITY_SLIME_HURT:Sound.ENTITY_SPIDER_HURT,1,1.3f);
    var push=target.getLocation().subtract(p.getLocation()).toVector().setY(0);
    if(push.lengthSquared()>.01){Location to=target.getLocation().add(push.normalize().multiply(.6));if(to.getBlock().isPassable())target.teleport(to);}
    if(defense){punches.put(p.getUniqueId(),h.t);pests.remove(target);}
    else{if(--hits[n]>0){target.setGlowing(true);return true;}roaming[n]=null;}
    h.w.spawnParticle(target instanceof Slime?Particle.ITEM_SLIME:Particle.POOF,target.getLocation().add(0,.3,0),18,.3,.3,.3,.05);
    h.w.playSound(target.getLocation(),Sound.ENTITY_SLIME_SQUISH,1,1.5f);
    target.remove();reward(p,defense?3:8);
    return true;
 }
 void hit(Player p){
    if(h.t-last.getOrDefault(p.getUniqueId(),-20)<6)return;
    boolean defense=bar!=null&&nearby(p);
    if(!defense&&!h.festival.free(p))return;
    Location here=p.getEyeLocation();
    LivingEntity target=null;double best=3.4;
    for(LivingEntity m:defense?pests:Arrays.asList(roaming)){
        if(m==null||!m.isValid())continue;
        var diff=m.getLocation().add(0,m.getHeight()*.55,0).toVector().subtract(here.toVector());
        double d=diff.length();
        if(d<best&&(d<.8||diff.normalize().dot(here.getDirection())>.83)&&p.hasLineOfSight(m)){best=d;target=m;}
    }
    if(target==null)return;
    last.put(p.getUniqueId(),h.t);
    h.w.spawnParticle(Particle.HAPPY_VILLAGER,target.getLocation(),12,.32,.42,.32,.03);
    h.w.playSound(target.getLocation(),Sound.ENTITY_SLIME_SQUISH,1,1.5f);
    if(defense){punches.put(p.getUniqueId(),h.t);pests.remove(target);}
    else{
        int n=Arrays.asList(roaming).indexOf(target);
        if(--hits[n]>0){target.setGlowing(true);return;}
        roaming[n]=null;
    }
    target.remove();reward(p,defense?3:8);
 }
 static boolean wave(int age){return age>=100&&age<1100&&(age-100)%40==0;}
 static int batch(int count){return Math.min(5,1+(count-1)/2);}
 void tick(){
    if(h.t%10==0)patrol();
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
        if(h.users.get(p).match==null&&!h.tutorial.active(p)){if(!bar.getPlayers().contains(p))bar.addPlayer(p);}
        else if(bar.getPlayers().contains(p))bar.removePlayer(p);
    }
    if(h.users.isEmpty()){stop();return;}
    if(wave(age)){
        int batch=batch(count);
        for(int i=0;i<batch;i++){
            int x=((age-100)/40+i)%3*6-6;
            LivingEntity s=spawn(((age-100)/40+i)%8,h.at(x,0,33));
            s.setGlowing(true);pests.add(s);
        }
    }
    for(var it=pests.iterator();it.hasNext();){
        LivingEntity s=it.next();Location l=s.getLocation();
        if(!s.isValid()){it.remove();health=Math.max(0,health-10);continue;}
        if(l.getZ()<20){
            it.remove();s.remove();health=Math.max(0,health-10);
            h.w.playSound(l,Sound.BLOCK_WOOD_BREAK,1,.7f);
        }else{
            l.setZ(l.getZ()-.24);l.setX(l.getX()+(.5-l.getX())*.016);
            l.setY(100+.48*Math.abs(Math.sin((age+s.getEntityId())*.15)));l.setYaw(180);s.teleport(l);
        }
    }
    if(h.t%20==0&&health<100)for(Player p:h.users.keySet())if(nearby(p)&&health<=40)p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.NAUSEA,60,0,false,false,false));
    bar.setProgress(health*.01);bar.setColor(health>40?BarColor.GREEN:BarColor.RED);
    bar.setTitle("Heartwood "+health+"% • "+(age<100?"South gate • starts in "+((100-age+19)/20):"Punch raiders at south gate")+" • "+Math.max(0,(1240-age)/20)+"s");
    if(health==0||age>=1240){
        if(health==0){
            until=System.currentTimeMillis()+3600000L;h.getConfig().set("sillyUntil",until);
            h.flipUntil=System.currentTimeMillis()+600000L;h.getConfig().set("flipUntil",h.flipUntil);h.dirty=true;
        }
        for(Player p:h.users.keySet()){
            if(health==0){
                p.sendTitle("§d§lTOPSY-TURVY!","§fThe tree is dizzy • everyone is upside down for 10 minutes",5,80,15);
                p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.NAUSEA,20*60,0,false,false,false));
                p.playSound(p.getLocation(),Sound.ENTITY_ILLUSIONER_CAST_SPELL,1,.7f);
                h.pet(p,h.users.get(p));
            }
            else if(punches.containsKey(p.getUniqueId())){h.earn(p,20);p.sendTitle("§aTree saved!","+20 Acorns",4,42,6);}
        }
        stop();
    }
 }
 void stop(){
    for(var m:pests)m.remove();pests.clear();punches.clear();
    if(bar!=null)bar.removeAll();bar=null;next=h.t+18000;
 }
}
