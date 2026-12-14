package hop;
import org.joml.Quaternionf;
final class QuaternionCompat {
    static float dot(Quaternionf a, Quaternionf b) {
        return a.x*b.x+a.y*b.y+a.z*b.z+a.w*b.w;
    }
    static Quaternionf scale(Quaternionf q,float f) {
        q.x*=f;q.y*=f;q.z*=f;q.w*=f;return q;
    }
}
