package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.block.Block;
import static org.bukkit.Material.*;
import static hop.Hop.*;

final class Nest {
 final Hop h;
 Nest(Hop plugin){h=plugin;}
 static final String[] groups={"Originals","Seating","Beds","Tables","Kitchen & shelves","Lights","Garden","Rugs","Biome keepsakes","Activities"};
 static final Material[] fish={ORANGE_CONCRETE,CYAN_CONCRETE,YELLOW_CONCRETE,LIGHT_BLUE_CONCRETE,BLUE_CONCRETE,RED_CONCRETE,MAGENTA_CONCRETE,WHITE_CONCRETE};
 static int index(Material m){return Arrays.asList(blocks).indexOf(m);}
 static boolean plant(Material m){int n=index(m);return m==MOSS_BLOCK||n>=52&&n<60;}
 static double height(int i){
    int n=(i-12)%8;
    return switch((i-12)/8){
        case 0 -> n%2==0?.45:.94;
        case 1 -> n>=6?1.55:.62;
        case 2 -> n==2?.38:.68;
        case 3 -> n<4?.88:1.42;
        case 4 -> .60+n*.09;
        case 5 -> 1.12;
        case 6 -> .06;
        case 7 -> .78;
        default -> .98;
    };
 }
 boolean available(Player p,int i){
    if(i==83)return h.stat(p,"sanctuary")>0;
    return i<69||i>75||(h.owned(p)&(1L<<(13+i-69)))!=0;
 }
 String source(int i){return i==83?"Enter the Sanctuary":Wilds.names[i-69]+" story";}
 void init(Player p){
    if(h.stat(p,"loft33")>0)return;
    h.put(p,"loft33",1);
    if(h.getConfig().contains(h.k(p)+"decor"))return;
    starter(p);
 }
 void starter(Player p){
    int[][] layout={{-5,26,20},{-4,26,4},{-4,26,44},{-5,28,60},{-4,28,60},{-5,31,1},{-4,31,0},{-3,31,0},{-4,32,28},{3,26,36},{4,26,36},{5,26,36},{4,29,28},{4,30,12},{3,29,12},{3,34,52},{-2,37,3}};
    var section=h.getConfig().getConfigurationSection(h.k(p)+"decor");
    int count=section==null?0:section.getKeys(false).size(),placed=0;
    Set<Integer> added=new HashSet<>();
    for(int[] spot:layout){
        if(count>=60)break;
        int id=spot[1]*20+spot[0]+8;
        if(added.contains(id))id+=1000;
        if(h.getConfig().contains(h.k(p)+"decor."+id))continue;
        int side=h.side(p);
        Location pos=h.at(Wilds.rx(side,spot[0],spot[1]),66,Wilds.rz(side,spot[0],spot[1]));
        boolean busy=false;
        for(Player g:h.users.keySet())if(p.getUniqueId().equals(h.users.get(g).home)&&h.insidePiece(g.getLocation(),pos,2))busy=true;
        if(busy)continue;
        h.put(p,"decor."+id,blocks[spot[2]].name());added.add(id);count++;placed++;
    }
    if(placed>0)h.put(p,"revision",h.stat(p,"revision")+1);
    if(p.getUniqueId().equals(h.users.get(p).home)){
        h.refreshFlat(h.users.get(p));h.toast(p,"Starter layout • "+placed+" pieces added");
    }
 }
 record Change(int id,String material,int turn,int water,int revision){}
 void remember(Player host,Hop.Run r,int id){
    int version=h.stat(host,"revision")+1;
    h.put(host,"revision",version);
    r.undo=new Change(id,h.getConfig().getString(h.k(host)+"decor."+id),h.stat(host,"turn."+id),h.stat(host,"water."+id),version);
 }
 void undo(Player p){
    Hop.Run r=h.users.get(p);Change c=r.undo;Player host=Bukkit.getPlayer(r.home);
    if(!h.builder(p)||host==null||c==null||h.stat(host,"revision")!=c.revision){h.toast(p,"No recent edit to undo");return;}
    h.put(host,"revision",c.revision+1);r.undo=null;
    h.put(host,"decor."+c.id,c.material);h.put(host,"turn."+c.id,c.turn);h.put(host,"water."+c.id,c.water);
    h.refreshFlat(r);p.getInventory().setHeldItemSlot(r.edit<0?2:0);h.toast(p,"Edit undone • purchases stay unlocked");
 }
 void menu(Player p){
    if(!h.builder(p)){h.toast(p,"Ask the host for build permission");return;}
    Hop.Run r=h.users.get(p);r.edit=-1;r.quote=-1;r.sample.clear();h.bar(p);
    h.begin(p,"Decorate • "+h.stat(p,"acorns")+" Acorns");
    for(int i=0;i<groups.length;i++){
        int g=i;h.button(p,i<5?2+i:6+i,blocks[i==0?0:12+8*(i-1)],"§e"+groups[i],()->browse(p,g));
    }
    if(p.getUniqueId().equals(r.home))h.button(p,18,CHEST,"§6Add starter layout",()->{
        h.begin(p,"Add starter layout?");
        h.button(p,11,LIME_DYE,"§aFill empty positions",()->{
            if(p.getUniqueId().equals(r.home))starter(p);
        },"§fUp to 17 pieces • keeps current furniture","§7Remove individually after placing");
        h.button(p,15,RED_DYE,"§cCancel",()->menu(p));h.open(p);
    },"§7Bedroom • kitchen • balcony");
    h.button(p,19,BRUSH,"§aFloor & wall finishes",()->finishes(p));
    h.button(p,22,BOOK,"§bHow to decorate",()->h.roomGuide(p),"§fLeft turns • right places","§fSneak + use removes • F finishes");
    h.button(p,25,BUNDLE,"§dMy outfit",()->h.studio(p,true));h.open(p);
 }
 void browse(Player p,int group){
    h.begin(p,groups[group]+" • "+h.stat(p,"acorns")+" Acorns");
    for(int j=0;j<(group==0?12:8);j++){
        int i=group==0?j:12+(group-1)*8+j;
        String grade=i==83?"§dSanctuary":i>=69&&i<76?"§bStory":required[i]>=6?"§6Legendary":required[i]>=4?"§dEpic":required[i]>=2?"§bRare":"§fClassic";
        String state=h.freePiece(p,i)?"§aReady to place":!available(p,i)?"§d"+source(i):"§eLevel "+required[i]+" • "+(cost[i]==0?"Free":cost[i]+" Acorns");
        h.button(p,1+j%6+9*(j/6),blocks[i],"§f"+furniture[i],()->{
            if(!h.builder(p))return;
            Hop.Run r=h.users.get(p);h.stand(r);r.edit=i;r.rotation=0;r.quote=-1;r.sample.clear();
            h.bar(p);p.getInventory().setHeldItemSlot(0);h.toast(p,h.caption(p,i)+" • aim at floor to preview");
        },grade,state,"§7Preview free • purchases need two clicks");
    }
    h.button(p,18,ARROW,"§fBack",()->menu(p));
    h.button(p,22,GOLD_NUGGET,"§6"+h.stat(p,"acorns")+" Acorns • Level "+Plaza.level(h.stat(p,"xp")),()->browse(p,group));h.open(p);
 }
 static final Material[] floors={OAK_PLANKS,CHERRY_PLANKS,DARK_OAK_PLANKS,BIRCH_PLANKS,DARK_PRISMARINE,SPRUCE_PLANKS};
 static final Material[] walls={SMOOTH_SANDSTONE,PINK_TERRACOTTA,LIGHT_BLUE_TERRACOTTA,CALCITE,WARPED_PLANKS,BOOKSHELF};
 void finishes(Player p){
    h.begin(p,"Floor • top / Walls • bottom");
    for(int row=0;row<2;row++)for(int i=0;i<floors.length;i++){
        int n=i;String key=row==0?"floor":"wall";Material m=(row==0?floors:walls)[i];
        h.button(p,1+i+9*row,m,"§e"+key+" • "+m.name().replace('_',' '),()->{
            if(!h.builder(p))return;
            Hop.Run r=h.users.get(p);Player host=Bukkit.getPlayer(r.home);if(host==null)return;
            h.put(host,"finish."+key,n);
            for(Player g:h.users.keySet())if(r.home.equals(h.users.get(g).home))finish(g,false);
        },"§aFree • apply to room");
    }
    h.button(p,18,ARROW,"§fBack",()->menu(p));h.open(p);
 }
 void finish(Player p,boolean reset){
    Hop.Run r=h.users.get(p);Player host=Bukkit.getPlayer(r.home);if(host==null&&!reset)return;
    int floor=reset?0:h.stat(host,"finish.floor"),wall=reset?0:h.stat(host,"finish.wall");
    for(int u=-8;u<=8;u++)for(int v=25;v<=33;v++){
        boolean edge=Math.abs(u)==8;if(edge&&v%5==3)continue;
        for(int y=edge?67:65;y<=(edge?69:65);y++){
            Location l=h.at(Wilds.rx(r.side,u,v),y,Wilds.rz(r.side,u,v));
            if(l.getBlock().getType()==(edge?SMOOTH_SANDSTONE:OAK_PLANKS))
                p.sendBlockChange(l,(edge?walls[wall]:floors[floor]).createBlockData());
        }
    }
 }
 void preview(Player p,Hop.Run r,Block b,boolean wall,int u,double rise,boolean ok){
    Location l=b.getLocation().add(.5,wall?.5:1+rise,.5);Hop.Rig ghost=r.sample;
    Material m=blocks[r.edit];l.setYaw(90*(r.side+(wall?0:r.rotation)));
    int mode=wall?u:0;
    if(ghost.tile!=m||ghost.turn!=mode||ghost.parts.isEmpty()){
        ghost.clear();ghost.only=p;ghost.tile=m;ghost.turn=mode;
        if(wall)ghost.add(l,m,-Math.signum(u)*.37,-.4,0,.09,.75,.75);
        else h.furnish(ghost,l,m);
    }
    ghost.follow(l,false,h.t);
    p.spawnParticle(Particle.DUST,l.clone().add(0,.12,0),12,.35,.035,.35,0,new Particle.DustOptions(ok?Color.LIME:Color.RED,1f));
 }
 boolean model(Hop.Rig a,Location l,Material m){
    int i=index(m);
    if(m==BLUE_CARPET){a.add(l,BLUE_WOOL,0,0,0,1,.075,1);return true;}
    if(i<12)return false;
    int n=(i-12)%8;double top=height(i);Material wood=blocks[12+n],fabric=blocks[20+n];int[] both={-1,1};
    switch((i-12)/8){
        case 0 -> {
            for(int d:both)a.add(l,wood,d*.32,0,0,.11,.32,.71);
            a.add(l,fabric,0,.30,0,.87,.15,.78);
            if(n%2==1){
                a.add(l,wood,0,.33,-.37,.89,.61,.12);
                a.add(l,fabric,0,.44,-.26,.72,.41,.13);
                if(n>2)for(int d:both)a.add(l,wood,d*.41,.4,0,.11,.23,.7);
            }
        }
        case 1 -> {
            a.add(l,wood,0,0,0,.96,.27,.99);a.add(l,fabric,0,.27,0,.97,.2,.98);
            a.add(l,WHITE_WOOL,0,.47,-.32,.79,.11,.27);
            a.add(l,wood,0,.31,-.46,.97,.31,.07);
            if(n>=6){
                for(int d:both)for(int f:both)a.add(l,wood,.43*d,.27,.43*f,.07,1.2,.07);
                a.add(l,fabric,0,1.46,0,1,.09,1);
            }else if(n%2==1)for(int d:both)a.add(l,wood,.45*d,.27,0,.09,.29,.95);
        }
        case 2 -> {
            for(int d:both)a.add(l,wood,d*.36,0,0,.12,top-.09,.68);
            if(n%2==1){a.add(l,m,.25,.24,0,.37,.34,.69);a.add(l,GOLD_BLOCK,.25,.39,.36,.12,.05,.04);}
            a.add(l,m,0,top-.09,0,1,.09,.84);
        }
        case 3 -> {
            a.add(l,m,0,.05,0,.88,top-.14,.73);
            for(int d:both)a.add(l,wood,d*.44,0,0,.1,top,.81);
            a.add(l,n==2||n==3?POLISHED_ANDESITE:wood,0,top-.09,0,.97,.09,.82);
            if(n<2||n>4)for(int d:both)a.add(l,GOLD_BLOCK,d*.12,top*.58,.38,.08,.11,.05);
        }
        case 4 -> {
            a.add(l,wood,0,0,0,.47,.09,.47);a.add(l,GOLD_BLOCK,0,.09,0,.075,top-.45,.075);
            a.add(l,m,0,top-.39,0,.36,.33,.36);
            a.add(l,n==3?RED_MUSHROOM_BLOCK:wood,0,top-.06,0,n==3?.73:.45,.06,n==3?.73:.45);
            for(BlockDisplay d:a.parts)d.setBrightness(new Display.Brightness(15,15));
        }
        case 5 -> {
            double y=.36+Math.max(0,a.stage)*.17;
            a.add(l,TERRACOTTA,0,0,0,.48,.25,.48);a.add(l,wood,0,.23,0,.55,.06,.55);
            a.add(l,SPRUCE_LOG,0,.29,0,.1,y-.22,.1);
            a.add(l,m,0,y,0,n==2?.41:.63,.26,.61);
            for(int d:both)a.add(l,m,d*.25,y-.06+d*.04,0,.29,.19,.34);
            if(a.stage==2)a.add(l,fabric,0,.96,0,.2,.16,.2);
        }
        case 6 -> {
            a.add(l,fabric,0,0,0,1,.045,1);
            for(int d:both)a.add(l,QUARTZ_BLOCK,0,.045,d*.37,.92,.015,.06);
            if(n%2==0)a.add(l,wood,0,.045,0,.29,.015,.29);
        }
        case 7 -> {
            a.add(l,wood,0,0,0,.58,.11,.58);
            a.add(l,m,0,.11,0,.35,.41,.35);
            a.add(l,n==3?RED_MUSHROOM_BLOCK:n==7?PRISMARINE:GOLD_BLOCK,0,.52,0,n==3||n==7?.78:.42,.08,.46);
            a.add(l,new Material[]{FLOWER_POT,OAK_LEAVES,HONEYCOMB_BLOCK,SHROOMLIGHT,AMETHYST_BLOCK,BLUE_ICE,OCHRE_FROGLIGHT,LILY_PAD}[n],0,.6,0,.27,.18,.27);
        }
        default -> {
            a.add(l,wood,0,0,0,.59,.1,.59);a.add(l,wood,0,.1,0,.18,.43,.18);
            a.add(l,wood,0,.5,0,.78,.08,.59);
            if(n==5){a.add(l,COPPER_BLOCK,0,.66,0,.22,.22,.87);a.add(l,BLUE_ICE,0,.63,-.43,.28,.28,.06);}
            else if(n==3){a.add(l,GOLD_BLOCK,0,.58,0,.2,.17,.2);a.add(l,GOLD_BLOCK,0,.75,0,.5,.23,.5);}
            else if(n==4){a.add(l,GLASS,0,.58,0,.77,.4,.58);a.add(l,fish[Math.max(0,a.stage)],0,.78,0,.34,.13,.14);}
            else if(n==7){a.add(l,AMETHYST_BLOCK,0,.58,0,.56,.11,.51);a.add(l,PEARLESCENT_FROGLIGHT,0,.69,0,.29,.29,.29);}
            else {a.add(l,m,0,.58,0,.65,.39,.52);a.add(l,n==2?BOOKSHELF:GOLD_BLOCK,0,.66,.27,.38,.17,.04);}
        }
    }
    return true;
 }
 boolean use(Player p,Player host,Hop.Rig piece,Location l,int id){
    int i=index(piece.tile);
    if(i>=12&&i<28){h.mountSeat(p,h.users.get(p),l.clone().add(0,.84,0));return true;}
    if(i==7||i==80){
        h.begin(p,"Aquarium • caught fish");
        for(int j=0;j<8;j++){
            int n=j;boolean got=(h.stat(host,"catchBook")&(1<<j))!=0;
            h.button(p,9+j,got?fish[j]:GRAY_DYE,got?"§b"+h.catches[j]:"§7Undiscovered",()->{
                if(p==host&&got){h.put(host,"showFish",n);h.refreshFlat(h.users.get(p));}
            },p==host?"§fSelect to display":"§7Host’s collection");
        }
        h.open(p);return true;
    }
    if(i==76||i==77){h.playTune(p,i-76);return true;}
    if(i==79){h.toast(p,host.getName()+" • "+h.stat(host,"lumiWins")+" victories");return true;}
    if(i==78||i==83){h.life.menu(p);return true;}
    if(i==81){
        Location sky=h.at(Wilds.rx(h.users.get(p).side,0,45),72,Wilds.rz(h.users.get(p).side,0,45));
        for(int j=0;j<5;j++)for(int k=0;k<5;k++){
            double a=(j*2+k*.2)*Math.PI/5,rad=2.5-Math.abs(k-2)*.56;
            p.spawnParticle(Particle.END_ROD,sky.clone().add(Wilds.rx(h.users.get(p).side,1,0)*rad*Math.cos(a),rad*Math.sin(a),Wilds.rz(h.users.get(p).side,1,0)*rad*Math.cos(a)),3,.03,.03,.03,.003);
        }
        h.toast(p,"Skywatch • look over the balcony");return true;
    }
    if(i==82){h.map(p);return true;}
    if(i==43){menu(p);return true;}
    return false;
 }
}
