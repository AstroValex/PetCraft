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
 void start(){
    for(int s:new int[]{-1,1}){
        LivingEntity host=s<0?h.actor(h.at(-25,0,15),Fox.class,1.42):h.actor(h.at(25,0,15),Cat.class,1.68);
        hosts.put(host,s<0);h.props.add(host);
        host.setCustomName(s<0?"§6Maple • Try & buy":"§dMimi • Try on");host.setCustomNameVisible(true);
        host.setRotation(0,0);
        h.sign(25*s,1,16,"§fRight-click");
    }
 }
 void close(Hop.Run r){
    for(Entity e:r.studio)e.remove();
    r.studio.clear();r.controls.clear();r.caption=null;
 }
 TextDisplay labelAt(Player p,Hop.Run r,double x,double y,double z,String msg){
    var d=h.w.spawn(h.at(x,126+y,z),TextDisplay.class,a->{a.setVisibleByDefault(false);a.setPersistent(false);});
    d.setText(msg);d.setBillboard(Display.Billboard.CENTER);d.setLineWidth(260);
    d.setBackgroundColor(Color.fromARGB(222,28,22,48));d.setShadowed(true);
    var tr=d.getTransformation();tr.getScale().set(.56f);d.setTransformation(tr);
    r.studio.add(d);p.showEntity(h,d);return d;
 }
 void control(Player p,Hop.Run r,int i,double x,double y,String word){
    labelAt(p,r,x,y,1.74,word);
    Interaction tap=h.w.spawn(h.at(x,126+y-.09,1.74),Interaction.class,a->{
        a.setVisibleByDefault(false);a.setPersistent(false);a.setResponsive(true);
        a.setInteractionWidth(.57f);a.setInteractionHeight(.35f);
    });
    r.controls.put(tap,i);r.studio.add(tap);p.showEntity(h,tap);
 }
 void openStudio(Player p,Hop.Run r){
    r.caption=labelAt(p,r,0,1.54,2.1,"");
    control(p,r,1,1,.72,"§f◀ Prev");control(p,r,2,-1,.72,"§fNext ▶");
    control(p,r,6,.93,.17,"§bTurn");control(p,r,8,-.93,.17,"§dDone");
    control(p,r,4,0,.065,"§aSelect");
    preview(p,r);
 }
 boolean click(Player p,Entity entity){
    Hop.Run r=h.users.get(p);
    if(r.mirror){
        Integer id=r.controls.get(entity);
        if(id!=null&&h.t>=r.delay){r.delay=h.t+5;h.style(p,id);}
        return true;
    }
    if(hosts.containsKey(entity)){h.catalogue(p,hosts.get(entity));return true;}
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
    boolean owned=(h.stat(p,"owned")&(1<<n))!=0,on=(h.stat(p,"wear")&(1<<n))!=0;
    String status=owned?(on?"§aWearing • select to remove":"§aSelect to wear"):
        Hop.prices[n]>0?"§6Buy for "+Hop.prices[n]+" • Wallet "+h.stat(p,"acorns"):"§bQuest • "+(n>=13?Wilds.names[n-13]:"Seven regions");
    r.caption.setText("§f"+Hop.styles[n]+"  §7"+(n+1)+"/"+Hop.styles.length+"\n"+status);
 }
 static int level(int xp){return 1+xp/80;}
 void xp(Player p,int amount){
    int old=h.stat(p,"xp"),xp=old+amount;if(amount>0)h.put(p,"xp",xp);
    if(level(old)!=level(xp)){
        p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.85f,1.2f);
        p.sendMessage("§6Level "+level(xp)+" • Check the furniture collection at home.");
    }
    p.sendExperienceChange(xp%80/80f,level(xp));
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
 static final int[] tune={0,4,7,11,14,11,7,4,2,5,9,12,16,12,9,5,4,7,11,14,19,14,11,7,2,5,9,7,4,2,0,-1};
 void tick(Player p,Hop.Run r){
    if(r.bubble!=null){
        if(h.t>=r.expiry||r.mirror||!r.bubble.isValid())silence(r);
        else if(h.t%2==0){
            Location l=r.mob.getLocation().add(0,1.24,0);r.bubble.teleport(l);
            for(Player viewer:h.users.keySet()){
                if(viewer==p)continue;
                boolean show=r.readers.contains(viewer.getUniqueId())&&h.canSee(viewer,p)&&viewer.getWorld()==h.w&&viewer.getLocation().distanceSquared(l)<18*18;
                if(show&&!viewer.canSee(r.bubble))viewer.showEntity(h,r.bubble);
                if(!show&&viewer.canSee(r.bubble))viewer.hideEntity(h,r.bubble);
            }
        }
    }
    if(h.t%20==0&&h.chosen(p))xp(p,0);
    if(r.mirror&&h.chosen(p)&&h.t%30==0)h.toast(p,"Right-click a label • sneak + use to exit");
    if(r.match!=null||r.mirror||h.t%10!=0)return;
    int beat=(h.t/10)%128;if(beat>=32||tune[beat]<0)return;
    int key=r.area<0?0:r.area;
    Sound instrument=switch(key){case 3,5->Sound.BLOCK_NOTE_BLOCK_CHIME;case 1,2,7->Sound.BLOCK_NOTE_BLOCK_PLING;default->Sound.BLOCK_NOTE_BLOCK_HARP;};
    p.playSound(p.getLocation(),instrument,SoundCategory.MUSIC,.23f,(float)Math.pow(2,(tune[beat]+key%5-12)/12.));
    if(beat%4==0)p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.MUSIC,.18f,(float)Math.pow(2,(tune[beat]+key%5-12)/12.));
 }
}
