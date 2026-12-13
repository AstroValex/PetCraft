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
 static final String[] names={"Backyard","Lily Rescue","Cookie Heist","Vacuum Survival","My land","Frogfen","Bakery Fetch","Visit","Echo Grove","Canopy Village","The Lost Chime"};
 static final Material[] colors={LIME_CONCRETE,ORANGE_CONCRETE,LIGHT_BLUE_CONCRETE};
 static final Material[] decor={PINK_CARPET,SEA_LANTERN,FLOWERING_AZALEA,BOOKSHELF};
 static final int[] pads={0,1,3,1,-1,-3,-3,-1,1,2,0};
 final Map<Player,Run> users=new HashMap<>();
 final List<Entity> props=new ArrayList<>();
 Villager guard;
 org.bukkit.scoreboard.Team models;
 void removePet(Run r){
    for(var d:r.outfit)d.remove();r.outfit.clear();r.left=r.right=null;r.effectLast=null;
    r.attached=false;
    if(r.mob==null)return;
    if(models!=null)models.removeEntry(r.mob.getUniqueId().toString());
    r.mob.remove();r.mob=null;
 }
 ArmorStand vacuum;
 final List<BlockDisplay> shell=new ArrayList<>();
 void panel(Material material,float x,float y,float z,float width,float height,float depth){
    BlockDisplay d=w.spawn(vacuum.getLocation(),BlockDisplay.class);
    var transform=d.getTransformation();
    transform.getTranslation().set(x,y,z);transform.getScale().set(width,height,depth);
    d.setTransformation(transform);d.setBlock(material.createBlockData());
    d.setTeleportDuration(2);d.setPersistent(false);props.add(d);shell.add(d);
 }
 class Run {
   int game,start,ready,bump,cp,shield;
   boolean cookie,refund,attached,mirror,caught;
   int angle,adjust,nextEdit,hopTick=-100;
   Location anchor,lastStep;
   final List<ItemDisplay> outfit=new ArrayList<>(); ItemDisplay left,right; int preview=-1;
   Location effectLast;
   int zone=-1;
   Rig rig=new Rig(),cargo=new Rig();
   LivingEntity mob;
   List<Rig> goods=new ArrayList<>();
   List<Location> locations=new ArrayList<>();
   int high,lastRune,hit,inv,choirMiss;
   boolean helped,struck;
   int page,pickReady,digReady,saved;
   org.bukkit.block.BlockState removed;
   Inventory panel;
   org.bukkit.boss.BossBar bar;
   List<ItemDisplay> things=new ArrayList<>();
   ItemDisplay carried;
   String kind; int sock;
 }
 int season;
 String k(Player p){return "season"+season+"."+p.getUniqueId()+".";}
 String previous(Player p){
    String suffix="."+p.getUniqueId()+".";
    for(int n=season-1;n>=12;n--){
        String path="season"+n+suffix;
        if(getConfig().contains(path+"id"))return path;
    }
    if(getConfig().contains("canopy"+suffix+"id"))return "canopy"+suffix;
    return "yard"+suffix;
 }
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
 static final int F=2000;
 static final String[] zones={"Lantern Walk","Blossom Hollow","Bluecap Marsh","Aurora Pines"};
 static final int[][] nests={{-12,61},{12,94},{-10,131}};
 static final EntityType[] fauna={EntityType.RABBIT,EntityType.FROG,EntityType.WOLF};
 final List<Location> fireflies=new ArrayList<>();
 final Set<Integer> links=new HashSet<>();
 void lamp(int x,int z){
    box(x,0,z,x,2,z,SPRUCE_FENCE);block(x,3,z,OCHRE_FROGLIGHT);block(x,4,z,SPRUCE_SLAB);
 }
 final Map<Integer,LivingEntity> residents=new HashMap<>();
 void welcome(Player p){
    int bits=stat(p,"wild"),id=stat(p,"id");
    for(int i=0;i<3;i++){
        if((bits&(1<<i))==0)continue;
        int key=id*3+i;
        LivingEntity pet=residents.get(key);
        if(pet!=null&&pet.isValid())continue;
        int x=den(p)+4*(i==1?-1:1),z=i==2?27:24;
        if(!w.isChunkLoaded(x>>4,z>>4))continue;
        box(x-1,-1,z-1,x+1,-1,z+1,SPRUCE_PLANKS);
        box(den(p)-3,-1,z,den(p)+3,-1,z,SPRUCE_PLANKS);
        block(x,-1,z,new Material[]{PINK_WOOL,CYAN_WOOL,WHITE_WOOL}[i]);
        Location l=at(x,0,z);l.setYaw(i==1?-90:90);
        LivingEntity a=actor(l,(i==0?Rabbit.class:i==1?Frog.class:Wolf.class).asSubclass(LivingEntity.class),.84);
        a.setCustomName(new String[]{"Pip","Dew","Frost"}[i]+" • "+p.getName());
        residents.put(key,a);
    }
 }
 void link(int id,int rad){
    int x=F+128+64*id;
    if(links.add(id)){
        // Reserved strip beyond the maximum building radius.
        int left=x-32;
        box(left,-1,28,x+31,-1,32,SPRUCE_PLANKS);
        for(int j=left;j<=x+31;j++){
            block(j,-1,30,STRIPPED_BIRCH_WOOD);
            if(j%8==0){lamp(j,27);if(Math.abs(j-F)>3)lamp(j,33);}
        }
        for(int d=-1;d<=1;d++)block(x+d,-1,30,PEARLESCENT_FROGLIGHT);
        sign(x+3,2,26,"§6Woodland lane\n§f"+("Canopy Village • west"));
    }
    for(int z=rad;z<=27;z++)for(int dx=-1;dx<=1;dx++)
        if(dx*dx+z*z>rad*rad&&w.getBlockAt(x+dx,99,z).getType()==AIR)
            block(x+dx,-1,z,dx==0?BIRCH_PLANKS:SPRUCE_PLANKS);
 }
 void canopy(int x,int z,Material leaves){
    for(int y=0;y<5;y++)disc(x,12+y,z,8-Math.abs(y-2)*2,leaves);
    box(x-1,0,z-1,x+1,14,z+1,DARK_OAK_LOG);
    disc(x,4,z,6,SPRUCE_PLANKS);
    for(int side:new int[]{-1,1}){
        for(int d:new int[]{-3,3}){
            box(x+side*3,5,z+d,x+side*3,9,z+d,STRIPPED_OAK_LOG);
            block(x+side*3,8,z+d*4/3,OCHRE_FROGLIGHT);
        }
        box(x+side*3,5,z-2,x+side*3,5,z+2,CHERRY_PLANKS);
        box(x+side*3,6,z-2,x+side*3,7,z+2,GLASS_PANE);
        box(x+side*3,8,z-2,x+side*3,8,z+2,CHERRY_PLANKS);
        box(x+side*2,5,z-3,x+side*2,7,z-3,BOOKSHELF);
        box(x+side*2,5,z+3,x+side*2,7,z+3,CHERRY_PLANKS);
    }
    for(int j=0;j<4;j++)box(x-5+j,9+j,z-5,x+5-j,9+j,z+5,j%2==0?DARK_OAK_PLANKS:MANGROVE_PLANKS);
    for(int j=0;j<5;j++)box(x-1,j,z+10-j,x+1,j,z+10-j,SPRUCE_PLANKS);
    block(x,5,z+2,PINK_CARPET);
 }
 static final int[] clearings={26,80,134};
 void moonTrail(){
    // A second route from the village to the far side of the bell bridge.
    for(int z=-4;z<=168;z++){
        int a=F-64+(int)Math.round(Math.sin(z*.07)*4);
        int section=z<53?0:z<107?1:2;
        Material floor=new Material[]{MOSS_BLOCK,PODZOL,SNOW_BLOCK}[section];
        box(a-15,-2,z,a+15,-2,z,STONE);box(a-15,-1,z,a+15,-1,z,floor);
        box(a-1,-1,z,a+1,-1,z,z%3==0?ROOTED_DIRT:COARSE_DIRT);
        if(z%12==0)lamp(a+3,z);
        if(z%7==0)for(int side:new int[]{-1,1}){
            int x=a+side*(z%2==0?12:8);
            int h=8+(z+7)%8;
            if(section==0){
                box(x,0,z,x,h,z,MUSHROOM_STEM);
                disc(x,h,z,5,RED_MUSHROOM_BLOCK);disc(x,h+1,z,4,RED_MUSHROOM_BLOCK);disc(x,h+2,z,2,SHROOMLIGHT);
                for(int d:new int[]{-3,3})block(x+d,h+1,z,WHITE_CONCRETE);
            }else if(section==1){
                box(x-1,0,z,x+1,h,z,MANGROVE_LOG);
                for(int d=-2;d<=2;d++)disc(x,h+d,z,7-Math.abs(d),AZALEA_LEAVES);
                for(int d:new int[]{-4,4}){
                    box(x+d,h-6,z,x+d,h-1,z,FLOWERING_AZALEA_LEAVES);
                    block(x+d,h-7,z,PEARLESCENT_FROGLIGHT);
                }
            }else{
                box(x,0,z,x,h,z,SPRUCE_LOG);
                for(int d=0;d<8;d++)disc(x,h-5+d,z,5-d/2,SPRUCE_LEAVES);
                box(x-side*3,0,z,x-side*3,3,z,BLUE_ICE);
                block(x-side*3,4,z,SEA_LANTERN);
            }
        }
    }
    for(int z:new int[]{3,164}){
        box(F-65,0,z-2,z==3?F-22:F,3,z+2,AIR);
        box(F-65,-1,z-2,F,-1,z+2,SPRUCE_PLANKS);
        for(int d=6;d<62;d+=8)lamp(F-d,z-2);
    }
    for(int i=0;i<3;i++){
        int z=clearings[i],x=F-64+(int)Math.round(Math.sin(z*.07)*4);
        disc(x,-1,z,2,CHISELED_STONE_BRICKS);block(x,-1,z,VERDANT_FROGLIGHT);
        sign(x,3,z,"§a"+new String[]{"Toadstool Glen","Lantern Willows","Glacier Pines"}[i]+"\n§fSneak on the light");
    }
    sign(F-8,2,3,"§e← Moon Trail\n§fBring three lights home");
    sign(F,8,3,"§6Treehouse • return with three lights");
 }
 void collectLight(Player p,Location l){
    int bits=stat(p,"lights");
    for(int i=0;i<3;i++){
        int z=clearings[i],x=F-64+(int)Math.round(Math.sin(z*.07)*4);
        if(l.distanceSquared(at(x,0,z))>5||(bits&(1<<i))!=0)continue;
        if(!p.isSneaking())return;
        bits|=1<<i;put(p,"lights",bits);saveConfig();
        p.playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,1+i*.3f);
        p.sendTitle("§6"+Integer.bitCount(bits)+"/3 lights",bits==7?"Return to the village • climb onto the skywalk":"Follow the lantern trail",3,50,6);
    }
    if(bits==7&&stat(p,"firefly")==0&&Math.abs(l.getX()-F)<10&&l.getY()>104.5&&Math.abs(l.getZ()-2)<2.5){
        put(p,"firefly",1);put(p,"coins",stat(p,"coins")+5);saveConfig();
        p.sendTitle("§eFireflies came home","§6+5 coins • your treehouse glows",5,56,8);
    }
 }
 void village(){
    disc(F,-2,1,39,STONE);disc(F,-1,1,39,GRASS_BLOCK);
    for(int s:new int[]{-1,1}){
        canopy(F+15*s,1,s==1?CHERRY_LEAVES:FLOWERING_AZALEA_LEAVES);
        for(int z=-19;z<=20;z+=10)tree(F+s*26,z);
        for(int d=6;d<=21;d+=5)lamp(F+s*d,16);
        disc(F+s*14,-1,21,4,WATER);
        box(F+7*s,-1,13,F+7*s,-1,13,SEA_LANTERN);
    }
    box(F-2,-1,-17,F+2,-1,38,DIRT_PATH);
    box(F-16,-1,12,F+16,-1,14,COARSE_DIRT);
    disc(F,-1,9,6,CHERRY_PLANKS);
    box(F-10,4,1,F+10,4,3,SPRUCE_PLANKS);
    for(int i=-9;i<=9;i++)for(int d:new int[]{1,3})block(F+i,5,d,SPRUCE_FENCE);
    for(int j=0;j<5;j++)tree(F-20+j*10,-17);
    sign(F,3,15,"§6Canopy Village\n§fFollow the lanterns into the Wilds ↑");
    sign(F,7,2,"§dThe Treetops");
    for(int j=1;j<6;j++)lamp(F+3,15+4*j);
    // Broad forest floor under the path between the village and homes.
    box(F+23,-2,20,F+98,-1,39,MOSS_BLOCK);
    box(F+20,-1,28,F+98,-1,32,SPRUCE_PLANKS);
    for(int j=34;j<98;j+=9){tree(F+j,22);lamp(F+j,33);}
 }
 static final int[] bellX={-23,22,-19},bellZ={185,211,241};
 static final String[] notes={"Bloom","Tide","Ember"};
 static final Material[] gems={PINK_CONCRETE,CYAN_CONCRETE,ORANGE_CONCRETE};
 static final String[] riddles={"Find pink petals at the western waterfall","Follow blue reeds to the eastern bank","Find the western camp beneath the embers"};
 void hollow(){
    box(F-2,-1,149,F+2,-1,169,DARK_OAK_PLANKS);
    for(int z=151;z<169;z+=4)for(int side:new int[]{-1,1})lamp(F+side*2,z);
    Random rng=new Random(9603);
    for(int i=0;i<3;i++){
        int z=bellZ[i];
        disc(F,-2,z,32,DEEPSLATE);disc(F,-1,z,32,i==0?MOSS_BLOCK:i==1?GRASS_BLOCK:PODZOL);
        for(int x=-27;x<=27;x+=6)for(int j=-12;j<=12;j+=6){
            int a=x+rng.nextInt(3),b=z+j+rng.nextInt(3);
            if(Math.abs(a)<5||Math.abs(a-bellX[i])<5||Math.hypot(a,b-z)>29)continue;
            int h=9+rng.nextInt(8);
            box(F+a,0,b,F+a+1,h,b+1,DARK_OAK_LOG);
            for(int n=-2;n<=2;n++)disc(F+a,h+n,b,6-Math.abs(n),i==0?CHERRY_LEAVES:i==1?WARPED_WART_BLOCK:AZALEA_LEAVES);
            block(F+a,h-3,b,SHROOMLIGHT);
            if(j%12==0){block(F+a,0,b-1,i==2?RED_MUSHROOM:BLUE_ORCHID);block(F+a,3,b-1,OCHRE_FROGLIGHT);}
        }
    }
    for(int z=165;z<=260;z++){
        int a=F+(int)Math.round(2*Math.sin(z*.16));
        box(a-1,-1,z,a+1,-1,z,z%4==0?ROOTED_DIRT:DIRT_PATH);
        if(z%10==0)lamp(a+2,z);
    }
    for(int i=0;i<3;i++){
        int x=F+bellX[i],z=bellZ[i],side=Integer.signum(bellX[i]);
        box(Math.min(x,F),0,z-1,Math.max(x,F),3,z+1,AIR);
        disc(x,-1,z,5,MOSSY_STONE_BRICKS);
        for(int n=5;n<Math.abs(bellX[i]);n+=3)block(F+side*n,-1,z,gems[i]);
        for(int d:new int[]{-1,1})box(x,0,z+3*d,x,4,z+3*d,STRIPPED_DARK_OAK_LOG);
        box(x,5,z-3,x,5,z+3,DARK_OAK_LOG);
        box(x,3,z,x,4,z,CHAIN);block(x,2,z,GOLD_BLOCK);
        disc(x,-1,z,2,gems[i]);block(x,-1,z,SEA_LANTERN);
        sign(x,3,z, "§e"+notes[i]+" bell\n§fStand beneath • sneak");
        if(i==0){
            box(x-3,0,z-3,x-3,6,z+3,MOSSY_COBBLESTONE);
            box(x-2,0,z-1,x-2,6,z+1,BLUE_STAINED_GLASS);
            for(int j=-1;j<=1;j++)block(x-2,7,z+j,SEA_LANTERN);
        }else if(i==1){
            for(int d:new int[]{-1,1}){disc(x-7,-1,z+4*d,3,WATER);box(x-7,0,z+4*d,x-7,2,z+4*d,PRISMARINE_WALL);}
        }else for(int d:new int[]{-1,1})block(x+3,0,z+d*2,CAMPFIRE);
    }
    disc(F,-1,263,9,POLISHED_DEEPSLATE);
    for(int i=0;i<3;i++){
        int x=F+(i-1)*5;
        disc(x,-1,264,1,gems[i]);sign(x,2,264,"§e"+notes[i]);
    }
    sign(F,4,267,"§bThe silent choir\n§fStep on the colors in the order you heard");
    sign(F,3,155,"§6The Lost Chime\n§fCross the bridge to begin");
 }
 void chime(Player p,Run r,Location l){
    int step=stat(p,"chimeStep");
    if(step<0||step>4)step=0;
    int first=Math.floorMod(p.getUniqueId().hashCode(),3);
    int i=(first+step)%3;
    if(step<3){
        Location target=at(F+bellX[i],0,bellZ[i]);
        double distance=target.distance(l);
        r.bar.setTitle("§e"+(step+1)+"/3 • "+riddles[i]);
        if(t%10==0){
            Vector delta=target.toVector().subtract(l.toVector()).setY(0);
            Location view=l.clone();view.setPitch(0);Vector forward=view.getDirection();
            int octant=(int)Math.round(Math.atan2(forward.getX()*delta.getZ()-forward.getZ()*delta.getX(),forward.dot(delta))*4/Math.PI);
            String direction=new String[]{"↑","↗","→","↘","↓","↙","←","↖"}[Math.floorMod(octant,8)];
            String hint=distance<2.6?"Sneak to ring the bell":direction+" • "+(int)distance+" blocks";
            p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,new net.md_5.bungee.api.chat.TextComponent("§b"+hint));
        }
        if(distance<2.6&&p.isSneaking()){
            put(p,"chimeStep",step+1);saveConfig();
            p.playSound(l,Sound.BLOCK_BELL_USE,1,.65f+i*.35f);
            w.spawnParticle(Particle.END_ROD,l,26,.6,1,.6,.025);
            p.sendTitle("§6"+notes[i],"Remember this sound • "+(step+1)+"/3",3,38,6);
        }
    }else if(step==3){
        r.bar.setTitle(l.getZ()<254?"§bFollow the lanterns beyond the ember camp to the choir":
            "§bChoir • "+(r.choirMiss>=2?notes[first]+" → "+notes[(first+1)%3]+" → "+notes[(first+2)%3]:"Repeat the bell order")+"   "+r.cp+"/3");
        int tile=-1;
        for(int n=0;n<3;n++)if(l.distanceSquared(at(F+(n-1)*5,0,264))<2.5)tile=n;
        if(tile>=0&&tile!=r.lastRune){
            if(tile==(first+r.cp)%3){r.cp++;p.playSound(l,Sound.BLOCK_BELL_USE,1,.65f+tile*.35f);}
            else{r.choirMiss++;r.cp=0;p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASS,1,.6f);}
            if(r.cp==3){
                put(p,"chimeStep",4);saveConfig();r.start=t;
                p.sendTitle("§bCarry the light","Reach the bridge in 42 seconds",4,44,6);
            }
        }
        r.lastRune=tile;
    }else{
        int remaining=840-(t-r.start);
        r.bar.setTitle("§6Run back to the bridge • "+Math.max(0,(remaining+19)/20)+"s • "+Math.max(0,l.getBlockZ()-156)+"m");
        if(t%6==0)w.spawnParticle(Particle.END_ROD,l.clone().add(0,1,0),3,.22,.22,.22,.02);
        if(remaining<=0||l.getZ()<149){move(p,at(F,0,260));r.start=t;p.sendTitle("§eTry again","Follow the lanterns back",2,28,4);}
        else if(l.getZ()<=157&&Math.abs(l.getX()-F-.5)<2.6&&p.isOnGround()){
            put(p,"chimeStep",0);put(p,"chimeWon",1);put(p,"trails",1);put(p,"trail",3);
            win(p);p.sendTitle("§6The forest sings","Golden trail equipped • +5 coins",5,55,8);return;
        }
    }
    r.bar.setProgress(step==4?Math.max(0,1-(t-r.start)/840.0):step/4.0);
 }
 void woods(){
    box(F-2,-1,33,F+2,-1,44,SPRUCE_PLANKS);
    sign(F,3,38,"§aTHE WILDS\n§fFollow the lanterns");
    Random random=new Random(726);
    for(int i=0;i<3;i++){
        int z=59+36*i;
        Material grass=new Material[]{GRASS_BLOCK,MOSS_BLOCK,SNOW_BLOCK}[i];
        disc(F,-2,z,22,STONE);disc(F,-1,z,22,grass);
        Material leaves=new Material[]{CHERRY_LEAVES,WARPED_WART_BLOCK,SPRUCE_LEAVES}[i];
        Material log=new Material[]{CHERRY_LOG,WARPED_STEM,SPRUCE_LOG}[i];
        for(int side:new int[]{-1,1}){
            for(int j=-14;j<=14;j+=7){
                int x=F+side*(Math.abs(j)>10?11:17),h=8+random.nextInt(5);
                box(x,0,z+j,x,h,z+j,log);
                if(i==2)for(int a=0;a<8;a++)disc(x,h-5+a,z+j,4-a/2,leaves);
                else for(int a=-2;a<=2;a++)disc(x,h+a,z+j,6-Math.abs(a),leaves);
                box(x,h-4,z+j,x,h-4,z+j,SHROOMLIGHT);
                if(i==1){
                    disc(x-side*3,3,z+j,2,WARPED_WART_BLOCK);
                    box(x-side*3,0,z+j,x-side*3,2,z+j,MUSHROOM_STEM);
                    block(x-side*3,2,z+j,VERDANT_FROGLIGHT);
                }
                fireflies.add(at(x-side*2,2,z+j));
            }
            if(i==1){
                disc(F+side*8,-1,z+5,5,WATER);
                box(F+side*8,-1,z,F+side*8,-1,z+10,MANGROVE_PLANKS);
            }
            for(int j=0;j<3;j++){
                int x=F+side*(5+j),a=z-8+6*j;
                block(x,-1,a,grass);
                LivingEntity npc=actor(at(x,0,a),(i==0?Rabbit.class:i==1?Frog.class:Wolf.class).asSubclass(LivingEntity.class),1);
                npc.setRotation(90*side,0);props.add(npc);
            }
        }
        for(int j=0;j<65;j++){
            int a=random.nextInt(35)-17,b=random.nextInt(33)-16;
            if(Math.abs(a)<4||a*a+b*b>335||!w.getBlockAt(F+a,100,z+b).getType().isAir())continue;
            if(i==0)block(F+a,0,z+b,j%2==0?PINK_TULIP:ALLIUM);
            if(i==2)block(F+a,0,z+b,FERN);
        }
        for(int x=-20;x<=20;x+=4)for(int j=-19;j<=19;j+=4)for(int y=96;y<=108;y+=4)
            w.setBiome(F+x,y,z+j,new org.bukkit.block.Biome[]{org.bukkit.block.Biome.CHERRY_GROVE,org.bukkit.block.Biome.SWAMP,org.bukkit.block.Biome.SNOWY_TAIGA}[i]);
        int a=F+nests[i][0],b=nests[i][1];
        box(a-1,0,b-1,a+1,3,b+1,AIR);disc(a,-1,b,1,ROOTED_DIRT);
        block(a,-1,b,CHISELED_STONE_BRICKS);
        LivingEntity lost=actor(at(a,0,b),(i==0?Rabbit.class:i==1?Frog.class:Wolf.class).asSubclass(LivingEntity.class),.78);
        lost.setRotation(nests[i][0]<0?-90:90,0);props.add(lost);
        for(int n=1;n<=4;n++)block(a-(int)Math.signum(nests[i][0])*n*2,-1,b+n%2,COARSE_DIRT);
    }
    for(int z=40;z<=148;z++){
        int a=F+(int)Math.round(Math.sin(z*.19)*1.5);
        for(int x=a-1;x<=a+1;x++)block(x,-1,z,z%3==0?ROOTED_DIRT:COARSE_DIRT);
        if(z%12==0)lamp(a+3,z);
    }
    // A broken stone arch opens onto Echo Grove.
    for(int side:new int[]{-2,2})box(F+side,0,146,F+side,5,146,MOSSY_STONE_BRICKS);
    box(F-2,5,146,F+2,6,146,MOSS_BLOCK);disc(F,-1,146,1,AMETHYST_BLOCK);
    sign(F,3,146,"§dEcho Grove\n§fUse feather to enter");
    disc(F+7,-1,49,2,CYAN_CONCRETE);sign(F+7,2,49,"§bFrogfen • Use feather");
 }
 int capacity(Player p){return 128+64*stat(p,"level");}
 int space(Player p){return Math.max(0,capacity(p)-stat(p,"built"));}
 boolean dirty;
 void walk(Player p,Run r,Location l){
    int x=l.getBlockX(),z=l.getBlockZ();
    boolean own=Math.hypot(x-den(p),z)<=radius(p)+.6;
    if(own&&r.game!=4){
        r.game=4;tools(p,true);p.getInventory().setHeldItemSlot(0);
        p.sendTitle("§aHome","Place • break • compass to expand",3,26,5);
    }else if(!own&&r.game==4&&Math.hypot(x-den(p),z)>radius(p)+1.6){
        r.game=9;tools(p,false);p.getInventory().setHeldItemSlot(0);
    }else if(r.game==7&&z>=26)r.game=9;
    if(r.game!=9)return;
    if(x<F-32||z<18)collectLight(p,l);
    if(x<F-32){
        if(t%10==0)p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
            new net.md_5.bungee.api.chat.TextComponent("§eMoon Trail • "+Integer.bitCount(stat(p,"lights"))+"/3 lights • "+(stat(p,"lights")==7?"Return to the skywalk":"Sneak on the glowing stones")));
        return;
    }
    int zone=z<42?0:z<78?1:z<114?2:3;
    if(zone!=r.zone){
        r.zone=zone;
        p.sendTitle("§a"+zones[zone],zone==0?"Compass • Home or Explore":new String[]{"","Listen for the lost rabbit","Look for a frog under blue caps","Find the wolf among the pines"}[zone],5,49,8);
        p.playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,.8f,1);
    }
    if(z<=33)return;


    if(zone==0)return;
    int i=zone-1,bits=stat(p,"wild");
    if((bits&(1<<i))!=0)return;
    Location nest=at(F+nests[i][0],0,nests[i][1]);
    if(t%55<2&&l.distanceSquared(nest)<110)p.playSound(nest,new Sound[]{Sound.ENTITY_RABBIT_AMBIENT,Sound.ENTITY_FROG_AMBIENT,Sound.ENTITY_WOLF_WHINE}[i],1,1.2f);
    if(l.distanceSquared(nest)>8)return;
    if(!p.isSneaking()){p.sendTitle("","§eCrouch beside the lost "+fauna[i].name().toLowerCase(Locale.ROOT),0,12,2);return;}
    bits|=1<<i;put(p,"wild",bits);
    if(bits==7){put(p,"trails",1);put(p,"trail",1);}
    saveConfig();
    w.spawnParticle(Particle.HEART,nest.clone().add(0,1,0),8,.5,.4,.5,.03);
    p.sendTitle("§aFriend found • "+Integer.bitCount(bits)+"/3",bits==7?"§dBlossom trail equipped":"§eA new neighbour on Woodland Lane",4,50,8);
 }
 void wizard(Player p){
    if(stat(p,"stars")!=7){p.sendTitle("§dMallow",clue(stat(p,"stars")),5,75,8);return;}
    if(stat(p,"gift")==0&&users.get(p).game==5){
        put(p,"gift",1);put(p,"wear",stat(p,"wear")|1);saveConfig();pet(p,users.get(p));
        p.sendTitle("§dWizard hat equipped","Compass • Wardrobe",5,65,10);return;
    }
    page(p,2);
 }
 int den(Player p){return F+128+stat(p,"id")*64;}
 int radius(Player p){return 10+stat(p,"level")*4;}
 void furnish(Player p){
    int c=den(p),rad=radius(p),old=stat(p,"grown");
    link(stat(p,"id"),rad);if(old>=rad)return;
    for(int x=-rad;x<=rad;x++)for(int z=-rad;z<=rad;z++){
        double d=Math.hypot(x,z);if(d>rad||old>0&&d<=old)continue;
        for(int j=0;j<Math.min(6,rad-d+1);j++)block(c+x,-1-j,z,j==0?GRASS_BLOCK:j>2?STONE:DIRT);
    }
    if(old==0){
        canopy(c,-7,Material.CHERRY_LEAVES);disc(c+5,-1,3,2,WATER);block(c+5,0,3,LILY_PAD);
        box(c-1,-1,-1,c+1,-1,1,BIRCH_PLANKS);
        for(int x=-3;x<=3;x++)block(c+x,0,6,x%2==0?PINK_TULIP:OXEYE_DAISY);
        if((stat(p,"decor")&1)!=0)box(c-1,0,4,c+1,0,5,PINK_CARPET);
        if((stat(p,"decor")&2)!=0)block(c-3,0,2,SEA_LANTERN);
        if((stat(p,"decor")&4)!=0)block(c-4,0,-1,FLOWERING_AZALEA);
        if((stat(p,"decor")&8)!=0)block(c+4,0,-1,BOOKSHELF);
    }
    put(p,"grown",rad);saveConfig();
 }
 static final Material[] palette={OAK_PLANKS,SPRUCE_LOG,STONE_BRICKS,GLASS,WHITE_CONCRETE,CHERRY_PLANKS,SHROOMLIGHT};
 void stock(Player p){
    int count=Math.min(space(p),64);
    for(int i=0;i<7;i++)p.getInventory().setItem(i+2,count>0?new ItemStack(palette[i]):null);
 }
 void tools(Player p,boolean home){
    p.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
    p.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING);
    p.setGameMode(home?GameMode.SURVIVAL:GameMode.ADVENTURE);
    for(int i=0;i<9;i++)p.getInventory().setItem(i,null);
    p.getInventory().setItem(1,control(p,COMPASS,"§eMenu • use on a pet to see its outfit"));
    if(home)stock(p);
    p.getInventory().setItem(0,control(p,FEATHER,"§aUse • animal move"));
 }
 String paid(org.bukkit.block.Block b){return "placed08."+b.getX()+"_"+b.getY()+"_"+b.getZ();}
 void account(Player p,org.bukkit.block.Block b,boolean placing){
    String slot=paid(b);
    if(getConfig().getBoolean(k(p)+slot)==placing)return;
    put(p,slot,placing?Boolean.TRUE:null);
    put(p,"built",capacity(p)-Ledger.change(space(p),placing));
    dirty=true;refresh(p);
 }
 void refresh(Player p){
    Bukkit.getScheduler().runTask(this,()->{
        if(users.containsKey(p)&&!users.get(p).mirror&&users.get(p).game==4){
            stock(p);
            p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,new net.md_5.bungee.api.chat.TextComponent(
             space(p)>0?"§e"+space(p)+" free spaces":"§eRemove a block or expand your home"));
        }
    });
 }
 @EventHandler(ignoreCancelled=true) public void place(org.bukkit.event.block.BlockPlaceEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p))return;
    if(users.get(p).mirror||!editable(p,e.getBlock())||getConfig().getBoolean(k(p)+paid(e.getBlock()))||!Arrays.asList(palette).contains(e.getBlock().getType())||space(p)<=0){
        e.setCancelled(true);return;
    }
    account(p,e.getBlock(),true);
 }
 boolean editable(Player p,org.bukkit.block.Block b){
    int x=b.getX()-den(p),z=b.getZ(),y=b.getY()-100;
    return users.containsKey(p)&&users.get(p).game==4&&b.getWorld()==w&&Math.hypot(x,z)<=radius(p)&&y>=-3&&y<=20&&
        !(Math.abs(x)<=1&&(Math.abs(z)<=1||z==4)&&y>=-1&&y<=3);
 }
 @EventHandler public void prevent(org.bukkit.event.block.BlockBreakEvent e){
    if(users.containsKey(e.getPlayer()))e.setCancelled(true);
 }
 @EventHandler public void hunger(FoodLevelChangeEvent e){if(users.containsKey(e.getEntity()))e.setCancelled(true);}
 void dig(Player p,PlayerInteractEvent e){
    Run r=users.get(p);var b=e.getClickedBlock();
    if(t<r.digReady||b==null||!editable(p,b)||b.getType().isAir()||b.isLiquid())return;
    r.digReady=t+8;
    r.refund=getConfig().getBoolean(k(p)+paid(b));
    if(r.refund)account(p,b,false);
    r.removed=b.getState();b.setType(AIR,false);p.playSound(b.getLocation(),Sound.BLOCK_WOOD_BREAK,.55f,1);
 }
 static final int C=-1200;
 static final String[] titles={"Honey jar","Carrot","Berry pie","Tea cup","Jam jar","Butter","Blueberry muffin","Chocolate bar"};
 // Two believable serving places per object. Y is the top of the supporting furniture.
 static final int[][][] hosts={
    {{-16,5,9},{13,4,12}},{{-7,6,1},{-3,6,3}},{{9,4,12},{-14,5,13}},
    {{-4,6,-2},{-16,5,-6}},{{-14,5,10},{16,4,14}},{{-8,6,-3},{7,4,14}},
    {{-16,5,-10},{-2,6,-1}},{{-15,5,-13},{12,4,15}}
 };
 void cafe(int x,int y,int z,int u,int v,int a,Material m){box(C+x,y,z,C+u,v,a,m);}
 void bakery(){
    // Full-height patisserie with a tiled apron, serving hutch and long breakfast table.
    for(int x=-20;x<=20;x++)for(int z=-18;z<=18;z++)
        block(C+x,-1,z,((x+20)/3+(z+18)/3)%2==0?SMOOTH_SANDSTONE:TERRACOTTA);
    for(int s:new int[]{-1,1}){
        for(int y=0;y<18;y++){
            Material m=y<5?STRIPPED_SPRUCE_WOOD:y==5||y==16?BIRCH_PLANKS:WHITE_TERRACOTTA;
            cafe(-20,y,s*18,20,y,s*18,m);cafe(20*s,y,-18,20*s,y,18,m);
        }
        for(int x:new int[]{-10,10}){
            cafe(x-6,7,s*18,x+6,15,s*18,LIGHT_BLUE_STAINED_GLASS);
            cafe(x,7,s*18,x,15,s*18,SMOOTH_QUARTZ);
            cafe(x-6,11,s*18,x+6,11,s*18,SMOOTH_QUARTZ);
            cafe(x-7,6,s*17,x+7,6,s*17,QUARTZ_SLAB);
            for(int d=-6;d<=6;d++)cafe(x+d,15,s*17,x+d,16,s*17,d%2==0?PINK_WOOL:WHITE_WOOL);
        }
        // Pastry counter, drawer pulls, shelves of canisters
        int z=s*10;
        cafe(-19,0,z-5,-13,3,z+5,SPRUCE_PLANKS);
        cafe(-19,4,z-5,-13,4,z+5,CALCITE);
        for(int i=-4;i<=4;i+=4){
            cafe(-12,2,z+i,-12,2,z+i,GOLD_BLOCK);
            cafe(-19,10,z+i,-18,12,z+i+1,i==0?PINK_WOOL:CYAN_TERRACOTTA);
            cafe(-19,13,z+i,-18,13,z+i+1,STRIPPED_OAK_WOOD);
        }
        cafe(-19,9,z-5,-17,9,z+5,DARK_OAK_PLANKS);
        for(int i=0;i<5;i++)cafe(-8-i,0,z-1,-8-i,i,z+1,i%2==0?BIRCH_PLANKS:OAK_PLANKS);
    }
    cafe(-20,18,-18,20,18,18,STRIPPED_BIRCH_WOOD);
    for(int x:new int[]{-13,0,13})for(int z:new int[]{-8,7}){
        cafe(x,14,z,x,17,z,CHAIN);disc(C+x,13,z,2,OCHRE_FROGLIGHT);disc(C+x,14,z,2,CUT_COPPER);
    }
    // Place settings and wide chair steps up to the china.
    for(int x:new int[]{-9,-1})for(int z:new int[]{-4,4})cafe(x,0,z,x,4,z,DARK_OAK_LOG);
    cafe(-10,5,-5,0,5,5,CHERRY_PLANKS);
    for(int x=-10;x<=0;x+=2)cafe(x,5,-5,x,5,5,WHITE_WOOL);
    for(int x:new int[]{-7,-3})for(int z:new int[]{-2,2})disc(C+x,5,z,1,SMOOTH_QUARTZ);
    for(int i=0;i<5;i++)cafe(5-i,0,-2,5-i,i,2,i%2==0?WARPED_PLANKS:SPRUCE_PLANKS);
    cafe(6,0,11,18,3,16,STRIPPED_BIRCH_WOOD);
    cafe(6,3,11,18,3,16,SMOOTH_QUARTZ);
    for(int i=0;i<4;i++)cafe(10,0,7+i,13,i,7+i,i%2==0?BAMBOO_PLANKS:BIRCH_PLANKS);
    // Stove, oven door and four copper knobs
    cafe(15,0,-14,19,8,4,IRON_BLOCK);
    cafe(14,1,-11,14,5,-1,BLACK_STAINED_GLASS);
    cafe(13,5,-11,13,5,-1,DARK_OAK_PLANKS);
    for(int i=-12;i<=3;i+=4)block(C+14,7,i,CUT_COPPER);
    for(int i=0;i<4;i++){
        Material m=i%2==0?BAMBOO_MOSAIC:STRIPPED_OAK_WOOD;
        cafe(-3,i,-16,3,i,-16,m);
        for(int s:new int[]{-1,1})cafe(s*3,i,-15,s*3,i,-12,m);
    }
    cafe(-2,-1,-15,2,-1,-12,RED_WOOL);
    sign(C,4,-15,"§6Picnic basket");
 }
 // Objects consist entirely of grounded display geometry. The entire model travels on pickup.
 void food(Rig a,Location l,int n){
    if(n==0||n==4){
        a.add(l,TINTED_GLASS,0,0,0,1.19,.1,1.19);
        a.add(l,n==0?HONEY_BLOCK:MAGENTA_TERRACOTTA,0,.1,0,1.13,1.14,1.13);
        a.add(l,n==0?YELLOW_STAINED_GLASS:PINK_STAINED_GLASS,0,.09,0,1.18,1.22,1.18);
        a.add(l,WHITE_WOOL,0,.40,0,1.21,.47,1.21);
        for(int s:new int[]{-1,1}){
            a.add(l,n==0?GOLD_BLOCK:RED_WOOL,0,.47,s*.61,.41,.32,.026);
            if(n==0)a.add(l,BROWN_CONCRETE,0,.58,s*.63,.38,.072,.02);
        }
        a.add(l,STRIPPED_OAK_WOOD,0,1.31,0,.92,.18,.92);
        a.add(l,n==0?GOLD_BLOCK:RED_WOOL,0,1.49,0,1.14,.19,1.14);
    }else if(n==1){
        a.add(l,QUARTZ_BLOCK,0,0,0,2.52,.09,1.46);
        for(int s:new int[]{-1,1})a.add(l,WHITE_CONCRETE,0,.09,.68*s,2.52,.08,.10);
        for(int i=0;i<5;i++)a.add(l,i==4?ORANGE_TERRACOTTA:ORANGE_CONCRETE,-.88+i*.32,.09,0,.33,.14+.112*i,.17+i*.11);
        for(int i=-1;i<=1;i++)a.add(l,i==0?LIME_CONCRETE:GREEN_CONCRETE,.80,.32,i*.23,.71,.18,.18);
    }else if(n==2){
        a.add(l,BROWN_TERRACOTTA,0,0,0,1.65,.32,1.65);
        a.add(l,RED_CONCRETE,0,.32,0,1.51,.18,1.51);
        for(int i=-1;i<=1;i++){
            a.add(l,OAK_PLANKS,i*.53,.50,0,.18,.07,1.6);
            a.add(l,OAK_PLANKS,0,.57,i*.53,1.6,.07,.18);
        }
    }else if(n==3){
        a.add(l,QUARTZ_BLOCK,0,0,0,1.7,.1,1.7);
        a.add(l,LIGHT_BLUE_CONCRETE,0,.1,0,1.11,1.04,1.11);
        a.add(l,BROWN_TERRACOTTA,0,1.14,0,.97,.02,.97);
        for(double y:new double[]{.28,.92})a.add(l,LIGHT_BLUE_CONCRETE,.75,y,0,.46,.13,.18);
        a.add(l,LIGHT_BLUE_CONCRETE,.95,.28,0,.13,.77,.18);
    }else if(n==5){
        a.add(l,WHITE_CONCRETE,0,0,0,1.84,.08,.98);
        a.add(l,YELLOW_WOOL,0,.08,0,1.43,.43,.75);
    }else if(n==6){
        a.add(l,STRIPPED_SPRUCE_WOOD,0,0,0,1,.66,1);
        a.add(l,OAK_PLANKS,0,.66,0,1.27,.42,1.27);
        for(int i=-1;i<=1;i++)a.add(l,BLUE_TERRACOTTA,i*.38,1.08,i==0?.24:-.21,.2,.12,.18);
    }else{
        a.add(l,RED_WOOL,0,0,0,1.71,.12,1.19);
        for(int i=-1;i<=1;i++)for(int s:new int[]{-1,1})a.add(l,BROWN_CONCRETE,i*.54,.12,s*.27,.48,.21,.48);
    }
 }
 static final int G=-1750;
 static final int[][] runes={{-10,1},{0,10},{10,1}};
 static final Material[] stones={GOLD_BLOCK,AMETHYST_BLOCK,DIAMOND_BLOCK};
 static final String[] glyph={"Sun","Bloom","Rain"};
 final List<Integer> order=new ArrayList<>(List.of(0,1,2));
 int sequence,health,total,beat,round;
 Slime thorn;
 void glade(){
    disc(G,-2,0,21,DIRT);disc(G,-1,0,21,MOSS_BLOCK);
    for(int i=0;i<14;i++){
        int x=G+(int)Math.round(Math.sin(i*Math.PI/7)*18),z=(int)Math.round(Math.cos(i*Math.PI/7)*18);
        tree(x,z);disc(x,11,z,3,i%2==0?WARPED_WART_BLOCK:FLOWERING_AZALEA_LEAVES);
        for(int j=-1;j<=1;j++)block(x+j,4,z+2,VERDANT_FROGLIGHT);
    }
    for(int i=0;i<3;i++){
        int x=G+runes[i][0],z=runes[i][1];
        disc(x,-1,z,2,stones[i]);sign(x,2,z,"§f"+glyph[i]);
    }
    box(G-12,0,-6,G-12,3,-6,MOSSY_COBBLESTONE);
    sign(G-12,4,-6,"§eRead the relics →");
    sign(G,3,-14,"§bEcho Grove\n§fFind the three relics on the western wall");
    for(int i=0;i<3;i++)box(G-14,0,-4+i*4,G-14,2, -4+i*4,CHISELED_STONE_BRICKS);
    thorn=actor(at(G,0,0),Slime.class,1);thorn.setSize(3);props.add(thorn);resetGrove();
 }
 void resetGrove(){
    sequence=health=total=0;round++;Collections.shuffle(order);
    thorn.teleport(at(G,0,0));thorn.setSize(2);
    for(int i=0;i<3;i++){
        block(G-14,3,-4+i*4,stones[order.get(i)]);
        signRelic(i);
    }
 }
 void signRelic(int i){
    if(round==1)sign(G-14,5,-4+i*4,"§f"+(i+1));
 }
 void enterGrove(Player p,Run r){
    r.lastRune=-1;r.helped=false;r.struck=false;r.inv=t+30;
    objective(p,r,"Echo Grove • read the numbered stones, then step on matching circles");
    p.getInventory().setItem(0,control(p,FEATHER,"§aUse move • attack slime up close"));
 }
 List<Player> team(){
    List<Player> list=new ArrayList<>();
    users.forEach((p,r)->{if(r.game==8&&p.getWorld()==w)list.add(p);});
    return list;
 }
 void strike(Player p,Run r){
    if(health<=0||t<r.hit||p.getLocation().distanceSquared(thorn.getLocation())>16)return;
    r.hit=t+13;r.struck=true;
    w.spawnParticle(Particle.CRIT,thorn.getLocation().add(0,1,0),12,.5,.4,.5);
    p.playSound(p.getLocation(),Sound.ENTITY_SLIME_HURT,1,1);
    if(--health>0)return;
    for(Player a:team()){
        Run ar=users.get(a);
        if(ar.helped||ar.struck){
            put(a,"grove",1);win(a);a.sendTitle("§aGrove restored","§6+5 coins • Firefly wings unlocked",6,55,8);
        }else go(a,9);
    }
    resetGrove();
 }
 void groveTick(){
    List<Player> team=team();
    if(team.isEmpty()){if(sequence!=0||health!=0)resetGrove();return;}
    if(health==0){
        for(Player p:team){
            Run r=users.get(p);Location l=p.getLocation();int standing=-1;
            for(int i=0;i<3;i++)if(l.distanceSquared(at(G+runes[i][0],0,runes[i][1]))<5)standing=i;
            if(standing>=0&&standing!=r.lastRune){
                if(standing==order.get(sequence)){
                    r.helped=true;sequence++;
                    w.spawnParticle(Particle.END_ROD,l,28,.7,.75,.7);
                    p.playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,1);
                    if(sequence==3){
                        total=health=7+team.size()*3;beat=t;thorn.setSize(5);
                        for(Player a:team)a.sendTitle("§2Thorn wakes","Attack up close • dodge the red pulse",3,35,5);
                        break;
                    }
                }else{
                    p.sendTitle("","Read pedestal "+(sequence+1)+" on the west side",1,18,3);
                }
            }
            r.lastRune=standing;
            r.bar.setTitle("Echo Grove • "+sequence+"/3 • match numbered stones to circles");
        }
        return;
    }
    int phase=(t-beat)%90;
    Location l=thorn.getLocation();
    if(phase<56){
        Player nearest=team.stream().min(Comparator.comparingDouble(p->p.getLocation().distanceSquared(l))).get();
        Vector v=nearest.getLocation().toVector().subtract(l.toVector()).setY(0);
        if(v.lengthSquared()>3&&nearest.getLocation().distanceSquared(at(G,0,0))<260)thorn.teleport(l.add(v.normalize().multiply(.245)));
    }else if(phase<80){
        for(int i=0;i<24;i++)w.spawnParticle(Particle.FLAME,l.clone().add(4.8*Math.cos(i*Math.PI/12),.25,4.8*Math.sin(i*Math.PI/12)),1,0,0,0,0);
    }
    for(Player p:team){
        Run r=users.get(p);r.bar.setProgress(health/(double)total);
        r.bar.setTitle(phase>=56&&phase<80?"§cMove outside the ring!":"Thorn • Attack close • "+health+" / "+total);
        if(phase==80&&t>=r.inv&&p.getLocation().distanceSquared(l)<23){
            move(p,at(G,0,-10));r.inv=t+35;
            p.sendTitle("","§cStunned • rush back in!",1,20,3);
        }
    }
 }
 void cleanup(Run r){
    for(Rig a:r.goods)a.clear();r.goods.clear();r.locations.clear();r.cargo.clear();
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
    var rand=java.util.concurrent.ThreadLocalRandom.current();
    int prev=stat(p,"previous");r.sock=getConfig().contains(k(p)+"previous")?(prev+1+rand.nextInt(titles.length-1))%titles.length:rand.nextInt(titles.length);
    put(p,"previous",r.sock);
    for(int i=0;i<titles.length;i++){
        int[] spot=hosts[i][rand.nextInt(2)];
        Location l=at(C+spot[0],spot[1],spot[2]);
        Rig a=new Rig();a.only=p;food(a,l,i);r.goods.add(a);
        r.locations.add(l.clone().add(0,.40,0));
    }
    objective(p,r,"§eFind the "+titles[r.sock]+"  •  Use nearby to pick up");
    p.getInventory().setItem(2,control(p,PAPER,"§6Pick up / deliver"));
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
        if(p.getLocation().distanceSquared(at(C,0,-14))<8&&clearPath(p,at(C,.5,-14))){
            put(p,"finds",stat(p,"finds")+1);win(p);
        }else p.sendTitle("","Return to the picnic basket at the entrance",2,22,4);
        return true;
    }
    int close=-1;double best=2.5*2.5;
    for(int i=0;i<r.locations.size();i++){
        Location a=r.locations.get(i);double dist=a.distanceSquared(p.getEyeLocation());
        if(Math.abs(p.getLocation().getY()-(a.getY()-.4))<1.3&&dist<best&&clearPath(p,a)){close=i;best=dist;}
    }
    if(close<0){p.sendTitle("","Stand next to the "+titles[r.sock],1,18,3);return true;}
    if(close!=r.sock){p.sendTitle("","That's the "+titles[close]+" • keep looking",1,24,3);return true;}
    r.cookie=true;r.goods.get(close).clear();
    food(r.cargo,p.getLocation().add(0,1.65,0),r.sock);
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
    season=Math.max(12,getConfig().getInt("worldGeneration",12));
    w=new WorldCreator("petcraft_canopy_"+season).generator(new ChunkGenerator(){}).generateStructures(false).createWorld();
    w.setGameRule(GameRule.DO_MOB_SPAWNING,false);w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,false);
    w.setGameRule(GameRule.DO_WEATHER_CYCLE,false);w.setGameRule(GameRule.RANDOM_TICK_SPEED,0);
    w.setTime(6000);w.setStorm(false);w.setDifficulty(Difficulty.EASY);
    for(int x:new int[]{500,1000,1500,-500})for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
        w.addPluginChunkTicket((x>>4)+i,j,this);
    for(int i=-33;i<=-30;i++)for(int j=-2;j<=1;j++)w.addPluginChunkTicket(i,j,this);
    for(int x:new int[]{C,G})for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)w.addPluginChunkTicket((x>>4)+i,j,this);
    var board=Bukkit.getScoreboardManager().getMainScoreboard();
    models=board.getTeam("pc6_animals");
    if(models==null)models=board.registerNewTeam("pc6_animals");
    models.setOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE,org.bukkit.scoreboard.Team.OptionStatus.NEVER);
    for(String id:new ArrayList<>(models.getEntries()))models.removeEntry(id);
    initCarry();games();fen();bakery();glade();
    for(int i=(F-24)>>4;i<=(F+24)>>4;i++)for(int j=2;j<=9;j++)w.addPluginChunkTicket(i,j,this);
    for(int i=(F-36)>>4;i<=(F+36)>>4;i++)for(int j=-2;j<=2;j++)w.addPluginChunkTicket(i,j,this);
    for(int i=(1500-49)>>4;i<=(1500+49)>>4;i++)for(int j=-2;j<=1;j++)w.addPluginChunkTicket(i,j,this);
    village();woods();hollow();moonTrail();
    for(int z=9;z<=16;z++)for(int x=(F-24)>>4;x<=(F+24)>>4;x++)w.addPluginChunkTicket(x,z,this);
    Bukkit.getPluginManager().registerEvents(this,this);
    Bukkit.getScheduler().runTaskTimer(this,this::loop,1,1);
    for(Player p:Bukkit.getOnlinePlayers())login(p);
 }
 ItemStack item(Material m,String title){
    ItemStack it=new ItemStack(m);var meta=it.getItemMeta();meta.setDisplayName(title);
    it.setItemMeta(meta);return it;
 }
 ItemStack control(Player p,Material m,String title){
    ItemStack it=item(m,title);var meta=it.getItemMeta();
    if(dressed.contains(p.getUniqueId())&&switch(m){case FEATHER,COMPASS,PAPER,AMETHYST_SHARD,SPYGLASS,LEATHER_CHESTPLATE,ELYTRA,SHEARS,RED_DYE,LIME_DYE,CLOCK,OAK_DOOR -> true;default->false;})
        meta.setItemModel(new NamespacedKey("petcraft","control_"+m.name().toLowerCase(Locale.ROOT)));it.setItemMeta(meta);return it;
 }
 void login(Player p){
    if(users.containsKey(p))return;
    if(!getConfig().contains(k(p)+"id")){
        String old=previous(p);
        for(String key:new String[]{"species","color","gift","wins","finds","grove","wear","coins","trails","trail","wild","chimeWon","stars","stored"})
            if(getConfig().contains(old+key))put(p,key,getConfig().get(old+key));
        if(getConfig().getBoolean(old+"stored"))for(int i=0;i<p.getInventory().getSize();i++)
            put(p,"bag."+i,getConfig().get(old+"bag."+i));
        int id=getConfig().getInt("plotCounter"+season);put(p,"id",id);getConfig().set("plotCounter"+season,id+1);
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
    p.getInventory().setItem(0,control(p,FEATHER,"§aUse • animal move"));
    p.getInventory().setItem(1,control(p,COMPASS,"§eUse • pets, games & home"));
    p.setGameMode(GameMode.ADVENTURE);p.setFoodLevel(20);
    p.getAttribute(Attribute.SCALE).setBaseValue(.65);p.setInvisible(true);p.setCollidable(false);
    if(!getConfig().contains(k(p)+"trails")){
        put(p,"trails",stat(p,"trail")>0?1:0);saveConfig();
    }
    if(stat(p,"wild")==7)put(p,"trails",1);
    go(p,bonded(p)?9:0);
    welcomePack(p);
    if(!bonded(p))Bukkit.getScheduler().runTaskLater(this,()->{if(users.get(p)==r&&!bonded(p)&&r.panel==null)menu(p);},25);
 }
 @EventHandler public void join(PlayerJoinEvent e){login(e.getPlayer());}
 void leave(Player p){
    dressed.remove(p.getUniqueId());
    Run r=users.remove(p);if(r==null)return;
    cleanup(r);removePet(r);r.rig.clear();p.resetPlayerTime();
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
    if(dirty)saveConfig();
    for(Player p:new ArrayList<>(users.keySet()))leave(p);
    for(Entity e:props)e.remove();
    for(Entity a:residents.values())a.remove();
    if(w!=null)w.removePluginChunkTickets(this);
 }
 // A rig of displays has no mob AI, hitbox or collision response.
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
 static final String PACK="76190949382eca81da6dac4105c4e4acc7c40064";
 static final UUID PACK_ID=UUID.nameUUIDFromBytes(PACK.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
 final Set<UUID> dressed=new HashSet<>();
 void welcomePack(Player p){
    p.setResourcePack(PACK_ID,"https://raw.githubusercontent.com/AstroValex/PetCraft/main/Moonlit-11.zip",HexFormat.of().parseHex(PACK),"Moonlit wardrobe • cosmetic models only",false);
 }
 @EventHandler public void status(PlayerResourcePackStatusEvent e){
    if(!PACK_ID.equals(e.getID()))return;
    Player p=e.getPlayer();
    boolean ok=e.getStatus()==PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED;
    if(ok)dressed.add(p.getUniqueId());else dressed.remove(p.getUniqueId());
    if(users.containsKey(p)){
        for(int slot=0;slot<9;slot++){
            var it=p.getInventory().getItem(slot);
            if(it!=null&&it.hasItemMeta()&&it.getItemMeta().hasDisplayName())
                p.getInventory().setItem(slot,control(p,it.getType(),it.getItemMeta().getDisplayName()));
        }
    }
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
 boolean bonded(Player p){return chosen(p)&&getConfig().contains(k(p)+"color");}
 int tone(Player p,Run r){
    if(r.preview>=0)return r.preview;
    return r.kind.equals(getConfig().getString(k(p)+"species"))?stat(p,"color"):0;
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

    if((wear&1)!=0)piece(r,l,"nightcap",0,f.crown+.01*trim(p,r,0),f.headZ,f.hat);
    if((wear&2)!=0)piece(r,l,"shades_"+r.kind.toLowerCase(Locale.ROOT),0,f.eye+.01*trim(p,r,1),f.face+.01*trim(p,r,2),1);
    if((wear&4)!=0)piece(r,l,"coat_"+r.kind.toLowerCase(Locale.ROOT),0,f.back+.01*trim(p,r,3),-.037,1+.025*trim(p,r,4));
    if((wear&8)!=0){
        for(int s:new int[]{-1,1})piece(r,l,s<0?"left":"right",s*.036,f.back+.02,-.02,f.size*.57);
    }
    attach(r);
 }

 void sparkle(Player p,Run r,Location pose){
    if(t%2!=0)return;
    Vector forward=pose.getDirection(),side=new Vector(forward.getZ(),0,-forward.getX());
    if(r.left!=null&&t%6==0){
        Fit fit=Fit.of(r.kind);
        for(int sign:new int[]{-1,1}){
            Location point=pose.clone().subtract(forward.clone().multiply(.34*fit.size)).add(0,fit.back+.035+.035*Math.sin(t*.44),0).add(side.clone().multiply((.04+.39*fit.size)*sign));
            w.spawnParticle(Particle.DUST,point,2,.04,.07,.04,0,new Particle.DustOptions(Color.fromRGB(sign>0?0x87FFF4:0xE2A1FF),.75f));
            if(t%18==0)w.spawnParticle(Particle.END_ROD,point,1,0,0,0,.015);
        }
    }
    int trail=stat(p,"trail");if(trail==0)return;
    Location now=p.getLocation();
    if(r.effectLast==null||r.effectLast.distanceSquared(now)>36){r.effectLast=now;return;}
    Vector diff=now.toVector().subtract(r.effectLast.toVector());
    if(diff.lengthSquared()<.008)return;
    for(int i=0;i<3;i++){
        Location q=r.effectLast.clone().add(diff.clone().multiply(i/3.0)).add(0,.16,.0).subtract(forward.clone().multiply(.78));
        q.add(side.clone().multiply(.24*Math.sin((t+i)*.41)));
        w.spawnParticle(Particle.DUST,q,3,.09,.09,.09,0,new Particle.DustOptions(Color.fromRGB(trail==1?0xFF7CBD:trail==3?0xFFD345:0x7BEAFF),1.12f));
        w.spawnParticle(trail==1?Particle.CHERRY_LEAVES:Particle.END_ROD,q,1,.13,.12,.13,.012);
    }
    r.effectLast=now;
 }
 void move(Player p,Location l){p.teleport(l);p.setVelocity(new Vector());p.setFallDistance(0);}
 void go(Player p,int g){
    Run r=users.get(p);endStudio(p,r);cleanup(r);r.zone=-1;r.saved=0;r.game=g;r.high=0;r.cp=0;r.cookie=false;r.start=t;r.ready=t;r.shield=t+45;
    if(g==4)furnish(p);
    if(g==3){chase.start(t);r.caught=false;}
    if(g==10){r.lastRune=-1;r.choirMiss=0;objective(p,r,"The Lost Chime");}
    tools(p,g==4);
    move(p,switch(g){
        case 1 -> at(500,0,0);case 2 -> at(1000,0,1);case 3 -> at(1494,0,-14);
        case 4 -> at(den(p),0,4);case 5 -> at(-500,0,0);case 6 -> at(C,0,-10);case 8 -> at(G,0,-10);case 10 -> at(F,0,stat(p,"chimeStep")>=3?260:157);default -> at(F,0,9);
    });
    pet(p,r);p.getInventory().setHeldItemSlot(0);lights(p);
    if(g==4)welcome(p);
    if(g==9)r.zone=0;

    if(g==10&&stat(p,"chimeStep")==4){Location start=p.getLocation();start.setYaw(180);move(p,start);}
    if(g==6)fetch(p,r);
    if(g==8)enterGrove(p,r);
    if(g==1)rescue(p,r);
    if(g==5)objective(p,r,"§dFrogfen • "+clue(stat(p,"stars")));
    p.sendTitle("§a§l"+(g==0?"PetCraft":names[g]),switch(g){
        case 1 -> "Collect the buckets • crouch during gusts";
        case 2 -> "Dodge Maple • climb the shelf • bring a cookie back";
        case 3 -> "Three rounds • attack to repel";
        case 10 -> stat(p,"chimeStep")==4?"Carry the light back to the bridge":"Restore the song • sneak under each bell";
        case 4 -> "Place • break • compass to expand";
        case 9 -> "Walk to the Wilds • climb the treehouses";
        case 5 -> "Meet Mallow at the mushroom tower";
        case 6 -> "Climb the furniture • Use the order slip to collect";
        case 8 -> "Read the numbered stones • match the circles";
        default -> "Choose your look • confirm once";
    },5,55,10);
 }
 static final String[] pets={"FROG","RABBIT","FOX","WOLF","CAT","PIG","CHICKEN"};
 boolean chosen(Player p){return getConfig().contains(k(p)+"species");}
 static final String[] pages={"PetCraft","Adventures","Wardrobe","My land","Friends","Choose a pet","Choose your color","Outfit","Arcade","Tailor • per animal"};
 static final String[] rewards={"Wizard hat","Moon shades","Berry jacket","Firefly wings"};
 boolean unlocked(Player p,int i){
    return switch(i){case 0->stat(p,"gift")==1;case 1->stat(p,"finds")>=1;case 2->stat(p,"wins")>=3;default->stat(p,"grove")>0;};
 }
 static final String[] adjustments={"Hat height","Glasses height","Glasses depth","Jacket height","Jacket width"};
 static final int[] limits={2,2,3,2,2};
 int trim(Player p,Run r,int part){
    int limit=limits[part];return Math.max(-limit,Math.min(limit,stat(p,"tailor."+r.kind+"."+part)));
 }
 void studio(Player p,Run r){
    if(r.game!=4&&r.game!=9&&r.game!=7){
        p.sendTitle("","Use the fitting room at Home or in the Wilds",2,45,4);return;
    }
    if(!dressed.contains(p.getUniqueId())){welcomePack(p);p.sendMessage("§eAccept Moonlit, then open Live fitting.");return;}
    r.mirror=true;r.panel=null;r.angle=0;r.adjust=0;r.anchor=p.getLocation();
    p.setGameMode(GameMode.ADVENTURE);p.getInventory().setHeldItemSlot(4);
    wardrobeBar(p,r);pet(p,r);
    p.sendTitle("§dFitting room","Use hotbar items • inventory for all adjustments",3,42,5);
 }
 void wardrobeBar(Player p,Run r){
    var bag=p.getInventory();
    Material[] icons={AMETHYST_SHARD,SPYGLASS,LEATHER_CHESTPLATE,ELYTRA};
    for(int i=0;i<4;i++)bag.setItem(i,control(p,icons[i],(!unlocked(p,i)?"§7Locked • ":(stat(p,"wear")&(1<<i))==0?"§fWear • ":"§aRemove • ")+rewards[i]));
    bag.setItem(4,control(p,SHEARS,"§dChange adjustment • "+adjustments[r.adjust]));
    bag.setItem(5,control(p,RED_DYE,"§cDecrease"));bag.setItem(6,control(p,LIME_DYE,"§aIncrease"));
    bag.setItem(7,control(p,CLOCK,"§bRotate"));bag.setItem(8,control(p,OAK_DOOR,"§eDone"));
    for(int i=0;i<5;i++){
        bag.setItem(11+i,item(LIME_DYE,"§a+ "+adjustments[i]+" • "+trim(p,r,i)));
        bag.setItem(20+i,item(RED_DYE,"§c− "+adjustments[i]));
    }
    bag.setItem(31,item(MILK_BUCKET,"§eReset "+r.kind+" fit"));
 }
 void endStudio(Player p,Run r){
    if(!r.mirror)return;
    r.mirror=false;
    for(int i=9;i<36;i++)p.getInventory().setItem(i,null);
    tools(p,r.game==4);p.getInventory().setHeldItemSlot(0);pet(p,r);
 }
 void tailor(Player p,Run r,int slot){
    if(!r.mirror||t<r.nextEdit)return;
    r.nextEdit=t+3;
    String key="tailor."+r.kind;
    if(slot==8){endStudio(p,r);return;}
    if(slot>=0&&slot<4){
        if(!unlocked(p,slot)){p.sendTitle("§7"+rewards[slot],new String[]{"Three stars in Frogfen","One bakery delivery","Three arcade wins","Restore Echo Grove"}[slot],1,30,3);return;}
        put(p,"wear",stat(p,"wear")^(1<<slot));
    }else if(slot==4)r.adjust=(r.adjust+1)%5;
    else if(slot==7)r.angle=(r.angle+45)%360;
    else if(slot==31)put(p,key,null);
    else{
        if(slot>=11&&slot<=15)r.adjust=slot-11;
        else if(slot>=20&&slot<=24)r.adjust=slot-20;
        else if(slot!=5&&slot!=6)return;
        int i=r.adjust;
        int value=trim(p,r,i)+(slot==5||slot>=20?-1:1);
        put(p,key+"."+i,Math.max(-limits[i],Math.min(limits[i],value)));
    }
    dirty=true;wardrobeBar(p,r);pet(p,r);
 }
 void menu(Player p){page(p,bonded(p)?0:chosen(p)||users.get(p).preview>=0?6:5);}
 void page(Player p,int n){
    Run r=users.get(p);r.page=n;
    Inventory inv=Bukkit.createInventory(null,n==1||n==2||n==9?27:9,"§2"+pages[n]);
    r.panel=inv;
    if(n>0&&n!=5)inv.setItem(0,item(ARROW,"§fBack"));
    switch(n){
        case 0 -> {
            inv.setItem(2,item(CHERRY_SAPLING,r.game==4?"§aMy home • expand & visit":"§aHome"));
            inv.setItem(4,item(MAP,"§bExplore"));
            inv.setItem(6,item(LEATHER_CHESTPLATE,"§dWardrobe"));
        }
        case 1 -> {
            inv.setItem(4,item(BELL,"§6The Lost Chime • "+(stat(p,"chimeStep")>0?"Resume":"Forest mystery")));
            inv.setItem(11,item(SPRUCE_SAPLING,"§aVillage & Wilds • free roam"));
            inv.setItem(13,item(AMETHYST_SHARD,"§dFrogfen • wizard quest"));
            inv.setItem(15,item(ENDER_PEARL,"§bEcho Grove • team adventure"));
            inv.setItem(22,item(FIREWORK_ROCKET,"§eArcade • four games"));
        }
        case 8 -> {
            inv.setItem(2,item(HONEYCOMB,"§6Bakery fetch"));
            inv.setItem(3,item(MINECART,"§cVacuum • three rounds"));
            inv.setItem(5,item(COOKIE,"§eCookie heist"));
            inv.setItem(6,item(LILY_PAD,"§aLily rescue"));
        }
        case 2 -> {
            inv.setItem(4,item(SHEARS,"§eLive fitting • "+r.kind));
            String[] needs={"Visit Mallow with three stars","Deliver a lost item","Win three games • "+stat(p,"wins")+"/3","Restore Echo Grove"};
            Material[] icons={AMETHYST_SHARD,SPYGLASS,LEATHER_CHESTPLATE,ELYTRA};
            for(int i=0;i<4;i++)inv.setItem(i*2+10,item(icons[i],(!unlocked(p,i)?"§7":(stat(p,"wear")&(1<<i))==0?"§f":"§a✓ ")+rewards[i]+" §f• "+
                (!unlocked(p,i)?needs[i]:(stat(p,"wear")&(1<<i))==0?"Equip":"Remove")));
            if(!dressed.contains(p.getUniqueId()))inv.setItem(1,item(PAPER,"§eLoad cosmetic pack"));
            inv.setItem(20,item(RABBIT_FOOT,"§eTry an animal • temporary"));
            inv.setItem(24,item(CHERRY_LEAVES,stat(p,"trails")==1?"§dTrail • "+new String[]{"Off","Blossom","Stardust","Golden chime"}[stat(p,"trail")]+" • change":"§7Find three forest friends"));
        }
        case 3 -> {
            inv.setItem(2,item(MOSS_BLOCK,stat(p,"level")>=3?"§aFully grown":"§aExpand for "+price(p)+" coins • have "+stat(p,"coins")));
            if(r.removed!=null)inv.setItem(6,item(CLOCK,"§eUndo removal"));
            inv.setItem(8,item(OAK_DOOR,"§bVisit neighbours"));
        }
        case 4 -> {
            int slot=2;
            for(Player o:users.keySet())if(o!=p&&bonded(o)&&slot<=8)
                inv.setItem(slot++,item(OAK_DOOR,"§aVisit "+o.getName()));
            if(slot==2)inv.setItem(4,item(FEATHER,"§7No friends online"));
        }
        case 5 -> {
            String[] desc={"High leap","Midair hop","Dash","Pack sprint","Pounce","Charge","Glide"};
            for(int i=0;i<pets.length;i++)inv.setItem(i,item(Material.valueOf(pets[i]+"_SPAWN_EGG"),"§a"+pets[i]+" • "+desc[i]));
            if(chosen(p))inv.setItem(8,item(WHITE_BED,"§fRestore "+getConfig().getString(k(p)+"species")));
        }
        case 6 -> {
            if(chosen(p))inv.setItem(0,null);
            String[] labels=colorsFor(r.kind);
            for(int i=0;i<labels.length;i++)inv.setItem(i+1,item(swatch(labels[i]),(r.preview==i?"§a✓ ":"§f")+labels[i]));
            if(r.preview>=0)inv.setItem(8,item(LIME_STAINED_GLASS_PANE,"§aLock "+r.kind+" • "+labels[r.preview]+" permanently"));
        }
    }
    p.openInventory(inv);
 }
 int price(Player p){return 5+5*stat(p,"level");}
 @EventHandler public void click(InventoryClickEvent e){
    if(!(e.getWhoClicked() instanceof Player p)||!users.containsKey(p))return;
    e.setCancelled(true);Run r=users.get(p);
    if(r.mirror){
        int index=e.getSlot();
        if(e.getClickedInventory() instanceof PlayerInventory)Bukkit.getScheduler().runTask(this,()->{
            if(users.get(p)==r)tailor(p,r,index);
        });
        return;
    }
    int s=e.getRawSlot();Inventory inv=e.getView().getTopInventory();
    if(!inv.equals(r.panel)||s<0||s>=inv.getSize()||inv.getItem(s)==null)return;
    String label=ChatColor.stripColor(inv.getItem(s).getItemMeta().getDisplayName());
    Bukkit.getScheduler().runTask(this,()->{
        if(users.get(p)!=r||!inv.equals(r.panel)||!inv.equals(p.getOpenInventory().getTopInventory()))return;
        p.closeInventory();
        if(!bonded(p)){
            if(r.page==5&&!chosen(p)&&s<7){r.kind=pets[s];r.preview=-1;pet(p,r);page(p,6);}
            else if(r.page==6){
                if(s==0&&!chosen(p)){r.preview=-1;page(p,5);}
                else if(s==8&&r.preview>=0){
                    put(p,"species",r.kind);put(p,"color",r.preview);r.preview=-1;saveConfig();go(p,9);
                }else if(s>=1&&s<=colorsFor(r.kind).length){r.preview=s-1;pet(p,r);page(p,6);}
            }
            return;
        }
        if(r.page==5){
            if(r.game!=4&&r.game!=0&&r.game!=9){p.sendTitle("","Return home before trying another pet",3,35,4);return;}
            r.kind=s==8?getConfig().getString(k(p)+"species"):pets[s];pet(p,r);
            p.sendTitle("§a"+r.kind,s==8?"Original pet restored":"Trial • resets at logout",4,35,5);
            if(r.game==4)p.sendMessage("§aUse the feather in slot 1 to try your power.");
            return;
        }
        if(s==0&&r.page!=0){page(p,r.page==9?2:r.page==8?1:0);return;}
        switch(r.page){
            case 0 -> {
                if(s==2){if(r.game==4)page(p,3);else go(p,4);}
                else page(p,s==4?1:2);
            }
            case 1 -> {
                if(s==22)page(p,8);else go(p,s==4?10:s==11?9:s==13?5:8);
            }
            case 8 -> go(p,s==2?6:s==3?3:s==5?2:1);
            case 2 -> {
                if(s==4){studio(p,r);return;}
                if(s==1){welcomePack(p);return;}
                if(s==20){page(p,5);return;}
                if(s==24){
                    if(stat(p,"trails")==0){p.sendTitle("","Find three forest friends • "+Integer.bitCount(stat(p,"wild"))+"/3",3,40,6);return;}
                    put(p,"trail",(stat(p,"trail")+1)%(stat(p,"chimeWon")==1?4:3));saveConfig();page(p,2);return;
                }
                int gear=(s-10)/2;
                if(unlocked(p,gear))put(p,"wear",stat(p,"wear")^(1<<gear));
                else {p.sendTitle("§d"+rewards[gear],label.substring(label.indexOf("•")+1),3,40,6);return;}
                saveConfig();pet(p,r);
                p.playSound(p.getLocation(),Sound.ITEM_ARMOR_EQUIP_LEATHER,1,1);
            }
            case 3 -> {
                if(r.game!=4)return;
                if(s==8)page(p,4);
                if(s==6&&r.removed!=null){
                    var b=r.removed.getBlock();
                    if(editable(p,b)&&b.getType().isAir()&&(!r.refund||space(p)>0)&&w.getNearbyEntities(org.bukkit.util.BoundingBox.of(b),a->a instanceof Player).isEmpty()){
                        if(r.removed.update(true,false)){
                            if(r.refund)account(p,b,true);
                            r.removed=null;
                        }
                    }else p.sendTitle("","Clear the spot and check space",2,30,3);
                }
                if(s==2){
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
                cleanup(r);furnish(host);r.game=7;tools(p,false);move(p,at(den(host),0,4));pet(p,r);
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
    if(r.mirror){
        e.setCancelled(true);
        if(e.getAction().name().startsWith("RIGHT"))tailor(p,r,p.getInventory().getHeldItemSlot());
        return;
    }
    boolean right=e.getAction().name().startsWith("RIGHT");
    if(r.game==4&&p.getInventory().getHeldItemSlot()>=2){
        if(!right){e.setCancelled(true);if(e.getAction()==org.bukkit.event.block.Action.LEFT_CLICK_BLOCK)dig(p,e);}
        return;
    }
    e.setCancelled(true);
    if(right)ability(p);
    if(e.getAction().name().startsWith("LEFT"))bump(p);
 }
 @EventHandler public void interact(PlayerInteractEntityEvent e){
    Player p=e.getPlayer();if(!users.containsKey(p)||e.getHand()!=EquipmentSlot.HAND)return;
    e.setCancelled(true);if(users.get(p).mirror){tailor(p,users.get(p),p.getInventory().getHeldItemSlot());return;}if(!bonded(p)){menu(p);return;}
    for(var entry:users.entrySet()){
        Player other=entry.getKey();Run look=entry.getValue();
        if(e.getRightClicked()!=look.mob&&e.getRightClicked()!=other)continue;
        if(other==p||!bonded(other))return;
        if(p.getInventory().getItemInMainHand().getType()!=COMPASS){ability(p);return;}
        Run viewer=users.get(p);
        Inventory card=Bukkit.createInventory(null,9,"§2"+other.getName()+" • "+look.kind);
        viewer.panel=card;viewer.page=7;
        String[] sources={"Frogfen • three stars","Bakery • one delivery","Win three games","Restore Echo Grove"};
        Material[] icons={AMETHYST_SHARD,SPYGLASS,LEATHER_CHESTPLATE,ELYTRA};
        int slot=2;
        for(int i=0;i<4;i++)if((stat(other,"wear")&(1<<i))!=0)
            card.setItem(slot++,item(icons[i],"§d"+rewards[i]+" §f• "+sources[i]));
        if(stat(other,"trail")!=0)card.setItem(slot++,item(CHERRY_LEAVES,
            stat(other,"trail")==3?"§6Golden • The Lost Chime":(stat(other,"trail")==1?"§dBlossom":"§bStardust")+" • Find three forest friends"));
        if(slot==2)card.setItem(4,item(FEATHER,"§fNatural look"));
        card.setItem(0,item(ARROW,"§fMy menu"));
        p.openInventory(card);return;
    }
    if(e.getRightClicked()==sage)wizard(p);else ability(p);
 }
 @EventHandler public void swing(PlayerAnimationEvent e){
    if(users.containsKey(e.getPlayer())&&e.getAnimationType()==PlayerAnimationType.ARM_SWING)bump(e.getPlayer());
 }
 void ability(Player p){
    if(!bonded(p)||p.getInventory().getItemInMainHand().getType()==COMPASS){menu(p);return;}
    Run r=users.get(p);
    if(r.game==6&&p.getInventory().getHeldItemSlot()==2){pickup(p,r);return;}
    if(p.isSneaking()||t<r.ready||p.getInventory().getHeldItemSlot()!=0)return;
    Location l=p.getLocation();l.setPitch(0);
    if(r.game==9){
        if(l.distanceSquared(at(F+7,0,49))<6){go(p,5);return;}
        if(l.distanceSquared(at(F,0,146))<5){go(p,8);return;}
    }
    if(!p.isOnGround()&&!p.isInWater()&&!r.kind.equals("RABBIT")&&!r.kind.equals("CHICKEN"))return;
    r.ready=t+22;
    switch(r.kind){
        case "WOLF" -> {
            for(Player o:users.keySet())if(users.get(o).game==r.game&&o.getWorld()==w&&l.distanceSquared(o.getLocation())<64)
                o.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SPEED,75,1,false,false));
            r.ready=t+120;p.setVelocity(l.getDirection().multiply(.53).setY(.51));
        }
        case "CHICKEN" -> {
            p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING,42,0,false,false));
            p.setVelocity(l.getDirection().multiply(.4).setY(p.isOnGround()?.45:.05));r.ready=t+34;
        }
        case "PIG" -> p.setVelocity(l.getDirection().multiply(.97).setY(.31));
        case "CAT" -> p.setVelocity(l.getDirection().multiply(.63).setY(.56));
        case "RABBIT" -> p.setVelocity(l.getDirection().multiply(.48).setY(.53));
        case "FOX" -> p.setVelocity(l.getDirection().multiply(.84).setY(.35));
        default -> p.setVelocity(l.getDirection().multiply(.52).setY(.74));
    }
    w.spawnParticle(Particle.CLOUD,l,8,.2,.1,.2,.02);
    p.playSound(l,Sound.BLOCK_WOOL_STEP,1,1.2f);
 }
 void bump(Player p){
    Run r=users.get(p);if(r.game==8){strike(p,r);return;}
    if(t<r.bump||r.game==0||r.game>=4)return;
    r.bump=t+80;Location l=p.getLocation();
    w.spawnParticle(Particle.CLOUD,l,24,.9,.2,.9,.05);
    for(Player o:users.keySet())if(r.game!=3&&o!=p&&users.get(o).game==r.game&&l.getWorld()==o.getWorld()&&l.distanceSquared(o.getLocation())<12){
        Vector v=o.getLocation().toVector().subtract(l.toVector()).setY(0);
        if(v.lengthSquared()>.001)o.setVelocity(v.normalize().multiply(.46).setY(.29));
    }
    if(r.game==3&&l.distanceSquared(vacuum.getLocation())<20){pause=t+38;w.spawnParticle(Particle.ELECTRIC_SPARK,vacuum.getLocation(),20);}
 }
 public boolean onCommand(CommandSender s,Command c,String label,String[] a){
    if(a.length>0&&a[0].equalsIgnoreCase("fresh")){
        if(!(s instanceof ConsoleCommandSender)&&!(s instanceof Player admin&&admin.isOp())){
            s.sendMessage("Only a server operator can reset the shared world.");return true;
        }
        if(a.length!=2||!a[1].equalsIgnoreCase("confirm")){
            s.sendMessage("Current world: "+w.getName()+". To start a new map for everyone next restart, use /hop fresh confirm. Old worlds stay on disk.");return true;
        }
        getConfig().set("worldGeneration",season+1);saveConfig();
        s.sendMessage("New world petcraft_canopy_"+(season+1)+" scheduled for next restart.");return true;
    }
    if(!(s instanceof Player p)||!users.containsKey(p))return true;
    Run r=users.get(p);
    if(r.mirror){endStudio(p,r);return true;}
    menu(p);
    return true;
 }
 void win(Player p){
    put(p,"wins",stat(p,"wins")+1);put(p,"coins",stat(p,"coins")+5);saveConfig();go(p,bonded(p)?9:0);
    p.sendTitle("§6+5 Paw Coins","§fCompass • Home to expand",5,45,10);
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
    // Two adjoining rooms with paired exits so the chase loops back on itself.
    for(int s:new int[]{-1,1}){
        int a=s<0?-48:25,b=s<0?-25:48;
        h(a,-1,-18,b,-1,18,s<0?SMOOTH_QUARTZ:CHERRY_PLANKS);
        h(a,15,-18,b,15,18,BIRCH_PLANKS);
        h(s*48,0,-18,s*48,14,18,s<0?CYAN_TERRACOTTA:PINK_TERRACOTTA);
        for(int d:new int[]{-1,1}){
            h(a,0,d*18,b,14,d*18,STRIPPED_BIRCH_WOOD);
            h(a+4,5,d*18,b-4,11,d*18,LIGHT_BLUE_STAINED_GLASS);
            h(s*24,0,d*9-4,s*24,8,d*9+4,AIR);
            h(a+8,14,d*9-2,a+13,14,d*9+2,SEA_LANTERN);
        }
    }
    // Kitchen island, tiled backsplash, kettle, hanging copper pans and stools.
    h(-47,0,-17,-44,5,17,WARPED_PLANKS);h(-47,6,-17,-43,6,17,QUARTZ_BLOCK);
    for(int z=-14;z<=14;z+=7){
        h(-44,3,z,-44,3,z,GOLD_BLOCK);h(-46,11,z,-46,14,z,CHAIN);
        h(-46,9,z-1,-46,10,z+1,COPPER_BLOCK);
    }
    h(-38,0,-5,-32,4,5,STRIPPED_OAK_WOOD);h(-39,5,-6,-31,5,6,CALCITE);
    h(-37,6,1,-34,8,4,RED_CONCRETE);h(-36,9,2,-35,9,3,BLACK_CONCRETE);
    for(int z:new int[]{-12,12}){h(-35,0,z,-35,2,z,DARK_OAK_LOG);h(-36,3,z-1,-34,3,z+1,RED_WOOL);}
    // Music room with piano keys, a checker rug and two speakers.
    h(42,0,-9,47,6,9,BLACK_CONCRETE);
    for(int z=-8;z<=8;z++){
        h(39,4,z,42,4,z,WHITE_CONCRETE);
        if(z%3!=0)h(41,5,z,42,5,z,BLACK_CONCRETE);
    }
    for(int d:new int[]{-1,1}){
        h(32,0,d*11-1,35,6,d*11+1,DARK_OAK_PLANKS);
        h(32,2,d*11,32,5,d*11,NOTE_BLOCK);
    }
    for(int x=29;x<39;x++)for(int z=-6;z<=6;z++)h(x,-1,z,x,-1,z,(x+z)%2==0?RED_WOOL:PINK_WOOL);
    h(33,0,-3,35,2,3,SPRUCE_PLANKS);h(33,3,-3,35,3,3,RED_WOOL);
    for(int x=-46;x<=46;x++)for(int z=-16;z<=16;z++){
        boolean clear=true;
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
            if(!w.getBlockAt(1500+x+i,100,z+j).getType().isAir())clear=false;
        nav[Route.id(x,z)]=clear;
    }
 }
 final Chase chase=new Chase();
 void chaseTick(){
    boolean occupied=false;
    for(Run r:users.values())if(r.game==3){occupied=true;break;}
    if(!occupied){chase.running=false;return;}
    boolean allCaught=true;
    for(Run r:users.values())if(r.game==3&&!r.caught){allCaught=false;break;}
    if(allCaught){
        chase.begin=t+60;
        for(Run r:users.values())if(r.game==3)r.caught=false;
        return;
    }
    int start=chase.begin;
    if(!chase.advance(t))return;
    for(Player p:new ArrayList<>(users.keySet())){
        Run r=users.get(p);if(r.game!=3)continue;
        if(r.start<=start&&!r.caught)r.cp++;
        r.caught=false;
        if(r.cp>=3){win(p);continue;}
        p.sendTitle("§6Wave "+(chase.wave+1),"§a"+r.cp+"/3 cleared • regroup",2,36,4);
    }
 }
 void hazards(){
    if(t%4==0)guard.teleport(at(1000+5*Math.sin(t*.034),0,11));
    if(t<pause||chase.running&&t<chase.begin)return;
    Location l=vacuum.getLocation();Player target=null;double best=Double.MAX_VALUE;
    for(Player p:users.keySet())if(users.get(p).game==3&&!users.get(p).caught&&p.getWorld()==w){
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
    else if(chase.turbo(t)){vacuum.teleport(l.add(v.normalize().multiply(.67)));}
    else vacuum.teleport(l.add(v.normalize().multiply(.46+.10*chase.wave)));
    for(BlockDisplay part:shell)part.teleport(vacuum.getLocation());
 }
 void loop(){
    t++;if(dirty&&t%100==0){saveConfig();dirty=false;}if(users.isEmpty()){chase.running=false;return;}if(t%200==0){if(w.getTime()!=6000)w.setTime(6000);if(w.hasStorm())w.setStorm(false);}if(t%2==0){
       chaseTick();hazards();groveTick();
       if(t%8==0&&!users.isEmpty())for(Location a:fireflies)w.spawnParticle(Particle.WAX_ON,a,2,1.4,1.6,1.4,.02);
    }
    for(Player p:new ArrayList<>(users.keySet())){
        Run r=users.get(p);Location l=p.getLocation();
        if(p.getWorld()!=w){r.mirror=false;for(int i=9;i<36;i++)p.getInventory().setItem(i,null);go(p,bonded(p)?9:0);continue;}
        if(l.getY()<(r.game==4||r.game==7?92:96)){
            if(r.game==1)move(p,at(500+pads[r.cp],0,6*r.cp));else if(r.game==4)go(p,4);else if(r.game==10)go(p,10);else go(p,bonded(p)?9:0);
            continue;
        }
        if(r.mob==null||!r.mob.isValid())pet(p,r);
        if(r.mirror&&l.distanceSquared(r.anchor)>1)endStudio(p,r);
        if(r.mirror&&t%8==0)p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
            new net.md_5.bungee.api.chat.TextComponent("§e"+adjustments[r.adjust]+" "+trim(p,r,r.adjust)+" • 6 −   7 +   8 Rotate   9 Done"));
        Location pose=body(p);Location prev=r.mob.getLocation();
        if(!r.mirror&&r.mob instanceof Rabbit&&p.isOnGround()){
            if(r.lastStep!=null&&l.distanceSquared(r.lastStep)>.001&&t-r.hopTick>=10){
                r.hopTick=t;r.mob.playEffect(EntityEffect.RABBIT_JUMP);
            }
            int age=t-r.hopTick;
            if(age>=0&&age<8)pose.add(0,.135*Math.sin(Math.PI*age/8),0);
        }
        r.lastStep=l.clone();
        if(prev.distanceSquared(pose)>.0001||Math.abs(prev.getYaw()-pose.getYaw())>1){
            followPet(p,r,pose);
        }
        if(t%2==0){
            if(r.carried!=null)r.carried.teleport(l.clone().add(0,2.12,0));
            if(r.cookie&&r.game==6)r.cargo.follow(l.clone().add(0,1.65,0),false,t);
        }
        flutter(p,r);sparkle(p,r,pose);
        if(t%6000==0)lights(p);
        if(t%80==0)welcome(p);
        if(r.game==4&&t%6==0&&stat(p,"firefly")==1)
            w.spawnParticle(Particle.END_ROD,at(den(p),6,-6),6,3.4,1.3,3,.008);
        if(t%2!=0||r.mirror)continue;
        int x=l.getBlockX(),z=l.getBlockZ(),elapsed=t-r.start;
        String hint="";
        switch(r.game){
            case 0 -> hint="Use compass to choose and lock your look";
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
                int wait=chase.begin-t;
                hint="Wave "+(chase.wave+1)+" • "+(wait>0?"Ready in "+((wait+19)/20):((chase.remaining(t)+19)/20)+"s")+" • "+r.cp+"/3 clear";
                if(wait>0)break;
                if(l.getY()>100.1&&(p.isOnGround()||l.getY()>102.45||r.high>0)){
                    r.high+=2;hint="§eBack to the floor";
                    if(r.high>=30){r.high=0;r.caught=true;move(p,at(1494,0,-14));}
                    break;
                }
                r.high=0;
                hint+=r.caught?" • Help your team until next wave":r.start>chase.begin?" • Practice until next wave":" • Attack to stun";
                if(!r.caught&&t>=pause&&t>=r.shield&&l.distanceSquared(vacuum.getLocation())<3.6&&clearPath(p,vacuum.getLocation().add(0,.48,0))){
                    r.caught=true;move(p,at(1494,0,-14));
                    p.sendTitle("§cCaught","Stun the vacuum for friends • retry next wave",0,37,5);
                }
            }
            case 4,7,9 -> {
                if(r.game==9&&z>=156&&x>=F-3){
                    if(z>=162&&stat(p,"chimeStep")==0){
                        r.game=10;r.cp=0;r.lastRune=-1;r.choirMiss=0;objective(p,r,"The Lost Chime");
                    }else go(p,10);
                }
                else walk(p,r,l);
            }
            case 10 -> {
                if(x<F-31&&stat(p,"chimeStep")!=4){cleanup(r);r.game=9;r.zone=-1;}
                else if(z<150&&stat(p,"chimeStep")!=4)go(p,9);
                else chime(p,r,l);
            }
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
                if(bits==7&&stat(p,"gift")!=0)r.bar.setTitle("§dFrogfen complete • hat in Wardrobe");
            }
            case 6 -> hint="";
        }
        if(t%10==0&&!hint.isEmpty())p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
            new net.md_5.bungee.api.chat.TextComponent("§f"+hint));
    }
 }
}
