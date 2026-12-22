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
 static final String[] groups={"Living room","Tables & desks","Kitchen","Bedroom","Rugs","Wall gallery","Plants","Lighting","Music & collections","Keepsakes","Toys & plush","Little details"};
 static final int[][] catalog={
    {84,13,89,0,12,14,15,16,17,18,19,1,40,44},
    {87,88,4,28,29,30,31,32,33,34,35,42,43},
    {90,91,36,37,38,39,10},{20,6,21,22,23,24,25,26,27,41},
    {85,86,2,60,61,62,63,64,65,66,67,111,112,113,128,129,130,131},{92,93,94,119,120,121,122,123,124},{95,96,52,53,54,3,55,56,57,58,59,117},
    {5,8,44,45,46,47,48,49,50,51,118,125,126,127,136,137,138,139},{76,77,9,79,7,78,81,82},
    {68,69,70,71,72,73,74,75,83,11},
    {97,98,99,100,101,102,103,104,105,106,107,108,109,110},{114,115,116,132,133,134,135}};
 // Retain 0..3 as the original saved cardinal directions. 4..7 are diagonals.
 static int steps(int turn){return turn>=4?2*(turn-4)+1:2*Math.floorMod(turn,4);}
 static int encoded(int step){step=Math.floorMod(step,8);return (step&1)==0?step/2:4+step/2;}
 static int nextTurn(int turn){return encoded(steps(turn)+1);}
 static int worldTurn(int turn,int side){return encoded(steps(turn)+2*side);}
 static int degrees(int turn){return steps(turn)*45;}
  void tools(Player p,Hop.Run r){
    var bag=p.getInventory();
    if(h.builder(p)){
        if(r.edit>=0){
            bag.setItem(0,h.item(p,BRUSH,"§a"+furniture[r.edit],null,
                "§fRight-click: place it","§fLeft-click: turn 45°","§fSneak + right-click: pick another"));
            bag.setItem(1,h.item(p,SHEARS,"§cRemove",null,"§fRight-click: remove","§fSneak + right-click: undo","§fF: finish"));
            return;
        }
        bag.setItem(0,h.item(p,BRUSH,"§aDecorate",null,"§fRight-click empty space: choose a piece","§fRight-click a piece: move it","§fLeft-click a piece: remove it"));
        bag.setItem(1,h.item(p,SHEARS,"§cRemove",null,"§fRight-click: remove","§fSneak + right-click: undo"));
    }else if(r.edit>=0){r.edit=-1;r.quote=-1;r.sample.clear();}
    h.life.shortcut(p);
    bag.setItem(7,h.item(p,NAME_TAG,"§eFriends",null));
    bag.setItem(8,h.item(p,OAK_DOOR,"§6Leave home",null));
 }
 void done(Player p,Hop.Run r){
    r.edit=-1;r.quote=-1;r.sample.clear();h.bar(p);p.getInventory().setHeldItemSlot(2);
    h.toast(p,"Decoration finished");
 }
 void choose(Player p,int group,int slot){
    if(!h.builder(p))return;
    Hop.Run r=h.users.get(p);h.stand(r);r.collection=group;r.cursor=slot;
    r.edit=catalog[group][slot];r.rotation=0;r.quote=-1;r.sample.clear();
    h.bar(p);p.getInventory().setHeldItemSlot(0);
    hint(p,r);h.tutorial.roomEvent(p,"decor_pick");
 }
 void hint(Player p,Hop.Run r){
    int slot=p.getInventory().getHeldItemSlot();
    if(slot==1){h.toast(p,"Right-click: Remove  •  Sneak + right-click: Undo");return;}
    if(slot!=0){h.toast(p,"1 Decorate  •  2 Remove");return;}
    h.toast(p,painting(r.edit)?"Aim at a wall • Right-click to hang":"Right-click: place  •  Left-click: turn 45°");
 }
 boolean rotate(Player p,Hop.Run r){
    if(!r.flat||!h.builder(p)||r.edit<0||r.mirror||p.getInventory().getHeldItemSlot()!=0||h.t<r.delay)return false;
    if(painting(r.edit)){h.toast(p,"Wall pieces face the wall");r.delay=h.t+3;return true;}
    r.rotation=nextTurn(r.rotation);r.sample.clear();r.quote=-1;r.delay=h.t+3;
    h.toast(p,"Rotated "+degrees(r.rotation)+"°");h.tutorial.roomEvent(p,"decor_turn");return true;
 }
 boolean tool(Player p,Hop.Run r){
    int slot=p.getInventory().getHeldItemSlot();
    if(h.t<r.delay)return true;
    if(h.builder(p)){
        if(slot==0){
            if(r.edit>=0&&!p.isSneaking())return false;
            if(r.edit<0&&!p.isSneaking()&&h.pickUp(p))return true;
            menu(p);
        }else if(slot==1){
            r.sample.clear();r.quote=-1;
            if(p.isSneaking()){undo(p);r.delay=h.t+3;}else h.aimDecor(p,true);
            return true;
        }else if(r.edit>=0)return true;
        else if(slot==7)h.social(p);
        else if(slot==8)leave(p);
        else return false;
    }else if(r.edit>=0){done(p,r);return true;}
    else if(slot==7)h.social(p);
    else if(slot==8)leave(p);
    else return false;
    r.delay=h.t+3;return true;
 }
 /** The door asks first, so clicking furniture with the wrong slot never throws you out to the lobby. */
 void leave(Player p){
    h.wheel.open(p,List.of(
        new Wheel.Option("Leave home","Back to the Great Tree",null,OAK_DOOR,()->h.lobby(p)),
        new Wheel.Option("Stay","Keep decorating",null,RED_BED,()->{})),"§6§lLeave your room?",false);
 }
 static final Material[] fish={ORANGE_CONCRETE,CYAN_CONCRETE,YELLOW_CONCRETE,LIGHT_BLUE_CONCRETE,BLUE_CONCRETE,RED_CONCRETE,MAGENTA_CONCRETE,WHITE_CONCRETE};
 static int index(Material m){return Arrays.asList(blocks).indexOf(m);}
 static boolean switchable(Material m){int n=index(m);return n>=119&&n<=121||n>=125&&n<=127||n==118||n==89||n==90||n==91||lamp(n);}
 static boolean plant(Material m){int n=index(m);return m==MOSS_BLOCK||n>=52&&n<60||n==117;}
 static boolean treePlant(int i){return i==57||i==59||i==117;}
 static boolean lamp(int i){return i==5||i==8||i>=44&&i<=51||i==118||i>=119&&i<=121||i>=125&&i<=127||i>=136&&i<=139;}
 static boolean colorLamp(int i){return lamp(i)&&i!=44&&i!=136&&i!=137;}
 static String lightState(int i,int stage){return stage==1?"off":colorLamp(i)&&stage>=2&&stage<=6?String.valueOf(stage):"on";}
 static int lightPower(int i,int stage){return !lamp(i)||stage==1?0:i==136||i==137||i==44||i==138?15:i>=125&&i<=127?12:14;}
 static int lightHue(int i,int stage){
    if(colorLamp(i)&&stage>=2&&stage<=6)return new int[]{0xffd18a,0x8aeaff,0xffa4ce,0xcbb1ff,0xa3f7a4}[stage-2];
    return switch(i){case 5->0xc6ff6a;case 8,121->0xb78cff;case 47,126,139->0xff9bb4;case 118,120,127,137->0x8aeaff;case 136,44->0xff9a4c;default->0xffd18a;};
 }
 static int lightWash(int i,int stage){
    if(colorLamp(i)&&stage>=2&&stage<=6)return stage-2;
    return switch(i){case 5->4;case 8,121->3;case 47,126,139->2;case 118,120,127,137->1;case 136,44->5;default->0;};
 }
 static double height(int i){
    if(i>=136)return new double[]{.49,.49,1.7,1.35}[i-136];
    if(treePlant(i))return 1.66;
    if(i==40)return 1.96;
    if(i>=128)return i<=131?.029:new double[]{.20,.49,.54,.62}[i-132];
    if(i>=119)return i>=125?.41:i>=122?1.95:.9;
    if(i>=111&&i<=113)return .029;
    if(i>=97)return new double[]{.66,.785,.704,.66,.65,.66,.58,.565,.71,.52,.729,.11,.571,.503,0,0,0,.218,.364,.372,.631,.575}[i-97];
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
    // The second layout is gone: if someone was on the empty spare room, bring their real room back.
    if(h.getConfig().contains(h.k(p)+"reserve.decor")&&!h.getConfig().contains(h.k(p)+"decor")){swap(p,"reserve");h.saveConfig();}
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
    h.refreshFlat(r);r.sample.clear();h.toast(p,"Edit undone");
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
 // All furniture and room finishes use the same gaze wheel as the wardrobe. 
 static final int WHEEL_PAGE=8;
 void menu(Player p){
    if(!h.builder(p)){h.toast(p,"Ask the host for build permission");return;}
    Hop.Run r=h.users.get(p);h.stand(r);r.edit=-1;r.quote=-1;r.sample.clear();h.bar(p);
    menuPage(p,0);h.tutorial.roomEvent(p,"decor_menu");
 }
 /** Eight categories on one wheel; each opens its pieces straight away (no extra layers). */
 static final String[] CATS={"Seating & tables","Bedroom & kitchen","Rugs & floor","Walls","Plants","Lights","Toys & music","Little details"};
 static final int[][] CAT_GROUPS={{0,1},{3,2},{-1,4},{-2,-3,5},{6},{7},{10,8},{9,11}};
 // ---- "new" pieces: anything you can place that you haven't looked at in the wheel yet
 Set<Integer> seen(Player p){
    String key=h.k(p)+"seenPieces";
    if(!h.getConfig().contains(key)){List<Integer> all=new ArrayList<>();for(int i=0;i<furniture.length;i++)if(h.freePiece(p,i))all.add(i);h.getConfig().set(key,all);}
    return new HashSet<>(h.getConfig().getIntegerList(key));
 }
 boolean fresh(Player p,int i,Set<Integer> seen){return h.freePiece(p,i)&&!seen.contains(i);}
 void markSeen(Player p,Collection<Integer> pieces){
    Set<Integer> s=seen(p);if(s.addAll(pieces))h.getConfig().set(h.k(p)+"seenPieces",new ArrayList<>(s));
 }
 /** Only pieces you can use show up: ready to place, or unlocked and buyable. During the room tour, only free ones. */
 boolean visible(Player p,int i){
    if(h.freePiece(p,i))return true;
    return !h.tutorial.homeTour(p)&&available(p,i)&&Plaza.level(h.stat(p,"xp"))>=required[i];
 }
 List<Integer> catPieces(int c){List<Integer> out=new ArrayList<>();for(int g:CAT_GROUPS[c])if(g>=0)for(int i:catalog[g])out.add(i);return out;}
 void menuPage(Player p,int page){
    if(!h.builder(p)){h.wheel.close(p);return;}
    if(page>=100){int c=(page-100)%10,pg=(page-100)/10;category(p,c,pg);return;}
    Set<Integer> seen=seen(p);
    List<Wheel.Option> o=new ArrayList<>();
    for(int k=0;k<CATS.length;k++){
        int cat=k;List<Integer> pieces=catPieces(k);int first=pieces.get(0);
        long fresh=pieces.stream().filter(i->fresh(p,i,seen)).count(),have=pieces.stream().filter(i->visible(p,i)).count();
        for(int i:pieces)if(visible(p,i)){first=i;break;}
        o.add(new Wheel.Option((fresh>0?"§a✦ ":"")+CATS[k],fresh>0?"§a"+fresh+" new!":have>0?have+" pieces":"§7level up to unlock","room_icon_"+first,blocks[first],()->category(p,cat,0),null,true,-1));
    }
    h.wheel.open(p,o,"§6§lDecorate §7• §6◆ "+h.stat(p,"acorns"),false);
 }
 void category(Player p,int cat,int page){
    if(!h.builder(p)){h.wheel.close(p);return;}
    Set<Integer> seen=seen(p);int back=100+cat;
    List<Wheel.Option> all=new ArrayList<>();
    for(int g:CAT_GROUPS[cat]){
        if(g==-1)all.add(new Wheel.Option("Floor colour","Change your floor • free",null,OAK_PLANKS,()->finishes(p,false,back),null,true,-1));
        if(g==-2)all.add(new Wheel.Option("Wall colour","Change your walls • free",null,SMOOTH_SANDSTONE,()->finishes(p,true,back),null,true,-1));
        if(g==-3)all.add(new Wheel.Option("Hanging garden","Walk-through indoor curtains",null,FLOWERING_AZALEA_LEAVES,()->drapes(p,back),null,true,-1));
    }
    List<Integer> shownPieces=new ArrayList<>();
    for(int g:CAT_GROUPS[cat]){if(g<0)continue;final int group=g;
        for(int j=0;j<catalog[g].length;j++){int i=catalog[g][j],slot=j;
            if(!visible(p,i))continue;
            boolean isNew=fresh(p,i,seen);
            String state=isNew?"§a✦ NEW • ready to place":h.freePiece(p,i)?"§aReady to place":!available(p,i)?"§d"+source(i):"§eLevel "+required[i]+" • "+(cost[i]==0?"Free":cost[i]+" Acorns");
            all.add(new Wheel.Option((isNew?"§a✦ ":"")+furniture[i],state+(painting(i)?" • Interior wall":rug(i)?" • Floor":small(i)?" • Floor or tabletop":""),"room_icon_"+i,blocks[i],()->choose(p,group,slot)));
        }}
    if(all.isEmpty())all.add(new Wheel.Option("§7Nothing yet","Level up and explore to unlock pieces here",null,GRAY_DYE,()->menuPage(p,0),null,true,-1));
    int pages=(all.size()+WHEEL_PAGE-1)/WHEEL_PAGE,shown=Math.floorMod(page,pages);
    List<Wheel.Option> o=new ArrayList<>(all.subList(shown*WHEEL_PAGE,Math.min(all.size(),(shown+1)*WHEEL_PAGE)));
    for(Wheel.Option op:o)for(int i=0;i<furniture.length;i++)if(("room_icon_"+i).equals(op.model()))shownPieces.add(i);
    if(pages>1)o.add(new Wheel.Option("More ▶","Page "+(shown+1)+" / "+pages,null,ARROW,()->category(p,cat,shown+1),null,true,-1));
    h.wheel.open(p,o,"§6§l"+CATS[cat]+" §7• §6◆ "+h.stat(p,"acorns"),true,()->menuPage(p,0));
    markSeen(p,shownPieces);
 }
 void browse(Player p,int group,int page,int rootPage){
    for(int c=0;c<CAT_GROUPS.length;c++)for(int g:CAT_GROUPS[c])if(g==group){category(p,c,0);return;}
    menuPage(p,rootPage);
 }
 // New finishes are only ever appended so saved choices keep their meaning.
 static final Material[] floors={OAK_PLANKS,CHERRY_PLANKS,DARK_OAK_PLANKS,BIRCH_PLANKS,DARK_PRISMARINE,SPRUCE_PLANKS,BAMBOO_MOSAIC,POLISHED_ANDESITE,QUARTZ_BRICKS,
    ACACIA_PLANKS,MANGROVE_PLANKS,PALE_OAK_PLANKS,JUNGLE_PLANKS,CRIMSON_PLANKS,WARPED_PLANKS,MOSS_BLOCK,WHITE_WOOL,PINK_WOOL,LIGHT_BLUE_WOOL,YELLOW_WOOL,
    POLISHED_TUFF,SMOOTH_STONE,POLISHED_DEEPSLATE,CHISELED_QUARTZ_BLOCK,PACKED_MUD,MUD_BRICKS,TERRACOTTA,WHITE_CONCRETE};
 static final Material[] walls={SMOOTH_SANDSTONE,PINK_TERRACOTTA,LIGHT_BLUE_TERRACOTTA,CALCITE,WARPED_PLANKS,BOOKSHELF,WHITE_TERRACOTTA,MUD_BRICKS,PALE_OAK_PLANKS,
    CHERRY_PLANKS,BIRCH_PLANKS,OAK_PLANKS,SPRUCE_PLANKS,DARK_OAK_PLANKS,YELLOW_TERRACOTTA,LIME_TERRACOTTA,PURPLE_TERRACOTTA,MAGENTA_TERRACOTTA,
    ORANGE_TERRACOTTA,CYAN_TERRACOTTA,BRICKS,STONE_BRICKS,TUFF_BRICKS,DEEPSLATE_TILES,PRISMARINE_BRICKS,MOSS_BLOCK,WHITE_CONCRETE,PINK_CONCRETE,
    LIGHT_BLUE_CONCRETE,QUARTZ_BRICKS};
 void finishes(Player p,boolean wall,int rootPage){finishes(p,wall,rootPage,0);}
 void finishes(Player p,boolean wall,int rootPage,int page){
    if(!h.builder(p)){h.wheel.close(p);return;}
    boolean attic=p.getLocation().getY()>=172.6;
    String key=(attic?"attic":"")+(wall?"wall":"floor");Material[] choices=wall?walls:floors;
    List<Wheel.Option> o=new ArrayList<>();
    int pages=(choices.length+WHEEL_PAGE-1)/WHEEL_PAGE,shown=Math.floorMod(page,pages);
    for(int i=shown*WHEEL_PAGE;i<Math.min(choices.length,(shown+1)*WHEEL_PAGE);i++){
        int n=i;Material m=choices[i];
        String name=m.name().toLowerCase(Locale.ROOT).replace('_',' ');
        o.add(new Wheel.Option(Character.toUpperCase(name.charAt(0))+name.substring(1),"§aFree • apply to room",null,m,()->{
            if(!h.builder(p))return;
            Hop.Run r=h.users.get(p);Player host=Bukkit.getPlayer(r.home);if(host==null)return;
            h.put(host,"finish."+key,attic?n+1:n);
            for(Player g:h.users.keySet())if(r.home.equals(h.users.get(g).home))finish(g,false);
            h.toast(p,"Applied "+(attic?"attic ":"")+(wall?"wall":"floor")+" finish");
        }));
    }
    if(pages>1)o.add(new Wheel.Option("More ▶","Page "+(shown+1)+" / "+pages,null,ARROW,()->finishes(p,wall,rootPage,shown+1),null,true,-1));
    h.wheel.open(p,o,(attic?"§d§lAttic ":"§6§l")+(wall?"Walls":"Floor"),true,()->menuPage(p,rootPage));
 }
 void layouts(Player p,int rootPage){
    if(!h.builder(p)){h.wheel.close(p);return;}
    List<Wheel.Option> o=new ArrayList<>();
    if(h.getConfig().contains(h.k(p)+"before36")||h.stat(p,"oldRoom")==1)
        o.add(new Wheel.Option("Original layout","Swap with saved 3.5 layout",null,CHEST,()->switchRoom(p,"before36")));
    h.wheel.open(p,o,"§6§lSaved layouts",true,()->menuPage(p,rootPage));
 }
 static final int DRAPE_BEAM=34;
 static final int DRAPE_HEIGHT=71;
 static int drapeStyle(int saved){return saved>=0&&saved<=6?saved:0;}
 static double drapeDrop(int u){return Math.abs(u)<=1?2.35:Math.abs(u)<=3?3.25:4.25;}
 void drapes(Player p,int rootPage){
    if(!h.builder(p)){h.wheel.close(p);return;}
    String[] names={"Green firefly vines","Moonlit wisteria","Blossom curtain","Clear view","Stardust veil","Aurora garden","Candy bloom"};
    Material[] icons={FLOWERING_AZALEA_LEAVES,PURPLE_DYE,PINK_DYE,BARRIER,GLOW_BERRIES,CYAN_DYE,MAGENTA_DYE};
    List<Wheel.Option> options=new ArrayList<>();
    for(int i=0;i<names.length;i++){
        int look=i;options.add(new Wheel.Option(names[i],"§aFree • walk-through indoor curtains",i==3?null:"drape_preview_"+i,icons[i],()->{
            if(!h.builder(p))return;var r=h.users.get(p);Player host=Bukkit.getPlayer(r.home);if(host==null)return;
            h.put(host,"balconyDrape",look);
            for(Player g:h.users.keySet())if(r.home.equals(h.users.get(g).home))drape(g);
        }));
    }
    h.wheel.open(p,options,"§6§lHanging garden",true,()->menuPage(p,rootPage));
 }
 void drape(Player p){
    var r=h.users.get(p);if(r==null)return;r.drape.clear();if(!r.flat||!h.dressed.contains(p.getUniqueId()))return;
    Player host=Bukkit.getPlayer(r.home);if(host==null)return;int design=drapeStyle(h.stat(host,"balconyDrape"));
    if(design==3)return;r.drape.only=p;
    // Read the real roof of this saved suite, never the exterior balcony/glass.
    // Prefer one row inward from the wooden front beam, beneath the ceiling.
    int front=-1;
    for(int v=DRAPE_BEAM;v>=26;v--){
        int count=0;for(int u:new int[]{-5,-3,0,3,5})if(roofHeight(r.side,u,v)>=0)count++;
        if(count>=4){front=v;break;}
    }
    if(front<0)return;
    int row=front;
    if(front>26){
        int count=0;for(int u:new int[]{-5,-3,-1,1,3,5})if(roofHeight(r.side,u,front-1)>=0)count++;
        if(count==6)row=front-1;
    }
    for(int u:new int[]{-7,-5,-3,-1,1,3,5,7}){
        int y=roofHeight(r.side,u,row);
        if(y<0)continue; // A missing roof section must not generate floating curtains.
        Location anchor=h.at(Wilds.rx(r.side,u,row),y-.035,Wilds.rz(r.side,u,row));
        anchor.setYaw(r.side*90);double drop=drapeDrop(u);
        ItemDisplay d=r.drape.item(anchor,"balcony_drape",String.valueOf(design),1,0);
        var tr=d.getTransformation();tr.getScale().set(2.08f,(float)drop,1.25f);tr.getTranslation().set(0,(float)(-drop/2),0);d.setTransformation(tr);
        d.setBrightness(new Display.Brightness(10,13));d.setInterpolationDuration(5);
    }
 }
 static boolean roofTimber(Material m){
    String n=m.name();return n.endsWith("_LOG")||n.endsWith("_WOOD")||n.endsWith("_PLANKS")||n.endsWith("_STEM")||n.endsWith("_HYPHAE");
 }
 int roofHeight(int side,int u,int v){
    for(int y=DRAPE_HEIGHT-2;y<=DRAPE_HEIGHT+3;y++){
        Location l=h.at(Wilds.rx(side,u,v),y,Wilds.rz(side,u,v));
        if(roofTimber(l.getBlock().getType())&&l.clone().add(0,-1,0).getBlock().isEmpty())return y;
    }
    return -1;
 }
 void drapeMotion(Player p,Hop.Run r){
    if(r.drape.parts.isEmpty())return;
    int j=0;
    for(Display d:r.drape.parts){
        var tr=d.getTransformation();float a=(float)(.037*Math.sin(h.t*.055+j++*.86)),half=tr.getScale().y/2;
        // Rotate around the ceiling anchor: the visible bottom sways, top stays attached.
        tr.getLeftRotation().rotationZ(a);tr.getTranslation().set((float)(half*Math.sin(a)),(float)(-half*Math.cos(a)),0);
        d.setInterpolationDelay(0);d.setTransformation(tr);
    }
    if(h.t%20==0){
        Display d=r.drape.parts.get(Math.floorMod(h.t/20+p.getEntityId(),r.drape.parts.size()));
        Location l=d.getLocation().add(0,-2,0);
        if(p.getLocation().distanceSquared(l)<100)p.spawnParticle(Particle.END_ROD,l,2,.5,.65,.25,.012);
    }
 }
 void finish(Player p,boolean reset){
    Hop.Run r=h.users.get(p);Player host=Bukkit.getPlayer(r.home);if(host==null&&!reset)return;
    int floor=reset?0:h.stat(host,"finish.floor"),wall=reset?0:h.stat(host,"finish.wall");
    var wallData=walls[Math.min(wall,walls.length-1)].createBlockData();var floorData=floors[Math.min(floor,floors.length-1)].createBlockData();
    List<org.bukkit.block.BlockState> changes=new ArrayList<>();
    int aw=reset?0:h.stat(host,"finish.atticwall"),af=reset?0:h.stat(host,"finish.atticfloor");
    var atticWall=aw>0?walls[Math.min(aw-1,walls.length-1)].createBlockData():null;
    var atticFloor=(af>0?floors[Math.min(af-1,floors.length-1)]:OAK_PLANKS).createBlockData();
    for(int u=-8;u<=8;u++)for(int v=24;v<=34;v++){
        boolean edge=Math.abs(u)==8||v==24;
        for(int y=65;y<=85;y++){
            org.bukkit.block.Block b=h.w.getBlockAt(Wilds.rx(r.side,u,v),100+y,Wilds.rz(r.side,u,v));
            Material t=b.getType();var st=b.getState();
            if(y==65&&!edge&&t==OAK_PLANKS)st.setBlockData(floorData);
            else if(y>=67&&y<=70&&edge&&t==SMOOTH_SANDSTONE)st.setBlockData(wallData);
            else if(y==72&&!edge&&t==OAK_PLANKS)st.setBlockData(atticFloor);
            else if(y>=73&&v==24&&t==SMOOTH_SANDSTONE)st.setBlockData(atticWall==null?SMOOTH_SANDSTONE.createBlockData():atticWall);   // only the back wall; the roof keeps its own wood
            else continue;
            changes.add(st);
        }
    }
    p.sendBlockChanges(changes);
 }
 final Map<UUID,Integer> onPad=new HashMap<>(),liftCd=new HashMap<>();
 /** The fairy lift: stand on the glowing pad for a moment and you float up to the attic (or back down). */
 void lift(Player p,Hop.Run r){
    Location l=p.getLocation();int u=Wilds.rx(-r.side&3,l.getBlockX(),l.getBlockZ()),v=Wilds.rz(-r.side&3,l.getBlockX(),l.getBlockZ());
    boolean down=l.getY()>=172.6&&l.getY()<174&&u==-4&&v==31,up=l.getY()>=165.6&&l.getY()<167&&u==-6&&v==33;
    UUID id=p.getUniqueId();
    if(!(up||down)||h.t<liftCd.getOrDefault(id,0)){onPad.remove(id);return;}
    int since=onPad.merge(id,1,Integer::sum);
    h.w.spawnParticle(Particle.END_ROD,l.clone().add(0,.2+since*.15,0),3,.3,.1,.3,.01);
    if(since==1)h.toast(p,up?"§d✦ Fairy lift • going up to the attic…":"§d✦ Fairy lift • going down…");
    if(since<5)return;
    onPad.remove(id);liftCd.put(id,h.t+30);
    int tu=up?-4:-6,tv=up?32:32;double ty=up?173:166;
    Location to=new Location(h.w,Wilds.rx(r.side,tu,tv)+.5,ty,Wilds.rz(r.side,tu,tv)+.5,l.getYaw(),l.getPitch());
    p.teleport(to);p.playSound(to,Sound.BLOCK_AMETHYST_BLOCK_RESONATE,1,up?1.6f:1.1f);
    p.spawnParticle(Particle.TOTEM_OF_UNDYING,to.clone().add(0,.6,0),25,.4,.5,.4,.1);
 }
 final Set<UUID> upstairs=new HashSet<>();
 void atticTitle(Player p){
    boolean up=p.getLocation().getY()>=172.6&&p.getLocation().getY()<180;
    if(up)h.tutorial.roomEvent(p,"attic");
    if(up&&upstairs.add(p.getUniqueId())){p.sendTitle("§d§lThe Attic","§7a cosy hideaway under the roof",4,40,10);p.playSound(p.getLocation(),Sound.BLOCK_WOODEN_TRAPDOOR_OPEN,.8f,.8f);}
    else if(!up&&p.getLocation().getY()<171.5)upstairs.remove(p.getUniqueId());
 }
 static boolean painting(int i){return i>=92&&i<=94||i>=119&&i<=124;}
 static boolean rug(int i){return i>=128&&i<=131|| i>=111&&i<=113|| i==85||i==86||i==2||i>=60&&i<=67;}
 static boolean small(int i){return toy(i)||i>=114&&i<=135&&!painting(i)&&i!=117|| i==95||i==96||i==77||i==79||i==68||i>=55&&i<=59;}
 static boolean surface(int i){return i==4||i==87||i==88||i>=28&&i<=37||i==41||i==42;}
 // Furniture is built around its center. Use oriented rectangles for diagonal
 // placement, room edges, targeting and movement; retain the old cardinal sizes.
 static double halfWidth(int i){return i==136||i==137?.82:rug(i)?2.49:i==84||i==7||i>=87&&i<=89?1.49:.49;}
 static double halfDepth(int i){return i==136||i==137?.82:rug(i)&&i!=86&&i!=61&&i!=130?1.49:.49;}
 static double cos(int turn){return Math.cos(Math.toRadians(degrees(turn)));}
 static double sin(int turn){return Math.sin(Math.toRadians(degrees(turn)));}
 static double reach(int i,int turn,boolean x){
    double c=Math.abs(cos(turn)),s=Math.abs(sin(turn));
    return x?halfWidth(i)*c+halfDepth(i)*s:halfWidth(i)*s+halfDepth(i)*c;
 }
 static int span(int i,int turn,boolean x){return Math.max(0,(int)Math.ceil(reach(i,turn,x)-.5-1e-8));}
 static boolean contains(int i,int turn,double dx,double dz,double margin){
    double c=cos(turn),s=sin(turn);
    return Math.abs(dx*c+dz*s)<halfWidth(i)+margin&&Math.abs(-dx*s+dz*c)<halfDepth(i)+margin;
 }
 static boolean intersects(double ax,double az,int a,double bx,double bz,int b,double dx,double dz){
    double c=cos(a),s=sin(a),e=cos(b),f=sin(b);
    double dot=Math.abs(c*e+s*f),cross=Math.abs(c*f-s*e);
    return Math.abs(dx*c+dz*s)<ax+bx*dot+bz*cross-1e-8
        && Math.abs(-dx*s+dz*c)<az+bx*cross+bz*dot-1e-8
        && Math.abs(dx*e+dz*f)<bx+ax*dot+az*cross-1e-8
        && Math.abs(-dx*f+dz*e)<bz+ax*cross+az*dot-1e-8;
 }
 static boolean covers(int id,int i,int turn,int u,int v){
    return contains(i,turn,u-(id%20-8),v-id%1000/20,.001);
 }
 /** Upstairs pieces use ids offset by UP; level 1 is the attic room above the loft. */
 static final int UP=20000;
 static int level(int id){return id>=UP?1:0;}
 static int base(int id){return id>=UP?id-UP:id;}
 static int floorY(int level){return level==1?172:165;}
 static boolean valid(int i,int turn,int u,int v){return valid(i,turn,u,v,0);}
 static boolean valid(int i,int turn,int u,int v,int level){
    double x=reach(i,turn,true),z=reach(i,turn,false);
    if(Math.abs(u)+x>(level==1?(small(i)||rug(i)?6.5:5.5):7.5)||v-z<24.5||v+z>(level==1?33.5:39.5))return false;
    if(level==1&&intersects(halfWidth(i),halfDepth(i),turn,1.5,.5,0,-5-u,25-v))return false;   // keep the stairwell opening and landing clear
    // keep the stairs clear: the run along the left wall and the steps along the back wall
    if(level==0&&(intersects(halfWidth(i),halfDepth(i),turn,1.5,.5,0,-6-u,25-v)||intersects(halfWidth(i),halfDepth(i),turn,.5,1.5,0,-7-u,27-v)))return false;
    return level==1||rug(i)||!intersects(halfWidth(i),halfDepth(i),turn,.49,1.99,0,-u,26.5-v);
 }
 int covering(Hop.Run r,int u,int v,boolean carpet,int skip){return covering(r,u,v,carpet,skip,0);}
 int covering(Hop.Run r,int u,int v,boolean carpet,int skip,int lvl){
    for(var e:r.decor.cells.entrySet()){
        int id=e.getKey();if(base(id)>=4000||level(id)!=lvl||id==skip)continue;
        var a=e.getValue();int n=index(a.tile);
        if(a.legacyMat)n=-1;
        if(rug(n)==carpet&&covers(id,n,a.turn,u,v))return id;
    }
    return -1;
 }
 boolean overlap(Hop.Run r,int i,int turn,int u,int v,boolean carpet){return overlap(r,i,turn,u,v,carpet,0);}
 boolean overlap(Hop.Run r,int i,int turn,int u,int v,boolean carpet,int lvl){
    for(var e:r.decor.cells.entrySet()){
        int id=e.getKey();if(base(id)>=4000||level(id)!=lvl)continue;
        var piece=e.getValue();int n=piece.legacyMat?-1:index(piece.tile);
        if(rug(n)!=carpet)continue;
        if(intersects(halfWidth(i),halfDepth(i),turn,halfWidth(n),halfDepth(n),piece.turn,id%20-8-u,id%1000/20-v))return true;
    }
    return false;
 }
 int wallId(Hop.Run r,Block b){
    int u=Wilds.rx(-r.side&3,b.getX(),b.getZ()),v=Wilds.rz(-r.side&3,b.getX(),b.getZ());
    // the attic's back wall takes paintings and wall lamps too
    if(b.getY()>=173&&b.getY()<=175&&v==24&&Math.abs(u)<=5&&b.getY()-100<73+(8-Math.abs(u))/2)return (4+b.getY()-167)*1000+v*20+u+8;
    if(b.getY()<167||b.getY()>170)return -1;
    if(!(Math.abs(u)==8&&v>=25&&v<=33||v==24&&Math.abs(u)>1&&Math.abs(u)<=7))return -1;
    return (4+b.getY()-167)*1000+v*20+u+8;
 }
 static int[] footprint(int id,int i){
    if(i<122||i>124)return new int[]{id};
    int u=id%20-8,v=id%1000/20;
    if(id>=7000||(v==24?Math.abs(u)<3||Math.abs(u)>6:v<26||v>32))return new int[0];
    int gap=v==24?1:20;
    return new int[]{id-gap,id,id+gap,id+1000-gap,id+1000,id+1000+gap};
 }
 int wallCover(Hop.Run r,int id){
    if(id<4000)return -1;
    for(var e:r.decor.cells.entrySet())if(e.getKey()>=4000&&e.getKey()<UP)
        for(int cell:footprint(e.getKey(),index(e.getValue().tile)))if(id==cell)return e.getKey();
    return -1;
 }
 boolean space(Hop.Run r,int id,int i){
    int[] cells=footprint(id,i);
    for(int c:cells)if(wallCover(r,c)>=0)return false;
    return cells.length>0;
 }
 void frame(Hop.Rig a,Location l,Material m,int side,int u,int v){
    int turn=side+(v==24?0:u>0?1:3);
    l.setYaw(turn*90);l.add(l.getDirection().multiply(.51));
    h.furnish(a,l,m);
 }
 void preview(Player p,Hop.Run r,Block b,boolean wall,int u,double rise){preview(p,r,b,wall,u,rise,true);}
 /** The ghost of the piece you're placing: blue where it fits, red where it doesn't (it never just vanishes). */
 void preview(Player p,Hop.Run r,Block b,boolean wall,int u,double rise,boolean ok){
    Color glow=Color.fromRGB(ok?0x9fe8ff:0xff5a5a);
    Location l=b.getLocation().add(.5,wall?0:1+rise,.5);Hop.Rig ghost=r.sample;
    Material m=blocks[r.edit];l.setYaw(degrees(worldTurn(r.rotation,r.side)));
    int v=Wilds.rz(-r.side&3,b.getX(),b.getZ());
    if(wall){
        if(ghost.tile==m&&!ghost.parts.isEmpty()&&ghost.last!=null&&ghost.last.equals(l))return;
        ghost.clear();ghost.only=p;ghost.tile=m;ghost.last=l.clone();frame(ghost,l,m,r.side,u,v);
        for(Display d:ghost.parts){d.setGlowing(true);d.setGlowColorOverride(glow);}return;
    }
    if(ghost.tile!=m||ghost.turn!=r.rotation||ghost.parts.isEmpty()){
        ghost.clear();ghost.only=p;ghost.tile=m;ghost.turn=r.rotation;h.furnish(ghost,l,m);
    }
    for(Display d:ghost.parts){d.setGlowing(true);d.setGlowColorOverride(glow);}
    ghost.follow(l,false,h.t);
 }
 static boolean toy(int i){return i>=97&&i<=110;}
 static boolean couch(int i){return i==0||i==84;}
 void collectible(Hop.Rig a,Location l,int i){
    if(i<=103){
        // Plush family • paws, muzzle, glass eyes, species-specific silhouette.
        Material fur=new Material[]{BROWN_WOOL,WHITE_WOOL,ORANGE_WOOL,PINK_WOOL,LIGHT_BLUE_WOOL,GREEN_WOOL,YELLOW_WOOL}[i-97];
        a.add(l,fur,0,.034,0,.36,.3,.27);
        a.add(l,fur,0,.29,0,.43,.29,.34);
        for(int s:new int[]{-1,1}){
            a.add(l,fur,s*.20,.03,.105,.13,.13,.2);
            a.add(l,fur,s*.202,.155,.035,.102,.14,.14);
            a.add(l,BLACK_CONCRETE,s*.102,.437,.176,.047,.053,.018);
            a.add(l,WHITE_CONCRETE,s*.102,.467,.188,.016,.016,.008);
            if(i<101){
                double height=i==98?.225:i==99?.144:.098;
                a.add(l,fur,s*.143,.56,0,.106,height,.102);
                a.add(l,i==99?BLACK_WOOL:PINK_WOOL,s*.143,.58,.055,.053,height*.64,.014);
            }else if(i==102)a.add(l,LIME_WOOL,s*.13,.55,0,.12,.1,.14);
            else a.add(l,WHITE_WOOL,s*.26,.26,-.06,.18,.16,.074);
        }
        if(i==103)a.add(l,BROWN_WOOL,0,.18,0,.38,.07,.28);
        if(i==101)a.add(l,DIAMOND_BLOCK,0,.585,0,.12,.06,.12);
        a.add(l,i==100?PINK_TERRACOTTA:WHITE_WOOL,0,.334,.184,.177,.088,.064);
        a.add(l,BLACK_WOOL,0,.397,.222,.052,.031,.018);
        a.add(l,i%2==0?CYAN_WOOL:RED_WOOL,0,.254,0,.394,.054,.296);
        return;
    }
    switch(i){
        case 104 -> {
            a.add(l,RED_CONCRETE,0,.12,0,.67,.16,.31);
            a.add(l,BLUE_WOOL,-.16,.28,0,.27,.24,.3);a.add(l,GOLD_BLOCK,-.16,.52,0,.35,.045,.38);
            a.add(l,BLACK_CONCRETE,.20,.28,0,.084,.18,.084);
            for(int d:new int[]{-1,1})for(int s:new int[]{-1,1})a.add(l,BLACK_WOOL,s*.2,.01,d*.153,.156,.156,.052);
        }
        case 105 -> {
            a.add(l,DARK_OAK_PLANKS,0,0,0,.68,.135,.27);
            a.add(l,SPRUCE_LOG,0,.13,0,.035,.58,.035);
            for(int j=0;j<5;j++)a.add(l,j==3?RED_WOOL:WHITE_WOOL,.029*j,.55-j*.076,0,.08+.059*j,.078,.04);
            a.add(l,RED_WOOL,-.065,.64,0,.155,.08,.035);
        }
        case 106 -> {
            a.add(l,YELLOW_WOOL,0,.02,0,.49,.24,.34);a.add(l,YELLOW_WOOL,0,.25,.10,.31,.27,.29);
            a.add(l,ORANGE_CONCRETE,0,.307,.292,.21,.07,.154);
            for(int d:new int[]{-1,1}){a.add(l,BLACK_WOOL,.097*d,.412,.25,.04,.04,.018);a.add(l,GOLD_BLOCK,.245*d,.107,0,.051,.126,.21);}
        }
        case 107 -> {
            a.add(l,RED_WOOL,0,0,0,.34,.15,.34);a.add(l,QUARTZ_BLOCK,0,.15,0,.24,.38,.24);
            a.add(l,BLUE_CONCRETE,0,.303,.128,.128,.128,.021);
            a.add(l,RED_WOOL,0,.53,0,.16,.109,.16);a.add(l,GOLD_BLOCK,0,.639,0,.07,.09,.07);
        }
        case 108 -> {
            a.add(l,SPRUCE_PLANKS,0,0,0,.72,.05,.42);
            for(int j=0;j<6;j++)a.add(l,new Material[]{RED_WOOL,ORANGE_WOOL,YELLOW_WOOL,LIME_WOOL,CYAN_WOOL,PURPLE_WOOL}[j],(j-2.5)*.11,.05,0,.094,.06,.4-j*.038);
        }
        case 109 -> {
            a.add(l,BLUE_WOOL,0,0,0,.65,.07,.52);
            for(int j=-1;j<=1;j++){
                a.add(l,SMOOTH_SANDSTONE,j*.198,.07,0,.17,j==0?.41:.25,.21);
                a.add(l,RED_WOOL,j*.198,j==0?.48:.32,0,.206,.091,.245);
            }
            a.add(l,SPRUCE_PLANKS,0,.07,.115,.09,.154,.015);
        }
        case 110 -> {
            a.add(l,SPRUCE_PLANKS,0,0,0,.54,.073,.45);
            a.add(l,LIGHT_BLUE_STAINED_GLASS,0,.073,0,.47,.43,.388);
            for(int j=0;j<3;j++)a.add(l,j==0?WHITE_WOOL:SPRUCE_LEAVES,0,.075+j*.12,0,.39-.107*j,.118,.3-.08*j);
            a.add(l,GOLD_BLOCK,0,.435,0,.052,.059,.052);
        }
        case 114 -> {
            a.add(l,SMOOTH_QUARTZ,0,.005,0,.65,.039,.36);
            for(int d:new int[]{-1,1}){
                a.add(l,d<0?CYAN_TERRACOTTA:PINK_TERRACOTTA,d*.147,.046,0,.182,.16,.18);
                a.add(l,BROWN_WOOL,d*.147,.206,0,.146,.012,.145);
                a.add(l,QUARTZ_BLOCK,d*.245,.084,0,.056,.083,.043);
            }
        }
        case 115 -> {
            a.add(l,QUARTZ_BLOCK,0,0,0,.53,.055,.53);
            a.add(l,PINK_WOOL,0,.055,0,.42,.18,.42);a.add(l,WHITE_WOOL,0,.235,0,.45,.055,.45);
            for(int j=-1;j<=1;j++)a.add(l,RED_WOOL,j*.119,.29,j==0?.083:-.062,.087,.074,.087);
        }
        case 116 -> {
            for(int j=0;j<4;j++)a.add(l,new Material[]{CYAN_WOOL,RED_WOOL,GREEN_WOOL,BLUE_WOOL}[j],j%2*.04,j*.085,0,.44,.082,.29);
            a.add(l,WHITE_WOOL,0,.34,0,.34,.025,.19);a.add(l,RED_WOOL,-.092,.36,.066,.054,.012,.194);
        }
        case 117 -> {
            a.add(l,TERRACOTTA,0,0,0,.39,.148,.31);
            for(int j=-1;j<2;j++){
                a.add(l,SPRUCE_LOG,.059*j,.144,.035*j,.056,.25,.05);
                a.add(l,j==0?FLOWERING_AZALEA_LEAVES:CHERRY_LEAVES,j*.153,.338+(1-Math.abs(j))*.117,0,.254,.176,.247);
            }
        }
        case 118 -> {
            a.add(l,DARK_OAK_PLANKS,0,0,0,.48,.067,.36);
            for(int s:new int[]{-1,1}){
                a.add(l,GOLD_BLOCK,s*.184,.067,0,.024,.48,.025);
                a.add(l,BLACK_CONCRETE,s*.065,.29,0,.093,.044,.216);
            }
            a.add(l,GOLD_BLOCK,0,.542,0,.414,.033,.044);
            a.add(l,a.stage==1?GRAY_WOOL:PEARLESCENT_FROGLIGHT,0,.191,0,.201,.209,.201);
        }
    }
 }
 void playToy(Player p,Player host,int i,Location l){
    h.life.fun(p);
    for(Player g:h.users.keySet())if(host.getUniqueId().equals(h.users.get(g).home)){
        // Decorative toys remain interactive, but only the xylophone is a musical instrument.
        if(i==108)g.playSound(l,Sound.BLOCK_NOTE_BLOCK_XYLOPHONE,.48f,Nest.pitch(h.t%18));
        g.spawnParticle(i<=103?Particle.HEART:i==110?Particle.SNOWFLAKE:i==107?Particle.FIREWORK:i==105?Particle.SPLASH:Particle.HAPPY_VILLAGER,l.clone().add(0,.75,0),i<=103?2:9,.16,.12,.16,.022);
    }
 }
 /** Home spot (x, y, z), size, speed and lane width of each fish in the big tank. */
 static final double[][] SCHOOL={
    {-.5,1.0,.05,1.5,1.0,.9},{.4,.82,-.1,1.3,1.3,.8},{0,1.1,.12,1.2,.8,1.0},{-.9,.72,.15,1.1,1.5,.4},
    {.8,1.04,0,1.4,1.1,.5},{-.2,.9,-.15,1.0,1.7,.7},{.3,1.12,.18,.9,1.2,.9}};
 void bubbles(Player p,Hop.Run r){
    for(var a:r.decor.cells.values())if(a.swim>=0&&!a.parts.isEmpty()){
        Location l=a.parts.get(0).getLocation();
        p.spawnParticle(Particle.BUBBLE_POP,l.clone().add(0,1.25,0),2,.9,.08,.18,0);
    }
 }
 void swim(Hop.Run r){
    for(var a:r.decor.cells.values())if(a.swim>=0){
        for(int i=a.swim;i<a.parts.size();i++){
            int k=i-a.swim;if(k>=SCHOOL.length)break;double[] f=SCHOOL[k];
            double t=h.t*.028*f[4]+k*1.9+a.turn,amp=f[5];
            double x=f[0]+amp*Math.sin(t),z=f[2]+.12*Math.sin(t*.6+k);
            double y=f[1]+.07*Math.sin(t*2.3+k)+.03*Math.sin(h.t*.31+k);
            x=Math.max(-1.25,Math.min(1.25,x));z=Math.max(-.27,Math.min(.27,z));
            double vx=amp*Math.cos(t),vz=.072*Math.cos(t*.6+k);
            var d=a.parts.get(i);var tr=d.getTransformation();
            tr.getTranslation().set((float)x,(float)(.5*f[3]+y),(float)z);
            tr.getLeftRotation().rotationY((float)Math.atan2(vz,-vx)).rotateZ((float)(.25*Math.sin(t*2.3+k)*Math.signum(vx)));
            d.setInterpolationDelay(0);d.setInterpolationDuration(4);d.setTransformation(tr);
        }
    }
 }
 boolean model(Hop.Rig a,Location l,Material m){
    int i=index(m);
    if(i>=125){
        a.add(l,POLISHED_BLACKSTONE,0,0,0,.49,.04,.37);
        a.add(l,GOLD_BLOCK,0,.04,0,.46,.015,.34);
        for(int j=-1;j<=1;j++){
            if(i==125&&j!=0)continue;
            double x=j*.135,y=.26-.055*Math.abs(j)+.024*j,z=j==0?-.065:.05;
            a.add(l,i==125?BIRCH_PLANKS:i==126?RED_TERRACOTTA:LIGHT_BLUE_CONCRETE,x,.055,z,.113,y-.055,.113);
            a.add(l,BLACK_CONCRETE,x,y,z,.018,.052,.018);
            if(a.stage!=1)a.add(l,i==127?SEA_LANTERN:SHROOMLIGHT,x,y+.03,z,.052,.094,.052);
        }
        if(a.stage!=1)for(Display d:a.parts)d.setBrightness(new Display.Brightness(15,15));
        return true;
    }
    if(i>=36&&i<=39){
        boolean bake=i==39,cook=i>=38;
        Material wood=bake?CUT_COPPER:i==38?POLISHED_BLACKSTONE:i==37?STRIPPED_OAK_LOG:SPRUCE_PLANKS;
        a.add(l,DARK_OAK_PLANKS,0,0,0,.8,.09,.68);
        a.add(l,wood,0,.09,0,.94,.68,.82);
        a.add(l,SMOOTH_QUARTZ,0,.77,0,.97,.075,.87);
        if(!cook){
            for(int j:new int[]{-1,1}){
                a.add(l,i==37?BIRCH_PLANKS:STRIPPED_SPRUCE_LOG,j*.216,.134,.43,.403,.58,.045);
                a.add(l,GOLD_BLOCK,j*.064,.48,.47,.034,.14,.043);
            }
        }else{
            a.add(l,BLACK_CONCRETE,0,.16,.42,.76,.42,.036);
            a.add(l,bake?ORANGE_TERRACOTTA:GRAY_CONCRETE,0,.21,.45,.62,.30,.03);
            for(int j=-1;j<=1;j++){
                a.add(l,bake?HONEYCOMB_BLOCK:POLISHED_BLACKSTONE,j*.17,.23,.473,.135,bake?.12:.036,.026);
                a.add(l,GOLD_BLOCK,j*.26,.67,.44,.083,.08,.06);
            }
            a.add(l,IRON_BLOCK,0,.55,.48,.78,.045,.065);
            if(!bake)for(int x:new int[]{-1,1})for(int z:new int[]{-1,1}){
                a.add(l,BLACK_CONCRETE,x*.23,.845,z*.195,.31,.018,.29);
                a.add(l,GRAY_CONCRETE,x*.23,.863,z*.195,.19,.014,.17);
            }
        }
        return true;
    }
    if(i==81){
        for(int j=0;j<5;j++)for(int sign:new int[]{-1,1}){
            a.add(l,DARK_OAK_PLANKS,sign*(.32-j*.063),j*.096,.21-j*.042,.083,.12,.095);
            if(sign==1)a.add(l,SPRUCE_PLANKS,0,j*.096,-.32+j*.064,.087,.12,.11);
        }
        a.add(l,CUT_COPPER,0,.48,0,.22,.20,.2);
        for(int j=0;j<8;j++){
            double d=.116+j*.014;
            a.add(l,j%3==0||j==7?GOLD_BLOCK:DARK_PRISMARINE,0,.53+j*.035,.35-j*.10,d,d,.11);
        }
        a.add(l,LIGHT_BLUE_STAINED_GLASS,0,.798,-.42,.166,.166,.04);
        return true;
    }
    if(i==82){
        a.add(l,DARK_OAK_PLANKS,0,0,0,.82,.09,.37);
        a.add(l,CUT_COPPER,0,.09,0,.94,.87,.085);
        a.add(l,BLUE_TERRACOTTA,0,.135,.055,.86,.78,.034);
        double last=.48;
        for(int j=0;j<7;j++){
            double x=(j-3)*.113,y=.49+.19*Math.sin(j*1.5);
            if(j>0){
                a.add(l,BIRCH_PLANKS,x-.058,last,.09,.12,.014,.02);
                a.add(l,BIRCH_PLANKS,x,Math.min(last,y),.09,.014,Math.abs(last-y)+.01,.02);
            }
            a.add(l,j%2==0?SEA_LANTERN:GOLD_BLOCK,x,y-.026,.115,.058,.058,.025);last=y;
        }
        return true;
    }
    if(toy(i)||i>=114){collectible(a,l,i);return true;}
    if(rug(i)){
        double depth=a.legacyMat?.96:span(i,0,false)==1?2.94:.96;
        Material wool=switch(i){
            case 2->BLUE_WOOL;case 60->WHITE_WOOL;case 61->RED_WOOL;case 62->YELLOW_WOOL;
            case 63->GREEN_WOOL;case 64->CYAN_WOOL;case 65->PINK_WOOL;case 66->PURPLE_WOOL;
            case 67->BLACK_WOOL;case 85->ORANGE_WOOL;case 86->GRAY_WOOL;case 111->MAGENTA_WOOL;
            case 112->LIME_WOOL;default->LIGHT_BLUE_WOOL;};
        Material edge=switch(i){
            case 60,113,2->LIGHT_GRAY_WOOL;case 61,65,111->PINK_TERRACOTTA;
            case 63,112->GREEN_TERRACOTTA;case 67,66->BLUE_TERRACOTTA;case 64,86->CYAN_TERRACOTTA;default->BROWN_TERRACOTTA;};
        Material thread=switch(i){case 67,61,66,85->YELLOW_WOOL;case 60,65->PINK_WOOL;case 112,63->LIME_TERRACOTTA;default->WHITE_WOOL;};
        if(a.legacyMat){a.add(l,wool,0,.002,0,.99,.024,.99);a.add(l,thread,0,.026,0,.36,.003,.36);return true;}
        a.add(l,edge,0,.002,0,4.95,.011,depth);
        a.add(l,thread,0,.013,0,4.79,.004,depth-.13);
        a.add(l,wool,0,.017,0,4.67,.005,depth-.22);
        for(int d:new int[]{-1,1}){
            a.add(l,edge,2.14*d,.022,0,.062,.005,depth-.22);
            for(int j=-2;j<=2;j++)a.add(l,thread,d*2.396,.022,j*depth*.16,.12,.006,depth*.07);
        }
        for(int j=-3;j<=3;j++){
            double x=j*.55;
            if(i==64||i==2||i==113||i==112){
                double z=(Math.abs(j)%2-.5)*depth*.27;
                for(int side:new int[]{-1,1})a.add(l,thread,x+.14*side,.022,z+side*.05,.282,.006,.15);
            }else if(i==67||i==62||i==85||i==60){
                double width=(4-Math.abs(j))*.12;
                a.add(l,thread,x*.55,.022,0,.315,.006,width*3.6);
                if(Math.abs(j)<2)a.add(l,edge,x*.55,.028,0,.315,.001,width);
            }else{
                a.add(l,thread,x,.022,0,.38,.004,depth*.105);
                a.add(l,thread,x,.022,0,.135,.004,depth*.35);
                a.add(l,edge,x,.026,0,.11,.003,depth*.09);
            }
        }
        return true;
    }
    if(i==1||i==10){
        Material wood=i==1?SPRUCE_PLANKS:CHERRY_PLANKS;
        for(int d:new int[]{-1,1})a.add(l,wood,d*.435,0,0,.082,1.59,.58);
        for(int j=0;j<4;j++){
            double y=.04+j*.49;a.add(l,wood,0,y,0,.91,.078,.57);
            if(j==3)break;
            if(i==1)for(int k=0;k<5;k++)a.add(l,new Material[]{BLUE_TERRACOTTA,RED_TERRACOTTA,WHITE_WOOL,GREEN_TERRACOTTA,YELLOW_TERRACOTTA}[(k+j)%5],k*.148-.30,y+.078,0,.133,.28+.05*((j+k)%3),.43);
            else for(int d:new int[]{-1,1}){
                a.add(l,HONEY_BLOCK,d*.189,y+.08,0,.24,.22,.24);a.add(l,GOLD_BLOCK,d*.189,y+.30,0,.205,.052,.205);
            }
        }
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
        for(int s:new int[]{-1,1}){
            a.add(l,s<0?CYAN_STAINED_GLASS:LIGHT_BLUE_STAINED_GLASS,0,offset,s*.323,.94,.72,.016);
            a.add(l,LIGHT_BLUE_STAINED_GLASS,s*.46,offset,0,.018,.72,.638);
            a.add(l,GOLD_BLOCK,s*.212,offset*.51,.367,.114,.028,.034);
            for(int d:new int[]{-1,1})a.add(l,DARK_PRISMARINE,s*.46,offset,d*.325,.027,.73,.028);
        }
        a.add(l,SAND,0,offset,0,.9,.067,.61);
        a.add(l,DARK_PRISMARINE,0,offset+.72,0,1,.08,.72);
        a.add(l,SEA_LANTERN,0,offset+.68,0,.71,.04,.27);
        for(int j=-2;j<=2;j++){
            a.add(l,j%2==0?BRAIN_CORAL_BLOCK:TUBE_CORAL_BLOCK,.155*j,offset+.064,-.14,.151,.104+.024*j,.14);
            a.add(l,j%2==0?LIME_WOOL:GREEN_WOOL,j*.15,offset+.115,-.20,.043,.20+.065*j,.041);
        }
        for(int j=0;j<3;j++)a.add(l,WHITE_STAINED_GLASS,.332-j*.03,offset+.39+j*.088,.14,.037,.037,.037);
        a.swim=a.parts.size();
        a.add(l,fish[Math.max(0,a.stage)],0,offset+.33,.086,.26,.14,.10);
        a.add(l,ORANGE_WOOL,-.182,offset+.30,.086,.096,.203,.072);
        a.add(l,WHITE_WOOL,-.046,offset+.326,.086,.043,.15,.106);
        a.add(l,BLACK_WOOL,.084,offset+.413,.14,.03,.03,.03);
        a.add(l,YELLOW_WOOL,0,offset+.46,.086,.117,.046,.035);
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
            if(a.stage!=1)for(Display d:a.parts)d.setBrightness(new Display.Brightness(15,15));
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
            // Region keepsakes have distinct silhouettes rather than shared plinths.
            if(n==3){
                a.add(l,BIRCH_WOOD,0,0,0,.17,.48,.17);
                a.add(l,RED_MUSHROOM_BLOCK,0,.42,0,.62,.15,.57);
                a.add(l,RED_MUSHROOM_BLOCK,0,.57,0,.44,.19,.4);
                for(int d:both)a.add(l,WHITE_WOOL,.15*d,.51,.287,.089,.073,.016);
            }else if(n==4||n==5){
                a.add(l,DARK_PRISMARINE,0,0,0,.68,.12,.66);
                for(int j=-1;j<=1;j++){
                    double y=j==0?.55:j<0?.28:.36;
                    a.add(l,n==4?AMETHYST_BLOCK:BLUE_ICE,j*.165,.12,j*.086,.143,y,.156);
                    a.add(l,n==4?PEARLESCENT_FROGLIGHT:WHITE_STAINED_GLASS,j*.165,.12+y,j*.086,.09,.1,.094);
                }
            }else if(n==7){
                a.add(l,PRISMARINE_BRICKS,0,0,0,.77,.18,.76);
                a.add(l,LIGHT_BLUE_STAINED_GLASS,0,.18,0,.71,.035,.68);
                for(int d:both)for(int f:both)a.add(l,PINK_WOOL,d*.121,.22,f*.121,.196,.11,.197);
                a.add(l,SEA_LANTERN,0,.27,0,.144,.18,.144);
                a.add(l,LIGHT_BLUE_STAINED_GLASS,0,.45,0,.04,.32,.04);
            }else{
                Material clay=n==0?TERRACOTTA:n==1?GREEN_TERRACOTTA:n==2?HONEY_BLOCK:CUT_COPPER;
                a.add(l,clay,0,0,0,.32,.13,.32);
                a.add(l,clay,0,.12,0,.47,.32,.47);
                a.add(l,n==0?WHITE_WOOL:GOLD_BLOCK,0,.21,0,.48,.045,.48);
                a.add(l,clay,0,.43,0,.24,.18,.24);
                a.add(l,clay,0,.60,0,.32,.05,.32);
                for(int d:both)a.add(l,n==0?PINK_WOOL:n==1?AZALEA_LEAVES:n==2?YELLOW_WOOL:SHROOMLIGHT,d*.064,.645,0,.111,d==1?.132:.094,.121);
            }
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
 // Only large furniture is solid to a walking pet. Thin decorations, rugs,
 // plushies and stacked tabletop decor are never treated as blockers.
 static boolean solidPiece(int i){return i<0||i==0||i==1||i==4||i==6||i==7||i==9||i==10||i==11||
     i>=12&&i<=43||i==76||i==80||i==84||i>=87&&i<=91||i==136||i==137;}
 static boolean verticalContact(double feet,double base,double height){return feet<base+height-.065&&feet+.95>base+.04;}
 boolean enters(Hop.Run r,Location from,double x,double y,double z){
    for(var entry:r.decor.cells.entrySet()){
        if(base(entry.getKey())>=1000)continue;
        var a=entry.getValue();if(a.parts.isEmpty()||a.tile==null)continue;
        int i=a.legacyMat?-1:index(a.tile);if(!solidPiece(i)||rug(i))continue;
        Location c=a.parts.get(0).getLocation();double height=h.heightOf(a.tile);
        if(!verticalContact(y,c.getY(),height))continue;
        int turn=worldTurn(a.turn,r.side);
        // Let an animal that lands inside a visual prop leave freely; never trap it.
        if(contains(i,turn,from.getX()-c.getX(),from.getZ()-c.getZ(),.12))continue;
        if(contains(i,turn,x-c.getX(),z-c.getZ(),.12))return true;
    }
    return false;
 }
 Location slide(Hop.Run r,Location from,Location to){
    if(!enters(r,from,to.getX(),to.getY(),to.getZ()))return to;
    Location out=to.clone();double x=from.getX(),z=from.getZ();
    // Slide along the free axis; approach the surface without rewinding the jump.
    double ax=to.getX(),az=to.getZ();
    if(enters(r,from,ax,to.getY(),z)){
        double lo=0,hi=1;for(int k=0;k<7;k++){double mid=(lo+hi)/2;if(enters(r,from,x+(ax-x)*mid,to.getY(),z))hi=mid;else lo=mid;}
        ax=x+(ax-x)*lo;
    }
    if(enters(r,from,ax,to.getY(),az)){
        double lo=0,hi=1;for(int k=0;k<7;k++){double mid=(lo+hi)/2;if(enters(r,from,ax,to.getY(),z+(az-z)*mid))hi=mid;else lo=mid;}
        az=z+(az-z)*lo;
    }
    out.setX(ax);out.setZ(az);return out;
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
 static final int NORMAL=0,SLEEP=1,ROCK=2,PIANO=3,TEA=4;
 static boolean bedSeat(int i){return i==6||i>=20&&i<=27;}
 /** Beds are drawn a size up and desks a size down so they sit in proportion with sofas and chairs. */
 static double modelScale(int i){return bedSeat(i)?1.25:i==29||i==31||i==33||i==88?.82:1;}
 static double cushionHeight(int i){
    if(i==0||i==84)return .44;
    if(i==20)return .46*1.25;
    if(i==24)return .34*1.25;
    if(bedSeat(i))return .38*1.25;
    if(i==12||i==16)return .47;
    if(i==14)return .46;
    if(i==9)return .31;
    if(i==4)return .30;
    if(i==1)return .44;
    return .58;
 }
 static float rockAngle(int elapsed){return (float)(.15*Math.sin(elapsed*.105));}
 boolean occupied(Player p,UUID room,int id,int slot){
    for(var e:h.users.entrySet()){Hop.Run r=e.getValue();if(e.getKey()!=p&&r.seat!=null&&room.equals(r.home)&&r.seatSource==id&&r.furnitureSeat==slot)return true;}
    return false;
 }
 // Local coordinates are relative to the furniture model, which faces outward.
 Location localSeat(Location origin,double x,double z){
    double a=Math.toRadians(origin.getYaw());
    return origin.clone().add(x*Math.cos(a)-z*Math.sin(a),0,x*Math.sin(a)+z*Math.cos(a));
 }
 void sitFurniture(Player p,Player host,int i,int id,Location l){
    Hop.Run r=h.users.get(p);if(r==null)return;
    if(r.seat!=null){
        if(r.seatSource==id&&i==9)piano(p,host,l);
        else h.toast(p,"Sneak to stand up first");
        return;
    }
    int mode=bedSeat(i)?SLEEP:i==17?ROCK:i==9?PIANO:i==4?TEA:NORMAL;
    int slot=0;Location place=l.clone();
    if(i==84||i==4){
        double yaw=Math.toRadians(l.getYaw());
        double delta=(p.getLocation().getX()-l.getX())*Math.cos(yaw)+(p.getLocation().getZ()-l.getZ())*Math.sin(yaw);
        slot=i==4?(delta<0?-1:1):(int)Math.max(-1,Math.min(1,Math.round(delta/.82)));
        if(occupied(p,r.home,id,slot)&&i==4)slot=-slot;
        place=localSeat(l,slot*(i==4?.375:.82),0);
        if(i==4)place.setYaw(l.getYaw()+(slot<0?-90:90));
    }else if(i==9){
        place=localSeat(l,0,.36);place.setYaw(l.getYaw()+180);
    }else if(i==1)place=localSeat(l,0,.08);
    else if(i>=12&&i<=19)place=localSeat(l,0,.04);
    if(occupied(p,r.home,id,slot)){h.toast(p,"This seat is taken");return;}
    // The physical passenger is attached to a fixed marker; only visible models
    // rock or breathe, so dismounting and player movement do not fight teleports.
    h.mountSeat(p,r,place.add(0,.39+cushionHeight(i),0));
    if(r.seat==null)return;
    r.seatSource=id;r.furnitureSeat=slot;r.seatKind=mode;r.seatStart=h.t;
    if(mode==SLEEP)h.toast(p,"Sweet dreams • sneak to wake up");
    else if(mode==PIANO){h.toast(p,"Playing piano • sneak to finish");piano(p,host,l);}
    else if(mode==TEA)h.toast(p,"Tea time • sneak to stand up");
 }
 void seatedTick(Player p,Hop.Run r){
    if(r.seat==null||r.seatSource<0||r.home==null||r.seatPose==null)return;
    Hop.Rig cell=r.decor.cells.get(r.seatSource);
    if(cell==null||cell.parts.isEmpty()){h.stand(r);return;}
    int elapsed=h.t-r.seatStart;
    if(r.seatKind==PIANO&&elapsed>0&&elapsed%12==0){
        Player host=Bukkit.getPlayer(r.home);if(host==null)return;
        piano(p,host,cell.parts.get(0).getLocation());
        for(Player g:h.users.keySet())if(r.home.equals(h.users.get(g).home))
            g.spawnParticle(Particle.NOTE,cell.parts.get(0).getLocation().add(0,1.15,0),1,.2,.1,.2,0);
    }
    if(r.seatKind==SLEEP&&elapsed%35==0){
        for(Player g:h.users.keySet())if(r.home.equals(h.users.get(g).home)&&g.getLocation().distanceSquared(r.seatPose)<100)
            g.spawnParticle(Particle.END_ROD,r.seatPose.clone().add(0,.55,0),2,.15,.06,.15,.012);
    }
 }
 void roomMotion(Hop.Run viewer){
    if(viewer.home==null)return;
    for(var entry:viewer.decor.cells.entrySet()){
        Hop.Rig cell=entry.getValue();if(index(cell.tile)!=17||cell.parts.isEmpty())continue;
        Hop.Run rider=null;
        for(Hop.Run other:h.users.values())if(other.seat!=null&&other.seatKind==ROCK&&other.seatSource==entry.getKey()&&viewer.home.equals(other.home)){rider=other;break;}
        if(rider==null&&!cell.rocking)continue;
        float a=rider==null?0:rockAngle(h.t-rider.seatStart);
        Display d=cell.parts.get(0);var tr=d.getTransformation();
        tr.getLeftRotation().rotationX(a);tr.getTranslation().set(0,(float)(.5*Math.cos(a)),(float)(.5*Math.sin(a)));
        d.setInterpolationDuration(3);d.setInterpolationDelay(0);d.setTransformation(tr);
        cell.rocking=rider!=null;
    }
 }
 static final String[] TV_NAMES={"Seaside stories","Power off","Moon aquarium","Cosmic drift","Wondergrove dreams","Fireplace","Rainy afternoon"};
 static String tvState(int stage){return stage==1?"off":stage>=2&&stage<TV_NAMES.length?String.valueOf(stage):"on";}
 void television(Player p,Player host,int id){
    Hop.Run r=h.users.get(p);
    if(!h.builder(p)){h.toast(p,"Only a builder can change TV channels");return;}
    Material[] icons={OAK_BOAT,GRAY_DYE,TROPICAL_FISH,AMETHYST_SHARD,RED_MUSHROOM,CAMPFIRE,WATER_BUCKET};
    List<Wheel.Option> options=new ArrayList<>();
    int active=h.stat(host,"off."+id);
    for(int n=0;n<TV_NAMES.length;n++){
        int pick=n;options.add(new Wheel.Option(TV_NAMES[n],active==n?"§aPlaying":"Select channel",null,icons[n],()->{
            Hop.Run current=h.users.get(p);if(current==null||!h.builder(p)||!host.getUniqueId().equals(current.home))return;
            Hop.Rig cell=current.decor.cells.get(id);if(cell==null||index(cell.tile)!=89)return;
            remember(host,current,id);h.put(host,"off."+id,pick);h.refreshFlat(current);h.toast(p,pick==1?"TV off":"Watching "+TV_NAMES[pick]);
        }));
    }
    h.wheel.open(p,options,"§6§lTelevision",false);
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
 void lightMenu(Player p,Player host,int id,int kind){
    List<Wheel.Option> options=new ArrayList<>();
    String[] labels={"Original glow","Off","Warm amber","Ocean aqua","Blossom pink","Moon violet","Meadow green"};
    Material[] icons={GLOWSTONE,GRAY_DYE,ORANGE_DYE,CYAN_DYE,PINK_DYE,PURPLE_DYE,LIME_DYE};
    int current=h.stat(host,"off."+id);
    for(int n=0;n<(colorLamp(kind)?labels.length:2);n++){
        int choice=n;options.add(new Wheel.Option(n==0&&!colorLamp(kind)?"Light fire":labels[n],current==n?"§aActive":"Change illumination",null,icons[n],()->{
            Hop.Run r=h.users.get(p);if(r==null||!h.builder(p)||!host.getUniqueId().equals(r.home))return;
            Hop.Rig cell=r.decor.cells.get(id);if(cell==null||index(cell.tile)!=kind)return;
            remember(host,r,id);h.put(host,"off."+id,choice);h.refreshFlat(r);lighting();
            h.toast(p,choice==1?"Light off":labels[choice]);
        }));
    }
    h.wheel.open(p,options,"§6§l"+furniture[kind],false);
 }
 // Vanilla light levels are physically shared in overlapping loft shells;
 // colored particles and model brightness are rendered only to their own room's viewers.
 final Map<Block,org.bukkit.block.data.BlockData> lightOriginal=new HashMap<>();
 void clearLights(){
    for(var entry:lightOriginal.entrySet())if(entry.getKey().getType()==LIGHT)entry.getKey().setBlockData(entry.getValue(),false);
    lightOriginal.clear();h.getConfig().set("roomLightNodes",null);h.dirty=true;
 }
 String lightKey(Block b){return b.getX()+"_"+b.getY()+"_"+b.getZ();}
 void cleanStaleLights(){
    // Restore only light nodes created by this plugin, never someone else's decorations.
    var section=h.getConfig().getConfigurationSection("roomLightNodes");
    if(section==null)return;
    for(String key:section.getKeys(false))try{
        String[] xyz=key.split("_");int x=Integer.parseInt(xyz[0]),y=Integer.parseInt(xyz[1]),z=Integer.parseInt(xyz[2]);
        if(xyz.length!=3||y<166||y>178||Math.max(Math.abs(x),Math.abs(z))>40)continue;
        Block b=h.w.getBlockAt(x,y,z);var old=Bukkit.createBlockData(section.getString(key,"minecraft:air"));
        if(b.getType()==LIGHT&&old.getMaterial().isAir())b.setBlockData(old,false);
    }catch(RuntimeException ignored){}
    h.getConfig().set("roomLightNodes",null);h.dirty=true;
 }
 void lighting(){
    Map<Block,Integer> wanted=new HashMap<>();
    Set<UUID> rooms=new HashSet<>();
    for(var entry:h.users.entrySet()){
        Player p=entry.getKey();Hop.Run r=entry.getValue();
        if(!r.flat||r.home==null)continue;
        boolean first=rooms.add(r.home);List<Location> sources=new ArrayList<>();List<Integer> powers=new ArrayList<>();
        for(var cell:r.decor.cells.values()){
            if(cell.tile==null||cell.parts.isEmpty())continue;
            int i=index(cell.tile),power=lightPower(i,cell.stage);
            Location base=cell.parts.get(0).getLocation();
            if(power>0){
                Location glow=base.clone().add(0,i==136||i==137?.55:i==138||i==139?1.25:Math.max(.42,height(i)*.65),0);
                sources.add(glow);powers.add(power);
                if(first){
                    Block b=glow.getBlock();
                    if(b.getType().isAir()||lightOriginal.containsKey(b))wanted.merge(b,power,Math::max);
                    else {Block adj=glow.clone().add(0,1,0).getBlock();if(adj.getType().isAir()||lightOriginal.containsKey(adj))wanted.merge(adj,power,Math::max);}
                }
                if(p.getLocation().distanceSquared(glow)<100){
                    Color hue=Color.fromRGB(lightHue(i,cell.stage));
                    if(i==136||i==137||i==44){
                        p.spawnParticle(i==137?Particle.SOUL_FIRE_FLAME:Particle.FLAME,glow,3,.17,.15,.17,.018);
                        p.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE,glow,1,.10,.12,.10,.005);
                        if(h.t%40==0)p.playSound(glow,Sound.BLOCK_CAMPFIRE_CRACKLE,.23f,1.05f);
                    }
                    if(h.t%20==0)p.spawnParticle(Particle.DUST,glow,5,.32,.28,.32,0,new Particle.DustOptions(hue,.73f));
                }
            }else if(plant(cell.tile)&&cell.stage==2&&h.t%20==0&&p.getLocation().distanceSquared(base)<100){
                p.spawnParticle(Particle.DUST,base.clone().add(0,treePlant(i)?1.15:.55,0),5,.34,.23,.34,0,new Particle.DustOptions(Color.fromRGB(0xffdc78),.8f));
                p.spawnParticle(Particle.END_ROD,base.clone().add(0,.75,0),2,.32,.23,.32,.008);
            }
        }
        if(h.t%20==0&&r.wheel==null&&r.edit<0&&p.getInventory().getHeldItemSlot()==2&&h.builder(p)){
            Hop.Rig aimed=r.decor.cells.get(h.aimedDecor(p));
            if(aimed!=null&&aimed.tile!=null&&plant(aimed.tile)&&aimed.stage==2)h.toast(p,"§aHarvest ready • right-click • +"+(treePlant(index(aimed.tile))?12:8)+" XP");
        }
        // Brighten nearby private furniture according to its own room's active fixtures.
        for(var cell:r.decor.cells.values()){
            if(cell.parts.isEmpty()||cell.tile==null)continue;
            int i=index(cell.tile);Location pos=cell.parts.get(0).getLocation();int level=0;
            for(int j=0;j<sources.size();j++)level=Math.max(level,powers.get(j)-(int)Math.ceil(pos.distance(sources.get(j))));
            if(lamp(i)&&cell.stage!=1)level=15;
            Display.Brightness brightness=level>=8?new Display.Brightness(level,10):null;
            for(Display d:cell.parts)if(!Objects.equals(d.getBrightness(),brightness))d.setBrightness(brightness);
        }
    }
    for(var it=lightOriginal.entrySet().iterator();it.hasNext();){
        var e=it.next();if(!wanted.containsKey(e.getKey())){
            if(e.getKey().getType()==LIGHT)e.getKey().setBlockData(e.getValue(),false);h.getConfig().set("roomLightNodes."+lightKey(e.getKey()),null);h.dirty=true;it.remove();
        }
    }
    for(var e:wanted.entrySet()){
        Block b=e.getKey();int level=e.getValue();
        if(lightOriginal.containsKey(b)&&b.getType()!=LIGHT&&!b.getType().isAir())continue;
        if(!lightOriginal.containsKey(b)){if(!b.getType().isAir())continue;lightOriginal.put(b,b.getBlockData());h.getConfig().set("roomLightNodes."+lightKey(b),b.getBlockData().getAsString());h.dirty=true;}
        if(b.getType()!=LIGHT||((org.bukkit.block.data.type.Light)b.getBlockData()).getLevel()!=level){
            var data=(org.bukkit.block.data.type.Light)LIGHT.createBlockData();data.setLevel(level);b.setBlockData(data,false);
        }
    }
 }
 boolean use(Player p,Player host,Hop.Rig piece,Location l,int id){
    int i=index(piece.tile);
    if(toy(i)||i>=114&&i<117){
        if(i==116)h.toast(p,"A collection of bedtime stories");else playToy(p,host,i,l);
        return true;
    }
    if(i==84||i>=12&&i<28||i==0||i==6||i==4||i==9||i==1){
        sitFurniture(p,host,i,id,l);return true;
    }
    if(i==89){television(p,host,id);return true;}
    if(i==7||i==80){
        // Feed the fish: flakes drift down and bubbles rise, without click sounds.
        Location top=l.clone().add(0,1.45,0);
        for(Player g:h.users.keySet())if(host.getUniqueId().equals(h.users.get(g).home)){
            g.spawnParticle(Particle.ITEM,top,14,.5,.02,.15,.01,new org.bukkit.inventory.ItemStack(COOKIE));
            g.spawnParticle(Particle.BUBBLE_POP,l.clone().add(0,1.0,0),20,.9,.25,.2,.02);
        }
        h.life.fun(p);h.toast(p,"Fed the fish ✦ they love you");return true;
    }
    if(lamp(i)){
        if(!h.builder(p)){h.toast(p,"Only a builder can change this light");return true;}
        lightMenu(p,host,id,i);return true;
    }
    if(switchable(piece.tile)){
        if(!h.builder(p)){h.toast(p,"Only a builder can change this piece");return true;}
        remember(host,h.users.get(p),id);h.put(host,"off."+id,piece.stage==1?0:1);h.refreshFlat(h.users.get(p));return true;
    }
    if(i==76||i==77){records(p,host,id,i==77);return true;}
    if(i==88){h.toast(p,"A writing desk for your adventures");return true;}
    if(i==87||rug(i))return true;
    if(i==35){h.studio(p,true);return true;}
    if(i>=28&&i<35)return true;
    if(i==40){h.toast(p,"A shelf full of adventures");return true;}
    if(i==41){h.studio(p,true);return true;}
    if(i==42){   // the map cabinet lends you the island chart to read; it never teleports
        var bag=p.getInventory();boolean has=bag.getItemInOffHand().getType()==FILLED_MAP;
        bag.setItemInOffHand(has?new org.bukkit.inventory.ItemStack(AIR):h.chart.item());
        h.toast(p,has?"Chart returned to the cabinet":"Island chart in your off hand • use the cabinet again to put it back");return true;
    }
    if(i==38||i==39){
        if(h.stat(p,"hungry")>=60){h.put(p,"hungry",0);h.toast(p,i==38?"Lumi enjoyed warm porridge":"Lumi enjoyed a fresh roll");}
        else h.toast(p,"Lumi is full");return true;
    }
    if(i==36||i==37||i==10)return true;
    if(i>=69&&i<=75){h.toast(p,Wilds.names[i-69]+" • "+Adventure.titles[i-69]);return true;}
    if(i==79){h.toast(p,host.getName()+" • "+h.stat(host,"lumiWins")+" victories");return true;}
    if(i==78||i==83){h.toast(p,i==78?"Memories of adventures":"The sanctuary watches over your room");return true;}
    if(i==81){
        p.getInventory().setItem(4,new org.bukkit.inventory.ItemStack(SPYGLASS));p.getInventory().setHeldItemSlot(4);
        h.toast(p,"Hold use to zoom • switch slots to put away");return true;
    }
    if(i==82){h.toast(p,"The stars wheel overhead • "+Integer.bitCount(h.stat(p,"found"))+"/7 groves discovered");p.spawnParticle(Particle.END_ROD,p.getLocation().add(0,2,0),30,1.5,.6,1.5,.01);return true;}
    if(i==43){menu(p);return true;}
    return false;
 }
}






