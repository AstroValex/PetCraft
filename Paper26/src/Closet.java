package hop;
import java.math.BigInteger;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import static org.bukkit.Material.*;

/** The wardrobe wheel. Your own animal turns in the hub; each piece around it is shown on its own. Look to try on, click to wear or buy,
 *  F to go back to the categories, sneak to close. */
final class Closet {
 final Hop h;
 Closet(Hop h){this.h=h;}
 static final String[] TABS={"Hats","Face","Outfits","Wings & Capes","Charms","Trails"};
 static final int[] TAB_ICON={0,93,98,105,109,11};
 static final int PER_PAGE=9;
 static final class State {}   // kept so older references compile; the wardrobe lives on the wheel now

 boolean open(Player p){
    Hop.Run r=h.users.get(p);
    if(r==null||!h.chosen(p)||r.match!=null||r.ride>=0||r.mirror)return false;
    if(!h.dressed.contains(p.getUniqueId())){h.welcomePack(p);h.toast(p,"Accept the Grove pack for outfits");return false;}
    shopping.remove(p.getUniqueId());categories(p,r);return true;
 }
 /** Maple's counter: only pieces you can still buy, nothing you already own. */
 final Set<UUID> shopping=new HashSet<>();
 boolean shop(Player p){
    if(!open(p))return false;
    shopping.add(p.getUniqueId());categories(p,h.users.get(p));return true;
 }
 boolean shopping(Player p){return shopping.contains(p.getUniqueId());}
 void categories(Player p,Hop.Run r){
    List<Wheel.Option> o=new ArrayList<>();
    BigInteger wear=h.worn(p);
    for(int k=0;k<TABS.length;k++){
        int tab=k;long owned=choices(p,r,k).stream().filter(i->own(p,r,i)).count();
        if(shopping(p)){
            int left=choices(p,r,k).size();
            o.add(new Wheel.Option(TABS[k],left==0?"§a✔ You own them all":"§6"+left+" to buy","icon_"+TAB_ICON[k],TAB_ICON[k]==11?CHERRY_LEAVES:LEATHER_HELMET,
                ()->items(p,r,tab,0),null,true,-1));
            continue;
        }
        String on=null;for(int i=0;i<Hop.styles.length;i++)if(Hop.category[i]==k&&wear.testBit(i)){on=Hop.styles[i];break;}
        o.add(new Wheel.Option(TABS[k],(on!=null?"§e★ "+on+" §7• ":"§7")+owned+" owned","icon_"+TAB_ICON[k],TAB_ICON[k]==11?CHERRY_LEAVES:LEATHER_HELMET,
            ()->items(p,r,tab,0),null,true,-1));
    }
    h.wheel.open(p,o,(shopping(p)?"§d§lMaple’s Shop":"§6§lWardrobe")+" §7• §6◆ "+h.stat(p,"acorns"),true,null,null,null,true);
 }
 void items(Player p,Hop.Run r,int tab,int page){
    List<Integer> list=choices(p,r,tab);
    int pages=Math.max(1,(list.size()+PER_PAGE-1)/PER_PAGE);page=Math.floorMod(page,pages);
    BigInteger wear=h.worn(p);
    List<Wheel.Option> o=new ArrayList<>();
    for(int j=page*PER_PAGE;j<Math.min(list.size(),(page+1)*PER_PAGE);j++){
        int n=list.get(j);boolean mine=own(p,r,n),on=wear.testBit(n);
        int pg=page;
        o.add(new Wheel.Option(Hop.styles[n],tag(p,r,n,mine,on)+" §7• "+Plaza.rarity(n),"icon_"+n,Hop.icons[n],()->pick(p,r,tab,pg,n),null,true,n));
    }
    if(o.isEmpty())o.add(shopping(p)?new Wheel.Option("All yours!","Nothing left to buy here","icon_79",EMERALD,()->categories(p,r),null,true,-1)
        :new Wheel.Option("Nothing here yet","Buy cosmetics at Maple's shop by the Great Tree","icon_79",EMERALD,()->categories(p,r),null,true,-1));
    if(pages>1){int next=page+1;
        o.add(new Wheel.Option("More ▶","Page "+(page+1)+" of "+pages,"icon_51",ARROW,()->items(p,r,tab,next),null,true,-1));}
    h.wheel.open(p,o,"§6§l"+TABS[tab]+" §7• §6◆ "+h.stat(p,"acorns"),true,null,null,()->categories(p,r),true);
 }
 List<Integer> choices(Player p,Hop.Run r,int tab){
    List<Integer> out=new ArrayList<>();
    boolean buy=shopping(p);
    // your wardrobe only holds what you own; everything else is bought at Maple's shop
    for(int i=0;i<Hop.styles.length;i++)if(Hop.category[i]==tab&&(buy?!own(p,r,i)&&Hop.prices[i]>0:own(p,r,i)))out.add(i);
    out.sort(Comparator.comparingInt((Integer i)->own(p,r,i)?0:1).thenComparingInt(i->Hop.prices[i]));
    return out;
 }
 boolean own(Player p,Hop.Run r,int n){return r.dev>0||h.hasStyle(p,n);}
 String tag(Player p,Hop.Run r,int n,boolean mine,boolean on){
    if(on)return "§e★ Wearing • click to take off";
    if(mine)return "§a✔ Owned • click to wear";
    String why=lock(p,r,n);
    if(why!=null)return why;
    return "§6◆ "+Hop.prices[n]+" Acorns §f• click to buy";
 }
 /** Why a piece can't be bought right now, or null when it can. */
 String lock(Player p,Hop.Run r,int n){
    if(n==58)return "§5Return Folio’s enchanted book";
    if(n==80)return "§6Defeat grove critters";
    if(n>=76&&n<80)return "§bLight "+(n-75)+" sky gardens with Lumi";
    if(n>=56&&n<60)return "§b"+(n==59?"Escape the Prism Vault":"Enter the Root Sanctuary");
    if(n==55)return "§dFind all seven jukeboxes";
    if(Hop.prices[n]==0)return n==3?"§bDiscover every biome":"§bGuide quest reward";
    if(Plaza.level(h.stat(p,"xp"))<Plaza.unlock(n))return "§cUnlocks at level "+Plaza.unlock(n);
    if(h.stat(p,"acorns")<Hop.prices[n])return "§c◆ "+Hop.prices[n]+" • need "+(Hop.prices[n]-h.stat(p,"acorns"))+" more";
    return null;
 }
 void pick(Player p,Hop.Run r,int tab,int page,int n){
    Wheel.State s=r.wheel;
    if(own(p,r,n)){
        if(r.dev>0)r.testWear=Hop.toggle(r.testWear,n);
        else{h.put(p,"outfit38",Hop.toggle(h.worn(p),n).toString(16));h.saveConfig();}
        p.playSound(p.getLocation(),Sound.ITEM_ARMOR_EQUIP_LEATHER,.7f,1.2f);
        h.pet(p,r);items(p,r,tab,page);return;
    }
    String why=lock(p,r,n);
    if(why!=null){h.toast(p,why.replaceAll("§.",""));p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,.5f,.8f);return;}
    int idx=s==null?-1:s.hover;
    if(s!=null&&s.confirm!=idx){s.confirm=idx;s.hover=-3;p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.5f,1.4f);return;}
    buy(p,n);
    p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.6f,1.5f);
    p.sendTitle("","§aBought & wearing • "+Hop.styles[n],3,40,8);
    p.spawnParticle(Particle.HAPPY_VILLAGER,p.getLocation().add(0,1,0),16,.4,.5,.4,0);
    h.pet(p,r);items(p,r,tab,page);
 }
 /** Pay for a piece and put it on (no checks: callers check lock() first). */
 void buy(Player p,int n){
    h.put(p,"acorns",h.stat(p,"acorns")-Hop.prices[n]);
    if(n<60)h.put(p,"owned",h.owned(p)|(1L<<n));else h.put(p,"fashion."+n,1);
    if(!h.worn(p).testBit(n))h.put(p,"outfit38",Hop.toggle(h.worn(p),n).toString(16));
    h.saveConfig();
 }
 void tick(Player p,Hop.Run r){}
 boolean click(Player p){return false;}
 void clear(Hop.Run r){}
}

