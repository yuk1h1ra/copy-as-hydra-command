package io.github.yuk1h1ra.hydracopy.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BuildOptions {

    public static final class Builder {
        private String userField;
        private String passField;
        private String failString = "";
        private boolean useSuccessString = false;
        private String usersFile = "users.txt";
        private String passwordsFile = "passwords.txt";
        private int threads = 16;
        private boolean stopOnFirst = true;
        private boolean verbose = true;
        private List<String> extraArgs = new ArrayList<>();

        public Builder userField(String v) { this.userField = v; return this; }
        public Builder passField(String v) { this.passField = v; return this; }
        public Builder failString(String v) { this.failString = v == null ? "" : v; return this; }
        public Builder useSuccessString(boolean v) { this.useSuccessString = v; return this; }
        public Builder usersFile(String v) { this.usersFile = v; return this; }
        public Builder passwordsFile(String v) { this.passwordsFile = v; return this; }
        public Builder threads(int v) { this.threads = v; return this; }
        public Builder stopOnFirst(boolean v) { this.stopOnFirst = v; return this; }
        public Builder verbose(boolean v) { this.verbose = v; return this; }
        public Builder extraArgs(List<String> v) {
            this.extraArgs = v == null ? new ArrayList<>() : new ArrayList<>(v);
            return this;
        }

        public BuildOptions build() {
            return new BuildOptions(this);
        }
    }

    public final String userField;
    public final String passField;
    public final String failString;
    public final boolean useSuccessString;
    public final String usersFile;
    public final String passwordsFile;
    public final int threads;
    public final boolean stopOnFirst;
    public final boolean verbose;
    public final List<String> extraArgs;

    private BuildOptions(Builder b) {
        this.userField = b.userField;
        this.passField = b.passField;
        this.failString = b.failString;
        this.useSuccessString = b.useSuccessString;
        this.usersFile = b.usersFile;
        this.passwordsFile = b.passwordsFile;
        this.threads = b.threads;
        this.stopOnFirst = b.stopOnFirst;
        this.verbose = b.verbose;
        this.extraArgs = Collections.unmodifiableList(new ArrayList<>(b.extraArgs));
    }

    public static Builder builder() {
        return new Builder();
    }
}
