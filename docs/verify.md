# Verify against DVWA

End-to-end smoke test.

## 1. Start DVWA

```
docker run --rm -p 4280:80 vulnerables/web-dvwa
```

- Visit `http://127.0.0.1:4280/`, complete the install wizard.
- Log in with `admin` / `password`.
- DVWA Security → set level to **Low**.

## 2. Capture the login POST in Burp

1. Point the browser at Burp's proxy.
2. Log out, reload `/login.php`, submit a wrong password once.
3. The `POST /login.php` row appears in **Proxy → HTTP history**.

## 3. Run the extension

1. Right-click the `POST /login.php` row → **Copy as hydra command**.
2. Switch to the **Hydra** top-level tab.
3. Confirm:
   - **Attack type** reads `http-post-form`.
   - **Username field** = `username`, **Password field** = `password` (auto-picked by `FieldHeuristics`).
   - **Host** = `127.0.0.1`, **Port** = `4280`, **HTTPS** unchecked.
4. Enter `Login failed` into the **F=** field (or pick it from the preset).
5. Fill the word lists:
   - `-L`: a text file containing `admin`.
   - `-P`: a small list that contains `password` (e.g. a 20-line subset of `rockyou.txt`).
6. Press **Copy**.

Expected generated command (single line, re-wrapped here for the doc):

```
hydra -L users.txt -P rockyou-subset.txt -t 16 -f -V \
  127.0.0.1 -s 4280 http-post-form \
  '/login.php:username=^USER^&password=^PASS^&Login=Login&user_token=...:F=Login failed'
```

The `user_token` parameter stays verbatim (DVWA Low does not validate it). For Medium/High security levels, the CSRF token changes per request — that's out of scope for this version.

## 4. Execute in a shell

```
hydra -L users.txt -P rockyou-subset.txt -t 16 -f -V \
  127.0.0.1 -s 4280 http-post-form \
  "/login.php:username=^USER^&password=^PASS^&Login=Login&user_token=RAW:F=Login failed"
```

Expected output line:

```
[80][http-post-form] host: 127.0.0.1  login: admin  password: password
```

## 5. Basic-auth smoke (optional)

Use any container that serves a BasicAuth-protected URL, e.g.:

```
docker run --rm -p 4281:80 \
  -e BASIC_AUTH_USER=admin -e BASIC_AUTH_PASS=secret \
  beevelop/nginx-basic-auth
```

1. Visit `http://127.0.0.1:4281/` via Burp, cancel the auth prompt. The `GET /` with `Authorization: Basic` header lands in Proxy history once you supply any credentials.
2. Right-click → **Copy as hydra command**.
3. Attack type should read `http-get (Basic auth)`. The generated command should look like:

   ```
   hydra -L users.txt -P passwords.txt -t 16 -f -V 127.0.0.1 -s 4281 http-get /
   ```

## 6. Regression check

```
./gradlew test
```

`RequestParserTest`, `AttackTypeResolverTest`, `HydraCommandBuilderTest`, `HydraCommandFormatterTest` must all pass against the fixtures in `src/test/resources/fixtures/`.
