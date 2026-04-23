package io.github.yuk1h1ra.hydracopy.parse;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class RequestParser {

    private RequestParser() {}

    public static ParsedRequest fromComponents(String method,
                                               boolean secure,
                                               String host,
                                               int port,
                                               String path,
                                               String query,
                                               List<ParsedRequest.NameValue> headers,
                                               String body) {
        String contentType = findHeader(headers, "Content-Type");
        List<ParsedRequest.NameValue> queryParams = parseFormUrlEncoded(query);
        List<ParsedRequest.NameValue> bodyParams = new ArrayList<>();
        if (contentType != null
                && contentType.toLowerCase().startsWith("application/x-www-form-urlencoded")) {
            bodyParams = parseFormUrlEncoded(body);
        }
        ParsedRequest.BasicAuth basicAuth = extractBasicAuth(headers);
        return new ParsedRequest(
                method,
                secure,
                host,
                port,
                path,
                query == null ? "" : query,
                queryParams,
                contentType,
                body == null ? "" : body,
                bodyParams,
                headers,
                basicAuth
        );
    }

    /** Parse a raw HTTP/1.1 request (useful for tests and fixtures). */
    public static ParsedRequest fromRawText(String raw, boolean secure, String host, int port) {
        if (raw == null || raw.isEmpty()) {
            throw new IllegalArgumentException("raw request is empty");
        }
        String normalized = raw.replace("\r\n", "\n");
        int headerEnd = normalized.indexOf("\n\n");
        String head = headerEnd >= 0 ? normalized.substring(0, headerEnd) : normalized;
        String body = headerEnd >= 0 ? normalized.substring(headerEnd + 2) : "";

        String[] lines = head.split("\n");
        if (lines.length == 0) {
            throw new IllegalArgumentException("no request line");
        }
        String[] requestLine = lines[0].split(" ");
        if (requestLine.length < 2) {
            throw new IllegalArgumentException("malformed request line: " + lines[0]);
        }
        String method = requestLine[0];
        String rawTarget = requestLine[1];
        String path;
        String query;
        int qi = rawTarget.indexOf('?');
        if (qi >= 0) {
            path = rawTarget.substring(0, qi);
            query = rawTarget.substring(qi + 1);
        } else {
            path = rawTarget;
            query = "";
        }

        List<ParsedRequest.NameValue> headers = new ArrayList<>();
        String resolvedHost = host;
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            int colon = line.indexOf(':');
            if (colon <= 0) continue;
            String name = line.substring(0, colon).trim();
            String value = line.substring(colon + 1).trim();
            headers.add(new ParsedRequest.NameValue(name, value));
            if (name.equalsIgnoreCase("Host") && (resolvedHost == null || resolvedHost.isEmpty())) {
                resolvedHost = value;
                int hostPortSep = value.indexOf(':');
                if (hostPortSep > 0) {
                    resolvedHost = value.substring(0, hostPortSep);
                }
            }
        }

        // Absolute URI in request-line overrides Host header if present.
        if (rawTarget.startsWith("http://") || rawTarget.startsWith("https://")) {
            try {
                URI uri = new URI(rawTarget);
                resolvedHost = uri.getHost();
                path = uri.getRawPath() == null ? "/" : uri.getRawPath();
                query = uri.getRawQuery() == null ? "" : uri.getRawQuery();
            } catch (URISyntaxException ignored) {
                // fall through
            }
        }

        return fromComponents(method, secure, resolvedHost, port, path, query, headers, body);
    }

    static String findHeader(List<ParsedRequest.NameValue> headers, String name) {
        for (ParsedRequest.NameValue h : headers) {
            if (h.name.equalsIgnoreCase(name)) {
                return h.value;
            }
        }
        return null;
    }

    static List<ParsedRequest.NameValue> parseFormUrlEncoded(String encoded) {
        List<ParsedRequest.NameValue> params = new ArrayList<>();
        if (encoded == null) return params;
        // Form-urlencoded data does not contain literal whitespace, so trimming is safe.
        String trimmed = encoded.strip();
        if (trimmed.isEmpty()) return params;
        for (String pair : trimmed.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            String name;
            String value;
            if (eq >= 0) {
                name = pair.substring(0, eq);
                value = pair.substring(eq + 1);
            } else {
                name = pair;
                value = "";
            }
            params.add(new ParsedRequest.NameValue(name, value));
        }
        return params;
    }

    static ParsedRequest.BasicAuth extractBasicAuth(List<ParsedRequest.NameValue> headers) {
        String auth = findHeader(headers, "Authorization");
        if (auth == null) return null;
        String prefix = "Basic ";
        if (auth.length() <= prefix.length()
                || !auth.substring(0, prefix.length()).equalsIgnoreCase(prefix)) {
            return null;
        }
        String b64 = auth.substring(prefix.length()).trim();
        try {
            byte[] decoded = Base64.getDecoder().decode(b64);
            String userPass = new String(decoded, StandardCharsets.UTF_8);
            int sep = userPass.indexOf(':');
            if (sep < 0) {
                return new ParsedRequest.BasicAuth(userPass, "");
            }
            return new ParsedRequest.BasicAuth(
                    userPass.substring(0, sep),
                    userPass.substring(sep + 1));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
