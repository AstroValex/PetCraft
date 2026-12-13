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
            case "FROG"    -> new Fit(.564,.335,.462,.443,.49,.123,.57);
            case "RABBIT"  -> new Fit(.563,.352,.466,.408,.30,.212,.47);
            case "FOX"     -> new Fit(.459,.481,.363,.405,.335,.325,.49);
            case "WOLF"    -> new Fit(.56,.481,.452,.518,.32,.339,.56);
            case "CAT"     -> new Fit(.447,.462,.355,.354,.253,.349,.45);
            case "CHICKEN" -> new Fit(.681,.307,.571,.432,.249,.184,.39);
            case "PIG"     -> new Fit(.567,.564,.421,.55,.385,.384,.64);
            default -> throw new IllegalArgumentException(kind);
        };
    }
}
