package com.shakeelbirmani.btremote

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

@SuppressLint("MissingPermission")
class HidManager private constructor(private val appContext: Context) {

    private val prefs = appContext.getSharedPreferences("bt_hid_prefs", Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val mgr = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        mgr?.adapter ?: BluetoothAdapter.getDefaultAdapter()
    }

    private var hidDevice: BluetoothHidDevice? = null
    private var appRegistered = false
    private var proxyPending = false
    private var targetDevice: BluetoothDevice? = null
    private var receiversRegistered = false

    // Every host currently connected (address -> device), so one host disconnecting
    // does not flip the UI to "disconnected" while another is still connected.
    private val connectedDevices = LinkedHashMap<String, BluetoothDevice>()

    private var reconnectAttempts = 0

    // Keys requested (e.g. from a widget) before the HID link was ready (max 4, short TTL).
    private val pendingKeys = ArrayDeque<Pair<String, Long>>()

    // Set when the USER disconnected; stops every automatic reconnect until they connect again.
    private var userDisconnected = false

    // A widget asked for a connection: connect even when "auto-reconnect" is off.
    private var forceConnect = false

    private val typingRunnables = ArrayList<Runnable>()
    var typing by mutableStateOf(false)
        private set

    var connected by mutableStateOf(false)
        private set
    var status by mutableStateOf("Disconnected")
        private set
    var scanning by mutableStateOf(false)
        private set
    var tick by mutableIntStateOf(0)
        private set

    val found = mutableStateListOf<BluetoothDevice>()

    var speed by mutableStateOf(prefs.getFloat("speed", 1.5f))
    var natural by mutableStateOf(prefs.getBoolean("natural", false))
    var haptic by mutableStateOf(prefs.getBoolean("haptic", true))
    var hapticConnectedOnly by mutableStateOf(prefs.getBoolean("haptic_connected_only", false))
    /** True when a press should vibrate right now. */
    val shouldBuzz: Boolean get() = haptic && (!hapticConnectedOnly || connected)
    var auto by mutableStateOf(prefs.getBoolean("auto", true))
    var accent by mutableIntStateOf(prefs.getInt("accent", 0).coerceIn(0, PAL.lastIndex))
    var keepAwake by mutableStateOf(prefs.getBoolean("keep_awake", false))
    var volumeKeys by mutableStateOf(prefs.getBoolean("volume_keys", false))
    var confirmPower by mutableStateOf(prefs.getBoolean("confirm_power", false))

    /** True while the in-app "Send Power?" confirmation dialog should be visible. */
    var powerPrompt by mutableStateOf(false)
        private set

    private var lastWidgetPowerTap = 0L

    /** Name of the device we are currently talking to (for compact UI). */
    val connectedName: String get() = label(targetDevice)

    // ---------------------------------------------------------------- runnables

    private val reconnectRunnable = Runnable {
        val dev = targetDevice ?: savedDevice()
        if (dev != null && !connected && auto && !userDisconnected && appRegistered) {
            connectInternal(dev)
        }
    }

    private val keyReleaseRunnable = Runnable { send(1, ByteArray(8)) }
    private val consumerReleaseRunnable = Runnable { send(2, byteArrayOf(0x00, 0x00)) }
    private val mouseReleaseRunnable = Runnable { send(3, byteArrayOf(0x00, 0x00, 0x00, 0x00)) }

