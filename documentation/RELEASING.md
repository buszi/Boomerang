# Releasing

Boomerang publishes six artifacts under the group `io.github.buszi.boomerang` to Maven Central:
`core`, `compose`, `fragment`, `serialization-kotlinx`, `compose-serialization-kotlinx` and
`fragment-serialization-kotlinx`. They always share one version.

## Where the version lives

| Place | What |
|---|---|
| `gradle.properties` → `VERSION_NAME` | The real version, read by the publish plugin |
| `README.md` → *Installation* | The version shown to users |

Module docs (`<module>/MODULE.md`) use `<version>` placeholders on purpose, so a release doesn't touch them.

## Steps

1. **Check `main` is green**: unit and UI tests pass in CI (see [TESTING.md](TESTING.md)). On a Mac, also run
   `./gradlew :core:allTests :serialization-kotlinx:allTests` for the iOS targets.
2. **Bump the version** in `gradle.properties` (`VERSION_NAME`) and in the README's *Installation* section.
   Use semantic versioning. A breaking public-API change (see "Design rules" in
   [ARCHITECTURE.md](ARCHITECTURE.md)) needs a major bump.
3. **Commit** with the version as the message (for example `1.7.0`) and push to `main`.
4. **Publish**: run the *Deploy version* workflow (`.github/workflows/release.yaml`, manual trigger) on `main`.
   It signs and uploads all six artifacts through the `com.vanniktech.maven.publish` plugin to the Central Portal.
   The workflow uses the repository secrets `SIGNING_KEY_BASE64`, `SIGNING_KEY_PASSWORD`, `MAVEN_CENTRAL_USERNAME`
   and `MAVEN_CENTRAL_PASSWORD`. Automatic publishing isn't enabled in the build, so finish the deployment in the
   [Central Portal](https://central.sonatype.com/publishing/deployments) if it's still waiting there.
5. **Create the GitHub release** with the tag `x.y.z`. The changelog lives **only** in the release notes, and
   the repository has no `CHANGELOG.md`. Publishing the release starts the *Publish API docs* workflow
   (`.github/workflows/docs.yml`). It builds the API reference from the tag with `./gradlew :dokkaGenerate` and
   deploys it to [GitHub Pages](https://buszi.github.io/Boomerang/). Every page footer shows the version.
6. **Verify**: once the artifacts appear on Maven Central (this can take a while), the README version badge updates.
   Check that the docs workflow succeeded and the site shows the new version.

To republish the API reference without a release (for example after fixing a KDoc typo), run the *Publish API docs*
workflow manually on the release tag (1.7.0 and later) or on `main`. To preview it locally, run `./gradlew :dokkaGenerate`
and open `build/dokka/html/index.html`. GitHub Pages must be set to deploy from **GitHub Actions**
(repository *Settings → Pages → Source*).

## Adding a module to the release

Add its `:<module>:publishToMavenCentral` task to `release.yaml` and follow the checklist in
[ARCHITECTURE.md](ARCHITECTURE.md#adding-a-new-integration-module).
