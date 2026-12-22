package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import static org.bukkit.Material.*;

/** Living groves: around each of the seven discovery sites a signature effect:
 *  fireflies in the woods, honey drips, glowing spore pulses, crystal shimmer, aurora ribbons over Frostpeak,
 *  falling stars at Moonfall and lantern flickers over Lilywater. */
final class Themes {
 final Hop h;
 Themes(Hop h){this.h=h;}
 static final int RADIUS=48;
 int grove(Player p){
    Location l=p.getLocation();
    for(int g=0;g<7;g++){int[] s=Wilds.sites[g];if(Math.hypot(l.getX()-s[0],l.getZ()-s[1])<RADIUS+24)return g;}
    return -1;
 }
 /** Blocks stay still (no colour cycling outside the arcade); the magic is soft particles that
  *  drift around each player: a grove's signature near its site, and a gentle biome ambience
  *  everywhere else on the island, a little brighter at night. */
 void tick(){
    if(h.t%5!=0)return;
    boolean night=h.w.getTime()>12800&&h.w.getTime()<23200;
    for(Player p:h.users.keySet()){
        Hop.Run r=h.users.get(p);
        if(p.getWorld()!=h.w||r==null||r.match!=null||r.flat||r.mirror||r.home!=null)continue;
        Location l=p.getLocation();if(Wilds.shore(l.getBlockX(),l.getBlockZ())<0)continue;
        int g=grove(p);
        if(g>=0)signature(g,p);
        else if(h.t%10==0)ambience(Wilds.area(l.getBlockX(),l.getBlockZ()),p,night);
    }
 }
 void ambience(int area,Player p,boolean night){
    Location l=p.getLocation().add(0,2.5,0);
    switch(area){
        case 0->{p.spawnParticle(Particle.CHERRY_LEAVES,l.clone().add(0,4,0),2,8,2,8,0);p.spawnParticle(Particle.FIREFLY,l,night?5:2,8,2,8,0);}
        case 1->{p.spawnParticle(Particle.WAX_ON,l,2,8,2,8,0);p.spawnParticle(Particle.DUST,l,2,8,2,8,0,new Particle.DustOptions(Color.fromRGB(255,214,110),1.1f));}
        case 2->p.spawnParticle(Particle.SPORE_BLOSSOM_AIR,l,night?6:3,8,2,8,0);
        case 3->{p.spawnParticle(Particle.DUST,l,3,8,2,8,0,new Particle.DustOptions(Color.fromRGB(196,140,255),1.1f));if(night)p.spawnParticle(Particle.END_ROD,l,1,8,2,8,0);}
        case 4->p.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,4,0),4,8,2,8,.01);
        case 5->{p.spawnParticle(Particle.REVERSE_PORTAL,l,2,8,1.5,8,.01);if(night)p.spawnParticle(Particle.END_ROD,l,1,8,2,8,0);}
        default->p.spawnParticle(Particle.GLOW,l,night?4:2,8,1.5,8,0);
    }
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
