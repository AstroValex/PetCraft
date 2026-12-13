"""Exercise the actual builder against an in-memory voxel grid, no server required."""
import hashlib, json, re, subprocess, zipfile, tempfile
from pathlib import Path
h=Path("src/Hop.java").read_text()
assert hashlib.sha1(Path("Heartwood-1.zip").read_bytes()).hexdigest() in h
with zipfile.ZipFile("Heartwood-1.zip") as z:
    for p in z.namelist():json.loads(z.read(p))
    for name in ("acorn","football","flower","vacuum","left","right","nightcap","book","feather","bundle"):
        assert 'assets/petcraft/items/'+name+'.json' in z.namelist()
    for species in 'rabbit cat fox chicken wolf pig frog'.split():
        for item in ('coat','shades'):
            name='assets/petcraft/models/item/'+item+'_'+species+'.json'
            assert json.loads(z.read(name))['elements']
    print('Pack references, geometry, metadata and SHA-1 passed')
# Standalone test of both production geometry methods. Substitute a bounded numeric
# ChunkData so a running Minecraft server is not required to exercise the generator.
world=Path("src/Wilds.java").read_text()
land=Path("src/Landscape.java").read_text()
world=world[world.index('final class Wilds'):].replace('extends ChunkGenerator ','')
world=world.replace('WorldInfo info','Object info').replace('HeightMap type','Object type')
land=land[land.index(' void lamp'):land.index(' void build()')]
s=world[:-2]+"""
 static class Builder {
    Wilds plan;
    void b(int x,int y,int z,Material m){plan.draw(x,y,z,m);}
    void box(int x,int y,int z,int a,int c,int d,Material m){for(int i=x;i<=a;i++)for(int j=y;j<=c;j++)for(int k=z;k<=d;k++)b(i,j,k,m);}
    void disc(int x,int y,int z,int r,Material m){for(int a=-r;a<=r;a++)for(int c=-r;c<=r;c++)if(a*a+c*c<=r*r+1)b(x+a,y,z+c,m);}
"""+land+"""
 }
"""
tokens=sorted(set(re.findall(r'\b[A-Z][A-Z_]+\b',s))-set(['EDGE','SEA','PI','MAX_VALUE','AIR']))
s='import java.util.*;import java.io.*;\n'+s.replace('Material','int').replace('final class Wilds {','final class Wilds {\n static final int AIR=0,'+','.join(f'{k}={i+1}' for i,k in enumerate(tokens))+';')
s+='''
 static final class ChunkData {
    int[] blocks=new int[256*256];
    void setBlock(int x,int y,int z,int m){
        if((x|z)<0||x>15||z>15||y<0||y>=256)throw new AssertionError("chunk overflow");
        blocks[x*4096+z*256+y]=m;
    }
    void setRegion(int a,int b,int c,int d,int e,int f,int m){
        if(a<0||c<0||d>16||f>16||b<0||e>256||e<b)throw new AssertionError("region overflow");
        for(int i=a;i<d;i++)for(int j=c;j<f;j++)Arrays.fill(blocks,i*4096+j*256+b,i*4096+j*256+e,m);
    }
 }
 public static void main(String[] args)throws Exception{
    Wilds w=new Wilds();new Builder().prepare(w);
    int count=0,entries=0;
    for(var a:w.drawings.values())entries+=a.size();
    System.out.println(w.drawings.size()+" detailed chunks, "+entries+" overlay writes");
    for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)if(exists(x,z)){
        count++;if(height(pointX(x,z),pointZ(x,z))!=105)throw new AssertionError();
    }
    System.out.println(count+" field landmarks");
    ChunkData d=new ChunkData();
    for(int[] pos:sites){
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,pos[0]>>4,pos[1]>>4,d);
        int id=(pos[0]&15)*4096+(pos[1]&15)*256;
        if(d.blocks[id+99]!=OCHRE_FROGLIGHT||d.blocks[id+100]!=AIR||d.blocks[id+101]!=AIR)throw new AssertionError("landmark blocked");
    }
    int[][][] grid=new int[240][192][192];
    for(int u=-6;u<9;u++)for(int v=-5;v<7;v++){
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,u,v,d);
        for(int i=0;i<16;i++)for(int j=0;j<16;j++)
            System.arraycopy(d.blocks,i*4096+j*256,grid[96+16*u+i][80+16*v+j],0,192);
    }
    if(args.length>0){
        try(var out=new BufferedOutputStream(new FileOutputStream(args[0]))){
            for(var plane:grid)for(var row:plane)for(int m:row)out.write(m);
        }
    }
    boolean[][] seen=new boolean[240][192];
    ArrayDeque<Integer> q=new ArrayDeque<>();q.add(96115);
    while(!q.isEmpty()){
        int n=q.remove(),x=n/1000,z=n%1000;
        if(x<1||z<1||x>=239||z>=191||seen[x][z])continue;
        int[] col=grid[x][z];
        if(col[99]==0||col[99]==WATER||col[100]!=0||col[101]!=0)continue;
        seen[x][z]=true;
        for(int j:new int[]{1,-1,1000,-1000})q.add(n+j);
    }
    for(int[] a:new int[][]{{0,19},{-25,15},{25,15},{60,10},{84,10},{108,10},{0,39},{-18,52},{18,52},{0,52}})
        if(!seen[96+a[0]][80+a[1]])throw new AssertionError("blocked "+Arrays.toString(a));
    System.out.println("Hub routes, 3 piers and 7 landmarks passed");
    if(System.getenv("PC_FULL")!=null){
        int tested=0,removed=0,lights=0;
        if(oldCrossing(0,52,SPRUCE_PLANKS))throw new AssertionError("dock affected");
        for(int a=-160;a<160;a++)for(int b=-160;b<160;b++){
            Arrays.fill(d.blocks,0);w.generateNoise(null,null,a,b,d);
            for(int i=0;i<256;i++)if(d.blocks[i*256+62]!=BEDROCK)throw new AssertionError("missing terrain");
            int ox=a*16,oz=b*16;
            for(int i=0;i<256;i++){
                int x=ox+i/16,z=oz+i%16;
                if(hub(x,z)<=0||!road(x,z)||height(x,z)>SEA)continue;
                int old=hash(x,z)%73==0?OCHRE_FROGLIGHT:SPRUCE_PLANKS;
                if(roadGap(ox+8,oz+8)>20||!oldCrossing(x,z,old)||oldCrossing(x,z,STONE))
                    throw new AssertionError("migration mismatch "+x+","+z);
                if(d.blocks[i*256+SEA+1]!=AIR)throw new AssertionError("obstruction "+x+","+z);
                removed++;if(old==OCHRE_FROGLIGHT)lights++;
            }
            tested++;
        }
        System.out.println("Crossing migration matched "+removed+" blocks including "+lights+" lights");
        System.out.println("Bounds and foundation passed on "+tested+" chunks");
    }
    Random r=new Random(42);
    for(int i=0;i<1000;i++)w.generateNoise(null,null,r.nextInt(320)-160,r.nextInt(320)-160,d);
    long start=System.nanoTime();int check=0;
    for(int i=0;i<5000;i++){
        Arrays.fill(d.blocks,0);int a=r.nextInt(320)-160,b=r.nextInt(320)-160;
        w.generateNoise(null,null,a,b,d);check^=Arrays.hashCode(d.blocks);
        if(i%50==0){int before=Arrays.hashCode(d.blocks);Arrays.fill(d.blocks,0);
            w.generateNoise(null,null,a,b,d);if(before!=Arrays.hashCode(d.blocks))throw new AssertionError("nondeterministic");}
    }
    System.out.println("5000 mock chunks including arrays + checksums, ms/chunk "+(System.nanoTime()-start)/5e9+" digest "+check);
 }
}
'''
with tempfile.TemporaryDirectory() as d:
    src=Path(d)/'Wilds.java'
    src.write_text(s)
    import os
    output=os.environ.get('PC_GRID')
    if output:Path(output+'.json').write_text(json.dumps(['AIR']+tokens))
    subprocess.run(['java',str(src)]+([output] if output else []),check=True)
