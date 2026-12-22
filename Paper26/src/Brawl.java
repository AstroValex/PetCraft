package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** Starfall Showdown: a Hunger Games-style round on Starfall Isle.
 *  Quest (3½ minutes, nobody can be hurt): Twinkle, a giant wizard frog on the Starwell in the middle, asks
 *  each player for a different lost item. Look above Twinkle, left-click bushes to
 *  search them (2 second cooldown per search), and bring the item back. Twinkle hands you a totally random
 *  prize: a weapon, armor of any tier, healing or poison potions, a speed potion or a squeaky rubber duck.
 *  Twice a treasure firework goes off over a chest buried at the same distance from everyone.
 *  Then Twinkle floats away and the fight begins: plain weapons and armor, no magic and no knockback powers.
 *  Everyone has three balloon lives; losing one respawns you at your camp with everything you had.
 *  Last animal with balloons left wins. */
final class Brawl {
 final Arcade.Match m;final Hop h;
 static final int QUEST=20*210,FAREWELL=100,FIGHT=20*180,LIVES=3,MAXHP=20,SEARCH_CD=40,CLOUD=16,BAG=5;
 record Loot(String name,Material mat,int kind,int value,int cd){}   // kind 0 weapon,1 armor,2 heal,3 poison,4 speed,5 duck,6 slowness
 static final Loot[] LOOT={
    new Loot("Wooden Sword",WOODEN_SWORD,0,2,12),new Loot("Stone Sword",STONE_SWORD,0,3,12),new Loot("Golden Sword",GOLDEN_SWORD,0,3,9),
    new Loot("Iron Sword",IRON_SWORD,0,3,12),new Loot("Diamond Sword",DIAMOND_SWORD,0,4,12),new Loot("Netherite Sword",NETHERITE_SWORD,0,4,11),
    new Loot("Stone Axe",STONE_AXE,0,4,22),new Loot("Iron Axe",IRON_AXE,0,4,20),new Loot("Diamond Axe",DIAMOND_AXE,0,5,22),
    new Loot("Trident",TRIDENT,0,4,16),new Loot("Mace",MACE,0,5,26),new Loot("Wooden Shovel",WOODEN_SHOVEL,0,1,8),
    new Loot("Leather Armor",LEATHER_CHESTPLATE,1,1,0),new Loot("Golden Armor",GOLDEN_CHESTPLATE,1,2,0),new Loot("Chainmail Armor",CHAINMAIL_CHESTPLATE,1,3,0),
    new Loot("Iron Armor",IRON_CHESTPLATE,1,4,0),new Loot("Diamond Armor",DIAMOND_CHESTPLATE,1,5,0),new Loot("Netherite Armor",NETHERITE_CHESTPLATE,1,6,0),
    new Loot("Healing Potion",POTION,2,8,0),new Loot("Strong Healing Potion",POTION,2,16,0),new Loot("Golden Apple",GOLDEN_APPLE,2,10,0),new Loot("Cookie",COOKIE,2,3,0),
    new Loot("Poison Splash",SPLASH_POTION,3,4,0),new Loot("Speed Potion",POTION,4,200,0),new Loot("Slowness Splash",SPLASH_POTION,6,120,0),
    new Loot("Rubber Duck",YELLOW_DYE,5,0,0)};
 static final int[] RARE={4,5,8,10,16,17,19,20};
 static final double[] GUARD={0,.12,.18,.22,.28,.36,.44};
 static final String[] ARMOR_NAMES={"No armor","Leather","Golden","Chainmail","Iron","Diamond","Netherite"};
 static final Color[] BALLOONS={Color.fromRGB(255,80,90),Color.fromRGB(255,210,70),Color.fromRGB(90,190,255)};
 static final Material[] BALLOON_WOOL={RED_WOOL,YELLOW_WOOL,LIGHT_BLUE_WOOL};
 static final String[] WANTS={"Golden Watering Can","Honey Jar","Lucky Seed Pouch","Sun Hat","Giant Carrot","Sunflower","Garden Gnome","Grinning Pumpkin",
    "Glow Mushroom","Spore Lantern","Fairy Ring Stone","Truffle","Spellbook","Tiny Cauldron","Fizzy Potion","Snow Globe","Fishing Rod","Frozen Pearl",
    "Mitten","Golden Fish","Ice Skate","Pufferfish Pal","Compass Rose","Ancient Coin","Map Fragment","Spyglass","Treasure Chest","Ship in a Bottle",
    "Pocket Clock","Tea Cup","Silk Fan","Blossom Bell","Teapot","Strawberry Cake","Frog Crown","Moon Lily","Wizard Spectacles","Firefly Jar","Snail Shell","Crystal Ball"};
 static final Material[] WANT_ICONS={GOLDEN_HOE,HONEY_BOTTLE,BUNDLE,LEATHER_HELMET,GOLDEN_CARROT,SUNFLOWER,ARMOR_STAND,CARVED_PUMPKIN,
    GLOW_BERRIES,LANTERN,AMETHYST_SHARD,BROWN_MUSHROOM,ENCHANTED_BOOK,BREWING_STAND,EXPERIENCE_BOTTLE,SNOWBALL,FISHING_ROD,HEART_OF_THE_SEA,
    WHITE_WOOL,TROPICAL_FISH,IRON_BOOTS,PUFFERFISH,COMPASS,GOLD_NUGGET,MAP,SPYGLASS,CHEST,GLASS_BOTTLE,
    CLOCK,FLOWER_POT,FEATHER,BELL,DECORATED_POT,CAKE,GOLDEN_HELMET,LILY_PAD,ENDER_EYE,GLOWSTONE_DUST,NAUTILUS_SHELL,ENDER_PEARL};
 static final String[] JUNK={"Just a beetle 🐞","A soggy sock","Nothing but leaves","A sleepy snail","Acorn shells","A very confused worm","An old button"};
 static final String[] ARROWS={"⬆","⬈","➡","⬊","⬇","⬋","⬅","⬉"};

