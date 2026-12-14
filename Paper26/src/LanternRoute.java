package hop;
import java.util.*;

/** Use walkable ground, independent of the animal picked. No chunk loads at startup. */
final class LanternRoute {
 record Step(int x,int y,int z){}

 static List<Step> lamps(){
    List<Step> lights=new ArrayList<>();
    for(int a=-30;a<=30;a++)for(int b=-30;b<=30;b++){
        int n=Wilds.hash(a,b),x=a*10+2+n%6,z=b*10+2+(n/9)%6;
        if(n%17!=2||!Wilds.anchor(x,z,n))continue;
        int y=Wilds.height(x,z);
        if(Wilds.arch(x,z,n,y))lights.add(new Step(x,y+1,z));
    }
    return lights;
 }
 // Build on the exact generated terrain at package time, never load a chain
 // of distant chunks on the main server thread during a race invitation.
 interface Surface {int at(int x,int z);}
 static int cell(int x,int z){return (x+320)*640+z+320;}
 static Step step(int id,int[] height){return new Step(id/640-320,height[id],id%640-320);}
 static int id(Step s){return cell(s.x,s.z);}
 static List<List<Step>> courses(List<Step> lamps,Surface map){
    int[] y=new int[640*640],q=new int[y.length],prev=new int[y.length];
    for(int x=-296;x<=296;x++)for(int z=-296;z<=296;z++)
        if(Wilds.hub(x,z)>5&&Wilds.shore(x,z)>6)y[cell(x,z)]=map.at(x,z);
    var gates=lamps.stream().filter(s->y[id(s)]==s.y&&y[id(s)+640]==s.y&&y[id(s)-640]==s.y).toList();
    var legs=new LinkedHashMap<Step,Map<Step,List<Step>>>();
    int[] offsets={1,-1,640,-640};
    for(Step a:gates){
        Arrays.fill(prev,-1);int head=0,tail=1;
        q[0]=id(a);prev[id(a)]=0;
        while(head<tail){
            int i=q[head++];
            for(int d:offsets){
                int j=i+d;
                if(prev[j]==-1&&Math.abs(y[i]-y[j])<=1){
                    prev[j]=i;q[tail++]=j;
                }
            }
        }
        var edges=new LinkedHashMap<Step,List<Step>>();
        legs.put(a,edges);
        for(Step b:gates)if(b!=a&&prev[id(b)]!=-1){
            List<Step> path=new ArrayList<>();
            for(int i=id(b);i!=0&&path.size()<=360;i=prev[i])path.add(step(i,y));
            if(path.size()>360||path.size()<34)continue;
            Collections.reverse(path);edges.put(b,path);
        }
    }
    var out=new ArrayList<List<Step>>();
    for(Step a:gates){
        int best=Integer.MAX_VALUE;List<Step> route=null;
        for(var first:legs.get(a).entrySet())for(var second:legs.get(first.getKey()).entrySet()){
            Step c=second.getKey();
            if(Wilds.area(a.x,a.z)==Wilds.area(c.x,c.z))continue;
            int n=first.getValue().size()+second.getValue().size()-1;
            if(n<220||n>420)continue;
            int score=Math.abs(310-n);
            if(score>=best)continue;
            var path=new ArrayList<>(first.getValue());
            path.addAll(second.getValue().subList(1,second.getValue().size()));
            score+=(n-new HashSet<>(path).size())*6;
            if(score<best){best=score;route=path;}
        }
        if(route!=null)out.add(route);
    }
    return out;
 }
}
