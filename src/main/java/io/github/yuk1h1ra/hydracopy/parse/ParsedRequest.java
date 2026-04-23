package io.github.yuk1h1ra.hydracopy.parse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public final class ParsedRequest {

    public static final class NameValue {
        public final String name;
        public final String value;

        public NameValue(String name, String value) {
            this.name = name;
            this.value = value;
        }

        @Override
        public String toString() {
            return name + "=" + value;
        }
    }

    public static final class BasicAuth {
        public final String username;
        public final String password;

        public BasicAuth(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }

    private final String method;
    private final boolean secure;
    private final String host;
    private final int port;
    private final String path;
    private final String query;
    private final List<NameValue> queryParams;
    private final String contentType;
    private final String body;
    private final List<NameValue> bodyParams;
    private final List<NameValue> headers;
    private final BasicAuth basicAuth;

    ParsedRequest(String method,
                  boolean secure,
                  String host,
                  int port,
                  String path,
                  String query,
                  List<NameValue> queryParams,
                  String contentType,
                  String body,
                  List<NameValue> bodyParams,
                  List<NameValue> headers,
                  BasicAuth basicAuth) {
        this.method = method;
        this.secure = secure;
        this.host = host;
        this.port = port;
        this.path = path;
        this.query = query == null ? "" : query;
        this.queryParams = Collections.unmodifiableList(new ArrayList<>(queryParams));
        this.contentType = contentType;
        this.body = body == null ? "" : body;
        this.bodyParams = Collections.unmodifiableList(new ArrayList<>(bodyParams));
        this.headers = Collections.unmodifiableList(new ArrayList<>(headers));
        this.basicAuth = basicAuth;
    }

    public String method() { return method; }
    public boolean secure() { return secure; }
    public String host() { return host; }
    public int port() { return port; }
    public String path() { return path; }
    public String query() { return query; }
    public List<NameValue> queryParams() { return queryParams; }
    public String contentType() { return contentType; }
    public String body() { return body; }
    public List<NameValue> bodyParams() { return bodyParams; }
    public List<NameValue> headers() { return headers; }
    public Optional<BasicAuth> basicAuth() { return Optional.ofNullable(basicAuth); }

    public boolean isFormUrlEncoded() {
        return contentType != null
                && contentType.toLowerCase().startsWith("application/x-www-form-urlencoded");
    }
}
