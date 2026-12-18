package hop;
import java.math.BigInteger;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** The pop-up wardrobe: a card floats in front of you with your own animal on it.
 *  Look at a piece to try it on the model, click to wear it (or buy it), sneak to close. */
final class Closet {
 final Hop h;
 Closet(Hop h){this.h=h;}
 static final double DIST=2.7;
 static final String[] TABS={"Hats","Face","Outfits","Back","Charms","Trails"};
 static final int[] TAB_ICON={0,93,98,105,109,11};
 static final int PER_PAGE=15;

 static final class Btn {
    final double x,y,r;final Runnable act;final int style;ItemDisplay tile,icon;TextDisplay text;
    Btn(double x,double y,double r,int style,Runnable act){this.x=x;this.y=y;this.r=r;this.style=style;this.act=act;}
 }
 static final class State {
    final List<Display> parts=new ArrayList<>(),page=new ArrayList<>();
    final List<Btn> buttons=new ArrayList<>();
    Location center,hold;Vector dir,right,up;float yaw;
    ItemDisplay model;TextDisplay info,purse;
    int tab,pageNo,hover=-1,confirm=-1,opened,preview=-1;
 }

 boolean open(Player p){
    Hop.Run r=h.users.get(p);
    if(r==null||!h.chosen(p)||r.match!=null||r.ride>=0||r.mirror)return false;
    if(!h.dressed.contains(p.getUniqueId())){h.welcomePack(p);h.toast(p,"Accept the Grove pack for outfits");return false;}
    if(r.closet!=null){close(p);return true;}
    if(r.wheel!=null)h.wheel.clear(p,r);
    State s=new State();r.closet=s;s.opened=h.t;s.hold=p.getLocation();
    Location eye=p.getEyeLocation();
    s.yaw=eye.getYaw();
    s.dir=new Vector(-Math.sin(Math.toRadians(s.yaw)),0,Math.cos(Math.toRadians(s.yaw)));
    s.right=s.dir.clone().crossProduct(new Vector(0,1,0)).normalize();
    s.up=new Vector(0,1,0);
    // a flat, upright card raised clear of the ground: animals have low eyes
    double y=Math.max(eye.getY(),p.getLocation().getY()+1.45);
    s.center=new Location(eye.getWorld(),eye.getX(),y,eye.getZ()).add(s.dir.clone().multiply(DIST));
    for(int n=0;n<Hop.styles.length;n++)if(h.worn(p).testBit(n)&&Hop.category[n]!=5){s.tab=Hop.category[n];break;}
    plane(p,s,0,0,.07,"panel_bg",4.3f,2.75f);
    plane(p,s,-1.35,-.2,.05,"tile",1.25f,1.9f);                       // the mannequin's alcove
    text(p,s,s.parts,-1.35,1.08,"§6§lWARDROBE",.38f,0);
    s.purse=text(p,s,s.parts,1.25,1.08,"",.32f,0);
    s.info=text(p,s,s.parts,.62,-1.28,"",.3f,190);
    TextDisplay hint=text(p,s,s.parts,-1.35,-1.28,"§f⇧ §lSneak§r§f to close",.26f,0);
    hint.setBackgroundColor(Color.fromARGB(220,190,60,70));
    s.model=s.center.getWorld().spawn(at(s,-1.35,-1.05,-.3),ItemDisplay.class,d->{
        d.setVisibleByDefault(false);d.setPersistent(false);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.4f);d.setInterpolationDuration(2);
    });
    p.showEntity(h,s.model);s.parts.add(s.model);
    build(p,r,s);
    p.playSound(p.getLocation(),Sound.UI_TOAST_IN,.6f,1.3f);
    return true;
 }
 Location at(State s,double x,double y,double toward){
    return s.center.clone().add(s.right.clone().multiply(x)).add(0,y,0).add(s.dir.clone().multiply(toward));
 }
 ItemDisplay plane(Player p,State s,double x,double y,double back,String model,float sx,float sy){
    ItemStack it=new ItemStack(PAPER);var m=it.getItemMeta();m.setItemModel(new NamespacedKey("petcraft",model));it.setItemMeta(m);
    ItemDisplay d=s.center.getWorld().spawn(at(s,x,y,back),ItemDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);d.setRotation(s.yaw+180,0);
    var tr=d.getTransformation();tr.getScale().set(sx,sy,1);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.4f);
    p.showEntity(h,d);s.parts.add(d);return d;
 }
 TextDisplay text(Player p,State s,List<Display> into,double x,double y,String msg,float scale,int bg){
    TextDisplay d=s.center.getWorld().spawn(at(s,x,y,-.03),TextDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setText(msg);d.setBillboard(Display.Billboard.CENTER);d.setAlignment(TextDisplay.TextAlignment.CENTER);
    d.setBackgroundColor(Color.fromARGB(bg,14,16,30));d.setLineWidth(400);
    var tr=d.getTransformation();tr.getScale().set(scale);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.4f);
    p.showEntity(h,d);into.add(d);return d;
 }
 ItemDisplay icon(Player p,State s,double x,double y,int n,float scale,boolean dim){
    String model=h.model(h.users.get(p),n);
    ItemStack it=new ItemStack(model==null?Hop.icons[n]:PAPER);
    if(model!=null){var m=it.getItemMeta();m.setItemModel(new NamespacedKey("petcraft",model));it.setItemMeta(m);}
    ItemDisplay d=s.center.getWorld().spawn(at(s,x,y,-.06),ItemDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);d.setBillboard(Display.Billboard.CENTER);
    var tr=d.getTransformation();tr.getScale().set(scale);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(dim?8:15,dim?8:15));d.setViewRange(.4f);
    p.showEntity(h,d);s.page.add(d);return d;
 }
 List<Integer> choices(Player p,Hop.Run r,int tab){
    List<Integer> out=new ArrayList<>();
    for(int i=0;i<Hop.styles.length;i++)if(Hop.category[i]==tab)out.add(i);
    // Owned pieces first, then by price, so your stuff is always on page one.
    out.sort(Comparator.comparingInt((Integer i)->own(p,r,i)?0:1).thenComparingInt(i->Hop.prices[i]));
    return out;
 }
 boolean own(Player p,Hop.Run r,int n){return r.dev>0||h.hasStyle(p,n);}
 void build(Player p,Hop.Run r,State s){
    for(Display d:s.page)d.remove();s.page.clear();s.buttons.clear();s.hover=-1;
    s.purse.setText("§6◆ §f"+h.stat(p,"acorns")+" §7Acorns");
    BigInteger wear=h.worn(p);
    for(int k=0;k<TABS.length;k++){
        int n=k;double x=-.42+k*.46;
        Btn b=new Btn(x,.7,.22,-1,()->{s.tab=n;s.pageNo=0;s.confirm=-1;build(p,r,s);});
        b.tile=tile(p,s,x,.7,k==s.tab?"tile_on":"tile",.42f);
        b.icon=icon(p,s,x,.72,TAB_ICON[k],.28f,false);
        b.text=text(p,s,s.page,x,.4,(k==s.tab?"§e§l":"§7")+TABS[k],.22f,0);
        s.buttons.add(b);
    }
    List<Integer> list=choices(p,r,s.tab);
    int pages=Math.max(1,(list.size()+PER_PAGE-1)/PER_PAGE);s.pageNo=Math.floorMod(s.pageNo,pages);
    for(int j=0;j<PER_PAGE;j++){
        int idx=s.pageNo*PER_PAGE+j;if(idx>=list.size())break;
        int n=list.get(idx);double x=-.38+(j%5)*.5,y=.05-(j/5)*.47;
        boolean mine=own(p,r,n),on=wear.testBit(n);
        Btn b=new Btn(x,y,.23,n,()->pick(p,r,s,n));
        b.tile=tile(p,s,x,y,on?"tile_on":mine?"tile_own":"tile",.44f);
        b.icon=icon(p,s,x,y+.01,n,.3f,!mine);
        s.buttons.add(b);
    }
    if(pages>1){
        s.buttons.add(arrow(p,s,-.62,-1.27,"§f◀",()->{s.pageNo--;s.confirm=-1;build(p,r,s);}));
        s.buttons.add(arrow(p,s,1.88,-1.27,"§f▶",()->{s.pageNo++;s.confirm=-1;build(p,r,s);}));
        text(p,s,s.page,.45,1.08,"§7page "+(s.pageNo+1)+" / "+pages,.26f,0);
    }
    s.buttons.add(arrow(p,s,1.9,1.08,"§c✕",()->close(p)));
    dress(p,r,s,-1);info(p,r,s,-1);
 }
 Btn arrow(Player p,State s,double x,double y,String label,Runnable act){
    Btn b=new Btn(x,y,.2,-1,act);b.tile=tile(p,s,x,y,"tile",.34f);b.text=text(p,s,s.page,x,y-.06,label,.4f,0);return b;
 }
 ItemDisplay tile(Player p,State s,double x,double y,String model,float size){
    ItemStack it=new ItemStack(PAPER);var m=it.getItemMeta();m.setItemModel(new NamespacedKey("petcraft",model));it.setItemMeta(m);
    ItemDisplay d=s.center.getWorld().spawn(at(s,x,y,.02),ItemDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);d.setRotation(s.yaw+180,0);
    var tr=d.getTransformation();tr.getScale().set(size,size,1);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(15,15));d.setViewRange(.4f);
    p.showEntity(h,d);s.page.add(d);return d;
 }
 /** The mannequin wears your outfit, plus the piece you are looking at. */
 void dress(Player p,Hop.Run r,State s,int trying){
    BigInteger wear=h.worn(p);
    if(trying>=0&&!wear.testBit(trying))wear=Hop.toggle(wear,trying);
    s.model.setItemStack(h.avatarStack(p,r,wear,"stand"));
    s.preview=trying;
 }
 void info(Player p,Hop.Run r,State s,int n){
    if(n<0){s.info.setText("§f"+TABS[s.tab]+" §7• "+choices(p,r,s.tab).stream().filter(i->own(p,r,i)).count()+" owned");return;}
    boolean mine=own(p,r,n),on=h.worn(p).testBit(n);
    String line=on?"§aWearing • click to take off":mine?"§aOwned • click to wear":lock(p,r,n);
    if(!mine&&line==null)line=s.confirm==n?"§e§lClick again to buy":"§6◆ "+Hop.prices[n]+" Acorns §7• click to buy";
    s.info.setText("§f§l"+Hop.styles[n]+"  "+Plaza.rarity(n)+"\n"+line);
 }
 /** Why a piece can't be bought right now, or null when it can. */
 String lock(Player p,Hop.Run r,int n){
    if(n==58)return "§5Return Folio’s enchanted book • 5% daily";
    if(n==80)return "§6Defeat grove critters or defend the tree";
    if(n>=76&&n<80)return "§bLight "+(n-75)+" sky gardens with Lumi";
    if(n>=56&&n<60)return "§b"+(n==59?"Escape the Prism Vault":"Enter the Root Sanctuary");
    if(n==55)return "§dFind all seven jukeboxes";
    if(Hop.prices[n]==0)return n==3?"§bDiscover every biome":"§bFinish the guide quest "+(n>=48?"on two days":"once");
    if(Plaza.level(h.stat(p,"xp"))<Plaza.unlock(n))return "§cUnlocks at level "+Plaza.unlock(n);
    if(h.stat(p,"acorns")<Hop.prices[n])return "§6◆ "+Hop.prices[n]+" §c• need "+(Hop.prices[n]-h.stat(p,"acorns"))+" more";
    return null;
 }
 void pick(Player p,Hop.Run r,State s,int n){
    if(own(p,r,n)){
        if(r.dev>0)r.testWear=Hop.toggle(r.testWear,n);
        else{h.put(p,"outfit38",Hop.toggle(h.worn(p),n).toString(16));h.saveConfig();}
        p.playSound(p.getLocation(),Sound.ITEM_ARMOR_EQUIP_LEATHER,.7f,1.2f);
        h.pet(p,r);build(p,r,s);return;
    }
    String why=lock(p,r,n);
    if(why!=null){h.toast(p,why.replaceAll("§.",""));p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,.5f,.8f);return;}
    if(s.confirm!=n){s.confirm=n;info(p,r,s,n);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.5f,1.4f);return;}
    s.confirm=-1;
    h.put(p,"acorns",h.stat(p,"acorns")-Hop.prices[n]);
    if(n<60)h.put(p,"owned",h.owned(p)|(1L<<n));else h.put(p,"fashion."+n,1);
    h.put(p,"outfit38",Hop.toggle(h.worn(p),n).toString(16));h.saveConfig();
    p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.6f,1.5f);
    p.spawnParticle(Particle.HAPPY_VILLAGER,s.model.getLocation().add(0,.6,0),20,.3,.3,.3,.02);
    h.toast(p,"Bought & wearing • "+Hop.styles[n]);
    h.pet(p,r);build(p,r,s);
 }
 int aimed(Player p,State s){
    Location eye=p.getEyeLocation();Vector look=eye.getDirection();
    double along=look.dot(s.dir);if(along<.2)return -1;
    Vector rel=s.center.toVector().subtract(eye.toVector());
    double t=rel.dot(s.dir)/along;
    Vector hit=eye.toVector().add(look.multiply(t)).subtract(s.center.toVector());
    double x=hit.dot(s.right),y=hit.getY();
    int best=-1;double bd=1e9;
    for(int i=0;i<s.buttons.size();i++){
        Btn b=s.buttons.get(i);double d=Math.hypot(x-b.x,y-b.y);
        if(d<b.r&&d<bd){bd=d;best=i;}
    }
    return best;
 }
 void tick(Player p,Hop.Run r){
    State s=r.closet;if(s==null)return;
    if(p.isSneaking()||h.t-s.opened>20*120||p.getWorld()!=s.center.getWorld()||p.getLocation().distanceSquared(s.hold)>4||r.match!=null){close(p);return;}
    // the mannequin turns slowly so you see the outfit from every side
    float spin=s.yaw+180+(float)(Math.sin(h.t*.04)*35);
    var tr=s.model.getTransformation();
    tr.getLeftRotation().rotationY((float)Math.toRadians(-spin));tr.getRightRotation().rotationY((float)Math.PI);tr.getScale().set(1.45f);
    s.model.setInterpolationDelay(0);s.model.setTransformation(tr);
    int i=aimed(p,s);
    if(i==s.hover)return;
    if(s.hover>=0&&s.hover<s.buttons.size())glow(s.buttons.get(s.hover),false);
    s.hover=i;
    Btn b=i>=0?s.buttons.get(i):null;
    if(b!=null){glow(b,true);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HAT,.3f,1.9f);}
    int n=b==null?-1:b.style;
    if(n!=s.preview){dress(p,r,s,n>=0&&Hop.category[n]!=5?n:-1);}
    info(p,r,s,n);
 }
 void glow(Btn b,boolean on){
    for(ItemDisplay d:new ItemDisplay[]{b.icon,b.tile}){
        if(d==null)continue;var tr=d.getTransformation();
        float k=on?1.18f:1/1.18f;tr.getScale().mul(k);
        d.setInterpolationDelay(0);d.setInterpolationDuration(2);d.setTransformation(tr);
    }
 }
 boolean click(Player p){
    Hop.Run r=h.users.get(p);State s=r.closet;if(s==null)return false;
    if(h.t-s.opened<3)return true;
    int i=aimed(p,s);if(i>=0)s.buttons.get(i).act.run();
    return true;
 }
 void clear(Hop.Run r){
    if(r.closet==null)return;
    for(Display d:r.closet.parts)if(d!=null)d.remove();
    for(Display d:r.closet.page)if(d!=null)d.remove();
    r.closet=null;
 }
 void close(Player p){
    Hop.Run r=h.users.get(p);if(r==null||r.closet==null)return;
    clear(r);p.playSound(p.getLocation(),Sound.UI_TOAST_OUT,.5f,1.3f);
 }
}
