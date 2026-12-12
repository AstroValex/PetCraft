package hop;
import java.util.*;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.block.*;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

public class Hop extends JavaPlugin implements Listener {
    World w;
    final Map<Player,LivingEntity> models=new HashMap<>();
    final Set<Player> queue=new LinkedHashSet<>(), racers=new LinkedHashSet<>();
    final Map<Player,Integer> pulses=new HashMap<>();
    final Map<Player,Long> jumps=new HashMap<>();
    final Map<Player,Location> returns=new HashMap<>();
    final Material[] prizes={RED_MUSHROOM_BLOCK,SEA_LANTERN,CHERRY_LEAVES,AMETHYST_BLOCK,SHROOMLIGHT,OCHRE_FROGLIGHT};
    int countdown, remaining, place, tick;
    boolean maze, nextMaze=true, practice;
    public void onEnable(){
        w=new WorldCreator("hop_sky").generator(new ChunkGenerator(){}).generateStructures(false).createWorld();
        w.setGameRule(GameRule.DO_MOB_SPAWNING,false);
        w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,false);
        w.setGameRule(GameRule.DO_WEATHER_CYCLE,false);
        w.setGameRule(GameRule.RANDOM_TICK_SPEED,0);
        w.setGameRule(GameRule.DO_FIRE_TICK,false);
        w.setTime(1000); w.setStorm(false); w.setDifficulty(Difficulty.PEACEFUL);
        for(Entity e:w.getEntities())if(e.getScoreboardTags().contains("hopPet"))e.remove();
        getServer().getPluginManager().registerEvents(this,this);
        getServer().getScheduler().runTaskTimer(this,this::loop,1,1);
        for(Player p:Bukkit.getOnlinePlayers())join(p);
    }
    public void onDisable(){
        for(Player p:new ArrayList<>(models.keySet()))clean(p);
        saveConfig();
    }
    String key(Player p){return "users."+p.getUniqueId()+".";}
    int x(Player p){return 256+64*getConfig().getInt(key(p)+"id");}
    Location at(int x,int z){return new Location(w,x+0.5,101,z+0.5);}
    void set(int x,int y,int z,Material m){w.getBlockAt(x,y,z).setType(m,false);}
    void island(Player p){
        int c=x(p);
        for(int i=-10;i<=10;i++)for(int j=-10;j<=10;j++){
            double r=Math.hypot(i,j);
            if(r>10)continue;
            for(int d=1;d<=10-r;d++)set(c+i,100-d,j,d<3?DIRT:STONE);
            set(c+i,100,j,r>9?MOSS_BLOCK:GRASS_BLOCK);
        }
        for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)
            if(i*i+j*j<=4)set(c+i-4,100,j+3,WATER);
        set(c-4,101,3,LILY_PAD);
        for(int h=1;h<=4;h++)set(c+5,100+h,4,CHERRY_LOG);
        for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++)
            for(int h=4;h<=7;h++)if(i*i+j*j+(h-5)*(h-5)<10)set(c+5+i,100+h,4,CHERRY_LEAVES);
        set(c,100,0,PEARLESCENT_FROGLIGHT);
        for(int i=-2;i<=2;i++)set(c+i,100,7,EMERALD_BLOCK);
    }
    void give(Player p,Material m,int n){
        for(ItemStack item:p.getInventory().addItem(new ItemStack(m,n)).values())
            w.dropItemNaturally(p.getLocation(),item);
    }
    Material source(int n){
        return switch(n%5){
            case 0 -> SEA_LANTERN;
            case 1 -> OAK_LOG;
            case 2 -> MOSS_BLOCK;
            case 3 -> STONE;
            default -> CHERRY_LOG;
        };
    }
    void upgrade(Player p){
        String k=key(p); int c=x(p);
        if(!getConfig().getBoolean(k+"sky2")){
            for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++){
                if(i*i+j*j>10)continue;
                set(c+i,99,21+j,CALCITE);set(c+i,100,21+j,MOSS_BLOCK);
            }
            set(c,100,21,GOLD_BLOCK);
            for(int i:new int[]{-2,2}){
                set(c+i,101,21,AMETHYST_BLOCK);set(c+i,102,21,END_ROD);
            }
            give(p,STONE_PICKAXE,1);give(p,STONE_AXE,1);give(p,STONE_SHOVEL,1);
            give(p,CRAFTING_TABLE,1);
            getConfig().set(k+"sky2",true);saveConfig();
        }
        set(c,101,5,source(getConfig().getInt(k+"mined")));
    }
    boolean own(Player p,Block b){
        return b.getWorld()==w&&!racers.contains(p)&&p.getGameMode()==GameMode.SURVIVAL
            &&Math.abs(b.getX()-x(p))<=26&&Math.abs(b.getZ())<=26
            &&b.getY()>=91&&b.getY()<=150;
    }
    boolean reserved(Player p,Block b){
        int dx=b.getX()-x(p), z=b.getZ(),y=b.getY();
        return (Math.abs(dx)<=1&&Math.abs(z)<=1&&y>=100&&y<=103)
            ||(dx==0&&z==5&&y>=100&&y<=101)||(dx==0&&z==21&&y>=100&&y<=102);
    }
    @EventHandler(ignoreCancelled=true) public void dig(BlockBreakEvent e){
        Block b=e.getBlock();Player p=e.getPlayer();
        if(b.getWorld()!=w)return;
        if(!own(p,b)){e.setCancelled(true);return;}
        if(b.getX()==x(p)&&b.getZ()==5&&b.getY()==101){
            e.setCancelled(true);
            String k=key(p)+"mined";int n=getConfig().getInt(k)+1;
            getConfig().set(k,n);saveConfig();
            give(p,n%2==0?CHERRY_PLANKS:OAK_PLANKS,4);
            if(n%5==0)give(p,AMETHYST_BLOCK,1);
            b.setType(source(n),false);
            w.spawnParticle(Particle.HAPPY_VILLAGER,b.getLocation().add(.5,1,.5),10,.4,.2,.4);
            p.sendMessage("§aHarvest "+n+" • +4 planks • Bridge to the gold tile!");
            return;
        }
        if(reserved(p,b)){e.setCancelled(true);return;}
        if(b.getY()==101)getConfig().set(key(p)+"tiles."+(b.getX()-x(p))+"_"+b.getZ(),null);
    }
    @EventHandler(ignoreCancelled=true) public void build(BlockPlaceEvent e){
        Block b=e.getBlock();
        if(b.getWorld()==w&&(!own(e.getPlayer(),b)||reserved(e.getPlayer(),b)))e.setCancelled(true);
    }
    void treasure(Player p){
        String k=key(p)+"treasure";
        if(getConfig().getBoolean(k))return;
        getConfig().set(k,true);saveConfig();
        give(p,SLIME_BLOCK,12);give(p,CHERRY_SAPLING,3);give(p,GLOWSTONE,16);
        p.sendTitle("§6Sky garden found!","Build a bounce pad with your slime blocks",5,70,10);
        p.sendMessage("§aNext: /hop race or /hop maze to earn reusable decorations.");
    }
    void home(Player p){
        p.setGameMode(GameMode.SURVIVAL);p.teleport(at(x(p),0)); p.setVelocity(new Vector());
        returns.put(p,at(x(p),0));
        p.sendMessage("§aMine the changing block straight ahead → bridge to gold. §f/hop race §7for solo play");
    }
    @EventHandler public void enter(PlayerJoinEvent e){join(e.getPlayer());}
    void join(Player p){
        String k=key(p);
        if(!getConfig().contains(k+"id")){
            int id=getConfig().getInt("next");
            getConfig().set(k+"id",id); getConfig().set("next",id+1);
            island(p); saveConfig();
        }
        p.setGameMode(GameMode.ADVENTURE);
        p.getAttribute(Attribute.SCALE).setBaseValue(.68);
        upgrade(p);p.setInvisible(false); p.setCollidable(false);
        p.setFoodLevel(20);home(p);model(p);
        p.sendTitle("§a§lPETCRAFT","§fMine ahead • Build a bridge • F for menu",10,65,15);
    }
    void model(Player p){
        LivingEntity old=models.remove(p);if(old!=null)old.remove();
        boolean skin=getConfig().getBoolean(key(p)+"skin",true);
        p.setInvisible(!skin);
        if(skin){models.put(p,null);return;}
        var type=EntityType.valueOf(getConfig().getString(key(p)+"animal","FROG"));
        LivingEntity pet=(LivingEntity)w.spawnEntity(p.getLocation(),type);
        pet.setAI(false);pet.setGravity(false);pet.setSilent(true);pet.setInvulnerable(true);
        pet.setPersistent(false);pet.setCollidable(false);pet.setRemoveWhenFarAway(false);
        pet.addScoreboardTag("hopPet");pet.getAttribute(Attribute.SCALE).setBaseValue(.85);
        pet.setCustomName("§f"+p.getName());pet.setCustomNameVisible(true);
        models.put(p,pet);
    }
    void clean(Player p){
        queue.remove(p);racers.remove(p);returns.remove(p);jumps.remove(p);pulses.remove(p);
        LivingEntity pet=models.remove(p);if(pet!=null)pet.remove();
        p.setInvisible(false);p.setCollidable(true);p.getAttribute(Attribute.SCALE).setBaseValue(1);
    }
    @EventHandler public void quit(PlayerQuitEvent e){clean(e.getPlayer());}
    @EventHandler public void hurt(EntityDamageEvent e){if(e.getEntity().getWorld()==w)e.setCancelled(true);}
    @EventHandler public void interact(PlayerInteractEntityEvent e){if(models.containsValue(e.getRightClicked()))e.setCancelled(true);}
    @EventHandler public void leap(PlayerToggleSneakEvent e){
        Player p=e.getPlayer();
        if(!racers.contains(p)||!e.isSneaking()||!models.containsKey(p)||!p.isOnGround()||tick<jumps.getOrDefault(p,0L))return;
        jumps.put(p,(long)tick+25);
        Location l=p.getLocation();l.setPitch(0);
        p.setVelocity(l.getDirection().multiply(.72).setY(.63));
        w.spawnParticle(Particle.CLOUD,l,8,.2,.05,.2,.03);
        p.playSound(l,Sound.ENTITY_FROG_LONG_JUMP,1,1.2f);
    }
    @EventHandler public void pulse(PlayerSwapHandItemsEvent e){
        Player p=e.getPlayer();
        if(!models.containsKey(p))return;
        e.setCancelled(true);
        if(!racers.contains(p)){p.performCommand("hop");return;}
        if(tick<pulses.getOrDefault(p,0))return;
        pulses.put(p,tick+120);
        Location origin=p.getLocation();
        w.spawnParticle(Particle.SONIC_BOOM,origin.clone().add(0,.6,0),1);
        w.playSound(origin,Sound.ENTITY_SLIME_JUMP,1,1);
        for(Player other:racers){
            if(p==other||origin.distanceSquared(other.getLocation())>16||!p.hasLineOfSight(other))continue;
            Vector v=other.getLocation().toVector().subtract(origin.toVector()).setY(0);
            if(v.lengthSquared()<.01)v=origin.getDirection().setY(0);
            if(v.lengthSquared()>.001)other.setVelocity(v.normalize().multiply(.65).setY(.32));
        }
    }
    void button(Player p,String text,String action){
        var b=new net.md_5.bungee.api.chat.TextComponent("▶ "+text);
        b.setColor(net.md_5.bungee.api.ChatColor.AQUA);
        b.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(
            net.md_5.bungee.api.chat.ClickEvent.Action.RUN_COMMAND,"/hop "+action));
        p.spigot().sendMessage(b);
    }
    void enqueue(Player p){
        if(queue.add(p)){
            if(queue.size()==1)countdown=12;
            p.sendMessage("§eQueued! Solo start in 12s if nobody joins • /hop home to leave");
        }
    }
    public boolean onCommand(CommandSender s,Command cmd,String label,String[] args){
        if(!(s instanceof Player p))return true;
        String a=args.length==0?"":args[0].toLowerCase(Locale.ROOT);
        String k=key(p);
        if(a.equals("home")){queue.remove(p);racers.remove(p);home(p);return true;}
        if(racers.contains(p)){p.sendMessage("§e/hop home forfeits this run.");return true;}
        switch(a){
            case "skin" -> {getConfig().set(k+"skin",true);saveConfig();model(p);}
            case "frog","rabbit","fox" -> {
                getConfig().set(k+"skin",false);
                getConfig().set(k+"animal",a.toUpperCase(Locale.ROOT));saveConfig();model(p);
            }
            case "play" -> {
                if(Bukkit.getOnlinePlayers().size()==1&&racers.isEmpty())start(List.of(p),false,true);
                else enqueue(p);
            }
            case "maze","race" -> {
                queue.remove(p);if(!racers.isEmpty())p.sendMessage("Arena reserved. Use /hop play.");
                else start(List.of(p),a.equals("maze"),true);
            }
            case "visit" -> {
                Player host=args.length>1?Bukkit.getPlayerExact(args[1]):null;
                if(host==null)p.sendMessage("/hop visit <online player>");
                else {queue.remove(p);p.setGameMode(GameMode.ADVENTURE);returns.put(p,at(x(host),0));p.teleport(returns.get(p));}
            }
            case "place","take" -> {
                Location l=p.getLocation();l.setPitch(0);l.add(l.getDirection().multiply(1.6));
                int i=l.getBlockX(),j=l.getBlockZ();
                String slot=k+"tiles."+(i-x(p))+"_"+j;
                if(Math.hypot(i-x(p),j)>9||Math.hypot(i-x(p),j)<2||w.getBlockAt(i,100,j).getType()!=GRASS_BLOCK){
                    p.sendMessage("Aim across your own grass away from spawn.");break;
                }
                if(a.equals("take")){
                    if(getConfig().contains(slot)){
                        set(i,101,j,AIR);getConfig().set(slot,null);saveConfig();
                    }
                    break;
                }
                int n=args.length>1&&args[1].matches("[1-6]")?Integer.parseInt(args[1]):1;
                if(n>getConfig().getInt(k+"clears")||!w.getBlockAt(i,101,j).isEmpty()){
                    p.sendMessage("Locked or occupied. /hop shows your collection.");break;
                }
                set(i,101,j,prizes[n-1]);getConfig().set(slot,n);saveConfig();
            }
            default -> {
                int clears=getConfig().getInt(k+"clears");
                p.sendMessage("§aPETCRAFT §f• "+clears+" clears • "+getConfig().getInt(k+"wins")+" wins");
                button(p,"Tiny player","skin");button(p,"Frog","frog");button(p,"Rabbit","rabbit");button(p,"Fox","fox");
                button(p,"Solo • Hedge Rush","maze");button(p,"Solo • Lily Leap","race");
                button(p,"Multiplayer • Queue","play");
                
                p.sendMessage("/hop home • /hop visit NAME • Sneak to leap during races");
                p.sendMessage("/hop place NUMBER • /hop take • face a grass tile");
                for(int i=0;i<prizes.length;i++)p.sendMessage((i<clears?"§a":"§8")+(i+1)+" "+prizes[i]);
            }
        }
        return true;
    }
    Location spawn(){return maze?at(4,4):at(-40,0);}
    void start(Collection<Player> team,boolean labyrinth,boolean solo){
        practice=solo;maze=labyrinth;place=0;remaining=maze?180:120;
        if(maze){
            Maze m=new Maze(System.nanoTime());
            for(int i=0;i<17;i++)for(int j=0;j<17;j++){
                boolean path=m.open[i][j], goal=i==15&&j==15;
                for(int a=0;a<3;a++)for(int b=0;b<3;b++){
                    int u=i*3+a,v=j*3+b;
                    set(u,100,v,goal?GOLD_BLOCK:(i+j)%2==0?MOSS_BLOCK:SMOOTH_SANDSTONE);
                    for(int h=101;h<=105;h++)set(u,h,v,path?AIR:h==105?CHERRY_LEAVES:AZALEA_LEAVES);
                }
            }
        }else{
            for(int n=0;n<13;n++){
                int offset=(int)Math.round(2*Math.sin(n*1.4));
                for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)
                    if(i*i+j*j<=5)set(-40+offset+i,100,n*6+j,n==12?GOLD_BLOCK:n%3==0?SEA_LANTERN:LIME_CONCRETE);
            }
        }
        racers.addAll(team);queue.removeAll(team);
        for(Player p:team){
            p.setGameMode(GameMode.ADVENTURE);pulses.put(p,tick+80);p.sendMessage("§bF to bump nearby rivals • 6s cooldown • /hop home to quit");
            p.teleport(spawn());p.setVelocity(new Vector());returns.put(p,spawn());
            p.sendTitle(maze?"§aHedge Rush":"§bLily Leap",maze?"Find gold in the far corner":"Sneak to jump • Land on gold",5,50,10);
        }
    }
    void finish(Player p){
        racers.remove(p);place++;
        String k=key(p);int n=getConfig().getInt(k+"clears")+1;
        getConfig().set(k+"clears",n);
        if(!practice&&place==1)getConfig().set(k+"wins",getConfig().getInt(k+"wins")+1);
        saveConfig();home(p);
        String msg=n<=prizes.length?"Unlocked "+prizes[n-1]:"Total clears: "+n;
        p.sendTitle(practice?"§aCourse clear!":"§6#"+place,msg,5,65,10);
        if(n<=prizes.length)p.sendMessage("§eFace your lawn and use /hop place "+n);
        if(!practice)Bukkit.broadcastMessage("§6"+p.getName()+" finished #"+place+"!");
    }
    void loop(){
        tick++;
        for(Player p:new ArrayList<>(models.keySet())){
            Location l=p.getLocation();
            if(l.getWorld()!=w||l.getY()<(racers.contains(p)?95:86)){
                p.teleport(returns.get(p));p.setVelocity(new Vector());continue;
            }
            LivingEntity pet=models.get(p);
            if(pet!=null){
                if(!pet.isValid()){model(p);continue;}
                Location target=l.clone();target.setPitch(0);
                if(p.isOnGround()&&Math.hypot(pet.getLocation().getX()-l.getX(),pet.getLocation().getZ()-l.getZ())>.01)
                    target.add(0,.19*Math.abs(Math.sin(tick*.39)),0);
                pet.teleport(target);
            }
            if(tick%15==0&&!racers.contains(p)&&Math.abs(l.getX()-x(p))<30)
                p.spawnParticle(Particle.END_ROD,at(x(p),5).add(0,1,0),3,.25,.1,.25,.01);
            if(tick%2!=0)continue;
            Material under=l.clone().subtract(0,.12,0).getBlock().getType();
            if(!p.isOnGround())continue;
            if(racers.contains(p)){
                if(under==GOLD_BLOCK)finish(p);
                else if(under==SEA_LANTERN&&!maze)returns.put(p,l);
            }else if(under==GOLD_BLOCK&&l.getBlockX()==x(p)&&l.getBlockZ()==21)treasure(p);
        }
        if(tick%20!=0)return;
        if(!racers.isEmpty()){
            remaining--;
            for(Player p:new ArrayList<>(racers)){
                if(remaining<=0){racers.remove(p);home(p);p.sendTitle("Time up","Try again!",5,30,5);}
                else if(remaining%30==0||remaining<=5)p.sendMessage("§e"+remaining+"s left");
            }
        }
        if(queue.isEmpty())countdown=12;
        else if(racers.isEmpty()&&(--countdown<=0||queue.size()>=4)){
            boolean solo=queue.size()==1;
            start(queue.stream().limit(4).toList(),nextMaze,solo);
            if(!solo)nextMaze=!nextMaze;
            countdown=12;
        }
        if(tick%100==0)for(Player p:queue)p.sendMessage("§bQueue: "+queue.size()+" • "+
            (!racers.isEmpty()?"Arena busy":countdown+"s"));
    }
}
