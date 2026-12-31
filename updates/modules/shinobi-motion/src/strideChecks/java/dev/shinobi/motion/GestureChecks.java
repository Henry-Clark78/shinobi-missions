package dev.shinobi.motion;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import static dev.shinobi.motion.SummonContact.*;

/** Verify the view-relative sign, both planted arms and the folded knee against model geometry. */
final class GestureChecks {
    static void run() {
        for (int lead : new int[]{-1,1}) {
            Vector3f shoulder = new Vector3f(-lead*5, -10, 0).rotateY(-lead*TWIST).rotateX(LEAN)
                    .add(0,-HIP_HEIGHT,HIP_Z);
            Vector3f hand = new Vector3f(-lead,10,2).rotateX(-ARM).rotateY(-lead*INWARD).add(shoulder);
            assert Math.abs(hand.y) < .0001f : "wrist above or below floor";
            Vector3f back = new Vector3f(lead*5,-10,0).rotateY(-lead*TWIST).rotateX(LEAN)
                    .add(0,-HIP_HEIGHT,HIP_Z);
            assert shoulder.y-back.y > 3 : "opposite shoulder must rise";
            Vector3f ink = new Vector3f(-lead,10,-2).rotateX(-ARM).rotateY(-lead*INWARD).add(shoulder);
            assert Math.abs(-ink.z*.9375/16-FORWARD)<.0001 && Math.abs(-lead*ink.x*.9375/16-ACROSS)<.0001;
            assert Math.abs(6*Math.cos(THIGH) + 2 - HIP_HEIGHT)<.0001;
        }
        var cast = new SealAnimation();
        cast.begin(ID,20,0);
        for (int i=0;i<=320;i++){
            cast.sample(i/10f);
            if (i<75 || i==320) assert cast.kneel()==0;
            if (i>=140 && i<=230) assert cast.kneel()>.9999f;
        }
        assert !cast.active();
        cast.begin("amaterasu",20,0);
        assert !cast.active();
        for (int side : new int[]{1,-1}) for (int angle=-31; angle<=31; angle++)
            for (float turn : new float[]{-.72f,0f,.72f})
            for (int step=0; step<=10; step++) for (int frame=0; frame<=10; frame++) {
                float aim = angle * .05f, fall = step * .1f, weight = frame * .1f;
                var a = SealArms.orientation(.1f,.05f,.025f,side,fall,aim,turn,weight);
                var q = new Quaternionf().rotationZYX(a.z,a.y,a.x);
                var desired = new Quaternionf().rotationY(turn).rotateX(aim).rotateZYX(-side*.13f, -side*(1.26f-.57f*fall),-2.11f+.34f*fall);
                var actual = new Quaternionf().rotationZYX(.025f,.05f,.1f).slerp(desired,weight);
                assert Math.abs(actual.dot(q)) > .99999 : "arm rotation "+angle+" / "+step+" / "+frame;
            }
        for (boolean crouch : new boolean[]{false,true}) for (int turn=-7; turn<=7; turn++)
            for (int angle=-15; angle<=15; angle++) {
                float aim = angle*.1f, yaw = turn*.1f;
                var joint = SealArms.pivot(9.04f,4.31f,-13.05f,aim,yaw,crouch);
                var eye = new Vector3f(0, 1.501f*16-(crouch?1.395f:1.62f)*16/.9375f,
                        -(crouch?.27f:.25f)*16/.9375f);
                var want = new Vector3f(9.04f,4.31f-1.501f*16+1.62f*16/.9375f,-13.05f+4f/.9375f);
                assert joint.sub(eye).rotateY(-yaw).rotateX(-aim).distance(want) < .00005f;
            }
        for (int fov : new int[]{50,70,85,103,110}) for (int side : new int[]{-1,1})
            for (float fall : new float[]{0,.5f,1}) {
                var rot = SealArms.target(side,fall,.73f,-.43f);
                var origin = new Vector3f(-side*9.04f,4.31f,-13.05f);
                var wrist = rot.transform(new Vector3f(0,10,0)).add(origin);
                float scale = SealArms.fitSleeve(origin,side,fall,.73f,-.43f,fov);
                assert rot.transform(new Vector3f(0,10*scale,0)).add(origin).distance(wrist)<.00005f;
            }
        System.out.println("Checked shared hand seals, mirrored contact and recovery timing.");
    }
}
