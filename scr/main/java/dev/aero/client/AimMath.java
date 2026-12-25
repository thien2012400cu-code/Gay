package dev.aero.client;

/** Minecraft angles in degrees: yaw 0 looks toward +Z, 90 toward -X; positive pitch looks down. */
public final class AimMath {
    private AimMath() {}

    public static float yawTo(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static float pitchTo(double dx, double dy, double dz) {
        return (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    public static float wrap(float degrees) {
        float result = degrees % 360f;
        if (result >= 180f) result -= 360f;
        if (result < -180f) result += 360f;
        return result;
    }

    public static float step(float delta, float max) {
        return Math.max(-max, Math.min(max, delta));
    }
}
