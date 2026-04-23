package io.github.yuk1h1ra.hydracopy;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import io.github.yuk1h1ra.hydracopy.action.ContextMenuProvider;
import io.github.yuk1h1ra.hydracopy.ui.HydraSuiteTab;
import io.github.yuk1h1ra.hydracopy.ui.HydraTabPanel;

import javax.swing.SwingUtilities;

/** Entry point registered in {@code META-INF/services/burp.api.montoya.BurpExtension}. */
public final class HydraExtension implements BurpExtension {

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName("Copy as hydra command");

        HydraTabPanel panel = new HydraTabPanel();
        HydraSuiteTab tab = new HydraSuiteTab(api, panel);
        api.userInterface().registerContextMenuItemsProvider(new ContextMenuProvider(api, tab));

        SwingUtilities.invokeLater(() ->
                api.logging().logToOutput("Copy as hydra command: extension loaded."));
    }
}
