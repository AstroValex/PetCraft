package hop;
import java.util.*;
/** Runs directly against the compiled plugin without a Bukkit server. */
public class TestLife {
 public static void main(String[] args){
    int n=Hop.blocks.length;
    assert n==84&&n==Hop.furniture.length&&n==Hop.required.length&&n==Hop.cost.length;
    assert new HashSet<>(Arrays.asList(Hop.blocks)).size()==n;
    assert new HashSet<>(Arrays.asList(Hop.furniture)).size()==n;
    for(int i=0;i<n;i++){
        assert Nest.index(Hop.blocks[i])==i;
        assert Hop.required[i]>=1&&Hop.cost[i]>=0;
        if(i>=12)assert Nest.height(i)>0&&Nest.height(i)<=2;
        assert Nest.plant(Hop.blocks[i])==(i==3||i>=52&&i<60);
    }
    assert Hop.styles.length==58&&Hop.prices.length==58&&Hop.icons.length==58&&Hop.category.length==58&&Hop.modelsByStyle.length==58;
    for(int bits=0;bits<=127;bits++){
        long owned=((long)bits<<13)|0xff000000000000L|0x1fff;
        assert Life.fragments(owned)==bits;
    }
    for(int cycle=33000;cycle<34000;cycle++){
        int seen=0;
        for(int slot=0;slot<9;slot++){
            int w=9*cycle+slot,i=Life.rotation(w);
            assert i!=Life.rotation(w-1);
            assert i>=0&&i<Life.tasks.length&&Life.events[i]!=null;
            for(int dest:Life.routes[i])assert dest>=0&&dest<7;
            seen|=1<<i;
        }
        assert seen==511;
    }
    System.out.println("84 unique furnishings, growth types, 58 style records, 128 shard combinations and 9000 event windows passed");
 }
}
