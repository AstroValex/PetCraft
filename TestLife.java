package hop;
import java.util.*;
/** Runs directly against the compiled plugin without a Bukkit server. */
public class TestLife {
 public static void main(String[] args){
    assert Life.feeling(0,0)==1&&Life.feeling(240,0)==0;
    assert Life.feeling(900,1)==2&&Life.feeling(15,1499)==2&&Life.feeling(1500,0)==3&&Life.feeling(0,1500)==3;
    int drops=0;
    for(int roll=0;roll<100;roll++)if(Archive.rare(roll))drops++;
    assert drops==5;
    for(String species:Hop.pets)for(boolean seated:new boolean[]{false,true}){
        Fit fit=Fit.of(species).pose(species,seated);
        assert fit.brim(species,0)>fit.eye&&fit.lenses(species)>0&&fit.eyewear(species)<=1;
    }
    for(int x=224;x<=258;x++)for(int z=59;z<=63;z++)assert Wilds.height(x,z)==99;
    System.out.println("Mood thresholds, 5/100 library rolls, seven species pose ranges and Moonfall east approach passed");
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
    assert Hop.styles.length==60&&Hop.prices.length==60&&Hop.icons.length==60&&Hop.category.length==60&&Hop.modelsByStyle.length==60;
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
    System.out.println("84 unique furnishings, growth types, 60 style records, 128 shard combinations and 9000 event windows passed");
 }
}
