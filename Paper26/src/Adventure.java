package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import static org.bukkit.Material.*;

final class Adventure {
 final Hop h;
 Adventure(Hop h){this.h=h;}
 static final String[] titles={"The runaway kit","Pollen express","The singing caps","The captain’s last word","Glacier relay","A fallen constellation","A potion for Moss"};
 static final String[] hints={"Find the kit behind the fallen oak. Lead it to Pip.","Read the pollen clues. Find three nests beyond the honey trees.","Find three distant drums. Play the melody hidden in the verse.","Enter the north cave. Open the captain’s barrel.","Skate through four gates in 21 seconds.","Look up at each star from beside its pedestal.","Catch a local fish. Bring it to the cauldron."};
 static final int[][] songs={{0,2,1},{2,0,1,2}};
 static final int[] totals={2,3,4,1,4,3,2};
 static final String[] colors={"Red","Yellow","Blue"};
 int progress(Player p,int i){return h.stat(p,"story."+i);}
 void step(Player p,int i,int value){
    h.put(p,"story."+i,value);
    p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,.8f+value*.16f);
    if(value>=totals[i])p.sendTitle("§aChapter complete!","§fReturn to "+Hop.hosts[i]+" for your reward",5,80,12);
    else if(value>0)p.sendTitle("","§a✔ "+value+" / "+totals[i],2,30,6);
 }
 static long award(long current,int i){
    long first=1L<<(13+i);
    return current|((current&first)==0?first:1L<<(48+i));
 }
 void talk(Player p,int i){
    Hop.Run r=h.users.get(p);int[] a=Wilds.sites[i];
    if(!available(p)||p.getLocation().distanceSquared(h.at(a[0]+3,0,a[1]+3))>36)return;
    int n=13+i;boolean owned=(h.owned(p)&(1L<<n))!=0;
    if(progress(p,i)>=totals[i]&&h.stat(p,"day."+i)!=day()){
        boolean bonus=owned&&(h.owned(p)&(1L<<(48+i)))==0;
        if(!owned||bonus)h.put(p,"owned",award(h.owned(p),i));
        if(h.stat(p,"storyTrack")==i+1)h.put(p,"storyTrack",0);
        h.put(p,"story."+i,0);h.put(p,"day."+i,day());h.earn(p,owned?10:25);h.saveConfig();untrack(r);
        p.sendTitle(bonus?"§6"+Hop.styles[48+i]:owned?"§aStory complete":"§6"+Hop.styles[n],owned?"+10 Acorns":"Unlocked • +25 Acorns",4,60,10);
        p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.7f,1.2f);
        Bukkit.getScheduler().runTaskLater(h,()->{if(h.users.get(p)==r)talk(p,i);},50);return;
    }
    if(r.relic!=null&&r.relic.biome==i&&r.relic.carrying){finishRelic(p,r,i);return;}
    boolean storyDone=h.stat(p,"day."+i)==day(),dailyDone=h.stat(p,(i==6?"angler.":"bells.")+i)==day(),relicDone=h.stat(p,"relic."+i)==day();
    int step=progress(p,i);boolean active=h.stat(p,"storyTrack")==i+1;
    List<Wheel.Option> o=new ArrayList<>();
    o.add(new Wheel.Option(titles[i],storyDone?"§aDone today • new chapter tomorrow":active||step>0?"§bIn progress • "+step+"/"+totals[i]:"§fStory • "+hints[i].split("\\.")[0],
        null,storyDone?DONE:TODO,()->{if(!storyDone)startStory(p,r,i);}));
    String daily=i==6?"Pool keeper":i==5?rituals[i]:tasks[i];
    o.add(new Wheel.Option(daily,dailyDone?"§aDone today":"§fDaily • +"+(i==6?12:18)+" Acorns",null,dailyDone?DONE:TODO,()->{if(!dailyDone)startDaily(p,r,i);}));
    o.add(new Wheel.Option(relics[i],relicDone?"§aReturned today":r.relic!=null&&r.relic.biome==i?"§bSearching • follow the sparkles":"§fFind it nearby • +15 Acorns",null,relicDone?DONE:TODO,()->{if(!relicDone)startRelic(p,r,i);}));
    List<Wheel.Reward> rw=List.of(
        new Wheel.Reward("icon_"+n,Hop.icons[n],Hop.styles[n]+" §7• story",owned),
        new Wheel.Reward("icon_"+(48+i),Hop.icons[48+i],Hop.styles[48+i]+" §7• story twice",(h.owned(p)&(1L<<(48+i)))!=0),
        new Wheel.Reward(null,GOLD_NUGGET,"Daily Acorns §7• "+((storyDone?1:0)+(dailyDone?1:0)+(relicDone?1:0))+"/3 today",storyDone&&dailyDone&&relicDone));
    h.wheel.open(p,o,"§6§l"+Hop.hosts[i],false,Wilds.names[i]+" rewards",rw);
 }
 // ------------------------------------------------------------------ the host wheel
 static final String[] relics={"Pip’s acorn pouch","Golden honey jar","Glowcap lantern","Captain’s spyglass","Snowdrop’s mitten","Fallen star shard","Moss’s frog crown"};
 static final Material[] relicIcons={BUNDLE,HONEY_BOTTLE,SHROOMLIGHT,SPYGLASS,SNOWBALL,NETHER_STAR,GOLDEN_HELMET};
 static final Material TODO=WRITABLE_BOOK,DONE=EMERALD;
 void startStory(Player p,Hop.Run r,int i){
    if(!available(p)||h.stat(p,"day."+i)==day())return;
    clear(r);h.put(p,"bellTrack",0);h.put(p,"storyTrack",i+1);r.mode=0;r.goal=null;
    if(i==4)h.put(p,"story.4",0);
    p.sendTitle("§6"+titles[i],"§f"+hints[i],5,90,12);
    track(p,r,titles[i]+" • "+hints[i],progress(p,i)/(double)totals[i]);
 }
 void startDaily(Player p,Hop.Run r,int i){
    if(!available(p))return;
    clear(r);h.put(p,"bellTrack",i+1);h.put(p,"storyTrack",0);r.mode=0;r.goal=null;
    String what=i==6?"Catch two fish in the lily pool":i==5?"Ring the glowing chimes in order":clue[i];
    p.sendTitle("§e"+(i==6?"Pool keeper":i==5?rituals[i]:tasks[i]),"§f"+what,5,80,12);
 }
 // ------------------------------------------------------------------ lost relics: find it, carry it home
 static final class Relic {final int biome,day;final Location at;boolean carrying;ItemDisplay shown;Relic(int b,int d,Location l){biome=b;day=d;at=l;}}
 void startRelic(Player p,Hop.Run r,int i){
    if(!available(p))return;
    if(r.relic!=null&&r.relic.biome==i){p.sendTitle("","§fStill out there • follow the sparkles",3,50,8);return;}
    dropRelic(r);
    int[] a=Wilds.sites[i];Random rand=new Random(p.getUniqueId().getMostSignificantBits()^day()*31L^i);
    for(int j=0;j<200;j++){
        double ang=rand.nextDouble()*Math.PI*2;int d=16+rand.nextInt(22);
        int x=a[0]+(int)Math.round(Math.cos(ang)*d),z=a[1]+(int)Math.round(Math.sin(ang)*d);
        if(Wilds.area(x,z)!=i||!h.w.isChunkLoaded(x>>4,z>>4))continue;
        var top=h.w.getHighestBlockAt(x,z);
        if(!top.getType().isSolid()||top.getY()<99||top.getY()>118||!top.getRelative(0,1,0).isPassable()||!top.getRelative(0,2,0).isPassable())continue;
        r.relic=new Relic(i,day(),top.getLocation().add(.5,1.35,.5));
        p.sendTitle("§d"+relics[i],"§fLost somewhere in "+Wilds.names[i]+" • follow the sparkles",5,80,12);
        return;
    }
    p.sendTitle("","§fLet the grove load around you and ask again",3,40,8);
 }
 void dropRelic(Hop.Run r){if(r.relic!=null&&r.relic.shown!=null)r.relic.shown.remove();r.relic=null;}
 void finishRelic(Player p,Hop.Run r,int i){
    dropRelic(r);untrack(r);h.put(p,"relic."+i,day());h.earn(p,15);h.saveConfig();
    p.sendTitle("§a"+relics[i]+" returned!","§6+15 Acorns and XP",5,60,10);
    p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.6f,1.4f);h.life.react(p,"§a♥ Found it!");
 }
 void relicTick(Player p,Hop.Run r,Location l){
    Relic q=r.relic;if(q==null)return;
    if(q.day!=day()||r.match!=null||r.flat||p.getWorld()!=h.w){dropRelic(r);untrack(r);return;}
    int[] a=Wilds.sites[q.biome];
    if(q.carrying){
        Location home=h.at(a[0]+3,0,a[1]+3);
        track(p,r,relics[q.biome]+" • bring it back to "+Hop.hosts[q.biome],1);
        Location pos=h.body(p).add(0,Fit.of(r.kind).back+.4,0);
        if(q.shown==null||!q.shown.isValid())q.shown=h.archive.display(pos,new ItemStack(relicIcons[q.biome]),.32f,null);
        pos.setYaw(h.t*4);q.shown.teleport(pos);
        if(l.distanceSquared(home)<9)finishRelic(p,r,q.biome);
        return;
    }
    double d=q.at.distance(l);
    String heat=d<4?"§c§lBURNING HOT!":d<9?"§6Hot!":d<16?"§eWarm":d<28?"§bCool":"§9Ice cold";
    track(p,r,relics[q.biome]+" • "+heat,Math.max(0,Math.min(1,1-d/45)));
    if(d<1.8){
        q.carrying=true;if(q.shown!=null)q.shown.remove();q.shown=null;
        p.playSound(l,Sound.ENTITY_ITEM_PICKUP,1,.8f);p.playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,1.4f);
        p.sendTitle("§d"+relics[q.biome],"§fFound it! Bring it back to "+Hop.hosts[q.biome],4,50,8);return;
    }
    if(d<30){
        if(q.shown==null||!q.shown.isValid())q.shown=h.archive.display(q.at,new ItemStack(relicIcons[q.biome]),.55f,p);
        Location bob=q.at.clone().add(0,.12*Math.sin(h.t*.12),0);bob.setYaw(h.t*3);q.shown.teleport(bob);
        if(h.t%4==0)p.spawnParticle(Particle.END_ROD,q.at.clone().add(0,1.2+(h.t%40)*.1,0),2,.08,.3,.08,.01);
        if(h.t%10==0)p.spawnParticle(Particle.GLOW,q.at,10,.4,.4,.4,.02);
    }else if(q.shown!=null){q.shown.remove();q.shown=null;}
 }
 // ------------------------------------------------------------------ quest tracker (a boss bar, not chat)
 void track(Player p,Hop.Run r,String text,double progress){
    if(r.quest==null){r.quest=Bukkit.createBossBar("",org.bukkit.boss.BarColor.YELLOW,org.bukkit.boss.BarStyle.SOLID);r.quest.addPlayer(p);}
    String t="§e✦ §f"+text;
    if(!t.equals(r.quest.getTitle()))r.quest.setTitle(t);
    r.quest.setProgress(Math.max(0,Math.min(1,progress)));
 }
 void untrack(Hop.Run r){if(r.quest!=null){r.quest.removeAll();r.quest=null;}}
 /** A soft column of sparkles over the next thing to touch, seen from far away. */
 void spark(Player p,Location l,int x,int y,int z){
    Location at=new Location(h.w,x+.5,y,z+.5);
    if(l.distanceSquared(at)>56*56||h.t%5!=0)return;
    for(int k=0;k<6;k++)p.spawnParticle(Particle.END_ROD,at.clone().add(0,1+k*.9+(h.t%20)*.045,0),1,.05,.05,.05,0);
    p.spawnParticle(Particle.GLOW,at.clone().add(0,1,0),4,.3,.3,.3,.01);
 }
 static final String[] rituals={"Wake the old oak","The queen’s round","Spore chorus","Echo chamber","Avalanche bells","Orbit of Nyx","Lotus lullaby"};
 static final String[] bearings={"midnight","sunrise","noon","sunset"};
 int count(Player p,int i,String task){return h.stat(p,task+"Date."+i)==day()?h.stat(p,task+"Count."+i):0;}
 void record(Player p,int i,String task,int n){h.put(p,task+"Date."+i,day());h.put(p,task+"Count."+i,n);}
 static int bell(int day,int i,int n){
    int step=((day/4+i)&1)==0?1:-1;return Math.floorMod(day+i+step*n,4);
 }
 String verse(Player p,int i){
    int n=count(p,i,"chime");return rituals[i]+" • "+Math.min(n+1,4)+"/4 • seek "+bearings[bell(day(),i,n)];
 }
 void angler(Player p,int i,int x,int z){
    if(i!=6||h.stat(p,"angler."+i)==day()||Wilds.dist(x,z,Wilds.sites[i][0]+12,Wilds.sites[i][1]+13)>5.4)return;
    int n=count(p,i,"fish")+1;record(p,i,"fish",n);
    if(n==2){h.put(p,"angler."+i,day());h.earn(p,12);p.sendTitle("§bPool keeper","§6+12 Acorns and XP",4,50,8);}
    else h.toast(p,"Pool keeper • one more catch");
 }
 /** Moonfall's three star stones are restored on every start so the story can always finish. */
 void pedestals(){
    int[] a=Wilds.sites[5];
    for(int j=0;j<3;j++){
        int u=a[0]+Wilds.starX[j],v=a[1]+Wilds.starZ[j];
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){h.block(u+x,-1,v+z,AMETHYST_BLOCK);for(int y=0;y<=3;y++)h.block(u+x,y,v+z,AIR);}
        h.block(u,0,v,LODESTONE);
    }
 }
 int day(){return (int)Math.floorDiv(System.currentTimeMillis(),86400000);}
 boolean available(Player p){
    Hop.Run r=h.users.get(p);
    return r!=null&&h.chosen(p)&&r.home==null&&r.match==null&&!r.mirror&&r.ride<0&&p.getWorld()==h.w;
 }
 void clear(Hop.Run r){if(r.kit!=null){r.kit.remove();r.kit=null;}r.race=0;r.gaze=0;dropRelic(r);untrack(r);}
 static final String[] tasks={"Quiet paws","Wax rubbings","Spore prints","Crow’s nest","Ice crossing"};
 static final String[] clue={"Crouch quietly south of the fallen log for 4 seconds","Touch honeycomb ground on both sides of the grove","Touch three different giant mushroom stems","Stand by the wreck’s mast and look straight up","Cross the ice west to east in 9 seconds"};
 void bonus(Player p,int i){
    if(h.stat(p,"bells."+i)==day())return;
    h.put(p,"bells."+i,day());h.put(p,"bellTrack",0);h.earn(p,18);
    p.sendTitle("§6"+tasks[i],"§a+18 Acorns",5,90,12);
 }
 void tick(Player p,Hop.Run r,Location l){
    relicTick(p,r,l);
    int i=h.stat(p,"storyTrack")-1;
    int dj=h.stat(p,"bellTrack")-1;
    if(r.relic==null&&(i<0||i>=7)&&(dj<0||dj>=7))untrack(r);
    for(int j=0;j<7;j++){
        int[] a=Wilds.sites[j];if(Wilds.dist(l.getBlockX(),l.getBlockZ(),a[0],a[1])<42)h.wake(j);
    }
    int job=h.stat(p,"bellTrack")-1;
    if(job>=0&&job<7&&r.goal==null&&r.mode==0){
        if(job==5){
            int side=bell(day(),job,count(p,job,"chime"));
            spark(p,l,Wilds.sites[job][0]+Wilds.rx(side,0,-31),101,Wilds.sites[job][1]+Wilds.rz(side,0,-31));
            track(p,r,rituals[job]+" • ring the glowing chime • "+Math.min(count(p,job,"chime")+1,4)+"/4",count(p,job,"chime")/4.0);return;
        }
        if(job==6||h.stat(p,"bells."+job)==day()){h.put(p,"bellTrack",0);return;}
        int u=l.getBlockX()-Wilds.sites[job][0],v=l.getBlockZ()-Wilds.sites[job][1];
        if(job==0){
            r.gaze=p.isSneaking()&&Math.abs(u+12)<=2&&v>=8&&v<=11?r.gaze+1:0;
            if(r.gaze>=9){bonus(p,job);return;}
        }
        if(job==3&&Math.abs(u+7)<=2&&Math.abs(v+12)<=3&&l.getPitch()<-65){bonus(p,job);return;}
        if(job==4){
            if(u>=-16&&u<=-12&&v>=-15&&v<=4)r.race=h.t+180;
            if(u>=12&&u<=16&&v>=-15&&v<=4&&r.race>h.t){bonus(p,job);return;}
        }
        int[] site=Wilds.sites[job];
        if(job==0)spark(p,l,site[0]-12,100,site[1]+9);
        if(job==3)spark(p,l,site[0]-7,100,site[1]-12);
        if(job==4)spark(p,l,site[0]+(r.race>h.t?14:-14),100,site[1]-5);
        track(p,r,tasks[job]+" • "+clue[job]+(job==4&&r.race>h.t?" • "+((r.race-h.t+19)/20)+"s":""),job==1?Integer.bitCount(count(p,1,"wax"))/2.0:job==2?count(p,2,"prints")/3.0:0);return;
    }
    if(i<0||i>=7||r.goal!=null||r.mode>0)return;
    int[] a=Wilds.sites[i];int x=a[0],z=a[1],n=progress(p,i);
    if(n>=totals[i]){spark(p,l,x+3,100,z+3);track(p,r,titles[i]+" • return to "+Hop.hosts[i],1);return;}
    int u=0,v=0;String msg=hints[i];
    switch(i){
        case 0 -> {
            u=-27;v=18;
            if(l.distanceSquared(h.at(x,0,z))<38*38){
                if(r.kit==null||!r.kit.isValid()){
                    r.kit=h.w.spawn(h.at(x+u,0,z+v),Rabbit.class,e->{e.setVisibleByDefault(false);e.setBaby();e.setAgeLock(true);e.setInvulnerable(true);e.setPersistent(false);e.setAI(false);e.setGravity(false);e.setCollidable(false);e.setCustomName("§eClover");e.setCustomNameVisible(false);});
                    p.showEntity(h,r.kit);
                }
                Location k=r.kit.getLocation();double d=k.distance(l);
                if(n==0&&d<2){r.kit.setCustomNameVisible(true);step(p,i,1);return;}
                if(n==1){
                    if(d>7){track(p,r,titles[i]+" • Clover is waiting for you",.5);spark(p,l,k.getBlockX(),k.getBlockY(),k.getBlockZ());return;}
                    if(d>.8){
                        var motion=l.toVector().subtract(k.toVector()).normalize().multiply(Math.min(2.7,d-.5));
                        k.add(motion);k.setDirection(motion);r.kit.teleport(k);r.kit.playEffect(EntityEffect.RABBIT_JUMP);
                    }
                    u=3;v=3;msg="Lead Clover • stay close";
                    if(k.distanceSquared(h.at(x+u,0,z+v))<9){clear(r);step(p,i,2);return;}
                }else{msg="Find Clover under the leafy arch past the fallen logs";spark(p,l,x+u,100,z+v);}
            }
        }
        case 1,2 -> {
            msg=i==1?new String[]{"Visit the nest under the red roof","Now the nest under the blue roof","Last, the nest under the yellow roof"}[n]
                :"Play the caps: blue, red, yellow, blue • note "+(n+1)+"/4";
            for(int j=0;j<3;j++)if(i==2||j==songs[0][n])spark(p,l,x+Wilds.nestX[j],100,z+Wilds.nestZ[j]);
        }
        case 3 -> {u=3;v=-16;msg="Search the wreck’s barrel inside the crystal cave";spark(p,l,x+u,100,z+v);}
        case 4 -> {
            if(n>0&&(r.race<=h.t||r.race==0)){step(p,4,0);r.race=0;h.toast(p,"Time up • start at the first gate");return;}
            u=Wilds.gateX[n];v=Wilds.gateZ[n];
            if(l.distanceSquared(h.at(x+u,0,z+v))<4){
                if(n==0)r.race=h.t+420;step(p,4,n+1);return;
            }
            msg="Skate through the glowing gate "+(n+1)+"/4"+(n==0?"":" • "+((r.race-h.t+19)/20)+"s");
            spark(p,l,x+u,100,z+v);
        }
        case 5 -> {
            u=Wilds.starX[n];v=Wilds.starZ[n];msg="Touch the glowing star stone "+(n+1)+"/3";
            spark(p,l,x+u,101,z+v);
        }
        case 6 -> {u=n==0?12:23;v=n==0?13:-21;msg=n==0?"Catch a fish in the lily pool":"Bring the fish to Moss’s cauldron by the lanterns";spark(p,l,x+u,100,z+v);}
    }
    track(p,r,titles[i]+" • "+msg,n/(double)totals[i]);
 }
 boolean click(Player p,Block b){
    if(!available(p))return false;
    int x=b.getX(),z=b.getZ(),a=Wilds.cell(x),c=Wilds.cell(z);
    int job=h.stat(p,"bellTrack")-1;
    if((job==1&&b.getType()==HONEYCOMB_BLOCK||job==2&&b.getType()==MUSHROOM_STEM)&&h.stat(p,"bells."+job)!=day()){
        int u=x-Wilds.sites[job][0],v=z-Wilds.sites[job][1];
        if(Math.abs(u)>34||Math.abs(v)>34)return false;
        if(job==1){
            if(Math.abs(u)<8||b.getY()!=99){h.toast(p,"Seek the honeycomb floor farther east or west");return true;}
            int mask=count(p,1,"wax")|(u<0?1:2);record(p,1,"wax",mask);
            if(mask==3)bonus(p,1);else h.toast(p,u<0?"East remains":"West remains");
        }else{
            int n=count(p,2,"prints"),pos=(u+40)*100+v+40;
            for(int j=0;j<n;j++){
                int other=h.stat(p,"stem."+j);
                if(Math.abs(other/100-pos/100)<=2&&Math.abs(other%100-pos%100)<=2){h.toast(p,"Already sampled");return true;}
            }
            h.put(p,"stem."+n,pos);record(p,2,"prints",++n);
            if(n>=3)bonus(p,2);else h.toast(p,"Spore prints • "+n+"/3");
        }
        return true;
    }
    if(b.getType()==BELL){
        for(int j=0;j<7;j++)for(int side=0;side<4;side++){
            if(x!=Wilds.sites[j][0]+Wilds.rx(side,0,-31)||z!=Wilds.sites[j][1]+Wilds.rz(side,0,-31))continue;
            p.playSound(b.getLocation(),Sound.BLOCK_BELL_USE,1,.71f+side*.21f);
            if(j!=5)return true;
            if(h.stat(p,"bellTrack")!=j+1||h.stat(p,"bells."+j)==day()){h.toast(p,"Ask "+Hop.hosts[j]+" about the chimes");return true;}
            int n=count(p,j,"chime");
            if(side!=bell(day(),j,n)){record(p,j,"chime",0);h.toast(p,"The chord broke • "+verse(p,j));return true;}
            record(p,j,"chime",n+1);
            if(n==3){
                h.put(p,"bells."+j,day());h.put(p,"bellTrack",0);h.earn(p,18);
                p.sendTitle("§6"+rituals[j],"+18 Acorns and XP",3,40,6);
            }else h.toast(p,verse(p,j));
            return true;
        }
    }
    if(b.getType()==LECTERN&&Wilds.exists(a,c)&&x==Wilds.pointX(a,c)&&z==Wilds.pointZ(a,c)-2){
        String key="archive."+a+"_"+c;
        if(h.stat(p,key)==day()){h.toast(p,"This volume refreshes tomorrow");return true;}
        int seed=(Wilds.hash(a,c)+day())&0x7fffffff;
        puzzle(p,b,-1,key,2+seed%(RIDDLES.length-2));return true;
    }
    int i=h.stat(p,"storyTrack")-1;if(i<0||i>=7)return false;
    int u=x-Wilds.sites[i][0],v=z-Wilds.sites[i][1],n=progress(p,i);
    if(n>=totals[i])return false;
    if(i==3&&u==3&&v==-16&&b.getType()==BARREL){puzzle(p,b,i,"",0);return true;}
    if(i==5&&b.getType()==LODESTONE){
        if(u==Wilds.starX[n]&&v==Wilds.starZ[n]){
            step(p,5,n+1);
            for(int k=0;k<24;k++)p.spawnParticle(Particle.END_ROD,b.getLocation().add(.5,1+k*.6,.5),3,.05,.1,.05,.01);
            p.playSound(b.getLocation(),Sound.BLOCK_BEACON_ACTIVATE,.8f,1.6f);
        }else h.toast(p,"This star sleeps • find the glowing one");
        return true;
    }
    if(i==6&&v==-21&&u==23&&b.getType()==CAULDRON){
        if(n==1)step(p,6,2);else h.toast(p,"Catch a fish first");return true;
    }
    if((i==1&&b.getType()==BEE_NEST)||(i==2&&b.getType()==NOTE_BLOCK)){
        int k=0;
        while(k<3&&(u!=Wilds.nestX[k]||v!=Wilds.nestZ[k]))k++;
        if(k==3)return false;
        p.playSound(b.getLocation(),Sound.BLOCK_NOTE_BLOCK_HARP,1,.7f+k*.35f);
        if(songs[i-1][n]==k)step(p,i,n+1);else{step(p,i,0);h.toast(p,"Start again • "+hints[i]);}
        return true;
    }
    return false;
 }
 // Riddles: {clue, answer, decoy, decoy}. The captain always asks the first two.
 static final String[][] RIDDLES={
    {"Iron can fool me. My rose has no thorns. I guide a ship through fog.","A compass","An anchor","A sail"},
    {"I answer every call, but I never speak first.","An echo","A bell","A parrot"},
    {"I hold leaves through winter and wear my title on my spine.","A book","A pine tree","A scarf"},
    {"My hands meet eleven times in half a day. I never clap.","A clock","An owl","A crab"},
    {"The more of me you take, the more you leave behind.","Footsteps","Cookies","Breaths"},
    {"I have keys but open no doors.","A piano","A jailer","A map"},
    {"I go up and down the stairs without moving.","A carpet","A ghost","A cat"},
    {"I am full of holes but still hold water.","A sponge","A bucket","A net"},
    {"I have a neck but no head, and I wear a cap.","A bottle","A giraffe","A mushroom"},
    {"I fly without wings and cry without eyes.","A cloud","A bat","A kite"},
    {"I run but never walk, murmur but never talk.","A river","A fox","A wheel"},
    {"I shrink every time I give light.","A candle","The moon","A lantern"},
    {"I have one eye but cannot see.","A needle","A potato","A storm"},
    {"Feed me and I grow; give me a drink and I die.","A fire","A flower","A frog"},
    {"I can be cracked, made and told, and I make you laugh.","A joke","An egg","A safe"},
    {"I have branches but no fruit, trunk or leaves.","A bank","A river","A deer"},
    {"I am always in front of you but can never be seen.","The future","Your nose","The wind"},
    {"What has many teeth but cannot bite?","A comb","A shark","A zipper"},
    {"I get wetter the more I dry.","A towel","A sponge","The sea"},
    {"I have cities without houses and rivers without water.","A map","A dream","A cloud"},
    {"I am light as a feather, yet the strongest bunny can't hold me for long.","Your breath","A leaf","A bubble"},
    {"I come down but never go up.","Rain","A slide","An elevator"},
    {"I have a thumb and four fingers, but I am not alive.","A glove","A starfish","A rake"},
    {"Break me and I am better; set me and I am hard to beat.","A record","A bone","A vase"},
    {"I sleep by day and fly at night, with no feathers to aid my flight.","A bat","An owl","A moth"},
    {"I stay in the corner yet travel around the world.","A stamp","A spider","A compass"},
    {"Born in the sky, I fall to the ground; I'm caught by kids and melt away.","A snowflake","A star","An apple"},
    {"The more there is of me, the less you see.","Darkness","Fog","Glitter"},
    {"I have a head and a tail but no body.","A coin","A snake","A comet"},
    {"Rabbits keep me in a burrow; foxes keep me in a den. What am I?","A home","A carrot","A secret"},
 };
 void puzzle(Player p,Block b,int i,String key,int idx){
    String[] q=RIDDLES[Math.floorMod(idx,RIDDLES.length)];
    h.begin(p,i==3?"Captain’s last word":"Lost Library • riddle");h.back(p);
    h.button(p,4,WRITABLE_BOOK,"§6"+q[0],()->puzzle(p,b,i,key,idx),"§fChoose an answer below");
    int offset=new Random().nextInt(3);
    for(int j=0;j<3;j++){
        int n=(j+offset)%3;
        h.button(p,11+j*2,PAPER,"§f"+q[1+n],()->{
            if(!available(p)||p.getLocation().distanceSquared(b.getLocation())>49)return;
            if(n!=0){h.toast(p,"Not quite • try a different answer");p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,.6f,.8f);return;}
            p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,.8f,1.5f);
            if(i==3&&h.stat(p,"storyTrack")==4&&progress(p,i)==0){
                if(idx==0){puzzle(p,b,i,key,1);return;}
                step(p,3,1);p.closeInventory();return;
            }
            if(i<0&&h.stat(p,key)!=day()){
                if(!key.endsWith(".final")){
                    int next=Math.floorMod(idx+7+Wilds.hash(idx,day())%(RIDDLES.length-3),RIDDLES.length-2)+2;
                    puzzle(p,b,i,key+".final",next);return;
                }
                String volume=key.substring(0,key.length()-6);
                if(h.stat(p,volume)==day())return;h.put(p,volume,day());h.earn(p,15);p.closeInventory();
                p.sendTitle("§6Volume restored","+15 Acorns • a new riddle tomorrow",4,50,8);}
        });
    }h.open(p);
 }
}
