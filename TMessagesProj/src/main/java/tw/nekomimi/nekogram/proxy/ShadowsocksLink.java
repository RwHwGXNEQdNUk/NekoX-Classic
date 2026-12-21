package tw.nekomimi.nekogram.proxy;

import android.net.Uri;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;

/** Minimal SIP002/legacy ss:// parser and V2Ray Shadowsocks outbound config builder. */
final class ShadowsocksLink {

    final String host;
    final int port;
    final String method;
    final String password;
    final String remarks;

    private ShadowsocksLink(String host, int port, String method, String password, String remarks) {
        this.host = host;
        this.port = port;
        this.method = method;
        this.password = password;
        this.remarks = remarks;
    }

    static ShadowsocksLink parse(String link) {
        if (link == null || !link.startsWith("ss://")) {
            throw new IllegalArgumentException("not an ss:// link");
        }
        String value = link.substring("ss://".length());
        String remarks = "";
        int hash = value.indexOf('#');
        if (hash >= 0) {
            remarks = Uri.decode(value.substring(hash + 1));
            value = value.substring(0, hash);
        }
        int query = value.indexOf('?');
        if (query >= 0) {
            String queryText = value.substring(query + 1);
            value = value.substring(0, query);
            if (queryText.contains("plugin=")) {
                throw new IllegalArgumentException("Shadowsocks plugin links are not supported yet");
            }
        }
        int at = value.lastIndexOf('@');
        if (at > 0) {
            String userInfo = Uri.decode(value.substring(0, at));
            String hostPort = value.substring(at + 1);
            if (hostPort.contains("/")) {
                hostPort = hostPort.substring(0, hostPort.indexOf('/'));
            }
            String[] hp = splitHostPort(hostPort);
            String method;
            String password;
            if (userInfo.contains(":")) {
                int colon = userInfo.indexOf(':');
                method = userInfo.substring(0, colon);
                password = userInfo.substring(colon + 1);
            } else {
                String decoded = decodeBase64(userInfo);
                int colon = decoded.indexOf(':');
                if (colon < 0) throw new IllegalArgumentException("invalid ss:// user info");
                method = decoded.substring(0, colon);
                password = decoded.substring(colon + 1);
            }
            return new ShadowsocksLink(hp[0], Integer.parseInt(hp[1]), method, password, remarks);
        }
        String decoded = decodeBase64(value);
        int legacyAt = decoded.lastIndexOf('@');
        if (legacyAt < 0) throw new IllegalArgumentException("invalid legacy ss:// link");
        String credentials = decoded.substring(0, legacyAt);
        String hostPort = decoded.substring(legacyAt + 1);
        int colon = credentials.indexOf(':');
        if (colon < 0) throw new IllegalArgumentException("invalid legacy ss:// credentials");
        String[] hp = splitHostPort(hostPort);
        return new ShadowsocksLink(hp[0], Integer.parseInt(hp[1]), credentials.substring(0, colon), credentials.substring(colon + 1), remarks);
    }

    private static String[] splitHostPort(String hostPort) {
        hostPort = hostPort.trim();
        String host;
        String port;
        if (hostPort.startsWith("[")) {
            int end = hostPort.indexOf(']');
            if (end < 0 || end + 2 > hostPort.length()) throw new IllegalArgumentException("invalid IPv6 ss:// host");
            host = hostPort.substring(1, end);
            port = hostPort.substring(end + 2);
        } else {
            int colon = hostPort.lastIndexOf(':');
            if (colon < 0) throw new IllegalArgumentException("missing ss:// port");
            host = hostPort.substring(0, colon);
            port = hostPort.substring(colon + 1);
        }
        if (host.isEmpty() || port.isEmpty()) throw new IllegalArgumentException("invalid ss:// host");
        return new String[]{host, port};
    }

    private static String decodeBase64(String value) {
        try {
            byte[] data = Base64.decode(value, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            return new String(data, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            byte[] data = Base64.decode(value, Base64.DEFAULT | Base64.NO_WRAP);
            return new String(data, java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    static int findFreePort() {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new IllegalStateException("cannot allocate local port", e);
        }
    }

    String buildConfig(int localPort) {
        try {
            JSONObject config = new JSONObject();

            JSONObject inbound = new JSONObject();
            inbound.put("tag", "socks-in");
            inbound.put("listen", "127.0.0.1");
            inbound.put("port", localPort);
            inbound.put("protocol", "socks");
            JSONObject inboundSettings = new JSONObject();
            inboundSettings.put("auth", "noauth");
            inboundSettings.put("udp", true);
            inboundSettings.put("userLevel", 8);
            inbound.put("settings", inboundSettings);
            JSONArray inbounds = new JSONArray();
            inbounds.put(inbound);
            config.put("inbounds", inbounds);

            JSONObject server = new JSONObject();
            server.put("address", host);
            server.put("port", port);
            server.put("method", method);
            server.put("password", password);
            server.put("ota", false);
            server.put("level", 8);
            JSONArray servers = new JSONArray();
            servers.put(server);
            JSONObject outboundSettings = new JSONObject();
            outboundSettings.put("servers", servers);
            JSONObject outbound = new JSONObject();
            outbound.put("tag", "proxy");
            outbound.put("protocol", "shadowsocks");
            outbound.put("settings", outboundSettings);
            JSONArray outbounds = new JSONArray();
            outbounds.put(outbound);
            config.put("outbounds", outbounds);

            JSONObject rule = new JSONObject();
            rule.put("type", "field");
            JSONArray inboundTags = new JSONArray();
            inboundTags.put("socks-in");
            rule.put("inboundTag", inboundTags);
            rule.put("outboundTag", "proxy");
            JSONArray rules = new JSONArray();
            rules.put(rule);
            JSONObject routing = new JSONObject();
            routing.put("domainStrategy", "IPIfNonMatch");
            routing.put("rules", rules);
            config.put("routing", routing);

            return config.toString();
        } catch (Exception e) {
            throw new IllegalStateException("cannot build Shadowsocks config", e);
        }
    }
}
