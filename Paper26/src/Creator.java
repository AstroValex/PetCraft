package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import static org.bukkit.Material.*;

/** First-join character creator in the fitting room: a big live preview of your animal,
 *  a row of all seven animals to pick from, colour swatches, turn and confirm. */
final class Creator {
 final Hop h;
 Creator(Hop h){this.h=h;}
 // Fur colours shown on the swatches (match art/species.py palettes).
 static final int[][] SWATCH={
    {0xa8744a,0xf4efe6,0x3a3437,0xe4b05c,0x9c968f},
    {0x9a8a72,0xe98c3f,0xefe1c9,0xf6efe4,0xf7f5f1,0x2c2a33},
    {0xe3762f,0xeef1f4},
    {0xd9d3c7,0xf5f6f7,0x2f2d33,0xb8643a,0x7f8085},
    {0xd98b45,0xefe7d6,0x79b35a},
    {0xf6b2b8,0xf7c3c4,0x4a3f45,0xe7a46c,0xf8eee2},
    {0xfbf8f2,0xb8743f,0x34323b,0xefc276,0xf4f1ea}};
 static final String[] BLURB={
    "Double jump • aim to leap again","Pounce • dash toward your aim","Blink • teleport through gaps and blocks",
    "Lone wolf sprint • directional burst","High leap • launch toward your aim","Charge • dash even in the air","Flutter • rise and glide"};

