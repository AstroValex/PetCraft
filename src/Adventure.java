package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import static org.bukkit.Material.*;

final class Adventure {
 final Hop h;
 Adventure(Hop h){this.h=h;}
 static final String[] titles={"The runaway kit","Pollen express","The singing caps","The captain’s last word","Glacier relay","A fallen constellation","A potion for Moss"};
 static final String[] hints={"Find the kit behind the fallen oak. Lead it to Pip.","Visit the red, blue and yellow hives in order.","Play blue, red, yellow, blue on the mushroom drums.","Enter the north cave. Open the captain’s barrel.","Skate through four gates in 25 seconds.","Look up at each star from beside its pedestal.","Catch a local fish. Bring it to the cauldron."};
 static final int[][] songs={{0,2,1},{2,0,1,2}};
 static final int[] totals={2,3,4,1,4,3,2};
 static final String[] colors={"Red","Yellow","Blue"};
 int progress(Player p,int i){return h.stat(p,"story."+i);}
 void step(Player p,int i,int value){
    h.put(p,"story."+i,value);
    p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,.8f+value*.16f);
    if(value>=totals[i])p.sendTitle("§aTask complete","Return to "+Hop.hosts[i],3,35,5);
 }
 void talk(Player p,int i){
    Hop.Run r=h.users.get(p);int[] a=Wilds.sites[i];
    if(!available(p)||p.getLocation().distanceSquared(h.at(a[0]+3,0,a[1]+3))>36)return;
    int n=13+i;boolean owned=(h.stat(p,"owned")&(1<<n))!=0;
    if(progress(p,i)>=totals[i]){
        if(!owned)h.put(p,"owned",h.stat(p,"owned")|(1<<n));
        if(h.stat(p,"storyTrack")==i+1)h.put(p,"storyTrack",0);
        h.put(p,"story."+i,0);h.put(p,"day."+i,day());h.earn(p,owned?10:25);h.saveConfig();
        p.sendTitle(owned?"§aDaily complete":"§6"+Hop.styles[n],owned?"+10 Acorns":"Unlocked • +25 Acorns",4,45,5);return;
    }
    if(h.stat(p,"day."+i)==day()){h.toast(p,"Come back tomorrow for another challenge");return;}
    h.begin(p,titles[i]);h.back(p);
    h.button(p,13,Hop.icons[n],owned?"§6Daily • +10 Acorns":"§6Earn "+Hop.styles[n],()->{
        if(!available(p))return;
        clear(r);h.put(p,"storyTrack",i+1);r.mode=0;r.goal=null;
        if(i==4)h.put(p,"story.4",0);
        p.sendTitle("§6"+titles[i],"§fFollow the sparks",3,35,5);
    },"§f"+hints[i],"§aStart or resume");h.open(p);
 }
 int day(){return (int)Math.floorDiv(System.currentTimeMillis(),86400000);}
 boolean available(Player p){
    Hop.Run r=h.users.get(p);
    return r!=null&&h.chosen(p)&&r.home==null&&r.match==null&&!r.mirror&&r.ride<0&&p.getWorld()==h.w;
 }
 void clear(Hop.Run r){if(r.kit!=null){r.kit.remove();r.kit=null;}r.race=0;r.gaze=0;}
 void tick(Player p,Hop.Run r,Location l){
    int i=h.stat(p,"storyTrack")-1;
    for(int j=0;j<7;j++){
        int[] a=Wilds.sites[j];if(Wilds.dist(l.getBlockX(),l.getBlockZ(),a[0],a[1])<42)h.wake(j);
    }
    if(i<0||i>=7||r.goal!=null||r.mode>0)return;
    int[] a=Wilds.sites[i];int x=a[0],z=a[1],n=progress(p,i);
    if(n>=totals[i]){h.guide(p,l,x+3,z+3,"Return to "+Hop.hosts[i]);return;}
    int u=0,v=0;String msg=hints[i];
    switch(i){
        case 0 -> {
            u=-12;v=9;
            if(l.distanceSquared(h.at(x,0,z))<38*38){
                if(r.kit==null||!r.kit.isValid()){
                    r.kit=h.w.spawn(h.at(x+u,0,z+v),Rabbit.class,e->{e.setVisibleByDefault(false);e.setBaby();e.setAgeLock(true);e.setInvulnerable(true);e.setPersistent(false);e.setAI(false);e.setGravity(false);e.setCollidable(false);e.setCustomName("§eClover");e.setCustomNameVisible(true);});
                    p.showEntity(h,r.kit);
                }
                Location k=r.kit.getLocation();double d=k.distance(l);
                if(n==0&&d<2){step(p,i,1);return;}
                if(n==1){
                    if(d>7){h.guide(p,l,k.getBlockX(),k.getBlockZ(),"Wait for Clover");return;}
                    if(d>.8){
                        var motion=l.toVector().subtract(k.toVector()).normalize().multiply(Math.min(2.7,d-.5));
                        k.add(motion);k.setDirection(motion);r.kit.teleport(k);r.kit.playEffect(EntityEffect.RABBIT_JUMP);
                    }
                    u=3;v=3;msg="Lead Clover • stay close";
                    if(k.distanceSquared(h.at(x+u,0,z+v))<9){clear(r);step(p,i,2);return;}
                }else msg="Find Clover";
            }
        }
        case 1,2 -> {
            int c=songs[i-1][n];u=i==1?9*c-9:0;v=-8;
            msg=i==1?"Right-click "+colors[c]+" hive":"Play blue • red • yellow • blue ("+n+"/4)";
            if(i==2&&l.distanceSquared(h.at(x,0,z-8))<225){h.toast(p,msg);return;}
        }
        case 3 -> {u=3;v=-16;msg="Captain’s barrel • inside the cave";}
        case 4 -> {
            if(n>0&&(r.race<=h.t||r.race==0)){step(p,4,0);r.race=0;h.toast(p,"Time up • start at the first gate");return;}
            u=Wilds.gateX[n];v=Wilds.gateZ[n];
            if(l.distanceSquared(h.at(x+u,0,z+v))<4){
                if(n==0)r.race=h.t+500;step(p,4,n+1);return;
            }
            msg="Gate "+(n+1)+"/4"+(n==0?"":" • "+((r.race-h.t+19)/20)+"s");
        }
        case 5 -> {
            u=Wilds.starX[n];v=Wilds.starZ[n];msg="Star "+(n+1)+" • look straight up";
            if(l.distanceSquared(h.at(x+u,1,z+v))<6&&l.getPitch()<=-65){
                if(++r.gaze>=3){r.gaze=0;step(p,i,n+1);return;}
            }else r.gaze=0;
        }
        case 6 -> {u=n==0?12:0;v=n==0?13:-12;msg=n==0?"Catch a fish in Lilywater":"Right-click the cauldron";}
    }
    Location target=h.at(x+u,1,z+v);
    if(l.distanceSquared(target)<625)p.spawnParticle(Particle.END_ROD,target,4,.25,.35,.25,.01);
    if(l.distanceSquared(target)<5)h.toast(p,msg);else h.guide(p,l,x+u,z+v,msg);
 }
 boolean click(Player p,Block b){
    if(!available(p))return false;
    int x=b.getX(),z=b.getZ(),a=Wilds.cell(x),c=Wilds.cell(z);
    if(b.getType()==LECTERN&&Wilds.exists(a,c)&&x==Wilds.pointX(a,c)&&z==Wilds.pointZ(a,c)-2){
        String key="archive."+a+"_"+c;
        if(h.stat(p,key)==day()){h.toast(p,"This volume refreshes tomorrow");return true;}
        int seed=(Wilds.hash(a,c)+day())&0x7fffffff;
        puzzle(p,b,-1,key,seed%3);return true;
    }
    int i=h.stat(p,"storyTrack")-1;if(i<0||i>=7)return false;
    int u=x-Wilds.sites[i][0],v=z-Wilds.sites[i][1],n=progress(p,i);
    if(n>=totals[i])return false;
    if(i==3&&u==3&&v==-16&&b.getType()==BARREL){puzzle(p,b,i,"",3);return true;}
    if(i==6&&v==-12&&u==0&&b.getType()==CAULDRON){
        if(n==1)step(p,6,2);else h.toast(p,"Catch a fish first");return true;
    }
    if((i==1||i==2)&&v==-8&&Math.abs(u)<=9&&u%9==0&&(b.getType()==NOTE_BLOCK||b.getType()==BEE_NEST)){
        int k=1+u/9;
        p.playSound(b.getLocation(),Sound.BLOCK_NOTE_BLOCK_HARP,1,.7f+k*.35f);
        if(songs[i-1][n]==k)step(p,i,n+1);else{step(p,i,0);h.toast(p,"Start again • "+hints[i]);}
        return true;
    }
    return false;
 }
 void puzzle(Player p,Block b,int i,String key,int idx){
    String[] clues={"I have a spine but no bones.","I copy your voice in a cave.","I have hands but cannot clap.","I point north aboard a ship."};
    String[][] answers={{"A book","A feather","A cloud"},{"A compass","An echo","A flame"},{"An owl","A leaf","A clock"},{"An anchor","A compass","A sail"}};
    h.begin(p,idx==3?"Captain’s last word":"Lost Library • daily cipher");h.back(p);
    h.button(p,4,WRITABLE_BOOK,"§6"+clues[idx],()->puzzle(p,b,i,key,idx),"§fChoose an answer below");
    int offset=new Random().nextInt(3);
    for(int j=0;j<3;j++){
        int n=(j+offset)%3;
        h.button(p,11+j*2,PAPER,"§f"+answers[idx][n],()->{
            if(!available(p)||p.getLocation().distanceSquared(b.getLocation())>49)return;
            if(n!=new int[]{0,1,2,1}[idx]){h.toast(p,"Try a different answer");return;}
            if(i==3&&h.stat(p,"storyTrack")==4&&progress(p,i)==0)step(p,3,1);
            if(i<0&&h.stat(p,key)!=day()){h.put(p,key,day());h.earn(p,15);p.sendTitle("§6Volume restored","+15 Acorns • new page tomorrow",4,40,6);}
        });
    }h.open(p);
 }
}
