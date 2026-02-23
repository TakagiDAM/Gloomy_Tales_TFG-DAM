package com.example.prototipotfg;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

// Importaciones necesarias para Handler y Looper
import android.os.Handler;
import android.os.Looper;

import androidx.core.app.ActivityCompat;
import androidx.core.util.Consumer;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.content.Intent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Hilo del servidor Bluetooth,escucha y gestiona las conexiones de múltiples clientes
public class BluetoothServerThread extends Thread {

    private static final String TAG = "BluetoothServerThread";
    private static final UUID APP_UUID = UUID.fromString("a60f35f0-b93a-11de-8a39-08002009c666");

    private BluetoothServerSocket serverSocket;
    private final BluetoothAdapter bluetoothAdapter;
    private volatile boolean activo = true;
    private final Context applicationContext;

    private final String hostGameName;

    // Uso de Map para mantener los hilos de los clientes conectados y sus nombres
    private final Map<String, ConnectedClientThread> connectedClients = new ConcurrentHashMap<>();
    private final Map<String, String> playerNames = new ConcurrentHashMap<>();

    // Callback para notificar a la UI sobre cambios en la lista de jugadores
    private final Consumer<List<String>> onPlayersChanged;
    private final Handler uiHandler;

    // Acciones de Broadcast para el servidor
    public static final String ACTION_PLAYER_CONNECTED = "com.example.prototipotfg.SERVER_PLAYER_CONNECTED";
    public static final String ACTION_PLAYER_DISCONNECTED = "com.example.prototipotfg.SERVER_PLAYER_DISCONNECTED";
    public static final String ACTION_MESSAGE_RECEIVED = "com.example.prototipotfg.SERVER_MESSAGE_RECEIVED";
    public static final String ACTION_SOLUTION_PROPOSED = "com.example.prototipotfg.SERVER_SOLUTION_PROPOSED";

    // Extras para los Intents
    public static final String EXTRA_PLAYER_NAME = "playerName";
    public static final String EXTRA_MESSAGE = "message";
    public static final String EXTRA_SENDER_ADDRESS = "senderAddress";
    public static final String EXTRA_SENDER_NAME = "senderName";

