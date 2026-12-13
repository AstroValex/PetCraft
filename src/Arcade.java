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
 static final int[] min={8,1,4},max={8,4,4};
 final Hop h;
 final List<Match> live=new ArrayList<>();
 final List<LinkedHashSet<Player>> queues=List.of(new LinkedHashSet<>(),new LinkedHashSet<>(),new LinkedHashSet<>());
 final int[] start={0,0,0};
 final TextDisplay[] boards=new TextDisplay[3];
 Arcade(Hop plugin){h=plugin;}
 void setup(){
    for(int i=0;i<3;i++){
        boards[i]=h.w.spawn(h.at(h.land.gx(i),6,9),TextDisplay.class);
        boards[i].setPersistent(false);boards[i].setBillboard(Display.Billboard.CENTER);h.props.add(boards[i]);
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
        if(team.size()>=min[i])live.add(new Match(i,team,slot,false));
    }
    for(Match m:new ArrayList<>(live))m.tick();
 }
 void practice(Player p,int type){
    Hop.Run r=h.users.get(p);
    if(r==null||r.match!=null||r.mirror||!h.chosen(p))return;
    boolean[] busy=new boolean[8];for(Match m:live)busy[m.slot]=true;
    for(int i=0;i<8;i++)if(!busy[i]){
        cancel(p);live.add(new Match(type,new ArrayList<>(List.of(p)),i,true));return;
    }
    h.toast(p,"All practice rooms are occupied");
 }
 class Match {
    final int type,slot,cx;
    final List<Player> team;
    final List<Entity> parts=new ArrayList<>();
    final Map<Player,Integer> side=new HashMap<>(),until=new HashMap<>(),thaw=new HashMap<>();
    final Map<Player,ItemDisplay> cargo=new HashMap<>();
    final List<ItemDisplay> food=new ArrayList<>();
    final Set<Player> frozen=new HashSet<>();
    int begin,end,score,other;
    Player hunter;
    ItemDisplay ball;Vector velocity=new Vector();List<ItemDisplay> bots=new ArrayList<>();
    boolean done;final boolean training;
    Match(int i,List<Player> members,int pos,boolean practice){
        training=practice;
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
            for(int d:new int[]{-1,1}){
                h.box(cx+31*d,0,-19,cx+31*d,5,19,BOOKSHELF);
                for(int z=-18;z<=18;z+=6)h.box(cx+30*d,0,z,cx+30*d,6,z,STRIPPED_SPRUCE_LOG);
                h.box(cx+9*d,0,20,cx+9*d,5,20,QUARTZ_BLOCK);
                h.box(cx+9*d,3,19,cx+9*d,4,19,BLACK_CONCRETE);
            }
            h.box(cx-30,10,-21,cx+30,10,21,STRIPPED_BIRCH_WOOD);
            for(int x=-24;x<=24;x+=12)for(int z=-16;z<=16;z+=8)h.box(cx+x-1,9,z-1,cx+x+1,9,z+1,OCHRE_FROGLIGHT);
            h.box(cx-4,3,-21,cx+4,3,-21,YELLOW_CONCRETE);
            wave();
        }
        if(type==2)for(int x=-24;x<=24;x+=12)for(int z:new int[]{-12,0,12}){
            if(x==0&&z==0)continue;
            h.box(cx+x-2,0,z-2,cx+x+2,3,z+2,PACKED_ICE);h.box(cx+x-2,4,z-2,cx+x+2,4,z+2,SNOW_BLOCK);
        }
        if(training)addBots();
        begin=h.t+80;end=begin+new int[]{3600,2400,1800}[i];
        for(int n=0;n<team.size();n++){
            Player p=team.get(n);side.put(p,n%2);Hop.Run r=h.users.get(p);
            p.closeInventory();r.queued=-1;r.match=this;r.decor.clear();r.home=null;r.flat=false;r.mirror=false;r.tryOn=-1;
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING);
            h.travel(p,spawn(p));h.bar(p);p.getInventory().setHeldItemSlot(0);h.pet(p,r);r.ready=begin;
            p.sendTitle("§6"+names[i],type==0?(n%2==0?"Red • score in blue":"Blue • score in red"):type==1?"One cookie at a time • 3 deliveries":"You are "+(p==hunter?"the freezer":"a runner"),3,55,5);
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
        d.setItemStack(it);d.setTeleportDuration(2);d.setBillboard(model==null||"cookie".equals(model)?Display.Billboard.VERTICAL:Display.Billboard.FIXED);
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
            for(ItemDisplay b:bots)if(b.getLocation().distanceSquared(l)<10)stunned.put(b,h.t+32);until.put(p,h.t+90);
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
    int goal(){return 3;}
    final CookieRoute route=new CookieRoute();
    final Map<Player,Integer> safe=new HashMap<>();
    final Map<ItemDisplay,Integer> stunned=new HashMap<>();
    void wave(){
        int[] spot=route.next();
        food.add(show(spot[0],.75,spot[1],COOKIE,2.25f,"cookie"));
        for(ItemDisplay b:bots)b.remove();
        bots.clear();stunned.clear();
        for(int j=0;j<=score;j++){
            ItemDisplay b=show(new int[]{0,-22,22}[j],.51,4,BLACK_CONCRETE,1.75f,"vacuum");
            bots.add(b);stunned.put(b,h.t+36);
        }
        for(Player p:team){
            p.sendTitle("§6Cookie "+(score+1)+" / 3","§f"+bots.size()+" vacuum"+(score==0?"":"s")+" • find the golden crumbs",3,33,4);
            p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1.35f);
        }
    }
    void dropCookie(Player p){
        ItemDisplay f=cargo.remove(p);if(f==null)return;
        int[] s=route.current();f.teleport(h.at(cx+s[0],.75,s[1]));food.add(f);
    }
    void cookies(){
        if(!food.isEmpty()){
            ItemDisplay f=food.get(0);
            Location spot=f.getLocation();
            if(h.t%6==0)h.w.spawnParticle(Particle.WAX_ON,spot,9,.55,.65,.55,.01);
            for(Player p:team)if(p.getLocation().distanceSquared(spot)<3){
                cargo.put(p,f);food.clear();
                for(Player a:team)h.toast(a,a==p?"Return to yellow!":"Protect "+p.getName());
                break;
            }
        }
        if(!cargo.isEmpty()){
            Player carrier=cargo.keySet().iterator().next();Location l=carrier.getLocation();
            ItemDisplay f=cargo.get(carrier);f.teleport(l.clone().add(0,1.85,0));
            if(Math.abs(l.getX()-cx-.5)<4.5&&l.getZ()<=-15&&l.getZ()>=-20){
                score++;f.remove();cargo.clear();
                h.w.spawnParticle(Particle.HAPPY_VILLAGER,l,38,1,1,1,.05);
                if(score<goal())wave();
                return;
            }
        }
        for(ItemDisplay bot:bots){
            Location l=bot.getLocation();
            if(h.t<stunned.getOrDefault(bot,0)){h.w.spawnParticle(Particle.ELECTRIC_SPARK,l,3,.3,.3,.3,.02);continue;}
            Player victim=team.stream().filter(p->safe.getOrDefault(p,0)<=h.t)
                .min(Comparator.comparingDouble(p->l.distanceSquared(p.getLocation())-(cargo.containsKey(p)?80:0))).orElse(null);
            if(victim==null)continue;
            Vector delta=victim.getLocation().toVector().subtract(l.toVector()).setY(0);
            if(delta.lengthSquared()<2.5){
                boolean lost=cargo.containsKey(victim);dropCookie(victim);
                h.travel(victim,spawn(victim));safe.put(victim,h.t+55);
                victim.sendTitle("§cCaught",lost?"Cookie back at its hiding place":"Back in the kitchen!",1,20,3);
            }else{
                Vector step=delta.normalize().multiply(.36+score*.044);
                for(double turn:new double[]{0,.85,-.85,1.6,-1.6}){
                    Location next=l.clone().add(step.clone().rotateAroundY(turn));
                    if(next.getBlock().isPassable()){next.setDirection(step);bot.teleport(next);break;}
                }
            }
        }
    }
    String cookieHint(Player p){
        String msg=score+"/3 • "+bots.size()+" vac • ";
        if(cargo.containsKey(p))return msg+"Return to yellow";
        if(!cargo.isEmpty())return msg+"Protect "+cargo.keySet().iterator().next().getName();
        if(food.isEmpty())return msg+"Delivered!";
        return msg+"Cookie "+(int)p.getLocation().distance(food.get(0).getLocation())+"m • hit to stun";
    }
    final List<LivingEntity> helpers=new ArrayList<>();
    int kick;
    final int[] rescue={0,0,0};
    final boolean[] iced={false,false,false};
    final int[] immune={0,0,0};
    void addBots(){
        int count=type==0?7:3;
        for(int i=0;i<count;i++){
            Location l=botHome(i);
            LivingEntity m=i%2==0?h.actor(l,Fox.class,.91):h.actor(l,Cat.class,1.15);
            m.setCustomName((type==0?(i%2==0?"§bBlue ":"§cRed "):"§aPractice ")+(i+1));m.setCustomNameVisible(true);
            helpers.add(m);parts.add(m);
        }
    }
    Location botHome(int i){
        int d=i%2==0?1:-1;
        return type==0?h.at(cx+d*(i==6?24:11),0,-10+(i/2)*7):type==1?h.at(cx+4-i*4,0,-13):h.at(cx+16,0,-8+i*8);
    }
    void walk(LivingEntity bot,Location dest,double speed){
        Location loc=bot.getLocation();Vector dir=dest.toVector().subtract(loc.toVector()).setY(0);
        if(dir.lengthSquared()<.04)return;
        dir.normalize().multiply(speed);
        for(double theta:new double[]{0,.75,-.75,1.55,-1.55}){
            Vector step=dir.clone().rotateAroundY(theta);
            Location next=loc.clone().add(step);
            if(Math.abs(next.getX()-cx-.5)>29||Math.abs(next.getZ()-.5)>19||!next.getBlock().isPassable())continue;
            next.setDirection(step);bot.teleport(next);return;
        }
    }
    void practiceTick(){
        Player human=team.get(0);Location pos=human.getLocation();
        for(int j=0;j<helpers.size();j++){
            LivingEntity m=helpers.get(j);Location l=m.getLocation(),home=botHome(j);
            if(type==0){
                int d=j%2==0?1:-1;Location target=ball.getLocation();
                if(l.distanceSquared(target)<3.5&&kick<=h.t){
                    velocity=h.at(cx-d*30,.6,Math.sin(h.t)*3).toVector().subtract(target.toVector()).normalize().multiply(.98);
                    kick=h.t+11;
                }
                if(j==6){home.setZ(Math.max(-4,Math.min(4,target.getZ())));walk(m,home,.27);}
                else walk(m,j<2||l.distanceSquared(target)<120?target:home,.34);
            }else if(type==1){
                if(j>=bots.size())continue;
                ItemDisplay b=bots.get(j);
                if(l.distanceSquared(b.getLocation())<7&&h.t>=immune[j]){
                    stunned.put(b,h.t+24);immune[j]=h.t+165;
                }
                walk(m,b.getLocation(),.3);
            }else{
                if(iced[j]){
                    h.w.spawnParticle(Particle.SNOWFLAKE,l,4,.2,.5,.2,.01);
                    boolean nearby=false;
                    for(int n=0;n<3;n++)if(!iced[n]&&helpers.get(n).getLocation().distanceSquared(l)<4)nearby=true;
                    rescue[j]=nearby?rescue[j]+2:0;
                    if(rescue[j]>=40){iced[j]=false;immune[j]=h.t+60;m.setGlowing(false);rescue[j]=0;}
                }else if(l.distanceSquared(pos)<2.4&&h.t>=immune[j]){
                    iced[j]=true;m.setGlowing(true);
                }else{
                    Location dest=h.at(cx+22*Math.sin(h.t*.018+j*2),0,15*Math.cos(h.t*.022+j));
                    for(int n=0;n<3;n++)if(iced[n]){dest=helpers.get(n).getLocation();break;}
                    if(l.distanceSquared(pos)<36)dest=l.clone().add(l.toVector().subtract(pos.toVector()).multiply(2));
                    walk(m,dest,.31);
                }
            }
        }
        if(type==2){
            score=(iced[0]?1:0)+(iced[1]?1:0)+(iced[2]?1:0);
            if(h.t%10==0)h.toast(human,"Practice • tag the runners • "+score+"/3 frozen • "+(end-h.t+19)/20+"s");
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
        if(team.isEmpty()||!training&&(type==2&&(team.size()<2||!team.contains(hunter))||type==0&&side.values().stream().distinct().count()<2)){finish(false);return;}
        if(h.t<begin)return;
        for(Player p:team){
            Location l=p.getLocation();
            if(Math.abs(l.getX()-cx)>32||Math.abs(l.getZ())>22||l.getY()<99||l.getY()>104)h.travel(p,spawn(p));
        }
        if(training){
            practiceTick();
            if(type==2){if(score==3||h.t>=end)finish(true);return;}
        }
        if(type==0)soccer();else if(type==1)cookies();else tag();
        if(h.t%10==0)for(Player p:team)h.toast(p,((end-h.t+19)/20)+"s • "+(type==0?"Red "+score+" : "+other+" Blue • attack to kick":type==1?cookieHint(p):frozen.size()+" frozen • "+(p==hunter?"Touch runners":"Stand beside ice for 2s")));
        if(h.t>=end||type==1&&score>=goal()||type==2&&frozen.size()==team.size()-1)finish(true);
    }
    void leave(Player p){team.remove(p);side.remove(p);frozen.remove(p);dropCookie(p);h.users.get(p).match=null;}
    void finish(boolean reward){
        done=true;live.remove(this);for(Entity d:parts)d.remove();
        for(Player p:team){
            boolean win=type==0?(side.get(p)==0?score>other:other>score):type==1?score>=goal():(p==hunter)==(frozen.size()==team.size()-1);
            h.users.get(p).match=null;h.lobby(p);
            if(training){p.sendTitle("§6Practice complete",type==2?score+" / 3 frozen":type==0?score+" – "+other:score+" / 3 delivered",3,45,5);continue;}
            if(reward){int earned=win?25:10;h.earn(p,earned);p.sendTitle(win?"§6Victory":"§bRound over","+"+earned+" Acorns",3,45,5);}
            else h.toast(p,"Match ended • too few players");
        }
    }
 }
}
