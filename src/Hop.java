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
 static final String MENU="§2PetCraft • Choose & travel";
 static final String[] names={"Backyard","Lily Leap","Cookie Heist","Vacuum Survival","My land","Frogfen","Lost Sock"};
 static final Material[] colors={LIME_CONCRETE,ORANGE_CONCRETE,LIGHT_BLUE_CONCRETE};
 static final Material[] decor={PINK_CARPET,SEA_LANTERN,FLOWERING_AZALEA,BOOKSHELF};
 static final int[] pads={0,1,3,1,-1,-3,-3,-1,1,2,0};
 final Map<Player,Run> users=new HashMap<>();
 final List<Entity> props=new ArrayList<>();
 Villager guard,owner;
 ArmorStand vacuum;
 final List<BlockDisplay> shell=new ArrayList<>();
 void panel(Material material,float x,float y,float z,float width,float height,float depth){
    BlockDisplay d=w.spawn(vacuum.getLocation(),BlockDisplay.class);
    var transform=d.getTransformation();
    transform.getTranslation().set(x,y,z);transform.getScale().set(width,height,depth);
    d.setTransformation(transform);d.setBlock(material.createBlockData());
    d.setTeleportDuration(2);d.setPersistent(false);props.add(d);shell.add(d);
 }
 static class Run {
   int game,start,ready,bump,cp,shield;
   boolean cookie;
   LivingEntity pet;
   String kind,pick; int sock;
 }
 String k(Player p){return "yard."+p.getUniqueId()+".";}
 int stat(Player p,String s){return getConfig().getInt(k(p)+s);}
 void put(Player p,String s,Object v){getConfig().set(k(p)+s,v);}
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
 void room(int x,int z,int width,int length,Material floor,Material wall){
    box(x-width,-1,z,x+width,-1,z+length,floor);
    for(int s:new int[]{-1,1}){
        box(x+s*width,0,z,x+s*width,5,z+length,wall);
        int end=s<0?z:z+length;box(x-width,0,end,x+width,5,end,wall);
    }
 }
 Frog sage;
 final List<Location> flowers=new ArrayList<>();
 void meadow(){
    // Open glade instead of a fenced lobby
    for(int i=-4;i<=0;i++)disc(0,i-1,4,27+i, i==0?GRASS_BLOCK:DIRT);
    for(int s:new int[]{-1,1}){
        tree(s*17,14);tree(s*19,-5);tree(s*9,-14);
        for(int i=-12;i<16;i+=3)block(s*(13+Math.abs(i%4)),0,i,i%2==0?POPPY:CORNFLOWER);
    }
    for(int n=0;n<3;n++){
        int x=(n-1)*9;
        for(int i=0;i<15;i++){
            int a=Math.round(x*Math.min(1,i/9f));
            box(a-1,-1,i-4,a+1,-1,i-4,i%3==0?COARSE_DIRT:DIRT_PATH);
        }
        box(x-2,-1,9,x+2,-1,11,colors[n]);
        for(int s:new int[]{-1,1}){
            box(x+s*3,0,10,x+s*3,4,10,STRIPPED_SPRUCE_LOG);
            block(x+s*2,3,10,SHROOMLIGHT);
        }
        for(int a=-4;a<=4;a++)box(x+a,6-Math.abs(a)/2,9,x+a,6-Math.abs(a)/2,11,colors[n]);
        sign(x,2,9,"§f§l"+names[n+1]+"\n§eWalk in • 5 coins");tree(x,22);
    }
    sign(-6,3,-3,"§6Maple • Home");
    owner=actor(at(-6,0,-3),Villager.class,1.35);props.add(owner);
    disc(7,-1,-3,3,CYAN_CONCRETE);sign(7,2,-3,"§b§lFrogfen\n§fMeet the wizard");
    disc(0,-1,-12,3,PINK_CONCRETE);sign(0,2,-12,"§d§lLost Sock\n§fExplore the house");
 }
 void fen(){
    int c=-500;
    disc(c,-2,0,24,CLAY);disc(c,-1,0,24,MOSS_BLOCK);
    for(int s:new int[]{-1,1}){
        disc(c+s*10,-1,0,7,WATER);tree(c+s*16,10);tree(c+s*15,-11);
        for(int z=-5;z<=5;z+=5){
            disc(c+s*10,-1,z,2,GREEN_CONCRETE);
            Frog f=actor(at(c+s*10,0,z),Frog.class,1.2);props.add(f);
        }
    }
    for(int z=-15;z<16;z++)box(c-1,-1,z,c+1,-1,z,SPRUCE_PLANKS);
    // Mushroom tower with an open porch
    for(int j=0;j<8;j++)disc(c,j,14,4,MUSHROOM_STEM);
    for(int j=0;j<6;j++)disc(c,8+j,14,7-j,RED_MUSHROOM_BLOCK);
    box(c-1,0,9,c+1,4,12,AIR);
    for(int s:new int[]{-1,1})box(c+s*3,2,11,c+s*3,3,11,SHROOMLIGHT);
    sage=actor(at(c,0,7),Frog.class,2.2);props.add(sage);
    BlockDisplay hat=w.spawn(at(c,0,7),BlockDisplay.class);
    var a=hat.getTransformation();a.getTranslation().set(-.7f,1.05f,-.7f);a.getScale().set(1.4f,.18f,1.4f);
    hat.setBlock(PURPLE_WOOL.createBlockData());hat.setTransformation(a);hat.setPersistent(false);props.add(hat);
    BlockDisplay crown=w.spawn(at(c,0,7),BlockDisplay.class);
    var top=crown.getTransformation();top.getTranslation().set(-.38f,1.2f,-.38f);
    top.getScale().set(.76f,.83f,.76f);crown.setTransformation(top);
    crown.setBlock(AMETHYST_BLOCK.createBlockData());crown.setPersistent(false);props.add(crown);
    sign(c,4,7,"§d§lMallow • Frog Wizard\n§fFind 3 stars, then click me");
    for(int[] pt:new int[][]{{-10,5},{10,-5},{0,-14}}){
        block(c+pt[0],-1,pt[1],OCHRE_FROGLIGHT);
        flowers.add(at(c+pt[0],.5,pt[1]));
    }
 }
 void wizard(Player p){
    if(stat(p,"stars")!=7){
        p.sendTitle("§dMallow","Find the glowing stars on both ponds and the south path",5,50,10);return;
    }
    put(p,"trail",(stat(p,"trail")+1)%3);saveConfig();
    p.sendTitle("§dMallow",new String[]{"Trail off","Cherry blossom trail","Stardust trail"}[stat(p,"trail")],5,35,5);
 }
 int den(Player p){return 2000+stat(p,"id")*64;}
 int radius(Player p){return 10+stat(p,"level")*4;}
 void furnish(Player p){
    int c=den(p),rad=radius(p),old=stat(p,"grown");
    if(old>=rad)return;
    for(int x=-rad;x<=rad;x++)for(int z=-rad;z<=rad;z++){
        double d=Math.hypot(x,z);if(d>rad||old>0&&d<=old)continue;
        for(int j=0;j<Math.min(6,rad-d+1);j++)block(c+x,-1-j,z,j==0?GRASS_BLOCK:j>2?STONE:DIRT);
    }
    if(old==0){
        tree(c-5,4);disc(c+5,-1,3,2,WATER);block(c+5,0,3,LILY_PAD);
        box(c-1,-1,-1,c+1,-1,1,BIRCH_PLANKS);
        for(int x=-3;x<=3;x++)block(c+x,0,-6,x%2==0?PINK_TULIP:OXEYE_DAISY);
        if((stat(p,"decor")&1)!=0)box(c-1,0,4,c+1,0,5,PINK_CARPET);
        if((stat(p,"decor")&2)!=0)block(c-3,0,2,SEA_LANTERN);
        if((stat(p,"decor")&4)!=0)block(c-4,0,-1,FLOWERING_AZALEA);
        if((stat(p,"decor")&8)!=0)block(c+4,0,-1,BOOKSHELF);
    }
    put(p,"grown",rad);saveConfig();
 }
 static final Material[] palette={CHERRY_PLANKS,SPRUCE_LOG,WHITE_CONCRETE,GLASS,SHROOMLIGHT,AZALEA_LEAVES,MOSS_BLOCK,BIRCH_PLANKS,BRICKS,BOOKSHELF,PINK_WOOL,AMETHYST_BLOCK};
 void tools(Player p,boolean home){
    for(int i=2;i<9;i++)p.getInventory().setItem(i,null);
    if(!home)return;
    int page=stat(p,"page");
    for(int i=0;i<6;i++)p.getInventory().setItem(i+2,new ItemStack(palette[i+6*page]));
    p.getInventory().setItem(8,item(BRUSH,"§6Use • change building blocks"));
 }
 boolean editable(Player p,org.bukkit.block.Block b){
    int x=b.getX()-den(p),z=b.getZ(),y=b.getY()-100;
    return b.getWorld()==w&&Math.hypot(x,z)<=radius(p)&&y>=-3&&y<=20&&
        !(Math.abs(x)<=1&&Math.abs(z)<=1&&y>=-1&&y<=3);
 }
 void build(Player p,PlayerInteractEvent e){
    if(p.getLocation().distanceSquared(at(den(p),0,0))>1600)return;
    int slot=p.getInventory().getHeldItemSlot();
    if(slot==8){put(p,"page",1-stat(p,"page"));tools(p,true);return;}
    var b=e.getClickedBlock();if(b==null||b.getLocation().distanceSquared(p.getLocation())>36)return;
    if(e.getAction()==org.bukkit.event.block.Action.LEFT_CLICK_BLOCK||p.isSneaking()){
        if(editable(p,b))b.setType(AIR,false);
    }else if(e.getAction()==org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK){
        var target=b.getRelative(e.getBlockFace());
        if(editable(p,target)&&target.getType().isAir()&&!p.getBoundingBox().overlaps(org.bukkit.util.BoundingBox.of(target))){
            target.setType(palette[slot-2+6*stat(p,"page")],false);
            p.playSound(target.getLocation(),Sound.BLOCK_WOOD_PLACE,.65f,1f);
        }
    }
 }
 void games(){
    for(int i=0;i<pads.length;i++){
        int x=500+pads[i],z=i*6;
        disc(x,-1,z,2,i==10?GOLD_BLOCK:i%3==0?SEA_LANTERN:LIME_CONCRETE);
        disc(x,-2,z,2,GREEN_CONCRETE);block(x,-3,z,SHROOMLIGHT);
    }
    sign(500,2,60,"§6§lFINISH");
    for(int s:new int[]{-1,1})for(int z=0;z<=60;z+=12){
        int x=500+s*11;box(x,-12,z,x,2,z,GREEN_TERRACOTTA);
        disc(x,3,z,3,PINK_CONCRETE);disc(x,4,z,1,YELLOW_CONCRETE);
    }
    room(1000,-3,9,28,BIRCH_PLANKS,STRIPPED_CHERRY_WOOD);
    for(int i=-8;i<=8;i++)for(int z=-2;z<25;z++)if(((i+9)/3+z/3)%2==0)block(1000+i,-1,z,SMOOTH_QUARTZ);
    box(998,-1,0,1002,-1,2,EMERALD_BLOCK);
    for(int s:new int[]{-1,1})for(int z:new int[]{4,16})box(1000+s*6,0,z,1000+s*6,5,z,SPRUCE_PLANKS);
    box(993,6,3,1007,6,17,SPRUCE_PLANKS);
    for(int j=0;j<4;j++)box(993,0,18+j,1007,j,18+j,j%2==0?OAK_PLANKS:BIRCH_PLANKS);
    box(993,0,22,1007,3,24,BIRCH_PLANKS);
    disc(1000,3,22,2,ORANGE_TERRACOTTA);block(1000,3,22,BROWN_CONCRETE);
    for(int side:new int[]{-1,1}){
        int x=1000+side*9;
        box(x,6,-3,x,12,25,SMOOTH_SANDSTONE);
        for(int z=0;z<24;z+=6){
            box(x,2,z,x,4,z+4,STRIPPED_DARK_OAK_WOOD);
            block(x,3,z+2,GOLD_BLOCK);
            box(x,7,z,x,10,z+4,LIGHT_BLUE_STAINED_GLASS);
        }
        int a=1000+side*4;
        box(a-1,7,8,a+1,10,10,WHITE_CONCRETE);
        block(a,10,9,BROWN_WOOL);block(a,5,10,SHROOMLIGHT);
    }
    box(991,6,25,1009,12,25,STRIPPED_CHERRY_WOOD);
    box(991,6,-3,1009,12,-3,STRIPPED_CHERRY_WOOD);
    box(991,13,-3,1009,13,25,BIRCH_PLANKS);
    for(int x=994;x<=1006;x+=4)block(x,12,21,SHROOMLIGHT);
    sign(1000,5,22,"§6§lCOOKIE • step here");sign(1000,2,0,"§aEXIT");
    guard=actor(at(1000,0,11),Villager.class,2.1);props.add(guard);
    house();
    vacuum=actor(at(1500,0,9),ArmorStand.class,1);vacuum.setVisible(false);vacuum.setMarker(true);props.add(vacuum);
    panel(BLACK_CONCRETE,-1.25f,0,-1.25f,2.5f,.32f,2.5f);
    panel(QUARTZ_BLOCK,-1.15f,.32f,-1.15f,2.3f,.5f,2.3f);
    panel(REDSTONE_BLOCK,-.34f,.82f,-.34f,.68f,.21f,.68f);
    panel(TINTED_GLASS,-1,.36f,1.16f,2,.35f,.06f);
    vacuum.setCustomName("§c§lVACUUM");vacuum.setCustomNameVisible(true);
 }
 public void onEnable(){
    w=new WorldCreator("petcraft_vale_04").generator(new ChunkGenerator(){}).generateStructures(false).createWorld();
    w.setGameRule(GameRule.DO_MOB_SPAWNING,false);w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,false);
    w.setGameRule(GameRule.DO_WEATHER_CYCLE,false);w.setGameRule(GameRule.RANDOM_TICK_SPEED,0);
    w.setTime(1500);w.setStorm(false);w.setDifficulty(Difficulty.EASY);
    for(int x:new int[]{0,500,1000,1500,-500})for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
        w.addPluginChunkTicket((x>>4)+i,j,this);
    meadow();games();fen();
    Bukkit.getPluginManager().registerEvents(this,this);
    Bukkit.getScheduler().runTaskTimer(this,this::loop,1,1);
    for(Player p:Bukkit.getOnlinePlayers())login(p);
 }
 ItemStack item(Material m,String title){
    ItemStack it=new ItemStack(m);var meta=it.getItemMeta();meta.setDisplayName(title);it.setItemMeta(meta);return it;
 }
 void login(Player p){
    if(users.containsKey(p))return;
    if(!getConfig().contains(k(p)+"id")){
        int id=getConfig().getInt("yardNext");put(p,"id",id);getConfig().set("yardNext",id+1);
    }
    if(!getConfig().getBoolean(k(p)+"stored")){
        ItemStack[] contents=p.getInventory().getContents();
        for(int i=0;i<contents.length;i++)put(p,"bag."+i,contents[i]);
        put(p,"stored",true);saveConfig();
        var disk=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(new java.io.File(getDataFolder(),"config.yml"));
        if(!disk.getBoolean(k(p)+"stored")){put(p,"stored",false);p.kickPlayer("Could not save inventory. Check disk.");return;}
        for(int i=0;i<contents.length;i++)if(contents[i]!=null&&!contents[i].equals(disk.getItemStack(k(p)+"bag."+i))){
            put(p,"stored",false);p.kickPlayer("Inventory backup mismatch. Check server.");return;
        }
    }
    Run r=new Run();users.put(p,r);r.kind=getConfig().getString(k(p)+"species","FROG");
    p.getInventory().clear();p.getInventory().setHeldItemSlot(0);
    p.getInventory().setItem(0,item(FEATHER,"§aUse • animal move"));
    p.getInventory().setItem(1,item(COMPASS,"§eUse • pets, games & home"));
    p.setGameMode(GameMode.ADVENTURE);p.setFoodLevel(20);
    p.getAttribute(Attribute.SCALE).setBaseValue(.65);p.setInvisible(true);p.setCollidable(false);
    go(p,0);
    if(!chosen(p))Bukkit.getScheduler().runTaskLater(this,()->{if(users.containsKey(p)&&!chosen(p))menu(p);},25);
 }
 @EventHandler public void join(PlayerJoinEvent e){login(e.getPlayer());}
 void leave(Player p){
    Run r=users.remove(p);if(r==null)return;
    if(r.pet!=null)r.pet.remove();
    p.setInvisible(false);p.setCollidable(true);p.getAttribute(Attribute.SCALE).setBaseValue(1);
    if(getConfig().getBoolean(k(p)+"stored")){
        ItemStack[] slots=new ItemStack[p.getInventory().getSize()];
        for(int i=0;i<slots.length;i++)slots[i]=getConfig().getItemStack(k(p)+"bag."+i);
        p.getInventory().setContents(slots);put(p,"stored",false);saveConfig();
    }
 }
 @EventHandler public void quit(PlayerQuitEvent e){leave(e.getPlayer());}
 public void onDisable(){
    for(Player p:new ArrayList<>(users.keySet()))leave(p);
    for(Entity e:props)e.remove();
    if(w!=null)w.removePluginChunkTickets(this);
 }
 void pet(Player p,Run r){
    if(r.pet!=null)r.pet.remove();
    r.pet=(LivingEntity)w.spawnEntity(p.getLocation(),EntityType.valueOf(r.kind));
    r.pet.setAI(false);r.pet.setGravity(false);r.pet.setSilent(true);r.pet.setInvulnerable(true);
    r.pet.setPersistent(false);r.pet.setCollidable(false);r.pet.setRemoveWhenFarAway(false);
    r.pet.setCustomName("§f"+p.getName());r.pet.setCustomNameVisible(true);
 }
 void move(Player p,Location l){p.teleport(l);p.setVelocity(new Vector());p.setFallDistance(0);}
 void go(Player p,int g){
    Run r=users.get(p);r.game=g;r.cp=0;r.cookie=false;r.start=t;r.ready=t;r.shield=t+45;
    if(g==4)furnish(p);
    tools(p,g==4);
    if(g==6)r.sock=java.util.concurrent.ThreadLocalRandom.current().nextInt(socks.length);
    move(p,switch(g){
        case 1 -> at(500,0,0);case 2 -> at(1000,0,1);case 3 -> at(1494,0,-14);
        case 4 -> at(den(p),0,0);case 5 -> at(-500,0,0);case 6 -> at(1494,0,-14);default -> at(0,0,-5);
    });
    pet(p,r);p.getInventory().setHeldItemSlot(0);
    p.sendTitle("§a§l"+(g==0?"PETCRAFT • Meadow":names[g]),switch(g){
        case 1 -> "Leap to gold • glowing pads save progress";
        case 2 -> "Dodge Maple • climb the shelf • bring a cookie back";
        case 3 -> "Escape the vacuum for 25 seconds";
        case 4 -> "Slots 3–8 build • brush swaps palette";
        case 5 -> "Meet Mallow at the mushroom tower";
        case 6 -> "Find the sparkling sock • bring it to green";
        default -> chosen(p)?"Walk into a gate • compass to travel":"Choose once • click a pet, then confirm";
    },5,55,10);
 }
 static final String[] pets={"FROG","RABBIT","FOX"};
 boolean chosen(Player p){return getConfig().contains(k(p)+"species");}
 void menu(Player p){
    Run r=users.get(p);Inventory inv=Bukkit.createInventory(null,27,MENU);
    if(!chosen(p)){
        inv.setItem(10,item(FROG_SPAWN_EGG,"§aFrog • high leap"));
        inv.setItem(13,item(RABBIT_SPAWN_EGG,"§fRabbit • midair hop"));
        inv.setItem(16,item(FOX_SPAWN_EGG,"§6Fox • forward dash"));
        if(r.pick!=null)inv.setItem(22,item(LIME_DYE,"§eConfirm "+r.pick+" permanently"));
    }else{
        inv.setItem(2,item(GRASS_BLOCK,"§aMeadow • "+r.kind));
        inv.setItem(4,item(CHERRY_SAPLING,"§aMy land • build"));
        inv.setItem(6,item(AMETHYST_SHARD,"§dFrogfen • wizard trails"));
        for(int i=0;i<3;i++)inv.setItem(10+2*i,item(colors[i],"§e"+names[i+1]));
        inv.setItem(16,item(PINK_WOOL,"§dLost Sock • explore"));
        inv.setItem(18,item(SUNFLOWER,"§e"+stat(p,"coins")+" Paw Coins"));
        inv.setItem(20,item(MOSS_BLOCK,stat(p,"level")>=3?"§aFully grown":"§aExpand +4 radius • "+price(p)+" coins"));
        int slot=24;
        for(Player other:users.keySet())if(other!=p&&chosen(other)&&slot<27)
            inv.setItem(slot++,item(OAK_DOOR,"§aVisit "+other.getName()));
    }
    p.openInventory(inv);
 }
 int price(Player p){return 5+5*stat(p,"level");}
 @EventHandler public void click(InventoryClickEvent e){
    if(!(e.getWhoClicked() instanceof Player p)||!users.containsKey(p))return;
    e.setCancelled(true);
    if(!MENU.equals(e.getView().getTitle()))return;
    int slot=e.getRawSlot();Inventory original=e.getView().getTopInventory();
    if(slot<0||slot>=27||original.getItem(slot)==null)return;
    String label=ChatColor.stripColor(original.getItem(slot).getItemMeta().getDisplayName());
    Bukkit.getScheduler().runTask(this,()->{
        if(!users.containsKey(p)||!original.equals(p.getOpenInventory().getTopInventory()))return;
        Run r=users.get(p);p.closeInventory();
        if(!chosen(p)){
            if(slot==22&&r.pick!=null){
                r.kind=r.pick;put(p,"species",r.kind);saveConfig();go(p,0);
            }else{
                r.pick=pets[(slot-10)/3];menu(p);
            }
            return;
        }
        if(slot>=24){
            Player host=Bukkit.getPlayerExact(label.substring(6));
            if(host==null||!users.containsKey(host))return;
            furnish(host);r.game=7;tools(p,false);move(p,at(den(host),0,0));pet(p,r);
            p.sendTitle("§e"+host.getName()+"'s land","Compass to return",5,30,5);
        }else if(slot==20){
            int cost=price(p);
            if(stat(p,"level")>=3||stat(p,"coins")<cost){
                p.sendTitle("§e"+stat(p,"coins")+" coins",stat(p,"level")>=3?"Fully grown":"Win an activity for +5",5,30,5);return;
            }
            put(p,"coins",stat(p,"coins")-cost);put(p,"level",stat(p,"level")+1);saveConfig();go(p,4);
        }else if(slot!=18)go(p,switch(slot){
            case 4->4;case 6->5;case 10->1;case 12->2;case 14->3;case 16->6;default->0;
        });
    });
 }
 @EventHandler public void drag(InventoryDragEvent e){if(users.containsKey(e.getWhoClicked()))e.setCancelled(true);}
 @EventHandler public void drop(PlayerDropItemEvent e){if(users.containsKey(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void swap(PlayerSwapHandItemsEvent e){if(users.containsKey(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void pickup(EntityPickupItemEvent e){if(users.containsKey(e.getEntity()))e.setCancelled(true);}
 @EventHandler public void damage(EntityDamageEvent e){if(e.getEntity().getWorld()==w)e.setCancelled(true);}
 @EventHandler public void use(PlayerInteractEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p)||e.getHand()!=EquipmentSlot.HAND)return;
    e.setCancelled(true);
    if(users.get(p).game==4&&p.getInventory().getHeldItemSlot()>=2){build(p,e);return;}
    if(e.getAction().name().startsWith("RIGHT"))ability(p);
    if(e.getAction().name().startsWith("LEFT"))bump(p);
 }
 @EventHandler public void interact(PlayerInteractEntityEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p)||e.getHand()!=EquipmentSlot.HAND)return;
    e.setCancelled(true);if(!chosen(p)){menu(p);return;}
    if(e.getRightClicked()==owner)go(p,4);else if(e.getRightClicked()==sage)wizard(p);else ability(p);
 }
 @EventHandler public void swing(PlayerAnimationEvent e){
    if(users.containsKey(e.getPlayer())&&e.getAnimationType()==PlayerAnimationType.ARM_SWING)bump(e.getPlayer());
 }
 void ability(Player p){
    if(!chosen(p)||p.getInventory().getItemInMainHand().getType()==COMPASS){menu(p);return;}
    Run r=users.get(p);if(t<r.ready)return;
    boolean rabbit=r.kind.equals("RABBIT"),fox=r.kind.equals("FOX");
    if(!rabbit&&!p.isOnGround()&&!p.isInWater())return;
    Location l=p.getLocation();l.setPitch(0);
    p.setVelocity(l.getDirection().multiply(fox?.84:rabbit?.48:.52).setY(fox?.35:rabbit?.53:.74));
    r.ready=t+(rabbit?24:20);w.spawnParticle(Particle.CLOUD,l,8,.2,.1,.2,.02);
    p.playSound(l,Sound.ENTITY_FROG_LONG_JUMP,1,1.2f);
 }
 void bump(Player p){
    Run r=users.get(p);if(t<r.bump||r.game==0||r.game>=4)return;
    r.bump=t+80;Location l=p.getLocation();
    w.spawnParticle(Particle.CLOUD,l,24,.9,.2,.9,.05);
    for(Player o:users.keySet())if(o!=p&&users.get(o).game==r.game&&l.getWorld()==o.getWorld()&&l.distanceSquared(o.getLocation())<12){
        Vector v=o.getLocation().toVector().subtract(l.toVector()).setY(0);
        if(v.lengthSquared()>.001)o.setVelocity(v.normalize().multiply(.46).setY(.29));
    }
    if(r.game==3&&l.distanceSquared(vacuum.getLocation())<20){pause=t+38;w.spawnParticle(Particle.ELECTRIC_SPARK,vacuum.getLocation(),20);}
 }
 public boolean onCommand(CommandSender s,Command c,String label,String[] a){
    if(s instanceof Player p&&users.containsKey(p))menu(p);return true;
 }
 void win(Player p){
    put(p,"coins",stat(p,"coins")+5);saveConfig();go(p,0);
    p.sendTitle("§6+5 Paw Coins","§fCompass • expand your land",5,45,10);
    p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
 }
 final boolean[] nav=new boolean[Route.W*Route.H];
 int pause,way=-1;
 static final int[][] socks={{-18,11},{17,9},{-12,-13},{18,-10}};
 void h(int x,int y,int z,int a,int b,int c,Material m){box(1500+x,y,z,1500+a,b,c,m);}
 void house(){
    // Floorboards, white wainscoting, tall windows and two wide archways
    for(int z=-18;z<=18;z++)h(-24,-1,z,24,-1,z,z%4==0?SPRUCE_PLANKS:OAK_PLANKS);
    for(int s:new int[]{-1,1}){
        for(int y=0;y<=14;y++){
            Material m=y==0||y==4||y==14?SMOOTH_QUARTZ:y<4?BIRCH_PLANKS:LIGHT_BLUE_TERRACOTTA;
            h(24*s,y,-18,24*s,y,18,m);h(-24,y,18*s,24,y,18*s,m);
        }
        for(int x:new int[]{-13,12}){
            h(x-5,5,18*s,x+5,12,18*s,GLASS);
            h(x,5,18*s,x,12,18*s,WHITE_CONCRETE);h(x-5,9,18*s,x+5,9,18*s,WHITE_CONCRETE);
            h(x-6,4,17*s,x+6,4,17*s,QUARTZ_BRICKS);
            for(int u:new int[]{-6,6})h(x+u,4,17*s,x+u,13,17*s,PINK_WOOL);
        }
    }
    h(-24,15,-18,24,15,18,BIRCH_PLANKS);
    for(int x:new int[]{-14,0,14})for(int z:new int[]{-10,0,10}){
        h(x,11,z,x,14,z,SPRUCE_FENCE);h(x-1,10,z-1,x+1,10,z+1,SHROOMLIGHT);
    }
    h(0,0,-17,0,14,17,WHITE_TERRACOTTA);
    for(int z:new int[]{-9,9})h(0,0,z-4,0,9,z+4,AIR);
    // Living room: striped rug, sectional, coffee table and wall-sized television
    for(int i=0;i<4;i++)h(-21+i,-1,-9+i,-4-i,-1,9-i,i%2==0?RED_WOOL:ORANGE_WOOL);
    h(-23,0,-8,-18,3,8,CYAN_WOOL);h(-23,4,-8,-22,8,8,CYAN_WOOL);
    for(int z:new int[]{-8,7})h(-22,4,z,-18,6,z+1,CYAN_WOOL);
    for(int z:new int[]{-6,-1,4})h(-21,4,z,-20,6,z+2,YELLOW_WOOL);
    for(int x:new int[]{-14,-9})for(int z:new int[]{-4,4})h(x,0,z,x,3,z,SPRUCE_LOG);
    h(-15,4,-5,-8,4,5,DARK_OAK_PLANKS);
    h(-13,5,-2,-11,7,0,WHITE_CONCRETE);h(-12,7,-1,-12,7,-1,BROWN_CONCRETE);
    h(-1,3,-4,-1,10,4,BLACK_CONCRETE);h(-2,4,-3,-2,9,3,BLUE_CONCRETE);
    h(-2,4,-3,-2,5,3,GREEN_WOOL);h(-2,8,-2,-2,8,-1,YELLOW_CONCRETE);
    // Bedroom: raised quilt, pillows, bedside lamp and books with coloured spines
    for(int x:new int[]{9,21})for(int z:new int[]{-6,6})h(x,0,z,x,4,z,SPRUCE_LOG);
    h(8,4,-7,22,5,7,SPRUCE_PLANKS);h(8,6,-7,22,6,7,WHITE_WOOL);
    for(int x=8;x<=17;x++)h(x,7,-7,x,7,7,x%3==0?PINK_WOOL:MAGENTA_WOOL);
    for(int z:new int[]{-6,1})h(19,7,z,21,8,z+4,WHITE_WOOL);
    h(22,5,-7,23,10,7,SPRUCE_PLANKS);
    h(19,0,11,23,6,15,DARK_OAK_PLANKS);h(21,7,13,21,10,13,GOLD_BLOCK);
    h(19,10,11,23,12,15,OCHRE_FROGLIGHT);
    h(3,0,-17,14,8,-15,SPRUCE_PLANKS);
    for(int x=4;x<=13;x++)for(int y:new int[]{1,5})h(x,y,-15,x,y+2,-15,colors[x%3]);
    for(int[] s:socks){
        h(s[0],-1,s[1],s[0]+1,-1,s[1],PINK_WOOL);
        h(s[0],-1,s[1]+1,s[0],-1,s[1]+2,WHITE_WOOL);
    }
    h(-8,-1,-16,-4,-1,-12,EMERALD_BLOCK);sign(1494,2,-14,"§aLaundry drop");
    for(int x=-22;x<=22;x++)for(int z=-16;z<=16;z++){
        boolean clear=true;
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
            if(!w.getBlockAt(1500+x+i,100,z+j).getType().isAir())clear=false;
        nav[Route.id(x,z)]=clear;
    }
 }
 void hazards(){
    if(t%4==0)guard.teleport(at(1000+5*Math.sin(t*.034),0,11));
    if(t<pause)return;
    Location l=vacuum.getLocation();Player target=null;double best=Double.MAX_VALUE;
    for(Player p:users.keySet())if(users.get(p).game==3&&p.getWorld()==w){
        double d=l.distanceSquared(p.getLocation());
        if(d<best){best=d;target=p;}
    }
    if(target==null){
        if(way!=-1||l.getBlockZ()!=9||l.getBlockX()!=1500){
            way=-1;vacuum.teleport(at(1500,0,9));for(BlockDisplay d:shell)d.teleport(vacuum.getLocation());
        }
        return;
    }
    Location dest=target.getLocation();
    if(way<0){
        int from=Route.id(l.getBlockX()-1500,l.getBlockZ());
        way=Route.next(nav,from,dest.getBlockX()-1500,dest.getBlockZ());
    }
    Location goal=at(1500+Route.x(way),0,Route.z(way));
    Vector v=goal.toVector().subtract(l.toVector());
    if(v.length()<=.5){vacuum.teleport(goal);way=-1;}
    else vacuum.teleport(l.add(v.normalize().multiply(.5)));
    for(BlockDisplay part:shell)part.teleport(vacuum.getLocation());
 }
 void loop(){
    t++;if(t%2==0){
       hazards();

    }
    for(Player p:new ArrayList<>(users.keySet())){
        Run r=users.get(p);Location l=p.getLocation();
        if(p.getWorld()!=w){go(p,0);continue;}
        if(stat(p,"trail")>0&&t%5==0)w.spawnParticle(stat(p,"trail")==1?Particle.CHERRY_LEAVES:Particle.END_ROD,l,1,.15,.15,.15,0);
        if(l.getY()<(r.game==4||r.game==7?92:96)){
            if(r.game==1)move(p,at(500+pads[r.cp],0,6*r.cp));else if(r.game==4)go(p,4);else go(p,0);
            continue;
        }
        if(!r.pet.isValid())pet(p,r);
        Location dest=l.clone();dest.setPitch(0);
        Location old=r.pet.getLocation();
        if(p.isOnGround()&&Math.hypot(old.getX()-l.getX(),old.getZ()-l.getZ())>.015)
            dest.add(0,.24*Math.abs(Math.sin(t*.40)),0);
        if(old.distanceSquared(dest)>.0001||Math.abs(old.getYaw()-dest.getYaw())>1)r.pet.teleport(dest);
        if(t%2!=0)continue;
        int x=l.getBlockX(),z=l.getBlockZ(),elapsed=t-r.start;
        String hint="Walk into a gate";
        switch(r.game){
            case 0 -> {
                if(!chosen(p)){hint="Use compass to choose your permanent pet";break;}
                if(Math.hypot(x-7,z+3)<=2)go(p,5);
                else if(Math.hypot(x,z+12)<=2)go(p,6);
                else if(z>=9&&z<=11)for(int i=0;i<3;i++)if(Math.abs(x-(i-1)*9)<=2){go(p,i+1);break;}
            }
            case 1 -> {
                hint="Reach gold • checkpoint "+r.cp+"/10";
                if(p.isOnGround()&&l.getBlockY()==100){
                    Material floor=l.clone().subtract(0,.1,0).getBlock().getType();
                    if(floor==GOLD_BLOCK){win(p);continue;}
                    if(floor==SEA_LANTERN)r.cp=Math.max(r.cp,3*Math.round(z/18f));
                }
            }
            case 2 -> {
                hint=r.cookie?"Return to green":"Climb to the cookie";
                if(l.distanceSquared(guard.getLocation())<5){
                    r.cookie=false;move(p,at(1000,0,1));p.sendTitle("§cSpotted!","Try slipping past the other side",0,18,4);continue;
                }
                if(!r.cookie&&Math.abs(x-1000)<=2&&z>=21&&l.getY()>=104){
                    r.cookie=true;p.sendTitle("§6Cookie grabbed","Return to the green exit",3,25,5);
                }
                if(r.cookie&&Math.abs(x-1000)<=2&&z<=2&&z>=0){win(p);continue;}
            }
            case 3 -> {
                hint="Survive "+(25-elapsed/20)+"s • attack to repel";
                if(t>=pause&&t>=r.shield&&l.distanceSquared(vacuum.getLocation())<3.6&&p.hasLineOfSight(vacuum)){
                    r.start=t;r.shield=t+50;move(p,at(1494,0,-14));
                    p.sendTitle("§cCaught","Run again • attack nearby to repel",0,25,5);continue;
                }
                if(elapsed>=500){win(p);continue;}
            }
            case 4 -> hint="3–8 place • sneak + use removes • 9 palette";
            case 7 -> hint="Visiting • compass to return";
            case 5 -> {
                int bits=stat(p,"stars");
                hint=bits==7?"Click Mallow to change trail":"Stars "+Integer.bitCount(bits)+"/3 • search both ponds and path";
                for(int i=0;i<3;i++)if((bits&(1<<i))==0){
                    Location f=flowers.get(i);
                    p.spawnParticle(Particle.END_ROD,f,3,.2,.4,.2,.02);
                    if(l.distanceSquared(f)<4){
                        bits|=1<<i;put(p,"stars",bits);saveConfig();
                        p.playSound(l,Sound.ENTITY_EXPERIENCE_ORB_PICKUP,1,1);
                    }
                }
            }
            case 6 -> {
                int[] a=socks[r.sock];Location goal=r.cookie?at(1494,0,-14):at(1500+a[0],0,a[1]);
                double dist=l.distance(goal);
                hint=r.cookie?"Return to green":(a[0]<0?"Living room":"Bedroom")+" • "+(int)dist+" blocks";
                p.spawnParticle(Particle.END_ROD,goal,4,.45,.8,.4,.03);
                if(dist<2.2){
                    if(r.cookie){win(p);continue;}
                    r.cookie=true;p.sendTitle("§dSock found!","Return to green",4,32,6);
                }
            }
        }
        if(t%10==0)p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
            new net.md_5.bungee.api.chat.TextComponent("§e"+stat(p,"coins")+" coins  §f"+hint+"  §b"+
            (t<r.ready?"Charging":"Feather: move")+"  §aCompass: menu"));
    }
 }
}
