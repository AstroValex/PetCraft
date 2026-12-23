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
public class Hop extends JavaPlugin implements Listener {
 World w;
 org.bukkit.util.CachedServerIcon brandIcon;
 @EventHandler public void brand(org.bukkit.event.server.ServerListPingEvent e){
    e.setMotd("§6§lPetCraft §8• §dWondergrove\n§fTiny paws, giant adventures §7✦ §bExplore • Decorate • Play");
    if(brandIcon!=null)e.setServerIcon(brandIcon);
 }
 @EventHandler public void dreamLoaded(org.bukkit.event.world.ChunkLoadEvent e){
    if(e.getWorld()==w){dreamChunk(e.getChunk());land.illuminateChunk(e.getChunk());polishIslandChunk(e.getChunk());}
 }
 /** Give all four cascades open air around the curtain, including worlds generated in earlier releases. */
 void polishIslandChunk(Chunk ch){
    wonders.polishChunk(ch);
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    if(Math.max(Math.abs(x0+8),Math.abs(z0+8))<247||Math.max(Math.abs(x0+8),Math.abs(z0+8))>325)return;
    var tags=ch.getPersistentDataContainer();
    var restore=new NamespacedKey(this,"cascade_restore_v2");
    if(!tags.has(restore,org.bukkit.persistence.PersistentDataType.BYTE)){
        restoreCascade(ch);openCascade(ch);
        tags.set(restore,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
        tags.set(new NamespacedKey(this,"open_cascades_v1"),org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
        return;
    }
    var key=new NamespacedKey(this,"open_cascades_v1");
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    openCascade(ch);
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 /** Put the land around each waterfall back exactly as the generator made it: clears stray
  *  water sheets, cobbled patches and flowing water left over from edits near the cascades. */
 void restoreCascade(Chunk ch){
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    boolean any=false;
    for(int u=0;u<16&&!any;u+=3)for(int v=0;v<16;v+=3)if(cascadeZone(x0+u,z0+v))any=true;
    if(!any)return;
    restoreColumns(ch,Hop::cascadeZone,40,150);
 }
 /** Put columns of a chunk back exactly as the world generator makes them. */
 void restoreColumns(Chunk ch,java.util.function.BiPredicate<Integer,Integer> zone,int y0,int y1){
    if(!(w.getGenerator() instanceof Wilds gen))return;
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    var data=Bukkit.createChunkData(w);
    gen.generateNoise(w,new Random(0),ch.getX(),ch.getZ(),data);
    for(int u=0;u<16;u++)for(int v=0;v<16;v++){
        if(!zone.test(x0+u,z0+v))continue;
        for(int y=y0;y<y1;y++){
            var want=data.getBlockData(u,y,v);var b=ch.getBlock(u,y,v);
            if(!b.getBlockData().equals(want))b.setBlockData(want,false);
        }
    }
 }
 static boolean cascadeZone(int x,int z){return Wilds.radial(x,z)>=236&&Wilds.channel(x,z)<24;}
 void openCascade(Chunk ch){
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    for(int u=0;u<16;u++)for(int v=0;v<16;v++){
        int x=x0+u,z=z0+v;double gap=Wilds.shore(x,z);
        if(gap>=0||gap< -8||Wilds.radial(x,z)<259)continue;
        if(Wilds.falls(x,z)){
            int foot=14+(int)Math.round(Wilds.noise(x,z,10)*3);
            for(int y=foot;y<104;y++){var block=ch.getBlock(u,y,v);if(block.getType()!=WATER)block.setType(WATER,false);}
            var lamp=ch.getBlock(u,foot-1,v);if(lamp.getType()==SEA_LANTERN)lamp.setType(AIR,false);
        }else if(Wilds.channel(x,z)<8.5&&gap>-5){
            int low=60+(int)Math.round(Wilds.noise(x,z,7)*4-gap*2);
            for(int y=low;y<=100;y++){var block=ch.getBlock(u,y,v);if(block.getType()==MOSSY_COBBLESTONE||block.getType()==DARK_PRISMARINE||block.getType()==TUFF||block.getType()==SEA_LANTERN)block.setType(AIR,false);}
        }
    }
 }
 void dreamChunk(org.bukkit.Chunk ch){
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    int index=Math.floorDiv(-x0-14000+96,192);
    if(index<0||index>=24||index%3!=1)return;
    int center=-14000-192*index;
    for(int i=0;i<16;i++)for(int j=0;j<16;j++){
        int x=x0+i-center,z=z0+j;
        if(Math.abs(x)>53||Math.abs(z)>39)continue;
        var f=ch.getBlock(i,99,j);var roof=ch.getBlock(i,109,j);
        if(f.getType()==BIRCH_PLANKS&&Math.abs(x)>5)f.setType(Arenas.dreamFloor(x,z),false);
        if(roof.getType()==WHITE_STAINED_GLASS&&Arenas.rooms[1].blocks[Arenas.cell(x,z)][10]==Arenas.dreamSky(x,z))roof.setType(Arenas.dreamSky(x,z),false);
    }
 }
 int t;
 boolean restarting;
 boolean requestRestart(CommandSender sender,String command){
    String token=System.getProperty("petcraft.restartToken","");
    if(token.isEmpty()||!command.trim().equalsIgnoreCase("restart"))return false;
    if(!(sender instanceof ConsoleCommandSender)&&!(sender instanceof Player p&&p.isOp())){
        sender.sendMessage("§cOnly a server operator can restart PetCraft.");return true;
    }
    if(restarting)return true;
    restarting=true;
    Bukkit.broadcastMessage("§ePetCraft will restart in 5 seconds. Rejoin after the update.");
    Bukkit.getScheduler().runTaskLater(this,()->{
        try{
            saveConfig();
            java.nio.file.Files.writeString(java.nio.file.Path.of(".petcraft-restart"),token);
        }catch(java.io.IOException ex){
            restarting=false;getLogger().severe("Restart failed: "+ex);return;
        }
        Bukkit.shutdown();
    },100);
    return true;
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
 public void restartPlayer(PlayerCommandPreprocessEvent event){
    if(event.getMessage().startsWith("/")&&requestRestart(event.getPlayer(),event.getMessage().substring(1)))event.setCancelled(true);
 }
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
 public void restartConsole(org.bukkit.event.server.ServerCommandEvent event){
    if(requestRestart(event.getSender(),event.getCommand()))event.setCancelled(true);
 }

 final Map<Player,Run> users=new LinkedHashMap<>();
 final List<Entity> props=new ArrayList<>();
 org.bukkit.scoreboard.Team models;
 Landscape land=new Landscape(this);
 Arcade arcade=new Arcade(this);
 final Carnival carnival=new Carnival(this);
 final Themes themes=new Themes(this);
 final Cafe cafe=new Cafe(this);
 final FunPark funpark=new FunPark(this);
 final ArtWalk art=new ArtWalk(this);
 final Bots bots=new Bots(this);
 final Tutorial tutorial=new Tutorial(this);
 Plaza plaza=new Plaza(this);
 RootWatch watch=new RootWatch(this);
 Adventure adventure=new Adventure(this);
 Village village=new Village(this);
 IslandSwings swings=new IslandSwings(this);
 Nest nest=new Nest(this);
 Life life=new Life(this);
 Festival festival=new Festival(this);
 Archive archive=new Archive(this);
 Wheel wheel=new Wheel(this);
 Closet closet=new Closet(this);
 Caves caves=new Caves(this);
 Wonders wonders=new Wonders(this);
 Makeover makeover=new Makeover(this);
 Creator creator=new Creator(this);
 class Run {
    int pickerTicket,spinStart=-1;
    Archive.Hunt hunt;
    int rotation,collection,cursor,still,spin=-99,emote;String emoteText=""; Nest.Change undo; TextDisplay needs; Interaction lumi; ItemDisplay spirit; int face=-1,puff; UUID dressingHome;
    int festival=-1,steps,jumpAt,lastKey;
    boolean personal,confirmBuy;int song,shopPage,dev,tab,recharge=80;java.math.BigInteger testWear;String kind="RABBIT";int testColor=-1,preview=-1,angle,ready,hop=-20,mode,queued=-1,edit,page,delay;
    Rig sample=new Rig();Rig drape=new Rig();Vector runDirection=new Vector();Location returnTo;int selection,quote=-1,quoteUntil;
    TextDisplay bubble;int expiry;Set<UUID> readers=Set.of();
    final Map<Entity,Integer> controls=new HashMap<>();
    final List<Entity> studio=new ArrayList<>();
    TextDisplay caption,action;boolean walking,clipped;boolean mirror,flat,resting;int ride=-1,boarded,tryOn=-1;int trail=-1;
    Location last,anchor,seatPose;
    LivingEntity mob; Rig decor=new Rig();int side,seatIndex;
    ItemDisplay avatar;
    final Map<String,ItemStack> frames=new HashMap<>();
    String frame; int stride; double seatHeight;
    int seatSource=-1,furnitureSeat,seatKind,seatStart;
    boolean surveying;float oldSpeed;boolean allowed,airborne;boolean grid,ownedOnly;Material hand; Inventory panel;
    UUID home,invite,partyInvite,leader;
    int inviteUntil,partyUntil;
    Set<UUID> builders=new HashSet<>();
    Map<Integer,Runnable> buttons=new HashMap<>();
    Arcade.Match match;
    Rabbit kit;int race,gaze;ArmorStand seat;FishHook hook;int[] goal;int area=-1,trip;
    Wheel.State wheel;Closet.State closet;boolean creator;int trap,bounce,guideUntil;Location guide;Adventure.Relic relic;org.bukkit.boss.BossBar quest;
 }
 String k(Player p){return "heartwoodPlayers."+p.getUniqueId()+".";}
 int stat(Player p,String name){return getConfig().getInt(k(p)+name);}
 long owned(Player p){return getConfig().getLong(k(p)+"owned");}
 java.math.BigInteger worn(Player p){
    Run r=users.get(p);
    if(r!=null&&r.dev>0)return r.testWear;
    String key=k(p)+"outfit38";
    return getConfig().contains(key)?new java.math.BigInteger(getConfig().getString(key,"0"),16):java.math.BigInteger.valueOf(getConfig().getLong(k(p)+"wear"));
 }
 boolean hasStyle(Player p,int i){
    if(i<60)return (owned(p)&(1L<<i))!=0;
    if(i==80)return stat(p,"briar")==1;
    if(i>=76&&i<80)return stat(p,"lights")>=i-75;
    return stat(p,"fashion."+i)==1;
 }
 void put(Player p,String name,Object value){getConfig().set(k(p)+name,value);dirty=true;}
 boolean chosen(Player p){return getConfig().contains(k(p)+"species");}
 int tone(Player p,Run r){return r.preview>=0?r.preview:r.dev>0&&r.testColor>=0?r.testColor:stat(p,"color");}
 boolean dirty;
 void removePet(Run r){
    if(r.avatar!=null){r.avatar.remove();r.avatar=null;}
    r.frames.clear();r.frame=null;r.seatHeight=0;
    if(r.mob==null)return;
    if(models!=null)models.removeEntry(r.mob.getUniqueId().toString());
    r.mob.remove();r.mob=null;
 }
 Location at(double x,double y,double z){return new Location(w,x+.5,100+y,z+.5);}
 void block(int x,int y,int z,Material m){w.getBlockAt(x,100+y,z).setType(m,false);}
 void box(int a,int b,int c,int d,int e,int f,Material m){
    for(int x=a;x<=d;x++)for(int z=c;z<=f;z++)for(int y=b;y<=e;y++)block(x,y,z,m);
 }
 void disc(int x,int y,int z,int r,Material m){
    for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++)if(i*i+j*j<=r*r+1)block(x+i,y,z+j,m);
 }
 void sign(int x,int y,int z,String text){
    TextDisplay d=w.spawn(at(x,y,z),TextDisplay.class);
    d.setViewRange(.32f);d.setText(text);d.setBillboard(Display.Billboard.CENTER);d.setPersistent(false);props.add(d);
 }
 /** A human NPC wearing one of PetCraft's own skins (resource pack texture entity/starfall/<skin>). */
 /** A named animal helper that stands still and never wanders. */
 <T extends LivingEntity> T npc(Location l,Class<T> type,double scale,String name){
    T a=actor(l,type,scale);a.setCustomName(name);a.setCustomNameVisible(true);
    if(a instanceof Ageable g){g.setAdult();g.setAgeLock(true);}
    return a;
 }
 Mannequin human(Location l,String skin,String name){
    Mannequin g=actor(l,Mannequin.class,1.0);
    try{
        var prof=io.papermc.paper.datacomponent.item.ResolvableProfile.resolvableProfile().name(skin)
            .skinPatch(b->b.body(net.kyori.adventure.key.Key.key("petcraft","entity/starfall/"+skin))).build();
        g.setProfile(prof);
    }catch(Throwable ignored){}
    g.setImmovable(true);g.setDescription(net.kyori.adventure.text.Component.empty());
    g.setCustomName(name);g.setCustomNameVisible(true);return g;
 }
 <T extends LivingEntity> T actor(Location l,Class<T> type,double scale){
    T a=w.spawn(l,type);a.setAI(false);a.setSilent(true);a.setGravity(false);a.setInvulnerable(true);
    a.setCollidable(false);a.setPersistent(false);a.setRemoveWhenFarAway(false);
    a.getAttribute(Attribute.SCALE).setBaseValue(scale);return a;
 }
 void tree(int x,int z){
    for(int i=-2;i<=2;i++)disc(x,8+i,z,5-Math.abs(i),i==2?FLOWERING_AZALEA_LEAVES:CHERRY_LEAVES);
    box(x-1,0,z-1,x+1,7,z+1,SPRUCE_LOG);block(x,5,z-2,SHROOMLIGHT);
 }
 class Rig {
    final List<Display> parts=new ArrayList<>();
    Player only;
    Location last;
    boolean walking,privateRig,legacyMat,rocking;
    final Map<Integer,Rig> cells=new HashMap<>();
    int swim=-1;float shift,bob;
    Material tile; int turn,stage=-1; double elevation;
    void add(Location l,Material m,double x,double y,double z,double width,double height,double length){
        BlockDisplay d=l.getWorld().spawn(l,BlockDisplay.class,e->e.setVisibleByDefault(only==null&&!privateRig));
        if(only!=null)only.showEntity(Hop.this,d);
        d.setPersistent(false);d.setTeleportDuration(2);d.setBlock(m.createBlockData());
        var tr=d.getTransformation();
        tr.getTranslation().set((float)(x-width/2),(float)y,(float)(z-length/2));
        tr.getScale().set((float)width,(float)height,(float)length);d.setTransformation(tr);
        d.setViewRange(.7f);parts.add(d);
    }
    /** One textured furniture model from the pack (petcraft:furn_*). Model floor sits on l. */
    ItemDisplay item(Location l,String model,String state,double scale,double lift){
        ItemDisplay d=l.getWorld().spawn(l,ItemDisplay.class,e->e.setVisibleByDefault(false));
        d.setPersistent(false);d.setTeleportDuration(2);
        ItemStack it=new ItemStack(PAPER);var meta=it.getItemMeta();
        meta.setItemModel(new NamespacedKey("petcraft",model));
        var data=meta.getCustomModelDataComponent();data.setStrings(List.of(state));meta.setCustomModelDataComponent(data);
        it.setItemMeta(meta);d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        var tr=d.getTransformation();
        tr.getTranslation().set(0f,(float)(.5*scale+lift),0f);tr.getScale().set((float)scale);
        tr.getRightRotation().rotationY((float)Math.PI);d.setTransformation(tr);
        d.setViewRange(.9f);parts.add(d);
        if(!privateRig||only!=null)trackPackModel(d,only);
        return d;
    }
    void clear(){swim=-1;shift=bob=0;rocking=false;for(var cell:cells.values())cell.clear();cells.clear();for(var d:parts){packModels.remove(d);d.remove();}parts.clear();last=null;}
    void follow(Location l,boolean ground,int tick){
        l=l.clone();l.setPitch(0);
        boolean moving=last!=null&&last.distanceSquared(l)>.0001;
        if(last!=null&&!moving&&!walking&&Math.abs(last.getYaw()-l.getYaw())<1)return;
        walking=moving;last=l.clone();
        for(Display d:parts)d.teleport(l);
    }
 }
 // Center on the feet. Looking down or sneaking must never drag the model backward.
 Location body(Player p){
    Location root=p.getLocation();
    root.setPitch(0);
    Run r=users.get(p);
    if(r.mirror){
        if(!chosen(p)&&r.spinStart>=0){
            int elapsed=t-r.spinStart;
            r.angle=Math.min(360,Math.max(0,elapsed-18)*3)%360;
            if(elapsed>=138)r.spinStart=-1;
        }
        if((chosen(p)||r.creator)&&r.anchor!=null){root=r.anchor.clone();root.setPitch(0);root.add(0,-.50,0);}
        root.add(root.getDirection().multiply(1.95)).add(0,.53,0);root.setYaw(root.getYaw()+180+r.angle);
        if(r.grid)root.add(-.04,.03,0);
        return root;
    }
    if(r.ride>=0)return village.rider(r).subtract(0,.39,0);
    if(r.seat!=null&&r.seat.isValid()){
        Location rootSeat=r.seatPose.clone();
        if(r.seatKind==Nest.ROCK){
            float a=Nest.rockAngle(t-r.seatStart);
            double delta=.58*Math.sin(a);
            rootSeat.add(rootSeat.getDirection().multiply(delta)).add(0,.58*(Math.cos(a)-1),0);
        }
        return rootSeat;
    }
    return root;
 }
 // Apartment residents see the village and only their own host's guests.
 boolean renderAvatar(Player viewer,Player owner){
    return canSee(viewer,owner)&&(viewer!=owner||users.get(owner).mirror||!users.get(owner).clipped);
 }
 boolean canSee(Player viewer,Player owner){
    Run subject=users.get(owner),watcher=users.get(viewer);
    if(subject==null||watcher==null)return false;
    if(viewer==owner)return true;
    if(subject.mirror)return false;
    return !subject.flat||watcher.flat&&subject.home!=null&&subject.home.equals(watcher.home);
 }
 void visibility(Player viewer,Player owner){
    Run r=users.get(owner);if(r==null)return;
    boolean show=renderAvatar(viewer,owner);
    if(viewer!=owner){
        if(show)viewer.showEntity(this,owner);else viewer.hideEntity(this,owner);
    }
    boolean packed=dressed.contains(viewer.getUniqueId());
    if(r.mob!=null){
        if(show&&!packed)viewer.showEntity(this,r.mob);else viewer.hideEntity(this,r.mob);
    }
    if(r.avatar!=null){
        if(show&&packed)viewer.showEntity(this,r.avatar);else viewer.hideEntity(this,r.avatar);
    }
 }
 void refresh(Player owner){
    for(Player a:users.keySet()){
        visibility(a,owner);
        if(a!=owner)visibility(owner,a);
    }
 }
 ItemStack avatarStack(Player p,Run r,java.math.BigInteger wear,String pose){
    int i=Math.max(0,Math.min(tone(p,r),colorsFor(r.kind).length-1));
    String[] slots={String.valueOf(i),pose,"","","","",""};
    for(int n=0;n<styles.length;n++)if(wear.testBit(n)&&category[n]!=5)slots[2+category[n]]=String.valueOf(n);
    ItemStack stack=new ItemStack(PAPER);
    var meta=stack.getItemMeta();
    meta.setItemModel(new NamespacedKey("petcraft","pal_"+r.kind.toLowerCase(Locale.ROOT)));
    var data=meta.getCustomModelDataComponent();data.setStrings(List.copyOf(Arrays.asList(slots)));meta.setCustomModelDataComponent(data);
    stack.setItemMeta(meta);return stack;
 }
 void pet(Player p,Run r){
    removePet(r);
    Location l=body(p);
    r.resting=r.seat!=null;
    var wear=chosen(p)?worn(p):java.math.BigInteger.ZERO;
    if(r.mirror&&r.tryOn>=0&&!wear.testBit(r.tryOn))wear=toggle(wear,r.tryOn);
    int i=Math.max(0,Math.min(tone(p,r),colorsFor(r.kind).length-1));
    String[] slots={String.valueOf(i),"stand","","","","",""};
    r.trail=-1;
    for(int n=0;n<styles.length;n++)if(wear.testBit(n)){
        if(category[n]==5)r.trail=n;
        else slots[2+category[n]]=String.valueOf(n);
    }
    for(String pose:List.of("stand","stepL","stepR","runL","runR","jump","sit","idle","blink","sleep")){
        slots[1]=pose;
        ItemStack stack=new ItemStack(PAPER);
        var meta=stack.getItemMeta();
        meta.setItemModel(new NamespacedKey("petcraft","pal_"+r.kind.toLowerCase(Locale.ROOT)));
        var data=meta.getCustomModelDataComponent();
        data.setStrings(List.copyOf(Arrays.asList(slots)));
        meta.setCustomModelDataComponent(data);
        stack.setItemMeta(meta);
        r.frames.put(pose,stack);
    }
    Location start=l.clone();start.setYaw(0);start.setPitch(0);
    r.avatar=w.spawn(start,ItemDisplay.class,d->{
        d.setVisibleByDefault(false);d.setPersistent(false);d.setGravity(false);
        d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        d.setTeleportDuration(1);d.setInterpolationDuration(1);
        d.setItemStack(r.frames.get("stand"));d.setViewRange(1.15f);
    });
    if(users.keySet().stream().anyMatch(v->!dressed.contains(v.getUniqueId())))plainAnimal(p,r,l,i);
    animate(p,r,l);
    refresh(p);
 }
 // Only clients without the pack need a vanilla fallback.
 void plainAnimal(Player p,Run r,Location l,int i){
    LivingEntity m=w.spawn(l,EntityType.valueOf(r.kind).getEntityClass().asSubclass(LivingEntity.class),e->e.setVisibleByDefault(false));r.mob=m;
    models.addEntry(m.getUniqueId().toString());
    m.setAI(false);m.setGravity(false);m.setSilent(true);m.setInvulnerable(true);m.setCollidable(false);
    m.setPersistent(false);m.setRemoveWhenFarAway(false);m.setCanPickupItems(false);
    double scale=switch(r.kind){
        case "FROG"->.97;case "RABBIT"->.76;case "CHICKEN"->.73;case "CAT"->.74;default->.61;
    };
    m.getAttribute(Attribute.SCALE).setBaseValue(scale*zoom(p,r));
    face(m,l.getYaw());
    if(m instanceof Ageable adult)adult.setAdult();
    if(m instanceof Frog f)f.setVariant(new Frog.Variant[]{Frog.Variant.TEMPERATE,Frog.Variant.WARM,Frog.Variant.COLD}[i]);
    if(m instanceof Rabbit b)b.setRabbitType(new Rabbit.Type[]{Rabbit.Type.BROWN,Rabbit.Type.WHITE,Rabbit.Type.BLACK,Rabbit.Type.GOLD,Rabbit.Type.SALT_AND_PEPPER}[i]);
    if(m instanceof Fox f)f.setFoxType(i==0?Fox.Type.RED:Fox.Type.SNOW);
    if(m instanceof Wolf a)a.setVariant(new Wolf.Variant[]{Wolf.Variant.PALE,Wolf.Variant.SNOWY,Wolf.Variant.BLACK,Wolf.Variant.RUSTY,Wolf.Variant.ASHEN}[i]);
    if(m instanceof Cat c)c.setCatType(new Cat.Type[]{Cat.Type.TABBY,Cat.Type.RED,Cat.Type.SIAMESE,Cat.Type.CALICO,Cat.Type.WHITE,Cat.Type.ALL_BLACK}[i]);
    if(r.resting&&m instanceof Sittable s)s.setSitting(true);
 }
 // Retain passengers when transporting skywheel riders.
 java.lang.reflect.Method carry;
 Object flags;
 void initCarry(){
    try{
        Class<?> flag=Class.forName("io.papermc.paper.entity.TeleportFlag");
        Object keep=Class.forName(flag.getName()+"$EntityState").getField("RETAIN_PASSENGERS").get(null);
        flags=java.lang.reflect.Array.newInstance(flag,1);
        java.lang.reflect.Array.set(flags,0,keep);
        carry=Entity.class.getMethod("teleport",Location.class,flags.getClass());
    }catch(ReflectiveOperationException ignored){carry=null;}
 }
 double zoom(Player p,Run r){return r.mirror?(chosen(p)?(r.grid?.80:1.08):(r.creator?1.25:1.55)):(r.kind.equals("RABBIT")?.86:1);}
 // Paper exposes body yaw separately from look direction. The compile API is Spigot.
 java.lang.reflect.Method torso;
 void face(LivingEntity mob,float yaw){
    mob.setRotation(yaw,0);
    if(torso!=null)try{torso.invoke(mob,yaw);}
    catch(ReflectiveOperationException failed){torso=null;getLogger().warning("Using standard mob rotation");}
 }
 void detach(Run r){
    if(r.avatar!=null&&r.avatar.isInsideVehicle())r.avatar.leaveVehicle();
    r.seatHeight=0;
 }
 void animate(Player p,Run r,Location pose){
    ItemDisplay d=r.avatar;
    boolean free=r.mirror||r.seat!=null||r.ride>=0;
    if(free&&d.isInsideVehicle())detach(r);
    if(!free&&!d.isInsideVehicle()){
        r.seatHeight=0;
        p.addPassenger(d);
    }
    if(!d.isInsideVehicle()){
        Location root=pose.clone();root.setPitch(0);root.setYaw(0);
        d.teleport(root);
    }
    // A rider inherits client movement. Only the local transform rotates.
    // Measure the server's actual seat height once it positions the passenger.
    double lift=0;
    if(d.isInsideVehicle()){
        // Never feed a previous tick's vertical movement back into the model.
        if(r.seatHeight==0&&p.isOnGround()&&!p.isSneaking()){
            double measured=d.getLocation().getY()-p.getLocation().getY();
            if(Math.abs(measured-p.getHeight())<.14)r.seatHeight=measured;
        }
        lift=r.seatHeight==0||p.isSneaking()||p.isSwimming()||p.isGliding()
            ?p.getHeight():r.seatHeight;
    }
    boolean running=p.isSprinting();
    boolean hopper=r.kind.equals("RABBIT")||r.kind.equals("FROG");
    String next="stand";
    float bob=0f,squash=1f;
    if(r.resting||r.ride>=0){
        next="sit";squash=hopper?.88f:1f;
        if(r.seatKind==Nest.SLEEP){next="sleep";squash=.76f+(float)(.025*Math.sin(t*.10));}
        else if(r.seatKind==Nest.PIANO)squash=.96f+(float)(.045*Math.sin(t*.52));
    }
    else if(!r.mirror){
        if(p.isSneaking()){next="sit";squash=hopper?.78f:.89f;}
        else if(!p.isOnGround()){next="jump";squash=hopper?1.04f:1f;}
        else if(r.walking){
            if(hopper){
                int period=running?8:12;
                float phase=(r.stride++%period)/(float)period;
                float arc=(float)Math.sin(Math.PI*phase);
                bob=arc*(r.kind.equals("RABBIT")?(running?.19f:.13f):(running?.14f:.10f));
                squash=.86f+.18f*arc;
                next=phase<.17f||phase>.83f?"sit":"jump";
            }else next=(running?"run":"step")+((r.stride++/(running?2:3))%2==0?"L":"R");
        }else{
            r.stride=0;
            if(hopper)squash=.96f+(float)Math.sin(t*.13)*.018f;
        }
    }
    if(next.equals("stand")&&!r.resting&&r.ride<0){
        // Idle life: slow breathing (head dips, tail lifts) and a blink every few seconds.
        int beat=t+(p.getEntityId()*37);
        if(Math.floorMod(beat,97)<3||Math.floorMod(beat,311)<3)next="blink";
        else if(Math.floorMod(beat,36)>=18)next="idle";
    }
    if(!next.equals(r.frame)){d.setItemStack(r.frames.get(next));r.frame=next;}
    var tr=d.getTransformation();
    float size=(float)zoom(p,r);
    float yaw=(float)Math.toRadians(-pose.getYaw());
    var rotation=new org.joml.Quaternionf().rotationY(yaw);
    if(r.seatKind==Nest.ROCK)rotation.rotateX(Nest.rockAngle(t-r.seatStart));
    if(r.seatKind==Nest.SLEEP){
        // Soft curled side-rest; frogs/chickens stay low rather than tipping over.
        boolean low=r.kind.equals("FROG")||r.kind.equals("CHICKEN");
        float tilt=low?.16f:1.22f;
        rotation.rotateZ(tilt);size*=low?.86f:.73f;
        bob+=low?.06f:.20f;
    }
    if(QuaternionCompat.dot(rotation,tr.getLeftRotation())<0)QuaternionCompat.scale(rotation,-1f);
    float height=-(float)lift+bob;
    boolean flip=flipped()&&!r.mirror&&r.seatKind!=Nest.SLEEP;
    if(flip)height+=(float)(size*.82);
    // Sit the model a little behind the camera so first person looks over your own snout, not into the back of your head.
    float back=d.isInsideVehicle()&&!r.mirror?(float)(size*faceDepth(r.kind)):0f;
    float ox=(float)(Math.sin(Math.toRadians(pose.getYaw()))*back),oz=(float)(-Math.cos(Math.toRadians(pose.getYaw()))*back);
    float sy=size*squash,sx=size*(1f+(1f-squash)*.18f);
    if(Math.abs(tr.getTranslation().y-height)>.0001||Math.abs(tr.getTranslation().x-ox)>.002||Math.abs(tr.getTranslation().z-oz)>.002||Math.abs(tr.getScale().x-sx)>.0001||
       Math.abs(tr.getScale().y-sy)>.0001||Math.abs(tr.getScale().z-sx)>.0001||
       QuaternionCompat.dot(tr.getLeftRotation(),rotation)<.9999999f||tr.getRightRotation().w==1f){
        tr.getTranslation().set(ox,height,oz);
        tr.getLeftRotation().set(rotation);
        if(flip)tr.getLeftRotation().rotateZ((float)Math.PI);
        tr.getRightRotation().rotationY((float)Math.PI);
        tr.getScale().set(sx,sy,sx);
        d.setInterpolationDelay(0);d.setTransformation(tr);
    }
    if(r.mob!=null){r.mob.teleport(pose);face(r.mob,pose.getYaw());
        if(r.mob instanceof Sittable sit)sit.setSitting(r.seat!=null);
        if(r.mob instanceof Cat cat)cat.setLyingDown(r.seatKind==Nest.SLEEP);
        if(r.mob instanceof Fox fox)fox.setSleeping(r.seatKind==Nest.SLEEP);
    }
 }
 static double faceDepth(String kind){
    return switch(kind){case "RABBIT"->.27;case "FOX","WOLF"->.30;case "FROG"->.24;case "CHICKEN"->.20;default->.29;};
 }
 long flipUntil;
 boolean flipped(){return flipUntil>System.currentTimeMillis();}
 static final String PACK="efe302f3ef1eea3cd6f7209b861e358aff8f4b99";
 static final UUID PACK_ID=UUID.nameUUIDFromBytes(PACK.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
 final Set<UUID> dressed=new HashSet<>();
 // Custom models are invisible to clients until the pack resolves successfully.
 // A null owner means public scenery; private loft pieces stay viewer-specific.
 final Map<ItemDisplay,UUID> packModels=new HashMap<>();
 void trackPackModel(ItemDisplay d,Player owner){
    d.setVisibleByDefault(false);
    packModels.put(d,owner==null?null:owner.getUniqueId());
    for(Player viewer:users.keySet())packVisibility(viewer,d,packModels.get(d));
 }
 void packVisibility(Player viewer,ItemDisplay d,UUID owner){
    if(!d.isValid())return;
    if(dressed.contains(viewer.getUniqueId())&&(owner==null||owner.equals(viewer.getUniqueId())))viewer.showEntity(this,d);
    else viewer.hideEntity(this,d);
 }
 void packVisibility(Player p){
    for(var e:packModels.entrySet())packVisibility(p,e.getKey(),e.getValue());
 }
 void welcomePack(Player p){
    if((Boolean.getBoolean("petcraft.manualPack")||getConfig().getBoolean("manual-pack",false))){
        p.sendMessage("§eEnable Grove-26-402.zip in Resource Packs, then use /pet pack.");return;
    }
    if(!PACK.matches("[a-f0-9]{40}")){
        getLogger().severe("Invalid resource pack SHA-1. The release must be rebuilt.");
        p.sendMessage("§cPetCraft artwork is temporarily unavailable. Please update the server.");
        applyPack(p,false);return;
    }
    try{
        p.setResourcePack(PACK_ID,System.getProperty("petcraft.packUrl","http://127.0.0.1:25568/Grove-26-402.zip"),HexFormat.of().parseHex(PACK),"PetCraft • animal accessories and controls",false);
    }catch(IllegalArgumentException ex){
        getLogger().warning("Resource pack request failed for "+p.getName()+": "+ex.getMessage());
        applyPack(p,false);
    }
 }
 @EventHandler public void status(PlayerResourcePackStatusEvent e){
    if(!PACK_ID.equals(e.getID()))return;
    if(e.getStatus().name().equals("ACCEPTED")||e.getStatus().name().equals("DOWNLOADED"))return;
    Player p=e.getPlayer();
    boolean ok=e.getStatus()==PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED;
    getLogger().info("PetCraft resource pack: "+p.getName()+" • "+e.getStatus());
    applyPack(p,ok);
 }
 void applyPack(Player p,boolean ok){
    if(!users.containsKey(p))return;
    if(!chosen(p))schedulePicker(p,users.get(p),10);
    if(ok)dressed.add(p.getUniqueId());else dressed.remove(p.getUniqueId());
    packVisibility(p);

    Run current=users.get(p);
    life.remove(current);
    if(current.flat)nest.drape(p);
    if(current!=null){
        bar(p);
        if(ok)pet(p,current);
        else p.sendMessage("§ePetCraft artwork is hidden until the pack loads. Use /pet pack to retry.");
    }
    for(ItemDisplay d:caps)if(d!=null&&d.isValid()){if(ok)p.showEntity(this,d);else p.hideEntity(this,d);}
    for(var entry:users.entrySet()){
        Run r=entry.getValue();
        if(r.avatar==null)continue;
        if(!ok&&r.mob==null)pet(entry.getKey(),r);
        if(dressed.size()==users.size()&&r.mob!=null){
            models.removeEntry(r.mob.getUniqueId().toString());r.mob.remove();r.mob=null;
        }
    }
    if(current!=null)refresh(p);
 }
 /** Wardrobe pieces by name, one per category, for dressing up helper animals. */
 static int[] look(String... names){
    int[] wear=new int[5];Arrays.fill(wear,-1);
    for(String n:names){int i=Arrays.asList(styles).indexOf(n);if(i>=0&&category[i]<5)wear[category[i]]=i;}
    return wear;
 }
 static String[] colorsFor(String kind){
    return switch(kind){
      case "FROG" -> new String[]{"Orange","Cream","Green"};
      case "RABBIT" -> new String[]{"Brown","White","Black","Gold","Soft gray"};
      case "FOX" -> new String[]{"Red","Snow"};
      case "WOLF" -> new String[]{"Pale","Snowy","Black","Rusty","Ashen"};
      case "CAT" -> new String[]{"Tabby","Red","Siamese","Calico","White","All black"};
      case "CHICKEN" -> new String[]{"White","Brown","Black","Buff","Speckled"};
      default -> new String[]{"Pink","Spotted","Berkshire","Ginger","Cream"};
    };
 }
 static Material swatch(String label){
    return switch(label){
       case "Red","Orange","Rusty"->ORANGE_DYE;
       case "Black","All black"->BLACK_DYE;
       case "White","Snowy","Snow"->WHITE_DYE;
       case "Green"->LIME_DYE;
       case "Pink","Spotted"->PINK_DYE;
       case "Gold","Calico","Buff"->YELLOW_DYE;
       case "Ginger"->ORANGE_DYE;
       case "Berkshire"->BLACK_DYE;
       case "Cream","Speckled"->WHITE_DYE;
       case "Brown","Tabby"->BROWN_DYE;
       case "Siamese","Ashen"->GRAY_DYE;
       default->LIGHT_GRAY_DYE;
    };
 }
 static final String[] pets={"RABBIT","CAT","FOX","WOLF","FROG","PIG","CHICKEN"};
 static final String[] abilities={"Double jump","Pounce","Blink","Lone wolf sprint","High leap","Charge","Flutter"};
 static final String[] styles={"Starlight hat","Moon shades","Berry jacket","Firefly wings","Daisy","Emerald crown","Toadstool cap","Sun halo","Rose lenses","Winter coat","Orchid wings","Petal trail","Soul trail","Tiny sprout","Bumble wings","Spore trail","Geode crown","Glacier wings","Stardust trail","Lotus bonnet","Starweaver robes","Greenwood ranger","Harbor sailor","Feathered cap","Sundae crown","Sailor cap","Forest antlers","Astral tiara","Pumpkin grin","Mint whiskers","Owl mask","Night guard","Rescue vest","Trail pack","Comet cape","Night armor","Ember wings","Jade wings","Dusk wings","Aurora wings","Heart pin","Sky bow","Sprout pin","Star brooch","Honey sparks","Sea mist","Moon dust","Northern lights","Acorn clasp","Honeybee suit","Mushroom pin","Captain’s compass","Polar parka","Pixel glints","Lotus gown","Melody trail","Halo mist","Rootkeeper mantle","Runes of Ink","Mirage trail","Vinyl DJ","Strawberry","Bamboo hat","Cloud nine","Sunflower","Sugar chef","Peacock","Rosebud","Shooting star","Blue flame","Piano key","Lucky fish","Phoenix wings","Petal fan","Kite sails","Stingray","Lumi heart","Lumi crown","Moon moth","Wish lantern","Briar crown","Pompom beanie","Party hat","Pirate tricorn","Viking helm","Cowboy hat","Top hat","Detective cap","Bunny band","Witch hat","Flower crown","Heart glasses","Star glasses","Scholar specs","Monocle","Ski goggles","Heart cheeks","Cozy hoodie","Hero cape","Knight armor","Raincoat","Plaid flannel","Tuxedo","Explorer backpack","Rocket jetpack","Angel wings","Dragon wings","Party balloon","Bell collar","Champion medal","Polka bowtie"};
 static final int[] prices={65,40,75,0,0,95,55,85,60,80,120,45,75,0,0,0,0,0,0,0,110,90,70,45,45,85,145,240,45,85,145,240,45,85,145,240,45,85,145,240,45,85,145,240,45,85,145,240,0,0,0,0,0,0,0,0,0,0,0,0,40,75,110,145,40,75,110,145,40,75,110,145,40,75,110,145,0,0,0,0,0,60,75,110,140,95,120,85,70,130,90,55,60,70,95,85,65,90,130,180,85,95,150,110,200,220,240,60,40,120,50};
 static final Material[] icons={AMETHYST_SHARD,SPYGLASS,LEATHER_CHESTPLATE,ELYTRA,OXEYE_DAISY,GOLDEN_HELMET,RED_MUSHROOM,SUNFLOWER,PINK_DYE,LEATHER_CHESTPLATE,ELYTRA,CHERRY_LEAVES,SOUL_LANTERN,OAK_SAPLING,HONEYCOMB,SPORE_BLOSSOM,AMETHYST_CLUSTER,BLUE_ICE,NETHER_STAR,LILY_PAD,PURPLE_WOOL,GREEN_WOOL,BLUE_WOOL,FEATHER,CAKE,WHITE_WOOL,STICK,AMETHYST_SHARD,ORANGE_DYE,LIME_DYE,PURPLE_DYE,BLACK_DYE,ORANGE_WOOL,GREEN_WOOL,PURPLE_WOOL,BLACK_WOOL,ELYTRA,ELYTRA,ELYTRA,ELYTRA,RED_DYE,BLUE_DYE,OAK_SAPLING,NETHER_STAR,HONEYCOMB,PRISMARINE_CRYSTALS,AMETHYST_SHARD,GLOW_INK_SAC,OAK_SAPLING,HONEYCOMB,RED_MUSHROOM,COMPASS,BLUE_ICE,SPYGLASS,LILY_PAD,JUKEBOX,ECHO_SHARD,DIAMOND_CHESTPLATE,ENCHANTED_BOOK,SUNFLOWER,NOTE_BLOCK,NOTE_BLOCK,NOTE_BLOCK,NOTE_BLOCK,NOTE_BLOCK,NOTE_BLOCK,NOTE_BLOCK,NOTE_BLOCK,NETHER_STAR,NETHER_STAR,NETHER_STAR,NETHER_STAR,ELYTRA,ELYTRA,ELYTRA,ELYTRA,GLOWSTONE_DUST,GLOWSTONE_DUST,GLOWSTONE_DUST,GLOWSTONE_DUST,EMERALD,RED_WOOL,CAKE,BLACK_WOOL,IRON_HELMET,LEATHER_HELMET,BLACK_WOOL,BROWN_WOOL,PINK_WOOL,PURPLE_WOOL,POPPY,PINK_DYE,YELLOW_DYE,SPYGLASS,GOLD_NUGGET,ORANGE_STAINED_GLASS,RED_DYE,BLUE_WOOL,RED_BANNER,IRON_CHESTPLATE,YELLOW_WOOL,RED_WOOL,BLACK_WOOL,BUNDLE,FIREWORK_ROCKET,FEATHER,GREEN_DYE,PINK_DYE,BELL,GOLD_INGOT,PINK_DYE};
  static final int[] category={0,1,2,3,4,0,0,0,1,2,3,5,5,0,3,5,0,3,5,0,2,2,2,0,0,0,0,0,1,1,1,1,2,2,2,2,3,3,3,3,4,4,4,4,5,5,5,5,4,2,4,4,2,1,2,5,5,2,5,5,0,0,0,0,0,0,0,0,4,4,4,4,3,3,3,3,4,0,3,4,0,0,0,0,0,0,0,0,0,0,0,1,1,1,1,1,1,2,2,2,2,2,2,3,3,3,3,3,4,4,4};
 static final String[] groups={"Head","Masks","Coat","Wings","Pins","Trail"};
 String model(Run r,int i){
    return category[i]==5?null:"icon_"+i;
 }
 static java.math.BigInteger toggle(java.math.BigInteger mask,int i){
    if(mask.testBit(i))return mask.clearBit(i);
    for(int n=0;n<styles.length;n++)if(category[n]==category[i])mask=mask.clearBit(n);
    return mask.setBit(i);
 }
 void colorSpark(Player p,Run r,Location l,int from,int to,float size){
    var color=new Particle.DustTransition(Color.fromRGB(from),Color.fromRGB(to),size);
    if(r.mirror)p.spawnParticle(Particle.DUST_COLOR_TRANSITION,l,1,0,0,0,0,color);
    else w.spawnParticle(Particle.DUST_COLOR_TRANSITION,l,1,0,0,0,0,color);
 }
 static Particle trailFx(int n){
    return switch(n){case 11->Particle.CHERRY_LEAVES;case 12->Particle.SOUL_FIRE_FLAME;case 15->Particle.SPORE_BLOSSOM_AIR;case 44,59->Particle.WAX_ON;case 45->Particle.NAUTILUS;
        case 56->Particle.SOUL;case 47->Particle.GLOW;case 55->Particle.NOTE;case 58->Particle.ENCHANT;default->Particle.END_ROD;};
 }
 static Color trailHue(int n){
    return switch(n){case 11->Color.fromRGB(255,119,186);case 12,56->Color.AQUA;case 15->Color.LIME;case 44->Color.ORANGE;case 45->Color.fromRGB(59,199,255);
        case 59->Color.fromRGB(255,180,38);case 47->Color.fromRGB(71,255,179);case 55->Color.fromRGB(255,120,200);case 58->Color.fromRGB(160,90,255);default->Color.fromRGB(196,149,255);};
 }
 void trail(Player p,Run r,Location l){
    if(r.grid||r.trail<0||r.seat!=null||t%2!=0||r.match!=null||r.flat)return;
    if(!r.mirror&&(r.last==null||r.last.distanceSquared(l)<.001))return;
    var point=r.mirror?body(p):l.clone();
    point.setPitch(0);
    if(!r.mirror)point.subtract(point.getDirection().multiply(.46));
    double yaw=Math.toRadians(point.getYaw());
    if(r.trail==55){
        for(int j=-1;j<=1;j++){
            double d=j*.235+.074*Math.sin(t*.22);
            Location note=point.clone().add(d*Math.cos(yaw),.16+.105*Math.cos(t*.29+j),d*Math.sin(yaw));
            double hue=Math.floorMod(t/2+j*4,24)/24.;
            if(r.mirror)p.spawnParticle(Particle.NOTE,note,0,hue,0,0,1);
            else w.spawnParticle(Particle.NOTE,note,0,hue,0,0,1);
        }
        return;
    }
    if(r.trail==46){
        if(t%4!=0)return;
        for(int j=-4;j<=4;j++){
            double a=j*.49,d=.22*Math.cos(a);
            colorSpark(p,r,point.clone().add(d*Math.cos(yaw),.31+.23*Math.sin(a),d*Math.sin(yaw)),0xe8faff,0x6486ff,.69f);
        }
        Location star=point.clone().add(-.16*Math.cos(yaw),.34,-.16*Math.sin(yaw));
        if(r.mirror)p.spawnParticle(Particle.END_ROD,star,1);else w.spawnParticle(Particle.END_ROD,star,1);
        return;
    }
    if(r.trail==58){
        for(int j=0;j<3;j++){
            double a=t*.17+j*2.094;
            Location mark=point.clone().add(.31*Math.sin(a),.13+.075*j,.31*Math.cos(a));
            colorSpark(p,r,mark,j==0?0x55faff:0xda58ff,0x5020dc,1.12f);
            if(r.mirror)p.spawnParticle(Particle.ENCHANT,mark,4,.21,.29,.21,.32);
            else w.spawnParticle(Particle.ENCHANT,mark,4,.21,.29,.21,.32);
        }
        return;
    }
    Particle fx=switch(r.trail){case 11->Particle.CHERRY_LEAVES;case 12->Particle.SOUL_FIRE_FLAME;case 15->Particle.SPORE_BLOSSOM_AIR;case 44->Particle.WAX_ON;case 45->Particle.NAUTILUS;case 59->Particle.WAX_ON;case 56->Particle.SOUL;case 47->Particle.GLOW;default->Particle.END_ROD;};
    Color hue=switch(r.trail){case 11->Color.fromRGB(255,119,186);case 12->Color.AQUA;case 15->Color.LIME;case 44->Color.ORANGE;case 45->Color.fromRGB(59,199,255);case 59->Color.fromRGB(255,180,38);case 56->Color.AQUA;case 47->Color.fromRGB(71,255,179);default->Color.fromRGB(196,149,255);};
    for(int side:new int[]{-1,1}){
        double phase=t*.28+side*Math.PI;
        if(r.trail==47||r.trail==18||r.trail==45){
            double d=side*.37*Math.sin(phase*.5);
            for(int j=0;j<3;j++)colorSpark(p,r,point.clone().add(d*Math.cos(yaw),.09+j*.084+.08*Math.sin(phase),d*Math.sin(yaw)),
                hue.asRGB(),r.trail==47?0xa585ff:0xe8ffff,.72f);
        }
        Location mote=point.clone().add(.32*Math.cos(phase),.32+.21*Math.sin(phase),.22*Math.sin(phase));
        if(!r.mirror)w.spawnParticle(Particle.DUST_COLOR_TRANSITION,mote,2,.04,.035,.04,0,new Particle.DustTransition(hue,Color.WHITE,.85f));
        if(r.mirror)p.spawnParticle(fx,mote,1,.04,.02,.04,.001);else w.spawnParticle(fx,mote,2,.07,.05,.07,.012);
    }
 }
 static final Material[] blocks={CHERRY_STAIRS,BOOKSHELF,BLUE_CARPET,MOSS_BLOCK,CHERRY_PLANKS,SEA_LANTERN,
    PINK_WOOL,GLASS,AMETHYST_BLOCK,RED_WOOL,HONEYCOMB_BLOCK,END_STONE_BRICKS,
    OAK_PLANKS,SPRUCE_PLANKS,BIRCH_PLANKS,DARK_OAK_PLANKS,ACACIA_PLANKS,JUNGLE_PLANKS,MANGROVE_PLANKS,WARPED_PLANKS,
    WHITE_WOOL,CYAN_WOOL,ORANGE_WOOL,YELLOW_WOOL,LIME_WOOL,GREEN_WOOL,PURPLE_WOOL,MAGENTA_WOOL,
    STRIPPED_OAK_LOG,STRIPPED_SPRUCE_LOG,STRIPPED_BIRCH_LOG,STRIPPED_DARK_OAK_LOG,STRIPPED_ACACIA_LOG,STRIPPED_JUNGLE_LOG,STRIPPED_MANGROVE_LOG,STRIPPED_CHERRY_LOG,
    BARREL,BEEHIVE,SMOKER,FURNACE,CHISELED_BOOKSHELF,LOOM,CARTOGRAPHY_TABLE,CRAFTING_TABLE,
    OCHRE_FROGLIGHT,VERDANT_FROGLIGHT,PEARLESCENT_FROGLIGHT,SHROOMLIGHT,GLOWSTONE,COPPER_BULB,REDSTONE_LAMP,JACK_O_LANTERN,
    OAK_LEAVES,BIRCH_LEAVES,SPRUCE_LEAVES,AZALEA_LEAVES,FLOWERING_AZALEA_LEAVES,CHERRY_LEAVES,JUNGLE_LEAVES,MANGROVE_LEAVES,
    WHITE_CARPET,RED_CARPET,YELLOW_CARPET,GREEN_CARPET,CYAN_CARPET,PINK_CARPET,PURPLE_CARPET,BLACK_CARPET,
    BRICKS,PRISMARINE,HONEY_BLOCK,RED_MUSHROOM_BLOCK,POLISHED_BLACKSTONE,PACKED_ICE,CUT_COPPER,DARK_PRISMARINE,
    JUKEBOX,NOTE_BLOCK,QUARTZ_BLOCK,GOLD_BLOCK,DIAMOND_BLOCK,EMERALD_BLOCK,LAPIS_BLOCK,SEA_PICKLE,
    LIGHT_GRAY_WOOL,ORANGE_CARPET,GRAY_CARPET,SMOOTH_QUARTZ,STRIPPED_BIRCH_WOOD,BLACK_CONCRETE,IRON_BLOCK,CAULDRON,
    BLUE_TERRACOTTA,PINK_TERRACOTTA,GREEN_TERRACOTTA,FLOWERING_AZALEA,BLUE_ORCHID,
    BROWN_WOOL,WHITE_TERRACOTTA,ORANGE_TERRACOTTA,PINK_CONCRETE,LIGHT_BLUE_WOOL,LIME_CONCRETE,YELLOW_CONCRETE,
    POWERED_RAIL,OAK_FENCE,YELLOW_TERRACOTTA,RED_CONCRETE,PURPLE_CONCRETE,SANDSTONE,SNOW_BLOCK,
    MAGENTA_CARPET,LIME_CARPET,LIGHT_BLUE_CARPET,BROWN_TERRACOTTA,CAKE,LECTERN,CHERRY_LOG,END_ROD,
    LANTERN,SOUL_LANTERN,AMETHYST_CLUSTER,CYAN_CONCRETE,BLUE_CONCRETE,BLACK_TERRACOTTA,CANDLE,RED_CANDLE,CYAN_CANDLE,BLUE_GLAZED_TERRACOTTA,BLACK_GLAZED_TERRACOTTA,BROWN_CARPET,LIGHT_GRAY_CARPET,DECORATED_POT,REDSTONE_TORCH,GLASS_PANE,CHISELED_QUARTZ_BLOCK,CAMPFIRE,SOUL_CAMPFIRE,WAXED_COPPER_BULB,GLOW_LICHEN};
 static final String[] furniture={"Rose loveseat","Reading nook","Ocean rug","Tiny garden","Tea table","Firefly lamp",
    "Cloud bed","Moon aquarium","Geode lamp","Berry piano","Honey cabinet","Star pavilion",
    "Oak stool","Fireside chair","Birch ottoman","Club chair","Sunset stool","Canopy rocker","Velvet corner","Lagoon throne",
    "Cotton cot","Lake daybed","Fox den","Bee bunk","Meadow nest","Pine bed","Wizard canopy","Royal suite",
    "Breakfast table","Writer desk","Low coffee table","Study desk","Sunroom table","Explorer desk","Dining table","Vanity",
    "Pantry","Honey counter","Bistro range","Copper bakery","Bookcase","Linen drawer","Map cabinet","Art station",
    "Hearth fire","Lily lantern","Pearl sconce","Mushroom light","Sun pendant","Copper lantern","Reading light","Harvest lantern",
    "Carrot patch","Berry patch","Wheat box","Azalea bowl","Blooming bush","Sakura tree","Rainforest fern","Mangrove garden",
    "Cloud rug","Berry runner","Sun medallion","Moss mat","Tide rug","Blossom mat","Amethyst rug","Midnight star",
    "Clay vase","Meadow urn","Amber relic","Spore totem","Crystal obelisk","Frost vase","Sunwell urn","Lotus fountain",
    "Record console","Music box","Memory album","Pawball trophy","Fish display","Telescope","Star chart","Sanctuary shrine",
    "Linen sofa","Marigold rug","Slate runner","Walnut coffee table","Writing desk","Television","Icebox","Kitchen sink",
    "Dusk at sea","Blossom moon","Pine valley","Star jasmine","Moon orchid",
    "Cocoa bear","Marshmallow bun","Ember fox","Peach pig","Pocket Lumi","Pond frog","Bumble buddy",
    "Whistle train","Regatta boat","Rubber duck","Rocket ship","Xylophone","Pocket castle","Snow globe",
    "Rose lattice","Fern path","Glacier peaks","Cocoa for two","Berry cake","Bedtime stories","Sakura bonsai","Orbit lamp",
    "Amber wall lamp","Tide sconce","Starlit sconce","Balloon festival","Alpine mural","Dawn mural","Ivory votive","Rose trio","Glacier trio","Moon garden rug","Butterfly silk rug","Forest runner","Dreamscape rug","Tea and sweets","Mushroom nightlight","Crystal terrarium","Star orrery","Emberstone firepit","Moonfire bowl","Garden lantern post","Fairy blossom lantern"};
 static final int[] required={1,1,1,1,1,1,2,3,4,5,6,8,1,1,2,3,4,5,6,8,1,1,2,3,4,5,6,8,1,1,2,3,4,5,6,8,1,1,2,3,4,5,6,8,1,1,2,3,4,5,6,8,1,1,2,3,4,5,6,8,1,1,2,3,4,5,6,8,1,1,1,1,1,1,1,1,1,1,1,2,3,4,5,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,2,2,2,3,1,1,1,2,1,2,3,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,2,2,1,1,1,1},cost={0,0,0,0,0,0,0,25,0,55,0,90,0,15,0,30,0,55,0,85,0,15,0,30,0,55,0,85,0,15,0,30,0,55,0,85,0,15,0,30,0,55,0,85,0,15,0,30,0,55,0,85,0,15,0,30,0,55,0,85,0,15,0,30,0,55,0,85,0,0,0,0,0,0,0,0,0,15,0,0,25,0,45,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,10,20,10,15,0,0,0,10,0,15,20,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,5,0,10,10,0,0,0,0};
 boolean freePiece(Player p,int i){return users.get(p).dev>0|| (i<12?(stat(p,"furnish")&(1<<i))!=0:stat(p,"pieces."+i)>0)||nest.available(p,i)&&cost[i]==0&&Plaza.level(stat(p,"xp"))>=required[i];}
 String caption(Player p,int i){
    if(freePiece(p,i))return "§a"+furniture[i];
    if(!nest.available(p,i))return "§d"+furniture[i]+" • "+nest.source(i);return "§6"+furniture[i]+(Plaza.level(stat(p,"xp"))<required[i]?" • Level "+required[i]:" • "+cost[i]+" Acorns");
 }
 // Every piece is one hand-made model (art/furniture.py). States: on/off for lights, 0/1 for young plants.
 void furnish(Rig a,Location l,Material m){
    int i=Nest.index(m);
    if(i<0){a.add(l,m,0,.012,0,1,1,1);return;}
    String state="on";
    if(a.stage>=0){
        if(i==89)state=Nest.tvState(a.stage);
        else if(Nest.lamp(i))state=Nest.lightState(i,a.stage);
        else if(Nest.switchable(m))state=a.stage==1?"off":"on";
        else if(Nest.plant(m))state=a.stage>=2?"on":String.valueOf(a.stage);
    }
    ItemDisplay piece=a.item(l,"furn_"+i,state,Nest.rug(i)?4:Nest.modelScale(i),0);
    if(Nest.lamp(i)&&a.stage!=1){
        piece.setBrightness(new Display.Brightness(15,12));
        Run viewer=a.only==null?null:users.get(a.only);
        if(a.stage>=0&&viewer!=null&&viewer.flat){
            int u=Math.clamp(Wilds.rx(-viewer.side&3,l.getBlockX(),l.getBlockZ()),-6,6);
            int v=Math.clamp(Wilds.rz(-viewer.side&3,l.getBlockX(),l.getBlockZ()),26,38);
            Location floor=at(Wilds.rx(viewer.side,u,v),66.035,Wilds.rz(viewer.side,u,v));
            ItemDisplay wash=a.item(floor,"room_glow_"+Nest.lightWash(i,a.stage),"on",2.8,0);
            wash.setBrightness(new Display.Brightness(15,15));
        }
    }
    if(Nest.plant(m)&&a.stage==2){
        piece.setGlowing(true);piece.setGlowColorOverride(Color.fromRGB(0xffda83));
    }
    if(i==7||i==80){
        a.swim=a.parts.size();
        for(int k=0;k<Nest.SCHOOL.length;k++){
            var fish=a.item(l,"furn_fish",String.valueOf((k+Math.max(0,a.stage))%8),Nest.SCHOOL[k][3],0);
            var tr=fish.getTransformation();tr.getTranslation().set((float)Nest.SCHOOL[k][0],(float)(Nest.SCHOOL[k][1]+.5*Nest.SCHOOL[k][3]),(float)Nest.SCHOOL[k][2]);fish.setTransformation(tr);
            fish.setBrightness(new Display.Brightness(13,13));
        }
    }
 }
 void toast(Player p,String text){
    p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,new net.md_5.bungee.api.chat.TextComponent("§e"+text));
 }
 void earn(Player p,int n){put(p,"acorns",stat(p,"acorns")+n);plaza.xp(p,n);toast(p,"+"+n+" Acorns");}
 ItemStack item(Player p,Material m,String title,String model,String... lore){
    ItemStack it=new ItemStack(m);var meta=it.getItemMeta();meta.setDisplayName(title);
    if(lore.length>0)meta.setLore(Arrays.asList(lore));
    if(model!=null&&dressed.contains(p.getUniqueId()))meta.setItemModel(new NamespacedKey("petcraft",model));
    it.setItemMeta(meta);return it;
 }
 boolean builder(Player p){
    Run r=users.get(p);if(!r.flat||r.home==null)return false;
    Player owner=Bukkit.getPlayer(r.home);
    return owner==p||owner!=null&&users.containsKey(owner)&&users.get(owner).builders.contains(p.getUniqueId());
 }
 final Commons commons=new Commons(this);
 IslandChart chart;
 Material abilityItem(Run r){
    return switch(r.kind){
        case "CAT"->STRING;case "FOX"->SWEET_BERRIES;case "PIG"->CARROT;
        case "WOLF"->BONE;case "FROG"->SLIME_BALL;case "RABBIT"->RABBIT_FOOT;default->FEATHER;
    };
 }
 void bar(Player p){
    Run r=users.get(p);var bag=p.getInventory();bag.clear();
    p.resetPlayerWeather();
    if(r.mirror||r.match!=null&&r.match.cx< -1000)p.setPlayerTime(6000,false);else p.resetPlayerTime();
    p.setGameMode(GameMode.ADVENTURE);
    if(art.tools(p))return;
    if(r.match!=null){
        bag.setItem(0,item(p,abilityItem(r),"§a"+abilities[Arrays.asList(pets).indexOf(r.kind)],r.kind.equals("CHICKEN")?"feather":null,"§fRight-click • aim in any direction, even midair","§e"+(cooldown(r.kind)/20.0)+" seconds"));
        bag.setItem(8,item(p,OAK_DOOR,"§cLeave game",null));return;
    }
    if(r.mirror&&chosen(p)){
        return;
    }
    if(r.flat){nest.tools(p,r);return;}
    bag.setItem(0,item(p,abilityItem(r),"§a"+abilities[Arrays.asList(pets).indexOf(r.kind)],r.kind.equals("CHICKEN")?"feather":null,"§fRight-click • aim where you want to go","§fWorks while airborne"));
    if(!chosen(p)){
        bag.setItem(0,item(p,BOOK,"§6Choose your animal • right-click",null,"§fUse /pet to reopen"));
        bag.setHeldItemSlot(0);return;
    }
    bag.setItem(2,item(p,COMPASS,"§bTravel • tree, home & arcade",null));
    bag.setItem(1,item(p,FISHING_ROD,"§bFishing • cast into water","fishing_rod"));
    bag.setItem(8,chart.item());
    life.shortcut(p);

 }
 void travel(Player p,Location dest){
    festival.cancel(p);Run state=users.get(p);archive.clear(state);life.remove(state);landSurvey(p,state);adventure.clear(state);state.trip++;state.last=null;state.runDirection.zero();state.drape.clear();village.release(p,state);stand(state);p.setVelocity(new Vector());p.setFallDistance(0);detach(state);p.teleport(dest);
 }
 void exit(Player p){
    art.leave(p,false);
    Run r=users.get(p);r.edit=-1;r.quote=-1;plaza.close(r);p.closeInventory();wheel.clear(p,r);closet.clear(r);if(!chosen(p))r.creator=false;r.mirror=false;r.grid=false;r.tryOn=-1;r.decor.clear();r.sample.clear();r.drape.clear();if(r.flat)nest.finish(p,true);r.undo=null;nest.depart(p,r);r.home=null;r.flat=false;
    if(r.match!=null)r.match.leave(p);
 }
 void lobby(Player p){
    exit(p);Run r=users.get(p);r.goal=null;r.mode=0;r.preview=-1;
    Location spawn=at(0,0,6);spawn.setYaw(180);spawn.setPitch(0);travel(p,spawn);bar(p);p.getInventory().setHeldItemSlot(0);pet(p,r);
 }
 int side(Player host){
    if(stat(host,"perch")==0){put(host,"perch",1+java.util.concurrent.ThreadLocalRandom.current().nextInt(4));saveConfig();}
    return stat(host,"perch")-1;
 }
 void home(Player p,Player host){
    if(host==null||!users.containsKey(host)||!Commons.admission(host==p,stat(host,"roomLock")))return;
    exit(p);Run r=users.get(p);r.home=host.getUniqueId();r.flat=true;r.side=side(host);r.edit=-1;
    refresh(p);
    Location door=at(Wilds.rx(r.side,0,28),66,Wilds.rz(r.side,0,28));
    door.setYaw(r.side*90);door.setPitch(10);travel(p,door);bar(p);pet(p,r);
    nest.init(host);paint(p);nest.drape(p);p.getInventory().setHeldItemSlot(2);roomGuide(p);
    Bukkit.getScheduler().runTaskLater(this,()->{if(users.get(p)==r&&r.flat)nest.finish(p,false);},10);
    if(host==p)tutorial.startHome(p);
    p.sendTitle("§6"+host.getName()+"’s "+new String[]{"Pond","Sunset","Pines","Fairground"}[r.side]+" loft","Use an empty paw • F for help",3,54,6);
 }
 void roomGuide(Player p){
    p.sendMessage("§6Loft • §fSlot 3 is your empty paw. Right-click furniture to use it.");
    if(builder(p))p.sendMessage("§aBrush: right-click to place, left-click to rotate. Sneak + right-click to choose. Shears: remove. F: done.");
 }
 static int growth(int now,int start){return start<=0?0:Math.max(0,Math.min(2,(now-start)/300));}
 int nowSeconds(){return (int)(System.currentTimeMillis()/1000);}
 void paint(Player p){
    Run r=users.get(p);Set<Integer> old=new HashSet<>(r.decor.cells.keySet());
    if(!r.flat)return;
    Player host=Bukkit.getPlayer(r.home);if(host==null)return;
    var section=getConfig().getConfigurationSection(k(host)+"decor");
    if(section==null){r.decor.clear();return;}
    for(String key:section.getKeys(false).stream().sorted(Comparator.comparingInt(Integer::parseInt)).toList()){
        int id=Integer.parseInt(key),u=id%20-8,v=(id%1000)/20;
        Material m=Material.matchMaterial(section.getString(key,""));
        if(m==null||!m.isBlock())continue;
        old.remove(id);
        Rig cell=r.decor.cells.computeIfAbsent(id,q->new Rig());
        int turn=stat(host,"turn."+id);
        int stage=Nest.switchable(m)?stat(host,"off."+id):Nest.plant(m)?growth(nowSeconds(),stat(host,"water."+id)):m==GLASS||m==DIAMOND_BLOCK?stat(host,"showFish"):0;
        double rise=0;int base=Nest.base(id),off=id-base;
        if(base>=1000&&base<2000)rise=perch(r,id);
        else if(base<3000)for(int j=base-1000;j>=0;j-=1000){Rig lower=r.decor.cells.get(j+off);if(lower!=null&&lower.tile!=null)rise+=heightOf(lower.tile);}

        if(cell.stage==stage&&cell.tile==m&&cell.turn==turn&&cell.elevation==rise&&!cell.parts.isEmpty()&&cell.parts.stream().allMatch(Entity::isValid))continue;
        cell.clear();cell.tile=m;cell.only=p;cell.stage=stage;
        Location l=at(Wilds.rx(r.side,u,v),Nest.floorY(Nest.level(id))-99,Wilds.rz(r.side,u,v));
        cell.turn=turn;cell.elevation=rise;cell.legacyMat=base<3000&&Nest.rug(Nest.index(m));
        if(base>=4000){if(off!=0)continue;
            l.setY(167+id/1000-4);
            nest.frame(cell,l,m,r.side,u,v);continue;
        }
        l.add(0,rise,0);l.setYaw(Nest.degrees(Nest.worldTurn(turn,r.side)));furnish(cell,l,m);
    }
    for(int id:old)r.decor.cells.remove(id).clear();
 }
 /** Height a small piece sits at on whatever is below this cell. Sofas carry plushies on the cushions. */
 double perch(Run r,int id){
    Rig lower=r.decor.cells.get(id-1000);
    if(lower!=null&&lower.tile!=null)return Nest.couch(Nest.index(lower.tile))?.44:heightOf(lower.tile);
    int u=id%20-8,v=(id%1000)/20;
    for(var e:r.decor.cells.entrySet()){
        int k=e.getKey();if(Nest.base(k)>=1000||Nest.level(k)!=Nest.level(id)||e.getValue().tile==null)continue;int n=Nest.index(e.getValue().tile);
        if(Nest.couch(n)&&Nest.covers(k,n,e.getValue().turn,u,v))return .44;
    }
    return 0;
 }
 /** True when a plushie or tabletop piece rests on this piece. */
 boolean carrying(Run r,int id){
    if(Nest.base(id)>=2000)return false;
    if(r.decor.cells.containsKey(id+1000))return true;
    Rig base=r.decor.cells.get(id);if(base==null||base.tile==null||Nest.base(id)>=1000)return false;
    int n=Nest.index(base.tile);if(!Nest.couch(n))return false;
    for(int k:r.decor.cells.keySet())if(Nest.level(k)==Nest.level(id)&&Nest.base(k)>=1000&&Nest.base(k)<2000&&Nest.covers(id,n,base.turn,k%20-8,(k%1000)/20))return true;
    return false;
 }
 double heightOf(Material m){
    int idx=Nest.index(m);if(idx>=12)return Nest.height(idx);
    return switch(m){
        case CHERRY_STAIRS -> .9; case PINK_WOOL -> .57; case MOSS_BLOCK -> 1.13;
        case CHERRY_PLANKS -> .54; case BLUE_CARPET -> .029; case GLASS -> 1.52;
        case SEA_LANTERN,AMETHYST_BLOCK -> 1.47; case RED_WOOL -> .93;
        case END_STONE_BRICKS -> 1.31; case BOOKSHELF -> 1.43; case HONEYCOMB_BLOCK -> 1.59; default -> 1;
    };
 }
 void refreshFlat(Run r){
    for(Player guest:users.keySet())if(r.home.equals(users.get(guest).home))paint(guest);
 }
 boolean insidePiece(Location l,Location center,double height){
    return Math.abs(l.getX()-center.getX())<.63&&Math.abs(l.getZ()-center.getZ())<.63&&l.getY()<center.getY()+height-.05&&l.getY()+1>center.getY();
 }
 void aimDecor(Player p,boolean erase){aimDecor(p,erase,false);}
 /** The id of the placed piece (or wall panel) under the crosshair, or -1. */
 int aimedDecor(Player p){
    Run r=users.get(p);
    Location eye=p.getEyeLocation();Vector dir=eye.getDirection();
    var hit=p.rayTraceBlocks(5);
    double range=hit==null?5:hit.getHitPosition().distance(eye.toVector());
    var target=hit==null?null:hit.getHitBlock();int hitId=-1;
    for(var entry:r.decor.cells.entrySet()){
        Rig cell=entry.getValue();
        if(cell.parts.isEmpty()||Nest.base(entry.getKey())>=4000)continue;
        Location pos=cell.parts.get(0).getLocation();
        int kind=cell.legacyMat?-1:Nest.index(cell.tile);double height=heightOf(cell.tile);
        double yaw=Math.toRadians(pos.getYaw());
        Vector localEye=eye.toVector().subtract(pos.toVector()).rotateAroundY(yaw);
        Vector localDir=dir.clone().rotateAroundY(yaw);
        var box=org.bukkit.util.BoundingBox.of(new Vector(0,height/2,0),Nest.halfWidth(kind),height/2,Nest.halfDepth(kind));
        var cross=box.rayTrace(localEye,localDir,range);
        if(cross!=null){range=cross.getHitPosition().distance(localEye);hitId=entry.getKey();target=null;}
    }
    if(hitId<0&&target!=null)hitId=nest.wallCover(r,nest.wallId(r,target));
    return hitId;
 }
 /** Right-click a placed piece with the brush: lift it back onto the brush to move or turn it. */
 boolean pickUp(Player p){
    Run r=users.get(p);if(!r.flat||!builder(p)||r.edit>=0||t<r.delay)return false;
    int id=aimedDecor(p);Rig cell=id<0?null:r.decor.cells.get(id);
    if(cell==null||cell.legacyMat)return false;
    int i=Nest.index(cell.tile);if(i<0)return false;
    if(carrying(r,id)){toast(p,"Move the piece on top first");return true;}
    for(Run other:users.values())if(other.seat!=null&&other.seatPose!=null&&r.home.equals(other.home)
        &&(other.seatSource==id||other.seatPose.distanceSquared(cell.parts.get(0).getLocation())<1.2)){toast(p,"Wait for the seat to be empty");return true;}
    Player host=Bukkit.getPlayer(r.home);if(host==null)return false;
    int turn=stat(host,"turn."+id);
    nest.remember(host,r,id);
    for(String key:List.of("decor.","turn.","water.","off."))put(host,key+id,null);
    nest.stopSource(host,id);r.sample.clear();refreshFlat(r);
    r.edit=i;r.rotation=turn;r.quote=-1;r.delay=t+6;bar(p);p.getInventory().setHeldItemSlot(0);
    toast(p,"Moving "+furniture[i]+"  •  Right-click to place  •  Left-click to turn");
    return true;
 }
 void aimDecor(Player p,boolean erase,boolean preview){
    Run r=users.get(p);
    if(r.seat!=null||r.mirror||!preview&&t<r.delay)return;
    Rig selected=null;int hitId=-1;
    Location eye=p.getEyeLocation();Vector dir=eye.getDirection();
    var hit=p.rayTraceBlocks(5);
    double range=hit==null?5:hit.getHitPosition().distance(eye.toVector());
    var target=hit==null?null:hit.getHitBlock();
    for(var entry:r.decor.cells.entrySet()){
        Rig cell=entry.getValue();
        if(cell.parts.isEmpty()||Nest.base(entry.getKey())>=4000)continue;
        Location pos=cell.parts.get(0).getLocation();
        int kind=cell.legacyMat?-1:Nest.index(cell.tile);double height=heightOf(cell.tile);
        if(preview&&Nest.rug(kind))continue;
        double yaw=Math.toRadians(pos.getYaw());
        Vector localEye=eye.toVector().subtract(pos.toVector()).rotateAroundY(yaw);
        Vector localDir=dir.clone().rotateAroundY(yaw);
        var box=org.bukkit.util.BoundingBox.of(new Vector(0,height/2,0),
            Nest.halfWidth(kind),height/2,Nest.halfDepth(kind));
        var cross=box.rayTrace(localEye,localDir,range);
        if(cross!=null){
            range=cross.getHitPosition().distance(localEye);selected=cell;hitId=entry.getKey();int fy=Nest.floorY(Nest.level(hitId));target=w.getBlockAt(pos.getBlockX(),fy,pos.getBlockZ());
            // On a long sofa a plushie goes on the cushion you are looking at, not only the middle one.
            if(r.edit>=0&&Nest.toy(r.edit)&&Nest.couch(kind)){
                Vector q=cross.getHitPosition().clone().rotateAroundY(-yaw).add(pos.toVector());
                target=w.getBlockAt(q.getBlockX(),fy,q.getBlockZ());
            }
        }
    }
    if(erase){
        if(!builder(p))return;
        if(selected==null&&target!=null)hitId=nest.wallCover(r,nest.wallId(r,target));
        Player host=Bukkit.getPlayer(r.home);
        if(host==null||hitId<0||!r.decor.cells.containsKey(hitId)){toast(p,"Aim at a piece or its wall panel");return;}
        if(carrying(r,hitId)){toast(p,"Remove the item on top first");return;}
        if(selected!=null)for(Run other:users.values())if(other.seat!=null&&other.seatPose!=null&&r.home.equals(other.home)
            &&(other.seatSource==hitId||other.seatPose.distanceSquared(selected.parts.get(0).getLocation())<1.2)){toast(p,"Wait for the seat to be empty");return;}
        nest.remember(host,r,hitId);
        for(String key:List.of("decor.","turn.","water.","off."))put(host,key+hitId,null);
        nest.stopSource(host,hitId);r.sample.clear();r.delay=t+6;refreshFlat(r);
        toast(p,"Removed • Sneak + right-click to undo");tutorial.roomEvent(p,"decor_remove");return;
    }
    if(r.edit<0){
        if(selected==null&&target!=null){hitId=nest.wallCover(r,nest.wallId(r,target));selected=r.decor.cells.get(hitId);}
        if(selected==null)return;
        Player host=Bukkit.getPlayer(r.home);if(host==null)return;
        r.delay=t+6;Location l=selected.parts.get(0).getLocation();
        if(nest.use(p,host,selected,l,hitId))return;
        if(selected.tile==CHERRY_STAIRS||selected.tile==PINK_WOOL){mountSeat(p,r,l.clone().add(0,.84,0));return;}
        if(Nest.plant(selected.tile)){
            int start=stat(host,"water."+hitId);
            if(start==0&&builder(p)){nest.remember(host,r,hitId);put(host,"water."+hitId,nowSeconds());if(life.event()==5)life.reward(p);toast(p,"Watered • first leaves in 5 minutes • blossoms in 10");}
            else if(start==0)toast(p,"This garden needs water from a builder");
            else if(selected.stage==2&&builder(p)){
                r.undo=null;put(host,"revision",stat(host,"revision")+1);put(host,"water."+hitId,null);
                int day=adventure.day(),count=stat(host,"cropDay")==day?stat(host,"harvests"):0;
                int xp=Nest.treePlant(Nest.index(selected.tile))?12:8,acorns=count<5?4:0;
                if(acorns>0){put(host,"cropDay",day);put(host,"harvests",count+1);put(p,"acorns",stat(p,"acorns")+acorns);}
                plaza.xp(p,xp);life.fun(p);refreshFlat(r);
                p.playSound(l,Sound.ENTITY_EXPERIENCE_ORB_PICKUP,.8f,1.45f);
                p.spawnParticle(Particle.HAPPY_VILLAGER,l.clone().add(0,.7,0),20,.4,.35,.4,.02);
                toast(p,(Nest.treePlant(Nest.index(selected.tile))?"Tree harvested":"Crop harvested")+" • +"+xp+" XP"+(acorns>0?" • +"+acorns+" Acorns":"")+" • water to regrow");
            }
            else if(selected.stage==2)toast(p,"Ready for the gardener!");
            else toast(p,"Growing • "+Math.max(0,start+600-nowSeconds())+" seconds to bloom");
        }
        if(selected.tile==BOOKSHELF)return;
        if(selected.tile==RED_WOOL)nest.piano(p,host,l);
        return;
    }
    if(selected!=null&&Nest.rug(Nest.index(selected.tile)))target=hit==null?null:hit.getHitBlock();
    // Aiming into a corner hits the wall or skirting. Furniture still wants the floor tile in front of it.
    if(selected==null&&hit!=null&&target!=null&&target.getY()!=165&&target.getY()!=172&&!Nest.painting(r.edit)){
        Vector q=hit.getHitPosition().subtract(dir.clone().multiply(.35));
        target=w.getBlockAt(q.getBlockX(),q.getY()>=172.5?172:165,q.getBlockZ());
    }
    decorate(p,target,preview);
 }
 void decorate(Player p,org.bukkit.block.Block b,boolean preview){
    Run r=users.get(p);if(!r.flat||!builder(p)||r.mirror||r.edit<0)return;
    if(b==null){r.sample.clear();return;}
    Player host=Bukkit.getPlayer(r.home);if(host==null)return;
    int u=Wilds.rx(-r.side&3,b.getX(),b.getZ()),v=Wilds.rz(-r.side&3,b.getX(),b.getZ());
    int wallKey=nest.wallId(r,b);
    boolean wall=wallKey>=0;int id=v*20+u+8,i=r.edit;double rise=0;
    int lvl=!wall&&b.getY()==172&&v<=33?1:0,off=lvl==1?Nest.UP:0,fy=Nest.floorY(lvl);id+=off;
    String error=null;
    if(wall){
        id=wallKey;
        if(!Nest.painting(i))error="Choose a wall piece";
        else if(!nest.space(r,id,i))error="Clear the full wall space • murals need 3 × 2";
    }else if(Nest.painting(i))error="Aim at the side or entrance wall";
    else if(b.getY()!=165&&lvl==0)error="Aim at the floor";
    else {
        // Snap big pieces inward so they can sit flush in corners and against walls.
        double xr=Nest.reach(i,r.rotation,true),zr=Nest.reach(i,r.rotation,false);
        int lim=(int)Math.floor((lvl==1?(Nest.small(i)||Nest.rug(i)?6.5:5.5):7.5)-xr+1e-6),lo=(int)Math.ceil(24.5+zr-1e-6),hi=(int)Math.floor((lvl==1?33.5:39.5)-zr+1e-6);
        int cu=Math.max(-lim,Math.min(lim,u)),cv=Math.max(lo,Math.min(hi,v));
        if((cu!=u||cv!=v)&&Math.abs(cu-u)<=3&&Math.abs(cv-v)<=3){u=cu;v=cv;id=v*20+u+8+off;b=w.getBlockAt(Wilds.rx(r.side,u,v),fy,Wilds.rz(r.side,u,v));}
    }
    if(error!=null){}
    else if(!Nest.valid(i,r.rotation,u,v,lvl))error="Keep the whole piece inside and the stairs and entry clear";
    else if(Nest.rug(i)){
        id+=3000;
        if(nest.overlap(r,i,r.rotation,u,v,true,lvl))error="Another rug is here";
    }else{
        int base=nest.covering(r,u,v,false,-1,lvl);
        Rig couch=base>=0&&Nest.base(base)<1000?r.decor.cells.get(base):null;
        if(couch!=null&&couch.tile!=null&&Nest.couch(Nest.index(couch.tile))&&Nest.toy(i)){
            id=v*20+u+8+1000+off;
            if(r.decor.cells.containsKey(id)||base==id-1000&&r.decor.cells.containsKey(base+1000))error="That cushion is taken";
            else rise=.44;
        }
        else if(base>=0&&Nest.small(i)){
            base=Nest.base(base)%1000+off;Rig below=r.decor.cells.get(base);
            if(below==null||!Nest.surface(Nest.index(below.tile))||r.decor.cells.containsKey(base+1000))error="Choose an empty tabletop";
            else {
                id=base+1000;rise=heightOf(below.tile);
                var loc=below.parts.get(0).getLocation();b=w.getBlockAt(loc.getBlockX(),fy,loc.getBlockZ());
            }
        }else if(nest.overlap(r,i,r.rotation,u,v,false,lvl))error="That space is occupied";
        if(error==null){
            double top=rise+heightOf(blocks[i]);
            for(Player g:users.keySet())if(r.home.equals(users.get(g).home)){
                var pos=g.getLocation();
                if(Nest.contains(i,Nest.worldTurn(r.rotation,r.side),pos.getX()-b.getX()-.5,pos.getZ()-b.getZ()-.5,.19)&&pos.getY()<fy+1+top&&pos.getY()>fy-1)error="Someone is standing here";
            }
        }
    }
    String key="decor."+id;
    if(preview&&error!=null){if(t%20==0&&r.quote<0)toast(p,"§c"+error);nest.preview(p,r,b,wall,u,rise,false);return;}
    if(preview){nest.preview(p,r,b,wall,u,rise);return;}
    if(error!=null){toast(p,error);return;}
    if(!freePiece(p,i)){
        if(!nest.available(p,i)||Plaza.level(stat(p,"xp"))<required[i]){toast(p,caption(p,i));return;}
        if(stat(p,"acorns")<cost[i]){toast(p,"Need "+cost[i]+" Acorns");return;}
        if(r.quote!=i||t>r.quoteUntil){
            r.quote=i;r.quoteUntil=t+80;r.delay=t+6;
            toast(p,"Use again to buy "+furniture[i]+" for "+cost[i]+" Acorns");return;
        }
        put(p,"acorns",stat(p,"acorns")-cost[i]);if(i<12)put(p,"furnish",stat(p,"furnish")|(1<<i));else put(p,"pieces."+i,1);saveConfig();bar(p);
    }
    tutorial.roomEvent(p,"decor_place");
    nest.remember(host,r,id);r.quote=-1;r.sample.clear();put(host,"off."+id,null);put(host,"water."+id,null);put(host,"turn."+id,r.rotation);put(host,key,blocks[i].name());r.delay=t+5;
    for(Player guest:users.keySet())if(r.home.equals(users.get(guest).home))paint(guest);
    // One click, one piece: placing finishes it. Brush again for the next one.
    r.edit=-1;r.rotation=0;bar(p);
    p.playSound(p.getLocation(),Sound.BLOCK_WOOD_PLACE,1,1.1f);
    toast(p,"Placed ✔  •  Right-click a piece to move it  •  Left-click to remove");
 }
 void begin(Player p,String title){
    Run r=users.get(p);r.panel=Bukkit.createInventory(null,27,"§3"+title);r.buttons.clear();
 }
 void button(Player p,int slot,Material m,String title,Runnable action,String... lore){
    Run r=users.get(p);r.panel.setItem(slot,item(p,m,title,m==GOLD_NUGGET?"acorn":null,lore));r.buttons.put(slot,action);
 }
 void open(Player p){p.openInventory(users.get(p).panel);}
 void back(Player p){button(p,18,ARROW,"§fBack",()->book(p));}
 void schedulePicker(Player p,Run r,int delay){
    int ticket=++r.pickerTicket;
    Bukkit.getScheduler().runTaskLater(this,()->{
        if(users.get(p)!=r||!p.isOnline()||chosen(p)||ticket!=r.pickerTicket)return;
        book(p);
    },delay);
 }
 void thumbnail(Player p,int slot,String kind,int tone){
    if(!dressed.contains(p.getUniqueId()))return;
    var icon=users.get(p).panel.getItem(slot);
    var meta=icon.getItemMeta();
    meta.setItemModel(new NamespacedKey("petcraft","pal_"+kind.toLowerCase(Locale.ROOT)));
    var data=meta.getCustomModelDataComponent();
    data.setStrings(List.of(Integer.toString(tone),"stand","","","","",""));
    meta.setCustomModelDataComponent(data);
    icon.setItemMeta(meta);users.get(p).panel.setItem(slot,icon);
 }
 void choose(Player p){
    if(chosen(p))return;Run r=users.get(p);begin(p,"Choose your animal");
    r.preview=-1;r.spinStart=-1;r.angle=0;
    for(int i=0;i<pets.length;i++){
        int n=i;button(p,10+i,Material.valueOf(pets[i]+"_SPAWN_EGG"),"§e"+pets[i],()->{
            r.kind=pets[n];r.preview=-1;r.mirror=true;r.angle=0;colors(p);pet(p,r);
        },"§f"+abilities[i],"§b"+colorsFor(pets[i]).length+" colors • click to browse");
        thumbnail(p,10+i,pets[i],0);
    }
    if(!dressed.contains(p.getUniqueId()))button(p,22,BOOK,"§eLoad animal previews",()->welcomePack(p),"§7You can also choose by name");
    open(p);
 }
 void colors(Player p){
    if(chosen(p))return;Run r=users.get(p);String[] labels=colorsFor(r.kind);
    begin(p,r.kind+" • choose a color");
    for(int i=0;i<labels.length;i++){
        int n=i;button(p,10+i,swatch(labels[i]),(r.preview==i?"§a✓ ":"§f")+labels[i],()->{
            r.preview=n;r.angle=0;r.spinStart=-1;colors(p);pet(p,r);
        },"§7Click to select • confirm below");
        thumbnail(p,10+i,r.kind,i);
    }
    if(r.preview>=0)button(p,22,SPYGLASS,"§b360° preview • "+labels[r.preview],()->{
        r.spinStart=t;r.angle=0;
        p.sendMessage("§eRight-click the book or use /pet to confirm or change your color.");
        p.sendTitle("","§f"+r.kind+" • "+labels[r.preview]+"   §eRight-click to return",4,80,10);
    });
    button(p,18,ARROW,"§fChange animal",()->choose(p));
    if(r.preview>=0)button(p,24,LIME_DYE,"§aConfirm "+r.kind+" • "+labels[r.preview],()->{
        if(chosen(p)||r.preview<0)return;
        put(p,"species",r.kind);put(p,"color",r.preview);
        if(stat(p,"petInitialized")==0){
            put(p,"acorns",25);put(p,"owned",16);
            put(p,"door",getConfig().getInt("nextDoor"));getConfig().set("nextDoor",stat(p,"door")+1);
        }
        put(p,"petInitialized",1);
        saveConfig();lobby(p);p.sendTitle("§6The Great Tree","Compass → Rooms • #"+commons.number(p),8,68,8);
    },"§cAnimal selection is permanent unless staff reset it","§7Change color later with /pet recolor");
    button(p,4,REDSTONE_TORCH,r.preview<0?"§ePick a color":"§a"+r.kind+" • "+labels[r.preview],()->colors(p),"§7Only Confirm saves your choice");
    if(r.preview>=0)thumbnail(p,4,r.kind,r.preview);
    open(p);
 }
 void shop(Player p){closet.shop(p);}
 void studio(Player p,boolean personal){closet.open(p);}
 /** A trail of sparkles a few steps ahead, pointing at the grove you picked on the wheel. */
 void guideTick(Player p,Run r){
    if(r.guide==null||t%6!=0)return;
    Location l=p.getLocation();
    if(t>r.guideUntil||l.getWorld()!=r.guide.getWorld()){r.guide=null;return;}
    Vector to=r.guide.toVector().subtract(l.toVector()).setY(0);double d=to.length();
    if(d<20){p.sendTitle("","§aYou made it ✦",3,30,8);r.guide=null;return;}
    to.normalize();
    for(int k=2;k<=9;k+=1){Location q=l.clone().add(to.clone().multiply(k)).add(0,.5+.15*Math.sin(t*.2+k),0);p.spawnParticle(Particle.END_ROD,q,1,.03,.03,.03,0);}
    if(t%40==0)p.sendActionBar(net.kyori.adventure.text.Component.text("§a✦ "+(int)d+" m"));
 }
 void fittingRoom(Player p,boolean personal){
    Run r=users.get(p);if(!chosen(p)||r.match!=null||r.ride>=0)return;
    if(!dressed.contains(p.getUniqueId())){welcomePack(p);toast(p,"Accept the Grove pack for outfits");return;}
    if(r.mirror)return;
    r.dressingHome=r.flat&&r.home.equals(p.getUniqueId())?r.home:null;if(r.flat)lobby(p);
    arcade.cancel(p);stand(r);r.returnTo=p.getLocation();r.mirror=true;r.angle=0;
    r.anchor=at(0,126,0);r.anchor.setPitch(3);
    travel(p,r.anchor);bar(p);
    r.shopPage=0;r.tab=0;r.selection=0;r.personal=personal;r.ownedOnly=personal;
    if(personal)for(int n=0;n<styles.length;n++)if(hasStyle(p,n)){r.tab=category[n];break;}
    p.setPlayerTime(6000,false);
    if(!r.anchor.getBlock().isPassable()||!r.anchor.clone().add(0,1,0).getBlock().isPassable()){
        style(p,8);p.sendMessage("§cFitting room obstructed. Returned to your starting point.");return;
    }
    plaza.gallery(p,r);toast(p,"§6◆ "+stat(p,"acorns")+" Acorns • use first person to browse");
 }
 void style(Player p,int i){
    Run r=users.get(p);
    if(r.creator){creator.click(p,i);return;}
    if(!r.mirror||!chosen(p))return;
    if(i==8){
        plaza.close(r);r.grid=false;r.tryOn=-1;r.mirror=false;
        if(r.dressingHome!=null){r.dressingHome=null;home(p,p);return;}
        travel(p,r.returnTo);p.getInventory().setHeldItemSlot(0);bar(p);pet(p,r);return;
    }
    if(i>=30&&i<30+styles.length){
        int n=i-30;if(!r.grid||category[n]!=r.tab||!plaza.listed(p,r,n))return;
        r.selection=n;r.confirmBuy=false;r.grid=false;plaza.close(r);plaza.openStudio(p,r);return;
    }
    if(r.grid&&(i==16||i==17)){r.shopPage+=i==16?-1:1;plaza.gallery(p,r);return;}
    if(i==9||i==7||i>=10&&i<=15){
        if(i!=9)r.shopPage=0;
        if(i==7&&!r.personal)r.ownedOnly=!r.ownedOnly;
        if(i>=10)r.tab=i-10;
        plaza.gallery(p,r);return;
    }
    if(r.grid)return;
    // Recreate the complete pose on a turn so the client never interpolates
    // the living model independently of the fitting room displays.
    if(i==6){r.angle=(r.angle+45)%360;pet(p,r);return;}
    if(i==18){r.confirmBuy=false;plaza.close(r);plaza.openStudio(p,r);return;}
    if(i!=4)return;
    int n=r.selection;
    if(r.ownedOnly){
        if(r.dev>0)r.testWear=toggle(r.testWear,n);
        else if(hasStyle(p,n)){put(p,"outfit38",toggle(worn(p),n).toString(16));saveConfig();}
        r.tryOn=-1;pet(p,r);plaza.label(p,r);return;
    }
    if(n==58&&!hasStyle(p,n)&&r.dev==0){toast(p,"Return an enchanted book • 5% chance each day");return;}
    if(n==80&&!hasStyle(p,n)&&r.dev==0){toast(p,"Briar crown • 2% from biome monsters or tree defense");return;}
    if(n>=76&&n<80&&!hasStyle(p,n)&&r.dev==0){toast(p,"Light "+(n-75)+" sky gardens with Lumi");return;}
    if(n>=56&&n<60&&!hasStyle(p,n)&&r.dev==0){toast(p,n==59?"Escape the Prism Vault":n==58?"Return a lost volume":"Enter the Root Sanctuary");return;}
    if(n==55&&!hasStyle(p,n)&&r.dev==0){toast(p,"Find all seven jukeboxes • Lumi");return;}
    if(r.personal)return;
    if(hasStyle(p,n)||r.dev>0){
        r.ownedOnly=true;r.shopPage=0;plaza.close(r);plaza.openStudio(p,r);return;
    }
    if(prices[n]==0){toast(p,n==3?"Discover every biome":"Complete the guide story "+(n>=48?"twice":"once"));return;}
    if(Plaza.level(stat(p,"xp"))<Plaza.unlock(n)){toast(p,"Unlocks at level "+Plaza.unlock(n));return;}
    if(stat(p,"acorns")<prices[n]){toast(p,"Need "+(prices[n]-stat(p,"acorns"))+" more Acorns");return;}
    if(!r.confirmBuy){r.confirmBuy=true;plaza.close(r);plaza.openStudio(p,r);return;}
    r.confirmBuy=false;r.shopPage=0;
    put(p,"acorns",stat(p,"acorns")-prices[n]);if(n<60)put(p,"owned",owned(p)|(1L<<n));else put(p,"fashion."+n,1);saveConfig();
    p.playSound(p.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,.6f,.9f);
    plaza.close(r);r.ownedOnly=true;plaza.openStudio(p,r);
    toast(p,"Purchased • choose Equip to wear it");
 }
 void book(Player p){
    Run r=users.get(p);
    if(!chosen(p)){creator.open(p);return;}
    if(r.mirror){style(p,8);return;}
    if(r.match!=null){
        begin(p,"Match");button(p,11,LIME_DYE,"§aKeep playing",()->{});button(p,15,OAK_DOOR,"§cLeave match",()->lobby(p));open(p);return;
    }
    life.menu(p);
 }
 void missions(Player p){
    for(int i=0;i<7;i++){
        int n=i;boolean done=stat(p,"day."+i)==adventure.day();
        button(p,i,new Material[]{OAK_SAPLING,HONEYCOMB,RED_MUSHROOM,AMETHYST_SHARD,SNOWBALL,ENDER_PEARL,LILY_PAD}[i],
            "§e"+Wilds.names[i]+" • "+hosts[i],()->{
                Run r=users.get(p);r.mode=n+1;r.goal=null;
                p.sendMessage("§e"+hosts[n]+" • "+Adventure.hints[n]);
            },"§f"+Adventure.titles[i],done?"§aDone • resets at midnight UTC":"§b"+adventure.progress(p,i)+"/"+Adventure.totals[i]+" • "+Adventure.hints[i],
            "§f"+(i==6?"Pool keeper":i==5?Adventure.rituals[i]:Adventure.tasks[i])+(stat(p,(i==6?"angler.":"bells.")+i)==adventure.day()?" §a✓ tomorrow":" §6• available"),"§7Click for directions");
    }
    festival.notes(p);
    int today=adventure.day();
    button(p,23,GOLD_NUGGET,"§6Daily rewards • "+stat(p,"acorns")+" Acorns",()->{},
        "§fTree rabbit "+(stat(p,"dailyTree")==today?"§a✓":"§e• ready"),
        "§fLost volume "+(stat(p,"folioDay")==today?"§a✓":users.get(p).hunt!=null?"§b• in progress":"§e• talk to a librarian"),
        "§fRoot seeds • "+(stat(p,"seedDay")==today?Integer.bitCount(stat(p,"seeds")):0)+"/7",
        "§7Resets at midnight UTC");
    button(p,19,FISHING_ROD,"§bFishing journal",()->catchBook(p));
    button(p,20,JUKEBOX,"§dHidden melodies • "+Integer.bitCount(stat(p,"songs"))+"/7",()->melodies(p));
    int solved=0,total=0;
    for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(Wilds.exists(x,z)&&Wilds.hash(x,z)%5==1){
        total++;if(stat(p,"archive."+x+"_"+z)==adventure.day())solved++;
    }
    button(p,8,WRITABLE_BOOK,"§6Riddles • "+solved+"/"+total+" libraries today",()->expedition(p),
        stat(p,"day.3")==adventure.day()||stat(p,"story.3")>0?"§aCaptain’s cipher solved":"§fCaptain’s cipher • Crystal Depths","§7Open field notes to track an unread library");
 }
 // All navigation uses the compass wheel; no legacy Travel inventory.
 void destinations(Player p){p.closeInventory();wheel.open(p,wheel.main(p),"§6§lWhere to?",false);}
 void games(Player p){
    begin(p,"Arcade");festival.practiceButton(p);button(p,18,ARROW,"§fTravel",()->destinations(p));
    for(int i=0;i<Arcade.names.length;i++){
        int n=i;
        button(p,10+2*i,new Material[]{SLIME_BALL,COOKIE,PACKED_ICE,AMETHYST_SHARD}[i],"§6"+arcade.label(i),()->arcade.queue(p,n),
        new String[]{"§f4v4 • attack the ball to shoot","§f4 teammates • save cookies","§f1 freezer • 3 runners","§f6 animals • quests, random loot, 3 balloon lives"}[i],
        users.get(p).queued==i?"§cLeave queue":"§a20s • AI fills empty places");
    }open(p);
 }
 void map(Player p){
    begin(p,"Island • 7 groves & Amber Dunes");festival.dunesButton(p);button(p,18,ARROW,"§fTravel",()->destinations(p));
    button(p,22,FILLED_MAP,"§aToggle live map in off hand",()->{
        var bag=p.getInventory();
        bag.setItemInOffHand(bag.getItemInOffHand().getType()==FILLED_MAP?new ItemStack(AIR):chart.item());
    },"§7Red pin marks your position");
    for(int i=0;i<7;i++){
        int n=i;int[] pos=Landscape.sites[i];boolean found=(stat(p,"found")&(1<<i))!=0;
        button(p,10+i,new Material[]{OAK_SAPLING,HONEYCOMB,RED_MUSHROOM,AMETHYST_SHARD,SNOWBALL,ENDER_PEARL,LILY_PAD}[i],(found?"§a✓ ":"§f")+Landscape.names[i],()->{
            if(found){if(users.get(p).home!=null)lobby(p);exit(p);Run a=users.get(p);a.goal=null;a.mode=0;bar(p);journey(p,at(pos[0],0,pos[1]));}
            else{if(users.get(p).home!=null)lobby(p);users.get(p).goal=null;users.get(p).mode=n+1;}
        },found?"§aTravel":"§eFollow the compass bearing","§b"+hosts[i]+" • "+styles[13+i],event()==i?"§6Active firefly • bonus Acorns":"§7Discover for 15 Acorns");
    }open(p);
 }
 void bag(Player p){
    if(users.get(p).match==null&&users.get(p).home==null){studio(p,true);return;}
    if(!builder(p)){book(p);return;}
    nest.menu(p);

 }
 List<Player> group(Player p){
    UUID key=users.get(p).leader;if(key==null)return List.of(p);
    return users.keySet().stream().filter(a->key.equals(users.get(a).leader)).toList();
 }
 void social(Player p){if(commons.ready(p)){p.closeInventory();wheel.openFriends(p);}}
 void person(Player p,Player a){
    if(commons.ready(p)&&users.containsKey(a)&&a!=p){p.closeInventory();wheel.openPerson(p,a);}
 }
 final String[] catches={"Brook trout","Moon carp","Honey perch","Glassfin","Blue koi","Sun bass","Orchid ray","Pearl minnow"};
 void catchBook(Player p){
    int bits=stat(p,"catchBook");
    begin(p,"Angling • "+Integer.bitCount(bits)+"/8");back(p);
    for(int i=0;i<8;i++){
        boolean found=(bits&(1<<i))!=0;
        button(p,i+9,found?new Material[]{COD,SALMON,PUFFERFISH,TROPICAL_FISH}[i%4]:GRAY_DYE,
            found?"§b"+catches[i]:"§7Undiscovered",()->catchBook(p),
            i==0?"§7Millpond": "§7Waters of "+Landscape.names[i-1],"§fCaught • "+stat(p,"fish."+i));
    }

    open(p);
 }
 @EventHandler(ignoreCancelled=true) public void fish(PlayerFishEvent e){
    Player p=e.getPlayer();Run r=users.get(p);
    if(r==null||p.getWorld()!=w)return;
    if(!chosen(p)||r.home!=null||r.match!=null||r.mirror||r.ride>=0){e.setCancelled(true);return;}
    switch(e.getState()){
        case FISHING -> {e.getHook().setWaitTime(55,175);r.hook=e.getHook();}
        case BITE -> {toast(p,"Bite! Reel in now");p.playSound(p.getLocation(),Sound.ENTITY_FISHING_BOBBER_SPLASH,1,1.2f);}
        case CAUGHT_ENTITY -> {e.setCancelled(true);e.getHook().remove();}
        case CAUGHT_FISH -> {
            if(!e.getHook().equals(r.hook)||!(e.getCaught() instanceof Item it))return;
            r.hook=null;e.setCancelled(true);it.remove();e.setExpToDrop(0);
            var l=e.getHook().getLocation();e.getHook().remove();int x=l.getBlockX(),z=l.getBlockZ();
            int i=Wilds.hub(x,z)<=0?0:1+Wilds.area(x,z);
            if(i==7&&stat(p,"storyTrack")==7&&adventure.progress(p,6)==0)adventure.step(p,6,1);
            adventure.angler(p,i-1,x,z);
            boolean fresh=(stat(p,"catchBook")&(1<<i))==0;
            put(p,"catchBook",stat(p,"catchBook")|1<<i);
            put(p,"fish."+i,stat(p,"fish."+i)+1);
            int reward=(fresh?12:2)+life.catchFish(p,i,l);earn(p,reward);
            p.sendTitle("§b"+catches[i],(fresh?"New entry • ":"")+"+"+reward+" Acorns",2,35,5);
        }
        default -> {}
    }
 }
 void stand(Run r){
    if(r==null)return;
    if(r.seat!=null){
        r.seat.remove();r.seat=null;r.seatPose=null;r.last=null;
        r.seatSource=-1;r.furnitureSeat=0;r.seatKind=Nest.NORMAL;r.seatStart=0;
        if(r.mob instanceof Sittable sitter)sitter.setSitting(false);
    }
    if(r.hook!=null){r.hook.remove();r.hook=null;}
 }
 void sit(Player p,Run r,org.bukkit.block.Block bench){
    if(r.seat!=null){stand(r);return;}
    // Place the animal feet just above a half-block cushion.
    Location l=bench.getLocation().add(.5,.91,.61);l.setYaw(0);
    if(!r.flat&&bench.getBlockData() instanceof org.bukkit.block.data.type.Stairs stair){
        var direction=stair.getFacing().getOppositeFace().getDirection();
        l=bench.getLocation().add(.5,.91,.5).add(direction.clone().multiply(.11)).setDirection(direction);
    }
    if(!r.flat&&!w.getNearbyEntities(l,.4,.9,.4,e->e instanceof ArmorStand).isEmpty())return;
    if(r.flat){
        l=bench.getLocation().add(.5+.11*Wilds.rx(r.side,0,1),.91,.5+.11*Wilds.rz(r.side,0,1));
        l.setYaw(90*r.side);
    }
    mountSeat(p,r,l);
 }
 void mountSeat(Player p,Run r,Location l){
    var seat=w.spawn(l,ArmorStand.class,e->{
        e.setVisible(false);e.setSmall(true);e.setGravity(false);e.setInvulnerable(true);e.setPersistent(false);
        e.setMarker(true);e.setSilent(true);
    });
    if(seat.addPassenger(p)){
        r.seatPose=l.clone().subtract(0,.39,0);r.seatPose.setPitch(0);r.seat=seat;r.last=null;
        if(r.mob instanceof Sittable sitter&&r.resting)sitter.setSitting(true);
        toast(p,"Relax • sneak to stand up");
    }
    else seat.remove();
 }
 static final String[] hosts={"Pip the Gardener","Bramble the Beekeeper","Morel the Mystic","Captain Rune","Snowdrop the Scout","Nyx the Stargazer","Moss the Frog Wizard"};

 final LivingEntity[] guides=new LivingEntity[7];
 final ItemDisplay[] caps=new ItemDisplay[7];
 void wake(int i){
    if(guides[i]!=null&&guides[i].isValid())return;
    int[] a=Wilds.sites[i];Location l=at(a[0]+3,0,a[1]+3);l.setYaw(135);
    LivingEntity g=switch(i){
        case 0 -> actor(l,Rabbit.class,1.5);
        case 1 -> actor(l,Bee.class,1.15);
        case 3 -> actor(l,Cat.class,1.15);
        case 4 -> actor(l,Fox.class,1.13);
        case 5 -> actor(l,Allay.class,1.2);
        default -> actor(l,Frog.class,1.45);
    };
    if(g instanceof Ageable a1)a1.setAdult();
    g.setRotation(135,0);guides[i]=g;
    g.setCustomName("§e"+hosts[i]);g.setCustomNameVisible(true);
    if(g instanceof Frog){
        if(caps[i]!=null)caps[i].remove();
        ItemStack hat=new ItemStack(PAPER);var meta=hat.getItemMeta();
        meta.setItemModel(new NamespacedKey("petcraft",i==2?"icon_6":"icon_0"));hat.setItemMeta(meta);
        caps[i]=w.spawn(l.clone().add(-.11,.98,-.11),ItemDisplay.class,d->{
            d.setVisibleByDefault(false);d.setPersistent(false);d.setItemStack(hat);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            var tr=d.getTransformation();tr.getScale().set(.66f);d.setTransformation(tr);
        });
        for(Player p:users.keySet())if(dressed.contains(p.getUniqueId()))p.showEntity(this,caps[i]);
    }
 }
 void talk(Player p,int i){adventure.talk(p,i);}
 void lookout(Player p){
    Run r=users.get(p);if(!chosen(p)||r.match!=null)return;
    exit(p);r.goal=null;r.mode=0;
    Location l=at(0,27,25);l.setYaw(-32);l.setPitch(22);
    travel(p,l);bar(p);pet(p,r);
    p.sendTitle("§6Canopy Terrace","Tap the fountain to return",5,48,8);
 }
 static final String[] songs={"Clover’s lullaby","Quartz rain","Snow bells","High tide","Ember song","Midnight waltz","Millwheel swing"};
 static final String[] clues={"Whispering Woods • beyond the southwest logs","Crystal Depths • pale eastern cave","Frostpeak • under the northwest ice","East bridge • ride the waterfall down and look back","Sunwell • east of the steaming pool","Moonfall • climb the southeast steps","Millpond • slip under the mill’s west eaves"};
 static final int[][] tracks={{-234,100,-15},{35,100,-247},{168,100,-185},{Wilds.spill()-4,81,43},{-44,Wilds.height(-44,205)+1,205},{244,106,75},{-42,100,43}};
 void melodies(Player p){
    int bits=stat(p,"songs");begin(p,"Melody trail • "+Integer.bitCount(bits)+"/7");back(p);
    for(int j=0;j<songs.length;j++){
        int id=j;boolean found=(bits&(1<<j))!=0;
        button(p,10+j,found?MUSIC_DISC_CAT:JUKEBOX,(found?"§a✓ ":"§d")+songs[j],()->{
            if(found)playTune(p,id);else p.sendMessage("§b"+clues[id]);
        },clues[j],found?"§7Replay":"§7Find and right-click the jukebox");
    }
    button(p,22,NOTE_BLOCK,bits==127?"§aUnlocked • Backpack → Trails":"§6Collect all seven for Melody trail",()->{});open(p);
 }
 void playTune(Player p,int id){
    int[][] notes={{0,4,7,9,7,4},{2,5,9,12,9,5},{7,4,2,0,2,4},{0,5,7,5,4,0},{4,7,11,9,7,4},{9,7,4,5,2,0},{0,7,10,12,15,7}};
    Run r=users.get(p);int song=++r.song;
    for(int j=0;j<6;j++){
        float pitch=(float)(.58*Math.pow(2,notes[id][j]/12.));
        Bukkit.getScheduler().runTaskLater(this,()->{
            if(users.get(p)==r&&song==r.song&&r.match==null)p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HARP,SoundCategory.MUSIC,.5f,pitch);
        },j*7L);
    }
 }
 void listen(Player p,org.bukkit.block.Block b){
    for(int i=0;i<tracks.length;i++){
        int[] a=tracks[i];if(b.getX()!=a[0]||b.getY()!=a[1]||b.getZ()!=a[2])continue;
        life.fun(p);playTune(p,i);int before=stat(p,"songs"),bits=before|(1<<i);
        if(bits!=before){
            put(p,"songs",bits);if(bits==127)put(p,"owned",owned(p)|(1L<<55));saveConfig();
            p.sendTitle("§d"+songs[i],bits==127?"Melody trail unlocked!":"Jukeboxes • "+Integer.bitCount(bits)+"/7",3,45,5);
        }
        p.spawnParticle(Particle.NOTE,b.getLocation().add(.5,1.35,.5),9,.4,.22,.4,.35);
        return;
    }
 }
 void expedition(Player p){
    begin(p,"Field notes • "+stat(p,"groveFinds")+" finds");back(p);
    int[] site=Wilds.near(p.getLocation().getBlockX(),p.getLocation().getBlockZ(),(a,b)->stat(p,"groveRelic."+a+"_"+b)>0);
    if(site!=null)button(p,12,SPYGLASS,"§6Track a hidden landmark",()->{
        var r=users.get(p);r.goal=site;r.mode=0;toast(p,"Search the ruins for a lit floor");
    },"§7Nearest undiscovered ruin","§f+10 Acorns on first visit");
    button(p,10,BASALT,"§6Sunwell",()->toast(p,"Beyond the falls • follow steam to the volcanic spring"),"§fReach the rim • 30 first visit + 14 daily","§fDive into the spring • 16 daily");

    button(p,16,BOOKSHELF,"§dLost Library • daily riddles",()->{
        int[] nearest=null;double best=Double.MAX_VALUE;
        for(int a=-3;a<=3;a++)for(int b=-3;b<=3;b++){
            if(!Wilds.exists(a,b)||Wilds.hash(a,b)%5!=1||stat(p,"archive."+a+"_"+b)==adventure.day())continue;
            double d=Wilds.dist(p.getLocation().getBlockX(),p.getLocation().getBlockZ(),Wilds.pointX(a,b),Wilds.pointZ(a,b));
            if(d<best){best=d;nearest=new int[]{a,b};}
        }
        if(nearest==null){toast(p,"Volumes solved • new pages tomorrow");return;}
        Run a=users.get(p);a.goal=nearest;a.mode=0;toast(p,"Look for a copper-green roof and a lectern");
    },"§fFind an unread volume • +15 Acorns");
    button(p,22,BARRIER,"§fStop tracking",()->{adventure.clear(users.get(p));put(p,"bellTrack",0);put(p,"storyTrack",0);users.get(p).mode=0;users.get(p).goal=null;});
    open(p);
 }
 void wildTick(Player p,Run r,Location l){
    int x=l.getBlockX(),z=l.getBlockZ(),a=Wilds.cell(x),b=Wilds.cell(z);

    for(int i=0;i<Wilds.sites.length;i++){
        int dx=x-(Wilds.sites[i][0]-21),dz=z-(Wilds.sites[i][1]+12);
        if(Math.abs(dx)>8||Math.abs(dz)>8)continue;
        int today=adventure.day(),seeds=stat(p,"seedDay")==today?stat(p,"seeds"):0;
        if((seeds&(1<<i))!=0)break;
        p.spawnParticle(Particle.END_ROD,at(x-dx,.5,z-dz),6,.35,.4,.35,.01);
        if(dx==0&&dz==0&&l.getBlockY()==100&&l.getBlock().getRelative(0,-1,0).getType()==LODESTONE){
            seeds|=1<<i;put(p,"seedDay",today);put(p,"seeds",seeds);
            int reward=seeds==127?35:5;earn(p,reward);
            p.sendTitle("§a"+Wilds.names[i]+" • "+Integer.bitCount(seeds)+"/7", (seeds==127?"The Great Tree blooms!":"Root seed collected")+" +"+reward+" Acorns & XP",4,38,8);
            p.playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,.7f,.8f);
        }
        break;
    }
    double radius=Wilds.vent(x,z);
    if(radius<45){
        int day=adventure.day();
        if(radius>=8&&radius<12&&l.getY()>=127&&stat(p,"rimDay")!=day){
            put(p,"rimDay",day);earn(p,14);
            p.sendMessage("§6Rim walk • +14 Acorns and XP. Dive into the pool to awaken the spring.");
        }
        if(radius<8&&l.getY()<128&&stat(p,"rimDay")==day&&stat(p,"springDay")!=day){
            put(p,"springDay",day);earn(p,16);p.sendMessage("§6Spring awakened • +16 Acorns and XP.");
        }
        p.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE,at(-55,28,205),34,4,1,4,.11);
        if(radius<8&&l.getY()<128){
            travel(p,at(-55,0,165));p.sendTitle("§6Sunwell","The spring spits you back out!",2,36,6);return;
        }
        if(radius>=8&&radius<11&&l.getY()>=128&&stat(p,"summit")==0){
            put(p,"summit",1);earn(p,30);p.sendTitle("§6Sunwell","Summit discovered • +30 Acorns",3,40,6);
        }
    }
    if(Wilds.exists(a,b)&&Wilds.dist(x,z,Wilds.pointX(a,b),Wilds.pointZ(a,b))<=2&&Math.abs(l.getY()-106)<2){
        String key="groveRelic."+a+"_"+b;
        if(stat(p,key)==0){
            put(p,key,1);put(p,"groveFinds",stat(p,"groveFinds")+1);earn(p,10);
            String name=new String[]{"Beacon tower","Lost library","Spore shrine","Moon gate","Wishing well"}[Wilds.hash(a,b)%5];
            p.sendTitle("§6"+name,"Field notes • "+stat(p,"groveFinds")+" finds • +10 Acorns",3,50,5);
            p.playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,1);
        }
        if(r.goal!=null&&r.goal[0]==a&&r.goal[1]==b)r.goal=null;
    }
    if(Wilds.exists(a,b)&&Wilds.hash(a,b)%5==1&&Wilds.dist(x,z,Wilds.pointX(a,b),Wilds.pointZ(a,b))<9)
        toast(p,"Folio • daily book hunt   ✦   Lectern • riddle");
    else if(r.goal!=null){
        int tx=Wilds.pointX(r.goal[0],r.goal[1]),tz=Wilds.pointZ(r.goal[0],r.goal[1]);
        toast(p,"Search "+Wilds.names[Wilds.area(tx,tz)]+" • "+(Wilds.dist(x,z,tx,tz)<26?"nearby":(tz<z?"north":"south")+(tx<x?"west":"east")));
    }
    if(t%10==0&&Math.abs(x)<36&&z>45&&z<100){
        for(int u:new int[]{-12,1,13})p.spawnParticle(Particle.CLOUD,at(u,1,u==1?77:73),9,1.5,.36,.55,.018);
    }
    if(t%20==0&&Wilds.hub(x,z)<=0){
        r.area=-1;
        if(w.getTime()>=12000)p.spawnParticle(Particle.END_ROD,l.clone().add(0,1.5,0),10,6,1,6,.005);
        if(Math.abs(x)<38&&z>35&&z<80){
            p.spawnParticle(Particle.SPLASH,at(x,-.05,Math.max(56,z)),9,3,.08,2,.03);
            if(t%140==0)p.playSound(l,Sound.BLOCK_WATER_AMBIENT,.45f,.8f);
        }
    }
    if(t%40==0&&Wilds.hub(x,z)>0){
        int k=Wilds.area(x,z);if(radius<43)k=7;
        if(k!=r.area){
            r.area=k;
            biomeArrival(p,k);
        }
        if(k==5||k==6||w.getTime()>=12500)p.spawnParticle(Particle.END_ROD,l,8,6,2,6,.008);
    }
    }
    void biomeArrival(Player p,int k){
        String[] colors={"§a","§6","§c","§b","§f","§d","§3","§e"};
        String[] names={"Whispering Woods","Honeyveil","Mushroom Glen","Crystal Depths","Frostpeak","Moonfall","Lilywater","Amber Dunes"};
        String[] subtitles={"Fern paths and friendly trails","Honeycombs, flowers and busy wings","Spore paths and hidden clearings","Crystals, echoes and bright water","Snow layers and quiet pines","Moonlit ruins and violet light","Waterfalls, ponds and drifting petals","Sandstone, palms and buried secrets"};
        String color=colors[Math.max(0,Math.min(k,colors.length-1))];
        p.sendTitle(color+names[Math.max(0,Math.min(k,names.length-1))],color+subtitles[Math.max(0,Math.min(k,subtitles.length-1))],10,60,20);
    }
 void guide(Player p,Location l,int x,int z,String label){
    var v=at(x,0,z).toVector().subtract(l.toVector()).setY(0);double d=v.length();if(d<.1)return;
    v.normalize();
    for(int i=1;i<=4;i++)p.spawnParticle(Particle.END_ROD,l.clone().add(v.clone().multiply(i)).add(0,.48,0),1,0,0,0,0);
    toast(p,label+" • "+(int)d+"m");
 }
 int event(){return (int)((System.currentTimeMillis()/300000)%7);}
 void journey(Player p,Location dest){
    Run r=users.get(p);int id=++r.trip;
    try{
        var method=World.class.getMethod("getChunkAtAsync",int.class,int.class,boolean.class);
        var loaded=(java.util.concurrent.CompletableFuture<?>)method.invoke(w,dest.getBlockX()>>4,dest.getBlockZ()>>4,true);
        toast(p,"Preparing destination…");
        loaded.whenComplete((chunk,error)->{
            if(isEnabled())Bukkit.getScheduler().runTask(this,()->{
                if(users.get(p)!=r||r.trip!=id||r.home!=null||r.match!=null)return;
                if(error==null&&chunk!=null)travel(p,dest);else toast(p,"Journey unavailable • try again");
            });
        });
    }catch(ReflectiveOperationException ex){travel(p,dest);}
 }
 void explore(Player p,Run r,Location l){
    if(r.hunt!=null||commons.team.contains(p.getUniqueId()))return;
    wildTick(p,r,l);
    int cellX=Wilds.cell(l.getBlockX()),cellZ=Wilds.cell(l.getBlockZ());
    if(Wilds.exists(cellX,cellZ)&&Wilds.hash(cellX,cellZ)%5==1&&Wilds.dist(l.getBlockX(),l.getBlockZ(),Wilds.pointX(cellX,cellZ),Wilds.pointZ(cellX,cellZ))<9)return;
    adventure.tick(p,r,l);
    int tileX=l.getBlockX();
    if(l.getBlockY()==100&&l.getBlockZ()==24&&tileX>=65&&tileX<=103){
        int key=tileX-65;
        if(key%5==0&&r.lastKey!=tileX){
            r.lastKey=tileX;life.fun(p);
            p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HARP,.45f,(float)(.56*Math.pow(2,new int[]{0,2,4,7,9,12,14,16}[key/5]/12.)));
            p.spawnParticle(Particle.NOTE,l.clone().add(0,.8,0),0,key/40.,0,0,1);
        }
    }else r.lastKey=0;
    int target=r.mode-1;int active=event();
    long window=System.currentTimeMillis()/300000;
    int next=(active+2)%7;
    if(getConfig().getLong(k(p)+"carrying",-1)==window&&target<0)target=next;
    for(int i=0;i<7;i++){
        int[] a=Landscape.sites[i];Location marker=at(a[0],0,a[1]);
        double d=l.distanceSquared(marker);
        if(d<900&&i==active)p.spawnParticle(Particle.END_ROD,marker.clone().add(0,1,0),8,.6,1,.6,.01);
        if(d>12)continue;
        if(target==i){r.mode=0;target=-1;}
        if(i==next&&getConfig().getLong(k(p)+"carrying",-1)==window){
            put(p,"carrying",null);earn(p,30);
            w.spawnParticle(Particle.END_ROD,l,30,1.1,1,1.1,.05);
            p.sendTitle("§6Firefly delivered","+30 Acorns",4,44,6);
        }
        int bits=stat(p,"found");
        if((bits&(1<<i))==0){
            bits|=1<<i;put(p,"found",bits);earn(p,15);
            for(Player member:group(p))if(member!=p)toast(member,p.getName()+" discovered "+Landscape.names[i]);
            life.fun(p);if(bits==127)put(p,"owned",owned(p)|8L);
            p.sendTitle("§6"+Landscape.names[i],bits==127?"Firefly wings unlocked":"Discovery • +15 Acorns",4,45,6);
        }
        long epoch=System.currentTimeMillis()/300000;
        if(i==active&&getConfig().getLong(k(p)+"event")!=epoch){
            put(p,"event",epoch);put(p,"carrying",epoch);earn(p,20);p.playSound(l,Sound.BLOCK_BELL_USE,1,1.5f);
            p.sendTitle("§6Firefly found","Carry it to "+Landscape.names[next]+" before it moves",4,60,6);
        }
    }
    if(r.goal!=null||(stat(p,"storyTrack")!=0||stat(p,"bellTrack")!=0)&&r.mode==0)return;
    if(target>=0){
        var pos=Landscape.sites[target];Vector dir=at(pos[0],0,pos[1]).subtract(l).toVector().setY(0);
        double length=dir.length();
        if(length>.1){
            dir.normalize();
            toast(p,Landscape.names[target]+" • "+(dir.getZ()<0?"north":"south")+(dir.getX()<0?"west":"east")+(target==next&&getConfig().getLong(k(p)+"carrying",-1)==window?" • "+(300-System.currentTimeMillis()/1000%300)+"s":""));
        }
    }else if(r.queued>=0)toast(p,"Queued • "+arcade.label(r.queued));
    else if(l.getBlockZ()>=12&&l.getBlockZ()<=17)for(int i=1;i<3;i++)if(Math.abs(l.getX()-land.gx(i))<4)toast(p,arcade.label(i)+" • Use");
    if(t%6000==0)toast(p,"Firefly sighted • "+Landscape.names[active]);
 }
 static int cooldown(String pet){
    return switch(pet){case "FOX","WOLF"->40;case "PIG","FROG"->38;case "CHICKEN"->36;case "RABBIT"->32;default->34;};
 }
 static int meter(int remaining,int duration){
    return remaining<=0?20:8+12*Math.max(0,duration-remaining)/duration;
 }
 boolean allies(Player p,Player other,Run r){
    var m=r.match;
    if(m==null)return group(p).contains(other)&&users.get(other).match==null;
    return m.team.contains(other)&&switch(m.type){
        case 0->Objects.equals(m.side.get(p),m.side.get(other));
        case 1->true;
        case 3->false;
        default->p!=m.hunter&&other!=m.hunter&&!m.frozen.contains(other);
    };
 }
 // Keep a little lift for horizontal aiming, but vertical aim drives the full ability.
 static double abilityLift(String kind,double aim,boolean compact){
    double lift=switch(kind){case "RABBIT"->.59;case "CAT"->.47;case "PIG"->.29;case "FROG"->.73;case "WOLF"->.44;default->.49;};
    double thrust=switch(kind){case "RABBIT"->1.22;case "CAT"->1.14;case "PIG"->1.10;case "FROG"->1.30;case "WOLF"->1.16;default->1.12;};
    if(compact)thrust=Math.min(thrust,.78);
    return aim*thrust+(1-Math.abs(aim))*lift;
 }
 static double abilitySpeed(String kind){return switch(kind){case "RABBIT"->.58;case "CAT"->.88;case "PIG"->.89;case "FROG"->.53;case "WOLF"->.78;default->.65;};}
 static boolean blinkBounds(int type,double x,double y,double z){
    return switch(type){
        case 0,2 -> Math.abs(x)<30.5&&Math.abs(z)<20.5&&y>=99.5&&y<=107.8;
        case 1 -> x>-47.5&&x<47.5&&z>-51.5&&z<52.5&&y>=99.5&&y<=158;
        case 3 -> Math.hypot(x,z)<46&&y>=99.5&&y<=110;
        default -> y>=56&&y<=300;
    };
 }
 boolean blinkClear(Player p,Vector offset){
    var bounds=p.getBoundingBox().clone().shift(offset);
    for(int x=(int)Math.floor(bounds.getMinX()+.001);x<=Math.floor(bounds.getMaxX()-.001);x++)
        for(int y=(int)Math.floor(bounds.getMinY()+.001);y<=Math.floor(bounds.getMaxY()-.001);y++)
            for(int z=(int)Math.floor(bounds.getMinZ()+.001);z<=Math.floor(bounds.getMaxZ()-.001);z++)
                if(!w.getBlockAt(x,y,z).isPassable())return false;
    return true;
 }
 void power(Player p,Run r){
    if(festival.waiting(p)||t<r.ready||p.isSneaking()||r.seat!=null||r.ride>=0||r.flat||r.mirror)return;
    if(r.match!=null&&(r.match.frozen.contains(p)||r.match.type==3&&!r.match.brawl.alive(p)))return;
    Location l=p.getLocation();Vector v=l.getDirection().normalize();
    tutorial.event(p,"power");
    int type=r.match==null?-1:r.match.type;boolean compact=type==0||type==2||type==3;
    if(r.kind.equals("FOX")){
        // Search all the way along the aim ray. Ordinary solid blocks may be crossed;
        // the final body-sized space must be clear, and barriers/arena edges cannot be crossed.
        Location dest=null;int steps=compact?18:28;
        for(int j=1;j<=steps;j++){
            Vector offset=v.clone().multiply(.25*j);Location candidate=l.clone().add(offset);
            double x=type<0?candidate.getX():candidate.getX()-r.match.cx-.5,z=type<0?candidate.getZ():candidate.getZ()-.5;
            if(!blinkBounds(type,x,candidate.getY(),z))break;
            Material m=candidate.clone().add(0,p.getHeight()*.5,0).getBlock().getType();
            if(m==BARRIER||m==BEDROCK)break;
            if(j>=3&&blinkClear(p,offset))dest=candidate;
        }
        if(dest==null){toast(p,"Blink needs clear space to land");return;}
        detach(r);if(!p.teleport(dest))return;
        p.setFallDistance(0);p.setVelocity(v.clone().multiply(.16));
        w.spawnParticle(Particle.REVERSE_PORTAL,dest.clone().add(0,.45,0),22,.26,.35,.26,.05);
        p.playSound(dest,Sound.ENTITY_ENDERMAN_TELEPORT,.45f,1.65f);
    }else{
        double aim=v.getY(),up=abilityLift(r.kind,aim,compact);
        if(compact&&up>0)up=Math.min(up,Math.max(.0,(108-l.getY())*.14));
        if(r.kind.equals("RABBIT"))sprint(p,17);
        if(r.kind.equals("WOLF"))sprint(p,27);
        if(r.kind.equals("CHICKEN")&&aim>-.2)
            p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING,compact?16:30,0,false,false,false));
        p.setVelocity(v.multiply(abilitySpeed(r.kind)).setY(up));
        p.setFallDistance(0);
    }
    r.recharge=cooldown(r.kind);r.ready=t+r.recharge;
    w.spawnParticle(switch(r.kind){
        case "WOLF"->Particle.SNOWFLAKE;case "RABBIT"->Particle.CHERRY_LEAVES;case "CAT"->Particle.CRIT;
        case "FOX"->Particle.PORTAL;case "PIG"->Particle.WAX_ON;case "FROG"->Particle.SPLASH;default->Particle.CLOUD;},l,8,.22,.08,.22,.03);
 }
 void sprint(Player p,int ticks){
    p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SPEED,ticks,0,false,false,false));
 }
 void use(Player p){
    Run r=users.get(p);if(t<r.delay)return;r.delay=t+3;
    int slot=p.getInventory().getHeldItemSlot();
    if(chosen(p)&&!tutorial.allowUse(p,slot)){toast(p,"§eFollow the tutorial step first");return;}
    if(!chosen(p)){book(p);return;}
    if(r.mirror){if(p.isSneaking())style(p,8);return;}
    if(r.match!=null){
        if(slot==8){lobby(p);return;}
        if(r.match.type==3&&slot>=1&&slot<=7){r.match.brawl.use(p,slot);return;}
        if(slot==0&&t>=r.match.begin&&r.match.feast==0&&r.match.celebrateUntil==0&&!r.match.frozen.contains(p))power(p,r);
        return;
    }
    if(r.ride>=0)return;
    if(slot==Life.HOTBAR){life.menu(p);return;}

    if(slot==2){wheel.open(p);return;}
    if(slot==8&&!r.flat){toast(p,"Hold the map to read it • compass to travel");return;}
    Location l=p.getLocation();int x=l.getBlockX(),z=l.getBlockZ();
    if(r.flat){toast(p,"Use the brush to decorate • door to exit");return;}
    if(r.home==null&&r.match==null){

        if(Math.abs(Math.abs(x)-6)<=1&&z>=17&&z<=21&&l.getY()<104){lookout(p);return;}
        if(Math.abs(x)<=2&&z>=20&&z<=23&&Math.abs(l.getY()-127)<2){lobby(p);return;}
        if(slot==0)for(int i=0;i<7;i++){
            int[] a=Wilds.sites[i];if(l.distanceSquared(at(a[0]+3,0,a[1]+3))<9){talk(p,i);return;}
        }
        
        for(int i=1;i<3;i++)if(Math.abs(x-land.gx(i))<=3&&z>=12&&z<=17&&l.getY()<104){arcade.queue(p,i);return;}
        if(Math.abs(x-Carnival.GX)<=6&&z>=Carnival.GZ-6&&z<=Carnival.GZ+5&&l.getY()<104){arcade.queue(p,3);return;}
    }
    if(r.match!=null&&(r.match.frozen.contains(p)||r.match.feast>0||t<r.match.begin||r.match.type==2))return;
    if(slot==0)power(p,r);
 }
 @EventHandler public void interact(PlayerInteractEvent e){
    Player p=e.getPlayer();Run r=users.get(p);if(r==null)return;
    if(building.contains(p.getUniqueId())&&r.wheel==null&&p.getInventory().getHeldItemSlot()>3)return;   // builder mode: real blocks in slots 5-9
    e.setCancelled(true);
    if(e.getAction()==org.bukkit.event.block.Action.PHYSICAL){caves.trap(p,e.getClickedBlock());return;}
    if(e.getHand()!=EquipmentSlot.HAND)return;
    if(r.wheel!=null&&wheel.click(p))return;
    if(r.closet!=null&&closet.click(p))return;
    if(!chosen(p)){if(e.getAction().name().startsWith("RIGHT")&&!r.creator)book(p);return;}
    if(art.click(p,e.getAction().name().startsWith("RIGHT")))return;
    if(r.flat&&r.edit<0&&p.getInventory().getItemInMainHand().getType()==SPYGLASS&&e.getAction().name().startsWith("RIGHT")){
        e.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
        e.setUseItemInHand(org.bukkit.event.Event.Result.ALLOW);return;
    }
    var b=e.getClickedBlock();
    if(r.flat&&b!=null){final Run rr=r;Bukkit.getScheduler().runTaskLater(this,()->{if(users.get(p)==rr&&rr.flat)nest.finish(p,false);},2);}
    if(e.getAction().name().startsWith("RIGHT")){
        if(r.match!=null&&r.match.type==3&&r.match.brawl.loot(p,b))return;
        if(r.match==null&&!r.flat&&funpark.right(p))return;
        if(p.getInventory().getHeldItemSlot()==Life.HOTBAR&&p.getInventory().getItemInMainHand().getType()==ALLAY_SPAWN_EGG){life.menu(p);return;}
        if(r.mirror&&chosen(p)){if(p.isSneaking())style(p,8);return;}
        

        if(r.flat){
            if(nest.tool(p,r))return;
            if(b!=null&&r.edit<0&&Wilds.rz(-r.side&3,b.getX(),b.getZ())==24&&Math.abs(Wilds.rx(-r.side&3,b.getX(),b.getZ()))<=1){lobby(p);return;}
            aimDecor(p,false);return;
        }
        if(chosen(p)&&!r.mirror&&r.home==null&&r.match==null){
            if(b!=null&&(commons.block(p,b)||festival.block(p,b)||life.click(p,b)))return;
            if(b!=null&&b.getX()==-6&&b.getZ()==4&&b.getY()>=100&&b.getY()<=102){plaza.claim(p);return;}
            if(b!=null&&b.getY()<105&&Math.abs(b.getX())==4&&b.getZ()==-6){lookout(p);return;}
            if(b!=null&&b.getType()==JUKEBOX){listen(p,b);return;}
            if(b!=null&&b.getType()==NOTE_BLOCK&&b.getZ()==10&&Math.abs(b.getX()-84)==9){
                if(t>=r.delay){r.delay=t+26;playTune(p,b.getX()<84?1:4);plaza.burst(b.getLocation().add(.5,5,.5));}return;
            }
            if(b!=null&&b.getType()==NOTE_BLOCK&&Wilds.radial(b.getX(),b.getZ())==274&&Wilds.along(b.getX(),b.getZ())==43){
                if(t<r.delay)return;r.delay=t+70;
                int side=b.getX()==274?0:b.getZ()==274?1:b.getX()==-274?2:3;
                String title=new String[]{"Dawn Cascade","Lotus Falls","Sunset Run","Starlight Veil"}[side];
                Location origin=b.getLocation().add(.5,1,.5);
                int day=adventure.day();String key="cascade."+side;
                boolean fresh=stat(p,key)!=day;
                if(fresh){put(p,key,day);earn(p,8);}
                p.sendMessage("§bA distant tune • "+clues[side==0?3:side==1?4:side==2?0:2]);
                p.sendTitle("§b"+title,fresh?"§6+8 Acorns • daily discovery":"§fListen to the water",5,40,8);
                for(int step=0;step<7;step++){
                    int note=step;
                    Bukkit.getScheduler().runTaskLater(this,()->{
                        if(!p.isOnline()||p.getWorld()!=w||p.getLocation().distanceSquared(origin)>400)return;
                        p.playSound(origin,Sound.BLOCK_NOTE_BLOCK_HARP,SoundCategory.MUSIC,.58f,(float)(.55*Math.pow(2,new int[]{0,4,7,9,7,4,0}[(note+side)%7]/12.)));
                        for(int i=0;i<=42;i++){
                            double a=Math.PI*i/42,radius=7+note*.24;
                            double off=radius*Math.cos(a),up=radius*Math.sin(a);
                            Location spark=origin.clone().add(side%2==0?(side==0?12:-12):off,up,side%2==0?off:(side==1?12:-12));
                            p.spawnParticle(Particle.DUST,spark,2,.05,.05,.05,0,new Particle.DustOptions(Color.fromRGB(new int[]{0xff8888,0xffb966,0xffee83,0x85ebb7,0x7cdfff,0x92a2ff,0xe9a4ff}[note]),1.6f));
                        }
                    },step*5L);
                }
                return;
            }
            if(b!=null&&b.getType()==TARGET&&t>=r.delay){
                r.delay=t+45;
                Location point=b.getLocation().add(.5,1,.5);
                for(int j=1;j<=14;j++){
                    int frame=j;
                    Bukkit.getScheduler().runTaskLater(this,()->{
                        Location spark=point.clone().add(0,frame*.88,0);
                        if(frame<14)w.spawnParticle(Particle.END_ROD,spark,4,.1,.15,.1,.01);
                        else{
                            plaza.burst(spark);
                            w.playSound(spark,Sound.ENTITY_FIREWORK_ROCKET_BLAST,1,1.25f);
                        }
                    },j);
                }
                return;
            }
            if(b!=null&&b.getX()>=5&&b.getX()<=8&&b.getY()>=100&&b.getY()<=105&&b.getZ()>=-6&&b.getZ()<=-3){shop(p);return;}
            if(b!=null&&(adventure.click(p,b)||caves.click(p,b)||wonders.click(p,b)))return;
            if(b!=null&&cafe.block(p,b))return;
            if(b!=null&&(b.getType()==CHERRY_STAIRS||b.getType()==CHERRY_SLAB&&!(b.getZ()==-3&&Math.abs(b.getX()-84)<4))){sit(p,r,b);return;}
            if(p.getInventory().getItemInMainHand().getType()==FISHING_ROD){
                e.setUseInteractedBlock(Event.Result.DENY);e.setUseItemInHand(Event.Result.ALLOW);return;
            }
        }
        use(p);
    }else if(e.getAction().name().startsWith("LEFT")&&r.flat){
        if(r.edit>=0)nest.rotate(p,r);
        else if(builder(p)&&p.getInventory().getHeldItemSlot()<=1&&t>=r.delay)aimDecor(p,true);
    }
 }
 @EventHandler public void tapCart(PlayerInteractAtEntityEvent e){
    Run active=users.get(e.getPlayer());if(active!=null&&active.wheel!=null){e.setCancelled(true);return;}
    if(e.getHand()==EquipmentSlot.HAND&&e.getRightClicked().getScoreboardTags().contains("petcraft_lumi")){
        e.setCancelled(true);Run r=users.get(e.getPlayer());
        if(r!=null&&r.lumi==e.getRightClicked())life.menu(e.getPlayer());return;
    }
    if(e.getHand()==EquipmentSlot.HAND&&e.getRightClicked() instanceof Interaction&&(village.board(e.getPlayer(),e.getRightClicked())||swings.board(e.getPlayer(),e.getRightClicked())))e.setCancelled(true);
 }
 @EventHandler public void spawnGuard(org.bukkit.event.entity.CreatureSpawnEvent e){
    var why=e.getSpawnReason();
    if(why==org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.CUSTOM||why==org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.COMMAND
        ||why==org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.SPAWNER_EGG)return;
    // No wild monsters (and no skeletons riding the cave spiders): the island's critters are all placed by PetCraft.
    if(e.getEntity() instanceof Monster||why==org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.JOCKEY)e.setCancelled(true);
 }
 @EventHandler public void onEntity(PlayerInteractEntityEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p))return;e.setCancelled(true);
    if(e.getHand()!=EquipmentSlot.HAND)return;
    if(users.get(p).wheel!=null){wheel.click(p);return;}
    if(!chosen(p)){book(p);return;}
    if(art.entity(p,e.getRightClicked()))return;
    if(p.getInventory().getHeldItemSlot()==Life.HOTBAR&&p.getInventory().getItemInMainHand().getType()==ALLAY_SPAWN_EGG){life.menu(p);return;}
    if(users.get(p).match!=null){use(p);return;}
    if(e.getRightClicked().getScoreboardTags().contains("petcraft_lumi")){
        if(e.getRightClicked()==users.get(p).lumi)life.menu(p);
        return;
    }
    if(caves.talk(p,e.getRightClicked()))return;
    if(makeover.quickBuy(p,e.getRightClicked())||cafe.click(p,e.getRightClicked())||funpark.click(p,e.getRightClicked()))return;
    if(commons.guide(p,e.getRightClicked())||festival.click(p,e.getRightClicked())||archive.click(p,e.getRightClicked())||plaza.click(p,e.getRightClicked())||village.board(p,e.getRightClicked())||swings.board(p,e.getRightClicked())||arcade.joinHost(p,e.getRightClicked()))return;
    if(users.get(p).flat){if(!nest.tool(p,users.get(p)))aimDecor(p,false);return;}
    for(int i=0;i<7;i++)if(guides[i]==e.getRightClicked()||caps[i]==e.getRightClicked()){talk(p,i);return;}
    if(chosen(p)&&users.get(p).match==null&&!users.get(p).mirror)
        for(var entry:users.entrySet())if(p!=entry.getKey()&&(entry.getValue().mob==e.getRightClicked()||entry.getKey()==e.getRightClicked())){
            person(p,entry.getKey());return;
        }
    use(p);
 }
 @EventHandler public void swing(PlayerAnimationEvent e){Run r=users.get(e.getPlayer());if(r!=null&&r.match!=null)r.match.hit(e.getPlayer());else if(r!=null){if(funpark.left(e.getPlayer()))return;watch.hit(e.getPlayer());cafe.sip(e.getPlayer());}}
 @EventHandler public void move(PlayerMoveEvent e){
    if(e instanceof PlayerTeleportEvent||e.getTo()==null)return;
    if(festival.waiting(e.getPlayer())&&e.getFrom().distanceSquared(e.getTo())>0){e.setCancelled(true);return;}
    Run r=users.get(e.getPlayer());if(r==null)return;
    if(!r.flat&&!r.mirror&&r.match==null&&r.ride<0&&!r.surveying&&e.getTo().getY()-e.getFrom().getY()>.36&&life.event()==8&&life.near(e.getPlayer(),2)&&!life.done(e.getPlayer())&&t>=r.jumpAt){
        r.jumpAt=t+9;life.advance(e.getPlayer());
    }
    var from=e.getFrom();var to=e.getTo();
    double dx=to.getX()-from.getX(),dz=to.getZ()-from.getZ();
    if(dx*dx+dz*dz>.0004&&r.wheel==null)r.runDirection.setX(dx).setY(0).setZ(dz);
    if(r.flat&&r.seat==null&&r.wheel==null&&(dx!=0||dz!=0)){
        Location slid=nest.slide(r,from,to);
        if(slid.getX()!=to.getX()||slid.getZ()!=to.getZ())e.setTo(slid);
    }
    if((r.wheel!=null||r.closet!=null)&&(e.getFrom().getX()!=e.getTo().getX()||e.getFrom().getZ()!=e.getTo().getZ())){
        var a=e.getFrom();a.setYaw(e.getTo().getYaw());a.setPitch(e.getTo().getPitch());e.setTo(a);return;
    }
    if(r.mirror&&(chosen(e.getPlayer())||r.creator)&&r.anchor!=null){
        Location l=r.anchor.clone();l.setYaw(e.getTo().getYaw());l.setPitch(e.getTo().getPitch());e.setTo(l);return;
    }
    if(r.match!=null&&(r.match.frozen.contains(e.getPlayer())||r.match.feast>0||t<r.match.begin)){
        var a=e.getFrom();a.setYaw(e.getTo().getYaw());a.setPitch(e.getTo().getPitch());e.setTo(a);
    }
 }
 @EventHandler public void click(InventoryClickEvent e){
    if(!(e.getWhoClicked() instanceof Player p))return;
    Run r=users.get(p);if(r==null)return;
    // Starfall: prizes can be rearranged on the hotbar (slots 3-7), nothing else moves
    if(r.match!=null&&r.match.type==3&&r.match.brawl!=null&&r.panel==null&&e.getClickedInventory()==p.getInventory()){
        int slot=e.getSlot(),key=e.getHotbarButton();
        boolean bag=slot>=2&&slot<=6||slot>=9&&slot<=35,keyOk=key<0||key>=2&&key<=6;
        boolean safe=e.getClick()!=org.bukkit.event.inventory.ClickType.DROP&&e.getClick()!=org.bukkit.event.inventory.ClickType.CONTROL_DROP&&e.getClick()!=org.bukkit.event.inventory.ClickType.SWAP_OFFHAND;
        if(bag&&keyOk&&safe){Bukkit.getScheduler().runTask(this,()->r.match.brawl.resync(p));return;}
    }
    e.setCancelled(true);
    Inventory inv=e.getView().getTopInventory();
    if(!inv.equals(r.panel)||e.getRawSlot()<0||e.getRawSlot()>=inv.getSize())return;
    var action=r.buttons.get(e.getRawSlot());if(action==null)return;
    Bukkit.getScheduler().runTask(this,()->{
        if(users.get(p)!=r||!inv.equals(r.panel)||!inv.equals(p.getOpenInventory().getTopInventory()))return;
        p.closeInventory();r.panel=null;action.run();
    });
 }
 final Set<UUID> building=new HashSet<>();
 /** Builder mode for admins: creative, real block placing and breaking, saved with the world. */
 void builderMode(Player p){
    if(building.remove(p.getUniqueId())){p.setGameMode(GameMode.ADVENTURE);w.save();p.sendMessage("§aBuilder mode off • world saved");return;}
    building.add(p.getUniqueId());w.setAutoSave(true);p.setGameMode(GameMode.CREATIVE);
    p.sendMessage("§aBuilder mode on • place and break blocks with hotbar slots 5-8 • /pet build again to finish and save");
    p.sendMessage("§7The lobby, groves and arcade are rebuilt by the plugin on start; build in the open island for edits that stay.");
 }
 @EventHandler public void place(org.bukkit.event.block.BlockPlaceEvent e){if(e.getBlock().getWorld()==w&&!building.contains(e.getPlayer().getUniqueId()))e.setCancelled(true);}
 @EventHandler public void dig(org.bukkit.event.block.BlockBreakEvent e){if(e.getBlock().getWorld()==w&&!building.contains(e.getPlayer().getUniqueId()))e.setCancelled(true);}
 /** Sneaking in the pinball seat nudges the table instead of hopping off (F leaves). */
 @EventHandler public void dismount(org.bukkit.event.entity.EntityDismountEvent e){
    if(e.getEntity() instanceof Player p&&users.containsKey(p)&&funpark.inCab(p)&&funpark.playing(p))e.setCancelled(true);
 }
 @EventHandler public void held(org.bukkit.event.player.PlayerItemHeldEvent e){
    if(!users.containsKey(e.getPlayer()))return;
    int lock=tutorial.lockedSlot(e.getPlayer());
    if(lock>=0&&e.getNewSlot()!=lock){e.setCancelled(true);toast(e.getPlayer(),"§eThe tutorial is showing this slot • follow along");}
 }
 @EventHandler public void sneakNext(org.bukkit.event.player.PlayerToggleSneakEvent e){
    Player p=e.getPlayer();Run r=users.get(p);
    if(r!=null&&e.isSneaking()&&r.match==null)funpark.nudge(p);
 }
 @EventHandler public void drag(InventoryDragEvent e){if(users.containsKey(e.getWhoClicked()))e.setCancelled(true);}
 @EventHandler public void closed(org.bukkit.event.inventory.InventoryCloseEvent e){
    if(!(e.getPlayer() instanceof Player p))return;Run r=users.get(p);
    if(r!=null&&r.match!=null&&r.match.type==3&&r.match.brawl!=null)Bukkit.getScheduler().runTask(this,()->r.match.brawl.resync(p));
 }
 @EventHandler public void pickup(EntityPickupItemEvent e){
    if(!(e.getEntity() instanceof Player p)||!users.containsKey(p))return;
    e.setCancelled(true);Run r=users.get(p);
    if(r.match!=null&&r.match.type==3&&r.match.brawl!=null)r.match.brawl.pickup(p,e.getItem());
 }
 @EventHandler public void drop(PlayerDropItemEvent e){
    if(!users.containsKey(e.getPlayer()))return;e.setCancelled(true);
    Run r=users.get(e.getPlayer());
    if(r.match!=null&&r.match.type==3&&r.match.brawl!=null){int slot=e.getPlayer().getInventory().getHeldItemSlot();Bukkit.getScheduler().runTask(this,()->r.match.brawl.drop(e.getPlayer(),slot));}
 }
 @EventHandler public void swap(PlayerSwapHandItemsEvent e){if(users.containsKey(e.getPlayer())){
    e.setCancelled(true);Player p=e.getPlayer();Run r=users.get(p);
    if(funpark.inCab(p)){funpark.leaveCab(p);toast(p,"Left the pinball machine");return;}
    if(art.swap(p))return;
    // F moves the tutorial on (Shift would make your animal crouch)
    if(r.wheel!=null&&tutorial.holdWheel(p)){tutorial.next(p);return;}
    if(r.wheel==null&&(tutorial.active(p)||tutorial.homeTour(p))){tutorial.next(p);return;}
    if(r.wheel!=null){wheel.back(p);return;}
    if(r.flat){if(r.edit<0)roomGuide(p);else nest.done(p,r);}
 }}
 @EventHandler public void hangingBreak(org.bukkit.event.hanging.HangingBreakEvent e){if(e.getEntity().getScoreboardTags().contains("petcraft_art"))e.setCancelled(true);}
 @EventHandler public void damage(EntityDamageEvent e){
    if(e.getEntity().getWorld()!=w)return;
    e.setCancelled(true);
 }
 // Critters are invulnerable props, so catch the swing before vanilla ignores it.
 @EventHandler public void attack(io.papermc.paper.event.player.PrePlayerAttackEntityEvent e){
    Player p=e.getPlayer();
    if(users.containsKey(p)&&watch.strike(p,e.getAttacked())){e.setCancelled(true);return;}
    if(e.getAttacked() instanceof Player target&&users.containsKey(p)&&users.containsKey(target)){e.setCancelled(true);nudge(p,target);}
 }
 // ------------------------------------------------------------------ side dashboard for games
 final Map<UUID,org.bukkit.scoreboard.Scoreboard> sideBoards=new HashMap<>();
 /** Shows a scoreboard-style dashboard on the right of the screen for this player. */
 void sidebar(Player p,String title,List<String> lines){
    var main=Bukkit.getScoreboardManager().getMainScoreboard();
    var sb=sideBoards.computeIfAbsent(p.getUniqueId(),k->{
        var b=Bukkit.getScoreboardManager().getNewScoreboard();
        for(var team:main.getTeams()){
            var copy=b.registerNewTeam(team.getName());
            for(var opt:org.bukkit.scoreboard.Team.Option.values())copy.setOption(opt,team.getOption(opt));
            copy.setCanSeeFriendlyInvisibles(team.canSeeFriendlyInvisibles());
            for(String e:team.getEntries())copy.addEntry(e);
        }
        return b;
    });
    if(t%40==0)for(var team:main.getTeams()){var copy=sb.getTeam(team.getName());if(copy!=null)for(String e:team.getEntries())if(!copy.hasEntry(e))copy.addEntry(e);}
    if(p.getScoreboard()!=sb)p.setScoreboard(sb);
    var o=sb.getObjective("side");
    if(o==null){
        o=sb.registerNewObjective("side",org.bukkit.scoreboard.Criteria.DUMMY,net.kyori.adventure.text.Component.text(title));
        o.setDisplaySlot(org.bukkit.scoreboard.DisplaySlot.SIDEBAR);
        try{o.numberFormat(io.papermc.paper.scoreboard.numbers.NumberFormat.blank());}catch(Throwable ignored){}
    }
    o.displayName(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(title));
    Set<String> want=new HashSet<>();int score=lines.size();
    for(int i=0;i<lines.size();i++){
        String line=lines.get(i);while(want.contains(line))line+="§r";
        want.add(line);o.getScore(line).setScore(score--);
    }
    for(String e:new ArrayList<>(sb.getEntries()))if(!want.contains(e)&&o.getScore(e).isScoreSet())sb.resetScores(e);
 }
 void clearSidebar(Player p){
    if(sideBoards.remove(p.getUniqueId())!=null)p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
 }
 final Map<UUID,Integer> nudgeAt=new HashMap<>();
 /** Playful bonk: hitting another animal pushes them a little, never hurts. Not inside Starfall (it has its own fight). */
 void nudge(Player p,Player target){
    Run r=users.get(p),o=users.get(target);
    if(r==null||o==null||o.seat!=null||o.ride>=0||r.mirror||o.mirror)return;
    if(r.match!=null&&r.match.type==3||o.match!=null&&o.match.type==3)return;
    if(t<nudgeAt.getOrDefault(p.getUniqueId(),0))return;
    nudgeAt.put(p.getUniqueId(),t+8);
    Vector dir=target.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
    if(dir.lengthSquared()<.01)dir=p.getLocation().getDirection().setY(0);
    dir.normalize().multiply(p.isSprinting()?.75:.55).setY(.32);
    target.setVelocity(dir);
    w.playSound(target.getLocation(),Sound.ENTITY_SLIME_JUMP_SMALL,.8f,1.4f);
    w.spawnParticle(Particle.CRIT,target.getLocation().add(0,.5,0),6,.2,.2,.2,.05);
 }
 @EventHandler public void hunger(FoodLevelChangeEvent e){if(users.containsKey(e.getEntity()))e.setCancelled(true);}
 void toggleView(Player p){
    Run r=users.get(p);boolean hide=stat(p,"showAnimal")!=0;
    put(p,"showAnimal",hide?0:1);r.clipped=hide;visibility(p,p);
    toast(p,hide?"First person • /pet view to show your animal":"Animal visible • press F5 for third person");
 }
 static final UUID DESIGNER=UUID.fromString("e483e48d-2433-4e23-bdd8-c4b4b91430aa");
 void restoreSpecies(Player p,Run r){r.kind=getConfig().getString(k(p)+"species","RABBIT");}
 boolean designer(Player p){return p.isOp()||Bukkit.getOnlineMode()&&DESIGNER.equals(p.getUniqueId());}
 void landSurvey(Player p,Run r){
    if(!r.surveying)return;
    r.surveying=false;p.setFlying(false);p.setFlySpeed(r.oldSpeed);p.setAllowFlight(r.allowed);
    if(r.allowed&&r.airborne)p.setFlying(true);
    p.setFallDistance(0);
 }
 void survey(Player p,Run r,String[] args){
    if(!designer(p)){p.sendMessage("§cFlight is reserved for the verified designer and operators.");return;}
    if(args.length>1&&args[1].equalsIgnoreCase("off")||args.length==1&&r.surveying){
        landSurvey(p,r);toast(p,"Flight off");return;
    }
    if(r.match!=null||r.home!=null||r.ride>=0||r.seat!=null||r.mirror||p.getWorld()!=w||!chosen(p)){
        toast(p,"Return to the island before flying");return;
    }
    int speed=2;
    try{if(args.length>1)speed=Integer.parseInt(args[1]);}catch(NumberFormatException e){speed=0;}
    if(speed<1||speed>5){p.sendMessage("/pet fly [1-5 | off]");return;}
    if(!r.surveying){r.oldSpeed=p.getFlySpeed();r.allowed=p.getAllowFlight();r.airborne=p.isFlying();}
    r.surveying=true;p.setAllowFlight(true);p.setFlying(true);p.setFlySpeed(speed*.10f);
    toast(p,"Flight "+speed+"/5 • /pet fly off");
 }
 int colorIndex(String kind,String value){
    String[] names=colorsFor(kind);
    try{int n=Integer.parseInt(value)-1;return n>=0&&n<names.length?n:-1;}
    catch(NumberFormatException ignored){}
    for(int i=0;i<names.length;i++)if(names[i].equalsIgnoreCase(value))return i;
    return -1;
 }
 void listColors(CommandSender sender,String kind,String command){
    String[] names=colorsFor(kind);
    sender.sendMessage("§e"+kind+" colors:");
    for(int i=0;i<names.length;i++)sender.sendMessage("§f"+(i+1)+". "+names[i]);
    sender.sendMessage("§7"+command+" <number>");
 }
 void resetPet(Player p){
    Run r=users.get(p);
    if(chosen(p))put(p,"petInitialized",1);
    arcade.cancel(p);exit(p);r.dev=0;r.testColor=-1;r.testWear=null;
    // Only avatar selection is cleared. Never clear the profile, room, or inventory backup.
    put(p,"species",null);put(p,"color",null);
    r.kind="RABBIT";r.preview=-1;r.spinStart=-1;r.pickerTicket++;
    lobby(p);saveConfig();choose(p);
    p.sendMessage("§aPet selection reset. Progress, room, Acorns and outfits are safe.");
 }
 public boolean onCommand(CommandSender sender,Command c,String label,String[] args){
    if(args.length>0&&args[0].equalsIgnoreCase("animals")){
        for(int i=0;i<pets.length;i++)sender.sendMessage("§e"+pets[i]+" §7• "+abilities[i]+" • "+String.join(", ",colorsFor(pets[i])));
        return true;
    }
    if(args.length>0&&args[0].equalsIgnoreCase("reset")){
        if(!(sender instanceof Player who?designer(who):sender.isOp())){sender.sendMessage("§cOnly staff can reset an animal.");return true;}
        Player target=args.length==1&&sender instanceof Player self?self:args.length==2?Bukkit.getPlayerExact(args[1]):null;
        if(target==null||!users.containsKey(target)){sender.sendMessage("§e/pet reset [online player]");return true;}
        resetPet(target);if(sender!=target)sender.sendMessage("§aPet selector reopened for "+target.getName());return true;
    }
    if(args.length>0&&args[0].equalsIgnoreCase("newplayer")){
        // staff test: replay the whole first-time experience (animal picker, island tour, room tour). Progress stays.
        if(!(sender instanceof Player who?designer(who):sender.isOp())){sender.sendMessage("§cOnly staff can do that.");return true;}
        Player target=args.length==1&&sender instanceof Player self?self:args.length==2?Bukkit.getPlayerExact(args[1]):null;
        if(target==null||!users.containsKey(target)){sender.sendMessage("§e/pet newplayer [online player]");return true;}
        put(target,"tutorial",0);put(target,"homeTour",0);
        resetPet(target);target.sendMessage("§aStarting fresh like a new player • your progress, room and Acorns are safe.");return true;
    }
    if(args.length>0&&args[0].equalsIgnoreCase("recolor")&&sender instanceof Player p&&users.containsKey(p)){
        Run r=users.get(p);
        if(!chosen(p)||r.match!=null||r.ride>=0||r.mirror){p.sendMessage("§eChoose an animal or leave the game and fitting room first.");return true;}
        String kind=r.dev>0?r.kind:getConfig().getString(k(p)+"species","RABBIT");
        if(args.length==1){listColors(p,kind,"/pet recolor");return true;}
        int n=colorIndex(kind,String.join(" ",Arrays.copyOfRange(args,1,args.length)));
        if(n<0){listColors(p,kind,"/pet recolor");return true;}
        if(r.dev>0)r.testColor=n;else{put(p,"color",n);saveConfig();}
        pet(p,r);p.sendMessage("§a"+kind+" • "+colorsFor(kind)[n]);return true;
    }
    if(args.length>0&&Set.of("season","defend","dev","fly","build").contains(args[0].toLowerCase(Locale.ROOT))&&!(sender instanceof Player who?designer(who):sender.isOp())){
        sender.sendMessage("§cRequires an operator or the authenticated snqpe account on an online-mode server.");return true;
    }
    if(args.length>0&&args[0].equalsIgnoreCase("season")){
        int n=args.length==2?Plaza.seasons.indexOf(args[1].toLowerCase(Locale.ROOT)):-1;
        if(n<0){sender.sendMessage("/pet season blossom | harvest | frost");return true;}
        plaza.theme(n);getConfig().set("festival",Plaza.seasons.get(n));saveConfig();
        sender.sendMessage("Festival colors applied • "+Plaza.seasons.get(n));return true;
    }
    if(sender instanceof Player p&&users.containsKey(p)&&args.length>0){
        if(args[0].equalsIgnoreCase("choose")){
            if(!chosen(p))choose(p);else p.sendMessage("§eYour animal is already saved.");
            return true;
        }
        if(args[0].equalsIgnoreCase("pack")){
            if((Boolean.getBoolean("petcraft.manualPack")||getConfig().getBoolean("manual-pack",false))){applyPack(p,true);p.sendMessage("§aGrove models enabled.");}
            else welcomePack(p);
            return true;
        }
        if(args[0].equalsIgnoreCase("fly")){survey(p,users.get(p),args);return true;}
        if(args[0].equalsIgnoreCase("build")){builderMode(p);return true;}
        if(args[0].equalsIgnoreCase("view")){toggleView(p);return true;}
        if(args[0].equalsIgnoreCase("dev")&&designer(p)){
            Run r=users.get(p);
            if(!chosen(p)||r.match!=null||r.mirror){p.sendMessage("Leave the match or wardrobe and choose your animal first.");return true;}
            if(args.length>1&&args[1].equalsIgnoreCase("off")){r.dev=0;r.testColor=-1;restoreSpecies(p,r);}
            else if(args.length>=2&&Arrays.asList(pets).contains(args[1].toUpperCase(Locale.ROOT))){
                String species=args[1].toUpperCase(Locale.ROOT);
                int color=args.length>2?colorIndex(species,String.join(" ",Arrays.copyOfRange(args,2,args.length))):0;
                if(color<0){listColors(p,species,"/pet dev "+species);return true;}
                if(r.dev==0){r.testWear=worn(p);r.dev=10;}
                r.kind=species;r.testColor=color;put(p,"showAnimal",1);r.clipped=false;p.sendMessage("§aModel visible • F5 for third person • /pet view to hide");
            }
            else{
                int level=10;
                try{if(args.length>1)level=Integer.parseInt(args[1]);}catch(NumberFormatException ex){p.sendMessage("/pet dev [1-100 | off]");return true;}
                if(r.dev==0)r.testWear=worn(p);
                r.dev=Math.max(1,Math.min(100,level));
            }
            bar(p);pet(p,r);p.sendExperienceChange(0f,stat(p,"acorns"));
            p.sendMessage(r.dev>0?"§eTest level "+r.dev+" • all outfits and furniture • /pet dev off":"§aTest mode off");return true;
        }
    }
    if(args.length==1&&args[0].equalsIgnoreCase("defend")){
        sender.sendMessage(watch.start()?"Heartwood defense started":"Requires a chosen animal near the plaza and no active event or curse");return true;
    }
    if(args.length>0){sender.sendMessage("§eUse /pet, /pet animals, /pet recolor, /pet view or /pet pack. Staff: /pet reset, /pet newplayer, /pet dev <animal> [color].");return true;}
    if(sender instanceof Player p&&users.containsKey(p))book(p);return true;
 }
 void tick(){
    t++;if(t%100==0&&dirty){saveConfig();dirty=false;}
    if(t%2==0)arcade.tick();
    carnival.tick();themes.tick();cafe.tick();funpark.tick();art.tickAll();bots.tick();tutorial.tick();
    village.tick();swings.tick();commons.tick();watch.tick();nest.music();if(t%10==0)nest.lighting();makeover.spin();makeover.sanctuaryTick();
    for(Player p:new ArrayList<>(users.keySet())){
        Run r=users.get(p);Location l=p.getLocation();
        int food=meter(r.ready-t,r.recharge);
        if(p.getFoodLevel()!=food)p.setFoodLevel(food);
        if(l.getWorld()!=w||l.getY()<55){
            lobby(p);continue;
        }
        if(r.home==null&&r.match==null&&t%20==0&&Wilds.shore(l.getBlockX(),l.getBlockZ())<36)toast(p,Wilds.channel(l.getBlockX(),l.getBlockZ())<13?"Waterfall bridge • play the note block":"Sky edge • falling returns you to the tree");
        if(r.surveying&&(!designer(p)||r.match!=null||r.flat||r.mirror||r.ride>=0||r.seat!=null))landSurvey(p,r);
        if(r.dev>0&&!designer(p)){r.dev=0;restoreSpecies(p,r);if(r.mirror)style(p,8);else pet(p,r);}
        if(!r.surveying&&r.match==null&&l.getY()<109&&Math.abs(l.getX()+63.5)<31.5&&Math.abs(l.getZ()-.5)<21.5){
            travel(p,at(-29,0,2));toast(p,"Spectator seats along the sidelines • right-click referee");continue;
        }
        if(r.home!=null){
            Player owner=Bukkit.getPlayer(r.home);
            if(owner==null||!users.containsKey(owner)||!village.inside(l,r.side)){lobby(p);continue;}
        }
        if(!r.flat&&village.inside(l,-1)){lobby(p);continue;}
        if(r.flat&&t%20==0){
            if(r.edit>=0&&!builder(p))nest.done(p,r);
            if(t%60==0)paint(p);
            if(r.wheel==null&&r.edit>=0&&builder(p)&&(r.quote<0||t>r.quoteUntil)&&t>=r.delay)nest.hint(p,r);
        }
        if(r.mirror&&chosen(p)&&l.distanceSquared(r.anchor)>1){style(p,8);continue;}
        if(!p.isInvisible())p.setInvisible(true);
        if(r.seat!=null&&(!r.seat.isValid()||!r.seat.equals(p.getVehicle())))stand(r);
        if(r.avatar==null||!r.avatar.isValid()||r.resting!=(r.seat!=null)
           ||r.mob!=null&&!r.mob.isValid())pet(p,r);
        // Self-heal: the model must stay mounted, near you and visible. Re-measure the seat now and then.
        if(t%200==Math.floorMod(p.getEntityId(),200)&&r.avatar!=null){
            boolean free=r.mirror||r.seat!=null||r.ride>=0;
            if(!free&&(r.avatar.getVehicle()!=p||r.avatar.getLocation().distanceSquared(l)>9))pet(p,r);
            else{r.seatHeight=0;refresh(p);}
        }
        boolean clip=!r.mirror&&stat(p,"showAnimal")==0;
        if(clip!=r.clipped){r.clipped=clip;visibility(p,p);}
        if(t%10==0){int acorns=stat(p,"acorns");if(p.getLevel()!=acorns||t%100==0){p.setLevel(acorns);p.setExp(0);p.sendExperienceChange(0f,acorns);}}   // Acorns show as the green number above the hotbar
        if(r.flat){nest.seatedTick(p,r);if(t%3==0)nest.roomMotion(r);if(t%5==0){nest.drapeMotion(p,r);nest.atticTitle(p);}}
        Location pose=body(p);
        r.walking=r.last!=null&&l.distanceSquared(r.last)>.0025;trail(p,r,l);r.last=l;
        animate(p,r,pose);

        if(t%4==0&&(r.wheel!=null||!builder(p)||r.seat!=null||r.edit<0||p.getInventory().getHeldItemSlot()!=0))r.sample.clear();
        if(r.wheel==null&&r.flat&&builder(p)&&r.seat==null&&r.edit>=0&&p.getInventory().getHeldItemSlot()==0&&t%4==0)aimDecor(p,false,true);
        if(t%5==0)life.tick(p,r);
        if(r.flat&&t%4==0)nest.swim(r);
        if(r.flat&&t%10==0)nest.bubbles(p,r);
        plaza.tick(p,r);if(r.wheel!=null)wheel.tick(p,r);if(r.closet!=null)closet.tick(p,r);makeover.ambience(p,r);guideTick(p,r);if(r.flat&&t%8==0)for(Rig cell:r.decor.cells.values())if(!cell.legacyMat&&!cell.parts.isEmpty()&&Nest.index(cell.tile)==4)makeover.steam(p,cell.parts.get(0).getLocation(),cell.parts.get(0).getLocation().getYaw());if(t%10==0)caves.footing(p);if(t%20==0)caves.wake(p);
        if(t%10==0&&r.ride<0&&r.match==null&&r.home==null&&!r.mirror&&chosen(p)&&!festival.active.containsKey(p)&&!festival.vault.contains(p))explore(p,r,l);
        if(t%3==0&&r.hunt!=null||t%20==0)archive.tick(p,r);
        festival.tick(p,r,l);
    }
 }
 void login(Player p){
    if(users.containsKey(p))return;
    if(!getConfig().getBoolean(k(p)+"stored")){
        var original=p.getInventory().getContents();
        for(int i=0;i<original.length;i++)put(p,"bag."+i,original[i]);
        put(p,"stored",true);put(p,"originalMode",p.getGameMode().name());saveConfig();
        var disk=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(new java.io.File(getDataFolder(),"config.yml"));
        if(!disk.getBoolean(k(p)+"stored")){put(p,"stored",false);p.kickPlayer("Inventory backup failed");return;}
        for(int i=0;i<original.length;i++)if(!Objects.equals(original[i],disk.getItemStack(k(p)+"bag."+i))){
            put(p,"stored",false);p.kickPlayer("Inventory backup mismatch");return;
        }
    }
    if(!getConfig().contains(k(p)+"showAnimal"))put(p,"showAnimal",1);
    Run r=new Run();users.put(p,r);r.clipped=stat(p,"showAnimal")==0;r.kind=getConfig().getString(k(p)+"species","RABBIT");
    if(chosen(p))commons.number(p);
    models.addEntry(p.getName());p.setInvisible(true);p.setCollidable(false);p.setFoodLevel(20);p.getAttribute(Attribute.SCALE).setBaseValue(.57);
    if(!chosen(p)){
        schedulePicker(p,r,160);
        p.sendMessage("§eChoose your animal after the pack loads. Use /pet to reopen the picker.");
    }
    lobby(p);
    for(var entry:users.entrySet())if(entry.getKey()!=p&&entry.getValue().mob==null){
        Run peer=entry.getValue();
        plainAnimal(entry.getKey(),peer,body(entry.getKey()),Math.max(0,Math.min(tone(entry.getKey(),peer),colorsFor(peer.kind).length-1)));
        visibility(p,entry.getKey());
    }
    welcomePack(p);
    p.setPlayerListHeaderFooter("§6§lPETCRAFT §d✦ Wondergrove","§fExplore • Decorate • Play");

    if(designer(p))p.sendMessage("§bIsland inspection • /pet fly [1–5] • /pet fly off • /pet dev 10");
 }
 @EventHandler public void capacity(PlayerLoginEvent e){
    int cap=getConfig().getInt("player-limit",0);
    if(cap>0&&Bukkit.getOnlinePlayers().size()>=cap&&e.getResult()==PlayerLoginEvent.Result.ALLOWED)
        e.disallow(PlayerLoginEvent.Result.KICK_FULL,"The tree is full. Please try again when a place opens.");
 }
 @EventHandler public void join(PlayerJoinEvent e){login(e.getPlayer());}
 void leave(Player p){
    Run r=users.get(p);if(r==null)return;
    sideBoards.remove(p.getUniqueId());art.leave(p,false);wheel.clear(p,r);closet.clear(r);nest.depart(p,r);festival.cancel(p);festival.invites.remove(p);archive.clear(r);life.remove(r);if(r.flat)nest.finish(p,true);landSurvey(p,r);plaza.close(r);plaza.silence(r);p.sendExperienceChange(p.getExp(),p.getLevel());
    if(r.ride>=0)village.unload(p,r);
    adventure.clear(r);stand(r);arcade.cancel(p);if(r.match!=null)r.match.leave(p);
    for(Player viewer:users.keySet())if(viewer!=p){viewer.showEntity(this,p);p.showEntity(this,viewer);}
    for(Player a:new ArrayList<>(users.keySet()))if(a!=p&&p.getUniqueId().equals(users.get(a).home))lobby(a);
    models.removeEntry(p.getName());removePet(r);r.decor.clear();r.sample.clear();r.drape.clear();dressed.remove(p.getUniqueId());users.remove(p);
    ItemStack[] restored=new ItemStack[p.getInventory().getSize()];
    for(int i=0;i<restored.length;i++)restored[i]=getConfig().getItemStack(k(p)+"bag."+i);
    p.getInventory().setContents(restored);put(p,"stored",false);
    p.setGameMode(GameMode.valueOf(getConfig().getString(k(p)+"originalMode","SURVIVAL")));
    p.setPlayerListHeaderFooter("","");p.resetPlayerTime();p.resetPlayerWeather();p.setInvisible(false);p.setCollidable(true);p.getAttribute(Attribute.SCALE).setBaseValue(1);saveConfig();
 }
 @EventHandler public void quit(PlayerQuitEvent e){leave(e.getPlayer());}
 public void onDisable(){
    for(Player p:new ArrayList<>(users.keySet()))leave(p);
    art.stop();
    for(var desk:archive.desks)desk.clear();for(var fish:commons.schools.values())fish.remove();watch.cleanup();watch.stop();nest.clearLights();village.stop();swings.stop();festival.close();for(Entity e:props)e.remove();
    for(Entity e:guides)if(e!=null)e.remove();for(Entity e:caps)if(e!=null)e.remove();
    for(Arcade.Match m:arcade.live)for(Entity e:m.parts)e.remove();
    if(w!=null)w.removePluginChunkTickets(this);saveConfig();
 }
 static final int WORLD_GEN=18;
 public void onEnable(){
    try(var in=getResource("petcraft-icon.png")){
        if(in!=null)brandIcon=Bukkit.loadServerIcon(javax.imageio.ImageIO.read(in));
    }catch(Exception ex){getLogger().warning("PetCraft icon: "+ex.getMessage());}

    if(getConfig().getInt("freshStart")!=WORLD_GEN){
        // fresh start for 5.9: a brand-new island and everyone begins again at the animal picker
        for(String key:new ArrayList<>(getConfig().getKeys(false)))if(!key.equals("player-limit"))getConfig().set(key,null);
        getConfig().set("freshStart",WORLD_GEN);saveConfig();getLogger().info("PetCraft fresh start: new world heartwood_sky"+WORLD_GEN+" and fresh player data");
    }
    if(!getConfig().contains("player-limit")){getConfig().set("player-limit",0);saveConfig();}
    watch.until=getConfig().getLong("sillyUntil",0);flipUntil=getConfig().getLong("flipUntil",0);
    Wilds wild=new Wilds();land.prepare(wild);
    w=new WorldCreator("heartwood_sky"+WORLD_GEN).generator(wild).biomeProvider(new SkyColors()).generateStructures(false).createWorld();
    getCommand("room").setExecutor(commons);chart=new IslandChart(this);w.setSpawnLocation(0,100,6);
    w.setGameRule(GameRule.DO_FIRE_TICK,false);
    w.setGameRule(GameRule.DO_MOB_LOOT,false);
    w.setGameRule(GameRule.DO_MOB_SPAWNING,false);w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,true);
    w.setGameRule(GameRule.DO_WEATHER_CYCLE,false);w.setGameRule(GameRule.RANDOM_TICK_SPEED,0);w.setStorm(false);w.setThundering(false);w.setDifficulty(Difficulty.EASY);
    var board=Bukkit.getScoreboardManager().getMainScoreboard();models=board.getTeam("heartwood");
    if(models==null)models=board.registerNewTeam("heartwood");
    models.setCanSeeFriendlyInvisibles(false);
    var flips=board.getTeam("pcTumble");if(flips==null)flips=board.registerNewTeam("pcTumble");
    flips.setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY,org.bukkit.scoreboard.Team.OptionStatus.NEVER);
    for(String id:new ArrayList<>(flips.getEntries()))flips.removeEntry(id);
    models.setOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE,org.bukkit.scoreboard.Team.OptionStatus.NEVER);
    for(String id:new ArrayList<>(models.getEntries()))models.removeEntry(id);
    try{torso=LivingEntity.class.getMethod("setBodyYaw",float.class);}catch(NoSuchMethodException ignored){}
    initCarry();
    w.addPluginChunkTicket(0,2,this);
    for(int i=-2;i<=7;i++)for(int j=0;j<=1;j++)w.addPluginChunkTicket(i,j,this);
    land.build();nest.cleanStaleLights();for(Chunk ch:w.getLoadedChunks())polishIslandChunk(ch);adventure.pedestals();festival.start();life.build();arcade.setup();carnival.build();cafe.build();funpark.build();art.build();village.start();plaza.start();makeover.decor();makeover.carousel();makeover.park();swings.start();Bukkit.getPluginManager().registerEvents(plaza,this);
    Bukkit.getPluginManager().registerEvents(village,this);
    Bukkit.getPluginManager().registerEvents(this,this);Bukkit.getScheduler().runTaskTimer(this,this::tick,1,1);

    for(Player p:Bukkit.getOnlinePlayers())login(p);
    new Giants(this).start();
 }
}








