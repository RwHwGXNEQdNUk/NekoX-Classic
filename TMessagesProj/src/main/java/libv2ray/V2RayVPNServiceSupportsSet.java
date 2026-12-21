package libv2ray;

/**
 * Minimal compile-time compatibility stub for the NekoX VMess loader.
 * The real libv2ray AAR is intentionally not bundled in this MVP build.
 */
public interface V2RayVPNServiceSupportsSet {
    long onEmitStatus(long p0, String p1);
    long setup(String p0);
    long prepare();
    long shutdown();
    boolean protect(long p0);
}
