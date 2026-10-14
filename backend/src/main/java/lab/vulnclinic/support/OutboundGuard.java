package lab.vulnclinic.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

/**
 * Outbound request policy for features that fetch remote resources. Loopback and public hosts are allowed;
 * private, link-local and other internal address space is blocked unless LAB_ALLOW_PRIVATE_NETWORKS=true.
 */
@Component
public class OutboundGuard {
    private final boolean allowPrivate;

    public OutboundGuard(@Value("${lab.allow-private-networks:false}") boolean allowPrivate) {
        this.allowPrivate = allowPrivate;
    }

    public boolean allowed(URI uri) {
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) return false;
        String host = uri.getHost();
        if (host == null) return false;
        try {
            for (InetAddress a : InetAddress.getAllByName(host)) {
                if (a.isLoopbackAddress()) continue;
                if (!allowPrivate && isInternal(a)) return false;
            }
        } catch (UnknownHostException e) {
            return false;
        }
        return true;
    }

    private static boolean isInternal(InetAddress a) {
        if (a.isAnyLocalAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isMulticastAddress()) {
            return true;
        }
        byte[] b = a.getAddress();
        if (b.length == 4) {
            int b0 = b[0] & 0xFF;
            int b1 = b[1] & 0xFF;
            return b0 == 0 || (b0 == 100 && (b1 & 0xC0) == 64);
        }
        return b.length == 16 && (b[0] & 0xFE) == 0xFC;
    }
}
