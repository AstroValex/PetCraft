package hop;
import java.util.*;
final class CookieRoute {
    private final List<int[]> spots=new ArrayList<>();
    private int index=-1;
    CookieRoute(){
        for(int x:new int[]{-26,-10,10,26})for(int z:new int[]{-12,0,16})spots.add(new int[]{x,z});
        Collections.shuffle(spots);
    }
    int[] next(){if(index>=2)throw new IllegalStateException("Round complete");index++;return current();}
    int[] current(){return spots.get(index);}
}
