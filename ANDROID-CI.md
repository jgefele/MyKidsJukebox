# Android builds and release signing

[Download the latest signed APK](https://github.com/jgefele/MyKidsJukebox/releases/latest/download/MyKidsJukebox-release.apk)

After tests and signing succeed on main, the publish job creates a GitHub Release
with generated notes and the verified APK. Only this job gets contents write access.
The Android workflow run number sets the CI versionCode and the build suffix
in tags such as `v1.0-build.42`. Local builds default to versionCode 1.

## Workflow artifacts

Open **Actions → Android → a workflow run → Artifacts** and extract the downloaded ZIP.

| Artifact | Availability | Use |
| --- | --- | --- |
| `MyKidsJukebox-debug` | Pull requests and pushes to main | Install for testing. The debug certificate can change between runners. |
| `MyKidsJukebox-release-unsigned` | Both events, one day | Intermediate APK for signing. Cannot be installed directly. |
| `MyKidsJukebox-release` | Successful signing on main | Install `MyKidsJukebox-release.apk` or update an existing release signed with the same key. |

The [workflow](.github/workflows/android.yml) runs the [Codex checks](AGENTS.md)
on Ubuntu with Temurin 21, the Gradle wrapper, cached Gradle dependencies and
Android SDK 36.1. GitHub expires artifacts according to repository retention
settings unless specified above. Published releases remain available independently of artifact retention.
Android requires matching signing certificates for updates. Switching from a
debug installation may require uninstalling it first, which deletes app data.

## One-time setup before the first push to main

1. **Keep the existing signing key** if a release has already been distributed.
   Otherwise create a key once on a trusted machine with JDK 21, outside the
   checkout. Run the following in a private directory and enter a strong
   password interactively. Press Enter at the key password prompt to reuse
   the store password, or choose a separate one.

   ```bash
   umask 077
   keytool -genkeypair -storetype JKS -keystore mykids.jks -alias mykids \
     -keyalg RSA -keysize 3072 -validity 36500
   keytool -list -v -keystore mykids.jks -alias mykids
   ```

   Record the SHA-256 certificate fingerprint. Securely back up the keystore,
   alias and passwords independently of GitHub. Losing the key prevents
   in-place updates of directly distributed APKs. Never commit or paste
   credentials into chat. Base64 is reversible.

2. In GitHub, open **Settings → Environments → New environment** and create
   `release`. Under **Deployment branches and tags**, select **Selected branches
   and tags** and allow only the branch `main`. Protect main and review changes
   to workflow files. The signing job runs on a separate runner without
   checking out project code.

3. Add these **environment secrets** to `release`. Use the actual values for
   an existing keystore. Both password secrets are required even if identical.

   | Secret | Value |
   | --- | --- |
   | `KEYSTORE_BASE64` | Entire binary keystore encoded as one Base64 line |
   | `KEYSTORE_PASSWORD` | Store password |
   | `KEY_ALIAS` | Key alias, e.g. `mykids` |
   | `KEY_PASSWORD` | Private key password |

   With GitHub CLI authenticated on the trusted machine, use the commands below
   to avoid printing the encoded key or putting passwords in shell history.
   The last three commands prompt for their values.

   ```bash
   repo=jgefele/MyKidsJukebox
   base64 < mykids.jks | tr -d '\r\n' | gh secret set KEYSTORE_BASE64 --env release --repo "$repo"
   gh secret set KEYSTORE_PASSWORD --env release --repo "$repo"
   gh secret set KEY_ALIAS --env release --repo "$repo"
   gh secret set KEY_PASSWORD --env release --repo "$repo"
   ```

4. Push to main or merge a pull request. Compare the SHA-256 certificate
   digest in **Sign and verify APK** with the saved fingerprint (ignore case
   and colons). Repeat this check after any change to signing credentials.
   Missing or invalid secrets fail the signing job. Fix the secrets and rerun
   the failed job while the unsigned artifact is available, or rerun all jobs.
   Pull requests never require signing credentials.
