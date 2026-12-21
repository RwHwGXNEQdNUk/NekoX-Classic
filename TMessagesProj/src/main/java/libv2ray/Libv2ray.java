package libv2ray;

/**
 * Minimal compile-time compatibility stub for the NekoX VMess loader.
 * Replace with the real libv2ray.aar when restoring the proxy kernel.
 */
public class Libv2ray {
    public static V2RayPoint newV2RayPoint(V2RayVPNServiceSupportsSet callback, boolean eager) {
        return new V2RayPoint();
    }

    public static String checkVersionX() {
        return "libv2ray not bundled";
    }

    public static String testConfig(String config) {
        throw new UnsupportedOperationException("libv2ray is not bundled in this build");
    }
}
