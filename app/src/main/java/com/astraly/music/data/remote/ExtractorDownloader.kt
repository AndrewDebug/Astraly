package com.astraly.music.data.remote

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.TimeUnit

internal class ExtractorDownloader : Downloader() {
    private val http = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .followSslRedirects(false)
        .build()

    override fun execute(request: Request): Response {
        val builder = okhttp3.Request.Builder().url(request.url())
        for ((name, values) in request.headers()) {
            values.forEach { builder.addHeader(name, it) }
        }
        val method = request.httpMethod()
        val bytes = request.dataToSend() ?: if (method == "POST") byteArrayOf() else null
        val call = http.newCall(builder.method(method, bytes?.toRequestBody()).build())
        return call.execute().use {
            val url = it.request.url.toString()
            when (it.code) {
                429 -> throw ReCaptchaException("Limite de acesso do YouTube.", url)
                401, 403 -> throw SearchFailure("O YouTube recusou a consulta pública.")
                in 500..599 -> throw SearchFailure("YouTube indisponível (HTTP ${it.code}).")
            }
            Response(it.code, it.message, it.headers.toMultimap(), it.body?.string(), url)
        }
    }
}
