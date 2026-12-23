package hop;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.*;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static org.bukkit.Material.*;

/** The Art Walk: a gallery along the path north of the Great Tree, between Pawball and Mega Pinball.
 *  Doodle Duo stations let two friends draw one creature without seeing each other's half: the top artist draws a
 *  HEAD, the bottom artist draws a BODY, and two pink neck dots on the fold make them join up. If both vote to keep
 *  it, the drawing is hung on the Art Walk under a velvet curtain that only lifts when one of its artists walks up.
 *  Everyone can like art; anything with 20 likes moves into the Starlight Vault under the walk, ranked by likes. */
final class ArtWalk {
 static final int VERSION=3,SIZE=512,HALF=256,VAULT_LIKES=20,ROUND=90*20,SOLO_ROUND=75*20,VOTE=30*20;
 static final int[] NECK={208,304};
 final Hop h;
 ArtWalk(Hop h){this.h=h;}
 void b(int x,int y,int z,Material m){h.w.getBlockAt(x,y,z).setType(m,false);}
 void b(int x,int y,int z,String data){h.w.getBlockAt(x,y,z).setBlockData(Bukkit.createBlockData(data),false);}
 /** Ground the Art Walk, its stations and the vault stairs use: nothing else plants trees here. */
 static boolean reserved(int x,int z){return x>=-36&&x<=-2&&z>=-76&&z<=-27;}

 // ================================================================== colours
 static final String[] COLOR_NAMES={"Black","Red","Orange","Yellow","Green","Sky blue","Blue","Purple","Pink","Brown","Peach","Gray","Eraser"};
 static final int[] RGB={0x1d1d21,0xe03b3b,0xf28c28,0xf7d23e,0x4cb848,0x67c8f0,0x3a62d8,0x8e4cd6,0xf48fc0,0x8a5a35,0xf3c9a0,0x9a9a9a,0xf7f3e8};
 static final Material[] DYES={BLACK_DYE,RED_DYE,ORANGE_DYE,YELLOW_DYE,LIME_DYE,LIGHT_BLUE_DYE,BLUE_DYE,PURPLE_DYE,PINK_DYE,BROWN_DYE,HONEYCOMB,LIGHT_GRAY_DYE,PAPER};
 static final int[] SIZES={2,5,10};static final String[] SIZE_NAMES={"Small","Medium","Big"};
 static byte[] INK;static byte PAPER_C,GUIDE,PINK_C,LILAC,LILAC2,DARK,GOLD,CREAM2,NAVY,NAVY2,PURPLE_C,GREY_C;
 @SuppressWarnings("removal")
 static byte col(int rgb){return MapPalette.matchColor(new java.awt.Color(rgb));}
 static void colours(){
    if(INK!=null)return;
    INK=new byte[RGB.length];for(int i=0;i<RGB.length;i++)INK[i]=col(RGB[i]);
    PAPER_C=INK[12];GUIDE=col(0xb8b2a8);PINK_C=col(0xff4f9a);LILAC=(byte)22;LILAC2=(byte)21;DARK=(byte)191;
    GOLD=(byte)122;CREAM2=col(0xefe7d6);NAVY=(byte)103;NAVY2=(byte)188;PURPLE_C=col(0x8e4cd6);GREY_C=col(0x6b6b78);
 }

 // ================================================================== prompts: lots of them, no repeats until the deck runs out
 static final String[] HEADS={
    "a grumpy cat|Grumpy Cat","a sleepy owl|Sleepy Owl","a T-rex|T-Rex","a shark|Shark","a happy pig|Happy Pig","a wizard with a long beard|Wizard",
    "an astronaut in a helmet|Astronaut","a robot|Robot","a unicorn|Unicorn","a frog wearing a crown|Frog King","a vampire bat|Vampire Bat",
    "a pirate parrot with an eyepatch|Pirate Parrot","a giraffe|Giraffe","an elephant|Elephant","a lion with a huge mane|Lion","a panda|Panda",
    "a sloth|Sloth","an alien with three eyes|Alien","a cupcake with a face|Cupcake","a pineapple wearing sunglasses|Cool Pineapple",
    "a snowman|Snowman","a jack-o'-lantern|Pumpkin","an octopus|Octopus","a chicken|Chicken","a cow|Cow","a fluffy sheep|Sheep",
    "a deer with big antlers|Deer","a fox|Fox","a raccoon|Raccoon","a hedgehog|Hedgehog","a bunny|Bunny","a penguin|Penguin",
    "a flamingo|Flamingo","a toucan|Toucan","an eagle|Eagle","a goldfish|Goldfish","a dragon|Dragon","a friendly ghost|Ghost",
    "a mummy|Mummy","a knight in a shiny helmet|Knight","a viking with a big beard|Viking","a chef with a tall hat|Chef",
    "a clown with a red nose|Clown","a baby with a pacifier|Baby","a grandma with hair curlers|Grandma","a king with a crown|King",
    "a queen with a tiara|Queen","a ninja|Ninja","a cowboy|Cowboy","a sunflower with a face|Sunflower","a cactus with a face|Cactus",
    "a burger with a face|Burger","an ice cream cone|Ice Cream","a rubber duck|Rubber Duck","a teddy bear|Teddy Bear","a poodle|Poodle",
    "a pug|Pug","a hamster with stuffed cheeks|Hamster","a mouse|Mouse","a crocodile|Crocodile","a hippo|Hippo","a rhino|Rhino",
    "a koala|Koala","a kangaroo|Kangaroo","a camel|Camel","a llama|Llama","a turtle|Turtle","a snail|Snail","a bumblebee|Bee",
    "a ladybug|Ladybug","a spider with lots of eyes|Spider","a moose|Moose","a walrus with tusks|Walrus","a seal|Seal","a whale|Whale",
    "a dolphin|Dolphin","a monkey|Monkey","a gorilla|Gorilla","a zebra|Zebra","a horse|Horse","a donkey|Donkey","a bulldog|Bulldog",
    "a husky|Husky","an axolotl|Axolotl","a toaster with eyes|Toaster","a rock star in sunglasses|Rock Star","a superhero with a mask|Superhero",
    "a detective with a magnifying glass|Detective","a scientist with goggles|Scientist","a scuba diver|Scuba Diver","a firefighter|Firefighter",
    "a garden gnome|Gnome","a fairy|Fairy","a troll|Troll","a yeti|Yeti","a cyclops|Cyclops","a witch with a pointy hat|Witch",
    "a mermaid|Mermaid","a bear|Bear","a howling wolf|Wolf","a tiger|Tiger","a cheetah|Cheetah","a peacock|Peacock","a goose|Goose",
    "a duck|Duck","a parrot|Parrot","a corgi|Corgi","a cat in a party hat|Party Cat","a dinosaur with glasses|Nerdy Dino",
    "an angry chili pepper|Chili","a strawberry with a face|Strawberry","a donut with sprinkles|Donut","a watermelon slice with a face|Watermelon",
    "a mushroom with a face|Mushroom","a carrot with a face|Carrot","a lightbulb with a face|Lightbulb","a squid|Squid",
    "a beaver with big teeth|Beaver","a pelican|Pelican","an octopus in a top hat|Fancy Octopus","a sun in sunglasses|Sun",
    "a moon in a nightcap|Moon","a cloud with a face|Cloud","a potato|Potato","a bird in a tiny hat|Hat Bird","a bat with big ears|Bat",
    "a pharaoh cat|Pharaoh Cat","a sleepy sloth in a beanie|Beanie Sloth","a shark in a party hat|Party Shark"};
 static final String[] BODIES={
    "a ballerina in a tutu|Ballerina","a mermaid with a fish tail|Mermaid Tail","a chicken with skinny chicken legs|Chicken Legs",
    "an octopus with wiggly tentacles|Tentacles","a skateboarder on a skateboard|Skateboarder","a horse with four legs and a tail|Horse",
    "a spider with eight legs|Spider Legs","a rocket with flames at the bottom|Rocket","a roller skater|Roller Skater","a sumo wrestler|Sumo",
    "a superhero with a cape and boots|Superhero","a frog with jumpy legs|Frog Legs","a snail with a big shell|Snail Shell",
    "a kangaroo with a pouch|Kangaroo","a cowboy in jeans and boots|Cowboy","an astronaut in a space suit|Space Suit",
    "a knight in shiny armor|Armor","a robot on tank treads|Tank Robot","a hot-air balloon basket|Balloon Basket","a snowman made of snowballs|Snowman",
    "an ice skater|Ice Skater","a soccer player kicking a ball|Soccer Star","a lobster with big claws|Lobster","a duck with orange feet|Duck Feet",
    "an elephant with big legs|Elephant","a giraffe with long legs|Giraffe Legs","a flamingo standing on one leg|Flamingo","a pirate with a peg leg|Pirate",
    "a chef holding a pizza|Chef","a dinosaur with a big tail|Dino Tail","a bumblebee with a stinger|Bee Body","a ghost with a wavy tail|Ghost Tail",
    "a mummy wrapped in bandages|Mummy","a scuba diver with flippers|Flippers","someone riding a bicycle|Cyclist","someone on a unicycle|Unicyclist",
    "someone on a pogo stick|Pogo Jumper","a skier zooming downhill|Skier","a surfer on a surfboard|Surfer","a bride in a wedding dress|Bride",
    "someone in a fancy tuxedo|Tuxedo","someone in pajamas and bunny slippers|Pajamas","a karate master doing a kick|Karate Kick",
    "someone doing a yoga pose|Yoga","a baby in a diaper|Diaper","someone in a bubble bath|Bubble Bath","someone pushing a shopping cart|Shopper",
    "a race car driver in a race car|Race Car","someone flying a magic carpet|Magic Carpet","a tree with roots|Tree","a cactus in a pot|Potted Cactus",
    "someone sitting in a teacup|Teacup","someone sitting in a giant coffee mug|Coffee Mug","a bodybuilder flexing|Bodybuilder",
    "a cheerleader with pom-poms|Cheerleader","a rock star playing guitar|Guitarist","a drummer at the drums|Drummer","a DJ at the turntables|DJ",
    "a juggler juggling balls|Juggler","a magician with a wand|Magician","a wizard in a long robe|Wizard Robe","a princess in a big gown|Princess",
    "a fairy with sparkly wings|Fairy Wings","a dragon with wings and claws|Dragon Body","a bird with wings and tiny feet|Bird Body",
    "a waddling penguin|Penguin","a seal with flippers|Seal","a whale with a big tail|Whale Tail","a scorpion with a stinger|Scorpion",
    "a crab walking sideways|Crab","a caterpillar with lots of legs|Caterpillar","a turtle in its shell|Turtle Shell","a long wiggly snake|Snake",
    "a jellyfish with dangly tentacles|Jellyfish","a cat with a fluffy tail|Cat Body","a dog wagging its tail|Dog Body","a bear standing up|Bear",
    "a gorilla beating its chest|Gorilla","someone riding a horse|Horse Rider","someone riding an ostrich|Ostrich Rider","a jet pack pilot|Jet Pack",
    "someone floating with a parachute|Parachute","a firefighter with a hose|Firefighter","a doctor in a lab coat|Doctor",
    "a mail carrier with a bag of letters|Mail Carrier","a gardener with a watering can|Gardener","a painter holding a paintbrush|Painter",
    "a sailor in a little boat|Sailor","a pirate ship|Pirate Ship","a train engine|Train","a car with big wheels|Car","a submarine|Submarine",
    "an ice cream sundae|Sundae","a birthday cake with candles|Birthday Cake","a mushroom stem|Mushroom","a lamp post|Lamp Post",
    "a vase of flowers|Flower Vase","a trash can|Trash Can","a washing machine|Washing Machine","a gumball machine|Gumball Machine",
    "a robot with springy legs|Spring Robot","a snowboarder|Snowboarder","a hula dancer in a grass skirt|Hula Dancer","a wrestler in a cape|Wrestler",
    "a knight riding a horse|Knight Rider","someone rolling in a hamster ball|Hamster Ball","a rain cloud|Rain Cloud","a rainbow with legs|Rainbow",
    "a centaur with a horse body|Centaur","an octopus playing four guitars|Octo Band","a ballerina hippo|Hippo Ballerina","a muscly chicken|Buff Chicken",
    "someone in a giant sock|Sock","a sandcastle|Sandcastle","someone in a cardboard box|Box","a hot dog in a bun|Hot Dog"};
 final Deque<Integer> headDeck=new ArrayDeque<>(),bodyDeck=new ArrayDeque<>();
 String[] draw(Deque<Integer> deck,String[] words){
    if(deck.isEmpty()){List<Integer> all=new ArrayList<>();for(int i=0;i<words.length;i++)all.add(i);Collections.shuffle(all);deck.addAll(all);}
    return words[deck.poll()].split("\\|");
 }

