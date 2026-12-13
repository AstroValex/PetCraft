package hop;
import java.util.*;
final class CookieRoute {
    private final List<int[]> spots=new ArrayList<>();
    private int index=-1;
    CookieRoute(){
        // One hiding place in each of three distinct rooms per round.
        int[][][] rooms={{{-47,-10},{-41,-29},{-19,-13}},{{46,-25},{20,-7},{47,-6}},
            {{-42,33},{-10,26},{-39,11}},{{45,33},{26,24},{9,34}}};
        Random rng=new Random();
        for(int[][] choices:rooms)spots.add(choices[rng.nextInt(choices.length)]);
        Collections.shuffle(spots);
    }
    int[] next(){if(index>=2)throw new IllegalStateException("Round complete");index++;return current();}
    int[] current(){return spots.get(index);}
}
