package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** Cookie Chaos in the Giant Living Room.
 *  A cookie hides somewhere random (never near an edge). Find it, carry it home and land in the picnic basket.
 *  Vacuums hunt you and can drive straight up furniture walls. If one catches the carrier, the cookie drops
 *  right there; nobody grabs it within 7 seconds and it fades away to a new hiding place.
 *  Score and time live on the boss bar. No hints. */
final class Cookies {
 final Arcade.Match m;final Hop h;
 static final int GOAL=4,DROP_WAIT=140,FADE=30;
 Cookies(Arcade.Match match,Hop plugin){m=match;h=plugin;}

 final class Vac {
    final ItemDisplay body;Location at;List<int[]> path=new ArrayList<>();int replan,stun,climbing;
    Vac(ItemDisplay d){body=d;at=d.getLocation().subtract(0,.45,0);}
 }
 final List<Vac> vacs=new ArrayList<>();
 ItemDisplay cookie;          // the cookie on the floor or carried
 Player carrier;LivingEntity npcCarrier;
 int droppedAt=-1,fadeAt=-1,lastSpot=-1,score;
 BossBar bar;
 final Map<Player,Integer> safe=new HashMap<>();
 final Random rng=new Random();

 Location at(double x,double y,double z){return new Location(h.w,m.cx+x,LivingRoom.FLOOR+y,z);}
 Location spawn(int n){return at(LivingRoomData.SPAWN_X+.5-(n%2)*1.2,0,LivingRoomData.SPAWN_Z+.5+(n/2)*1.2-1.2);}

