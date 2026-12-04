package fenvor.financa.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppReleaseTest {
    private val apk = "https://github.com/Fenvor-Tech/fenvor-financa/releases/download/v1.0.42/fenvor-financa.apk"

    private fun json(tag: String, vararg urls: String) =
        """{"tag_name":"$tag","assets":[${urls.joinToString(",") { """{"browser_download_url":"$it"}""" }}]}"""

    @Test fun readsVersionAndApk() {
        assertEquals(
            AppRelease(42, "1.0.42", apk),
            AppRelease.parse(json("v1.0.42", "https://github.com/Fenvor-Tech/fenvor-financa/releases/download/v1.0.42/notes.txt", apk)),
        )
    }

    @Test fun ignoresApksFromOtherRepositories() {
        assertNull(AppRelease.parse(json("v1.0.42", "https://github.com/someone/else/releases/download/v1.0.42/app.apk")))
    }

    @Test fun ignoresTagsWithoutABuildNumber() {
        assertNull(AppRelease.parse(json("primeira-versao", apk)))
    }

    @Test fun ignoresReleasesWithoutApk() {
        assertNull(AppRelease.parse(json("v1.0.42")))
    }
}
