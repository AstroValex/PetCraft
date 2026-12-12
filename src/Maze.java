package hop;
import java.util.*;
public class Maze {
    static final int N=17;
    boolean[][] open=new boolean[N][N];
    Random rng;
    Maze(long seed){rng=new Random(seed); carve(1,1);}
    void carve(int x,int z){
        open[x][z]=true;
        var dirs=new ArrayList<>(List.of(1,-1,2,-2));
        Collections.shuffle(dirs,rng);
        for(int d:dirs){
            int a=x+2*(d%2), b=z+2*(d/2);
            if(a>0&&b>0&&a<N-1&&b<N-1&&!open[a][b]){
                open[(x+a)/2][(z+b)/2]=true;
                carve(a,b);
            }
        }
    }
    public static void main(String[] args){
        for(int i=0;i<1000;i++){
            var m=new Maze(i);
            var q=new ArrayDeque<Integer>(); q.add(18);
            int count=0;
            while(!q.isEmpty()){
                int p=q.remove(),x=p/N,z=p%N;
                if(!m.open[x][z])continue;
                m.open[x][z]=false; count++;
                for(int d:new int[]{1,-1,N,-N})q.add(p+d);
            }
            if(count!=127||m.open[15][15])throw new AssertionError(i);
        }
        System.out.println("1000 connected mazes passed");
    }
}
