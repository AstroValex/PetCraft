package hop;
import java.util.*;

/** Use walkable ground, independent of the animal picked. No chunk loads at startup. */
final class LanternRoute {
 record Step(int x,int y,int z){}
 interface Ground { boolean clear(int x,int y,int z); }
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
 static List<Step> path(Step start,Ground world){
    for(int d=-1;d<=1;d++)if(!world.clear(start.x+d,start.y,start.z))return List.of();
    var prev=new HashMap<Step,Step>();prev.put(start,null);
    var q=new ArrayDeque<Step>();q.add(start);
    Step end=start;
    while(!q.isEmpty()&&prev.size()<1450){
        Step p=q.removeFirst();
        int distance=Math.abs(p.x-start.x)+Math.abs(p.z-start.z);
        if(distance>Math.abs(end.x-start.x)+Math.abs(end.z-start.z))end=p;
        if(distance>=28)break;
        for(int dir=0;dir<4;dir++){
            int x=p.x+Wilds.rx(dir,0,1),z=p.z+Wilds.rz(dir,0,1);
            if(Wilds.hub(x,z)<5||Wilds.shore(x,z)<6)continue;
            for(int dy:new int[]{0,1,-1}){
                var next=new Step(x,p.y+dy,z);
                if(prev.containsKey(next))break;
                if(!world.clear(x,p.y+dy,z))continue;
                prev.put(next,p);q.addLast(next);break;
            }
        }
    }
    var route=new ArrayList<Step>();
    for(Step s=end;s!=null;s=prev.get(s))route.add(s);
    Collections.reverse(route);
    return route.size()<20?List.of():route;
 }
}
