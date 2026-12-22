package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import static org.bukkit.Material.*;
import hop.LanternRoute.Step;

final class Festival {
 final Hop h;
 Festival(Hop h){this.h=h;}
 final List<Step> gates=LanternRoute.lamps();
 record Invite(UUID from,int expiry){}
 final Map<Player,Invite> invites=new HashMap<>();
 record Race(Player a,Player b,List<Step> path,int go,Map<Player,Integer> next){}
 final Map<Player,Race> active=new HashMap<>();
 final Set<Player> vault=new HashSet<>();
 LivingEntity keeper;
 final Map<Step,List<Step>> courses=new LinkedHashMap<>();
 void start(){
    try(var input=new java.io.DataInputStream(new java.io.BufferedInputStream(h.getResource("hop/courses.bin")))){
        int count=input.readInt();
        for(int i=0;i<count;i++){
            int n=input.readInt();var line=new ArrayList<Step>(n);
            for(int j=0;j<n;j++)line.add(new Step(input.readShort(),input.readShort(),input.readShort()));
            courses.put(line.getFirst(),List.copyOf(line));
        }
    }catch(java.io.IOException e){throw new IllegalStateException("Race routes",e);}
 }
 int checkpoint(List<Step> path,int index){
    for(int i=index+1;i<path.size();i++)if(gates.contains(path.get(i)))return i;
    return path.size()-1;
 }
 Fox bot(Player p,Location l){
    Fox fox=h.actor(l,Fox.class,.74);fox.setVisibleByDefault(false);p.showEntity(h,fox);
    fox.setCustomName("§6Ember");fox.setCustomNameVisible(true);bots.put(p,fox);return fox;
 }
 void close(){if(keeper!=null)keeper.remove();for(Fox fox:bots.values())fox.remove();bots.clear();}
 final Map<Player,Fox> bots=new HashMap<>();
 void practiceButton(Player p){
    h.button(p,4,FOX_SPAWN_EGG,"§6Lantern sprint • race Ember",()->{
        if(!free(p)){h.toast(p,"Leave the queue, seat or flight mode first");return;}
        begin(p,null);
    },"§fSolo practice • follow the cyan rings","§7No rewards • travel to cancel");
 }
 static double progress(int ticks,int length){return Math.max(0,Math.min(length-1,ticks/5.0));}
 void removeBot(Player p){Fox fox=bots.remove(p);if(fox!=null)fox.remove();}
 boolean pace(Player p,Race race,int time){
    Fox fox=bots.get(p);

    if(time<0)return false;
    var path=race.path;double distance=progress(time,path.size());
    int i=(int)distance;
    if(i==path.size()-1){
        active.remove(p);removeBot(p);
        p.sendTitle("§6Ember wins","Try again • Compass → Arcade",5,65,10);return true;
    }
    var from=point(path.get(i));var step=point(path.get(i+1)).subtract(from).toVector();
    if(from.distanceSquared(p.getLocation())>48*48){removeBot(p);return false;}
    if(fox==null||!fox.isValid())fox=bot(p,from);
    double phase=distance-i;
    from.setDirection(step.clone().setY(0));
    from.add(step.clone().multiply(phase));
    if(step.getY()!=0)from.add(0,Math.sin(phase*Math.PI)*.56,0);
    fox.teleport(from);h.face(fox,from.getYaw());return false;
 }
 boolean outdoors(Player p){
    Hop.Run r=h.users.get(p);
    return r!=null&&p.isOnline()&&p.getWorld()==h.w&&h.chosen(p)&&r.match==null&&!r.flat&&r.home==null&&!r.mirror&&
        r.ride<0&&!r.surveying&&r.seat==null&&r.queued<0&&!vault.contains(p)&&!p.isFlying();
 }
 boolean free(Player p){return outdoors(p)&&!active.containsKey(p);}
 void person(Player p,Player a){
    var r=h.users.get(a);
    h.button(p,20,ENDER_PEARL,r.match==null?"§aVisit friend":r.match.type==0?"§bWatch Pawball":"§eWait at the entrance",()->{
        var o=h.users.get(a);
        if(o==null||!free(p))return;
        if(o.match!=null){
            int game=o.match.type;
            h.travel(p,h.arcade.entrance(game));return;
        }
        if(!free(a)||h.stat(a,"friend."+p.getUniqueId())==0||h.stat(p,"friend."+a.getUniqueId())==0){
            p.sendMessage("§eBoth players must be outdoors and favorite each other.");return;
        }
        var l=a.getLocation();
        if(!a.isOnGround()||!l.getBlock().isPassable()||!l.clone().add(0,1,0).getBlock().isPassable())return;
        h.travel(p,l);
    },"§7Mutual favorites • public spaces only");
    h.button(p,22,CLOCK,"§6Invite to a lantern race",()->{
        if(!free(p)||!free(a)){p.sendMessage("§eBoth racers must be free outdoors.");return;}
        Invite last=invites.get(a);
        if(last!=null&&last.expiry>h.t){p.sendMessage("§eThey already have an invitation.");return;}
        invites.put(a,new Invite(p.getUniqueId(),h.t+600));
        a.sendMessage("§6"+p.getName()+" invites you to race! Compass → Friends • 30s");
        p.sendMessage("§aRace invitation sent • 30s");
    },"§7Race through the glowing rings");
    acceptButton(p);
 }
 void acceptButton(Player p){
    var invite=invites.get(p);if(invite==null||invite.expiry<=h.t)return;
    Player a=Bukkit.getPlayer(invite.from);if(a==null)return;
    h.button(p,4,LIME_DYE,"§aRace "+a.getName(),()->{
        if(!invites.remove(p,invite)||invite.expiry<=h.t||!free(a)||!free(p)){p.sendMessage("§eInvitation unavailable");return;}
        begin(a,p);
    },"§fStart at the nearest usable lantern arch");
 }
 Location point(Step s){return h.at(s.x(),s.y()-100,s.z());}
 void begin(Player a,Player b){
    Location origin=a.getLocation();
    for(Step start:courses.keySet().stream().sorted(Comparator.comparingDouble(s->point(s).distanceSquared(origin))).limit(5).toList()){
        if(point(start).add(0,2,0).getBlock().getType()!=OCHRE_FROGLIGHT)continue;
        List<Step> path=courses.get(start);
        var race=new Race(a,b,path,h.t+60,new HashMap<>());
        Location spawn=point(start);
        spawn.setDirection(point(path.get(2)).subtract(spawn).toVector().setY(0));
        if(b==null)bot(a,spawn.clone().add(.54,0,0));
        for(Player p:b==null?List.of(a):List.of(a,b)){
            h.travel(p,spawn.clone().add(p==a?-.54:.54,0,0));
            active.put(p,race);race.next.put(p,checkpoint(path,0));h.users.get(p).ready=h.t;
            p.sendMessage("§6Lantern rally • "+(path.size()-1)+" steps • follow sparks through the lantern arches. Travel to leave.");
        }
        return;
    }
    for(Player p:b==null?List.of(a):List.of(a,b))p.sendMessage("§eNo open course nearby. Try a different hillside.");
 }
 void cancel(Player p){
    vault.remove(p);
    invites.values().removeIf(invite->invite.from.equals(p.getUniqueId()));
    Race race=active.remove(p);
    if(race!=null){
        Player other=race.a==p?race.b:race.a;
        if(other==null){removeBot(p);p.sendMessage("§ePractice ended.");return;}
        active.remove(other);other.sendMessage("§eLantern sprint ended.");p.sendMessage("§eLantern sprint ended.");
    }
 }
 boolean waiting(Player p){return active.containsKey(p)&&h.t<active.get(p).go;}
 void run(Player p,Race race,Location l){
    if(!outdoors(p)||h.t-race.go>3600){cancel(p);return;}
    int time=h.t-race.go;
    if(race.b==null&&pace(p,race,time))return;
    if(time<=0&&time%20==0)p.sendTitle(time==0?"§aGO!":"§6"+(-time/20),"Follow the rings",0,16,3);
    var path=race.path;int index=race.next.get(p);
    Location target=point(path.get(index));
    if(time>=0&&Math.abs(l.getX()-target.getX())<1.52&&Math.abs(l.getZ()-target.getZ())<.94&&Math.abs(l.getY()-target.getY())<1.55){
        p.playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,1.5f);
        if(index==path.size()-1){
            active.remove(race.a);
            if(race.b==null){
                removeBot(p);p.sendTitle("§aYou beat Ember!",time/20.0+"s • Lantern sprint",5,65,10);return;
            }
            active.remove(race.b);
            for(Player racer:List.of(race.a,race.b)){
                racer.sendTitle("§6"+p.getName()+" wins!",time/20.0+"s • Lantern sprint",5,60,10);h.life.fun(racer);
            }
            return;
        }
        race.next.put(p,checkpoint(path,index));return;
    }
    if(h.t%5!=0)return;
    int prior=0,number=0,total=0;
    for(int k=1;k<path.size();k++)if(gates.contains(path.get(k))){
        total++;if(k<=index)number++;if(k<index)prior=k;
    }
    int nearest=prior;double best=Double.MAX_VALUE;
    for(int k=prior;k<=index;k++){
        double dist=point(path.get(k)).distanceSquared(l);
        if(dist<best){nearest=k;best=dist;}
    }
    if(best>9){
        var back=point(path.get(nearest)).subtract(l).toVector().normalize();
        for(int j=1;j<=9;j++)p.spawnParticle(Particle.END_ROD,l.clone().add(back.clone().multiply(j*.42)).add(0,.4,0),1,0,0,0,0);
    }
    for(int k=nearest;k<=Math.min(index,nearest+18);k++)
        p.spawnParticle(Particle.DUST,point(path.get(k)).add(0,.23,0),1,0,0,0,0,new Particle.DustOptions(k%4==h.t/5%4?Color.YELLOW:Color.AQUA,1.24f));
    if(l.distanceSquared(target)<40*40)for(int j=0;j<24;j++){
        double angle=j*Math.PI/12;
        p.spawnParticle(Particle.DUST,target.clone().add(1.36*Math.cos(angle),1+.97*Math.sin(angle),0),1,0,0,0,0,
            new Particle.DustOptions(index==path.size()-1?Color.YELLOW:Color.AQUA,1.25f));
    }
    if(time>=0)h.toast(p,"Arch "+number+"/"+total+" • "+(index-nearest)+" steps • "+(180-time/20)+"s");
 }
 int day(){return h.adventure.day();}
 int seals(Player p){return h.stat(p,"sealDay")==day()?h.stat(p,"sunSeals"):0;}
 void notes(Player p){
    h.button(p,7,SANDSTONE,"§6Amber Dunes • Saffron",()->p.sendMessage("§6Compass → Discoveries → Amber Dunes • talk to Saffron at the pyramid."),
        h.stat(p,"vaultDay")==day()?"§aPrism Vault ✓ tomorrow":"§bEscape the glass maze • Mirage trail",
        "§eSun seals • "+Integer.bitCount(seals(p))+"/3"+(seals(p)==7?" ✓ tomorrow":" • both pools and north ridge"),"§7Midnight UTC reset");
 }
 void dunesButton(Player p){
    h.button(p,4,CHISELED_SANDSTONE,"§6Amber Dunes",()->{
        if(!free(p)){p.sendMessage("§eReturn to the island first.");return;}
        h.travel(p,entrance());p.sendTitle("§6Amber Dunes","Speak to Saffron beneath the pyramid",5,85,10);
    },"§fPrism Vault • sun seals");
 }
 Location entrance(){Location l=h.at(92,0,-103);l.setYaw(180);return l;}
 boolean click(Player p,Entity e){
    if(e!=keeper)return false;
    menu(p);return true;
 }
 void menu(Player p){
    if(!free(p)||p.getLocation().distanceSquared(entrance())>144)return;
    List<Wheel.Option> o=new ArrayList<>();
    o.add(new Wheel.Option("Prism Vault",h.stat(p,"vaultDay")==day()?"§7Practice • resets tomorrow":"§aGlass maze • 25 Acorns & XP",null,ORANGE_STAINED_GLASS,()->{
        if(!free(p)||p.getLocation().distanceSquared(entrance())>144)return;
        h.travel(p,h.at(76,-12,-138));vault.add(p);
        p.sendTitle("§bPrism Vault","Find the gold floor in the southeast",5,120,12);
        h.toast(p,"Walk onto gold to escape • Wheel → Great Tree to leave early");
    }));
    o.add(new Wheel.Option("Sun seals "+Integer.bitCount(seals(p))+"/3",seals(p)==7?"§aComplete • tomorrow":"§fDaily • 18 Acorns & XP",null,LODESTONE,()->{
        h.put(p,"sealQuest",day());
        p.sendTitle("§6Sun seals","§fTap the lodestones by both palms and behind the pyramid",4,80,10);
    }));
    o.add(new Wheel.Option("Goodbye","Keep exploring the dunes",null,SANDSTONE,()->{}));
    h.wheel.open(p,o,"§6§lSaffron §7• keeper of light",false);
 }
 boolean block(Player p,Block b){
    if(b.getX()==92&&b.getZ()==-109&&b.getType()==LECTERN){menu(p);return true;}
    if(b.getType()!=LODESTONE||b.getY()!=101)return false;
    for(int i=0;i<3;i++)if(b.getX()==Wilds.seals[i][0]&&b.getZ()==Wilds.seals[i][1]){
        if(h.stat(p,"sealQuest")!=day()){p.sendMessage("§6Ask Saffron at the pyramid about sun seals.");return true;}
        int before=seals(p),bits=before|(1<<i);
        h.put(p,"sealDay",day());h.put(p,"sunSeals",bits);
        if(before!=7&&bits==7)h.earn(p,18);
        p.sendTitle("§6Sun seals "+Integer.bitCount(bits)+"/3",bits==7?"Complete • return tomorrow":"Find the remaining lodestones",4,70,10);return true;
    }
    return false;
 }
 void tick(Player p,Hop.Run r,Location l){
    if(active.containsKey(p)){run(p,active.get(p),l);return;}
    if(vault.contains(p)){
        if(l.getBlockY()>=88&&l.getBlockY()<=90&&l.clone().subtract(0,.2,0).getBlock().getType()==GOLD_BLOCK){
            if(h.stat(p,"vaultDay")!=day()){
                h.put(p,"vaultDay",day());h.put(p,"owned",h.owned(p)|(1L<<59));h.earn(p,25);
                p.sendTitle("§6Mirage trail","Backpack → Trails • +25 Acorns and XP",4,95,10);
            }
            h.travel(p,entrance());
        }
        return;
    }
    if(h.t%10!=0||r.match!=null||r.mirror||r.flat||r.ride>=0)return;
    int x=l.getBlockX(),z=l.getBlockZ();
    if(Wilds.dunes(x,z)<36){
        if((keeper==null||!keeper.isValid())&&l.distanceSquared(entrance())<625){
            Location at=h.at(93,0,-108);at.setYaw(0);
            // Saffron is a temple cat: black fur with a golden collar, sitting like a statue.
            Cat cat=h.npc(at,Cat.class,1.35,"§6Saffron the Temple Cat • right-click");
            cat.setCatType(Cat.Type.ALL_BLACK);cat.setTamed(true);cat.setCollarColor(DyeColor.YELLOW);cat.setSitting(true);
            keeper=cat;

        }
        if(l.getY()>=99)p.spawnParticle(Particle.WAX_ON,l.clone().add(0,1,0),6,5,1,5,.01);
        return;
    }
    if(Wilds.hub(x,z)<3||l.getY()<Wilds.height(x,z)||l.getY()>195)return;
    int k=Wilds.area(x,z);
    Particle fx=switch(k){
        case 0->Particle.CHERRY_LEAVES;case 1->Particle.WAX_ON;case 2->Particle.SPORE_BLOSSOM_AIR;
        case 3->Particle.END_ROD;case 4->Particle.SNOWFLAKE;case 5->Particle.REVERSE_PORTAL;default->Particle.GLOW;
    };
    p.spawnParticle(fx,l.clone().add(0,k==4?5:2,0),k==4?46:9,5,k==4?2.5:1.4,5,.012);
 }
}

