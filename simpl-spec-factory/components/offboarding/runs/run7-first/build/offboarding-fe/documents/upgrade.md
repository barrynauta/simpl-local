# Upgrade guide

1. Read CHANGELOG.md for the new version.
2. Build the new image (`docker build`); the lock file `yarn.lock` pins every package.
3. Replace the container. There is no state in the UI; the runtime configuration comes from the environment, so no migration is needed.
4. When the Angular or EUI version changes, change `@eui/deps-base` and the packages named in `package.json` together and keep to the stack file of the participant management domain.
5. Run `yarn test:cov` and `yarn lint` before the release.