 static final class Fighter {
    final LivingEntity body;final int home;
    int hp=MAXHP,lives=LIVES,armor,want=-1,bush=-1,searchAt,hitAt,items,kills,invuln,poison,poisonFrom=-1,slow,speed,lastHitBy=-1,lastHitAt;
    boolean carrying,out;
    final List<Integer> bag=new ArrayList<>();final Set<Integer> asked=new HashSet<>();
    final ItemDisplay[] balloons=new ItemDisplay[LIVES];
    BossBar bar;ItemDisplay prize,ask,hint;
    Fighter(LivingEntity body,int home){this.body=body;this.home=home;}
 }
 final Map<LivingEntity,Fighter> fighters=new LinkedHashMap<>();
 final List<Fighter> order=new ArrayList<>();
 LivingEntity keeper;TextDisplay speech;
 LivingEntity winner;int finishAt;
 int phase;            // 0 quest, 1 farewell, 2 fight
 int phaseAt;
 final int[] maps=new int[2];
 ItemDisplay treasure;Location treasureLoc;
 final Random rng=new Random();
 static final boolean[] synced=new boolean[8];
 // ---- the island crumbles from the edges five minutes into the round
 static final int COLLAPSE_AT=20*300,RING=40,FINAL_R=9;
 int radius=48;
 static final List<int[]> COLUMNS=new ArrayList<>();      // x, z, distance*10, top
 static{
    for(int x=-BrawlArena.R;x<=BrawlArena.R;x++)for(int z=-BrawlArena.R;z<=BrawlArena.R;z++){
        int top=-999;for(int y=BrawlArena.YMAX;y>=BrawlArena.YMIN;y--)if(!BrawlArena.get(x,y,z).equals("minecraft:air")){top=y;break;}
        if(top>-999)COLUMNS.add(new int[]{x,z,(int)Math.round(Math.hypot(x,z)*10),top});
    }
 }
 void collapseTick(){
    int age=h.t-(m.begin+COLLAPSE_AT);if(age<0)return;
    if(age==0)for(Player p:m.team){p.sendTitle("§c☄ The island is crumbling!","§fStay near the middle!",3,50,10);p.playSound(p.getLocation(),Sound.ENTITY_WITHER_SPAWN,.4f,1.5f);}
    int target=Math.max(FINAL_R,48-age/RING);
    if(age%RING==RING/2)for(int[] c:COLUMNS)if(c[2]>=(target-1)*10&&c[2]<target*10&&rng.nextInt(3)==0)
        h.w.spawnParticle(Particle.BLOCK,at(c[0],c[3]+1,c[1]),4,.4,.1,.4,0,h.w.getBlockAt(m.cx+c[0],100+c[3],c[1]).getBlockData());
    if(target<radius){
        radius=target;int falling=0;
        for(int[] c:COLUMNS){
            if(c[2]<radius*10)continue;
            var top=h.w.getBlockAt(m.cx+c[0],100+c[3],c[1]);if(top.getType().isAir())continue;
            if(falling<8&&rng.nextInt(5)==0){
                FallingBlock fb=h.w.spawnFallingBlock(top.getLocation().add(.5,0,.5),top.getBlockData());
                fb.setDropItem(false);fb.setHurtEntities(false);fb.setCancelDrop(true);fb.setPersistent(false);falling++;
            }
            for(int y=BrawlArena.YMIN;y<=BrawlArena.YMAX;y++)h.w.getBlockAt(m.cx+c[0],100+y,c[1]).setType(AIR,false);
        }
        for(Player p:m.team)p.playSound(p.getLocation(),Sound.BLOCK_GRAVEL_BREAK,.7f,.6f);
    }
 }
 Brawl(Arcade.Match match,Hop plugin){m=match;h=plugin;}

 Location at(double x,double y,double z){return new Location(h.w,m.cx+x+.5,100+y,z+.5);}
 Location center(){return at(0,0,0);}
 Location camp(int i,double back){
    int[] c=BrawlArena.CAMPS[i];double a=BrawlArena.tip(i);
    Location l=at(c[0]-Math.cos(a)*back,0,c[1]-Math.sin(a)*back);
    l.setYaw((float)Math.toDegrees(Math.atan2(Math.cos(a),-Math.sin(a)))+180);return l;
 }
 boolean fighting(){return phase==2;}

