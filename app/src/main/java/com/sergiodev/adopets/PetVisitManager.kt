package com.sergiodev.adopets

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

data class NearbyPet(val name: String, val host: String, val port: Int, val pet: String)

object PetVisitManager {
    const val ACTION_STATE = "com.sergiodev.adopets.VISIT_STATE"
    const val EXTRA_STATE = "state"
    private const val PORT = 47831
    private const val SERVICE_TYPE = "_adopets._tcp."
    private lateinit var app: Context
    private var nsd: NsdManager? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private var server: ServerSocket? = null
    private val pending = ConcurrentHashMap<String, Socket>()
    private val decisions = ConcurrentHashMap<String, String>()
    private val seen = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var started = false
    @Volatile private var session: Socket? = null
    @Volatile private var statusCallback: ((String) -> Unit)? = null
    private var ownServiceName = ""

    fun friends(context: Context): List<String> {
        val saved = context.applicationContext.getSharedPreferences("adopets_settings", Context.MODE_PRIVATE)
            .getStringSet("pet_friends", emptySet()) ?: emptySet()
        return saved.toList().sorted()
    }

    private fun rememberFriend(deviceName: String, pet: String) {
        val prefs = app.getSharedPreferences("adopets_settings", Context.MODE_PRIVATE)
        val saved = prefs.getStringSet("pet_friends", emptySet())?.toMutableSet() ?: mutableSetOf()
        val petLabel = when (pet) { "dog" -> "Perrito"; "dragon" -> "Dragón"; else -> "Gatito" }
        saved.add("$petLabel · $deviceName")
        prefs.edit().putStringSet("pet_friends", saved).apply()
    }

    fun start(context: Context, callback: ((String) -> Unit)? = null) {
        app = context.applicationContext
        if (callback != null) statusCallback = callback
        if (started) return
        started = true
        nsd = app.getSystemService(Context.NSD_SERVICE) as NsdManager
        thread(name = "adopets-local-server") {
            try {
                server = ServerSocket(PORT)
                announce()
                while (started) {
                    val socket = server!!.accept()
                    socket.soTimeout = 35_000
                    thread(name = "adopets-incoming-visit") { handleIncoming(socket) }
                }
            } catch (_: Exception) {
                started = false
                status("No se pudo iniciar el servicio local de visitas.")
            }
        }
    }

