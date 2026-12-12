package hop;
class CafeCheck{
 boolean[][][] occupied=new boolean[41][22][37];
 void box(int x,int y,int z,int a,int b,int c,int m){
   for(int i=x;i<=a;i++)for(int j=y;j<=b;j++)for(int k=z;k<=c;k++)block(i,j,k,m);
 }
 void block(int x,int y,int z,int m){occupied[x-C+20][y+1][z+18]=true;}
 void disc(int x,int y,int z,int r,int m){for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++)if(i*i+j*j<=r*r+1)block(x+i,y,z+j,m);}
 void sign(int x,int y,int z,String text){}
 boolean free(int i,int h,int j){
   return i>=0&&i<41&&j>=0&&j<37&&h>=0&&h<18&&occupied[i][h][j]&&!occupied[i][h+1][j]&&!occupied[i][h+2][j];
 }
 void check(){
   bakery();boolean[][][] seen=new boolean[41][22][37];seen[20][0][8]=true;
   for(int t=0;t<80;t++)for(int i=1;i<40;i++)for(int h=0;h<17;h++)for(int j=1;j<36;j++)if(seen[i][h][j])
    for(int dir=0;dir<4;dir++)for(int step=-1;step<=1;step++){
        int x=i+(dir==0?1:dir==1?-1:0),z=j+(dir==2?1:dir==3?-1:0);
        if(free(x,h+step,z))seen[x][h+step][z]=true;
    }
   for(int[][] pair:hosts)for(int[] a:pair)if(!seen[a[0]+20][a[1]][a[2]+18])throw new AssertionError(java.util.Arrays.toString(a));
   if(!seen[20][0][4])throw new AssertionError("basket");
   System.out.println("All 16 surfaces and basket reachable by one-block steps");
 }
 public static void main(String[] args){new CafeCheck().check();}
 static final int C=-1200;
 static final String[] titles={"Honey jar","Carrot","Berry pie","Tea cup","Jam jar","Butter","Blueberry muffin","Chocolate bar"};
 // Two believable serving places per object. Y is the top of the supporting furniture.
 static final int[][][] hosts={
    {{-16,5,9},{13,4,12}},{{-7,6,1},{-3,6,3}},{{9,4,12},{-14,5,13}},
    {{-4,6,-2},{-16,5,-6}},{{-14,5,10},{16,4,14}},{{-8,6,-3},{7,4,14}},
    {{-16,5,-10},{-2,6,-1}},{{-15,5,-13},{12,4,15}}
 };
 void cafe(int x,int y,int z,int u,int v,int a,int m){box(C+x,y,z,C+u,v,a,m);}
 void bakery(){
    // Full-height patisserie with a tiled apron, serving hutch and long breakfast table.
    for(int x=-20;x<=20;x++)for(int z=-18;z<=18;z++)
        block(C+x,-1,z,((x+20)/3+(z+18)/3)%2==0?1:1);
    for(int s:new int[]{-1,1}){
        for(int y=0;y<18;y++){
            int m=y<5?1:y==5||y==16?1:1;
            cafe(-20,y,s*18,20,y,s*18,m);cafe(20*s,y,-18,20*s,y,18,m);
        }
        for(int x:new int[]{-10,10}){
            cafe(x-6,7,s*18,x+6,15,s*18,1);
            cafe(x,7,s*18,x,15,s*18,1);
            cafe(x-6,11,s*18,x+6,11,s*18,1);
            cafe(x-7,6,s*17,x+7,6,s*17,1);
            for(int d=-6;d<=6;d++)cafe(x+d,15,s*17,x+d,16,s*17,d%2==0?1:1);
        }
        // Pastry counter, drawer pulls, shelves of canisters
        int z=s*10;
        cafe(-19,0,z-5,-13,3,z+5,1);
        cafe(-19,4,z-5,-13,4,z+5,1);
        for(int i=-4;i<=4;i+=4){
            cafe(-12,2,z+i,-12,2,z+i,1);
            cafe(-19,10,z+i,-18,12,z+i+1,i==0?1:1);
            cafe(-19,13,z+i,-18,13,z+i+1,1);
        }
        cafe(-19,9,z-5,-17,9,z+5,1);
        for(int i=0;i<5;i++)cafe(-8-i,0,z-1,-8-i,i,z+1,i%2==0?1:1);
    }
    cafe(-20,18,-18,20,18,18,1);
    for(int x:new int[]{-13,0,13})for(int z:new int[]{-8,7}){
        cafe(x,14,z,x,17,z,1);disc(C+x,13,z,2,1);disc(C+x,14,z,2,1);
    }
    // Place settings and wide chair steps up to the china.
    for(int x:new int[]{-9,-1})for(int z:new int[]{-4,4})cafe(x,0,z,x,4,z,1);
    cafe(-10,5,-5,0,5,5,1);
    for(int x=-10;x<=0;x+=2)cafe(x,5,-5,x,5,5,1);
    for(int x:new int[]{-7,-3})for(int z:new int[]{-2,2})disc(C+x,5,z,1,1);
    for(int i=0;i<5;i++)cafe(5-i,0,-2,5-i,i,2,i%2==0?1:1);
    cafe(6,0,11,18,3,16,1);
    cafe(6,3,11,18,3,16,1);
    for(int i=0;i<4;i++)cafe(10,0,7+i,13,i,7+i,i%2==0?1:1);
    // Stove, oven door and four copper knobs
    cafe(15,0,-14,19,8,4,1);
    cafe(14,1,-11,14,5,-1,1);
    cafe(13,5,-11,13,5,-1,1);
    for(int i=-12;i<=3;i+=4)block(C+14,7,i,1);
    for(int i=0;i<4;i++){
        int m=i%2==0?1:1;
        cafe(-3,i,-16,3,i,-16,m);
        for(int s:new int[]{-1,1})cafe(s*3,i,-15,s*3,i,-12,m);
    }
    cafe(-2,-1,-15,2,-1,-12,1);
    sign(C,4,-15,"§6Picnic basket");
 }
}