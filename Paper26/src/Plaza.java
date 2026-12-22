package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import static org.bukkit.Material.*;

final class Plaza implements Listener {
 final Hop h;
 final Map<Entity,Boolean> hosts=new HashMap<>();
 Plaza(Hop h){this.h=h;}
 static final List<String> seasons=List.of("blossom","harvest","frost");
 int season;
 void theme(int n){
    season=n;
    Material leaf=new Material[]{CHERRY_LEAVES,ORANGE_WOOL,PACKED_ICE}[n];
    Material trim=new Material[]{PINK_WOOL,YELLOW_WOOL,LIGHT_BLUE_WOOL}[n];
    Material lamp=new Material[]{PEARLESCENT_FROGLIGHT,OCHRE_FROGLIGHT,SEA_LANTERN}[n];
    for(int sign:new int[]{-1,1}){
        for(int u=-2;u<=2;u++)h.block(sign*10+u,9,19,u%2==0?trim:leaf);
        for(int j=-30;j<=30;j++)for(int z=25;z<=29;z++)
            if((j/3)%2!=0)h.block(-64+j,10,sign*z,z==25?trim:j<0?RED_WOOL:BLUE_WOOL);
    }
 }
 Entity dailyRabbit;
 Interaction daily;
 static int dayReward(int previous,int today){return previous==today?0:25;}
 void claim(Player p){
    Hop.Run r=h.users.get(p);
    if(!h.chosen(p)||r.match!=null||r.mirror||r.flat||p.getWorld()!=h.w||p.getLocation().distanceSquared(h.at(-6,0,4))>25)return;
    int day=h.adventure.day(),amount=dayReward(h.stat(p,"dailyTree"),day);
    if(amount==0){h.toast(p,"Already claimed • resets at midnight UTC");return;}
    h.put(p,"dailyTree",day);h.earn(p,amount);h.saveConfig();
    p.sendTitle("§6Daily harvest","§f+25 Acorns   §a+25 XP",3,44,6);
    p.spawnParticle(Particle.HAPPY_VILLAGER,h.at(-6,.9,4),30,.45,.4,.45,.04);
    p.playSound(p.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,.7f,.85f);
 }
 void start(){
    h.block(-6,0,4,AIR);
    var statue=h.actor(h.at(-6,.06,4),Rabbit.class,1.55);dailyRabbit=statue;statue.setRabbitType(Rabbit.Type.GOLD);statue.setRotation(-115,0);h.props.add(statue);
    daily=h.w.spawn(h.at(-6,.06,4),Interaction.class);daily.setInteractionHeight(1.25f);daily.setInteractionWidth(1.1f);daily.setPersistent(false);h.props.add(daily);
    h.sign(-6,1,4,"§6Daily • +25");
    theme(Math.max(0,seasons.indexOf(h.getConfig().getString("festival","blossom"))));
    Fox host=h.actor(h.at(6.5,1.12,-6),Fox.class,1.36);
    hosts.put(host,true);h.props.add(host);
    host.setCustomName("§6Maple • right-click");host.setCustomNameVisible(false);host.setRotation(0,0);
    h.sign(6,4,-6,"§d§lMaple’s Boutique\n§fRight-click Maple to shop");
 }
 void burst(Location l){
    int seed=h.t/9;
    Color[] colors={Color.AQUA,Color.FUCHSIA,Color.YELLOW,Color.LIME,Color.ORANGE,Color.WHITE};
    for(int j=0;j<110;j++){
        double a=j*Math.PI/55,r=seed%3==0?3:seed%3==1?2.5+1.1*Math.cos(5*a):1.1+2.8*Math.abs(Math.sin(3*a));
        Location q=l.clone().add(Math.cos(a)*r,Math.sin(a)*r,Math.sin(2*a)*.65);
        h.w.spawnParticle(Particle.DUST,q,2,.04,.04,.04,0,new Particle.DustOptions(colors[(seed+j/19)%6],2f));
    }
    h.w.spawnParticle(Particle.FIREWORK,l,65,.2,.2,.2,.18);
 }
 static int unlock(int n){if(n>80)return 2+n%5;return n>=60?new int[]{1,2,4,6}[n%4]:n<24?1:new int[]{2,5,10,18}[n%4];}
 static String rarity(int n){
    if(n>110)return "§fClassic";
    if(n>80)return new String[]{"§aUncommon","§bRare","§dEpic","§6Legendary"}[Math.min(3,Hop.prices[n]/60)];
    if(n==80)return "§6Briar • monster drop";
    if(n>=76)return "§bLumi • Sky garden";
    if(n>=60)return "§dAfterglow";
    if(n==59)return "§6Prism Vault";
    if(n==58)return "§5Library • 5% daily";
    if(n>=56)return "§bSanctuary";
    if(n==55)return "§dMelody collection";
    if(n>=48)return "§dEncore • two story days";
    if(n<24)return Hop.prices[n]==0?"§bDiscovery":"§fClassic";
    return new String[]{"§aUncommon","§bRare","§dEpic","§6Legendary"}[n%4];
 }
 static final String[] tabs={"Hats","Masks","Clothes","Wings","Pins","Trails"};
 void close(Hop.Run r){
    for(Entity e:r.studio)e.remove();
    r.studio.clear();r.controls.clear();r.caption=null;r.action=null;
 }
 TextDisplay labelAt(Player p,Hop.Run r,double x,double y,double z,String msg){
    var d=h.w.spawn(h.at(x,126+y,z),TextDisplay.class,a->{a.setVisibleByDefault(false);a.setPersistent(false);});
    d.setText(msg);d.setBillboard(Display.Billboard.CENTER);d.setLineWidth(260);
    d.setBackgroundColor(Color.fromARGB(222,28,22,48));d.setShadowed(true);
    var tr=d.getTransformation();tr.getScale().set(.56f);d.setTransformation(tr);
    r.studio.add(d);p.showEntity(h,d);return d;
 }
 /** A smaller tappable word with its own hit box height, for tidy lists. */
 void control(Player p,Hop.Run r,int i,double x,double y,String word,float scale,float hit){
    var text=labelAt(p,r,x,y,1.74,word);
    var tr=text.getTransformation();tr.getScale().set(scale);text.setTransformation(tr);
    Interaction tap=h.w.spawn(h.at(x,126+y-hit/2+.02,1.74),Interaction.class,a->{
        a.setVisibleByDefault(false);a.setPersistent(false);a.setResponsive(true);
        a.setInteractionWidth(.5f);a.setInteractionHeight(hit);
    });
    r.controls.put(tap,i);r.studio.add(tap);p.showEntity(h,tap);
 }
 void control(Player p,Hop.Run r,int i,double x,double y,String word){
    var text=labelAt(p,r,x,y,1.74,word);
    if(r.grid){var tr=text.getTransformation();tr.getScale().set(.34f);text.setTransformation(tr);}
    Interaction tap=h.w.spawn(h.at(x,126+y-.09,1.74),Interaction.class,a->{
        a.setVisibleByDefault(false);a.setPersistent(false);a.setResponsive(true);
        a.setInteractionWidth(.57f);a.setInteractionHeight(r.grid?.24f:.29f);
    });
    r.controls.put(tap,i);r.studio.add(tap);p.showEntity(h,tap);
 }
 boolean listed(Player p,Hop.Run r,int i){
    return !r.ownedOnly||r.dev>0||h.hasStyle(p,i);
 }
 void gallery(Player p,Hop.Run r){
    close(r);r.grid=true;r.tryOn=-1;h.pet(p,r);
    List<Integer> choices=new ArrayList<>();
    for(int i=0;i<Hop.styles.length;i++)if(Hop.category[i]==r.tab&&listed(p,r,i))choices.add(i);
    int pages=Math.max(1,(choices.size()+5)/6);
    r.shopPage=Math.clamp(r.shopPage,0,pages-1);
    labelAt(p,r,0,1.83,2.22,(r.ownedOnly?"§d§lMY OUTFIT":"§6§lSHOP")+"   §f"+tabs[r.tab]+"   §7"+(r.shopPage+1)+"/"+pages);
    for(int j=0;j<6;j++)control(p,r,10+j,1.65,1.63-j*.262,(j==r.tab?"§a▶ ":"§f")+tabs[j]);
    int slot=0;
    for(int k=r.shopPage*6;k<Math.min(choices.size(),r.shopPage*6+6);k++){
        final int n=choices.get(k),i=n;
        double x=.77-(slot%3)*.77,y=1.43-(slot/3)*.69;slot++;
        String model=h.model(r,i);
        var it=h.item(p,model==null?Hop.icons[i]:PAPER,Hop.styles[i],model);
        ItemDisplay icon=h.w.spawn(h.at(x,126+y,2.24),ItemDisplay.class,d->{
            d.setVisibleByDefault(false);d.setPersistent(false);d.setItemStack(it);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
            var tr=d.getTransformation();tr.getScale().set(.265f);d.setTransformation(tr);
            d.setBrightness(new Display.Brightness(15,15));
        });
        r.studio.add(icon);p.showEntity(h,icon);
        boolean mine=r.dev>0||h.hasStyle(p,n);
        boolean on=h.worn(p).testBit(n);
        String tag=r.ownedOnly?(on?"§aWearing":"§fTry on"):mine?"§aOwned":Hop.prices[n]==0?"§bQuest":(level(h.stat(p,"xp"))<unlock(n)?"§c":"§6")+Hop.prices[n]+" Acorns §fLv "+unlock(n);
        var cost=labelAt(p,r,x,y-.245,2.22,"§f"+Hop.styles[n]+"\n"+tag);
        cost.setLineWidth(115);var tr=cost.getTransformation();tr.getScale().set(.26f);cost.setTransformation(tr);
        Interaction tap=h.w.spawn(h.at(x,126+y-.265,2.18),Interaction.class,d->{
            d.setPersistent(false);d.setVisibleByDefault(false);d.setResponsive(true);
            d.setInteractionWidth(.64f);d.setInteractionHeight(.50f);
        });
        r.controls.put(tap,30+n);r.studio.add(tap);p.showEntity(h,tap);
    }
    if(slot==0)labelAt(p,r,0,1.24,2.2,"§fNo "+tabs[r.tab].toLowerCase(Locale.ROOT)+" yet • visit Maple");
    if(r.shopPage>0)control(p,r,16,-1.65,1.47,"§b◀ Prev");
    if(r.shopPage+1<pages)control(p,r,17,-1.65,1.12,"§bNext ▶");
    if(!r.personal)control(p,r,7,-1.65,.69,r.ownedOnly?"§6Shop":"§dMy Outfit");
    control(p,r,8,-1.65,.27,"§cExit");
 }
 void openStudio(Player p,Hop.Run r){
    control(p,r,9,1.12,1.31,"§f◀ Back");
    if(!r.personal)control(p,r,7,-1.12,1.31,r.ownedOnly?"§6Shop":"§dMy Outfit");
    r.caption=labelAt(p,r,0,1.60,2.08,"");r.caption.setLineWidth(135);
    var tr=r.caption.getTransformation();tr.getScale().set(.36f);r.caption.setTransformation(tr);
    control(p,r,6,1.14,.55,"§bTurn");
    control(p,r,8,-1.14,.1,"§cExit");
    if(r.confirmBuy)control(p,r,18,1.14,.1,"§cCancel");
    r.action=labelAt(p,r,-1.14,.61,1.74,"");
    Interaction tap=h.w.spawn(h.at(-1.14,126.48,1.74),Interaction.class,d->{
        d.setVisibleByDefault(false);d.setPersistent(false);d.setInteractionWidth(.85f);d.setInteractionHeight(.39f);
    });
    r.controls.put(tap,4);r.studio.add(tap);p.showEntity(h,tap);
    preview(p,r);
 }
 boolean click(Player p,Entity entity){
    Hop.Run r=h.users.get(p);
    if(r.mirror){
        Integer id=r.controls.get(entity);
        if(id!=null&&h.t>=r.delay){r.delay=h.t+5;h.style(p,id);}
        return true;
    }
    if(entity==daily||entity==dailyRabbit){claim(p);return true;}
    if(hosts.containsKey(entity)){h.shop(p);return true;}
    return false;
 }
 @EventHandler public void tap(PlayerInteractAtEntityEvent event){
    if(event.getHand()==org.bukkit.inventory.EquipmentSlot.HAND&&h.users.containsKey(event.getPlayer())&&
       event.getRightClicked() instanceof Interaction&&click(event.getPlayer(),event.getRightClicked()))event.setCancelled(true);
 }
 void preview(Player p,Hop.Run r){
    r.tryOn=r.selection;h.pet(p,r);label(p,r);
    p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.55f,1.25f);
 }
 void label(Player p,Hop.Run r){
    int n=r.selection;
    boolean owned=r.dev>0||h.hasStyle(p,n),on=h.worn(p).testBit(n);
    String status=r.ownedOnly?(on?"§aEquipped":"§fPreview"):owned?"§aOwned":Hop.prices[n]==0?(n==80?"§6Monster • 2%":n>=76&&n<80?"§6Sky gardens • "+h.stat(p,"lights")+"/"+(n-75):n==59?"§6Escape the Prism Vault":n==58?"§dReturn the lost volume":n>=56?"§dEnter the Root Sanctuary":n==55?"§bFind seven jukeboxes":n==4?"§aStarter":n==3?"§bExplore all regions":"§b"+Wilds.names[n>=48?n-48:n-13]):"§6"+Hop.prices[n]+" Acorns • Lv "+unlock(n);
    r.caption.setText("§f§l"+Hop.styles[n]+"\n"+rarity(n)+"\n"+status);
    r.action.setText(r.confirmBuy?"§a✓ Confirm":r.ownedOnly?(on?"§eRemove":"§aEquip"):owned?"§aEdit outfit":Hop.prices[n]==0?"§bQuest":level(h.stat(p,"xp"))<unlock(n)?"§cLocked":"§6Buy "+Hop.prices[n]);
 }
 static int level(int xp){return 1+xp/80;}
 void xp(Player p,int amount){
    int old=h.stat(p,"xp"),xp=old+amount;if(amount>0)h.put(p,"xp",xp);
    if(level(old)!=level(xp)){
        p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.85f,1.2f);
        p.sendMessage("§6Level "+level(xp)+" • Check the furniture collection at home.");
    }
    p.sendExperienceChange(0f,h.stat(p,"acorns"));   // the green number is your Acorns
 }
 void silence(Hop.Run r){
    if(r.bubble!=null)r.bubble.remove();r.bubble=null;r.readers=Set.of();
 }
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
 public void chat(AsyncPlayerChatEvent e){
    Player p=e.getPlayer();
    String raw=ChatColor.stripColor(e.getMessage()).replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").strip();
    if(raw.isEmpty())return;
    String text=raw.codePointCount(0,raw.length())>90?raw.substring(0,raw.offsetByCodePoints(0,89))+"…":raw;
    Set<UUID> readers=new HashSet<>();
    for(Player viewer:e.getRecipients())readers.add(viewer.getUniqueId());
    Bukkit.getScheduler().runTask(h,()->{
        Hop.Run r=h.users.get(p);if(r==null||r.mirror||!h.chosen(p))return;
        silence(r);r.readers=readers;r.expiry=h.t+100;
        var d=r.bubble=h.w.spawn(p.getLocation().add(0,1.28,0),TextDisplay.class,a->{a.setVisibleByDefault(false);a.setPersistent(false);});
        d.setText("§0 "+text+" \n§0▼");d.setBackgroundColor(Color.fromARGB(236,255,249,224));
        d.setBillboard(Display.Billboard.CENTER);d.setTeleportDuration(2);d.setLineWidth(155);
        var tr=d.getTransformation();tr.getScale().set(.8f);d.setTransformation(tr);
    });
 }
 static final int[][] songs={
    {0,4,7,4,2,0,-1,2,4,7,9,7,4,2,0,-1},
    {0,2,4,7,9,7,4,-1,2,4,7,4,2,0,-1,-1},
    {3,7,10,7,5,3,0,-1,3,5,7,5,3,0,-1,-1},
    {0,-1,7,10,7,-1,3,5,0,-1,3,7,5,3,0,-1},
    {7,9,7,4,-1,2,4,0,2,4,7,9,7,2,0,-1},
    {5,8,10,8,5,3,-1,0,3,5,8,5,3,-1,0,-1},
    {2,5,9,5,4,2,0,-1,4,7,9,7,5,4,2,-1},
    {0,3,5,7,-1,5,3,0,3,-1,7,10,7,3,0,-1},
    {0,4,7,-1,4,2,4,7,9,-1,7,4,2,4,0,-1}};
 void tick(Player p,Hop.Run r){
    if(h.t%24==0&&!r.mirror&&r.match==null&&p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(0,1,0))<100){
        p.spawnParticle(season==0?Particle.CHERRY_LEAVES:season==1?Particle.WAX_ON:Particle.SNOWFLAKE,h.at(0,5,0),7,2.8,.3,2.8,.016);
    }
    if(r.bubble!=null){
        if(h.t>=r.expiry||r.mirror||!r.bubble.isValid())silence(r);
        else if(h.t%2==0){
            Location l=h.body(p).add(0,1.24,0);r.bubble.teleport(l);
            for(Player viewer:h.users.keySet()){
                if(viewer==p)continue;
                boolean show=r.readers.contains(viewer.getUniqueId())&&h.canSee(viewer,p)&&viewer.getWorld()==h.w&&viewer.getLocation().distanceSquared(l)<18*18;
                if(show&&!viewer.canSee(r.bubble))viewer.showEntity(h,r.bubble);
                if(!show&&viewer.canSee(r.bubble))viewer.hideEntity(h,r.bubble);
            }
        }
    }
    if(h.t%20==0&&h.chosen(p))xp(p,0);
    if(r.mirror&&h.chosen(p)&&h.t%20==0)h.toast(p,"§6§l◆  "+h.stat(p,"acorns")+" ACORNS");
    if(r.match!=null||r.mirror||h.t%15!=0)return;
    int beat=h.t/15%32,key=r.area<0?8:r.area;
    if(beat>=16||songs[key][beat]<0)return;
    float pitch=(float)Math.pow(2,(songs[key][beat]-12)/12.);
    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HARP,SoundCategory.MUSIC,.19f,pitch);
    if(beat%4==0)p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.MUSIC,.14f,pitch);
 }
}

