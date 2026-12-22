package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.Player;

/** A strict, step-by-step first-time tour with Lumi. While it runs, wheel choices only explain themselves
 *  (nothing teleports you away), tree raids leave you alone, and each step waits for the right action:
 *  walk, use your power, learn every hotbar slot, open the travel wheel and learn its choices, say hi to
 *  Lumi, learn about Acorns and the shop, and finally what the island is for (new lands, chests, music
 *  boxes and games give you cosmetics). Starts on its own the first time; replay it from the travel wheel. */
final class Tutorial {
 final Hop h;
 Tutorial(Hop h){this.h=h;}
 static final int LAST=7;
 static final String[] TITLES={"","Walk around","Use your animal power","Your hotbar","The travel wheel","Say hi to Lumi","Acorns & the shop","What to do here"};
 static final String[] HELP={"",
    "§fUse §eW A S D§f to walk and §eSpace§f to jump • walk a little way",
    "§fHold slot §e1§f and §eright-click§f • aim where you want to go",
    "§fWatch each slot light up • Lumi explains what it does",
    "§fHold the §bcompass§f (slot §e3§f) and §eright-click§f to open the wheel",
    "§fHold §bLumi§f (slot §e4§f) and §eright-click§f",
    "§fAcorns are the island money • earn them, spend them on cosmetics",
    "§fExplore and play to unlock cosmetics for your animal"};
 static final String[] LUMI={"",
    "Hi! I'm Lumi, your buddy! Let's take a little walk together.",
    "Every animal has a special power: a big dash, hop or glide. Try yours!",
    "Let me show you what each slot on your hotbar does.",
    "The compass opens the travel wheel. It takes you anywhere on the island.",
    "You can talk to me anytime. I suggest fun things to do and give little gifts!",
    "Let's talk about Acorns!",
    "Last thing: what is there to do here?"};
 // step 3: every hotbar slot, shown one by one with that slot selected
 static final int[] SLOTS={0,1,2,3,8};
 static final String[][] SLOT_INFO={
    {"§a① Animal power","§fRight-click to dash, hop or glide • works in the air too"},
    {"§b② Fishing rod","§fCast into any water • fish go in your aquarium and give Acorns"},
    {"§b③ Travel compass","§fRight-click to open the travel wheel • go anywhere"},
    {"§b④ Lumi","§fYour buddy • ideas, quests, treats and gifts"},
    {"§a⑨ Island map","§fShows where you are • the red pin is you"}};
 // step 4: what the main wheel choices mean, explained while you look at it
 static final String[][] WHEEL_INFO={
    {"§aGreat Tree","the lobby with Maple's shop and the daily bunny"},
    {"§dMy Room","your own loft to decorate with furniture"},
    {"§dArcade","team games: Pawball, Cookie Chaos, Freeze Tag, Starfall"},
    {"§aDiscoveries","the 7 hidden lands and how many you found"},
    {"§bFriends","invite friends, parties, visits and races"},
    {"§6Café & Fair","chill with drinks and music • carnival games"},
    {"§eWardrobe","try on and buy cosmetics with Acorns"}};
 static final String[][] ACORN_INFO={
    {"§6🌰 Acorns","§fThe island money • the §agreen number§f above your hotbar • you have §e%d"},
    {"§6Earn Acorns","§fWin games, find chests, catch fish, chill at the café, daily bunny"},
    {"§6Spend Acorns","§fMaple's shop at the Great Tree, or Wardrobe on the travel wheel"},
    {"§6Cosmetics","§fHats, glasses, wings, trails and more for your animal"}};
 static final String[][] GOAL_INFO={
    {"§a7 new lands","§fFind every hidden grove on the island"},
    {"§6Hidden chests","§fUp in treetops (jump to the branch!) and down in caves"},
    {"§dMusic boxes","§fTucked away all over • each one plays a song"},
    {"§eGames & levels","§fGames around the Great Tree give XP: levels unlock cosmetics"}};
 final Map<UUID,BossBar> bars=new HashMap<>();
 final Map<UUID,Location> walkFrom=new HashMap<>();
 final Map<UUID,Integer> stepAt=new HashMap<>(),wheelAt=new HashMap<>(),welcomeAt=new HashMap<>();
 int step(Player p){return h.stat(p,"tutorial");}
 /** True while the tour is running: wheel choices are locked and raids skip you. */
 boolean active(Player p){int n=step(p);return n>=1&&n<=LAST;}
 void start(Player p){
    h.put(p,"tutorial",1);h.put(p,"tutorialV",VERSION);welcomeAt.put(p.getUniqueId(),h.t);
    p.sendTitle("§e§lWelcome to PetCraft!","§fLumi will show you around • follow the yellow steps",5,60,10);
    p.playSound(p.getLocation(),Sound.UI_TOAST_IN,1,1);
 }
 static final int VERSION=2;
 void go(Player p,int n){
    h.put(p,"tutorial",n);stepAt.put(p.getUniqueId(),h.t-h.t%10);wheelAt.remove(p.getUniqueId());
    if(n==1)walkFrom.put(p.getUniqueId(),p.getLocation());
    BossBar bar=bars.computeIfAbsent(p.getUniqueId(),k->{BossBar b=Bukkit.createBossBar("",BarColor.YELLOW,BarStyle.SEGMENTED_6);b.addPlayer(p);return b;});
    bar.setTitle("§e§lTutorial "+n+"/"+LAST+" §7• §f"+TITLES[n]);bar.setProgress((n-1)/(double)LAST);
    p.sendTitle("§e§lStep "+n+"/"+LAST+" • "+TITLES[n],HELP[n],5,80,10);
    p.sendMessage("§8§m                                        ");
    p.sendMessage("§e§l  STEP "+n+" OF "+LAST+" §7• §f§l"+TITLES[n]);
    p.sendMessage("§b  Lumi » §f"+LUMI[n]);
    p.sendMessage("§e  ▶ §f"+HELP[n]);
    p.sendMessage("§8§m                                        ");
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1.3f);
    if(n==2)p.getInventory().setHeldItemSlot(0);
    if(n==4)p.getInventory().setHeldItemSlot(2);
    if(n==5)p.getInventory().setHeldItemSlot(Life.HOTBAR);
    h.life.react(p,"§b♪");
 }
 void done(Player p){
    boolean first=h.stat(p,"tutorialPaid")==0;
    h.put(p,"tutorial",99);h.put(p,"tutorialPaid",1);if(first)h.earn(p,25);h.saveConfig();
    BossBar b=bars.remove(p.getUniqueId());if(b!=null)b.removeAll();
    p.sendTitle("§a§lYou're ready!",first?"§fHave fun exploring • +25 Acorns":"§fHave fun exploring!",5,80,10);
    p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,1,1.2f);
    p.spawnParticle(Particle.TOTEM_OF_UNDYING,p.getLocation().add(0,1,0),40,.5,.6,.5,.2);
    p.sendMessage("§bLumi » §fThat's everything! Everything is unlocked now. You can replay this tour any time from the compass wheel.");
 }
 /** Something happened that a step may be waiting for: "power", "wheel" or "lumi". */
 void event(Player p,String what){
    int n=step(p);
    if(n==2&&what.equals("power"))Bukkit.getScheduler().runTaskLater(h,()->{if(step(p)==2)go(p,3);},20);
    if(n==4&&what.equals("wheel")&&!wheelAt.containsKey(p.getUniqueId())){
        wheelAt.put(p.getUniqueId(),h.t-h.t%10);
        p.sendMessage("§bLumi » §fThis is the travel wheel! Look at a choice to see it. Here's what they do:");
        for(String[] w:WHEEL_INFO)p.sendMessage("  "+w[0]+" §7— §f"+w[1]);
        p.sendMessage("§7  (Choices unlock when the tour is done.)");
    }
    if(n==5&&what.equals("lumi"))Bukkit.getScheduler().runTaskLater(h,()->{if(step(p)==5){h.wheel.close(p);go(p,6);}},50);
 }
 /** A wheel choice was clicked during the tour: explain instead of doing it. */
 boolean blockClick(Player p,String label){
    if(!active(p))return false;
    h.toast(p,"§e"+label+" §7• §funlocks after the tour");
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,.6f,1.4f);
    return true;
 }
 void card(Player p,String title,String sub){p.sendTitle(title,sub,3,70,6);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.7f,1.6f);}
 void tick(){
    if(h.t%10!=0)return;
    for(Player p:h.users.keySet()){
        Hop.Run r=h.users.get(p);if(r==null)continue;
        int n=step(p);
        if(n==0&&h.chosen(p)&&(h.stat(p,"xp")>40||h.stat(p,"acorns")>60)){h.put(p,"tutorial",99);h.put(p,"tutorialPaid",1);continue;}   // not new (still sees the new tour once below)
        if(n==0&&h.chosen(p)&&!r.mirror&&r.match==null&&!r.flat){start(p);continue;}
        if(n>=99&&h.stat(p,"tutorialV")<VERSION&&h.chosen(p)&&!r.mirror&&r.match==null&&!r.flat&&r.wheel==null){start(p);continue;}
        if(n<1||n>LAST)continue;
        BossBar b=bars.get(p.getUniqueId());if(b==null){if(h.t-welcomeAt.getOrDefault(p.getUniqueId(),-999)<70)continue;go(p,n);continue;}
        int since=h.t-stepAt.getOrDefault(p.getUniqueId(),h.t);
        if(n<=2||n==4&&!wheelAt.containsKey(p.getUniqueId())||n==5){
            if(r.wheel==null)p.sendActionBar(net.kyori.adventure.text.Component.text("§e§l▶ DO THIS: §r"+HELP[n]));
            if(since>0&&since%160==0&&r.wheel==null)p.sendTitle("§e"+TITLES[n],HELP[n],0,50,8);
        }
        if(n==1){Location from=walkFrom.get(p.getUniqueId());
            if(from==null||from.getWorld()!=p.getWorld()){walkFrom.put(p.getUniqueId(),p.getLocation());continue;}
            double d=from.distance(p.getLocation());b.setProgress(Math.min(1.0/LAST,d/10/LAST));
            if(d>10)go(p,2);}
        if(n==3){int k=(since-60)/80;
            if(since>=60&&(since-60)%80==0&&k<SLOTS.length){p.getInventory().setHeldItemSlot(SLOTS[k]);card(p,SLOT_INFO[k][0],SLOT_INFO[k][1]);p.sendMessage("  "+SLOT_INFO[k][0]+" §7— "+SLOT_INFO[k][1]);}
            if(k>=SLOTS.length)go(p,4);}
        if(n==4){Integer at=wheelAt.get(p.getUniqueId());
            if(at!=null){int w=(h.t-at-20)/50;
                if(h.t-at>=20&&(h.t-at-20)%50==0&&w<WHEEL_INFO.length)p.sendActionBar(net.kyori.adventure.text.Component.text(WHEEL_INFO[w][0]+" §7— §f"+WHEEL_INFO[w][1]));
                if(w>=WHEEL_INFO.length){h.wheel.close(p);go(p,5);}}}
        if(n==6){int k=(since-60)/80;
            if(since>=60&&(since-60)%80==0&&k<ACORN_INFO.length){String sub=String.format(ACORN_INFO[k][1],h.stat(p,"acorns"));card(p,ACORN_INFO[k][0],sub);p.sendMessage("  "+ACORN_INFO[k][0]+" §7— "+sub);}
            if(k>=ACORN_INFO.length)go(p,7);}
        if(n==7){int k=(since-60)/80;
            if(since>=60&&(since-60)%80==0&&k<GOAL_INFO.length){card(p,GOAL_INFO[k][0],GOAL_INFO[k][1]);p.sendMessage("  "+GOAL_INFO[k][0]+" §7— "+GOAL_INFO[k][1]);}
            if(k>=GOAL_INFO.length)done(p);}
    }
    for(UUID id:new ArrayList<>(bars.keySet()))if(Bukkit.getPlayer(id)==null){bars.remove(id).removeAll();}
 }
}
