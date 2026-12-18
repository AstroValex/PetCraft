package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** Right-click the compass: a radial travel wheel floats in front of you.
 *  Look at a destination to highlight it, click to go. Sneak or look at the centre to close. */
final class Wheel {
 final Hop h;
 Wheel(Hop h){this.h=h;}
 record Option(String label,String sub,String model,Material icon,Runnable go){}
 /** One reward row in the side card: an icon, a name and whether you already have it. */
 record Reward(String model,Material icon,String label,boolean have){}
 static final class State {
    final List<Display> parts=new ArrayList<>();
    final List<ItemDisplay> icons=new ArrayList<>();
    final List<TextDisplay> labels=new ArrayList<>();
    List<Option> options;Location center,hold;Vector dir,right,up;TextDisplay title;ItemDisplay ring,slice;
    int hover=-2,opened;boolean sub;String heading;
 }
 static final double DIST=2.3,RADIUS=.86;static final float RING=2.45f;

 List<Option> main(Player p){
    Hop.Run r=h.users.get(p);
    List<Option> o=new ArrayList<>();
    o.add(new Option("Great Tree","Lobby • shop • daily bunny","furn_117",CHERRY_SAPLING,()->{h.lobby(p);h.travel(p,h.at(0,0,21));}));
    o.add(new Option("My Room","#"+h.commons.number(p)+" • decorate your loft","furn_6",RED_BED,()->h.home(p,p)));
    o.add(new Option("Arcade","Games, races & the Skywheel","furn_79",FIREWORK_ROCKET,()->open(p,arcade(p),"§d§lArcade",true)));
    o.add(new Option("Discoveries",Integer.bitCount(h.stat(p,"found"))+"/7 groves found","icon_51",FILLED_MAP,()->open(p,groves(p),"§a§lThe Island",true)));
    o.add(new Option("Friends",h.group(p).size()+" in party • invitations","icon_40",NAME_TAG,()->h.social(p)));
    o.add(new Option("Canopy Terrace","Balcony above the village","furn_11",AMETHYST_BLOCK,()->h.lookout(p)));
    o.add(new Option("Wardrobe","Outfits • "+h.stat(p,"acorns")+" Acorns","icon_0",LEATHER_CHESTPLATE,()->h.closet.open(p)));
    o.add(new Option("Room keypad","Visit a friend’s number","furn_77",OAK_DOOR,()->h.commons.pad(p,p,"")));
    return o;
 }
 List<Option> arcade(Player p){
    List<Option> o=new ArrayList<>();
    String[] models={"furn_79","furn_115","furn_110"};
    Material[] icons={SLIME_BALL,COOKIE,PACKED_ICE};
    for(int i=0;i<3;i++){int n=i;
        boolean in=h.users.get(p).queued==i;
        o.add(new Option(Arcade.names[i],in?"§cClick to leave the queue":"Join the queue • keep exploring",models[i],icons[i],()->h.arcade.queue(p,n)));
    }
    o.add(new Option("Fairground","Skywheel & stalls","furn_11",FIREWORK_STAR,()->{h.lobby(p);h.travel(p,h.at(84,2,-5));}));
    o.add(new Option("Lantern sprint","Practice race with Ember","furn_49",LANTERN,()->{
        if(!h.festival.free(p)){h.toast(p,"Leave the queue, seat or flight mode first");return;}
        h.festival.begin(p,null);
    }));
    o.add(new Option("Practice","Solo games with animal bots","furn_99",FOX_SPAWN_EGG,()->h.games(p)));
    return o;
 }
 List<Option> groves(Player p){
    List<Option> o=new ArrayList<>();
    String[] models={"furn_58","furn_37","furn_71","furn_72","furn_73","furn_96","furn_75"};
    Material[] icons={OAK_SAPLING,HONEYCOMB,RED_MUSHROOM,AMETHYST_SHARD,SNOWBALL,ENDER_PEARL,LILY_PAD};
    for(int i=0;i<7;i++){
        int n=i;int[] pos=Landscape.sites[i];boolean found=(h.stat(p,"found")&(1<<i))!=0;
        o.add(new Option(Landscape.names[i],found?"§aTravel there":"§eFollow the compass bearing",models[i],icons[i],()->{
            Hop.Run a=h.users.get(p);
            if(found){if(a.home!=null)h.lobby(p);h.exit(p);a.goal=null;a.mode=0;h.bar(p);h.journey(p,h.at(pos[0],0,pos[1]));}
            else{if(a.home!=null)h.lobby(p);a.goal=null;a.mode=n+1;h.toast(p,"Bearing set • "+Landscape.names[n]);}
        }));
    }
    o.add(new Option("Amber Dunes","Prism Vault & sun seals","furn_70",SAND,()->{
        if(!h.festival.free(p)){p.sendMessage("§eReturn to the island first.");return;}
        h.travel(p,h.festival.entrance());p.sendTitle("§6Amber Dunes","Speak to Saffron beneath the pyramid",5,85,10);
    }));
    return o;
 }

