package hop;
import java.util.*;
class WoodsCheck {
 static final int F=2000;
 static final int[][] nests={{-12,61},{12,94},{-10,131}};
 Set<Integer> links=new HashSet<>();
 int[][][] cells=new int[490][26][225];
 int cell(int x,int y,int z){return cells[x-F+100][y+3][z+50];}
 void block(int x,int y,int z,int m){cells[x-F+100][y+3][z+50]=m;}
 void box(int x,int y,int z,int a,int b,int c,int m){
    for(int i=x;i<=a;i++)for(int j=y;j<=b;j++)for(int u=z;u<=c;u++)block(i,j,u,m);
 }
 void disc(int x,int y,int z,int r,int m){for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++)if(i*i+j*j<=r*r+1)block(x+i,y,z+j,m);}
 public static void main(String[] args){
    for(int rad:new int[]{10,14,18,22})new WoodsCheck().check(rad);
 }
 void check(int rad){
    village();woods();moonTrail();
    for(int i=0;i<4;i++){disc(F+128+64*i,-1,0,rad,1);link(i,rad);}
    Set<Integer> reachable=new HashSet<>();
    ArrayDeque<Integer> q=new ArrayDeque<>();q.add(F*1000+146);
    while(!q.isEmpty()){
      int key=q.remove(),x=key/1000,z=key%1000;
      if(z<1||z>171||x<F-87||x>F+354||cell(x,-1,z)==0||cell(x,0,z)!=0||cell(x,1,z)!=0||!reachable.add(key))continue;
      for(int d:new int[]{1,-1,1000,-1000})q.add(key+d);
    }
    for(int i=0;i<4;i++)if(!reachable.contains((F+128+64*i)*1000+1))throw new AssertionError("island "+i);
    for(int[] nest:nests)if(!reachable.contains((F+nest[0])*1000+nest[1]))throw new AssertionError(Arrays.toString(nest));
    if(!reachable.contains((F+7)*1000+49))throw new AssertionError("tower");
    for(int z:clearings)if(!reachable.contains((F-64+(int)Math.round(Math.sin(z*.07)*4))*1000+z))throw new AssertionError("moon "+z);
    for(int side:new int[]{1,-1}){
        int x=F+15*side;
        if(!reachable.contains(x*1000+12))throw new AssertionError("stairs");
        for(int step=0;step<5;step++)if(cell(x,step,11-step)==0||cell(x,step+1,11-step)!=0)throw new AssertionError("step "+step);
    }
    System.out.println("Radius "+rad+" passed: 4 homes, 3 nests, wizard path, moon trail and treehouse stairs");
 }
 void lamp(int x,int z){
    box(x,0,z,x,2,z,1);block(x,3,z,1);block(x,4,z,1);
 }
 void link(int id,int rad){
    int x=F+128+64*id;
    if(links.add(id)){
        // Reserved strip beyond the maximum building radius.
        int left=x-32;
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
 void sign(int x,int y,int z,String text){}
 void tree(int x,int z){box(x-1,0,z-1,x+1,7,z+1,1);}
 void canopy(int x,int z,int leaves){
    for(int y=0;y<5;y++)disc(x,12+y,z,8-Math.abs(y-2)*2,leaves);
    box(x-1,0,z-1,x+1,14,z+1,1);
    disc(x,4,z,6,1);
    for(int side:new int[]{-1,1}){
        for(int d:new int[]{-3,3}){
            box(x+side*3,5,z+d,x+side*3,9,z+d,1);
            block(x+side*3,8,z+d*4/3,1);
        }
        box(x+side*3,5,z-2,x+side*3,5,z+2,1);
        box(x+side*3,6,z-2,x+side*3,7,z+2,1);
        box(x+side*3,8,z-2,x+side*3,8,z+2,1);
        box(x+side*2,5,z-3,x+side*2,7,z-3,1);
        box(x+side*2,5,z+3,x+side*2,7,z+3,1);
    }
    for(int j=0;j<4;j++)box(x-5+j,9+j,z-5,x+5-j,9+j,z+5,j%2==0?1:1);
    for(int j=0;j<5;j++)box(x-1,j,z+10-j,x+1,j,z+10-j,1);
    block(x,5,z+2,1);
 }
 static final int[] clearings={26,80,134};
 void moonTrail(){
    // A second route from the village to the far side of the bell bridge.
    for(int z=-4;z<=168;z++){
        int a=F-64+(int)Math.round(Math.sin(z*.07)*4);
        int section=z<53?0:z<107?1:2;
        int floor=new int[]{1,1,1}[section];
        box(a-15,-2,z,a+15,-2,z,1);box(a-15,-1,z,a+15,-1,z,floor);
        box(a-1,-1,z,a+1,-1,z,z%3==0?1:1);
        if(z%12==0)lamp(a+3,z);
        if(z%7==0)for(int side:new int[]{-1,1}){
            int x=a+side*(z%2==0?12:8);
            int h=8+(z+7)%8;
            if(section==0){
                box(x,0,z,x,h,z,1);
                disc(x,h,z,5,1);disc(x,h+1,z,4,1);disc(x,h+2,z,2,1);
                for(int d:new int[]{-3,3})block(x+d,h+1,z,1);
            }else if(section==1){
                box(x-1,0,z,x+1,h,z,1);
                for(int d=-2;d<=2;d++)disc(x,h+d,z,7-Math.abs(d),1);
                for(int d:new int[]{-4,4}){
                    box(x+d,h-6,z,x+d,h-1,z,1);
                    block(x+d,h-7,z,1);
                }
            }else{
                box(x,0,z,x,h,z,1);
                for(int d=0;d<8;d++)disc(x,h-5+d,z,5-d/2,1);
                box(x-side*3,0,z,x-side*3,3,z,1);
                block(x-side*3,4,z,1);
            }
        }
    }
    for(int z:new int[]{3,164}){
        box(F-65,0,z-2,z==3?F-22:F,3,z+2,0);
        box(F-65,-1,z-2,F,-1,z+2,1);
        for(int d=6;d<62;d+=8)lamp(F-d,z-2);
    }
    for(int i=0;i<3;i++){
        int z=clearings[i],x=F-64+(int)Math.round(Math.sin(z*.07)*4);
        disc(x,-1,z,2,1);block(x,-1,z,1);
        sign(x,3,z,"§a"+new String[]{"Toadstool Glen","Lantern Willows","Glacier Pines"}[i]+"\n§fSneak on the light");
    }
    sign(F-8,2,3,"§e← Moon Trail\n§fBring three lights home");
    sign(F,8,3,"§6Treehouse • return with three lights");
 }
 void village(){
    disc(F,-2,1,39,1);disc(F,-1,1,39,1);
    for(int s:new int[]{-1,1}){
        canopy(F+15*s,1,s==1?1:1);
        for(int z=-19;z<=20;z+=10)tree(F+s*26,z);
        for(int d=6;d<=21;d+=5)lamp(F+s*d,16);
        disc(F+s*14,-1,21,4,1);
        box(F+7*s,-1,13,F+7*s,-1,13,1);
    }
    box(F-2,-1,-17,F+2,-1,38,1);
    box(F-16,-1,12,F+16,-1,14,1);
    disc(F,-1,9,6,1);
    box(F-10,4,1,F+10,4,3,1);
    for(int i=-9;i<=9;i++)for(int d:new int[]{1,3})block(F+i,5,d,1);
    for(int j=0;j<5;j++)tree(F-20+j*10,-17);
    sign(F,3,15,"§6Canopy Village\n§fFollow the lanterns into the Wilds ↑");
    sign(F,7,2,"§dThe Treetops");
    for(int j=1;j<6;j++)lamp(F+3,15+4*j);
    // Broad forest floor under the path between the village and homes.
    box(F+23,-2,20,F+98,-1,39,1);
    box(F+20,-1,28,F+98,-1,32,1);
    for(int j=34;j<98;j+=9){tree(F+j,22);lamp(F+j,33);}
 }
}
