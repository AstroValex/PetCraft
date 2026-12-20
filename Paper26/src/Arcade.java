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
final class Arcade {
 static final String[] names={"Pawball","Cookie Chaos","Freeze Tag","Starfall Showdown"};
 static final int[] max={8,4,4,6};
 static final int WAIT=400;
 final Hop h;
 final List<Match> live=new ArrayList<>();
 final List<LinkedHashSet<Player>> queues=List.of(new LinkedHashSet<>(),new LinkedHashSet<>(),new LinkedHashSet<>(),new LinkedHashSet<>());
 final int[] start={0,0,0,0};
 final TextDisplay[] boards=new TextDisplay[4];
 Arcade(Hop plugin){h=plugin;}
 ArmorStand referee;TextDisplay pitchBoard;
 final ArmorStand[] hosts=new ArmorStand[4];
 final ItemDisplay[] trophies=new ItemDisplay[4];
 boolean joinHost(Player p,Entity target){
    if(target==referee){queue(p,0);return true;}
    for(int i=1;i<names.length;i++)if(target==hosts[i]){queue(p,i);return true;}
    return false;
 }
 void setup(){
    referee=h.actor(h.at(-29,0,0),ArmorStand.class,1.16);referee.setRotation(-90,0);referee.setArms(true);referee.setBasePlate(false);
    var eq=referee.getEquipment();
    eq.setHelmet(new ItemStack(PLAYER_HEAD));eq.setChestplate(kit(LEATHER_CHESTPLATE,Color.fromRGB(255,190,38)));
    eq.setLeggings(kit(LEATHER_LEGGINGS,Color.fromRGB(26,37,65)));eq.setBoots(kit(LEATHER_BOOTS,Color.WHITE));
    eq.setItemInMainHand(new ItemStack(YELLOW_BANNER));eq.setItemInOffHand(new ItemStack(GOAT_HORN));
    referee.setCustomName("§eCoach Sunny • join Pawball");referee.setCustomNameVisible(true);h.props.add(referee);
    pitchBoard=h.w.spawn(h.at(-29,3,0),TextDisplay.class);pitchBoard.setBillboard(Display.Billboard.CENTER);pitchBoard.setPersistent(false);h.props.add(pitchBoard);
    var scale=pitchBoard.getTransformation();scale.getScale().set(1.7f);pitchBoard.setTransformation(scale);
    for(int i=1;i<3;i++){
        int x=h.land.gx(i);
        ArmorStand host=hosts[i]=h.actor(h.at(x,0,14),ArmorStand.class,1.26);
        h.props.add(host);host.setArms(true);host.setBasePlate(false);
        host.getEquipment().setHelmet(new ItemStack(i==1?PIGLIN_HEAD:CARVED_PUMPKIN));
        host.getEquipment().setItemInMainHand(new ItemStack(i==1?COOKIE:SNOWBALL));
        host.setCustomName(i==1?"§6Chef Crumble":"§bCoach Flurry");host.setCustomNameVisible(true);
        for(Material m:new Material[]{LEATHER_CHESTPLATE,LEATHER_LEGGINGS,LEATHER_BOOTS}){
            var it=new ItemStack(m);var meta=(org.bukkit.inventory.meta.LeatherArmorMeta)it.getItemMeta();
            meta.setColor(m==LEATHER_LEGGINGS?Color.WHITE:new Color[]{Color.LIME,Color.ORANGE,Color.AQUA}[i]);
            it.setItemMeta(meta);host.getEquipment().setItem(m.getEquipmentSlot(),it);
        }
        var prize=trophies[i]=h.w.spawn(h.at(x-1,1,15),ItemDisplay.class);
        var token=new ItemStack(new Material[]{SLIME_BALL,COOKIE,BLUE_ICE}[i]);
        if(i<2){var meta=token.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft",i==0?"football":"cookie"));token.setItemMeta(meta);}
        prize.setItemStack(token);prize.setPersistent(false);prize.setTeleportDuration(2);h.props.add(prize);
        boards[i]=h.w.spawn(h.at(x,4,14),TextDisplay.class);
        boards[i].setPersistent(false);boards[i].setBillboard(Display.Billboard.CENTER);h.props.add(boards[i]);
        boards[i].setBackgroundColor(Color.fromARGB(235,19,32,47));boards[i].setBrightness(new Display.Brightness(15,15));var tr=boards[i].getTransformation();tr.getScale().set(1.65f);boards[i].setTransformation(tr);
    }
    // A small original entrance arch off the existing promenade.
    for(int x=81;x<=87;x++)for(int z=30;z<=36;z++){
        h.block(x,-1,z,Math.abs(x-84)==3?POLISHED_BLACKSTONE_BRICKS:SMOOTH_QUARTZ);
        for(int y=0;y<=5;y++)h.block(x,y,z,AIR);
    }
    for(int dx:new int[]{-3,3}){
        for(int y=0;y<=4;y++)h.block(84+dx,y,35,y==3?SEA_LANTERN:POLISHED_BLACKSTONE_BRICKS);
        h.block(84+dx,5,35,AMETHYST_BLOCK);
    }
    for(int x=81;x<=87;x++)h.block(x,5,35,x%2==0?AMETHYST_BLOCK:OXIDIZED_COPPER);
    ArmorStand guard=hosts[3]=h.actor(h.at(84,0,34),ArmorStand.class,1.18);
    guard.setArms(true);guard.setBasePlate(false);guard.getEquipment().setHelmet(new ItemStack(DRAGON_HEAD));
    guard.getEquipment().setChestplate(kit(LEATHER_CHESTPLATE,Color.fromRGB(119,75,195)));
    guard.getEquipment().setItemInMainHand(new ItemStack(AMETHYST_SHARD));
    guard.setCustomName("§dWarden Nova");guard.setCustomNameVisible(true);h.props.add(guard);
    boards[3]=h.w.spawn(h.at(84,3.8,34),TextDisplay.class);boards[3].setPersistent(false);
    boards[3].setBillboard(Display.Billboard.CENTER);boards[3].setBrightness(new Display.Brightness(15,15));h.props.add(boards[3]);
 } 
 Location entrance(int i){return i==0?h.at(-29,0,1):i==3?h.at(84,0,31):h.at(h.land.gx(i),0,17);}
 boolean occupied(){return live.stream().anyMatch(m->m.cx==-64);}

 void schedulePitch(){
    if(!queues.get(0).isEmpty()&&start[0]==0)start[0]=h.t+WAIT;
 }
 String label(int i){if(i==0)return "Pawball • "+(occupied()?"LIVE • ":"")+queues.get(0).size()+" waiting"+(start[0]>0?" • "+Math.max(0,(start[0]-h.t+19)/20)+"s":"");return names[i]+"  "+queues.get(i).size()+"/"+max[i]+(start[i]>0?" • "+Math.max(0,(start[i]-h.t+19)/20)+"s":" • Join");}
 void cancel(Player p){
    for(int i=0;i<names.length;i++)if(queues.get(i).remove(p)&&queues.get(i).isEmpty())start[i]=0;
    h.users.get(p).queued=-1;
 }
 void queue(Player p,int i){
    Hop.Run r=h.users.get(p);
    if(r==null||r.match!=null||!h.chosen(p)||r.mirror||r.ride>=0)return;
    List<Player> group=h.group(p);
    if(r.queued==i){
        for(Player a:group)if(h.users.get(a).queued==i){cancel(a);h.toast(a,"Left queue");}
        return;
    }
    long needed=group.stream().filter(a->!queues.get(i).contains(a)).count();
    if((queues.get(i).size()+needed>max[i])||group.stream().anyMatch(a->h.users.get(a).match!=null||h.users.get(a).mirror||h.users.get(a).ride>=0)){
        h.toast(p,"Party cannot fit in this queue");return;
    }
    for(Player a:group){
        if(h.users.get(a).queued!=i){cancel(a);h.users.get(a).queued=i;queues.get(i).add(a);}
        h.toast(a,"Queued • "+names[i]+" • select again to leave");
    }
    if(start[i]==0)start[i]=h.t+WAIT;
    for(Player a:group)a.sendTitle("§6"+names[i],"§fMatch begins in "+Math.max(0,(start[i]-h.t+19)/20)+" seconds",2,25,5);
 }
 ItemStack kit(Material m,Color c){
    ItemStack it=new ItemStack(m);
    var meta=(org.bukkit.inventory.meta.LeatherArmorMeta)it.getItemMeta();meta.setColor(c);it.setItemMeta(meta);return it;
 }
 void tick(){
    if(h.t%4==0){
        referee.setRightArmPose(new org.bukkit.util.EulerAngle(-1.9,.1,.63*Math.sin(h.t*.14)));
        referee.setHeadPose(new org.bukkit.util.EulerAngle(.12*Math.sin(h.t*.09),.48*Math.sin(h.t*.05),0));
    }
    schedulePitch();
    if(h.t%10==0)pitchBoard.setText("§a§l"+label(0)+"\n§fRight-click referee • join / leave");
    for(int i=0;i<names.length;i++){
        if(i>0){
        if(h.t%10==0)boards[i].setText("§6§l"+label(i)+"\n§fRight-click the host");
        if(i<3&&h.users.keySet().stream().anyMatch(p->p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(84,0,14))<3600)){
            double phase=h.t*.105+i;Location l=h.at(h.land.gx(i)-1,.48+Math.abs(Math.sin(phase))*1.33,15);
            l.setYaw(h.t*4%360);trophies[i].teleport(l);
            hosts[i].setRightArmPose(new org.bukkit.util.EulerAngle(-2.45,0,.55*Math.sin(phase)));
            if(h.t%8==0)h.w.spawnParticle(i==2?Particle.SNOWFLAKE:Particle.WAX_ON,l,4,.3,.24,.3,.01);
        }
        }
        if(start[i]>0&&h.t%20==0)for(Player p:queues.get(i)){
            int seconds=Math.max(0,(start[i]-h.t+19)/20);
            h.toast(p,names[i]+" • "+seconds+"s • "+queues.get(i).size()+"/"+max[i]+" ready");
            if(seconds>0&&seconds<=5)p.sendTitle("§e"+seconds,"§f"+names[i]+" • animals fill empty slots",0,18,2);
        }
        if(start[i]==0||h.t<start[i])continue;
        int slot=0;Set<Integer> taken=new HashSet<>();for(Match m:live)taken.add(m.slot);
        while(taken.contains(slot))slot++;
        if(slot>=8)continue;
        List<Player> team=new ArrayList<>();
        Iterator<Player> line=queues.get(i).iterator();
        while(line.hasNext()&&team.size()<max[i]){team.add(line.next());line.remove();}
        start[i]=0;
        if(!team.isEmpty())live.add(new Match(i,team,slot,false));
        if(!queues.get(i).isEmpty())start[i]=h.t+WAIT;
    }
    for(Match m:new ArrayList<>(live))m.tick();
 }
 void practice(Player p,int type){
    Hop.Run r=h.users.get(p);
    if(r==null||r.match!=null||r.mirror||!h.chosen(p))return;
    boolean[] busy=new boolean[8];for(Match m:live)busy[m.slot]=true;
    for(int i=0;i<8;i++)if(!busy[i]){
        cancel(p);live.add(new Match(type,new ArrayList<>(List.of(p)),i,true));return;
    }
    h.toast(p,"All practice rooms are occupied");
 }
 class Match {
    final int type,slot,cx;
    final List<Player> team;
    final List<Entity> parts=new ArrayList<>();
    final Map<Player,Integer> side=new HashMap<>(),until=new HashMap<>(),thaw=new HashMap<>();
    final Map<Player,ItemDisplay> cargo=new HashMap<>();
    final List<ItemDisplay> food=new ArrayList<>();
    final Set<Player> frozen=new HashSet<>();
    final TextDisplay[] clocks=new TextDisplay[2];
    int begin,end,score,other,celebrateUntil;
    static boolean won(int a,int b){return a>=3||b>=3;}
    static int resumeAt(int goalTick){return goalTick+60+40;}
    String tally(){return "§c§lRED "+score+"   §f–   §b§l"+other+" BLUE";}
    void scoreboard(){
        String phase=celebrateUntil>0?(won(score,other)?"WINNER • "+(score>other?"RED":"BLUE"):"GOAL!") :
            h.t<begin?"Kickoff in "+((begin-h.t+19)/20):"First to 3";
        for(var board:clocks)board.setText(tally()+"\n§f§l"+phase);
    }
    Player hunter;
    ItemDisplay ball;Vector velocity=new Vector();List<ItemDisplay> bots=new ArrayList<>();
    boolean done;final boolean training;Brawl brawl;
    Match(int i,List<Player> members,int pos,boolean practice){
        training=practice;
        slot=pos;type=i;team=members;cx=type==3?BrawlArena.center(slot):type==1?LentouRoom.center(slot):type==0&&!occupied()&&(!training||queues.get(0).isEmpty())?-64:-14000-192*(slot*3+type);
        Collections.shuffle(team);hunter=team.get(0);
        for(int side=0;side<2;side++){
            int z=(type==1?44:20)*(side==0?-1:1);
            TextDisplay board=clocks[side]=h.w.spawn(h.at(cx, 6,z),TextDisplay.class);
            board.setPersistent(false);board.setBillboard(Display.Billboard.CENTER);board.setLineWidth(250);
            var tr=board.getTransformation();if(type==0){
                board.setSeeThrough(false);board.setDefaultBackground(false);board.setBackgroundColor(Color.fromARGB(255,14,25,48));
                board.setShadowed(true);board.setBrightness(new Display.Brightness(15,15));
            }
            tr.getScale().set(type==0?7f:5f);board.setTransformation(tr);parts.add(board);
        }
        if(type==0)ball=show(0,.6,0,SLIME_BALL,1.6f,"football");
        if(type==1){kitchenDecor();wave();}
        for(int n=0;n<team.size();n++)side.put(team.get(n),n%2);
        addBots();
        if(type==2&&!training){
            int chosen=new Random().nextInt(team.size()+helpers.size());
            if(chosen>=team.size()){hunter=null;hunterBot=helpers.get(chosen-team.size());}
            else hunter=team.get(chosen);
            for(int j=0;j<helpers.size();j++)helpers.get(j).teleport(botHome(j));
        }
        begin=h.t+80;end=begin+new int[]{3600,9600,2400,2800}[i];
        for(int n=0;n<team.size();n++){
            Player p=team.get(n);side.put(p,n%2);Hop.Run r=h.users.get(p);
            p.closeInventory();r.queued=-1;r.match=this;r.decor.clear();r.sample.clear();r.home=null;r.flat=false;h.plaza.close(r);r.grid=false;r.mirror=false;r.tryOn=-1;
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING);
            h.travel(p,spawn(p));h.bar(p);p.getInventory().setHeldItemSlot(0);h.pet(p,r);r.recharge=80;r.ready=begin;
            if(type==1){
                brighten(p);p.sendTitle("§d§lCookie Chaos: Big Room","§fShared by Lentou • climb, find, deliver",3,65,8);
                p.sendMessage("§dBig Room • PocketPinas Staff Team, shared by Lentou. §fFind a cookie on the furniture, then climb the basket rim and land inside.");
            }else p.sendTitle("§6"+names[i],type==0?(n%2==0?"Red • score in blue":"Blue • score in red"):type==3?"Loot • strike • survive the storm":"You are "+(p==hunter?"the freezer":"a runner"),3,55,5);
        }
        if(type==3){brawl=new Brawl(this,h);brawl.start();}
    }
    Location arenaSpawn(int n){
        double angle=n*Math.PI/3+.18;return h.at(cx+16*Math.cos(angle),0,16*Math.sin(angle));
    }
    Location spawn(Player p){
        int n=team.indexOf(p);
        return type==3?arenaSpawn(n):type==0?h.at(cx+(side.get(p)==0?-12:12),0,-9+(n/2)*6):type==1?h.at(cx+2+n,0,33):h.at(cx+(p==hunter?-20:17),0,p==hunter?5:-9+n*5);
    }
    ItemDisplay show(double x,double y,double z,Material material,float size,String model){
        var d=h.w.spawn(h.at(cx+x,y,z),ItemDisplay.class);d.setPersistent(false);
        ItemStack it=new ItemStack(material);
        if(model!=null){var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft",model));it.setItemMeta(meta);}
        d.setItemStack(it);d.setTeleportDuration(2);d.setBillboard(model==null||"cookie".equals(model)?Display.Billboard.VERTICAL:Display.Billboard.FIXED);
        var tr=d.getTransformation();tr.getScale().set(size);d.setTransformation(tr);parts.add(d);return d;
    }
    void hit(Player p){
        if(type==3){if(brawl!=null)brawl.melee(p);return;}
        if(feast>0||h.t<begin||until.getOrDefault(p,0)>h.t)return;
        Location l=p.getLocation();
        if(type==0&&ball.getLocation().distanceSquared(l)<10){
            double loft=lift(l.getPitch());
            l.setPitch(0);velocity=l.getDirection().multiply((p.isSprinting()?1.52:1.13)*("PIG".equals(h.users.get(p).kind)?1.1:1)).setY(loft);until.put(p,h.t+7);
            h.w.playSound(l,Sound.ENTITY_SLIME_JUMP,1,1);
        }
        if(type==1&&bots.stream().anyMatch(d->d.getLocation().distanceSquared(l)<10)){
            for(ItemDisplay b:bots)if(b.getLocation().distanceSquared(l)<10)stunned.put(b,h.t+32);until.put(p,h.t+90);
        }
    }
    static double lift(double pitch){return Math.clamp(.52-pitch*.022,.12,1.34);}
    static double bounce(double downward){
        double speed=downward*.79;
        return speed>.13?speed:0;
    }
    static boolean goalMouth(double x,double y,double z){return Math.abs(x)>29.6&&Math.abs(z)<4.65&&y<104.7;}
    void soccer(){
        Location l=ball.getLocation().add(velocity);velocity.multiply(.982).setY(velocity.getY()-.076);
        if(l.getY()<100.46){
            l.setY(100.46);double rebound=bounce(-velocity.getY());
            velocity.multiply(.973).setY(rebound);
            if(rebound>.19)h.w.playSound(l,Sound.ENTITY_SLIME_JUMP,.45f,1.55f);
        }
        double x=l.getX()-cx-.5,z=l.getZ()-.5;
        if(goalMouth(x,l.getY(),z)){
            if(x>0)score++;else other++;
            for(int dz:new int[]{-6,0,6}){
                Location flare=h.at(cx+(x>0?27:-27),7,dz);
                h.w.spawnParticle(Particle.FIREWORK,flare,85,.54,.45,.54,.25);
                h.w.spawnParticle(Particle.DUST,flare,125,1.65,1.45,1.65,0,new Particle.DustOptions(x>0?Color.RED:Color.BLUE,2.3f));
                h.w.playSound(flare,Sound.ENTITY_FIREWORK_ROCKET_BLAST,1,1.2f);
            }
            celebrateUntil=h.t+60;begin=resumeAt(h.t);scoreboard();
            for(Player p:team)p.sendTitle(won(score,other)?"§6"+(score>other?"RED WINS":"BLUE WINS"):x>0?"§cRED GOAL!":"§bBLUE GOAL!",tally(),2,50,6);
            velocity.zero();l=h.at(cx,.6,0);
        }else{
            if(Math.abs(x)>=29.6){velocity.setX(-velocity.getX());l.setX(cx+.5+Math.copySign(29.4,x));}
            if(Math.abs(z)>20){velocity.setZ(-velocity.getZ());l.setZ(.5+Math.copySign(19.9,z));}
        }
        ball.teleport(l);
        for(Player p:team)h.w.spawnParticle(Particle.DUST,p.getLocation().add(0,.07,0),2,.14,.015,.14,0,new Particle.DustOptions(side.get(p)==0?Color.RED:Color.BLUE,1));
    }
    int goal(){return 4;}
    final CookieRoute route=new CookieRoute();
    final Map<Player,Integer> safe=new HashMap<>();
    final Map<ItemDisplay,Integer> stunned=new HashMap<>();
    void wave(){
        int[] spot=route.next();
        food.add(show(spot[0],spot[2]+.6,spot[1],COOKIE,2.25f,"cookie"));
        for(ItemDisplay b:bots)b.remove();
        bots.clear();stunned.clear();
        for(int j=0;j<=score;j++){
            ItemDisplay b=show(new int[]{2,15,5,-6}[j],.55,new int[]{-21,2,39,23}[j],BLACK_CONCRETE,3.4f,"vacuum");
            bots.add(b);stunned.put(b,h.t+36);
        }
        for(Player p:team){
            p.sendTitle("§6Cookie "+(score+1)+" / 4","§f"+bots.size()+" vacuum"+(score==0?"":"s")+" • search the house",3,33,4);
            p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1.35f);
        }
    }
    void dropCookie(Player p){
        ItemDisplay f=cargo.remove(p);if(f==null)return;
        int[] s=route.current();f.teleport(h.at(cx+s[0],s[2]+.6,s[1]));food.add(f);
    }
    void cookies(){
        for(Player p:team){
            Location l=p.getLocation();
            if(h.t%200==0)brighten(p);
            if(!cargo.containsKey(p)&&LentouRoom.inBasket(l.getX()-cx-.5,l.getY()-100,l.getZ()-.5)
                &&(p.isOnGround()||!l.clone().subtract(0,.15,0).getBlock().isPassable()))basketExit(p);
        }
        if(!food.isEmpty()){
            ItemDisplay f=food.get(0);
            Location spot=f.getLocation();
            if(h.t%6==0)h.w.spawnParticle(Particle.WAX_ON,spot,9,.55,.65,.55,.01);
            for(Player p:team)if(p.getLocation().distanceSquared(spot)<3){
                cargo.put(p,f);food.clear();if(seeker!=null){routeSteps.clear();routeWave=-1;}
                for(Player a:team)h.toast(a,a==p?"Back to the basket!":"Protect "+p.getName());
                break;
            }
        }
        if(!cargo.isEmpty()){
            Player carrier=cargo.keySet().iterator().next();Location l=carrier.getLocation();
            ItemDisplay f=cargo.get(carrier);f.teleport(l.clone().add(0,1.85,0));
            if(LentouRoom.inBasket(l.getX()-cx-.5,l.getY()-100,l.getZ()-.5)&&(carrier.isOnGround()||!l.clone().subtract(0,.15,0).getBlock().isPassable())){
                score++;f.remove();cargo.clear();basketExit(carrier);
                h.w.spawnParticle(Particle.HAPPY_VILLAGER,l,38,1,1,1,.05);
                if(score<goal())wave();else celebrate();
                return;
            }
        }
        for(ItemDisplay bot:bots){
            Location l=bot.getLocation();
            if(h.t%4==0){
                var tr=bot.getTransformation();
                float pulse=(float)Math.sin(h.t*.35+bot.getEntityId());
                tr.getLeftRotation().rotationZ(pulse*(h.t<stunned.getOrDefault(bot,0)?.24f:.052f));
                bot.setInterpolationDuration(4);bot.setInterpolationDelay(0);bot.setTransformation(tr);
            }
            if(h.t<stunned.getOrDefault(bot,0)){h.w.spawnParticle(Particle.ELECTRIC_SPARK,l,3,.3,.3,.3,.02);continue;}
            if(npcCargo!=null&&seeker!=null&&Math.abs(seeker.getLocation().getY()-l.getY())<1.0
                &&l.distanceSquared(seeker.getLocation())<7&&h.w.rayTraceBlocks(l,seeker.getLocation().toVector().subtract(l.toVector()).normalize(),Math.max(.1,l.distance(seeker.getLocation())),FluidCollisionMode.NEVER,true)==null){
                ItemDisplay f=npcCargo;npcCargo=null;int[] s=route.current();f.teleport(h.at(cx+s[0],s[2]+.6,s[1]));food.add(f);routeWave=-1;
                stunned.put(bot,h.t+30);continue;
            }
            Player victim=team.stream().filter(p->safe.getOrDefault(p,0)<=h.t)
                .min(Comparator.comparingDouble(p->l.distanceSquared(p.getLocation())-(cargo.containsKey(p)?80:0))).orElse(null);
            if(npcCargo!=null&&seeker!=null&&(victim==null||l.distanceSquared(seeker.getLocation())<l.distanceSquared(victim.getLocation())+80)){
                chase(bot,l,seeker.getLocation(),.43+score*.055);continue;
            }
            if(victim==null)continue;
            Vector delta=victim.getLocation().clone().add(0,.55,0).toVector().subtract(l.toVector());
            if(delta.lengthSquared()<5.4&&Math.abs(delta.getY())<1.05&&l.getBlock().isPassable()&&l.clone().add(delta.clone().multiply(.5)).getBlock().isPassable()&&
                (delta.lengthSquared()<.001||h.w.rayTraceBlocks(l,delta.clone().normalize(),delta.length(),FluidCollisionMode.NEVER,true)==null)){
                boolean lost=cargo.containsKey(victim);dropCookie(victim);
                h.travel(victim,spawn(victim));safe.put(victim,h.t+55);
                victim.sendTitle("§cCaught",lost?"Cookie back at its hiding place":"Back in the kitchen!",1,20,3);
            }else{
                chase(bot,l,victim.getLocation(),.43+score*.055);
            }
        }
    }
    final Map<Integer,int[]> paths=new HashMap<>();
    void chase(Entity bot,Location l,Location goal,double speed){
        if(h.t%80==0&&paths.size()>12)paths.clear();
        int x=l.getBlockX()-cx,z=l.getBlockZ();
        int here=LentouRoom.nearest(x,z),to=LentouRoom.nearest(goal.getBlockX()-cx,goal.getBlockZ());
        if(paths.size()>36)paths.clear();
        var costs=paths.computeIfAbsent(to,LentouRoom::distances);
        int best=here;
        for(int n:LentouRoom.neighbors(here))
            if(n>=0&&costs[n]>=0&&(costs[best]<0||costs[n]<costs[best]))best=n;
        if(costs[best]<0)return;
        boolean machine=bot instanceof ItemDisplay;
        Location target=h.at(cx+LentouRoom.x(best),machine?.55:0,LentouRoom.z(best));
        if(best==here&&here==to&&goal.getBlockX()-cx==LentouRoom.x(here)&&goal.getBlockZ()==LentouRoom.z(here)){
            target.setX(goal.getX());target.setZ(goal.getZ());
        }
        Vector step=target.toVector().subtract(l.toVector());
        if(step.lengthSquared()<.0001)return;
        Location next=l.clone().add(step.clone().normalize().multiply(Math.min(step.length(),speed)));
        if(Math.hypot(step.getX(),step.getZ())>.01)next.setDirection(step.clone().setY(0));
        if(machine){
            boolean vertical=Math.abs(step.getY())>.1;
            next.setPitch(vertical?(step.getY()>0?-55:55):(float)(4*Math.sin(h.t*.42)));
            if(h.t%4==0)h.w.spawnParticle(vertical?Particle.ELECTRIC_SPARK:Particle.CLOUD,l,2,.14,.04,.14,.005);
        }
        bot.teleport(next);
    }
    void brighten(Player p){
        p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION,12000,0,false,false,false));
    }
    void unlight(Player p){if(type==1)p.removePotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION);}
    void basketExit(Player p){
        h.travel(p,h.at(cx+4,0,31));safe.put(p,h.t+45);
        h.w.spawnParticle(Particle.HAPPY_VILLAGER,p.getLocation().add(0,.8,0),12,.35,.45,.35,.01);
        h.toast(p,"Basket exit • back to the kitchen!");
    }
    void kitchenDecor(){
        // Apply in old worlds too. Invisible ceiling lights and a lighted basket entrance.
        for(int x=-45;x<=45;x+=9)for(int z=-45;z<=45;z+=9){
            var b=h.w.getBlockAt(cx+x,106,z);
            if(b.getType().isAir())b.setBlockData(Bukkit.createBlockData("minecraft:light[level=15]"),false);
        }
        for(int y=0;y<4;y++){
            var b=h.w.getBlockAt(cx+4,100+y,18);
            if(b.getType().isAir()&&b.getRelative(org.bukkit.block.BlockFace.NORTH).getType().isSolid())
                b.setBlockData(Bukkit.createBlockData("minecraft:ladder[facing=south,waterlogged=false]"),false);
        }
        for(int dx:new int[]{-3,3}){
            var lantern=show(4+dx,4.65,25,LANTERN,1.1f,null);
            lantern.setBrightness(new Display.Brightness(15,15));
        }
        var sign=h.w.spawn(h.at(cx+4,5.8,25),TextDisplay.class);
        sign.setText("§6§lCOOKIE BASKET\n§fLand inside • automatic exit");sign.setBillboard(Display.Billboard.CENTER);
        sign.setBrightness(new Display.Brightness(15,15));sign.setPersistent(false);parts.add(sign);
        for(int[] pos:new int[][]{{-40,2,31},{38,2,34},{-25,2,-36},{32,2,-34}}){
            if(h.w.getBlockAt(cx+pos[0],100+pos[1],pos[2]).isPassable()){
                var lamp=show(pos[0],pos[1],pos[2],GLOWSTONE,.85f,null);
                lamp.setBrightness(new Display.Brightness(15,15));
            }
        }
    }
    int feast;
    void celebrate(){
        feast=h.t+90;
        for(var b:bots)b.remove();bots.clear();
        int i=0;
        for(Player p:team){
            Location l=h.at(cx+3+(i%3)*1.0,0,31+(i/3)*1.0);h.travel(p,l);i++;
            p.playSound(l,Sound.ENTITY_PLAYER_LEVELUP,1,1.35f);p.sendTitle("§6Cookie feast!","§fFour cookies saved",4,55,8);
        }
        for(var bot:helpers)bot.teleport(h.at(cx+3+(i%3)*1.0,0,31+(i++/3)*1.0));
        for(int j=0;j<i;j++)food.add(show(3+(j%3)*1.0,.5,31+(j/3)*1.0,COOKIE,.9f,"cookie"));
    }
    void feastTick(){
        if(h.t>=feast){finish(true);return;}
        for(var f:food){
            Location l=f.getLocation();l.setY(100.48+.15*Math.sin(h.t*.48));f.teleport(l);
            if(h.t%6==0)h.w.spawnParticle(Particle.ITEM,l,6,.16,.13,.15,.035,new ItemStack(COOKIE));
        }
        if(h.t%10==0){
            h.w.playSound(h.at(cx+4,1,21),Sound.ENTITY_GENERIC_EAT,.75f,1.35f);
            h.w.spawnParticle(Particle.FIREWORK,h.at(cx+4,2,21),42,2,.8,.7,.06);
        }
    }
    String cookieHint(Player p){
        String msg=score+"/4 • "+bots.size()+" vac • ";
        if(cargo.containsKey(p))return msg+"Climb the basket steps and land inside";
        if(!cargo.isEmpty())return msg+"Protect "+cargo.keySet().iterator().next().getName();
        if(npcCargo!=null)return msg+"Protect the AI cookie carrier";
        if(food.isEmpty())return msg+"Delivered!";
        int[] spot=route.current();
        return msg+(spot[1]>2?(spot[0]<0?"West high shelf":"South worktop"):(spot[0]<0?"West tabletop":"North worktop"))+" • climb the wooden ladder";
    }
    final List<LivingEntity> helpers=new ArrayList<>();
    final Map<LivingEntity,Integer> npcSide=new HashMap<>(),npcPower=new HashMap<>(),npcBurst=new HashMap<>(),npcKick=new HashMap<>(),npcThaw=new HashMap<>(),npcImmune=new HashMap<>();
    final Set<LivingEntity> npcFrozen=new HashSet<>();
    LivingEntity hunterBot;
    final List<String> nicknames=new ArrayList<>(List.of("Miso","Pippin","Juniper","Waffles","Nori","Bramble","Taro","Pebble","Mochi","Clover","Sprout","Biscuit","Poppy","Marble"));
    int frozenTotal(){return frozen.size()+npcFrozen.size();}
    int runnerTotal(){return team.size()+helpers.size()-1;}
    Location hunterLocation(){return hunterBot!=null?hunterBot.getLocation():hunter.getLocation();}
    void addBots(){
        Collections.shuffle(nicknames);
        int red=(int)side.values().stream().filter(v->v==0).count(),blue=team.size()-red;
        while(team.size()+helpers.size()<max[type]){
            int s=red<=blue?0:1;addBot(s);if(s==0)red++;else blue++;
        }
    }
    LivingEntity addBot(int sideNo){
        int i=helpers.size();
        int species=new Random().nextInt(7);
        Location l=h.at(cx,0,type==1?33:4);
        LivingEntity m=switch(species){
            case 0->h.actor(l,Fox.class,.91);case 1->h.actor(l,Cat.class,1.15);case 2->h.actor(l,Rabbit.class,1.35);
            case 3->h.actor(l,Wolf.class,.85);case 4->h.actor(l,Pig.class,.75);case 5->h.actor(l,Frog.class,1.1);default->h.actor(l,Chicken.class,1.2);
        };
        m.setCustomName((type==0?(sideNo==0?"§c":"§b"):"§a")+nicknames.get(i%nicknames.size())+" §7[AI]");m.setCustomNameVisible(true);
        helpers.add(m);parts.add(m);npcSide.put(m,sideNo);m.teleport(botHome(i));return m;
    }
    Location botHome(int i){
        LivingEntity m=helpers.get(i);int sideNo=npcSide.get(m),d=sideNo==0?-1:1;
        int role=0;for(int n=0;n<i;n++)if(npcSide.get(helpers.get(n))==sideNo)role++;
        return type==3?arenaSpawn(team.size()+i):type==0?h.at(cx+d*(role==2?24:11),0,-10+role*7):type==1?h.at(cx+2+i,0,35):
            h.at(cx+(m==hunterBot?-20:17),0,m==hunterBot?5:-9+i*5);
    }
    double boost(LivingEntity m,double base,boolean useful){
        if(useful&&h.t>=npcPower.getOrDefault(m,0)){
            npcPower.put(m,h.t+Hop.cooldown(m.getType().name())+28);npcBurst.put(m,h.t+14);
            Particle particle=switch(m.getType()){case FOX->Particle.PORTAL;case RABBIT->Particle.CHERRY_LEAVES;case FROG->Particle.SPLASH;case WOLF->Particle.SNOWFLAKE;case PIG->Particle.WAX_ON;case CAT->Particle.CRIT;default->Particle.CLOUD;};
            h.w.spawnParticle(particle,m.getLocation().add(0,.3,0),10,.25,.2,.25,.02);
        }
        return base*(h.t<npcBurst.getOrDefault(m,0)?switch(m.getType()){case FOX->1.8;case WOLF->1.65;case RABBIT,FROG->1.5;default->1.35;}:1);
    }
    void walk(LivingEntity bot,Location dest,double speed){
        Location loc=bot.getLocation();Vector dir=dest.toVector().subtract(loc.toVector()).setY(0);
        if(dir.lengthSquared()<.04)return;
        dir.normalize().multiply(speed);
        for(double theta:new double[]{0,.75,-.75,1.55,-1.55}){
            Vector step=dir.clone().rotateAroundY(theta);
            Location next=loc.clone().add(step);
            if(Math.abs(next.getX()-cx-.5)>29||Math.abs(next.getZ()-.5)>19)continue;
            // Hopping pets can vault low obstacles during their power burst,
            // while foxes/wolves use a quick horizontal dash.
            boolean hopping=h.t<npcBurst.getOrDefault(bot,0)&&switch(bot.getType()){case RABBIT,FROG,CAT,CHICKEN->true;default->false;};
            if(!next.getBlock().isPassable()){
                if(!hopping)continue;
                next.add(0,1,0);if(!next.getBlock().isPassable())continue;
            }else if(next.clone().subtract(0,.2,0).getBlock().isPassable()){
                Location down=next.clone().subtract(0,1,0);
                if(down.getBlock().isPassable()&&!down.clone().subtract(0,.2,0).getBlock().isPassable())next=down;
                else continue;
            }
            next.setDirection(step);bot.teleport(next);return;
        }
    }
    void soccerAI(){
        for(int j=0;j<helpers.size();j++){
            LivingEntity m=helpers.get(j);Location l=m.getLocation(),home=botHome(j),target=ball.getLocation();
            int d=npcSide.get(m)==0?1:-1;
            double distance=l.distanceSquared(target);
            if(distance<4&&target.getY()<102.2&&h.t>=npcKick.getOrDefault(m,0)){
                Location goal=h.at(cx+d*31,.6,Math.sin(h.t*.09+j)*2.7);
                velocity=goal.toVector().subtract(target.toVector()).normalize().multiply(1.2).setY(.20);
                npcKick.put(m,h.t+22);h.w.playSound(l,Sound.ENTITY_SLIME_JUMP,.65f,1.25f);
            }
            LivingEntity closest=helpers.stream().filter(a->npcSide.get(a).equals(npcSide.get(m))).min(Comparator.comparingDouble(a->a.getLocation().distanceSquared(target))).orElse(m);
            if(m==closest||distance<29)walk(m,target.clone().add(velocity.clone().setY(0).multiply(1.7)),boost(m,.32,distance>8));
            else{home.setZ(Math.clamp(target.getZ()*.48+home.getZ()*.6,-17,17));walk(m,home,.28);}
        }
    }
    List<Entity> runners(){
        List<Entity> list=new ArrayList<>();
        for(Player p:team)if(p!=hunter)list.add(p);
        for(LivingEntity m:helpers)if(m!=hunterBot)list.add(m);
        return list;
    }
    boolean ice(Entity e){return e instanceof Player p?frozen.contains(p):npcFrozen.contains(e);}
    void freezeAI(){
        Location threat=hunterLocation();List<Entity> runners=runners();
        if(hunterBot!=null){
            Entity target=runners.stream().filter(a->!ice(a)).min(Comparator.comparingDouble(a->a.getLocation().distanceSquared(threat))).orElse(null);
            if(target!=null)walk(hunterBot,target.getLocation(),boost(hunterBot,.38,true));
        }
        for(LivingEntity m:helpers)if(m!=hunterBot&&!npcFrozen.contains(m)){
            Location l=m.getLocation();Location dest=h.at(cx+22*Math.sin(h.t*.013+m.getEntityId()),0,15*Math.cos(h.t*.017+m.getEntityId()));
            Entity rescue=runners.stream().filter(this::ice).min(Comparator.comparingDouble(a->a.getLocation().distanceSquared(l))).orElse(null);
            if(rescue!=null)dest=rescue.getLocation();
            if(l.distanceSquared(threat)<36){
                Vector away=l.toVector().subtract(threat.toVector()).setY(0);
                if(away.lengthSquared()>.01)dest=l.clone().add(away.normalize().rotateAroundY(.25*Math.sin(h.t*.05)).multiply(12));
                dest.setX(Math.clamp(dest.getX(),cx-27,cx+27));dest.setZ(Math.clamp(dest.getZ(),-17,17));
            }
            walk(m,dest,boost(m,.32,l.distanceSquared(threat)<80||rescue!=null));
        }
    }
    void tag(){
        Location threat=hunterLocation();List<Entity> runners=runners();
        for(Entity e:runners){
            Location l=e.getLocation();
            if(ice(e)){
                h.w.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,.5,0),5,.35,.5,.35,.02);
                boolean help=runners.stream().anyMatch(a->a!=e&&!ice(a)&&a.getLocation().distanceSquared(l)<4);
                if(e instanceof Player p){
                    int progress=help?thaw.getOrDefault(p,0)+2:0;thaw.put(p,progress);
                    if(progress>=40){frozen.remove(p);until.put(p,h.t+60);p.sendTitle("§bFree!","3 seconds of protection",1,25,4);}
                }else if(e instanceof LivingEntity m){
                    int progress=help?npcThaw.getOrDefault(m,0)+2:0;npcThaw.put(m,progress);
                    if(progress>=40){npcFrozen.remove(m);npcImmune.put(m,h.t+60);m.setGlowing(false);}
                }
            }else if(threat.distanceSquared(l)<1.9){
                if(e instanceof Player p&&until.getOrDefault(p,0)<=h.t){frozen.add(p);thaw.put(p,0);p.sendTitle("§bFrozen","A teammate can thaw you",1,35,5);}
                else if(e instanceof LivingEntity m&&!(m instanceof Player)&&npcImmune.getOrDefault(m,0)<=h.t){npcFrozen.add(m);npcThaw.put(m,0);m.setGlowing(true);}
            }
        }
        h.w.spawnParticle(Particle.FLAME,threat.add(0,1,0),5,.1,.1,.1,.01);
    }
    void aiTick(){if(type==0)soccerAI();else if(type==1)cookieAI();else freezeAI();}
    LivingEntity seeker;ItemDisplay npcCargo;
    final Deque<Location> routeSteps=new ArrayDeque<>();
    int routeWave=-1;
    void planCookie(boolean returning){
        routeSteps.clear();int[] spot=route.current();
        List<int[]> path=LentouRoom.cookiePath(spot,returning,seeker.getLocation().getBlockX()-cx,seeker.getLocation().getBlockZ());
        for(int[] pt:path)routeSteps.add(h.at(cx+pt[0],pt[1],pt[2]));
    }
    void cookieAI(){
        if(seeker==null||!helpers.contains(seeker))seeker=helpers.get(0);
        if(routeWave!=score){routeWave=score;routeSteps.clear();npcCargo=null;seeker.teleport(h.at(cx+4,0,33));planCookie(false);}
        boolean fetch=cargo.isEmpty()&&(!food.isEmpty()||npcCargo!=null);
        if(fetch){
            if(!routeSteps.isEmpty()){
                Location l=seeker.getLocation(),target=routeSteps.peek();Vector delta=target.toVector().subtract(l.toVector());
                double speed=boost(seeker,.35,delta.lengthSquared()>.5);
                if(delta.length()<=speed){seeker.teleport(target);routeSteps.remove();}
                else{Location next=l.add(delta.normalize().multiply(speed));if(Math.abs(delta.getY())<.8)next.setDirection(delta);seeker.teleport(next);}
            }else if(npcCargo==null&&!food.isEmpty()){
                ItemDisplay f=food.get(0);
                if(seeker.getLocation().distanceSquared(f.getLocation())<3){
                    npcCargo=f;food.clear();planCookie(true);for(Player p:team)h.toast(p,"Protect "+seeker.getCustomName()+" • carrying the cookie!");
                }
            }else if(npcCargo!=null){
                npcCargo.remove();npcCargo=null;score++;seeker.teleport(h.at(cx+4,0,31));if(score<goal())wave();else celebrate();return;
            }
            if(npcCargo!=null)npcCargo.teleport(seeker.getLocation().add(0,1.4,0));
        }
        for(LivingEntity m:helpers){
            if(m==seeker)continue;
            ItemDisplay vacuum=bots.stream().min(Comparator.comparingDouble(v->v.getLocation().distanceSquared(m.getLocation()))).orElse(null);
            if(vacuum==null)continue;
            if(m.getLocation().distanceSquared(vacuum.getLocation())<7&&h.t>=npcImmune.getOrDefault(m,0)){
                stunned.put(vacuum,h.t+32);npcImmune.put(m,h.t+95);
                h.w.spawnParticle(Particle.ELECTRIC_SPARK,vacuum.getLocation(),10,.3,.3,.3,.02);
            }
            chase(m,m.getLocation(),vacuum.getLocation(),boost(m,.32,true));
        }
    }
    void tick(){
        if(done)return;
        if(team.isEmpty()){finish(false);return;}
        if(type==3){
            if(h.t>=begin)brawl.tick();
            else if(h.t%20==0)for(Player p:team)p.sendTitle("§d"+((begin-h.t+19)/20),"§fFind chests • right-click to loot",0,18,2);
            return;
        }
        if(type==0){
            if(celebrateUntil>0){
                if(h.t<celebrateUntil){
                    if((celebrateUntil-h.t)%20==0)h.plaza.burst(h.at(cx,8,(celebrateUntil-h.t==40)?-9:9));
                    return;
                }
                if(won(score,other)){finish(true);return;}
                celebrateUntil=0;
                for(Player p:team)h.travel(p,spawn(p));
                for(int j=0;j<helpers.size();j++)helpers.get(j).teleport(botHome(j));
                scoreboard();
            }
            if(h.t%10==0||h.t==begin)scoreboard();
            if(begin-h.t==40||begin-h.t==20)for(Player p:team)p.sendTitle("§e"+((begin-h.t)/20),tally(),0,16,3);
        }else if(h.t%10==0){
            int seconds=Math.max(0,(end-Math.max(h.t,begin)+19)/20);
            String line=type==0?"§cRED "+score+"    §9BLUE "+other:type==1?"§6"+score+" / 4 cookies":"§b"+frozenTotal()+" / "+runnerTotal()+" frozen";
            for(var board:clocks)board.setText("§f§l"+String.format("%d:%02d",seconds/60,seconds%60)+"\n"+line);
        }
        if(h.t<begin)return;
        if(feast>0){feastTick();return;}
        if(type==2&&h.t%6==0)for(int s:new int[]{-1,1})h.w.spawnParticle(Particle.SNOWFLAKE,h.at(cx,6,12*s),40,11,2,3,.017);
        for(Player p:team){
            Location l=p.getLocation();
            if(Math.abs(l.getX()-cx-.5)>(type==1?70:32)||Math.abs(l.getZ()-.5)>(type==1?70:22)||l.getY()<99||l.getY()>(type==1?186:109))h.travel(p,spawn(p));
        }
        if(!helpers.isEmpty())aiTick();
        if(type==0)soccer();else if(type==1)cookies();else tag();
        if(feast==0&&type!=0&&h.t%20==0)for(Player p:team)h.toast(p,type==1?cookieHint(p):p==hunter?"Touch runners":"Stand beside ice for 2s");
        if(feast==0&&(h.t>=end||type==2&&frozenTotal()>=runnerTotal()))finish(true);
    }
    void leave(Player p){
        unlight(p);int oldSide=side.getOrDefault(p,0);team.remove(p);side.remove(p);frozen.remove(p);dropCookie(p);h.users.get(p).match=null;
        if(type==3){brawl.leave(p);return;}
        if(!team.isEmpty()){
            LivingEntity replacement=addBot(oldSide);
            if(type==2&&hunter==p){hunter=null;hunterBot=replacement;}
            replacement.teleport(botHome(helpers.indexOf(replacement)));
        }
    }
    void finish(boolean reward){
        done=true;live.remove(this);for(Entity d:parts)d.remove();
        for(Player p:team){
            unlight(p);boolean win=type==3?brawl.winner==p:type==0?(side.get(p)==0?score>other:other>score):type==1?score>=goal():(p==hunter)==(frozenTotal()>=runnerTotal());
            h.users.get(p).match=null;h.exit(p);Location back=entrance(type);back.setYaw(180);h.travel(p,back);h.bar(p);p.getInventory().setHeldItemSlot(0);h.pet(p,h.users.get(p));
            if(training){p.sendTitle("§6Practice complete",type==3?"Starfall complete":type==2?frozenTotal()+" / "+runnerTotal()+" frozen":type==0?tally():score+" / 4 delivered",3,45,5);continue;}
            h.life.fun(p);if(reward){if(win)h.life.win(p,type);int earned=win?25:10;h.earn(p,earned);p.sendTitle(win?"§6Victory":"§bRound over",(type==0?tally()+" §f• ":"")+"+"+earned+" Acorns",3,45,5);}
            else h.toast(p,"Match ended • too few players");
        }
    }
 }
}


