package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.Player;

/** A smooth, player-paced first-time tour with Lumi.
 *  It starts the moment you join: first it explains the animal picker, then (once you have an animal)
 *  walks you through moving, your power, every hotbar slot, the travel wheel (each choice lights up as it
 *  is explained), Lumi, Acorns and the shop, and what there is to do. Explanation cards wait for you:
 *  press F to continue. While the tour runs your hotbar stays on the slot being taught, wheel choices
 *  only explain themselves, and tree raids leave you alone. Replay it any time from the travel wheel. */
final class Tutorial {
 final Hop h;
 Tutorial(Hop h){this.h=h;}
 static final int VERSION=3,LAST=7;
 static final String[] TITLES={"","Walk around","Use your animal power","Your hotbar","The travel wheel","Say hi to Lumi","Acorns & the shop","What to do here"};
 static final String[] HELP={"",
    "§fUse §eW A S D§f to walk and §eSpace§f to jump • walk a little way",
    "§fRight-click with slot §e1§f • aim where you want to go",
    "§fLumi explains each slot • press §eF§f for the next one",
    "§fRight-click the §bcompass§f (slot §e3§f) to open the wheel",
    "§fRight-click §bLumi§f (slot §e4§f)",
    "§fPress §eF§f for the next card",
    "§fPress §eF§f for the next card"};
 static final String[] LUMI={"",
    "Hi! I'm Lumi, your buddy! Let's take a little walk together.",
    "Every animal has a special power: a big dash, hop or glide. Try yours!",
    "Let me show you what each slot on your hotbar does.",
    "The compass opens the travel wheel. It takes you anywhere on the island.",
    "You can talk to me anytime. I suggest fun things to do and give little gifts!",
    "Let's talk about Acorns, the island money!",
    "Last thing: what is there to do here?"};
 /** Step 3 cards: {slot, title, text}. The hotbar jumps to that slot while it is explained. */
 static final String[][] SLOT_INFO={
    {"0","§a① Animal power","§fRight-click to dash, hop or glide • works in the air too"},
    {"1","§b② Fishing rod","§fCast into any water • fish fill your aquarium and give Acorns"},
    {"2","§b③ Travel compass","§fOpens the travel wheel • go anywhere on the island"},
    {"3","§b④ Lumi","§fYour buddy • ideas, quests, treats and gifts"},
    {"8","§a⑨ Island map","§fShows where you are • the red pin is you"}};
 /** What each travel-wheel choice is for, matched by its label. */
 static final Map<String,String> WHEEL_INFO=new LinkedHashMap<>();
 static{
    WHEEL_INFO.put("Great Tree","The lobby: Maple's shop, games and the daily bunny");
    WHEEL_INFO.put("My Room","Your own loft to decorate with furniture");
    WHEEL_INFO.put("Arcade","Team games: Pawball, Cookie Chaos, Freeze Tag, Starfall");
    WHEEL_INFO.put("Discoveries","The 7 hidden lands and how many you found");
    WHEEL_INFO.put("Friends","Invite friends, parties, visits and races");
    WHEEL_INFO.put("Canopy Terrace","A balcony high above the village");
    WHEEL_INFO.put("Moonbean Café","Drinks, chill music and friends");
    WHEEL_INFO.put("Sunny Fair","Carnival games: bowling, glide jump, seesaws…");
    WHEEL_INFO.put("Wardrobe","Wear the cosmetics you own • buy new ones at Maple's shop");
 }
 static final String[][] ACORN_INFO={
    {"§6🌰 Acorns","§fThe island money • the §agreen number§f above your hotbar • you have §e%d"},
    {"§6Earn Acorns","§fWin games, find chests, catch fish, chill at the café, the daily bunny"},
    {"§6Spend Acorns","§fMaple's shop at the Great Tree, or Wardrobe on the travel wheel"},
    {"§6Cosmetics","§fHats, glasses, wings, trails and more for your animal"}};
 static final String[][] GOAL_INFO={
    {"§a7 new lands","§fFind every hidden grove on the island"},
    {"§6Hidden chests","§fUp in treetops (jump to the branch!) and down in caves"},
    {"§dMusic boxes","§fTucked away all over • each one plays a song"},
    {"§eGames & levels","§fPlaying games around the Great Tree gives XP • levels unlock cosmetics"}};
 static final int CARD_MAX=20*25;
 /** The first time you walk into your own room: a hands-on tour. Each step waits until you actually do it. */
 static final String[][] HOME_STEPS={ // title, what to do, slot to hold (-1 any), event that completes it
    {"§d§l🏠 Your room","§fRight-click with the §abrush§f to open the furniture wheel","0","decor_menu"},
    {"§a§lPick something","§fLook at a piece in the wheel and §aclick§f it","0","decor_pick"},
    {"§a§lTurn it","§eLeft-click§f to turn it","0","decor_turn"},
    {"§a§lPlace it","§eRight-click§f the floor to place it","0","decor_place"},
    {"§c§lRemove it","§fHold the §cshears§f and right-click a piece","1","decor_remove"},
    {"§d§lYour attic","§fWalk up the §dstairs§f along the left wall","-1","attic"},
    {"§6§l🔓 Unlock more","§fPlay and explore to level up • §a✦ NEW§f pieces appear in the wheel","-1","F"}};
 final Map<UUID,Integer> homeCard=new HashMap<>();
 boolean homeTour(Player p){return homeCard.containsKey(p.getUniqueId());}
 void startHome(Player p){
    if(h.stat(p,"homeTour")>=2||active(p)||homeCard.containsKey(p.getUniqueId()))return;
    h.put(p,"homeTour",2);
    Bukkit.getScheduler().runTaskLater(h,()->{if(!p.isOnline())return;homeCard.put(p.getUniqueId(),0);showHome(p);},40);
 }
 /** Something happened in the room the tour may be waiting for. */
 void roomEvent(Player p,String what){
    Integer k=homeCard.get(p.getUniqueId());if(k==null||k>=HOME_STEPS.length||!HOME_STEPS[k][3].equals(what))return;
    p.sendTitle("§a§l✔ Nice!","",2,18,4);p.playSound(p.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,.8f,1.5f);
    homeCard.put(p.getUniqueId(),k+1);
    Bukkit.getScheduler().runTaskLater(h,()->{if(homeCard.containsKey(p.getUniqueId()))showHome(p);},22);
 }
 void showHome(Player p){
    UUID id=p.getUniqueId();int k=homeCard.getOrDefault(id,0);
    if(k>=HOME_STEPS.length){homeCard.remove(id);p.sendTitle("§a§lHave fun decorating!","§fyour room, your rules",4,50,10);p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.8f,1.3f);return;}
    cardAt.put(id,h.t);
    int slot=Integer.parseInt(HOME_STEPS[k][2]);if(slot>=0)p.getInventory().setHeldItemSlot(slot);
    p.sendTitle(HOME_STEPS[k][0],HOME_STEPS[k][1],4,70,10);
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.8f,1.2f+k*.08f);
 }
 final Map<UUID,BossBar> bars=new HashMap<>();
 final Map<UUID,Location> walkFrom=new HashMap<>();
 final Map<UUID,Integer> card=new HashMap<>(),cardAt=new HashMap<>(),welcomeAt=new HashMap<>(),wheelAt=new HashMap<>();
 final Set<UUID> pickerShown=new HashSet<>(),waiting=new HashSet<>();

 int step(Player p){return h.stat(p,"tutorial");}
 /** True while the tour is running: the hotbar is locked, wheel choices are locked and raids skip you. */
 boolean active(Player p){int n=step(p);return n>=1&&n<=LAST;}
 /** The hotbar slot the tour is teaching right now, or -1 when you may move freely. */
 int lockedSlot(Player p){
    int n=step(p);if(n<1||n>LAST)return -1;
    if(n==3){int k=card.getOrDefault(p.getUniqueId(),0);return Integer.parseInt(SLOT_INFO[Math.min(k,SLOT_INFO.length-1)][0]);}
    return n==4?2:n==5?Life.HOTBAR:0;
 }
 /** The wheel stays open (and F moves on instead of going back) while its choices are being explained. */
 boolean holdWheel(Player p){return step(p)==4&&wheelAt.containsKey(p.getUniqueId());}

 // ------------------------------------------------------------------ before you have an animal
 /** First thing on joining: the animal picker. Explain it, once per visit, until an animal is chosen. */
 void picker(Player p){
    if(h.chosen(p)||!pickerShown.add(p.getUniqueId()))return;
    p.sendTitle("§e§lWelcome to PetCraft!","§fFirst, choose the animal you want to be",5,90,10);
    p.sendMessage("§8§m                                        ");
    p.sendMessage("§e§l  WELCOME TO PETCRAFT!");
    p.sendMessage("§b  Lumi » §fHi! On this island you play as a little animal.");
    p.sendMessage("§e  ▶ §fLook at an animal and §eclick§f to pick it. Each one has its own power.");
    p.sendMessage("§7    You can dress it up with cosmetics later. After that I'll show you around!");
    p.sendMessage("§8§m                                        ");
    p.playSound(p.getLocation(),Sound.UI_TOAST_IN,1,1);
 }

 // ------------------------------------------------------------------ the tour
 void start(Player p){
    h.put(p,"tutorial",1);h.put(p,"tutorialV",VERSION);welcomeAt.put(p.getUniqueId(),h.t);
    BossBar b=bars.remove(p.getUniqueId());if(b!=null)b.removeAll();
    p.sendTitle("§e§lGreat choice!","§fNow Lumi will show you around",5,60,10);
    p.playSound(p.getLocation(),Sound.UI_TOAST_IN,1,1);
 }
 void go(Player p,int n){
    UUID id=p.getUniqueId();
    h.put(p,"tutorial",n);card.put(id,0);cardAt.put(id,h.t);wheelAt.remove(id);waiting.remove(id);
    if(n==1)walkFrom.put(id,p.getLocation());
    BossBar bar=bars.computeIfAbsent(id,k->{BossBar b=Bukkit.createBossBar("",BarColor.YELLOW,BarStyle.SEGMENTED_6);b.addPlayer(p);return b;});
    bar.setTitle("§e§lTutorial "+n+"/"+LAST+" §7• §f"+TITLES[n]);bar.setProgress((n-1)/(double)LAST);
    p.sendMessage("§8§m                                        ");
    p.sendMessage("§e§l  STEP "+n+" OF "+LAST+" §7• §f§l"+TITLES[n]);
    p.sendMessage("§b  Lumi » §f"+LUMI[n]);
    p.sendMessage("§e  ▶ §f"+HELP[n]);
    p.sendMessage("§8§m                                        ");
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1.3f);
    int slot=lockedSlot(p);if(slot>=0)p.getInventory().setHeldItemSlot(slot);
    h.life.react(p,"§b♪");
    if(n==3||n==6||n==7)showCard(p);
    else p.sendTitle("§e§lStep "+n+" • "+TITLES[n],HELP[n],5,90,10);
 }
 /** Steps 3, 6 and 7 are a few cards each; each one waits until you press F. */
 String[][] cards(int n){return n==3?SLOT_INFO:n==6?ACORN_INFO:n==7?GOAL_INFO:new String[0][];}
 void showCard(Player p){
    int n=step(p),k=card.getOrDefault(p.getUniqueId(),0);String[][] c=cards(n);if(k>=c.length)return;
    String title=c[k][c[k].length-2],text=c[k][c[k].length-1];
    if(n==6)text=String.format(text,h.stat(p,"acorns"));
    if(n==3)p.getInventory().setHeldItemSlot(Integer.parseInt(c[k][0]));
    cardAt.put(p.getUniqueId(),h.t);
    p.sendTitle(title,text,4,CARD_MAX,10);
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.8f,1.2f+k*.12f);
 }
 /** F pressed: next card (or next wheel choice). */
 void next(Player p){
    int n=step(p);UUID id=p.getUniqueId();
    if(h.t-cardAt.getOrDefault(id,-99)<40)return;   // every card stays up at least 2 seconds
    if(homeCard.containsKey(id)){
        int k=homeCard.get(id);
        // a hands-on step only lets you skip once you've had a fair go at it (so nobody gets stuck)
        if(k<HOME_STEPS.length&&!HOME_STEPS[k][3].equals("F")&&h.t-cardAt.getOrDefault(id,h.t)>=600){homeCard.put(id,k+1);showHome(p);return;}
        roomEvent(p,"F");return;}
    if(n==3||n==6||n==7){
        int k=card.getOrDefault(id,0)+1;card.put(id,k);
        if(k>=cards(n).length){if(n==7)done(p);else go(p,n+1);}else showCard(p);
    }else if(n==4&&wheelAt.containsKey(id)){
        int k=card.getOrDefault(id,0)+1;card.put(id,k);cardAt.put(id,h.t);
        if(!wheelChoice(p)){h.wheel.close(p);go(p,5);}
    }
 }
 /** Light up the wheel choice being explained. Returns false once every choice has been shown. */
 boolean wheelChoice(Player p){
    Hop.Run r=h.users.get(p);if(r==null||r.wheel==null)return false;
    int k=card.getOrDefault(p.getUniqueId(),0);
    List<Integer> idx=new ArrayList<>();
    for(int i=0;i<r.wheel.options.size();i++)if(WHEEL_INFO.containsKey(r.wheel.options.get(i).label()))idx.add(i);
    if(k>=idx.size()){r.wheel.forced=-1;return false;}
    int i=idx.get(k);r.wheel.forced=i;
    String label=r.wheel.options.get(i).label();
    p.sendTitle("","§e§l"+label+" §7• §f"+WHEEL_INFO.get(label),2,CARD_MAX,6);
    p.sendMessage("  §e"+label+" §7— §f"+WHEEL_INFO.get(label));
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.8f,1.1f+k*.08f);
    return true;
 }
 void done(Player p){
    boolean first=h.stat(p,"tutorialPaid")==0;
    h.put(p,"tutorial",99);h.put(p,"tutorialPaid",1);h.put(p,"tutorialV",VERSION);if(first)h.earn(p,25);h.saveConfig();
    BossBar b=bars.remove(p.getUniqueId());if(b!=null)b.removeAll();
    p.sendTitle("§a§lYou're ready!",first?"§fHave fun exploring • +25 Acorns":"§fHave fun exploring!",5,80,10);
    p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,1,1.2f);
    p.spawnParticle(Particle.TOTEM_OF_UNDYING,p.getLocation().add(0,1,0),40,.5,.6,.5,.2);
    p.sendMessage("§bLumi » §fThat's everything! Everything is unlocked now. You can replay this tour any time from the compass wheel.");
 }
 /** Something happened that a step may be waiting for: "power", "wheel" or "lumi". */
 void event(Player p,String what){
    int n=step(p);UUID id=p.getUniqueId();
    if(n==2&&what.equals("power")&&waiting.add(id))Bukkit.getScheduler().runTaskLater(h,()->{if(step(p)==2){p.sendTitle("§a§lNice!","§fThat's your power",3,30,6);Bukkit.getScheduler().runTaskLater(h,()->{if(step(p)==2)go(p,3);},40);}},20);
    if(n==4&&what.equals("wheel")&&!wheelAt.containsKey(id)){
        wheelAt.put(id,h.t);card.put(id,0);
        p.sendMessage("§bLumi » §fThis is the travel wheel! Each choice lights up while I explain it. Press §eF§f for the next one.");
        Bukkit.getScheduler().runTaskLater(h,()->{if(step(p)==4)wheelChoice(p);cardAt.put(id,h.t);},10);
    }
    if(n==5&&what.equals("lumi")&&waiting.add(id))Bukkit.getScheduler().runTaskLater(h,()->{if(step(p)==5){h.wheel.close(p);go(p,6);}},70);
 }
 /** Right-clicks only do what the current step is teaching. */
 boolean allowUse(Player p,int slot){
    int n=step(p);if(n<1||n>LAST)return true;
    Hop.Run r=h.users.get(p);
    return n==2&&slot==0||n==4&&slot==2&&!wheelAt.containsKey(p.getUniqueId())||n==5&&slot==Life.HOTBAR&&(r==null||r.wheel==null);
 }
 /** A wheel choice was clicked during the tour: explain instead of doing it. */
 boolean blockClick(Player p,String label){
    if(!active(p))return false;
    h.toast(p,"§e"+label+" §7• §funlocks after the tour");
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,.6f,1.4f);
    return true;
 }
 void tick(){
    if(h.t%10!=0)return;
    for(Player p:h.users.keySet()){
        Hop.Run r=h.users.get(p);if(r==null)continue;
        UUID id=p.getUniqueId();
        if(homeCard.containsKey(id)){
            if(!r.flat){homeCard.remove(id);h.put(p,"homeTour",1);continue;}
            int k=Math.min(homeCard.get(id),HOME_STEPS.length-1);
            boolean stuck=!HOME_STEPS[k][3].equals("F")&&h.t-cardAt.getOrDefault(id,h.t)>=600;
            p.sendActionBar(net.kyori.adventure.text.Component.text("§e§l▶ §r"+HOME_STEPS[k][1]+(HOME_STEPS[k][3].equals("F")?" §7• §eF§7 to finish":stuck?" §7• stuck? §eF§7 to skip":"")+" §8("+(k+1)+"/"+HOME_STEPS.length+")"));
            if(HOME_STEPS[k][3].equals("attic")){   // sparkles show the way to the stairs
                Location st=new Location(h.w,Wilds.rx(r.side,-7,28)+.5,167.5,Wilds.rz(r.side,-7,28)+.5);
                p.spawnParticle(Particle.HAPPY_VILLAGER,st,6,.3,.4,.3,0);
            }
            continue;
        }
        if(!h.chosen(p)){picker(p);continue;}
        int n=step(p);
        if(n==0&&!r.mirror&&r.match==null&&!r.flat){start(p);continue;}
        if(n>=99&&h.stat(p,"tutorialV")<VERSION&&!r.mirror&&r.match==null&&!r.flat&&r.wheel==null){start(p);continue;}
        if(n<1||n>LAST)continue;
        BossBar b=bars.get(id);if(b==null){if(h.t-welcomeAt.getOrDefault(id,-999)<70)continue;go(p,n);continue;}
        int slot=lockedSlot(p);if(slot>=0&&p.getInventory().getHeldItemSlot()!=slot)p.getInventory().setHeldItemSlot(slot);
        boolean cardStep=n==3||n==6||n==7||n==4&&wheelAt.containsKey(id);
        String bar=cardStep?"§e§l▶ Press F to continue":"§e§l▶ DO THIS: §r"+HELP[n];
        if(!waiting.contains(id))p.sendActionBar(net.kyori.adventure.text.Component.text(bar));
        if(cardStep&&h.t-cardAt.getOrDefault(id,h.t)>=CARD_MAX){cardAt.put(id,h.t-20);next(p);}
        if(n==1){Location from=walkFrom.get(id);
            if(from==null||from.getWorld()!=p.getWorld()){walkFrom.put(id,p.getLocation());continue;}
            double d=from.distance(p.getLocation());b.setProgress(Math.min(1.0/LAST,d/10/LAST));
            if(d>10&&waiting.add(id)){p.sendTitle("§a§lGreat!","§fYou've got the hang of it",3,30,6);Bukkit.getScheduler().runTaskLater(h,()->{if(step(p)==1)go(p,2);},40);}}
    }
    for(UUID id:new ArrayList<>(bars.keySet()))if(Bukkit.getPlayer(id)==null){bars.remove(id).removeAll();pickerShown.remove(id);}
 }
}