    private fun announce() {
        ownServiceName = "ADO-" + Build.MODEL.replace(" ", "").take(12) + "-" + UUID.randomUUID().toString().take(5)
        val pet = app.getSharedPreferences("adopets_settings", Context.MODE_PRIVATE).getString("pet", "cat") ?: "cat"
        val info = NsdServiceInfo().apply {
            serviceName = ownServiceName
            serviceType = SERVICE_TYPE
            port = PORT
            setAttribute("pet", pet)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) { status("ADO Pets está listo para recibir visitas por Wi-Fi.") }
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) { status("No se pudo anunciar la mascota: " + errorCode) }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        registration = listener
        runCatching { nsd?.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    fun discover(context: Context, onFound: (NearbyPet) -> Unit) {
        start(context)
        seen.clear()
        discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) { status("Buscando mascotas ADO Pets en tu Wi-Fi…") }
            override fun onServiceFound(info: NsdServiceInfo) {
                if (!info.serviceName.startsWith("ADO-") || info.serviceName == ownServiceName) return
                nsd?.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val host = serviceInfo.host?.hostAddress ?: return
                        val key = host + ":" + serviceInfo.port
                        if (!seen.add(key)) return
                        val pet = serviceInfo.attributes?.get("pet")?.toString(Charsets.UTF_8) ?: "cat"
                        onFound(NearbyPet(serviceInfo.serviceName, host, serviceInfo.port, pet))
                        status("Mascota encontrada: " + serviceInfo.serviceName)
                    }
                })
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) { discovery = null; status("Error al buscar dispositivos: " + errorCode) }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) { discovery = null }
        }
        discovery = listener
        runCatching { nsd?.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    fun invite(device: NearbyPet) {
        thread(name = "adopets-outgoing-visit") {
            try {
                val socket = Socket(device.host, device.port)
                socket.soTimeout = 35_000
                val output = PrintWriter(socket.getOutputStream(), true)
                val input = BufferedReader(InputStreamReader(socket.getInputStream()))
                val pet = app.getSharedPreferences("adopets_settings", Context.MODE_PRIVATE).getString("pet", "cat") ?: "cat"
                output.println("INVITE|" + Build.MODEL + "|" + pet)
                val answer = input.readLine()
                if (answer == "ACCEPT") {
                    rememberFriend(device.name, device.pet)
                    socket.soTimeout = 0
                    session = socket
                    state("PLAY")
                    status("¡Visita aceptada! Las mascotas están juntas.")
                    readSession(socket, input)
                } else {
                    socket.close()
                    status("La visita fue rechazada o no hubo respuesta.")
                }
            } catch (_: Exception) {
                status("No se pudo conectar. Comprueba que ambos teléfonos estén en la misma Wi-Fi.")
            }
        }
    }

    private fun handleIncoming(socket: Socket) {
        try {
            val input = BufferedReader(InputStreamReader(socket.getInputStream()))
            val output = PrintWriter(socket.getOutputStream(), true)
            val fields = (input.readLine() ?: "").split("|")
            if (fields.size < 3 || fields[0] != "INVITE") { socket.close(); return }
            val id = UUID.randomUUID().toString()
            pending[id] = socket
            showInvitation(id, fields[1], fields[2])
            val deadline = System.currentTimeMillis() + 30_000L
            var decision: String? = null
            while (decision == null && System.currentTimeMillis() < deadline && socket.isConnected) {
                decision = decisions.remove(id)
                Thread.sleep(120)
            }
            pending.remove(id)
            if (decision == "ACCEPT") {
                rememberFriend(fields[1], fields[2])
                output.println("ACCEPT")
                socket.soTimeout = 0
                session = socket
                state("PLAY")
                readSession(socket, input)
            } else {
                output.println("REJECT")
                socket.close()
            }
        } catch (_: Exception) {
            runCatching { socket.close() }
        }
    }

    fun respond(id: String, accept: Boolean) {
        if (!pending.containsKey(id)) return
        decisions[id] = if (accept) "ACCEPT" else "REJECT"
        status(if (accept) "Has aceptado la visita." else "Has rechazado la visita.")
        if (accept) runCatching { if (Build.VERSION.SDK_INT >= 26) app.startForegroundService(Intent(app, PetOverlayService::class.java)) else app.startService(Intent(app, PetOverlayService::class.java)) }
    }

    private fun readSession(socket: Socket, input: BufferedReader) {
        try {
            while (true) {
                when (val line = input.readLine() ?: break) {
                    "PLAY", "SLEEP", "GREET" -> state(line)
                    "END" -> break
                }
            }
        } catch (_: Exception) {
        } finally {
            if (session === socket) session = null
            state("HOME")
            runCatching { socket.close() }
            status("La visita terminó. Tu mascota volvió a casa.")
        }
    }

    fun setAction(action: String) {
        if (action !in listOf("PLAY", "SLEEP", "GREET")) return
        val socket = session
        if (socket != null) thread { runCatching { PrintWriter(socket.getOutputStream(), true).println(action) } }
        state(action)
    }

    fun endVisit() {
        val socket = session
        session = null
        if (socket != null) thread { runCatching { PrintWriter(socket.getOutputStream(), true).println("END"); socket.close() } }
        state("HOME")
    }

    private fun showInvitation(id: String, device: String, pet: String) {
        val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = "adopets_visits"
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(channel, "Invitaciones ADO Pets", NotificationManager.IMPORTANCE_HIGH))
        fun makeAction(accept: Boolean): Notification.Action {
            val intent = Intent(app, VisitDecisionReceiver::class.java).putExtra("id", id).putExtra("accept", accept)
            val pendingIntent = PendingIntent.getBroadcast(app, id.hashCode() + if (accept) 1 else 2, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val icon = if (accept) android.R.drawable.checkbox_on_background else android.R.drawable.ic_delete
            val label = if (accept) "✓ Aceptar" else "✕ Rechazar"
            return Notification.Action.Builder(icon, label, pendingIntent).build()
        }
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(app, channel) else Notification.Builder(app)
        manager.notify(id.hashCode(), builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("¡Una mascota quiere visitarte!")
            .setContentText(device + " y su mascota (" + pet + ") quieren entrar a tu pantalla.")
            .setAutoCancel(true).addAction(makeAction(true)).addAction(makeAction(false)).build())
    }

    private fun state(value: String) {
        app.sendBroadcast(Intent(ACTION_STATE).setPackage(app.packageName).putExtra(EXTRA_STATE, value))
    }
    private fun status(value: String) {
        statusCallback?.let { callback -> Handler(app.mainLooper).post { callback(value) } }
    }
}
