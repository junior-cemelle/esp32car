package com.example.esp32car

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

class BluetoothManager(private val context: Context) {
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    // UUID estándar para SPP (Serial Port Profile)
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    var isConnected: Boolean = false
        private set

    // Verifica si el Bluetooth está disponible en el dispositivo
    fun isBluetoothAvailable(): Boolean {
        return bluetoothAdapter != null
    }

    // Verifica si el Bluetooth está habilitado
    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    // Verifica permisos de Bluetooth según la versión de Android
    fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    // Obtiene la lista de dispositivos Bluetooth emparejados
    @Suppress("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        if (!hasBluetoothPermissions()) return emptyList()
        return bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
    }

    // Conecta a un dispositivo Bluetooth por su dirección MAC
    suspend fun connectToDevice(deviceAddress: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!hasBluetoothPermissions()) {
                return@withContext Result.failure(SecurityException("Permisos de Bluetooth no otorgados"))
            }

            // Desconectar si ya hay una conexión activa
            disconnect()

            val device = bluetoothAdapter?.getRemoteDevice(deviceAddress)
                ?: return@withContext Result.failure(Exception("Dispositivo no encontrado"))

            @Suppress("MissingPermission")
            bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)

            // Cancelar descubrimiento antes de conectar
            @Suppress("MissingPermission")
            bluetoothAdapter?.cancelDiscovery()

            @Suppress("MissingPermission")
            bluetoothSocket?.connect()

            outputStream = bluetoothSocket?.outputStream
            isConnected = true

            Result.success(Unit)
        } catch (e: IOException) {
            isConnected = false
            Result.failure(e)
        } catch (e: Exception) {
            isConnected = false
            Result.failure(e)
        }
    }

    // Envía un comando al ESP32
    suspend fun sendCommand(command: Char): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!isConnected || outputStream == null) {
                return@withContext Result.failure(IOException("No hay conexión Bluetooth activa"))
            }

            outputStream?.write(command.code)
            outputStream?.flush()

            Result.success(Unit)
        } catch (e: IOException) {
            isConnected = false
            Result.failure(e)
        }
    }

    // Desconecta el Bluetooth
    fun disconnect() {
        try {
            outputStream?.close()
            bluetoothSocket?.close()
        } catch (e: IOException) {
            e.printStackTrace()
        } finally {
            outputStream = null
            bluetoothSocket = null
            isConnected = false
        }
    }
}