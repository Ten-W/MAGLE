package com.tai.oeviewer

import java.io.File
import java.net.*
import java.util.concurrent.Executors

internal object Diagnostics {
    private val writer = Executors.newSingleThreadExecutor()
    private lateinit var file: File
    private var last = ""
    private var previous = 0L

    fun start(directory: File) {
        file = File(directory, "diagnostics.txt")
        record("MAGLE " + BuildConfig.VERSION_NAME + " · Android API " + android.os.Build.VERSION.SDK_INT)
    }

    fun reason(error: Throwable): String {
        for (cause in generateSequence(error) { it.cause }.take(8)) {
            when (cause) {
                is UnknownHostException -> return "域名解析失败"
                is SocketTimeoutException -> return "连接或读取超时"
                is javax.net.ssl.SSLException, is java.security.cert.CertificateException -> return "TLS 握手或证书验证失败"
                is ConnectException -> return "无法连接服务器端口"
                is NoRouteToHostException -> return "网络不可达"
                is java.io.FileNotFoundException -> return "未找到文件"
                is SecurityException -> return "权限不足"
                is org.json.JSONException -> return "库数据格式错误"
                is jcifs.smb.SmbException -> return "SMB 0x" + cause.ntStatus.toUInt().toString(16)
            }
        }
        return error.javaClass.simpleName
    }

    // Only fixed operation labels and numeric status codes, never exception messages or URLs.
    @Synchronized fun record(event: String, error: Throwable? = null) {
        if (!::file.isInitialized || error is java.util.concurrent.CancellationException) return
        val line = if (error == null) event else "$event · " + reason(error)
        val now = System.currentTimeMillis()
        if (line == last && now - previous in 0..4999) return
        last = line
        previous = now
        writer.execute {
            runCatching {
                if (file.length() >= 65536) file.writeText(file.readText().takeLast(18000).substringAfter('\n'))
                file.appendText(java.time.Instant.ofEpochMilli(now).toString() + " " + line + "\n")
            }
        }
    }
    fun snapshot(): String = writer.submit<String> { file.readText() }.get()
}
