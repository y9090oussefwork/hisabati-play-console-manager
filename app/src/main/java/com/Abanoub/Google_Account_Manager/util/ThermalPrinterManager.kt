package com.Abanoub.Google_Account_Manager.util

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

data class DiscoveredPrinter(
    val name: String,
    val address: String,
    val device: BluetoothDevice,
    val isBle: Boolean
)

sealed class PrinterState {
    data object Idle : PrinterState()
    data object Scanning : PrinterState()
    data class Printing(val progressText: String) : PrinterState()
    data object Success : PrinterState()
    data class Error(val message: String) : PrinterState()
}

/**
 * Direct Bluetooth thermal printer support:
 * 1) BLE 0x51 0x78 protocol (used by iPrint / GB01 / GB02 / GB03 / MX05 / MX06 / GT01 mini printers)
 * 2) Classic Bluetooth SPP ESC/POS fallback
 */
class ThermalPrinterManager(private val context: Context) {

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _printers = MutableStateFlow<List<DiscoveredPrinter>>(emptyList())
    val printers: StateFlow<List<DiscoveredPrinter>> = _printers.asStateFlow()

    private val _state = MutableStateFlow<PrinterState>(PrinterState.Idle)
    val state: StateFlow<PrinterState> = _state.asStateFlow()

    private var scanCallback: ScanCallback? = null

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (adapter == null || !adapter.isEnabled) {
            _state.value = PrinterState.Error("يرجى تشغيل البلوتوث أولاً")
            return
        }
        stopScan()
        val found = LinkedHashMap<String, DiscoveredPrinter>()

        // Include paired devices first
        runCatching {
            adapter?.bondedDevices?.forEach { dev ->
                val name = dev.name ?: "طابعة بلوتوث"
                val isBle = dev.type == BluetoothDevice.DEVICE_TYPE_LE ||
                    dev.type == BluetoothDevice.DEVICE_TYPE_DUAL
                found[dev.address] = DiscoveredPrinter(name, dev.address, dev, isBle)
            }
        }
        _printers.value = found.values.toList()
        _state.value = PrinterState.Scanning

