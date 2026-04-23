package io.github.yuk1h1ra.hydracopy.ui;

import io.github.yuk1h1ra.hydracopy.command.BuildOptions;
import io.github.yuk1h1ra.hydracopy.command.HydraCommand;
import io.github.yuk1h1ra.hydracopy.command.HydraCommandBuilder;
import io.github.yuk1h1ra.hydracopy.command.HydraCommandFormatter;
import io.github.yuk1h1ra.hydracopy.parse.AttackTypeResolver;
import io.github.yuk1h1ra.hydracopy.parse.FieldHeuristics;
import io.github.yuk1h1ra.hydracopy.parse.ParsedRequest;
import io.github.yuk1h1ra.hydracopy.parse.RequestParser;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.TitledBorder;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Central Swing surface for the extension. Holds the editable form and the
 * generated command output. Public methods are intended to be called on the
 * EDT; {@link HydraSuiteTab} wraps invocations in {@code invokeLater}.
 */
public final class HydraTabPanel {

    private static final String AUTHORIZATION_HEADER_CHOICE = "(Authorization header)";
    private static final List<String> FAIL_STRING_SUGGESTIONS = Arrays.asList(
            "", "Login failed", "Invalid", "incorrect", "denied", "error");
    private static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    private final JPanel root;

    private final JLabel methodLabel = new JLabel("-");
    private final JLabel urlLabel = new JLabel("-");
    private final JLabel attackTypeLabel = new JLabel("-");
    private final JTextArea sourceArea = new JTextArea(8, 80);

    private final JTextField hostField = new JTextField();
    private final JSpinner portSpinner = new JSpinner(new SpinnerNumberModel(80, 1, 65535, 1));
    private final JCheckBox sslCheckbox = new JCheckBox("HTTPS");
    private final JTextField pathField = new JTextField();

    private final JComboBox<String> userCombo = new JComboBox<>();
    private final JComboBox<String> passCombo = new JComboBox<>();

    private final JTextField failField = new JTextField();
    private final JComboBox<String> failSuggestCombo = new JComboBox<>();
    private final JCheckBox useSuccessCheckbox = new JCheckBox("Use success string instead (S=)");

    private final JTextField usersFileField = new JTextField("users.txt");
    private final JButton usersBrowseBtn = new JButton("Browse…");
    private final JTextField passwordsFileField = new JTextField("passwords.txt");
    private final JButton passwordsBrowseBtn = new JButton("Browse…");
    private final JSpinner threadsSpinner = new JSpinner(new SpinnerNumberModel(16, 1, 256, 1));
    private final JCheckBox stopOnFirstCheckbox = new JCheckBox("-f stop on first found", true);
    private final JCheckBox verboseCheckbox = new JCheckBox("-V verbose", true);
    private final JTextField extraArgsField = new JTextField();

    private final JTextArea generatedArea = new JTextArea(6, 80);
    private final JButton copyButton = new JButton("Copy");
    private final JButton resetButton = new JButton("Reset");
    private final JLabel statusLabel = new JLabel(" ");

    private ParsedRequest originalRequest;
    private final LivePreviewBinding binding;

    public HydraTabPanel() {
        this.root = new JPanel();
        this.root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        this.root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        sourceArea.setEditable(false);
        sourceArea.setFont(MONO);
        sourceArea.setLineWrap(false);

        generatedArea.setEditable(true); // allow manual tweaks
        generatedArea.setFont(MONO);
        generatedArea.setLineWrap(true);
        generatedArea.setWrapStyleWord(false);

        failSuggestCombo.setModel(new DefaultComboBoxModel<>(FAIL_STRING_SUGGESTIONS.toArray(new String[0])));
        failSuggestCombo.addActionListener(e -> {
            Object sel = failSuggestCombo.getSelectedItem();
            if (sel != null && !((String) sel).isEmpty()) {
                failField.setText((String) sel);
            }
        });

        usersBrowseBtn.addActionListener(e -> pickInto(usersFileField));
        passwordsBrowseBtn.addActionListener(e -> pickInto(passwordsFileField));

        copyButton.addActionListener(e -> {
            String text = generatedArea.getText();
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(text), null);
            flashStatus("Copied to clipboard (" + text.length() + " chars)");
        });
        resetButton.addActionListener(e -> {
            if (originalRequest != null) {
                applyRequest(originalRequest);
                flashStatus("Reset to original request");
            }
        });