    // ---------------------------------------------------------------- HID callback

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            mainHandler.post {
                appRegistered = registered
                if (!registered) {
                    connectedDevices.clear()
                    connected = false
                    status = "HID profile inactive"
                } else {
                    if (pluggedDevice != null && targetDevice == null) targetDevice = pluggedDevice
                    // Pick up a link that already exists (e.g. after process restart).
                    try {
                        hidDevice?.connectedDevices?.forEach { markConnected(it) }
                    } catch (_: Exception) {
                    }
                    if (!connected) {
                        status = "Ready"
                        val dev = pluggedDevice ?: targetDevice ?: savedDevice()
                        if (dev != null && (auto || forceConnect) && !userDisconnected) connectInternal(dev)
                        forceConnect = false
                    }
                }
                touch()
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            mainHandler.post {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        if (device != null) markConnected(device)
                    }
                    BluetoothProfile.STATE_CONNECTING -> {
                        if (!connected) status = "Connecting…"
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        val addr = device?.address
                        val relevant = addr == null ||
                                addr == targetDevice?.address ||
                                addr == prefs.getString("last_mac", null)
                        if (addr != null) connectedDevices.remove(addr)
                        connected = connectedDevices.isNotEmpty()
                        if (connected) {
                            targetDevice = connectedDevices.values.first()
                            status = "Connected to ${label(targetDevice)}"
                        } else {
                            status = "Disconnected"
                            cancelTyping()
                            if (relevant) scheduleReconnect()
                        }
                    }
                    BluetoothProfile.STATE_DISCONNECTING -> {
                        if (device == null || device.address == targetDevice?.address) {
                            status = "Disconnecting…"
                        }
                    }
                }
                touch()
            }
        }

        override fun onInterruptData(device: BluetoothDevice?, reportId: Byte, data: ByteArray?) = Unit

        override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
            val hid = hidDevice ?: return
            val dev = device ?: return
            val size = when (id.toInt()) {
                1 -> 8
                2 -> 2
                3 -> 4
                4 -> 7
                else -> 0
            }
            try {
                if (type == BluetoothHidDevice.REPORT_TYPE_INPUT && size > 0) {
                    val neutral = ByteArray(size)
                    if (id.toInt() == 4) neutral[6] = HAT_NONE.toByte() // 0 would mean "up"
                    hid.replyReport(dev, type, id, neutral)
                } else {
                    hid.reportError(dev, BluetoothHidDevice.ERROR_RSP_UNSUPPORTED_REQ)
                }
            } catch (_: Exception) {
            }
        }

        override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
            val hid = hidDevice ?: return
            val dev = device ?: return
            try {
                hid.reportError(dev, BluetoothHidDevice.ERROR_RSP_UNSUPPORTED_REQ)
            } catch (_: Exception) {
            }
        }

        override fun onSetProtocol(device: BluetoothDevice?, protocol: Byte) = Unit

        override fun onVirtualCableUnplug(device: BluetoothDevice?) {
            mainHandler.post {
                device?.address?.let { connectedDevices.remove(it) }
                connected = connectedDevices.isNotEmpty()
                if (!connected) status = "Disconnected"
                touch()
            }
        }
    }

    // ---------------------------------------------------------------- profile proxy

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            proxyPending = false
            val hid = proxy as? BluetoothHidDevice ?: return
            hidDevice = hid
            registerHidApp(hid)
            touch()
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            proxyPending = false
            appRegistered = false
            connectedDevices.clear()
            connected = false
            hidDevice = null
            status = "HID service stopped"
            // NOTE: the broadcast receiver is intentionally kept registered so that
            // ACTION_STATE_CHANGED can bring the profile back when Bluetooth returns.
            touch()
        }
    }

    // ---------------------------------------------------------------- broadcasts

    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val dev = deviceExtra(intent)
                    if (dev != null && found.none { it.address == dev.address }) {
                        found.add(dev)
                        tick++
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    scanning = false
                    if (!connected && status == "Scanning…") {
                        status = "Select a device"
                    }
                    tick++
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val dev = deviceExtra(intent)
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    // Only continue the connection for the device WE asked to pair with,
                    // never for unrelated devices (earbuds, watch, car...) that bond meanwhile.
                    if (bondState == BluetoothDevice.BOND_BONDED && dev != null) {
                        // Our own pairing request, or a computer that paired from its side.
                        // Unrelated devices (earbuds, watch, car...) are still ignored.
                        val isComputer = dev.bluetoothClass?.majorDeviceClass ==
                                android.bluetooth.BluetoothClass.Device.Major.COMPUTER
                        if (dev.address == targetDevice?.address || (isComputer && !connected)) {
                            tick++
                            // Give the host a moment to read our HID service before connecting.
                            mainHandler.postDelayed({
                                if (!isConnectedTo(dev)) connect(dev)
                            }, 1500L)
                        }
                    }
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (btState == BluetoothAdapter.STATE_ON) {
                        ensureProfileProxy()
                    } else if (btState == BluetoothAdapter.STATE_OFF) {
                        mainHandler.removeCallbacks(reconnectRunnable)
                        cancelTyping()
                        connectedDevices.clear()
                        connected = false
                        closeProfile() // release the proxy, otherwise every off/on cycle leaks one
                        status = "Bluetooth off"
                        touch()
                    }
                }
            }
        }
    }

    private fun deviceExtra(intent: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

    // ---------------------------------------------------------------- lifecycle

    fun start() {
        registerReceiversIfNeeded()
        val adapter = bluetoothAdapter
        if (adapter == null) {
            status = "No Bluetooth adapter"
            return
        }
        if (!hasConnectPermission()) {
            status = "Grant Bluetooth permission"
            return
        }
        if (!adapter.isEnabled) {
            status = "Bluetooth off"
            return
        }
        if (!HidService.running) HidService.start(appContext)
        ensureProfileProxy()
    }

    fun onResumeSync() {
        reconnectAttempts = 0 // the user is looking at the app: allow fresh reconnect attempts
        start()
        val hid = hidDevice
        val dev = targetDevice ?: savedDevice()
        if (hid != null && appRegistered && !connected && dev != null && auto && !userDisconnected) {
            connectInternal(dev)
        } else if (connected) {
            status = "Connected to ${label(targetDevice)}"
        }
        touch()
    }

    fun save() {
        prefs.edit()
            .putFloat("speed", speed)
            .putBoolean("natural", natural)
            .putBoolean("haptic", haptic)
            .putBoolean("haptic_connected_only", hapticConnectedOnly)
            .putBoolean("auto", auto)
            .putInt("accent", accent)
            .putBoolean("keep_awake", keepAwake)
            .putBoolean("volume_keys", volumeKeys)
            .putBoolean("confirm_power", confirmPower)
            .apply()
    }

    fun bonded(): List<BluetoothDevice> {
        if (!hasConnectPermission()) return emptyList()
        return bluetoothAdapter?.bondedDevices?.toList().orEmpty()
    }

    fun scan() {
        val adapter = bluetoothAdapter ?: return
        if (!hasScanPermission()) {
            status = "Scan permission required"
            return
        }
        found.clear()
        scanning = true
        status = "Scanning…"
        if (adapter.isDiscovering) adapter.cancelDiscovery()
        adapter.startDiscovery()
        tick++
    }

    fun pair(device: BluetoothDevice) {
        if (!hasConnectPermission()) return
        val adapter = bluetoothAdapter
        if (adapter?.isDiscovering == true) adapter.cancelDiscovery()
        scanning = false
        targetDevice = device
        reconnectAttempts = 0
        userDisconnected = false
        if (device.bondState == BluetoothDevice.BOND_BONDED) {
            connectInternal(device)
        } else {
            status = "Pairing with ${label(device)}…"
            device.createBond()
        }
        tick++
    }

    /** User-initiated connect (resets the auto-reconnect back-off). */
    fun connect(device: BluetoothDevice) {
        reconnectAttempts = 0
        userDisconnected = false
        connectInternal(device)
    }

    private fun connectInternal(device: BluetoothDevice) {
        if (!hasConnectPermission()) return
        val adapter = bluetoothAdapter
        if (adapter?.isDiscovering == true) adapter.cancelDiscovery()
        scanning = false
        targetDevice = device
        prefs.edit().putString("last_mac", device.address).apply()

        if (connectedDevices.containsKey(device.address)) {
            connected = true
            status = "Connected to ${label(device)}"
            tick++
            return
        }

        val hid = hidDevice
        if (hid == null) {
            status = "Preparing HID profile…"
            ensureProfileProxy()
            return
        }
        if (!appRegistered) {
            status = "Registering HID device…"
            registerHidApp(hid)
            return
        }

        status = "Connecting to ${label(device)}…"
        try {
            hid.connect(device)
        } catch (_: Exception) {
            status = "Connection failed"
        }
        tick++
    }

    fun isConnectedTo(device: BluetoothDevice): Boolean = connectedDevices.containsKey(device.address)

    fun disconnect(device: BluetoothDevice? = null) {
        val hid = hidDevice ?: return
        val dev = device ?: targetDevice ?: return
        mainHandler.removeCallbacks(reconnectRunnable)
        reconnectAttempts = MAX_RECONNECT_ATTEMPTS
        userDisconnected = true
        try {
            hid.disconnect(dev)
        } catch (_: Exception) {
        }
    }

    /**
     * Forgets ONLY the device this remote was last connected to.
     * (The old unpairAll() removed every Bluetooth bond on the phone — headphones, watch, car...)
     */
    fun forgetSavedDevice() {
        if (!hasConnectPermission()) return
        val dev = targetDevice ?: savedDevice()
        mainHandler.removeCallbacks(reconnectRunnable)
        reconnectAttempts = MAX_RECONNECT_ATTEMPTS
        var unpaired = true
        if (dev != null) {
            try {
                hidDevice?.disconnect(dev)
            } catch (_: Exception) {
            }
            unpaired = try {
                dev.javaClass.getMethod("removeBond").invoke(dev)
                true
            } catch (_: Exception) {
                false
            }
        }
        prefs.edit().remove("last_mac").apply()
        connectedDevices.clear()
        targetDevice = null
        connected = false
        status = if (unpaired) "Disconnected" else "Forgotten. Remove pairing in system Bluetooth settings"
        touch()
    }

    // ---------------------------------------------------------------- sending

    private fun isReady(): Boolean = hidDevice != null && targetDevice != null && connected

    private fun send(reportId: Int, data: ByteArray): Boolean {
        val hid = hidDevice ?: return false
        val dev = targetDevice ?: return false
        return try {
            hid.sendReport(dev, reportId, data)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Entry point for widgets. If the HID link is not up yet (cold process start) the key is
     * remembered for a few seconds and sent as soon as the connection is established.
     */
    fun executeKey(id: String): Boolean {
        // Widgets cannot show a dialog, so with "Confirm Power" on they need a second tap within 3 s.
        if (id == "power" && confirmPower) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastWidgetPowerTap > 3000L) {
                lastWidgetPowerTap = now
                mainHandler.post {
                    Toast.makeText(appContext, "Tap Power again to confirm", Toast.LENGTH_SHORT).show()
                }
                return true
            }
            lastWidgetPowerTap = 0L
        }
        if (isReady()) {
            sendKeyNow(id)
            return true
        }
        // Not connected: only queue the key if we can actually try to connect.
        if (!hasConnectPermission()) return false
        if (bluetoothAdapter?.isEnabled != true) return false
        val dev = targetDevice ?: savedDevice() ?: return false
        userDisconnected = false // tapping a widget is an explicit request
        forceConnect = true
        while (pendingKeys.size >= 4) pendingKeys.removeFirst()
        pendingKeys.addLast(id to SystemClock.elapsedRealtime())
        start()
        if (hidDevice != null && appRegistered && !connected) connectInternal(dev)
        return true
    }

    /** In-app Power button: asks first when "Confirm Power" is enabled. */
    fun requestPower() {
        if (confirmPower) powerPrompt = true else consumer(0x30)
    }

    fun confirmPowerNow() {
        powerPrompt = false
        consumer(0x30)
    }

    fun dismissPowerPrompt() {
        powerPrompt = false
    }

    private fun flushPending() {
        if (pendingKeys.isEmpty()) return
        // Some hosts ignore reports sent the instant the link comes up: wait a moment.
        mainHandler.postDelayed({
            val now = SystemClock.elapsedRealtime()
            var delay = 0L
            while (pendingKeys.isNotEmpty()) {
                val (id, at) = pendingKeys.removeFirst()
                if (connected && now - at <= PENDING_KEY_TTL_MS) {
                    mainHandler.postDelayed({ sendKeyNow(id) }, delay)
                    delay += 150L
                }
            }
        }, 300L)
    }

    private fun sendKeyNow(id: String) {
        when (id) {
            "power" -> consumer(0x30)
            "home" -> consumer(0x223)
            "back" -> consumer(0x224)
            "menu" -> consumer(0x40)
            "pp" -> consumer(0xCD)
            "prev" -> consumer(0xB6)
            "next" -> consumer(0xB5)
            "rw" -> consumer(0xB4)
            "ff" -> consumer(0xB3)
            "stop" -> consumer(0xB7)
            "mute" -> consumer(0xE2)
            "volup" -> consumer(0xE9)
            "voldown" -> consumer(0xEA)
            "chup" -> consumer(0x9C)
            "chdown" -> consumer(0x9D)
            "up" -> key(0x52)
            "down" -> key(0x51)
            "left" -> key(0x50)
            "right" -> key(0x4F)
            "ok" -> key(0x28)
            "search" -> consumer(0x221)
            "enter" -> key(0x28)
            "delete" -> key(0x2A)
            else -> CAT[id]?.act(this)
        }
    }

    fun key(usageCode: Int, modifiers: Int = 0) {
        mainHandler.removeCallbacks(keyReleaseRunnable)
        val press = byteArrayOf(
            modifiers.toByte(), 0x00, usageCode.toByte(), 0x00, 0x00, 0x00, 0x00, 0x00
        )
        if (send(1, press)) mainHandler.postDelayed(keyReleaseRunnable, 45)
    }

    fun consumer(usageId: Int) {
        mainHandler.removeCallbacks(consumerReleaseRunnable)
        val lo = (usageId and 0xFF).toByte()
        val hi = ((usageId ushr 8) and 0xFF).toByte()
        if (send(2, byteArrayOf(lo, hi))) mainHandler.postDelayed(consumerReleaseRunnable, 50)
    }

    private var moveX = 0
    private var moveY = 0
    private var moveWheel = 0
    private var moveButtons = 0
    private var moveScheduled = false
    private var lastMoveSent = 0L
    private val moveRunnable = Runnable { flushMove() }

    /**
     * Touch events arrive unevenly and faster than the link can take them, so movement is
     * collected and sent as one report at a steady pace.
     */
    fun move(dx: Int, dy: Int, wheel: Int = 0, buttons: Int = 0) {
        if (!connected) return
        moveX += dx
        moveY += dy
        moveWheel += if (natural) -wheel else wheel
        moveButtons = buttons.coerceIn(0, 7)
        if (!moveScheduled) {
            moveScheduled = true
            val wait = lastMoveSent + MOVE_INTERVAL_MS - SystemClock.uptimeMillis()
            mainHandler.postDelayed(moveRunnable, wait.coerceAtLeast(0L))
        }
    }

    private fun flushMove() {
        moveScheduled = false
        if (!connected) {
            moveX = 0; moveY = 0; moveWheel = 0
            return
        }
        // A mouse report carries -127..127 per axis; any remainder goes in the next one.
        val x = moveX.coerceIn(-127, 127)
        val y = moveY.coerceIn(-127, 127)
        val w = moveWheel.coerceIn(-127, 127)
        lastMoveSent = SystemClock.uptimeMillis()
        // If the report is refused, keep the distance and retry instead of losing it.
        if (send(3, byteArrayOf(moveButtons.toByte(), x.toByte(), y.toByte(), w.toByte()))) {
            moveX -= x; moveY -= y; moveWheel -= w
        }
        if (moveX != 0 || moveY != 0 || moveWheel != 0) {
            moveScheduled = true
            mainHandler.postDelayed(moveRunnable, MOVE_INTERVAL_MS)
        }
    }

    fun click(buttons: Int = 1) {
        mainHandler.removeCallbacks(mouseReleaseRunnable)
        val b = buttons.coerceIn(0, 7).toByte()
        if (send(3, byteArrayOf(b, 0x00, 0x00, 0x00))) {
            mainHandler.postDelayed(mouseReleaseRunnable, 45)
        }
    }

    fun rightClick() = click(2)

    private var padButtons = 0
    private var padX = 0
    private var padY = 0
    private var padZ = 0
    private var padRz = 0
    private var padHatValue = HAT_NONE
    private var padScheduled = false
    private val padRunnable = Runnable { sendPad() }

    private fun padReport() = byteArrayOf(
        padX.toByte(), padY.toByte(), padZ.toByte(), padRz.toByte(),
        (padButtons and 0xFF).toByte(), ((padButtons ushr 8) and 0xFF).toByte(), padHatValue.toByte()
    )

    private fun sendPad() {
        mainHandler.removeCallbacks(padRunnable)
        padScheduled = false
        send(4, padReport())
    }

    fun padHold(down: Boolean, buttons: Int) {
        padButtons = if (down) padButtons or buttons else padButtons and buttons.inv()
        sendPad()
    }

    /** Direction 0..7 clockwise from up, or HAT_NONE. */
    fun padHat(value: Int) {
        if (value == padHatValue) return
        padHatValue = value
        sendPad()
    }

    /** Stick position, -127..127. Movement is paced; returning to centre is sent at once. */
    fun padStick(right: Boolean, x: Int, y: Int) {
        if (right) { padZ = x; padRz = y } else { padX = x; padY = y }
        if (x == 0 && y == 0) sendPad()
        else if (!padScheduled) {
            padScheduled = true
            mainHandler.postDelayed(padRunnable, MOVE_INTERVAL_MS)
        }
    }

    fun padReset() {
        padButtons = 0; padX = 0; padY = 0; padZ = 0; padRz = 0; padHatValue = HAT_NONE
        sendPad()
    }

    /**
     * Types [text] on the host (US layout).
     * Returns -1 if not connected (nothing was sent), otherwise how many characters
     * could not be typed and were skipped.
     */
    fun type(text: String): Int {
        if (text.isEmpty()) return 0
        if (!connected) return -1
        cancelTyping()
        val clean = text
            .replace("\r\n", "\n").replace('\r', '\n')
            .replace('\u2018', '\'').replace('\u2019', '\'')
            .replace('\u201C', '"').replace('\u201D', '"')
            .replace('\u2013', '-').replace('\u2014', '-')
        var delay = 0L
        var skipped = 0
        clean.forEach { ch ->
            val (mod, usage) = asciiToHid(ch)
            if (usage == 0) {
                skipped++
            } else {
                val r = Runnable { key(usage, mod) }
                typingRunnables.add(r)
                mainHandler.postDelayed(r, delay)
                delay += 65L
            }
        }
        if (typingRunnables.isNotEmpty()) {
            typing = true
            val done = Runnable { typingRunnables.clear(); typing = false }
            typingRunnables.add(done)
            mainHandler.postDelayed(done, delay + 60L)
        }
        return skipped
    }

    fun cancelTyping() {
        typingRunnables.forEach { mainHandler.removeCallbacks(it) }
        typingRunnables.clear()
        typing = false
    }

    // ---------------------------------------------------------------- shutdown

    /** Unregisters the HID app and closes the profile proxy (no leaks). */
    private fun closeProfile() {
        val hid = hidDevice
        try { hid?.unregisterApp() } catch (_: Exception) {}
        try {
            if (hid != null) bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid)
        } catch (_: Exception) {}
        hidDevice = null
        appRegistered = false
        proxyPending = false
    }

    /** Fully stops the remote: disconnect, release Bluetooth objects, cancel everything pending. */
    fun quit() {
        mainHandler.removeCallbacksAndMessages(null)
        typingRunnables.clear()
        typing = false
        // The pending send was just removed, so clear its flag or movement never restarts.
        moveScheduled = false
        moveX = 0; moveY = 0; moveWheel = 0
        padButtons = 0; padX = 0; padY = 0; padZ = 0; padRz = 0
        padHatValue = HAT_NONE
        padScheduled = false
        pendingKeys.clear()
        reconnectAttempts = MAX_RECONNECT_ATTEMPTS
        userDisconnected = true
        try {
            targetDevice?.let { hidDevice?.disconnect(it) }
        } catch (_: Exception) {}
        closeProfile()
        connectedDevices.clear()
        connected = false
        status = "Stopped"
        tick++
    }

    // ---------------------------------------------------------------- internals

    private fun recordRecent(device: BluetoothDevice) {
        val list = (prefs.getString("recent_macs", "") ?: "")
            .split(",")
            .filter { it.isNotBlank() && it != device.address }
            .toMutableList()
        list.add(0, device.address)
        prefs.edit().putString("recent_macs", list.take(5).joinToString(",")).apply()
    }

    /** Paired devices this remote connected to before, most recent first (max 5). */
    fun recentDevices(): List<BluetoothDevice> {
        val byMac = bonded().associateBy { it.address }
        return (prefs.getString("recent_macs", "") ?: "")
            .split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { byMac[it] }
    }

    /** Switch to another paired host: drops the current link first, then connects. */
    fun switchTo(device: BluetoothDevice) {
        if (!hasConnectPermission()) return
        userDisconnected = false
        reconnectAttempts = 0
        mainHandler.removeCallbacks(reconnectRunnable)
        val others = connectedDevices.values.filter { it.address != device.address }
        targetDevice = device
        prefs.edit().putString("last_mac", device.address).apply()
        if (others.isEmpty()) {
            connectInternal(device)
            return
        }
        status = "Switching to ${label(device)}…"
        others.forEach {
            try {
                hidDevice?.disconnect(it)
            } catch (_: Exception) {
            }
        }
        mainHandler.postDelayed({ connectInternal(device) }, 800)
        touch()
    }

    private fun markConnected(device: BluetoothDevice) {
        recordRecent(device)
        mainHandler.removeCallbacks(reconnectRunnable)
        reconnectAttempts = 0
        connectedDevices[device.address] = device
        userDisconnected = false
        forceConnect = false
        targetDevice = device
        prefs.edit().putString("last_mac", device.address).apply()
        connected = true
        status = "Connected to ${label(device)}"
        if (!HidService.running) HidService.start(appContext)
        flushPending()
    }

    private fun scheduleReconnect() {
        if (!auto || userDisconnected || reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) return
        val delay = (RECONNECT_BASE_MS shl reconnectAttempts.coerceAtMost(4)).coerceAtMost(RECONNECT_MAX_MS)
        reconnectAttempts++
        mainHandler.removeCallbacks(reconnectRunnable)
        mainHandler.postDelayed(reconnectRunnable, delay)
    }

    private fun label(device: BluetoothDevice?): String =
        device?.name ?: device?.address ?: "TV"

    private fun touch() {
        tick++
        HidService.instance?.updateNotification(
            if (connected) "Connected to ${label(targetDevice)}" else status
        )
    }

    private fun savedDevice(): BluetoothDevice? {
        val mac = prefs.getString("last_mac", null) ?: return null
        return try {
            bluetoothAdapter?.getRemoteDevice(mac)
        } catch (_: Exception) {
            null
        }
    }

    private fun ensureProfileProxy() {
        val adapter = bluetoothAdapter ?: return
        val hid = hidDevice
        if (hid == null) {
            if (!proxyPending) {
                proxyPending = adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HID_DEVICE)
            }
        } else if (!appRegistered) {
            registerHidApp(hid)
        }
    }

    private fun registerHidApp(hid: BluetoothHidDevice) {
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "BTRemote",
            "Bluetooth HID Remote",
            "Android",
            BluetoothHidDevice.SUBCLASS1_COMBO,
            HID_COMBO_DESCRIPTOR
        )
        val qosOut = BluetoothHidDeviceAppQosSettings(
            BluetoothHidDeviceAppQosSettings.SERVICE_GUARANTEED,
            800, 9, 0, 11250, 11250
        )
        val qosIn = BluetoothHidDeviceAppQosSettings(
            BluetoothHidDeviceAppQosSettings.SERVICE_GUARANTEED,
            800, 9, 0, 11250, 11250
        )
        try {
            val accepted = hid.registerApp(sdp, qosIn, qosOut, { cmd -> cmd.run() }, hidCallback)
            if (!accepted && !appRegistered) {
                status = "HID setup failed. Close other remote apps"
            }
        } catch (_: Exception) {
            status = "HID setup failed"
        }
    }

    private fun registerReceiversIfNeeded() {
        if (receiversRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            // System broadcasts are still delivered to NOT_EXPORTED receivers; this stops
            // other apps from spoofing bond/found events.
            appContext.registerReceiver(btReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(btReceiver, filter)
        }
        receiversRegistered = true
    }

    fun unregister() {
        if (!receiversRegistered) return
        try {
            appContext.unregisterReceiver(btReceiver)
        } catch (_: Exception) {
        }
        receiversRegistered = false
    }

    private fun hasConnectPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
    }

    private fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= 31) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN) ==
                    PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
        }
    }

    /** Returns (modifier byte, HID usage) for a character on a US layout, or (0, 0) if unsupported. */
    private fun asciiToHid(ch: Char): Pair<Int, Int> {
        when (ch) {
            in 'a'..'z' -> return 0 to (0x04 + (ch - 'a'))
            in 'A'..'Z' -> return SHIFT to (0x04 + (ch - 'A'))
            in '1'..'9' -> return 0 to (0x1E + (ch - '1'))
            '0' -> return 0 to 0x27
        }
        PLAIN_KEYS[ch]?.let { return 0 to it }
        SHIFTED_KEYS[ch]?.let { return SHIFT to it }
        return 0 to 0
    }

    companion object {
        @Volatile
        private var INSTANCE: HidManager? = null

        private const val SHIFT = 0x02
        private const val MOVE_INTERVAL_MS = 12L
        const val HAT_NONE = 8
        private const val RECONNECT_BASE_MS = 4000L
        private const val RECONNECT_MAX_MS = 60000L
        private const val MAX_RECONNECT_ATTEMPTS = 8
        private const val PENDING_KEY_TTL_MS = 6000L

        private val PLAIN_KEYS = mapOf(
            '\n' to 0x28, '\b' to 0x2A, '\t' to 0x2B, ' ' to 0x2C,
            '-' to 0x2D, '=' to 0x2E, '[' to 0x2F, ']' to 0x30, '\\' to 0x31,
            ';' to 0x33, '\'' to 0x34, '`' to 0x35, ',' to 0x36, '.' to 0x37, '/' to 0x38
        )

        private val SHIFTED_KEYS = mapOf(
            '!' to 0x1E, '@' to 0x1F, '#' to 0x20, '$' to 0x21, '%' to 0x22,
            '^' to 0x23, '&' to 0x24, '*' to 0x25, '(' to 0x26, ')' to 0x27,
            '_' to 0x2D, '+' to 0x2E, '{' to 0x2F, '}' to 0x30, '|' to 0x31,
            ':' to 0x33, '"' to 0x34, '~' to 0x35, '<' to 0x36, '>' to 0x37, '?' to 0x38
        )

        fun get(context: Context): HidManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HidManager(context.applicationContext).also { INSTANCE = it }
            }
        }

        private val HID_COMBO_DESCRIPTOR = byteArrayOf(
            // Keyboard (Report ID 1)
            0x05, 0x01, 0x09, 0x06, 0xA1.toByte(), 0x01, 0x85.toByte(), 0x01,
            0x05, 0x07, 0x19, 0xE0.toByte(), 0x29, 0xE7.toByte(), 0x15, 0x00,
            0x25, 0x01, 0x75, 0x01, 0x95.toByte(), 0x08, 0x81.toByte(), 0x02,
            0x95.toByte(), 0x01, 0x75, 0x08, 0x81.toByte(), 0x01, 0x95.toByte(), 0x06,
            0x75, 0x08, 0x15, 0x00, 0x25, 0x65, 0x05, 0x07,
            0x19, 0x00, 0x29, 0x65, 0x81.toByte(), 0x00, 0xC0.toByte(),

            // Consumer Control (Report ID 2)
            0x05, 0x0C, 0x09, 0x01, 0xA1.toByte(), 0x01, 0x85.toByte(), 0x02,
            0x15, 0x00, 0x26, 0xFF.toByte(), 0x03, 0x19, 0x00, 0x2A,
            0xFF.toByte(), 0x03, 0x75, 0x10, 0x95.toByte(), 0x01, 0x81.toByte(), 0x00,
            0xC0.toByte(),

            // Mouse (Report ID 3)
            0x05, 0x01, 0x09, 0x02, 0xA1.toByte(), 0x01, 0x85.toByte(), 0x03,
            0x09, 0x01, 0xA1.toByte(), 0x00, 0x05, 0x09, 0x19, 0x01,
            0x29, 0x03, 0x15, 0x00, 0x25, 0x01, 0x95.toByte(), 0x03,
            0x75, 0x01, 0x81.toByte(), 0x02, 0x95.toByte(), 0x01, 0x75, 0x05,
            0x81.toByte(), 0x01, 0x05, 0x01, 0x09, 0x30, 0x09, 0x31,
            0x09, 0x38, 0x15, 0x81.toByte(), 0x25, 0x7F, 0x75, 0x08,
            0x95.toByte(), 0x03, 0x81.toByte(), 0x06, 0xC0.toByte(), 0xC0.toByte(),

            // Gamepad (Report ID 4)
            0x05, 0x01, 0x09, 0x05, 0xA1.toByte(), 0x01, 0x85.toByte(), 0x04,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x32,
            0x09, 0x35, 0x15, 0x81.toByte(), 0x25, 0x7F, 0x75, 0x08,
            0x95.toByte(), 0x04, 0x81.toByte(), 0x02, 0x05, 0x09,
            0x19, 0x01, 0x29, 0x10, 0x15, 0x00, 0x25, 0x01,
            0x75, 0x01, 0x95.toByte(), 0x10, 0x81.toByte(), 0x02,
            // D-pad as a hat switch (4 bits, null state) plus 4 padding bits
            0x05, 0x01, 0x09, 0x39, 0x15, 0x00, 0x25, 0x07,
            0x35, 0x00, 0x46, 0x3B, 0x01, 0x65, 0x14, 0x75,
            0x04, 0x95.toByte(), 0x01, 0x81.toByte(), 0x42, 0x65, 0x00,
            0x75, 0x04, 0x95.toByte(), 0x01, 0x81.toByte(), 0x01,
            0xC0.toByte()
        )
    }
}