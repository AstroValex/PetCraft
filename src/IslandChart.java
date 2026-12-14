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
    final Hop h;
    final Map<MapCanvas,String> last=new WeakHashMap<>();
    final Map<MapCanvas,Integer> next=new WeakHashMap<>();
    static int pixel(int world){return Math.clamp(64+Math.round(world/5f),2,125);}
    IslandChart(Hop h){
        super(true);this.h=h;
        MapView saved=h.getConfig().contains("atlas37")?Bukkit.getMap(h.getConfig().getInt("atlas37")):null;
        view=saved==null?Bukkit.createMap(h.w):saved;
        h.getConfig().set("atlas37",view.getId());h.saveConfig();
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

        String[] regions={"Woods","Honey","Shroom","Crystal","Frost","Moon","Lily"};
        int[][] labels={{23,43},{21,103},{23,17},{64,11},{106,26},{109,89},{90,119}};
        for(int i=0;i<7;i++){
            int[] a=Wilds.sites[i];int x=pixel(a[0]),z=pixel(a[1]);
            g.setColor(Color.WHITE);g.fillRect(x-1,z-1,3,3);
            tag(g,regions[i],labels[i][0],labels[i][1]);
        }
        tag(g,"Dunes",82,39);
        tag(g,"Tree",59,53);tag(g,"Pawball",32,65);
        tag(g,"Wheel",97,52);tag(g,"Cookies",107,62);tag(g,"Freeze",104,77);
        tag(g,"Millpond",53,82);tag(g,"Sunwell",58,95);tag(g,"N",119,9);
        g.setColor(new Color(0xffda6a));
        for(int[] a:new int[][]{{64,64},{51,64},{81,62},{76,66},{86,66},{64,76},{53,105}})
            g.fillRect(a[0]-1,a[1]-1,3,3);
        g.dispose();
    }
    static void tag(Graphics2D g,String text,int center,int y){
        String glyphs="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_";
        String[] rows={"2575","6567","3443","6556","7467","7464","3457","5755","7227","1152","5655","4447","5755","6755","2552","6564","2553","6565","3616","7222","5557","5552","5575","5225","5522","7247","7557","2627","7347","7317","5571","7616","4677","7122","7577","7711","0007"};
        int width=text.length()*4-1,x=Math.clamp(center-width/2,1,127-width);
        g.setColor(new Color(0x18283d));g.fillRect(x-1,y-4,width+2,6);
        g.setColor(Color.WHITE);
        for(char c:text.toUpperCase(Locale.ROOT).toCharArray()){
            int n=glyphs.indexOf(c);
            if(n>=0)for(int j=0;j<4;j++)for(int i=0;i<3;i++)
                if(((rows[n].charAt(j)-48)&(4>>i))!=0)g.fillRect(x+i,y-3+j,1,1);
            x+=4;
        }
    }
    ItemStack item(){
        ItemStack it=new ItemStack(org.bukkit.Material.FILLED_MAP);
        MapMeta meta=(MapMeta)it.getItemMeta();meta.setMapView(view);
        meta.setDisplayName("§aHeartwood • red pin is you");it.setItemMeta(meta);return it;
    }
    record Pin(int x,int z,String name,String animal){}
    static void face(Graphics2D g,int x,int y,String kind){
        int[] bitmap=switch(kind){
            case "CAT"->new int[]{17,27,31,21,14};
            case "FOX"->new int[]{17,31,21,14,4};
            case "RABBIT"->new int[]{10,10,31,21,14};
            case "WOLF"->new int[]{17,31,21,31,10};
            case "FROG"->new int[]{10,31,21,31,14};
            case "PIG"->new int[]{27,31,21,14,31};
            default->new int[]{4,14,21,31,4};
        };
        g.setColor(new Color(0x18283d));g.fillRect(x-1,y-1,7,7);
        g.setColor(new Color(switch(kind){
            case "FOX"->0xff8924;case "FROG"->0x84ef53;case "PIG"->0xff8fa4;
            case "CAT"->0xffce60;case "WOLF"->0xacc8ee;default->0xfffafa;}));
        for(int j=0;j<5;j++)for(int i=0;i<5;i++)if((bitmap[j]&(16>>i))!=0)g.fillRect(x+i,y+j,1,1);
        if(kind.equals("CHICKEN")){g.setColor(Color.RED);g.fillRect(x+2,y,1,1);g.setColor(Color.ORANGE);g.fillRect(x+2,y+3,1,1);}
    }
    public void render(MapView map,MapCanvas canvas,Player player){
        if(next.getOrDefault(canvas,-1)>h.t)return;
        next.put(canvas,h.t+10);
        var l=player.getLocation();int x=pixel(l.getBlockX()),z=pixel(l.getBlockZ());
        var pins=new ArrayList<Pin>();
        for(var e:h.users.entrySet()){
            Player q=e.getKey();var r=e.getValue();
            if(q==player||q.getWorld()!=h.w||r.flat||r.mirror||r.match!=null||r.surveying||!h.chosen(q)
                ||h.stat(player,"friend."+q.getUniqueId())!=1||h.stat(q,"friend."+player.getUniqueId())!=1)continue;
            var loc=q.getLocation();
            pins.add(new Pin(pixel(loc.getBlockX()),pixel(loc.getBlockZ()),q.getName(),r.kind));
        }
        String key=x+","+z+pins;if(key.equals(last.put(canvas,key)))return;
        BufferedImage frame=new BufferedImage(128,128,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=frame.createGraphics();g.drawImage(base,0,0,null);
        var used=new ArrayList<Rectangle>();used.add(new Rectangle(x-2,z-2,5,5));
        for(Pin f:pins)used.add(new Rectangle(f.x-1,f.z-1,3,3));
        for(Pin f:pins){
            String name=f.name.substring(0,Math.min(10,f.name.length()));
            int width=8+4*name.length();
            for(int j=0;j<32;j++){
                int v=f.z+(j%2==0?-10:4)+(j%2==0?-8:8)*(j/2);
                int u=Math.clamp(f.x-width/2,1,127-width);
                Rectangle box=new Rectangle(u,v,width,7);
                if(v<0||v>121||used.stream().anyMatch(box::intersects))continue;
                boolean busy=false;
                for(int a=u;a<u+width&&!busy;a++)for(int b=v;b<v+7;b++)
                    if((base.getRGB(a,b)&0xffffff)==0x18283d){busy=true;break;}
                if(busy)continue;
                used.add(box);g.setColor(Color.CYAN);g.drawLine(f.x,f.z,f.x,v+3);
                face(g,u+1,v+1,f.animal);tag(g,name,u+7+name.length()*2,v+4);break;
            }
        }
        for(Pin f:pins){g.setColor(Color.CYAN);g.fillRect(f.x-1,f.z-1,3,3);}
        g.dispose();canvas.drawImage(0,0,frame);
        for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++)
            if(Math.abs(u)+Math.abs(v)<=2)canvas.setPixelColor(x+u,z+v,Math.abs(u)+Math.abs(v)==2?Color.WHITE:Color.RED);
    }
}
