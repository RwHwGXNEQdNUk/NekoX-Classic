package tw.nekomimi.nekogram.proxy;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import com.v2ray.ang.dto.AngConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.ConnectionsManager;

/** Runs a NekoX-compatible V2Ray/VMess-Trojan config as a local SOCKS5 proxy. */
public class NekoProxyManager {

    private static final String PREF = "neko_proxy";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_LINK = "link";

    private static Object loader;
    private static int localPort = -1;
    private static String lastError = "";

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static String getLink() {
        return prefs().getString(KEY_LINK, "");
    }

    public static boolean isEnabled() {
        return prefs().getBoolean(KEY_ENABLED, false);
    }

    public static int getLocalPort() {
        return localPort;
    }

    public static String getLastError() {
        return lastError;
    }

    public static void setEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static void setLink(String link) {
        prefs().edit().putString(KEY_LINK, link == null ? "" : link.trim()).apply();
    }

    private static void clearMainProxyPrefs() {
        MessagesController.getGlobalMainSettings().edit()
                .putBoolean("proxy_enabled", false)
                .putString("proxy_ip", "")
                .putInt("proxy_port", 1080)
                .putString("proxy_user", "")
                .putString("proxy_pass", "")
                .putString("proxy_secret", "")
                .putBoolean("proxy_enabled_calls", false)
                .apply();
        ConnectionsManager.setProxySettings(false, "", 0, "", "", "");
    }

    public static synchronized boolean start() {
        if (loader != null && localPort > 0) {
            return true;
        }
        String link = getLink();
        if (TextUtils.isEmpty(link)) {
            lastError = "No vmess://, trojan://, ss:// or ssr:// link configured";
            return false;
        }
        try {
            Object newLoader;
            int port;
            if (link.startsWith("ssr://")) {
                ShadowsocksRLoader.Bean bean = ShadowsocksRLoader.Bean.Companion.parse(link);
                ShadowsocksRLoader ssrLoader = new ShadowsocksRLoader();
                port = ShadowsocksLink.findFreePort();
                ssrLoader.initConfig(bean, port);
                ssrLoader.start();
                newLoader = ssrLoader;
            } else {
                VmessLoader vmessLoader = new VmessLoader();
                if (link.startsWith("ss://")) {
                    ShadowsocksLink ss = ShadowsocksLink.parse(link);
                    port = ShadowsocksLink.findFreePort();
                    int started = vmessLoader.startWithConfig(ss.buildConfig(port), port);
                    if (started <= 0) {
                        lastError = "V2Ray Shadowsocks failed to start";
                        setEnabled(false);
                        clearMainProxyPrefs();
                        return false;
                    }
                } else {
                    AngConfig.VmessBean bean = VmessLoader.parseVmessLink(link);
                    vmessLoader.initConfig(bean);
                    port = vmessLoader.start();
                    if (port <= 0) {
                        lastError = "V2Ray failed to start";
                        setEnabled(false);
                        clearMainProxyPrefs();
                        return false;
                    }
                }
                newLoader = vmessLoader;
            }
            loader = newLoader;
            localPort = port;
            lastError = "";

            SharedPreferences main = MessagesController.getGlobalMainSettings();
            main.edit()
                    .putBoolean("proxy_enabled", true)
                    .putString("proxy_ip", "127.0.0.1")
                    .putInt("proxy_port", port)
                    .putString("proxy_user", "")
                    .putString("proxy_pass", "")
                    .putString("proxy_secret", "")
                    .putBoolean("proxy_enabled_calls", false)
                    .apply();
            ConnectionsManager.setProxySettings(true, "127.0.0.1", port, "", "", "");
            setEnabled(true);
            return true;
        } catch (Throwable e) {
            lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            FileLog.e(e);
            setEnabled(false);
            clearMainProxyPrefs();
            return false;
        }
    }

    public static synchronized void stop() {
        if (loader != null) {
            try {
                if (loader instanceof VmessLoader) {
                    ((VmessLoader) loader).stop();
                } else if (loader instanceof ShadowsocksRLoader) {
                    ((ShadowsocksRLoader) loader).stop();
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
            loader = null;
        }
        localPort = -1;
        SharedPreferences main = MessagesController.getGlobalMainSettings();
        main.edit()
                .putBoolean("proxy_enabled", false)
                .putString("proxy_ip", "")
                .putInt("proxy_port", 1080)
                .putString("proxy_user", "")
                .putString("proxy_pass", "")
                .putString("proxy_secret", "")
                .putBoolean("proxy_enabled_calls", false)
                .apply();
        ConnectionsManager.setProxySettings(false, "", 0, "", "", "");
        setEnabled(false);
    }

    public static void autoStart() {
        if (!isEnabled()) {
            return;
        }
        SharedPreferences main = MessagesController.getGlobalMainSettings();
        if (!main.getBoolean("proxy_enabled", false) || !"127.0.0.1".equals(main.getString("proxy_ip", ""))) {
            setEnabled(false);
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (isEnabled()) {
                start();
            }
        }, 1500);
    }
}
