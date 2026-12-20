package hop;
import org.bukkit.Material;
import org.bukkit.generator.ChunkGenerator;
import static org.bukkit.Material.*;
/** Original celestial garden arena, with eight independent loot shrines. */
final class BrawlArena {
 static final int BASE=-27200,STRIDE=192;
 static final int[][] CHESTS={{0,-12},{9,-9},{12,0},{9,9},{0,12},{-9,9},{-12,0},{-9,-9}};
 static int center(int slot){return BASE-STRIDE*slot;}
 static int radius(int elapsed){return Math.max(5,19-Math.max(0,elapsed-400)/400*3);}
 static boolean chest(int x,int z){for(int[] a:CHESTS)if(a[0]==x&&a[1]==z)return true;return false;}
 static Material floor(int x,int z){
    double r=Math.hypot(x,z);
    if(r>20.5)return AIR;
    if(r>19.2||r<3.2)return POLISHED_BLACKSTONE_BRICKS;
    if((Math.abs(x)<=1||Math.abs(z)<=1)&&r<17)return CALCITE;
    if(Math.abs(r-10)<.7||Math.abs(r-15)<.65)return OXIDIZED_COPPER;
    return Math.floorMod(x*31+z*17,9)==0?MOSS_BLOCK:SMOOTH_STONE;
 }
 static Material at(int x,int y,int z){
    double r=Math.hypot(x,z);
    if(y==-3||y==-2)return r<19?DEEPSLATE_BRICKS:AIR;
    if(y==-1)return floor(x,z);
    if(y==0&&chest(x,z))return CHEST;
    if(r>20.5&&r<22){
        if(y==0)return POLISHED_BLACKSTONE_BRICKS;
        if(y==1&&Math.floorMod(x+z,3)==0)return AMETHYST_BLOCK;
        if(y==1)return TINTED_GLASS;
        if(y==2&&Math.floorMod(x*3+z,11)==0)return SEA_LANTERN;
    }
    // Symmetric ruined columns provide cover; open lanes between them.
    for(int sx:new int[]{-1,1})for(int sz:new int[]{-1,1}){
        int dx=Math.abs(x-sx*6),dz=Math.abs(z-sz*6);
        if(dx<=1&&dz<=1&&y==0)return POLISHED_BLACKSTONE;
        if(dx==0&&dz==0&&y>=1&&y<=3)return y==3?AMETHYST_BLOCK:TUFF_BRICKS;
        int a=Math.abs(x-sx*15),b=Math.abs(z-sz*4);
        if(a==0&&b==0&&y>=0&&y<=2)return y==2?SEA_LANTERN:CHISELED_TUFF;
    }
    // A suspended spectator pavilion (eliminated players cannot rejoin combat).
    if(y==12&&Math.abs(x)<=3&&Math.abs(z)<=3)return TINTED_GLASS;
    if(y==13&&Math.max(Math.abs(x),Math.abs(z))==3)return GLASS;
    return AIR;
 }
 static boolean generate(int x0,int z0,ChunkGenerator.ChunkData out){
    if(x0>BASE+STRIDE/2||x0<center(7)-STRIDE/2)return false;
    int slot=Math.floorDiv(BASE-(x0+8)+STRIDE/2,STRIDE);if(slot<0||slot>7)return true;
    if(z0>23||z0+15< -23)return true;
    int cx=center(slot);
    for(int i=0;i<16;i++)for(int j=0;j<16;j++){
        int x=x0+i-cx,z=z0+j;if(Math.abs(x)>23||Math.abs(z)>23)continue;
        for(int y=-3;y<=13;y++){Material m=at(x,y,z);if(m!=AIR)out.setBlock(i,100+y,j,m);}
    }
    return true;
 }
}
