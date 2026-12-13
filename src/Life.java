package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import static org.bukkit.Material.*;

final class Life {
 final Hop h;
 Life(Hop plugin){h=plugin;}
 static final String[] moods={"Curious","Playful","Sleepy"};
 static final String[] themes={"Garden café","Moonlit reading room","Seaside studio","Cozy bakery","Forest retreat"};
 static final String[] events={"Falling stars","Butterfly walk","Wandering trader","Aurora fishing","Lost parcel","Bloom festival","Treasure tide","Firefly dance","Mushroom hops"};
 static final int[][] routes={{5,3,4},{0,1,6},{1},{6},{4,2},{0},{6},{3,5},{2}};
 static final String[] tasks={"Collect starlight at three markers","Follow the butterflies through three regions","Trade 10 Acorns for a mystery furnishing","Catch a fish in Lilywater","Collect the parcel and deliver it","Water a new plant at home","Find the treasure at the Lilywater pool","Visit two glowing markers","Jump five times at the marker"};
 static int fragments(long owned){return (int)(owned>>>13)&127;}
 static int rotation(int window){int batch=Math.floorDiv(window,9),slot=Math.floorMod(window,9);
    // Vary each cycle while keeping the first slot fixed to avoid a repeat across cycles.
    int stride=new int[]{1,2,4,5,7,8}[Math.floorMod(Wilds.hash(batch,93),6)];
    return slot*stride%9;}
 int window(){return h.nowSeconds()/600;}
 int event(){return rotation(window());}
 int progress(Player p){
    Hop.Run r=h.users.get(p);
    if(r.festival!=window()){r.festival=window();r.steps=h.stat(p,"seasonStepWindow")==r.festival?h.stat(p,"seasonSteps"):0;}
    return r.steps;
 }
 boolean done(Player p){return h.stat(p,"celebration")==window();}
 int destination(Player p){int[] a=routes[event()];return a[Math.min(a.length-1,progress(p))];}
 void reward(Player p){
    if(done(p))return;
    h.put(p,"celebration",window());h.earn(p,18);bond(p);
    p.sendMessage("§bLumi » "+events[event()]+" complete! §6+18 Acorns • +18 XP");
    p.spawnParticle(Particle.END_ROD,p.getLocation().add(0,1,0),24,.55,.4,.55,.035);
 }
 void advance(Player p){
    Hop.Run r=h.users.get(p);int n=progress(p)+1;r.steps=n;
    h.put(p,"seasonStepWindow",r.festival);h.put(p,"seasonSteps",n);
    if(n>=(event()==8?5:routes[event()].length)){reward(p);return;}
    r.mode=destination(p)+1;
    p.sendMessage("§bLumi » "+(event()==8?n+"/5 jumps":"Next stop • "+Wilds.names[destination(p)]));
 }
 void bond(Player p){h.put(p,"bond",h.stat(p,"bond")+1);}
 void win(Player p,int game){
    h.put(p,"lumiWins",h.stat(p,"lumiWins")+1);bond(p);
    if(h.stat(p,"quiet")==0)p.sendMessage("§bLumi » We won! That’s victory "+h.stat(p,"lumiWins")+" together.");
 }
 int catchFish(Player p,int i,Location at){
    h.put(p,"lastFish",i+1);
    if(at.getY()<85&&Math.abs(at.getX())<11&&Math.abs(at.getZ())<11&&h.stat(p,"sanctuary")>0){
        if(h.stat(p,"moonfish")==0){h.put(p,"moonfish",1);bond(p);p.sendMessage("§bLumi » A luminous pearl! I’ll carry it for us.");return 24;}
    }
    if(event()==3&&i==7)reward(p);
    if(h.stat(p,"quiet")==0&&h.stat(p,"fish."+i)==1)p.sendMessage("§bLumi » "+h.catches[i]+"! Let’s put it in our aquarium.");
    return 0;
 }
 void menu(Player p){
    Hop.Run r=h.users.get(p);if(r.match!=null||r.mirror||r.ride>=0||!h.chosen(p))return;
    int count=Integer.bitCount(fragments(h.owned(p))),day=h.adventure.day(),last=h.stat(p,"lastFish");
    int mood=h.stat(p,"mood"),quiet=h.stat(p,"quiet");
    h.begin(p,"Lumi • "+moods[mood]+" • "+h.stat(p,"bond")+" ♥");
    h.button(p,0,ALLAY_SPAWN_EGG,"§b"+moods[mood]+" • change personality",()->{h.put(p,"mood",(mood+1)%3);menu(p);},
        "§f"+new String[]{"Let’s follow a new trail!","Race you to the pond!","One more cozy nap…"}[mood],"§7Personality changes flight & greetings");
    h.button(p,2,COOKIE,"§6"+(h.stat(p,"snack")==day?"Treat shared today":"Share a free daily treat"),()->{
        if(h.stat(p,"snack")==h.adventure.day())return;
        h.put(p,"snack",h.adventure.day());bond(p);p.spawnParticle(Particle.HEART,p.getLocation().add(0,1,0),6,.4,.3,.4);
        h.toast(p,"Lumi loves it! +1 friendship");
    });
    h.button(p,4,BOOK,"§eOur memories",()->{}, "§fWins together • "+h.stat(p,"lumiWins"),
        last==0?"§7Try fishing at Millpond":"§bLast catch • "+h.catches[last-1],"§fSongs • "+Integer.bitCount(h.stat(p,"songs"))+"/6","§fFish • "+Integer.bitCount(h.stat(p,"catchBook"))+"/8");
    h.button(p,6,LEAD,quiet==0?"§eStay home":quiet==1?"§7Hide Lumi":"§aFollow me",()->{h.put(p,"quiet",(quiet+1)%3);menu(p);});
    h.button(p,8,OAK_DOOR,"§dOpen houses",()->houses(p,0));
    int e=event(),next=destination(p),w=window();
    h.button(p,11,CLOCK,"§6"+events[e]+" • "+(600-h.nowSeconds()%600)+"s",()->{
        if(w!=window()||done(p))return;
        if(e==5){h.home(p,p);return;}
        if(e==2&&!r.flat&&near(p,next)){
            if(h.stat(p,"acorns")<10){h.toast(p,"Need 10 Acorns");return;}
            h.begin(p,"Trade • 10 Acorns");
            h.button(p,11,LIME_STAINED_GLASS,"§aConfirm mystery item",()->{
                if(done(p)||window()!=w||!near(p,next)||h.stat(p,"acorns")<10)return;
                List<Integer> pool=new ArrayList<>();
                for(int j=12;j<68;j++)if(!h.freePiece(p,j)&&Hop.required[j]<=Plaza.level(h.stat(p,"xp")))pool.add(j);
                if(pool.isEmpty()){h.toast(p,"You own all current offers");return;}
                int i=pool.get(new Random().nextInt(pool.size()));h.put(p,"pieces."+i,1);
                h.put(p,"acorns",h.stat(p,"acorns")-10);h.put(p,"celebration",w);bond(p);h.toast(p,"Unlocked "+Hop.furniture[i]);
            });h.button(p,15,RED_STAINED_GLASS,"§cCancel",()->menu(p));h.open(p);return;
        }
        if(r.flat)h.lobby(p);r.mode=next+1;r.goal=null;h.toast(p,Wilds.names[next]+" • "+tasks[e]);
    },"§f"+tasks[e],done(p)?"§aComplete":e==5?"§eGo home":e==2&&near(p,next)?"§6Click to trade":"§bGuide me to "+Wilds.names[next],e==2?"§7Visit the marker, then reopen this page":"§6+18 Acorns and XP");
    h.button(p,13,ECHO_SHARD,"§dRoot Sanctuary • "+count+"/7",()->{
        for(int i=0;i<7;i++)if((fragments(h.owned(p))&(1<<i))==0){
            if(r.flat)h.lobby(p);r.mode=i+1;r.goal=null;p.sendMessage("§bLumi » "+Hop.hosts[i]+" in "+Wilds.names[i]+" • "+Adventure.hints[i]);return;
        }
        h.lobby(p);p.sendMessage("§bLumi » Click the amethyst in the reading nook left of the lift.");
    },"§fFinish each guide’s first story","§7Click for your next clue");
    h.button(p,15,BUNDLE,"§dMy outfit",()->h.studio(p,true),"§7Visit Maple in the tree to shop");
    h.button(p,22,COMPASS,"§aIsland map",()->h.map(p));h.open(p);
 }
 boolean near(Player p,int region){
    int[] a=Wilds.sites[region];return p.getLocation().distanceSquared(h.at(a[0],0,a[1]))<25;
 }
 void remove(Hop.Run r){if(r.lumi!=null){r.lumi.remove();r.lumi=null;}}
 void tick(Player p,Hop.Run r){
    int quiet=h.stat(p,"quiet");
    if(!h.chosen(p)||r.match!=null||r.mirror||r.ride>=0||r.edit>=0&&r.flat){remove(r);return;}
    if(!r.flat&&h.t%10==0&&!done(p)){
        int region=destination(p),e=event();int[] a=Wilds.sites[region];
        Location mark=h.at(a[0],0,a[1]);
        if(p.getLocation().distanceSquared(mark)<900&&e!=5){
            p.spawnParticle(new Particle[]{Particle.END_ROD,Particle.CHERRY_LEAVES,Particle.WAX_ON,Particle.GLOW,Particle.ENCHANT,Particle.HAPPY_VILLAGER,Particle.NAUTILUS,Particle.GLOW,Particle.SPORE_BLOSSOM_AIR}[e],mark.add(0,1,0),16,1,.4,1,.025);
            if(near(p,region)){
                if(e==6&&h.t%60==0)h.toast(p,"Seek the pool southeast of the marker");
                if(e==2&&h.t%60==0)h.toast(p,"Wandering trader • Journal → Lumi → Clock");
                if(e==0||e==1||e==4||e==7)advance(p);
            }
        }
    }
    if(!r.flat&&h.t%10==0&&event()==6&&!done(p)){
            int[] a=Wilds.sites[6];Location pearl=h.at(a[0]+12,0,a[1]+13);
            double d=p.getLocation().distanceSquared(pearl);
            if(d<225)p.spawnParticle(Particle.GLOW,pearl,24,.6,.8,.6,.02);
            if(d<12)reward(p);
        }
    if(quiet==2||quiet==1&&(!r.flat||!p.getUniqueId().equals(r.home))){remove(r);return;}
    int mood=h.stat(p,"mood");Location l=p.getLocation();double theta=Math.toRadians(l.getYaw());
    double wave=Math.sin(h.t*(mood==1?.15:.07));
    l.add(1.2*Math.cos(theta)+.68*Math.sin(theta),mood==2?.48:1.12+wave*(mood==1?.38:.15),1.2*Math.sin(theta)-.68*Math.cos(theta));
    if(!l.getBlock().isPassable()){
        l=p.getLocation().add(0,2.25,0);
        if(!l.getBlock().isPassable()){remove(r);return;}
    }
    if(r.lumi==null||!r.lumi.isValid()){
        r.lumi=h.w.spawn(l,Allay.class,a->{
            a.setVisibleByDefault(false);a.setPersistent(false);a.setAI(false);a.setGravity(false);a.setSilent(true);a.setCanPickupItems(false);
            a.setInvulnerable(true);a.setCollidable(false);a.setCustomName("Lumi");a.setRemoveWhenFarAway(false);
        });p.showEntity(h,r.lumi);
    }
    r.lumi.teleport(l);
    Material charm=h.stat(p,"moonfish")>0?ENDER_PEARL:h.stat(p,"sanctuary")>0?ECHO_SHARD:h.stat(p,"bond")>=5?AMETHYST_SHARD:OXEYE_DAISY;
    if(r.lumi.getEquipment().getItemInMainHand().getType()!=charm)r.lumi.getEquipment().setItemInMainHand(new ItemStack(charm));
    if(h.stat(p,"sanctuary")>0&&h.t%10==0)p.spawnParticle(Particle.GLOW,l,2,.17,.15,.17,0);
 }
 void houses(Player p,int page){
    Hop.Run r=h.users.get(p);
    if(r.match!=null||r.mirror||r.ride>=0)return;
    int week=(h.adventure.day()+3)/7;
    h.begin(p,"Homes • "+themes[week%themes.length]);
    boolean open=h.stat(p,"publicHome")==1;
    h.button(p,0,open?RED_DYE:LIME_DYE,open?"§cClose my listing":"§aList my home publicly",()->{
        h.put(p,"publicHome",open?0:1);houses(p,0);
    },"§fAnyone can visit while listed & online","§7Edit permission stays separate","§d"+h.stat(p,"hearts")+" hearts received");
    h.button(p,4,NAME_TAG,"§eInvite or manage builders",()->h.social(p));
    if(r.flat&&!r.home.equals(p.getUniqueId())){
        Player host=Bukkit.getPlayer(r.home);
        if(host!=null){
            String key="heartFrom."+p.getUniqueId();
            h.button(p,8,POPPY,h.stat(host,key)>0?"§dAlready loved":"§dLeave a heart",()->{
                if(!h.users.containsKey(host)||!host.getUniqueId().equals(r.home)||h.stat(host,key)>0)return;
                h.put(host,key,1);h.put(host,"hearts",h.stat(host,"hearts")+1);host.sendMessage("§d"+p.getName()+" loved your home!");h.toast(p,"Heart sent");
            });
        }
    }
    List<Player> hosts=h.users.keySet().stream().filter(a->a!=p&&h.chosen(a)&&h.stat(a,"publicHome")==1).toList();
    if(hosts.isEmpty())h.button(p,13,PAPER,"§7No other homes open yet",()->{});
    int first=page*14;
    for(int i=first;i<Math.min(first+14,hosts.size());i++){
        Player a=hosts.get(i);
        h.button(p,9+i-first,CHERRY_DOOR,"§e"+a.getName()+" • §d"+h.stat(a,"hearts")+" ♥",()->{
            if(h.users.containsKey(a)&&h.stat(a,"publicHome")==1&&r.match==null&&r.ride<0)h.home(p,a);
            else h.toast(p,"Home unavailable");
        },"§fVisit this loft");
    }
    if(page>0)h.button(p,24,ARROW,"§ePrevious",()->houses(p,page-1));
    if(hosts.size()>first+14)h.button(p,26,ARROW,"§eNext",()->houses(p,page+1));
    h.open(p);
 }
 boolean click(Player p,Block b){
    if(b.getX()==-6&&b.getZ()==-5&&b.getY()==102){
        if(fragments(h.owned(p))!=127&&h.users.get(p).dev==0){menu(p);return true;}
        Location landing=h.at(0,-24,6);landing.setYaw(180);landing.setPitch(5);h.travel(p,landing);
        if(fragments(h.owned(p))==127&&h.stat(p,"sanctuary")==0){
            h.put(p,"sanctuary",1);h.put(p,"owned",h.owned(p)|(3L<<56));h.saveConfig();
            p.sendTitle("§bRoot Sanctuary","§dShrine • Halo mist • Rootkeeper mantle",5,60,8);
        }
        return true;
    }
    if(b.getY()==77&&b.getX()==0&&b.getZ()==8){h.lobby(p);return true;}
    return false;
 }
 void build(){
    h.sign(-6,3,-4,"§dRoot Sanctuary • 7 shards");
    h.sign(0,-22,8,"§dReturn to the tree");
    for(int d:new int[]{-1,1}){
        var squid=h.actor(h.at(2*d,-25.4,-1),GlowSquid.class,.67);h.props.add(squid);
        var ax=h.actor(h.at(d,-25.1,1),Axolotl.class,.82);ax.setVariant(Axolotl.Variant.BLUE);h.props.add(ax);
    }
 }
}
