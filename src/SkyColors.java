package hop;
import java.util.List;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

// Server biome samples give vanilla clients distinct water, foliage and sky tints.
final class SkyColors extends BiomeProvider {
 private static final List<Biome> palette=List.of(Biome.FLOWER_FOREST,Biome.SUNFLOWER_PLAINS,
    Biome.MUSHROOM_FIELDS,Biome.DRIPSTONE_CAVES,Biome.SNOWY_TAIGA,Biome.DARK_FOREST,
    Biome.WARM_OCEAN,Biome.CHERRY_GROVE,Biome.LUSH_CAVES,Biome.DESERT);
 public List<Biome> getBiomes(WorldInfo info){return palette;}
 public Biome getBiome(WorldInfo info,int x,int y,int z){
    if(x< -7900)return palette.get(7);
    if(Wilds.dunes(x,z)<36)return Biome.DESERT;
    if(Wilds.vent(x,z)<43)return palette.get(8);
    if(Wilds.hub(x,z)<=0)return palette.get(7);
    return palette.get(Wilds.area(x,z));
 }
}
