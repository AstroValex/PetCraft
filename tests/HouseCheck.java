package hop;
class HouseCheck {
 int STONE=1;int[] colors={1,1,1};
 void disc(int x,int y,int z,int r,int m){if(y<=1)throw new AssertionError();}
 boolean[][] blocked=new boolean[97][37];
 boolean[] nav=new boolean[97*37];
 void sign(int x,int y,int z,String s){}
 void box(int x,int y,int z,int a,int b,int c,int material){
  if(y<=0&&b>=0)for(int i=x;i<=a;i++)for(int j=z;j<=c;j++)blocked[i-1500+48][j+18]=material==1;
 }
 public static void main(String[] args){new HouseCheck().test();}
 void test(){
 house();
 int start=Route.id(0,9);
 if(!nav[start])throw new AssertionError("start");
 boolean[] linked=new boolean[nav.length];
 java.util.ArrayDeque<Integer> q=new java.util.ArrayDeque<>();
 q.add(start);linked[start]=true;
 while(!q.isEmpty()){
    int n=q.remove();
    for(int step:new int[]{-1,1,-Route.H,Route.H})if(nav[n+step]&&!linked[n+step]){
        linked[n+step]=true;q.add(n+step);
    }
 }
 int count=0,stuck=0;
 for(int i=0;i<nav.length;i++)if(nav[i]){if(linked[i])count++;else stuck++;}
 for(int target:new int[]{-39,39}){
    int pos=start;
    for(int j=0;j<150&&pos!=Route.id(target,10);j++)pos=Route.next(nav,pos,target,10);
    if(pos!=Route.id(target,10))throw new AssertionError("Annex unreachable");
 }
 System.out.println(count+" reachable tiles, "+stuck+" isolated");

 if(stuck>0||count<1900||!nav[start])throw new AssertionError("vacuum");
 boolean[][] seen=new boolean[97][37];seen[42][4]=true;
 for(int t=0;t<100;t++)for(int i=1;i<96;i++)for(int j=1;j<36;j++)
   if(!blocked[i][j]&&(seen[i-1][j]||seen[i+1][j]||seen[i][j-1]||seen[i][j+1]))seen[i][j]=true;
 for(int[] spot:spots)if(!seen[spot[0]+48][spot[1]+18])throw new AssertionError(java.util.Arrays.toString(spot));
 System.out.println("All "+spots.length+" item positions reachable from basket");
 }
 static final int[][] spots={{-19,11},{16,12},{-12,-13},{18,-10},{-11,0},{14,3},{-6,11},{6,-12},{-16,-6},{5,11},{-10,8},{11,-10}};
 void h(int x,int y,int z,int a,int b,int c,int m){box(1500+x,y,z,1500+a,b,c,m);}
 void house(){
    // Floorboards, white wainscoting, tall windows and two wide archways
    for(int z=-18;z<=18;z++)h(-24,-1,z,24,-1,z,z%4==0?STONE:STONE);
    for(int s:new int[]{-1,1}){
        for(int y=0;y<=14;y++){
            int m=y==0||y==4||y==14?STONE:y<4?STONE:STONE;
            h(24*s,y,-18,24*s,y,18,m);h(-24,y,18*s,24,y,18*s,m);
        }
        for(int x:new int[]{-13,12}){
            h(x-5,5,18*s,x+5,12,18*s,STONE);
            h(x,5,18*s,x,12,18*s,STONE);h(x-5,9,18*s,x+5,9,18*s,STONE);
            h(x-6,4,17*s,x+6,4,17*s,STONE);
            for(int u:new int[]{-6,6})h(x+u,4,17*s,x+u,13,17*s,STONE);
        }
    }
    h(-24,15,-18,24,15,18,STONE);
    for(int x:new int[]{-14,0,14})for(int z:new int[]{-10,0,10}){
        h(x,11,z,x,14,z,STONE);h(x-1,10,z-1,x+1,10,z+1,STONE);
    }
    h(0,0,-17,0,14,17,STONE);
    for(int z:new int[]{-9,9})h(0,0,z-4,0,9,z+4,0);
    // Living room: striped rug, sectional, coffee table and wall-sized television
    for(int i=0;i<4;i++)h(-21+i,-1,-9+i,-4-i,-1,9-i,i%2==0?STONE:STONE);
    h(-23,0,-8,-18,3,8,STONE);h(-23,4,-8,-22,8,8,STONE);
    for(int z:new int[]{-8,7})h(-22,4,z,-18,6,z+1,STONE);
    for(int z:new int[]{-6,-1,4})h(-21,4,z,-20,6,z+2,STONE);
    for(int x:new int[]{-14,-9})for(int z:new int[]{-4,4})h(x,0,z,x,3,z,STONE);
    h(-15,4,-5,-8,4,5,STONE);
    h(-13,5,-2,-11,7,0,STONE);h(-12,7,-1,-12,7,-1,STONE);
    h(-1,3,-4,-1,10,4,STONE);h(-2,4,-3,-2,9,3,STONE);
    h(-2,4,-3,-2,5,3,STONE);h(-2,8,-2,-2,8,-1,STONE);
    // Bedroom: raised quilt, pillows, bedside lamp and books with coloured spines
    for(int x:new int[]{9,21})for(int z:new int[]{-6,6})h(x,0,z,x,4,z,STONE);
    h(8,4,-7,22,5,7,STONE);h(8,6,-7,22,6,7,STONE);
    for(int x=8;x<=17;x++)h(x,7,-7,x,7,7,x%3==0?STONE:STONE);
    for(int z:new int[]{-6,1})h(19,7,z,21,8,z+4,STONE);
    h(22,5,-7,23,10,7,STONE);
    h(19,0,11,23,6,15,STONE);h(21,7,13,21,10,13,STONE);
    h(19,10,11,23,12,15,STONE);
    h(3,0,-17,14,8,-15,STONE);
    for(int x=4;x<=13;x++)for(int y:new int[]{1,5})h(x,y,-15,x,y+2,-15,colors[x%3]);
    // Padded laundry hamper, open at the front
    h(-8,-1,-16,-4,-1,-12,STONE);
    for(int y=0;y<4;y++){
        int trim=y%2==0?STONE:STONE;
        h(-8,y,-16,-4,y,-16,trim);
        for(int x:new int[]{-8,-4})h(x,y,-15,x,y,-13,trim);
    }
    h(-8,4,-16,-4,4,-16,STONE);sign(1494,4,-13,"§6§lLaundry basket");
    // Curtains, padded window seat, console, vase and plants
    for(int s:new int[]{-1,1})for(int x:new int[]{-13,12}){
        for(int dx:new int[]{-5,5})h(x+dx,4,16*s,x+dx,13,16*s,STONE);
        h(x-6,13,16*s,x+6,13,16*s,STONE);
        h(x-4,3,16*s,x+4,3,16*s,STONE);
    }
    h(-3,0,-4,-1,1,4,STONE);
    for(int z:new int[]{-3,0,3})h(-3,1,z,-3,1,z+1,STONE);
    h(-23,0,-15,-21,3,-13,STONE);
    h(-22,4,-14,-22,8,-14,STONE);
    for(int y=7;y<=10;y++)disc(1478,y,-14,y==10?1:2,y%2==0?STONE:STONE);
    // Toy chest, tumbling toy blocks and wall picture
    h(3,0,14,9,3,16,STONE);h(3,4,16,9,7,16,STONE);
    h(5,2,13,7,2,13,STONE);
    h(6,0,7,7,1,8,STONE);h(4,0,6,5,1,7,STONE);h(5,2,7,6,3,8,STONE);
    h(23,6,-14,23,12,-8,STONE);h(23,7,-13,23,11,-9,STONE);
    h(23,8,-11,23,10,-11,STONE);h(23,9,-12,23,9,-10,STONE);
    h(23,9,-11,23,9,-11,STONE);
    for(int z:new int[]{-10,10})for(int x:new int[]{-16,16})
        h(x-1,14,z-1,x+1,14,z+1,STONE);
    // Two adjoining rooms with paired exits so the chase loops back on itself.
    for(int s:new int[]{-1,1}){
        int a=s<0?-48:25,b=s<0?-25:48;
        h(a,-1,-18,b,-1,18,s<0?STONE:STONE);
        h(a,15,-18,b,15,18,STONE);
        h(s*48,0,-18,s*48,14,18,s<0?STONE:STONE);
        for(int d:new int[]{-1,1}){
            h(a,0,d*18,b,14,d*18,STONE);
            h(a+4,5,d*18,b-4,11,d*18,STONE);
            h(s*24,0,d*9-4,s*24,8,d*9+4,0);
            h(a+8,14,d*9-2,a+13,14,d*9+2,STONE);
        }
    }
    // Kitchen island, tiled backsplash, kettle, hanging copper pans and stools.
    h(-47,0,-17,-44,5,17,STONE);h(-47,6,-17,-43,6,17,STONE);
    for(int z=-14;z<=14;z+=7){
        h(-44,3,z,-44,3,z,STONE);h(-46,11,z,-46,14,z,STONE);
        h(-46,9,z-1,-46,10,z+1,STONE);
    }
    h(-38,0,-5,-32,4,5,STONE);h(-39,5,-6,-31,5,6,STONE);
    h(-37,6,1,-34,8,4,STONE);h(-36,9,2,-35,9,3,STONE);
    for(int z:new int[]{-12,12}){h(-35,0,z,-35,2,z,STONE);h(-36,3,z-1,-34,3,z+1,STONE);}
    // Music room with piano keys, a checker rug and two speakers.
    h(42,0,-9,47,6,9,STONE);
    for(int z=-8;z<=8;z++){
        h(39,4,z,42,4,z,STONE);
        if(z%3!=0)h(41,5,z,42,5,z,STONE);
    }
    for(int d:new int[]{-1,1}){
        h(32,0,d*11-1,35,6,d*11+1,STONE);
        h(32,2,d*11,32,5,d*11,STONE);
    }
    for(int x=29;x<39;x++)for(int z=-6;z<=6;z++)h(x,-1,z,x,-1,z,(x+z)%2==0?STONE:STONE);
    h(33,0,-3,35,2,3,STONE);h(33,3,-3,35,3,3,STONE);
    for(int x=-46;x<=46;x++)for(int z=-16;z<=16;z++){
        boolean clear=true;
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
            if(blocked[x+i+48][z+j+18])clear=false;
        nav[Route.id(x,z)]=clear;
    }
 }
}
