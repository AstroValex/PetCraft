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
 static final String[] hints={"Find the kit behind the fallen oak. Lead it to Pip.","Read the pollen clues. Find three nests beyond the honey trees.","Find three distant drums. Play the melody hidden in the verse.","Enter the north cave. Open the captain’s barrel.","Skate through four gates in 21 seconds.","Look up at each star from beside its pedestal.","Catch a local fish. Bring it to the cauldron."};
 static final int[][] songs={{0,2,1},{2,0,1,2}};
 static final int[] totals={2,3,4,1,4,3,2};
 static final String[] colors={"Red","Yellow","Blue"};
 int progress(Player p,int i){return h.stat(p,"story."+i);}
 void step(Player p,int i,int value){
    h.put(p,"story."+i,value);
    p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,.8f+value*.16f);
    if(value>=totals[i])p.sendTitle("§aTask complete","Return to "+Hop.hosts[i],5,110,12);
 }
 static long award(long current,int i){
    long first=1L<<(13+i);
    return current|((current&first)==0?first:1L<<(48+i));
 }
 void talk(Player p,int i){
    Hop.Run r=h.users.get(p);int[] a=Wilds.sites[i];
    if(!available(p)||p.getLocation().distanceSquared(h.at(a[0]+3,0,a[1]+3))>36)return;
    int n=13+i;boolean owned=(h.owned(p)&(1<<n))!=0;
    if(progress(p,i)>=totals[i]&&h.stat(p,"day."+i)!=day()){
        boolean bonus=owned&&(h.owned(p)&(1L<<(48+i)))==0;
        if(!owned||bonus)h.put(p,"owned",award(h.owned(p),i));
        if(h.stat(p,"storyTrack")==i+1)h.put(p,"storyTrack",0);
        h.put(p,"story."+i,0);h.put(p,"day."+i,day());h.earn(p,owned?10:25);h.saveConfig();
        p.sendTitle(bonus?"§6"+Hop.styles[48+i]:owned?"§aDaily complete":"§6"+Hop.styles[n],owned?"+10 Acorns":"Unlocked • +25 Acorns",4,45,5);return;
    }
    h.begin(p,Wilds.names[i]+" • Today");h.back(p);
    boolean caught=h.stat(p,"angler."+i)==day(),lit=h.stat(p,"bells."+i)==day();
    h.button(p,4,Hop.icons[n],(owned?"§a✓ Claimed • ":"§6Locked • ")+Hop.styles[n],()->{},
        "§fGuide collection • "+Long.bitCount((h.owned(p)>>>13)&127)+"/7","§7Complete this guide’s story to unlock");
    h.button(p,8,Hop.icons[48+i],((h.owned(p)&(1L<<(48+i)))!=0?"§a✓ Claimed • ":"§dEncore • ")+Hop.styles[48+i],()->{},
        "§fComplete the story on two separate days");
    if(i==6)h.button(p,11,FISHING_ROD,caught?"§a✓ Pool keeper":"§bPool keeper • +12 Acorns",()->{
        if(!caught)h.toast(p,"Catch two fish at the regional pool • southeast");
    },"§fCatch two fish in this landmark’s pool","§7Automatic • "+count(p,i,"fish")+"/2");
    else if(i==5)h.button(p,15,BELL,lit?"§a✓ "+rituals[i]:"§6"+rituals[i]+" • +18 Acorns",()->{
        if(!lit){h.put(p,"bellTrack",i+1);h.put(p,"storyTrack",0);clear(r);r.mode=0;r.goal=null;h.toast(p,verse(p,i));}
    },"§fRing the four boundary chimes","§7"+verse(p,i));
    else h.button(p,15,new Material[]{OAK_LOG,HONEYCOMB,RED_MUSHROOM,OAK_BOAT,BLUE_ICE}[i],(lit?"§a✓ ":"§6")+tasks[i]+(lit?"":" • +18 Acorns"),()->{
        if(lit||!available(p))return;
        clear(r);h.put(p,"bellTrack",i+1);h.put(p,"storyTrack",0);r.mode=0;r.goal=null;h.toast(p,clue[i]);
    },"§f"+clue[i]);
    if(h.stat(p,"day."+i)==day()){
        h.button(p,13,EMERALD,"§a✓ "+titles[i],()->{});h.open(p);return;
    }
    h.button(p,13,Hop.icons[n],owned?"§6Daily • +10 Acorns":"§6Earn "+Hop.styles[n],()->{
        if(!available(p)||h.stat(p,"day."+i)==day())return;
        clear(r);h.put(p,"bellTrack",0);h.put(p,"storyTrack",i+1);r.mode=0;r.goal=null;
        if(i==4)h.put(p,"story.4",0);
        p.sendMessage("§6"+titles[i]+" §f"+hints[i]);
        p.sendTitle("§6"+titles[i],"§fRead the clues • search the landscape",5,110,12);
    },"§f"+hints[i],"§aStart or resume");h.open(p);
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
    if(n==2){h.put(p,"angler."+i,day());h.earn(p,12);p.sendMessage("§bPool keeper • +12 Acorns and XP");}
    else h.toast(p,"Pool keeper • one more catch");
 }
 int day(){return (int)Math.floorDiv(System.currentTimeMillis(),86400000);}
 boolean available(Player p){
    Hop.Run r=h.users.get(p);
    return r!=null&&h.chosen(p)&&r.home==null&&r.match==null&&!r.mirror&&r.ride<0&&p.getWorld()==h.w;
 }
 void clear(Hop.Run r){if(r.kit!=null){r.kit.remove();r.kit=null;}r.race=0;r.gaze=0;}
 static final String[] tasks={"Quiet paws","Wax rubbings","Spore prints","Crow’s nest","Ice crossing"};
 static final String[] clue={"Crouch quietly south of the fallen log for 4 seconds","Touch honeycomb ground on both sides of the grove","Touch three different giant mushroom stems","Stand by the wreck’s mast and look straight up","Cross the ice west to east in 9 seconds"};
 void bonus(Player p,int i){
    if(h.stat(p,"bells."+i)==day())return;
    h.put(p,"bells."+i,day());h.put(p,"bellTrack",0);h.earn(p,18);
    p.sendTitle("§6"+tasks[i],"§a+18 Acorns",5,90,12);
 }
 void tick(Player p,Hop.Run r,Location l){
    int i=h.stat(p,"storyTrack")-1;
    for(int j=0;j<7;j++){
        int[] a=Wilds.sites[j];if(Wilds.dist(l.getBlockX(),l.getBlockZ(),a[0],a[1])<42)h.wake(j);
    }
    int job=h.stat(p,"bellTrack")-1;
    if(job>=0&&job<7&&r.goal==null&&r.mode==0){
        if(job==5){h.toast(p,verse(p,job));return;}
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
        h.toast(p,clue[job]+(job==4&&r.race>h.t?" • "+((r.race-h.t+19)/20)+"s":""));return;
    }
    if(i<0||i>=7||r.goal!=null||r.mode>0)return;
    int[] a=Wilds.sites[i];int x=a[0],z=a[1],n=progress(p,i);
    if(n>=totals[i]){h.toast(p,"Return to "+Hop.hosts[i]+" in "+Wilds.names[i]);return;}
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
                    if(d>7){h.guide(p,l,k.getBlockX(),k.getBlockZ(),"Wait for Clover");return;}
                    if(d>.8){
                        var motion=l.toVector().subtract(k.toVector()).normalize().multiply(Math.min(2.7,d-.5));
                        k.add(motion);k.setDirection(motion);r.kit.teleport(k);r.kit.playEffect(EntityEffect.RABBIT_JUMP);
                    }
                    u=3;v=3;msg="Lead Clover • stay close";
                    if(k.distanceSquared(h.at(x+u,0,z+v))<9){clear(r);step(p,i,2);return;}
                }else msg="Southwest • look under the leafy arch past the fallen logs";
            }
        }
        case 1,2 -> {
            msg=i==1?new String[]{"Where the sun sets, seek a poppy roof","Cross the grove to the southern sky","Last, seek sunrise gold north of the path"}[n]
                :"Sky, berry, honey, sky • note "+(n+1)+"/4";
        }
        case 3 -> {u=3;v=-16;msg="Where crystals shelter the wreck, search the dry shore";}
        case 4 -> {
            if(n>0&&(r.race<=h.t||r.race==0)){step(p,4,0);r.race=0;h.toast(p,"Time up • start at the first gate");return;}
            u=Wilds.gateX[n];v=Wilds.gateZ[n];
            if(l.distanceSquared(h.at(x+u,0,z+v))<4){
                if(n==0)r.race=h.t+420;step(p,4,n+1);return;
            }
            msg=new String[]{"First gate • southwest","Second • northwest","Third • northeast","Final • east"}[n]+(n==0?"":" • "+((r.race-h.t+19)/20)+"s");
        }
        case 5 -> {
            u=Wilds.starX[n];v=Wilds.starZ[n];msg=new String[]{"Dusk and midnight","Dawn and midnight","Dusk and noon"}[n]+" • look up from stone";
            if(l.distanceSquared(h.at(x+u,1,z+v))<6&&l.getPitch()<=-65){
                if(++r.gaze>=5){r.gaze=0;step(p,i,n+1);return;}
            }else r.gaze=0;
        }
        case 6 -> {u=n==0?12:23;v=n==0?13:-21;msg=n==0?"Catch a fish in Lilywater":"Follow the northeast lilies to the lanterns beneath the moss";}
    }
    h.toast(p,msg);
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
        puzzle(p,b,-1,key,seed%3);return true;
    }
    int i=h.stat(p,"storyTrack")-1;if(i<0||i>=7)return false;
    int u=x-Wilds.sites[i][0],v=z-Wilds.sites[i][1],n=progress(p,i);
    if(n>=totals[i])return false;
    if(i==3&&u==3&&v==-16&&b.getType()==BARREL){puzzle(p,b,i,"",3);return true;}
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
 void puzzle(Player p,Block b,int i,String key,int idx){
    String[] clues={"I hold leaves through winter and wear my title on my spine.","I answer every call, but never speak first.","My hands meet eleven times in half a day. I never clap.","Iron can deceive me. My rose has no thorns. I guide a ship in fog."};
    String[][] answers={{"A book","A feather","A cloud"},{"A compass","An echo","A flame"},{"An owl","A leaf","A clock"},{"An anchor","A compass","A sail"}};
    h.begin(p,i==3?"Captain’s last word":"Lost Library • daily cipher");h.back(p);
    h.button(p,4,WRITABLE_BOOK,"§6"+clues[idx],()->puzzle(p,b,i,key,idx),"§fChoose an answer below");
    int offset=new Random().nextInt(3);
    for(int j=0;j<3;j++){
        int n=(j+offset)%3;
        h.button(p,11+j*2,PAPER,"§f"+answers[idx][n],()->{
            if(!available(p)||p.getLocation().distanceSquared(b.getLocation())>49)return;
            if(n!=new int[]{0,1,2,1}[idx]){h.toast(p,"Try a different answer");return;}
            if(i==3&&h.stat(p,"storyTrack")==4&&progress(p,i)==0){
                if(idx==3){puzzle(p,b,i,key,1);return;}
                step(p,3,1);
            }
            if(i<0&&h.stat(p,key)!=day()){
                if(!key.endsWith(".final")){
                    puzzle(p,b,i,key+".final",(idx+1)%3);return;
                }
                String volume=key.substring(0,key.length()-6);
                if(h.stat(p,volume)==day())return;h.put(p,volume,day());h.earn(p,15);p.sendTitle("§6Volume restored","+15 Acorns • new page tomorrow",4,40,6);}
        });
    }h.open(p);
 }
}
