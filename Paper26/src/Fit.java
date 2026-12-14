package hop;
/** Measurements in blocks relative to an adult avatar's feet. */
final class Fit {
    final double crown,face,eye,back,hat,headZ,size;
    Fit(double crown,double face,double eye,double back,double hat,double headZ,double size){
        this.crown=crown;this.face=face;this.eye=eye;this.back=back;
        this.hat=hat;this.headZ=headZ;this.size=size;
    }
    double eyewear(String species){
        return switch(species){
            case "RABBIT"->.91;case "CHICKEN"->.99;
            case "FOX","PIG"->.95;
            case "CAT"->.99;case "FROG"->.94;
            case "WOLF"->.92;
            default->.90;
        };
    }
    double brim(String species,int style){
        double clearance=switch(species){
            case "WOLF","FOX"->.013;
            case "RABBIT"->.042;case "PIG"->-.022;case "FROG"->.019;
            default->.009;
        };
        return crown-clearance+(style==7?.039:0);
    }
    double lenses(String species){
        return face-switch(species){
            case "WOLF" -> .089; case "CAT" -> -.022; case "FOX" -> .003;
            case "PIG" -> -.021;case "RABBIT" -> .012; case "CHICKEN" -> .004; case "FROG" -> .02; default -> .03;
        };
    }
    Fit pose(String species,boolean seated){
        if(!seated)return this;
        return switch(species){
            // Vanilla sitting fox raises the head 6.5 model pixels and draws it
            // 2.75 pixels back. Convert with the same adult scale as the avatar.
            case "FOX" -> new Fit(crown+6.5*.61/16,face-2.75*.61/16,eye+6.5*.61/16,
                back+.047,hat,headZ-2.75*.61/16,size);
            case "CAT" -> new Fit(crown+.126,face-.061,eye+.13,back-.036,hat,headZ-.061,size);
            case "WOLF" -> new Fit(crown-.014,face-.027,eye-.014,back-.092,hat,headZ-.027,size);
            default -> this;
        };
    }
    record Anchor(double x,double y,double z,double scale){}
    Anchor anchor(String kind,boolean seated,int style,boolean coat){
        double rear=seated&&kind.equals("FOX")?-.105:seated&&kind.equals("CAT")?-.073:kind.equals("CHICKEN")?0:-.037;
        return switch(Hop.category[style]){
            case 0->new Anchor(0,brim(kind,style),headZ,hat*(style==7?1.16:1.02));
            case 1->new Anchor(0,eye-.004,lenses(kind),eyewear(kind));
            case 2->new Anchor(0,back,rear,1);
            case 3->{
                double hinge=switch(kind){case "CHICKEN","FOX","CAT"->.065;case "FROG","PIG"->.12;default->.084;};
                double lift=coat?(styleLift(kind,seated)):.028;
                yield new Anchor(hinge,back+lift,rear+.013,size*(seated?.68:.84));
            }
            case 4->new Anchor(hat*.59,crown+(kind.equals("RABBIT")?.146:.079),headZ+hat*.27,Math.min(.25,hat*.77));
            default->throw new IllegalArgumentException("Not a wearable");
        };
    }
    double styleLift(String kind,boolean seated){
        return seated&&kind.equals("FOX")?.062:.081;
    }
    static Fit of(String kind){
        return switch(kind){
            // brim height, lens plane, eye line, torso top, brim size, head center, wing size
            case "FROG"    -> new Fit(.564,.335,.462,.443,.49,.123,.57);
            case "RABBIT"  -> new Fit(.563,.352,.466,.408,.30,.212,.47);
            case "FOX"     -> new Fit(.368,.318,.253,.419,.335,.195,.49);
            case "WOLF"    -> new Fit(.542,.481,.446,.503,.348,.31,.56);
            case "CAT"     -> new Fit(.435,.462,.355,.379,.266,.324,.45);
            case "CHICKEN" -> new Fit(.688,.289,.586,.509,.229,.183,.39);
            case "PIG"     -> new Fit(.567,.564,.421,.55,.385,.384,.64);
            default -> throw new IllegalArgumentException(kind);
        };
    }
}
