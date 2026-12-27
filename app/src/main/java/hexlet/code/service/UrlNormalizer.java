package hexlet.code.service;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Locale;
import java.util.Optional;

public final class UrlNormalizer {
    public Optional<String> normalize(String value) {
        try {
            return Optional.of(normalizeUrl(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private String normalizeUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("URL is empty");
        }
        try {
            URI uri = new URI(value.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || scheme.isBlank() || host == null || host.isBlank()) {
                throw new IllegalArgumentException("URL must have a scheme and host");
            }
            validatePort(uri);
            URL url = uri.toURL();
            String normalized =
                    url.getProtocol().toLowerCase(Locale.ROOT)
                            + "://"
                            + host.toLowerCase(Locale.ROOT);
            return url.getPort() < 0 ? normalized : normalized + ":" + url.getPort();
        } catch (URISyntaxException | MalformedURLException exception) {
            throw new IllegalArgumentException("Invalid URL", exception);
        }
    }

    private void validatePort(URI uri) {
        String authority = uri.getRawAuthority();
        String server = authority.substring(authority.lastIndexOf('@') + 1);
        String portValue = null;

        if (server.startsWith("[")) {
            int closingBracket = server.indexOf(']');
            if (closingBracket < 0) {
                throw new IllegalArgumentException("Invalid URL host");
            }
            String suffix = server.substring(closingBracket + 1);
            if (!suffix.isEmpty()) {
                if (!suffix.startsWith(":")) {
                    throw new IllegalArgumentException("Invalid URL port");
                }
                portValue = suffix.substring(1);
            }
        } else {
            int colon = server.lastIndexOf(':');
            if (colon >= 0) {
                if (server.indexOf(':') != colon) {
                    throw new IllegalArgumentException("IPv6 hosts must be enclosed in brackets");
                }
                portValue = server.substring(colon + 1);
            }
        }

        if (portValue == null) {
            return;
        }
        if (portValue.isEmpty()
                || !portValue.chars().allMatch(character -> character >= '0' && character <= '9')) {
            throw new IllegalArgumentException("URL port must be numeric");
        }
        try {
            int port = Integer.parseInt(portValue);
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("URL port must be between 1 and 65535");
            }
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("URL port must be between 1 and 65535", exception);
        }
    }
}