        val scanner = adapter.bluetoothLeScanner ?: return
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val dev = result.device ?: return
                val name = dev.name ?: result.scanRecord?.deviceName ?: return
                if (!found.containsKey(dev.address)) {
                    found[dev.address] = DiscoveredPrinter(name, dev.address, dev, isBle = true)
                    _printers.value = found.values.toList()
                }
            }
        }
        scanCallback = cb
        runCatching { scanner.startScan(cb) }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        val cb = scanCallback ?: return
        runCatching { adapter?.bluetoothLeScanner?.stopScan(cb) }
        scanCallback = null
        if (_state.value is PrinterState.Scanning) {
            _state.value = PrinterState.Idle
        }
    }

    fun resetState() {
        _state.value = PrinterState.Idle
    }

    @SuppressLint("MissingPermission")
    suspend fun printBitmap(printer: DiscoveredPrinter, sourceBitmap: Bitmap) {
        stopScan()
        _state.value = PrinterState.Printing("جاري تجهيز الصورة للطابعة...")

        val thermalBitmap = scaleToThermalWidth(sourceBitmap, THERMAL_WIDTH_PX)
        val result = withContext(Dispatchers.IO) {
            if (printer.isBle) {
                printViaBleIPrint(printer.device, thermalBitmap)
            } else {
                printViaClassicSpp(printer.device, thermalBitmap)
            }
        }

        result.onSuccess {
            _state.value = PrinterState.Success
        }.onFailure { err ->
            // If BLE failed and device is dual/bonded, try Classic SPP fallback
            if (printer.isBle) {
                val fallback = withContext(Dispatchers.IO) {
                    printViaClassicSpp(printer.device, thermalBitmap)
                }
                fallback.onSuccess {
                    _state.value = PrinterState.Success
                }.onFailure {
                    _state.value = PrinterState.Error(
                        err.message ?: "تعذر الاتصال بالطابعة، تأكد من تشغيلها وقربها من الهاتف"
                    )
                }
            } else {
                _state.value = PrinterState.Error(
                    err.message ?: "تعذر الطباعة عبر البلوتوث"
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun printViaBleIPrint(
        device: BluetoothDevice,
        bitmap: Bitmap
    ): Result<Unit> = runCatching {
        _state.value = PrinterState.Printing("جاري الاتصال بالطابعة...")
        val serviceReady = CompletableDeferred<Pair<BluetoothGatt, BluetoothGattCharacteristic>?>()
        var writeDeferred: CompletableDeferred<Unit>? = null
        var gattRef: BluetoothGatt? = null
        var negotiatedMtu = 23

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    val requested = gatt.requestMtu(247)
                    if (!requested) {
                        gatt.discoverServices()
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    if (!serviceReady.isCompleted) serviceReady.complete(null)
                    writeDeferred?.complete(Unit)
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && mtu >= 23) {
                    negotiatedMtu = mtu
                }
                gatt.discoverServices()
            }

            override fun onCharacteristicWrite(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                writeDeferred?.complete(Unit)
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    serviceReady.complete(null)
                    return
                }
                val ae30 = gatt.getService(UUID_SERVICE_AE30)
                val ae01 = ae30?.getCharacteristic(UUID_CHAR_AE01)
                val fff0 = gatt.getService(UUID_SERVICE_FFF0)
                val fff2 = fff0?.getCharacteristic(UUID_CHAR_FFF2)

                val writeChar = ae01 ?: fff2 ?: gatt.services.flatMap { it.characteristics }
                    .firstOrNull {
                        (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0 ||
                            (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0
                    }

                if (writeChar != null) {
                    serviceReady.complete(gatt to writeChar)
                } else {
                    serviceReady.complete(null)
                }
            }
        }

        gattRef = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, callback)
        }

        val pair = withTimeoutOrNull(12000L) { serviceReady.await() }
            ?: run {
                gattRef?.close()
                error("انتهت مهلة الاتصال بالطابعة")
            }

        val (gatt, writeChar) = pair
        val maxChunkSize = (negotiatedMtu - 3).coerceAtLeast(20)
        try {
            _state.value = PrinterState.Printing("جاري إرسال الباركود للطباعة...")
            val packets = buildIPrintPackets(bitmap)
            val total = packets.size
            packets.forEachIndexed { index, packet ->
                var offset = 0
                while (offset < packet.size) {
                    val end = minOf(offset + maxChunkSize, packet.size)
                    val chunk = packet.copyOfRange(offset, end)
                    var sent = writeBlePacket(gatt, writeChar, chunk, useAck = false)
                    var retries = 0
                    while (!sent && retries < 6) {
                        delay(12L)
                        sent = writeBlePacket(gatt, writeChar, chunk, useAck = false)
                        retries++
                    }
                    offset = end
                    if (offset < packet.size) delay(8L)
                }
                delay(if (index < 5) 60L else 22L)
                if (index % 10 == 0) {
                    val pct = ((index + 1) * 100) / total
                    _state.value = PrinterState.Printing("جاري الطباعة... $pct%")
                }
            }
            delay(600L)
        } finally {
            gatt.disconnect()
            gatt.close()
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun writeBlePacket(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        data: ByteArray,
        useAck: Boolean
    ): Boolean {
        val writeType = if (useAck) {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, data, writeType) == 0
        } else {
            characteristic.writeType = writeType
            characteristic.value = data
            gatt.writeCharacteristic(characteristic)
        }
    }

    @SuppressLint("MissingPermission")
    private fun printViaClassicSpp(device: BluetoothDevice, bitmap: Bitmap): Result<Unit> = runCatching {
        _state.value = PrinterState.Printing("جاري الاتصال عبر Bluetooth SPP...")
        val socket = device.createRfcommSocketToServiceRecord(UUID_SPP)
        socket.connect()
        socket.use { s ->
            val out = s.outputStream
            out.write(byteArrayOf(0x1B, 0x40)) // ESC @ Init
            out.write(buildEscPosRasterCommand(bitmap))
            out.write(byteArrayOf(0x1B, 0x64, 0x04)) // Feed 4 lines
            out.flush()
        }
    }

    companion object {
        const val THERMAL_WIDTH_PX = 384 // 48 bytes * 8 dots (58mm thermal head)

        private val UUID_SERVICE_AE30 = UUID.fromString("0000ae30-0000-1000-8000-00805f9b34fb")
        private val UUID_CHAR_AE01 = UUID.fromString("0000ae01-0000-1000-8000-00805f9b34fb")
        private val UUID_SERVICE_FFF0 = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb")
        private val UUID_CHAR_FFF2 = UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb")
        private val UUID_SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        fun crc8(data: ByteArray): Byte {
            var crc = 0
            for (b in data) {
                crc = crc xor (b.toInt() and 0xFF)
                for (i in 0 until 8) {
                    crc = if ((crc and 0x80) != 0) {
                        ((crc shl 1) xor 0x07) and 0xFF
                    } else {
                        (crc shl 1) and 0xFF
                    }
                }
            }
            return crc.toByte()
        }

        fun frameIPrintPacket(cmd: Int, payload: ByteArray): ByteArray {
            val lenLo = (payload.size and 0xFF).toByte()
            val lenHi = ((payload.size shr 8) and 0xFF).toByte()
            val crc = crc8(payload)
            return byteArrayOf(0x51, 0x78, cmd.toByte(), 0x00, lenLo, lenHi) +
                payload +
                byteArrayOf(crc, 0xFF.toByte())
        }

        fun scaleToThermalWidth(source: Bitmap, targetWidth: Int): Bitmap {
            val ratio = targetWidth.toFloat() / source.width.toFloat()
            val targetHeight = (source.height * ratio).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, false)
        }

        fun buildIPrintPackets(bitmap: Bitmap): List<ByteArray> {
            val packets = mutableListOf<ByteArray>()
            // 1. Quality (0xA4 = 0x33)
            packets.add(frameIPrintPacket(0xA4, byteArrayOf(0x33)))
            // 2. Thermal energy (0xAF = 2 bytes little-endian: 0x6000 = 24576 for dark crisp print)
            packets.add(frameIPrintPacket(0xAF, byteArrayOf(0x00, 0x60)))
            // 3. Print speed (0xBD = 0x19 for slow dark print)
            packets.add(frameIPrintPacket(0xBD, byteArrayOf(0x19)))
            // 4. Start print lattice (0xA6)
            packets.add(
                frameIPrintPacket(
                    0xA6,
                    byteArrayOf(
                        0xAA.toByte(), 0x55, 0x17, 0x38, 0x44, 0x5F, 0x5F, 0x5F, 0x44, 0x38, 0x2C
                    )
                )
            )
            // 5. Drawing mode = image/bitmap (0xBE = 0x00)
            packets.add(frameIPrintPacket(0xBE, byteArrayOf(0x00)))
            // 5b. Feed ~2cm blank margin before printing for clean cutting (160 dots @ 8 dots/mm)
            packets.add(frameIPrintPacket(0xA1, byteArrayOf(0xA0.toByte(), 0x00)))

            // 6. Bitmap rows (48 bytes per row, LSB-first per byte)
            val widthBytes = THERMAL_WIDTH_PX / 8
            for (y in 0 until bitmap.height) {
                val rowBytes = ByteArray(widthBytes)
                for (byteIdx in 0 until widthBytes) {
                    var b = 0
                    for (bit in 0 until 8) {
                        val x = byteIdx * 8 + bit
                        val pixel = bitmap.getPixel(x, y)
                        val luminance = (Color.red(pixel) * 299 +
                            Color.green(pixel) * 587 +
                            Color.blue(pixel) * 114) / 1000
                        val isBlack = Color.alpha(pixel) > 128 && luminance < 150
                        if (isBlack) {
                            b = b or (1 shl bit)
                        }
                    }
                    rowBytes[byteIdx] = b.toByte()
                }
                packets.add(frameIPrintPacket(0xA2, rowBytes))
            }

            // 7. Feed ~2cm+ blank margin after printing for clean cutting & finish lattice (0xA6)
            packets.add(frameIPrintPacket(0xA1, byteArrayOf(0xC0.toByte(), 0x00)))
            packets.add(
                frameIPrintPacket(
                    0xA6,
                    byteArrayOf(
                        0xAA.toByte(), 0x55, 0x17, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x17
                    )
                )
            )
            return packets
        }

        private fun buildEscPosRasterCommand(bitmap: Bitmap): ByteArray {
            val widthBytes = bitmap.width / 8
            val height = bitmap.height
            val header = byteArrayOf(
                0x1D, 0x76, 0x30, 0x00,
                (widthBytes and 0xFF).toByte(),
                ((widthBytes shr 8) and 0xFF).toByte(),
                (height and 0xFF).toByte(),
                ((height shr 8) and 0xFF).toByte()
            )
            val data = ByteArray(widthBytes * height)
            for (y in 0 until height) {
                for (byteIdx in 0 until widthBytes) {
                    var b = 0
                    for (bit in 0 until 8) {
                        val x = byteIdx * 8 + bit
                        val pixel = bitmap.getPixel(x, y)
                        val luminance = (Color.red(pixel) * 299 +
                            Color.green(pixel) * 587 +
                            Color.blue(pixel) * 114) / 1000
                        val isBlack = Color.alpha(pixel) > 128 && luminance < 150
                        if (isBlack) {
                            b = b or (1 shl (7 - bit))
                        }
                    }
                    data[y * widthBytes + byteIdx] = b.toByte()
                }
            }
            return header + data
        }
    }
}
