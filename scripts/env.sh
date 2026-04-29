#!/usr/bin/env bash
# Source this before running ./gradlew, sdkmanager, or adb.
export JAVA_HOME=/export/apps/jdk/JDK-17_0_5-msft
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
