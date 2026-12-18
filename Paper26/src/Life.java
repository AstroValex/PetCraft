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
 static final String[] moods={"Curious","Delighted","Grumpy","Fuming"};
 static final String[] themes={"Garden café","Moonlit reading room","Seaside studio","Cozy bakery","Forest retreat"};
 static final String[] events={"Falling stars","Butterfly walk","Wandering trader","Aurora fishing","Lost parcel","Bloom festival","Treasure tide","Firefly dance","Mushroom hops"};
 // Butterfly Walk stays inside the biome where the player starts. Its three
 // nearby stops are handled as a short chain around one landmark.
 static final int[][] routes={{5,3,4},{0,0,0},{1},{6},{4,2},{0},{6},{3,5},{2}};
 static final int[] butterflyX={0,10,-6},butterflyZ={0,4,9};
 static final String[] butterflyStops={"Follow the butterflies to the grove", "Ring the nearby bell", "Fish at the nearby pool"};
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
 int destination(Player p){
    int e=event();
    if(e==1){
        Location l=p.getLocation();int region=0;
        if(l.getWorld()==h.w&&Wilds.hub(l.getBlockX(),l.getBlockZ())>0){
            int candidate=Wilds.area(l.getBlockX(),l.getBlockZ());
            if(candidate<7)region=candidate;
        }
        return region;
    }
    int[] a=routes[e];return a[Math.min(a.length-1,progress(p))];
 }
 Location marker(Player p,int region){
    int[] a=Wilds.sites[region];
    if(event()!=1)return h.at(a[0],0,a[1]);
    int step=Math.min(2,progress(p));
    return h.at(a[0]+butterflyX[step],0,a[1]+butterflyZ[step]);
 }
 void reward(Player p){
    if(done(p))return;
    h.put(p,"celebration",window());h.earn(p,18);bond(p);
    p.sendTitle("§b"+events[event()]+" complete!","§6+18 Acorns • +18 XP",5,60,10);react(p,"§b♪ Yay!");
    p.spawnParticle(Particle.END_ROD,p.getLocation().add(0,1,0),24,.55,.4,.55,.035);
 }
 void advance(Player p){
    Hop.Run r=h.users.get(p);int n=progress(p)+1;r.steps=n;
    h.put(p,"seasonStepWindow",r.festival);h.put(p,"seasonSteps",n);
    if(n>=(event()==8?5:routes[event()].length)){reward(p);return;}
    r.mode=destination(p)+1;
    h.toast(p,"Lumi • "+(event()==8?n+"/5 jumps":event()==1?butterflyStops[Math.min(2,n)]:"Next stop • "+Wilds.names[destination(p)]));
 }
 static int feeling(int hungry,int bored){
    int need=Math.max(hungry,bored);
    return need>=1500?3:need>=900?2:hungry<240&&bored<240?1:0;
 }
 int feeling(Player p){return feeling(h.stat(p,"hungry"),h.stat(p,"bored"));}
 void fun(Player p){h.put(p,"bored",0);}
 void bond(Player p){fun(p);h.put(p,"bond",h.stat(p,"bond")+1);}
 void win(Player p,int game){
    h.put(p,"lumiWins",h.stat(p,"lumiWins")+1);bond(p);react(p,"§a♪ We won!");
    if(h.stat(p,"quiet")==0)p.sendMessage("§bLumi » We won! That’s victory "+h.stat(p,"lumiWins")+" together.");
 }
 int catchFish(Player p,int i,Location at){
    fun(p);h.put(p,"lastFish",i+1);react(p,"§b! A fish!");
    if(at.getY()<85&&Math.abs(at.getX())<11&&Math.abs(at.getZ())<11&&h.stat(p,"sanctuary")>0){
        if(h.stat(p,"moonfish")==0){h.put(p,"moonfish",1);bond(p);p.sendMessage("§bLumi » A luminous pearl! We found a rare moonfish!");return 24;}
    }
    if(event()==3&&i==7)reward(p);
    if(h.stat(p,"quiet")==0&&h.stat(p,"fish."+i)==1)p.sendMessage("§bLumi » "+h.catches[i]+"! Let’s put it in our aquarium.");
    return 0;
 }
 void menu(Player p){
    Hop.Run r=h.users.get(p);if(r.match!=null||r.mirror||r.ride>=0||!h.chosen(p))return;
    int count=Integer.bitCount(fragments(h.owned(p))),last=h.stat(p,"lastFish");
    int mood=feeling(p),quiet=h.stat(p,"quiet"),hunger=h.stat(p,"hungry"),bored=h.stat(p,"bored");
    h.begin(p,"Lumi • "+moods[mood]+" • "+h.stat(p,"bond")+" ♥");
    h.button(p,10,new Material[]{CYAN_DYE,LIME_DYE,ORANGE_DYE,RED_DYE}[mood],"§fFeeling "+moods[mood],()->{h.begin(p,"Memories");h.back(p);h.button(p,13,BOOK,"§bOur memories",()->menu(p),"§fWins • "+h.stat(p,"lumiWins"),last==0?"§7Fish at Millpond":"§b"+h.catches[last-1]);h.open(p);},
        "§e"+(hunger>=600?"Hungry • share a cookie":"Full tummy"),
        "§b"+(bored>=600?"Bored • fish, play music or a game":"Having fun"),
        "§7"+(hunger>=900?"You didn’t forget my snack, right?":bored>=900?"Can we go fishing together?":"I like it here!"));
    h.button(p,12,COOKIE,hunger<60?"§7Still chewing":"§6Share a cookie",()->{
        if(h.stat(p,"hungry")<60)return;
        h.put(p,"hungry",0);
        boolean daily=h.stat(p,"snack")!=h.adventure.day();
        if(daily){h.put(p,"snack",h.adventure.day());h.put(p,"bond",h.stat(p,"bond")+1);}

        h.toast(p,daily?"Lumi loves it! +1 friendship":"Crunch! Lumi is full.");react(p,"§d♥ Yum!");
    },"§fFree • first treat each day gives a heart");
    h.button(p,19,WRITABLE_BOOK,"§6Quests",()->{
        h.begin(p,"Stories & collections");h.missions(p);h.back(p);h.open(p);
    },"§fDaily tasks • fish • songs • riddles");
    h.button(p,25,NETHER_STAR,"§bSky Garden • "+h.stat(p,"lights")+"/4",()->{
        p.sendMessage("§bLumi » Take the south ladder at X -4 Z 12 to Y 110. Tap Piper for a star hunt or a piano challenge!");
    },h.stat(p,"lights")>=4?"§aAll gifts collected":"§eNext • "+Hop.styles[76+h.stat(p,"lights")],"§7First win daily • 15 Acorns");
    h.button(p,22,quiet==0?FEATHER:ALLAY_SPAWN_EGG,quiet==0?"§bHide Lumi":"§aFly beside me",()->{
        h.put(p,"quiet",quiet==0?2:0);shortcut(p);menu(p);
    },"§7Find me in your inventory anytime");
    h.button(p,21,EMERALD,"§aGrove patrol • "+h.watch.progress(p)+"/3",()->p.sendMessage("§aFind roaming monsters outside Heartwood or defend the south gate. Punch to clear them!"),
        "§fThree defeats daily • +20 Acorns","§6Briar crown • 2% per defeat");
    int e=event(),next=destination(p),w=window();
    String taskName=e==1?"Nearby chain • butterflies, bell, fish":tasks[e];
    h.button(p,14,CLOCK,done(p)?"§a✓ Event": "§6"+events[e],()->{
        if(w!=window()||done(p))return;
        if(e==5){p.sendMessage("§bUse Compass → Rooms to tend the garden.");return;}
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
        r.mode=next+1;r.goal=null;h.toast(p,Wilds.names[next]+" • "+tasks[e]);
    },"§f"+taskName,"§7Refresh • "+(600-h.nowSeconds()%600)+"s",done(p)?"§aComplete":e==5?"§eGo home":e==2&&near(p,next)?"§6Click to trade":e==1?"§bThree stops inside this biome":"§bGuide me to "+Wilds.names[next],e==1?"§7Lumi keeps every stop nearby":"§6+18 Acorns and XP");
    h.button(p,16,ECHO_SHARD,"§dRoot Sanctuary • "+count+"/7",()->{
        for(int i=0;i<7;i++)if((fragments(h.owned(p))&(1<<i))==0){
            r.mode=i+1;r.goal=null;p.sendTitle("§b"+Hop.hosts[i],"§f"+Wilds.names[i]+" • right-click them for quests",5,70,10);return;
        }
        p.sendMessage("§bLumi » Touch the glowing book in the reading nook.");
    },"§fFinish each guide’s first story","§7Click for your next clue");
    for(int slot:new int[]{12,14,16,25}){
        var icon=r.panel.getItem(slot);if(icon==null)continue;
        var meta=icon.getItemMeta();
        meta.setEnchantmentGlintOverride(slot==12?hunger>=600:slot==14?!done(p):slot==16?count==7:h.stat(p,"lights")<4);
        icon.setItemMeta(meta);
    }
    h.open(p);
 }
 boolean near(Player p,int region){
    return p.getLocation().distanceSquared(marker(p,region))<25;
 }
 void shortcut(Player p){
    p.getInventory().setItem(17,h.item(p,ALLAY_SPAWN_EGG,h.stat(p,"quiet")==0?"§bLumi • quests & mood":"§aLumi • show or check quests","lumi"+feeling(p)));
 }
 void remove(Hop.Run r){if(r.needs!=null){r.needs.remove();r.needs=null;}if(r.spirit!=null){r.spirit.remove();r.spirit=null;}r.face=-1;if(r.lumi!=null){r.lumi.remove();r.lumi=null;}}
 void tick(Player p,Hop.Run r){
    int quiet=h.stat(p,"quiet");
    if(!h.chosen(p)||r.match!=null||r.mirror||r.ride>=0||r.edit>=0&&r.flat){remove(r);return;}
    if(!r.flat&&h.t%10==0&&!done(p)){
        int region=destination(p),e=event();
        Location mark=marker(p,region);
        if(p.getLocation().distanceSquared(mark)<900&&e!=5){
            p.spawnParticle(new Particle[]{Particle.END_ROD,Particle.CHERRY_LEAVES,Particle.WAX_ON,Particle.GLOW,Particle.ENCHANT,Particle.HAPPY_VILLAGER,Particle.NAUTILUS,Particle.GLOW,Particle.SPORE_BLOSSOM_AIR}[e],mark.add(0,1,0),16,1,.4,1,.025);
            if(near(p,region)){
                if(r.hunt==null&&e==6&&h.t%60==0)h.toast(p,"Seek the pool southeast of the marker");
                if(r.hunt==null&&e==2&&h.t%60==0)h.toast(p,"Wandering trader • Lumi → Clock");
                if(e==1&&h.t%40==0)h.toast(p,"Lumi • "+butterflyStops[Math.min(2,progress(p))]);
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
    if(quiet!=0){remove(r);return;}
    if(h.t%20==0){
        h.put(p,"hungry",Math.min(1800,h.stat(p,"hungry")+1));
        h.put(p,"bored",Math.min(1800,h.stat(p,"bored")+1));
    }
    int mood=feeling(p);
    Location l=flight(p,r,mood);
    if(l==null){remove(r);return;}
    if(r.lumi==null||!r.lumi.isValid()||r.spirit==null||!r.spirit.isValid()||r.needs==null||!r.needs.isValid()){
        remove(r);
        r.lumi=h.w.spawn(l,Interaction.class,a->{
            a.setVisibleByDefault(false);a.setPersistent(false);a.setInteractionWidth(.98f);a.setInteractionHeight(1f);
            a.setResponsive(true);a.addScoreboardTag("petcraft_lumi");
        });p.showEntity(h,r.lumi);
        r.needs=h.w.spawn(l,TextDisplay.class,d->{
            d.setVisibleByDefault(false);d.setPersistent(false);d.setBillboard(Display.Billboard.CENTER);d.setTeleportDuration(5);
            var tr=d.getTransformation();tr.getScale().set(.58f);d.setTransformation(tr);
        });p.showEntity(h,r.needs);
        r.spirit=h.w.spawn(l,ItemDisplay.class,d->{
            d.setVisibleByDefault(false);d.setPersistent(false);d.setBillboard(Display.Billboard.CENTER);
            d.setBrightness(new Display.Brightness(15,15));d.setTeleportDuration(5);d.setViewRange(.48f);
            var tr=d.getTransformation();tr.getScale().set(.63f);d.setTransformation(tr);
        });
        for(Player other:h.users.keySet())if(h.canSee(other,p))other.showEntity(h,r.spirit);
    }
    if(h.t%40==0)for(Player other:h.users.keySet()){
        if(h.canSee(other,p))other.showEntity(h,r.spirit);else other.hideEntity(h,r.spirit);
    }
    r.needs.teleport(l.clone().add(0,.38,0));
    emote(p,r,mood,l);
    r.lumi.teleport(l.clone().subtract(0,.48,0));r.spirit.teleport(l);
    int spun=h.t-r.spin;
    if(spun>=0&&spun<=16&&spun%4==0){
        var tr=r.spirit.getTransformation();
        tr.getLeftRotation().rotationY((float)(Math.PI/2*(spun/4)));
        r.spirit.setInterpolationDelay(0);r.spirit.setInterpolationDuration(4);r.spirit.setTransformation(tr);
    }
    if(r.face!=mood){
        ItemStack it=new ItemStack(new Material[]{CYAN_STAINED_GLASS,LIME_STAINED_GLASS,ORANGE_STAINED_GLASS,RED_STAINED_GLASS}[mood]);
        var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft","lumi"+mood));it.setItemMeta(meta);r.spirit.setItemStack(it);
        if(r.face>=0&&mood>=2)h.toast(p,"Lumi feels "+moods[mood]+" • right-click for needs");
        shortcut(p);
        r.face=mood;
    }
 }
 // Lumi drifts around you like a little buddy: mostly beside or behind, never parked in front of the camera.
 Location flight(Player p,Hop.Run r,int mood){
    Location eye=p.getEyeLocation();
    double seed=Math.floorMod(p.getUniqueId().hashCode(),1000)*.37,t=h.t;
    r.still=r.walking?0:r.still+1;
    double side=Math.sin(t*.0035+seed)>=0?1:-1;
    double rel=side*(Math.PI*.58+.30*Math.sin(t*.017+seed)),rad=1.55+.30*Math.sin(t*.029+seed),up=-.05+.22*Math.sin(t*.085+seed);
    if(r.walking){rel=side*(Math.PI*(p.isSprinting()?.86:.72));rad=1.4;up=.05+.12*Math.sin(t*.2);}
    else if(r.still>200){rel=side*Math.PI*.5;rad=.62;up=-.18+.05*Math.sin(t*.05);}          // dozes by your shoulder
    else if(Math.floorMod((int)(t+seed*7),700)<90){                                     // a short exploring loop
        double k=Math.floorMod((int)(t+seed*7),700)/90.0;
        rel=side*(Math.PI*.55+k*Math.PI*2);rad=2.4+.8*Math.sin(k*Math.PI);up=.35*Math.sin(k*Math.PI);
    }
    double yaw=Math.toRadians(eye.getYaw())+rel;
    Location old=r.spirit!=null&&r.spirit.isValid()?r.spirit.getLocation():null;
    for(int i=0;i<6;i++){
        double a=yaw+(i==0?0:(i%2==0?1:-1)*((i+1)/2)*.6),d=i<3?rad:rad*.6;
        Location dest=eye.clone().add(-Math.sin(a)*d,up,Math.cos(a)*d);
        if(!clear(eye,dest))continue;
        if(old!=null&&old.getWorld()==dest.getWorld()&&old.distanceSquared(eye)<16){
            var delta=dest.toVector().subtract(old.toVector());
            double len=delta.length(),max=r.walking?.55:.22;
            if(len>max){Location step=old.clone().add(delta.multiply(max/len));if(clear(eye,step))return step;}
        }
        return dest;
    }
    return null;
 }
 // Small reactions above Lumi: a heart, a note, a sleepy z, a puff when it needs you.
 void emote(Player p,Hop.Run r,int mood,Location at){
    int beat=Math.floorMod(h.t+p.getEntityId()*13,160);
    String bubble="";
    if(h.stat(p,"hungry")>=600)bubble=beat<60?"§6Cookie?":"";
    else if(h.stat(p,"bored")>=600)bubble=beat<60?"§eLet's play!":"";
    else if(r.still>200)bubble=beat<80?"§7z §8z":"";
    else if(r.emote>h.t)bubble=r.emoteText;
    if(!bubble.equals(r.needs.getText())){r.needs.setText(bubble);r.needs.setBackgroundColor(bubble.isEmpty()?Color.fromARGB(0,0,0,0):Color.fromARGB(150,20,20,40));}
    if(beat!=0&&beat!=80)return;
    Location top=at.clone().add(0,.45,0);
    switch(r.still>200?4:mood){
        case 1->p.getWorld().spawnParticle(Particle.HEART,top,1,.1,.05,.1,0);
        case 0->p.getWorld().spawnParticle(Particle.NOTE,top,1,.15,.05,.15,1);
        case 2->p.getWorld().spawnParticle(Particle.CLOUD,top,4,.12,.05,.12,.01);
        case 3->p.getWorld().spawnParticle(Particle.SMOKE,top,6,.12,.05,.12,.01);
        default->{}
    }
    if(mood<=1&&r.still<200&&Math.floorMod(h.t/160+p.getEntityId(),3)==0)r.spin=h.t;   // happy twirl
 }
 void react(Player p,String text){Hop.Run r=h.users.get(p);if(r==null)return;r.emote=h.t+50;r.emoteText=text;r.spin=h.t;}
 boolean clear(Location a,Location b){
    for(int i=1;i<=5;i++)if(!a.clone().add(b.toVector().subtract(a.toVector()).multiply(i*.2)).getBlock().isPassable())return false;
    for(int d:new int[]{-1,1})if(!b.clone().add(.27*d,0,0).getBlock().isPassable()||!b.clone().add(0,0,.27*d).getBlock().isPassable()||!b.clone().add(0,.26*d,0).getBlock().isPassable())return false;
    return true;
 }
 void houses(Player p,int page){
    Hop.Run r=h.users.get(p);
    if(r.match!=null||r.mirror||r.ride>=0)return;
    int week=(h.adventure.day()+3)/7;
    h.begin(p,"Homes • "+themes[week%themes.length]);
    h.button(p,6,TRIPWIRE_HOOK,"§6Room #"+h.commons.number(p)+" • lock",()->h.commons.pad(p,p,""));
    boolean open=h.stat(p,"publicHome")==1;
    h.button(p,0,open?RED_DYE:LIME_DYE,open?"§cClose my listing":"§aList my home publicly",()->{
        if(!open&&h.stat(p,"roomLock")!=0){h.commons.pad(p,p,"");return;}h.put(p,"publicHome",open?0:1);houses(p,0);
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
    List<Player> hosts=h.users.keySet().stream().filter(a->a!=p&&h.chosen(a)&&h.stat(a,"publicHome")==1&&h.stat(a,"roomLock")==0).toList();
    if(hosts.isEmpty())h.button(p,13,PAPER,"§7No other homes open yet",()->{});
    int first=page*14;
    for(int i=first;i<Math.min(first+14,hosts.size());i++){
        Player a=hosts.get(i);
        h.button(p,9+i-first,CHERRY_DOOR,"§e"+a.getName()+" • §d"+h.stat(a,"hearts")+" ♥",()->{
            if(h.users.containsKey(a)&&h.stat(a,"publicHome")==1&&r.match==null&&r.ride<0)h.commons.pad(p,a,"");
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
        Location landing=h.at(0,-24,10);landing.setYaw(180);landing.setPitch(5);h.travel(p,landing);
        if(fragments(h.owned(p))==127&&h.stat(p,"sanctuary")==0){
            h.put(p,"sanctuary",1);h.put(p,"owned",h.owned(p)|(3L<<56));h.saveConfig();
            p.sendTitle("§bRoot Sanctuary","§dShrine • Halo mist • Rootkeeper mantle",5,60,8);
        }
        return true;
    }
    if(b.getY()==76&&b.getX()==0&&b.getZ()==12){h.lobby(p);return true;}
    return false;
 }
 void build(){
    h.sign(0,-21,12,"§dReturn to the tree");
    for(int k=0;k<4;k++){
        double a=k*Math.PI/2+.4;
        var ax=h.actor(h.at((int)Math.round(Math.cos(a)*6),-25.1,(int)Math.round(Math.sin(a)*6)),Axolotl.class,.82);
        ax.setVariant(Axolotl.Variant.values()[k%Axolotl.Variant.values().length]);h.props.add(ax);
    }
    h.makeover.sanctuarySpirits();
 }
}
