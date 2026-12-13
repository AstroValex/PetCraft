package hop;
import java.util.*;
// Breadth-first search to the nearest reachable tile, even if a pet sits on furniture.
class Route {
 static final int W=97,H=37;
 static int id(int x,int z){return (x+48)*H+z+18;}
 static int x(int i){return i/H-48;}
 static int z(int i){return i%H-18;}
 static int next(boolean[] free,int start,int tx,int tz){
    int[] parent=new int[free.length],q=new int[free.length];
    Arrays.fill(parent,-1);parent[start]=start;q[0]=start;
    int best=start,dist=Integer.MAX_VALUE;
    for(int h=0,end=1;h<end;h++){
        int i=q[h],dx=x(i)-tx,dz=z(i)-tz,d=dx*dx+dz*dz;
        if(d<dist){best=i;dist=d;if(d==0)break;}
        for(int step:new int[]{1,-1,H,-H}){
            int j=i+step;
            if(j>=0&&j<free.length&&free[j]&&parent[j]<0&&Math.abs(z(i)-z(j))<=1){
                parent[j]=i;q[end++]=j;
            }
        }
    }
    while(parent[best]!=start&&best!=start)best=parent[best];
    return best;
 }
}