    /**
     * Constructor que inicializa el servidor Bluetooth y crea el ServerSocket.
     * @param context Contexto de la aplicación.
     * @param adapter Adaptador Bluetooth.
     * @param handler Handler para la UI.
     * @param onPlayersChangedCallback Callback de cambio de jugadores.
     * @param hostGameName Nombre de la partida anfitriona.
     */
    public BluetoothServerThread(Context context, BluetoothAdapter adapter, Handler handler, Consumer<List<String>> onPlayersChangedCallback, String hostGameName) {
        this.applicationContext = context.getApplicationContext();
        this.bluetoothAdapter = adapter;
        this.onPlayersChanged = onPlayersChangedCallback;
        this.uiHandler = handler;
        this.hostGameName = hostGameName;

        BluetoothServerSocket tmp = null;
        try {
            if (ActivityCompat.checkSelfPermission(applicationContext, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                Log.e(TAG, "Permiso BLUETOOTH_CONNECT no concedido. No se puede crear el ServerSocket.");
                return;
            }
            tmp = bluetoothAdapter.listenUsingRfcommWithServiceRecord("PrototipoTFG", APP_UUID);
            Log.d(TAG, "BluetoothServerThread: ServerSocket creado.");
        } catch (IOException e) {
            Log.e(TAG, "BluetoothServerThread: Falló la creación del ServerSocket", e);
        }
        serverSocket = tmp;
    }

    // Acepta conexiones de clientes entrantes en un bucle
    @Override
    public void run() {
        BluetoothSocket socket;
        Log.d(TAG, "BluetoothServerThread: Hilo del servidor iniciado. Esperando conexiones...");

        while (activo) {
            try {
                if (serverSocket == null) {
                    Log.e(TAG, "ServerSocket es nulo, no se puede aceptar conexiones.");
                    activo = false;
                    break;
                }
                socket = serverSocket.accept();
                Log.d(TAG, "BluetoothServerThread: Conexión aceptada.");
            } catch (IOException e) {
                if (activo) {
                    Log.e(TAG, "BluetoothServerThread: Falló la aceptación del socket", e);
                } else {
                    Log.d(TAG, "BluetoothServerThread: ServerSocket cerrado, terminando bucle de aceptación.");
                }
                break;
            }

            if (socket != null) {

                ConnectedClientThread clientThread = new ConnectedClientThread(socket, applicationContext, hostGameName);
                connectedClients.put(socket.getRemoteDevice().getAddress(), clientThread);
                clientThread.start();

            }
        }
        Log.d(TAG, "BluetoothServerThread: Bucle de aceptación terminado.");
        cancelar();
    }

    /**
     * Envía un mensaje a un cliente específico.
     * @param clientAddress La dirección MAC del cliente.
     * @param message El mensaje a enviar.
     */
    public void writeToClient(String clientAddress, String message) {
        ConnectedClientThread client = connectedClients.get(clientAddress);
        if (client != null) {
            client.write(message);
        } else {
            Log.w(TAG, "Cliente con dirección " + clientAddress + " no encontrado para enviar mensaje.");
        }
    }

    /**
     * Envía un mensaje a todos los clientes conectados.
     * @param message El mensaje a transmitir.
     */
    public void broadcastMessage(String message) {
        Log.d(TAG, "Broadcasting message: " + message + " to " + connectedClients.size() + " clients.");
        for (ConnectedClientThread client : connectedClients.values()) {
            client.write(message);
        }
    }


    // Cierra el ServerSocket y todos los sockets de cliente conectados.
    public void cancelar() {
        activo = false;
        Log.d(TAG, "BluetoothServerThread: Cancelar llamado.");

        for (ConnectedClientThread client : connectedClients.values()) {
            client.cancel();
        }
        connectedClients.clear();
        playerNames.clear();
        updatePlayersUI();

        try {
            if (serverSocket != null) {
                serverSocket.close();
                Log.d(TAG, "BluetoothServerThread: ServerSocket cerrado.");
            }
        } catch (IOException e) {
            Log.e(TAG, "BluetoothServerThread: Falló el cierre del ServerSocket", e);
        }
    }

    // Clase interna para manejar la comunicación individual con cada cliente conectado
    private class ConnectedClientThread extends Thread {
        private final BluetoothSocket mmSocket;
        private final InputStream mmInStream;
        private final OutputStream mmOutStream;
        private final BufferedReader mmReader;
        private final PrintWriter mmWriter;
        private String clientAddress;
        private String clientName;
        private final String hostGameNameForClient;

        /**
         * Constructor: Inicializa la comunicación con un cliente específico.
         * @param socket Socket del cliente.
         * @param context Contexto de la aplicación.
         * @param hostGameName Nombre de la partida anfitriona.
         */
        public ConnectedClientThread(BluetoothSocket socket, Context context, String hostGameName) {
            mmSocket = socket;
            clientAddress = socket.getRemoteDevice().getAddress();
            hostGameNameForClient = hostGameName;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;

            try {
                tmpIn = socket.getInputStream();
                tmpOut = socket.getOutputStream();
            } catch (IOException e) {
                Log.e(TAG, "Error al obtener flujos de entrada/salida", e);
            }

            mmInStream = tmpIn;
            mmOutStream = tmpOut;
            mmReader = new BufferedReader(new InputStreamReader(mmInStream));
            mmWriter = new PrintWriter(mmOutStream, true);
        }

        // Para leer mensajes y procesarlos
        @Override
        public void run() {
            Log.d(TAG, "Hilo de cliente conectado iniciado para " + clientAddress);
            String receivedMessage;
            if (mmWriter != null && hostGameNameForClient != null) {
                write("HOST_GAME_NAME:" + hostGameNameForClient);
                Log.d(TAG, "Enviado HOST_GAME_NAME al cliente " + clientAddress + " desde ConnectedClientThread.");
            } else {
                Log.e(TAG, "No se pudo enviar HOST_GAME_NAME al cliente " + clientAddress + ": mmWriter o hostGameNameForClient es nulo.");
            }
            while (activo && mmSocket.isConnected()) {
                try {
                    receivedMessage = mmReader.readLine();
                    if (receivedMessage != null) {
                        Log.d(TAG, "Mensaje recibido de " + clientAddress + ": " + receivedMessage);
                        if (receivedMessage.startsWith("NOMBRE:")) {
                            clientName = receivedMessage.substring("NOMBRE:".length());
                            playerNames.put(clientAddress, clientName);
                            updatePlayersUI();
                            Intent intent = new Intent(ACTION_PLAYER_CONNECTED);
                            intent.putExtra(EXTRA_PLAYER_NAME, clientName);
                            LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
                        } else if (receivedMessage.startsWith("PREGUNTA:")) {
                            Intent intent = new Intent(ACTION_MESSAGE_RECEIVED);
                            intent.putExtra(EXTRA_MESSAGE, receivedMessage);
                            intent.putExtra(EXTRA_SENDER_ADDRESS, clientAddress);
                            intent.putExtra(EXTRA_SENDER_NAME, playerNames.get(clientAddress));
                            LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
                        } else if (receivedMessage.startsWith("RESOLVER:")) {
                            Intent intent = new Intent(ACTION_SOLUTION_PROPOSED);
                            intent.putExtra(EXTRA_MESSAGE, receivedMessage);
                            intent.putExtra(EXTRA_SENDER_ADDRESS, clientAddress);
                            intent.putExtra(EXTRA_SENDER_NAME, playerNames.get(clientAddress));
                            LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
                        }
                    }
                } catch (IOException e) {
                    if (mmSocket.isConnected()) {
                        Log.e(TAG, "Error de lectura en hilo de cliente conectado: " + e.getMessage(), e);
                    } else {
                        Log.d(TAG, "Socket de cliente desconectado (por IOException en lectura): " + e.getMessage());
                    }
                    // Quitar el cliente de la lista y notificar
                    removeClient(clientAddress, clientName);
                    break;
                }
            }
            Log.d(TAG, "Hilo de cliente conectado terminado para " + clientAddress);
            removeClient(clientAddress, clientName);
        }

        /**
         * Envía un mensaje al cliente actual.
         * @param message Mensaje a enviar.
         */
        public void write(String message) {
            try {
                mmWriter.println(message);
                Log.d(TAG, "Mensaje enviado a " + clientAddress + ": " + message);
            } catch (Exception e) {
                Log.e(TAG, "Error al escribir en el cliente " + clientAddress + ": " + e.getMessage(), e);
                // Si falla la escritura, asumir desconexión
                removeClient(clientAddress, clientName);
            }
        }

        // Cierra el socket de este cliente y lo elimina de la lista del servidor.
        public void cancel() {
            try {
                if (mmSocket != null) {
                    mmSocket.close();
                    Log.d(TAG, "Socket de cliente cerrado en cancel() para " + clientAddress);
                }
            } catch (IOException e) {
                Log.e(TAG, "Error al cerrar socket de cliente en cancel()", e);
            } finally {
                removeClient(clientAddress, clientName);
            }
        }
    }

    /**
     * Elimina un cliente de la lista de conectados y notifica su desconexión.
     * @param address Dirección MAC del cliente.
     * @param name Nombre del cliente.
     */
    private void removeClient(String address, String name) {
        if (connectedClients.containsKey(address)) {
            connectedClients.remove(address);
            playerNames.remove(address);
            updatePlayersUI(); // Actualizar la UI
            Intent intent = new Intent(ACTION_PLAYER_DISCONNECTED);
            intent.putExtra(EXTRA_PLAYER_NAME, name != null ? name : "Desconocido");
            LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
            Log.d(TAG, "Cliente " + (name != null ? name : address) + " desconectado y eliminado.");
        }
    }

    // Actualiza la interfaz de usuario con la lista actual de jugadores conectados
    private void updatePlayersUI() {
        List<String> currentPlayers = getConnectedPlayers();
        uiHandler.post(() -> onPlayersChanged.accept(currentPlayers));
    }

    /**
     * Obtiene una lista de los nombres de los jugadores actualmente conectados.
     * @return Lista de nombres de jugadores.
     */
    public List<String> getConnectedPlayers() {
        return new ArrayList<>(playerNames.values());
    }

    /**
     * Envía un mensaje de inicio de juego con el título y la pista de una carta a todos los clientes.
     * @param tituloCarta Título de la carta.
     * @param pistaCarta Pista de la carta.
     */
    public void sendGameStartToAllClients(String tituloCarta, String pistaCarta) {
        String message = "GAME_STARTED:" + tituloCarta + "|" + pistaCarta;
        broadcastMessage(message);
        Log.d(TAG, "Mensaje de inicio de juego enviado a todos los clientes: " + message);
    }

    /** Envía una respuesta del anfitrión a una pregunta original de un cliente específico.
     * @param clientAddress Dirección MAC del cliente.
     * @param originalQuestion Pregunta original del cliente.
     * @param answer Respuesta del anfitrión.
     */
    public void sendHostAnswerToClient(String clientAddress, String originalQuestion, String answer) {
        String message = "RESPUESTA_ANFITRION:" + originalQuestion + "|" + answer;
        writeToClient(clientAddress, message);
        Log.d(TAG, "Respuesta del anfitrión enviada a " + playerNames.get(clientAddress) + " (" + clientAddress + "): " + message);
    }

}