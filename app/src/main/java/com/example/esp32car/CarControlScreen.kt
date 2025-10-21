package com.example.esp32car

import android.bluetooth.BluetoothDevice
import android.util.Log
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarControlScreen(
    bluetoothManager: BluetoothManager,
    onEnableBluetooth: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isConnected by remember { mutableStateOf(false) }
    var selectedDevice by remember { mutableStateOf<BluetoothDevice?>(null) }
    var pairedDevices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var showDeviceDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Desconectado") }
    var isLoading by remember { mutableStateOf(false) }

    // Actualizar estado de conexión
    LaunchedEffect(Unit) {
        isConnected = bluetoothManager.isConnected
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CONTROL REMOTO - ESP32") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta de estado de conexión
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isConnected)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Default.Bluetooth else Icons.Default.BluetoothDisabled,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (selectedDevice != null) {
                        @Suppress("MissingPermission")
                        Text(
                            text = selectedDevice!!.name ?: "Dispositivo sin nombre",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Botones de conexión
            if (!isConnected) {
                Button(
                    onClick = {
                        if (!bluetoothManager.isBluetoothAvailable()) {
                            statusMessage = "Bluetooth no disponible"
                            return@Button
                        }

                        if (!bluetoothManager.isBluetoothEnabled()) {
                            onEnableBluetooth()
                            return@Button
                        }

                        if (!bluetoothManager.hasBluetoothPermissions()) {
                            onRequestPermissions()
                            return@Button
                        }

                        pairedDevices = bluetoothManager.getPairedDevices()
                        if (pairedDevices.isEmpty()) {
                            statusMessage = "No hay dispositivos emparejados"
                        } else {
                            showDeviceDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                ) {
                    Icon(Icons.Default.BluetoothSearching, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Seleccionar Dispositivo")
                }
            } else {
                Button(
                    onClick = {
                        // Enviar stop antes de desconectar
                        scope.launch {
                            bluetoothManager.sendCommand('s')
                        }
                        bluetoothManager.disconnect()
                        isConnected = false
                        statusMessage = "Desconectado"
                        selectedDevice = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.BluetoothDisabled, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Desconectar")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Controles del carrito
            if (isConnected) {
                Text(
                    text = "Controles",
                    style = MaterialTheme.typography.headlineSmall
                )

                // Botón Avanzar
                PressableControlButton(
                    text = "Avanzar",
                    icon = Icons.Default.ArrowUpward,
                    enabled = isConnected && !isLoading,
                    command = 'a',
                    statusMessage = "→ Avanzar",
                    bluetoothManager = bluetoothManager,
                    onStatusChange = { statusMessage = it },
                    onConnectionLost = { isConnected = false }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Botón Izquierda
                    PressableControlButton(
                        text = "Izquierda",
                        icon = Icons.Default.ArrowBack,
                        enabled = isConnected && !isLoading,
                        command = 'i',
                        statusMessage = "← Izquierda",
                        bluetoothManager = bluetoothManager,
                        onStatusChange = { statusMessage = it },
                        onConnectionLost = { isConnected = false },
                        modifier = Modifier.weight(1f)
                    )

                    // Botón Derecha
                    PressableControlButton(
                        text = "Derecha",
                        icon = Icons.Default.ArrowForward,
                        enabled = isConnected && !isLoading,
                        command = 'd',
                        statusMessage = "→ Derecha",
                        bluetoothManager = bluetoothManager,
                        onStatusChange = { statusMessage = it },
                        onConnectionLost = { isConnected = false },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Botón Retroceder
                PressableControlButton(
                    text = "Retroceder",
                    icon = Icons.Default.ArrowDownward,
                    enabled = isConnected && !isLoading,
                    command = 'r',
                    statusMessage = "↓ Retroceder",
                    bluetoothManager = bluetoothManager,
                    onStatusChange = { statusMessage = it },
                    onConnectionLost = { isConnected = false }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Botón de STOP manual
                Button(
                    onClick = {
                        scope.launch {
                            bluetoothManager.sendCommand('s').fold(
                                onSuccess = { statusMessage = "DETENIDO" },
                                onFailure = {
                                    statusMessage = "Error al enviar comando"
                                    isConnected = false
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("DETENER")
                }
            }
            /*/ Botón de prueba simple (agregarlo temporalmente)
            Button(
                onClick = {
                    scope.launch {
                        Log.d("TEST", "Prueba: Enviando 'a'")
                        bluetoothManager.sendCommand('a').fold(
                            onSuccess = { Log.d("TEST", "Éxito") },
                            onFailure = { Log.e("TEST", "Falló: ${it.message}") }
                        )
                        kotlinx.coroutines.delay(500)
                        Log.d("TEST", "Prueba: Enviando 's'")
                        bluetoothManager.sendCommand('s').fold(
                            onSuccess = { Log.d("TEST", "Éxito") },
                            onFailure = { Log.e("TEST", "Falló: ${it.message}") }
                        )
                    }
                }
            ) {
                Text("PRUEBA: Enviar 'a' y 's'")
            }*/
        }
    }

    // Diálogo para seleccionar dispositivo
    if (showDeviceDialog) {
        AlertDialog(
            onDismissRequest = { showDeviceDialog = false },
            title = { Text("Seleccionar Dispositivo") },
            text = {
                Column {
                    @Suppress("MissingPermission")
                    pairedDevices.forEach { device ->
                        TextButton(
                            onClick = {
                                selectedDevice = device
                                showDeviceDialog = false
                                isLoading = true
                                statusMessage = "Conectando..."

                                scope.launch {
                                    bluetoothManager.connectToDevice(device.address).fold(
                                        onSuccess = {
                                            isConnected = true
                                            statusMessage = "Conectado"
                                        },
                                        onFailure = { error ->
                                            isConnected = false
                                            statusMessage = "Error: ${error.message}"
                                        }
                                    )
                                    isLoading = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = device.name ?: "Dispositivo sin nombre\n${device.address}",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        HorizontalDivider()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDeviceDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }



}

@Composable
fun PressableControlButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    command: Char,
    statusMessage: String,
    bluetoothManager: BluetoothManager,
    onStatusChange: (String) -> Unit,
    onConnectionLost: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }

    // CAMBIO PRINCIPAL: Usar Surface/Card en lugar de Button
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .pointerInput(enabled, command) {
                if (enabled) {
                    detectTapGestures(
                        onPress = {
                            Log.d("BTControl", "Botón $command presionado")
                            isPressed = true

                            // Enviar comando de movimiento
                            scope.launch {
                                Log.d("BTControl", "Enviando comando: $command")
                                bluetoothManager.sendCommand(command).fold(
                                    onSuccess = {
                                        Log.d("BTControl", "Comando $command enviado")
                                        onStatusChange(statusMessage)
                                    },
                                    onFailure = { error ->
                                        Log.e("BTControl", "Error enviando $command: ${error.message}")
                                        onStatusChange("Error al enviar comando")
                                        onConnectionLost()
                                    }
                                )
                            }

                            // Esperar a que se suelte
                            val released = tryAwaitRelease()
                            Log.d("BTControl", "Botón $command soltado: $released")

                            // Enviar comando de stop
                            scope.launch {
                                Log.d("BTControl", "Enviando STOP")
                                bluetoothManager.sendCommand('s').fold(
                                    onSuccess = {
                                        Log.d("BTControl", "STOP enviado")
                                        onStatusChange("⏹ Detenido")
                                    },
                                    onFailure = { error ->
                                        Log.e("BTControl", "Error enviando STOP: ${error.message}")
                                        onStatusChange("Error al enviar comando")
                                        onConnectionLost()
                                    }
                                )
                            }

                            isPressed = false
                        }
                    )
                }
            },
        shape = MaterialTheme.shapes.medium,
        color = if (!enabled) {
            MaterialTheme.colorScheme.surfaceVariant
        } else if (isPressed) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.primary
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        tonalElevation = if (isPressed) 8.dp else 2.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}