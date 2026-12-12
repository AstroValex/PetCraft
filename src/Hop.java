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
 static final String[] names={"Backyard","Lily Rescue","Cookie Heist","Vacuum Survival","My land","Frogfen","Fetch"};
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
   Rig rig=new Rig();
   int page,pickReady,digReady,saved;
   org.bukkit.block.BlockState removed;
   Inventory panel;
   org.bukkit.boss.BossBar bar;
   List<ItemDisplay> things=new ArrayList<>();
   ItemDisplay carried;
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
    disc(0,-1,-12,3,PINK_CONCRETE);sign(0,2,-12,"§d§lFetch\n§fExplore the house");
 }
 void fen(){
    int c=-500;
    disc(c,-2,0,24,CLAY);disc(c,-1,0,24,MOSS_BLOCK);
    for(int s:new int[]{-1,1}){
        disc(c+s*10,-1,0,7,WATER);tree(c+s*16,10);tree(c+s*15,-11);
        for(int z:new int[]{-5,5}){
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
    forest(c);mallow(c);
 }
 void forest(int c){
    Random rand=new Random(141);
    for(int i=0;i<26;i++){
        double angle=i*Math.PI/13;
        int x=c+(int)Math.round(Math.cos(angle)*20),z=(int)Math.round(Math.sin(angle)*20),height=10+rand.nextInt(8);
        box(x-1,0,z-1,x+1,height,z+1,DARK_OAK_LOG);
        for(int j=-3;j<=3;j++)disc(x,height+j,z,6-Math.abs(j),i%3==0?FLOWERING_AZALEA_LEAVES:DARK_OAK_LEAVES);
        for(int s:new int[]{-1,1}){
            int a=x+3*s;
            box(Math.min(a,x),height-5,z,Math.max(x,a),height-5,z,DARK_OAK_LOG);
            box(a,height-8,z,a,height-6,z,CHAIN);
            block(a,height-9,z,OCHRE_FROGLIGHT);
        }
    }
    for(int i=0;i<145;i++){
        int x=rand.nextInt(35)-17,z=rand.nextInt(35)-17;
        if(Math.abs(x)<4||Math.hypot(x,z)>17||Math.abs(z)<8||z>7&&Math.abs(x)<9)continue;
        if(w.getBlockAt(c+x,100,z).getType()==AIR)block(c+x,0,z,i%4==0?FLOWERING_AZALEA:i%3==0?ALLIUM:FERN);
    }
    // Lantern bridge and a concealed root arch
    for(int s:new int[]{-1,1}){
        box(c+s*4,0,-1,c+s*4,0,1,SPRUCE_PLANKS);
        for(int i=5;i<=15;i++)for(int z=-1;z<=1;z++)block(c+s*i,0,z,SPRUCE_PLANKS);
        for(int i:new int[]{5,14})for(int z:new int[]{-2,2}){
            box(c+s*i,0,z,c+s*i,1,z,SPRUCE_FENCE);block(c+s*i,2,z,SHROOMLIGHT);
        }
        for(int i=0;i<4;i++){
            int x=c+s*(6+i*3),z=-9-i%2*3;
            box(x,0,z,x,2+i,z,MUSHROOM_STEM);disc(x,3+i,z,2,i%2==0?WARPED_WART_BLOCK:RED_MUSHROOM_BLOCK);
            block(x,2+i,z,PEARLESCENT_FROGLIGHT);
        }
    }
    for(int x:new int[]{-3,3})box(c+x,0,-16,c+x,5,-16,MOSSY_STONE_BRICKS);
    box(c-3,5,-16,c+3,6,-16,MOSS_BLOCK);
    for(int x:new int[]{-2,2})box(c+x,2,-16,c+x,4,-16,OAK_LEAVES);
    for(int[] pt:new int[][]{{-12,12},{12,-10},{1,-18}}){
        int x=c+pt[0],z=pt[1];box(x,0,z,x,2,z,AIR);
        Location l=at(x,.64,z);
        flowers.add(l);props.add(showItem(l,NETHER_STAR,.53f,null));
    }
 }
 void mallow(int c){
    Location pos=at(c,0,7);pos.setYaw(180);sage=actor(pos,Frog.class,2.2);
    sage.setRotation(180,0);props.add(sage);
    Rig outfit=new Rig();
    outfit.add(pos,PURPLE_CONCRETE,0,1.02,0,1.69,.14,1.36);
    outfit.add(pos,PURPLE_WOOL,0,1.16,0,1.04,.44,.96);
    outfit.add(pos,GOLD_BLOCK,0,1.22,0,1.06,.09,.98);
    outfit.add(pos,PURPLE_CONCRETE,-.08,1.6,0,.72,.34,.66);
    outfit.add(pos,PURPLE_WOOL,-.24,1.94,0,.43,.33,.39);
    outfit.add(pos,AMETHYST_BLOCK,-.46,2.22,0,.24,.23,.24);
    outfit.add(pos,SPRUCE_LOG,.94,0,.13,.11,1.83,.11);
    outfit.add(pos,OCHRE_FROGLIGHT,.94,1.8,.13,.32,.32,.32);
    props.addAll(outfit.parts);
    sign(c,3,7,"§d§lMallow\n§fTalk • forest secrets");
 }
 String clue(int bits){
    return (bits&1)==0?"Beyond the western pond, near cherry roots":(bits&2)==0?"Across the eastern pond, among mushrooms":(bits&4)==0?"Behind the old stone arch":"Return to Mallow • claim your hat";
 }
 void wizard(Player p){
    int bits=stat(p,"stars");
    if(bits!=7){p.sendTitle("§dMallow",clue(bits),5,80,10);return;}
    if(stat(p,"gift")==0&&users.get(p).game==5){
        put(p,"gift",1);put(p,"wear",stat(p,"wear")|1);saveConfig();pet(p,users.get(p));
        p.sendTitle("§dWizard hat equipped","Wardrobe • show self to preview",5,55,10);return;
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
 static final Material[] palette={CHERRY_PLANKS,SPRUCE_LOG,WHITE_CONCRETE,GLASS,SHROOMLIGHT,AZALEA_LEAVES,MOSS_BLOCK,BIRCH_PLANKS,BRICKS,BOOKSHELF,PINK_WOOL,AMETHYST_BLOCK,STONE_BRICKS,DARK_OAK_PLANKS,GOLD_BLOCK,CYAN_WOOL};
 void tools(Player p,boolean home){
    p.setGameMode(home?GameMode.SURVIVAL:GameMode.ADVENTURE);
    for(int i=0;i<9;i++)p.getInventory().setItem(i,null);
    p.getInventory().setItem(1,item(COMPASS,"§eMenu"));
    if(!home){p.getInventory().setItem(0,item(FEATHER,"§aUse • animal move"));return;}
    for(int i=0;i<8;i++)p.getInventory().setItem(i==0?0:i+1,new ItemStack(palette[i+8*stat(p,"page")],64));
 }
 boolean editable(Player p,org.bukkit.block.Block b){
    int x=b.getX()-den(p),z=b.getZ(),y=b.getY()-100;
    return users.containsKey(p)&&users.get(p).game==4&&b.getWorld()==w&&Math.hypot(x,z)<=radius(p)&&y>=-3&&y<=20&&
        !(Math.abs(x)<=1&&Math.abs(z)<=1&&y>=-1&&y<=3);
 }
 @EventHandler public void place(org.bukkit.event.block.BlockPlaceEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p))return;
    if(!editable(p,e.getBlock())||!Arrays.asList(palette).contains(e.getBlock().getType())){
        e.setCancelled(true);return;
    }
    int slot=p.getInventory().getHeldItemSlot();Material type=e.getBlock().getType();
    Bukkit.getScheduler().runTask(this,()->{
        if(users.containsKey(p)&&users.get(p).game==4){
            ItemStack it=p.getInventory().getItem(slot);
            if(it!=null&&it.getType()==type)it.setAmount(64);
        }
    });
 }
 @EventHandler public void prevent(org.bukkit.event.block.BlockBreakEvent e){
    if(users.containsKey(e.getPlayer()))e.setCancelled(true);
 }
 @EventHandler public void hunger(FoodLevelChangeEvent e){if(users.containsKey(e.getEntity()))e.setCancelled(true);}
 void dig(Player p,PlayerInteractEvent e){
    Run r=users.get(p);var b=e.getClickedBlock();
    if(t<r.digReady||b==null||!editable(p,b)||b.getType().isAir()||b.isLiquid())return;
    r.digReady=t+8;
    r.removed=b.getState();b.setType(AIR,false);p.playSound(b.getLocation(),Sound.BLOCK_WOOD_BREAK,.55f,1);
 }
 static final Material[] loot={CLOCK,SPYGLASS,HONEY_BOTTLE,COMPASS,LEATHER_BOOTS,MUSIC_DISC_CAT,BRUSH,GOLDEN_CARROT};
 static final String[] titles={"Pocket watch","Brass telescope","Honey jar","Lost compass","Leather boots","Green record","Paintbrush","Golden carrot"};
 static final int[][] spots={{-19,11},{16,12},{-12,-13},{18,-10},{-11,0},{14,3},{-6,11},{6,-12},{-16,-6},{5,11},{-10,8},{11,-10}};
 void cleanup(Run r){
    for(Entity a:r.things)a.remove();
    r.things.clear();
    if(r.carried!=null)r.carried.remove();r.carried=null;
    if(r.bar!=null)r.bar.removeAll();r.bar=null;
 }
 ItemDisplay showItem(Location l,Material m,float scale,Player only){
    ItemDisplay d=w.spawn(l,ItemDisplay.class,e->{
        e.setPersistent(false);e.setVisibleByDefault(only==null);
        e.setItemStack(new ItemStack(m));e.setBillboard(Display.Billboard.VERTICAL);
        e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        var tr=e.getTransformation();tr.getScale().set(scale,scale,scale);e.setTransformation(tr);
        e.setTeleportDuration(2);
    });
    if(only!=null)only.showEntity(this,d);return d;
 }
 void objective(Player p,Run r,String label){
    r.bar=Bukkit.createBossBar(label,org.bukkit.boss.BarColor.YELLOW,org.bukkit.boss.BarStyle.SOLID);
    r.bar.addPlayer(p);
 }
 void fetch(Player p,Run r){
    List<Integer> order=new ArrayList<>();for(int i=0;i<spots.length;i++)order.add(i);
    Collections.shuffle(order);
    for(int i=0;i<loot.length;i++){
        int[] a=spots[order.get(i)];
        r.things.add(showItem(at(1500+a[0],.64,a[1]),loot[i],1.28f,p));
    }
    int prev=stat(p,"previous");
    r.sock=(prev+1+java.util.concurrent.ThreadLocalRandom.current().nextInt(loot.length-1))%loot.length;
    put(p,"previous",r.sock);
    objective(p,r,"§eFind the "+titles[r.sock]+"  •  Use nearby to pick up");
    p.getInventory().setItem(0,item(PAPER,"§6Pick up / deliver"));
 }
 boolean clearPath(Player p,Location end){
    Location start=p.getEyeLocation();Vector v=end.toVector().subtract(start.toVector());
    return v.length()<.1||w.rayTraceBlocks(start,v,v.length(),FluidCollisionMode.NEVER,true)==null;
 }
 boolean pickup(Player p,Run r){
    if(r.game!=6)return false;
    if(t<r.pickReady)return true;
    r.pickReady=t+6;
    if(r.cookie){
        if(p.getLocation().distanceSquared(at(1494,0,-14))<10){
            put(p,"finds",stat(p,"finds")+1);win(p);
        }else p.sendTitle("","Return to the wicker basket by the curtains",2,22,4);
        return true;
    }
    int close=-1;double best=2.5*2.5;
    for(int i=0;i<r.things.size();i++){
        ItemDisplay a=r.things.get(i);double dist=a.getLocation().distanceSquared(p.getEyeLocation());
        if(dist<best&&clearPath(p,a.getLocation())){close=i;best=dist;}
    }
    if(close<0){p.sendTitle("","Stand next to the "+titles[r.sock],1,18,3);return true;}
    if(close!=r.sock){p.sendTitle("","That's the "+titles[close]+" • keep looking",1,24,3);return true;}
    r.cookie=true;r.things.get(close).remove();
    r.carried=showItem(p.getLocation().add(0,1.94,0),loot[r.sock],1.65f,null);
    r.bar.setTitle("§aCarrying "+titles[r.sock]+"  •  Use at the basket");
    p.playSound(p.getLocation(),Sound.ENTITY_ITEM_PICKUP,1,1.1f);return true;
 }
 void lights(Player p){
    p.setPlayerTime(6000,false);
    p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION,24000,0,false,false,false));
 }
 void rescue(Player p, Run r){
    for(int i:new int[]{2,5,8})r.things.add(showItem(at(500+pads[i],.8,6*i),TADPOLE_BUCKET,1.05f,p));
    objective(p,r,"Rescue 3 tadpoles • bring them to gold");
 }
 void river(Player p,Run r,Location l){
    for(int j=0;j<3;j++){
        var baby=r.things.get(j);
        if((r.saved&(1<<j))==0&&baby.getLocation().distanceSquared(l)<4){
            r.saved|=1<<j;baby.remove();p.playSound(l,Sound.ENTITY_EXPERIENCE_ORB_PICKUP,1,1);
            int n=Integer.bitCount(r.saved);
            r.bar.setTitle(n==3?"All aboard • reach the gold nest":"Tadpoles rescued • "+n+"/3");
        }
    }
    // Fireflies sweep across the river. A red pulse signals a gust.
    int phase=(t-r.start)%140;
    if(phase>100){
        p.spawnParticle(Particle.FLAME,l.clone().add(-1.6,.45,0),3,.1,.1,1,.01);
        if((phase==138||phase==139)&&!p.isSneaking())p.setVelocity(p.getVelocity().add(new Vector(.33,.08,0)));
    }
    if(!p.isOnGround()||l.getBlockY()!=100)return;
    Material floor=l.clone().subtract(0,.1,0).getBlock().getType();
    if(floor==GOLD_BLOCK){
        if(r.saved==7)win(p);
        else{
            int missing=(r.saved&1)==0?2:(r.saved&2)==0?5:8;
            move(p,at(500+pads[missing-1],0,6*(missing-1)));
            p.sendTitle("§eOne got left behind","Land beside the bucket",0,28,4);
        }
    }else if(floor==SEA_LANTERN)r.cp=Math.max(r.cp,3*Math.round(l.getBlockZ()/18f));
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
    w.setTime(6000);w.setStorm(false);w.setDifficulty(Difficulty.EASY);
    for(int x:new int[]{0,500,1000,1500,-500})for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
        w.addPluginChunkTicket((x>>4)+i,j,this);
    for(int i=-33;i<=-30;i++)for(int j=-2;j<=1;j++)w.addPluginChunkTicket(i,j,this);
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
    cleanup(r);r.rig.clear();p.resetPlayerTime();
    p.removePotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION);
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
 // A rig of displays has no mob AI, hitbox or collision response.
 static class Rig {
    final List<BlockDisplay> parts=new ArrayList<>();
    final List<BlockDisplay> legs=new ArrayList<>();
    Location last;
    boolean walking;
    void add(Location l,Material m,double x,double y,double z,double width,double height,double length){
        BlockDisplay d=l.getWorld().spawn(l,BlockDisplay.class);
        d.setPersistent(false);d.setTeleportDuration(2);d.setBlock(m.createBlockData());
        var tr=d.getTransformation();
        tr.getTranslation().set((float)(x-width/2),(float)y,(float)(z-length/2));
        tr.getScale().set((float)width,(float)height,(float)length);d.setTransformation(tr);
        d.setViewRange(.7f);parts.add(d);
    }
    void clear(){for(var d:parts)d.remove();parts.clear();legs.clear();last=null;}
    void follow(Location l,boolean ground,int tick){
        l=l.clone();l.setPitch(0);
        boolean moving=last!=null&&last.distanceSquared(l)>.0001;
        if(last!=null&&!moving&&!walking&&Math.abs(last.getYaw()-l.getYaw())<1)return;
        walking=moving;last=l.clone();
        if(ground&&moving)l.add(0,.065*Math.abs(Math.sin(tick*.38)),0);
        for(BlockDisplay d:parts){
            int i=legs.indexOf(d);
            if(i<0||!ground||!moving)d.teleport(l);
            else d.teleport(l.clone().add(0,Math.max(0,.085*Math.sin(tick*.47+i*Math.PI)),0));
        }
    }
 }
 void pet(Player p,Run r){
    Rig a=r.rig;a.clear();
    Location l=p.getLocation();l.setPitch(0);
    boolean frog=r.kind.equals("FROG"),fox=r.kind.equals("FOX");
    Material fur=frog?LIME_TERRACOTTA:fox?ORANGE_CONCRETE:WHITE_WOOL;
    int wear=stat(p,"wear");
    a.add(l,fur,0,.14,-.10,.51,.37,.63);
    a.add(l,fur,0,.36,.19,.57,.39,.44);
    a.add(l,frog?END_STONE:WHITE_CONCRETE,0,.32,.4,.43,.17,.07);
    if(!frog){
        a.add(l,fox?ORANGE_WOOL:WHITE_WOOL,0,.27,-.54,.23,.24,.34);
        if(fox)a.add(l,WHITE_WOOL,0,.31,-.74,.23,.2,.14);
        a.add(l,fox?BLACK_CONCRETE:PINK_CONCRETE,0,.43,.45,.09,.07,.06);
    }
    for(int s:new int[]{-1,1}){
        for(int j:new int[]{-1,1}){
            a.add(l,fur,s*.19,.02,j*.23-.06,.16,.16,.23);
            BlockDisplay leg=a.parts.get(a.parts.size()-1);
            if(s<0)a.legs.add(leg);else a.legs.add(0,leg);
        }
        if(frog)a.add(l,fur,s*.2,.64,.28,.18,.16,.2);
        else{
            a.add(l,fur,s*.18,.73,.15,.14,fox?.20:.39,.14);
            a.add(l,fox?BLACK_WOOL:PINK_WOOL,s*.18,fox?.86:.81,.21,.09,fox?.08:.26,.04);
        }
        a.add(l,BLACK_CONCRETE,s*.165,.55,.414,.085,.115,.04);
        a.add(l,WHITE_CONCRETE,s*.15,.62,.44,.038,.04,.018);
        if((wear&2)!=0){
            a.add(l,BLACK_CONCRETE,s*.16,.5,.47,.25,.2,.025);
            a.add(l,CYAN_STAINED_GLASS,s*.16,.52,.49,.20,.16,.028);
            a.add(l,SEA_LANTERN,s*.16-.05,.62,.51,.055,.025,.012);
        }
    }
    if((wear&1)!=0){
        double y=frog?.8:.77;
        a.add(l,PURPLE_CONCRETE,0,y,.17,.75,.055,.61);
        a.add(l,PURPLE_WOOL,0,y+.05,.17,.42,.25,.35);
        a.add(l,GOLD_BLOCK,0,y+.075,.17,.44,.065,.37);
        a.add(l,AMETHYST_BLOCK,-.06,y+.30,.17,.24,.13,.23);
    }
    if((wear&2)!=0)a.add(l,BLACK_CONCRETE,0,.59,.47,.10,.04,.028);
    if((wear&4)!=0){
        a.add(l,RED_WOOL,0,.17,-.13,.55,.37,.55);
        a.add(l,WHITE_WOOL,0,.36,.113,.59,.105,.1);
        a.add(l,GOLD_BLOCK,0,.24,.157,.09,.09,.05);
    }
    if(stat(p,"show")==0||r.game==4)for(var d:a.parts)p.hideEntity(this,d);
 }
 void move(Player p,Location l){p.teleport(l);p.setVelocity(new Vector());p.setFallDistance(0);}
 void go(Player p,int g){
    Run r=users.get(p);cleanup(r);r.saved=0;r.game=g;r.cp=0;r.cookie=false;r.start=t;r.ready=t;r.shield=t+45;
    if(g==4)furnish(p);
    tools(p,g==4);

    move(p,switch(g){
        case 1 -> at(500,0,0);case 2 -> at(1000,0,1);case 3 -> at(1494,0,-14);
        case 4 -> at(den(p),0,0);case 5 -> at(-500,0,0);case 6 -> at(1494,0,-14);default -> at(0,0,-5);
    });
    pet(p,r);p.getInventory().setHeldItemSlot(0);lights(p);
    if(g==6)fetch(p,r);
    if(g==1)rescue(p,r);
    if(g==5)objective(p,r,"§dFrogfen • "+clue(stat(p,"stars")));
    p.sendTitle("§a§l"+(g==0?"PETCRAFT • Meadow":names[g]),switch(g){
        case 1 -> "Collect the buckets • crouch during gusts";
        case 2 -> "Dodge Maple • climb the shelf • bring a cookie back";
        case 3 -> "Escape the vacuum for 25 seconds";
        case 4 -> "Place normally • attack removes one block";
        case 5 -> "Meet Mallow at the mushroom tower";
        case 6 -> "Search the house • Use to pick up";
        default -> chosen(p)?"Walk into a gate • compass to travel":"Choose once • click a pet, then confirm";
    },5,55,10);
 }
 static final String[] pets={"FROG","RABBIT","FOX"};
 boolean chosen(Player p){return getConfig().contains(k(p)+"species");}
 static final String[] pages={"PetCraft","Adventures","Wardrobe","My land","Friends","Choose a pet"};
 static final String[] rewards={"Wizard hat","Moon shades","Berry coat"};
 boolean unlocked(Player p,int i){
    return switch(i){case 0->stat(p,"gift")==1;case 1->stat(p,"finds")>=1;default->stat(p,"wins")>=3;};
 }
 void menu(Player p){page(p,chosen(p)?0:5);}
 void page(Player p,int n){
    Run r=users.get(p);r.page=n;
    Inventory inv=Bukkit.createInventory(null,9,"§2"+pages[n]);
    r.panel=inv;
    if(n>0&&n!=5)inv.setItem(0,item(ARROW,"§fBack"));
    switch(n){
        case 0 -> {
            inv.setItem(1,item(GRASS_BLOCK,"§aMeadow"));
            inv.setItem(3,item(MAP,"§bAdventures"));
            inv.setItem(5,item(CHERRY_SAPLING,"§aMy land • "+stat(p,"coins")+" coins"));
            inv.setItem(7,item(LEATHER_CHESTPLATE,"§dWardrobe"));
        }
        case 1 -> {
            inv.setItem(2,item(AMETHYST_SHARD,"§dFrogfen • wizard quest"));
            inv.setItem(3,item(RABBIT_HIDE,"§6Fetch • search the house"));
            inv.setItem(4,item(MINECART,"§cVacuum chase"));
            inv.setItem(5,item(COOKIE,"§eCookie heist"));
            inv.setItem(6,item(LILY_PAD,"§aLily rescue"));
        }
        case 2 -> {
            String[] needs={"Visit Mallow with three stars","Deliver a lost item","Win three games • "+stat(p,"wins")+"/3"};
            Material[] icons={PURPLE_WOOL,SPYGLASS,RED_WOOL};
            for(int i=0;i<3;i++)inv.setItem(i+2,item(icons[i],"§d"+rewards[i]+" §f• "+
                (!unlocked(p,i)?needs[i]:(stat(p,"wear")&(1<<i))==0?"Equip":"Remove")));
            inv.setItem(6,item(ENDER_EYE,stat(p,"show")==0?"§aShow self • use third person":"§eHide self • first person"));
            inv.setItem(8,item(CHERRY_LEAVES,stat(p,"stars")==7?"§dCycle trail":"§7Trails • complete Frogfen"));
        }
        case 3 -> {
            inv.setItem(2,item(OAK_LOG,"§aGo home & build"));
            inv.setItem(4,item(MOSS_BLOCK,stat(p,"level")>=3?"§aFully grown":"§aExpand for "+price(p)+" coins • have "+stat(p,"coins")));
            inv.setItem(6,item(OAK_DOOR,"§bVisit friends"));
            if(r.game==4&&r.removed!=null)inv.setItem(7,item(CLOCK,"§eUndo last removal"));
            if(r.game==4)inv.setItem(8,item(BRICKS,"§eSwitch building palette"));
        }
        case 4 -> {
            int slot=2;
            for(Player o:users.keySet())if(o!=p&&chosen(o)&&slot<=8)
                inv.setItem(slot++,item(OAK_DOOR,"§aVisit "+o.getName()));
            if(slot==2)inv.setItem(4,item(FEATHER,"§7No friends online"));
        }
        case 5 -> {
            inv.setItem(1,item(FROG_SPAWN_EGG,"§aFrog • high leap"));
            inv.setItem(3,item(RABBIT_SPAWN_EGG,"§fRabbit • midair hop"));
            inv.setItem(5,item(FOX_SPAWN_EGG,"§6Fox • forward dash"));
            if(r.pick!=null)inv.setItem(8,item(LIME_DYE,"§eConfirm "+r.pick+" permanently"));
        }
    }
    p.openInventory(inv);
 }
 int price(Player p){return 5+5*stat(p,"level");}
 @EventHandler public void click(InventoryClickEvent e){
    if(!(e.getWhoClicked() instanceof Player p)||!users.containsKey(p))return;
    e.setCancelled(true);Run r=users.get(p);
    int s=e.getRawSlot();Inventory inv=e.getView().getTopInventory();
    if(!inv.equals(r.panel)||s<0||s>=9||inv.getItem(s)==null)return;
    String label=ChatColor.stripColor(inv.getItem(s).getItemMeta().getDisplayName());
    Bukkit.getScheduler().runTask(this,()->{
        if(users.get(p)!=r||!inv.equals(p.getOpenInventory().getTopInventory()))return;
        p.closeInventory();
        if(!chosen(p)){
            if(s==8&&r.pick!=null){r.kind=r.pick;put(p,"species",r.kind);saveConfig();go(p,0);}
            else {r.pick=pets[(s-1)/2];menu(p);}
            return;
        }
        if(s==0){menu(p);return;}
        switch(r.page){
            case 0 -> {if(s==1)go(p,0);else page(p,s==3?1:s==5?3:2);}
            case 1 -> go(p,new int[]{5,6,3,2,1}[s-2]);
            case 2 -> {
                if(s==6)put(p,"show",1-stat(p,"show"));
                else if(s==8){if(stat(p,"gift")==1)wizard(p);else go(p,5);return;}
                else if(unlocked(p,s-2))put(p,"wear",stat(p,"wear")^(1<<(s-2)));
                else {p.sendTitle("§d"+rewards[s-2],label.substring(label.indexOf("•")+1),3,40,6);return;}
                saveConfig();pet(p,r);
                if(r.game==4||stat(p,"show")==0)p.sendTitle("","§fSaved • show self outside your land to preview",3,35,4);
                else if(s==6)p.sendTitle("","Use third person • hide self for first person",3,38,5);
            }
            case 3 -> {
                if(s==2)go(p,4);
                if(s==6)page(p,4);
                if(s==7&&r.game==4&&r.removed!=null){
                    var b=r.removed.getBlock();
                    if(editable(p,b)&&b.getType().isAir()&&w.getNearbyEntities(org.bukkit.util.BoundingBox.of(b),a->a instanceof Player).isEmpty()){
                        r.removed.update(true,false);r.removed=null;
                    }else p.sendTitle("","Move clear of the empty space first",2,30,3);
                }
                if(s==8&&r.game==4){put(p,"page",1-stat(p,"page"));tools(p,true);}
                if(s==4){
                    int cost=price(p);
                    if(stat(p,"level")>=3||stat(p,"coins")<cost){
                        p.sendTitle("§e"+stat(p,"coins")+" coins",stat(p,"level")>=3?"Fully grown":"Win an activity for +5",5,30,5);return;
                    }
                    put(p,"coins",stat(p,"coins")-cost);put(p,"level",stat(p,"level")+1);saveConfig();go(p,4);
                }
            }
            case 4 -> {
                if(!label.startsWith("Visit "))return;
                Player host=Bukkit.getPlayerExact(label.substring(6));
                if(host==null||!users.containsKey(host))return;
                cleanup(r);furnish(host);r.game=7;tools(p,false);move(p,at(den(host),0,0));pet(p,r);
                p.sendTitle("§e"+host.getName()+"'s land","Compass to return",5,30,5);
            }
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
    Run r=users.get(p);
    boolean right=e.getAction().name().startsWith("RIGHT");
    if(r.game==4&&p.getInventory().getHeldItemSlot()!=1){
        if(!right){e.setCancelled(true);if(e.getAction()==org.bukkit.event.block.Action.LEFT_CLICK_BLOCK)dig(p,e);}
        return;
    }
    e.setCancelled(true);
    if(right)ability(p);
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
    Run r=users.get(p);if(r.game==4||pickup(p,r)||p.isSneaking()||t<r.ready||p.getInventory().getHeldItemSlot()!=0)return;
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
    put(p,"wins",stat(p,"wins")+1);put(p,"coins",stat(p,"coins")+5);saveConfig();go(p,0);
    p.sendTitle("§6+5 Paw Coins","§fCompass • expand your land",5,45,10);
    p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
 }
 final boolean[] nav=new boolean[Route.W*Route.H];
 int pause,way=-1;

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
    // Padded laundry hamper, open at the front
    h(-8,-1,-16,-4,-1,-12,STRIPPED_BIRCH_WOOD);
    for(int y=0;y<4;y++){
        Material trim=y%2==0?BAMBOO_MOSAIC:STRIPPED_OAK_WOOD;
        h(-8,y,-16,-4,y,-16,trim);
        for(int x:new int[]{-8,-4})h(x,y,-15,x,y,-13,trim);
    }
    h(-8,4,-16,-4,4,-16,PINK_WOOL);sign(1494,4,-13,"§6§lLaundry basket");
    // Curtains, padded window seat, console, vase and plants
    for(int s:new int[]{-1,1})for(int x:new int[]{-13,12}){
        for(int dx:new int[]{-5,5})h(x+dx,4,16*s,x+dx,13,16*s,RED_WOOL);
        h(x-6,13,16*s,x+6,13,16*s,STRIPPED_DARK_OAK_LOG);
        h(x-4,3,16*s,x+4,3,16*s,BIRCH_SLAB);
    }
    h(-3,0,-4,-1,1,4,STRIPPED_SPRUCE_WOOD);
    for(int z:new int[]{-3,0,3})h(-3,1,z,-3,1,z+1,OCHRE_FROGLIGHT);
    h(-23,0,-15,-21,3,-13,TERRACOTTA);
    h(-22,4,-14,-22,8,-14,GREEN_WOOL);
    for(int y=7;y<=10;y++)disc(1478,y,-14,y==10?1:2,y%2==0?FLOWERING_AZALEA_LEAVES:AZALEA_LEAVES);
    // Toy chest, tumbling toy blocks and wall picture
    h(3,0,14,9,3,16,WARPED_PLANKS);h(3,4,16,9,7,16,STRIPPED_WARPED_STEM);
    h(5,2,13,7,2,13,GOLD_BLOCK);
    h(6,0,7,7,1,8,RED_WOOL);h(4,0,6,5,1,7,BLUE_WOOL);h(5,2,7,6,3,8,YELLOW_WOOL);
    h(23,6,-14,23,12,-8,DARK_OAK_PLANKS);h(23,7,-13,23,11,-9,CYAN_WOOL);
    h(23,8,-11,23,10,-11,PINK_WOOL);h(23,9,-12,23,9,-10,PINK_WOOL);
    h(23,9,-11,23,9,-11,SHROOMLIGHT);
    for(int z:new int[]{-10,10})for(int x:new int[]{-16,16})
        h(x-1,14,z-1,x+1,14,z+1,PEARLESCENT_FROGLIGHT);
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
    else if(t-users.get(target).start>320){vacuum.teleport(l.add(v.normalize().multiply(.67)));}
    else vacuum.teleport(l.add(v.normalize().multiply(.5)));
    for(BlockDisplay part:shell)part.teleport(vacuum.getLocation());
 }
 void loop(){
    t++;if(t%200==0){if(w.getTime()!=6000)w.setTime(6000);if(w.hasStorm())w.setStorm(false);}if(t%2==0){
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
        if(t%2==0){
            if(r.rig.parts.isEmpty()||!r.rig.parts.get(0).isValid())pet(p,r);
            r.rig.follow(l,p.isOnGround(),t);
            if(r.carried!=null)r.carried.teleport(l.clone().add(0,2.12,0));
        }
        if(t%6000==0)lights(p);
        if(t%2!=0)continue;
        int x=l.getBlockX(),z=l.getBlockZ(),elapsed=t-r.start;
        String hint="";
        switch(r.game){
            case 0 -> {
                if(!chosen(p)){hint="Use compass to choose your permanent pet";break;}
                if(Math.hypot(x-7,z+3)<=2)go(p,5);
                else if(Math.hypot(x,z+12)<=2)go(p,6);
                else if(z>=9&&z<=11)for(int i=0;i<3;i++)if(Math.abs(x-(i-1)*9)<=2){go(p,i+1);break;}
            }
            case 1 -> {
                hint=elapsed%140>100?"§cGust! Hold sneak":"";
                river(p,r,l);
            }
            case 2 -> {
                hint=r.cookie?"Return to green":"Climb to the cookie";
                if(l.distanceSquared(guard.getLocation())<5){
                    if(r.carried!=null){r.carried.remove();r.carried=null;}r.cookie=false;move(p,at(1000,0,1));p.sendTitle("§cSpotted!","Try slipping past the other side",0,18,4);continue;
                }
                if(!r.cookie&&Math.abs(x-1000)<=2&&z>=21&&l.getY()>=104){
                    r.carried=showItem(l.clone().add(0,2.12,0),COOKIE,1.65f,null);
                    r.cookie=true;p.sendTitle("§6Cookie grabbed","Return to the green exit",3,25,5);
                }
                if(r.cookie&&Math.abs(x-1000)<=2&&z<=2&&z>=0){win(p);continue;}
            }
            case 3 -> {
                hint=(t<pause?"§bStunned":elapsed>320?"§cTurbo":"Survive")+" "+(25-elapsed/20)+"s • attack to repel";
                if(t>=pause&&t>=r.shield&&l.distanceSquared(vacuum.getLocation())<3.6&&clearPath(p,vacuum.getLocation().add(0,.48,0))){
                    r.start=t;r.shield=t+50;move(p,at(1494,0,-14));
                    p.sendTitle("§cCaught","Run again • attack nearby to repel",0,25,5);continue;
                }
                if(elapsed>=500){win(p);continue;}
            }
            case 4 -> hint="";
            case 7 -> hint="Visiting";
            case 5 -> {
                int bits=stat(p,"stars");
                hint="Stars "+Integer.bitCount(bits)+"/3";
                for(int i=0;i<3;i++)if((bits&(1<<i))==0){
                    Location f=flowers.get(i);
                    if(l.distanceSquared(f)<2.25){
                        bits|=1<<i;put(p,"stars",bits);saveConfig();
                        r.bar.setTitle("§dFrogfen • "+clue(bits));
                        p.playSound(l,Sound.ENTITY_EXPERIENCE_ORB_PICKUP,1,1);
                    }
                }
                if(bits==7&&stat(p,"gift")!=0)r.bar.setTitle("§dMallow • click to switch trails");
            }
            case 6 -> hint="";
        }
        if(t%10==0&&!hint.isEmpty())p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
            new net.md_5.bungee.api.chat.TextComponent("§f"+hint));
    }
 }
}