 void start(){
    bar=Bukkit.createBossBar("",BarColor.YELLOW,BarStyle.SEGMENTED_10);
    for(Player p:m.team){
        bar.addPlayer(p);
        p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION,20*60*12,0,false,false,false));
        p.sendTitle("§6§lCookie Chaos","§fFind the cookie • bring it to the picnic basket",3,70,10);
    }
    wave();
 }
 void hud(){
    int seconds=Math.max(0,(m.end-Math.max(h.t,m.begin)+19)/20);
    String status=carrier!=null?"§a"+carrier.getName()+" has it!":npcCarrier!=null?"§a"+npcCarrier.getCustomName()+" has it!"
        :droppedAt>=0?"§cDropped! Grab it":"§fSearch the room";
    bar.setTitle("");bar.setVisible(false);
    for(Player p:m.team)h.sidebar(p,"§6§l🍪 COOKIE CHAOS",List.of("§fCookies saved §e"+score+" §7/ "+GOAL,"§fTime §e"+String.format("%d:%02d",seconds/60,seconds%60),"§8─────────────",status,"§8─────────────","§7Find the cookie • bring it","§7to the picnic basket"));
    bar.setProgress(Math.max(0,Math.min(1,seconds/(double)((m.end-m.begin)/20))));
 }

 // -------------------------------------------------------------- cookie
 int[] pick(){
    int[][] s=LivingRoomData.SPOTS;int best=-1;
    for(int tries=0;tries<30;tries++){
        int i=rng.nextInt(s.length);if(i==lastSpot)continue;
        if(lastSpot>=0){int[] a=s[lastSpot];if(Math.abs(a[0]-s[i][0])+Math.abs(a[2]-s[i][2])<24)continue;}
        best=i;break;
    }
    if(best<0)best=rng.nextInt(s.length);
    lastSpot=best;return s[best];
 }
 void place(int[] c){
    Location l=at(c[0]+.5,c[1]+.55,c[2]+.5);
    if(cookie==null||!cookie.isValid())cookie=m.show(0,0,0,COOKIE,1.5f,"cookie");
    cookie.teleport(l);setScale(1.5f);
 }
 void setScale(float s){var tr=cookie.getTransformation();tr.getScale().set(s);cookie.setInterpolationDelay(0);cookie.setInterpolationDuration(4);cookie.setTransformation(tr);}
 void wave(){
    carrier=null;npcCarrier=null;droppedAt=-1;fadeAt=-1;
    place(pick());
    int want=1+score;
    while(vacs.size()<want)addVac();
    for(Player p:m.team){
        p.sendTitle("§6Cookie "+(score+1)+" / "+GOAL,"§f"+vacs.size()+" vacuum"+(vacs.size()==1?"":"s")+" on the loose",3,40,8);
        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1.35f);
    }
 }
 void addVac(){
    int[][] s=LivingRoomData.SPOTS;int[] c=null;
    for(int t=0;t<40;t++){
        int[] a=s[rng.nextInt(s.length)];
        if(a[1]!=0)continue;
        if(Math.abs(a[0]-LivingRoomData.SPAWN_X)+Math.abs(a[2]-LivingRoomData.SPAWN_Z)<30)continue;
        boolean crowd=false;for(Vac v:vacs)if(v.at.distanceSquared(at(a[0]+.5,a[1],a[2]+.5))<36)crowd=true;
        if(!crowd){c=a;break;}
    }
    if(c==null)c=new int[]{-20,0,-20};
    ItemDisplay d=m.show(c[0],c[1]+.45,c[2],BLACK_CONCRETE,1.7f,"vacuum");
    d.setBillboard(Display.Billboard.FIXED);d.setTeleportDuration(3);
    Vac v=new Vac(d);v.stun=h.t+50;vacs.add(v);
 }
 /** A carrier was caught: the cookie falls where they were. */
 void drop(Location where){
    if(cookie==null)return;
    carrier=null;npcCarrier=null;
    int[] g=LivingRoom.ground(where.getX()-m.cx,where.getY()-LivingRoom.FLOOR,where.getZ());
    cookie.teleport(at(g[0]+.5,g[1]+.55,g[2]+.5));setScale(1.5f);
    droppedAt=h.t;fadeAt=-1;
    h.w.playSound(cookie.getLocation(),Sound.ENTITY_ITEM_PICKUP,.8f,.6f);
 }
 void dropIfCarrying(Player p){if(carrier==p)drop(p.getLocation());}

 // -------------------------------------------------------------- tick
 void tick(){
    if(h.t%10==0)hud();
    if(m.feast>0){m.feastTick();return;}
    for(Player p:m.team){
        Location l=p.getLocation();double x=l.getX()-m.cx,z=l.getZ();
        if(x<LivingRoom.X0||x>LivingRoom.X1+1||z<LivingRoom.Z0||z>LivingRoom.Z1+1||l.getY()<LivingRoom.FLOOR-2||l.getY()>LivingRoom.FLOOR+64){
            dropIfCarrying(p);h.travel(p,spawn(m.team.indexOf(p)));
        }
    }
    cookieTick();
    vacuums();
    if(h.t>=m.end)m.finish(true);
 }
 void cookieTick(){
    if(cookie==null)return;
    if(carrier!=null){
        Location l=carrier.getLocation();
        cookie.teleport(l.clone().add(0,1.9,0));
        if(h.t%4==0)h.w.spawnParticle(Particle.ITEM,l.clone().add(0,1.8,0),2,.15,.1,.15,.02,new ItemStack(COOKIE));
        if(LivingRoom.inBasket(l.getX()-m.cx,l.getY()-LivingRoom.FLOOR,l.getZ())&&(carrier.isOnGround()||!l.clone().subtract(0,.15,0).getBlock().isPassable())){
            deliver(carrier.getName(),l);
        }
        return;
    }
    if(npcCarrier!=null){cookie.teleport(npcCarrier.getLocation().add(0,1.4,0));return;}
    // lying somewhere: gentle bob, pick-up, and the 7 second fade back to a new hiding place
    Location l=cookie.getLocation();
    if(fadeAt<0){
        var tr=cookie.getTransformation();tr.getLeftRotation().rotationY(h.t*.06f);cookie.setTransformation(tr);
    }
    for(Player p:m.team){
        if(safe.getOrDefault(p,0)>h.t)continue;
        if(p.getLocation().add(0,.5,0).distanceSquared(l)<2.6){
            carrier=p;droppedAt=-1;fadeAt=-1;setScale(1.1f);
            for(Player a:m.team){
                h.toast(a,a==p?"§aGot it! Land in the picnic basket":"§a"+p.getName()+" has the cookie • protect them");
                a.playSound(a.getLocation(),Sound.ENTITY_ITEM_PICKUP,.8f,1.4f);
            }
            hud();return;
        }
    }
    if(droppedAt>=0&&fadeAt<0&&h.t-droppedAt>=DROP_WAIT){fadeAt=h.t;}
    if(fadeAt>=0){
        float k=1f-(h.t-fadeAt)/(float)FADE;
        if(k<=0){fadeAt=-1;droppedAt=-1;place(pick());
            for(Player p:m.team)h.toast(p,"§7The cookie crumbled away… it’s hiding somewhere new");
            return;}
        if(h.t%2==0){setScale(1.5f*k);h.w.spawnParticle(Particle.ITEM,l,3,.2,.2,.2,.03,new ItemStack(COOKIE));}
    }
 }
 void deliver(String who,Location l){
    score++;carrier=null;npcCarrier=null;droppedAt=-1;fadeAt=-1;
    h.w.spawnParticle(Particle.HAPPY_VILLAGER,l,40,1.2,1,1.2,.05);
    h.w.spawnParticle(Particle.FIREWORK,l.clone().add(0,1,0),40,.6,.6,.6,.12);
    for(Player p:m.team){
        p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.8f,1.4f);
        p.sendTitle("§6"+score+" / "+GOAL,"§f"+who+" saved a cookie!",2,30,6);
    }
    m.score=score;
    if(score>=GOAL){for(Vac v:vacs)v.body.remove();vacs.clear();if(cookie!=null)cookie.remove();cookie=null;m.celebrate();return;}
    wave();
 }

 // -------------------------------------------------------------- vacuums
 Entity prey(Vac v){
    // whoever holds the cookie is the only target while it's being carried
    if(carrier!=null&&safe.getOrDefault(carrier,0)<=h.t)return carrier;
    if(npcCarrier!=null)return npcCarrier;
    Entity best=null;double bd=Double.MAX_VALUE;
    for(Player p:m.team){
        if(safe.getOrDefault(p,0)>h.t)continue;
        double d=p.getLocation().distanceSquared(v.at)-(p==carrier?400:0);
        if(d<bd){bd=d;best=p;}
    }
    if(npcCarrier!=null){double d=npcCarrier.getLocation().distanceSquared(v.at)-400;if(d<bd)best=npcCarrier;}
    return best;
 }
 void vacuums(){
    Set<Long> occupied=new HashSet<>();
    for(Vac v:vacs){int[] c=LivingRoom.ground(v.at.getX()-m.cx,v.at.getY()-LivingRoom.FLOOR,v.at.getZ());occupied.add(LivingRoom.key(c[0],c[1],c[2]));}
    double speed=.30+score*.05;
    for(Vac v:vacs){
        Location l=v.at;
        if(h.t%3==0){
            var tr=v.body.getTransformation();float w=(float)Math.sin(h.t*.4+v.body.getEntityId());
            tr.getLeftRotation().rotationZ(w*(h.t<v.stun?.22f:.04f));
            v.body.setInterpolationDelay(0);v.body.setInterpolationDuration(3);v.body.setTransformation(tr);
        }
        if(h.t<v.stun){if(h.t%4==0)h.w.spawnParticle(Particle.ELECTRIC_SPARK,l.clone().add(0,.4,0),3,.3,.3,.3,.02);continue;}
        Entity target=prey(v);if(target==null)continue;
        Location tl=target.getLocation();
        // caught?
        if(tl.clone().add(0,.4,0).distanceSquared(l.clone().add(0,.4,0))<1.7&&Math.abs(tl.getY()-l.getY())<1.3){
            catchUp(v,target);continue;
        }
        int[] me=LivingRoom.ground(l.getX()-m.cx,l.getY()-LivingRoom.FLOOR,l.getZ());
        if(v.path.isEmpty()||h.t>=v.replan){
            int[] goal=LivingRoom.ground(tl.getX()-m.cx,tl.getY()-LivingRoom.FLOOR+.2,tl.getZ());
            Set<Long> blocked=new HashSet<>(occupied);blocked.remove(LivingRoom.key(me[0],me[1],me[2]));
            v.path=LivingRoom.route(me,goal,true,blocked,9000);v.replan=h.t+12;
        }
        if(v.path.isEmpty()){
            // right next to the target on the same surface: drive straight at it
            Vector d=tl.toVector().subtract(l.toVector()).setY(0);
            if(d.lengthSquared()>.01&&d.lengthSquared()<4){Location n=l.clone().add(d.normalize().multiply(Math.min(speed,d.length())));
                if(n.getBlock().isPassable()){n.setDirection(d);move(v,n);}}
            continue;
        }
        int[] next=v.path.get(0);
        Location want=at(next[0]+.5,next[1],next[2]+.5);
        // don't drive into another vacuum
        boolean bump=false;
        for(Vac o:vacs)if(o!=v&&o.at.distanceSquared(want)<1.6&&o.at.distanceSquared(want)<l.distanceSquared(want)){bump=true;break;}
        if(bump){v.replan=h.t;continue;}
        double dy=want.getY()-l.getY();
        Vector flat=want.toVector().subtract(l.toVector()).setY(0);
        Location n;
        if(dy>.6){
            // climbing: rise against the face first, then roll over the top
            Location face=l.clone();double s=Math.min(dy,speed*.75);face.add(0,s,0);
            if(flat.lengthSquared()>.0001){face.setDirection(flat);}
            face.setPitch(-80);n=face;v.climbing=h.t+4;
            if(h.t%3==0)h.w.spawnParticle(Particle.ELECTRIC_SPARK,l.clone().add(0,.3,0),2,.15,.1,.15,.01);
        }else if(dy<-.6&&flat.length()<.35){
            n=l.clone().add(0,Math.max(dy,-speed*1.2),0);n.setPitch(80);
        }else{
            Vector step=want.toVector().subtract(l.toVector());
            if(step.length()<=speed){n=want.clone();v.path.remove(0);}
            else n=l.clone().add(step.normalize().multiply(speed));
            if(flat.lengthSquared()>.0001)n.setDirection(flat);
            n.setPitch(dy<-.6?60:0);
        }
        move(v,n);
    }
 }
 void move(Vac v,Location n){v.at=n;v.body.teleport(n.clone().add(0,.45,0));if(h.t%5==0)h.w.spawnParticle(Particle.CLOUD,n,1,.15,.02,.15,.005);}
 void catchUp(Vac v,Entity target){
    v.stun=h.t+40;v.path.clear();
    h.w.playSound(v.at,Sound.ENTITY_PLAYER_ATTACK_SWEEP,.9f,.7f);
    h.w.spawnParticle(Particle.CLOUD,target.getLocation().add(0,.6,0),20,.4,.4,.4,.06);
    if(target instanceof Player p){
        boolean had=carrier==p;
        if(had)drop(p.getLocation());
        safe.put(p,h.t+70);
        Location home=spawn(m.team.indexOf(p));h.travel(p,home);
        p.sendTitle("§cSucked up!",had?"§fYou dropped the cookie — go get it back!":"§fSpat out by the basket",1,30,6);
        p.playSound(p.getLocation(),Sound.ENTITY_PHANTOM_FLAP,.7f,.7f);
    }else if(target==npcCarrier){
        drop(target.getLocation());
        target.teleport(spawn(3));
    }
 }
 /** Animals bonk vacuums with a paw strike to stun them for a moment. */
 void hit(Player p){
    Location l=p.getLocation();
    for(Vac v:vacs)if(v.at.distanceSquared(l)<9){v.stun=h.t+45;v.path.clear();
        h.w.playSound(v.at,Sound.BLOCK_ANVIL_LAND,.4f,1.8f);}
 }

 // -------------------------------------------------------------- AI teammates
 LivingEntity seeker;List<int[]> seekPath=new ArrayList<>();int seekPlan;
 void aiTick(){
    if(m.helpers.isEmpty())return;
    if(seeker==null||!m.helpers.contains(seeker))seeker=m.helpers.get(0);
    Location sl=seeker.getLocation();
    int[] me=LivingRoom.ground(sl.getX()-m.cx,sl.getY()-LivingRoom.FLOOR+.2,sl.getZ());
    int[] goal=null;
    if(npcCarrier==seeker)goal=new int[]{LivingRoom.BASKET_X,0,LivingRoom.BASKET_Z};
    else if(carrier==null&&npcCarrier==null&&cookie!=null&&fadeAt<0){
        Location c=cookie.getLocation();goal=LivingRoom.ground(c.getX()-m.cx,c.getY()-LivingRoom.FLOOR,c.getZ());
    }
    if(goal!=null){
        if(seekPath.isEmpty()||h.t>=seekPlan){seekPath=LivingRoom.route(me,goal,false,null,14000);seekPlan=h.t+40;}
        walkPath(seeker,seekPath,m.boost(seeker,.34,true));
        if(npcCarrier==null&&cookie!=null&&carrier==null&&seeker.getLocation().distanceSquared(cookie.getLocation())<2.6){
            npcCarrier=seeker;droppedAt=-1;seekPath.clear();
            for(Player p:m.team)h.toast(p,"§a"+seeker.getCustomName()+" §ahas the cookie • keep vacuums away");
        }
        if(npcCarrier==seeker&&LivingRoom.inBasket(sl.getX()-m.cx,sl.getY()-LivingRoom.FLOOR,sl.getZ())){
            deliver(seeker.getCustomName(),sl);seeker.teleport(spawn(2));return;
        }
    }
    // the other animals run interference on the nearest vacuum
    for(LivingEntity a:m.helpers){
        if(a==seeker||vacs.isEmpty())continue;
        Vac v=vacs.stream().min(Comparator.comparingDouble(o->o.at.distanceSquared(a.getLocation()))).get();
        if(a.getLocation().distanceSquared(v.at)<5&&h.t>=m.npcImmune.getOrDefault(a,0)){
            v.stun=h.t+40;m.npcImmune.put(a,h.t+120);h.w.spawnParticle(Particle.ELECTRIC_SPARK,v.at,10,.3,.3,.3,.02);
        }
        if(v.at.getY()-LivingRoom.FLOOR<1.5)m.walk(a,v.at,m.boost(a,.3,true));
    }
 }
 void walkPath(LivingEntity a,List<int[]> path,double speed){
    if(path.isEmpty())return;
    int[] c=path.get(0);Location t=at(c[0]+.5,c[1],c[2]+.5),l=a.getLocation();
    Vector d=t.toVector().subtract(l.toVector());
    if(d.length()<=speed){a.teleport(t.setDirection(d.lengthSquared()>.001?d:l.getDirection()));path.remove(0);return;}
    Location n=l.add(d.normalize().multiply(speed));if(Math.abs(d.getY())<.8)n.setDirection(d);a.teleport(n);
 }
 void leave(Player p){dropIfCarrying(p);h.clearSidebar(p);if(bar!=null)bar.removePlayer(p);p.removePotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION);}
 void finish(){for(Player p:m.team)h.clearSidebar(p);if(bar!=null)bar.removeAll();for(Player p:m.team)p.removePotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION);}
}
