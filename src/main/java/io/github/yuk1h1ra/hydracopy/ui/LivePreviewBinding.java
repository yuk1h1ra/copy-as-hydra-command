package io.github.yuk1h1ra.hydracopy.ui;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.event.ChangeListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Fans listener events from every editable control into a single callback
 * used to rebuild the Generated Command preview. {@link #mute()} /
 * {@link #unmute()} bracket bulk updates (e.g. {@code loadRequest}) so the
 * preview is recomputed only once at the end.
 */
final class LivePreviewBinding {

    private final Runnable onChange;
    private boolean muted;

    LivePreviewBinding(Runnable onChange) {
        this.onChange = onChange;
    }

    void mute() { this.muted = true; }
    void unmute() { this.muted = false; }

    void bindTextField(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { fire(); }
            @Override public void removeUpdate(DocumentEvent e) { fire(); }
            @Override public void changedUpdate(DocumentEvent e) { fire(); }
        });
    }

    void bindCombo(JComboBox<?> combo) {
        combo.addActionListener(e -> fire());
    }

    void bindCheckBox(JCheckBox box) {
        box.addItemListener(e -> fire());
    }

    void bindSpinner(JSpinner spinner) {
        ChangeListener listener = e -> fire();
        spinner.addChangeListener(listener);
    }

    private void fire() {
        if (muted) return;
        onChange.run();
    }
}
