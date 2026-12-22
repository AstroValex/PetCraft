package hop;
import java.math.BigInteger;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** Every menu is a wheel that floats in front of you: travel, games, groves, friends and the wardrobe.
 *  Look at an option to highlight it, click to pick, F to go back, sneak to close.
 *  The wheel pulls itself closer when a wall is in the way, and its text shows through blocks. */
final class Wheel {
 final Hop h;
 Wheel(Hop h){this.h=h;}
 record Option(String label,String sub,String model,Material icon,Runnable go,ItemStack stack,boolean stay,int style){
    Option(String label,String sub,String model,Material icon,Runnable go){this(label,sub,model,icon,go,null,false,-1);}
 }
 record Reward(String model,Material icon,String label,boolean have){}
 static final class State {
    final List<Display> parts=new ArrayList<>();
    final List<ItemDisplay> icons=new ArrayList<>();
    final List<TextDisplay> labels=new ArrayList<>();
    final List<Entity> hidden=new ArrayList<>();
    List<Option> options;Location center,hold;Vector dir,right,up;TextDisplay title,info;ItemDisplay ring,focus,doll;
    int hover=-2,forced=-1,opened,confirm=-1;boolean sub,waitSneakRelease,lumi;String heading;double k=1,dist=DIST;float spin;Runnable back;
 }
 static final double DIST=2.25,RADIUS=.86;static final float RING=2.65f;