 // ================================================================== artworks
 static final class Art{
    String id,a,b,top,bot,headTitle,bodyTitle;long at;boolean shown;final Set<String> likes=new HashSet<>();
    byte[] px,small;
    int likes(){return likes.size();}
    String title(){return headTitle+" × "+bodyTitle;}
    String by(){return a.equals(b)?a:a+" & "+b;}
 }
 final Map<String,Art> arts=new LinkedHashMap<>();
 final List<Art> walk=new ArrayList<>();      // newest first, 12 at most
 File dir(){File d=new File(h.getDataFolder(),"art");d.mkdirs();return d;}
 void load(){
    File idx=new File(dir(),"index.yml");if(!idx.exists())return;
    YamlConfiguration y=YamlConfiguration.loadConfiguration(idx);
    var sec=y.getConfigurationSection("arts");
    if(sec!=null)for(String id:sec.getKeys(false)){
        Art a=new Art();a.id=id;a.a=sec.getString(id+".a","?");a.b=sec.getString(id+".b","?");a.top=sec.getString(id+".top","");a.bot=sec.getString(id+".bot","");
        a.headTitle=sec.getString(id+".ht","Head");a.bodyTitle=sec.getString(id+".bt","Body");a.at=sec.getLong(id+".at");a.shown=sec.getBoolean(id+".shown",true);
        a.likes.addAll(sec.getStringList(id+".likes"));
        if(new File(dir(),id+".bin").exists())arts.put(id,a);
    }
    for(String id:y.getStringList("walk"))if(arts.containsKey(id))walk.add(arts.get(id));
 }
 void saveIndex(){
    YamlConfiguration y=new YamlConfiguration();
    for(Art a:arts.values()){String k="arts."+a.id;y.set(k+".a",a.a);y.set(k+".b",a.b);y.set(k+".top",a.top);y.set(k+".bot",a.bot);y.set(k+".ht",a.headTitle);y.set(k+".bt",a.bodyTitle);
        y.set(k+".at",a.at);y.set(k+".shown",a.shown);y.set(k+".likes",new ArrayList<>(a.likes));}
    y.set("walk",walk.stream().map(a->a.id).toList());
    try{y.save(new File(dir(),"index.yml"));}catch(IOException e){h.getLogger().warning("Art Walk index: "+e.getMessage());}
 }
 byte[] pixels(Art a){
    if(a.px!=null)return a.px;
    try(var in=new GZIPInputStream(new FileInputStream(new File(dir(),a.id+".bin")))){a.px=in.readNBytes(SIZE*SIZE);}
    catch(IOException e){a.px=new byte[SIZE*SIZE];colours();Arrays.fill(a.px,PAPER_C);}
    if(a.px.length!=SIZE*SIZE){byte[] f=new byte[SIZE*SIZE];System.arraycopy(a.px,0,f,0,Math.min(a.px.length,f.length));a.px=f;}
    return a.px;
 }
 /** Half size for the walk and the vault's side rows: keep the ink, so thin lines don't vanish. */
 byte[] small(Art a){
    if(a.small!=null)return a.small;
    byte[] p=pixels(a),s=new byte[256*256];
    for(int y=0;y<256;y++)for(int x=0;x<256;x++){
        byte best=PAPER_C;
        for(int k=0;k<4&&best==PAPER_C;k++){byte c=p[(y*2+(k>>1))*SIZE+x*2+(k&1)];if(c!=PAPER_C)best=c;}
        s[y*256+x]=best;
    }
    return a.small=s;
 }
 void store(Art a){
    try(var out=new GZIPOutputStream(new FileOutputStream(new File(dir(),a.id+".bin")))){out.write(a.px);}
    catch(IOException e){h.getLogger().warning("Art Walk save: "+e.getMessage());}
 }
 void forget(Art a){arts.remove(a.id);new File(dir(),a.id+".bin").delete();}
 List<Art> vaulted(){
    return arts.values().stream().filter(a->a.likes()>=VAULT_LIKES).sorted(Comparator.comparingInt(Art::likes).reversed().thenComparingLong(a->a.at)).toList();
 }

 // ================================================================== map tiles
 interface Surface{long version(Player p,int tx,int ty);byte[] tile(Player p,int tx,int ty);}
 final class Tile extends MapRenderer{
    final Surface s;final int tx,ty;final Map<MapCanvas,Long> seen=new WeakHashMap<>();
    Tile(Surface s,int tx,int ty,boolean ctx){super(ctx);this.s=s;this.tx=tx;this.ty=ty;}
    @SuppressWarnings("removal")
    public void render(MapView v,MapCanvas cv,Player p){
        long ver=s.version(p,tx,ty);Long old=seen.get(cv);
        if(old!=null&&old==ver)return;
        seen.put(cv,ver);byte[] img=s.tile(p,tx,ty);
        for(int y=0;y<128;y++)for(int x=0;x<128;x++)cv.setPixel(x,y,img[y*128+x]);
    }
 }
 final List<MapView> pool=new ArrayList<>();int used;
 MapView nextMap(){
    if(used<pool.size())return pool.get(used++);
    MapView v=Bukkit.createMap(h.w);v.setTrackingPosition(false);v.setUnlimitedTracking(false);pool.add(v);used++;
    h.getConfig().set("art.maps",pool.stream().map(MapView::getId).toList());h.saveConfig();
    return v;
 }
 void loadPool(){
    pool.clear();used=0;
    for(int id:h.getConfig().getIntegerList("art.maps")){MapView v=Bukkit.getMap(id);if(v!=null)pool.add(v);}
 }
 static Vector right(BlockFace f){
    return switch(f){case WEST->new Vector(0,0,1);case EAST->new Vector(0,0,-1);case NORTH->new Vector(-1,0,0);default->new Vector(1,0,0);};
 }
 static float yaw(BlockFace f){return switch(f){case EAST->-90;case WEST->90;case NORTH->180;default->0;};}
 final List<Entity> parts=new ArrayList<>();
 final Map<UUID,Slot> frameSlot=new HashMap<>();
 /** Hang n×n glowing frames showing a surface; (x,y,z) is the top-left block as the viewer sees it. */
 List<ItemFrame> hang(Surface s,int n,int x,int y,int z,BlockFace face,boolean ctx){
    List<ItemFrame> out=new ArrayList<>();Vector r=right(face);
    for(int ty=0;ty<n;ty++)for(int tx=0;tx<n;tx++){
        MapView v=nextMap();for(MapRenderer old:v.getRenderers())v.removeRenderer(old);v.addRenderer(new Tile(s,tx,ty,ctx));
        ItemStack it=new ItemStack(FILLED_MAP);MapMeta m=(MapMeta)it.getItemMeta();m.setMapView(v);it.setItemMeta(m);
        Location l=new Location(h.w,x+r.getX()*tx,y-ty,z+r.getZ()*tx);
        try{
            ItemFrame f=h.w.spawn(l,GlowItemFrame.class,e->{e.setFacingDirection(face,true);e.setItem(it,false);e.setVisible(false);e.setFixed(true);e.setPersistent(false);e.addScoreboardTag("petcraft_art");});
            out.add(f);parts.add(f);
        }catch(IllegalArgumentException ex){h.getLogger().warning("Art frame at "+l.toVector()+": "+ex.getMessage());}
    }
    return out;
 }
 BlockDisplay block(Location l,Material m){
    BlockDisplay d=h.w.spawn(l,BlockDisplay.class,e->{e.setPersistent(false);e.setBlock(m.createBlockData());e.setBrightness(new Display.Brightness(15,15));e.setTeleportDuration(2);});
    parts.add(d);return d;
 }
 static void transform(Display d,Vector3f t,Quaternionf q,Vector3f s,int lerp){
    d.setInterpolationDelay(0);d.setInterpolationDuration(lerp);d.setTransformation(new org.bukkit.util.Transformation(t,q,s,new Quaternionf()));
 }
 /** A flat bar lying on a wall: from a, `len` blocks along the wall's right vector, `tall` up. */
 BlockDisplay wallBar(Location a,BlockFace face,double len,double tall,double depth,Material m){
    BlockDisplay d=block(a,m);Vector r=right(face);
    float sx=(float)(r.getX()!=0?len:depth),sz=(float)(r.getZ()!=0?len:depth);
    float ox=(float)(r.getX()<0?-len:0),oz=(float)(r.getZ()<0?-len:0);
    if(r.getX()==0)ox=face==BlockFace.WEST?-(float)depth:0;
    if(r.getZ()==0)oz=face==BlockFace.NORTH?-(float)depth:0;
    transform(d,new Vector3f(ox,0,oz),new Quaternionf(),new Vector3f(sx,(float)tall,sz),0);
    d.setDisplayWidth((float)len+1);d.setDisplayHeight((float)tall+1);return d;
 }
 TextDisplay label(Location l,BlockFace face,String text,float scale){
    TextDisplay t=h.w.spawn(l,TextDisplay.class,e->{e.setPersistent(false);e.setBrightness(new Display.Brightness(15,15));e.setShadowed(true);
        e.setAlignment(TextDisplay.TextAlignment.CENTER);e.setBackgroundColor(Color.fromARGB(0,0,0,0));
        if(face==null)e.setBillboard(Display.Billboard.CENTER);else{e.setBillboard(Display.Billboard.FIXED);e.setRotation(yaw(face),0);}});
    var tr=t.getTransformation();tr.getScale().set(scale);t.setTransformation(tr);t.setText(text);parts.add(t);return t;
 }

