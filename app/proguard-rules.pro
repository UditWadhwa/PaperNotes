# Keep ONNX runtime classes referenced via JNI.
-keep class ai.onnxruntime.** { *; }

# JGit pulls in Apache MINA SSHD via reflection.
-keep class org.eclipse.jgit.** { *; }
-keep class org.apache.sshd.** { *; }
-dontwarn org.bouncycastle.**
-dontwarn org.slf4j.**

# Compose runtime keeps via the AGP defaults; nothing extra needed here.
