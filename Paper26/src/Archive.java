package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import static org.bukkit.Material.*;

final class Archive {
 final Hop h;
 final List<Desk> desks=new ArrayList<>();
 Archive(Hop plugin){
    h=plugin;
    for(int a=-3;a<=3;a++)for(int b=-3;b<=3;b++)if(Wilds.exists(a,b)&&Wilds.hash(a,b)%5==1)
        desks.add(new Desk(Wilds.pointX(a,b),Wilds.pointZ(a,b)));
 }
 class Desk {
    int x,z;Rabbit sage;ItemDisplay hat;
    Desk(int x,int z){this.x=x;this.z=z;}
    Location spot(){return h.at(x+2,6,z-2);}
    void wake(){
        if(sage!=null&&sage.isValid()&&hat!=null&&hat.isValid())return;
        var desk=h.w.getBlockAt(x,106,z-2);
        if(desk.getBlockData() instanceof org.bukkit.block.data.type.Lectern data){
            data.setFacing(org.bukkit.block.BlockFace.SOUTH);desk.setBlockData(data,false);
        }
        clear();sage=h.actor(spot(),Rabbit.class,1.52);sage.setRabbitType(Rabbit.Type.SALT_AND_PEPPER);
        sage.setRotation(30,0);sage.setCustomName("§dFolio");sage.setCustomNameVisible(true);
        ItemStack it=new ItemStack(LEATHER_HELMET);var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft","icon_0"));it.setItemMeta(meta);
        hat=display(spot().add(0,1.18,0),it,.5f,null);
    }
    void clear(){if(sage!=null)sage.remove();if(hat!=null)hat.remove();sage=null;hat=null;}
 }
 class Hunt {
    Desk source;Location target;int day;boolean carrying;ItemDisplay book;
    Hunt(Desk desk,Location location){source=desk;day=h.adventure.day();target=location;}
 }
 ItemDisplay display(Location l,ItemStack it,float scale,Player owner){
    var d=h.w.spawn(l,ItemDisplay.class,e->{
        e.setPersistent(false);e.setVisibleByDefault(owner==null);e.setItemStack(it);
        e.setBrightness(new Display.Brightness(15,15));e.setTeleportDuration(3);
        var tr=e.getTransformation();tr.getScale().set(scale);e.setTransformation(tr);
    });
    if(owner!=null)owner.showEntity(h,d);
    return d;
 }
 void clear(Hop.Run r){
    if(r.hunt!=null&&r.hunt.book!=null)r.hunt.book.remove();
    if(r.hunt!=null)h.adventure.untrack(r);
    r.hunt=null;
 }
 static boolean rare(int roll){return roll<5;}
 boolean click(Player p,Entity entity){
    Hop.Run r=h.users.get(p);
    for(Desk desk:desks)if(desk.sage==entity){
        if(r.flat||r.mirror||r.match!=null||r.ride>=0||!h.chosen(p)||p.getLocation().distanceSquared(desk.spot())>36)return true;
        int day=h.adventure.day();
        if(h.stat(p,"folioDay")==day){p.sendTitle("§dFolio","§fYou already returned today’s volume • a new one at midnight UTC",5,70,15);return true;}
        if(r.hunt!=null&&r.hunt.day!=day)clear(r);
        if(r.hunt!=null){
            if(r.hunt.source!=desk){p.sendTitle("§dFolio","§fBring it to the library that sent you",4,50,10);return true;}
            if(!r.hunt.carrying){p.sendTitle("§dFolio","§fFollow the sparkles and walk over the glowing book",4,50,10);return true;}
            clear(r);h.adventure.untrack(r);h.put(p,"folioDay",day);
            boolean rare=rare(java.util.concurrent.ThreadLocalRandom.current().nextInt(100))&&(h.owned(p)&(1L<<58))==0;
            if(rare)h.put(p,"owned",h.owned(p)|(1L<<58));
            h.earn(p,32);h.life.fun(p);h.saveConfig();
            p.sendTitle("§dVolume returned",rare?"§5Runes of Ink unlocked • +32 Acorns":"§6+32 Acorns and XP",5,55,6);
            return true;
        }
        Random rand=new Random(p.getUniqueId().getLeastSignificantBits()^((long)day<<24)^Wilds.hash(desk.x,desk.z));
        for(int j=0;j<120;j++){
            double a=rand.nextDouble()*Math.PI*2;int dist=39+rand.nextInt(20);
            int x=desk.x+(int)Math.round(dist*Math.cos(a)),z=desk.z+(int)Math.round(dist*Math.sin(a));
            int y=Wilds.height(x,z);
            if(Wilds.shore(x,z)<16||Wilds.vent(x,z)<43||y<99||!h.w.isChunkLoaded(x>>4,z>>4))continue;
            var b=h.w.getBlockAt(x,y,z);
            if(!b.getType().isSolid()||!b.getRelative(0,1,0).isPassable()||!b.getRelative(0,2,0).isPassable())continue;
            r.goal=null;r.mode=0;
            r.hunt=new Hunt(desk,h.at(x,y-98.55,z));
            p.sendTitle("§dFolio’s lost volume","§fIt blew outside! Find the glowing book, then walk it back",5,80,12);
            return true;
        }
        h.toast(p,"Let the surrounding chunks load and try again.");return true;
    }
    return false;
 }
 void tick(Player p,Hop.Run r){
    Location l=p.getLocation();
    if(h.t%20==0)for(Desk d:desks)if(l.distanceSquared(d.spot())<38*38)d.wake();
    Hunt q=r.hunt;if(q==null)return;
    if(q.day!=h.adventure.day()||r.match!=null||r.flat||r.mirror||r.ride>=0){clear(r);return;}
    Location to=q.carrying?q.source.spot():q.target;
    double d=to.distance(l);
    if(!q.carrying&&d<1.9){
        q.carrying=true;if(q.book!=null)q.book.remove();q.book=null;
        p.playSound(l,Sound.BLOCK_ENCHANTMENT_TABLE_USE,.75f,1);return;
    }
    if(h.t%10==0)h.adventure.track(p,r,q.carrying?"Lost volume • walk it back to Folio • "+(int)d+"m":"Lost volume • "+(d<4?"§c§lBURNING HOT!":d<9?"§6Hot!":d<18?"§eWarm":d<32?"§bCool":"§9Ice cold"),q.carrying?.5+.5*Math.max(0,1-d/60):Math.max(0,1-d/60));
    if(!q.carrying&&h.t%5==0&&d<56)for(int k=0;k<6;k++)p.spawnParticle(Particle.END_ROD,q.target.clone().add(0,1+k*.9+(h.t%20)*.045,0),1,.05,.05,.05,0);
    if(!q.carrying&&d>26){if(q.book!=null)q.book.remove();q.book=null;return;}
    Location pos=q.carrying?h.body(p).add(0,Fit.of(r.kind).back+.36,0):to.clone().add(0,.1*Math.sin(h.t*.1),0);
    if(q.book==null||!q.book.isValid())q.book=display(pos,new ItemStack(ENCHANTED_BOOK),q.carrying?.32f:.52f,q.carrying?null:p);
    pos.setYaw(h.t*3);q.book.teleport(pos);
    if(!q.carrying)p.spawnParticle(Particle.ENCHANT,pos,8,.23,.32,.23,.09);
 }
}
