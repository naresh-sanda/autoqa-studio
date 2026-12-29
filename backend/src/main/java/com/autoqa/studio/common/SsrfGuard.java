package com.autoqa.studio.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SsrfGuard {

    private final boolean allowPrivateNetworks;
    private final Set<String> allowedHosts;

    public SsrfGuard(
            @Value("${autoqa.ssrf.allow-private-networks:false}") boolean allowPrivateNetworks,
            @Value("${autoqa.ssrf.allowed-hosts:}") String allowedHostsCsv
    ) {
        this.allowPrivateNetworks = allowPrivateNetworks;
        this.allowedHosts = Arrays.stream(allowedHostsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    public void validateUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new SsrfBlockedException("Target URL must not be blank");
        }

        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            throw new SsrfBlockedException("Invalid target URL syntax: " + rawUrl);
        }

        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new SsrfBlockedException("Only http and https schemes are permitted");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new SsrfBlockedException("Target URL must include a valid host");
        }

        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (allowedHosts.contains(normalizedHost)) {
            return;
        }

        if (normalizedHost.equals("169.254.169.254") || normalizedHost.equals("metadata.google.internal")) {
            throw new SsrfBlockedException("Cloud metadata endpoints are blocked");
        }

        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(normalizedHost);
        } catch (UnknownHostException ex) {
            throw new SsrfBlockedException("Unable to resolve target host: " + normalizedHost);
        }

        for (InetAddress address : addresses) {
            validateAddress(address, normalizedHost);
        }
    }

    void validateAddress(InetAddress address, String host) {
        if (address.isLinkLocalAddress() || address.isMulticastAddress() || address.isAnyLocalAddress()) {
            throw new SsrfBlockedException("Blocked link-local/metadata/multicast target: " + host);
        }
        if (!allowPrivateNetworks && (address.isLoopbackAddress() || address.isSiteLocalAddress())) {
            throw new SsrfBlockedException("Blocked private or loopback network target: " + host);
        }
    }

    public static class SsrfBlockedException extends RuntimeException {
        public SsrfBlockedException(String message) {
            super(message);
        }
    }
}
