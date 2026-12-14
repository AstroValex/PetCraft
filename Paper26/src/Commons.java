package hop;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import static org.bukkit.Material.*;

final class Commons implements CommandExecutor {
 final Hop h;
 Commons(Hop h){this.h=h;}
 int number(Player p){
    if(!h.getConfig().contains(h.k(p)+"door")){
        int n=h.getConfig().getInt("nextDoor");
        h.put(p,"door",n);h.getConfig().set("nextDoor",n+1);
    }
    return 1000+h.stat(p,"door");
 }
 boolean ready(Player p){
    var r=h.users.get(p);
    return r!=null&&h.chosen(p)&&r.match==null&&!r.mirror&&r.ride<0&&!r.surveying;
 }
 public boolean onCommand(CommandSender sender,Command c,String label,String[] args){
    if(!(sender instanceof Player p)||!ready(p)){sender.sendMessage("Return to the island first.");return true;}
    if(args.length==0)pad(p,p,"");
    else if(args.length==1)enter(p,args[0]);else return false;
    return true;
 }
 static int parse(String text){return text.matches("[1-9][0-9]{3,8}")?Integer.parseInt(text):-1;}
 static boolean admission(boolean owner,int locked){return owner||locked==0;}
 void enter(Player p,String code){
    if(!ready(p))return;
    int room=parse(code);
    if(room>=1000)for(Player a:h.users.keySet()){
        if(!h.chosen(a)||number(a)!=room)continue;
        if(!admission(a==p,h.stat(a,"roomLock"))){h.toast(p,"Room locked");return;}
        h.home(p,a);return;
    }
    h.toast(p,"Check the number • owner must be online");
 }
 void pad(Player p,Player target,String digits){
    if(!ready(p)||target==null||!h.users.containsKey(target))return;
    h.begin(p,"Room #"+number(target)+"  ›  "+(digits.isEmpty()?"____":digits));
    for(int i=0;i<10;i++){
        int n=i;
        h.button(p,i==0?13:1+(i-1)%3+9*((i-1)/3),PAPER,"§e"+n,()->pad(p,target,digits.length()<9?digits+n:digits));
    }
    h.button(p,6,NAME_TAG,"§b"+target.getName()+" • #"+number(target),()->pad(p,target,""),"§fTap digits or type /room "+number(target),"§7Your number • "+number(p));
    h.button(p,15,LIME_STAINED_GLASS_PANE,"§aEnter "+digits,()->enter(p,digits));
    h.button(p,14,RED_STAINED_GLASS_PANE,"§cBackspace",()->pad(p,target,digits.substring(0,Math.max(0,digits.length()-1))));
    boolean locked=h.stat(p,"roomLock")==1;
    h.button(p,24,TRIPWIRE_HOOK,locked?"§6Unlock my room":"§6Lock my room",()->{
        h.put(p,"roomLock",locked?0:1);
        if(!locked)h.put(p,"publicHome",0);
        h.saveConfig();pad(p,target,digits);
    },"§fUnlocked rooms accept any visitor by number","§7Locks stop new visits, including invites");
    h.open(p);
 }
 LivingEntity[] guides=new LivingEntity[2];
 int track=6,start,change;
 static final Material[] lights={CYAN_CONCRETE,PURPLE_CONCRETE,PINK_CONCRETE,LIGHT_BLUE_CONCRETE};
 static final int[][] stars={{6,13},{13,6},{13,-6},{6,-13},{-6,-13},{-13,-6},{-13,6},{-6,13}};
 int lit,deadline;
 final java.util.Set<java.util.UUID> helpers=new java.util.HashSet<>();
 static boolean onFloor(Location l,int y){
    double r=Math.hypot(l.getX()-.5,l.getZ()-.5);
    return r>=8&&r<=18.5&&l.getY()>=y-.5&&l.getY()<y+6;
 }
 final java.util.Set<java.util.UUID> team=new java.util.HashSet<>();
 final int[] tune=new int[4];
 int mode,goal,step,show;
 void endGarden(){team.clear();helpers.clear();lit=step=0;}
 void join(Player p,int game){
    if(!ready(p)||!onFloor(p.getLocation(),110)||h.users.get(p).flat||h.festival.active.containsKey(p))return;
    if(team.isEmpty()){
        endGarden();mode=game;deadline=h.t+1200;
        goal=0;while(Integer.bitCount(goal)<4)goal|=1<<(int)(Math.random()*8);
        for(int j=0;j<4;j++)tune[j]=(int)(Math.random()*8);
        show=h.t+90;
    }
    team.add(p.getUniqueId());
    p.sendMessage(mode==0?"§bCollect the four aqua stars. Pink resets your progress!":"§eFace the eight note blocks at Z 10. Repeat the four notes from left (X -3) to right (X 4).");
 }
 void offer(Player p){
    h.begin(p,"Piper • Sky Garden");
    if(team.isEmpty()){
        h.button(p,11,PRISMARINE_CRYSTALS,"§bStar hunt",()->join(p,0),"§fFind four aqua stars • avoid pink");
        h.button(p,15,NOTE_BLOCK,"§eEcho keys",()->join(p,1),"§fRepeat a four-note melody");
    }else{
        h.button(p,13,NETHER_STAR,mode==0?"§bJoin star hunt":"§eJoin echo keys",()->join(p,mode));
        if(team.contains(p.getUniqueId()))h.button(p,22,BARRIER,"§cLeave",()->team.remove(p.getUniqueId()));
    }
    h.open(p);
 }
 void garden(){
    if(team.isEmpty())return;
    team.removeIf(id->{Player p=Bukkit.getPlayer(id);return p==null||!ready(p)||!onFloor(p.getLocation(),110)||h.users.get(p).flat;});
    if(h.t>=deadline||team.isEmpty()){
        for(var id:team)h.toast(Bukkit.getPlayer(id),"Time up • tap Piper to try again");
        endGarden();return;
    }
    for(var id:team){
        Player p=Bukkit.getPlayer(id);Location l=p.getLocation();
        if(mode==1){
            int age=h.t-show,j=age/15;
            if(age<0&&h.t%20==0)h.toast(p,"Find the piano at X 0 Z 10 • listen soon");
            if(age>=0&&j<4&&age%15<5){
                int key=tune[j];Location pos=h.at(key-3,11.1,10);
                p.spawnParticle(Particle.END_ROD,pos,12,.12,.18,.12,.012);
                p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HARP,.8f,Nest.pitch(new int[]{0,2,4,5,7,9,11,12}[key]));
                h.toast(p,"Listen • key "+(key+1));
            }
            if(age>=60&&h.t%20==0)h.toast(p,"Repeat on piano • "+step+"/4 • "+((deadline-h.t+19)/20)+"s");
            continue;
        }
        for(int i=0;i<8;i++){
            int bit=1<<i;if((lit&bit)!=0)continue;
            boolean good=(goal&bit)!=0;
            Location pos=h.at(stars[i][0],10.35,stars[i][1]);
            p.spawnParticle(Particle.DUST,pos,12,.26,.25,.26,0,new Particle.DustOptions(good?Color.AQUA:Color.FUCHSIA,1.5f));
            if(pos.distanceSquared(l)>1.6)continue;
            if(!good){if(lit!=0){lit=0;helpers.clear();h.toast(p,"Pink star • try again");}continue;}
            lit|=bit;helpers.add(id);
            h.w.playSound(pos,Sound.BLOCK_NOTE_BLOCK_CHIME,.85f,Nest.pitch(4+Integer.bitCount(lit)*2));
            if(lit==goal){celebrate();return;}
        }
        if(h.t%20==0)h.toast(p,"Aqua stars • "+Integer.bitCount(lit)+"/4 • "+((deadline-h.t+19)/20)+"s");
    }
 }
 void celebrate(){
    for(Player p:h.users.keySet()){
        if(!team.contains(p.getUniqueId())||!onFloor(p.getLocation(),110)||!ready(p)||h.users.get(p).flat)continue;
        String msg="Constellation complete";
        if(helpers.contains(p.getUniqueId())){
            h.life.fun(p);int n=h.stat(p,"lights");
            if(n<4){h.put(p,"lights",n+1);msg="Unlocked "+Hop.styles[76+n];}
            if(h.stat(p,"starDay")!=h.adventure.day()){
                h.put(p,"starDay",h.adventure.day());h.earn(p,15);msg+=" • +15 Acorns";
            }
        }
        p.sendTitle("§b✧ Sky Garden ✧","§e"+msg,5,55,10);
    }
    for(int i=0;i<8;i++){
        int[] a=stars[i],b=stars[(i+1)%8];
        for(int j=0;j<16;j++){
            double u=j/16.;
            var pos=h.at(a[0]+u*(b[0]-a[0]),13.2+Math.sin(Math.PI*u),a[1]+u*(b[1]-a[1]));
            h.w.spawnParticle(Particle.DUST,pos,2,.05,.06,.05,0,new Particle.DustOptions(i%2==0?Color.AQUA:Color.FUCHSIA,1.5f));
            h.w.spawnParticle(Particle.END_ROD,pos,1,.02,.02,.02,.012);
        }
    }
    endGarden();
 }
 final java.util.Map<Integer,LivingEntity> schools=new java.util.HashMap<>();
 void water(){
    int[][] pools={{67,97,231},{54,97,213},{-12,97,62},{16,97,68},{Wilds.spill()-6,102,43},{43,102,264},{-265,102,43},{43,102,-265}};
    for(int i=0;i<pools.length;i++){
        int[] a=pools[i];int x=a[0],y=a[1],z=a[2];
        if(!h.w.isChunkLoaded(x>>4,z>>4))continue;
        for(int j=0;j<3;j++){
            int id=i*3+j;
            double phase=h.t*.023+j*2.09;
            Location l=new Location(h.w,x+.5+Math.sin(phase)*1.7,y+.27*Math.cos(phase*2),z+.5+Math.cos(phase)*1.2);
            if(!h.w.isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4)||l.getBlock().getType()!=WATER)continue;
            l.setYaw((float)Math.toDegrees(phase)-90);
            LivingEntity animal=schools.get(id);
            if(animal==null||!animal.isValid()){
                animal=j==0&&i<2?h.actor(l,Axolotl.class,.85):j==1?h.actor(l,Salmon.class,.73):h.actor(l,TropicalFish.class,.86);
                if(animal instanceof TropicalFish fish){
                    fish.setPattern(j==2?TropicalFish.Pattern.CLAYFISH:TropicalFish.Pattern.KOB);
                    fish.setBodyColor(j==2?DyeColor.ORANGE:DyeColor.CYAN);fish.setPatternColor(DyeColor.WHITE);
                }
                schools.put(id,animal);
            }else animal.teleport(l);
        }
    }
 }
 void tick(){
    if(h.t%5==0)garden();
    if(h.t%4==0&&!h.users.isEmpty())water();
    if(h.t%6==0&&!h.users.isEmpty())for(int x:new int[]{-6,0,6}){
        boolean up=x!=0;
        for(int side:new int[]{-1,1}){
            double u=(h.t%48)/48.;
            var l=h.at(x+side*(.4+.65*u),(up?0:27)+1.2+Math.sin(Math.PI*u)*1.8,up?18:20);
            h.w.spawnParticle(Particle.SPLASH,l,5,.08,.08,.08,.02);
        }
        if(h.t%24==0)for(Player p:h.users.keySet())if(p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(x,up?1:28,up?18:20))<14)
            h.toast(p,up?"↑ Tap fountain • Terrace":"↓ Tap fountain • Lobby");
    }
    if(h.t%80==0)for(int i=0;i<2;i++)if(guides[i]==null||!guides[i].isValid()){
        LivingEntity a=i==0?h.actor(h.at(-7,10,11),Rabbit.class,1.45):h.actor(h.at(5,20,12),Fox.class,1.12);
        a.setRotation(i==0?-70:70,0);a.setCustomName(i==0?"§aPiper • play together":"§dDJ Fig • music tips");a.setCustomNameVisible(true);
        guides[i]=a;h.props.add(a);
    }
    int dt=h.t-start,step=Nest.tempo[track],beat=dt/step;
    if(dt<0||dt%step!=0)return;
    int key=Nest.melody(track,beat);
    for(Player p:h.users.keySet()){
        var loc=p.getLocation();
        if(!onFloor(loc,120)||!ready(p)||h.users.get(p).flat)continue;
        if(key>=0)h.nest.note(p,Sound.BLOCK_NOTE_BLOCK_PLING,key,.32f);
        if(beat%2==0)h.nest.note(p,Sound.BLOCK_NOTE_BLOCK_BASEDRUM,6,.42f);
        if(beat%4==0){
            for(int s:new int[]{-1,1}){
                double sweep=2.4*Math.sin(beat*.18);
                for(int i=1;i<7;i++)p.spawnParticle(Particle.DUST,h.at(s*(2+sweep*i/6),23.5-.43*i,10.5+i*.73),1,0,0,0,0,
                    new Particle.DustOptions(s==1?Color.AQUA:Color.FUCHSIA,.8f));
            }
            h.nest.note(p,Sound.BLOCK_NOTE_BLOCK_BASS,Nest.roots[beat/8%16],.45f);
            for(int x=-16;x<=16;x++)for(int z=-16;z<=16;z++){
                int d=x*x+z*z;
                if(d<101||d>270||(x+z)%5==0||x==-4&&z==12||Math.floorMod(x+2*z,6)!=beat/4%6)continue;
                p.sendBlockChange(h.w.getBlockAt(x,119,z).getLocation(),lights[(Math.abs(x)+Math.abs(z)+beat/4)%4].createBlockData());
            }
        }
    }
 }
 boolean guide(Player p,Entity e){
    if(e==guides[0])offer(p);
    else if(e==guides[1])p.sendMessage("§dFig » Tap the mixer to change our song. Find seven jukeboxes for the Melody trail. Try slipping under the west side of the mill.");
    else return false;
    return true;
 }
 boolean block(Player p,Block b){
    if(Math.abs(b.getX())<=2&&Math.abs(b.getZ()-20)<=1&&b.getY()>=127&&b.getY()<=130){h.lobby(p);return true;}
    if(Math.abs(Math.abs(b.getX())-6)<=2&&Math.abs(b.getZ()-18)<=1&&b.getY()>=100&&b.getY()<=103){h.lookout(p);return true;}
    if(b.getType()!=NOTE_BLOCK)return false;
    int x=b.getX(),z=b.getZ();
    if(b.getY()==110&&z==10&&x>=-3&&x<=4){
        if(mode==1&&team.contains(p.getUniqueId())&&h.t<deadline&&onFloor(p.getLocation(),110)){
            if(h.t<show+60)return true;
            if(tune[step]!=x+3){step=0;helpers.clear();show=h.t+30;h.toast(p,"Listen again");return true;}
            helpers.add(p.getUniqueId());if(++step==4)celebrate();
        }
        int note=new int[]{0,2,4,5,7,9,11,12}[x+3];
        h.w.playSound(b.getLocation(),Sound.BLOCK_NOTE_BLOCK_HARP,.65f,Nest.pitch(note));
        h.w.spawnParticle(Particle.NOTE,b.getLocation().add(.5,1.18,.5),0,note/24.,0,0,1);return true;
    }
    if(b.getY()!=120||z!=10||x!=0)return false;
    if(h.t>=change){
        change=h.t+80;start=h.t+1;track=(track+1)%Nest.melodies.length;
        for(Player q:h.users.keySet())if(onFloor(q.getLocation(),120))h.toast(q,"Now playing • "+Hop.songs[track]);
    }else h.toast(p,"Let the beat play a moment");
    return true;
 }
}
