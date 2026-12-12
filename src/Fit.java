package hop;
/** Measurements in blocks relative to an adult avatar's feet. */
final class Fit {
    final double crown,face,eye,back,hat,glasses,size;
    Fit(double crown,double face,double eye,double back,double hat,double glasses,double size){
        this.crown=crown;this.face=face;this.eye=eye;this.back=back;
        this.hat=hat;this.glasses=glasses;this.size=size;
    }
    static Fit of(String kind){
        return switch(kind){
            case "FROG"    -> new Fit(.556,.277,.44,.385,.53,.55,.57);
            case "RABBIT"  -> new Fit(.661,.288,.454,.393,.32,.34,.47);
            case "FOX"     -> new Fit(.487,.440,.347,.366,.35,.39,.49);
            case "WOLF"    -> new Fit(.628,.460,.463,.501,.37,.34,.56);
            case "CAT"     -> new Fit(.527,.487,.381,.430,.33,.30,.45);
            case "CHICKEN" -> new Fit(.716,.325,.558,.447,.30,.255,.39);
            case "PIG"     -> new Fit(.594,.499,.426,.522,.43,.408,.64);
            default -> throw new IllegalArgumentException(kind);
        };
    }
}
