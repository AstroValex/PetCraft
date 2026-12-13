package hop;
import java.util.*;
final class CookieRoute {
    private final List<int[]> spots=new ArrayList<>();
    private int index=-1;
    CookieRoute(){
        // One hiding place in each of four distinct rooms per round.
        int[][][] rooms=Arenas.hiding;
        Random rng=new Random();
        for(int[][] choices:rooms)spots.add(choices[rng.nextInt(choices.length)]);
        Collections.shuffle(spots);
    }
    int[] next(){if(index>=3)throw new IllegalStateException("Round complete");index++;return current();}
    int[] current(){return spots.get(index);}
}
