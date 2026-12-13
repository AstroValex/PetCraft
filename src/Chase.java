package hop;
/** One arena clock. Players earn credit for whole waves survived since joining. */
final class Chase {
    int wave,begin; boolean running;
    void start(int tick){if(!running){running=true;wave=0;begin=tick+100;}}
    int duration(){return 400+100*wave;}
    int remaining(int tick){return begin+duration()-tick;}
    boolean advance(int tick){
        if(!running||remaining(tick)>0)return false;
        wave=(wave+1)%3;begin=tick+60;return true;
    }
    boolean turbo(int tick){return wave==2||tick-begin>=320;}
}
