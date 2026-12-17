// litertlm 0.21 è compilata per Java 25 (class file 69): serve un D8/R8 più recente di quello di AGP 8.7
buildscript {
    repositories { google(); mavenCentral() }
    dependencies { classpath("com.android.tools:r8:9.6.3") }
}

plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
}
