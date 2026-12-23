package oas.dreyka.boundlesscosmos.compat;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

/** The colours of the night, as this version of Minecraft writes them. */
public final class NightColors {
    public static final Vector3fc SKY = new Vector3f();
    public static final Vector4fc SUNSET = new Vector4f();
    public static final Vector3fc SKY_LIGHT = new Vector3f(0.48F, 0.48F, 1.0F);

    private NightColors() {
    }
}
