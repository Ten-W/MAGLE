package com.tai.oeviewer

import org.junit.Assert.*
import org.junit.Test

class DiagnosticsTest {
    @Test fun exportedLogNeverIncludesNetworkMessagesAndSurvivesRestart() {
        val directory = java.nio.file.Files.createTempDirectory("magle-log").toFile()
        try {
            Diagnostics.start(directory)
            Diagnostics.record("WebDAV GET", java.io.IOException("secret", java.net.UnknownHostException("private.example")))
            Diagnostics.record("WebDAV GET", javax.net.ssl.SSLHandshakeException("secret"))
            Diagnostics.start(directory)
            val report = Diagnostics.snapshot()
            assertTrue(report.contains("域名解析") && report.contains("TLS"))
            assertFalse(report.contains("secret") || report.contains("private.example"))
        } finally {
            directory.resolve("diagnostics.txt").delete()
            directory.delete()
        }
    }
}
