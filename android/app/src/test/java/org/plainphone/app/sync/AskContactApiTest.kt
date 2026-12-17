// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The Plainphone authors
package org.plainphone.app.sync

import android.app.Application
import com.google.common.truth.Truth.assertThat
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.plainphone.app.requests.PhoneRequest
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AskContactApiTest {
    private lateinit var server: HttpServer
    @Volatile private var status = 201
    @Volatile private var body = RESPONSE
    private val seen = java.util.Collections.synchronizedList(mutableListOf<Triple<String, String, String>>())
    private val api get() = PlainphoneApi("http://127.0.0.1:${server.address.port}")

    @Before
    fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { ex ->
            seen += Triple(ex.requestMethod, ex.requestURI.path, ex.requestBody.readBytes().decodeToString())
            val bytes = body.toByteArray()
            ex.sendResponseHeaders(status, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()
    }

    @After
    fun stop() = server.stop(0)

    @Test
    fun `asking posts kind contact name and number`() {
        val r = api.askContact("pp_d_token", "  Lola  ", "+33788849444")
        assertThat(r.id).isEqualTo("8b0c7c1e-0000-4000-8000-0000000000c1")
        assertThat(r.kind).isEqualTo(PhoneRequest.Kind.CONTACT)
        assertThat(r.name).isEqualTo("Lola")
        assertThat(r.number).isEqualTo("+33788849444")
        assertThat(r.status).isEqualTo(PhoneRequest.Status.PENDING)
        val (method, path, sent) = seen.single()
        assertThat(method).isEqualTo("POST")
        assertThat(path).isEqualTo("/api/device/requests")
        val json = JSONObject(sent)
        assertThat(json.getString("kind")).isEqualTo("contact")
        assertThat(json.getString("name")).isEqualTo("Lola")
        assertThat(json.getString("number")).isEqualTo("+33788849444")
    }

    @Test
    fun `already approved becomes HttpError 409`() {
        status = 409
        body = """{"error":"this number is already an approved contact"}"""
        val err = assertThrows(HttpError::class.java) {
            api.askContact("pp_d_token", "Papa", "+33671058186")
        }
        assertThat(err.status).isEqualTo(409)
    }

    companion object {
        private val RESPONSE = """
            {"id":"8b0c7c1e-0000-4000-8000-0000000000c1","kind":"contact","name":"Lola","number":"+33788849444",
             "status":"pending","decidedVia":null,"waitingForKey":false}
        """.trimIndent()
    }
}
