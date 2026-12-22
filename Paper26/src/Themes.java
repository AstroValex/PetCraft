package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import static org.bukkit.Material.*;

/** Living groves: around each of the seven discovery sites, trees, caps, crystals and ice gently animate
 *  in that grove's own style (client-side only, nothing in the world changes), plus a signature effect:
 *  fireflies in the woods, honey drips, glowing spore pulses, crystal shimmer, aurora ribbons over Frostpeak,
 *  falling stars at Moonfall and lantern flickers over Lilywater. */
final class Themes {
 final Hop h;
 Themes(Hop h){this.h=h;}
 static final int RADIUS=48;
 // leaf palettes per grove (Whispering Woods, Honeyveil, Mushroom Glen, Crystal Depths, Frostpeak, Moonfall, Lilywater)
 static final Material[][] LEAVES={
    {OAK_LEAVES,AZALEA_LEAVES,FLOWERING_AZALEA_LEAVES,AZALEA_LEAVES},
    {OAK_LEAVES,ACACIA_LEAVES,OAK_LEAVES,OCHRE_FROGLIGHT},
    {DARK_OAK_LEAVES,SHROOMLIGHT,DARK_OAK_LEAVES,MANGROVE_LEAVES},
    {CHERRY_LEAVES,PURPLE_STAINED_GLASS,MAGENTA_STAINED_GLASS,CHERRY_LEAVES},
    {SPRUCE_LEAVES,SNOW_BLOCK,SPRUCE_LEAVES,POWDER_SNOW},
    {PALE_OAK_LEAVES,CHERRY_LEAVES,PALE_OAK_LEAVES,PEARLESCENT_FROGLIGHT},
    {JUNGLE_LEAVES,MANGROVE_LEAVES,AZALEA_LEAVES,VERDANT_FROGLIGHT}};
 static final Material[] SHROOM={RED_MUSHROOM_BLOCK,SHROOMLIGHT,RED_MUSHROOM_BLOCK,RED_MUSHROOM_BLOCK};
 static final Material[] CRYSTAL={AMETHYST_BLOCK,PURPLE_STAINED_GLASS,LIGHT_BLUE_STAINED_GLASS,MAGENTA_STAINED_GLASS,AMETHYST_BLOCK};
 static final Material[] FROST={PACKED_ICE,Material.ICE,BLUE_ICE,PACKED_ICE};
 final List<List<BlockState>> states=new ArrayList<>();
 final List<List<double[]>> info=new ArrayList<>();     // phase, kind (0 leaf,1 shroom,2 crystal,3 ice)
 final boolean[] scanned=new boolean[7];
 final Map<Material,BlockData> data=new EnumMap<>(Material.class);
 BlockData of(Material m){return data.computeIfAbsent(m,Material::createBlockData);}
 {for(int i=0;i<7;i++){states.add(new ArrayList<>());info.add(new ArrayList<>());}}

