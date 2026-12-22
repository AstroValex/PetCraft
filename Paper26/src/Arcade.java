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
 LivingEntity referee;TextDisplay pitchBoard;
 final LivingEntity[] hosts=new LivingEntity[4];
 LivingEntity nova;Location novaHome;int novaWave;
 final ItemDisplay[] trophies=new ItemDisplay[4];
 boolean joinHost(Player p,Entity target){
    if(target==referee){queue(p,0);return true;}
    for(int i=1;i<names.length;i++)if(target==hosts[i]||i==3&&target==nova){queue(p,i);return true;}
    return false;
 }
 void setup(){
    // Game hosts are dressed-up animals using the same wardrobe cosmetics players can wear.
    Location rl=h.at(-29,0,0);rl.setYaw(-90);
    referee=h.bots.spawn(rl,"§eCoach Sunny • join Pawball","WOLF",3,Hop.look("Sky bow","Cozy hoodie","Champion medal"),1.5f);h.props.add(referee);
    pitchBoard=h.w.spawn(h.at(-29,3,0),TextDisplay.class);pitchBoard.setBillboard(Display.Billboard.CENTER);pitchBoard.setPersistent(false);h.props.add(pitchBoard);
    var scale=pitchBoard.getTransformation();scale.getScale().set(1.7f);pitchBoard.setTransformation(scale);
    for(int i=1;i<3;i++){
        int x=h.land.gx(i);
        Location hl=h.at(x,0,14);
        LivingEntity host=hosts[i]=i==1
            ?h.bots.spawn(hl,"§6Chef Crumble","PIG",0,Hop.look("Sugar chef","Polka bowtie"),1.6f)
            :h.bots.spawn(hl,"§bCoach Flurry","FOX",1,Hop.look("Pompom beanie","Ski goggles","Polar parka"),1.6f);
        h.props.add(host);
        var prize=trophies[i]=h.w.spawn(h.at(x-1,1,15),ItemDisplay.class);
        var token=new ItemStack(new Material[]{SLIME_BALL,COOKIE,BLUE_ICE}[i]);
        if(i<2){var meta=token.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft",i==0?"football":"cookie"));token.setItemMeta(meta);}
        prize.setItemStack(token);prize.setPersistent(false);prize.setTeleportDuration(2);h.props.add(prize);
        boards[i]=h.w.spawn(h.at(x,4,14),TextDisplay.class);
        boards[i].setPersistent(false);boards[i].setBillboard(Display.Billboard.CENTER);h.props.add(boards[i]);
        boards[i].setBackgroundColor(Color.fromARGB(235,19,32,47));boards[i].setBrightness(new Display.Brightness(15,15));var tr=boards[i].getTransformation();tr.getScale().set(1.65f);boards[i].setTransformation(tr);
    }
    // a crowd of animal fans along both sidelines of the pitch; they jump up when someone scores
    // fans sit in little groups across the three bench rows on both sides (some stand and cheer)
    fans.clear();fanBase.clear();
    Random rng=new Random(7);
    for(int side:new int[]{-1,1}){
        int x=-89;
        while(x<-38){
            int row=rng.nextInt(3),size=2+rng.nextInt(3),z=side*(23+row*2),y=100+row*2;
            for(int k=0;k<size&&x<-37;k++){
                double fx=x+.5+rng.nextDouble()*.3;boolean stand=rng.nextInt(4)==0;
                Location fl=new Location(h.w,fx,y+(stand?.5:.5),z+.5,side<0?0:180,0);
                LivingEntity fan=h.bots.spawn(fl,"Fan");fan.setCustomNameVisible(false);h.bots.hold(fan,stand?"idle":"sit");
                h.props.add(fan);fans.add(fan);fanBase.add(fl.getY());
                x+=1+rng.nextInt(2);
            }
            x+=3+rng.nextInt(6);   // a gap before the next group
        }
    }
    Location gl=h.at(Carnival.GX+4,0,Carnival.GZ-14);gl.setYaw(180);   // right by the tunnel entrance so you see Nova first
    nova=h.bots.spawn(gl,"§dNova the Star Fox","FOX",1,Hop.look("Astral tiara","Starweaver robes","Comet cape"),1.5f);
    h.props.add(nova);
    boards[3]=h.w.spawn(h.at(Carnival.GX+4,3.6,Carnival.GZ-14),TextDisplay.class);boards[3].setPersistent(false);
    boards[3].setBillboard(Display.Billboard.CENTER);boards[3].setBrightness(new Display.Brightness(15,15));h.props.add(boards[3]);
 } 
 /** Nova turns to whoever comes near, waves when they arrive, and her crystals sparkle. */
 final List<LivingEntity> fans=new ArrayList<>();final List<Double> fanBase=new ArrayList<>();int fansCheer;
 /** Fans bob along all the time and leap and spin when a goal goes in. */
 void fanTick(){
    exhibition();
    if(fans.isEmpty()||h.t%2!=0)return;
    boolean cheer=h.t<fansCheer;
    Location focus=demoBall!=null&&demoBall.isValid()?demoBall.getLocation():null;
    for(int i=0;i<fans.size();i++){LivingEntity f=fans.get(i);if(!f.isValid())continue;
        Location l=f.getLocation();double base=fanBase.get(i);
        double up=cheer?Math.abs(Math.sin(h.t*.35+i*1.7))*.8:((h.t/2+i*13)%90==0?.4:0);
        l.setY(base+up);
        if(focus!=null&&h.t%10==i%10){double yaw=Math.toDegrees(Math.atan2(-(focus.getX()-l.getX()),focus.getZ()-l.getZ()));
            double home=l.getZ()<0?0:180;double d=((yaw-home+540)%360)-180;l.setYaw((float)(home+Math.max(-50,Math.min(50,d))));}
        if(cheer&&i%3==0)l.setYaw(l.getYaw()+18);
        f.teleport(l);
        if(cheer&&h.t%14==i%14)h.w.spawnParticle(i%2==0?Particle.NOTE:Particle.HEART,l.clone().add(0,1.2,0),1,.2,.2,.2,1);
    }
 }
 // ------------------------------------------------------------ exhibition match when nobody is playing
 final List<LivingEntity> demoBots=new ArrayList<>();ItemDisplay demoBall;TextDisplay demoBoard;
 double dbx,dbz,dvx,dvz;int demoRed,demoBlue,demoResetAt=-1;
 static final double PX0=-94,PX1=-33,PZ=20;
 boolean demoWanted(){
    for(Match m:live)if(m.type==0)return false;
    for(Player p:h.users.keySet())if(p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(-63,0,0))<90*90)return true;
    return false;
 }
 void demoStop(){for(LivingEntity b:demoBots)b.remove();demoBots.clear();if(demoBall!=null)demoBall.remove();demoBall=null;if(demoBoard!=null)demoBoard.remove();demoBoard=null;}
 void exhibition(){
    if(h.t%20==0&&!demoWanted()){if(!demoBots.isEmpty())demoStop();return;}
    if(demoBots.isEmpty()){
        if(h.t%20!=0||!demoWanted()||!h.w.isChunkLoaded(-63>>4,0))return;
        String[] names={"Pip","Clover","Juniper","Mochi","Sprout","Nori"};
        for(int k=0;k<6;k++){boolean red=k<3;Location l=new Location(h.w,red?-75+k*3:-52+(k-3)*-3,100,(k%3-1)*7,red?-90:90,0);
            LivingEntity b=h.bots.spawn(l,(red?"§c":"§9")+names[k]);b.setCustomNameVisible(true);demoBots.add(b);h.props.add(b);}
        ItemStack ball=new ItemStack(SLIME_BALL);var meta=ball.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft","football"));ball.setItemMeta(meta);
        demoBall=h.w.spawn(h.at(-63.5,.3,0),ItemDisplay.class,e->{e.setPersistent(false);e.setTeleportDuration(1);});demoBall.setItemStack(ball);
        {var tr=demoBall.getTransformation();tr.getScale().set(.9f);demoBall.setTransformation(tr);}h.props.add(demoBall);
        demoBoard=h.w.spawn(h.at(-64,9,0),TextDisplay.class,e->{e.setPersistent(false);e.setBillboard(Display.Billboard.CENTER);e.setBrightness(new Display.Brightness(15,15));});
        {var tr=demoBoard.getTransformation();tr.getScale().set(2.2f);demoBoard.setTransformation(tr);}h.props.add(demoBoard);
        dbx=-63;dbz=0;dvx=0;dvz=0;demoRed=0;demoBlue=0;
    }
    // ball
    if(demoResetAt>0){if(h.t>=demoResetAt){demoResetAt=-1;dbx=-63;dbz=0;dvx=0;dvz=0;}}
    else{
        dbx+=dvx;dbz+=dvz;dvx*=.95;dvz*=.95;
        if(Math.abs(dbz)>PZ){dbz=Math.signum(dbz)*PZ;dvz=-dvz*.7;}
        boolean inGoal=Math.abs(dbz)<3.4;
        if(dbx<PX0||dbx>PX1){
            if(inGoal){boolean redScored=dbx>PX1;if(redScored)demoRed++;else demoBlue++;
                fansCheer=h.t+80;demoResetAt=h.t+60;
                h.w.spawnParticle(Particle.FIREWORK,h.at(dbx,1.5,dbz),60,1,1,1,.2);h.w.playSound(h.at(dbx,1,dbz),Sound.ENTITY_FIREWORK_ROCKET_TWINKLE,2,1);
                for(Player p:h.users.keySet())if(p.getLocation().distanceSquared(h.at(-63,0,0))<70*70)p.sendTitle("",redScored?"§c§lRED SCORES! §f"+demoRed+" - "+demoBlue:"§9§lBLUE SCORES! §f"+demoRed+" - "+demoBlue,2,30,8);
            }else{dbx=Math.max(PX0,Math.min(PX1,dbx));dvx=-dvx*.7;}
        }
    }
    if(demoBall!=null&&demoBall.isValid())demoBall.teleport(h.at(dbx,.25+Math.min(.8,Math.hypot(dvx,dvz)*.6),dbz));
    if(demoBoard!=null&&h.t%10==0)demoBoard.setText("§e§lEXHIBITION MATCH\n§c§lRED "+demoRed+"  §f-  §9§l"+demoBlue+" BLUE\n§7talk to Coach Sunny to play for real");
    // players: the closest on each team chases the ball, the others hold a shape around it
    for(int team=0;team<2;team++){
        LivingEntity chaser=null;double best=1e9;
        for(int k=team*3;k<team*3+3;k++){if(k%3==2)continue;LivingEntity b=demoBots.get(k);double d=b.getLocation().distanceSquared(h.at(dbx,0,dbz));if(d<best){best=d;chaser=b;}}
        for(int k=team*3;k<team*3+3;k++){LivingEntity b=demoBots.get(k);if(!b.isValid())continue;
            Location l=b.getLocation();double tx,tz;
            int slot=k%3;double mid=(PX0+PX1)/2,goal=team==0?PX0+2:PX1-2;
            if(demoResetAt>0){tx=mid+(team==0?-1:1)*(slot==1?14:6);tz=(slot-1)*7;}                       // back to their own half for kick-off
            else if(b==chaser){tx=dbx+(team==0?-.6:.6);tz=dbz;}
            else if(slot==2){tx=goal+(dbx-goal)*.35;tz=Math.max(-PZ+2,Math.min(PZ-2,dbz*.4));}            // the keeper-ish defender stays home
            else{tx=team==0?Math.max(PX0+4,Math.min(dbx-5-slot*3,mid+12)):Math.min(PX1-4,Math.max(dbx+5+slot*3,mid-12));
                tz=Math.max(-PZ+2,Math.min(PZ-2,dbz*.5+(slot==0?-6:6)));}
            double dx=tx-l.getX()+.5,dz=tz-l.getZ()+.5,d=Math.hypot(dx,dz),sp=b==chaser?.24:.14;
            if(d>.15){l.add(dx/d*Math.min(sp,d),0,dz/d*Math.min(sp,d));l.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz)));}
            b.teleport(l);
            if(b==chaser&&demoResetAt<0&&Math.hypot(l.getX()-.5-dbx,l.getZ()-.5-dbz)<1.1){
                double gx=team==0?PX1+2:PX0-2,gz=(Math.random()-.5)*6,ax=gx-dbx,az=gz-dbz,al=Math.hypot(ax,az),pw=.55+Math.random()*.4;
                dvx=ax/al*pw+(Math.random()-.5)*.25;dvz=az/al*pw+(Math.random()-.5)*.35;
                h.w.playSound(l,Sound.ENTITY_SLIME_JUMP,.6f,1.4f);
            }
        }
    }
 }
 void novaTick(){
    if(nova==null||!nova.isValid()||h.t%3!=0)return;
    if(novaHome==null)novaHome=nova.getLocation().clone();
    Player near=null;double best=81;
    for(Player p:h.users.keySet())if(p.getWorld()==h.w){double d=p.getLocation().distanceSquared(novaHome);if(d<best){best=d;near=p;}}
    Location l=novaHome.clone();
    if(near!=null){l.setDirection(near.getLocation().toVector().subtract(l.toVector()).setY(0));
        if(h.t>=novaWave){novaWave=h.t+(best<16?60:200);h.w.playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,.6f,1.5f);h.w.spawnParticle(Particle.HEART,l.clone().add(0,1.3,0),1,.2,.1,.2,0);}}
    int since=h.t-(novaWave-(best<16?60:200));if(since>=0&&since<12)l.add(0,Math.sin(since*Math.PI/12)*.45,0);
    else if(near==null)l.setYaw(180+(float)(25*Math.sin(h.t*.02)));
    if(Math.abs(l.getYaw()-nova.getLocation().getYaw())>2||Math.abs(l.getY()-nova.getLocation().getY())>.01)nova.teleport(l);
    if(h.t%9==0){
        Location hand=l.clone().add(0,1.1,0).add(l.getDirection().rotateAroundY(-1.2).multiply(.45));
        h.w.spawnParticle(Particle.END_ROD,hand,1,.05,.05,.05,.01);
        h.w.spawnParticle(Particle.DUST,l.clone().add(0,1,0),3,.5,.8,.5,0,new Particle.DustOptions(Color.fromRGB(170,130,255),1));
    }
 }
 Location entrance(int i){return i==0?h.at(-29,0,1):i==3?h.at(Carnival.GX,0,Carnival.GZ-4):h.at(h.land.gx(i),0,17);}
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
        Location rl=referee.getLocation();rl.setYaw(-90+(float)(30*Math.sin(h.t*.03)));referee.setRotation(rl.getYaw(),0);
    }
    schedulePitch();
    novaTick();fanTick();
    if(h.t%10==0)pitchBoard.setText("§a§l"+label(0)+"\n§fRight-click referee • join / leave");
    for(int i=0;i<names.length;i++){
        if(i>0){
        if(h.t%10==0)boards[i].setText("§6§l"+label(i)+"\n§fRight-click the host");
        if(i<3&&h.users.keySet().stream().anyMatch(p->p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(84,0,14))<3600)){
            double phase=h.t*.105+i;Location l=h.at(h.land.gx(i)-1,.48+Math.abs(Math.sin(phase))*1.33,15);
            l.setYaw(h.t*4%360);trophies[i].teleport(l);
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
        slot=pos;type=i;team=members;cx=type==3?BrawlArena.center(slot):type==1?LivingRoom.center(slot):type==0&&!occupied()&&(!training||queues.get(0).isEmpty())?-64:-14000-192*(slot*3+type);
        Collections.shuffle(team);hunter=team.get(0);
        for(int side=0;side<2&&type!=1&&type!=3;side++){
            int z=20*(side==0?-1:1);
            TextDisplay board=clocks[side]=h.w.spawn(h.at(cx, 6,z),TextDisplay.class);
            board.setPersistent(false);board.setBillboard(Display.Billboard.CENTER);board.setLineWidth(250);
            var tr=board.getTransformation();if(type==0){
                board.setSeeThrough(false);board.setDefaultBackground(false);board.setBackgroundColor(Color.fromARGB(255,14,25,48));
                board.setShadowed(true);board.setBrightness(new Display.Brightness(15,15));
            }
            tr.getScale().set(type==0?7f:5f);board.setTransformation(tr);parts.add(board);
        }
        if(type==0)ball=show(0,.6,0,SLIME_BALL,1.6f,"football");
        if(type==1)cookies=new Cookies(this,h);
        for(int n=0;n<team.size();n++)side.put(team.get(n),n%2);
        addBots();
        if(type==2&&!training){
            int chosen=new Random().nextInt(team.size()+helpers.size());
            if(chosen>=team.size()){hunter=null;hunterBot=helpers.get(chosen-team.size());}
            else hunter=team.get(chosen);
            for(int j=0;j<helpers.size();j++)helpers.get(j).teleport(botHome(j));
        }
        begin=h.t+80;end=begin+new int[]{3600,9600,2400,7200}[i];
        for(int n=0;n<team.size();n++){
            Player p=team.get(n);side.put(p,n%2);Hop.Run r=h.users.get(p);
            p.closeInventory();r.queued=-1;r.match=this;r.decor.clear();r.sample.clear();r.home=null;r.flat=false;h.plaza.close(r);r.grid=false;r.mirror=false;r.tryOn=-1;
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING);
            h.travel(p,spawn(p));h.bar(p);p.getInventory().setHeldItemSlot(0);h.pet(p,r);r.recharge=80;r.ready=begin;
            if(type==1){}
            else p.sendTitle("§6"+names[i],type==0?(n%2==0?"Red • score in blue":"Blue • score in red"):type==3?"Quests • random loot • 3 balloons":"You are "+(p==hunter?"the freezer":"a runner"),3,55,5);
        }
        if(type==3){brawl=new Brawl(this,h);brawl.start();}
        if(type==1)cookies.start();
    }
    Cookies cookies;
    Location arenaSpawn(int n){
        int i=n%6;int[] c=BrawlArena.CAMPS[i];double a=BrawlArena.tip(i);
        Location l=h.at(cx+c[0]-Math.cos(a)*4.5,0,c[1]-Math.sin(a)*4.5);
        l.setYaw((float)Math.toDegrees(Math.atan2(Math.cos(a),-Math.sin(a)))+180);return l;
    }
    Location spawn(Player p){
        int n=team.indexOf(p);
        return type==3?arenaSpawn(n):type==0?h.at(cx+(side.get(p)==0?-12:12),0,-9+(n/2)*6):type==1?cookies.spawn(n):h.at(cx+(p==hunter?-20:17),0,p==hunter?5:-9+n*5);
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
        if(type==1){cookies.hit(p);until.put(p,h.t+60);}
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
            h.arcade.fansCheer=h.t+80;
            for(Player p:team)p.sendTitle(won(score,other)?"§6"+(score>other?"RED WINS":"BLUE WINS"):x>0?"§cRED GOAL!":"§bBLUE GOAL!",tally(),2,50,6);
            velocity.zero();l=h.at(cx,.6,0);
        }else{
            if(Math.abs(x)>=29.6){velocity.setX(-velocity.getX());l.setX(cx+.5+Math.copySign(29.4,x));}
            if(Math.abs(z)>20){velocity.setZ(-velocity.getZ());l.setZ(.5+Math.copySign(19.9,z));}
        }
        ball.teleport(l);
        for(Player p:team)h.w.spawnParticle(Particle.DUST,p.getLocation().add(0,.07,0),2,.14,.015,.14,0,new Particle.DustOptions(side.get(p)==0?Color.RED:Color.BLUE,1));
    }
    int goal(){return Cookies.GOAL;}
    void brighten(Player p){}
    void unlight(Player p){}
    int feast;
    void celebrate(){
        feast=h.t+90;
        int i=0;
        int fx=LivingRoom.BASKET_X-1,fz=LivingRoom.BASKET_Z-1;   // everyone piles into the picnic basket to eat
        for(Player p:team){
            Location l=h.at(cx+fx+(i%3)*1.0,0,fz+(i/3)*1.0);h.travel(p,l);i++;
            p.playSound(l,Sound.ENTITY_PLAYER_LEVELUP,1,1.35f);p.sendTitle("§6Cookie feast!","§fFour cookies saved",4,55,8);
        }
        for(var bot:helpers)bot.teleport(h.at(cx+fx+(i%3)*1.0,0,fz+(i++/3)*1.0));
        for(int j=0;j<i;j++)food.add(show(fx+(j%3)*1.0,.5,fz+(j/3)*1.0,COOKIE,.9f,"cookie"));
    }
    void feastTick(){
        if(h.t>=feast){finish(true);return;}
        for(var f:food){
            Location l=f.getLocation();l.setY(100.48+.15*Math.sin(h.t*.48));f.teleport(l);
            if(h.t%6==0)h.w.spawnParticle(Particle.ITEM,l,6,.16,.13,.15,.035,new ItemStack(COOKIE));
        }
        if(h.t%10==0){
            h.w.playSound(h.at(cx+LivingRoom.BASKET_X,1,LivingRoom.BASKET_Z),Sound.ENTITY_GENERIC_EAT,.75f,1.35f);
            h.w.spawnParticle(Particle.FIREWORK,h.at(cx+LivingRoom.BASKET_X,3,LivingRoom.BASKET_Z),42,2,.8,.7,.06);
        }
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
        Location l=h.at(cx,0,type==1?33:4);
        // bots look like real players' animals, cosmetics and all, and are always tagged [BOT]
        LivingEntity m=h.bots.spawn(l,(type==0?(sideNo==0?"§c":"§b"):"§a")+nicknames.get(i%nicknames.size()));
        helpers.add(m);parts.add(m);npcSide.put(m,sideNo);m.teleport(botHome(i));return m;
    }
    Location botHome(int i){
        LivingEntity m=helpers.get(i);int sideNo=npcSide.get(m),d=sideNo==0?-1:1;
        int role=0;for(int n=0;n<i;n++)if(npcSide.get(helpers.get(n))==sideNo)role++;
        return type==3?arenaSpawn(team.size()+i):type==0?h.at(cx+d*(role==2?24:11),0,-10+role*7):type==1?cookies.spawn(team.size()+i):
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
    void aiTick(){if(type==0)soccerAI();else if(type==1)cookies.aiTick();else freezeAI();}
    void tick(){
        if(done)return;
        if(team.isEmpty()){finish(false);return;}
        if(type==1){
            if(h.t<begin){if(h.t%20==0)for(Player p:team)p.sendTitle("§6"+((begin-h.t+19)/20),"§fFind the cookie • land in the picnic basket",0,18,2);cookies.hud();return;}
            if(feast>0){feastTick();return;}
            if(!helpers.isEmpty())cookies.aiTick();
            cookies.tick();return;
        }
        if(type==3){
            if(h.t>=begin)brawl.tick();
            else if(h.t%20==0)for(Player p:team)p.sendTitle("§d"+((begin-h.t+19)/20),"§fLeft-click: search bushes • Right-click: animal power",0,18,2);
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
            if(type==0||type==2)for(Player p:team){
                List<String> lines=new ArrayList<>();
                lines.add("§fTime §e"+String.format("%d:%02d",seconds/60,seconds%60));
                if(type==0){lines.add("§c■ RED §f"+score);lines.add("§9■ BLUE §f"+other);lines.add("§7First to 3 goals");lines.add("§7You are "+(side.getOrDefault(p,0)==0?"§cRED":"§9BLUE"));}
                else{lines.add("§b❄ Frozen §f"+frozenTotal()+" / "+runnerTotal());lines.add(p==hunter?"§bYou are the freezer!":"§fRun! A teammate can thaw you");}
                h.sidebar(p,type==0?"§a§l⚽ PAWBALL":"§b§l❄ FREEZE TAG",lines);
            }
        }
        if(h.t<begin)return;
        if(feast>0){feastTick();return;}
        if(type==2&&h.t%6==0)for(int s:new int[]{-1,1})h.w.spawnParticle(Particle.SNOWFLAKE,h.at(cx,6,12*s),40,11,2,3,.017);
        for(Player p:team){
            Location l=p.getLocation();
            if(Math.abs(l.getX()-cx-.5)>(type==1?70:32)||Math.abs(l.getZ()-.5)>(type==1?70:22)||l.getY()<99||l.getY()>(type==1?186:109))h.travel(p,spawn(p));
        }
        if(!helpers.isEmpty())aiTick();
        if(type==0)soccer();else tag();
        if(feast==0&&type==2&&h.t%20==0)for(Player p:team)h.toast(p,p==hunter?"Touch runners":"Stand beside ice for 2s");
        if(feast==0&&(h.t>=end||type==2&&frozenTotal()>=runnerTotal()))finish(true);
    }
    void leave(Player p){
        int oldSide=side.getOrDefault(p,0);h.clearSidebar(p);if(cookies!=null)cookies.leave(p);team.remove(p);side.remove(p);frozen.remove(p);h.users.get(p).match=null;
        if(type==3){brawl.leave(p);return;}
        if(!team.isEmpty()){
            LivingEntity replacement=addBot(oldSide);
            if(type==2&&hunter==p){hunter=null;hunterBot=replacement;}
            replacement.teleport(botHome(helpers.indexOf(replacement)));
        }
    }
    void finish(boolean reward){
        done=true;live.remove(this);for(Entity d:parts)d.remove();if(cookies!=null)cookies.finish();if(brawl!=null)brawl.end();
        for(Player p:team){
            boolean win=type==3?brawl.winner==p:type==0?(side.get(p)==0?score>other:other>score):type==1?score>=goal():(p==hunter)==(frozenTotal()>=runnerTotal());
            h.users.get(p).match=null;h.clearSidebar(p);h.exit(p);Location back=entrance(type);back.setYaw(180);h.travel(p,back);h.bar(p);p.getInventory().setHeldItemSlot(0);h.pet(p,h.users.get(p));
            if(training){p.sendTitle("§6Practice complete",type==3?"Starfall complete":type==2?frozenTotal()+" / "+runnerTotal()+" frozen":type==0?tally():score+" / 4 delivered",3,45,5);continue;}
            h.life.fun(p);if(reward){if(win)h.life.win(p,type);int earned=win?25:10;h.earn(p,earned);p.sendTitle(win?"§6Victory":"§bRound over",(type==0?tally()+" §f• ":"")+"+"+earned+" Acorns",3,45,5);}
            else h.toast(p,"Match ended • too few players");
        }
    }
 }
}


