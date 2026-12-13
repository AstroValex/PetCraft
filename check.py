"""Exercise the actual builder against an in-memory voxel grid, no server required."""
import hashlib, json, re, subprocess, zipfile, tempfile
from pathlib import Path
h=Path("src/Hop.java").read_text()
assert hashlib.sha1(Path("Grove-2.zip").read_bytes()).hexdigest() in h
with zipfile.ZipFile("Grove-2.zip") as z:
    for p in z.namelist():json.loads(z.read(p))
    for name in ("acorn","cookie","football","flower","vacuum","left","right","nightcap","royal","crystal","cap","halo","lotus","sprout","bee_left","frost_right","orchid_left","book","feather","bundle"):
        assert 'assets/petcraft/items/'+name+'.json' in z.namelist()
    for species in 'rabbit cat fox chicken wolf pig frog'.split():
        for item in ('coat','shades','rose','winter'):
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
village=Path("src/Village.java").read_text()
decor=village[village.index(' void fair()'):village.index(' record Beam')]
land=land.replace('    plan=null;', '    fair();plan=null;')+decor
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
    int count=0,entries=0,libs=0;
    for(var a:w.drawings.values())entries+=a.size();
    System.out.println(w.drawings.size()+" detailed chunks, "+entries+" overlay writes");
    for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)if(exists(x,z)){
        count++;if(hash(x,z)%5==1)libs++;if(height(pointX(x,z),pointZ(x,z))!=105)throw new AssertionError();
    }
    System.out.println(count+" field landmarks including "+libs+" libraries");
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
    // Walk the ring in both directions, checking the landing, seats and all four views.
    seen=new boolean[240][192];q.add(96105);
    while(!q.isEmpty()){
        int n=q.remove(),x=n/1000,z=n%1000;
        if(x<1||z<1||x>=239||z>=191||seen[x][z])continue;
        int[] col=grid[x][z];
        if(col[126]==0||col[127]!=0||col[128]!=0)continue;
        seen[x][z]=true;
        for(int j:new int[]{1,-1,1000,-1000})q.add(n+j);
    }
    for(int[] a:new int[][]{{0,25},{0,22},{24,0},{0,-24},{-24,0},{-8,23},{8,23}})
        if(!seen[96+a[0]][80+a[1]])throw new AssertionError("balcony blocked "+Arrays.toString(a));
    System.out.println("Terrace circuit, seating approaches and return route passed");
    for(int side=0;side<4;side++){
        seen=new boolean[240][192];q.add(96108);
        while(!q.isEmpty()){
            int n=q.remove(),x=n/1000,z=n%1000;
            if(x<88||z<103||x>104||z>120||seen[x][z])continue;
            int[] col=grid[96+rx(side,x-96,z-80)][80+rz(side,x-96,z-80)];
            if(col[165]==AIR||col[166]!=AIR||col[167]!=AIR)continue;
            seen[x][z]=true;for(int j:new int[]{1,-1,1000,-1000})q.add(n+j);
        }
        for(int[] a:new int[][]{{-4,25},{0,25},{4,25},{0,39},{-6,36},{6,36}})if(!seen[96+a[0]][80+a[1]])throw new AssertionError("suite blocked "+Arrays.toString(a));
    }
    for(int j=0;j<800;j++){
        double angle=2*Math.PI*j/800-Math.PI/2;
        int x=(int)Math.round(84+16.9*Math.cos(angle)),y=(int)Math.round(120+16.9*Math.sin(angle));
        for(int i=-1;i<=1;i++)for(int k=-1;k<=2;k++)if(grid[x+96+i][72][y+k]!=AIR)throw new AssertionError("wheel blocked "+x+","+y);
    }
    System.out.println("Apartment access, balcony, 800 wheel positions passed");
    int tested=0;
    for(int a=-19;a<19;a++)for(int b=-19;b<19;b++){
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,a,b,d);
        for(int i=0;i<256;i++)if(d.blocks[i*256+62]!=BEDROCK)throw new AssertionError("missing terrain");
        tested++;
    }
    for(int k=0;k<7;k++){
        int[][][] targets={{{-12,9,AIR}},{{-9,-8,BEE_NEST},{0,-8,BEE_NEST},{9,-8,BEE_NEST}},
        {{-9,-8,NOTE_BLOCK},{0,-8,NOTE_BLOCK},{9,-8,NOTE_BLOCK}},{{3,-16,BARREL}},
        {{-10,8,AIR},{-10,-10,AIR},{10,-10,AIR},{10,2,AIR}},
        {{-10,-10,LODESTONE},{10,-10,LODESTONE},{-10,10,LODESTONE}},{{0,-12,CAULDRON}}};
        List<int[]> checks=new ArrayList<>(Arrays.asList(targets[k]));
        checks.add(new int[]{3,3,AIR});checks.add(new int[]{12,13,AIR});
        for(int[] off:checks){
            int x=sites[k][0]+off[0],z=sites[k][1]+off[1];
            Arrays.fill(d.blocks,0);w.generateNoise(null,null,x>>4,z>>4,d);
            int n=(x&15)*4096+(z&15)*256;
            if(d.blocks[n+100+((k==1||k==2)&&off[1]==-8?1:0)]!=off[2]||area(x,z)!=k||off[0]==12&&d.blocks[n+99]!=WATER)
               throw new AssertionError("quest target "+k+" "+x+","+z+" got "+d.blocks[n+100]);
        }
    }
    System.out.println(tested+" chunks, seven quests, guides and ponds passed");
    Random r=new Random(42);
    for(int i=0;i<1000;i++)w.generateNoise(null,null,r.nextInt(38)-19,r.nextInt(38)-19,d);
    long start=System.nanoTime();int check=0;
    for(int i=0;i<5000;i++){
        Arrays.fill(d.blocks,0);int a=r.nextInt(38)-19,b=r.nextInt(38)-19;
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
