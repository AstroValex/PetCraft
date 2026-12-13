package hop;
class ChaseCheck {
 public static void main(String[] args){
    Chase c=new Chase();c.start(0);c.start(200);
    if(c.begin!=100||c.advance(499)||!c.advance(500)||c.wave!=1||c.begin!=560)throw new AssertionError();
    if(!c.advance(1060)||!c.turbo(1120)||c.wave!=2||!c.advance(1720)||c.wave!=0)throw new AssertionError();
    c.running=false;c.start(2000);if(c.begin!=2100)throw new AssertionError();
    System.out.println("Shared countdown, late join, waves, restart passed");
 }
}
