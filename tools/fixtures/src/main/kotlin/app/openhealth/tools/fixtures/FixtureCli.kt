package app.openhealth.tools.fixtures

/**
 * Writes the golden FIT fixtures the integration tests read.
 *
 * `./gradlew :tools:fixtures:run --args="--fit integrations/src/test/resources/fit"`
 */
object FixtureCli {
    @JvmStatic
    fun main(args: Array<String>) {
        val options = args.toList()
        val dir = valueOf(options, "--fit") ?: FitFixtureWriter.DEFAULT_OUT
        val files = FitFixtureWriter.write(java.io.File(dir))
        println("Wrote ${files.size} FIT fixtures to $dir")
    }

    private fun valueOf(args: List<String>, name: String): String? {
        val index = args.indexOf(name)
        return if (index >= 0 && index + 1 < args.size) args[index + 1] else null
    }
}
