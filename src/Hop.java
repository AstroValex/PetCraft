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
 static final String MENU="§2PetCraft  •  Backyard";
 static final String[] names={"Backyard","Lily Leap","Cookie Heist","Vacuum Survival","My den"};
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
   String kind;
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
 void yard(){
    room(0,-14,23,40,GRASS_BLOCK,OAK_PLANKS);
    for(int s:new int[]{-1,1}){
        tree(s*16,17);tree(s*17,-6);
        for(int j=-12;j<26;j+=5)box(s*22,0,j,s*22,6,j,STRIPPED_OAK_LOG);
    }
    for(int i=-19;i<=19;i++)for(int z=-10;z<=22;z++)
        if(Math.abs(i)>10&&(i*i+z*17+221)%13==0)block(i,0,z,POPPY);
    box(-10,-1,0,10,-1,9,MOSS_BLOCK);
    for(int n=0;n<3;n++){
        int x=(n-1)*8;
        for(int j=0;j<8;j++)box(x-1,-1,j,x+1,-1,j,j%2==0?BIRCH_PLANKS:OAK_PLANKS);
        box(x-2,-1,8,x+2,-1,10,colors[n]);
        for(int s:new int[]{-1,1}){
            box(x+s*3,0,9,x+s*3,4,9,STRIPPED_SPRUCE_LOG);block(x+s*3,5,9,SHROOMLIGHT);
        }
        box(x-3,4,9,x+3,4,9,colors[n]);
        sign(x,2,8,"§f§l"+names[n+1]+"\n§eWalk in • +5 coins");tree(x,21);
    }
    sign(-6,3,-3,"§6Maple • your owner\n§fClick for your den");
    owner=actor(at(-6,0,-3),Villager.class,1.35);props.add(owner);
 }
 void games(){
    for(int i=0;i<pads.length;i++){
        int x=500+pads[i],z=i*5;
        disc(x,-1,z,2,i==10?GOLD_BLOCK:i%3==0?SEA_LANTERN:LIME_CONCRETE);
        disc(x,-2,z,2,GREEN_CONCRETE);block(x,-3,z,SHROOMLIGHT);
    }
    sign(500,2,50,"§6§lFINISH");
    for(int s:new int[]{-1,1})for(int z=0;z<=50;z+=10){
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
    sign(1000,5,22,"§6§lCOOKIE • step here");sign(1000,2,0,"§aEXIT");
    guard=actor(at(1000,0,11),Villager.class,2.1);props.add(guard);
    room(1500,-11,11,22,BLUE_TERRACOTTA,WARPED_PLANKS);
    for(int i=0;i<5;i++)disc(1500,-1,0,9-i*2,i%2==0?LIGHT_BLUE_WOOL:CYAN_WOOL);
    for(int s:new int[]{-1,1})box(1492,0,s*9,1508,0,s*9,ORANGE_WOOL);
    vacuum=actor(at(1500,0,0),ArmorStand.class,1);vacuum.setVisible(false);vacuum.setMarker(true);props.add(vacuum);
    panel(BLACK_CONCRETE,-1.25f,0,-1.25f,2.5f,.32f,2.5f);
    panel(QUARTZ_BLOCK,-1.15f,.32f,-1.15f,2.3f,.5f,2.3f);
    panel(REDSTONE_BLOCK,-.34f,.82f,-.34f,.68f,.21f,.68f);
    panel(TINTED_GLASS,-1,.36f,1.16f,2,.35f,.06f);
    vacuum.setCustomName("§c§lVACUUM");vacuum.setCustomNameVisible(true);
 }
 int den(Player p){return 2000+stat(p,"id")*64;}
 void furnish(Player p){
    int x=den(p);
    room(x,-4,6,15,SPRUCE_PLANKS,STRIPPED_OAK_WOOD);
    box(x-5,6,-3,x+5,6,10,BIRCH_PLANKS);
    box(x-4,2,11,x+4,4,11,LIGHT_BLUE_STAINED_GLASS);
    box(x-2,0,8,x+2,0,10,WHITE_WOOL);box(x-2,0,8,x+2,0,9,RED_WOOL);
    int mask=stat(p,"decor");
    if((mask&1)!=0)box(x-2,0,2,x+2,0,6,PINK_CARPET);
    for(int s:new int[]{-1,1}){
      if((mask&2)!=0)block(x+4*s,1,9,SEA_LANTERN);
      if((mask&4)!=0)block(x+4*s,0,4,FLOWERING_AZALEA);
    }
    if((mask&8)!=0)box(x-5,0,6,x-5,2,9,BOOKSHELF);
 }
 public void onEnable(){
    w=new WorldCreator("petcraft_yard").generator(new ChunkGenerator(){}).generateStructures(false).createWorld();
    w.setGameRule(GameRule.DO_MOB_SPAWNING,false);w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,false);
    w.setGameRule(GameRule.DO_WEATHER_CYCLE,false);w.setGameRule(GameRule.RANDOM_TICK_SPEED,0);
    w.setTime(1500);w.setStorm(false);w.setDifficulty(Difficulty.EASY);
    for(int x:new int[]{0,500,1000,1500})for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
        w.addPluginChunkTicket((x>>4)+i,j,this);
    yard();games();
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
    Run r=new Run();users.put(p,r);r.kind=getConfig().getString(k(p)+"animal","FROG");
    p.getInventory().clear();p.getInventory().setHeldItemSlot(0);
    p.getInventory().setItem(0,item(FEATHER,"§aUse • animal move"));
    p.getInventory().setItem(1,item(COMPASS,"§eUse • pets, games & home"));
    p.setGameMode(GameMode.ADVENTURE);p.setFoodLevel(20);
    p.getAttribute(Attribute.SCALE).setBaseValue(.65);p.setInvisible(true);p.setCollidable(false);
    go(p,0);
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
    move(p,switch(g){
        case 1 -> at(500,0,0);case 2 -> at(1000,0,1);case 3 -> at(1500,0,-7);
        case 4 -> at(den(p),0,0);default -> at(0,0,-5);
    });
    pet(p,r);p.getInventory().setHeldItemSlot(0);
    p.sendTitle("§a§l"+(g==0?"PETCRAFT • Backyard":names[g]),switch(g){
        case 1 -> "Leap to gold • glowing pads save progress";
        case 2 -> "Dodge Maple • climb the shelf • bring a cookie back";
        case 3 -> "Escape the vacuum for 25 seconds";
        case 4 -> "Use compass to buy decorations";
        default -> "Walk into a gate • use compass for pets";
    },5,55,10);
 }
 void menu(Player p){
    Inventory inv=Bukkit.createInventory(null,27,MENU);
    inv.setItem(2,item(FROG_SPAWN_EGG,"§aFrog • high leap"));
    inv.setItem(4,item(RABBIT_SPAWN_EGG,"§fRabbit • midair hop"));
    inv.setItem(6,item(FOX_SPAWN_EGG,"§6Fox • forward dash"));
    inv.setItem(9,item(GRASS_BLOCK,"§aBackyard"));
    for(int i=0;i<3;i++)inv.setItem(11+i*2,item(colors[i],"§e"+names[i+1]+" • play now"));
    inv.setItem(17,item(RED_BED,"§6My den"));
    inv.setItem(18,item(SUNFLOWER,"§e"+stat(p,"coins")+" Paw Coins"));
    for(int i=0;i<4;i++)inv.setItem(20+i,item(decor[i],"§f"+decor[i].name().replace('_',' ')+
        ((stat(p,"decor")&(1<<i))!=0?" §aOwned":" §6"+(i+1)*5+" coins • buy")));
    int guest=24;
    for(Player other:users.keySet())if(other!=p&&guest<27){
        inv.setItem(guest++,item(OAK_DOOR,"§aVisit "+other.getName()));
    }
    p.openInventory(inv);
 }
 @EventHandler public void click(InventoryClickEvent e){
    if(!(e.getWhoClicked() instanceof Player p)||!users.containsKey(p))return;
    e.setCancelled(true);
    if(!MENU.equals(e.getView().getTitle()))return;
    int slot=e.getRawSlot();
    String target=slot>=24&&slot<27&&e.getCurrentItem()!=null?
        ChatColor.stripColor(e.getCurrentItem().getItemMeta().getDisplayName()).replace("Visit ",""):"";
    Bukkit.getScheduler().runTask(this,()->{
        if(!users.containsKey(p)||!MENU.equals(p.getOpenInventory().getTitle()))return;
        p.closeInventory();Run r=users.get(p);
        if(!target.isEmpty()){
            Player host=Bukkit.getPlayerExact(target);
            if(host==null||!users.containsKey(host))return;
            furnish(host);r.game=4;move(p,at(den(host),0,0));pet(p,r);
            p.sendTitle("§e"+target+"'s den","Compass to return",5,30,5);
        }else if(slot==2||slot==4||slot==6){
            r.kind=slot==2?"FROG":slot==4?"RABBIT":"FOX";put(p,"animal",r.kind);saveConfig();
            pet(p,r);p.getInventory().setHeldItemSlot(0);
            p.sendTitle("§a"+r.kind,"Use feather to try your move",3,25,5);
        }else if(slot>=9&&slot<=17&&slot%2==1)go(p,(slot-9)/2);
        else if(slot>=20&&slot<=23){
            int bit=1<<(slot-20),cost=(slot-19)*5;
            if((stat(p,"decor")&bit)==0){
                if(stat(p,"coins")<cost){p.sendTitle("§eNeed more coins","Complete a game for +5",5,30,5);return;}
                put(p,"coins",stat(p,"coins")-cost);put(p,"decor",stat(p,"decor")|bit);saveConfig();
            }
            go(p,4);
        }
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
    if(e.getAction().name().startsWith("RIGHT"))ability(p);
    if(e.getAction().name().startsWith("LEFT"))bump(p);
 }
 @EventHandler public void interact(PlayerInteractEntityEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p)||e.getHand()!=EquipmentSlot.HAND)return;
    e.setCancelled(true);if(e.getRightClicked()==owner)go(p,4);else ability(p);
 }
 @EventHandler public void swing(PlayerAnimationEvent e){
    if(users.containsKey(e.getPlayer())&&e.getAnimationType()==PlayerAnimationType.ARM_SWING)bump(e.getPlayer());
 }
 void ability(Player p){
    if(p.getInventory().getItemInMainHand().getType()==COMPASS){menu(p);return;}
    Run r=users.get(p);if(t<r.ready)return;
    boolean rabbit=r.kind.equals("RABBIT"),fox=r.kind.equals("FOX");
    if(!rabbit&&!p.isOnGround())return;
    Location l=p.getLocation();l.setPitch(0);
    p.setVelocity(l.getDirection().multiply(fox?1.05:rabbit?.54:.63).setY(fox?.35:rabbit?.53:.74));
    r.ready=t+(rabbit?24:20);w.spawnParticle(Particle.CLOUD,l,8,.2,.1,.2,.02);
    p.playSound(l,Sound.ENTITY_FROG_LONG_JUMP,1,1.2f);
 }
 void bump(Player p){
    Run r=users.get(p);if(t<r.bump||r.game==0||r.game==4)return;
    r.bump=t+80;Location l=p.getLocation();
    w.spawnParticle(Particle.CLOUD,l,24,.9,.2,.9,.05);
    for(Player o:users.keySet())if(o!=p&&users.get(o).game==r.game&&l.getWorld()==o.getWorld()&&l.distanceSquared(o.getLocation())<12){
        Vector v=o.getLocation().toVector().subtract(l.toVector()).setY(0);
        if(v.lengthSquared()>.001)o.setVelocity(v.normalize().multiply(.46).setY(.29));
    }
    if(r.game==3&&l.distanceSquared(vacuum.getLocation())<20)vacuum.teleport(at(1500,0,l.getZ()>0?-8:8));
 }
 public boolean onCommand(CommandSender s,Command c,String label,String[] a){
    if(s instanceof Player p&&users.containsKey(p))menu(p);return true;
 }
 void win(Player p){
    put(p,"coins",stat(p,"coins")+5);saveConfig();go(p,0);
    p.sendTitle("§6+5 Paw Coins","§fUse compass to decorate your den",5,45,10);
    p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
 }
 void hazards(){
    Location pos=at(1000+5*Math.sin(t*.05),0,11);guard.teleport(pos);
    Player target=null;double best=Double.MAX_VALUE;
    for(Player p:users.keySet())if(users.get(p).game==3&&p.getWorld()==w){
        double d=vacuum.getLocation().distanceSquared(p.getLocation());
        if(d<best){best=d;target=p;}
    }
    if(target==null){vacuum.teleport(at(1500,0,0));return;}
    Location l=vacuum.getLocation();Vector v=target.getLocation().toVector().subtract(l.toVector()).setY(0);
    if(v.lengthSquared()>.01){
        l.setDirection(v);l.add(v.normalize().multiply(.39));vacuum.teleport(l);
        w.spawnParticle(Particle.CLOUD,l,3,.25,.1,.25,.02);
    }
 }
 void loop(){
    t++;if(t%2==0){
       hazards();
       for(BlockDisplay part:shell)part.teleport(vacuum.getLocation());
    }
    for(Player p:new ArrayList<>(users.keySet())){
        Run r=users.get(p);Location l=p.getLocation();
        if(p.getWorld()!=w){go(p,0);continue;}
        if(l.getY()<96){
            if(r.game==1)move(p,at(500+pads[r.cp],0,5*r.cp));else go(p,0);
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
                if(z>=8&&z<=10)for(int i=0;i<3;i++)if(Math.abs(x-(i-1)*8)<=2){go(p,i+1);break;}
            }
            case 1 -> {
                hint="Reach gold • checkpoint "+r.cp+"/10";
                if(p.isOnGround()&&l.getBlockY()==100){
                    Material floor=l.clone().subtract(0,.1,0).getBlock().getType();
                    if(floor==GOLD_BLOCK){win(p);continue;}
                    if(floor==SEA_LANTERN)r.cp=Math.max(r.cp,3*Math.round(z/15f));
                }
            }
            case 2 -> {
                hint=r.cookie?"Return to green":"Climb to the cookie";
                if(l.distanceSquared(guard.getLocation())<8){
                    r.cookie=false;move(p,at(1000,0,1));p.sendTitle("§cSpotted!","Try slipping past the other side",0,18,4);continue;
                }
                if(!r.cookie&&Math.abs(x-1000)<=2&&z>=21&&l.getY()>=104){
                    r.cookie=true;p.sendTitle("§6Cookie grabbed","Return to the green exit",3,25,5);
                }
                if(r.cookie&&Math.abs(x-1000)<=2&&z<=2&&z>=0){win(p);continue;}
            }
            case 3 -> {
                hint="Survive "+(25-elapsed/20)+"s • attack to repel";
                if(t>=r.shield&&l.distanceSquared(vacuum.getLocation())<3.6){
                    r.start=t;r.shield=t+50;move(p,at(1500,0,-7));vacuum.teleport(at(1500,0,6));
                    p.sendTitle("§cCaught","Run again • attack nearby to repel",0,25,5);continue;
                }
                if(elapsed>=500){win(p);continue;}
            }
            case 4 -> hint="Compass • shop or backyard";
        }
        if(t%10==0)p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
            new net.md_5.bungee.api.chat.TextComponent("§e"+stat(p,"coins")+" coins  §f"+hint+"  §b"+
            (t<r.ready?"Charging":"Feather: move")+"  §aCompass: menu"));
    }
 }
}
