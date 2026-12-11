pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "Flow"
include(":app")
include(":benchmark")

// HM download engine (separate modules, independent of Flow's own downloads)
include(":hm-engine:model")
include(":hm-engine:common")
include(":hm-engine:database")
include(":hm-engine:datastore")
include(":hm-engine:extractor")
include(":hm-engine:data")
include(":hm-engine:analytics")
include(":hm-engine:download")
