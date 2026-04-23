# Install

## Prerequisites

- JDK 17 (Montoya API requires it). `java -version` should print 17.x.
- Burp Suite Community or Professional 2023.x or later.
- `hydra` on your PATH for running generated commands (optional for building).

## Build the JAR

```
./gradlew shadowJar
```

Output: `build/libs/copy-as-hydra-command-<version>-all.jar`.

Run the unit tests:

```
./gradlew test
```

## Load into Burp

1. Start Burp Suite.
2. Extensions → Installed → **Add**.
3. Extension type: **Java**. Extension file: select the `-all.jar` above.
4. Check the output pane for `Copy as hydra command: extension loaded.`
5. A new **Hydra** tab appears in the top-level tab bar.

## Uninstall / upgrade

Remove the extension from Extensions → Installed, then re-add the new JAR. The Hydra tab disappears when the extension is unloaded.

## Troubleshooting

- **Tab does not appear.** Confirm JDK version; Montoya silently refuses to load extensions built against a JDK newer than the Burp JVM. Rebuild with JDK 17.
- **Context menu entry missing.** The provider only appears when the right-clicked context exposes a request (Proxy History row, Repeater, Target Site Map, Logger). Response-only contexts are skipped.
- **`unsupported` badge on a real login request.** The heuristics require either an `Authorization: Basic` header, a form-urlencoded POST body with credential-like field names, or a GET with credential-like query params. Use the dropdowns to point the extension at the right fields — the generated command will update immediately.
