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
        drawBase();
    }
    static int mix(int a,int b,double t){
        t=Math.max(0,Math.min(1,t));
        int r=(int)((a>>16&255)*(1-t)+(b>>16&255)*t),g=(int)((a>>8&255)*(1-t)+(b>>8&255)*t),bl=(int)((a&255)*(1-t)+(b&255)*t);
        return r<<16|g<<8|bl;
    }
    /** A painted explorer's chart: soft biome colours, hill shading, foam on the coast, dotted trails. */
    void drawBase(){
        int[] hues={0x5f9e5c,0xe2b85c,0xc77a6c,0x9b8fd6,0xe4eef4,0x8a6cc0,0x5cbcaa};
        for(int u=0;u<128;u++)for(int v=0;v<128;v++){
            int x=(u-64)*5,z=(v-64)*5,n=Wilds.hash(u,v);
            double edge=Wilds.shore(x,z);int c;
            if(edge<0){
                c=mix(0x3f86b8,0x1d3f6e,Math.min(1,-edge/40.0));
                if(edge>-4)c=mix(c,0xd8f0ff,.55);                       // surf
                else if((u*3+v*5+n%3)%23==0)c=mix(c,0x9fd2f0,.45);        // little wave marks
            }else if(edge<5)c=mix(0xf3dfa8,0xe8cf90,(n%5)/5.0);
            else if(Wilds.dunes(x,z)<36)c=mix(0xf2c578,0xe0ab5a,(n%4)/4.0);
            else if(Wilds.vent(x,z)<35)c=0xc8643a;
            else if(Wilds.falls(x,z)||Wilds.height(x,z)<98)c=mix(0x58aee0,0x3b8cc8,Math.min(1,(98-Wilds.height(x,z))/6.0));
            else{
                double dc=Math.hypot(x,z);
                // the meadow melts into each biome exactly like the ground does, no hard rectangle
                double blend=Wilds.smooth((Wilds.hub(x,z)+16+Wilds.noise(x,z,12)*9)/34.0);
                c=mix(mix(0xa9cf74,0x93bd62,(n%7)/7.0),hues[Wilds.area(x,z)],blend);
                if(dc<30)c=mix(0x3c7a3e,c,dc/30);
                // hill shading: light from the north-west
                double slope=Wilds.height(x,z)-Wilds.height(x-5,z-5);
                c=slope>0?mix(c,0xffffff,Math.min(.28,slope*.05)):mix(c,0x203020,Math.min(.3,-slope*.06));
                if(n%9==0)c=mix(c,0x1e3a1e,.18);                      // stippled canopy
                if(Wilds.road(x,z))c=((u+v)%3==0)?0xfdf1cf:mix(c,0xfdf1cf,.45);
            }
            base.setRGB(u,v,c);
        }
        Graphics2D g=base.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);
        // frame
        g.setColor(new Color(0x5a4126));g.drawRect(0,0,127,127);g.setColor(new Color(0xc9a86a));g.drawRect(1,1,125,125);
        // landmarks: a gold diamond for each guide, a heart for the Great Tree
        String[] regions={"Woods","Honey","Shroom","Crystal","Frost","Moon","Lily"};
        int[][] labels={{23,43},{21,103},{23,17},{64,11},{106,26},{109,89},{90,119}};
        for(int i=0;i<7;i++){
            int[] a=Wilds.sites[i];int x=pixel(a[0]),z=pixel(a[1]);
            diamond(g,x,z,0xffd24a);
            label(g,regions[i],labels[i][0],labels[i][1]);
        }
        diamond(g,pixel(92),pixel(-122),0xff9a3c);label(g,"Dunes",82,39);
        int tx=pixel(0),tz=pixel(0);
        g.setColor(new Color(0x2c1a10));g.fillRect(tx-3,tz-2,7,5);
        g.setColor(new Color(0xff6f9c));g.fillRect(tx-2,tz-1,2,2);g.fillRect(tx+1,tz-1,2,2);g.fillRect(tx-1,tz+1,3,1);g.fillRect(tx,tz+2,1,1);
        label(g,"Tree",tx,tz-5);
        // compass rose
        int cx=117,cy=14;
        g.setColor(new Color(0x2c1a10));g.fillOval(cx-6,cy-6,13,13);
        g.setColor(new Color(0xf6e7c1));g.drawOval(cx-6,cy-6,12,12);
        g.setColor(new Color(0xff5a5a));g.fillPolygon(new int[]{cx,cx-2,cx+2},new int[]{cy-5,cy,cy},3);
        g.setColor(new Color(0xf6e7c1));g.fillPolygon(new int[]{cx,cx-2,cx+2},new int[]{cy+5,cy,cy},3);
        g.setColor(Color.WHITE);glyphs(g,"N",cx-1,cy-8);
        g.dispose();
    }
    static void diamond(Graphics2D g,int x,int z,int rgb){
        g.setColor(new Color(0x2c1a10));g.fillPolygon(new int[]{x,x+3,x,x-3},new int[]{z-3,z,z+3,z},4);
        g.setColor(new Color(rgb));g.fillPolygon(new int[]{x,x+2,x,x-2},new int[]{z-2,z,z+2,z},4);
    }
    /** Outlined lettering with no box, so the land shows through. */
    static void label(Graphics2D g,String text,int center,int y){
        int width=text.length()*4-1,x=Math.clamp(center-width/2,2,126-width);
        g.setColor(new Color(0x2c1a10));
        for(int[] o:new int[][]{{-1,0},{1,0},{0,-1},{0,1}})glyphs(g,text,x+o[0],y-3+o[1]);
        g.setColor(new Color(0xfff6dc));glyphs(g,text,x,y-3);
    }
    static void glyphs(Graphics2D g,String text,int x,int y){
        String glyphs="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_";
        String[] rows={"2575","6567","3443","6556","7467","7464","3457","5755","7227","1152","5655","4447","5755","6755","2552","6564","2553","6565","3616","7222","5557","5552","5575","5225","5522","7247","7557","2627","7347","7317","5571","7616","4677","7122","7577","7711","0007"};
        for(char c:text.toUpperCase(Locale.ROOT).toCharArray()){
            int n=glyphs.indexOf(c);
            if(n>=0)for(int j=0;j<4;j++)for(int i=0;i<3;i++)
                if(((rows[n].charAt(j)-48)&(4>>i))!=0)g.fillRect(x+i,y+j,1,1);
            x+=4;
        }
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
