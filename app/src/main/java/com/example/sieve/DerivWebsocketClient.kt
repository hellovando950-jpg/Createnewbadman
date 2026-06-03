package com.example.sieve

import android.util.Log
import com.example.data.SieveTrade
import com.example.data.TradeRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.*
import org.json.JSONObject
import kotlinx.coroutines.flow.first
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DerivWebsocketClient(
    private val tradeRepository: TradeRepository,
    private val scope: CoroutineScope
) {
    var cushion: Int = 2
    val activeContractMap = ConcurrentHashMap<Long, Int>()

    private val client = OkHttpClient.Builder()
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    
    // Thread-safe ticket caches (max lookback 50 per asset)
    private val tickHistory = ConcurrentHashMap<String, MutableList<TickData>>()

    fun getTickSnapshot(symbol: String): List<TickData> {
        val list = tickHistory[symbol] ?: return emptyList()
        return synchronized(list) {
            ArrayList(list)
        }
    }
    
    // Cache of active metric frames
    private val _metricsMap = MutableStateFlow<Map<String, SieveMetrics>>(emptyMap())
    val metricsMap: StateFlow<Map<String, SieveMetrics>> = _metricsMap

    // Real-time stream of ticks
    private val _tickEventFlow = MutableSharedFlow<TickData>(extraBufferCapacity = 100)
    val tickEventFlow: SharedFlow<TickData> = _tickEventFlow

    // API authorization state and balance
    val isAuthorized = MutableStateFlow(false)
    val balance = MutableStateFlow(10000.0) // Defaults to 10k virtual cash
    val currency = MutableStateFlow("USD")
    val userEmail = MutableStateFlow("")
    val apiAuthError = MutableStateFlow<String?>(null)

    // Latency trackers
    private val _liveRtt = MutableStateFlow<Long>(50) // ms
    val liveRtt: StateFlow<Long> = _liveRtt
    private var lastPingSentTime = 0L

    // Core Indices under monitor
    val monitorIndices = listOf("1HZ10V", "1HZ25V", "1HZ50V", "1HZ75V", "1HZ100V")

    init {
        for (idx in monitorIndices) {
            tickHistory[idx] = mutableListOf()
        }
        
        // Start periodic ping schedule to measure RTT (Latency Gate Guard)
        scope.launch {
            while (isActive) {
                delay(3000)
                sendPing()
            }
        }
    }

    fun connect(appId: String = "1089") {
        val request = Request.Builder()
            .url("wss://ws.derivws.com/websockets/v3?app_id=$appId")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d("DerivWS", "Websocket Connection Open")
                subscribeToAll()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleJsonPayload(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e("DerivWS", "Websocket Error", t)
                // Auto-reconnect after delay
                scope.launch {
                    delay(5000)
                    connect(appId)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Log.d("DerivWS", "Closing socket: $reason")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d("DerivWS", "Socket Closed")
            }
        })
    }

    fun disconnect() {
        webSocket?.close(1000, "User logout")
        webSocket = null
    }

    fun authorizeToken(token: String) {
        if (token.isBlank()) return
        apiAuthError.value = null
        val authObj = JSONObject()
        authObj.put("authorize", token)
        sendPayload(authObj.toString())
    }

    private fun subscribeToAll() {
        for (symbol in monitorIndices) {
            val subObj = JSONObject()
            subObj.put("ticks", symbol)
            sendPayload(subObj.toString())
        }
    }

    private fun sendPing() {
        if (webSocket != null) {
            lastPingSentTime = System.currentTimeMillis()
            val pingObj = JSONObject()
            pingObj.put("ping", 1)
            sendPayload(pingObj.toString())
        }
    }

    private fun sendPayload(json: String) {
        webSocket?.send(json)
    }

    private fun handleJsonPayload(json: String) {
        try {
            val root = JSONObject(json)
            if (root.has("error")) {
                val errObj = root.optJSONObject("error")
                val errMsg = errObj?.optString("message") ?: "API processing error"
                Log.e("DerivWS", "Deriv API Error: $errMsg")
                
                // If it is an authorization related error, surface it
                val errCode = errObj?.optString("code")
                if (errCode == "AuthorizationError" || errCode == "InvalidToken" || root.optString("msg_type") == "authorize") {
                    apiAuthError.value = errMsg
                    isAuthorized.value = false
                }
                return
            }

            val msgType = root.optString("msg_type")

            when (msgType) {
                "tick" -> {
                    val tickObj = root.optJSONObject("tick")
                    if (tickObj != null) {
                        val symbol = tickObj.getString("symbol")
                        val quote = tickObj.getString("quote")
                        val epoch = tickObj.getLong("epoch")
                        
                        val quoteDouble = quote.toDoubleOrNull() ?: 0.0
                        
                        // Clean character filter - isolate exact final digit
                        val lastDigit = extractLastDigit(quote)
                        if (lastDigit != null) {
                            val tickData = TickData(
                                quote = quote,
                                doubleValue = quoteDouble,
                                digit = lastDigit,
                                timestamp = epoch * 1000
                            )
                            
                            handleNewTick(symbol, tickData)
                        }
                    }
                }
                "ping" -> {
                    val rtt = System.currentTimeMillis() - lastPingSentTime
                    _liveRtt.value = rtt
                }
                "authorize" -> {
                    val authObj = root.optJSONObject("authorize")
                    if (authObj != null) {
                        isAuthorized.value = true
                        apiAuthError.value = null
                        balance.value = authObj.optDouble("balance", 10000.0)
                        currency.value = authObj.optString("currency", "USD")
                        userEmail.value = authObj.optString("email", "")

                        // Immediately subscribe to open contracts on Deriv
                        val subObj = JSONObject()
                        subObj.put("proposal_open_contract", 1)
                        subObj.put("subscribe", 1)
                        sendPayload(subObj.toString())
                    }
                }
                "buy" -> {
                    val buyObj = root.optJSONObject("buy")
                    val passObj = root.optJSONObject("passthrough")
                    if (buyObj != null) {
                        val contractId = buyObj.optLong("contract_id")
                        val dbId = passObj?.optInt("db_id") ?: 0
                        
                        if (contractId != 0L && dbId != 0) {
                            activeContractMap[contractId] = dbId
                            
                            // Update startingPrice with contractId in local SQLite
                            scope.launch {
                                try {
                                    val currentList = tradeRepository.allTrades.first()
                                    val match = currentList.find { it.id == dbId }
                                    if (match != null) {
                                        tradeRepository.update(match.copy(startingPrice = contractId.toDouble()))
                                    }
                                } catch (e: Exception) {
                                    Log.e("DerivWS", "Failed to update real trade contract_id mapping", e)
                                }
                            }
                        }

                        val newBal = buyObj.optDouble("balance_after")
                        if (newBal > 0.0) {
                            balance.value = newBal
                        }
                    }
                }
                "proposal_open_contract" -> {
                    val pocObj = root.optJSONObject("proposal_open_contract")
                    if (pocObj != null) {
                        val contractId = pocObj.optLong("contract_id")
                        val status = pocObj.optString("status") // "open", "won", "lost"
                        val profit = pocObj.optDouble("profit", 0.0)
                        val balanceAfter = pocObj.optDouble("balance_after")
                        
                        if (balanceAfter > 0.0) {
                            balance.value = balanceAfter
                        }
                        
                        if (status == "won" || status == "lost") {
                            scope.launch {
                                try {
                                    val dbId = activeContractMap[contractId]
                                    val currentList = tradeRepository.allTrades.first()
                                    val match = if (dbId != null) {
                                        currentList.find { it.id == dbId }
                                    } else {
                                        currentList.find { it.startingPrice == contractId.toDouble() }
                                    }
                                    
                                    if (match != null && match.result == "PENDING") {
                                        val finalResult = if (status == "won") "WIN" else "LOSS"
                                        tradeRepository.update(
                                            match.copy(
                                                endingPrice = profit,
                                                result = finalResult
                                            )
                                        )
                                        if (finalResult == "WIN") {
                                            SieveAudioSynth.playWin()
                                        } else {
                                            SieveAudioSynth.playLoss()
                                        }
                                    }
                                    if (dbId != null) {
                                        activeContractMap.remove(contractId)
                                    }
                                } catch (e: Exception) {
                                    Log.e("DerivWS", "Failed to update poc trade outcome", e)
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("DerivWS", "Payload parsing error", e)
        }
    }

    /**
     * Efficiently isolate final digit character in O(1) time.
     */
    fun extractLastDigit(quoteStr: String): Int? {
        val cleaned = quoteStr.trim()
        for (i in cleaned.indices.reversed()) {
            val char = cleaned[i]
            if (char.isDigit()) {
                return char.toString().toInt()
            }
        }
        return null
    }

    private fun handleNewTick(symbol: String, tick: TickData) {
        // Enforce unweighted 50-tick lookback sliding boundary
        val queue = tickHistory[symbol] ?: return
        
        synchronized(queue) {
            queue.add(tick)
            if (queue.size > 50) {
                queue.removeAt(0) // Drop oldest
            }
            
            // Execute statistical assessment
            val metrics = SieveEngine.analyzeTicks(symbol, queue, cushion)
            
            // Push calculation snapshot back to maps
            val currentMap = _metricsMap.value.toMutableMap()
            currentMap[symbol] = metrics
            _metricsMap.value = currentMap
        }

        // Emit tick events
        scope.launch {
            _tickEventFlow.emit(tick)
        }
    }

    // --- Unified Live Direct Trading Execution (Real Broker Integration) ---

    fun executeLiveWebsocketTrade(
        indexId: String,
        contractType: String,
        anchor: Int,
        barrier: String,
        metrics: SieveMetrics,
        isDemoAccount: Boolean
    ) {
        if (!isAuthorized.value) return
        
        scope.launch {
            val rtt = _liveRtt.value
            
            // 1. Construct and insert SieveTrade into DB as PENDING
            val record = SieveTrade(
                indexId = indexId,
                contractType = contractType,
                anchorDigit = anchor,
                barrier = barrier,
                calculatedSpan = metrics.span,
                frictionRatio = metrics.frictionRatio,
                accumulationScore = metrics.accumulationTensionScore,
                lifecyclePhase = metrics.phase.name,
                signalTimestamp = System.currentTimeMillis(),
                rtt = rtt,
                isPaper = isDemoAccount,
                startingPrice = 0.0, // Updated with actual contract_id upon buy response
                result = "PENDING"
            )
            
            val tradeDbId = tradeRepository.insert(record)
            
            // 2. Formulate immediate direct single-step buy request
            val requestObj = JSONObject()
            requestObj.put("buy", 1)
            requestObj.put("price", 1.0)
            
            val params = JSONObject()
            params.put("amount", 1.0)
            params.put("basis", "stake")
            params.put("currency", currency.value)
            params.put("duration", 2)
            params.put("duration_unit", "t")
            params.put("symbol", indexId)
            
            val derivType = when (contractType) {
                "DIGITUNDER" -> "DIGITUNDER"
                "DIGITOVER" -> "DIGITOVER"
                "DIGITDIFF" -> "DIGITDIFF"
                "DIGITEVEN" -> "DIGITEVEN"
                "DIGITODD" -> "DIGITODD"
                else -> "DIGITDIFF"
            }
            
            params.put("contract_type", derivType)
            if (contractType == "DIGITUNDER" || contractType == "DIGITOVER" || contractType == "DIGITDIFF") {
                params.put("barrier", barrier)
            }
            
            requestObj.put("parameters", params)
            
            // Mirror tradeDbId back via passthrough payload
            val passObj = JSONObject()
            passObj.put("db_id", tradeDbId.toInt())
            requestObj.put("passthrough", passObj)
            
            sendPayload(requestObj.toString())
        }
    }
}
