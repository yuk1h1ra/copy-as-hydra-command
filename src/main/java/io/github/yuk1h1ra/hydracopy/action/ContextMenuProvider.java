package io.github.yuk1h1ra.hydracopy.action;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import burp.api.montoya.ui.contextmenu.MessageEditorHttpRequestResponse;
import io.github.yuk1h1ra.hydracopy.parse.ParsedRequest;
import io.github.yuk1h1ra.hydracopy.parse.RequestParser;
import io.github.yuk1h1ra.hydracopy.ui.HydraSuiteTab;

import javax.swing.JMenuItem;
import java.awt.Component;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Registers the "Copy as hydra command" entry in Burp's right-click menu.
 * When clicked, converts the selected {@link HttpRequest} into a
 * {@link ParsedRequest} (parse/command packages stay Montoya-free) and
 * hands it to the suite tab.
 */
public final class ContextMenuProvider implements ContextMenuItemsProvider {

    private final MontoyaApi api;
    private final HydraSuiteTab tab;

    public ContextMenuProvider(MontoyaApi api, HydraSuiteTab tab) {
        this.api = api;
        this.tab = tab;
    }

    @Override
    public List<Component> provideMenuItems(ContextMenuEvent event) {
        Optional<HttpRequest> request = pickRequest(event);
        if (request.isEmpty()) {
            return Collections.emptyList();
        }
        JMenuItem item = new JMenuItem("Copy as hydra command");
        item.addActionListener(e -> {
            try {
                ParsedRequest parsed = toParsedRequest(request.get());
                tab.loadRequest(parsed);
            } catch (RuntimeException ex) {
                api.logging().logToError("Copy as hydra command: " + ex);
            }
        });
        return Collections.singletonList(item);
    }

    private static Optional<HttpRequest> pickRequest(ContextMenuEvent event) {
        Optional<MessageEditorHttpRequestResponse> editor = event.messageEditorRequestResponse();
        if (editor.isPresent()) {
            HttpRequestResponse rr = editor.get().requestResponse();
            if (rr != null && rr.request() != null) {
                return Optional.of(rr.request());
            }
        }
        for (HttpRequestResponse rr : event.selectedRequestResponses()) {
            if (rr != null && rr.request() != null) {
                return Optional.of(rr.request());
            }
        }
        return Optional.empty();
    }

    static ParsedRequest toParsedRequest(HttpRequest request) {
        String method = request.method();

        boolean secure;
        String host;
        int port;
        HttpService service = request.httpService();
        if (service != null) {
            secure = service.secure();
            host = service.host();
            port = service.port();
        } else {
            URI uri = parseUrl(request.url());
            secure = "https".equalsIgnoreCase(uri.getScheme());
            host = uri.getHost();
            port = uri.getPort() > 0 ? uri.getPort() : (secure ? 443 : 80);
        }

        URI uri = parseUrl(request.url());
        String path = (uri.getRawPath() == null || uri.getRawPath().isEmpty()) ? "/" : uri.getRawPath();
        String query = uri.getRawQuery() == null ? "" : uri.getRawQuery();

        List<ParsedRequest.NameValue> headers = new ArrayList<>();
        for (HttpHeader h : request.headers()) {
            headers.add(new ParsedRequest.NameValue(h.name(), h.value()));
        }
        String body = request.bodyToString();
        return RequestParser.fromComponents(method, secure, host, port, path, query, headers, body);
    }

    private static URI parseUrl(String url) {
        try {
            return new URI(url);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Unparseable request URL: " + url, e);
        }
    }
}
