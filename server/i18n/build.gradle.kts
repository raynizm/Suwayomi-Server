plugins {
    id(
        libs.plugins.kotlin.multiplatform
            .get()
            .pluginId,
    )
    id(
        libs.plugins.moko
            .get()
            .pluginId,
    )
}

kotlin {
    jvm()

    sourceSets {
        getByName("jvmMain") {
            dependencies {
                api(libs.moko)
            }
        }
    }
}

multiplatformResources {
    resourcesPackage = "suwayomi.tachidesk.i18n"
}