 // ================================================================== tiny text painter for the canvases
 static void text(byte[] buf,int w,int x,int y,String s,int scale,byte c){
    int cx=x,hgt=buf.length/w;
    for(char ch:s.toCharArray()){
        MapFont.CharacterSprite sp=MinecraftFont.Font.getChar(ch);
        if(sp==null){cx+=4*scale;continue;}
        for(int r=0;r<sp.getHeight();r++)for(int k=0;k<sp.getWidth();k++)if(sp.get(r,k))
            for(int a=0;a<scale;a++)for(int bb=0;bb<scale;bb++){int px=cx+k*scale+a,py=y+r*scale+bb;if(px>=0&&py>=0&&px<w&&py<hgt)buf[py*w+px]=c;}
        cx+=(sp.getWidth()+1)*scale;
    }
 }
 static int width(String s,int scale){int n=0;for(char ch:s.toCharArray()){var sp=MinecraftFont.Font.getChar(ch);n+=(sp==null?4:sp.getWidth()+1)*scale;}return n;}
 static void centred(byte[] buf,int w,int y,String s,int scale,byte c){text(buf,w,(w-width(s,scale))/2,y,s,scale,c);}
 static void disc(byte[] buf,int w,int cx,int cy,int r,byte c){
    int hgt=buf.length/w;
    for(int y=cy-r;y<=cy+r;y++)for(int x=cx-r;x<=cx+r;x++)if((x-cx)*(x-cx)+(y-cy)*(y-cy)<=r*r&&x>=0&&y>=0&&x<w&&y<hgt)buf[y*w+x]=c;
 }
 static byte[] cut(byte[] src,int w,int tx,int ty){
    byte[] t=new byte[128*128];
    for(int y=0;y<128;y++)System.arraycopy(src,(ty*128+y)*w+tx*128,t,y*128,128);
    return t;
 }
 static int mix(int x,int y){int n=x*374761393+y*668265263;n=(n^(n>>>13))*1274126177;return (n^(n>>>16))&0x7fffffff;}
 byte[] idleImg,hiddenImg,walkEmpty,vaultEmpty,vaultEmptyBig;
 /** A soft night sky: deep blue in the middle fading to dusky violet at the edges, with gold and white stars. */
 static byte[] night(int w){
    byte[] b=new byte[w*w];double c=w/2.0;
    for(int y=0;y<w;y++)for(int x=0;x<w;x++){
        double d=Math.hypot(x-c,y-c)/(c*1.42);int n=mix(x,y);
        b[y*w+x]=(n%1000)/1000.0<d*d?NAVY2:NAVY;
        if(n%173==0)b[y*w+x]=GOLD;else if(n%211==0)b[y*w+x]=(byte)34;
    }
    return b;
 }
 void images(){
    colours();
    idleImg=new byte[SIZE*SIZE];Arrays.fill(idleImg,PAPER_C);
    for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++)if((x+y)%24==0)idleImg[y*SIZE+x]=CREAM2;
    centred(idleImg,SIZE,34,"DOODLE DUO",6,INK[7]);
    centred(idleImg,SIZE,100,"draw one creature",3,INK[0]);
    centred(idleImg,SIZE,132,"with a friend!",3,INK[0]);
    centred(idleImg,SIZE,196,"TOP pad: draw a HEAD",2,INK[1]);
    for(int x=40;x<SIZE-40;x+=14)for(int k=0;k<7;k++)idleImg[HALF*SIZE+x+k]=GUIDE;
    disc(idleImg,SIZE,NECK[0],HALF,7,PINK_C);disc(idleImg,SIZE,NECK[1],HALF,7,PINK_C);
    text(idleImg,SIZE,NECK[1]+16,HALF-8,"neck dots",2,PINK_C);
    centred(idleImg,SIZE,292,"BOTTOM pad: draw a BODY",2,INK[6]);
    centred(idleImg,SIZE,350,"you won't see each other's half",2,INK[0]);
    centred(idleImg,SIZE,380,"until it hangs on the Art Walk",2,INK[0]);
    centred(idleImg,SIZE,440,"stand on a pad to join",3,INK[4]);
    hiddenImg=new byte[SIZE*SIZE];
    for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++)hiddenImg[y*SIZE+x]=((x+y)/16)%2==0?LILAC:LILAC2;
    centred(hiddenImg,SIZE,150,"SHHH!",9,DARK);
    centred(hiddenImg,SIZE,270,"secret art",4,DARK);
    centred(hiddenImg,SIZE,320,"in progress",4,DARK);
    walkEmpty=new byte[256*256];Arrays.fill(walkEmpty,PAPER_C);
    for(int y=0;y<256;y++)for(int x=0;x<256;x++)if(x<6||y<6||x>249||y>249)walkEmpty[y*256+x]=CREAM2;
    centred(walkEmpty,256,70,"your art",3,INK[11]);centred(walkEmpty,256,104,"could hang",3,INK[11]);centred(walkEmpty,256,138,"here",3,INK[11]);
    centred(walkEmpty,256,196,"Doodle Duo is",2,INK[7]);centred(walkEmpty,256,216,"right next door",2,INK[7]);
    vaultEmpty=night(256);
    centred(vaultEmpty,256,80,"20",6,GOLD);centred(vaultEmpty,256,140,"likes",3,GOLD);centred(vaultEmpty,256,180,"to shine here",2,LILAC);
    vaultEmptyBig=night(SIZE);
    centred(vaultEmptyBig,SIZE,140,"THE MOST LOVED",4,GOLD);centred(vaultEmptyBig,SIZE,200,"ART ON THE ISLAND",4,GOLD);
    centred(vaultEmptyBig,SIZE,300,"will glow right here",3,LILAC);
 }

 // ================================================================== gallery slots (walk + vault)
 final class Slot implements Surface{
    final int n;final boolean vault;final Location centre;final BlockFace face;Art art;long ver;int index;
    TextDisplay title,plaque;final List<BlockDisplay> curtain=new ArrayList<>();
    Slot(int n,boolean vault,Location centre,BlockFace face){this.n=n;this.vault=vault;this.centre=centre;this.face=face;}
    public long version(Player p,int tx,int ty){return ver;}
    public byte[] tile(Player p,int tx,int ty){
        if(art==null)return cut(n==4?vaultEmptyBig:vault?vaultEmpty:walkEmpty,n*128,tx,ty);
        return n==4?cut(pixels(art),SIZE,tx,ty):cut(small(art),256,tx,ty);
    }
    void set(Art a){if(a!=art){art=a;ver++;}labels();}
    void labels(){
        if(title!=null&&title.isValid())title.setText(art==null?"":(vault?"§6§l":"§d§l")+art.headTitle+" §7× "+(vault?"§6§l":"§b§l")+art.bodyTitle);
        if(plaque!=null&&plaque.isValid())plaque.setText(art==null?(vault?"§7waiting for a masterpiece":"§7empty frame"):
            (vault&&n==2?"§6§l"+art.headTitle+" §7× §6§l"+art.bodyTitle+"\n":"")+"§fby §e"+art.by()+"\n§c❤ §f"+art.likes()+(vault?"":"§7 • right-click to like"+(art.likes()>=VAULT_LIKES?"\n§6★ in the Starlight Vault":"")));
    }
 }
 final List<Slot> walkSlots=new ArrayList<>(),vaultSlots=new ArrayList<>();
 static final int[] WALK_Z={-33,-38,-43,-48,-53,-58};
 static final int WWALL=-24,EWALL=-15;

 // ================================================================== stations
 static final int[] STATION_Z={-38,-48};
 static final int CANVAS_X=-4;                 // frames hang in this column, on backing blocks at x=-3, facing west
 final class Artist{
    int color=0,size=1,pulse=-99;double pu=-1,pv=-1;boolean done,voted,keep=true;
    final Deque<byte[]> undo=new ArrayDeque<>();
 }
 final class Station implements Surface{
    final int n,z0;final byte[] px=new byte[SIZE*SIZE];
    Player top,bot;int phase,until,joinedAt,soloHalf;boolean solo;final boolean[] halfDone=new boolean[2];
    String[] head,body;final int[] tileVer=new int[16];int epoch;
    final Map<UUID,Artist> artists=new HashMap<>();final Map<UUID,BossBar> bars=new HashMap<>();
    TextDisplay topSign,botSign,crest;
    Station(int n,int z0){this.n=n;this.z0=z0;}
    List<Player> people(){List<Player> l=new ArrayList<>();if(top!=null)l.add(top);if(bot!=null&&bot!=top)l.add(bot);return l;}
    int half(Player p){return solo?soloHalf:p==top?0:1;}
    int role(Player p){if(phase<2)return 3;if(p==top||p==bot)return half(p);return 2;}
    public long version(Player p,int tx,int ty){int r=role(p);return ((long)epoch<<40)^(r>=2?0:(long)tileVer[ty*4+tx]<<8)^(r<<3)^(phase<<1);}
    public byte[] tile(Player p,int tx,int ty){
        int r=role(p);
        if(r==3)return cut(idleImg,SIZE,tx,ty);
        if(r==2)return cut(hiddenImg,SIZE,tx,ty);
        byte[] t=new byte[128*128];
        for(int y=0;y<128;y++){int gy=ty*128+y;
            boolean mine=r==0?gy<HALF:gy>=HALF,peek=r==0?gy<HALF+14:gy>=HALF-14;
            for(int x=0;x<128;x++){int gx=tx*128+x;t[y*128+x]=mine||peek?px[gy*SIZE+gx]:hiddenImg[gy*SIZE+gx];}
            if(gy==HALF-1||gy==HALF)for(int x=0;x<128;x++)if(((tx*128+x)/7)%2==0)t[y*128+x]=GUIDE;
        }
        for(int k:NECK)for(int y=-7;y<=7;y++)for(int x=-7;x<=7;x++){
            int gx=k+x,gy=HALF+y,lx=gx-tx*128,ly=gy-ty*128;
            if(x*x+y*y<=49&&lx>=0&&ly>=0&&lx<128&&ly<128)t[ly*128+lx]=PINK_C;}
        return t;
    }
    void dirty(int u0,int v0,int u1,int v1){
        for(int ty=Math.max(0,v0/128);ty<=Math.min(3,v1/128);ty++)for(int tx=Math.max(0,u0/128);tx<=Math.min(3,u1/128);tx++)tileVer[ty*4+tx]++;
    }
    void refreshAll(){epoch++;}
    // where pads are
    boolean onBottom(Location l){return l.getX()>=-8.25&&l.getX()<=-6.75&&l.getZ()>=z0+.5&&l.getZ()<=z0+3.5&&l.getY()>=99.8&&l.getY()<101;}
    boolean onTop(Location l){return l.getX()>=-10.3&&l.getX()<=-8.5&&l.getZ()>=z0+.5&&l.getZ()<=z0+3.5&&l.getY()>=101.8&&l.getY()<103.2;}
    boolean near(Location l){return l.getWorld()==h.w&&l.getX()>=-14&&l.getX()<=-3&&l.getZ()>=z0-3&&l.getZ()<=z0+7&&l.getY()<107;}
    /** Where the player is pointing on the canvas, in pixels; null if not at it. */
    double[] aim(Player p){
        Location e=p.getEyeLocation();Vector d=e.getDirection();
        double plane=CANVAS_X+.94;if(d.getX()<=1e-3)return null;
        double t=(plane-e.getX())/d.getX();if(t<0||t>14)return null;
        double z=e.getZ()+d.getZ()*t,y=e.getY()+d.getY()*t;
        double u=(z-z0)/4*SIZE,v=(104-y)/4*SIZE;
        if(u<-40||u>SIZE+40||v<-40||v>SIZE+40)return null;
        return new double[]{u,v};
    }
 }
 final List<Station> stations=new ArrayList<>();
 Station stationOf(Player p){for(Station s:stations)if(s.top==p||s.bot==p)return s;return null;}
 boolean artist(Player p){return stationOf(p)!=null;}

 // ================================================================== build
 void build(){
    colours();images();load();loadPool();
    for(int i=0;i<STATION_Z.length;i++)stations.add(new Station(i,STATION_Z[i]));
    if(h.getConfig().getInt("art.version")!=VERSION){blocks();h.getConfig().set("art.version",VERSION);h.saveConfig();}
 }
 boolean spawned(){if(parts.isEmpty())return false;for(Entity e:parts)if(!e.isValid())return false;return true;}
 boolean loaded(){
    for(int cx=-3;cx<=-1;cx++)for(int cz=-5;cz<=-2;cz++)if(!h.w.isChunkLoaded(cx,cz))return false;
    return true;
 }
 boolean someoneNear(){if(h.getConfig().getBoolean("art.debug"))return true;for(Player p:h.users.keySet())if(p.getWorld()==h.w&&p.getLocation().distanceSquared(new Location(h.w,-20,100,-45))<90*90)return true;return false;}
 void stop(){for(Station s:stations)for(Player p:s.people())leave(p,false);for(Entity e:parts)e.remove();parts.clear();frameSlot.clear();saveIndex();}

 void clearTrees(int x0,int x1,int z0,int z1){
    for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)for(int y=100;y<=118;y++){
        Material m=h.w.getBlockAt(x,y,z).getType();String n=m.name();
        if(n.endsWith("_LOG")||n.endsWith("_LEAVES")||n.endsWith("_WOOD")||m==VINE||m==MOSS_CARPET||n.contains("GRASS")&&y==100||m==AZALEA||m==FLOWERING_AZALEA||n.endsWith("_SAPLING")||m==PALE_HANGING_MOSS||m==GLOW_LICHEN)b(x,y,z,AIR);
    }
 }
 void blocks(){
    clearTrees(-33,-20,-75,-59);clearTrees(-14,-2,-51,-33);
    // ---- the walk: lit gallery panels on both sides of the path
    for(int zc:WALK_Z)for(int side=0;side<2;side++){
        int wx=side==0?WWALL:EWALL,fx=side==0?WWALL+1:EWALL-1;
        for(int z=zc-2;z<=zc+1;z++){
            boolean edge=z==zc-2||z==zc+1;
            for(int y=99;y<=104;y++)b(wx,y,z,edge?STRIPPED_DARK_OAK_LOG:y==99?POLISHED_DEEPSLATE:y==104?DARK_OAK_PLANKS:SMOOTH_QUARTZ);
            b(wx,105,z,"minecraft:dark_oak_slab[type=bottom,waterlogged=false]");
            b(fx,104,z,"minecraft:dark_oak_slab[type=top,waterlogged=false]");
            for(int y=100;y<=103;y++)b(fx,y,z,AIR);
            b(fx,99,z,MOSS_BLOCK);
        }
        b(fx,100,zc-2,FLOWERING_AZALEA);b(fx,100,zc+1,AZALEA);
    }
    // ---- the entrance arch by the Great Tree
    for(int y=100;y<=105;y++){b(-23,y,-29,STRIPPED_DARK_OAK_LOG);b(-16,y,-29,STRIPPED_DARK_OAK_LOG);}
    for(int x=-23;x<=-16;x++)b(x,106,-29,DARK_OAK_PLANKS);
    // ---- Doodle Duo stations
    for(int z0:STATION_Z){
        for(int z=z0-1;z<=z0+4;z++)for(int y=100;y<=106;y++)for(int x=-12;x<=-3;x++)b(x,y,z,AIR);
        for(int z=z0-2;z<=z0+5;z++)for(int x=-13;x<=-4;x++)b(x,99,z,z==z0-2||z==z0+5||x==-13?STRIPPED_DARK_OAK_WOOD:BIRCH_PLANKS);
        for(int z=z0;z<=z0+3;z++){for(int y=100;y<=103;y++)b(-3,y,z,SMOOTH_QUARTZ);b(-3,104,z,DARK_OAK_PLANKS);b(-3,105,z,"minecraft:dark_oak_slab[type=bottom,waterlogged=false]");}
        for(int y=99;y<=105;y++){b(-3,y,z0-1,DARK_OAK_LOG);b(-3,y,z0+4,DARK_OAK_LOG);}
        b(-3,106,z0-1,LANTERN);b(-3,106,z0+4,LANTERN);
        // the high balcony for the top artist, with steps at the back and an invisible rail at the front
        for(int z=z0;z<=z0+3;z++){for(int x=-10;x<=-9;x++){b(x,100,z,DARK_OAK_PLANKS);b(x,101,z,z==z0||z==z0+3?DARK_OAK_PLANKS:STRIPPED_BIRCH_WOOD);}
            b(-8,102,z,BARRIER);b(-8,103,z,BARRIER);}
        for(int x=-10;x<=-9;x++){b(x,102,z0,"minecraft:dark_oak_fence[north=false,south=false,east=true,west=true,waterlogged=false]");b(x,102,z0+3,"minecraft:dark_oak_fence[north=false,south=false,east=true,west=true,waterlogged=false]");}
        for(int z=z0+1;z<=z0+2;z++){b(-11,100,z,DARK_OAK_PLANKS);b(-11,101,z,"minecraft:dark_oak_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
            b(-12,100,z,"minecraft:dark_oak_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
            b(-9,102,z,PINK_CARPET);b(-8,100,z,LIGHT_BLUE_CARPET);}
    }
    vaultBlocks();
 }
 // ---- the Starlight Vault: a dark hall under the walk, reached by a grand stair at its north end
 static final int VX0=-34,VX1=-16,VZ0=-49,VZ1=-29,VY0=89,VY1=98;
 void vaultBlocks(){
    for(int x=VX0;x<=VX1;x++)for(int z=VZ0;z<=VZ1;z++)for(int y=VY0;y<=VY1;y++){
        boolean wall=x==VX0||x==VX1||z==VZ0||z==VZ1;
        Material m;
        if(y==VY0)m=x>=-26&&x<=-24?AMETHYST_BLOCK:x==-27||x==-23?SMOOTH_QUARTZ:POLISHED_DEEPSLATE;
        else if(y==VY1)m=BLACK_CONCRETE;
        else if(wall)m=y==VY1-1?GILDED_BLACKSTONE:y==VY0+1?POLISHED_DEEPSLATE:POLISHED_BLACKSTONE_BRICKS;
        else m=AIR;
        b(x,y,z,m);
    }
    for(int x=VX0+1;x<VX1;x+=4)for(int z=VZ0+2;z<VZ1;z+=4)b(x,VY1-1,z,"minecraft:light[level=9,waterlogged=false]");
    // pilasters between the side frames
    for(int z:new int[]{-47,-43,-39,-35,-31})for(int y=VY0+1;y<VY1-1;y++){b(VX0+1,y,z,QUARTZ_PILLAR);b(VX1-1,y,z,QUARTZ_PILLAR);}
    // candle stands either side of the centrepiece
    for(int x:new int[]{-29,-21}){for(int y=VY0+1;y<=VY0+2;y++)b(x,y,VZ1-2,QUARTZ_PILLAR);b(x,VY0+3,VZ1-2,"minecraft:candle[candles=4,lit=true,waterlogged=false]");}
    b(-25,VY0+1,VZ1-3,"minecraft:quartz_slab[type=bottom,waterlogged=false]");
    // doorway in the north wall and the stair up to the walk
    for(int x=-30;x<=-27;x++)for(int y=VY0+1;y<=VY0+4;y++)b(x,y,VZ0,AIR);
    for(int z=-61;z<=-50;z++)for(int x=-31;x<=-26;x++){
        boolean side=x==-31||x==-26;int k=z+60;   // step k: 0 at the top
        for(int y=VY0;y<=99;y++){
            if(side){b(x,y,z,y>=97?STRIPPED_DARK_OAK_LOG:DEEPSLATE_BRICKS);continue;}
            if(z==-61){if(y==99){b(x,y,z,DEEPSLATE_TILES);b(x,100,z,AIR);}continue;}
            int step=98-Math.max(0,Math.min(9,k));
            boolean covered=z>=-52;
            if(z==-50){b(x,y,z,y==VY0?POLISHED_DEEPSLATE:y<=VY0+4?AIR:y==VY0+5?POLISHED_DEEPSLATE:y==99?GRASS_BLOCK:y>=96?DIRT:STONE);continue;}
            if(y<step)b(x,y,z,DEEPSLATE_BRICKS);
            else if(y==step)b(x,y,z,"minecraft:polished_deepslate_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]");
            else if(covered&&y>step+3)b(x,y,z,y==step+4?POLISHED_DEEPSLATE:y==99?GRASS_BLOCK:DEEPSLATE_BRICKS);
            else b(x,y,z,AIR);
        }
    }
    for(int z=-60;z<=-53;z++){b(-31,100,z,"minecraft:dark_oak_fence[north=true,south=true,east=false,west=false,waterlogged=false]");b(-26,100,z,"minecraft:dark_oak_fence[north=true,south=true,east=false,west=false,waterlogged=false]");}
    for(int x=-30;x<=-27;x++)b(x,100,-52,"minecraft:dark_oak_fence[north=false,south=false,east=true,west=true,waterlogged=false]");
    for(int y=100;y<=104;y++){b(-31,y,-61,y==104?CHISELED_QUARTZ_BLOCK:QUARTZ_PILLAR);b(-26,y,-61,y==104?CHISELED_QUARTZ_BLOCK:QUARTZ_PILLAR);}
    for(int x=-31;x<=-26;x++)b(x,105,-61,x==-31||x==-26?CHISELED_QUARTZ_BLOCK:SMOOTH_QUARTZ);
    b(-31,106,-61,"minecraft:amethyst_cluster[facing=up,waterlogged=false]");b(-26,106,-61,"minecraft:amethyst_cluster[facing=up,waterlogged=false]");
    for(int k=1;k<=9;k+=2){int z=-60+k,y=98-k+2;
        b(-30,y,z,"minecraft:amethyst_cluster[facing=east,waterlogged=false]");b(-27,y,z,"minecraft:amethyst_cluster[facing=west,waterlogged=false]");}
 }

 // ================================================================== decor (entities, respawned whenever the area loads)
 final List<BlockDisplay> stars=new ArrayList<>();
 void decor(){
    for(Entity e:parts)e.remove();parts.clear();frameSlot.clear();stars.clear();bulbs.clear();used=0;walkSlots.clear();vaultSlots.clear();
    // stations
    for(Station s:stations){
        s.refreshAll();
        hang(s,4,CANVAS_X,103,s.z0,BlockFace.WEST,true);
        s.crest=label(new Location(h.w,-3.05,105.55,s.z0+2),BlockFace.WEST,"§d§l✎ DOODLE DUO §f"+(s.n+1),1.1f);
        s.topSign=label(new Location(h.w,-9.5,103.9,s.z0+2),null,"",.7f);
        s.botSign=label(new Location(h.w,-7.5,101.6,s.z0+2),null,"",.7f);
        for(int side=0;side<2;side++){double z=side==0?s.z0-.1:s.z0+4.1;
            BlockDisplay g=block(new Location(h.w,-3.16,101.94,z-.06),GOLD_BLOCK);transform(g,new Vector3f(),new Quaternionf(),new Vector3f(.12f,.12f,.12f),0);}
        label(new Location(h.w,-3.08,101.86,s.z0-.6),BlockFace.WEST,"§d§lneck ▶",.45f);
        label(new Location(h.w,-3.08,101.86,s.z0+4.6),BlockFace.WEST,"§d§l◀ neck",.45f);
        stationSigns(s);
    }
    // the walk
    for(int i=0;i<WALK_Z.length;i++)for(int side=0;side<2;side++){
        int zc=WALK_Z[i];BlockFace face=side==0?BlockFace.EAST:BlockFace.WEST;
        int fx=side==0?WWALL+1:EWALL-1;double plane=side==0?WWALL+1.06:EWALL-.06;
        Slot s=new Slot(2,false,new Location(h.w,plane,102,zc),face);s.index=walkSlots.size();
        for(ItemFrame f:hang(s,2,fx,102,side==0?zc:zc-1,face,false))frameSlot.put(f.getUniqueId(),s);
        frameDecor(s,plane,zc,face,2,101,false);
        walkSlots.add(s);
    }
    label(new Location(h.w,-19.5,107.4,-29),null,"§d§l✦ THE ART WALK ✦\n§fdraw with a friend at Doodle Duo §7(east lawn)\n§fright-click art to ♥ it • §620 ♥ §fgoes to the §6Starlight Vault",1.0f);
    label(new Location(h.w,-28.5,106.6,-61),null,"§6§l✦ STARLIGHT VAULT ✦\n§fthe island's most loved art\n§7down the stairs",1.0f);
    // the vault
    Slot centre=new Slot(4,true,new Location(h.w,-25,93.5,VZ1-.06),BlockFace.NORTH);
    for(ItemFrame f:hang(centre,4,-24,95,VZ1-1,BlockFace.NORTH,false))frameSlot.put(f.getUniqueId(),centre);
    frameDecor(centre,VZ1-.06,-25,BlockFace.NORTH,4,92,true);vaultSlots.add(centre);
    int[] cols={-33,-37,-41,-45};
    for(int c:cols)for(int row=0;row<2;row++)for(int side=0;side<2;side++){
        BlockFace face=side==0?BlockFace.EAST:BlockFace.WEST;int fx=side==0?VX0+1:VX1-1;double plane=side==0?VX0+1.06:VX1-.06;
        int topY=row==0?95:92;
        Slot s=new Slot(2,true,new Location(h.w,plane,topY,c),face);
        for(ItemFrame f:hang(s,2,fx,topY,side==0?c:c-1,face,false))frameSlot.put(f.getUniqueId(),s);
        frameDecor(s,plane,c,face,2,topY-1,true);vaultSlots.add(s);
    }
    // a night sky of twinkling stars on the vault ceiling and spotlight beams onto the centrepiece
    Random rng=new Random(11);
    for(int k=0;k<60;k++){BlockDisplay st=block(new Location(h.w,VX0+1.2+rng.nextDouble()*(VX1-VX0-2.4),VY1-.06,VZ0+1.2+rng.nextDouble()*(VZ1-VZ0-2.4)),PEARLESCENT_FROGLIGHT);
        float sc=.05f+rng.nextFloat()*.06f;transform(st,new Vector3f(-sc/2,0,-sc/2),new Quaternionf().rotationY(rng.nextFloat()*3f),new Vector3f(sc,sc,sc),0);stars.add(st);}
    for(int side=-1;side<=1;side+=2){
        BlockDisplay beam=block(new Location(h.w,-25+side*6.5,VY1-.2,VZ1-6),YELLOW_STAINED_GLASS);
        Vector to=new Vector(-25-(-25+side*6.5),93.5-(VY1-.2),VZ1-1-(VZ1-6));double len=to.length();
        Quaternionf q=new Quaternionf().rotationTo(new Vector3f(0,1,0),new Vector3f((float)to.getX(),(float)to.getY(),(float)to.getZ()).normalize());
        transform(beam,q.transform(new Vector3f(-.25f,0,-.25f)),q,new Vector3f(.5f,(float)len,.5f),0);
        beam.setBrightness(new Display.Brightness(15,15));beam.setDisplayWidth(12);beam.setDisplayHeight(12);
    }
    for(int zc:WALK_Z)garland(new Location(h.w,WWALL+.5,105.6,zc-.5),new Location(h.w,EWALL+.5,105.6,zc-.5),14,1.3);
    for(Station s:stations)for(int side=0;side<2;side++){int z=side==0?s.z0-1:s.z0+4;
        garland(new Location(h.w,-2.5,106.4,z+.5),new Location(h.w,-10.5,103.6,(side==0?s.z0:s.z0+3)+.5),10,.8);}
    for(Station s:stations)for(int k=0;k<6;k++){double z=k<3?s.z0-.75:s.z0+3.95;double x=-4.75-(k%3)*.42;
        BlockDisplay pot=block(new Location(h.w,x,100,z),WHITE_CONCRETE);transform(pot,new Vector3f(),new Quaternionf(),new Vector3f(.34f,.32f,.34f),0);
        BlockDisplay paint=block(new Location(h.w,x+.03,100.32,z+.03),new Material[]{RED_CONCRETE,YELLOW_CONCRETE,BLUE_CONCRETE,LIME_CONCRETE,MAGENTA_CONCRETE,ORANGE_CONCRETE}[k]);
        transform(paint,new Vector3f(),new Quaternionf(),new Vector3f(.28f,.04f,.28f),0);}
    refreshGallery();
 }
 final List<BlockDisplay> bulbs=new ArrayList<>();
 static final Material[] BULB={PEARLESCENT_FROGLIGHT,OCHRE_FROGLIGHT,VERDANT_FROGLIGHT,MAGENTA_STAINED_GLASS,LIGHT_BLUE_STAINED_GLASS,YELLOW_STAINED_GLASS};
 /** A string of tiny glowing bulbs hanging in a soft curve between two points. */
 void garland(Location a,Location b,int n,double sag){
    for(int k=0;k<=n;k++){double t=k/(double)n;
        Location l=a.clone().add(b.clone().subtract(a).toVector().multiply(t));l.add(0,-sag*4*t*(1-t),0);
        if(k>0&&k<n){BlockDisplay d=block(l,BULB[k%BULB.length]);transform(d,new Vector3f(-.07f,-.07f,-.07f),new Quaternionf().rotationXYZ(.6f,.8f,0),new Vector3f(.14f,.14f,.14f),0);bulbs.add(d);}
        if(k<n){double t2=(k+1)/(double)n;Location l2=a.clone().add(b.clone().subtract(a).toVector().multiply(t2));l2.add(0,-sag*4*t2*(1-t2),0);
            Vector seg=l2.toVector().subtract(l.toVector());BlockDisplay w=block(l,BLACK_CONCRETE);
            Quaternionf q=new Quaternionf().rotationTo(new Vector3f(1,0,0),new Vector3f((float)seg.getX(),(float)seg.getY(),(float)seg.getZ()).normalize());
            transform(w,q.transform(new Vector3f(0,-.012f,-.012f)),q,new Vector3f((float)seg.length(),.024f,.024f),0);}
    }
 }
 /** A gold frame, a little picture light, the title above and a plaque below. */
 void frameDecor(Slot s,double plane,int zc,BlockFace face,int n,int bottomY,boolean vault){
    Vector r=right(face),out=new Vector(face.getModX(),0,face.getModZ());
    double cx=s.centre.getX(),cz=s.centre.getZ();
    // left edge of the art as the viewer sees it
    double lx=(r.getX()!=0?cx-r.getX()*n/2.0:plane),lz=(r.getZ()!=0?cz-r.getZ()*n/2.0:plane);
    if(r.getX()!=0)lz=plane;else lx=plane;
    double top=bottomY+n,t=.09;Material trim=vault?GOLD_BLOCK:STRIPPED_DARK_OAK_WOOD;
    Location a=new Location(h.w,lx-r.getX()*t,top,lz-r.getZ()*t);
    wallBar(a,face,n+2*t,t,.05,trim);
    wallBar(new Location(h.w,a.getX(),bottomY-t,a.getZ()),face,n+2*t,t,.05,trim);
    wallBar(new Location(h.w,a.getX(),bottomY,a.getZ()),face,t,n,.05,trim);
    wallBar(new Location(h.w,lx+r.getX()*n,bottomY,lz+r.getZ()*n),face,t,n,.05,trim);
    // picture light: a brass bar with a warm glow strip, sticking out a little
    Location pl=new Location(h.w,lx+r.getX()*(n*.2)+out.getX()*.02,top+.28,lz+r.getZ()*(n*.2)+out.getZ()*.02);
    wallBar(pl,face,n*.6,.07,.22,GOLD_BLOCK);
    wallBar(pl.clone().add(0,-.04,0),face,n*.6,.04,.18,OCHRE_FROGLIGHT);
    if(!vault||n==4)s.title=label(new Location(h.w,cx+out.getX()*.06,top+.36,cz+out.getZ()*.06),face,"",vault?.9f:.55f);
    s.plaque=label(new Location(h.w,cx+out.getX()*.06,bottomY-(vault&&n==2?.6:vault?.72:.62),cz+out.getZ()*.06),face,"",vault&&n==4?.75f:vault?.38f:.45f);
    if(vault&&n==4){
        s.plaque.setBackgroundColor(Color.fromARGB(200,20,18,40));
        label(new Location(h.w,cx+out.getX()*.06,top+.95,cz+out.getZ()*.06),face,"§6§l★ MOST LOVED ★",1.1f);
    }
 }
 void stationSigns(Station s){
    if(s.topSign==null||!s.topSign.isValid())return;
    s.topSign.setText(s.top==null?"§d§l▲ TOP HALF\n§fstand here to draw a §dHEAD":"§d§l▲ "+s.top.getName()+"\n§fis drawing the head");
    s.botSign.setText(s.bot==null?"§b§l▼ BOTTOM HALF\n§fstand here to draw a §bBODY":"§b§l▼ "+s.bot.getName()+"\n§fis drawing the body");
    if(s.solo&&s.top!=null){s.topSign.setText("§d§l✎ "+s.top.getName()+"\n§fis drawing both halves");s.botSign.setText("");}
 }
 /** Put the newest art on the walk and the most loved in the vault, and lay curtains over anything not yet revealed. */
 void refreshGallery(){
    for(int i=0;i<walkSlots.size();i++){Slot s=walkSlots.get(i);s.set(i<walk.size()?walk.get(i):null);curtain(s);}
    List<Art> top=vaulted();
    for(int i=0;i<vaultSlots.size();i++)vaultSlots.get(i).set(i<top.size()?top.get(i):null);
 }
 void curtain(Slot s){
    boolean want=s.art!=null&&!s.art.shown;
    if(!want){for(BlockDisplay d:s.curtain)d.remove();s.curtain.clear();return;}
    if(!s.curtain.isEmpty())return;
    Vector r=right(s.face),out=new Vector(s.face.getModX(),0,s.face.getModZ());
    double cx=s.centre.getX(),cz=s.centre.getZ();
    for(int k=0;k<2;k++){
        double off=(k==0?-1.08:0);
        Location l=new Location(h.w,cx+r.getX()*off+out.getX()*.12,101-.05,cz+r.getZ()*off+out.getZ()*.12);
        BlockDisplay c=block(l,k==0?RED_WOOL:RED_WOOL);
        Vector3f sc=new Vector3f((float)(r.getX()!=0?1.08:.06),2.15f,(float)(r.getZ()!=0?1.08:.06));
        Vector3f tr=new Vector3f(r.getX()<0?-sc.x:0,0,r.getZ()<0?-sc.z:0);
        transform(c,tr,new Quaternionf(),sc,0);s.curtain.add(c);
    }
    BlockDisplay rod=block(new Location(h.w,cx-r.getX()*1.2+out.getX()*.14,103.12,cz-r.getZ()*1.2+out.getZ()*.14),GOLD_BLOCK);
    Vector3f sc=new Vector3f((float)(r.getX()!=0?2.4:.08),.1f,(float)(r.getZ()!=0?2.4:.08));
    transform(rod,new Vector3f(r.getX()<0?-sc.x:0,0,r.getZ()<0?-sc.z:0),new Quaternionf(),sc,0);s.curtain.add(rod);
 }
 void reveal(Slot s){
    if(s.art==null||s.art.shown)return;
    s.art.shown=true;saveIndex();
    for(BlockDisplay d:s.curtain){if(!d.isValid())continue;var t=d.getTransformation();
        transform(d,new Vector3f(t.getTranslation().x,1.9f,t.getTranslation().z),new Quaternionf(),new Vector3f(t.getScale().x,.2f,t.getScale().z),30);}
    List<BlockDisplay> old=new ArrayList<>(s.curtain);s.curtain.clear();
    Bukkit.getScheduler().runTaskLater(h,()->old.forEach(Entity::remove),34);
    Location c=s.centre.clone().add(s.face.getModX()*.6,0,s.face.getModZ()*.6);
    h.w.spawnParticle(Particle.END_ROD,c,60,.8,1,.8,.05);h.w.spawnParticle(Particle.WAX_ON,c,40,.9,1,.9,.5);
    h.w.playSound(c,Sound.BLOCK_AMETHYST_BLOCK_RESONATE,1.2f,1.1f);h.w.playSound(c,Sound.ENTITY_PLAYER_LEVELUP,.8f,1.4f);
    var fw=h.w.spawn(c.clone().add(0,2,0),Firework.class,f->{var m=f.getFireworkMeta();m.addEffect(FireworkEffect.builder().withColor(Color.FUCHSIA,Color.AQUA,Color.YELLOW).with(FireworkEffect.Type.STAR).withFlicker().build());m.setPower(0);f.setFireworkMeta(m);f.setPersistent(false);});
    Bukkit.getScheduler().runTaskLater(h,fw::detonate,2);
    for(Player p:h.users.keySet())if(p.getWorld()==h.w&&p.getLocation().distanceSquared(c)<20*20)
        p.sendTitle("§d§l✦ "+s.art.title()+" ✦","§fby §e"+s.art.by(),5,70,15);
 }

 // ================================================================== ticking
 int nextCheck;
 void tick(){
    if(h.w==null)return;
    if(h.t>=nextCheck){nextCheck=h.t+40;
        if(!spawned()&&someoneNear()&&loaded())decor();}
    if(parts.isEmpty()||!parts.get(0).isValid())return;
    for(Station s:stations)stationTick(s);
    // curtains lift when an artist walks up (or after five minutes)
    if(h.t%5==0)for(Slot s:walkSlots)if(s.art!=null&&!s.art.shown){
        boolean go=System.currentTimeMillis()-s.art.at>5*60_000L;
        for(Player p:h.users.keySet())if(p.getWorld()==h.w&&p.getLocation().distanceSquared(s.centre)<5*5&&(p.getName().equals(s.art.a)||p.getName().equals(s.art.b)))go=true;
        if(go)reveal(s);
        else if(h.t%20==0)h.w.spawnParticle(Particle.WAX_ON,s.centre.clone().add(s.face.getModX()*.4,0,s.face.getModZ()*.4),4,.5,.8,.5,.2);
    }
    // a little magic in the air
    if(h.t%6==0){
        Location a=new Location(h.w,-24+Math.random()*12,101+Math.random()*3,-60+Math.random()*30);h.w.spawnParticle(Particle.END_ROD,a,1,0,0,0,.004);
        Location v=new Location(h.w,VX0+1+Math.random()*(VX1-VX0-2),90.5+Math.random()*5,VZ0+1+Math.random()*(VZ1-VZ0-2));h.w.spawnParticle(Particle.END_ROD,v,1,0,0,0,.003);
        if(h.t%30==0)h.w.spawnParticle(Particle.WAX_ON,new Location(h.w,-25,93.5,VZ1-1.2),6,1.5,1.5,.1,.3);
    }
    if(h.t%8==0)for(int k=0;k<bulbs.size();k++){BlockDisplay d=bulbs.get(k);if(d.isValid()&&Math.floorMod(k*5+h.t/8,7)==0)d.setBlock(BULB[Math.floorMod(k+h.t/8,BULB.length)].createBlockData());}
    if(h.t%3==0)for(int k=0;k<stars.size();k++){BlockDisplay st=stars.get(k);if(!st.isValid())continue;
        boolean on=Math.floorMod(h.t/3+k*7,23)<3;float sc=on?.14f:.06f;transform(st,new Vector3f(-sc/2,0,-sc/2),new Quaternionf(),new Vector3f(sc,sc,sc),3);}
    if(h.t%20==0)for(Player p:h.users.keySet())if(inVault(p.getLocation())&&!vaultGuests.contains(p.getUniqueId())){vaultGuests.add(p.getUniqueId());
        p.sendTitle("§6§l✦ Starlight Vault ✦","§fthe island's most loved art",8,50,12);p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,.8f);}
    else if(h.t%20==0)vaultGuests.removeIf(id->{Player q=Bukkit.getPlayer(id);return q==null||!inVault(q.getLocation());});
 }
 final Set<UUID> vaultGuests=new HashSet<>();
 boolean inVault(Location l){return l.getWorld()==h.w&&l.getX()>VX0&&l.getX()<VX1&&l.getZ()>VZ0&&l.getZ()<VZ1&&l.getY()<VY1&&l.getY()>VY0;}
 boolean free(Player p){Hop.Run r=h.users.get(p);return r!=null&&r.match==null&&!r.flat&&r.wheel==null&&h.chosen(p)&&!h.tutorial.active(p)&&stationOf(p)==null;}

 void stationTick(Station s){
    // joining: stand on a pad
    if(s.phase<2&&h.t%4==0){
        for(Player p:h.users.keySet()){
            if(p.getWorld()!=h.w||!s.near(p.getLocation()))continue;
            Location l=p.getLocation();
            if(s.top==null&&s.onTop(l)&&free(p)){s.top=p;s.joinedAt=h.t;joined(s,p,0);}
            else if(s.bot==null&&s.onBottom(l)&&free(p)){s.bot=p;s.joinedAt=h.t;joined(s,p,1);}
        }
        for(Player p:s.people())if(!(p==s.top?s.onTop(p.getLocation()):s.onBottom(p.getLocation()))||!p.isOnline()){
            if(p==s.top)s.top=null;else s.bot=null;s.phase=0;
            h.toast(p,"§7You stepped off the Doodle Duo pad");stationSigns(s);}
        if(s.top!=null&&s.bot!=null&&s.phase==0){s.phase=1;s.until=h.t+60;
            for(Player p:s.people()){p.sendTitle("§e3...","§fget ready to draw!",0,25,5);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,1,1);}}
        Player alone=s.top!=null?s.top:s.bot;
        if(s.phase==0&&alone!=null&&h.t-s.joinedAt>100&&h.t%20==0)
            alone.sendActionBar(net.kyori.adventure.text.Component.text("§eWaiting for a buddy on the other pad… §7or press §eF§7 to draw both halves yourself"));
    }
    if(s.phase==1){
        int left=s.until-h.t;
        if(left==40||left==20)for(Player p:s.people()){p.sendTitle(left==40?"§e2...":"§e1...","",0,25,5);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,1,left==40?1.2f:1.4f);}
        if(left<=0)start(s,false);
    }
    if(s.phase==2){
        for(Player p:s.people()){
            if(!p.isOnline()||!s.near(p.getLocation())){leave(p,true);continue;}
            Artist a=s.artists.get(p.getUniqueId());if(a==null)continue;
            if(p.getInventory().getHeldItemSlot()==0&&h.t-a.pulse<=5)stroke(s,p,a);
            else a.pu=-1;
            if(h.t%10==0)hud(s,p,a);
        }
        if(h.t>=s.until){
            if(s.solo){s.halfDone[s.soloHalf]=true;nextSolo(s);}
            else{s.halfDone[0]=s.halfDone[1]=true;vote(s);}
        }
    }
    if(s.phase==3){
        for(Player p:s.people())if(!p.isOnline()||!s.near(p.getLocation()))leave(p,true);
        boolean all=!s.people().isEmpty();for(Player p:s.people()){Artist a=s.artists.get(p.getUniqueId());if(a==null||!a.voted)all=false;}
        if(all||h.t>=s.until)finish(s);
        else if(h.t%20==0)for(Player p:s.people()){Artist a=s.artists.get(p.getUniqueId());if(a!=null&&!a.voted)
            p.sendActionBar(net.kyori.adventure.text.Component.text("§a✔ slot 1: hang it on the Art Walk §7• §c✖ slot 2: toss it §7• "+(s.until-h.t)/20+"s"));}
    }
 }
 void joined(Station s,Player p,int half){
    stationSigns(s);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BELL,1,half==0?1.3f:1f);
    p.sendTitle(half==0?"§d§l▲ TOP HALF":"§b§l▼ BOTTOM HALF",half==0?"§fyou'll draw a HEAD • waiting for a buddy":"§fyou'll draw a BODY • waiting for a buddy",5,50,10);
 }
 void start(Station s,boolean solo){
    s.solo=solo;if(solo){Player p=s.top!=null?s.top:s.bot;s.top=s.bot=p;s.soloHalf=0;}
    s.head=draw(headDeck,HEADS);s.body=draw(bodyDeck,BODIES);
    Arrays.fill(s.px,PAPER_C);s.halfDone[0]=s.halfDone[1]=false;s.phase=2;s.until=h.t+(solo?SOLO_ROUND:ROUND);s.refreshAll();
    for(Player p:s.people()){
        s.artists.put(p.getUniqueId(),new Artist());
        h.wheel.clear(p,h.users.get(p));h.bar(p);p.getInventory().setHeldItemSlot(0);
        BossBar bar=Bukkit.createBossBar("",s.half(p)==0?BarColor.PINK:BarColor.BLUE,BarStyle.SOLID);bar.addPlayer(p);s.bars.put(p.getUniqueId(),bar);
        prompt(s,p);
    }
    stationSigns(s);
 }
 void prompt(Station s,Player p){
    boolean top=s.half(p)==0;
    p.sendTitle(top?"§d§l✎ the HEAD of":"§b§l✎ the BODY & LEGS of","§f§l"+(top?s.head[0]:s.body[0]),5,80,15);
    p.sendMessage(top?"§d✎ Draw the HEAD of §f§l"+s.head[0]+"§d on the top half. §7Finish the neck at the two §dpink dots§7 on the fold."
        :"§b✎ Draw the BODY & LEGS of §f§l"+s.body[0]+"§b on the bottom half. §7Start the neck at the two §dpink dots§7 on the fold.");
    p.sendMessage("§7Hold §fright-click§7 with the brush and move your mouse over the canvas. Slot 2 colours • 3 size • 4 fill • 5 undo • 9 done.");
    p.playSound(p.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,1,1.2f);
 }
 void hud(Station s,Player p,Artist a){
    BossBar bar=s.bars.get(p.getUniqueId());int left=Math.max(0,s.until-h.t);
    boolean top=s.half(p)==0;
    if(bar!=null){bar.setTitle((top?"§d✎ HEAD of §f":"§b✎ BODY & LEGS of §f")+(top?s.head[0]:s.body[0])+" §7• "+left/20/60+":"+String.format("%02d",left/20%60));
        bar.setProgress(Math.max(0,Math.min(1,left/(double)(s.solo?SOLO_ROUND:ROUND))));bar.setColor(top?BarColor.PINK:BarColor.BLUE);}
    if(!a.done)p.sendActionBar(net.kyori.adventure.text.Component.text("§fColour: §e"+COLOR_NAMES[a.color]+" §7• §fSize: §e"+SIZE_NAMES[a.size]+" §7• hold right-click to draw"));
 }
 void stroke(Station s,Player p,Artist a){
    double[] uv=s.aim(p);if(uv==null){a.pu=-1;return;}
    int half=s.half(p);double lo=half==0?0:HALF,hi=half==0?HALF-1:SIZE-1;
    double u=Math.max(0,Math.min(SIZE-1,uv[0])),v=Math.max(lo,Math.min(hi,uv[1]));
    if(a.pu<0){snapshot(s,p,a);dab(s,half,u,v,a);}
    else{double du=u-a.pu,dv=v-a.pv,len=Math.hypot(du,dv);int r=SIZES[a.size];int steps=(int)Math.ceil(len/Math.max(1,r*.6));
        for(int k=1;k<=steps;k++)dab(s,half,a.pu+du*k/steps,a.pv+dv*k/steps,a);}
    a.pu=u;a.pv=v;
 }
 void dab(Station s,int half,double u,double v,Artist a){
    int r=SIZES[a.size],cu=(int)u,cv=(int)v;byte c=INK[a.color];int lo=half==0?0:HALF,hi=half==0?HALF:SIZE;
    for(int y=cv-r;y<=cv+r;y++){if(y<lo||y>=hi)continue;
        for(int x=cu-r;x<=cu+r;x++)if(x>=0&&x<SIZE&&(x-cu)*(x-cu)+(y-cv)*(y-cv)<=r*r)s.px[y*SIZE+x]=c;}
    s.dirty(cu-r,Math.max(lo,cv-r),cu+r,Math.min(hi-1,cv+r));
 }
 void snapshot(Station s,Player p,Artist a){
    int half=s.half(p);byte[] copy=new byte[SIZE*HALF];System.arraycopy(s.px,half*SIZE*HALF,copy,0,copy.length);
    a.undo.push(copy);while(a.undo.size()>12)a.undo.removeLast();
 }
 void fill(Station s,Player p,Artist a){
    double[] uv=s.aim(p);if(uv==null){h.toast(p,"§7Point the bucket at your half of the canvas");return;}
    int half=s.half(p),lo=half==0?0:HALF,hi=half==0?HALF:SIZE;
    int u=(int)Math.max(0,Math.min(SIZE-1,uv[0])),v=(int)Math.max(lo,Math.min(hi-1,uv[1]));
    byte from=s.px[v*SIZE+u],to=INK[a.color];if(from==to)return;
    snapshot(s,p,a);
    ArrayDeque<int[]> q=new ArrayDeque<>();q.add(new int[]{u,v});s.px[v*SIZE+u]=to;
    while(!q.isEmpty()){int[] c=q.poll();
        for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){int x=c[0]+d[0],y=c[1]+d[1];
            if(x<0||x>=SIZE||y<lo||y>=hi||s.px[y*SIZE+x]!=from)continue;s.px[y*SIZE+x]=to;q.add(new int[]{x,y});}}
    s.dirty(0,lo,SIZE-1,hi-1);p.playSound(p.getLocation(),Sound.ITEM_BUCKET_EMPTY,.7f,1.3f);
 }
 void undo(Station s,Player p,Artist a){
    if(a.undo.isEmpty()){h.toast(p,"§7Nothing to undo");return;}
    int half=s.half(p);System.arraycopy(a.undo.pop(),0,s.px,half*SIZE*HALF,SIZE*HALF);
    s.dirty(0,half*HALF,SIZE-1,half*HALF+HALF-1);p.playSound(p.getLocation(),Sound.ITEM_BOOK_PAGE_TURN,1,1.2f);
 }
 void done(Station s,Player p,Artist a){
    if(s.solo){s.halfDone[s.soloHalf]=true;nextSolo(s);return;}
    a.done=true;s.halfDone[s.half(p)]=true;h.toast(p,"§a✔ Done! Waiting for your buddy…");
    p.playSound(p.getLocation(),Sound.ENTITY_VILLAGER_YES,1,1.2f);
    if(s.halfDone[0]&&s.halfDone[1])vote(s);
 }
 void nextSolo(Station s){
    if(!s.halfDone[0]||!s.halfDone[1]){
        s.soloHalf=s.halfDone[0]?1:0;s.until=h.t+SOLO_ROUND;s.refreshAll();
        for(Player p:s.people()){Artist a=s.artists.get(p.getUniqueId());if(a!=null){a.undo.clear();a.pu=-1;}prompt(s,p);}
        return;
    }
    vote(s);
 }
 void vote(Station s){
    s.phase=3;s.until=h.t+VOTE;s.refreshAll();
    for(Player p:s.people()){
        BossBar bar=s.bars.remove(p.getUniqueId());if(bar!=null)bar.removeAll();
        h.bar(p);p.getInventory().setHeldItemSlot(0);
        p.sendTitle("§e§lTime's up!","§fhang it on the Art Walk? §a✔ slot 1 §7or §c✖ slot 2",5,70,10);
        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1);
    }
 }
 void finish(Station s){
    boolean keep=true;for(Player p:s.people()){Artist a=s.artists.get(p.getUniqueId());if(a!=null&&a.voted&&!a.keep)keep=false;}
    List<Player> who=s.people();
    if(keep&&!who.isEmpty()){
        Art a=new Art();a.id=Long.toString(System.currentTimeMillis(),36)+Integer.toString(new Random().nextInt(1296),36);
        Player t=s.top!=null?s.top:who.get(0),bt=s.bot!=null?s.bot:who.get(0);
        a.a=t.getName();a.b=bt.getName();a.top=s.head[0];a.bot=s.body[0];a.headTitle=s.head[1];a.bodyTitle=s.body[1];a.at=System.currentTimeMillis();a.shown=false;
        a.px=s.px.clone();store(a);arts.put(a.id,a);walk.add(0,a);
        while(walk.size()>WALK_Z.length*2){Art old=walk.remove(walk.size()-1);if(old.likes()<VAULT_LIKES)forget(old);}
        saveIndex();refreshGallery();
        for(Player p:who){p.sendTitle("§d§l✦ Hung on the Art Walk! ✦","§fwalk along the gallery to find the §cvelvet curtain",8,90,15);
            p.sendMessage("§d✦ Your creature is hanging on the Art Walk behind a velvet curtain. Walk up to it to reveal it!");
            p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.8f,1.2f);h.earn(p,15);trail.put(p.getUniqueId(),h.t+30*20);}
    }else for(Player p:who){p.sendTitle("§7Tossed","§fthe drawing went in the bin • try another!",5,50,10);}
    for(Player p:new ArrayList<>(who))leave(p,true);
    Arrays.fill(s.px,PAPER_C);s.phase=0;s.refreshAll();stationSigns(s);
 }
 final Map<UUID,Integer> trail=new HashMap<>();
 void trailTick(){
    if(h.t%10!=0)return;
    trail.entrySet().removeIf(e->e.getValue()<h.t);
    for(var e:trail.entrySet()){Player p=Bukkit.getPlayer(e.getKey());if(p==null)continue;
        Slot s=walkSlots.isEmpty()?null:walkSlots.get(0);if(s==null||s.art==null||s.art.shown)continue;
        Vector to=s.centre.toVector().subtract(p.getLocation().toVector());double d=to.length();if(d<3)continue;to.normalize();
        for(int k=1;k<=Math.min(8,(int)d);k++)p.spawnParticle(Particle.END_ROD,p.getLocation().add(0,.4,0).add(to.clone().multiply(k*1.2)),1,0,0,0,0);}
 }
 /** Remove a player from their station; restore their hotbar unless they are leaving the server or being moved elsewhere. */
 void leave(Player p,boolean restore){
    Station s=stationOf(p);if(s==null)return;
    BossBar bar=s.bars.remove(p.getUniqueId());if(bar!=null)bar.removeAll();
    s.artists.remove(p.getUniqueId());
    boolean wasSolo=s.solo;
    Player other0=s.top==p?s.bot:s.top;int mine=other0!=null&&other0==s.top?0:1;
    if(s.top==p)s.top=null;if(s.bot==p)s.bot=null;
    if(s.phase>=2){
        Player other=s.top!=null?s.top:s.bot;
        if(other!=null&&!wasSolo&&s.phase==2){
            // the buddy left: keep going alone and draw the other half too
            s.solo=true;s.top=s.bot=other;s.soloHalf=!s.halfDone[mine]?mine:1-mine;s.refreshAll();
            if(s.halfDone[0]&&s.halfDone[1])vote(s);
            other.sendMessage("§e"+p.getName()+" left • you can finish the whole creature yourself!");stationSigns(s);
        }else if(other==null){Arrays.fill(s.px,PAPER_C);s.phase=0;s.solo=false;s.refreshAll();}
    }else if(s.top==null&&s.bot==null)s.phase=0;
    stationSigns(s);
    if(restore&&p.isOnline()&&h.users.containsKey(p))h.bar(p);
 }

 // ================================================================== input
 /** Hotbar while drawing or voting. Returns false if this player isn't at a station. */
 boolean tools(Player p){
    Station s=stationOf(p);if(s==null||s.phase<2)return false;
    var bag=p.getInventory();
    if(s.phase==3){
        bag.setItem(0,named(LIME_DYE,"§a§l✔ Hang it on the Art Walk",null));bag.setItem(1,named(RED_DYE,"§c§l✖ Toss it",null));return true;}
    Artist a=s.artists.get(p.getUniqueId());if(a==null)return false;
    bag.setItem(0,named(FEATHER,"§d§l✎ Magic brush §7• hold right-click","brush"));
    bag.setItem(1,named(DYES[a.color],"§e🎨 Colours §7• now: §f"+COLOR_NAMES[a.color],null));
    bag.setItem(2,named(SLIME_BALL,"§b● Brush size §7• now: §f"+SIZE_NAMES[a.size],null));
    bag.setItem(3,named(BUCKET,"§6⛁ Fill bucket §7• right-click an area",null));
    bag.setItem(4,named(ARROW,"§f↶ Undo",null));
    bag.setItem(8,named(LIME_DYE,"§a§l✔ Done",null));
    return true;
 }
 ItemStack named(Material m,String name,String model){
    ItemStack it=new ItemStack(m);var meta=it.getItemMeta();meta.setDisplayName(name);
    if(model!=null)meta.setItemModel(NamespacedKey.minecraft(model));it.setItemMeta(meta);return it;
 }
 boolean click(Player p,boolean right){
    Station s=stationOf(p);if(s==null||s.phase<2)return false;
    Artist a=s.artists.get(p.getUniqueId());if(a==null)return true;
    int slot=p.getInventory().getHeldItemSlot();
    if(s.phase==3){
        if(slot==0||slot==1){a.voted=true;a.keep=slot==0;h.toast(p,a.keep?"§a✔ You voted to hang it":"§c✖ You voted to toss it");p.playSound(p.getLocation(),Sound.UI_BUTTON_CLICK,1,1);}
        return true;
    }
    if(!right)return true;
    switch(slot){
        case 0->a.pulse=h.t;
        case 1->palette(p,s,a);
        case 2->{a.size=(a.size+1)%SIZES.length;h.bar(p);h.toast(p,"§bBrush size: §f"+SIZE_NAMES[a.size]);p.playSound(p.getLocation(),Sound.UI_BUTTON_CLICK,1,1.4f);}
        case 3->fill(s,p,a);
        case 4->undo(s,p,a);
        case 8->done(s,p,a);
        default->{}
    }
    return true;
 }
 void palette(Player p,Station s,Artist a){
    List<Wheel.Option> o=new ArrayList<>();
    for(int i=0;i<COLOR_NAMES.length;i++){final int c=i;
        o.add(new Wheel.Option((i==a.color?"§a● ":"§f")+COLOR_NAMES[i],i==12?"paint it back to paper":"",null,DYES[i],()->{a.color=c;h.bar(p);p.getInventory().setHeldItemSlot(0);h.toast(p,"§fColour: §e"+COLOR_NAMES[c]);}));}
    h.wheel.open(p,o,"§e§l🎨 Pick a colour",false);
 }
 boolean swap(Player p){
    for(Station s:stations)if(s.phase==0&&(s.top==p||s.bot==p)&&(s.top==null||s.bot==null)){start(s,true);return true;}
    Station s=stationOf(p);return s!=null&&s.phase>=2;
 }
 /** Right-clicking art: like it (once per person, not your own). */
 boolean entity(Player p,Entity e){
    if(!e.getScoreboardTags().contains("petcraft_art"))return false;
    Slot s=frameSlot.get(e.getUniqueId());if(s==null||s.art==null)return true;
    if(!s.art.shown){h.toast(p,"§7This one is still under its curtain");return true;}
    if(p.getName().equals(s.art.a)||p.getName().equals(s.art.b)){h.toast(p,"§dYou can't like your own art… but we know it's great");return true;}
    String id=p.getUniqueId().toString();boolean had=s.art.likes.remove(id);
    if(!had){s.art.likes.add(id);p.playSound(p.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,1,1.6f);
        h.w.spawnParticle(Particle.HEART,s.centre.clone().add(s.face.getModX()*.5,.6,s.face.getModZ()*.5),5,.5,.4,.5,0);
        h.toast(p,"§c❤ §fYou liked §d"+s.art.title());
        if(s.art.likes()==VAULT_LIKES){
            for(Player q:h.users.keySet())q.sendMessage("§6✦ §d"+s.art.title()+"§6 by §e"+s.art.by()+"§6 reached 20 ♥ and now shines in the Starlight Vault!");
            for(String n:new String[]{s.art.a,s.art.b}){Player q=Bukkit.getPlayerExact(n);if(q!=null)q.playSound(q.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,1,1);}
        }
    }else h.toast(p,"§7You took back your like");
    saveIndex();
    for(Slot x:walkSlots)if(x.art==s.art)x.labels();
    List<Art> top=vaulted();for(int i=0;i<vaultSlots.size();i++)vaultSlots.get(i).set(i<top.size()?top.get(i):null);
    return true;
 }
 void tickAll(){tick();trailTick();}
}
