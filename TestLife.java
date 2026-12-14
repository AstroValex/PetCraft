package hop;
import java.util.*;
/** Runs directly against the compiled plugin without a Bukkit server. */
public class TestLife {
 public static void main(String[] args){
    assert Life.feeling(0,0)==1&&Life.feeling(240,0)==0;
    assert Life.feeling(900,1)==2&&Life.feeling(15,1499)==2&&Life.feeling(1500,0)==3&&Life.feeling(0,1500)==3;
    assert Commons.parse("1000")==1000&&Commons.parse("10234")==10234;
    for(String bad:new String[]{"","123","0000","-100"," 1000","1000a","9999999999"})assert Commons.parse(bad)==-1;
    assert Commons.admission(true,1)&&Commons.admission(false,0)&&!Commons.admission(false,1);
    assert Hop.songs.length==7&&Hop.tracks.length==Hop.songs.length&&Hop.clues.length==Hop.songs.length;
    assert Nest.melodies.length==7&&Nest.tempo.length==7;
    int drops=0;
    for(int roll=0;roll<100;roll++)if(Archive.rare(roll))drops++;
    assert drops==5;
    assert java.util.stream.IntStream.range(0,100).filter(RootWatch::drop).count()==2;
    for(int x=-103;x<=138;x++)for(int z=-72;z<=96;z++)assert RootWatch.region(x,z)==-1;
    for(int i=0;i<7;i++)assert RootWatch.region(Wilds.sites[i][0],Wilds.sites[i][1])==i;
    assert RootWatch.region(92,-122)==7;
    assert Nest.footprint(4490,122).length==0;
    assert Nest.footprint(4492,122).length==6;
    assert Nest.footprint(7492,122).length==0;
    assert Arrays.equals(Nest.footprint(4520,124),new int[]{4500,4520,4540,5500,5520,5540});
    assert Nest.footprint(4500,124).length==0;
    assert Nest.footprint(4500,119).length==1;
    assert Nest.floors.length==9&&Nest.walls.length==9;
    assert Math.abs(Fit.of("FOX").anchor("FOX",false,1,false).y()-.249)<.001;
    assert Math.abs(Fit.of("CHICKEN").anchor("CHICKEN",false,1,false).z()-.285)<.001;
    System.out.println("Patrol exclusions, eight regions, crown odds, mural clearances and lens anchors passed");
    for(String species:Hop.pets)for(boolean seated:new boolean[]{false,true}){
        Fit fit=Fit.of(species).pose(species,seated);
        for(int style=0;style<Hop.styles.length;style++)if(Hop.category[style]!=5){
            for(boolean coat:new boolean[]{true,false}){
                var a=fit.anchor(species,seated,style,coat);
                assert a.scale()>0&&a.y()>.1&&a.y()<1;
                if(Hop.category[style]==4)assert a.y()>fit.crown&&a.z()>fit.headZ;
                for(int yaw=0;yaw<360;yaw++){
                    double rad=Math.toRadians(yaw),sin=Math.sin(rad),cos=Math.cos(rad);
                    double x=a.x()*cos-a.z()*sin,z=a.x()*sin+a.z()*cos;
                    assert Math.abs(x*cos+z*sin-a.x())<1e-8&&Math.abs(z*cos-x*sin-a.z())<1e-8;
                    assert Math.hypot(x,z)<.75;
                }
            }
        }
        assert fit.brim(species,0)>fit.eye&&fit.lenses(species)>0&&fit.eyewear(species)<=1;
    }
    for(int x=224;x<=258;x++)for(int z=59;z<=63;z++)assert Wilds.height(x,z)==99;
    System.out.println("Mood thresholds, 5/100 library rolls, seven species pose ranges and Moonfall east approach passed");
    int n=Hop.blocks.length;
    assert n==128&&n==Hop.furniture.length&&n==Hop.required.length&&n==Hop.cost.length;
    assert new HashSet<>(Arrays.asList(Hop.blocks)).size()==n;
    assert new HashSet<>(Arrays.asList(Hop.furniture)).size()==n;
    var data=new org.bukkit.configuration.file.YamlConfiguration();
    String prefix="heartwoodPlayers.example.";
    data.set(prefix+"acorns",131);data.set(prefix+"reserve.decor.571","BOOKSHELF");
    data.set(prefix+"decor.571","RED_WOOL");data.set(prefix+"turn.571",2);
    data.set(prefix+"finish.wall",3);data.set(prefix+"water.577",482);data.set(prefix+"off.579",1);
    Nest.swapSections(data,prefix,"before36");
    assert !data.contains(prefix+"decor")&&!data.contains(prefix+"finish");
    data.set(prefix+"decor.572","LIGHT_GRAY_WOOL");
    Nest.swapSections(data,prefix,"before36");
    assert data.getString(prefix+"decor.571").equals("RED_WOOL")&&data.getInt(prefix+"turn.571")==2;
    assert data.getInt(prefix+"water.577")==482&&data.getInt(prefix+"off.579")==1&&data.getInt(prefix+"finish.wall")==3;
    Nest.swapSections(data,prefix,"reserve");
    assert data.getString(prefix+"decor.571").equals("BOOKSHELF");
    assert data.getString(prefix+"before36.decor.572").equals("LIGHT_GRAY_WOOL")&&data.getInt(prefix+"acorns")==131;
    System.out.println("Bukkit configuration migration and layout swaps passed");
    var catalogue=new HashSet<Integer>();
    for(int[] group:Nest.catalog){
        assert group.length<=14;
        for(int item:group)assert catalogue.add(item)&&item<n;
        assert Nest.cycle(0,-1,group.length)==group.length-1&&Nest.cycle(group.length-1,1,group.length)==0;
    }
    assert catalogue.size()==n;
    for(int turn=0;turn<4;turn++){
        int squares=0;
        for(int u=-7;u<=7;u++)for(int v=25;v<=39;v++)if(Nest.covers(3000+32*20+8,85,turn,u,v))squares++;
        assert squares==15&&Nest.valid(85,turn,0,32)&&!Nest.valid(85,turn,7,39);
        assert !Nest.valid(84,turn,0,28)&&Nest.valid(84,turn,0,32);
    }
    Fit fox=Fit.of("FOX"),sit=fox.pose("FOX",true);
    assert sit.eye>fox.eye+.2&&sit.headZ<fox.headZ&&sit.lenses("FOX")<fox.lenses("FOX");
    for(int track=0;track<7;track++)for(int t=0;t<128;t++){
        int note=Nest.melody(track,t);
        assert note>=-1&&note<=24&&note==Nest.melody(track,t+128);
    }
    for(int length=20;length<=100;length++){
        assert Festival.progress(-60,length)==0&&Festival.progress(5*(length-1),length)==length-1;
        for(int t=0;t<5*(length-1);t++)assert Festival.progress(t,length)<length-1;
    }
    System.out.println("Furniture catalogue, rug footprints, fox offsets, music loops and practice pace passed");
    for(int i=0;i<n;i++){
        assert Nest.index(Hop.blocks[i])==i;
        assert Hop.required[i]>=1&&Hop.cost[i]>=0;
        if(i>=12)assert Nest.height(i)>0&&Nest.height(i)<=2;
        assert Nest.plant(Hop.blocks[i])==(i==3||i>=52&&i<60);
    }
    assert Hop.styles.length==81&&Hop.prices.length==81&&Hop.icons.length==81&&Hop.category.length==81&&Hop.modelsByStyle.length==81;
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
    System.out.println("128 unique furnishings, growth types, 81 style records, 128 shard combinations and 9000 event windows passed");
 }
}
