package io.github.yuk1h1ra.hydracopy.ui;

import burp.api.montoya.MontoyaApi;
import io.github.yuk1h1ra.hydracopy.parse.ParsedRequest;

import javax.swing.SwingUtilities;

/**
 * Owns the single Suite Tab registration. The tab is created once at
 * extension load; each context-menu invocation replaces the tab's contents
 * via {@link #loadRequest(ParsedRequest)}.
 */
public final class HydraSuiteTab {

    private final MontoyaApi api;
    private final HydraTabPanel panel;

    public HydraSuiteTab(MontoyaApi api, HydraTabPanel panel) {
        this.api = api;
        this.panel = panel;
        api.userInterface().registerSuiteTab("Hydra", panel.getComponent());
    }

    public void loadRequest(ParsedRequest req) {
        SwingUtilities.invokeLater(() -> panel.loadRequest(req));
        api.logging().logToOutput(
                "Loaded request into Hydra tab: "
                        + req.method() + " "
                        + (req.secure() ? "https://" : "http://")
                        + req.host() + req.path());
    }
}