        root.add(buildSourceSection());
        root.add(Box.createVerticalStrut(6));
        root.add(buildTargetSection());
        root.add(Box.createVerticalStrut(6));
        root.add(buildCredentialsSection());
        root.add(Box.createVerticalStrut(6));
        root.add(buildFailureSection());
        root.add(Box.createVerticalStrut(6));
        root.add(buildOptionsSection());
        root.add(Box.createVerticalStrut(6));
        root.add(buildGeneratedSection());

        this.binding = new LivePreviewBinding(this::rebuildPreview);
        binding.bindTextField(hostField);
        binding.bindTextField(pathField);
        binding.bindTextField(failField);
        binding.bindTextField(usersFileField);
        binding.bindTextField(passwordsFileField);
        binding.bindTextField(extraArgsField);
        binding.bindCombo(userCombo);
        binding.bindCombo(passCombo);
        binding.bindCheckBox(sslCheckbox);
        binding.bindCheckBox(useSuccessCheckbox);
        binding.bindCheckBox(stopOnFirstCheckbox);
        binding.bindCheckBox(verboseCheckbox);
        binding.bindSpinner(portSpinner);
        binding.bindSpinner(threadsSpinner);
    }

    public JComponent getComponent() {
        JScrollPane scroll = new JScrollPane(root);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    /** Load a parsed request into the UI and recompute the preview. */
    public void loadRequest(ParsedRequest req) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> loadRequest(req));
            return;
        }
        this.originalRequest = req;
        applyRequest(req);
        flashStatus("Loaded " + req.method() + " " + req.host() + req.path());
    }

    // ---------- internals ----------

    private void applyRequest(ParsedRequest req) {
        binding.mute();
        try {
            methodLabel.setText(req.method());
            urlLabel.setText(buildDisplayUrl(req));
            attackTypeLabel.setText(describeAttackType(req));
            sourceArea.setText(renderSource(req));
            sourceArea.setCaretPosition(0);

            hostField.setText(req.host() == null ? "" : req.host());
            portSpinner.setValue(req.port() > 0 ? req.port() : (req.secure() ? 443 : 80));
            sslCheckbox.setSelected(req.secure());
            pathField.setText(req.path() == null ? "/" : req.path());

            List<String> paramNames = collectParamNames(req);
            setComboModel(userCombo, paramNames, FieldHeuristics.guessUserField(paramsForMatching(req)));
            setComboModel(passCombo, paramNames, FieldHeuristics.guessPasswordField(paramsForMatching(req)));

            failField.setText("");
            failSuggestCombo.setSelectedIndex(0);
            useSuccessCheckbox.setSelected(false);
            extraArgsField.setText("");
        } finally {
            binding.unmute();
        }
        rebuildPreview();
    }

    private void rebuildPreview() {
        if (originalRequest == null) {
            generatedArea.setText("");
            return;
        }
        ParsedRequest edited = editedRequest();
        BuildOptions opts = BuildOptions.builder()
                .userField(selectedField(userCombo))
                .passField(selectedField(passCombo))
                .failString(failField.getText())
                .useSuccessString(useSuccessCheckbox.isSelected())
                .usersFile(usersFileField.getText())
                .passwordsFile(passwordsFileField.getText())
                .threads((Integer) threadsSpinner.getValue())
                .stopOnFirst(stopOnFirstCheckbox.isSelected())
                .verbose(verboseCheckbox.isSelected())
                .extraArgs(splitExtraArgs(extraArgsField.getText()))
                .build();
        HydraCommand cmd = HydraCommandBuilder.build(edited, opts);
        String formatted = HydraCommandFormatter.format(cmd);
        generatedArea.setText(formatted);
        attackTypeLabel.setText(describeAttackType(edited));
    }

    private ParsedRequest editedRequest() {
        int port = (Integer) portSpinner.getValue();
        return RequestParser.fromComponents(
                originalRequest.method(),
                sslCheckbox.isSelected(),
                hostField.getText(),
                port,
                pathField.getText(),
                originalRequest.query(),
                originalRequest.headers(),
                originalRequest.body());
    }

    private static String selectedField(JComboBox<String> combo) {
        Object sel = combo.getSelectedItem();
        if (sel == null) return null;
        String s = (String) sel;
        if (s.isEmpty() || AUTHORIZATION_HEADER_CHOICE.equals(s)) return null;
        return s;
    }

    private static List<String> splitExtraArgs(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        for (String token : raw.trim().split("\\s+")) {
            if (!token.isEmpty()) out.add(token);
        }
        return out;
    }

    private static List<String> collectParamNames(ParsedRequest req) {
        Set<String> seen = new LinkedHashSet<>();
        seen.add("");
        for (ParsedRequest.NameValue nv : req.bodyParams()) seen.add(nv.name);
        for (ParsedRequest.NameValue nv : req.queryParams()) seen.add(nv.name);
        if (req.basicAuth().isPresent()) seen.add(AUTHORIZATION_HEADER_CHOICE);
        return new ArrayList<>(seen);
    }

    private static List<ParsedRequest.NameValue> paramsForMatching(ParsedRequest req) {
        List<ParsedRequest.NameValue> merged = new ArrayList<>();
        merged.addAll(req.bodyParams());
        merged.addAll(req.queryParams());
        return merged;
    }

    private static void setComboModel(JComboBox<String> combo, List<String> names, String selected) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>(names.toArray(new String[0]));
        combo.setModel(model);
        if (selected != null && names.contains(selected)) {
            combo.setSelectedItem(selected);
        } else {
            combo.setSelectedIndex(0);
        }
    }

    private static String describeAttackType(ParsedRequest req) {
        AttackTypeResolver.AttackType type = AttackTypeResolver.resolve(req);
        switch (type) {
            case HTTP_GET_BASIC:   return req.secure() ? "https-get (Basic auth)" : "http-get (Basic auth)";
            case HTTP_POST_FORM:   return req.secure() ? "https-post-form" : "http-post-form";
            case HTTP_GET_FORM:    return req.secure() ? "https-get-form" : "http-get-form";
            case UNSUPPORTED:
            default:               return "unsupported (default: post-form template)";
        }
    }

    private static String buildDisplayUrl(ParsedRequest req) {
        StringBuilder sb = new StringBuilder();
        sb.append(req.secure() ? "https://" : "http://");
        sb.append(req.host() == null ? "" : req.host());
        int port = req.port();
        boolean defaultPort = (req.secure() && port == 443) || (!req.secure() && port == 80) || port <= 0;
        if (!defaultPort) sb.append(':').append(port);
        sb.append(req.path() == null ? "/" : req.path());
        if (req.query() != null && !req.query().isEmpty()) sb.append('?').append(req.query());
        return sb.toString();
    }

    private static String renderSource(ParsedRequest req) {
        StringBuilder sb = new StringBuilder();
        sb.append(req.method()).append(' ').append(req.path());
        if (req.query() != null && !req.query().isEmpty()) sb.append('?').append(req.query());
        sb.append(" HTTP/1.1\n");
        for (ParsedRequest.NameValue h : req.headers()) {
            sb.append(h.name).append(": ").append(h.value).append('\n');
        }
        if (req.body() != null && !req.body().isEmpty()) {
            sb.append('\n').append(req.body());
        }
        return sb.toString();
    }

    private void pickInto(JTextField field) {
        JFileChooser chooser = new JFileChooser();
        int res = chooser.showOpenDialog(root);
        if (res == JFileChooser.APPROVE_OPTION) {
            field.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void flashStatus(String msg) {
        statusLabel.setText(msg);
    }

    // ---------- layout helpers ----------

    private JPanel buildSourceSection() {
        JPanel p = titled("Source Request");
        JPanel header = new JPanel(new GridBagLayout());
        GridBagConstraints c = gbc();
        c.gridx = 0; c.gridy = 0; header.add(new JLabel("Method:"), c);
        c.gridx = 1; c.weightx = 0; header.add(methodLabel, c);
        c.gridx = 2; c.weightx = 0; header.add(new JLabel("URL:"), c);
        c.gridx = 3; c.weightx = 1; header.add(urlLabel, c);
        c.gridx = 0; c.gridy = 1; c.weightx = 0; header.add(new JLabel("Attack type:"), c);
        c.gridx = 1; c.gridwidth = 3; c.weightx = 1; header.add(attackTypeLabel, c);
        p.add(header);
        JScrollPane sp = new JScrollPane(sourceArea);
        sp.setPreferredSize(new Dimension(800, 160));
        p.add(sp);
        return p;
    }

    private JPanel buildTargetSection() {
        JPanel p = titled("Target");
        JPanel grid = new JPanel(new GridBagLayout());
        GridBagConstraints c = gbc();
        c.gridx = 0; c.gridy = 0; grid.add(new JLabel("Host"), c);
        c.gridx = 1; c.weightx = 1; grid.add(hostField, c);
        c.gridx = 2; c.weightx = 0; grid.add(new JLabel("Port"), c);
        c.gridx = 3; c.weightx = 0; grid.add(portSpinner, c);
        c.gridx = 4; c.weightx = 0; grid.add(sslCheckbox, c);
        c.gridx = 0; c.gridy = 1; grid.add(new JLabel("Path"), c);
        c.gridx = 1; c.gridwidth = 4; c.weightx = 1; grid.add(pathField, c);
        p.add(grid);
        return p;
    }

    private JPanel buildCredentialsSection() {
        JPanel p = titled("Credentials Mapping");
        JPanel grid = new JPanel(new GridBagLayout());
        GridBagConstraints c = gbc();
        c.gridx = 0; c.gridy = 0; grid.add(new JLabel("Username field"), c);
        c.gridx = 1; c.weightx = 1; grid.add(userCombo, c);
        c.gridx = 0; c.gridy = 1; c.weightx = 0; grid.add(new JLabel("Password field"), c);
        c.gridx = 1; c.weightx = 1; grid.add(passCombo, c);
        p.add(grid);
        return p;
    }

    private JPanel buildFailureSection() {
        JPanel p = titled("Failure Condition");
        JPanel grid = new JPanel(new GridBagLayout());
        GridBagConstraints c = gbc();
        c.gridx = 0; c.gridy = 0; grid.add(new JLabel("F= string"), c);
        c.gridx = 1; c.weightx = 1; grid.add(failField, c);
        c.gridx = 2; c.weightx = 0; grid.add(new JLabel("Preset"), c);
        c.gridx = 3; c.weightx = 0; grid.add(failSuggestCombo, c);
        c.gridx = 0; c.gridy = 1; c.gridwidth = 4; c.weightx = 1; grid.add(useSuccessCheckbox, c);
        p.add(grid);
        return p;
    }

    private JPanel buildOptionsSection() {
        JPanel p = titled("Hydra Options");
        JPanel grid = new JPanel(new GridBagLayout());
        GridBagConstraints c = gbc();
        c.gridx = 0; c.gridy = 0; grid.add(new JLabel("-L users file"), c);
        c.gridx = 1; c.weightx = 1; grid.add(usersFileField, c);
        c.gridx = 2; c.weightx = 0; grid.add(usersBrowseBtn, c);
        c.gridx = 0; c.gridy = 1; c.weightx = 0; grid.add(new JLabel("-P passwords file"), c);
        c.gridx = 1; c.weightx = 1; grid.add(passwordsFileField, c);
        c.gridx = 2; c.weightx = 0; grid.add(passwordsBrowseBtn, c);
        c.gridx = 0; c.gridy = 2; grid.add(new JLabel("-t threads"), c);
        c.gridx = 1; c.weightx = 0; grid.add(threadsSpinner, c);
        c.gridx = 2; c.gridwidth = 1; grid.add(stopOnFirstCheckbox, c);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 1; grid.add(verboseCheckbox, c);
        c.gridx = 0; c.gridy = 4; grid.add(new JLabel("Extra args"), c);
        c.gridx = 1; c.gridwidth = 2; c.weightx = 1; grid.add(extraArgsField, c);
        p.add(grid);
        return p;
    }

    private JPanel buildGeneratedSection() {
        JPanel p = titled("Generated Command");
        JScrollPane sp = new JScrollPane(generatedArea);
        sp.setPreferredSize(new Dimension(800, 140));
        p.add(sp);
        JPanel buttons = new JPanel(new GridBagLayout());
        GridBagConstraints c = gbc();
        c.gridx = 0; c.gridy = 0; c.weightx = 0; buttons.add(copyButton, c);
        c.gridx = 1; c.weightx = 0; buttons.add(resetButton, c);
        c.gridx = 2; c.weightx = 1; buttons.add(statusLabel, c);
        p.add(buttons);
        return p;
    }

    private static JPanel titled(String title) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new TitledBorder(title));
        return p;
    }

    private static GridBagConstraints gbc() {
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 4, 2, 4);
        c.gridwidth = 1;
        return c;
    }
}
