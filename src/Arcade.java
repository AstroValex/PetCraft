package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;
final class Arcade {
 static final String[] names={"Pawball","Cookie Chaos","Freeze Tag"};
 static final int[] min={8,1,4},max={8,8,4};
 final Hop h;
 final List<Match> live=new ArrayList<>();
 final List<LinkedHashSet<Player>> queues=List.of(new LinkedHashSet<>(),new LinkedHashSet<>(),new LinkedHashSet<>());
 final int[] start={0,0,0};
 final TextDisplay[] boards=new TextDisplay[3];
 Arcade(Hop plugin){h=plugin;}
 void setup(){
    for(int i=0;i<3;i++){
        boards[i]=h.w.spawn(h.at(h.land.gx(i),6,9),TextDisplay.class);
        boards[i].setBillboard(Display.Billboard.CENTER);h.props.add(boards[i]);
        var tr=boards[i].getTransformation();tr.getScale().set(2.1f);boards[i].setTransformation(tr);
    }
 }
 String label(int i){return names[i]+"  "+queues.get(i).size()+"/"+max[i]+(start[i]>0?" • "+Math.max(0,(start[i]-h.t+19)/20)+"s":" • Join");}
 void cancel(Player p){
    for(int i=0;i<3;i++)if(queues.get(i).remove(p)&&queues.get(i).size()<min[i])start[i]=0;
    h.users.get(p).queued=-1;
 }
 void queue(Player p,int i){
    Hop.Run r=h.users.get(p);
    if(r.match!=null||!h.chosen(p))return;
    List<Player> group=h.group(p);
    if(r.queued==i){
        for(Player a:group)if(h.users.get(a).queued==i){cancel(a);h.toast(a,"Left queue");}
        return;
    }
    long needed=group.stream().filter(a->!queues.get(i).contains(a)).count();
    if(queues.get(i).size()+needed>max[i]||group.stream().anyMatch(a->h.users.get(a).match!=null)){
        h.toast(p,"Party cannot fit in this queue");return;
    }
    for(Player a:group){
        cancel(a);h.users.get(a).queued=i;queues.get(i).add(a);
        h.toast(a,"Queued • "+names[i]+" • select again to leave");
    }
    if(start[i]==0&&queues.get(i).size()>=min[i])start[i]=h.t+(i==1?200:100);
 }
 void tick(){
    for(int i=0;i<3;i++){
        if(h.t%10==0)boards[i].setText("§6"+label(i));
        if(start[i]==0||h.t<start[i])continue;
        int slot=0;Set<Integer> taken=new HashSet<>();for(Match m:live)taken.add(m.slot);
        while(taken.contains(slot))slot++;
        if(slot>=8)continue;
        List<Player> team=new ArrayList<>(queues.get(i));queues.get(i).clear();start[i]=0;
        if(team.size()>=min[i])live.add(new Match(i,team,slot));
    }
    for(Match m:new ArrayList<>(live))m.tick();
 }
 class Match {
    final int type,slot,cx;
    final List<Player> team;
    final List<Entity> parts=new ArrayList<>();
    final Map<Player,Integer> side=new HashMap<>(),until=new HashMap<>(),thaw=new HashMap<>();
    final Map<Player,ItemDisplay> cargo=new HashMap<>();
    final List<ItemDisplay> food=new ArrayList<>();
    final Set<Player> frozen=new HashSet<>();
    int begin,end,score,other,shield,stun;
    Player hunter;
    ItemDisplay ball;Vector velocity=new Vector();List<ItemDisplay> bots=new ArrayList<>();
    boolean done;
    Match(int i,List<Player> members,int pos){
        slot=pos;type=i;team=members;cx=-8000-160*slot;
        Collections.shuffle(team);hunter=team.get(0);
        h.box(cx-32,0,-22,cx+32,12,22,AIR);
        for(int x=-32;x<=32;x++)h.box(cx+x,-1,-22,cx+x,-1,22,type==0?(Math.floorMod(x,8)<4?GREEN_CONCRETE:LIME_CONCRETE):type==1?OAK_PLANKS:SNOW_BLOCK);
        for(int d:new int[]{-1,1}){
            h.box(cx-32,0,22*d,cx+32,7,22*d,type==1?BIRCH_PLANKS:LIGHT_BLUE_STAINED_GLASS);
            h.box(cx+32*d,0,-22,cx+32*d,7,22,type==1?BIRCH_PLANKS:LIGHT_BLUE_STAINED_GLASS);
            for(int x=-28;x<=28;x+=7)h.box(cx+x,0,22*d,cx+x,7,22*d,SEA_LANTERN);
            if(type==0){
                h.box(cx+31*d,0,-5,cx+31*d,4,5,d<0?RED_WOOL:BLUE_WOOL);
                h.box(cx+30*d,5,-5,cx+30*d,5,5,WHITE_CONCRETE);
                for(int z:new int[]{-5,5})h.box(cx+30*d,0,z,cx+30*d,4,z,WHITE_CONCRETE);
                h.box(cx-30,-1,d*20,cx+30,-1,d*20,WHITE_CONCRETE);
            }
        }
        if(type==0){h.box(cx,-1,-20,cx,-1,20,WHITE_CONCRETE);ball=show(0,.6,0,SLIME_BALL,1.6f,"football");}
        if(type==1){
            h.box(cx-4,-1,-20,cx+4,-1,-16,YELLOW_CONCRETE);
            h.box(cx-4,0,-21,cx+4,2,-21,BARREL);
            for(int x:new int[]{-18,0,18})for(int z:new int[]{-8,9}){
                for(int d:new int[]{-3,3})for(int e:new int[]{-2,2})h.box(cx+x+d,0,z+e,cx+x+d,4,z+e,STRIPPED_SPRUCE_LOG);
                h.box(cx+x-4,5,z-3,cx+x+4,5,z+3,CHERRY_PLANKS);
                h.box(cx+x-2,6,z-1,cx+x+2,6,z+1,QUARTZ_SLAB);
            }
            for(int x:new int[]{-26,-10,10,26})for(int z:new int[]{-14,0,16})food.add(show(x,.55,z,COOKIE,1.9f,null));
            for(int j=0;j<1+(team.size()+1)/3;j++)bots.add(show(-12+j*12,.5,4,BLACK_CONCRETE,1.45f,"vacuum"));
        }
        if(type==2)for(int x=-24;x<=24;x+=12)for(int z:new int[]{-12,0,12}){
            if(x==0&&z==0)continue;
            h.box(cx+x-2,0,z-2,cx+x+2,3,z+2,PACKED_ICE);h.box(cx+x-2,4,z-2,cx+x+2,4,z+2,SNOW_BLOCK);
        }
        begin=h.t+80;end=begin+new int[]{3600,2400,1800}[i];
        for(int n=0;n<team.size();n++){
            Player p=team.get(n);side.put(p,n%2);Hop.Run r=h.users.get(p);
            p.closeInventory();r.queued=-1;r.match=this;r.home=null;r.mirror=false;
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING);
            h.travel(p,spawn(p));h.bar(p);p.getInventory().setHeldItemSlot(0);r.ready=begin;
            p.sendTitle("§6"+names[i],type==0?(n%2==0?"Red • score in blue":"Blue • score in red"):type==1?"Carry cookies to yellow":"You are "+(p==hunter?"the freezer":"a runner"),3,55,5);
        }
    }
    Location spawn(Player p){
        int n=team.indexOf(p);
        return type==0?h.at(cx+(side.get(p)==0?-12:12),0,-9+(n/2)*6):type==1?h.at(cx-3+n,0,-17):h.at(cx+(p==hunter?-20:17),0,p==hunter?5:-9+n*5);
    }
    ItemDisplay show(double x,double y,double z,Material material,float size,String model){
        var d=h.w.spawn(h.at(cx+x,y,z),ItemDisplay.class);d.setPersistent(false);
        ItemStack it=new ItemStack(material);
        if(model!=null){var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft",model));it.setItemMeta(meta);}
        d.setItemStack(it);d.setTeleportDuration(2);d.setBillboard(model==null?Display.Billboard.VERTICAL:Display.Billboard.FIXED);
        var tr=d.getTransformation();tr.getScale().set(size);d.setTransformation(tr);parts.add(d);return d;
    }
    void hit(Player p){
        if(h.t<begin||until.getOrDefault(p,0)>h.t)return;
        Location l=p.getLocation();
        if(type==0&&ball.getLocation().distanceSquared(l)<10){
            l.setPitch(0);velocity=l.getDirection().multiply(p.isSprinting()?1.42:1.02);until.put(p,h.t+7);
            h.w.playSound(l,Sound.ENTITY_SLIME_JUMP,1,1);
        }
        if(type==1&&bots.stream().anyMatch(d->d.getLocation().distanceSquared(l)<10)){
            stun=h.t+26;until.put(p,h.t+110);
        }
    }
    void soccer(){
        Location l=ball.getLocation().add(velocity);velocity.multiply(.974);
        double x=l.getX()-cx-.5,z=l.getZ()-.5;
        if(Math.abs(x)>29.6&&Math.abs(z)<4.8){
            if(x>0)score++;else other++;
            for(Player p:team){p.sendTitle("§6GOAL!",score+" – "+other,1,25,4);h.travel(p,spawn(p));}
            velocity.zero();l=h.at(cx,.6,0);
        }else{
            if(Math.abs(x)>29.5){velocity.setX(-velocity.getX());l.setX(cx+.5+Math.copySign(29.4,x));}
            if(Math.abs(z)>20){velocity.setZ(-velocity.getZ());l.setZ(.5+Math.copySign(19.9,z));}
        }
        ball.teleport(l);
        for(Player p:team)h.w.spawnParticle(Particle.DUST,p.getLocation().add(0,1.1,0),3,.11,.06,.11,0,new Particle.DustOptions(side.get(p)==0?Color.RED:Color.BLUE,1));
    }
    int goal(){return Math.min(12,3+team.size());}
    void cookies(){
        for(Player p:team){
            Location l=p.getLocation();ItemDisplay d=cargo.get(p);
            if(d==null){
                for(var f:new ArrayList<>(food))if(l.distanceSquared(f.getLocation())<2.6){
                    cargo.put(p,f);food.remove(f);break;
                }
            }else{
                d.teleport(l.clone().add(0,1.55,0));
                if(Math.abs(l.getX()-cx-.5)<4.5&&l.getZ()<-15){score++;d.remove();cargo.remove(p);p.playSound(l,Sound.ENTITY_EXPERIENCE_ORB_PICKUP,1,1);}
            }
        }
        if(h.t<stun)return;
        for(ItemDisplay bot:bots){
            Location l=bot.getLocation();
            Player victim=team.stream().min(Comparator.comparingDouble(p->l.distanceSquared(p.getLocation())-(cargo.containsKey(p)?80:0))).orElseThrow();
            Vector delta=victim.getLocation().toVector().subtract(l.toVector()).setY(0);
            if(delta.lengthSquared()<2.5&&h.t>=shield){
                ItemDisplay f=cargo.remove(victim);
                if(f!=null){f.teleport(h.at(cx,.55,16));food.add(f);}
                h.travel(victim,spawn(victim));victim.sendTitle("§cCaught","Grab another cookie",1,20,3);shield=h.t+30;
            }else if(delta.lengthSquared()>.01){
                Vector step=delta.normalize().multiply(.38+(h.t-begin)*.00008);
                for(double turn:new double[]{0,.85,-.85,1.6,-1.6}){
                    Location next=l.clone().add(step.clone().rotateAroundY(turn));
                    if(next.getBlock().isPassable()){bot.teleport(next);break;}
                }
            }
        }
    }
    void tag(){
        for(Player p:team)if(p!=hunter){
            Location l=p.getLocation();
            if(frozen.contains(p)){
                h.w.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,.5,0),10,.35,.5,.35,.02);
                boolean help=team.stream().anyMatch(a->a!=hunter&&!frozen.contains(a)&&a.getLocation().distanceSquared(l)<4);
                int progress=help?thaw.getOrDefault(p,0)+2:0;thaw.put(p,progress);
                if(progress>=40){frozen.remove(p);until.put(p,h.t+60);p.sendTitle("§bFree!","3 seconds of protection",1,25,4);}
            }else if(until.getOrDefault(p,0)<=h.t&&hunter.getLocation().distanceSquared(l)<1.45){
                frozen.add(p);thaw.put(p,0);p.sendTitle("§bFrozen","A teammate can thaw you",1,35,5);
            }
        }
        h.w.spawnParticle(Particle.FLAME,hunter.getLocation().add(0,1,0),5,.1,.1,.1,.01);
    }
    void tick(){
        if(done)return;
        if(team.isEmpty()||type==2&&(team.size()<2||!team.contains(hunter))||type==0&&side.values().stream().distinct().count()<2){finish(false);return;}
        if(h.t<begin)return;
        for(Player p:team){
            Location l=p.getLocation();
            if(Math.abs(l.getX()-cx)>32||Math.abs(l.getZ())>22||l.getY()<99||l.getY()>104)h.travel(p,spawn(p));
        }
        if(type==0)soccer();else if(type==1)cookies();else tag();
        if(h.t%10==0)for(Player p:team)h.toast(p,((end-h.t+19)/20)+"s • "+(type==0?"Red "+score+" : "+other+" Blue • attack to kick":type==1?score+"/"+goal()+" • "+(cargo.containsKey(p)?"Return to yellow":"Collect cookies • attack to stun"):frozen.size()+" frozen • "+(p==hunter?"Touch runners":"Stand beside ice for 2s")));
        if(h.t>=end||type==1&&score>=goal()||type==2&&frozen.size()==team.size()-1)finish(true);
    }
    void leave(Player p){team.remove(p);side.remove(p);frozen.remove(p);ItemDisplay d=cargo.remove(p);if(d!=null){d.teleport(h.at(cx,.55,16));food.add(d);}h.users.get(p).match=null;}
    void finish(boolean reward){
        done=true;live.remove(this);for(Entity d:parts)d.remove();
        for(Player p:team){
            boolean win=type==0?(side.get(p)==0?score>other:other>score):type==1?score>=goal():(p==hunter)==(frozen.size()==team.size()-1);
            h.users.get(p).match=null;h.lobby(p);
            if(reward){int earned=win?25:10;h.earn(p,earned);p.sendTitle(win?"§6Victory":"§bRound over","+"+earned+" Acorns",3,45,5);}
            else h.toast(p,"Match ended • too few players");
        }
    }
 }
}
