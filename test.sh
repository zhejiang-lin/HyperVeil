#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
javac --release 11 -encoding UTF-8 -d "$work" stubs/miui/security/SecurityManager.java src/{Privacy,Protocol,AppGroup,ModuleState,Version,ReleaseInfo}.java tests/{PrivacyTest,AppGroupTest,ModuleStateTest,VersionTest}.java
java -ea -cp "$work" io.github.zhejianglin.hyperveil.PrivacyTest
java -ea -cp "$work" io.github.zhejianglin.hyperveil.AppGroupTest
java -ea -cp "$work" io.github.zhejianglin.hyperveil.ModuleStateTest
java -ea -cp "$work" io.github.zhejianglin.hyperveil.VersionTest