 // -------------------------------------------------------------- setup
 void restore(){
    int slot=Math.floorDiv(BrawlArena.BASE-m.cx+BrawlArena.STRIDE/2,BrawlArena.STRIDE);
    if(slot>=0&&slot<8&&!synced[slot]){
        synced[slot]=true;BlockData[] pal=BrawlArena.palette();int R=BrawlArena.R;
        for(int x=-R;x<=R;x++)for(int z=-R;z<=R;z++)for(int y=BrawlArena.YMIN;y<=BrawlArena.YMAX+4;y++){
            int k=y>BrawlArena.YMAX?0:Byte.toUnsignedInt(BrawlArena.VOL[((y-BrawlArena.YMIN)*BrawlArena.W+z+R)*BrawlArena.W+x+R]);
            var b=h.w.getBlockAt(m.cx+x,100+y,z);
            if(!b.getBlockData().equals(pal[k]))b.setBlockData(pal[k],false);
        }
    }
    // a soft cloud for animals who lost all their balloons
    for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
        double r=Math.hypot(x,z);
        if(r<5.2)h.w.getBlockAt(m.cx+x,100+CLOUD-1,z).setType(r<3.5?WHITE_WOOL:WHITE_CONCRETE_POWDER,false);
        if(r>=4.6&&r<5.6)h.w.getBlockAt(m.cx+x,100+CLOUD,z).setType(BARRIER,false);
    }
 }
 void start(){
    restore();
    int n=0;
    for(Player p:m.team){Fighter f=new Fighter(p,n++%6);fighters.put(p,f);order.add(f);}
    for(LivingEntity a:m.helpers){Fighter f=new Fighter(a,n++%6);fighters.put(a,f);order.add(f);}
    phaseAt=m.begin;maps[0]=m.begin+QUEST*40/100;maps[1]=m.begin+QUEST*75/100;
    Location c=center();c.setYaw(180);
    keeper=h.bots.spawn(c,"§e§l✦ Twinkle the Star Keeper","FROG",2,Hop.look("Witch hat","Starweaver robes","Phoenix wings"),2.6f);m.parts.add(keeper);
    speech=h.w.spawn(at(0,5.2,0),TextDisplay.class,e->{e.setPersistent(false);e.setBillboard(Display.Billboard.CENTER);e.setBrightness(new Display.Brightness(15,15));
        e.setBackgroundColor(Color.fromARGB(220,25,18,45));e.setShadowed(true);e.setAlignment(TextDisplay.TextAlignment.CENTER);});
    var st=speech.getTransformation();st.getScale().set(1.3f);speech.setTransformation(st);
    speech.setText("§e§lTwinkle\n§fFind the item floating above me,\n§fbring it back for a surprise! ✦");m.parts.add(speech);
    for(Fighter f:order){
        quest(f);balloons(f);
        if(f.body instanceof Player p){
            p.setPlayerTime(6000,false);p.setHealth(Math.min(p.getMaxHealth(),MAXHP));items(p);
            p.sendTitle("§d§lStarfall Showdown","§fWatch the steps on your screen!",4,50,10);
            p.sendMessage("§8§m                                        ");
            p.sendMessage("§d§l  ✦ STARFALL • HOW TO PLAY ✦");
            p.sendMessage("§e  ① §fLook above §eTwinkle§f (the big frog in the middle): that's the item you need.");
            p.sendMessage("§e  ② §aLeft-click bushes§f to search. The right side of your screen says §c§lHOT§f / §6warm§f / §ecool§f / §bcold§f.");
            p.sendMessage("§e  ③ §fBring the item back to Twinkle for a §6random prize§f (weapon, armor, potion…).");
            p.sendMessage("§e  ④ §fSee a §6firework§f? A treasure chest is buried right there!");
            p.sendMessage("§c  ⑤ §fWhen time's up: §c§lFIGHT§f! Everyone has §c3 balloons§f. Last one with balloons wins.");
            p.sendMessage("§7     Q drops an item • E lets you rearrange your hotbar");
            p.sendMessage("§8§m                                        ");
        }
    }
 }
 void quest(Fighter f){
    f.carrying=false;
    if(f.body instanceof Player p){
        // what Twinkle wants floats over Twinkle's head, and a tiny copy peeks out of the right bush (only you see them)
        if(f.ask!=null)f.ask.remove();if(f.hint!=null)f.hint.remove();
        f.ask=h.w.spawn(at(0,6.6,0),ItemDisplay.class,e->{e.setPersistent(false);e.setVisibleByDefault(false);e.setBillboard(Display.Billboard.VERTICAL);e.setBrightness(new Display.Brightness(15,15));});
        var tr=f.ask.getTransformation();tr.getScale().set(1.6f);f.ask.setTransformation(tr);p.showEntity(h,f.ask);m.parts.add(f.ask);
        f.hint=h.w.spawn(at(0,0,0),ItemDisplay.class,e->{e.setPersistent(false);e.setVisibleByDefault(false);e.setBillboard(Display.Billboard.VERTICAL);e.setBrightness(new Display.Brightness(15,15));});
        var ht=f.hint.getTransformation();ht.getScale().set(.32f);f.hint.setTransformation(ht);p.showEntity(h,f.hint);m.parts.add(f.hint);
    }
    List<Integer> fresh=new ArrayList<>();for(int k=0;k<WANTS.length;k++)if(!f.asked.contains(k))fresh.add(k);
    if(fresh.isEmpty()){f.asked.clear();for(int k=0;k<WANTS.length;k++)fresh.add(k);}
    f.want=fresh.get(rng.nextInt(fresh.size()));f.asked.add(f.want);
    hide(f);
    if(f.ask!=null)f.ask.setItemStack(new ItemStack(WANT_ICONS[f.want]));
    placeHint(f);
 }
 void placeHint(Fighter f){
    if(f.hint==null)return;
    int[] b=BrawlArena.BUSHES.get(f.bush);
    f.hint.setItemStack(f.carrying?new ItemStack(AIR):new ItemStack(WANT_ICONS[f.want]));
    double dx=-b[1],dz=-b[2],len=Math.max(.01,Math.hypot(dx,dz));
    f.hint.teleport(at(b[1]+dx/len*2.6,b[4]+.25,b[2]+dz/len*2.6));
 }
 void hide(Fighter f){
    Set<Integer> used=new HashSet<>();for(Fighter o:order)if(o!=f)used.add(o.bush);
    int n=BrawlArena.BUSHES.size(),pick;
    for(int tries=0;;tries++){
        pick=rng.nextInt(n);
        if(tries>200)break;
        if(used.contains(pick)||pick==f.bush)continue;
        if(BrawlArena.sky(pick)&&(!(f.body instanceof Player)||rng.nextInt(3)!=0))continue;
        break;
    }
    f.bush=pick;
 }
 boolean alive(Player p){Fighter f=fighters.get(p);return f!=null&&!f.out;}
 boolean active(Fighter f){return f!=null&&!f.out&&h.t>=m.begin&&finishAt==0&&phase!=1;}
 String name(LivingEntity e){return e instanceof Player p?p.getName():e.getCustomName();}
 ItemStack lootItem(Player p,int id){
    Loot l=LOOT[id];
    String line=switch(l.kind()){
        case 0->"§c⚔ "+l.value()+" damage • "+(l.cd()>=20?"slow, heavy swings":"quick swings");
        case 2->"§a❤ Right-click to heal "+l.value();
        case 3->"§2☠ Right-click to throw • poisons who it hits";
        case 4->"§b» Right-click • super speed for 10s";
        case 6->"§7Right-click to throw • slows who it hits";
        default->"§eRight-click • quack!";
    };
    ItemStack it=h.item(p,l.mat(),"§f"+l.name()+" §7• "+effect(l),null,line,"§7Press Q to drop it • rearrange in your inventory (E)");
    {var meta=it.getItemMeta();meta.getPersistentDataContainer().set(LOOT_KEY,org.bukkit.persistence.PersistentDataType.INTEGER,id);it.setItemMeta(meta);}
    if(it.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta pm){
        pm.setColor(switch(l.kind()){case 2->Color.fromRGB(255,60,90);case 3->Color.fromRGB(60,160,40);case 4->Color.fromRGB(120,220,255);default->Color.GRAY;});
        it.setItemMeta(pm);
    }
    return it;
 }
 static final NamespacedKey LOOT_KEY=new NamespacedKey("petcraft","loot");
 static int lootId(ItemStack it){
    if(it==null||!it.hasItemMeta())return -1;
    Integer v=it.getItemMeta().getPersistentDataContainer().get(LOOT_KEY,org.bukkit.persistence.PersistentDataType.INTEGER);
    return v==null?-1:v;
 }
 /** After you move things around in your inventory, the bag follows the new hotbar order. */
 void resync(Player p){
    Fighter f=fighters.get(p);if(f==null)return;
    var inv=p.getInventory();List<Integer> bag=new ArrayList<>();
    for(int s=2;s<2+BAG;s++){int id=lootId(inv.getItem(s));if(id>=0)bag.add(id);}
    for(int s=0;s<inv.getSize();s++){if(s>=2&&s<2+BAG)continue;int id=lootId(inv.getItem(s));if(id>=0){if(bag.size()<BAG)bag.add(id);inv.setItem(s,null);}}
    int cur=lootId(p.getItemOnCursor());if(cur>=0){if(bag.size()<BAG)bag.add(cur);p.setItemOnCursor(null);}
    f.bag.clear();f.bag.addAll(bag);items(p);
 }
 /** Anyone can grab a dropped prize. */
 boolean pickup(Player p,Item it){
    Fighter f=fighters.get(p);int id=lootId(it.getItemStack());
    if(f==null||id<0||f.out)return false;
    if(f.bag.size()>=BAG){if(h.t%20==0)h.toast(p,"§7Your bag is full • press Q to drop something");return true;}
    f.bag.add(id);it.remove();items(p);
    p.playSound(p.getLocation(),Sound.ENTITY_ITEM_PICKUP,1,1.2f);h.toast(p,"§aPicked up "+LOOT[id].name()+" §7("+effect(LOOT[id])+"§7)");
    return true;
 }
 void items(Player p){
    Fighter f=fighters.get(p);if(f==null)return;
    var inv=p.getInventory();
    inv.setItem(1,null);
    for(int s=0;s<BAG;s++)inv.setItem(2+s,s<f.bag.size()?lootItem(p,f.bag.get(s)):null);
    inv.setItem(7,f.armor==0?h.item(p,GRAY_DYE,"§7No armor",null,"§fTwinkle might give you some"):h.item(p,LOOT[11+f.armor].mat(),"§b🛡 "+ARMOR_NAMES[f.armor]+" Armor",null,"§fBlocks "+(int)(GUARD[f.armor]*100)+"% of every hit"));
 }

 // -------------------------------------------------------------- balloons and health
 void balloons(Fighter f){
    for(int i=0;i<LIVES;i++){
        if(f.balloons[i]!=null)f.balloons[i].remove();f.balloons[i]=null;
        if(i>=f.lives)continue;final ItemStack look=model(BALLOON_WOOL[i],"balloon_"+new String[]{"red","yellow","blue"}[i]);
        ItemDisplay d=h.w.spawn(f.body.getLocation().add(0,2.2,0),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(look);e.setTeleportDuration(1);e.setBrightness(new Display.Brightness(15,15));e.setDisplayWidth(2);e.setDisplayHeight(3);});
        var tr=d.getTransformation();tr.getScale().set(.55f);d.setTransformation(tr);f.balloons[i]=d;m.parts.add(d);
    }
 }
 static ItemStack model(Material m,String key){ItemStack it=new ItemStack(m);var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft",key));it.setItemMeta(meta);return it;}
 void balloonTick(Fighter f){
    Location l=f.body.getLocation();
    for(int i=0;i<LIVES;i++){ItemDisplay d=f.balloons[i];if(d==null)continue;
        double a=i*2.1+h.t*.03,back=Math.toRadians(l.getYaw());
        d.teleport(l.clone().add(Math.sin(back)*.5+Math.cos(a)*.45,(f.body instanceof Player?2.7:2.3)+.12*Math.sin(h.t*.1+i),-Math.cos(back)*.5+Math.sin(a)*.45));}
 }
 void hurt(Fighter t,Fighter from,double dmg,String how){
    if(t.out||!fighting()||h.t<t.invuln)return;
    dmg*=1-GUARD[t.armor];
    t.hp-=Math.max(1,(int)Math.round(dmg));
    if(from!=null){t.lastHitBy=order.indexOf(from);t.lastHitAt=h.t;}
    Location l=t.body.getLocation();
    h.w.spawnParticle(Particle.DAMAGE_INDICATOR,l.clone().add(0,.8,0),4,.2,.2,.2,.05);
    h.w.playSound(l,t.body instanceof Player?Sound.ENTITY_PLAYER_HURT:Sound.ENTITY_GENERIC_HURT,.8f,1.3f);
    t.body.playHurtAnimation(from==null?0:from.body.getLocation().getYaw());
    if(from!=null){Vector away=l.toVector().subtract(from.body.getLocation().toVector()).setY(0);if(away.lengthSquared()>.01&&t.body instanceof Player tp)tp.setVelocity(away.normalize().multiply(.18).setY(.12));}
    if(t.hp<=0)pop(t);
 }
 void pop(Fighter t){
    Fighter by=t.lastHitBy>=0&&t.lastHitBy<order.size()&&h.t-t.lastHitAt<200?order.get(t.lastHitBy):null;
    t.lives--;
    Location l=t.body.getLocation();
    h.w.spawnParticle(Particle.DUST,l.clone().add(0,2,0),40,.4,.4,.4,0,new Particle.DustOptions(BALLOONS[Math.max(0,Math.min(2,t.lives))],2f));
    h.w.playSound(l,Sound.ENTITY_FIREWORK_ROCKET_BLAST,1,1.6f);
    if(by!=null&&by!=t){by.kills++;if(by.body instanceof Player bp)bp.sendTitle("","§6💥 Popped "+name(t.body)+"'s balloon!",0,30,6);}
    for(Player p:m.team)if(p!=t.body)h.toast(p,"§d"+name(t.body)+" §flost a balloon"+(by!=null&&by!=t?" §7(by §f"+name(by.body)+"§7)":"")+" • §f"+t.lives+" left");
    if(t.carrying){t.carrying=false;if(t.prize!=null){t.prize.remove();t.prize=null;}}
    t.poison=0;t.slow=0;t.speed=0;t.hp=MAXHP;
    balloons(t);
    if(t.lives<=0){
        t.out=true;
        if(t.body instanceof Player p){
            h.travel(p,at(0,CLOUD,0));m.frozen.add(p);
            p.sendTitle("§cOut of balloons!","§fWatch the rest from the cloud",2,50,8);if(t.bar!=null)t.bar.removeAll();
        }else t.body.teleport(at(0,CLOUD,0));
        return;
    }
    t.invuln=h.t+60;
    if(t.body instanceof Player p){h.travel(p,respawn(t));p.setVelocity(new Vector());p.sendTitle("§c💥 Pop!","§f"+t.lives+" balloon"+(t.lives==1?"":"s")+" left • you kept your stuff",2,40,8);items(p);}
    else t.body.teleport(respawn(t));
 }
 /** Back at your camp, or somewhere on what's left of the island once it has crumbled. */
 Location respawn(Fighter t){
    if(radius>=40)return camp(t.home,4.5);
    // pick a real, still-standing solid column well inside the remaining island (never water or a gap)
    List<int[]> safe=new ArrayList<>();
    for(int[] c:COLUMNS){
        if(c[2]>=Math.max(3,radius-3)*10)continue;
        var top=h.w.getBlockAt(m.cx+c[0],100+c[3],c[1]);
        if(!top.getType().isSolid()||!top.getRelative(0,1,0).isPassable()||!top.getRelative(0,2,0).isPassable())continue;
        safe.add(c);
    }
    if(safe.isEmpty())return at(0,BrawlArena.ground(0,0)+1,0);
    int[] c=safe.get(rng.nextInt(safe.size()));
    return at(c[0],c[3]+1,c[1]);
 }

 // -------------------------------------------------------------- input
 /** Left click: inspect a bush with the Sniffing Paw during the quest, swing your weapon in the fight. */
 void melee(Player p){
    Fighter f=fighters.get(p);if(!active(f))return;
    int slot=p.getInventory().getHeldItemSlot();
    if(!fighting()){
        // bonk an animal in front of you (no damage), otherwise search the bush you're looking at
        Location o=p.getLocation();Vector dir=o.getDirection().setY(0).normalize();
        Fighter near=order.stream().filter(a->a!=f&&!a.out&&a.body.getLocation().distanceSquared(o)<=7
            &&dir.dot(a.body.getLocation().toVector().subtract(o.toVector()).setY(0).normalize())>.5).findFirst().orElse(null);
        if(near!=null&&h.t>=f.hitAt){f.hitAt=h.t+10;Vector push=near.body.getLocation().toVector().subtract(o.toVector()).setY(0).normalize().multiply(.6).setY(.3);
            if(near.body instanceof Player np)np.setVelocity(push);else near.body.teleport(near.body.getLocation().add(push.clone().setY(0).multiply(2)));
            near.lastHitBy=order.indexOf(f);near.lastHitAt=h.t;h.w.playSound(near.body.getLocation(),Sound.ENTITY_SLIME_JUMP_SMALL,.8f,1.4f);return;}
        search(f,p.getTargetBlockExact(6));return;
    }
    int w=slot>=2&&slot<2+BAG&&slot-2<f.bag.size()?f.bag.get(slot-2):-1;
    Loot weapon=w>=0&&LOOT[w].kind()==0?LOOT[w]:null;
    int cd=weapon==null?10:weapon.cd();
    if(h.t<f.hitAt)return;
    f.hitAt=h.t+cd;
    Location o=p.getLocation();Vector dir=o.getDirection().setY(0).normalize();
    Fighter t=order.stream().filter(a->a!=f&&!a.out&&a.body.getLocation().distanceSquared(o)<=11
        &&dir.dot(a.body.getLocation().toVector().subtract(o.toVector()).setY(0).normalize())>.3)
        .min(Comparator.comparingDouble(a->a.body.getLocation().distanceSquared(o))).orElse(null);
    h.w.playSound(o,weapon!=null&&weapon.cd()>=20?Sound.ENTITY_PLAYER_ATTACK_STRONG:Sound.ENTITY_PLAYER_ATTACK_SWEEP,.7f,1.3f);
    if(t!=null&&clear(p.getEyeLocation(),t.body.getLocation().add(0,.6,0)))hurt(t,f,weapon==null?1:weapon.value(),weapon==null?"paw":weapon.name());
 }
 boolean clear(Location a,Location b){
    Vector d=b.toVector().subtract(a.toVector());return d.lengthSquared()<.01||h.w.rayTraceBlocks(a,d.clone().normalize(),d.length(),FluidCollisionMode.NEVER,true)==null;
 }
 /** Right click on a bag slot: drink, eat, throw or squeak. */
 void use(Player p,int slot){
    Fighter f=fighters.get(p);if(!active(f))return;
    if(slot<2||slot>=2+BAG||slot-2>=f.bag.size())return;
    int id=f.bag.get(slot-2);Loot l=LOOT[id];
    switch(l.kind()){
        case 0->h.toast(p,"§7Left-click to swing your "+l.name());
        case 2->{if(!fighting()&&f.hp>=MAXHP){h.toast(p,"§7You're already full of health • save it for the fight");return;}
            f.hp=Math.min(MAXHP,f.hp+l.value());consume(f,slot);h.w.playSound(p.getLocation(),id==20?Sound.ENTITY_GENERIC_EAT:Sound.ENTITY_GENERIC_DRINK,1,1.2f);
            p.spawnParticle(Particle.HEART,p.getLocation().add(0,1.2,0),5,.3,.3,.3,0);}
        case 4->{f.speed=h.t+l.value();p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,l.value(),2,false,false,true));consume(f,slot);h.w.playSound(p.getLocation(),Sound.ENTITY_GENERIC_DRINK,1,1.4f);}
        case 3,6->{if(!fighting()){h.toast(p,"§7Save it for the fight!");return;}throwSplash(f,p.getEyeLocation(),p.getEyeLocation().getDirection(),l);consume(f,slot);}
        default->{h.w.playSound(p.getLocation(),Sound.ENTITY_CHICKEN_HURT,1,2f);p.spawnParticle(Particle.NOTE,p.getLocation().add(0,1.4,0),1,0,0,0,1);h.toast(p,"§eQuack! §7(it does absolutely nothing)");}
    }
 }
 /** Q drops the item in your paw (you can toss junk like the rubber duck). */
 void drop(Player p,int slot){
    Fighter f=fighters.get(p);if(f==null||slot<2||slot-2>=f.bag.size())return;
    int id=f.bag.get(slot-2);Loot l=LOOT[id];
    Item it=h.w.dropItem(p.getEyeLocation(),lootItem(p,id));it.setPickupDelay(30);it.setVelocity(p.getLocation().getDirection().multiply(.35));
    it.setCustomName("§f"+l.name()+" §7• "+effect(l));it.setCustomNameVisible(true);it.setUnlimitedLifetime(true);m.parts.add(it);
    f.bag.remove(slot-2);items(p);h.toast(p,"§7Dropped "+l.name()+" • anyone can pick it up");
 }
 void consume(Fighter f,int slot){f.bag.remove(slot-2);if(f.body instanceof Player p)items(p);}
 void throwSplash(Fighter f,Location start,Vector dir,Loot l){
    Vector d=dir.clone().normalize();Location hit=start.clone();
    for(double s=.6;s<=12;s+=.4){
        Location q=start.clone().add(d.clone().multiply(s));
        if(!q.getBlock().isPassable()){hit=q;break;}
        hit=q;h.w.spawnParticle(Particle.DUST,q,1,0,0,0,0,new Particle.DustOptions(l.kind()==3?Color.fromRGB(60,160,40):Color.fromRGB(120,120,160),1.1f));
        final Location qq=q;
        if(order.stream().anyMatch(a->a!=f&&!a.out&&a.body.getLocation().add(0,.5,0).distanceSquared(qq)<1.4))break;
    }
    h.w.playSound(hit,Sound.ENTITY_SPLASH_POTION_BREAK,1,1);
    h.w.spawnParticle(Particle.ENTITY_EFFECT,hit,30,1,.5,1,1,l.kind()==3?Color.fromRGB(60,160,40):Color.fromRGB(120,120,160));
    for(Fighter t:order){
        if(t==f||t.out||t.body.getLocation().distanceSquared(hit)>2.6*2.6)continue;
        if(l.kind()==3){t.poison=h.t+l.value()*20;t.poisonFrom=order.indexOf(f);}
        else{t.slow=h.t+l.value();if(t.body instanceof Player tp)tp.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,l.value(),2,false,false,true));}
    }
 }

 // -------------------------------------------------------------- searching and delivering
 boolean loot(Player p,org.bukkit.block.Block b){return false;}
 void search(Fighter f,org.bukkit.block.Block b){
    if(h.t<f.searchAt){if(f.body instanceof Player p)h.toast(p,"§7Sniffing… wait a moment");return;}
    f.searchAt=h.t+SEARCH_CD;
    if(f.carrying){if(f.body instanceof Player p)h.toast(p,"§aYou already have it • bring it to Twinkle in the middle!");return;}
    int k=-1;
    if(b!=null&&b.getType().name().contains("LEAVES")){
        // the leaf you clicked belongs to the nearest bush; your own bush wins if you're right next to it
        double best=99;
        for(int i=0;i<BrawlArena.BUSHES.size();i++){int[] q=BrawlArena.BUSHES.get(i);
            if(b.getY()-100>q[3]+1||b.getY()-100<q[4]-1)continue;
            double d=Math.hypot(q[1]-(b.getX()-m.cx),q[2]-b.getZ());if(d<best&&d<=3.6){best=d;k=i;}}
        int[] own=BrawlArena.BUSHES.get(f.bush);
        if(Math.hypot(own[1]-(b.getX()-m.cx),own[2]-b.getZ())<=3.6&&Math.abs(b.getY()-100-own[4])<=3)k=f.bush;
    }
    if(k<0){if(f.body instanceof Player p)h.toast(p,"§7Aim at a bush and left-click to search it");return;}
    Location l=bushLoc(k);
    BlockData bd=l.getBlock().getType().isAir()?OAK_LEAVES.createBlockData():l.getBlock().getBlockData();
    h.w.spawnParticle(Particle.BLOCK,l,20,.8,.5,.8,0,bd);
    h.w.playSound(l,Sound.BLOCK_AZALEA_LEAVES_HIT,1,.9f+rng.nextFloat()*.3f);
    if(k==f.bush)found(f);
    else if(f.body instanceof Player p)h.toast(p,"§7"+JUNK[rng.nextInt(JUNK.length)]+" • watch hot / cold");
 }
 Location bushLoc(int k){int[] b=BrawlArena.BUSHES.get(k);return at(b[1],b[3]-1,b[2]);}
 void found(Fighter f){
    f.carrying=true;placeHint(f);
    if(f.body instanceof Player p){
        p.sendTitle("§d✦ Found the "+WANTS[f.want]+"!","§fCarry it to Twinkle in the middle",2,50,8);
        p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.8f,1.6f);
    }
    h.w.spawnParticle(Particle.TOTEM_OF_UNDYING,f.body.getLocation().add(0,1,0),30,.6,.6,.6,.25);
    if(f.prize!=null)f.prize.remove();
    boolean big=f.body instanceof Player;
    f.prize=h.w.spawn(f.body.getLocation().add(0,big?2.9:2.2,0),ItemDisplay.class,e->{e.setPersistent(false);});
    f.prize.setItemStack(new ItemStack(WANT_ICONS[f.want]));f.prize.setBillboard(Display.Billboard.VERTICAL);f.prize.setTeleportDuration(2);
    f.prize.setBrightness(new Display.Brightness(15,15));
    var tr=f.prize.getTransformation();tr.getScale().set(big?1.5f:1.1f);f.prize.setTransformation(tr);m.parts.add(f.prize);
 }
 void deliverTick(Fighter f){
    if(!f.carrying)return;
    if(f.prize!=null){
        Location l=f.body.getLocation().add(0,(f.body instanceof Player?2.9:2.2)+Math.sin(h.t*.35)*.12,0);
        l.setYaw((float)(Math.sin(h.t*.2)*14));f.prize.teleport(l);
    }
    if(phase!=0||f.body.getLocation().distanceSquared(center())>16)return;
    f.carrying=false;if(f.prize!=null){f.prize.remove();f.prize=null;}
    f.items++;
    int id=rng.nextInt(LOOT.length);
    String got=give(f,id);
    h.w.spawnParticle(Particle.FIREWORK,center().add(0,3,0),40,.8,.8,.8,.15);
    h.w.playSound(center(),Sound.ENTITY_FROG_AMBIENT,1.2f,1.4f);
    if(f.body instanceof Player p){
        p.sendTitle("§6✦ Twinkle's prize!","§f"+got,3,55,10);
        p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.7f,1.3f);
    }
    for(Player p:m.team)if(p!=f.body)h.toast(p,"§d"+name(f.body)+" §fgot a prize from Twinkle");
    quest(f);
 }
 /** Put a prize in the bag (armor is worn straight away). */
 String give(Fighter f,int id){
    Loot l=LOOT[id];
    if(l.kind()==1){
        if(l.value()>f.armor){f.armor=l.value();if(f.body instanceof Player p)items(p);return l.name()+"! Blocks "+(int)(GUARD[f.armor]*100)+"% of hits";}
        return l.name()+"… but you already wear better armor";
    }
    if(f.bag.size()>=BAG)return l.name()+"… but your pouch is full";
    f.bag.add(id);if(f.body instanceof Player p)items(p);
    return l.kind()==5?"A Rubber Duck! Good luck with that 🦆":l.name()+"!";
 }

 // -------------------------------------------------------------- treasure fireworks
 /** A chest is buried at a spot about the same distance from every animal, and a firework shoots up from it. */
 void drawMap(){
    if(treasure!=null)treasure.remove();unbury();
    List<Location> where=order.stream().filter(f->!f.out).map(f->f.body.getLocation()).toList();
    double best=1e9;int bx=0,bz=0;
    for(int tries=0;tries<400;tries++){
        double a=rng.nextDouble()*Math.PI*2,r=10+rng.nextDouble()*32;
        int x=(int)Math.round(Math.cos(a)*r),z=(int)Math.round(Math.sin(a)*r);
        if(Math.hypot(x,z)>BrawlArena.edge(Math.atan2(z,x))-3)continue;
        double lo=1e9,hi=0;
        for(Location l:where){double d=Math.hypot(l.getX()-m.cx-.5-x,l.getZ()-.5-z);lo=Math.min(lo,d);hi=Math.max(hi,d);}
        if(lo<10)continue;
        if(hi-lo<best){best=hi-lo;bx=x;bz=z;}
    }
    treasureLoc=at(bx,BrawlArena.ground(bx,bz),bz);
    // the chest is buried flush with the ground: one block of turf swapped for a chest lid
    buried=treasureLoc.clone().subtract(0,1,0).getBlock();buriedWas=buried.getBlockData();
    buried.setBlockData(Bukkit.createBlockData("minecraft:chest[facing=north]"),false);
    treasure=h.w.spawn(treasureLoc.clone().add(0,-.4,0),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(AIR));});
    m.parts.add(treasure);fireAt=h.t;
    firework();
    for(Fighter f:order)if(f.body instanceof Player p&&!f.out){
        p.sendTitle("§6🎆 The hidden treasure firework went off!","§fRun to where it shot up • a chest is buried there",4,70,10);
        p.playSound(p.getLocation(),Sound.ENTITY_FIREWORK_ROCKET_LAUNCH,1,1);
    }
 }
 int fireAt;
 void firework(){
    if(treasureLoc==null)return;
    Firework fw=h.w.spawn(treasureLoc.clone().add(0,.5,0),Firework.class,e->{
        var meta=e.getFireworkMeta();meta.setPower(2);
        meta.addEffect(FireworkEffect.builder().with(FireworkEffect.Type.BALL_LARGE).withColor(Color.ORANGE,Color.YELLOW).withFade(Color.RED).withTrail().withFlicker().build());
        e.setFireworkMeta(meta);e.setPersistent(false);});
    fw.setShotAtAngle(false);
    h.w.spawnParticle(Particle.FIREWORK,treasureLoc.clone().add(0,.5,0),20,.2,.2,.2,.05);
 }
 org.bukkit.block.Block buried;BlockData buriedWas;
 static java.awt.Color islandColor(int x,int z){
    if(Math.abs(x)>BrawlArena.R||Math.abs(z)>BrawlArena.R)return new java.awt.Color(150,200,240);
    String top="minecraft:air";
    for(int y=BrawlArena.YMAX;y>=BrawlArena.YMIN;y--){String b=BrawlArena.get(x,y,z);if(!b.equals("minecraft:air")){top=b;break;}}
    if(top.equals("minecraft:air"))return new java.awt.Color(150,200,240);
    if(top.contains("leaves"))return new java.awt.Color(60,130,60);
    if(top.contains("water")||top.contains("ice"))return new java.awt.Color(70,120,220);
    if(top.contains("sand"))return new java.awt.Color(220,200,140);
    if(top.contains("snow")||top.contains("calcite")||top.contains("white"))return new java.awt.Color(235,240,245);
    if(top.contains("mycelium")||top.contains("mushroom"))return new java.awt.Color(150,110,140);
    if(top.contains("cherry")||top.contains("pink"))return new java.awt.Color(230,160,190);
    if(top.contains("path")||top.contains("planks")||top.contains("log")||top.contains("brick"))return new java.awt.Color(150,110,70);
    if(top.contains("grass")||top.contains("moss")||top.contains("fern"))return new java.awt.Color(110,170,80);
    return new java.awt.Color(140,140,140);
 }
 void unbury(){if(buried!=null&&buriedWas!=null){buried.setBlockData(buriedWas,false);buried=null;}}
 void treasureTick(){
    if(treasure==null)return;
    if(h.t-fireAt>=160){fireAt=h.t;firework();for(Player p:m.team)h.toast(p,"§6🎆 Another treasure firework! The chest is still buried there");}
    if(h.t%20==0)for(Player p:m.team)if(p.getLocation().distanceSquared(treasureLoc)<16)p.spawnParticle(Particle.WAX_ON,treasureLoc.clone().add(0,.2,0),2,.2,.05,.2,0);
    for(Fighter f:order){
        if(f.out||f.body.getLocation().distanceSquared(treasureLoc)>2.2)continue;
        treasure.remove();treasure=null;unbury();
        String a=give(f,RARE[rng.nextInt(RARE.length)]),b=give(f,RARE[rng.nextInt(RARE.length)]);
        h.w.spawnParticle(Particle.FIREWORK,treasureLoc.clone().add(0,1,0),60,.8,.8,.8,.2);h.w.playSound(treasureLoc,Sound.BLOCK_CHEST_OPEN,1,1);
        if(f.body instanceof Player p)p.sendTitle("§6✦ Treasure!","§f"+a+" §7+ §f"+b,3,60,10);
        for(Player p:m.team)if(p!=f.body)h.toast(p,"§6"+name(f.body)+" §ffound the treasure chest!");
        for(Fighter o:order)if(o.body instanceof Player op)items(op);
        return;
    }
 }

 // -------------------------------------------------------------- phases
 void farewell(){
    phase=1;phaseAt=h.t;
    if(treasure!=null){treasure.remove();treasure=null;}unbury();
    for(Fighter f:order){if(f.ask!=null){f.ask.remove();f.ask=null;}if(f.hint!=null){f.hint.remove();f.hint=null;}if(f.body instanceof Player p)items(p);}
    for(Fighter f:order){
        if(f.carrying){f.carrying=false;if(f.prize!=null){f.prize.remove();f.prize=null;}}
        if(f.body instanceof Player p){p.sendTitle("§e⏰ Time's up!","§fTwinkle wishes you luck… get ready to fight!",4,60,10);p.playSound(p.getLocation(),Sound.BLOCK_BELL_USE,1,.8f);}
    }
    speech.setText("§e§lTwinkle\n§fGood luck, little friends! ✦");
 }
 void farewellTick(){
    int age=h.t-phaseAt;
    if(keeper!=null&&keeper.isValid()){
        Location l=keeper.getLocation();
        if(age>30){l.add(0,.18,0);l.setYaw(l.getYaw()+10);keeper.teleport(l);speech.teleport(l.clone().add(0,5.2,0));
            h.w.spawnParticle(Particle.END_ROD,l.clone().add(0,1,0),4,.5,.6,.5,.02);}
        if(age==FAREWELL-1){h.w.spawnParticle(Particle.CLOUD,l.clone().add(0,1,0),40,.6,.8,.6,.05);keeper.remove();speech.remove();}
    }
    int left=(FAREWELL-age+19)/20;
    if(age%20==0&&left>0)for(Player p:m.team)p.sendTitle("§c"+left,"§fFight!",0,18,2);
    if(age>=FAREWELL){
        phase=2;phaseAt=h.t;
        for(Fighter f:order){f.invuln=h.t+20;if(f.body instanceof Player p){p.sendTitle("§c§l⚔ FIGHT!","§fPop their balloons • last one floating wins",2,50,8);p.playSound(p.getLocation(),Sound.EVENT_RAID_HORN,.7f,1.2f);items(p);}}
    }
 }

 // -------------------------------------------------------------- bots
 void walk(LivingEntity a,Location dest,double speed){
    Location loc=a.getLocation();Vector dir=dest.toVector().subtract(loc.toVector()).setY(0);
    if(dir.lengthSquared()<.05)return;dir.normalize().multiply(speed);
    for(double th:new double[]{0,.6,-.6,1.2,-1.2,1.9,-1.9}){
        Vector step=dir.clone().rotateAroundY(th);Location n=loc.clone().add(step);
        if(!n.getBlock().isPassable()){n.add(0,1,0);if(!n.getBlock().isPassable()||!n.clone().add(0,1,0).getBlock().isPassable())continue;}
        else if(n.clone().subtract(0,.3,0).getBlock().isPassable()){
            Location down=n.clone().subtract(0,1,0);
            if(down.clone().subtract(0,.3,0).getBlock().isPassable())continue;
            n=down;
        }
        n.setY(Math.floor(n.getY()+.01));n.setDirection(step);a.teleport(n);return;
    }
 }
 void bot(Fighter f){
    LivingEntity a=f.body;Location l=a.getLocation();
    if(f.out)return;
    if(l.clone().subtract(0,.2,0).getBlock().isPassable()){
        Location down=l.clone().subtract(0,.4,0);if(down.getBlock().isPassable())a.teleport(down);else{l.setY(Math.floor(l.getY()));a.teleport(l);}return;
    }
    if(phase==1)return;
    double speed=f.slow>h.t?.1:f.speed>h.t?.32:.22;
    if(phase==2){
        if(f.hp<9){for(int s=0;s<f.bag.size();s++)if(LOOT[f.bag.get(s)].kind()==2){f.hp=Math.min(MAXHP,f.hp+LOOT[f.bag.get(s)].value());f.bag.remove(s);h.w.playSound(l,Sound.ENTITY_GENERIC_DRINK,1,1.2f);break;}}
        Fighter foe=order.stream().filter(b->b!=f&&!b.out).min(Comparator.comparingDouble(b->b.body.getLocation().distanceSquared(l))).orElse(null);
        if(foe==null)return;
        if(Math.hypot(l.getX()-m.cx-.5,l.getZ()-.5)>radius-4){walk(a,center(),speed*1.2);return;}
        double fd=foe.body.getLocation().distanceSquared(l);
        int best=-1;for(int id:f.bag)if(LOOT[id].kind()==0&&(best<0||LOOT[id].value()>LOOT[best].value()))best=id;
        if(fd<6.5&&h.t>=f.hitAt){f.hitAt=h.t+(best<0?14:LOOT[best].cd()+6);a.swingMainHand();hurt(foe,f,best<0?1:LOOT[best].value(),"");return;}
        for(int s=0;s<f.bag.size();s++){int id=f.bag.get(s);if((LOOT[id].kind()==3||LOOT[id].kind()==6)&&fd<64&&rng.nextInt(40)==0){
            throwSplash(f,l.clone().add(0,.6,0),foe.body.getLocation().toVector().subtract(l.toVector()),LOOT[id]);f.bag.remove(s);break;}}
        walk(a,foe.body.getLocation(),speed);
        return;
    }
    if(treasure!=null&&treasureLoc.distanceSquared(l)<30*30){walk(a,treasureLoc,speed);return;}
    if(f.carrying){walk(a,center(),speed);return;}
    int[] b=BrawlArena.BUSHES.get(f.bush);Location target=at(b[1],0,b[2]);
    if(l.distanceSquared(target)<12){
        if(h.t>=f.searchAt){f.searchAt=h.t+SEARCH_CD+20;h.w.spawnParticle(Particle.BLOCK,bushLoc(f.bush),12,.8,.5,.8,0,OAK_LEAVES.createBlockData());if(rng.nextInt(2)==0)found(f);}
        return;
    }
    walk(a,target,speed);
 }

 // -------------------------------------------------------------- HUD and tick
 String warmth(Player p,Location target){
    double d=Math.hypot(target.getX()-p.getLocation().getX(),target.getZ()-p.getLocation().getZ());
    return d<5?"§c§l🔥 HOT!":d<12?"§6§lwarm":d<24?"§e§lcool":"§b§l❄ cold";
 }
 String compass(Player p,Location target){
    Location l=p.getLocation();double dx=target.getX()-l.getX(),dz=target.getZ()-l.getZ();
    double want=Math.toDegrees(Math.atan2(-dx,dz)),diff=((want-l.getYaw())%360+540)%360-180;
    int i=Math.floorMod((int)Math.round(diff/45),8);
    double d=Math.hypot(dx,dz);
    String c=d<7?"§c§l":d<18?"§6§l":d<35?"§e§l":"§b§l";
    StringBuilder strip=new StringBuilder();
    for(int k=-6;k<=6;k++){double ang=k*15;strip.append(Math.abs(ang-diff)<7.5?c+"◆§r":k==0?"§f|":"§8·");}
    String warm=d<7?"§c§lHOT!":d<18?"§6warm":d<35?"§ecool":"§bcold";
    return c+ARROWS[i]+"  "+strip+"  "+c+ARROWS[i]+"§r "+warm;
 }
 void leave(Player p){
    p.resetPlayerTime();m.frozen.remove(p);p.setHealth(p.getMaxHealth());h.clearSidebar(p);
    Fighter f=fighters.remove(p);
    if(f!=null){order.remove(f);if(f.bar!=null)f.bar.removeAll();if(f.prize!=null)f.prize.remove();if(f.ask!=null)f.ask.remove();if(f.hint!=null)f.hint.remove();for(ItemDisplay d:f.balloons)if(d!=null)d.remove();}
 }
 void end(){
    unbury();
    // rebuild whatever crumbled, a few hundred columns per tick
    if(radius<48){
        final int cx=m.cx;final Iterator<int[]> it=COLUMNS.iterator();final BlockData[] pal=BrawlArena.palette();
        Bukkit.getScheduler().runTaskTimer(h,task->{
            for(int n=0;n<300&&it.hasNext();n++){
                int[] c=it.next();
                if(!h.w.getBlockAt(cx+c[0],100+c[3],c[1]).getType().isAir())continue;
                for(int y=BrawlArena.YMIN;y<=BrawlArena.YMAX;y++){
                    int k=Byte.toUnsignedInt(BrawlArena.VOL[((y-BrawlArena.YMIN)*BrawlArena.W+c[1]+BrawlArena.R)*BrawlArena.W+c[0]+BrawlArena.R]);
                    h.w.getBlockAt(cx+c[0],100+y,c[1]).setBlockData(pal[k],false);
                }
            }
            if(!it.hasNext())task.cancel();
        },40L,1L);
    }
    for(Fighter f:order){if(f.bar!=null)f.bar.removeAll();if(f.body instanceof Player p){p.resetPlayerTime();m.frozen.remove(p);p.setHealth(p.getMaxHealth());h.clearSidebar(p);p.removePotionEffect(PotionEffectType.SPEED);p.removePotionEffect(PotionEffectType.SLOWNESS);}}
 }
 String hearts(Fighter f){return "§c❤ "+Math.max(0,f.hp)+"§7/"+MAXHP+"  "+"§c🎈".repeat(Math.max(0,f.lives))+"§8"+"🎈".repeat(Math.max(0,LIVES-f.lives));}
 /** Side dashboard: time, what you are hunting (hot or cold), and every animal with their balloons. */
 void hud(Fighter f){
    if(!(f.body instanceof Player p))return;
    List<String> lines=new ArrayList<>();
    String title;
    if(phase==0){
        int left=Math.max(0,(m.begin+QUEST-h.t+19)/20);
        title="§d§l✦ STARFALL ✦";
        lines.add("§7Quest time §f"+String.format("%d:%02d",left/60,left%60));
        Location target=f.carrying?center():bushLoc(f.bush);
        String goal=f.carrying?"§aBring it to Twinkle":"§fFind: §d"+WANTS[f.want];
        lines.add(goal);
        lines.add("  "+warmth(p,target));
        if(treasure!=null)lines.add("§6🎆 Treasure! Run to the firework");
        lines.add("§e✦ "+f.items+" prizes  §b🛡 "+ARMOR_NAMES[f.armor]);
        h.toast(p,"§fLeft-click: search ("+(h.t<f.searchAt?"§7sniffing…":"§aready")+"§f)   Right-click: power   "+warmth(p,target));
    }else if(phase==1){title="§e§l👋 GET READY";lines.add("§fTwinkle is leaving…");h.toast(p,hearts(f));}
    else{
        int left=Math.max(0,(phaseAt+FIGHT-h.t+19)/20),crumble=Math.max(0,(m.begin+COLLAPSE_AT-h.t+19)/20);
        title="§c§l⚔ FIGHT ⚔";
        lines.add("§7Time §f"+String.format("%d:%02d",left/60,left%60));
        lines.add(crumble>0?"§6Island crumbles in §f"+crumble+"s":"§c☄ The island is crumbling!");
        h.toast(p,hearts(f)+"   §b🛡 "+ARMOR_NAMES[f.armor]+(f.poison>h.t?"   §2☠ poisoned":"")+(h.t<f.invuln?"   §e✦ safe":"")+held(p,f));
    }
    lines.add("§8─────────────");
    for(Fighter o:order.stream().sorted(Comparator.comparingInt((Fighter x)->-x.lives)).toList()){
        String c=o.out?"§8":o.lives>=3?"§a":o.lives==2?"§e":"§c";
        String balloons=o.out?"§8✖ out":c+"🎈".repeat(o.lives)+"§8"+"🎈".repeat(Math.max(0,LIVES-o.lives));
        String n=ChatColor.stripColor(name(o.body)).replace(" [BOT]","");if(n.length()>12)n=n.substring(0,12);
        lines.add((o==f?"§f§l":"§7")+n+" "+balloons);
    }
    h.sidebar(p,title,lines);
 }
 /** What the item in your hand does, so prizes are obvious. */
 String held(Player p,Fighter f){
    int s=p.getInventory().getHeldItemSlot();
    if(s<2||s-2>=f.bag.size())return "";
    Loot l=LOOT[f.bag.get(s-2)];
    return "   §7In paw: §f"+l.name()+" §7("+effect(l)+"§7)";
 }
 static String effect(Loot l){
    return switch(l.kind()){
        case 0->"§c⚔ "+l.value()+" dmg";case 1->"§b🛡 armor";case 2->"§a❤ +"+l.value()+" health";case 3->"§2☠ poison throw";
        case 4->"§b» speed";case 6->"§7slow throw";default->"§equack";
    };
 }
 void tick(){
    if(finishAt>0){if(h.t>=finishAt)m.finish(true);return;}
    int age=h.t-m.begin;
    if(phase==0){
        String[][] steps={{"§e① Look above Twinkle","§fthat floating item is what you need to find"},{"§a② Left-click bushes","§fwatch §c§lHOT§f / §bcold§f on the right side"},
            {"§6③ Bring it to Twinkle","§ffor a random prize: weapon, armor or potion"},{"§6④ Fireworks = treasure","§fa chest is buried where it shoots up"},{"§c⑤ Then FIGHT!","§fyou have 3 balloons • last one standing wins"}};
        for(int k=0;k<steps.length;k++)if(age==60+k*70)for(Player p:m.team){p.sendTitle(steps[k][0],steps[k][1],3,55,8);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.8f,1.2f+k*.1f);}
        for(int c:maps)if(h.t==c)drawMap();
        if(keeper!=null&&keeper.isValid()&&h.t%5==0){
            Player near=null;double best=400;
            for(Player p:m.team){double d=p.getLocation().distanceSquared(center());if(d<best){best=d;near=p;}}
            Location l=center();
            if(near!=null)l.setDirection(near.getLocation().toVector().subtract(l.toVector()).setY(0));else l.setYaw((h.t*2)%360);
            l.setY(100+Math.abs(Math.sin(h.t*.08))*.25);keeper.teleport(l);
        }
        if(h.t%6==0)for(int k=0;k<8;k++){double a=k*Math.PI/4+h.t*.03;h.w.spawnParticle(Particle.END_ROD,center().add(Math.cos(a)*3,.3,Math.sin(a)*3),1,0,0,0,0);}
        treasureTick();
        if(h.t>=m.begin+QUEST)farewell();
    }else if(phase==1)farewellTick();
    else collapseTick();
    for(Fighter f:new ArrayList<>(order)){
        if(f.out){if(f.body instanceof Player p&&h.t%20==0)h.toast(p,"§7Out of balloons • watching");continue;}
        Location l=f.body.getLocation();
        if(l.getY()<92&&h.t>=f.invuln-40){f.hp=0;pop(f);continue;}   // falling off always pops a balloon
        if(f.poison>h.t&&h.t%20==0){Fighter by=f.poisonFrom>=0&&f.poisonFrom<order.size()?order.get(f.poisonFrom):null;
            h.w.spawnParticle(Particle.ENTITY_EFFECT,l.clone().add(0,.8,0),6,.3,.4,.3,1,Color.fromRGB(60,160,40));hurt(f,by,1,"poison");if(f.out)continue;}
        if(h.t<f.invuln&&h.t%4==0)h.w.spawnParticle(Particle.END_ROD,l.clone().add(0,.9,0),2,.4,.5,.4,.01);
        balloonTick(f);deliverTick(f);
        if(f.body instanceof Player p){
            double want=Math.max(1,Math.min(p.getMaxHealth(),f.hp));
            if(Math.abs(p.getHealth()-want)>.01)p.setHealth(want);
            if(h.t%4==0)hud(f);
        }else bot(f);
    }
    List<Fighter> standing=order.stream().filter(f->!f.out).toList();
    boolean over=phase==2&&(standing.size()<=1&&order.size()>1||h.t>=phaseAt+FIGHT||h.t>=m.end)||order.isEmpty();
    if(over){
        Fighter top=order.stream().max(Comparator.comparingInt((Fighter f)->f.out?-1:f.lives).thenComparingInt(f->f.hp).thenComparingInt(f->f.kills)).orElse(null);
        winner=top==null?null:top.body;
        for(Player p:m.team){
            p.sendTitle(winner==p?"§6Starfall champion!":"§dRound complete","§f"+(winner==null?"Nobody":name(winner))+" is the last one floating!",4,70,10);
            p.sendMessage("§d✦ Starfall results:");
            order.stream().sorted(Comparator.comparingInt((Fighter f)->f.out?1:0).thenComparingInt(f->-f.lives).thenComparingInt(f->-f.kills))
                .forEach(f->p.sendMessage("  "+(f==top?"§6★ ":"§f")+name(f.body)+" §7• "+Math.max(0,f.lives)+" balloons • "+f.kills+" pops • "+f.items+" prizes"));
        }
        h.w.spawnParticle(Particle.FIREWORK,at(0,7,0),120,4,3,4,.18);finishAt=h.t+80;
        for(Fighter f:order)if(f.body instanceof Player p)h.sidebar(p,"§6§l"+(winner==null?"Round over":"🏆 "+ChatColor.stripColor(name(winner))+" wins!"),List.of("§fThanks for playing!"));
    }
 }
}
