package app.belajaryuk.android.data

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

/** One request as the fake server saw it. */
class Seen(val method: String, val path: String, val bearer: String?, val body: ByteArray) {
    val text: String get() = String(body)
}

/** A local HTTP server for unit tests: routes are "METHOD /path" (query left out) to a status and a body. */
class FakeServer : AutoCloseable {
    val seen = mutableListOf<Seen>()
    val routes = mutableMapOf<String, (Seen) -> Pair<Int, ByteArray>>()
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    val url: String get() = "http://127.0.0.1:${server.address.port}"

    init {
        server.createContext("/") { exchange ->
            val request = Seen(
                exchange.requestMethod,
                exchange.requestURI.path,
                exchange.requestHeaders.getFirst("Authorization")?.removePrefix("Bearer "),
                exchange.requestBody.readBytes(),
            )
            synchronized(seen) { seen += request }
            val (status, body) = routes["${request.method} ${request.path}"]?.invoke(request) ?: (404 to """{"error":"not_found"}""".toByteArray())
            if (status == 204 || body.isEmpty()) {
                exchange.sendResponseHeaders(status, -1)
            } else {
                exchange.sendResponseHeaders(status, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
            exchange.close()
        }
        server.start()
    }

    fun json(route: String, status: Int = 200, body: (Seen) -> String) {
        routes[route] = { status to body(it).toByteArray() }
    }

    fun count(route: String): Int = synchronized(seen) { seen.count { "${it.method} ${it.path}" == route } }

    override fun close() = server.stop(0)
}
