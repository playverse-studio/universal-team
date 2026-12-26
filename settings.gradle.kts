pluginManagement {
	repositories {
		maven {
			name = "Fabric"
			url = uri("https://maven.fabricmc.net/")
		}
		mavenCentral()
		gradlePluginPortal()
	}

	plugins {
		id("fabric-loom") version providers.gradleProperty("loom_version")
	}
}

rootProject.name = "universal-team"

if (gradle.parent == null && file("../universal-nickname/settings.gradle.kts").exists()) includeBuild("../universal-nickname")
