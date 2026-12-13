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
s=Path("src/Landscape.java").read_text()
s=s[s.index(" void lamp"):s.index(" int center")]
s=re.sub(r'if\(!h.getConfig.*','{',s)
s=re.sub(r'if\(x%16==.*','',s)
s=s.replace('h.tree','tree')
s=re.sub('h.getConfig.*','',s)
s=s[:s.index('    h.sign(')]+' }'
s=s.replace('Material','int').replace('Math.PI','3.141592653589793')
s=re.sub(r'\b[A-Z][A-Z_]+\b',lambda m:'0' if m[0]=='AIR' else '1',s)
s='''import java.util.*;
class Verify {
 int[][][] grid=new int[320][72][300];
 void b(int x,int y,int z,int m){grid[x+160][y+5][z+230]=m;}
 void box(int x,int y,int z,int a,int c,int d,int m){
    for(int i=x;i<=a;i++)for(int j=y;j<=c;j++)for(int k=z;k<=d;k++)b(i,j,k,m);}
 void disc(int x,int y,int z,int r,int m){
    for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++)if(a*a+b*b<=r*r+1)b(x+a,y,z+b,m);}
 void tree(int x,int z){box(x-1,0,z-1,x+1,7,z+1,1);}
 public static void main(String[] args){new Verify().run();}
 void run(){
    build();
    boolean[][] seen=new boolean[320][300];
    ArrayDeque<Integer> q=new ArrayDeque<>();q.add(160255);
    while(!q.isEmpty()){
        int v=q.remove(),x=v/1000,z=v%1000;
        if(grid[x][4][z]==0||grid[x][5][z]!=0||grid[x][6][z]!=0||seen[x][z])continue;
        seen[x][z]=true;
        for(int d:new int[]{1,-1,1000,-1000})q.add(v+d);
    }
    for(int[] a:sites)if(!seen[a[0]+160][a[1]+230])throw new AssertionError(Arrays.toString(a));
    for(int x:new int[]{60,84,108})if(!seen[x+160][240])throw new AssertionError("Arcade "+x);
    for(int[] a:new int[][]{{0,19},{-25,15},{25,15}})if(!seen[a[0]+160][a[1]+230])throw new AssertionError("Village");
    System.out.println("Walkable routes to all 7 regions, 3 arcades, home door, wardrobe and market");
 }
'''+s+'}'
with tempfile.TemporaryDirectory() as d:
    src=Path(d)/'Verify.java'
    src.write_text(s)
    subprocess.run(['java',str(src)],check=True)
