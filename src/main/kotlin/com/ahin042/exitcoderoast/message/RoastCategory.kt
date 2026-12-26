package com.ahin042.exitcoderoast.message

enum class RoastCategory(fileName: String) {
    RUN("run.txt"),
    BUILD("build.txt"),
    TEST("test.txt"),
    CONSOLE("console.txt"),
    COMMON("common.txt"),
    STREAK("streak.txt"),
    NIGHT("night.txt"),
    SUCCESS("success.txt");

    val resourcePath: String = "/roasts/$fileName"
}
