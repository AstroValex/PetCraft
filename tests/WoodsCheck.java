package hop;
import java.util.*;
class WoodsCheck {
 static final int F=2000;
 static final int[][] nests={{-12,61},{12,94},{-10,131}};
 Set<Integer> links=new HashSet<>();
 int[][][] cells=new int[290][24][200];
 int cell(int x,int y,int z){return cells[x-F+40][y+3][z+30];}
 void block(int x,int y,int z,int m){cells[x-F+40][y+3][z+30]=m;}
 void box(int x,int y,int z,int a,int b,int c,int m){
    for(int i=x;i<=a;i++)for(int j=y;j<=b;j++)for(int u=z;u<=c;u++)block(i,j,u,m);
 }
 void disc(int x,int y,int z,int r,int m){for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++)if(i*i+j*j<=r*r+1)block(x+i,y,z+j,m);}
 public static void main(String[] args){
    for(int rad:new int[]{10,14,18,22})new WoodsCheck().check(rad);
 }
 void check(int rad){
    woods();
    for(int i=0;i<4;i++){disc(F+64*i,-1,0,rad,1);link(i,rad);}
    Set<Integer> reachable=new HashSet<>();
    ArrayDeque<Integer> q=new ArrayDeque<>();q.add(F*1000+146);
    while(!q.isEmpty()){
      int key=q.remove(),x=key/1000,z=key%1000;
      if(z<1||z>160||x<F-30||x>F+226||cell(x,-1,z)==0||cell(x,0,z)!=0||cell(x,1,z)!=0||!reachable.add(key))continue;
      for(int d:new int[]{1,-1,1000,-1000})q.add(key+d);
    }
    for(int i=0;i<4;i++)if(!reachable.contains((F+64*i)*1000+1))throw new AssertionError("island "+i);
    for(int[] nest:nests)if(!reachable.contains((F+nest[0])*1000+nest[1]))throw new AssertionError(Arrays.toString(nest));
    if(!reachable.contains((F+7)*1000+49))throw new AssertionError("tower");
    System.out.println("Radius "+rad+" passed: 4 homes, 3 nests, wizard path and grove");
 }
 void lamp(int x,int z){
    box(x,0,z,x,2,z,1);block(x,3,z,1);block(x,4,z,1);
 }
 void link(int id,int rad){
    int x=F+64*id;
    if(links.add(id)){
        // Reserved strip beyond the maximum building radius.
        int left=id==0?x-6:x-32;
        box(left,-1,28,x+31,-1,32,1);
        for(int j=left;j<=x+31;j++){
            block(j,-1,30,1);
            if(j%8==0){lamp(j,27);if(Math.abs(j-F)>3)lamp(j,33);}
        }
        for(int d=-1;d<=1;d++)block(x+d,-1,30,1);
    }
    for(int z=rad;z<=27;z++)for(int dx=-1;dx<=1;dx++)
        if(dx*dx+z*z>rad*rad&&cell(x+dx,-1,z)==0)
            block(x+dx,-1,z,dx==0?1:1);
 }
 void woods(){
    for(int i=0;i<4;i++)link(i,22);
    box(F-2,-1,33,F+2,-1,44,1);
    Random random=new Random(726);
    for(int i=0;i<3;i++){
        int z=59+36*i;
        int grass=new int[]{1,1,1}[i];
        disc(F,-2,z,22,1);disc(F,-1,z,22,grass);
        int leaves=new int[]{1,1,1}[i];
        int log=new int[]{1,1,1}[i];
        for(int side:new int[]{-1,1}){
            for(int j=-14;j<=14;j+=7){
                int x=F+side*(Math.abs(j)>10?11:17),h=8+random.nextInt(5);
                box(x,0,z+j,x,h,z+j,log);
                if(i==2)for(int a=0;a<8;a++)disc(x,h-5+a,z+j,4-a/2,leaves);
                else for(int a=-2;a<=2;a++)disc(x,h+a,z+j,6-Math.abs(a),leaves);
                box(x,h-4,z+j,x,h-4,z+j,1);
                if(i==1){
                    disc(x-side*3,3,z+j,2,1);
                    box(x-side*3,0,z+j,x-side*3,2,z+j,1);
                    block(x-side*3,2,z+j,1);
                }
            }
            if(i==1){
                disc(F+side*8,-1,z+5,5,1);
                box(F+side*8,-1,z,F+side*8,-1,z+10,1);
            }
            for(int j=0;j<3;j++){
                int x=F+side*(5+j),a=z-8+6*j;
                block(x,-1,a,grass);
            }
        }
        for(int j=0;j<65;j++){
            int a=random.nextInt(35)-17,b=random.nextInt(33)-16;
            if(Math.abs(a)<4||a*a+b*b>335||cell(F+a,0,z+b)!=0)continue;
            if(i==0)block(F+a,0,z+b,j%2==0?1:1);
            if(i==2)block(F+a,0,z+b,1);
        }
        int a=F+nests[i][0],b=nests[i][1];
        box(a-1,0,b-1,a+1,3,b+1,0);disc(a,-1,b,1,1);
        block(a,-1,b,1);
        for(int n=1;n<=4;n++)block(a-(int)Math.signum(nests[i][0])*n*2,-1,b+n%2,1);
    }
    for(int z=40;z<=148;z++){
        int a=F+(int)Math.round(Math.sin(z*.19)*1.5);
        for(int x=a-1;x<=a+1;x++)block(x,-1,z,z%3==0?1:1);
        if(z%12==0)lamp(a+3,z);
    }
    // A broken stone arch opens onto Echo Grove.
    for(int side:new int[]{-2,2})box(F+side,0,146,F+side,5,146,1);
    box(F-2,5,146,F+2,6,146,1);disc(F,-1,146,1,1);
 }
}