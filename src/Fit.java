package hop;
/** Measurements in blocks relative to an adult avatar's feet. */
final class Fit {
    final double crown,face,eye,back,hat,headZ,size;
    Fit(double crown,double face,double eye,double back,double hat,double headZ,double size){
        this.crown=crown;this.face=face;this.eye=eye;this.back=back;
        this.hat=hat;this.headZ=headZ;this.size=size;
    }
    static Fit of(String kind){
        return switch(kind){
            // brim height, lens plane, eye line, torso top, brim size, head center, wing size
            case "FROG"    -> new Fit(.535,.283,.439,.392,.49,.123,.57);
            case "RABBIT"  -> new Fit(.563,.343,.461,.392,.30,.212,.47);
            case "FOX"     -> new Fit(.450,.464,.345,.391,.335,.325,.49);
            case "WOLF"    -> new Fit(.559,.470,.438,.504,.32,.339,.56);
            case "CAT"     -> new Fit(.441,.457,.347,.342,.253,.349,.45);
            case "CHICKEN" -> new Fit(.681,.291,.564,.421,.249,.184,.39);
            case "PIG"     -> new Fit(.568,.548,.424,.543,.385,.384,.64);
            default -> throw new IllegalArgumentException(kind);
        };
    }
}
