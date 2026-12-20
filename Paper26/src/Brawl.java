package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;
/** Server-authoritative animal arena; no native PvP, inventories or mods required. */
final class Brawl {
 final Arcade.Match m;final Hop h;
 static final class Fighter {
    final LivingEntity body;int hp=100,ammo=3,guard,hitAt,shotAt,lootAt;boolean out;
    Fighter(LivingEntity body){this.body=body;}
 }
 final Map<LivingEntity,Fighter> fighters=new LinkedHashMap<>();
 final Map<String,Integer> crates=new HashMap<>();
 LivingEntity winner;int finishAt;
 Brawl(Arcade.Match match,Hop plugin){m=match;h=plugin;}
 void start(){
    for(Player p:m.team){fighters.put(p,new Fighter(p));items(p);}
    for(LivingEntity a:m.helpers)fighters.put(a,new Fighter(a));
    for(int[] c:BrawlArena.CHESTS){
        var d=m.show(c[0],1.5,c[1],AMETHYST_SHARD,.55f,null);d.setBrightness(new Display.Brightness(15,15));
    }
 }
 boolean alive(Player p){Fighter f=fighters.get(p);return f!=null&&!f.out;}
 boolean active(Fighter f){return f!=null&&!f.out&&h.t>=m.begin&&finishAt==0;}
 int aliveCount(){return (int)fighters.values().stream().filter(f->!f.out).count();}
 void items(Player p){
    Fighter f=fighters.get(p);if(f==null)return;
    p.getInventory().setItem(1,h.item(p,STICK,"§dStarbolt • "+f.ammo+" charges",null,"§fRight-click to launch a starbolt","§fLoot chests to reload"));
    p.getInventory().setItem(2,h.item(p,WOODEN_SWORD,"§6Paw strike",null,"§fLeft-click near an opponent"));
 }
 void melee(Player p){
    if(p.getInventory().getHeldItemSlot()!=2)return;
    Fighter f=fighters.get(p);if(!active(f)||h.t<f.hitAt)return;
    Location origin=p.getEyeLocation();Vector direction=origin.getDirection().setY(0).normalize();
    Fighter target=fighters.values().stream().filter(a->a!=f&&!a.out&&a.body.getLocation().distanceSquared(p.getLocation())<=10
        &&direction.dot(a.body.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0).normalize())>.2)
        .min(Comparator.comparingDouble(a->a.body.getLocation().distanceSquared(p.getLocation()))).orElse(null);
    f.hitAt=h.t+13;if(target!=null&&clear(p.getLocation().add(0,.65,0),target.body.getLocation().add(0,.65,0)))damage(target,16,f);
 }
 boolean clear(Location a,Location b){
    Vector d=b.toVector().subtract(a.toVector());return d.lengthSquared()<.01||h.w.rayTraceBlocks(a,d.clone().normalize(),d.length(),FluidCollisionMode.NEVER,true)==null;
 }
 void shoot(Player p){
    Fighter f=fighters.get(p);if(!active(f))return;
    fire(f,p.getEyeLocation(),p.getEyeLocation().getDirection());
 }
 void fire(Fighter f,Location start,Vector direction){
    if(f.ammo<=0||h.t<f.shotAt)return;
    f.ammo--;f.shotAt=h.t+25;if(f.body instanceof Player p)items(p);
    Vector dir=direction.clone().normalize();
    Fighter hit=null;
    for(double d=.6;d<=22;d+=.42){
        Location l=start.clone().add(dir.clone().multiply(d));
        if(!l.getBlock().isPassable())break;
        h.w.spawnParticle(Particle.END_ROD,l,1,0,0,0,0);
        hit=fighters.values().stream().filter(a->a!=f&&!a.out&&a.body.getLocation().add(0,.55,0).distanceSquared(l)<1.05)
            .findFirst().orElse(null);
        if(hit!=null)break;
    }
    h.w.playSound(start,Sound.ENTITY_FIREWORK_ROCKET_LAUNCH,.8f,1.65f);
    if(hit!=null)damage(hit,22,f);
 }
 void damage(Fighter f,int amount,Fighter attacker){
    if(f.out)return;int actual=h.t<f.guard?Math.max(1,amount/2):amount;f.hp=Math.max(0,f.hp-actual);
    Location l=f.body.getLocation();h.w.spawnParticle(Particle.CRIT,l.clone().add(0,.5,0),12,.35,.35,.35,.07);
    if(attacker!=null){
        Vector away=l.toVector().subtract(attacker.body.getLocation().toVector()).setY(0);
        if(away.lengthSquared()>.02&&f.body instanceof Player p)p.setVelocity(away.normalize().multiply(.38).setY(.17));
    }
    if(f.hp==0)eliminate(f);
 }
 String name(LivingEntity e){return e instanceof Player p?p.getName():e.getCustomName();}
 void eliminate(Fighter f){
    f.out=true;Location l=f.body.getLocation();
    h.w.spawnParticle(Particle.FIREWORK,l.add(0,.7,0),24,.5,.5,.5,.12);
    for(Player p:m.team)p.sendMessage("§dStarfall » §f"+name(f.body)+" §7was knocked out!");
    if(f.body instanceof Player p){
        h.travel(p,h.at(m.cx,13,0));m.frozen.add(p);p.sendTitle("§dKnocked out","§fWatch the last animals battle • Exit to leave",4,55,8);
    }else f.body.remove();
 }
 boolean loot(Player p,org.bukkit.block.Block b){
    if(b==null||b.getType()!=CHEST||!BrawlArena.chest(b.getX()-m.cx,b.getZ()))return false;
    Fighter f=fighters.get(p);if(active(f))loot(f,b.getX()-m.cx,b.getZ());return true;
 }
 void loot(Fighter f,int x,int z){
    String k=x+":"+z;
    if(crates.getOrDefault(k,0)>h.t){if(f.body instanceof Player p)h.toast(p,"Chest recharges in "+((crates.get(k)-h.t+19)/20)+"s");return;}
    crates.put(k,h.t+500);f.lootAt=h.t+30;
    int choice=new Random().nextInt(3);String message;
    if(choice==0){f.hp=Math.min(100,f.hp+30);message="+30 HP";}
    else if(choice==1){f.ammo=Math.min(8,f.ammo+3);message="+3 starbolts";}
    else{f.guard=h.t+180;message="Shield • 9 seconds";}
    h.w.spawnParticle(Particle.WAX_ON,h.at(m.cx+x,1,z),20,.45,.45,.45,.02);
    h.w.playSound(f.body.getLocation(),Sound.BLOCK_CHEST_OPEN,.9f,1.4f);
    if(f.body instanceof Player p){items(p);h.toast(p,message);}
 }
 void bot(Fighter f,int radius){
    LivingEntity a=f.body;Location l=a.getLocation();
    Fighter target=fighters.values().stream().filter(b->b!=f&&!b.out).min(Comparator.comparingDouble(b->b.body.getLocation().distanceSquared(l))).orElse(null);
    if(target==null)return;
    Location goal=target.body.getLocation();double dist=l.distanceSquared(goal);
    double r=Math.hypot(l.getX()-m.cx-.5,l.getZ()-.5);
    if(r>radius-1){goal=h.at(m.cx,0,0);m.walk(a,goal,m.boost(a,.34,true));return;}
    if(dist<8&&h.t>=f.hitAt&&clear(l.clone().add(0,.6,0),goal.clone().add(0,.6,0))){
        f.hitAt=h.t+(a.getType()==EntityType.WOLF?14:18);damage(target,a.getType()==EntityType.PIG?19:14,f);
    }else if(dist<140&&dist>8&&f.ammo>0&&h.t>=f.shotAt&&clear(l.clone().add(0,.65,0),goal.clone().add(0,.55,0))){
        Location origin=l.clone().add(0,.65,0);Vector dir=goal.clone().add(0,.55,0).toVector().subtract(origin.toVector());
        dir.add(new Vector(Math.sin(h.t*.2)*.14,0,Math.cos(h.t*.17)*.14));fire(f,origin,dir);
    }
    if((f.hp<62||f.ammo==0)&&h.t>=f.lootAt){
        int[] best=null;double d=Double.MAX_VALUE;
        for(int[] c:BrawlArena.CHESTS){
            if(Math.hypot(c[0],c[1])>=radius-1||crates.getOrDefault(c[0]+":"+c[1],0)>h.t)continue;
            double distance=l.distanceSquared(h.at(m.cx+c[0],0,c[1]));if(distance<d){d=distance;best=c;}
        }
        if(best!=null){
            if(d<4){loot(f,best[0],best[1]);return;}
            goal=h.at(m.cx+best[0],0,best[1]);
        }
    }
    m.walk(a,goal,m.boost(a,.31,dist>6));
 }
 void leave(Player p){fighters.remove(p);}
 void tick(){
    if(finishAt>0){if(h.t>=finishAt)m.finish(true);return;}
    int elapsed=h.t-m.begin,radius=BrawlArena.radius(elapsed);
    if(elapsed>0&&elapsed%400==0&&radius<19)for(Player p:m.team){p.sendTitle("§dStorm closing","§fGet inside the purple circle",1,28,5);p.playSound(p.getLocation(),Sound.BLOCK_BEACON_DEACTIVATE,.6f,1.3f);}
    if(h.t%20==0)for(int[] c:BrawlArena.CHESTS)if(crates.getOrDefault(c[0]+":"+c[1],0)<=h.t)
        h.w.spawnParticle(Particle.END_ROD,h.at(m.cx+c[0],1.45,c[1]),4,.2,.35,.2,.01);
    if(h.t%8==0){
        for(int n=0;n<40;n++){
            double a=n*Math.PI/20;Location l=h.at(m.cx+radius*Math.cos(a),.3,radius*Math.sin(a));
            h.w.spawnParticle(Particle.DUST,l,2,.06,.22,.06,0,new Particle.DustOptions(Color.fromRGB(193,82,246),1.4f));
        }
    }
    for(Fighter f:new ArrayList<>(fighters.values())){
        if(f.out)continue;
        Location l=f.body.getLocation();
        if(l.getY()<98){eliminate(f);continue;}
        if(h.t%20==0&&Math.hypot(l.getX()-m.cx-.5,l.getZ()-.5)>radius)damage(f,elapsed>1800?14:7,null);
        if(f.out)continue;
        if(f.body instanceof Player p){
            if(h.t%10==0)h.toast(p,"§c♥ "+f.hp+"  §d✦ "+f.ammo+"  §f"+aliveCount()+" left  §7Storm "+radius+"m");
        }else bot(f,radius);
    }
    if(h.t%200==0)for(Player p:m.team)if(alive(p))p.playSound(p.getLocation(),Sound.BLOCK_BEACON_AMBIENT,.5f,1.3f);
    for(var board:m.clocks)board.setText("§d§lSTARFALL\n§f"+aliveCount()+" animals remain\n§7Storm radius "+radius);
    if(aliveCount()<=1||h.t>=m.end){
        winner=fighters.values().stream().filter(f->!f.out).max(Comparator.comparingInt(f->f.hp)).map(f->f.body).orElse(null);
        for(Player p:m.team){
            p.sendTitle(winner==p?"§6Starfall champion":"§dRound complete",winner==null?"§fThe storm won!":"§f"+name(winner)+" wins",4,60,8);
            m.frozen.add(p);
        }
        h.w.spawnParticle(Particle.FIREWORK,h.at(m.cx,7,0),90,3,2,3,.15);finishAt=h.t+65;
    }
 }
}
