# Open Source Publishing Checklist

Use this checklist before making the repository public.

## Privacy

- Run `./scripts/open-source-audit.sh`.
- Publish from a sanitized Git history. The current local development history may contain removed experiments, old paths, and personal author metadata even when the working tree is clean.
- Do not publish `local.properties`, `key.properties`, keystores, `.env` files, APK/AAB files, screenshots with private media, local notes, or test media.
- If you want no personal handle in public artifacts, keep the package namespace and application ID neutral. This project currently uses `io.github.localtv`.
- Update `Constants.APP_REPO` to the final public repository URL only if that URL is safe to display in the app.

## Security

- Configure release signing through GitHub Actions secrets, not committed files.
- Enable GitHub private vulnerability reporting after the repository is public.
- Keep app backup disabled unless there is a deliberate privacy review.
- Review any new dependency or bundled binary before release.

## Licensing

- Keep `LICENSE`, `NOTICE`, `PRIVACY.md`, `SECURITY.md`, and `CONTRIBUTING.md` in the public root.
- The bundled FFmpeg decoder AAR needs provenance and license notes before redistributing release builds. Source-only publication can proceed with the current warning, but binary APK releases should wait until this is resolved.
- If the FFmpeg decoder is replaced, document the source URL, version, build flags, and license obligations.

## Suggested First Public Commit

To avoid exposing local history, create a new public repository from the current sanitized working tree instead of pushing the existing private history. The helper below copies tracked and reviewed untracked files that are not ignored by Git, initializes a fresh `main` branch, commits with privacy-safe author metadata, and runs the open-source audit in the new snapshot:

```bash
PUBLIC_GIT_NAME="Local TV Maintainers" \
PUBLIC_GIT_EMAIL="maintainer@example.com" \
./scripts/create-public-snapshot.sh ../local-tv-public
```

Review `../local-tv-public`, set the final public remote there, and push that fresh `main` branch. Do not push this private development repository directly.

When building the public snapshot, keep `local.properties` untracked. Use `ANDROID_HOME=/path/to/android-sdk ./gradlew :app:assembleDebug`, or let Android Studio create a local `local.properties` file.
