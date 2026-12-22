package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import static org.bukkit.Material.*;

/** Bots and helpers look exactly like players' animals: the same pack model, a random colour and a random
 *  set of wardrobe cosmetics, walking and idling frames. The real mob underneath only gives them a hitbox
 *  and a name tag (always marked [BOT]). */
final class Bots {
 final Hop h;
 Bots(Hop h){this.h=h;}
 static final String[] POSES={"stand","stepL","stepR","runL","runR","jump","sit","idle","blink","sleep"};
 static final class Look {
    final ItemDisplay d;final Map<String,ItemStack> frames;final String kind;final float size;
    Location last;int stride;String frame="stand";int still;String hold;
    Look(ItemDisplay d,Map<String,ItemStack> f,String kind,float size){this.d=d;frames=f;this.kind=kind;this.size=size;}
 }
 final Map<LivingEntity,Look> looks=new LinkedHashMap<>();
 final Random rnd=new Random();

 static Class<? extends LivingEntity> body(String kind){
    return switch(kind){case "RABBIT"->Rabbit.class;case "CAT"->Cat.class;case "FOX"->Fox.class;case "WOLF"->Wolf.class;case "FROG"->Frog.class;case "PIG"->Pig.class;default->Chicken.class;};
 }
 /** A bot animal with random colour and cosmetics. */
 LivingEntity spawn(Location l,String name){
    String kind=Hop.pets[rnd.nextInt(Hop.pets.length)];
    int[] wear=new int[5];Arrays.fill(wear,-1);
    for(int c=0;c<5;c++){
        if(rnd.nextInt(10)>=7)continue;
        List<Integer> pool=new ArrayList<>();for(int n=0;n<Hop.styles.length;n++)if(Hop.category[n]==c)pool.add(n);
        if(!pool.isEmpty())wear[c]=pool.get(rnd.nextInt(pool.size()));
    }
    return spawn(l,name+" §7[BOT]",kind,rnd.nextInt(Hop.colorsFor(kind).length),wear,1f);
 }
 LivingEntity spawn(Location l,String name,String kind,int tone,int[] wear,float size){
    LivingEntity m=h.actor(l,body(kind),.7*size);
    m.setInvisible(true);m.setCustomName(name);m.setCustomNameVisible(true);
    if(m instanceof Ageable a){a.setAdult();a.setAgeLock(true);}
    String[] slots={String.valueOf(tone),"stand","","","","",""};
    for(int c=0;c<5;c++)if(wear[c]>=0)slots[2+c]=String.valueOf(wear[c]);
    Map<String,ItemStack> frames=new HashMap<>();
    for(String pose:POSES){
        slots[1]=pose;
        ItemStack stack=new ItemStack(PAPER);var meta=stack.getItemMeta();
        meta.setItemModel(new NamespacedKey("petcraft","pal_"+kind.toLowerCase(Locale.ROOT)));
        var data=meta.getCustomModelDataComponent();data.setStrings(List.copyOf(Arrays.asList(slots)));meta.setCustomModelDataComponent(data);
        stack.setItemMeta(meta);frames.put(pose,stack);
    }
    Location start=l.clone();start.setYaw(0);start.setPitch(0);
    ItemDisplay d=h.w.spawn(start,ItemDisplay.class,e->{
        e.setPersistent(false);e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        e.setTeleportDuration(2);e.setInterpolationDuration(2);e.setItemStack(frames.get("stand"));e.setViewRange(1.5f);
        e.setDisplayWidth(3*size);e.setDisplayHeight(3*size);e.setBrightness(new Display.Brightness(13,15));   // steady light, no dark/bright flicker
    });
    float s=size*(kind.equals("RABBIT")?.86f:1f);
    looks.put(m,new Look(d,frames,kind,s));
    return m;
 }
 /** Keep a bot in one resting pose (still blinks now and then), e.g. "sit" for café guests. */
 void hold(LivingEntity m,String pose){Look k=looks.get(m);if(k!=null)k.hold=pose;}
 void tick(){
    for(Iterator<Map.Entry<LivingEntity,Look>> it=looks.entrySet().iterator();it.hasNext();){
        var e=it.next();LivingEntity m=e.getKey();Look k=e.getValue();
        // Only forget a bot once it is really gone; a freshly spawned mob in a just-loaded chunk is briefly "not valid".
        if(m.isDead()||k.d.isDead()){k.d.remove();it.remove();continue;}
        if(!m.isValid())continue;
        Location l=m.getLocation();
        double moved=k.last==null||k.last.getWorld()!=l.getWorld()?0:Math.hypot(l.getX()-k.last.getX(),l.getZ()-k.last.getZ());
        boolean air=k.last!=null&&l.getY()-k.last.getY()>.05;
        k.last=l.clone();
        String next;boolean hopper=k.kind.equals("RABBIT")||k.kind.equals("FROG");
        if(air)next="jump";
        else if(moved>.03){k.still=0;next=hopper?((k.stride++/3)%2==0?"jump":"sit"):(moved>.25?"run":"step")+((k.stride++/3)%2==0?"L":"R");}
        else{k.still++;int beat=h.t+m.getEntityId()*37;next=Math.floorMod(beat,97)<3?"blink":k.hold!=null?k.hold:Math.floorMod(beat,36)>=18?"idle":"stand";}
        if(!next.equals(k.frame)){k.d.setItemStack(k.frames.get(next));k.frame=next;}
        Location at=l.clone();at.setYaw(0);at.setPitch(0);
        if(k.d.getLocation().distanceSquared(at)>.0004)k.d.teleport(at);   // only move when the animal moved: no stutter
        var tr=k.d.getTransformation();
        var want=new org.joml.Quaternionf().rotationY((float)Math.toRadians(-l.getYaw()));
        if(tr.getLeftRotation().equals(want,.001f)&&Math.abs(tr.getScale().x-k.size)<.001f&&tr.getRightRotation().w<.5f)continue;
        tr.getLeftRotation().set(want);
        tr.getScale().set(k.size);tr.getTranslation().set(0,0,0);tr.getRightRotation().rotationY((float)Math.PI);
        k.d.setInterpolationDelay(0);k.d.setTransformation(tr);
    }
 }
 void clear(){for(Look k:looks.values())k.d.remove();looks.clear();}
}
