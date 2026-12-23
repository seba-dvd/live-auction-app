package ro.unitbv.liveauction.gateway.filter;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.http.server.reactive.ServerHttpRequest;

/**
 * The address of the browser behind a request. In production nginx is in front of the gateway and appends the address
 * it sees to {@code X-Forwarded-For}. The header is believed only when the connection comes from a private address (our
 * proxy), and it is read from the right, skipping private addresses: what the client itself wrote is on the left.
 */
final class ClientAddress {

    /** Only literal addresses, so that a header can never cause a DNS lookup. */
    private static final Pattern LITERAL = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}|[0-9a-fA-F:.]*:[0-9a-fA-F:.]*");
    private static final int IPV6_NETWORK_BYTES = 8;

    private ClientAddress() { }

    static String of(ServerHttpRequest request) {
        InetSocketAddress remote = request.getRemoteAddress();
        if (remote == null || remote.getAddress() == null) {
            return "unknown";
        }
        InetAddress client = remote.getAddress();
        List<String> forwarded = request.getHeaders().getOrEmpty("X-Forwarded-For").stream()
                .flatMap(value -> Arrays.stream(value.split(",")))
                .map(String::trim)
                .toList();
        for (int i = forwarded.size() - 1; i >= 0 && isPrivate(client); i--) {
            InetAddress previous = parse(forwarded.get(i));
            if (previous == null) {
                break;
            }
            client = previous;
        }
        return key(client);
    }

    /** One IPv6 customer owns a whole /64, so its addresses count as one. */
    private static String key(InetAddress address) {
        byte[] bytes = address.getAddress();
        return bytes.length == 4 ? address.getHostAddress()
                : HexFormat.ofDelimiter(":").formatHex(bytes, 0, IPV6_NETWORK_BYTES) + "::/64";
    }

    private static boolean isPrivate(InetAddress address) {
        boolean uniqueLocalIpv6 = address.getAddress().length == 16 && (address.getAddress()[0] & 0xfe) == 0xfc;
        return address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress()
                || uniqueLocalIpv6;
    }

    private static InetAddress parse(String value) {
        if (!LITERAL.matcher(value).matches()) {
            return null;
        }
        try {
            return InetAddress.getByName(value);
        } catch (UnknownHostException ex) {
            return null;
        }
    }
}
