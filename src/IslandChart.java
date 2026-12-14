package hop;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.map.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;

// One shared survey, with a separate pin per viewer. Never sample or load live chunks.
final class IslandChart extends MapRenderer {
    final BufferedImage base=new BufferedImage(128,128,BufferedImage.TYPE_INT_RGB);
    final MapView view;
    final Map<MapCanvas,Integer> last=new WeakHashMap<>();
    static int pixel(int world){return Math.clamp(64+Math.round(world/5f),2,125);}
    IslandChart(Hop h){
        super(true);
        MapView saved=h.getConfig().contains("atlas32")?Bukkit.getMap(h.getConfig().getInt("atlas32")):null;
        view=saved==null?Bukkit.createMap(h.w):saved;
        h.getConfig().set("atlas32",view.getId());h.saveConfig();
        for(MapRenderer old:view.getRenderers())view.removeRenderer(old);
        view.setTrackingPosition(false);view.addRenderer(this);
        int[] hues={0x41835a,0xe6a438,0xb65452,0x8370b9,0xb6e3f0,0x6746a0,0x34ab9a};
        Graphics2D g=base.createGraphics();
        for(int u=0;u<128;u++)for(int v=0;v<128;v++){
            int x=(u-64)*5,z=(v-64)*5;
            double edge=Wilds.shore(x,z);
            Color c=new Color(edge<0?0x183052:edge<6?0xefd69e:Wilds.dunes(x,z)<36?0xffc671:Wilds.vent(x,z)<35?0xb54a29:
                Wilds.falls(x,z)||Wilds.height(x,z)<98?0x398aca:Wilds.hub(x,z)<1?0xa0be62:hues[Wilds.area(x,z)]);
            if(edge>6&&Wilds.road(x,z))c=new Color(0xf8d69e);
            g.setColor(c);g.fillRect(u,v,1,1);
        }

        String[] regions={"Whispering","Honeyveil","Mushroom","Crystal","Frostpeak","Moonfall","Lilywater"};
        int[][] labels={{23,43},{21,103},{23,17},{64,11},{106,26},{109,89},{90,119}};
        for(int i=0;i<7;i++){
            int[] a=Wilds.sites[i];int x=pixel(a[0]),z=pixel(a[1]);
            g.setColor(Color.WHITE);g.fillRect(x-1,z-1,3,3);
            tag(g,regions[i],labels[i][0],labels[i][1]);
        }
        tag(g,"Dunes",82,39);tag(g,"Woods",23,50);tag(g,"Glen",23,24);tag(g,"Depths",64,18);
        tag(g,"Great Tree",59,53);tag(g,"Pawball",32,65);
        tag(g,"Wheel",97,52);tag(g,"Cookie Chaos",103,62);tag(g,"Freeze Tag",101,77);
        tag(g,"Millpond",53,82);tag(g,"Sunwell",58,95);tag(g,"N",119,9);
        g.setColor(new Color(0xffda6a));
        for(int[] a:new int[][]{{64,64},{51,64},{81,62},{76,66},{86,66},{64,76},{53,105}})
            g.fillRect(a[0]-1,a[1]-1,3,3);
        g.dispose();
    }
    static void tag(Graphics2D g,String text,int center,int y){
        // Five rows, three bits per row. The same glyphs on headless Linux and Windows.
        String[] glyphs={"25755","65656","34443","65556","74647","74644","34553","55755","72227","11152","55655","44447","57755","67555","25552","65644","25573","65655","34216","72222","55557","55552","55775","55255","55222","71247"};
        int width=text.length()*4-1+(int)text.toUpperCase(Locale.ROOT).chars().filter(c->c==87||c==77).count()*2,x=Math.clamp(center-width/2,1,127-width);
        g.setColor(new Color(0x18283d));g.fillRect(x-1,y-5,width+2,7);
        g.setColor(Color.WHITE);
        for(char letter:text.toUpperCase(Locale.ROOT).toCharArray()){
            if(letter=='W'||letter=='M'){
                int[] rows=letter=='W'?new int[]{17,17,21,21,10}:new int[]{17,27,21,17,17};
                for(int row=0;row<5;row++)for(int col=0;col<5;col++)
                    if((rows[row]&(16>>col))!=0)g.fillRect(x+col,y-4+row,1,1);
                x+=6;continue;
            }
            if(letter!=' ')for(int row=0;row<5;row++)for(int col=0;col<3;col++)
                if(((glyphs[letter-'A'].charAt(row)-'0')&(4>>col))!=0)g.fillRect(x+col,y-4+row,1,1);
            x+=4;
        }
    }
    ItemStack item(){
        ItemStack it=new ItemStack(org.bukkit.Material.FILLED_MAP);
        MapMeta meta=(MapMeta)it.getItemMeta();meta.setMapView(view);
        meta.setDisplayName("§aHeartwood • red pin is you");it.setItemMeta(meta);return it;
    }
    public void render(MapView map,MapCanvas canvas,Player player){
        var l=player.getLocation();int x=pixel(l.getBlockX()),z=pixel(l.getBlockZ());
        int key=x*128+z;Integer prev=last.put(canvas,key);if(prev!=null&&prev==key)return;
        if(prev==null)canvas.drawImage(0,0,base);
        else {int u=prev/128-2,v=prev%128-2;canvas.drawImage(u,v,base.getSubimage(u,v,5,5));}
        for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++)
            if(Math.abs(u)+Math.abs(v)<=2)canvas.setPixelColor(x+u,z+v,Math.abs(u)+Math.abs(v)==2?Color.WHITE:Color.RED);
    }
}
