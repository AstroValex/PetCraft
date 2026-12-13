package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import static org.bukkit.Material.*;

final class Plaza implements Listener {
 final Hop h;
 final Map<Entity,Boolean> hosts=new HashMap<>();
 Plaza(Hop h){this.h=h;}
 static final List<String> seasons=List.of("blossom","harvest","frost");
 int season;
 void theme(int n){
    season=n;
    Material leaf=new Material[]{CHERRY_LEAVES,ORANGE_WOOL,PACKED_ICE}[n];
    Material trim=new Material[]{PINK_WOOL,YELLOW_WOOL,LIGHT_BLUE_WOOL}[n];
    Material lamp=new Material[]{PEARLESCENT_FROGLIGHT,OCHRE_FROGLIGHT,SEA_LANTERN}[n];
    for(int sign:new int[]{-1,1}){
        for(int x=5;x<=8;x++){
            h.block(sign*x,4,-4,x%2==0?WHITE_WOOL:trim);
            h.block(sign*x,7,0,leaf);
        }
        for(int x:new int[]{3,8})for(int z:new int[]{-3,3})h.block(sign*x,3,z,lamp);
        for(int u=-2;u<=2;u++)h.block(sign*10+u,9,19,u%2==0?trim:leaf);
        for(int j=-30;j<=30;j++)for(int z=25;z<=29;z++)
            if((j/3)%2!=0)h.block(-64+j,10,sign*z,z==25?trim:j<0?RED_WOOL:BLUE_WOOL);
    }
 }
 void start(){
    theme(Math.max(0,seasons.indexOf(h.getConfig().getString("festival","blossom"))));
    for(int s:new int[]{-1,1}){
        LivingEntity host=s<0?h.actor(h.at(-6,0,0),Fox.class,1.42):h.actor(h.at(6,0,0),Cat.class,1.68);
        hosts.put(host,s<0);h.props.add(host);
        host.setCustomName(s<0?"§6Maple • All styles":"§dMimi • My outfits");host.setCustomNameVisible(true);
        host.setRotation(0,0);
        h.sign(6*s,2,-2,s<0?"§6ACORN MARKET":"§dWARDROBE");
        for(int j=-1;j<=1;j++){
            ArmorStand a=h.actor(h.at(6*s+j,1,-4),ArmorStand.class,.86);a.setBasePlate(false);a.setArms(true);
            a.getEquipment().setHelmet(new org.bukkit.inventory.ItemStack(j==0?GOLDEN_HELMET:j<0?LEATHER_HELMET:DIAMOND_HELMET));
            a.getEquipment().setChestplate(new org.bukkit.inventory.ItemStack(j==0?ELYTRA:LEATHER_CHESTPLATE));
            h.props.add(a);hosts.put(a,s<0);
        }
    }
 }
 void burst(Location l){
    int seed=h.t/9;
    Color[] colors={Color.AQUA,Color.FUCHSIA,Color.YELLOW,Color.LIME,Color.ORANGE,Color.WHITE};
    for(int j=0;j<110;j++){
        double a=j*Math.PI/55,r=seed%3==0?3:seed%3==1?2.5+1.1*Math.cos(5*a):1.1+2.8*Math.abs(Math.sin(3*a));
        Location q=l.clone().add(Math.cos(a)*r,Math.sin(a)*r,Math.sin(2*a)*.65);
        h.w.spawnParticle(Particle.DUST,q,2,.04,.04,.04,0,new Particle.DustOptions(colors[(seed+j/19)%6],2f));
    }
    h.w.spawnParticle(Particle.FIREWORK,l,65,.2,.2,.2,.18);
 }
 static int section(int i){return new int[]{0,1,2,3,0,4}[Hop.category[i]];}
 void close(Hop.Run r){
    for(Entity e:r.studio)e.remove();
    r.studio.clear();r.controls.clear();r.caption=null;
 }
 TextDisplay labelAt(Player p,Hop.Run r,double x,double y,double z,String msg){
    var d=h.w.spawn(h.at(x,126+y,z),TextDisplay.class,a->{a.setVisibleByDefault(false);a.setPersistent(false);});
    d.setText(msg);d.setBillboard(Display.Billboard.CENTER);d.setLineWidth(260);
    d.setBackgroundColor(Color.fromARGB(222,28,22,48));d.setShadowed(true);
    var tr=d.getTransformation();tr.getScale().set(.56f);d.setTransformation(tr);
    r.studio.add(d);p.showEntity(h,d);return d;
 }
 void control(Player p,Hop.Run r,int i,double x,double y,String word){
    labelAt(p,r,x,y,1.74,word);
    Interaction tap=h.w.spawn(h.at(x,126+y-.09,1.74),Interaction.class,a->{
        a.setVisibleByDefault(false);a.setPersistent(false);a.setResponsive(true);
        a.setInteractionWidth(.57f);a.setInteractionHeight(.29f);
    });
    r.controls.put(tap,i);r.studio.add(tap);p.showEntity(h,tap);
 }
 boolean listed(Player p,Hop.Run r,int i){
    return !r.ownedOnly||r.dev>0||(h.stat(p,"owned")&(1<<i))!=0;
 }
 void gallery(Player p,Hop.Run r){
    close(r);r.grid=true;r.tryOn=-1;h.visibility(p,p);
    labelAt(p,r,0,1.84,2.19,r.ownedOnly?"§dMY OUTFITS • click to try":"§6ACORN MARKET • click to try");
    int slot=0;
    for(int i=0;i<Hop.styles.length;i++){
        if(!listed(p,r,i))continue;
        final int n=i;
        double x=1.30-(slot%6)*.52,y=1.53-(slot/6)*.435;slot++;
        String model=h.model(r,i);
        var it=h.item(p,model==null?Hop.icons[i]:PAPER,Hop.styles[i],model);
        ItemDisplay icon=h.w.spawn(h.at(x,126+y,2.24),ItemDisplay.class,d->{
            d.setVisibleByDefault(false);d.setPersistent(false);d.setItemStack(it);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
            var tr=d.getTransformation();tr.getScale().set(.26f);d.setTransformation(tr);
            d.setBrightness(new Display.Brightness(15,15));
        });
        r.studio.add(icon);p.showEntity(h,icon);
        boolean mine=r.dev>0||(h.stat(p,"owned")&(1<<n))!=0;
        var cost=labelAt(p,r,x,y-.22,2.22,mine?"§a✓":Hop.prices[n]>0?"§6"+Hop.prices[n]:"§bQuest");
        var tr=cost.getTransformation();tr.getScale().set(.35f);cost.setTransformation(tr);
        Interaction tap=h.w.spawn(h.at(x,126+y-.21,2.18),Interaction.class,d->{
            d.setPersistent(false);d.setVisibleByDefault(false);d.setResponsive(true);
            d.setInteractionWidth(.39f);d.setInteractionHeight(.41f);
        });
        r.controls.put(tap,30+n);r.studio.add(tap);p.showEntity(h,tap);
    }
    control(p,r,7,.63,.045,r.ownedOnly?"§6Market":"§dOwned");
    control(p,r,8,-.63,.045,"§aDone");
 }
 void openStudio(Player p,Hop.Run r){
    control(p,r,9,-1.34,1.54,"§6All");
    r.caption=labelAt(p,r,0,1.32,2.08,"");
    var tr=r.caption.getTransformation();tr.getScale().set(.76f);r.caption.setTransformation(tr);
    String[] tabs={"Hats","Eyes","Coats","Wings","Trails"};
    for(int i=0;i<5;i++)control(p,r,10+i,1.34,1.38-i*.325,"§e"+tabs[i]);
    control(p,r,1,.67,.64,"§f◀ Prev");control(p,r,2,-.67,.64,"§fNext ▶");
    control(p,r,6,-1.34,1.13,"§bTurn");control(p,r,8,-1.34,.18,"§dDone");
    control(p,r,4,-1.34,.65,"§aSelect");
    preview(p,r);
 }
 boolean click(Player p,Entity entity){
    Hop.Run r=h.users.get(p);
    if(r.mirror){
        Integer id=r.controls.get(entity);
        if(id!=null&&h.t>=r.delay){r.delay=h.t+5;h.style(p,id);}
        return true;
    }
    if(hosts.containsKey(entity)){h.catalogue(p,hosts.get(entity));return true;}
    return false;
 }
 @EventHandler public void tap(PlayerInteractAtEntityEvent event){
    if(event.getHand()==org.bukkit.inventory.EquipmentSlot.HAND&&h.users.containsKey(event.getPlayer())&&
       event.getRightClicked() instanceof Interaction&&click(event.getPlayer(),event.getRightClicked()))event.setCancelled(true);
 }
 void preview(Player p,Hop.Run r){
    r.tryOn=r.selection;h.pet(p,r);label(p,r);
    p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.55f,1.25f);
 }
 void label(Player p,Hop.Run r){
    int n=r.selection;
    boolean owned=r.dev>0||(h.stat(p,"owned")&(1<<n))!=0,on=(h.stat(p,"wear")&(1<<n))!=0;
    String status=owned?(on?"§aWearing • select to remove":"§aSelect to wear"):
        Hop.prices[n]>0?"§6Buy for "+Hop.prices[n]+" • Wallet "+h.stat(p,"acorns"):"§bQuest • "+(n>=13?Wilds.names[n-13]:"Seven regions");
    r.caption.setText("§f§l"+Hop.styles[n]+"\n"+status);
 }
 static int level(int xp){return 1+xp/80;}
 void xp(Player p,int amount){
    int old=h.stat(p,"xp"),xp=old+amount;if(amount>0)h.put(p,"xp",xp);
    if(level(old)!=level(xp)){
        p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.85f,1.2f);
        p.sendMessage("§6Level "+level(xp)+" • Check the furniture collection at home.");
    }
    if(h.users.get(p).dev>0)p.sendExperienceChange(0,h.users.get(p).dev);else p.sendExperienceChange(xp%80/80f,level(xp));
 }
 void silence(Hop.Run r){
    if(r.bubble!=null)r.bubble.remove();r.bubble=null;r.readers=Set.of();
 }
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
 public void chat(AsyncPlayerChatEvent e){
    Player p=e.getPlayer();
    String raw=ChatColor.stripColor(e.getMessage()).replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").strip();
    if(raw.isEmpty())return;
    String text=raw.codePointCount(0,raw.length())>90?raw.substring(0,raw.offsetByCodePoints(0,89))+"…":raw;
    Set<UUID> readers=new HashSet<>();
    for(Player viewer:e.getRecipients())readers.add(viewer.getUniqueId());
    Bukkit.getScheduler().runTask(h,()->{
        Hop.Run r=h.users.get(p);if(r==null||r.mirror||!h.chosen(p))return;
        silence(r);r.readers=readers;r.expiry=h.t+100;
        var d=r.bubble=h.w.spawn(p.getLocation().add(0,1.28,0),TextDisplay.class,a->{a.setVisibleByDefault(false);a.setPersistent(false);});
        d.setText("§0 "+text+" \n§0▼");d.setBackgroundColor(Color.fromARGB(236,255,249,224));
        d.setBillboard(Display.Billboard.CENTER);d.setTeleportDuration(2);d.setLineWidth(155);
        var tr=d.getTransformation();tr.getScale().set(.8f);d.setTransformation(tr);
    });
 }
 static final int[][] songs={
    {0,4,7,4,2,0,-1,2,4,7,9,7,4,2,0,-1},
    {0,2,4,7,9,7,4,-1,2,4,7,4,2,0,-1,-1},
    {3,7,10,7,5,3,0,-1,3,5,7,5,3,0,-1,-1},
    {0,-1,7,10,7,-1,3,5,0,-1,3,7,5,3,0,-1},
    {7,9,7,4,-1,2,4,0,2,4,7,9,7,2,0,-1},
    {5,8,10,8,5,3,-1,0,3,5,8,5,3,-1,0,-1},
    {2,5,9,5,4,2,0,-1,4,7,9,7,5,4,2,-1},
    {0,3,5,7,-1,5,3,0,3,-1,7,10,7,3,0,-1},
    {0,4,7,-1,4,2,4,7,9,-1,7,4,2,4,0,-1}};
 void tick(Player p,Hop.Run r){
    if(h.t%24==0&&!r.mirror&&r.match==null&&p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(0,1,0))<100){
        p.spawnParticle(season==0?Particle.CHERRY_LEAVES:season==1?Particle.WAX_ON:Particle.SNOWFLAKE,h.at(0,5,0),7,2.8,.3,2.8,.016);
    }
    if(r.bubble!=null){
        if(h.t>=r.expiry||r.mirror||!r.bubble.isValid())silence(r);
        else if(h.t%2==0){
            Location l=r.mob.getLocation().add(0,1.24,0);r.bubble.teleport(l);
            for(Player viewer:h.users.keySet()){
                if(viewer==p)continue;
                boolean show=r.readers.contains(viewer.getUniqueId())&&h.canSee(viewer,p)&&viewer.getWorld()==h.w&&viewer.getLocation().distanceSquared(l)<18*18;
                if(show&&!viewer.canSee(r.bubble))viewer.showEntity(h,r.bubble);
                if(!show&&viewer.canSee(r.bubble))viewer.hideEntity(h,r.bubble);
            }
        }
    }
    if(h.t%20==0&&h.chosen(p))xp(p,0);
    if(r.grid&&h.t%15==0)h.toast(p,"Click an item for a full preview • "+h.stat(p,"acorns")+" Acorns");
    else if(r.mirror&&h.chosen(p)&&h.t%15==0)h.toast(p,Hop.styles[r.selection]+" • "+(r.dev>0?"Dev preview":(h.stat(p,"owned")&(1<<r.selection))!=0?"Owned":Hop.prices[r.selection]==0?"Quest reward":Hop.prices[r.selection]+" Acorns")+" • Wallet "+h.stat(p,"acorns"));
    if(r.match!=null||r.mirror||h.t%15!=0)return;
    int beat=h.t/15%32,key=r.area<0?8:r.area;
    if(beat>=16||songs[key][beat]<0)return;
    float pitch=(float)Math.pow(2,(songs[key][beat]-12)/12.);
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HARP,SoundCategory.MUSIC,.19f,pitch);
    if(beat%4==0)p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.MUSIC,.14f,pitch);
 }
}
