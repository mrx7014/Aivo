package com.mrx7014.aivo.data.remote

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class DiscoveredLocalServer(
    val displayName: String,
    val serverType: String,
    val baseUrl: String,
    val models: List<String>,
    val latencyMs: Long
)

/**
 * Discovers local AI servers (Ollama, LM Studio, llama.cpp, vLLM) on the device & local Wi-Fi LAN
 * using Android NsdManager (mDNS) combined with fast parallel HTTP probes on standard local ports.
 */
@Singleton
class LocalNetworkScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val baseClient: OkHttpClient,
    private val json: Json
) {
    private val probeClient: OkHttpClient by lazy {
        baseClient.newBuilder()
            .connectTimeout(650, TimeUnit.MILLISECONDS)
            .readTimeout(1200, TimeUnit.MILLISECONDS)
            .callTimeout(1800, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    suspend fun scan(): List<DiscoveredLocalServer> = withContext(Dispatchers.IO) {
        val candidates = CopyOnWriteArraySet<Pair<String, Int>>()
        // Always probe loopback & emulator host alias first
        for (port in LOCAL_PORTS) {
            candidates.add("127.0.0.1" to port)
            candidates.add("10.0.2.2" to port)
        }

        // Collect mDNS services via NsdManager for ~1.2 seconds
        val nsdHosts = discoverViaNsd(durationMs = 1200L)
        nsdHosts.forEach { (host, port) ->
            candidates.add(host to port)
            for (p in LOCAL_PORTS) candidates.add(host to p)
        }

        // Probe active Wi-Fi/LAN IPv4 subnet (gateway .1 and common host slots + nearby IPs)
        val localIps = findLocalPrivateIpv4s()
        for (ip in localIps) {
            val prefix = ip.substringBeforeLast('.')
            val selfOctet = ip.substringAfterLast('.').toIntOrNull() ?: -1
            val priorityOctets = linkedSetOf(1, 2, 10, 20, 50, 100, 101, 102, 103, 104, 105, 110, 150, 200, 254)
            if (selfOctet in 2..253) {
                for (delta in -8..8) {
                    val o = selfOctet + delta
                    if (o in 1..254 && o != selfOctet) priorityOctets.add(o)
                }
            }
            for (octet in priorityOctets) {
                val targetIp = "$prefix.$octet"
                // Prioritize Ollama (11434) and LM Studio (1234) on LAN scan for snappy results
                candidates.add(targetIp to 11434)
                candidates.add(targetIp to 1234)
            }
        }

        val sem = Semaphore(24)
        val discovered = coroutineScope {
            candidates.map { (host, port) ->
                async {
                    sem.withPermit {
                        probeServer(host, port)
                    }
                }
            }.awaitAll().filterNotNull()
        }

        discovered
            .distinctBy { it.baseUrl }
            .sortedWith(compareBy<DiscoveredLocalServer> { it.latencyMs }.thenBy { it.displayName })
    }

    private suspend fun discoverViaNsd(durationMs: Long): List<Pair<String, Int>> {
        val nsd = runCatching { context.getSystemService(Context.NSD_SERVICE) as? NsdManager }.getOrNull()
            ?: return emptyList()
        val found = CopyOnWriteArraySet<Pair<String, Int>>()
        val serviceTypes = listOf("_ollama._tcp.", "_lmstudio._tcp.", "_http._tcp.")
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()

        for (type in serviceTypes) {
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    val lower = service.serviceName.lowercase()
                    if (type == "_http._tcp." &&
                        !lower.contains("ollama") &&
                        !lower.contains("lm") &&
                        !lower.contains("llama") &&
                        !lower.contains("vllm") &&
                        !lower.contains("openai")
                    ) {
                        return
                    }
                    runCatching {
                        @Suppress("DEPRECATION")
                        nsd.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(info: NsdServiceInfo) {
                                val host = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                    @Suppress("DEPRECATION")
                                    info.hostAddresses.firstOrNull { it is Inet4Address }?.hostAddress
                                        ?: info.host?.hostAddress
                                } else {
                                    @Suppress("DEPRECATION")
                                    info.host?.hostAddress
                                }
                                if (!host.isNullOrBlank() && info.port > 0) {
                                    found.add(host to info.port)
                                }
                            }
                        })
                    }
                }

                override fun onServiceLost(service: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            val started = runCatching {
                nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
                true
            }.getOrDefault(false)
            if (started) listeners.add(listener)
        }

        delay(durationMs)
        listeners.forEach { listener ->
            runCatching { nsd.stopServiceDiscovery(listener) }
        }
        return found.toList()
    }

    private fun probeServer(host: String, port: Int): DiscoveredLocalServer? {
        val origin = "http://$host:$port"
        val start = System.currentTimeMillis()

        // 1. Try OpenAI-compatible /v1/models (supported by Ollama, LM Studio, llama.cpp, vLLM)
        val v1Models = runCatching {
            val req = Request.Builder().url("$origin/v1/models").get().build()
            probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body.string()
                parseOpenAiModelIds(body, json)
            }
        }.getOrNull()

        if (v1Models != null) {
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            val serverType = guessServerType(port, isOllamaTags = false)
            return DiscoveredLocalServer(
                displayName = "$serverType ($host:$port)",
                serverType = serverType,
                baseUrl = "$origin/v1",
                models = v1Models,
                latencyMs = latency
            )
        }

        // 2. Fallback: Ollama native /api/tags
        if (port == 11434) {
            val ollamaModels = runCatching {
                val req = Request.Builder().url("$origin/api/tags").get().build()
                probeClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body.string()
                    parseOllamaTagModels(body, json)
                }
            }.getOrNull()
            if (ollamaModels != null) {
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                return DiscoveredLocalServer(
                    displayName = "Ollama ($host:$port)",
                    serverType = "Ollama",
                    baseUrl = "$origin/v1",
                    models = ollamaModels,
                    latencyMs = latency
                )
            }
        }
        return null
    }

    private fun guessServerType(port: Int, isOllamaTags: Boolean): String = when {
        isOllamaTags || port == 11434 -> "Ollama"
        port == 1234 -> "LM Studio"
        port == 8080 -> "llama.cpp"
        port == 8000 -> "vLLM"
        else -> "Local AI Server"
    }

    private fun findLocalPrivateIpv4s(): List<String> = runCatching {
        val result = mutableListOf<String>()
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
        for (iface in ifaces) {
            if (!iface.isUp || iface.isLoopback) continue
            for (addr in iface.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    addr.hostAddress?.let { result.add(it) }
                }
            }
        }
        result
    }.getOrDefault(emptyList())

    companion object {
        val LOCAL_PORTS = listOf(11434, 1234, 8080, 8000)

        private val defaultJson = Json { ignoreUnknownKeys = true }

        fun parseOpenAiModelIds(body: String, parser: Json = defaultJson): List<String>? {
            val trimmed = body.trim()
            if (!trimmed.startsWith("{")) return null
            return runCatching {
                val obj = parser.parseToJsonElement(trimmed).jsonObject
                val data = obj["data"]?.jsonArray ?: return@runCatching null
                data.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.content?.takeIf { id -> id.isNotBlank() } }
            }.getOrNull()
        }

        fun parseOllamaTagModels(body: String, parser: Json = defaultJson): List<String>? {
            val trimmed = body.trim()
            if (!trimmed.startsWith("{")) return null
            return runCatching {
                val obj = parser.parseToJsonElement(trimmed).jsonObject
                val models = obj["models"]?.jsonArray ?: return@runCatching null
                models.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.content?.takeIf { id -> id.isNotBlank() } }
            }.getOrNull()
        }

        fun isPrivateOrLoopbackHost(host: String): Boolean {
            val lower = host.trim().lowercase()
            if (lower == "localhost" || lower == "127.0.0.1" || lower == "::1" || lower.endsWith(".local")) {
                return true
            }
            val parts = lower.split('.').mapNotNull { it.toIntOrNull() }
            if (parts.size != 4) return false
            val (a, b) = parts[0] to parts[1]
            return a == 10 ||
                a == 127 ||
                (a == 192 && b == 168) ||
                (a == 172 && b in 16..31)
        }
    }
}
