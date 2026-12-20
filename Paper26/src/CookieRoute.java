package hop;
import java.util.*;
final class CookieRoute {
    static final int[][][] HIDING={
        {{-38,-19,23},{-36,-20,23}},{{24,-14,23},{30,-14,23}},
        {{-46,21,40},{-45,18,40}},{{24,26,23},{29,29,23}}};
    private final List<int[]> spots=new ArrayList<>();
    private int index=-1;
    CookieRoute(){
        // One hiding place on each of four distinct climbable surfaces per round.
        int[][][] rooms=HIDING;
        Random rng=new Random();
        for(int[][] choices:rooms)spots.add(choices[rng.nextInt(choices.length)]);
        Collections.shuffle(spots);
    }
    int[] next(){if(index>=3)throw new IllegalStateException("Round complete");index++;return current();}
    int[] current(){return spots.get(index);}
}

