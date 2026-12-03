plugins {
    id("openhealth.kotlin.library")
    application
}

application {
    mainClass.set("app.openhealth.tools.fixtures.FixtureCli")
}

// The golden FIT fixture writer. A developer tool, never shipped in the APK.
dependencies {
    implementation(project(":core"))
    implementation(project(":data"))
    implementation(libs.sqldelight.runtime)
    implementation(libs.sqldelight.sqlite.driver)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.junit)
    testImplementation(libs.sqldelight.sqlite.driver)
    testRuntimeOnly(libs.junit.vintage.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// `run` resolves its arguments against the repository root, not `tools/fixtures/`, so
// the documented regeneration command (`--fit integrations/src/test/resources/fit`)
// writes the golden fixtures where the tests read them instead of into a stray
// directory under this module.
tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}
