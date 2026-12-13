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
 class Run {
    String kind="RABBIT";int preview=-1,angle,ready,hop=-20,mode,queued=-1,edit,page,delay;
    boolean mirror,attached;
    Location last,anchor;
    LivingEntity mob; Rig rig=new Rig();List<ItemDisplay> outfit=new ArrayList<>();
    ItemDisplay left,right; Inventory panel;
    UUID home,invite,partyInvite,leader;
    int inviteUntil,partyUntil;
    Set<UUID> builders=new HashSet<>();
    Map<Integer,Runnable> buttons=new HashMap<>();
    Arcade.Match match;
 }
 String k(Player p){return "heartwoodPlayers."+p.getUniqueId()+".";}
 int stat(Player p,String name){return getConfig().getInt(k(p)+name);}
 void put(Player p,String name,Object value){getConfig().set(k(p)+name,value);dirty=true;}
 boolean chosen(Player p){return getConfig().contains(k(p)+"species");}
 int tone(Player p,Run r){return r.preview>=0?r.preview:stat(p,"color");}
 boolean dirty;
 void removePet(Run r){
    for(var d:r.outfit)d.remove();r.outfit.clear();r.left=r.right=null;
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
    void add(Location l,Material m,double x,double y,double z,double width,double height,double length){
        BlockDisplay d=l.getWorld().spawn(l,BlockDisplay.class,e->e.setVisibleByDefault(only==null));
        if(only!=null)only.showEntity(Hop.this,d);
        d.setPersistent(false);d.setTeleportDuration(2);d.setBlock(m.createBlockData());
        var tr=d.getTransformation();
        tr.getTranslation().set((float)(x-width/2),(float)y,(float)(z-length/2));
        tr.getScale().set((float)width,(float)height,(float)length);d.setTransformation(tr);
        d.setViewRange(.7f);parts.add(d);
    }
    void clear(){for(var d:parts)d.remove();parts.clear();last=null;}
    void follow(Location l,boolean ground,int tick){
        l=l.clone();l.setPitch(0);
        boolean moving=last!=null&&last.distanceSquared(l)>.0001;
        if(last!=null&&!moving&&!walking&&Math.abs(last.getYaw()-l.getYaw())<1)return;
        walking=moving;last=l.clone();
        for(BlockDisplay d:parts)d.teleport(l);
    }
 }
 // Keep the animal on the ground behind the local eye line, including when building.
 Location body(Player p){
    Location root=p.getLocation();double down=Math.max(0,root.getPitch()/90.0);
    root.setPitch(0);
    Run r=users.get(p);
    if(r.mirror){
        root.add(root.getDirection().multiply(1.85));root.setYaw(root.getYaw()+180+r.angle);
        return root;
    }
    double back=(r.kind.equals("RABBIT")?.12:.23)+.60*down+(p.isSneaking()?.09:0);
    return root.subtract(root.getDirection().multiply(back));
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
    if(carry==null||parts(r).isEmpty())return;
    for(Display part:parts(r)){
        if(!animal.addPassenger(part)){
            for(Display d:parts(r))d.leaveVehicle();
            return;
        }
    }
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
                for(Display d:parts(r))d.setRotation(pose.getYaw(),0);
                return;
            }
        }catch(ReflectiveOperationException|RuntimeException ignored){}
        carry=null;pet(p,r);return;
    }
    r.mob.teleport(pose);r.rig.follow(pose,false,t);for(var d:r.outfit)d.teleport(pose);
 }
 static final String PACK="5b184e6af0d6e91833076eeff5d9b54376fac8f2";
 static final UUID PACK_ID=UUID.nameUUIDFromBytes(PACK.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
 final Set<UUID> dressed=new HashSet<>();
 void welcomePack(Player p){
    p.setResourcePack(PACK_ID,"https://raw.githubusercontent.com/AstroValex/PetCraft/main/Heartwood-1.zip",HexFormat.of().parseHex(PACK),"PetCraft • animal accessories and controls",false);
 }
 @EventHandler public void status(PlayerResourcePackStatusEvent e){
    if(!PACK_ID.equals(e.getID()))return;
    Player p=e.getPlayer();
    boolean ok=e.getStatus()==PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED;
    if(ok)dressed.add(p.getUniqueId());else dressed.remove(p.getUniqueId());

    Run current=users.get(p);
    if(current!=null)bar(p);
    for(Run r:users.values())for(ItemDisplay d:r.outfit)if(ok)p.showEntity(this,d);else p.hideEntity(this,d);
 }
 void piece(Run r,Location l,String name,double x,double y,double z,double scale){
    ItemStack it=new ItemStack(Material.PAPER);
    var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft",name));it.setItemMeta(meta);
    ItemDisplay d=w.spawn(l,ItemDisplay.class,e->{
        e.setPersistent(false);e.setVisibleByDefault(false);e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        e.setItemStack(it);e.setTeleportDuration(3);e.setInterpolationDuration(3);e.setViewRange(.56f);
        var tr=e.getTransformation();tr.getTranslation().set((float)x,(float)y,(float)z);
        tr.getRightRotation().rotationY((float)Math.PI);tr.getScale().set((float)scale);if(name.startsWith("coat_"))tr.getScale().set((float)scale,1,1);e.setTransformation(tr);
    });
    r.outfit.add(d);
    for(Player p:Bukkit.getOnlinePlayers())if(dressed.contains(p.getUniqueId()))p.showEntity(this,d);
    if(name.equals("left"))r.left=d;
    if(name.equals("right"))r.right=d;
 }
 void flutter(Player p,Run r){
    if(r.left==null||t%3!=0)return;
    boolean flying=!p.isOnGround()||p.isSprinting();
    float lift=(float)(flying?.47+.36*Math.sin(t*.44):.14+.08*Math.sin(t*.16));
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
    if(m instanceof Chicken||m instanceof Pig){
        Material cloth=new Material[]{PINK_CONCRETE,LIME_CONCRETE,YELLOW_CONCRETE,LIGHT_BLUE_CONCRETE,PURPLE_CONCRETE}[i];
        double width=m instanceof Chicken?.231:.358;
        r.rig.add(l,cloth,0,f.back-.041,f.face*.6,width,.052,.135);
        r.rig.add(l,cloth,width/2,f.back-.09,f.face*.55,.056,.10,.096);
    }
    int wear=stat(p,"wear");

    if((wear&1)!=0)piece(r,l,"nightcap",0,f.crown,f.headZ,f.hat);
    if((wear&2)!=0)piece(r,l,"shades_"+r.kind.toLowerCase(Locale.ROOT),0,f.eye,f.face,1);
    if((wear&4)!=0)piece(r,l,"coat_"+r.kind.toLowerCase(Locale.ROOT),0,f.back,-.037,1);
    if((wear&8)!=0){
        for(int s:new int[]{-1,1})piece(r,l,s<0?"left":"right",s*.036,f.back+.02,-.02,f.size*.57);
    }
    if((wear&16)!=0)piece(r,l,"flower",f.hat*.32,f.crown-.045,f.headZ+.055,.23);
    attach(r);
 }
 static final String[] pets={"RABBIT","CAT","FOX","WOLF","FROG","PIG","CHICKEN"};
 static final String[] abilities={"Double jump","Pounce","Dash","Pack sprint","High leap","Charge","Glide"};
 static final String[] styles={"Starlight hat","Moon shades","Berry jacket","Firefly wings","Daisy"};
 static final int[] prices={65,40,75,0,0};
 static final Material[] icons={AMETHYST_SHARD,SPYGLASS,LEATHER_CHESTPLATE,ELYTRA,OXEYE_DAISY};
 static final Material[] blocks={OAK_PLANKS,CHERRY_PLANKS,GLASS,BOOKSHELF,SHROOMLIGHT,PINK_WOOL,BRICKS,SPRUCE_STAIRS,CALCITE,BLUE_CARPET,AZALEA_LEAVES,STRIPPED_SPRUCE_WOOD,SEA_LANTERN,RED_WOOL};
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
    Run r=users.get(p);if(r.home==null)return false;
    Player owner=Bukkit.getPlayer(r.home);
    return owner==p||owner!=null&&users.containsKey(owner)&&users.get(owner).builders.contains(p.getUniqueId());
 }
 void bar(Player p){
    Run r=users.get(p);var bag=p.getInventory();bag.clear();
    p.setGameMode(builder(p)?GameMode.SURVIVAL:GameMode.ADVENTURE);
    if(r.mirror&&chosen(p)){
        for(int i=0;i<5;i++)bag.setItem(i,item(p,icons[i],styleLabel(p,i),null));
        bag.setItem(6,item(p,CLOCK,"§bRotate",null));bag.setItem(8,item(p,LIME_DYE,"§aDone",null));return;
    }
    bag.setItem(0,item(p,FEATHER,"§a"+abilities[Arrays.asList(pets).indexOf(r.kind)],"feather"));
    bag.setItem(1,item(p,BOOK,"§6PetBook • "+stat(p,"acorns")+" Acorns","book"));
    bag.setItem(2,item(p,BUNDLE,"§bBackpack","bundle"));
    if(builder(p))for(int i=0;i<6;i++)bag.setItem(3+i,new ItemStack(blocks[(r.edit+i)%blocks.length]));
 }
 void travel(Player p,Location dest){
    p.setVelocity(new Vector());p.setFallDistance(0);p.teleport(dest);
 }
 void exit(Player p){
    Run r=users.get(p);p.closeInventory();r.mirror=false;r.home=null;
    if(r.match!=null)r.match.leave(p);
 }
 void lobby(Player p){
    exit(p);Run r=users.get(p);r.mode=0;r.preview=-1;
    Location spawn=at(0,0,25);spawn.setYaw(180);travel(p,spawn);bar(p);p.getInventory().setHeldItemSlot(0);pet(p,r);
 }
 void home(Player p,Player host){
    if(host==null||!users.containsKey(host))return;
    exit(p);land.room(host);Run r=users.get(p);r.home=host.getUniqueId();
    Location door=at(land.center(host),0,10);door.setYaw(180);travel(p,door);bar(p);pet(p,r);
    p.sendTitle("§6"+host.getName()+"'s home",builder(p)?"Backpack for blocks • gold handle to exit":"Guest • gold handle to exit",3,48,6);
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
        saveConfig();lobby(p);p.sendTitle("§6The Great Tree","Your home is behind the gold handle",8,68,8);
    },"§cPermanent animal and color","§7Accessories can change anytime");
    button(p,4,REDSTONE_TORCH,"§cAnimal and color are permanent",()->colors(p));open(p);
 }
 String styleLabel(Player p,int i){
    int bit=1<<i;
    return ((stat(p,"owned")&bit)==0?"§7Locked • ":(stat(p,"wear")&bit)==0?"§fWear • ":"§aRemove • ")+styles[i];
 }
 void wardrobe(Player p){
    Run r=users.get(p);if(!dressed.contains(p.getUniqueId())){welcomePack(p);toast(p,"Accept Heartwood to see accessories");return;}
    p.getInventory().setHeldItemSlot(0);r.mirror=true;r.anchor=p.getLocation();r.angle=0;bar(p);pet(p,r);toast(p,"Use an accessory to try it • clock rotates • green finishes");
 }
 void style(Player p,int i){
    Run r=users.get(p);
    if(i<5){
        if((stat(p,"owned")&(1<<i))==0){toast(p,i==3?"Discover all seven regions":"Visit the Acorn Market");return;}
        put(p,"wear",stat(p,"wear")^(1<<i));
    }else if(i==6)r.angle=(r.angle+45)%360;
    else if(i==8){r.mirror=false;p.getInventory().setHeldItemSlot(0);}
    bar(p);pet(p,r);
 }
 void shop(Player p){
    begin(p,"Market • "+stat(p,"acorns")+" Acorns");back(p);
    for(int i=0;i<5;i++){
        int n=i,price=prices[i];boolean owned=(stat(p,"owned")&(1<<i))!=0;
        button(p,11+i,icons[i],"§6"+styles[i],()->{
            if(owned){wardrobe(p);return;}
            if(price==0||stat(p,"acorns")<price){toast(p,price==0?"Discover all regions":"Earn more Acorns");return;}
            put(p,"acorns",stat(p,"acorns")-price);put(p,"owned",stat(p,"owned")|(1<<n));saveConfig();bar(p);shop(p);
        },owned?"§aOwned • open wardrobe":price>0?"§eBuy for "+price+" Acorns":"§bDiscover all seven regions");
    }open(p);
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
    button(p,10,OAK_DOOR,"§6My home",()->home(p,p));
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
        int n=i;button(p,11+2*i,new Material[]{SLIME_BALL,COOKIE,PACKED_ICE}[i],"§6"+arcade.label(i),()->arcade.queue(p,n),
        new String[]{"§f4v4 • attack the ball to shoot","§f1–8 • bring cookies to yellow","§f1 freezer • 3 runners • 2s rescue"}[i],
        users.get(p).queued==i?"§cLeave queue":"§aJoin and keep exploring");
    }open(p);
 }
 void map(Player p){
    begin(p,"Discoveries • 7 regions");back(p);
    for(int i=0;i<7;i++){
        int n=i;int[] pos=Landscape.sites[i];boolean found=(stat(p,"found")&(1<<i))!=0;
        button(p,10+i,new Material[]{OAK_SAPLING,HONEYCOMB,RED_MUSHROOM,AMETHYST_SHARD,SNOWBALL,ENDER_PEARL,LILY_PAD}[i],(found?"§a✓ ":"§f")+Landscape.names[i],()->{
            if(found){exit(p);travel(p,at(pos[0],0,pos[1]));bar(p);}else{lobby(p);users.get(p).mode=n+1;}
        },found?"§aTravel":"§eFollow a trail marker from the village",event()==i?"§6Active firefly • bonus Acorns":"§7Discover for 15 Acorns");
    }open(p);
 }
 void bag(Player p){
    if(!builder(p)){book(p);return;}
    begin(p,"Select building material");back(p);
    for(int i=0;i<blocks.length;i++){int n=i;button(p,i,blocks[i],"§f"+blocks[i].name().replace('_',' '),()->{
        users.get(p).edit=n;bar(p);p.getInventory().setHeldItemSlot(3);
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
 int event(){return (int)((System.currentTimeMillis()/300000)%7);}
 void explore(Player p,Run r,Location l){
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
    if(target>=0){
        var pos=Landscape.sites[target];Vector dir=at(pos[0],0,pos[1]).subtract(l).toVector().setY(0);
        double length=dir.length();
        if(length>.1){
            dir.normalize();for(int i=1;i<5;i++)p.spawnParticle(Particle.END_ROD,l.clone().add(dir.clone().multiply(i)).add(0,.35,0),1,0,0,0,0);
            toast(p,Landscape.names[target]+" • "+(int)length+"m"+(target==next&&getConfig().getLong(k(p)+"carrying",-1)==window?" • "+(300-System.currentTimeMillis()/1000%300)+"s":""));
        }
    }else if(r.queued>=0)toast(p,"Queued • "+arcade.label(r.queued));
    else if(l.getBlockZ()>=8&&l.getBlockZ()<14)for(int i=0;i<3;i++)if(Math.abs(l.getX()-land.gx(i))<4)toast(p,arcade.label(i)+" • Use");
    if(t%6000==0)toast(p,"Firefly sighted • "+Landscape.names[active]);
 }
 void power(Player p,Run r){
    if(t<r.ready||p.isSneaking())return;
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
    if(r.home==null&&r.match==null){
        if(Math.abs(x)<9&&z>=15&&z<=21&&l.getY()<104){home(p,p);return;}
        if(Math.abs(Math.abs(x)-25)<5&&z>=11&&z<=17){if(x<0)shop(p);else wardrobe(p);return;}
        for(int i=0;i<3;i++)if(Math.abs(x-land.gx(i))<=4&&z>=3&&z<=14){arcade.queue(p,i);return;}
    }
    if(r.match!=null&&(r.match.frozen.contains(p)||t<r.match.begin||r.match.type==2))return;
    if(slot==0)power(p,r);
 }
 boolean editable(Player p,org.bukkit.block.Block b){
    Run r=users.get(p);if(!builder(p)||r.mirror||b.getWorld()!=w)return false;
    int x=Math.abs(b.getX()-land.center(Bukkit.getPlayer(r.home))),z=b.getZ();
    return x<=12&&Math.abs(z)<=12&&b.getY()>=100&&b.getY()<110&&!(x<=2&&z>=9);
 }
 @EventHandler public void interact(PlayerInteractEvent e){
    Player p=e.getPlayer();Run r=users.get(p);if(r==null)return;
    e.setCancelled(true);
    if(e.getHand()!=EquipmentSlot.HAND)return;
    var b=e.getClickedBlock();
    if(e.getAction().name().startsWith("RIGHT")){
        if(r.home!=null&&!r.mirror&&b!=null&&b.getType()==GOLD_BLOCK&&b.getZ()==13){lobby(p);return;}
        int slot=p.getInventory().getHeldItemSlot();
        if(!r.mirror&&slot>=3&&b!=null&&builder(p)){
            var dest=b.getRelative(e.getBlockFace());
            if(editable(p,dest)&&dest.isEmpty()&&w.getNearbyEntities(org.bukkit.util.BoundingBox.of(dest),a->a instanceof Player).isEmpty())
                dest.setType(blocks[(r.edit+slot-3)%blocks.length],false);
            return;
        }
        use(p);
    }else if(e.getAction()==org.bukkit.event.block.Action.LEFT_CLICK_BLOCK&&b!=null&&editable(p,b)&&t>=r.delay){
        r.delay=t+7;b.setType(AIR,false);
    }
 }
 @EventHandler public void onEntity(PlayerInteractEntityEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p))return;e.setCancelled(true);
    if(e.getHand()!=EquipmentSlot.HAND)return;
    if(chosen(p)&&users.get(p).match==null&&!users.get(p).mirror)
        for(var entry:users.entrySet())if(p!=entry.getKey()&&(entry.getValue().mob==e.getRightClicked()||entry.getKey()==e.getRightClicked())){
            person(p,entry.getKey());return;
        }
    use(p);
 }
 @EventHandler public void swing(PlayerAnimationEvent e){Run r=users.get(e.getPlayer());if(r!=null&&r.match!=null)r.match.hit(e.getPlayer());}
 @EventHandler public void move(PlayerMoveEvent e){
    if(e instanceof PlayerTeleportEvent||e.getTo()==null)return;
    Run r=users.get(e.getPlayer());if(r==null)return;
    if(r.match!=null&&(r.match.frozen.contains(e.getPlayer())||t<r.match.begin)){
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
    if(sender instanceof Player p&&users.containsKey(p))book(p);return true;
 }
 void tick(){
    t++;if(t%100==0&&dirty){saveConfig();dirty=false;}
    if(t%2==0)arcade.tick();
    for(Player p:new ArrayList<>(users.keySet())){
        Run r=users.get(p);Location l=p.getLocation();
        if(l.getWorld()!=w||l.getY()<94||r.home==null&&r.match==null&&(Math.abs(l.getX())>165||l.getZ()>55||l.getZ()<-225)){
            lobby(p);continue;
        }
        if(r.home!=null){
            Player owner=Bukkit.getPlayer(r.home);
            if(owner==null||!users.containsKey(owner)||Math.abs(l.getX()-land.center(owner))>14||Math.abs(l.getZ())>14||l.getY()>111){lobby(p);continue;}
        }
        if(r.mirror&&chosen(p)&&l.distanceSquared(r.anchor)>1)style(p,8);
        if(r.mob==null||!r.mob.isValid())pet(p,r);
        Location pose=body(p),prev=r.mob.getLocation();
        if(!r.mirror&&r.mob instanceof Rabbit&&p.isOnGround()){
            if(r.last!=null&&l.distanceSquared(r.last)>.001&&t-r.hop>=10){r.hop=t;r.mob.playEffect(EntityEffect.RABBIT_JUMP);}
            int age=t-r.hop;if(age<8)pose.add(0,.135*Math.sin(Math.PI*age/8),0);
        }
        r.last=l;
        if(prev.distanceSquared(pose)>.0001||Math.abs(prev.getYaw()-pose.getYaw())>1)followPet(p,r,pose);
        flutter(p,r);
        if(t%10==0&&r.match==null&&r.home==null&&!r.mirror&&chosen(p))explore(p,r,l);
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
    models.addEntry(p.getName());p.setInvisible(true);p.setCollidable(false);p.setFoodLevel(20);p.getAttribute(Attribute.SCALE).setBaseValue(.65);
    lobby(p);welcomePack(p);
    if(!chosen(p))Bukkit.getScheduler().runTaskLater(this,()->{if(users.get(p)==r&&!chosen(p)&&r.preview<0)choose(p);},40);
 }
 @EventHandler public void join(PlayerJoinEvent e){login(e.getPlayer());}
 void leave(Player p){
    Run r=users.get(p);if(r==null)return;
    arcade.cancel(p);if(r.match!=null)r.match.leave(p);
    for(Player a:new ArrayList<>(users.keySet()))if(a!=p&&p.getUniqueId().equals(users.get(a).home))lobby(a);
    models.removeEntry(p.getName());removePet(r);r.rig.clear();dressed.remove(p.getUniqueId());users.remove(p);
    ItemStack[] restored=new ItemStack[p.getInventory().getSize()];
    for(int i=0;i<restored.length;i++)restored[i]=getConfig().getItemStack(k(p)+"bag."+i);
    p.getInventory().setContents(restored);put(p,"stored",false);
    p.setGameMode(GameMode.valueOf(getConfig().getString(k(p)+"originalMode","SURVIVAL")));
    p.setInvisible(false);p.setCollidable(true);p.getAttribute(Attribute.SCALE).setBaseValue(1);saveConfig();
 }
 @EventHandler public void quit(PlayerQuitEvent e){leave(e.getPlayer());}
 public void onDisable(){
    for(Player p:new ArrayList<>(users.keySet()))leave(p);
    for(Entity e:props)e.remove();
    for(Arcade.Match m:arcade.live)for(Entity e:m.parts)e.remove();
    if(w!=null)w.removePluginChunkTickets(this);saveConfig();
 }
 public void onEnable(){
    w=new WorldCreator("heartwood_alpha1").generator(new ChunkGenerator(){}).generateStructures(false).createWorld();
    w.setGameRule(GameRule.DO_MOB_SPAWNING,false);w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,false);
    w.setGameRule(GameRule.DO_WEATHER_CYCLE,false);w.setGameRule(GameRule.RANDOM_TICK_SPEED,0);w.setTime(2000);w.setStorm(false);
    var board=Bukkit.getScoreboardManager().getMainScoreboard();models=board.getTeam("heartwood");
    if(models==null)models=board.registerNewTeam("heartwood");
    models.setOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE,org.bukkit.scoreboard.Team.OptionStatus.NEVER);
    for(String id:new ArrayList<>(models.getEntries()))models.removeEntry(id);
    initCarry();
    for(int[] site:Landscape.sites)w.addPluginChunkTicket(site[0]>>4,site[1]>>4,this);
    for(int i=-2;i<=7;i++)for(int j=0;j<=1;j++)w.addPluginChunkTicket(i,j,this);
    land.build();arcade.setup();
    Bukkit.getPluginManager().registerEvents(this,this);Bukkit.getScheduler().runTaskTimer(this,this::tick,1,1);
    for(Player p:Bukkit.getOnlinePlayers())login(p);
 }
}
