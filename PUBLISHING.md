# Publishing KNativeSplash to Maven Central & klibs.io

Both modules are pre-configured for **Sonatype Central Portal** (`com.vanniktech.maven.publish`) and **klibs.io** discovery:

- Runtime KMP library: `io.github.john-safwat:knativesplash:0.1.0` (with `org.jetbrains.kotlin.klibs-io-notifier` applied)
- Companion Gradle plugin: `io.github.john-safwat:knativesplash-gradle-plugin:0.1.0` (plugin ID `io.github.john-safwat.knativesplash`)

---

## 1. Pre-Publish Checklist (Required for klibs.io)

Before publishing `0.1.0`, make sure these four klibs.io requirements match:

1. **Create the public GitHub repository** (`https://github.com/Kotlin-Multiplatfrom-911/KNativeSplash`) and push `main`.
2. **Verify `githubRepoUrl` in `gradle.properties`** matches the exact live GitHub repository URL (spelling and org/owner name must match exactly — klibs.io reads `<url>` and `<scm><url>` from your published POM).
3. **Configure Sonatype Central Portal + GPG credentials** in `~/.gradle/gradle.properties` (for local publishing) or GitHub Actions Secrets (for tag releases):
   - `mavenCentralUsername` / `MAVEN_CENTRAL_USERNAME`
   - `mavenCentralPassword` / `MAVEN_CENTRAL_PASSWORD`
   - `signingInMemoryKey` / `SIGNING_IN_MEMORY_KEY`
   - `signingInMemoryKeyId` / `SIGNING_IN_MEMORY_KEY_ID`
   - `signingInMemoryKeyPassword` / `SIGNING_IN_MEMORY_KEY_PASSWORD`
4. **Verify local Maven artifacts** first:
   ```bash
   ./gradlew :knativesplash:publishToMavenLocal :knativesplash-gradle-plugin:publishToMavenLocal
   ```
   Confirm `~/.m2/repository/io/github/john-safwat/knativesplash/0.1.0/` contains:
   - `knativesplash-0.1.0.pom` (with valid `<url>` and `<scm><url>`)
   - `knativesplash-0.1.0.module`
   - `knativesplash-0.1.0-kotlin-tooling-metadata.json`

---

## 2. Publish to Maven Central

### Option A: From Local Machine
```bash
./gradlew \
  :knativesplash:publishAndReleaseToMavenCentral \
  :knativesplash-gradle-plugin:publishAndReleaseToMavenCentral \
  --no-configuration-cache
```

### Option B: Via GitHub Actions (Recommended)
Push a version tag matching `v*`:
```bash
git tag v0.1.0
git push origin v0.1.0
```

---

## 3. Verify Indexing on klibs.io

1. Confirm Maven Central propagation:
   `https://repo1.maven.org/maven2/io/github/john-safwat/knativesplash/0.1.0/`
2. Confirm Google's Maven Central mirror sync:
   `https://maven-central.storage-download.googleapis.com/maven2/io/github/john-safwat/knativesplash/0.1.0/knativesplash-0.1.0-kotlin-tooling-metadata.json`
3. Check real-time klibs.io indexing status:
   `https://klibs.io/package/io.github.john-safwat/knativesplash/0.1.0/status`
