package hop;
class FitCheck {
 public static void main(String[] args){
    for(String k:"FROG RABBIT FOX WOLF CAT PIG CHICKEN".split(" ")){
        Fit f=Fit.of(k);
        if(f.crown-f.eye<.09||f.face<=0||f.hat<=0||f.headZ<=0||f.headZ>=f.face||f.size<=0||
           f.back-f.size*.31<.12||f.size*.57*13.51/16>f.back)throw new AssertionError(k);
    }
    System.out.println("7 profiles passed crown clearance and wing length checks");
 }
}
