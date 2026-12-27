pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "Dispatch"
include(":app")

include(":qa-recipient")

include(":qa-source")

// GoreeCloud UI from its own repository, unchanged. See vendor/gc-ui/README.md.
include(":gc-ui-compose")
project(":gc-ui-compose").projectDir = file("vendor/gc-ui/gc-ui-compose")