 // ------------------------------------------------------------------ menus
 List<Option> main(Player p){
    h.tutorial.event(p,"wheel");
    List<Option> o=new ArrayList<>();
    o.add(new Option("Great Tree","Lobby • shop • daily bunny","furn_117",CHERRY_SAPLING,()->{h.lobby(p);h.travel(p,h.at(0,0,21));}));
    o.add(new Option("My Room","#"+h.commons.number(p)+" • decorate your loft","furn_6",RED_BED,()->h.home(p,p)));
    o.add(new Option("Arcade","Games, races & the Skywheel","furn_79",FIREWORK_ROCKET,()->open(p,arcade(p),"§d§lArcade",true),null,true,-1));
    o.add(new Option("Discoveries",Integer.bitCount(h.stat(p,"found"))+"/7 groves found","icon_51",FILLED_MAP,()->open(p,groves(p),"§a§lThe Island",true),null,true,-1));
    o.add(new Option("Friends",h.group(p).size()+" in party • invites & homes","icon_40",NAME_TAG,()->openFriends(p),null,true,-1));
    o.add(new Option("Canopy Terrace","Balcony above the village","furn_11",AMETHYST_BLOCK,()->h.lookout(p)));
    o.add(new Option("Moonbean Café","Drinks • lo-fi • chill with friends","mug_0",MILK_BUCKET,()->{h.lobby(p);Location c=new Location(h.w,30.5,100,-7.5,180,0);h.travel(p,c);}));
    o.add(new Option("Sunny Fair","Carnival games by the café and Skywheel","furn_79",SUNFLOWER,()->h.funpark.go(p)));
    if(h.stat(p,"tutorial")>=99)o.add(new Option("Tutorial","Replay the tour with Lumi",null,BOOK,()->{close(p);h.tutorial.start(p);}));
    o.add(new Option("Wardrobe","Outfits • "+h.stat(p,"acorns")+" Acorns","icon_0",LEATHER_CHESTPLATE,()->h.closet.open(p),null,true,-1));
    return o;
 }
 List<Option> arcade(Player p){
    List<Option> o=new ArrayList<>();
    String[] models={"furn_79","furn_115","furn_110",null};
    Material[] icons={SLIME_BALL,COOKIE,PACKED_ICE,AMETHYST_SHARD};
    for(int i=0;i<Arcade.names.length;i++){int n=i;
        boolean in=h.users.get(p).queued==i;
        o.add(new Option(Arcade.names[i],in?"§cClick to leave the queue":"20s matchmaking • AI fills gaps",models[i],icons[i],()->h.arcade.queue(p,n)));
    }
    o.add(new Option("Fairground","Skywheel & stalls","furn_11",FIREWORK_STAR,()->{h.lobby(p);h.travel(p,h.at(84,2,-5));}));
    o.add(new Option("Mega Pinball","Giant pinball table • beat the high score","furn_79",ENDER_PEARL,()->{h.lobby(p);Location l=h.at(13,5,-33);l.setYaw(180);h.travel(p,l);}));
    o.add(new Option("Lantern sprint","Race the glowing rings with Ember","furn_49",LANTERN,()->{
        if(!h.festival.free(p)){h.toast(p,"Leave the queue, seat or flight mode first");return;}
        h.festival.begin(p,null);
    }));
    return o;
 }
 /** Groves never teleport: picking one sends a trail of sparkles ahead of you for a minute. */
 List<Option> groves(Player p){
    List<Option> o=new ArrayList<>();
    String[] models={"furn_58","furn_37","furn_71","furn_72","furn_73","furn_96","furn_75"};
    Material[] icons={OAK_SAPLING,HONEYCOMB,RED_MUSHROOM,AMETHYST_SHARD,SNOWBALL,ENDER_PEARL,LILY_PAD};
    for(int i=0;i<7;i++){
        int n=i;int[] pos=Landscape.sites[i];boolean found=(h.stat(p,"found")&(1<<i))!=0;
        o.add(new Option(Landscape.names[i],(found?"§a✔ Discovered":"§7Not found yet")+" §f• follow the sparkles",models[i],icons[i],()->{
            Hop.Run a=h.users.get(p);a.guide=h.at(pos[0],0,pos[1]);a.guideUntil=h.t+20*90;
            p.sendTitle("§a"+Landscape.names[n],"§fFollow the sparkles ✦",4,50,10);
        }));
    }
    return o;
 }
 void openFriends(Player p){
    if(!h.commons.ready(p))return;
    open(p,friends(p),"§b§lFriends",false);
 }
 void openPerson(Player p,Player a){
    open(p,person(p,a),"§b§l"+a.getName(),true,()->openFriends(p));
 }
 List<Option> friends(Player p){
    Hop.Run r=h.users.get(p);List<Option> o=new ArrayList<>();
    o.add(new Option("My friends","Saved friends • online and offline",null,NAME_TAG,()->people(p,true,0),null,true,-1));
    o.add(new Option("Find players","Meet animals online",null,PLAYER_HEAD,()->people(p,false,0),null,true,-1));
    int invites=(r.invite!=null&&r.inviteUntil>h.t?1:0)+(r.partyInvite!=null&&r.partyUntil>h.t?1:0)+(h.festival.invites.containsKey(p)?1:0);
    o.add(new Option("Invitations",invites==0?"No new invitations":"§a"+invites+" pending",null,WRITABLE_BOOK,()->invitations(p),null,true,-1));
    o.add(new Option("Open houses","Visit public lofts","furn_6",CHERRY_DOOR,()->open(p,houses(p),"§d§lOpen houses",true,friendsBack(p)),null,true,-1));
    if(r.leader!=null)o.add(new Option("Leave party","§c"+h.group(p).size()+" in your party",null,RED_DYE,()->{r.leader=null;h.arcade.cancel(p);h.toast(p,"Party left");}));
    return o;
 }
 void invitations(Player p){
    Hop.Run r=h.users.get(p);List<Option> o=new ArrayList<>();
    Player inviter=r.invite!=null&&r.inviteUntil>h.t?Bukkit.getPlayer(r.invite):null;
    if(inviter!=null)o.add(new Option("Visit "+inviter.getName(),"Accept their home invitation","furn_6",OAK_DOOR,()->{
        if(inviter.getUniqueId().equals(r.invite)&&r.inviteUntil>h.t&&h.users.containsKey(inviter)&&h.stat(inviter,"roomLock")==0){r.invite=null;h.home(p,inviter);}
        else h.toast(p,"Home invitation expired or room locked");}));
    Player party=r.partyInvite!=null&&r.partyUntil>h.t?Bukkit.getPlayer(r.partyInvite):null;
    if(party!=null)o.add(new Option("Join "+party.getName(),"Accept party invitation",null,LEAD,()->{
        if(party.getUniqueId().equals(r.partyInvite)&&r.partyUntil>h.t&&h.users.containsKey(party)&&h.group(party).size()<8&&r.queued<0&&h.users.get(party).queued<0){
            Hop.Run other=h.users.get(party);if(other.leader==null)other.leader=party.getUniqueId();r.leader=other.leader;r.partyInvite=null;h.toast(p,"Party joined");
        }else h.toast(p,"Party invitation unavailable");}));
    var race=h.festival.invites.get(p);
    if(race!=null&&race.expiry()>h.t&&Bukkit.getPlayer(race.from())!=null){Player a=Bukkit.getPlayer(race.from());
        o.add(new Option("Race "+a.getName(),"Accept lantern race",null,LANTERN,()->{
            var inv=h.festival.invites.get(p);
            if(inv==null||!h.festival.invites.remove(p,inv)||inv.expiry()<=h.t||!h.festival.free(a)||!h.festival.free(p)){h.toast(p,"Invitation unavailable");return;}
            h.festival.begin(a,p);}));}
    if(o.isEmpty())o.add(new Option("No invitations","Check back when a friend invites you",null,GRAY_DYE,()->{},null,true,-1));
    else o.add(new Option("Decline all","Clear pending invitations",null,BARRIER,()->{r.invite=null;r.partyInvite=null;h.festival.invites.remove(p);h.toast(p,"Invitations cleared");}));
    open(p,o,"§b§lInvitations",true,friendsBack(p));
 }
 void people(Player p,boolean saved,int page){
    List<UUID> ids=new ArrayList<>();
    if(saved){
        var section=h.getConfig().getConfigurationSection(h.k(p)+"friend");
        if(section!=null)for(String key:section.getKeys(false))if(section.getInt(key)>0)try{ids.add(UUID.fromString(key));}catch(IllegalArgumentException ignored){}
    }else for(Player a:h.users.keySet())if(a!=p&&h.chosen(a)&&h.stat(p,"friend."+a.getUniqueId())==0)ids.add(a.getUniqueId());
    ids.sort(Comparator.comparing((UUID id)->Bukkit.getPlayer(id)==null).thenComparing(id->friendName(p,id),String.CASE_INSENSITIVE_ORDER));
    int pages=Math.max(1,(ids.size()+5)/6),shown=Math.floorMod(page,pages);
    List<Option> o=new ArrayList<>();
    for(UUID id:ids.subList(Math.min(ids.size(),shown*6),Math.min(ids.size(),shown*6+6))){
        String name=friendName(p,id);Player a=Bukkit.getPlayer(id);
        boolean online=a!=null&&h.users.containsKey(a)&&h.chosen(a);
        o.add(new Option(name,online?"§aOnline • "+h.users.get(a).kind.toLowerCase(Locale.ROOT):"§7Offline",null,PLAYER_HEAD,()->{
            Player current=Bukkit.getPlayer(id);
            Runnable back=()->people(p,saved,shown);
            if(current!=null&&h.users.containsKey(current))open(p,person(p,current),"§b§l"+current.getName(),true,back);
            else open(p,List.of(new Option("Remove friend","Remove "+name+" from your list",null,RED_DYE,()->{h.put(p,"friend."+id,0);h.toast(p,"Friend removed");back.run();})),"§7"+name+" • offline",true,back);
        },online?h.avatarStack(a,h.users.get(a),h.worn(a),"stand"):null,true,-1));
    }
    if(pages>1)o.add(new Option("Next page",(shown+1)+" / "+pages,null,ARROW,()->people(p,saved,shown+1),null,true,-1));
    if(o.isEmpty())o.add(new Option(saved?"No saved friends":"Nobody else yet",saved?"Use Find players to add someone":"Online animals appear here",null,GRAY_DYE,()->{},null,true,-1));
    open(p,o,saved?"§b§lMy friends":"§b§lFind players",true,friendsBack(p));
 }
 String friendName(Player p,UUID id){
    Player online=Bukkit.getPlayer(id);if(online!=null)return online.getName();
    String name=h.getConfig().getString(h.k(p)+"friendName."+id);
    if(name==null)name=Bukkit.getOfflinePlayer(id).getName();
    return name==null?"Offline friend":name;
 }
 Runnable friendsBack(Player p){return ()->openFriends(p);}
 List<Option> person(Player p,Player a){
    Hop.Run r=h.users.get(p),o=h.users.get(a);List<Option> out=new ArrayList<>();
    if(o==null)return friends(p);
    boolean fav=h.stat(p,"friend."+a.getUniqueId())==1;
    boolean canVisit=h.stat(a,"roomLock")==0&&(h.stat(a,"publicHome")==1||fav&&h.stat(a,"friend."+p.getUniqueId())==1||a.getUniqueId().equals(r.invite)&&r.inviteUntil>h.t);
    out.add(new Option("Visit home",canVisit?"Visit their loft":"Public homes, mutual friends or invite","furn_6",CHERRY_DOOR,()->{
        if(!h.users.containsKey(a)||!h.commons.ready(p)||h.stat(a,"roomLock")!=0||
            !(h.stat(a,"publicHome")==1||h.stat(p,"friend."+a.getUniqueId())==1&&h.stat(a,"friend."+p.getUniqueId())==1||a.getUniqueId().equals(r.invite)&&r.inviteUntil>h.t)){
            h.toast(p,"Ask them for a home invitation");return;
        }
        if(a.getUniqueId().equals(r.invite))r.invite=null;h.home(p,a);}));
    out.add(new Option("Invite home","Invite for 60 seconds","furn_6",OAK_DOOR,()->{
        if(!h.users.containsKey(a)||h.stat(p,"roomLock")!=0){h.toast(p,"Friend unavailable or your room is locked");return;}
        o.invite=p.getUniqueId();o.inviteUntil=h.t+1200;a.sendTitle("","§e"+p.getName()+" invited you home • Friends → Invitations",5,60,10);h.toast(p,"Home invite sent");}));
    out.add(new Option("Invite to party","Play arcade games together",null,LEAD,()->{
        if(!h.users.containsKey(a)||o.match!=null){h.toast(p,"Friend unavailable");return;}
        o.partyInvite=p.getUniqueId();o.partyUntil=h.t+1200;a.sendTitle("","§b"+p.getName()+" invited you to a party • Friends → Invitations",5,60,10);h.toast(p,"Party invite sent");}));
    out.add(new Option("Lantern race","Race through glowing rings","furn_49",LANTERN,()->{
        if(!h.festival.free(p)||!h.festival.free(a)){h.toast(p,"Both racers must be free outdoors");return;}
        var last=h.festival.invites.get(a);if(last!=null&&last.expiry()>h.t){h.toast(p,"They already have an invitation");return;}
        h.festival.invites.put(a,new Festival.Invite(p.getUniqueId(),h.t+600));a.sendTitle("","§6"+p.getName()+" invites you to race! Friends → Invitations",5,60,10);h.toast(p,"Race invitation sent");}));
    boolean builds=r.builders.contains(a.getUniqueId());
    out.add(new Option(builds?"Stop building":"Allow building",builds?"Revoke room editing":"This session only",null,BRICKS,()->{
        if(!h.users.containsKey(a))return;if(!r.builders.add(a.getUniqueId()))r.builders.remove(a.getUniqueId());if(p.getUniqueId().equals(o.home))h.bar(a);h.toast(p,"Home permissions updated");}));
    String key="friend."+a.getUniqueId();
    out.add(new Option(fav?"Remove friend":"Add friend",fav?"Remove from your saved list":"Save this animal in your list",null,fav?RED_DYE:LIME_DYE,()->{
        h.put(p,key,fav?0:1);if(!fav)h.put(p,"friendName."+a.getUniqueId(),a.getName());else{r.builders.remove(a.getUniqueId());if(p.getUniqueId().equals(o.home))h.bar(a);}
        h.toast(p,fav?"Friend removed":"Friend added");openFriends(p);}));
    return out;
 }
 List<Option> houses(Player p){
    Hop.Run r=h.users.get(p);List<Option> o=new ArrayList<>();
    boolean listed=h.stat(p,"publicHome")==1;
    o.add(new Option(listed?"Close my listing":"List my home",listed?"§aAnyone can visit you":"Let anyone visit while you're online","furn_6",listed?RED_DYE:LIME_DYE,()->{
        if(!listed&&h.stat(p,"roomLock")!=0){h.toast(p,"Unlock your room first");return;}h.put(p,"publicHome",listed?0:1);
        open(p,houses(p),"§d§lOpen houses",true,friendsBack(p));},null,true,-1));
    if(r.flat&&r.home!=null&&!r.home.equals(p.getUniqueId())){Player host=Bukkit.getPlayer(r.home);
        if(host!=null){String key="heartFrom."+p.getUniqueId();
            o.add(new Option(h.stat(host,key)>0?"Already loved":"Leave a heart","§d"+h.stat(host,"hearts")+" hearts","furn_97",POPPY,()->{
                if(h.stat(host,key)>0)return;h.put(host,key,1);h.put(host,"hearts",h.stat(host,"hearts")+1);host.sendTitle("","§d"+p.getName()+" loved your home!",5,50,10);h.toast(p,"Heart sent");}));}}
    for(Player a:h.users.keySet().stream().filter(a->a!=p&&h.chosen(a)&&h.stat(a,"publicHome")==1&&h.stat(a,"roomLock")==0).limit(8).toList())
        o.add(new Option(a.getName(),"§d"+h.stat(a,"hearts")+" ♥ • visit this loft","furn_6",CHERRY_DOOR,()->{
            if(h.users.containsKey(a)&&h.stat(a,"publicHome")==1&&r.match==null&&r.ride<0)h.home(p,a);else h.toast(p,"Home unavailable");}));
    if(o.size()<3)o.add(new Option("No open homes","Check back later",null,GRAY_DYE,()->{},null,true,-1));
    return o;
 }

