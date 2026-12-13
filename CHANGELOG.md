## [1.12.4-dev.1](https://github.com/sjshb57/Pairip-Patches/compare/v1.12.3...v1.12.4-dev.1) (2026-12-13)

### 🚀 Updated App Support

* 同步上游模板及 Patcher 2.9.0 ([5c90fed](https://github.com/sjshb57/Pairip-Patches/commit/5c90fedbf0bde8751dd94d4104770e4f3195e3e7))

## [1.12.3](https://github.com/sjshb57/Pairip-Patches/compare/v1.12.2...v1.12.3) (2026-12-10)

### 🔧 Improvements

* Index static DEX references and add cleanup regression tests ([8c1b83a](https://github.com/sjshb57/Pairip-Patches/commit/8c1b83ab9ff79274eaa3ddfa5a8016177d392f35))

### 🐛 Bug Fixes

* Avoid unnecessary mutable classes and guard reference cleanup ([51b3e3a](https://github.com/sjshb57/Pairip-Patches/commit/51b3e3a5bb24fc845356082bd81e6b48cc8e6011))
* Migrate Morphe dependencies and restore dev releases ([a1c156d](https://github.com/sjshb57/Pairip-Patches/commit/a1c156d8bbd8abb7d339ba0ebfef9a7245c5269b))
* Recheck deferred class cleanup and remove empty initializers ([974cd80](https://github.com/sjshb57/Pairip-Patches/commit/974cd8036cb33e4aac2aebafa0d15ab8d7bb1f88))

## [1.12.3-dev.2](https://github.com/sjshb57/Pairip-Patches/compare/v1.12.3-dev.1...v1.12.3-dev.2) (2026-12-10)

### 🐛 Bug Fixes

* Recheck deferred class cleanup and remove empty initializers ([974cd80](https://github.com/sjshb57/Pairip-Patches/commit/974cd8036cb33e4aac2aebafa0d15ab8d7bb1f88))

## [1.12.3-dev.1](https://github.com/sjshb57/Pairip-Patches/compare/v1.12.2...v1.12.3-dev.1) (2026-12-10)

### 🔧 Improvements

* Index static DEX references and add cleanup regression tests ([8c1b83a](https://github.com/sjshb57/Pairip-Patches/commit/8c1b83ab9ff79274eaa3ddfa5a8016177d392f35))

### 🐛 Bug Fixes

* Avoid unnecessary mutable classes and guard reference cleanup ([51b3e3a](https://github.com/sjshb57/Pairip-Patches/commit/51b3e3a5bb24fc845356082bd81e6b48cc8e6011))
* Migrate Morphe dependencies and restore dev releases ([a1c156d](https://github.com/sjshb57/Pairip-Patches/commit/a1c156d8bbd8abb7d339ba0ebfef9a7245c5269b))

## [1.12.2](https://github.com/sjshb57/Pairip-Patches/compare/v1.12.0...v1.12.2) (2026-12-07)

### ✨ New Features

* Expose all six patches in Morphe Manager.
* Allow "Fix pairip manifest" and "Remove pairip resources" to be selected independently.

### 🐛 Bug Fixes

* Support alphanumeric call-wrapper suffixes used by newer Pairip versions while maintaining compatibility with older numeric suffixes.

### 🔧 Improvements

* Refactor patch dependencies to resolve the original Application before removing Pairip classes.
* Move Application resolution into a dedicated dependency patch.
* Simplify external reference checking in "RemovePairipPatch".
* Improve patch names and descriptions.
* Clean up redundant source code comments and formatting.

### 📚 Documentation

* Update README and PATCHES.md to reflect all six available patches.
* Improve patch usage instructions and dependency explanations.

### ⚙️ CI & Maintenance

* Include "refactor" commits in automatically generated changelogs.

## [1.12.0](https://github.com/sjshb57/Pairip-Patches/compare/v1.11.6...v1.12.0) (2026-12-05)

### ✨ New Features

* Add Pairip resource cleanup to remove IAP virtualization assets and "res/xml/splits0.xml".
* Add string restoration support for newer Pairip variants using "com.aantik.vmrunnerlogger.Object".
* Add cleanup support for the "com.aantik.vmrunnerlogger" package.

### 🔧 Improvements

* Improve Pairip string restoration and string-holder identification.
* Use "const-string/jumbo" when restoring string references.
* Improve Pairip method invocation and field-reference cleanup.
* Preserve register validity by assigning appropriate default values when removing Pairip calls and field accesses.
* Verify external references before removing Pairip classes, restoration classes, and string holders.
* Integrate resource cleanup into the Remove Pairip Protection patch.
* Migrate patches to the generic Patcher API.
* Replace internal class-map manipulation with the official "removeClasses()" API.
* Update Morphe Patcher to "2.9.0-dev.1".
* Update Gradle and build dependencies.
* Improve patch metadata and README generation.
* Add Android API compatibility checks.

### 📚 Documentation

* Update Pairip restoration documentation and README warnings.
* Add the generated "PATCHES.md" reference.
* Improve patch descriptions and metadata presentation.

### ⚙️ CI & Maintenance

* Add automated issue triage.
* Improve issue filtering and closed-issue rechecks.
* Update GitHub Actions workflows and project dependencies.

## [1.11.6](https://github.com/sjshb57/Pairip-Patches/compare/v1.11.5...v1.11.6) (2026-11-25)

### 🐛 Bug Fixes

* 关闭dev分支回合并 ([7aa0cc1](https://github.com/sjshb57/Pairip-Patches/commit/7aa0cc1559bf993a23f5a7bb1ff977828e939d7d))

## [1.11.5](https://github.com/sjshb57/Pairip-Patches/compare/v1.11.4...v1.11.5) (2026-11-18)

### 🐛 Bug Fixes

* 修复警告，将default设置为false ([a396565](https://github.com/sjshb57/Pairip-Patches/commit/a396565dedc03bb2b16752a1e01b978acaff9859))

### 🚀 Updated App Support

* 更新插件和部分依赖版本 ([7920010](https://github.com/sjshb57/Pairip-Patches/commit/79200100f136892e7b47267311aacc181a0bf028))

### 🔧 Improvements

* Refactor FixPairipManifestPatch to use resourceXml ([a7f7c28](https://github.com/sjshb57/Pairip-Patches/commit/a7f7c28af57e040a1102e83c8aa3253864749a46))
* 更新yml工作流 ([56a6b33](https://github.com/sjshb57/Pairip-Patches/commit/56a6b33ad8e22b1e1ce219d9b879f0731e48f63f))

## [1.11.4](https://github.com/sjshb57/Pairip-Patches/compare/v1.11.3...v1.11.4) (2026-11-07)

### 🐛 Bug Fixes

* **Remove pairip protection:** restore original Application in manifest ([dc56a79](https://github.com/sjshb57/Pairip-Patches/commit/dc56a79cac7cb04f8b121333fa5d741fcabaf606))

## [1.11.3](https://github.com/sjshb57/Pairip-Patches/compare/v1.11.2...v1.11.3) (2026-11-07)

### 🐛 Bug Fixes

* Refactor internalClassMap to handle missing field ([6be38b5](https://github.com/sjshb57/Pairip-Patches/commit/6be38b5d779b3e68c0dff4d25e466b96336d53c8))

## [1.11.0](https://github.com/sjshb57/Pairip-Patches/compare/v1.10.2...v1.11.0) (2026-10-11)

### ✨ New Features

* upgrade Gradle, dependencies, and update patch generator ([587102a](https://github.com/sjshb57/Pairip-Patches/commit/587102a1bd36ffd43b497f2424bcc989d2e84db8))

### 🔧 Improvements

* release v1.10.3 ([257d33d](https://github.com/sjshb57/Pairip-Patches/commit/257d33d2ae6efa5e704a56bb35b6fea40d7eaac2))

## [1.10.2](https://github.com/sjshb57/Pairip-Patches/compare/v1.10.1...v1.10.2) (2026-07-13)

### 🚀 Updated App Support

* refine release workflow, update gradle, and enhance patch metadata  - Upgrade Gradle wrapper to 9.6.1 and bump `morphe-patcher` to 1.6.0. - Update Dependabot schedule to monthly and add ignore rules for specific changelog dependencies. - Configure `dev` as a pre-release branch in `.releaserc` and implement automatic backmerging from `main` to `dev`. - Rewrite `open_pull_request.yml` workflow to use the GitHub CLI for verifying commits and managing PRs between `dev` and `main`. - Update `PatchListGenerator` to include `versionCodes` in compatibility targets and inject a warning note into the generated JSON. - Enhance `release.yml` to verify project compilation for commits that do not trigger a new release. - Update `generate_patches_readme.py` to use UTF-8 encoding when reading JSON metadata. ([a58990c](https://github.com/sjshb57/Pairip-Patches/commit/a58990c3b50fcdb19394d99089bb74028c5e702e))

## [1.10.1](https://github.com/sjshb57/Pairip-Patches/compare/v1.10.0...v1.10.1) (2026-06-26)

### 🐛 Bug Fixes

* refine pairip constant class detection in RemovePairipPatch ([2e29034](https://github.com/sjshb57/Pairip-Patches/commit/2e290347a71dc851ce92009cfdb0b2081c51dac5))

## [1.10.0](https://github.com/sjshb57/Pairip-Patches/compare/v1.9.0...v1.10.0) (2026-06-26)

### ✨ New Features

* Update build.gradle.kts ([0acdefe](https://github.com/sjshb57/Pairip-Patches/commit/0acdefe2c73bcc7d2a461748761f39e294f95753))

## [1.9.0](https://github.com/sjshb57/Pairip-Patches/compare/v1.8.0...v1.9.0) (2026-06-25)

### ✨ New Features

* **minor:** improve pairip constant class identification and add gradle toolchain config ([24f64a3](https://github.com/sjshb57/Pairip-Patches/commit/24f64a330be958313d7bf45850dd541a8f400d28))

## [1.8.0](https://github.com/sjshb57/Pairip-Patches/compare/v1.7.0...v1.8.0) (2026-06-25)

### ✨ New Features

* refine pairip restoration scope and add constant class removal ([c874baf](https://github.com/sjshb57/Pairip-Patches/commit/c874baf4d31363ce231d235cfbeb41d57d9645f4))

## [1.7.0](https://github.com/sjshb57/Pairip-Patches/compare/v1.6.0...v1.7.0) (2026-06-25)

### ✨ New Features

* add patch to inline and remove pairip call wrapper stubs ([a47d63c](https://github.com/sjshb57/Pairip-Patches/commit/a47d63c643b5936c943c990454191e7958391816))

## [1.6.0](https://github.com/sjshb57/Pairip-Patches/compare/v1.5.1...v1.6.0) (2026-06-13)

### ✨ New Features

* add StripDebugInfoPatch to remove debug data ([5cdd188](https://github.com/sjshb57/Pairip-Patches/commit/5cdd188255eda8f12c3f79957e9ca04c788efac2))

## [1.5.1](https://github.com/sjshb57/Pairip-Patches/compare/v1.5.0...v1.5.1) (2026-06-10)

### 📦 Release

* update feat release rules in .releaserc ([c1486af](https://github.com/sjshb57/Pairip-Patches/commit/c1486afa266dd47e9cca3a28070fbedaf6b5596a))
* update feat release rules in .releaserc ([b07ff39](https://github.com/sjshb57/Pairip-Patches/commit/b07ff396066a35c615c37672381f88c6baf29ec1))

## [1.5.0](https://github.com/sjshb57/Pairip-Patches/compare/v1.4.0...v1.5.0) (2026-06-09)

### ✨ New Features

* rename project and relocate pairip restoration patches ([948f103](https://github.com/sjshb57/Pairip-Patches/commit/948f10301b322276cd3f87ebfbbef8dabf823807))

## [1.4.0](https://github.com/sjshb57/pairip-patches/compare/v1.3.0...v1.4.0) (2026-06-08)

### ✨ New Features

* refactor pairip patches and modularize method restoration ([04f587a](https://github.com/sjshb57/pairip-patches/commit/04f587a8220a5100372a69b58c323fe7f3e1436d))

## [1.3.0](https://github.com/sjshb57/pairip-patches/compare/v1.2.0...v1.3.0) (2026-06-04)

### ✨ New Features

* 支持新方法匹配 ([d511c96](https://github.com/sjshb57/pairip-patches/commit/d511c9635731d329764ba471f7cc0ecb5d71a636))

## [1.2.0](https://github.com/sjshb57/pairip-patches/compare/v1.1.0...v1.2.0) (2026-06-01)

### ✨ New Features

* 更新仓库名 ([9172fe9](https://github.com/sjshb57/pairip-patches/commit/9172fe96d45e0ae1898136c780ba916a5765285c))

## [1.1.0](https://github.com/sjshb57/sjshb57-patches/compare/v1.0.0...v1.1.0) (2026-06-01)

### ✨ New Features

* 通用化 ([2501156](https://github.com/sjshb57/sjshb57-patches/commit/2501156d527b36b177a588647205af35d5340176))

## 1.0.0 (2026-06-01)

### ✨ New Features

* 第一版发布 ([d966eb2](https://github.com/sjshb57/sjshb57-patches/commit/d966eb209404e56dcfe7d6d6fdeb3961acf7556e))
