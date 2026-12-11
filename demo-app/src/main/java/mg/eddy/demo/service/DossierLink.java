package mg.eddy.demo.service;

import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import javax.servlet.http.HttpServletRequest;

public final class DossierLink {

    private DossierLink() {}

    public static String forPatient(HttpServletRequest request, String token) {
        String host = request.getServerName();
        if (isLocalhost(host)) {
            String lan = lanAddress();
            if (lan != null) host = lan;
        }
        String origin = request.getScheme() + "://" + host;
        int port = request.getServerPort();
        if (
            !("http".equalsIgnoreCase(request.getScheme()) && port == 80) &&
            !("https".equalsIgnoreCase(request.getScheme()) && port == 443)
        ) {
            origin += ":" + port;
        }
        return origin + request.getContextPath() + "/dossier/partage?token=" + token;
    }

    static boolean isLocalhost(String host) {
        return (
            "localhost".equalsIgnoreCase(host) ||
            "127.0.0.1".equals(host) ||
            "::1".equals(host) ||
            "[::1]".equals(host)
        );
    }

    public static String lanAddress() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(InetAddress.getByName("1.1.1.1"), 53);
            InetAddress address = socket.getLocalAddress();
            if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                return address.getHostAddress();
            }
        } catch (Exception ignored) {}
        try {
            for (NetworkInterface network : Collections.list(
                NetworkInterface.getNetworkInterfaces()
            )) {
                if (!network.isUp() || network.isLoopback() || network.isVirtual()) continue;
                for (InetAddress address : Collections.list(network.getInetAddresses())) {
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (SocketException ignored) {}
        return null;
    }
}
