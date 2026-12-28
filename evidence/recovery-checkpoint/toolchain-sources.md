# Toolchain provenance
Official download locations used for installation:
- Gradle: https://downloads.gradle.org/distributions/gradle-8.9-bin.zip
- Android command-line tools: https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
- Android SDK repository manifest: https://dl.google.com/android/repository/repository2-1.xml
- Android platform, build-tools and platform-tools archives from the official repository manifest:
  - platform-35_r02.zip (manifest SHA-1 0bb560a90a7a2cbd0dd8348224d518b638fe7949)
  - build-tools_r35_linux.zip (manifest SHA-1 2cfaa0bbb2336e9ec18ed3ecea84fa2e2af607bc)
  - platform-tools_r37.0.3-linux.zip (manifest SHA-1 e1579b288a7ae4e9bc28dedec6a154d78b3c04ed)
- JDK: official Eclipse Adoptium Temurin 21.0.13.1+2, matching its published SHA-256.
The SHA-256 list next to this file records the actual retained local downloads at the Git checkpoint. It is an inventory, not an assertion that each hash was independently published by its vendor. No SDKs or JDKs are distributed as part of the repo.