 int kind(Material m){
    String n=m.name();
    if(n.endsWith("_LEAVES"))return 0;
    if(m==RED_MUSHROOM_BLOCK||m==BROWN_MUSHROOM_BLOCK)return 1;
    if(m==AMETHYST_BLOCK||m==BUDDING_AMETHYST||m==CALCITE&&false||n.endsWith("STAINED_GLASS"))return 2;
    if(m==Material.ICE||m==PACKED_ICE||m==BLUE_ICE)return 3;
    return -1;
 }
 void scan(int g){
    scanned[g]=true;
    int[] s=Wilds.sites[g];List<BlockState> st=states.get(g);List<double[]> in=info.get(g);
    Random rng=new Random(g*977L);
    for(int x=s[0]-RADIUS;x<=s[0]+RADIUS;x++)for(int z=s[1]-RADIUS;z<=s[1]+RADIUS;z++){
        if(Math.hypot(x-s[0],z-s[1])>RADIUS)continue;
        int top=h.w.getHighestBlockYAt(x,z);
        for(int y=top;y>top-14&&y>60;y--){
            Block b=h.w.getBlockAt(x,y,z);int k=kind(b.getType());
            if(k<0)continue;
            if(k==0&&rng.nextInt(3)!=0)continue;          // a third of the leaves is plenty
            st.add(b.getState());
            double phase=Math.hypot(x-s[0],z-s[1])*.35+y*.2+rng.nextDouble()*1.5;
            in.add(new double[]{phase,k});
            if(st.size()>2600)return;
        }
    }
 }
 int grove(Player p){
    Location l=p.getLocation();
    for(int g=0;g<7;g++){int[] s=Wilds.sites[g];if(Math.hypot(l.getX()-s[0],l.getZ()-s[1])<RADIUS+24)return g;}
    return -1;
 }
 void tick(){
    if(h.t%5!=0)return;
    Map<Integer,List<Player>> by=new HashMap<>();
    for(Player p:h.users.keySet()){
        Hop.Run r=h.users.get(p);
        if(p.getWorld()!=h.w||r==null||r.match!=null||r.flat||r.mirror)continue;
        int g=grove(p);if(g>=0)by.computeIfAbsent(g,k->new ArrayList<>()).add(p);
    }
    for(var e:by.entrySet()){
        int g=e.getKey();if(!scanned[g])scan(g);
        if(h.t%10==0)animate(g,e.getValue());
        for(Player p:e.getValue())signature(g,p);
    }
 }
 void animate(int g,List<Player> crowd){
    List<BlockState> st=states.get(g);if(st.isEmpty())return;
    List<double[]> in=info.get(g);double t=h.t*.05;
    for(int i=0;i<st.size();i++){
        double[] q=in.get(i);double wave=Math.sin(t-q[0]);
        Material m=switch((int)q[1]){
            case 0->LEAVES[g][wave>.93?3:wave>.55?2:wave>-.3?0:1];
            case 1->SHROOM[wave>.8?1:0];
            case 2->CRYSTAL[Math.floorMod((int)Math.floor(t*.6+q[0]),CRYSTAL.length)];
            default->FROST[wave>.9?2:wave>.2?0:1];
        };
        st.get(i).setBlockData(of(m));
    }
    for(Player p:crowd)p.sendBlockChanges(st);
 }
 void signature(int g,Player p){
    Location l=p.getLocation();double t=h.t;
    switch(g){
        case 0->{ // fireflies drifting between the trees
            p.spawnParticle(Particle.FIREFLY,l.clone().add(0,2,0),4,7,2.5,7,0);
        }
        case 1->{ // honey drips and golden motes
            p.spawnParticle(Particle.DRIPPING_HONEY,l.clone().add(0,6,0),3,6,1.5,6,0);
            p.spawnParticle(Particle.WAX_ON,l.clone().add(0,2,0),3,5,1.5,5,0);
        }
        case 2->{ // spore pulses
            p.spawnParticle(Particle.SPORE_BLOSSOM_AIR,l.clone().add(0,3,0),6,7,2,7,0);
            if(h.t%40==0)p.spawnParticle(Particle.DUST_COLOR_TRANSITION,l.clone().add(0,1,0),40,6,1,6,0,new Particle.DustTransition(Color.fromRGB(255,90,90),Color.fromRGB(255,220,140),1.4f));
        }
        case 3->{ // crystal shimmer
            p.spawnParticle(Particle.END_ROD,l.clone().add(0,2,0),2,6,2,6,0);
            p.spawnParticle(Particle.DUST,l.clone().add(0,2,0),4,6,2,6,0,new Particle.DustOptions(Color.fromRGB(190,120,255),1.2f));
        }
        case 4->{ // aurora ribbons across the sky
            if(h.t%10==0)for(int k=0;k<26;k++){
                double a=k*.25+t*.01;
                Location q=l.clone().add(-26+k*2,18+Math.sin(a*1.3)*2.2,14+Math.sin(a)*6);
                Color c=k%3==0?Color.fromRGB(90,255,170):k%3==1?Color.fromRGB(80,200,255):Color.fromRGB(170,110,255);
                p.spawnParticle(Particle.DUST,q,3,.4,.9,.2,0,new Particle.DustOptions(c,2.6f));
            }
            p.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,4,0),4,7,2,7,.01);
        }
        case 5->{ // shooting stars
            if(h.t%15==0){Location s=l.clone().add(Math.random()*40-20,22+Math.random()*6,Math.random()*40-20);
                for(int k=0;k<8;k++)p.spawnParticle(Particle.END_ROD,s.clone().add(k*.6,-k*.35,k*.3),1,0,0,0,0);
                p.spawnParticle(Particle.FIREWORK,s,2,.1,.1,.1,.02);}
            p.spawnParticle(Particle.REVERSE_PORTAL,l.clone().add(0,1.5,0),3,5,1,5,.01);
        }
        default->{ // lantern glow over the water
            p.spawnParticle(Particle.GLOW,l.clone().add(0,1.5,0),4,7,1.2,7,0);
            if(h.t%20==0)p.spawnParticle(Particle.FIREFLY,l.clone().add(0,1,0),6,6,1,6,0);
        }
    }
 }
}
