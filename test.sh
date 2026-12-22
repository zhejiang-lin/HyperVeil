#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
javac --release 11 -encoding UTF-8 -d "$work" stubs/miui/security/SecurityManager.java src/{Privacy,Protocol}.java tests/PrivacyTest.java
java -ea -cp "$work" io.github.zhejianglin.hyperveil.PrivacyTest
