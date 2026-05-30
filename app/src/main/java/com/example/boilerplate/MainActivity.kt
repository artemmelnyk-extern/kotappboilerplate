package com.example.boilerplate

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.boilerplate.databinding.ActivityMainBinding
import java.util.UUID

// ── Replace these UUIDs with your peripheral's actual service/characteristic UUIDs ──
private val SERVICE_UUID = UUID.fromString("4FAFC201-1FB5-459E-8FCC-C5C9C331914B")
private val CHAR_UUID    = UUID.fromString("BEB5483E-36E1-4688-B7F5-EA07361B26A8")
private val CCCD_UUID    = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

// All BLE calls are guarded by runtime permission checks before invocation.
@SuppressLint("MissingPermission")
class MainActivity : AppCompatActivity() {

    // ── State ─────────────────────────────────────────────────────────────────
    private var bluetoothGatt: BluetoothGatt? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var binding: ActivityMainBinding

    // ── Bluetooth system services ─────────────────────────────────────────────
    private val bluetoothAdapter by lazy {
        (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).adapter
    }
    private val bleScanner get() = bluetoothAdapter?.bluetoothLeScanner

    // ── Permission launcher ───────────────────────────────────────────────────
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            startScan()
        } else {
            Toast.makeText(this, "BLE permissions required", Toast.LENGTH_LONG).show()
            updateStatus("PERMISSION DENIED")
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnAction.setOnClickListener { onActionClick() }

        requestBlePermissionsAndScan()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopScan()
        bluetoothGatt?.close()
        bluetoothGatt = null
    }

    // ── Permission helpers ────────────────────────────────────────────────────
    private fun requestBlePermissionsAndScan() {
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
        val missing = needed.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) startScan() else permissionLauncher.launch(missing.toTypedArray())
    }

    // ── BLE Scan ──────────────────────────────────────────────────────────────
    private fun startScan() {
        updateStatus("SCANNING…")
        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        bleScanner?.startScan(listOf(filter), settings, scanCallback)
    }

    private fun stopScan() {
        bleScanner?.stopScan(scanCallback)
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            stopScan()
            connectToDevice(result.device)
        }

        override fun onScanFailed(errorCode: Int) {
            updateStatus("SCAN FAILED ($errorCode)")
        }
    }

    // ── BLE Connect ───────────────────────────────────────────────────────────
    private fun connectToDevice(device: BluetoothDevice) {
        updateStatus("CONNECTING…")
        bluetoothGatt = device.connectGatt(this, false, gattCallback)
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    updateStatus("CONNECTED — discovering services…")
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    updateStatus("DISCONNECTED")
                    bluetoothGatt?.close()
                    bluetoothGatt = null
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                updateStatus("SERVICE DISCOVERY FAILED")
                return
            }
            val characteristic = gatt.getService(SERVICE_UUID)?.getCharacteristic(CHAR_UUID)
            if (characteristic == null) {
                updateStatus("CHARACTERISTIC NOT FOUND")
                return
            }
            // Enable notifications
            gatt.setCharacteristicNotification(characteristic, true)
            val descriptor = characteristic.getDescriptor(CCCD_UUID)
            descriptor?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeDescriptor(it, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                } else {
                    @Suppress("DEPRECATION")
                    it.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(it)
                }
            }
            updateStatus("READY")
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            // TODO: parse incoming BLE notification payload
            onNewData(value)
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                onNewData(characteristic.value)
            }
        }
    }

    // ── Data handler (override to process peripheral data) ───────────────────
    private fun onNewData(bytes: ByteArray) {
        // TODO: interpret bytes from your peripheral
        runOnUiThread {
            binding.tvValue.text = bytes.joinToString(" ") { "%02X".format(it) }
        }
    }

    // ── UI helpers ────────────────────────────────────────────────────────────
    private fun onActionClick() {
        // TODO: implement button action (e.g., send BLE write command)
        Toast.makeText(this, "Action button pressed", Toast.LENGTH_SHORT).show()
    }

    private fun updateStatus(message: String) {
        mainHandler.post { binding.tvStatus.text = message }
    }
}