 // ------------------------------------------------------------------ open / layout
 void open(Player p){
    Hop.Run r=h.users.get(p);
    if(r.wheel!=null){close(p);return;}
    open(p,main(p),"§6§lWhere to?",false);
 }
 void open(Player p,List<Option> options,String heading,boolean sub){open(p,options,heading,sub,null,null,null,false);}
 void open(Player p,List<Option> options,String heading,boolean sub,Runnable back){open(p,options,heading,sub,null,null,back,false);}
 void open(Player p,List<Option> options,String heading,boolean sub,String sideTitle,List<Reward> rewards){open(p,options,heading,sub,sideTitle,rewards,null,false);}
 /** doll=true puts your own animal in the hub and shows details in a bar under the wheel (the wardrobe). */
 void open(Player p,List<Option> options,String heading,boolean sub,String sideTitle,List<Reward> rewards,Runnable back,boolean doll){
    layout(p,options,heading,sub,sideTitle,rewards,back,doll,false);
 }
 void openLumi(Player p,List<Option> options,String heading,Runnable back){
    layout(p,options,heading,back!=null,null,null,back,false,true);
    State s=h.users.get(p).wheel;int mood=h.life.feeling(p);
    icon(p,s,at(s,0,.10*s.k,-.25*s.k),"lumi"+mood,new Material[]{CYAN_STAINED_GLASS,LIME_STAINED_GLASS,ORANGE_STAINED_GLASS,RED_STAINED_GLASS}[mood],(float)(.86*s.k));
    TextDisplay state=text(p,s,at(s,0,-.40*s.k,-.32*s.k),"§b§lLumi\n§f"+Life.moods[mood],.32f);
    state.setBackgroundColor(Color.fromARGB(245,20,27,43));
 }
 void layout(Player p,List<Option> options,String heading,boolean sub,String sideTitle,List<Reward> rewards,Runnable back,boolean doll,boolean lumi){
    Hop.Run r=h.users.get(p);
    State old=r.wheel;
    List<Entity> keep=old==null?List.of():new ArrayList<>(old.hidden);
    if(old!=null){old.hidden.clear();clear(p,r);}
    State s=new State();s.options=options;s.heading=heading;s.sub=sub;s.opened=h.t;s.back=back;s.lumi=lumi;s.waitSneakRelease=old==null?p.isSneaking():old.waitSneakRelease;r.wheel=s;
    Location eye=p.getEyeLocation();
    if(old!=null){s.center=old.center;s.dir=old.dir;s.right=old.right;s.up=old.up;s.k=old.k;s.dist=old.dist;s.hold=old.hold;s.spin=old.spin;}
    else{
        s.hold=p.getLocation();
        double yaw=Math.toRadians(eye.getYaw());
        Vector flat=new Vector(-Math.sin(yaw),0,Math.cos(yaw));
        double lift=Math.max(eye.getY(),p.getLocation().getY()+RING/2+.35);
        // Fit the whole wheel, not just its centre: cast rays at the ring's rim, the backdrop depth and
        // any side panel, try a few small lifts, and pull everything toward you until no block is touched.
        boolean panel=doll||rewards!=null&&!rewards.isEmpty();
        double bestK=-1;Vector bestToward=null;
        for(double up:new double[]{0,.3,.55}){
            Location c=new Location(eye.getWorld(),eye.getX(),lift+up,eye.getZ()).add(flat.clone().multiply(DIST));
            Vector toward=c.toVector().subtract(eye.toVector());
            double f=fit(eye,toward,panel,lumi);
            if(f>bestK+.08){bestK=f;bestToward=toward;}
            if(f>=1)break;
        }
        double want=bestToward.length();
        s.k=Math.max(.34,Math.min(1,bestK));
        double dist=want*s.k;
        s.center=eye.clone().add(bestToward.clone().normalize().multiply(dist));
        s.dist=dist;
        s.dir=s.center.toVector().subtract(eye.toVector()).normalize();
        s.right=s.dir.clone().crossProduct(new Vector(0,1,0)).normalize();
        s.up=s.right.clone().crossProduct(s.dir).normalize();
    }
    s.hidden.addAll(keep);
    if(old==null)declutter(p,s);
    float ring=(float)(RING*s.k);double rad=RADIUS*s.k;
    // Parallel, fixed-depth layers: the backdrop can never swing across a highlighted model.
    s.ring=icon(p,s,at(s,0,0,.27*s.k),"wheel_ring",null,ring);
    int n=options.size();
    s.focus=icon(p,s,at(s,0,0,.15*s.k),"wheel_focus",null,(float)(.68*s.k));
    if(s.focus!=null)s.focus.setItemStack(new ItemStack(AIR));
    if(doll){
        s.doll=h.w.spawn(at(s,0,-.44*s.k,-.25*s.k),ItemDisplay.class,d->{d.setVisibleByDefault(false);d.setPersistent(false);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.4f);d.setInterpolationDuration(3);});
        p.showEntity(h,s.doll);s.parts.add(s.doll);dress(p,s,-1);
        s.title=text(p,s,at(s,0,.42*s.k,-.06),"",.22f);
        // details of the piece you look at sit beside the wheel, never on top of the slots
        s.info=text(p,s,at(s,ring/2+.78*s.k,.05*s.k,-.06),"",.3f);
        s.info.setBackgroundColor(Color.fromARGB(235,14,16,30));s.info.setLineWidth(150);s.info.setShadowed(true);
        // your Acorns are always in view above the wheel
        TextDisplay purse=text(p,s,at(s,0,ring/2+.2*s.k,-.06),"§6§l◆ "+String.format("%,d",h.stat(p,"acorns"))+" §6Acorns",.34f);
        purse.setBackgroundColor(Color.fromARGB(235,40,28,10));purse.setShadowed(true);
    }else{
        s.title=text(p,s,lumi?at(s,0,-ring/2-.24*s.k,-.10*s.k):at(s,0,-.06*s.k,-.06),"",.24f);s.title.setLineWidth(145);
        if(lumi)s.title.setBackgroundColor(Color.fromARGB(245,20,27,43));
    }
    boolean itemMode=doll&&options.stream().anyMatch(o->o.style()>=0);
    for(int i=0;i<n;i++){
        Option o=options.get(i);
        double a=2*Math.PI*i/n,x=Math.sin(a)*rad,y=Math.cos(a)*rad;
        if(itemMode){
            // pieces show only their picture; the name and price appear beside the wheel when you look
            double ix=Math.sin(a)*.9*s.k,iy=Math.cos(a)*.9*s.k;
            ItemDisplay icon=o.stack()!=null?mini(p,s,at(s,ix,iy,-.19*s.k),o.stack()):icon(p,s,at(s,ix,iy,-.19*s.k),o.model(),o.icon(),baseScale(o,s));
            s.icons.add(icon);s.labels.add(null);continue;
        }
        ItemDisplay icon=o.stack()!=null?mini(p,s,at(s,x,y+.07*s.k,-.19*s.k),o.stack()):icon(p,s,at(s,x,y+.07*s.k,-.19*s.k),o.model(),o.icon(),baseScale(o,s));
        s.icons.add(icon);
        TextDisplay label=text(p,s,at(s,x,y-.24*s.k,-.37*s.k),"§f"+label(o.label()),n>=8?.19f:.22f);
        label.setLineWidth(92);
        label.setBackgroundColor(Color.fromARGB(245,20,27,43));
        s.labels.add(label);
    }
    if(rewards!=null&&!rewards.isEmpty()){
        double cx=ring/2+1.05*s.k,top=.22*rewards.size()+.2;
        long have=rewards.stream().filter(Reward::have).count();
        TextDisplay head=text(p,s,at(s,cx,top*s.k,-.05),"§6§l"+sideTitle+"\n"+(have==rewards.size()?"§a✔ All unlocked":"§7"+have+" / "+rewards.size()+" unlocked"),.32f);
        head.setBackgroundColor(Color.fromARGB(215,14,16,30));
        for(int k=0;k<rewards.size();k++){
            Reward w=rewards.get(k);double y=(top-.46-k*.44)*s.k;
            icon(p,s,at(s,cx-.62*s.k,y,-.05),w.model(),w.icon(),(float)(.32*s.k));
            TextDisplay t=text(p,s,at(s,cx+.15*s.k,y-.06*s.k,-.05),(w.have()?"§a✔ ":"§8✖ §7")+w.label(),.28f);
            t.setBackgroundColor(Color.fromARGB(w.have()?190:150,w.have()?20:14,w.have()?52:16,30));
        }
    }
    String keys=(back!=null||sub?"§f§lF§r§f back   ":"§f§lF§r§f close   ")+"§f§l⇧ Sneak§r§f close";
    TextDisplay hint=text(p,s,at(s,0,-ring/2-(lumi?.91:.35)*s.k,-.06),keys,.27f);
    hint.setBackgroundColor(Color.fromARGB(230,150,45,60));
    hover(p,s,-1);
    if(old==null&&!r.flat)p.playSound(p.getLocation(),Sound.UI_TOAST_IN,.6f,1.6f);
 }
 /** Every layer sits on its own depth, but its sideways offset is scaled by that depth so all layers
  *  line up exactly from the player's eye: labels and hints never drift off the ring. */
 Location at(State s,double x,double y,double toward){
    double q=(s.dist+toward)/s.dist;
    return s.center.clone().add(s.right.clone().multiply(x*q)).add(s.up.clone().multiply(y*q)).add(s.dir.clone().multiply(toward));
 }
 /** Fraction of the full distance at which every sampled point of the wheel is clear of blocks. */
 static double fit(Location eye,Vector toward,boolean panel,boolean tall){
    Vector dir=toward.clone().normalize(),right=dir.clone().crossProduct(new Vector(0,1,0)).normalize(),up=right.clone().crossProduct(dir).normalize();
    List<double[]> pts=new ArrayList<>();
    pts.add(new double[]{0,0});
    double r=RING/2+.12;
    for(int i=0;i<16;i++){double a=i*Math.PI/8;pts.add(new double[]{Math.sin(a)*r,Math.cos(a)*r});}
    pts.add(new double[]{0,-r-.45});pts.add(new double[]{-.9,-r-.45});pts.add(new double[]{.9,-r-.45});pts.add(new double[]{0,r+.35});
    if(tall){pts.add(new double[]{0,-r-.95});pts.add(new double[]{-.8,-r-.95});pts.add(new double[]{.8,-r-.95});}
    if(panel)for(double x:new double[]{r+.6,r+1.2,r+1.8})for(double y:new double[]{-.9,0,.9})pts.add(new double[]{x,y});
    double best=1;World w=eye.getWorld();
    for(double[] pt:pts){
        Vector target=toward.clone().add(right.clone().multiply(pt[0])).add(up.clone().multiply(pt[1])).add(dir.clone().multiply(.4));
        double len=target.length();
        var hit=w.rayTraceBlocks(eye,target.clone().normalize(),len+.2,FluidCollisionMode.NEVER,true);
        if(hit==null)continue;
        double d=hit.getHitPosition().distance(eye.toVector());
        best=Math.min(best,(d-.3)/len);
    }
    return best;
 }
 Location face(State s,Location at){return at.clone().setDirection(s.dir.clone().multiply(-1));}
 static float baseScale(Option o,State s){
    if(o.stack()!=null&&o.stack().getType()==PAPER)return (float)(.5*s.k);
    boolean model=o.style()>=0||o.model()!=null&&(o.model().startsWith("room_icon_")||o.model().startsWith("icon_")||o.model().startsWith("furn_"));
    return (float)((model?.40:.36)*s.k);
 }
 static String label(String name){
    // Long furniture names use two compact lines instead of overlapping neighboring slots.
    if(name.length()<=16)return name;
    int split=name.lastIndexOf(' ',16);
    if(split<4)split=name.indexOf(' ',16);
    return split>0?name.substring(0,split)+"\n"+name.substring(split+1):name;
 }
 ItemDisplay icon(Player p,State s,Location at,String model,Material fallback,float scale){
    if(model!=null&&model.matches("furn_\\d+"))model="room_icon_"+model.substring(5);
    ItemStack it=new ItemStack(fallback==null?PAPER:fallback);
    if(model!=null&&h.dressed.contains(p.getUniqueId())){var m=it.getItemMeta();m.setItemModel(new NamespacedKey("petcraft",model));it.setItemMeta(m);}
    else if(fallback==null)return null;
    ItemDisplay d=h.w.spawn(face(s,at),ItemDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);d.setBillboard(Display.Billboard.FIXED);
    var tr=d.getTransformation();tr.getScale().set(scale);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.3f);
    p.showEntity(h,d);s.parts.add(d);return d;
 }
 /** A tiny copy of an animal, turned a little so you see its shape: used for friends. */
 ItemDisplay mini(Player p,State s,Location at,ItemStack stack){
    if(stack.getType()!=PAPER)return icon(p,s,at,null,stack.getType(),(float)(.38*s.k));
    ItemDisplay d=h.w.spawn(face(s,at),ItemDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setItemStack(stack);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);d.setBillboard(Display.Billboard.FIXED);
    float sc=(float)(.5*s.k);
    var tr=d.getTransformation();tr.getScale().set(sc);tr.getRightRotation().rotationY((float)Math.PI);tr.getLeftRotation().rotationY(.55f);
    tr.getTranslation().set(0,-.3f*sc,0);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.3f);
    p.showEntity(h,d);s.parts.add(d);return d;
 }
 TextDisplay text(Player p,State s,Location at,String msg,float scale){
    TextDisplay d=h.w.spawn(at,TextDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setText(msg);d.setBillboard(Display.Billboard.CENTER);d.setAlignment(TextDisplay.TextAlignment.CENTER);
    d.setBackgroundColor(Color.fromARGB(0,0,0,0));d.setShadowed(false);d.setLineWidth(180);d.setSeeThrough(true);
    var tr=d.getTransformation();tr.getScale().set((float)(scale*s.k));d.setTransformation(tr);d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.3f);
    p.showEntity(h,d);s.parts.add(d);return d;
 }
 /** The wardrobe doll wears your outfit, plus the piece you are looking at. */
 void dress(Player p,State s,int trying){
    if(s.doll==null)return;Hop.Run r=h.users.get(p);
    BigInteger wear=h.worn(p);
    if(trying>=0&&Hop.category[trying]!=5&&!wear.testBit(trying))wear=Hop.toggle(wear,trying);
    s.doll.setItemStack(h.avatarStack(p,r,wear,"stand"));
 }
 int aimed(Player p,State s){
    Location eye=p.getEyeLocation();Vector look=eye.getDirection();
    double along=look.dot(s.dir);if(along<.15)return -2;
    Vector rel=s.center.toVector().subtract(eye.toVector());
    Vector hit=eye.toVector().add(look.multiply(rel.dot(s.dir)/along)).subtract(s.center.toVector());
    double x=hit.dot(s.right)/s.k,y=hit.dot(s.up)/s.k;
    if(Math.hypot(x,y)>RING*.8)return -2;
    if(Math.hypot(x,y)<RING*.26)return -1;
    double a=Math.atan2(x,y);if(a<0)a+=2*Math.PI;
    int n=s.options.size();
    return (int)Math.round(a/(2*Math.PI/n))%n;
 }
 void hover(Player p,State s,int i){
    if(i==s.hover)return;
    s.hover=i;
    for(int j=0;j<s.icons.size();j++){
        ItemDisplay d=s.icons.get(j);
        if(d!=null){
            var tr=d.getTransformation();float base=baseScale(s.options.get(j),s);
            tr.getScale().set(j==i?base*1.10f:base);
            d.setInterpolationDelay(0);d.setInterpolationDuration(3);d.setTransformation(tr);
        }
        TextDisplay label=s.labels.get(j);
        if(label==null)continue;
        label.setText((j==i?"§0§l":"§f")+label(s.options.get(j).label()));
        label.setBackgroundColor(j==i?Color.fromARGB(255,255,220,147):Color.fromARGB(245,20,27,43));
    }
    if(s.focus!=null){
        ItemStack it=new ItemStack(i<0?AIR:PAPER);
        if(i>=0){
            double a=2*Math.PI*i/s.options.size();
            s.focus.teleport(face(s,at(s,Math.sin(a)*RADIUS*s.k,Math.cos(a)*RADIUS*s.k+.07*s.k,.15*s.k)));
            var m=it.getItemMeta();m.setItemModel(new NamespacedKey("petcraft","wheel_focus"));it.setItemMeta(m);
        }
        s.focus.setItemStack(it);
    }
    if(s.doll!=null){
        Option o=i>=0?s.options.get(i):null;
        dress(p,s,o==null?-1:o.style());
        String head=s.heading.contains(" §7•")?s.heading.substring(0,s.heading.indexOf(" §7•")):s.heading;
        if(o==null){s.info.setText(head+"\n§7Look at a piece\n§7to try it on");s.title.setText("");}
        else{
            String[] bits=o.sub().split(" §7• ");
            StringBuilder t=new StringBuilder("§e§l"+o.label());
            for(String b:bits)t.append("\n").append(b.replace(" §f• ","\n§f"));
            if(s.confirm==i)t.append("\n§6§lClick again to buy");
            s.info.setText(t.toString());s.title.setText("");
        }
        return;
    }
    if(i<0)s.title.setText(s.heading+"\n§7"+(s.lumi?"Say hello":s.sub?"look here • back":"look here • close"));
    else{
        Option o=s.options.get(i);
        s.title.setText("§e§l"+o.label()+"\n§f"+o.sub()+"\n§a▶ click");
    }
 }
 void tick(Player p,Hop.Run r){
    State s=r.wheel;if(s==null)return;
    if(!p.isSneaking())s.waitSneakRelease=false;
    if(h.tutorial.holdWheel(p)){
        // the tour is explaining the choices: Shift moves on instead of closing, and the explained choice stays lit
        if(p.isSneaking()&&!s.waitSneakRelease){s.waitSneakRelease=true;h.tutorial.next(p);if(r.wheel!=s)return;}
        s.opened=Math.max(s.opened,h.t-20*60);
    }
    else if((p.isSneaking()&&!s.waitSneakRelease)||h.t-s.opened>20*90||p.getWorld()!=h.w||p.getLocation().distanceSquared(s.hold)>4){close(p);return;}
    hover(p,s,s.forced>=0&&s.forced<s.options.size()?s.forced:aimed(p,s));
    if(s.doll!=null){
        if((h.t-s.opened)%3==0){
        s.spin=(s.spin+6.6f)%360f;
        float yaw=(float)Math.toDegrees(Math.atan2(-s.dir.getX(),s.dir.getZ()))+180+s.spin;
        var tr=s.doll.getTransformation();
        tr.getLeftRotation().rotationY((float)Math.toRadians(-yaw));tr.getRightRotation().rotationY((float)Math.PI);tr.getScale().set((float)(.84*s.k));
        s.doll.setInterpolationDuration(3);s.doll.setInterpolationDelay(0);s.doll.setTransformation(tr);
        }
        // Keep the outfit readable. Preview trail particles only when looking at a trail.
        int look=s.hover>=0?s.options.get(s.hover).style():-1,trail=look>=0&&Hop.category[look]==5?look:-1;
        if(trail>=0&&h.t%5==0)for(int k=0;k<2;k++){
            double a=h.t*.15+k*2.094;
            Location q=s.doll.getLocation().add(s.right.clone().multiply(Math.cos(a)*.42*s.k)).add(s.dir.clone().multiply(Math.sin(a)*.2)).add(0,(.2+.25*Math.sin(h.t*.1+k))*s.k,0);
            p.spawnParticle(Hop.trailFx(trail),q,1,.01,.01,.01,trail==55?1:0);
            p.spawnParticle(Particle.DUST,q,1,0,0,0,0,new Particle.DustOptions(Hop.trailHue(trail),.7f));
        }
    }
 }
 /** Returns true when the click was consumed by the wheel. */
 boolean click(Player p){
    Hop.Run r=h.users.get(p);State s=r.wheel;if(s==null)return false;
    if(h.t-s.opened<3)return true;
    int i=aimed(p,s);
    if(i==-2)return true;
    if(i<0){back(p);return true;}
    Option o=s.options.get(i);
    if(!o.label().startsWith("More")&&h.tutorial.blockClick(p,o.label()))return true;
    if(!o.stay())close(p);
    if(!r.flat)p.playSound(p.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,.5f,1.4f);
    o.go().run();
    return true;
 }
 /** F (swap hands), or a click in the hub: one level up, or close at the top. */
 void back(Player p){
    Hop.Run r=h.users.get(p);State s=r.wheel;if(s==null)return;
    if(s.back!=null){s.back.run();if(!r.flat)p.playSound(p.getLocation(),Sound.UI_BUTTON_CLICK,.4f,1.2f);}
    else if(s.sub)open(p,main(p),"§6§lWhere to?",false);
    else close(p);
 }
 /** Props, mannequins and shopkeepers standing where the wheel opens are hidden from you until it closes,
  *  so nothing ever pokes through the slices or the labels. */
 void declutter(Player p,State s){
    double reach=(RING*s.k)/2+.45;
    Vector eye=p.getEyeLocation().toVector();
    for(Entity e:p.getWorld().getNearbyEntities(s.center.clone().add(s.dir.clone().multiply(2)),reach+3,reach+3,reach+3)){
        if(e==p||e instanceof Player||!p.canSee(e)||p.getPassengers().contains(e))continue;
        Vector at=e.getLocation().toVector().add(new Vector(0,e.getHeight()/2,0));
        Vector rel=at.clone().subtract(s.center.toVector());
        double along=rel.dot(s.dir);
        double side=rel.clone().subtract(s.dir.clone().multiply(along)).length();
        // in the wheel's disc, or between your eyes and the wheel
        // in the wheel's disc or anywhere behind it (signs and labels on walls would show through the text)
        boolean inDisc=along>-.9&&along<4.5&&side<reach+.4+Math.max(0,along)*.35;
        double toEye=at.clone().subtract(eye).dot(s.dir);
        boolean between=toEye>0&&toEye<s.center.toVector().subtract(eye).length()&&side<reach;
        if(!inDisc&&!between)continue;
        p.hideEntity(h,e);s.hidden.add(e);
    }
 }
 void clear(Player p,Hop.Run r){
    if(r.wheel==null)return;
    for(Entity e:r.wheel.hidden)if(e.isValid())p.showEntity(h,e);
    r.wheel.hidden.clear();
    for(Display d:r.wheel.parts)if(d!=null)d.remove();
    r.wheel=null;
 }
 void close(Player p){
    Hop.Run r=h.users.get(p);if(r==null||r.wheel==null)return;
    clear(p,r);if(!r.flat)p.playSound(p.getLocation(),Sound.UI_TOAST_OUT,.5f,1.6f);
 }
}




