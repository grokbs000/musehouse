#!/bin/bash
# 測試並編譯 Muse 30，輸出 Muse30-v<版本>.apk
cd "$(dirname "$0")" || exit 1
T=/private/tmp/muse-tools
if [ -d "$T/sdk" ]; then
    export JAVA_HOME="$T/amazon-corretto-17.jdk/Contents/Home" ANDROID_HOME="$T/sdk" GRADLE_USER_HOME="$T/cache"
    run() { "$T/gradle-8.11.1/bin/gradle" "$@"; }
elif [ -n "$ANDROID_HOME" ]; then
    run() { bash ./gradlew "$@"; }
else
    echo "找不到編譯工具。$T 可能已在重開機後清除，請安裝 JDK 17 與 Android SDK 35，並設定 ANDROID_HOME。"; exit 1
fi
run :app:testDebugUnitTest :app:assembleDebug || { echo "編譯失敗，請把上面的訊息貼給 Claude。"; exit 1; }
V=$(sed -n "s/.*versionName '\(.*\)'.*/\1/p" app/build.gradle)
OUT="Muse30-v$V.apk"
cp app/build/outputs/apk/debug/app-debug.apk "$OUT" || exit 1
S="$ANDROID_HOME/build-tools/35.0.0/lib/apksigner.jar"
cert() { "${JAVA_HOME:+$JAVA_HOME/bin/}java" -jar "$S" verify --print-certs "$1" 2>/dev/null | grep 'SHA-256 digest' | head -1; }
if [ -f Muse30-v0.7.apk ] && [ -f "$S" ]; then
    A=$(cert Muse30-v0.7.apk); B=$(cert "$OUT")
    if [ -n "$A" ] && [ "$A" = "$B" ]; then echo "簽章與 v0.7 相同，可直接覆蓋安裝並保留登入。"
    else echo "注意：無法確認簽章與 v0.7 相同。若手機拒絕覆蓋安裝，移除舊版會清掉登入資料。"; fi
fi
echo "完成：$PWD/$OUT"
