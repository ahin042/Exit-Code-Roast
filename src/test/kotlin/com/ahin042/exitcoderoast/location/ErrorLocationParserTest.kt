package com.ahin042.exitcoderoast.location

import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorLocationParserTest {
    @Test
    fun `reads Kotlin compiler errors`() {
        assertLocation("e: file:///home/me/app/src/Main.kt:42:17 Unresolved reference 'walk'.", "/home/me/app/src/Main.kt", 42, 17)
        assertLocation("e: /home/me/app/src/Main.kt: (42, 17): Unresolved reference", "/home/me/app/src/Main.kt", 42, 17)
        assertLocation("e: PixelWalker.kt:42:17 Unresolved reference 'walk'.", "PixelWalker.kt", 42, 17)
    }

    @Test
    fun `decodes file URLs`() {
        assertLocation("e: file:///home/me/My%20App/%EB%A9%94%EC%9D%B8+1.kt:3:1 Error", "/home/me/My App/메인+1.kt", 3, 1)
        assertLocation("e: file:///home/me/100%/Main.kt:3:1 Error", "/home/me/100%/Main.kt", 3, 1)
        assertLocation("    at file:///C:/work/app/index.mjs:10:5", "C:/work/app/index.mjs", 10, 5)
    }

    @Test
    fun `reads Java compiler errors`() {
        assertLocation("/home/me/My App/UserService.java:28: error: ';' expected", "/home/me/My App/UserService.java", 28)
        assertLocation("UserService.java:28: 오류: ';'이(가) 필요합니다", "UserService.java", 28)
        assertLocation("""C:\work\app\UserService.java:28: error: ';' expected""", """C:\work\app\UserService.java""", 28)
        assertLocation("[ERROR] /home/me/app/UserService.java:[28,15] cannot find symbol", "/home/me/app/UserService.java", 28, 15)
    }

    @Test
    fun `reads JVM stack frames`() {
        assertLocation("\tat com.example.user.UserService.find(UserService.java:28)", "com/example/user/UserService.java", 28)
        assertLocation("\tat com.example.UserService\$Inner.<init>(UserService.java:28)", "com/example/UserService.java", 28)
        assertLocation("\tat app//com.example.UserServiceTest.finds a user(UserServiceTest.kt:9)", "com/example/UserServiceTest.kt", 9)
        assertLocation("\tat java.base/java.util.ArrayList.get(ArrayList.java:427)", "java/util/ArrayList.java", 427)
        assertLocation("\tat Main.main(Main.java:3)", "Main.java", 3)
    }

    @Test
    fun `ignores stack frames without a line`() {
        assertEquals(emptyList<ErrorLocation>(), ErrorLocationParser.parse("\tat com.example.Foo.bar(Native Method)\n\tat com.example.Foo.bar(Foo.java)"))
    }

    @Test
    fun `reads JavaScript and TypeScript errors`() {
        assertLocation("    at find (/home/me/my app/src/user.js:10:5)", "/home/me/my app/src/user.js", 10, 5)
        assertLocation("    at /home/me/app/src/user.js:10:5", "/home/me/app/src/user.js", 10, 5)
        assertLocation("/home/me/app/server.js:12", "/home/me/app/server.js", 12)
        assertLocation("src/App.tsx(10,5): error TS2304: Cannot find name 'x'.", "src/App.tsx", 10, 5)
        assertLocation("src/App.tsx:10:5 - error TS2304: Cannot find name 'x'.", "src/App.tsx", 10, 5)
    }

    @Test
    fun `skips warnings`() {
        val output = """
            w: file:///home/me/app/src/Old.kt:1:1 'old' is deprecated.
            /home/me/app/Old.java:2: warning: [deprecation] old
            [WARNING] /home/me/app/Old.java:[3,1] deprecated
            e: file:///home/me/app/src/Main.kt:42:17 Unresolved reference 'walk'.
        """.trimIndent()

        assertEquals(listOf(ErrorLocation("/home/me/app/src/Main.kt", 42, 17)), ErrorLocationParser.parse(output))
    }

    @Test
    fun `keeps the order of appearance and removes duplicates`() {
        val output = """
            java.lang.IllegalStateException: boom
                at org.lib.Lib.run(Lib.java:5)
                at com.example.App.start(App.java:12)
                at org.lib.Lib.run(Lib.java:5)
        """.trimIndent()

        assertEquals(
            listOf(ErrorLocation("org/lib/Lib.java", 5), ErrorLocation("com/example/App.java", 12)),
            ErrorLocationParser.parse(output),
        )
    }

    @Test
    fun `ignores text that is not a source location`() {
        val output = """
            Tomcat started on port 8080
            http://localhost:8080
            Connected to example.com:443
            10:15:30.123 INFO started
            BUILD FAILED in 3s
            Main.java:0
            Main.java:99999999999
        """.trimIndent()

        assertEquals(emptyList<ErrorLocation>(), ErrorLocationParser.parse(output))
    }

    private fun assertLocation(output: String, path: String, line: Int, column: Int? = null) {
        assertEquals(listOf(ErrorLocation(path, line, column)), ErrorLocationParser.parse(output))
    }
}
