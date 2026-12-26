package com.ahin042.exitcoderoast.message

/** All texts of a notification except the roast. */
interface Texts {
    val runFailed: String
    val buildFailed: String
    val testsFailed: String
    val serverError: String
    val success: String

    val openErrorLocation: String
    val showFailedTest: String
    val rerun: String
    val mute: String

    val notStarted: String
    fun exitCode(code: String): String
    fun line(number: Int): String
    fun inARow(title: String, count: Int): String
    fun andMore(name: String, others: Int): String

    companion object {
        val current: Texts get() = of(Language.current)

        fun of(language: Language): Texts = when (language) {
            Language.KOREAN -> KoreanTexts
            Language.ENGLISH -> EnglishTexts
        }
    }
}

private object KoreanTexts : Texts {
    override val runFailed = "서버 실행 실패"
    override val buildFailed = "빌드 실패"
    override val testsFailed = "테스트 실패"
    override val serverError = "서버 오류 발생"
    override val success = "성공"

    override val openErrorLocation = "오류 위치로 이동"
    override val showFailedTest = "실패한 테스트 보기"
    override val rerun = "다시 실행"
    override val mute = "잠시 끄기"

    override val notStarted = "시작하지 못함"
    override fun exitCode(code: String) = "종료 코드 $code"
    override fun line(number: Int) = "${number}번째 줄"
    override fun inARow(title: String, count: Int) = "$title · ${count}연속"
    override fun andMore(name: String, others: Int) = "$name 외 ${others}개"
}

private object EnglishTexts : Texts {
    override val runFailed = "Run failed"
    override val buildFailed = "Build failed"
    override val testsFailed = "Tests failed"
    override val serverError = "Server error"
    override val success = "Success"

    override val openErrorLocation = "Go to error"
    override val showFailedTest = "Show failed test"
    override val rerun = "Run again"
    override val mute = "Mute for now"

    override val notStarted = "could not start"
    override fun exitCode(code: String) = "exit code $code"
    override fun line(number: Int) = "line $number"
    override fun inARow(title: String, count: Int) = "$title · $count in a row"
    override fun andMore(name: String, others: Int) = "$name and $others more"
}
