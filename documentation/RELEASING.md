# Releasing

Boomerang publishes six artifacts under the group `io.github.buszi.boomerang` to Maven Central:
`core`, `compose`, `fragment`, `serialization-kotlinx`, `compose-serialization-kotlinx` and
`fragment-serialization-kotlinx`. They always share one version.

## Where the version lives

| Place | What |
|---|---|
| `gradle.properties` → `VERSION_NAME` | The real version, read by the publish plugin |
| `README.md` → *Installation* | The version shown to users |
| `docs/` | Regenerated API reference. Every page footer includes the version. |

Module docs (`<module>/MODULE.md`) use `<version>` placeholders on purpose, so a release doesn't touch them.

## Steps

1. **Check `main` is green**: unit and UI tests pass in CI (see [TESTING.md](TESTING.md)). On a Mac, also run
   `./gradlew :core:allTests :serialization-kotlinx:allTests` for the iOS targets.
2. **Bump the version** in `gradle.properties` (`VERSION_NAME`) and in the README's *Installation* section.
   Use semantic versioning. A breaking public-API change (see "Design rules" in
   [ARCHITECTURE.md](ARCHITECTURE.md)) needs a major bump.
3. **Regenerate the API docs** from the root, so the links between modules resolve:
   ```bash
   ./gradlew :dokkaGenerate
   ```
   This rewrites `docs/`. Don't edit files in `docs/` by hand. They're overwritten on every run.
4. **Commit** with the version as the message (for example `1.7.0`) and push to `main`. GitHub Pages serves
   `docs/` from `main`, so the API reference updates on push.
5. **Publish**: run the *Deploy version* workflow (`.github/workflows/release.yaml`, manual trigger) on `main`.
   It signs and uploads all six artifacts through the `com.vanniktech.maven.publish` plugin to the Central Portal.
   The workflow uses the repository secrets `SIGNING_KEY_BASE64`, `SIGNING_KEY_PASSWORD`, `MAVEN_CENTRAL_USERNAME`
   and `MAVEN_CENTRAL_PASSWORD`. Automatic publishing isn't enabled in the build, so finish the deployment in the
   [Central Portal](https://central.sonatype.com/publishing/deployments) if it's still waiting there.
6. **Create the GitHub release** with the tag `x.y.z`. The changelog lives **only** in the release notes, and
   the repository has no `CHANGELOG.md`.
7. **Verify**: once the artifacts appear on Maven Central (this can take a while), the README version badge updates.

## Adding a module to the release

Add its `:<module>:publishToMavenCentral` task to `release.yaml` and follow the checklist in
[ARCHITECTURE.md](ARCHITECTURE.md#adding-a-new-integration-module).
