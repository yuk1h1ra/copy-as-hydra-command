package io.github.yuk1h1ra.hydracopy.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public final class HydraCommand {
    private final List<String> flags;
    private final Integer port;
    private final String host;
    private final String service;
    private final String serviceSpec;

    public HydraCommand(List<String> flags,
                        Integer port,
                        String host,
                        String service,
                        String serviceSpec) {
        this.flags = Collections.unmodifiableList(new ArrayList<>(flags));
        this.port = port;
        this.host = host;
        this.service = service;
        this.serviceSpec = serviceSpec;
    }

    public List<String> flags() { return flags; }
    public Optional<Integer> port() { return Optional.ofNullable(port); }
    public String host() { return host; }
    public String service() { return service; }
    public Optional<String> serviceSpec() { return Optional.ofNullable(serviceSpec); }
}
