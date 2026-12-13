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
 int t;

 final Map<Player,Run> users=new LinkedHashMap<>();
 final List<Entity> props=new ArrayList<>();
 org.bukkit.scoreboard.Team models;
 Landscape land=new Landscape(this);
 Arcade arcade=new Arcade(this);
 RootWatch watch=new RootWatch(this);
 Adventure adventure=new Adventure(this);
 Village village=new Village(this);
 class Run {
    String kind="RABBIT";int preview=-1,angle,ready,hop=-20,mode,queued=-1,edit,page,delay;
    boolean clipped;boolean mirror,attached,fallback,flat,resting;int ride=-1,boarded,tryOn=-1;int trail=-1;
    Location last,anchor;
    LivingEntity mob; Rig rig=new Rig(),decor=new Rig();int side,seatIndex;List<ItemDisplay> outfit=new ArrayList<>();
    ItemDisplay left,right,held;Material hand; Inventory panel;
    UUID home,invite,partyInvite,leader;
    int inviteUntil,partyUntil;
    Set<UUID> builders=new HashSet<>();
    Map<Integer,Runnable> buttons=new HashMap<>();
    Arcade.Match match;
    Rabbit kit;int race,gaze;ArmorStand seat;FishHook hook;int[] goal;int area=-1,trip;
 }
 String k(Player p){return "heartwoodPlayers."+p.getUniqueId()+".";}
 int stat(Player p,String name){return getConfig().getInt(k(p)+name);}
 void put(Player p,String name,Object value){getConfig().set(k(p)+name,value);dirty=true;}
 boolean chosen(Player p){return getConfig().contains(k(p)+"species");}
 int tone(Player p,Run r){return r.preview>=0?r.preview:stat(p,"color");}
 boolean dirty;
 void removePet(Run r){
    for(var d:r.outfit)d.remove();r.outfit.clear();r.left=r.right=r.held=null;r.hand=null;
    r.attached=false;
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
    d.setText(text);d.setBillboard(Display.Billboard.CENTER);d.setPersistent(false);props.add(d);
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
    final List<BlockDisplay> parts=new ArrayList<>();
    Player only;
    Location last;
    boolean walking;
    final Map<Integer,Rig> cells=new HashMap<>();
    Material tile;
    void add(Location l,Material m,double x,double y,double z,double width,double height,double length){
        BlockDisplay d=l.getWorld().spawn(l,BlockDisplay.class,e->e.setVisibleByDefault(only==null));
        if(only!=null)only.showEntity(Hop.this,d);
        d.setPersistent(false);d.setTeleportDuration(2);d.setBlock(m.createBlockData());
        var tr=d.getTransformation();
        tr.getTranslation().set((float)(x-width/2),(float)y,(float)(z-length/2));
        tr.getScale().set((float)width,(float)height,(float)length);d.setTransformation(tr);
        d.setViewRange(.7f);parts.add(d);
    }
    void clear(){for(var cell:cells.values())cell.clear();cells.clear();for(var d:parts)d.remove();parts.clear();last=null;}
    void follow(Location l,boolean ground,int tick){
        l=l.clone();l.setPitch(0);
        boolean moving=last!=null&&last.distanceSquared(l)>.0001;
        if(last!=null&&!moving&&!walking&&Math.abs(last.getYaw()-l.getYaw())<1)return;
        walking=moving;last=l.clone();
        for(BlockDisplay d:parts)d.teleport(l);
    }
 }
 // Center on the feet. Looking down or sneaking must never drag the model backward.
 Location body(Player p){
    Location root=p.getLocation();
    root.setPitch(0);
    Run r=users.get(p);
    if(r.mirror){
        if(chosen(p)&&r.anchor!=null){root=r.anchor.clone();root.setPitch(0);}
        root.add(root.getDirection().multiply(1.95)).add(0,.53,0);root.setYaw(root.getYaw()+180+r.angle);
        return root;
    }
    if(r.ride>=0)return village.rider(r).subtract(0,.39,0);
    if(r.seat!=null&&r.seat.isValid()){
        Location rest=r.seat.getLocation().subtract(0,.39,0);
        rest.setYaw(r.flat?r.side*90:0);
        return rest;
    }
    // Small, bounded compensation for client interpolation, based on actual
    // horizontal movement rather than facing. Never extrapolate warps or leaps.
    if(r.last!=null&&r.last.getWorld()==w&&!p.isSneaking()&&!p.isSwimming()){
        double dx=root.getX()-r.last.getX(),dz=root.getZ()-r.last.getZ();
        double speed=Math.hypot(dx,dz);
        if(speed>.003&&speed<.38){
            double lead=Math.min(1.55,.32/speed);
            root.add(dx*lead,0,dz*lead);
        }
    }
    return root;
 }
 // Apartment residents see the village and only their own host's guests.
 boolean canSee(Player viewer,Player owner){
    Run subject=users.get(owner),watcher=users.get(viewer);
    if(subject==null||watcher==null)return false;
    if(viewer==owner)return true;
    if(subject.mirror)return false;
    return !subject.flat||watcher.flat&&subject.home!=null&&subject.home.equals(watcher.home);
 }
 void visibility(Player viewer,Player owner){
    Run r=users.get(owner);if(r==null)return;
    boolean show=canSee(viewer,owner)&&(owner!=viewer||!r.clipped||r.mirror);
    if(viewer!=owner){
        if(show)viewer.showEntity(this,owner);else viewer.hideEntity(this,owner);
    }
    if(r.mob==null)return;
    if(show)viewer.showEntity(this,r.mob);else viewer.hideEntity(this,r.mob);
    for(BlockDisplay d:r.rig.parts)if(show)viewer.showEntity(this,d);else viewer.hideEntity(this,d);
    for(ItemDisplay d:r.outfit)if(show&&dressed.contains(viewer.getUniqueId()))viewer.showEntity(this,d);else viewer.hideEntity(this,d);
 }
 void refresh(Player owner){
    for(Player a:users.keySet()){
        visibility(a,owner);
        if(a!=owner)visibility(owner,a);
    }
 }
 void pet(Player p,Run r){
    removePet(r);
    Rig a=r.rig;a.clear();Location l=body(p);
    LivingEntity m=(LivingEntity)w.spawnEntity(l,EntityType.valueOf(r.kind));r.mob=m;
    models.addEntry(m.getUniqueId().toString());
    m.setAI(false);m.setGravity(false);m.setSilent(true);m.setInvulnerable(true);m.setCollidable(false);
    m.setPersistent(false);m.setRemoveWhenFarAway(false);m.setCanPickupItems(false);
    double scale=switch(r.kind){
        case "FROG"->.97;case "RABBIT"->.76;case "CHICKEN"->.73;case "CAT"->.74;default->.61;
    };
    m.getAttribute(Attribute.SCALE).setBaseValue(scale);
    m.setRotation(l.getYaw(),0);
    if(m instanceof Ageable adult)adult.setAdult();
    dress(p,r,l);
    refresh(p);
    Bukkit.getScheduler().runTaskLater(this,()->{if(users.get(p)==r&&r.mob==m)refresh(p);},3);
 }
 List<Display> parts(Run r){
    List<Display> all=new ArrayList<>(r.outfit);all.addAll(r.rig.parts);return all;
 }
 // Paper 1.21.4 keeps the model's display passengers through movement.
 // Spigot-compatible fallback uses the living entity's three-tick interpolation.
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
 void attach(Run r){
    LivingEntity animal=r.mob;
    for(Display part:parts(r))part.setTeleportDuration(3);
    if(r.fallback||carry==null||parts(r).isEmpty())return;
    for(Display part:parts(r)){
        if(!animal.addPassenger(part)){
            for(Display d:parts(r))d.leaveVehicle();
            return;
        }
    }
    // Use the same rotation interpolation as the living model, even when mounted.
    r.attached=true;
    Bukkit.getScheduler().runTaskLater(this,()->{
        if(r.mob!=animal||!r.attached||!animal.isValid())return;
        for(Display part:parts(r)){
            var tr=part.getTransformation();
            float shift=(float)(animal.getLocation().getY()-part.getLocation().getY());
            if(Math.abs(shift)<1.6)tr.getTranslation().add(0,shift,0);
            part.setTransformation(tr);
        }
    },2);
 }
 void followPet(Player p,Run r,Location pose){
    if(r.attached){
        try{
            if(Boolean.TRUE.equals(carry.invoke(r.mob,pose,flags))){
                r.mob.setRotation(pose.getYaw(),0);
                for(Display d:parts(r))d.setRotation(pose.getYaw(),0);
                return;
            }
        }catch(ReflectiveOperationException|RuntimeException ignored){}
        r.fallback=true;pet(p,r);return;
    }
    r.mob.teleport(pose);r.mob.setRotation(pose.getYaw(),0);r.rig.follow(pose,false,t);for(var d:r.outfit)d.teleport(pose);
 }
 static final String PACK="c5fb0f4d072c062e9178edd9dab68c3fbf4627bf";
 static final UUID PACK_ID=UUID.nameUUIDFromBytes(PACK.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
 final Set<UUID> dressed=new HashSet<>();
 void welcomePack(Player p){
    p.setResourcePack(PACK_ID,"https://raw.githubusercontent.com/AstroValex/PetCraft/main/Grove-2.zip",HexFormat.of().parseHex(PACK),"PetCraft • animal accessories and controls",false);
 }
 @EventHandler public void status(PlayerResourcePackStatusEvent e){
    if(!PACK_ID.equals(e.getID()))return;
    if(e.getStatus().name().equals("ACCEPTED")||e.getStatus().name().equals("DOWNLOADED"))return;
    Player p=e.getPlayer();
    boolean ok=e.getStatus()==PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED;
    if(ok)dressed.add(p.getUniqueId());else dressed.remove(p.getUniqueId());

    Run current=users.get(p);
    if(current!=null){
        bar(p);
        if(ok)pet(p,current);
        else p.sendMessage("§eAccept the PetCraft pack to see outfits. Open Wardrobe to retry.");
    }
    for(ItemDisplay d:caps)if(d!=null&&d.isValid()){if(ok)p.showEntity(this,d);else p.hideEntity(this,d);}
    if(current!=null)refresh(p);
 }
 void piece(Run r,Location l,String name,double x,double y,double z,double scale){
    ItemStack it=new ItemStack(Material.PAPER);
    var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft",name));it.setItemMeta(meta);
    ItemDisplay d=w.spawn(l,ItemDisplay.class,e->{
        e.setPersistent(false);e.setVisibleByDefault(false);e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        e.setItemStack(it);e.setTeleportDuration(2);e.setInterpolationDuration(0);e.setViewRange(1.15f);e.setBrightness(new Display.Brightness(13,15));
        var tr=e.getTransformation();tr.getTranslation().set((float)x,(float)y,(float)z);
        tr.getRightRotation().rotationY((float)Math.PI);tr.getScale().set((float)scale);if(name.startsWith("coat_"))tr.getScale().set((float)scale,1,1);e.setTransformation(tr);
    });
    r.outfit.add(d);

    if(r.resting&&(name.startsWith("coat_")||name.startsWith("winter_"))&&r.mob instanceof Sittable){
        var tr=d.getTransformation();tr.getLeftRotation().rotationX(r.mob instanceof Cat?-.68f:-.47f);
        tr.getScale().z*=.86f;d.setTransformation(tr);
    }
    if(name.endsWith("left")||name.endsWith("right"))d.setInterpolationDuration(3);
    if(name.endsWith("left"))r.left=d;
    if(name.endsWith("right"))r.right=d;
 }
 void syncHand(Player p,Run r){
    if(r.held==null)return;
    Material type=dressed.contains(p.getUniqueId())&&r.seat==null?p.getInventory().getItemInMainHand().getType():AIR;
    if(type==r.hand)return;
    r.hand=type;
    r.held.setItemStack(new ItemStack(type));
 }
 void flutter(Player p,Run r){
    if(r.left==null||t%3!=0)return;
    boolean flying=r.seat==null&&!r.mirror&&(!p.isOnGround()||p.isSprinting());
    float lift=(float)(r.resting?.07+.025*Math.sin(t*.14):flying?.47+.36*Math.sin(t*.44):.14+.08*Math.sin(t*.16));
    for(int s:new int[]{-1,1}){
        ItemDisplay d=s<0?r.left:r.right;
        var tr=d.getTransformation();
        tr.getLeftRotation().rotationZ(s*lift).rotateX(flying?.10f:-.34f);
        d.setInterpolationDelay(0);d.setTransformation(tr);
    }
 }
 static String[] colorsFor(String kind){
    return switch(kind){
      case "FROG" -> new String[]{"Temperate","Warm","Cold"};
      case "RABBIT" -> new String[]{"Brown","White","Black","Gold","Salt and pepper"};
      case "FOX" -> new String[]{"Red","Snow"};
      case "WOLF" -> new String[]{"Pale","Snowy","Black","Rusty","Ashen"};
      case "CAT" -> new String[]{"Tabby","Red","Siamese","Calico","White","All black"};
      default -> new String[]{"Rose scarf","Mint scarf","Honey scarf","Sky scarf","Lilac scarf"};
    };
 }
 static Material swatch(String label){
    return switch(label){
       case "Red","Temperate","Rusty"->ORANGE_DYE;
       case "Black","All black"->BLACK_DYE;
       case "Warm","White","Snowy","Snow"->WHITE_DYE;
       case "Cold","Mint scarf"->LIME_DYE;
       case "Rose scarf"->PINK_DYE;
       case "Gold","Honey scarf","Calico"->YELLOW_DYE;
       case "Sky scarf"->LIGHT_BLUE_DYE;
       case "Lilac scarf"->PURPLE_DYE;
       case "Brown","Tabby"->BROWN_DYE;
       case "Siamese","Ashen"->GRAY_DYE;
       default->LIGHT_GRAY_DYE;
    };
 }
 void dress(Player p,Run r,Location l){
    int i=Math.max(0,Math.min(tone(p,r),colorsFor(r.kind).length-1));
    var m=r.mob;
    if(m instanceof Frog f)f.setVariant(new Frog.Variant[]{Frog.Variant.TEMPERATE,Frog.Variant.WARM,Frog.Variant.COLD}[i]);
    if(m instanceof Rabbit b)b.setRabbitType(new Rabbit.Type[]{Rabbit.Type.BROWN,Rabbit.Type.WHITE,Rabbit.Type.BLACK,Rabbit.Type.GOLD,Rabbit.Type.SALT_AND_PEPPER}[i]);
    if(m instanceof Fox f)f.setFoxType(i==0?Fox.Type.RED:Fox.Type.SNOW);
    if(m instanceof Wolf a)a.setVariant(new Wolf.Variant[]{Wolf.Variant.PALE,Wolf.Variant.SNOWY,Wolf.Variant.BLACK,Wolf.Variant.RUSTY,Wolf.Variant.ASHEN}[i]);
    if(m instanceof Cat c)c.setCatType(new Cat.Type[]{Cat.Type.TABBY,Cat.Type.RED,Cat.Type.SIAMESE,Cat.Type.CALICO,Cat.Type.WHITE,Cat.Type.ALL_BLACK}[i]);
    Fit f=Fit.of(r.kind);
    r.resting=r.seat!=null;
    if(r.resting&&m instanceof Sittable sitter){
        sitter.setSitting(true);
        if(m instanceof Cat)f=new Fit(f.crown+.15,f.face-.05,f.eye+.15,f.back+.048,f.hat,f.headZ-.05,f.size);
        if(m instanceof Wolf)f=new Fit(f.crown+.007,f.face-.012,f.eye+.007,f.back-.02,f.hat,f.headZ-.012,f.size);
    }
    if(m instanceof Chicken||m instanceof Pig){
        Material cloth=new Material[]{PINK_CONCRETE,LIME_CONCRETE,YELLOW_CONCRETE,LIGHT_BLUE_CONCRETE,PURPLE_CONCRETE}[i];
        double width=m instanceof Chicken?.231:.358;
        r.rig.add(l,cloth,0,f.back-.041,f.face*.6,width,.052,.135);
        r.rig.add(l,cloth,width/2,f.back-.09,f.face*.55,.056,.10,.096);
    }
    accessories(p,r,l,f);
    if(!r.mirror&&chosen(p)){
        piece(r,l,"feather",-.095,Math.max(.16,f.eye-.115),f.face+.076,.22);
        r.held=r.outfit.get(r.outfit.size()-1);syncHand(p,r);
    }
    attach(r);
 }
 static final String[] pets={"RABBIT","CAT","FOX","WOLF","FROG","PIG","CHICKEN"};
 static final String[] abilities={"Double jump","Pounce","Dash","Pack sprint","High leap","Charge","Glide"};
 static final String[] styles={"Starlight hat","Moon shades","Berry jacket","Firefly wings","Daisy","Emerald crown","Toadstool cap","Sun halo","Rose lenses","Winter coat","Orchid wings","Petal trail","Soul trail","Tiny sprout","Bumble wings","Spore trail","Geode crown","Glacier wings","Stardust trail","Lotus bonnet"};
 static final int[] prices={65,40,75,0,0,95,55,85,60,80,120,45,75,0,0,0,0,0,0,0};
 static final Material[] icons={AMETHYST_SHARD,SPYGLASS,LEATHER_CHESTPLATE,ELYTRA,OXEYE_DAISY,GOLDEN_HELMET,RED_MUSHROOM,SUNFLOWER,PINK_DYE,LEATHER_CHESTPLATE,ELYTRA,CHERRY_LEAVES,SOUL_LANTERN,OAK_SAPLING,HONEYCOMB,SPORE_BLOSSOM,AMETHYST_CLUSTER,BLUE_ICE,NETHER_STAR,LILY_PAD};
 static final String[] modelsByStyle={"nightcap","shades_","coat_","left","flower","royal","cap","halo","rose_","winter_","orchid_left",null,null,"sprout","bee_left",null,"crystal","frost_left",null,"lotus"};
 static final int[] category={0,1,2,3,4,0,0,0,1,2,3,5,5,0,3,5,0,3,5,0};
 static final String[] groups={"Head","Eyes","Coat","Wings","Flower","Trail"};
 String model(Run r,int i){
    String m=modelsByStyle[i];return m!=null&&m.endsWith("_")?m+r.kind.toLowerCase(Locale.ROOT):m;
 }
 int toggle(int mask,int i){
    if((mask&(1<<i))!=0)return mask&~(1<<i);
    for(int n=0;n<styles.length;n++)if(category[n]==category[i])mask&=~(1<<n);
    return mask|(1<<i);
 }
 void accessories(Player p,Run r,Location l,Fit f){
    int wear=stat(p,"wear");
    if(r.mirror&&r.tryOn>=0)wear=toggle(wear,r.tryOn);
    r.trail=-1;
    for(int i=0;i<styles.length;i++)if((wear&(1<<i))!=0){
        String m=model(r,i);
        switch(category[i]){
            case 0 -> piece(r,l,m,0,f.crown,f.headZ,f.hat);
            case 1 -> piece(r,l,m,0,f.eye,f.face,1);
            case 2 -> piece(r,l,m,0,f.back,-.037,1);
            case 3 -> {
                piece(r,l,m,-.036,f.back+.02,-.02,f.size*.57);
                piece(r,l,m.replace("left","right"),.036,f.back+.02,-.02,f.size*.57);
            }
            case 4 -> piece(r,l,m,f.hat*.32,f.crown-.045,f.headZ+.055,.23);
            case 5 -> r.trail=i;
        }
    }
 }
 void trail(Player p,Run r,Location l){
    if(r.trail<0||r.seat!=null||t%2!=0||r.match!=null||r.flat)return;
    if(!r.mirror&&(r.last==null||r.last.distanceSquared(l)<.001))return;
    var point=r.mirror?body(p):l.clone();
    Particle fx=switch(r.trail){case 11->Particle.CHERRY_LEAVES;case 12->Particle.SOUL_FIRE_FLAME;case 15->Particle.SPORE_BLOSSOM_AIR;default->Particle.END_ROD;};
    point.setPitch(0);
    if(!r.mirror)point.subtract(point.getDirection().multiply(.43));
    Color hue=switch(r.trail){case 11->Color.fromRGB(255,119,186);case 12->Color.AQUA;case 15->Color.LIME;default->Color.fromRGB(196,149,255);};
    for(int side:new int[]{-1,1}){
        double phase=t*.28+side*Math.PI;
        Location mote=point.clone().add(.32*Math.cos(phase),.32+.21*Math.sin(phase),.22*Math.sin(phase));
        w.spawnParticle(Particle.DUST_COLOR_TRANSITION,mote,2,.04,.035,.04,0,new Particle.DustTransition(hue,Color.WHITE,.85f));
        w.spawnParticle(fx,mote,2,.07,.05,.07,.012);
    }
 }
 static final Material[] blocks={OAK_PLANKS,CHERRY_PLANKS,GLASS,BOOKSHELF,SHROOMLIGHT,PINK_WOOL,BRICKS,SPRUCE_STAIRS,CALCITE,BLUE_CARPET,AZALEA_LEAVES,STRIPPED_SPRUCE_WOOD,SEA_LANTERN,RED_WOOL,CHERRY_LEAVES,AMETHYST_BLOCK,QUARTZ_BLOCK,DARK_PRISMARINE,BLUE_ICE,CHERRY_STAIRS,MOSS_BLOCK,BOOKSHELF,END_ROD,PINK_STAINED_GLASS,STONE_BRICKS,CHERRY_SLAB};
 void toast(Player p,String text){
    p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,new net.md_5.bungee.api.chat.TextComponent("§e"+text));
 }
 void earn(Player p,int n){put(p,"acorns",stat(p,"acorns")+n);toast(p,"+"+n+" Acorns");}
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
 void bar(Player p){
    Run r=users.get(p);var bag=p.getInventory();bag.clear();
    if(r.match!=null||r.home!=null)p.setPlayerTime(6000,false);else p.resetPlayerTime();
    p.setGameMode(GameMode.ADVENTURE);
    if(r.mirror&&chosen(p)){
        bag.setItem(0,item(p,LEATHER_CHESTPLATE,"§6Open closet","leather_chestplate"));
        if(r.tryOn>=0)bag.setItem(4,item(p,prices[r.tryOn]>0?GOLD_NUGGET:MAP,
          prices[r.tryOn]>0?"§6Buy & wear • "+prices[r.tryOn]+" Acorns":"§bFind this quest",null));
        bag.setItem(6,item(p,CLOCK,"§bRotate","clock"));bag.setItem(8,item(p,LIME_DYE,"§aDone","lime_dye"));return;
    }
    bag.setItem(0,item(p,FEATHER,"§a"+abilities[Arrays.asList(pets).indexOf(r.kind)],"feather"));
    bag.setItem(1,item(p,BOOK,"§6PetBook • "+stat(p,"acorns")+" Acorns","book"));
    bag.setItem(2,item(p,BUNDLE,"§bBackpack","bundle"));
    if(chosen(p)&&r.home==null&&r.match==null)bag.setItem(3,item(p,FISHING_ROD,"§bFishing • cast into water","fishing_rod"));
    if(builder(p))for(int i=0;i<6;i++){
        Material block=blocks[(r.edit+i)%blocks.length];
        bag.setItem(3+i,item(p,block,"§f"+block.name().replace('_',' '),"build_"+block.name().toLowerCase(Locale.ROOT)));
    }
 }
 void travel(Player p,Location dest){
    Run state=users.get(p);adventure.clear(state);state.trip++;state.last=null;village.release(p,state);stand(state);p.setVelocity(new Vector());p.setFallDistance(0);p.teleport(dest);
 }
 void exit(Player p){
    Run r=users.get(p);p.closeInventory();r.mirror=false;r.tryOn=-1;r.decor.clear();r.home=null;r.flat=false;
    if(r.match!=null)r.match.leave(p);
 }
 void lobby(Player p){
    exit(p);Run r=users.get(p);r.goal=null;r.mode=0;r.preview=-1;
    Location spawn=at(0,0,35);spawn.setYaw(180);spawn.setPitch(-22);travel(p,spawn);bar(p);p.getInventory().setHeldItemSlot(0);pet(p,r);
 }
 int side(Player host){
    if(stat(host,"perch")==0){put(host,"perch",1+java.util.concurrent.ThreadLocalRandom.current().nextInt(4));saveConfig();}
    return stat(host,"perch")-1;
 }
 void home(Player p,Player host){
    if(host==null||!users.containsKey(host))return;
    exit(p);Run r=users.get(p);r.home=host.getUniqueId();r.flat=true;r.side=side(host);r.edit=0;
    refresh(p);
    Location door=at(Wilds.rx(r.side,0,28),66,Wilds.rz(r.side,0,28));
    door.setYaw(r.side*90);door.setPitch(10);travel(p,door);bar(p);pet(p,r);
    paint(p);
    p.sendTitle("§6"+host.getName()+"’s "+new String[]{"Pond","Sunset","Pines","Fairground"}[r.side]+" loft","Backpack • decorate   Amethyst arch • leave",3,54,6);
 }
 void paint(Player p){
    Run r=users.get(p);Set<Integer> old=new HashSet<>(r.decor.cells.keySet());
    if(!r.flat)return;
    Player host=Bukkit.getPlayer(r.home);if(host==null)return;
    var section=getConfig().getConfigurationSection(k(host)+"decor");
    if(section==null){r.decor.clear();return;}
    for(String key:section.getKeys(false)){
        int id=Integer.parseInt(key),u=id%20-8,v=id/20;
        Material m=Material.matchMaterial(section.getString(key,""));
        if(m==null||!m.isBlock())continue;
        old.remove(id);
        Rig cell=r.decor.cells.computeIfAbsent(id,q->new Rig());
        if(cell.tile==m&&cell.parts.stream().allMatch(Entity::isValid))continue;
        cell.clear();cell.tile=m;cell.only=p;
        Location l=at(Wilds.rx(r.side,u,v),66,Wilds.rz(r.side,u,v));
        cell.add(l,m,0,.012,0,1,1,1);
        if(m==BOOKSHELF||m==CHERRY_PLANKS||m==MOSS_BLOCK)
            cell.add(l,m==BOOKSHELF?LANTERN:m==MOSS_BLOCK?FLOWERING_AZALEA:POTTED_CORNFLOWER,0,1.012,0,.92,.92,.92);
    }
    for(int id:old)r.decor.cells.remove(id).clear();
 }
 // Private furniture has no server collision. Trace its visible box before the floor.
 void aimDecor(Player p,boolean erase){
    Run r=users.get(p);
    if(!builder(p)||r.seat!=null||r.mirror||p.getInventory().getHeldItemSlot()<3)return;
    Location eye=p.getEyeLocation();Vector dir=eye.getDirection();
    var hit=p.rayTraceBlocks(5);
    double range=hit==null?5:hit.getHitPosition().distance(eye.toVector());
    var target=hit==null?null:hit.getHitBlock();
    for(Rig cell:r.decor.cells.values()){
        if(cell.parts.isEmpty())continue;
        Location pos=cell.parts.get(0).getLocation();
        double height=cell.parts.size()>1?1.8:cell.tile==BLUE_CARPET?.07:cell.tile==CHERRY_SLAB?.5:1;
        var box=org.bukkit.util.BoundingBox.of(pos.clone().add(0,height/2,0),.5,height/2,.5);
        var cross=box.rayTrace(eye.toVector(),dir,range);
        if(cross!=null){range=cross.getHitPosition().distance(eye.toVector());target=pos.getBlock().getRelative(0,-1,0);}
    }
    decorate(p,target,erase);
 }
 void decorate(Player p,org.bukkit.block.Block b,boolean erase){
    Run r=users.get(p);if(!r.flat||!builder(p)||r.mirror||b==null||t<r.delay)return;
    int slot=p.getInventory().getHeldItemSlot();if(slot<3)return;
    int u=Wilds.rx(-r.side&3,b.getX(),b.getZ()),v=Wilds.rz(-r.side&3,b.getX(),b.getZ());
    if(b.getY()!=165||Math.abs(u)>7||v<25||v>39||!erase&&!b.getRelative(0,1,0).isEmpty()){
        toast(p,"Aim at the floor inside or on the balcony");return;
    }
    Player host=Bukkit.getPlayer(r.home);if(host==null)return;
    String key="decor."+(v*20+u+8);
    var section=getConfig().getConfigurationSection(k(host)+"decor");
    if(erase&&!getConfig().contains(k(host)+key))return;
    if(!erase&&section!=null&&section.getKeys(false).size()>=36&&!getConfig().contains(k(host)+key)){
        toast(p,"36 decorations • left-click a floor spot to clear it");return;
    }
    put(host,key,erase?null:blocks[(r.edit+slot-3)%blocks.length].name());r.delay=t+5;
    for(Player guest:users.keySet())if(r.home.equals(users.get(guest).home))paint(guest);
    toast(p,erase?"Decoration removed":"Placed • sneak + use to remove");
 }
 void begin(Player p,String title){
    Run r=users.get(p);r.panel=Bukkit.createInventory(null,27,"§3"+title);r.buttons.clear();
 }
 void button(Player p,int slot,Material m,String title,Runnable action,String... lore){
    Run r=users.get(p);r.panel.setItem(slot,item(p,m,title,m==GOLD_NUGGET?"acorn":null,lore));r.buttons.put(slot,action);
 }
 void open(Player p){p.openInventory(users.get(p).panel);}
 void back(Player p){button(p,18,ARROW,"§fBack",()->book(p));}
 void choose(Player p){
    if(chosen(p))return;Run r=users.get(p);begin(p,"Choose your animal");
    for(int i=0;i<pets.length;i++){
        int n=i;button(p,10+i,Material.valueOf(pets[i]+"_SPAWN_EGG"),"§e"+pets[i],()->{
            r.kind=pets[n];r.preview=-1;r.mirror=true;pet(p,r);colors(p);
        },"§f"+abilities[i],"§7Select to preview");
    }
    open(p);
 }
 void colors(Player p){
    if(chosen(p))return;Run r=users.get(p);String[] labels=colorsFor(r.kind);
    begin(p,r.kind+" • choose a color");
    for(int i=0;i<labels.length;i++){
        int n=i;button(p,10+i,swatch(labels[i]),(r.preview==i?"§a✓ ":"§f")+labels[i],()->{
            r.preview=n;pet(p,r);toast(p,"Preview • use the book to confirm or change");
        });
    }
    button(p,18,ARROW,"§fChange animal",()->choose(p));
    if(r.preview>=0)button(p,24,LIME_DYE,"§aConfirm "+r.kind+" • "+labels[r.preview],()->{
        if(chosen(p)||r.preview<0)return;
        put(p,"species",r.kind);put(p,"color",r.preview);put(p,"acorns",25);put(p,"owned",16);
        put(p,"door",getConfig().getInt("nextDoor"));getConfig().set("nextDoor",stat(p,"door")+1);
        saveConfig();lobby(p);p.sendTitle("§6The Great Tree","Right-click the purple arch for home",8,68,8);
    },"§cPermanent animal and color","§7Accessories can change anytime");
    button(p,4,REDSTONE_TORCH,"§cAnimal and color are permanent",()->colors(p));open(p);
 }
 void wardrobe(Player p){catalogue(p,false);}
 void shop(Player p){catalogue(p,true);}
 void catalogue(Player p,boolean market){
    Run r=users.get(p);if(!chosen(p)||r.match!=null||r.ride>=0)return;
    if(!dressed.contains(p.getUniqueId())){welcomePack(p);toast(p,"Accept the Grove pack for outfits");return;}
    if(!r.mirror){
        stand(r);r.tryOn=-1;r.mirror=true;r.anchor=p.getLocation();r.angle=0;
        r.anchor.setPitch(0);
        for(int k=0;k<8;k++){
            Location front=r.anchor.clone().add(r.anchor.getDirection().multiply(1.95));
            if(front.getBlock().isPassable()&&front.clone().add(0,1,0).getBlock().isPassable())break;
            r.anchor.setYaw(r.anchor.getYaw()+45);
        }
        Location view=r.anchor.clone();view.setPitch(6);p.teleport(view);
        p.getInventory().setHeldItemSlot(0);bar(p);pet(p,r);
    }
    r.panel=Bukkit.createInventory(null,45,market?"§6Market • "+stat(p,"acorns")+" Acorns":"§3Closet • select to wear or remove");
    r.buttons.clear();
    for(int i=0;i<styles.length;i++){
        int n=i,slot=10+i%7+9*(i/7);
        boolean have=(stat(p,"owned")&(1<<i))!=0,on=(stat(p,"wear")&(1<<i))!=0;
        String tip=have?(on?(market?"§aWearing • view model":"§aWearing • click to remove"):"§fClick to wear"):prices[i]>0?"§6Try on • "+prices[i]+" Acorns":i==3?"§bDiscover all seven regions":i>=13?"§bTry on • "+Landscape.names[i-13]:"§7Starter gift";
        r.panel.setItem(slot,item(p,icons[i],(on?"§a✓ ":have?"§f":"§7")+styles[i],model(r,i),"§8"+groups[category[i]],tip));
        r.buttons.put(slot,()->{
            if(!r.mirror||r.match!=null)return;
            if((stat(p,"owned")&(1<<n))==0){
                r.tryOn=n;bar(p);pet(p,r);
                toast(p,styles[n]+(prices[n]>0?" • slot 5 to buy":" • slot 5 for quest")+" • clock turns");
                return;
            }
            if(market&&on){r.tryOn=-1;bar(p);pet(p,r);return;}
            equip(p,n);
        });
    }
    button(p,36,ARMOR_STAND,"§fView outfit",()->{});
    button(p,40,CLOCK,"§bTurn 45°",()->style(p,6));
    button(p,44,LIME_DYE,"§aDone",()->style(p,8));open(p);
 }
 void equip(Player p,int n){
    Run r=users.get(p);
    r.tryOn=-1;put(p,"wear",toggle(stat(p,"wear"),n));saveConfig();bar(p);pet(p,r);
    toast(p,"Closet • select more   Clock • turn   Green • finish");
 }
 void style(Player p,int i){
    Run r=users.get(p);if(!r.mirror)return;
    if(i==0){r.tryOn=-1;pet(p,r);bar(p);wardrobe(p);}
    if(i==4&&r.tryOn>=0){
        int n=r.tryOn;
        if(prices[n]==0){style(p,8);map(p);return;}
        if((stat(p,"owned")&(1<<n))!=0)return;
        if(stat(p,"acorns")<prices[n]){toast(p,"Earn more Acorns");return;}
        put(p,"acorns",stat(p,"acorns")-prices[n]);put(p,"owned",stat(p,"owned")|(1<<n));
        equip(p,n);return;
    }
    if(i==6)r.angle=(r.angle+45)%360;
    if(i==8){r.tryOn=-1;r.mirror=false;p.getInventory().setHeldItemSlot(0);bar(p);pet(p,r);}
 }
 void book(Player p){
    Run r=users.get(p);
    if(!chosen(p)){if(r.preview>=0)colors(p);else choose(p);return;}
    if(r.mirror){style(p,8);return;}
    if(r.match!=null){
        begin(p,"Match");button(p,11,LIME_DYE,"§aKeep playing",()->{});button(p,15,OAK_DOOR,"§cLeave match",()->lobby(p));open(p);return;
    }
    begin(p,"PetBook • "+stat(p,"acorns")+" Acorns");
    button(p,4,Material.valueOf(r.kind+"_SPAWN_EGG"),"§a"+r.kind+" • "+colorsFor(r.kind)[stat(p,"color")],()->wardrobe(p),"§fWardrobe • try on your accessories");
    button(p,10,OAK_DOOR,"§6My tree home",()->home(p,p));
    button(p,6,AMETHYST_BLOCK,"§dCanopy Terrace",()->lookout(p),"§fShared balcony above the village");
    button(p,12,MAP,"§aDiscoveries • "+Integer.bitCount(stat(p,"found"))+"/7",()->map(p));
    button(p,14,FIREWORK_ROCKET,"§dArcade",()->games(p));
    button(p,16,GOLD_NUGGET,"§6Acorn Market",()->shop(p));
    button(p,20,CHERRY_SAPLING,"§aGreat Tree",()->lobby(p));
    button(p,22,NAME_TAG,"§bFriends & invitations",()->social(p));
    button(p,24,LEATHER_CHESTPLATE,"§eWardrobe",()->wardrobe(p));open(p);
 }
 void games(Player p){
    begin(p,"Arcade");back(p);
    for(int i=0;i<3;i++){
        int n=i;
        button(p,20+2*i,FOX_SPAWN_EGG,"§bPractice • "+Arcade.names[i],()->arcade.practice(p,n),"§fSolo with animal bots • no rewards");
        button(p,11+2*i,new Material[]{SLIME_BALL,COOKIE,PACKED_ICE}[i],"§6"+arcade.label(i),()->arcade.queue(p,n),
        new String[]{"§f4v4 • attack the ball to shoot","§f1–4 • deliver 3 cookies to yellow","§f1 freezer • 3 runners • 2s rescue"}[i],
        users.get(p).queued==i?"§cLeave queue":"§aJoin and keep exploring");
    }open(p);
 }
 void map(Player p){
    begin(p,"Discoveries • 7 regions");back(p);
    button(p,21,COMPASS,"§6Field notes",()->expedition(p));
    button(p,23,FISHING_ROD,"§bFish journal",()->catchBook(p));
    for(int i=0;i<7;i++){
        int n=i;int[] pos=Landscape.sites[i];boolean found=(stat(p,"found")&(1<<i))!=0;
        button(p,10+i,new Material[]{OAK_SAPLING,HONEYCOMB,RED_MUSHROOM,AMETHYST_SHARD,SNOWBALL,ENDER_PEARL,LILY_PAD}[i],(found?"§a✓ ":"§f")+Landscape.names[i],()->{
            if(found){if(users.get(p).home!=null)lobby(p);exit(p);Run a=users.get(p);a.goal=null;a.mode=0;bar(p);journey(p,at(pos[0],0,pos[1]));}
            else{if(users.get(p).home!=null)lobby(p);users.get(p).goal=null;users.get(p).mode=n+1;}
        },found?"§aTravel":"§eFollow a trail marker from the village","§b"+hosts[i]+" • "+styles[13+i],event()==i?"§6Active firefly • bonus Acorns":"§7Discover for 15 Acorns");
    }open(p);
 }
 void bag(Player p){
    if(users.get(p).match==null&&users.get(p).home==null){expedition(p);return;}
    if(!builder(p)){book(p);return;}
    begin(p,"Decorate • aim at floor");
    for(int i=0;i<blocks.length;i++){int n=i;button(p,i,blocks[i],"§f"+blocks[i].name().replace('_',' '),()->{
        users.get(p).edit=n;bar(p);p.getInventory().setHeldItemSlot(3);toast(p,"Right-click floor to place • sneak + use removes");
    });}open(p);
 }
 List<Player> group(Player p){
    UUID key=users.get(p).leader;if(key==null)return List.of(p);
    return users.keySet().stream().filter(a->key.equals(users.get(a).leader)).toList();
 }
 void social(Player p){
    Run r=users.get(p);begin(p,"Friends • "+group(p).size()+" in party");back(p);
    UUID invitedBy=r.invite,partyBy=r.partyInvite;
    if(invitedBy!=null&&r.inviteUntil>t&&Bukkit.getPlayer(invitedBy)!=null)button(p,2,OAK_DOOR,"§aVisit "+Bukkit.getPlayer(invitedBy).getName(),()->{
        if(!invitedBy.equals(r.invite))return;
        if(r.inviteUntil>t&&r.invite!=null)home(p,Bukkit.getPlayer(r.invite));r.invite=null;
    });
    if(partyBy!=null&&r.partyUntil>t&&Bukkit.getPlayer(partyBy)!=null)button(p,6,LEAD,"§aJoin "+Bukkit.getPlayer(partyBy).getName()+"'s party",()->{
        if(!partyBy.equals(r.partyInvite))return;
        if(r.partyInvite==null||r.partyUntil<=t)return;
        Player a=Bukkit.getPlayer(r.partyInvite);
        if(a!=null&&users.containsKey(a)&&group(a).size()<8&&r.queued<0&&users.get(a).queued<0){
            Run other=users.get(a);if(other.leader==null)other.leader=a.getUniqueId();
            r.leader=other.leader;toast(p,"Party joined");
        }r.partyInvite=null;
    });
    if(r.leader!=null)button(p,26,RED_DYE,"§cLeave party",()->{r.leader=null;arcade.cancel(p);});
    int slot=9;
    for(Player a:users.keySet())if(a!=p&&chosen(a)&&slot<18){
        boolean friend=stat(p,"friend."+a.getUniqueId())==1;
        button(p,slot++,NAME_TAG,(friend?"§6★ ":"§f")+a.getName(),()->person(p,a));
    }open(p);
 }
 void person(Player p,Player a){
    if(!users.containsKey(a))return;
    Run r=users.get(p),o=users.get(a);begin(p,a.getName()+" • "+o.kind);back(p);
    button(p,10,OAK_DOOR,"§6Invite to my home",()->{
        o.invite=p.getUniqueId();o.inviteUntil=t+1200;
        a.sendMessage("§e"+p.getName()+" invited you home • PetBook → Friends");toast(p,"Sent • valid for 60s");
    });
    button(p,12,LEAD,"§aInvite to party",()->{
        o.partyInvite=p.getUniqueId();o.partyUntil=t+1200;
        a.sendMessage("§b"+p.getName()+" invited you to a party • PetBook → Friends");
    });
    button(p,14,BRICKS,r.builders.contains(a.getUniqueId())?"§cRevoke building":"§eAllow building this session",()->{
        if(!r.builders.add(a.getUniqueId()))r.builders.remove(a.getUniqueId());
        if(p.getUniqueId().equals(o.home))bar(a);toast(p,"Home permissions updated");
    });
    String key="friend."+a.getUniqueId();
    button(p,16,GOLD_NUGGET,"§6Toggle favorite",()->put(p,key,1-stat(p,key)));open(p);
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
    button(p,22,FISHING_ROD,"§6Visit Millpond",()->{lobby(p);travel(p,at(0,0,39));});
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
            boolean fresh=(stat(p,"catchBook")&(1<<i))==0;
            put(p,"catchBook",stat(p,"catchBook")|1<<i);
            put(p,"fish."+i,stat(p,"fish."+i)+1);
            int reward=fresh?12:2;earn(p,reward);
            p.sendTitle("§b"+catches[i],(fresh?"New entry • ":"")+"+"+reward+" Acorns",2,35,5);
        }
        default -> {}
    }
 }
 void stand(Run r){
    if(r==null)return;
    if(r.seat!=null){
        r.seat.remove();r.seat=null;r.last=null;
        if(r.mob instanceof Sittable sitter)sitter.setSitting(false);
    }
    if(r.hook!=null){r.hook.remove();r.hook=null;}
 }
 void sit(Player p,Run r,org.bukkit.block.Block bench){
    if(r.seat!=null){stand(r);return;}
    // Place the animal feet just above a half-block cushion.
    Location l=bench.getLocation().add(.5,.91,.61);l.setYaw(0);
    if(!r.flat&&!w.getNearbyEntities(l,.4,.9,.4,e->e instanceof ArmorStand).isEmpty())return;
    if(r.flat){
        l=bench.getLocation().add(.5+.11*Wilds.rx(r.side,0,1),.91,.5+.11*Wilds.rz(r.side,0,1));
        l.setYaw(90*r.side);
    }
    var seat=w.spawn(l,ArmorStand.class,e->{
        e.setVisible(false);e.setSmall(true);e.setGravity(false);e.setInvulnerable(true);e.setPersistent(false);
        e.setMarker(true);e.setSilent(true);
    });
    if(seat.addPassenger(p)){
        r.seat=seat;r.last=null;
        if(r.mob instanceof Sittable sitter&&r.outfit.size()==1&&r.held!=null)sitter.setSitting(true);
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
    g.setCustomName("§e✦ "+hosts[i]+" • Use");g.setCustomNameVisible(true);
    if(g instanceof Frog){
        if(caps[i]!=null)caps[i].remove();
        ItemStack hat=new ItemStack(PAPER);var meta=hat.getItemMeta();
        meta.setItemModel(new NamespacedKey("petcraft",i==2?"cap":"nightcap"));hat.setItemMeta(meta);
        caps[i]=w.spawn(l.clone().add(-.11,.82,-.11),ItemDisplay.class,d->{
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
    p.sendTitle("§6Canopy Terrace","Walk around the tree • amethyst returns to plaza",5,48,8);
 }
 void expedition(Player p){
    begin(p,"Field notes • "+stat(p,"groveFinds")+" finds");back(p);
    int[] site=Wilds.near(p.getLocation().getBlockX(),p.getLocation().getBlockZ(),(a,b)->stat(p,"groveRelic."+a+"_"+b)>0);
    if(site!=null)button(p,12,COMPASS,"§6Track a hidden landmark",()->{
        var r=users.get(p);r.goal=site;r.mode=0;toast(p,"Search the ruins for a lit floor");
    },"§7Nearest undiscovered ruin","§f+10 Acorns on first visit");
    button(p,10,MAGMA_BLOCK,"§6Ember Crown",()->toast(p,"Beyond the falls • climb the black ridge on the sunset side"),"§fReach the crater rim • +30 Acorns");
    button(p,14,FISHING_ROD,"§bFish journal",()->catchBook(p));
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
    button(p,22,BARRIER,"§fStop tracking",()->{adventure.clear(users.get(p));put(p,"storyTrack",0);users.get(p).mode=0;users.get(p).goal=null;});
    open(p);
 }
 void wildTick(Player p,Run r,Location l){
    int x=l.getBlockX(),z=l.getBlockZ(),a=Wilds.cell(x),b=Wilds.cell(z);

    double radius=Wilds.vent(x,z);
    if(radius<45){
        p.spawnParticle(Particle.FLAME,at(-55,27,205),34,4,1,4,.11);
        if(radius<8&&l.getY()<128){
            travel(p,at(-55,0,165));p.sendTitle("§6Ember Crown","The spring spits you back out!",2,36,6);return;
        }
        if(radius>=8&&radius<11&&l.getY()>=128&&stat(p,"summit")==0){
            put(p,"summit",1);earn(p,30);p.sendTitle("§6Ember Crown","Summit discovered • +30 Acorns",3,40,6);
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
        toast(p,"Lost Library • right-click the lectern for today’s riddle");
    if(r.goal!=null){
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
        int k=Wilds.area(x,z);if(radius<43)k=7;if(k!=r.area){r.area=k;p.sendTitle(k==7?"§6Ember Crown":"§a"+Landscape.names[k],"",10,32,10);}
        if(k==5||k==6||w.getTime()>=12500)p.spawnParticle(Particle.END_ROD,l,8,6,2,6,.008);
    }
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
    wildTick(p,r,l);adventure.tick(p,r,l);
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
            if(bits==127)put(p,"owned",stat(p,"owned")|8);
            p.sendTitle("§6"+Landscape.names[i],bits==127?"Firefly wings unlocked":"Discovery • +15 Acorns",4,45,6);
        }
        long epoch=System.currentTimeMillis()/300000;
        if(i==active&&getConfig().getLong(k(p)+"event")!=epoch){
            put(p,"event",epoch);put(p,"carrying",epoch);earn(p,20);p.playSound(l,Sound.BLOCK_BELL_USE,1,1.5f);
            p.sendTitle("§6Firefly found","Carry it to "+Landscape.names[next]+" before it moves",4,60,6);
        }
    }
    if(r.goal!=null||stat(p,"storyTrack")!=0&&r.mode==0)return;
    if(target>=0){
        var pos=Landscape.sites[target];Vector dir=at(pos[0],0,pos[1]).subtract(l).toVector().setY(0);
        double length=dir.length();
        if(length>.1){
            dir.normalize();
            toast(p,Landscape.names[target]+" • "+(dir.getZ()<0?"north":"south")+(dir.getX()<0?"west":"east")+(target==next&&getConfig().getLong(k(p)+"carrying",-1)==window?" • "+(300-System.currentTimeMillis()/1000%300)+"s":""));
        }
    }else if(r.queued>=0)toast(p,"Queued • "+arcade.label(r.queued));
    else if(l.getBlockZ()>=8&&l.getBlockZ()<14)for(int i=0;i<3;i++)if(Math.abs(l.getX()-land.gx(i))<4)toast(p,arcade.label(i)+" • Use");
    if(t%6000==0)toast(p,"Firefly sighted • "+Landscape.names[active]);
 }
 void power(Player p,Run r){
    if(t<r.ready||p.isSneaking()||r.seat!=null)return;
    if(!p.isOnGround()&&!p.isInWater()&&!r.kind.equals("RABBIT")&&!r.kind.equals("CHICKEN"))return;
    Location l=p.getLocation();l.setPitch(0);Vector v=l.getDirection();
    r.ready=t+28;
    switch(r.kind){
        case "RABBIT" -> p.setVelocity(v.multiply(.45).setY(.54));
        case "FOX" -> p.setVelocity(v.multiply(.88).setY(.33));
        case "CAT" -> p.setVelocity(v.multiply(.65).setY(.56));
        case "PIG" -> p.setVelocity(v.multiply(.96).setY(.29));
        case "FROG" -> p.setVelocity(v.multiply(.54).setY(.72));
        case "WOLF" -> {
            for(Player a:group(p))if(a.getWorld()==w&&users.get(a).match==r.match&&l.distanceSquared(a.getLocation())<64)
                a.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SPEED,65,1,false,false,false));
            p.setVelocity(v.multiply(.55).setY(.48));r.ready=t+110;
        }
        default ->{
            p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING,50,0,false,false,false));
            p.setVelocity(v.multiply(.38).setY(p.isOnGround()?.43:.08));
        }
    }
    w.spawnParticle(Particle.CLOUD,l,5,.12,.05,.12,.01);
 }
 void use(Player p){
    Run r=users.get(p);if(t<r.delay)return;r.delay=t+3;
    int slot=p.getInventory().getHeldItemSlot();
    if(!chosen(p)){book(p);return;}
    if(r.mirror){style(p,slot);return;}
    if(slot==1){book(p);return;}
    if(slot==2){bag(p);return;}
    Location l=p.getLocation();int x=l.getBlockX(),z=l.getBlockZ();
    if(r.ride>=0)return;
    if(r.flat){toast(p,"Backpack to decorate • arch to exit");return;}
    if(r.home==null&&r.match==null){

        if(Math.abs(Math.abs(x)-6)<=1&&z>=17&&z<=21&&l.getY()<104){lookout(p);return;}
        if(Math.abs(x)<=2&&z>=20&&z<=23&&Math.abs(l.getY()-127)<2){lobby(p);return;}
        if(slot==0)for(int i=0;i<7;i++){
            int[] a=Wilds.sites[i];if(l.distanceSquared(at(a[0]+3,0,a[1]+3))<9){talk(p,i);return;}
        }
        if(Math.abs(x)<9&&z>=15&&z<=21&&l.getY()<104){home(p,p);return;}
        if(l.getY()<104&&Math.abs(Math.abs(x)-25)<5&&z>=11&&z<=17){if(x<0)shop(p);else wardrobe(p);return;}
        for(int i=0;i<3;i++)if(Math.abs(x-land.gx(i))<=4&&z>=3&&z<=14&&l.getY()<104){arcade.queue(p,i);return;}
    }
    if(r.match!=null&&(r.match.frozen.contains(p)||r.match.feast>0||t<r.match.begin||r.match.type==2))return;
    if(slot==0)power(p,r);
 }
 @EventHandler public void interact(PlayerInteractEvent e){
    Player p=e.getPlayer();Run r=users.get(p);if(r==null)return;
    e.setCancelled(true);
    if(e.getHand()!=EquipmentSlot.HAND)return;
    var b=e.getClickedBlock();
    if(e.getAction().name().startsWith("RIGHT")){
        if(!r.mirror&&r.flat&&b!=null){
            if(b.getType()==CHERRY_SLAB||b.getType()==CHERRY_STAIRS){sit(p,r,b);return;}
            int v=Wilds.rz(-r.side&3,b.getX(),b.getZ());
            if(v==24){
                if(b.getType()==CRAFTING_TABLE){bag(p);return;}
                if(b.getType()==JUKEBOX){social(p);return;}
                if(b.getType()==AMETHYST_BLOCK||b.getType()==WARPED_PLANKS){lobby(p);return;}
            }
            if(b.getType()==PEARLESCENT_FROGLIGHT&&p.getInventory().getHeldItemSlot()<3){
                if(t<r.delay)return;r.delay=t+25;
                for(Player g:users.keySet())if(r.home.equals(users.get(g).home)){
                    g.spawnParticle(Particle.FIREWORK,b.getLocation().add(.5,3,.5),70,1.7,1,1.7,.055);
                    g.playSound(g.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,1.4f);
                }return;
            }
            
        }
        if(r.flat&&p.getInventory().getHeldItemSlot()>=3){aimDecor(p,p.isSneaking());return;}
        if(chosen(p)&&!r.mirror&&r.home==null&&r.match==null){
            if(b!=null&&Math.abs(b.getX())<=2&&b.getZ()==18&&b.getY()<106){home(p,p);return;}
            if(b!=null&&b.getType()==TARGET&&t>=r.delay){
                r.delay=t+45;
                Location point=b.getLocation().add(.5,1,.5);
                for(int j=1;j<=14;j++){
                    int frame=j;
                    Bukkit.getScheduler().runTaskLater(this,()->{
                        Location spark=point.clone().add(0,frame*.88,0);
                        if(frame<14)w.spawnParticle(Particle.END_ROD,spark,4,.1,.15,.1,.01);
                        else{
                            w.spawnParticle(Particle.FIREWORK,spark,150,.2,.2,.2,.32);
                            w.playSound(spark,Sound.ENTITY_FIREWORK_ROCKET_BLAST,1,1.25f);
                        }
                    },j);
                }
                return;
            }
            if(b!=null&&adventure.click(p,b))return;
            if(b!=null&&b.getType()==AMETHYST_BLOCK){
                if(Math.abs(b.getX())==6&&b.getY()==101&&b.getZ()==18){lookout(p);return;}
                if(b.getX()==0&&b.getY()==128&&b.getZ()==21){lobby(p);return;}
            }
            if(b!=null&&(b.getType()==CHERRY_STAIRS||b.getType()==CHERRY_SLAB&&!(b.getZ()==-3&&Math.abs(b.getX()-84)<4))){sit(p,r,b);return;}
            if(p.getInventory().getItemInMainHand().getType()==FISHING_ROD){
                e.setUseInteractedBlock(Event.Result.DENY);e.setUseItemInHand(Event.Result.ALLOW);return;
            }
        }
        use(p);
    }else if(e.getAction()==org.bukkit.event.block.Action.LEFT_CLICK_BLOCK&&r.flat)aimDecor(p,true);
 }
 @EventHandler public void tapCart(PlayerInteractAtEntityEvent e){
    if(e.getHand()==EquipmentSlot.HAND&&e.getRightClicked() instanceof Interaction&&village.board(e.getPlayer(),e.getRightClicked()))e.setCancelled(true);
 }
 @EventHandler public void onEntity(PlayerInteractEntityEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p))return;e.setCancelled(true);
    if(e.getHand()!=EquipmentSlot.HAND)return;
    if(village.board(p,e.getRightClicked())||arcade.joinHost(p,e.getRightClicked()))return;
    if(users.get(p).flat&&p.getInventory().getHeldItemSlot()>=3){aimDecor(p,p.isSneaking());return;}
    for(int i=0;i<7;i++)if(guides[i]==e.getRightClicked()||caps[i]==e.getRightClicked()){talk(p,i);return;}
    if(chosen(p)&&users.get(p).match==null&&!users.get(p).mirror)
        for(var entry:users.entrySet())if(p!=entry.getKey()&&(entry.getValue().mob==e.getRightClicked()||entry.getKey()==e.getRightClicked())){
            person(p,entry.getKey());return;
        }
    use(p);
 }
 @EventHandler public void swing(PlayerAnimationEvent e){Run r=users.get(e.getPlayer());if(r!=null&&r.match!=null)r.match.hit(e.getPlayer());else if(r!=null)watch.hit(e.getPlayer());}
 @EventHandler public void move(PlayerMoveEvent e){
    if(e instanceof PlayerTeleportEvent||e.getTo()==null)return;
    Run r=users.get(e.getPlayer());if(r==null)return;
    if(r.match!=null&&(r.match.frozen.contains(e.getPlayer())||r.match.feast>0||t<r.match.begin)){
        var a=e.getFrom();a.setYaw(e.getTo().getYaw());a.setPitch(e.getTo().getPitch());e.setTo(a);
    }
 }
 @EventHandler public void click(InventoryClickEvent e){
    if(!(e.getWhoClicked() instanceof Player p))return;
    Run r=users.get(p);if(r==null)return;e.setCancelled(true);
    Inventory inv=e.getView().getTopInventory();
    if(r.mirror&&chosen(p)&&e.getClickedInventory() instanceof PlayerInventory&&e.getSlot()>=0&&e.getSlot()<9){
        int slot=e.getSlot();Bukkit.getScheduler().runTask(this,()->{if(users.get(p)==r&&r.mirror)style(p,slot);});return;
    }
    if(!inv.equals(r.panel)||e.getRawSlot()<0||e.getRawSlot()>=inv.getSize())return;
    var action=r.buttons.get(e.getRawSlot());if(action==null)return;
    Bukkit.getScheduler().runTask(this,()->{
        if(users.get(p)!=r||!inv.equals(r.panel)||!inv.equals(p.getOpenInventory().getTopInventory()))return;
        p.closeInventory();r.panel=null;action.run();
    });
 }
 @EventHandler public void place(org.bukkit.event.block.BlockPlaceEvent e){if(e.getBlock().getWorld()==w)e.setCancelled(true);}
 @EventHandler public void dig(org.bukkit.event.block.BlockBreakEvent e){if(e.getBlock().getWorld()==w)e.setCancelled(true);}
 @EventHandler public void drag(InventoryDragEvent e){if(users.containsKey(e.getWhoClicked()))e.setCancelled(true);}
 @EventHandler public void drop(PlayerDropItemEvent e){if(users.containsKey(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void swap(PlayerSwapHandItemsEvent e){if(users.containsKey(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void damage(EntityDamageEvent e){if(e.getEntity().getWorld()==w)e.setCancelled(true);}
 @EventHandler public void hunger(FoodLevelChangeEvent e){if(users.containsKey(e.getEntity()))e.setCancelled(true);}
 @EventHandler public void pickup(EntityPickupItemEvent e){if(users.containsKey(e.getEntity()))e.setCancelled(true);}
 public boolean onCommand(CommandSender sender,Command c,String label,String[] args){
    if(args.length==1&&args[0].equalsIgnoreCase("defend")&&sender.isOp()){
        sender.sendMessage(watch.start()?"Heartwood defense started":"Requires a chosen animal near the plaza and no active event or curse");return true;
    }
    if(sender instanceof Player p&&users.containsKey(p))book(p);return true;
 }
 void tick(){
    t++;if(t%100==0&&dirty){saveConfig();dirty=false;}
    if(t%2==0)arcade.tick();
    village.tick();watch.tick();
    for(Player p:new ArrayList<>(users.keySet())){
        Run r=users.get(p);Location l=p.getLocation();
        if(l.getWorld()!=w||l.getY()<62||r.home==null&&r.match==null&&(Math.abs(l.getX())>=Wilds.EDGE||Math.abs(l.getZ())>=Wilds.EDGE)){
            lobby(p);continue;
        }
        if(r.home==null&&r.match==null&&Math.max(Math.abs(l.getX()),Math.abs(l.getZ()))>Wilds.EDGE-24&&t%20==0)toast(p,"World edge • turn back");
        if(r.home!=null){
            Player owner=Bukkit.getPlayer(r.home);
            if(owner==null||!users.containsKey(owner)||!village.inside(l,r.side)){lobby(p);continue;}
        }
        if(!r.flat&&village.inside(l,-1)){lobby(p);continue;}
        if(r.flat&&t%20==0){
            if(t%60==0)paint(p);
            int side=r.side;
            p.spawnParticle(Particle.END_ROD,at(Wilds.rx(side,0,41),67,Wilds.rz(side,0,41)),10,4,1.5,4,.011);
        }
        if(r.mirror&&chosen(p)&&l.distanceSquared(r.anchor)>1)style(p,8);
        if(!p.isInvisible())p.setInvisible(true);
        if(r.seat!=null&&(!r.seat.isValid()||!r.seat.equals(p.getVehicle())))stand(r);
        if(r.mob==null||!r.mob.isValid()||r.resting!=(r.seat!=null))pet(p,r);
        else if(t%10==0){
            for(Display d:parts(r))if(!d.isValid()||r.attached&&!r.mob.equals(d.getVehicle())){
                if(r.attached)r.fallback=true;
                pet(p,r);break;
            }
        }
        Location pose=body(p),prev=r.mob.getLocation();
        if(r.seat==null&&!r.mirror&&r.mob instanceof Rabbit&&p.isOnGround()){
            if(r.last!=null&&l.distanceSquared(r.last)>.001&&t-r.hop>=10){r.hop=t;r.mob.playEffect(EntityEffect.RABBIT_JUMP);}
            int age=t-r.hop;if(age<8)pose.add(0,.135*Math.sin(Math.PI*age/8),0);
        }
        trail(p,r,l);r.last=l;
        float delta=(pose.getYaw()-prev.getYaw())%360;
        if(delta>180)delta-=360;if(delta< -180)delta+=360;
        if(prev.distanceSquared(pose)<4)pose.setYaw(prev.getYaw()+Math.clamp(delta,-22f,22f));
        boolean clip=!r.mirror&&l.getPitch()>(r.clipped?37:45);
        if(clip!=r.clipped){r.clipped=clip;visibility(p,p);}
        if(prev.distanceSquared(pose)>.0001||Math.abs(delta)>.25)followPet(p,r,pose);
        syncHand(p,r);flutter(p,r);

        if(r.flat&&builder(p)&&r.seat==null&&p.getInventory().getHeldItemSlot()>=3&&t%4==0){
            var target=p.getTargetBlockExact(5);
            if(target!=null&&target.getY()==165){
                Location tile=target.getLocation().add(.5,1.03,.5);
                for(double dx:new double[]{-.43,.43})for(double dz:new double[]{-.43,.43})
                    p.spawnParticle(Particle.DUST,tile.clone().add(dx,0,dz),1,0,0,0,0,new Particle.DustOptions(p.isSneaking()?Color.RED:Color.AQUA,.64f));
            }
        }
        if(r.mirror&&chosen(p)&&t%10==0){
            var spot=body(p);double phase=t*.06;
            for(int j=0;j<10;j++){
                double a=phase+j*Math.PI/5;
                p.spawnParticle(Particle.END_ROD,spot.clone().add(.66*Math.cos(a),-.04,.66*Math.sin(a)),1,0,0,0,0);
            }
        }
        if(t%10==0&&r.ride<0&&r.match==null&&r.home==null&&!r.mirror&&chosen(p))explore(p,r,l);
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
    Run r=new Run();users.put(p,r);r.kind=getConfig().getString(k(p)+"species","RABBIT");
    models.addEntry(p.getName());p.setInvisible(true);p.setCollidable(false);p.setFoodLevel(20);p.getAttribute(Attribute.SCALE).setBaseValue(.49);
    lobby(p);welcomePack(p);
    if(!chosen(p))Bukkit.getScheduler().runTaskLater(this,()->{if(users.get(p)==r&&!chosen(p)&&r.preview<0)choose(p);},40);
 }
 @EventHandler public void capacity(PlayerLoginEvent e){
    int cap=getConfig().getInt("player-limit",0);
    if(cap>0&&Bukkit.getOnlinePlayers().size()>=cap&&e.getResult()==PlayerLoginEvent.Result.ALLOWED)
        e.disallow(PlayerLoginEvent.Result.KICK_FULL,"The tree is full. Please try again when a place opens.");
 }
 @EventHandler public void join(PlayerJoinEvent e){login(e.getPlayer());}
 void leave(Player p){
    Run r=users.get(p);if(r==null)return;
    if(r.ride>=0)village.unload(p,r);
    adventure.clear(r);stand(r);arcade.cancel(p);if(r.match!=null)r.match.leave(p);
    for(Player viewer:users.keySet())if(viewer!=p){viewer.showEntity(this,p);p.showEntity(this,viewer);}
    for(Player a:new ArrayList<>(users.keySet()))if(a!=p&&p.getUniqueId().equals(users.get(a).home))lobby(a);
    models.removeEntry(p.getName());removePet(r);r.rig.clear();r.decor.clear();dressed.remove(p.getUniqueId());users.remove(p);
    ItemStack[] restored=new ItemStack[p.getInventory().getSize()];
    for(int i=0;i<restored.length;i++)restored[i]=getConfig().getItemStack(k(p)+"bag."+i);
    p.getInventory().setContents(restored);put(p,"stored",false);
    p.setGameMode(GameMode.valueOf(getConfig().getString(k(p)+"originalMode","SURVIVAL")));
    p.setInvisible(false);p.setCollidable(true);p.getAttribute(Attribute.SCALE).setBaseValue(1);saveConfig();
 }
 @EventHandler public void quit(PlayerQuitEvent e){leave(e.getPlayer());}
 public void onDisable(){
    for(Player p:new ArrayList<>(users.keySet()))leave(p);
    watch.stop();village.stop();for(Entity e:props)e.remove();
    for(Entity e:guides)if(e!=null)e.remove();for(Entity e:caps)if(e!=null)e.remove();
    for(Arcade.Match m:arcade.live)for(Entity e:m.parts)e.remove();
    if(w!=null)w.removePluginChunkTickets(this);saveConfig();
 }
 public void onEnable(){
    if(!getConfig().contains("player-limit")){getConfig().set("player-limit",0);saveConfig();}
    watch.until=getConfig().getLong("sillyUntil",0);
    Wilds wild=new Wilds();land.prepare(wild);
    w=new WorldCreator("heartwood_bough2").generator(wild).generateStructures(false).createWorld();
    w.setSpawnLocation(0,100,35);
    w.setGameRule(GameRule.DO_FIRE_TICK,false);
    w.setGameRule(GameRule.DO_MOB_LOOT,false);
    w.setGameRule(GameRule.DO_MOB_SPAWNING,false);w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,true);
    w.setGameRule(GameRule.DO_WEATHER_CYCLE,false);w.setGameRule(GameRule.RANDOM_TICK_SPEED,0);w.setTime(2000);w.setStorm(false);
    var board=Bukkit.getScoreboardManager().getMainScoreboard();models=board.getTeam("heartwood");
    if(models==null)models=board.registerNewTeam("heartwood");
    models.setCanSeeFriendlyInvisibles(false);
    models.setOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE,org.bukkit.scoreboard.Team.OptionStatus.NEVER);
    for(String id:new ArrayList<>(models.getEntries()))models.removeEntry(id);
    initCarry();
    w.addPluginChunkTicket(0,2,this);
    for(int i=-2;i<=7;i++)for(int j=0;j<=1;j++)w.addPluginChunkTicket(i,j,this);
    land.build();arcade.setup();village.start();
    Bukkit.getPluginManager().registerEvents(village,this);
    Bukkit.getPluginManager().registerEvents(this,this);Bukkit.getScheduler().runTaskTimer(this,this::tick,1,1);

    for(Player p:Bukkit.getOnlinePlayers())login(p);
 }
}
