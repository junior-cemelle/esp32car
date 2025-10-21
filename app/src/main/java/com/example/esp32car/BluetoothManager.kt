package com.example.esp32car

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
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

    companion object {
        private const val TAG = "BTManager"
    }

    fun isBluetoothAvailable(): Boolean {
        return bluetoothAdapter != null
    }

    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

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

    @Suppress("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        if (!hasBluetoothPermissions()) return emptyList()
        return bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
    }

    suspend fun connectToDevice(deviceAddress: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Intentando conectar a: $deviceAddress")

            if (!hasBluetoothPermissions()) {
                Log.e(TAG, "Sin permisos de Bluetooth")
                return@withContext Result.failure(SecurityException("Permisos de Bluetooth no otorgados"))
            }

            disconnect()

            val device = bluetoothAdapter?.getRemoteDevice(deviceAddress)
                ?: return@withContext Result.failure(Exception("Dispositivo no encontrado"))

            @Suppress("MissingPermission")
            bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)

            @Suppress("MissingPermission")
            bluetoothAdapter?.cancelDiscovery()

            Log.d(TAG, "🔌 Conectando socket...")
            @Suppress("MissingPermission")
            bluetoothSocket?.connect()

            outputStream = bluetoothSocket?.outputStream
            isConnected = true

            Log.d(TAG, "CONECTADO - OutputStream: ${outputStream != null}")

            // CAMBIO: Pequeño delay para asegurar estabilidad
            kotlinx.coroutines.delay(100)

            Result.success(Unit)
        } catch (e: IOException) {
            Log.e(TAG, "Error de conexión: ${e.message}")
            isConnected = false
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Error general: ${e.message}")
            isConnected = false
            Result.failure(e)
        }
    }

    suspend fun sendCommand(command: Char): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Intentando enviar: '$command'")

            if (!isConnected) {
                Log.e(TAG, "No conectado")
                return@withContext Result.failure(IOException("No hay conexión Bluetooth activa"))
            }

            val stream = outputStream
            if (stream == null) {
                Log.e(TAG, "OutputStream es NULL")
                isConnected = false
                return@withContext Result.failure(IOException("OutputStream es null"))
            }

            // CORRECCIÓN PRINCIPAL: Convertir Char a Byte correctamente
            val byteToSend = command.code.toByte()
            Log.d(TAG, "📤 Enviando: '$command' -> byte: $byteToSend (int: ${command.code})")

            // Enviar el byte
            stream.write(byteToSend.toInt())
            stream.flush()

            Log.d(TAG, "Comando enviado exitosamente")
            Result.success(Unit)

        } catch (e: IOException) {
            Log.e(TAG, "IOException: ${e.message}")
            e.printStackTrace()
            isConnected = false
            disconnect()
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Exception: ${e.message}")
            e.printStackTrace()
            isConnected = false
            Result.failure(e)
        }
    }

    fun disconnect() {
        try {
            Log.d(TAG, "🔌 Desconectando...")
            outputStream?.close()
            bluetoothSocket?.close()
            Log.d(TAG, "Desconectado")
        } catch (e: IOException) {
            Log.e(TAG, "Error al desconectar: ${e.message}")
            e.printStackTrace()
        } finally {
            outputStream = null
            bluetoothSocket = null
            isConnected = false
        }
    }
}