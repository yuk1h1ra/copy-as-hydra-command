# Copy as Hydra Command

A Burp Suite extension that copies selected HTTP requests as ready-to-run [THC-Hydra](https://github.com/vanhauser-thc/thc-hydra) commands.

![Hydra tab screenshot](docs/screenshots/01-hydra-tab.png)

## Features

- **Context menu integration** — right-click any request in Proxy History, Repeater, Target, or Logger and choose *Copy as hydra command*.
- **Hydra tab** — live command preview with editable fields (wordlists, threads, verbose flag, failure string).
- **Auto-detection** of attack type, username field, and password field from the request heuristics.

### Supported attack types

| HTTP pattern | Hydra module |
|---|---|
| POST with form-urlencoded body | `http-post-form` |
| GET with query parameters | `http-get-form` |
| `Authorization: Basic` header | `http-get` / `https-get` |

## Requirements

- **Burp Suite** Community or Professional 2023.x or later (Montoya API ≥ 2024.12)
- **JDK 17** to build the extension
- **THC-Hydra** installed separately and on your `$PATH` to run the generated commands

## Build

```bash
./gradlew shadowJar
```

Output: `build/libs/copy-as-hydra-command-0.1.0-all.jar`

## Install

1. Open Burp Suite.
2. Go to **Extensions → Installed → Add**.
3. Set *Extension type* to **Java** and select the `-all.jar` built above.
4. Confirm the Output pane shows `Copy as hydra command: extension loaded.`
5. A **Hydra** tab appears in the top-level tab bar.

See [`docs/install.md`](docs/install.md) for detailed instructions and troubleshooting.

## Usage

1. Capture a login request in Burp (e.g. via Proxy → HTTP history).
2. Right-click the request row → **Copy as hydra command**.
3. Switch to the **Hydra** tab.
4. Review the auto-detected fields. Adjust wordlists, thread count, and the failure/success string.
5. Click **Copy** — the command is ready to paste into your terminal.

## Limitations

- CSRF tokens are copied verbatim and are **not** refreshed automatically. Use this extension against targets where the token is static or not validated (e.g. DVWA Low security), or handle token rotation externally.
- Multipart (`multipart/form-data`) bodies are not supported.
- Only standard HTTP Basic Auth is detected; Digest, NTLM, and Bearer token schemes are not.

## Development

Run unit tests:

```bash
./gradlew test
```

For end-to-end verification against DVWA, see [`docs/verify.md`](docs/verify.md).

## Ethical use

> Use this extension **only** against systems you are explicitly authorized to test.  
> Unauthorized access attempts are illegal in most jurisdictions.

## License

MIT — see [LICENSE](LICENSE).

## Acknowledgments

- [PortSwigger Montoya API](https://portswigger.github.io/burp-extensions-montoya-api/javadoc/burp/api/montoya/package-summary.html)
- [THC-Hydra](https://github.com/vanhauser-thc/thc-hydra)
