"""Test lighting state/harvest palette, new catalog indices and safe swing geometry."""
from pathlib import Path
import re,subprocess,tempfile
h=Path('src/Hop.java').read_text();n=Path('src/Nest.java').read_text();w=Path('src/Wheel.java').read_text();s=Path('src/IslandSwings.java').read_text();art=Path('art/furniture.py').read_text()
def extract(text,start,end):return text[text.index(start):text.index(end,text.index(start))]
for name in ('blocks','furniture','required','cost'):
    values=re.search(r'\b'+name+r'=\{(.*?)\}',h,re.S).group(1).split(',')
    assert len(values)==140,(name,len(values))
assert 'begin(p,"Travel")' not in h
assert 'wheel.openFriends(p)' in h and 'wheel.openPerson(p,a)' in h
assert '"Remove friend"' in w and '"Invitations"' in w and '"Visit home"' in w
assert 'r.undo=null;put(host,"revision"' in h and 'plaza.xp(p,xp)' in h
assert 'roomLightNodes' in n and 'lightOriginal' in n and 'getMaterial().isAir()' in n
assert 'C[136]=firepit' in art and 'C[139]=garden_lamp' in art and 'TINTED_LIGHTS' in art
source='class CozyCheck {\n'+extract(n,' static boolean treePlant(', ' static double height(')+extract(s,' static final int PERIOD=', ' static final Set<Material> GROUND=')+'''
 public static void main(String[] args){
   assert treePlant(57)&&treePlant(59)&&treePlant(117)&&!treePlant(52);
   for(int i:new int[]{5,8,44,45,46,47,48,49,50,51,118,119,120,121,125,126,127,136,137,138,139}){
       assert lamp(i)&&lightPower(i,1)==0&&lightPower(i,0)>=12;
       assert lightState(i,1).equals("off");
       if(colorLamp(i)){
           assert lightState(i,3).equals("3");
           assert lightHue(i,2)!=lightHue(i,3);
       }
   }
   assert !lamp(89)&&!lamp(117)&&lightPower(89,0)==0;
   assert lightPower(136,0)==15&&lightPower(137,0)==15;
   for(int k=0;k<DURATION;k++){
       assert Math.abs(angle(k))<=.54;
       assert Math.abs(swingZ(k))<1.4;
       assert swingY(k)>=0&&swingY(k)<.4;
       assert Math.abs(swingZ(k)*swingZ(k)+Math.pow(2.7-swingY(k),2)-2.7*2.7)<1e-7;
   }
   System.out.println("Loft lights, color states, garden harvesting and bounded swing pendulum verified");
 }
}'''
with tempfile.TemporaryDirectory() as td:
    f=Path(td)/'CozyCheck.java';f.write_text(source);subprocess.run(['java','-ea',str(f)],check=True)
