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
 static final String[] groups={"Living room","Tables & desks","Kitchen","Bedroom","Rugs","Paintings","Plants","Lighting","Music & collections","Keepsakes"};
 static final int[][] catalog={
    {84,13,89,0,12,14,15,16,17,18,19,1,40,44},
    {87,88,4,28,29,30,31,32,33,34,35,42,43},
    {90,91,36,37,38,39,10},{20,6,21,22,23,24,25,26,27,41},
    {85,86,2,60,61,62,63,64,65,66,67},{92,93,94},{95,96,52,53,54,3,55,56,57,58,59},
    {5,8,45,46,47,48,49,50,51},{76,77,9,79,80,7,78,81,82},
    {68,69,70,71,72,73,74,75,83,11}};
 static int cycle(int pos,int delta,int count){return Math.floorMod(pos+delta,count);}
 void tools(Player p,Hop.Run r){
    var bag=p.getInventory();
    if(h.builder(p)&&r.edit>=0){
        bag.setItem(0,h.item(p,blocks[r.edit],"§aPlace • "+h.caption(p,r.edit),null));
        bag.setItem(1,h.item(p,ARROW,"§bPrevious design",null));
        bag.setItem(2,h.item(p,SPECTRAL_ARROW,"§bNext design",null));
        bag.setItem(3,h.item(p,COMPASS,"§eTurn 90°",null));
        bag.setItem(4,h.item(p,SHEARS,"§cRemove • aim at a piece",null));
        bag.setItem(5,h.item(p,CLOCK,"§6Undo",null));
        bag.setItem(6,h.item(p,BOOK,"§eCatalogue",null));
        bag.setItem(8,h.item(p,LIME_DYE,"§aFinish editing",null));return;
    }
    if(h.builder(p)){
        bag.setItem(0,h.item(p,BRUSH,"§aDecorate • catalogue",null));
        bag.setItem(1,h.item(p,SHEARS,"§cRemove • aim and use",null));
        bag.setItem(3,h.item(p,CLOCK,"§6Undo last edit",null));
    }
    bag.setItem(5,h.item(p,BUNDLE,"§dMy outfit",null));
    bag.setItem(6,h.item(p,ALLAY_SPAWN_EGG,"§bLumi",null));
    bag.setItem(7,h.item(p,NAME_TAG,"§eFriends",null));
    bag.setItem(8,h.item(p,OAK_DOOR,"§6Leave home",null));
 }
 void done(Player p,Hop.Run r){
    r.edit=-1;r.quote=-1;r.sample.clear();h.bar(p);p.getInventory().setHeldItemSlot(2);
    h.toast(p,"Use furniture with an empty paw");
 }
 void choose(Player p,int group,int slot){
    if(!h.builder(p))return;
    Hop.Run r=h.users.get(p);h.stand(r);r.collection=group;r.cursor=slot;
    r.edit=catalog[group][slot];r.rotation=0;r.quote=-1;r.sample.clear();
    h.bar(p);p.getInventory().setHeldItemSlot(0);
    h.toast(p,h.caption(p,r.edit)+(painting(r.edit)?" • aim at a wall":" • aim to preview"));
 }
 boolean tool(Player p,Hop.Run r){
    int slot=p.getInventory().getHeldItemSlot();
    if(h.t<r.delay)return true;
    if(r.edit>=0&&h.builder(p)){
        switch(slot){
            case 0->{return false;}
            case 1,2->choose(p,r.collection,cycle(r.cursor,slot==1?-1:1,catalog[r.collection].length));
            case 3->{r.rotation=(r.rotation+1)%4;r.sample.clear();p.getInventory().setHeldItemSlot(0);}
            case 4->{h.aimDecor(p,true);return true;}
            case 5->undo(p);
            case 6->menu(p);
            case 8->done(p,r);
            default->{}
        }
    }else if(slot==0&&h.builder(p))menu(p);
    else if(slot==1&&h.builder(p)){h.aimDecor(p,true);return true;}
    else if(slot==3&&h.builder(p))undo(p);
    else if(slot==5)h.studio(p,true);
    else if(slot==6)h.life.menu(p);
    else if(slot==7)h.social(p);
    else if(slot==8)h.lobby(p);
    else return false;
    r.delay=h.t+3;return true;
 }
 static final Material[] fish={ORANGE_CONCRETE,CYAN_CONCRETE,YELLOW_CONCRETE,LIGHT_BLUE_CONCRETE,BLUE_CONCRETE,RED_CONCRETE,MAGENTA_CONCRETE,WHITE_CONCRETE};
 static int index(Material m){return Arrays.asList(blocks).indexOf(m);}
 static boolean switchable(Material m){int n=index(m);return n==89||n==90||n==91||n==5||n==8||n>=44&&n<52;}
 static boolean plant(Material m){int n=index(m);return m==MOSS_BLOCK||n>=52&&n<60;}
 static double height(int i){
    if(i>=84)return switch(i){
        case 84->1;case 85,86->.029;case 87->.48;case 88->.82;case 89->1.6;
        case 90->1.96;case 91->1.2;case 95,96->.55;default->.9;};
    if(i==76||i==77||i==79||i==80)return switch(i){case 76->.79;case 77->.56;case 79->.86;default->1.24;};
    if(i>=60&&i<=67)return .029;
    if(i>=52&&i<=54)return .79;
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
    if(h.stat(p,"studio36")!=0)return;
    // Preserve both original layouts. Start the new studio with a clear floor.
    if(h.getConfig().contains(h.k(p)+"decor")||h.getConfig().contains(h.k(p)+"finish"))h.put(p,"oldRoom",1);
    swap(p,"before36");h.put(p,"studio36",1);h.saveConfig();
 }
 void swap(Player p,String name){
    swapSections(h.getConfig(),h.k(p),name);h.dirty=true;
 }
 static void swapSections(org.bukkit.configuration.ConfigurationSection data,String prefix,String name){
    for(String key:List.of("decor","turn","water","off","finish")){
        String active=prefix+key,archive=prefix+name+"."+key;
        var current=data.getConfigurationSection(active);
        var reserve=data.getConfigurationSection(archive);
        Map<String,Object> saved=current==null?Map.of():current.getValues(false);
        Map<String,Object> next=reserve==null?Map.of():reserve.getValues(false);
        data.set(active,null);data.set(archive,null);
        for(var e:saved.entrySet())data.set(archive+"."+e.getKey(),e.getValue());
        for(var e:next.entrySet())data.set(active+"."+e.getKey(),e.getValue());
    }
 }
 record Change(int id,String material,int turn,int water,int off,int revision){}
 void remember(Player host,Hop.Run r,int id){
    int version=h.stat(host,"revision")+1;
    h.put(host,"revision",version);
    r.undo=new Change(id,h.getConfig().getString(h.k(host)+"decor."+id),h.stat(host,"turn."+id),h.stat(host,"water."+id),h.stat(host,"off."+id),version);
 }
 void undo(Player p){
    Hop.Run r=h.users.get(p);Change c=r.undo;Player host=Bukkit.getPlayer(r.home);
    if(!h.builder(p)||host==null||c==null||h.stat(host,"revision")!=c.revision){h.toast(p,"No recent edit to undo");return;}
    stopSource(host,c.id);h.put(host,"revision",c.revision+1);r.undo=null;
    h.put(host,"decor."+c.id,c.material);h.put(host,"turn."+c.id,c.turn);h.put(host,"water."+c.id,c.water);h.put(host,"off."+c.id,c.off);
    h.refreshFlat(r);p.getInventory().setHeldItemSlot(r.edit<0?2:0);h.toast(p,"Edit undone • purchases stay unlocked");
 }
 // Swap two independent sets of flat configuration sections. Never copy
 // ownership, harvest counters, permissions or guest state with the furniture.
 void switchRoom(Player p,String name){
    Hop.Run r=h.users.get(p);
    if(!p.getUniqueId().equals(r.home)||!r.flat)return;
    for(var entry:h.users.entrySet())if(r.home.equals(entry.getValue().home)&&entry.getKey()!=p){
        h.toast(p,"Switch layouts when the room is empty of visitors");return;
    }
    swap(p,name);h.put(p,"revision",h.stat(p,"revision")+1);
    h.home(p,p);
    h.saveConfig();
 }
 void menu(Player p){
    if(!h.builder(p)){h.toast(p,"Ask the host for build permission");return;}
    Hop.Run r=h.users.get(p);r.edit=-1;r.quote=-1;r.sample.clear();h.bar(p);
    h.begin(p,"Decorate • "+h.stat(p,"acorns")+" Acorns");
    for(int i=0;i<groups.length;i++){
        int g=i;h.button(p,i<6?i+1:i+4,blocks[catalog[i][0]],"§e"+groups[i],()->browse(p,g));
    }
    if(p.getUniqueId().equals(r.home)){
        h.button(p,20,CHERRY_DOOR,"§aSwap with second layout",()->switchRoom(p,"reserve"),"§7Both are saved • switch when alone");
        if(h.getConfig().contains(h.k(p)+"before36")||h.stat(p,"oldRoom")==1)
            h.button(p,24,CHEST,"§6Swap with saved 3.5 layout",()->switchRoom(p,"before36"),"§7Stores current room in its place");
    }
    h.button(p,18,BRUSH,"§aFloor & wall finishes",()->finishes(p));
    h.button(p,22,BOOK,"§bHow to decorate",()->h.roomGuide(p),"§fPick a design • right-click to place","§fUse shears to remove • clock to undo");
    h.button(p,26,LIME_DYE,"§aDone",()->done(p,r));h.open(p);
 }
 void browse(Player p,int group){
    if(!h.builder(p))return;
    h.begin(p,groups[group]+" • "+h.stat(p,"acorns")+" Acorns");
    for(int j=0;j<catalog[group].length;j++){
        int i=catalog[group][j],slot=j;
        String state=h.freePiece(p,i)?"§aReady to place":!available(p,i)?"§d"+source(i):"§eLevel "+required[i]+" • "+(cost[i]==0?"Free":cost[i]+" Acorns");
        h.button(p,1+j%7+9*(j/7),blocks[i],"§f"+furniture[i],()->choose(p,group,slot),
            state,painting(i)?"§7Hang on an interior wall":rug(i)?"§7One click • "+(span(i,0,false)==1?"5 × 3":"5 × 1"):small(i)?"§7Floor or tabletop":"§7Select to preview • paid unlocks ask twice");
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
    for(int u=-8;u<=8;u++)for(int v=24;v<=34;v++){
        boolean edge=Math.abs(u)==8||v==24;
        for(int y=edge?67:65;y<=(edge?70:65);y++){
            Location l=h.at(Wilds.rx(r.side,u,v),y,Wilds.rz(r.side,u,v));
            if(l.getBlock().getType()==(edge?SMOOTH_SANDSTONE:OAK_PLANKS))
                p.sendBlockChange(l,(edge?walls[wall]:floors[floor]).createBlockData());
        }
    }
 }
 static boolean painting(int i){return i>=92&&i<=94;}
 static boolean rug(int i){return i==85||i==86||i==2||i>=60&&i<=67;}
 static boolean small(int i){return i==95||i==96||i==77||i==79||i==68||i>=55&&i<=59;}
 static boolean surface(int i){return i==4||i==87||i==88||i>=28&&i<=37||i==41||i==42;}
 static int span(int i,int turn,boolean x){
    boolean longAxis=x==((turn&1)==0);
    if(rug(i))return longAxis?2:i==86||i==61?0:1;
    return longAxis&&(i==84||i>=87&&i<=89)?1:0;
 }
 static boolean covers(int id,int i,int turn,int u,int v){
    return Math.abs(id%20-8-u)<=span(i,turn,true)&&Math.abs(id%1000/20-v)<=span(i,turn,false);
 }
 static boolean valid(int i,int turn,int u,int v){
    int x=span(i,turn,true),z=span(i,turn,false);
    return Math.abs(u)+x<=7&&v-z>=25&&v+z<=39&&(rug(i)||Math.abs(u)>x||v-z>28);
 }
 int covering(Hop.Run r,int u,int v,boolean carpet,int skip){
    for(var e:r.decor.cells.entrySet()){
        int id=e.getKey();if(id>=4000||id==skip)continue;
        var a=e.getValue();int n=index(a.tile);
        if(a.legacyMat)n=-1;
        if(rug(n)==carpet&&covers(id,n,a.turn,u,v))return id;
    }
    return -1;
 }
 boolean overlap(Hop.Run r,int i,int turn,int u,int v,boolean carpet){
    int x=span(i,turn,true),z=span(i,turn,false);
    for(int a=u-x;a<=u+x;a++)for(int b=v-z;b<=v+z;b++)if(covering(r,a,b,carpet,-1)>=0)return true;
    return false;
 }
 int wallId(Hop.Run r,Block b){
    int u=Wilds.rx(-r.side&3,b.getX(),b.getZ()),v=Wilds.rz(-r.side&3,b.getX(),b.getZ());
    if(b.getY()<167||b.getY()>170)return -1;
    if(!(Math.abs(u)==8&&v>=25&&v<=33||v==24&&Math.abs(u)>1&&Math.abs(u)<=7))return -1;
    return (4+b.getY()-167)*1000+v*20+u+8;
 }
 void frame(Hop.Rig a,Location l,Material m,int side,int u,int v){
    int turn=side+(v==24?0:u>0?1:3);
    l.setYaw(turn*90);l.add(l.getDirection().multiply(.51));
    a.add(l,DARK_OAK_PLANKS,0,.025,0,.95,.95,.07);
    a.add(l,BIRCH_PLANKS,0,.072,.041,.86,.856,.02);
    int theme=index(m)-92;
    if(theme<0){a.add(l,m,0,.12,.06,.76,.76,.025);return;}
    Material sky=new Material[]{PURPLE_TERRACOTTA,PINK_TERRACOTTA,LIGHT_BLUE_TERRACOTTA}[theme];
    a.add(l,sky,0,.12,.06,.76,.76,.02);
    a.add(l,theme==0?ORANGE_CONCRETE:END_STONE,.16,.62,.08,.14,.14,.02);
    a.add(l,theme==0?BLUE_TERRACOTTA:GREEN_TERRACOTTA,0,.12,.08,.76,.24,.02);
    for(int j=-2;j<=2;j++){
        double y=.36+.055*Math.abs(j);
        if(theme==0)a.add(l,j==1?YELLOW_TERRACOTTA:LIGHT_BLUE_TERRACOTTA,j*.14,.18+(j%2)*.06,.1,.10,.03,.02);
        else {
            a.add(l,DARK_OAK_LOG,j*.14,.29,.1,.03,y-.23,.02);
            a.add(l,theme==1?PINK_WOOL:GREEN_WOOL,j*.14,y,.12,.14,theme==1?.13:.24,.02);
        }
    }
 }
 void preview(Player p,Hop.Run r,Block b,boolean wall,int u,double rise){
    Location l=b.getLocation().add(.5,wall?0:1+rise,.5);Hop.Rig ghost=r.sample;
    Material m=blocks[r.edit];l.setYaw(90*(r.side+r.rotation));
    int v=Wilds.rz(-r.side&3,b.getX(),b.getZ());
    if(wall){
        if(ghost.tile==m&&!ghost.parts.isEmpty()&&ghost.last!=null&&ghost.last.equals(l))return;
        ghost.clear();ghost.only=p;ghost.tile=m;ghost.last=l.clone();frame(ghost,l,m,r.side,u,v);return;
    }
    if(ghost.tile!=m||ghost.turn!=r.rotation||ghost.parts.isEmpty()){
        ghost.clear();ghost.only=p;ghost.tile=m;ghost.turn=r.rotation;h.furnish(ghost,l,m);
    }
    ghost.follow(l,false,h.t);
 }
 boolean model(Hop.Rig a,Location l,Material m){
    int i=index(m);
    if(a.legacyMat&&m==BLUE_CARPET){a.add(l,BLUE_WOOL,0,0,0,1,.075,1);return true;}
    if(rug(i)&&!a.legacyMat){
        double depth=span(i,0,false)==1?2.94:.96;
        Material wool=i==85?ORANGE_WOOL:i==86?CYAN_WOOL:i==2?BLUE_WOOL:blocks[i-40];
        a.add(l,i==85?RED_TERRACOTTA:GRAY_WOOL,0,.002,0,4.95,.012,depth);
        a.add(l,BIRCH_PLANKS,0,.014,0,4.72,.004,depth-.16);
        a.add(l,wool,0,.018,0,4.61,.004,depth-.26);
        for(int side:new int[]{-1,1}){
            a.add(l,WHITE_WOOL,side*2.07,.022,0,.075,.005,depth-.27);
            a.add(l,BROWN_WOOL,side*1.92,.022,0,.055,.005,depth-.27);
        }
        for(int j=-2;j<=2;j++)a.add(l,i==85?YELLOW_TERRACOTTA:LIGHT_BLUE_WOOL,0,.022,j*depth*.057,1.9-Math.abs(j)*.59,.007,depth*.057);
        return true;
    }
    if(i==84){
        a.add(l,SPRUCE_PLANKS,0,.05,0,2.88,.23,.86);
        for(int j=-1;j<=1;j++){
            a.add(l,SMOOTH_QUARTZ,j*.87,.28,.07,.85,.22,.74);
            a.add(l,LIGHT_GRAY_WOOL,j*.87,.34,-.35,.85,.66,.24);
        }
        for(int s:new int[]{-1,1}){
            a.add(l,LIGHT_GRAY_WOOL,1.39*s,.17,0,.2,.46,.94);
            a.add(l,s==1?CYAN_WOOL:YELLOW_WOOL,1.05*s,.50,-.1,.38,.38,.18);
        }
        return true;
    }
    if(i==87||i==88){
        double y=height(i);
        for(int s:new int[]{-1,1})for(int d:new int[]{-1,1})
            a.add(l,DARK_OAK_PLANKS,s*1.08,0,d*.32,.11,y-.08,.11);
        a.add(l,i==87?STRIPPED_SPRUCE_WOOD:BIRCH_PLANKS,0,y-.08,0,2.6,.08,.91);
        if(i==88){
            a.add(l,SPRUCE_PLANKS,.81,.12,0,.6,.62,.67);
            for(int j=0;j<3;j++){
                a.add(l,OAK_PLANKS,.81,.15+j*.19,.35,.55,.17,.03);
                a.add(l,GOLD_BLOCK,.81,.22+j*.19,.38,.16,.035,.04);
            }
        }else{
            a.add(l,SPRUCE_PLANKS,0,.10,0,2.2,.045,.69);
            a.add(l,BOOKSHELF,-.6,.145,0,.62,.18,.6);
        }
        return true;
    }
    if(i==89){
        a.add(l,DARK_OAK_PLANKS,0,.04,0,2.88,.33,.66);
        for(int d:new int[]{-1,1}){
            a.add(l,STRIPPED_SPRUCE_WOOD,d*.89,.09,.34,.92,.23,.05);
            a.add(l,BLACK_CONCRETE,d*.64,.37,0,.10,.12,.23);
        }
        a.add(l,BLACK_CONCRETE,0,.48,0,2.16,1.12,.10);
        if(a.stage!=1){
            a.add(l,LIGHT_BLUE_CONCRETE,0,.54,.065,2.04,.99,.04);
            a.add(l,YELLOW_CONCRETE,.59,1.14,.09,.27,.27,.02);
            for(int j=-4;j<=4;j++)a.add(l,j%2==0?CYAN_TERRACOTTA:WARPED_PLANKS,j*.22,.54,.09,.23,.48-.08*Math.abs(j%3),.03);
            a.add(l,BLUE_TERRACOTTA,0,.54,.115,2.04,.18,.035);
        }
        return true;
    }
    if(i==90){
        a.add(l,LIGHT_GRAY_CONCRETE,0,.02,-.06,.92,1.94,.76);
        a.add(l,WHITE_CONCRETE,0,1.37,.36,.9,.56,.10);
        if(a.stage!=1){
            a.add(l,WHITE_CONCRETE,0,.04,.36,.9,1.30,.10);
            a.add(l,GRAY_CONCRETE,-.32,.78,.45,.06,.47,.07);
            a.add(l,RED_CONCRETE,.22,1.05,.42,.14,.14,.04);
        }else{
            for(int j=0;j<3;j++){
                a.add(l,QUARTZ_BLOCK,0,.12+j*.4,.35,.81,.04,.28);
                a.add(l,new Material[]{MELON,RED_WOOL,HONEY_BLOCK}[j],.15*(j-1),.16+j*.4,.36,.28,.23,.2);
            }
            a.add(l,WHITE_CONCRETE,.44,.04,.40,.06,1.3,.19);
        }
        return true;
    }
    if(i==91){
        a.add(l,STRIPPED_OAK_WOOD,0,0,0,.96,.8,.86);
        a.add(l,QUARTZ_BLOCK,0,.8,0,1,.09,.9);
        a.add(l,GRAY_CONCRETE,0,.89,.05,.69,.012,.52);
        a.add(l,IRON_BLOCK,0,.89,-.32,.06,.29,.06);
        a.add(l,IRON_BLOCK,0,1.14,-.17,.06,.06,.33);
        if(a.stage==1)a.add(l,LIGHT_BLUE_STAINED_GLASS,0,.90,0,.055,.24,.055);
        return true;
    }
    if(i==95||i==96){
        a.add(l,i==95?TERRACOTTA:WHITE_TERRACOTTA,0,0,0,.21,.15,.21);
        a.add(l,CUT_COPPER,0,.15,0,.25,.035,.25);
        a.add(l,GREEN_CONCRETE,0,.18,0,.025,.3,.025);
        for(int s:new int[]{-1,1}){
            a.add(l,AZALEA_LEAVES,s*.09,.21+.03*s,0,.18,.08,.15);
            a.add(l,i==95?WHITE_WOOL:PURPLE_WOOL,s*.065,.40+.04*s,0,.13,.105,.12);
        }
        a.add(l,i==95?OCHRE_FROGLIGHT:PEARLESCENT_FROGLIGHT,0,.465,.02,.08,.08,.08);
        return true;
    }
    if(i==7||i==80){
        double offset=(i==7?1.05:height(i))-.8;
        a.add(l,STRIPPED_DARK_OAK_WOOD,0,.02,0,.98,offset-.02,.72);
        a.add(l,LIGHT_BLUE_STAINED_GLASS,0,offset,0,.94,.72,.65);
        a.add(l,SAND,0,offset,0,.9,.08,.61);
        a.add(l,DARK_PRISMARINE,0,offset+.72,0,1,.08,.72);
        a.add(l,SEA_LANTERN,0,offset+.68,0,.7,.04,.24);
        for(int s:new int[]{-1,1}){
            a.add(l,WARPED_PLANKS,s*.34,offset+.07,-.16,.07,s==1?.33:.21,.07);
            a.add(l,s==1?BRAIN_CORAL_BLOCK:FIRE_CORAL_BLOCK,s*.29,offset+.08,.09,.16,.14,.13);
        }
        a.add(l,fish[Math.max(0,a.stage)],0,offset+.35,.04,.26,.14,.10);
        a.add(l,ORANGE_WOOL,-.18,offset+.32,.04,.09,.20,.07);
        a.add(l,BLACK_WOOL,.084,offset+.43,.09,.03,.03,.03);
        return true;
    }
    if(i==79){
        a.add(l,POLISHED_BLACKSTONE,0,0,0,.63,.18,.48);
        a.add(l,GOLD_BLOCK,0,.05,.25,.34,.08,.02);
        a.add(l,GOLD_BLOCK,0,.18,0,.11,.26,.11);
        a.add(l,GOLD_BLOCK,0,.4,0,.32,.16,.32);
        a.add(l,GOLD_BLOCK,0,.55,0,.49,.28,.49);
        a.add(l,YELLOW_TERRACOTTA,0,.83,0,.39,.015,.39);
        for(int d:new int[]{-1,1}){
            a.add(l,GOLD_BLOCK,d*.38,.53,0,.056,.23,.06);
            for(double y:new double[]{.51,.75})a.add(l,GOLD_BLOCK,d*.29,y,0,.23,.055,.06);
        }
        return true;
    }
    if(i==77){
        a.add(l,CHERRY_PLANKS,0,.02,0,.56,.18,.4);
        a.add(l,GOLD_BLOCK,0,.2,0,.58,.025,.41);
        a.add(l,CHERRY_WOOD,0,.21,-.19,.58,.35,.05);
        a.add(l,AMETHYST_BLOCK,0,.26,-.15,.44,.24,.035);
        a.add(l,GOLD_BLOCK,0,.22,0,.035,.18,.035);
        a.add(l,PEARLESCENT_FROGLIGHT,0,.37,0,.12,.12,.12);
        a.add(l,GOLD_BLOCK,.31,.11,0,.09,.04,.05);
        return true;
    }
    if(i==76){
        a.add(l,DARK_OAK_PLANKS,0,0,0,.92,.53,.68);
        for(int d:new int[]{-1,1}){
            a.add(l,BLACK_TERRACOTTA,.29*d,.08,.35,.26,.37,.04);
            a.add(l,GOLD_BLOCK,.29*d,.18,.38,.13,.13,.03);
        }
        a.add(l,BLACK_CONCRETE,-.10,.53,0,.48,.04,.48);
        a.add(l,RED_WOOL,-.10,.57,0,.17,.025,.17);
        a.add(l,GOLD_BLOCK,.29,.53,-.16,.055,.18,.055);
        a.add(l,QUARTZ_BLOCK,.18,.7,-.16,.27,.045,.05);
        return true;
    }
    if(i==44){
        a.add(l,POLISHED_BLACKSTONE,0,0,0,.93,.12,.93);
        for(int d:new int[]{-1,1}){
            a.add(l,STONE_BRICKS,d*.40,.12,0,.13,.21,.94);a.add(l,STONE_BRICKS,0,.12,d*.4,.68,.21,.13);
            a.add(l,SPRUCE_LOG,d*.16,.12,0,.16,.17,.66);
            if(a.stage!=1)a.add(l,d<0?SHROOMLIGHT:OCHRE_FROGLIGHT,d*.09,.25,0,.18,d<0?.25:.35,.34);
        }
        return true;
    }
    if(i>=52&&i<=54){
        a.add(l,SPRUCE_PLANKS,0,0,0,.95,.24,.9);a.add(l,DIRT,0,.24,0,.84,.035,.81);
        for(int x:new int[]{-1,1})for(int z:new int[]{-1,1}){
            a.add(l,i==54?HAY_BLOCK:LIME_CONCRETE,.2*x,.27,.2*z,.17,.11+Math.max(0,a.stage)*.17,.19);
            if(a.stage==2)a.add(l,i==52?ORANGE_CONCRETE:i==53?RED_CONCRETE:YELLOW_WOOL,.2*x,.64,.2*z,.2,.15,.2);
        }
        return true;
    }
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
            a.add(l,a.stage==1?GRAY_WOOL:m,0,top-.39,0,.36,.33,.36);
            a.add(l,n==3?RED_MUSHROOM_BLOCK:wood,0,top-.06,0,n==3?.73:.45,.06,n==3?.73:.45);
            if(a.stage!=1)for(BlockDisplay d:a.parts)d.setBrightness(new Display.Brightness(15,15));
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
 boolean blocked(Hop.Run r,Location from,double x,double z){
    for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
        int bx=(int)Math.floor(x)+dx,bz=(int)Math.floor(z)+dz;
        if(Math.abs(x-bx-.5)>=.63||Math.abs(z-bz-.5)>=.63)continue;
        if(Math.abs(from.getX()-bx-.5)<.63&&Math.abs(from.getZ()-bz-.5)<.63)continue;
        int u=Wilds.rx(-r.side&3,bx,bz),v=Wilds.rz(-r.side&3,bx,bz);
        if(Math.abs(u)>7||v<25||v>39)continue;
        int base=covering(r,u,v,false,-1);
        if(base>=0&&h.heightOf(r.decor.cells.get(base).tile)>.1)return true;
    }
    return false;
 }
 record Song(int source,int track,int start,boolean box){}
 final Map<UUID,Song> playing=new HashMap<>();
 static final int[][] melodies={
    {7,12,16,14,12,9,7,-1,4,7,9,12,7,4,2,-1},
    {14,9,5,2,9,12,14,-1,17,16,14,9,12,5,2,-1},
    {19,-1,16,14,12,7,9,12,16,19,21,16,14,12,7,-1},
    {5,9,12,-1,14,12,9,7,5,7,9,12,16,14,9,-1},
    {4,7,11,12,16,14,11,7,9,-1,12,16,19,16,12,9},
    {9,12,16,19,16,12,7,11,14,17,14,11,5,9,12,-1},
    {0,7,10,12,-1,15,12,7,5,12,10,7,3,5,7,-1}};
 static final int[] roots={0,5,9,7,0,9,5,7,9,4,5,0,2,5,7,0};
 static final int[] tempo={7,5,6,5,4,6,4};
 void depart(Player p,Hop.Run r){if(p.getUniqueId().equals(r.home))playing.remove(r.home);}
 void stopSource(Player host,int id){
    var song=playing.get(host.getUniqueId());
    if(song!=null&&song.source==id)playing.remove(host.getUniqueId());
 }
 static float pitch(int n){return (float)(.5*Math.pow(2,n/12.));}
 void note(Player g,Sound s,int key,float volume){
    g.playSound(g.getLocation(),s,SoundCategory.RECORDS,volume,pitch(key));
 }
 void piano(Player p,Player host,Location l){
    int n=roots[h.users.get(p).song++%16];
    for(Player g:h.users.keySet())if(host.getUniqueId().equals(h.users.get(g).home))
        for(int d:new int[]{0,4,7})note(g,Sound.BLOCK_NOTE_BLOCK_HARP,n+d,.45f);
 }
 static int melody(int track,int beat){
    int n=melodies[track][beat%16];
    return n<0?n:Math.min(24,n+new int[]{0,2,5,0,0,5,2,0}[beat/16%8]);
 }
 void music(){
    if(playing.isEmpty())return;
    for(var entry:h.users.entrySet()){
        UUID room=entry.getValue().home;if(room==null)continue;
        Song s=playing.get(room);if(s==null)continue;
        int dt=h.t-s.start,step=tempo[s.track]+(s.box?2:0);
        if(dt<0||dt%step!=0)continue;
        Player g=entry.getKey();int beat=dt/step%128,root=roots[beat/8],key=melody(s.track,beat);
        if(key>=0)note(g,s.box?Sound.BLOCK_NOTE_BLOCK_CHIME:Sound.BLOCK_NOTE_BLOCK_GUITAR,key,s.box?.26f:.47f);
        if(beat%4==0)note(g,s.box?Sound.BLOCK_NOTE_BLOCK_HARP:Sound.BLOCK_NOTE_BLOCK_BASS,root,.35f);
        if(beat%4==2)note(g,Sound.BLOCK_NOTE_BLOCK_HARP,root+7,.25f);
        if(!s.box){
            if(beat%4==0)note(g,Sound.BLOCK_NOTE_BLOCK_BASEDRUM,6,.38f);
            if(beat%2==1)note(g,Sound.BLOCK_NOTE_BLOCK_HAT,12,.16f);
            if(beat%8==4)note(g,Sound.BLOCK_NOTE_BLOCK_SNARE,9,.22f);
        }
    }
 }
 void records(Player p,Player host,int id,boolean box){
    h.begin(p,box?"Music box • lullabies":"Record console • full band");
    for(int j=0;j<melodies.length;j++){
        int n=j;boolean unlocked=j==0||(h.stat(p,"songs")&(1<<j))!=0;
        h.button(p,j+10,unlocked?MUSIC_DISC_CAT:GRAY_DYE,unlocked?"§d"+songs[j]:"§7Discover this jukebox",()->{
            var r=h.users.get(p);
            if(unlocked&&host.getUniqueId().equals(r.home)&&r.decor.cells.containsKey(id)&&index(r.decor.cells.get(id).tile)==(box?77:76)){
                playing.put(r.home,new Song(id,n,h.t+1,box));h.life.fun(p);
                h.toast(p,"Looping • "+songs[n]+" • use the player to stop");
            }
        },unlocked?"§aLoop for everyone in the room":clues[j]);
    }
    h.button(p,22,RED_DYE,"§cStop room music",()->{if(host.getUniqueId().equals(h.users.get(p).home))playing.remove(host.getUniqueId());});
    h.open(p);
 }
 boolean use(Player p,Player host,Hop.Rig piece,Location l,int id){
    int i=index(piece.tile);
    if(i==84||i>=12&&i<28||i==0||i==6){
        Location seat=l.clone();
        if(i==84){
            double yaw=Math.toRadians(l.getYaw());
            double delta=(p.getLocation().getX()-l.getX())*Math.cos(yaw)+(p.getLocation().getZ()-l.getZ())*Math.sin(yaw);
            double shift=Math.max(-1,Math.min(1,Math.round(delta)))*.82;
            seat.add(shift*Math.cos(yaw),0,shift*Math.sin(yaw));
        }
        h.mountSeat(p,h.users.get(p),seat.add(0,.39+(i==84?.50:i>=20&&i<28?.47:.45),0));return true;
    }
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
    if(switchable(piece.tile)){
        if(!h.builder(p)){h.toast(p,"Only a builder can change this piece");return true;}
        remember(host,h.users.get(p),id);h.put(host,"off."+id,piece.stage==1?0:1);h.refreshFlat(h.users.get(p));return true;
    }
    if(i==76||i==77){records(p,host,id,i==77);return true;}
    if(i==88){h.book(p);return true;}
    if(i==87||rug(i))return true;
    if(i==35){h.studio(p,true);return true;}
    if(i>=28&&i<35){h.social(p);return true;}
    if(i==40){h.book(p);return true;}
    if(i==41){h.studio(p,true);return true;}
    if(i==42){h.map(p);return true;}
    if(i>=36&&i<=39||i==10){h.life.menu(p);return true;}
    if(i>=69&&i<=75){h.toast(p,Wilds.names[i-69]+" • "+Adventure.titles[i-69]);h.playTune(p,(i-69)%6);return true;}
    if(i==79){h.toast(p,host.getName()+" • "+h.stat(host,"lumiWins")+" victories");return true;}
    if(i==78||i==83){h.life.menu(p);return true;}
    if(i==81){h.toast(p,"Skywatch • "+Wilds.names[h.event()]+" has the firefly");return true;}
    if(i==82){h.map(p);return true;}
    if(i==43){menu(p);return true;}
    return false;
 }
}
