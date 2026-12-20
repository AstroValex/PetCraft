package hop;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import org.bukkit.Bukkit;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator;

/** Big Room by PocketPinas Staff Team, shared by Lentou (user-supplied Java conversion, used with permission).
 * Original blocks and orientation are preserved; PetCraft adds climb routes and a basket.
 * A compact palette + gzip block volume keeps the map's eight match instances lightweight. */
final class LentouRoom {
 static final int R=70,W=141,H=90,BASE_X=-24000,STRIDE=192,BASKET_X=4,BASKET_Z=21;
 static final String[] PALETTE={
    "minecraft:air",
    "minecraft:bedrock",
    "minecraft:dirt",
    "minecraft:grass_block[snowy=false]",
    "minecraft:bricks",
    "minecraft:white_concrete",
    "minecraft:coarse_dirt",
    "minecraft:light_gray_stained_glass",
    "minecraft:diamond_block",
    "minecraft:cyan_terracotta",
    "minecraft:stone_bricks",
    "minecraft:oak_planks",
    "minecraft:lime_terracotta",
    "minecraft:green_terracotta",
    "minecraft:cyan_concrete",
    "minecraft:light_blue_concrete",
    "minecraft:light_blue_concrete_powder",
    "minecraft:light_blue_wool",
    "minecraft:quartz_block",
    "minecraft:light_gray_concrete",
    "minecraft:birch_planks",
    "minecraft:red_wool",
    "minecraft:white_wool",
    "minecraft:spruce_planks",
    "minecraft:gray_concrete",
    "minecraft:iron_block",
    "minecraft:white_stained_glass",
    "minecraft:light_blue_stained_glass",
    "minecraft:cyan_stained_glass",
    "minecraft:blue_stained_glass",
    "minecraft:glass",
    "minecraft:quartz_stairs[facing=west,half=bottom,waterlogged=false]",
    "minecraft:quartz_slab[type=bottom,waterlogged=false]",
    "minecraft:quartz_stairs[facing=south,half=bottom,waterlogged=false]",
    "minecraft:quartz_stairs[facing=south,half=top,waterlogged=false]",
    "minecraft:yellow_stained_glass",
    "minecraft:quartz_stairs[facing=east,half=bottom,waterlogged=false]",
    "minecraft:quartz_stairs[facing=north,half=bottom,waterlogged=false]",
    "minecraft:quartz_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:quartz_stairs[facing=east,half=bottom,shape=outer_right,waterlogged=false]",
    "minecraft:quartz_stairs[facing=south,half=bottom,shape=outer_right,waterlogged=false]",
    "minecraft:quartz_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:quartz_stairs[facing=north,half=bottom,shape=outer_right,waterlogged=false]",
    "minecraft:quartz_stairs[facing=west,half=bottom,shape=outer_right,waterlogged=false]",
    "minecraft:quartz_stairs[facing=south,half=top,shape=straight,waterlogged=false]",
    "minecraft:quartz_stairs[facing=north,half=top,waterlogged=false]",
    "minecraft:quartz_stairs[facing=north,half=top,shape=straight,waterlogged=false]",
    "minecraft:quartz_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:dark_oak_planks",
    "minecraft:yellow_concrete",
    "minecraft:red_concrete",
    "minecraft:blue_concrete",
    "minecraft:barrier",
    "minecraft:brown_mushroom_block[down=true,east=true,north=true,south=true,up=true,west=true]",
    "minecraft:quartz_stairs[facing=south,half=bottom,shape=outer_left,waterlogged=false]",
    "minecraft:quartz_stairs[facing=west,half=bottom,shape=outer_left,waterlogged=false]",
    "minecraft:quartz_stairs[facing=east,half=bottom,shape=outer_left,waterlogged=false]",
    "minecraft:quartz_stairs[facing=north,half=bottom,shape=outer_left,waterlogged=false]",
    "minecraft:oak_stairs[facing=east,half=top,waterlogged=false]",
    "minecraft:oak_slab[type=top,waterlogged=false]",
    "minecraft:oak_stairs[facing=west,half=top,waterlogged=false]",
    "minecraft:black_concrete",
    "minecraft:oak_stairs[facing=east,half=top,shape=straight,waterlogged=false]",
    "minecraft:oak_stairs[facing=west,half=top,shape=straight,waterlogged=false]",
    "minecraft:quartz_slab[type=top,waterlogged=false]",
    "minecraft:light_blue_terracotta",
    "minecraft:green_wool",
    "minecraft:smooth_sandstone_slab[type=bottom,waterlogged=false]",
    "minecraft:smooth_sandstone_slab[type=double,waterlogged=false]",
    "minecraft:smooth_sandstone_slab[type=top,waterlogged=false]",
    "minecraft:brown_wool",
    "minecraft:quartz_stairs[facing=west,half=top,waterlogged=false]",
    "minecraft:quartz_stairs[facing=west,half=top,shape=straight,waterlogged=false]",
    "minecraft:sea_lantern",
    "minecraft:red_carpet",
    "minecraft:brown_stained_glass",
    "minecraft:white_terracotta",
    "minecraft:spruce_slab[type=bottom,waterlogged=false]",
    "minecraft:dark_oak_stairs[facing=west,half=top,waterlogged=false]",
    "minecraft:dark_oak_stairs[facing=west,half=top,shape=straight,waterlogged=false]",
    "minecraft:brown_concrete",
    "minecraft:dark_oak_stairs[facing=west,half=bottom,waterlogged=false]",
    "minecraft:dark_oak_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:dark_oak_stairs[facing=east,half=top,waterlogged=false]",
    "minecraft:dark_oak_stairs[facing=east,half=top,shape=straight,waterlogged=false]",
    "minecraft:dark_oak_slab[type=bottom,waterlogged=false]",
    "minecraft:dark_oak_stairs[facing=east,half=bottom,waterlogged=false]",
    "minecraft:dark_oak_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=south,half=top,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=east,half=top,waterlogged=false]",
    "minecraft:stone_brick_slab[type=top,waterlogged=false]",
    "minecraft:diorite_wall[east=low,north=low,south=low,up=false,waterlogged=false,west=low]",
    "minecraft:stone_brick_stairs[facing=south,half=top,shape=outer_left,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=south,half=top,shape=straight,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=east,half=top,shape=straight,waterlogged=false]",
    "minecraft:oak_stairs[facing=south,half=top,waterlogged=false]",
    "minecraft:oak_stairs[facing=north,half=top,waterlogged=false]",
    "minecraft:oak_slab[type=double,waterlogged=false]",
    "minecraft:green_concrete",
    "minecraft:yellow_terracotta",
    "minecraft:oak_stairs[facing=south,half=top,shape=straight,waterlogged=false]",
    "minecraft:oak_stairs[facing=north,half=top,shape=straight,waterlogged=false]",
    "minecraft:lime_concrete",
    "minecraft:quartz_stairs[facing=east,half=top,waterlogged=false]",
    "minecraft:pink_terracotta",
    "minecraft:quartz_stairs[facing=east,half=top,shape=straight,waterlogged=false]",
    "minecraft:orange_concrete",
    "minecraft:stone_brick_stairs[facing=west,half=top,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=west,half=top,shape=outer_left,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=west,half=top,shape=straight,waterlogged=false]",
    "minecraft:quartz_pillar[axis=y]",
    "minecraft:spruce_stairs[facing=south,half=top,waterlogged=false]",
    "minecraft:spruce_stairs[facing=south,half=bottom,waterlogged=false]",
    "minecraft:spruce_stairs[facing=north,half=top,waterlogged=false]",
    "minecraft:spruce_stairs[facing=north,half=bottom,waterlogged=false]",
    "minecraft:spruce_stairs[facing=south,half=top,shape=straight,waterlogged=false]",
    "minecraft:spruce_stairs[facing=north,half=top,shape=straight,waterlogged=false]",
    "minecraft:spruce_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:spruce_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:birch_fence[waterlogged=false]",
    "minecraft:quartz_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:birch_fence[east=true,north=false,south=false,waterlogged=false,west=false]",
    "minecraft:yellow_wool",
    "minecraft:stone_brick_slab[type=double,waterlogged=false]",
    "minecraft:stone_brick_slab[type=bottom,waterlogged=false]",
    "minecraft:magenta_concrete",
    "minecraft:quartz_slab[type=double,waterlogged=false]",
    "minecraft:black_stained_glass",
    "minecraft:dark_oak_slab[type=top,waterlogged=false]",
    "minecraft:stone_button[face=wall,facing=north,powered=false]",
    "minecraft:stone_brick_stairs[facing=east,half=bottom,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=west,half=bottom,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=north,half=top,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=north,half=top,shape=outer_right,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=north,half=top,shape=straight,waterlogged=false]",
    "minecraft:spruce_stairs[facing=east,half=bottom,waterlogged=false]",
    "minecraft:spruce_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:dark_oak_slab[type=double,waterlogged=false]",
    "minecraft:spruce_stairs[facing=east,half=top,waterlogged=false]",
    "minecraft:spruce_stairs[facing=east,half=top,shape=straight,waterlogged=false]",
    "minecraft:stone_brick_stairs[facing=north,half=top,shape=outer_left,waterlogged=false]",
    "minecraft:smooth_stone_slab[type=bottom,waterlogged=false]",
    "minecraft:birch_stairs[facing=east,half=top,waterlogged=false]",
    "minecraft:birch_stairs[facing=east,half=bottom,waterlogged=false]",
    "minecraft:birch_stairs[facing=west,half=top,waterlogged=false]",
    "minecraft:birch_stairs[facing=west,half=bottom,waterlogged=false]",
    "minecraft:birch_stairs[facing=east,half=top,shape=straight,waterlogged=false]",
    "minecraft:birch_stairs[facing=west,half=top,shape=straight,waterlogged=false]",
    "minecraft:birch_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:birch_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]",
    "minecraft:spruce_slab[type=double,waterlogged=false]",
    "minecraft:terracotta",
    "minecraft:stripped_spruce_log[axis=y]",
    "minecraft:ladder[facing=north,waterlogged=false]",
    "minecraft:ladder[facing=west,waterlogged=false]",
    "minecraft:bamboo_mosaic",
    "minecraft:stripped_spruce_wood",
    "minecraft:stripped_oak_wood",
    "minecraft:light[level=15,waterlogged=false]" };
 static final String DATA=
    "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" +
    "WHvGqS3UFmVlYGBgYGBgYGBgYGCaY0S3YGCSYTY+GA4j1AYDAwMDAwMDA7PLGCPUBgMDAwMDAwMDEwsTK9R22P80wPR+RGB2EvPN3SfSf+gwwcDAwLgdOEww" +
    "MDAwbgduBzAwMDBuB24HMOPD/JGV2QdMb52rXcPkvR04TKPAuALDNMX0liNrg+ktlTn6lfHqYCSYhAWwzlfgntJo+VfG7QBm7zFuBzAwMDAwbgcwMDAwQTDJ" +
    "O1ddbgd3mAC3g+wrAxMeE+krv4TaYGBgYGBgYGBgdhljhNpgYGBgYGBgYGBiYYTaCv+NEgYGBgYGBgYGBgYGBgYGBgYGJjfm9epkxtR/DwYGpg3mj6wMDAwM" +
    "jCuww9QfJk2OzMrYwDCuwDAwMPdhIr1zdc/AwMDAwMDAwMDAwBSiWzAwvWOE2nzpIgwMDAwMDAwMzDAYI9QGAwMDAwMDAwMTCyPUVvhvlDAwMDAwMDAwMDAw" +
    "MDAwMDAw+4j5F/9ydf59Tsy/Wnsb70/yYq6WBwYGBgYGBgYGBgYGBgYGBgZmvzGB3rn6D/9xdf5zTsx9AwMDAwMDAwMDAyPUBgOzoxihNl+6CAMDAwMDAwMD" +
    "MwzGCLXBwMDAwMDAwMDEwsQKtcXCPO17YGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYMaA8WVovnQRBgYGBgYG" +
    "BgZmGIwRaoOBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYGBgYF5eH7NysDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwOwXxgi1" +
    "wcDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDArGGMUBsMDAwMDAwMDAwM" +
    "DAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDMwaxgi1wcDAwMDAwMDAwMDAwMDAwMDAwMDA" +
    "wMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDArGGMUBsMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwM" +
    "DAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDMwaxgi1wcDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDA" +
    "wMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDArGGMUBsMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwM" +
    "DAwMDAwMDAwMDAwMDAwMDAwMDAwMDMwaxgi1wcDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDA" +
    "wMDAwMDAwMDAwMDArGGMUBsMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwM" +
    "DMwaxgi1wcDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDArGGMUBsMDAwM" +
    "DAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDMwaxgi1wcDAwMDAwMDAwMDAwMDA" +
    "wMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDArGGMUBsMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwM" +
    "DAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDMwaxgi1wcDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDA" +
    "wMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDArGGMUBsMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwM" +
    "DAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDMwaxgi1wcDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDA" +
    "wMDAwMDAwMDAwMDAwMDAwMDArGGMUBsMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwM" +
    "DAwMDAwMDMwaxgi1wcDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDArGGM" +
    "UBsMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDMwaxhhjjDHGGGOMMcYY" +
    "Y4wxxhhjjDHGGGOMMcYYY4zpNv5wujHGGGOMMcYYY4wxxhhjjDHGGNPr/Feqiozuak0bAA==";
 static byte[] decode(){
    try(var zip=new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(DATA)))){
        byte[] raw=zip.readAllBytes();
        if(raw.length!=W*W*H)throw new IOException("Incorrect Lentou room dimensions");
        return raw;
    }catch(IOException ex){throw new ExceptionInInitializerError(ex);}
 }
 static final byte[] VOLUME=decode();
 static int index(int x,int y,int z){
    return ((y+4)*W+z+R)*W+x+R;
 }
 static int state(int x,int y,int z){
    if(Math.abs(x)>R||Math.abs(z)>R||y< -4||y>=H-4)return 0;
    return Byte.toUnsignedInt(VOLUME[index(x,y,z)]);
 }
 static int center(int slot){return BASE_X-STRIDE*slot;}
 static int slot(int x){return Math.floorDiv(BASE_X-x+STRIDE/2,STRIDE);}
 static int cell(int x,int z){return Math.clamp(x,-R,R)*W+Math.clamp(z,-R,R)+R*W+R;}
 static int x(int cell){return cell/W-R;}
 static int z(int cell){return cell%W-R;}
 static int[] neighbors(int cell){
    return new int[]{x(cell)>-R?cell-W:-1,x(cell)<R?cell+W:-1,z(cell)>-R?cell-1:-1,z(cell)<R?cell+1:-1};
 }
 static boolean ground(int x,int z){
    if(Math.abs(x)>49||Math.abs(z)>49)return false;
    for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
      if(state(x+dx,-1,z+dz)==0||state(x+dx,0,z+dz)!=0||state(x+dx,1,z+dz)!=0)return false;
    return true;
 }
 // A vacuum stays on the floor; climbing is the players' advantage.
 static int[] reach(){
    int[] out=new int[W*W];Arrays.fill(out,-1);
    int origin=cell(4,33);
    if(!ground(4,33))throw new IllegalStateException("Vacuum starting lane is obstructed");
    int[] queue=new int[out.length];int end=1;queue[0]=origin;out[origin]=0;
    for(int i=0;i<end;i++)for(int c:neighbors(queue[i]))
        if(c>=0&&out[c]<0&&ground(x(c),z(c))){out[c]=out[queue[i]]+1;queue[end++]=c;}
    return out;
 }
 static final int[] REACH=reach();
 static int[] nearestCells(){
    int[] near=new int[W*W],queue=new int[near.length];Arrays.fill(near,-1);
    int n=0;for(int i=0;i<near.length;i++)if(REACH[i]>=0){near[i]=i;queue[n++]=i;}
    for(int i=0;i<n;i++)for(int c:neighbors(queue[i]))if(c>=0&&near[c]<0){near[c]=near[queue[i]];queue[n++]=c;}
    return near;
 }
 static final int[] NEAREST=nearestCells();
 static int nearest(int x,int z){return NEAREST[cell(x,z)];}
 static int[] distances(int goal){
    int[] costs=new int[W*W],queue=new int[costs.length];Arrays.fill(costs,-1);
    int n=1;queue[0]=goal;costs[goal]=0;
    for(int i=0;i<n;i++)for(int c:neighbors(queue[i]))if(c>=0&&REACH[c]>=0&&costs[c]<0){costs[c]=costs[queue[i]]+1;queue[n++]=c;}
    return costs;
 }
 static boolean inBasket(double x,double y,double z){
    return Math.abs(x-BASKET_X)<3.5&&Math.abs(z-BASKET_Z)<3.5&&y>=-.15&&y<=.85;
 }
 // NPCs navigate the same walkable furniture surfaces and ladders as players.
 static boolean open(int x,int y,int z){
    String p=PALETTE[state(x,y,z)];return p.equals("minecraft:air")||p.startsWith("minecraft:ladder")||p.startsWith("minecraft:light[");
 }
 static boolean walkable(int x,int y,int z){
    return !open(x,y-1,z)&&open(x,y,z)&&open(x,y+1,z);
 }
 static List<int[]> floorPath(int sx,int sz,int tx,int tz,int y){
    int from=cell(sx,sz),to=cell(tx,tz);
    int[] parent=new int[W*W],q=new int[W*W];Arrays.fill(parent,-1);
    parent[from]=from;q[0]=from;int n=1;
    for(int i=0;i<n&&parent[to]<0;i++)for(int k:neighbors(q[i]))
        if(k>=0&&parent[k]<0&&walkable(x(k),y,z(k))){parent[k]=q[i];q[n++]=k;}
    if(parent[to]<0)throw new IllegalStateException("No cookie route "+sx+","+sz+" to "+tx+","+tz+" height "+y);
    List<int[]> out=new ArrayList<>();for(int k=to;k!=from;k=parent[k])out.add(new int[]{x(k),y,z(k)});
    Collections.reverse(out);return out;
 }
 static List<int[]> cookiePath(int[] spot,boolean returning,int sx,int sz){
    int x=spot[0],z=spot[1],y=spot[2];
    int lx=x<0?(y==40?-46:-39):23,lz=x<0?(y==40?22:-19):(z<0?-14:26);
    int ex=x<0?(y==40?-46:-38):24,ez=x<0?(y==40?21:-19):lz;
    List<int[]> out=new ArrayList<>();
    if(!returning){
        out.addAll(floorPath(sx,sz,lx,lz,0));
        for(int k=1;k<=y;k++)out.add(new int[]{lx,k,lz});
        out.add(new int[]{ex,y,ez});out.addAll(floorPath(ex,ez,x,z,y));
    }else{
        out.addAll(floorPath(x,z,ex,ez,y));out.add(new int[]{lx,y,lz});
        for(int k=y-1;k>=0;k--)out.add(new int[]{lx,k,lz});
        out.addAll(floorPath(lx,lz,4,29,0));
        for(int k=1;k<=4;k++){out.add(new int[]{4,k,30-k});out.add(new int[]{4,k,29-k});}
        out.add(new int[]{4,4,23});out.add(new int[]{4,0,23});
    }
    return out;
 }
 static BlockData[] blocks(){
    BlockData[] result=new BlockData[PALETTE.length];
    for(int i=0;i<result.length;i++)result[i]=Bukkit.createBlockData(PALETTE[i]);
    return result;
 }
 static volatile BlockData[] blockData;
 static BlockData[] palette(){
    BlockData[] data=blockData;
    if(data==null)synchronized(LentouRoom.class){if(blockData==null)blockData=blocks();data=blockData;}
    return data;
 }
 static boolean generate(int x0,int z0,ChunkGenerator.ChunkData data){
    if(x0>BASE_X+STRIDE/2||x0<center(7)-STRIDE/2)return false;
    int slot=slot(x0+8);
    if(slot<0||slot>=8||z0>R||z0+15< -R)return true;
    int cx=center(slot);
    if(x0-cx>R||x0+15-cx< -R)return true;
    BlockData[] pal=palette();
    for(int i=0;i<16;i++)for(int j=0;j<16;j++){
        int x=x0+i-cx,z=z0+j;
        if(Math.abs(x)>R||Math.abs(z)>R)continue;
        for(int y=-4;y<H-4;y++){
            int id=state(x,y,z);if(id!=0)data.setBlock(i,100+y,j,pal[id]);
        }
    }
    return true;
 }
}
