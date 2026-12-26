package com.ahin042.exitcoderoast.message

enum class RoastCategory(private val fileName: String) {
    RUN("run.txt"),
    BUILD("build.txt"),
    TEST("test.txt"),
    CONSOLE("console.txt"),
    COMMON("common.txt"),
    STREAK("streak.txt"),
    NIGHT("night.txt"),
    SUCCESS("success.txt");

    fun resourcePath(language: Language): String = when (language) {
        Language.KOREAN -> "/roasts/$fileName"
        Language.ENGLISH -> "/roasts/en/$fileName"
    }
}
