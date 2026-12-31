package dev.shinobi.motion;

import net.minecraft.client.model.geom.ModelPart;

/** Local angle of the shin relative to the thigh. All unsplit parts stay at zero. */
public interface Knee {
    float shinobi$getFlex();
    float shinobi$getWaist();
    void shinobi$setJoint(float flex, float waist);

    static Knee of(ModelPart part) {
        return (Knee) (Object) part;
    }
}
