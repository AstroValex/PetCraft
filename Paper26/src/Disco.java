package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import static org.bukkit.Material.*;

/** The terrace dance floor. A full band that never stops (kick, snare, hats, bass, lead, arps),
 *  a new song every half minute or whenever someone taps the mixer, and a floor that recolors on
 *  every beat in rings, pinwheels, spirals, checkers and sparkles, with lasers and a mirror ball. */
final class Disco {
 final Commons c;final Hop h;
 Disco(Commons c){this.c=c;this.h=c.h;}
 static final Material[] PALETTE={RED_CONCRETE,ORANGE_CONCRETE,YELLOW_CONCRETE,LIME_CONCRETE,CYAN_CONCRETE,
    LIGHT_BLUE_CONCRETE,BLUE_CONCRETE,PURPLE_CONCRETE,MAGENTA_CONCRETE,PINK_CONCRETE};
 static final Material[] LAMPS={SEA_LANTERN,PEARLESCENT_FROGLIGHT,VERDANT_FROGLIGHT,OCHRE_FROGLIGHT,SHROOMLIGHT,GLOWSTONE};
 static final Color[] RGB={Color.fromRGB(0xff3b3b),Color.fromRGB(0xff9a1f),Color.fromRGB(0xffe53b),Color.fromRGB(0x7dff3b),Color.fromRGB(0x2bf0ff),
    Color.fromRGB(0x5fb4ff),Color.fromRGB(0x3b5bff),Color.fromRGB(0xa23bff),Color.fromRGB(0xff3bd8),Color.fromRGB(0xff8fc8)};
 static final String[] MODES={"Rings","Pinwheel","Spiral","Checker","Sparkle","Wave"};
 final List<BlockState> tiles=new ArrayList<>();
 final List<Boolean> lamp=new ArrayList<>();
 final List<double[]> polar=new ArrayList<>();
 final List<BlockState> speakers=new ArrayList<>();
 final Map<Material,BlockData> data=new EnumMap<>(Material.class);
 int beatNo=-1;
 static boolean floorBlock(Material m){
    String n=m.name();
    return n.endsWith("_CONCRETE")||m==SEA_LANTERN||n.endsWith("_FROGLIGHT")||m==SHROOMLIGHT||m==GLOWSTONE;
 }
 BlockData of(Material m){return data.computeIfAbsent(m,Material::createBlockData);}
 void scan(){
    tiles.clear();lamp.clear();polar.clear();speakers.clear();
    for(int x=-17;x<=17;x++)for(int z=-17;z<=17;z++){
        int d=x*x+z*z;
        boolean ring=d>=81&&d<=300,booth=x>=-3&&x<=3&&z>=11&&z<=15;
        if(!ring&&!booth)continue;
        var b=h.w.getBlockAt(x,119,z);Material m=b.getType();
        if(!floorBlock(m)||!b.getRelative(0,1,0).getType().isAir())continue;
        tiles.add(b.getState());
        lamp.add(m==SEA_LANTERN||m.name().endsWith("_FROGLIGHT")||m==SHROOMLIGHT||m==GLOWSTONE);
        polar.add(new double[]{Math.atan2(z-12,x)/(2*Math.PI)+.5,Math.hypot(x,z-12),x,z});
    }
    for(int x:new int[]{-2,2})speakers.add(h.w.getBlockAt(x,123,10).getState());
 }
 List<Player> dancers(){
    List<Player> out=new ArrayList<>();
    for(Player p:h.users.keySet())if(p.getWorld()==h.w&&Commons.onFloor(p.getLocation(),120)&&c.ready(p)&&!h.users.get(p).flat)out.add(p);
    return out;
 }
 /** Switch to the next song. Tapped = a person hit the mixer, so make some noise about it. */
 void next(boolean tapped){
    c.track=(c.track+1)%Nest.melodies.length;c.start=h.t+1;beatNo=-1;
    for(Player p:dancers()){
        p.sendTitle("§d♫ "+Hop.songs[c.track],tapped?"§fDJ "+p.getName()+" on the decks!":"§7Next track",2,30,8);
        p.playSound(p.getLocation(),Sound.ENTITY_FIREWORK_ROCKET_TWINKLE,SoundCategory.RECORDS,1f,1.2f);
        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,SoundCategory.RECORDS,1f,2f);
        p.spawnParticle(Particle.FIREWORK,h.at(0,22,11),60,.6,.6,.6,.15);
    }
 }
 static float pitch(int n){return Nest.pitch(Math.max(0,Math.min(24,n)));}
 void tick(){
    if(h.users.isEmpty())return;
    if(tiles.isEmpty()&&h.t%100==3)scan();
    int step=Nest.tempo[c.track],dt=h.t-c.start;
    if(dt<0)return;
    int beat=dt/step;
    if(beat>=128){next(false);return;}
    boolean onBeat=dt%step==0;
    List<Player> crowd=dancers();if(crowd.isEmpty())return;
    // Mirror ball and sweeping lasers run every other tick so the room never sits still.
    if(h.t%2==0)lights(crowd,beat,dt);
    if(!onBeat||beat==beatNo)return;
    beatNo=beat;
    band(crowd,beat);
    floor(crowd,beat);
 }
 void band(List<Player> crowd,int beat){
    int t=c.track,root=Nest.roots[beat/8%16],lead=Nest.melody(t,beat);
    for(Player p:crowd){
        Location l=p.getLocation();
        // drums: four on the floor with a snare backbeat and running hats
        if(beat%2==0)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASEDRUM,SoundCategory.RECORDS,1f,pitch(beat%16==14?3:1));
        if(beat%4==2)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_SNARE,SoundCategory.RECORDS,.85f,pitch(12));
        p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HAT,SoundCategory.RECORDS,beat%2==1?.6f:.35f,pitch(beat%2==1?18:14));
        if(beat%16>=14)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_SNARE,SoundCategory.RECORDS,.7f,pitch(14+beat%2*3));
        // pumping bass, octave bounce
        p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.RECORDS,1f,pitch(root+(beat%2==1?12:0)));
        if(beat%8==0)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO,SoundCategory.RECORDS,.7f,pitch(root+12));
        // lead and a chiptune double
        if(lead>=0){
            p.playSound(l,Sound.BLOCK_NOTE_BLOCK_PLING,SoundCategory.RECORDS,.9f,pitch(lead));
            p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BIT,SoundCategory.RECORDS,.45f,pitch(lead));
        }
        // sparkly arpeggio over the chord
        int arp=root+new int[]{12,16,19,24}[beat%4];
        p.playSound(l,beat/32%2==0?Sound.BLOCK_NOTE_BLOCK_BELL:Sound.BLOCK_NOTE_BLOCK_CHIME,SoundCategory.RECORDS,.35f,pitch(arp));
        if(beat%32==0&&beat>0){
            p.playSound(l,Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST,SoundCategory.RECORDS,.9f,1f);
            p.playSound(l,Sound.ENTITY_FIREWORK_ROCKET_TWINKLE,SoundCategory.RECORDS,.8f,1f);
        }
        if(beat%4==0)p.spawnParticle(Particle.NOTE,h.at(0,21.2,10),3,.8,.2,.2,1);
    }
 }
 /** Recolor the whole floor on every beat. The pattern changes every 32 beats. */
 void floor(List<Player> crowd,int beat){
    if(tiles.isEmpty())return;
    int mode=(beat/32+c.track)%MODES.length;
    boolean drop=beat%32==0&&beat>0;
    for(int i=0;i<tiles.size();i++){
        double[] q=polar.get(i);double a=q[0],r=q[1];int x=(int)q[2],z=(int)q[3];
        int idx=switch(mode){
            case 0->(int)Math.floor(r*.7-beat*.5);
            case 1->(int)Math.floor(a*10+beat*.5);
            case 2->(int)Math.floor(a*10+r*.55-beat*.6);
            case 3->((x+z)&1)*5+beat/2;
            case 4->Math.floorMod((x*73856093)^(z*19349663)^(beat*83492791),10);
            default->(int)Math.floor(x*.35+Math.sin(z*.4+beat*.35)*2.5+beat*.3);
        };
        Material m;
        if(lamp.get(i))m=drop||Math.floorMod(idx+beat,3)!=0?LAMPS[Math.floorMod(idx,LAMPS.length)]:BLACK_CONCRETE;
        else m=drop?WHITE_CONCRETE:PALETTE[Math.floorMod(idx,PALETTE.length)];
        tiles.get(i).setBlockData(of(m));
    }
    for(int s=0;s<speakers.size();s++)speakers.get(s).setBlockData(of(LAMPS[Math.floorMod(beat+s*2,LAMPS.length)]));
    List<BlockState> all=new ArrayList<>(tiles);all.addAll(speakers);
    for(Player p:crowd){
        p.sendBlockChanges(all);
        if(drop)p.spawnParticle(Particle.FIREWORK,h.at(0,23,13),80,4,1.5,3,.12);
    }
 }
 void lights(List<Player> crowd,int beat,int dt){
    double spin=h.t*.09;
    Location ball=h.at(0,24.6,14.5);
    for(Player p:crowd){
        // mirror ball: a turning shell of glints, throwing colored spots across the room
        for(int k=0;k<10;k++){
            double a=spin+k*Math.PI/5,e=Math.sin(k*1.7+spin*.5)*.6;
            Location q=ball.clone().add(Math.cos(a)*.45,e*.45,Math.sin(a)*.45);
            p.spawnParticle(Particle.END_ROD,q,0,0,0,0,0);
        }
        Color col=RGB[Math.floorMod(beat/2+c.track,RGB.length)],alt=RGB[Math.floorMod(beat/2+c.track+5,RGB.length)];
        for(int k=0;k<6;k++){
            double a=spin*1.6+k*Math.PI/3;
            for(int j=2;j<=9;j+=1){
                Location q=ball.clone().add(Math.cos(a)*j*.75,-j*.42,Math.sin(a)*j*.75);
                p.spawnParticle(Particle.DUST,q,1,0,0,0,0,new Particle.DustOptions(k%2==0?col:alt,1.1f));
            }
        }
        // two lasers from the speakers, crossing over the crowd
        for(int s:new int[]{-1,1}){
            double sweep=Math.sin(h.t*.07*s)*6;
            Location from=h.at(s*2,23.5,10.5);
            for(int j=1;j<=12;j++){
                double f=j/12.;
                Location q=from.clone().add((sweep-s*2)*f,-3.2*f,6*f);
                p.spawnParticle(Particle.DUST,q,1,0,0,0,0,new Particle.DustOptions(s<0?alt:col,.9f));
            }
        }
        if(dt%(Nest.tempo[c.track]*4)==0)p.spawnParticle(Particle.DUST_COLOR_TRANSITION,h.at(0,21,12),24,5,.4,4,0,
            new Particle.DustTransition(col,alt,1.6f));
    }
 }
}
