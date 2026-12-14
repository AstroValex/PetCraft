"""Exercise the actual builder against an in-memory voxel grid, no server required."""
import hashlib, json, re, subprocess, zipfile, tempfile
from pathlib import Path
h=Path("src/Hop.java").read_text()
assert hashlib.sha1(Path("Grove-26-402.zip").read_bytes()).hexdigest() in h
with zipfile.ZipFile("Grove-26-402.zip") as z:
    for p in z.namelist():
        if p.endswith('.png'):
            assert z.read(p).startswith(bytes.fromhex("89504e470d0a1a0a"))
            continue
        data=json.loads(z.read(p))
        if re.search(r'/models/item/(coat|winter|mage|ranger|skipper|suit[0-3]|lotuscoat|hive|icecoat)_',p):
            assert all(v.startswith('petcraft:item/weave_') for v in data['textures'].values()),p
        for tex in data.get('textures',{}).values():
            if tex.startswith('petcraft:item/'):assert 'assets/petcraft/textures/'+tex[9:]+'.png' in z.namelist()
        for element in data.get('elements',[]):
            assert all(-16<=a<b<=32 for a,b in zip(element['from'],element['to']))

    for name in ("acorn","cookie","football","flower","vacuum","left","right","nightcap","royal","crystal","cap","halo","lotus","sprout","bee_left","frost_right","orchid_left","book","feather","bundle"):
        assert 'assets/petcraft/items/'+name+'.json' in z.namelist()
    for species in 'rabbit cat fox chicken wolf pig frog'.split():
        assert len({z.read(f"assets/petcraft/models/item/lens{i}_{species}.json") for i in range(4)})==4
        for model in re.findall('"([^"]+)"',next(line for line in h.splitlines() if "[] modelsByStyle=" in line)):
            name=model+species if model.endswith("_") else model
            for side in {name,name.replace("left","right")}:
                assert "assets/petcraft/items/"+side+".json" in z.namelist(),side
        for item in ('suit0','suit1','suit2','suit3','pixel0','pixel1','pixel2','pixel3','hive','icecoat','lotuscoat','coat' ,'shades','rose','winter','mage','ranger','skipper'):
            name='assets/petcraft/models/item/'+item+'_'+species+'.json'
            assert json.loads(z.read(name))['elements']
    assert not any(re.search(r'/pet[0-9]+f[0-9]+_',path) or '/textures/entity/' in path for path in z.namelist())
    wings=set()
    for prefix in ["","orchid_","bee_","frost_","glide0_","glide1_","glide2_","glide3_"]:
        parts=json.loads(z.read("assets/petcraft/models/item/"+prefix+"left.json"))["elements"]
        wings.add(tuple(tuple(part["from"]+part["to"]) for part in parts))
    assert len(wings)==8
    for i in range(4):assert "assets/petcraft/items/lumi"+str(i)+".json" in z.namelist()
    assert 'travel(' not in h[h.index(' void listen('):h.index(' void expedition(')]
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
arena=Path("src/Arenas.java").read_text().split("final class Arenas")[1]
s+=(" static final class Arenas"+arena)
s=s.replace("blocks[c][y+1]!=null","blocks[c][y+1]!=AIR").replace("col[y]!=null&&","").replace("blocks[i][1]==null||","")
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
    int[][][] grid=new int[240][192][240];
    for(int u=-6;u<9;u++)for(int v=-5;v<7;v++){
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,u,v,d);
        for(int i=0;i<16;i++)for(int j=0;j<16;j++)
            System.arraycopy(d.blocks,i*4096+j*256,grid[96+16*u+i][80+16*v+j],0,240);
    }
    for(int y=100;y<=127;y++)if(grid[92][92][y]!=LADDER||grid[92][91][y]!=STRIPPED_DARK_OAK_LOG)throw new AssertionError("ladder "+y);
    for(int y:new int[]{109,119,126})if(grid[92][93][y]==AIR||grid[92][93][y+1]!=AIR||grid[92][93][y+2]!=AIR)throw new AssertionError("landing "+y);
    for(int x=-44;x<=-36;x++)for(int z=42;z<=48;z++)if(grid[x+96][z+80][105]!=DARK_PRISMARINE)throw new AssertionError("mill roof");
    if(grid[52][124][100]!=AIR||grid[52][124][101]==AIR||grid[96][90][120]!=NOTE_BLOCK)throw new AssertionError("mill or DJ");
    System.out.println("Ladder, three walk-offs, mill entrance and roof, DJ booth passed");

    new Builder(){
        void b(int x,int y,int z,int m){grid[x+96][z+80][y+100]=m;}
    }.sanctuary();
    if(grid[90][75][102]!=AMETHYST_BLOCK||grid[96][88][77]!=AMETHYST_BLOCK)throw new AssertionError("portal");
    for(int z=4;z<=7;z++){
        int[] column=grid[96][80+z];
        if(column[75]==AIR||column[75]==WATER||column[76]!=AIR||column[77]!=AIR)throw new AssertionError("sanctuary landing");
    }
    int pool=0;
    for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++){
        int[] column=grid[96+x][80+z];
        if(column[75]==WATER){
            if(column[74]!=WATER||column[73]==AIR||column[76]!=AIR)throw new AssertionError("pool depth");
            pool++;
        }
    }
    if(pool!=49)throw new AssertionError("pond size");
    System.out.println("Reading nook, sanctuary landing, return stone and 49 fishing columns passed");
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
    for(int[] a:new int[][]{{0,6},{0,-6},{-4,-5},{4,-5},{-6,0},{6,0},{-29,0},{48,25},{72,25},{96,25},{120,25}})
        if(!seen[96+a[0]][80+a[1]])throw new AssertionError("new route blocked "+Arrays.toString(a));
    for(int x=-29;x<=29;x++)for(int z=-19;z<=19;z++){
        int[] col=grid[32+x][80+z];
        if(col[99]==0||col[99]==WATER||col[100]!=AIR||col[101]!=AIR)throw new AssertionError("field "+x+","+z);
    }
    if(grid[96][73][101]!=CHISELED_COPPER)throw new AssertionError("home lift");
    for(int dx=-28;dx<=28;dx+=7)for(int z=-18;z<=18;z+=6)
        if(grid[32+dx][80+z][103]!=LIGHT)throw new AssertionError("missing pitch light");
    for(int station:new int[]{60,108})if(!seen[96+station][95])throw new AssertionError("station inaccessible");
    System.out.println("Maple, lifts, referee, open stations and 63 field lights passed");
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
    for(int y:new int[]{110,120}){
        seen=new boolean[240][192];q.add(92093);
        while(!q.isEmpty()){
            int n=q.remove(),x=n/1000,z=n%1000;
            if(x<78||x>114||z<62||z>98||seen[x][z])continue;
            int[] c=grid[x][z];
            if(c[y-1]==AIR||c[y]!=AIR||c[y+1]!=AIR)continue;
            seen[x][z]=true;
            for(int j:new int[]{1,-1,1000,-1000})q.add(n+j);
        }
        for(int x=-17;x<=17;x++)for(int z=-17;z<=17;z++){
            double dist=Math.hypot(x,z);int[] c=grid[x+96][z+80];
            if(dist>16.65&&dist<18&&c[y]!=SPRUCE_FENCE)throw new AssertionError("rail "+x+","+z);
            if(dist>=13&&dist<=14&&!seen[x+96][z+80]&&c[y]==AIR)throw new AssertionError("dance route "+x+","+z);
        }
        for(int[] star:new int[][]{{6,13},{13,6},{13,-6},{6,-13},{-6,-13},{-13,-6},{-13,6},{-6,13}}){
            int ix=96+star[0],iz=80+star[1];
            if(!seen[ix][iz]||y==110&&grid[ix][iz][109]!=SEA_LANTERN)throw new AssertionError("garden "+Arrays.toString(star));
        }
    }
    System.out.println("Both full deck circuits, rails and all eight Sky Garden lights passed");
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
    for(int side=0;side<4;side++){
        for(int u=-7;u<=7;u++)if(Math.abs(u)>1)for(int y=167;y<=170;y++)
            if(grid[96+rx(side,u,24)][80+rz(side,u,24)][y]!=SMOOTH_SANDSTONE)throw new AssertionError("front wall");
        for(int u:new int[]{-8,8})for(int v=25;v<=33;v++)
            if(grid[96+rx(side,u,v)][80+rz(side,u,v)][168]==GLASS)throw new AssertionError("glass instead of gallery wall");
    }
    for(int x=1;x<239;x++)for(int z=1;z<191;z++)for(int y=102;y<199;y++){
        int m=grid[x][z][y];
        if(m!=SPRUCE_PLANKS&&m!=DARK_OAK_PLANKS&&m!=CHERRY_PLANKS&&m!=OAK_PLANKS&&m!=DARK_OAK_SLAB)continue;
        if(grid[x-1][z][y]+grid[x+1][z][y]+grid[x][z-1][y]+grid[x][z+1][y]+grid[x][z][y-1]+grid[x][z][y+1]==0)
            throw new AssertionError("isolated timber "+(x-96)+","+y+","+(z-80));
    }
    System.out.println("Four loft galleries and isolated timber scan passed");
    for(int j=0;j<800;j++){
        double angle=2*Math.PI*j/800-Math.PI/2;
        int x=(int)Math.round(84+25.9*Math.cos(angle)),y=(int)Math.round(129+25.9*Math.sin(angle));
        for(int i=-2;i<=2;i++)for(int k=-1;k<=3;k++)for(int z=71;z<=73;z++)if(grid[x+96+i][z][y+k]!=AIR)throw new AssertionError("wheel blocked "+x+","+y);
    }
    if(grid[180][70][129]!=OCHRE_FROGLIGHT||grid[180][75][101]!=WARPED_PLANKS)throw new AssertionError("wheel axle/platform");
    for(int x=-2;x<=2;x++)for(int z=-3;z<=3;z++)for(int y=226;y<=229;y++)
        if(grid[96+x][80+z][y]!=AIR)throw new AssertionError("blocked dressing room "+x+","+y+","+z+" mat "+grid[96+x][80+z][y]);
    System.out.println("Apartment access, balcony, 800 wheel positions passed");
    for(int side=0;side<4;side++)for(int u:new int[]{-6,6}){
        int[] col=grid[96+rx(side,u,35)][80+rz(side,u,35)];
        for(int a=-7;a<=7;a++)for(int v=25;v<=39;v++){
            int[] floor=grid[96+rx(side,a,v)][80+rz(side,a,v)];
            if(floor[165]!=(v<=34?OAK_PLANKS:SPRUCE_PLANKS))throw new AssertionError("floor "+a+" "+v);
            for(int y=166;y<=170;y++)if(floor[y]!=AIR)throw new AssertionError("loft obstruction "+a+" "+v+" "+y);
        }
    }
    if(height(-55,165)!=99||height(-55,205)!=125)throw new AssertionError("Sunwell landing");
    for(int z=166;z<=197;z++)if(Math.abs(height(-55,z)-height(-55,z-1))>1)throw new AssertionError("Sunwell access");
    for(int slot=0;slot<24;slot++){
        int center=-14000-192*slot;
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,center>>4,0,d);
        if(d.blocks[99]==AIR||d.blocks[100]!=AIR)throw new AssertionError("arena "+slot);
    }
    Arenas house=Arenas.rooms[1];
    int[] costs=house.distances(Arenas.cell(0,-32),false),bots=house.distances(Arenas.cell(-6,0));
    for(int[][] room:Arenas.hiding)for(int[] pos:room){
        int idx=Arenas.cell(pos[0],pos[1]);
        if(costs[idx]<24||bots[idx]<0||house.perch(pos)<2||house.perch(pos)>4)throw new AssertionError("unreachable cookie "+Arrays.toString(pos));
    }
    for(int i=0;i<bots.length;i++)if(costs[i]>=0&&bots[i]<0)throw new AssertionError("vacuum blind spot");
    System.out.println("24 arena origins and all 12 basket routes passed");
    for(int edge:new int[]{-21,20}){
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,edge,0,d);
        for(int m:d.blocks)if(m!=AIR)throw new AssertionError("land outside rim");
    }
    for(int a=-3;a<=3;a++)for(int b=-3;b<=3;b++)if(exists(a,b)&&hash(a,b)%5==1){
        int x=pointX(a,b),z=pointZ(a,b);
        for(int dx=-3;dx<=3;dx++)for(int dz=-5;dz<=5;dz++){
            int u=x+dx,v=z+dz;
            Arrays.fill(d.blocks,0);w.generateNoise(null,null,u>>4,v>>4,d);
            int n=(u&15)*4096+(v&15)*256;
            if(dx==0&&dz==-5&&(d.blocks[n+107]!=AIR||d.blocks[n+111]!=PEARLESCENT_FROGLIGHT))throw new AssertionError("library pendant");
            if(dx==0&&dz==-2&&d.blocks[n+106]!=LECTERN)throw new AssertionError("lectern missing");
            if(d.blocks[n+106]!=AIR&&d.blocks[n+106]!=LECTERN)throw new AssertionError("library aisle blocked");
        }
    }
    for(int s=0;s<4;s++)for(int u:new int[]{-6,6}){
        int[] col=grid[96+rx(s,u,34)][80+rz(s,u,34)];
        for(int y=171;y<=196;y++)if(col[y]==AIR)throw new AssertionError("loft chain gap "+y);
    }
    System.out.println("Sky edge, library aisles and loft chain anchors passed");
    int tested=0,voidTiles=0,green=0;int[] rim=new int[7];int[] waterfalls=new int[4];
    for(int a=-21;a<21;a++)for(int b=-21;b<21;b++){
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,a,b,d);
        for(int i=0;i<256;i++){
            int x=a*16+i/16,z=b*16+i%16,dist=Math.max(Math.abs(x),Math.abs(z));
            double gap=shore(x,z);
            if(gap<0){
                voidTiles++;
                if(gap>=-8&&falls(x,z)){
                    for(int y=24;y<=103;y++)if(d.blocks[i*256+y]!=WATER)throw new AssertionError("broken waterfall "+x+","+y+","+z+" spill "+spill());
                    waterfalls[Math.abs(x)>Math.abs(z)?x<0?0:1:z<0?2:3]++;
                }else if(d.blocks[i*256+99]!=AIR)throw new AssertionError("island overhang "+x+","+z);
                continue;
            }
            int base=keel(x,z,gap,height(x,z));
            if(d.blocks[i*256+base]==AIR||gap>24&&d.blocks[i*256+base]!=BEDROCK)throw new AssertionError("foundation");
            for(int y=base;y<=Math.min(height(x,z)-4,96);y++)if(d.blocks[i*256+y]==AIR&&!(x>=76&&x<=109&&z>=-138&&z<=-105&&y>=88&&y<=91))throw new AssertionError("missing foundation "+x+","+z);
            if(gap<6&&(d.blocks[i*256+height(x,z)]==GRASS_BLOCK||d.blocks[i*256+height(x,z)]==MOSS_BLOCK))green++;
            if(gap<6)for(int k=0;k<7;k++)if(d.blocks[i*256+height(x,z)]==floor[k])rim[k]++;
        }
        tested++;
    }
    for(int column:waterfalls)if(column<25)throw new AssertionError("missing cascade "+column);
    if(Arrays.stream(rim).min().orElse(0)<100||voidTiles<50000)throw new AssertionError("coastline");
    for(int s=0;s<4;s++){
        int x=s%2==0?(s<2?274:-274):43,z=s%2==1?(s<2?274:-274):43;
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,x>>4,z>>4,d);
        if(d.blocks[(x&15)*4096+(z&15)*256+105]!=NOTE_BLOCK)throw new AssertionError("cascade music");
    }
    for(int s=0;s<4;s++)for(int u=-11;u<=11;u++){
        int x=s%2==0?(s<2?272:-272):43+u,z=s%2==1?(s<2?272:-272):43+u;
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,x>>4,z>>4,d);int id=(x&15)*4096+(z&15)*256;
        if(d.blocks[id+104]!=trail[area(x,z)]||d.blocks[id+105]!=AIR||d.blocks[id+106]!=AIR)throw new AssertionError("bridge "+s+" "+u);
    }
    System.out.println("Waterfalls "+Arrays.toString(waterfalls)+", four bridges, "+green+" green rim blocks");
    for(int k=0;k<7;k++){
        int[][][] targets={{{-27,18,AIR}},{{-29,-9,BEE_NEST},{26,-16,BEE_NEST},{11,31,BEE_NEST}},
        {{-29,-9,NOTE_BLOCK},{26,-16,NOTE_BLOCK},{11,31,NOTE_BLOCK}},{{3,-16,BARREL}},
        {{-10,8,AIR},{-10,-10,AIR},{10,-10,AIR},{10,2,AIR}},
        {{-10,-10,LODESTONE},{10,-10,LODESTONE},{-10,10,LODESTONE}},{{23,-21,CAULDRON}}};
        List<int[]> checks=new ArrayList<>(Arrays.asList(targets[k]));
        for(int side=0;side<4;side++){
            int xx=sites[k][0]+rx(side,0,-31),zz=sites[k][1]+rz(side,0,-31);
            Arrays.fill(d.blocks,0);w.generateNoise(null,null,xx>>4,zz>>4,d);
            if(d.blocks[(xx&15)*4096+(zz&15)*256+101]!=BELL)throw new AssertionError("bell missing");
        }
        checks.add(new int[]{-21,12,AIR});checks.add(new int[]{3,3,AIR});checks.add(new int[]{12,13,AIR});
        for(int[] off:checks){
            int x=sites[k][0]+off[0],z=sites[k][1]+off[1];
            Arrays.fill(d.blocks,0);w.generateNoise(null,null,x>>4,z>>4,d);
            int n=(x&15)*4096+(z&15)*256;
            if(off[0]==-21&&d.blocks[n+99]!=LODESTONE)throw new AssertionError("seed tile "+k);
            if(d.blocks[n+100+(off[2]==BEE_NEST||off[2]==NOTE_BLOCK?1:0)]!=off[2]||area(x,z)!=k||off[0]==12&&d.blocks[n+99]!=WATER)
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
# Run the real map artwork and jukebox coordinates against the production world.
chart=Path('src/IslandChart.java').read_text()
tracks=next(line for line in h.splitlines() if "[][] tracks=" in line)
s=s.replace("import java.io.*;","import java.io.*;import java.awt.Color;import java.awt.Font;import java.awt.Graphics2D;import java.awt.image.BufferedImage;")
art=chart[chart.index("    static int pixel"):chart.index("    IslandChart(Hop")]+"""
    static void atlas()throws Exception{
        BufferedImage base=new BufferedImage(128,128,BufferedImage.TYPE_INT_RGB);
"""+chart[chart.index("        int[] hues"):chart.index("        g.dispose();")]+"""
        g.dispose();
        if(pixel(0)!=64||pixel(-300)!=4||pixel(300)!=124)throw new AssertionError("pin");
        if(System.getenv("PC_ATLAS")!=null)javax.imageio.ImageIO.write(base,"png",new File(System.getenv("PC_ATLAS")));
    }
"""+chart[chart.index("    static void tag("):chart.index("    ItemStack item()")]
s=s.replace(" public static void main",tracks+art+" public static void main").replace("    ChunkData d=new ChunkData();","""    ChunkData d=new ChunkData();
    atlas();
    for(int[] track:tracks){
        int x=track[0],y=track[1],z=track[2];
        Arrays.fill(d.blocks,0);w.generateNoise(null,null,x>>4,z>>4,d);
        int id=(x&15)*4096+(z&15)*256+y;
        if(d.blocks[id]!=JUKEBOX||d.blocks[id-1]==AIR)throw new AssertionError("record "+Arrays.toString(track));
    }
    System.out.println("Island chart, pin scale and seven supported jukeboxes passed");""")
with tempfile.TemporaryDirectory() as d:
    src=Path(d)/'Wilds.java'
    route=Path("src/LanternRoute.java").read_text()
    s=s.replace(" static class ChunkData", " static class ChunkData")
    s=s.replace(" public static void main", " static "+route[route.index('final class LanternRoute'):]+"""
 static class Sample {
    Wilds w;
    Map<Long,ChunkData> chunks=new HashMap<>();
    Sample(Wilds world){w=world;}
    int get(int x,int y,int z){
        ChunkData d=chunks.computeIfAbsent(key(x>>4,z>>4),ignore->{
            ChunkData col=new ChunkData();w.generateNoise(null,null,x>>4,z>>4,col);return col;
        });
        return d.blocks[(x&15)*4096+(z&15)*256+y];
    }
 }
 static void festival(Wilds w){
    Sample world=new Sample(w);
    var queue=new ArrayDeque<int[]>();queue.add(new int[]{76,-138});
    var visited=new HashSet<Long>();
    while(!queue.isEmpty()){
        int[] pt=queue.removeFirst();int x=pt[0],z=pt[1];
        if(world.get(x,88,z)!=AIR||!visited.add(key(x,z)))continue;
        if(x<76||x>109||z< -138||z> -105||world.get(x,89,z)!=AIR||world.get(x,87,z)==AIR||world.get(x,92,z)==AIR)throw new AssertionError("vault leak");
        for(int d=0;d<4;d++)queue.add(new int[]{x+rx(d,1,0),z+rz(d,1,0)});
    }
    if(visited.size()!=161*4||!visited.contains(key(108,-106))||world.get(108,87,-106)!=GOLD_BLOCK||world.get(76,87,-138)!=DIAMOND_BLOCK)throw new AssertionError("maze disconnected");
    if(world.get(92,100,-109)!=LECTERN||world.get(92,100,-103)!=AIR||world.get(93,100,-108)!=AIR)throw new AssertionError("pyramid access");
    for(int[] seal:seals)if(world.get(seal[0],101,seal[1])!=LODESTONE)throw new AssertionError("seal");
    var lamps=LanternRoute.lamps();
    lamps.removeIf(g->world.get(g.x(),g.y()+2,g.z())!=OCHRE_FROGLIGHT);
    var routes=LanternRoute.courses(lamps,(x,z)->{
        int y=height(x,z)+1;
        int floor=world.get(x,y-1,z),feet=world.get(x,y,z),top=world.get(x,y+2,z);
        if(floor==WATER||floor==AIR||world.get(x,y+1,z)!=AIR)return 0;
        if(feet!=AIR&&feet!=SHORT_GRASS&&feet!=FERN&&feet!=SNOW&&feet!=MOSS_CARPET)return 0;
        return top==AIR||top==OCHRE_FROGLIGHT?y:0;
    });
    int min=999,max=0;
    try(var stream=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(System.getenv().getOrDefault("COURSES","/dev/null"))))){
        stream.writeInt(routes.size());
        for(var path:routes){
            int arches=0;
            min=Math.min(min,path.size());max=Math.max(max,path.size());
            stream.writeInt(path.size());
            for(int i=0;i<path.size();i++){
                var b=path.get(i);if(lamps.contains(b))arches++;
                stream.writeShort(b.x());stream.writeShort(b.y());stream.writeShort(b.z());
                if(i==0)continue;
                var a=path.get(i-1);
                if(Math.abs(a.x()-b.x())+Math.abs(a.z()-b.z())!=1||Math.abs(a.y()-b.y())>1)throw new AssertionError("race gap");
            }
            if(arches<3||area(path.getFirst().x(),path.getFirst().z())==area(path.getLast().x(),path.getLast().z()))throw new AssertionError("race missing arches or second biome");
        }
    }catch(IOException e){throw new UncheckedIOException(e);}
    System.out.println("Prism Vault, "+routes.size()+" cross-biome courses through 3+ arches, "+min+" to "+max+" positions");
    if(routes.size()<4||min<220)throw new AssertionError("too few courses");
 }
 public static void main""").replace("new Builder().prepare(w);","new Builder().prepare(w);festival(w);")
    src.write_text(s)
    import os
    output=os.environ.get('PC_GRID')
    if output:Path(output+'.json').write_text(json.dumps(['AIR']+tokens))
    subprocess.run(['java',str(src)]+([output] if output else []),check=True)

# Exercise furniture meshes with a recording display sink. No Minecraft entity spawns.
nest=Path("src/Nest.java").read_text()
def section(text,a,b):return text[text.index(a):text.index(b,text.index(a))]
mesh=section(h," static final Material[] blocks="," static final String[] furniture=")
mesh+=section(nest," static final Material[] fish"," static boolean switchable")
mesh+=section(nest," static double height"," boolean available")
mesh+=section(nest," static boolean painting"," static boolean covers")
mesh+=section(nest," static boolean toy"," void playToy")
mesh+=" void gallery(Hop.Rig a,Location l,Material m){"+section(nest,"    int i=index(m);\n    if(i>=119&&i<=121)", "    a.add(l,DARK_OAK_PLANKS,0,.025,0,.95")+"}\n"
mesh+=section(nest," boolean model(Hop.Rig"," boolean blocked")
mesh=re.sub(r'if\(a.stage!=1\)for\(BlockDisplay d:a.parts\).*','',mesh)
mesh=mesh.replace("Hop.Rig","Rig").replace("Location","Object")
materials=sorted(set(re.findall(r'\b[A-Z][A-Z_]+\b',mesh)))
mesh="""import java.util.*;
class FurnitureCheck {
 enum Material {"""+",".join(materials)+"""}
 static class Rig {
    boolean legacyMat;
    int stage,swim=-1;
    List<Material> parts=new ArrayList<>();
    void add(Object l,Material m,double x,double y,double z,double w,double h,double d){
        if(!(w>0&&h>0&&d>0&&y>=-.02&&y+h<2.1&&Math.abs(x)+w/2<2.51&&Math.abs(z)+d/2<1.51))throw new AssertionError(m+" box "+x+" "+y+" "+z);
        parts.add(m);
    }
 }
"""+re.sub(r'\b[A-Z][A-Z_]+\b',lambda m:'Material.'+m.group(),mesh)+"""
 public static void main(String[] args){
    FurnitureCheck check=new FurnitureCheck();
    for(int n=0;n<blocks.length;n++)for(int phase=0;phase<3;phase++){
        if(painting(n)){
            if(n>=119){
                Rig wall=new Rig();wall.stage=phase;check.gallery(wall,null,blocks[n]);
                if(wall.parts.size()<(n>=122?30:6))throw new AssertionError("sparse wall "+n);
            }
            continue;
        }
        Rig a=new Rig();a.stage=phase;
        if(!check.model(a,null,blocks[n])){
            if(n>=12)throw new AssertionError("missing "+n);
            continue;
        }
        if(a.parts.size()<3)throw new AssertionError("sparse "+n);
        if((n==7||n==80)&&a.parts.size()-a.swim!=5)throw new AssertionError("fish");
        if(rug(n)&&n>=60&&n<=67&&!a.parts.get(2).name().equals(blocks[n].name().replace("CARPET","WOOL")))throw new AssertionError("rug "+n);
    }
    System.out.println("Furniture mesh dimensions, rug palettes and aquarium parts passed");
 }
}
"""
with tempfile.TemporaryDirectory() as d:
    src=Path(d)/"FurnitureCheck.java";src.write_text(mesh)
    subprocess.run(["java",str(src)],check=True)