 void open(Player p){
    Hop.Run r=h.users.get(p);if(h.chosen(p))return;
    if(r.creator&&r.mirror){draw(p,r);return;}
    p.closeInventory();h.arcade.cancel(p);h.stand(r);
    r.creator=true;r.mirror=true;r.grid=false;r.angle=0;r.confirmBuy=false;
    if(r.preview<0)r.preview=0;
    r.anchor=h.at(0,126,0);r.anchor.setPitch(4);r.anchor.setYaw(0);
    h.travel(p,r.anchor);p.getInventory().clear();p.setPlayerTime(6000,false);
    r.spinStart=h.t;
    draw(p,r);h.pet(p,r);
    p.sendTitle("§6§lWelcome to PetCraft","§fPick your animal and colour",6,60,10);
 }
 int kindIndex(Hop.Run r){return Math.max(0,Arrays.asList(Hop.pets).indexOf(r.kind));}
 void draw(Player p,Hop.Run r){
    h.plaza.close(r);
    int k=kindIndex(r);String[] labels=Hop.colorsFor(r.kind);
    r.preview=Math.max(0,Math.min(r.preview,labels.length-1));
    h.plaza.labelAt(p,r,0,1.95,2.3,"§6§lCHOOSE WHO TO PLAY AS");
    var note=h.plaza.labelAt(p,r,0,1.83,2.3,"§7Choose carefully • your animal is §cpermanent");
    {var t0=note.getTransformation();t0.getScale().set(.45f);note.setTransformation(t0);}
    var name=h.plaza.labelAt(p,r,0,1.58,2.2,"§f§l"+nice(r.kind)+"\n§b"+BLURB[k]);
    var tr=name.getTransformation();tr.getScale().set(.62f);name.setTransformation(tr);
    h.plaza.control(p,r,70,1.2,1.6,"§e§l◀");
    h.plaza.control(p,r,71,-1.2,1.6,"§e§l▶");
    // all seven animals as little cards along the bottom, in front of the big preview
    for(int i=0;i<Hop.pets.length;i++){
        double x=1.35-i*.45;
        mini(p,r,x,.02,i,i==k);
        h.plaza.control(p,r,50+i,x,.4,(i==k?"§a§l":"§7")+nice(Hop.pets[i]));
    }
    // colours: a clean list on the left, well above the animal row
    var head=h.plaza.labelAt(p,r,1.6,1.42,1.74,"§6§lColour");{var t1=head.getTransformation();t1.getScale().set(.42f);head.setTransformation(t1);}
    for(int i=0;i<labels.length;i++)h.plaza.control(p,r,60+i,1.6,1.26-i*.13,(i==r.preview?"§a§l▶ ":"§f")+labels[i],.38f,.12f);
    h.plaza.control(p,r,72,-1.5,1.2,"§b⟳ Turn");
    h.plaza.control(p,r,73,-1.5,.88,r.confirmBuy?"§a§l✓ Tap again":"§a§lConfirm");
    if(r.confirmBuy)h.plaza.labelAt(p,r,-1.5,.68,1.74,"§cThis can't be changed later");
 }
 static String nice(String kind){return kind.charAt(0)+kind.substring(1).toLowerCase(Locale.ROOT);}
 void mini(Player p,Hop.Run r,double x,double y,int i,boolean selected){
    ItemStack it=new ItemStack(Material.valueOf(Hop.pets[i]+"_SPAWN_EGG"));
    if(h.dressed.contains(p.getUniqueId())){
        it=new ItemStack(PAPER);var meta=it.getItemMeta();
        meta.setItemModel(new NamespacedKey("petcraft","pal_"+Hop.pets[i].toLowerCase(Locale.ROOT)));
        var data=meta.getCustomModelDataComponent();data.setStrings(List.of("0","stand","","","","",""));meta.setCustomModelDataComponent(data);
        it.setItemMeta(meta);
    }
    final ItemStack stack=it;
    ItemDisplay d=h.w.spawn(h.at(x,126+y,1.62),ItemDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setItemStack(stack);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
    var tr=d.getTransformation();float s=selected?.40f:.30f;tr.getScale().set(s);
    tr.getLeftRotation().rotationY((float)Math.toRadians(selected?20:0));
    d.setTransformation(tr);d.setBrightness(new Display.Brightness(15,15));d.setGlowing(selected);
    if(selected)d.setGlowColorOverride(Color.fromRGB(0x9fffa0));
    r.studio.add(d);p.showEntity(h,d);
 }
 void swatch(Player p,Hop.Run r,double x,double y,int rgb,boolean selected){
    ItemStack it=new ItemStack(PAPER);var meta=it.getItemMeta();
    meta.setItemModel(new NamespacedKey("petcraft","swatch"));
    var data=meta.getCustomModelDataComponent();data.setColors(List.of(Color.fromRGB(rgb)));data.setStrings(List.of(selected?"on":"off"));meta.setCustomModelDataComponent(data);
    it.setItemMeta(meta);
    ItemDisplay d=h.w.spawn(h.at(x,126+y,1.9),ItemDisplay.class,e->{e.setVisibleByDefault(false);e.setPersistent(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
    var tr=d.getTransformation();tr.getScale().set(selected?.42f:.32f);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(15,15));
    r.studio.add(d);p.showEntity(h,d);
 }
 void click(Player p,int id){
    Hop.Run r=h.users.get(p);if(h.chosen(p)||!r.creator)return;
    int k=kindIndex(r);
    if(id>=50&&id<50+Hop.pets.length){pick(p,r,Hop.pets[id-50]);return;}
    if(id==70||id==71){pick(p,r,Hop.pets[Math.floorMod(k+(id==70?-1:1),Hop.pets.length)]);return;}
    if(id>=60&&id<70){r.preview=id-60;r.confirmBuy=false;r.spinStart=h.t;draw(p,r);h.pet(p,r);
        p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.6f,1.3f);return;}
    if(id==72){r.spinStart=-1;r.angle=(r.angle+45)%360;h.pet(p,r);return;}
    if(id==73){
        if(!r.confirmBuy){r.confirmBuy=true;draw(p,r);p.playSound(p.getLocation(),Sound.UI_BUTTON_CLICK,.6f,1.2f);return;}
        confirm(p,r);
    }
 }
 void pick(Player p,Hop.Run r,String kind){
    if(!kind.equals(r.kind)){r.kind=kind;r.preview=0;}
    r.confirmBuy=false;r.spinStart=h.t;r.angle=0;
    draw(p,r);h.pet(p,r);
    p.playSound(p.getLocation(),Sound.ENTITY_ITEM_PICKUP,.6f,1.2f);
 }
 void confirm(Player p,Hop.Run r){
    String[] labels=Hop.colorsFor(r.kind);
    h.put(p,"species",r.kind);h.put(p,"color",r.preview);
    if(h.stat(p,"petInitialized")==0){
        h.put(p,"acorns",25);h.put(p,"owned",16);
        h.put(p,"door",h.getConfig().getInt("nextDoor"));h.getConfig().set("nextDoor",h.stat(p,"door")+1);
    }
    h.put(p,"petInitialized",1);h.saveConfig();
    r.creator=false;r.confirmBuy=false;h.plaza.close(r);r.mirror=false;r.preview=-1;
    h.lobby(p);
    p.sendTitle("§6The Great Tree","§f"+nice(r.kind)+" • "+labels[Math.max(0,h.stat(p,"color"))]+" • Room #"+h.commons.number(p),8,68,8);
    p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.6f,1.2f);
 }
}