 void open(Player p){
    Hop.Run r=h.users.get(p);
    if(r.wheel!=null){close(p);return;}
    open(p,main(p),"§6§lWhere to?",false);
 }
 void open(Player p,List<Option> options,String heading,boolean sub){open(p,options,heading,sub,null,null);}
 void open(Player p,List<Option> options,String heading,boolean sub,String sideTitle,List<Reward> rewards){
    Hop.Run r=h.users.get(p);
    if(r.wheel!=null)clear(p,r);
    State s=new State();s.options=options;s.heading=heading;s.sub=sub;s.opened=h.t;r.wheel=s;
    Location eye=p.getEyeLocation();s.hold=p.getLocation();
    // Stand the wheel upright in front of you, raised so its rim never sinks into the ground
    // (animals have low eyes). Everything is laid out on the plane facing your eyes.
    double yaw=Math.toRadians(eye.getYaw());
    Vector flat=new Vector(-Math.sin(yaw),0,Math.cos(yaw));
    double lift=Math.max(eye.getY(),p.getLocation().getY()+RING/2+.35);
    s.center=new Location(eye.getWorld(),eye.getX(),lift,eye.getZ()).add(flat.clone().multiply(DIST+.3));
    Vector dir=s.center.toVector().subtract(eye.toVector()).normalize();
    s.dir=dir;
    s.right=dir.clone().crossProduct(new Vector(0,1,0)).normalize();
    s.up=s.right.clone().crossProduct(dir).normalize();
    s.ring=icon(p,s,s.center.clone().add(dir.clone().multiply(.08)),"wheel_ring",null,RING,Display.Billboard.CENTER);
    s.slice=icon(p,s,s.center.clone().add(dir.clone().multiply(.05)),"wheel_slice_"+Math.max(3,Math.min(10,options.size()))+"_0",null,RING,Display.Billboard.CENTER);
    if(s.slice!=null)s.slice.setItemStack(new ItemStack(AIR));
    s.title=text(p,s,s.center.clone().add(s.up.clone().multiply(-.08)),"",.27f);
    s.title.setBackgroundColor(Color.fromARGB(0,0,0,0));
    int n=options.size();
    for(int i=0;i<n;i++){
        Option o=options.get(i);
        double a=2*Math.PI*i/n;
        Location at=s.center.clone().add(s.right.clone().multiply(Math.sin(a)*RADIUS)).add(s.up.clone().multiply(Math.cos(a)*RADIUS));
        s.icons.add(icon(p,s,at.clone().add(s.up.clone().multiply(.06)),o.model(),o.icon(),.36f,Display.Billboard.CENTER));
        Location lab=at.clone().add(s.up.clone().multiply(-.24)).subtract(dir.clone().multiply(.02));
        TextDisplay label=text(p,s,lab,"§f"+o.label(),.25f);
        label.setBackgroundColor(Color.fromARGB(170,14,16,30));
        s.labels.add(label);
    }
    if(rewards!=null&&!rewards.isEmpty()){
        // the reward card sits to the right of the wheel
        double cx=RING/2+1.05,top=.22*rewards.size()+.2;
        long have=rewards.stream().filter(Reward::have).count();
        TextDisplay head=text(p,s,s.center.clone().add(s.right.clone().multiply(cx)).add(s.up.clone().multiply(top)),
            "§6§l"+sideTitle+"\n"+(have==rewards.size()?"§a✔ All unlocked":"§7"+have+" / "+rewards.size()+" unlocked"),.32f);
        head.setBackgroundColor(Color.fromARGB(215,14,16,30));
        for(int k=0;k<rewards.size();k++){
            Reward w=rewards.get(k);double y=top-.46-k*.44;
            Location row=s.center.clone().add(s.right.clone().multiply(cx)).add(s.up.clone().multiply(y));
            icon(p,s,row.clone().add(s.right.clone().multiply(-.62)),w.model(),w.icon(),.32f,Display.Billboard.CENTER);
            TextDisplay t=text(p,s,row.clone().add(s.right.clone().multiply(.12)).add(s.up.clone().multiply(-.06)),(w.have()?"§a✔ ":"§8✖ §7")+w.label(),.28f);
            t.setBackgroundColor(Color.fromARGB(w.have()?190:150,w.have()?20:14,w.have()?52:16,w.have()?30:30));
        }
    }
    TextDisplay hint=text(p,s,s.center.clone().add(s.up.clone().multiply(-RING/2-.2)),"§f⇧ §lSneak§r§f to close",.26f);
    hint.setBackgroundColor(Color.fromARGB(220,190,60,70));
    hover(p,s,-1);
    p.playSound(p.getLocation(),Sound.UI_TOAST_IN,.6f,1.6f);
 }
 ItemDisplay icon(Player p,State s,Location at,String model,Material fallback,float scale,Display.Billboard b){
    ItemStack it=new ItemStack(fallback==null?PAPER:fallback);
    if(model!=null&&h.dressed.contains(p.getUniqueId())){var m=it.getItemMeta();m.setItemModel(new NamespacedKey("petcraft",model));it.setItemMeta(m);}
    else if(fallback==null)return null;
    ItemDisplay d=h.w.spawn(at,ItemDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);d.setBillboard(b);
    var tr=d.getTransformation();tr.getScale().set(scale);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.3f);
    p.showEntity(h,d);s.parts.add(d);return d;
 }
 TextDisplay text(Player p,State s,Location at,String msg,float scale){
    TextDisplay d=h.w.spawn(at,TextDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setText(msg);d.setBillboard(Display.Billboard.CENTER);d.setAlignment(TextDisplay.TextAlignment.CENTER);
    d.setBackgroundColor(Color.fromARGB(0,0,0,0));d.setShadowed(false);d.setLineWidth(200);d.setSeeThrough(false);
    var tr=d.getTransformation();tr.getScale().set(scale);d.setTransformation(tr);d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.3f);
    p.showEntity(h,d);s.parts.add(d);return d;
 }
 int aimed(Player p,State s){
    Location eye=p.getEyeLocation();Vector look=eye.getDirection();
    double along=look.dot(s.dir);if(along<.15)return -1;
    Vector rel=s.center.toVector().subtract(eye.toVector());
    Vector hit=eye.toVector().add(look.multiply(rel.dot(s.dir)/along)).subtract(s.center.toVector());
    double x=hit.dot(s.right),y=hit.dot(s.up);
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
        ItemDisplay d=s.icons.get(j);if(d==null)continue;
        var tr=d.getTransformation();tr.getScale().set(j==i?.52f:.36f);
        d.setInterpolationDelay(0);d.setInterpolationDuration(3);d.setTransformation(tr);
        TextDisplay label=s.labels.get(j);
        label.setText((j==i?"§0§l":"§f")+s.options.get(j).label());
        label.setBackgroundColor(j==i?Color.fromARGB(235,255,206,110):Color.fromARGB(170,14,16,30));
    }
    if(s.slice!=null){
        int n=Math.max(3,Math.min(10,s.options.size()));
        ItemStack it=new ItemStack(i<0?AIR:PAPER);
        if(i>=0){var m=it.getItemMeta();m.setItemModel(new NamespacedKey("petcraft","wheel_slice_"+n+"_"+i));it.setItemMeta(m);}
        s.slice.setItemStack(it);
    }
    if(i<0)s.title.setText(s.heading+"\n§7"+(s.sub?"look here • back":"look here • close"));
    else{
        Option o=s.options.get(i);
        s.title.setText("§e§l"+o.label()+"\n§f"+o.sub()+"\n§a▶ click");
        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HAT,.35f,1.8f);
    }
 }
 void tick(Player p,Hop.Run r){
    State s=r.wheel;if(s==null)return;
    if(p.isSneaking()||h.t-s.opened>20*40||p.getWorld()!=h.w||p.getLocation().distanceSquared(s.hold)>4){close(p);return;}
    hover(p,s,aimed(p,s));
 }
 /** Returns true when the click was consumed by the wheel. */
 boolean click(Player p){
    Hop.Run r=h.users.get(p);State s=r.wheel;if(s==null)return false;
    if(h.t-s.opened<3)return true;
    int i=aimed(p,s);
    if(i==-2)return true;
    if(i<0){if(s.sub)open(p,main(p),"§6§lWhere to?",false);else close(p);return true;}
    Option o=s.options.get(i);
    close(p);
    p.playSound(p.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,.5f,1.4f);
    o.go().run();
    return true;
 }
 void clear(Player p,Hop.Run r){
    if(r.wheel==null)return;
    for(Display d:r.wheel.parts)if(d!=null)d.remove();
    r.wheel=null;
 }
 void close(Player p){
    Hop.Run r=h.users.get(p);if(r==null||r.wheel==null)return;
    clear(p,r);p.playSound(p.getLocation(),Sound.UI_TOAST_OUT,.5f,1.6f);
 }
}
