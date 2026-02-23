package com.example.prototipotfg;

import android.bluetooth.BluetoothSocket;
import android.content.IntentFilter;
import android.util.Log;

import androidx.core.util.Consumer;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.content.Context;
import android.content.Intent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.util.UUID;

// Hilo que gestiona la conexión Bluetooth como cliente
public class BluetoothClientThread extends Thread {

    // Acciones para Intents locales que notifican a otras partes de la app
    public static final String ACTION_MESSAGE_RECEIVED = "com.example.prototipotfg.CLIENT_MESSAGE_RECEIVED";
    public static final String ACTION_DISCONNECTED = "com.example.prototipotfg.CLIENT_DISCONNECTED";
    public static final String ACTION_GAME_STARTED = "com.example.prototipotfg.GAME_STARTED";
    public static final String ACTION_ANSWER_RECEIVED = "com.example.prototipotfg.ANSWER_RECEIVED";
    public static final String ACTION_GAME_ENDED = "com.example.prototipotfg.GAME_ENDED";
    public static final String ACTION_HOST_NAME_RECEIVED = "com.example.prototipotfg.HOST_NAME_RECEIVED";

    // Claves para los datos adicionales que se envían con los Intents
    public static final String EXTRA_MESSAGE = "Mensaje";
    public static final String EXTRA_DISCONNECT_REASON = "Desconectado por";
    public static final String EXTRA_CARTA_TITULO = "cartaTitulo";
    public static final String EXTRA_CARTA_PISTA = "cartaPista";
    public static final String EXTRA_ORIGINAL_QUESTION = "Pregunta Original";
    public static final String EXTRA_ANSWER_TEXT = "Respuesta";
    public static final String EXTRA_HOST_NAME = "hostName";

    private final BluetoothSocket mmSocket;
    private InputStream mmInStream;
    private OutputStream mmOutStream;
    private BufferedReader mmReader;
    private PrintWriter mmWriter;
    private final Context applicationContext;
    private String nombreAnfitrion;
    private String nombreJugadorLocal;

    private volatile boolean activo = true;

    /**
     * Constructor que inicializa el hilo con el socket y los nombres de los jugadores.
     * @param socket El socket Bluetooth conectado.
     * @param context El contexto de la aplicación.
     * @param hostName El nombre del anfitrión.
     * @param playerName El nombre del jugador local.
     */
    public BluetoothClientThread(BluetoothSocket socket, Context context, String hostName, String playerName) {
        mmSocket = socket;
        applicationContext = context.getApplicationContext();
        nombreAnfitrion = hostName;
        nombreJugadorLocal = playerName;

        InputStream tmpIn = null;
        OutputStream tmpOut = null;
        try {
            tmpIn = socket.getInputStream();
            tmpOut = socket.getOutputStream();
        } catch (IOException e) {
            Log.e("BluetoothClientThread", "Error al obtener flujos de entrada/salida", e);
            disconnect("Error de flujos de E/S");
        }
        mmInStream = tmpIn;
        mmOutStream = tmpOut;
        mmReader = new BufferedReader(new InputStreamReader(mmInStream));
        mmWriter = new PrintWriter(mmOutStream, true);
    }

    // Método principal del hilo que lee mensajes del anfitrión y los procesa
    @Override
    public void run() {
        Log.d("BluetoothClientThread", "Hilo de cliente iniciado.");
        String receivedMessage;
        while (activo && mmSocket.isConnected()) {
            try {
                receivedMessage = mmReader.readLine();
                if (receivedMessage != null) {
                    Log.d("BluetoothClientThread", "Mensaje recibido del anfitrión: " + receivedMessage);

                    // Procesa los diferentes tipos de mensajes recibidos del anfitrión
                    if (receivedMessage.startsWith("HOST_GAME_NAME:")) {
                        String realHostName = receivedMessage.substring("HOST_GAME_NAME:".length()).trim();
                        Intent hostNameIntent = new Intent(ACTION_HOST_NAME_RECEIVED);
                        hostNameIntent.putExtra(EXTRA_HOST_NAME, realHostName);
                        LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(hostNameIntent);
                        Log.d("BluetoothClientThread", "Nombre del anfitrión de la partida recibido y enviado a UI: " + realHostName);
                        BluetoothClientManager.setCurrentHostGameName(realHostName);
                    }

                    else if (receivedMessage.startsWith("GAME_STARTED:")) {
                        String[] parts = receivedMessage.substring("GAME_STARTED:".length()).split("\\|", 2);
                        if (parts.length == 2) {
                            String titulo = parts[0];
                            String pista = parts[1];
                            Intent intent = new Intent(ACTION_GAME_STARTED);
                            intent.putExtra(EXTRA_CARTA_TITULO, titulo);
                            intent.putExtra(EXTRA_CARTA_PISTA, pista);
                            LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
                            Log.d("BluetoothClientThread", "Evento GAME_STARTED enviado.");
                        }
                    } else if (receivedMessage.startsWith("RESPUESTA_ANFITRION:")) {
                        String[] parts = receivedMessage.substring("RESPUESTA_ANFITRION:".length()).split("\\|", 2);
                        if (parts.length == 2) {
                            String originalQuestion = parts[0];
                            String answerText = parts[1];
                            Intent intent = new Intent(ACTION_ANSWER_RECEIVED);
                            intent.putExtra(EXTRA_ORIGINAL_QUESTION, originalQuestion);
                            intent.putExtra(EXTRA_ANSWER_TEXT, answerText);
                            LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
                            Log.d("BluetoothClientThread", "Evento ANSWER_RECEIVED enviado.");
                        }
                    } else if (receivedMessage.startsWith("FIN_PARTIDA:")) {
                        String reason = receivedMessage.substring("FIN_PARTIDA:".length());
                        Intent intent = new Intent(ACTION_GAME_ENDED);
                        intent.putExtra(EXTRA_MESSAGE, reason);
                        LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
                        Log.d("BluetoothClientThread", "Evento GAME_ENDED enviado.");
                        disconnect("Partida finalizada por anfitrión");
                    } else {
                        // Otros mensajes no específicos
                        Intent intent = new Intent(ACTION_MESSAGE_RECEIVED);
                        intent.putExtra(EXTRA_MESSAGE, receivedMessage);
                        LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
                    }
                }
            } catch (IOException e) {
                if (activo && mmSocket.isConnected()) {
                    Log.e("BluetoothClientThread", "Error de lectura en hilo de cliente: " + e.getMessage(), e);
                    disconnect("Error de conexión durante lectura");
                } else {
                    Log.d("BluetoothClientThread", "Socket de cliente desconectado (por IOException en lectura): " + e.getMessage());
                }
                break;
            }
        }
        Log.d("BluetoothClientThread", "Hilo de cliente terminado.");
        if (activo) {
            disconnect("Bucle de lectura terminado inesperadamente");
        }
    }

    /**
     * Envía un mensaje de texto al anfitrión a través del socket Bluetooth.
     * @param message El mensaje a enviar.
     */
    public void write(String message) {
        try {
            if (mmWriter != null && mmSocket.isConnected()) {
                mmWriter.println(message);
                Log.d("BluetoothClientThread", "Mensaje enviado: " + message);
            } else {
                Log.w("BluetoothClientThread", "No se pudo enviar el mensaje: Socket no conectado o writer nulo.");
                disconnect("No se pudo enviar mensaje (socket no conectado)");
            }
        } catch (Exception e) {
            Log.e("BluetoothClientThread", "Error al escribir en el socket: " + e.getMessage(), e);
            disconnect("Error de escritura en el socket");
        }
    }

    // Cierra el socket y los flujos de entrada/salida, deteniendo el hilo de forma segura
    public void cancel() {
        Log.d("BluetoothClientThread", "Cancel() llamado para el hilo cliente.");
        activo = false;
        try {
            if (mmReader != null) {
                mmReader.close();
                mmReader = null;
            }
            if (mmInStream != null) {
                mmInStream.close();
                mmInStream = null;
            }
            if (mmWriter != null) {
                mmWriter.close();
                mmWriter = null;
            }
            if (mmOutStream != null) {
                mmOutStream.close();
                mmOutStream = null;
            }
            if (mmSocket != null) {
                mmSocket.close();
                Log.d("BluetoothClientThread", "Socket cerrado por cancel().");
            }
        } catch (IOException e) {
            Log.e("BluetoothClientThread", "Error al cerrar socket/flujos en cancel()", e);
        }
    }

    /**
     * Maneja la desconexión del cliente, enviando un Intent de notificación.
     * @param reason La razón de la desconexión.
     */
    private void disconnect(String reason) {
        if (activo) {
            activo = false;
            Log.d("BluetoothClientThread", "Desconectando cliente. Razón: " + reason);
            Intent intent = new Intent(ACTION_DISCONNECTED);
            intent.putExtra(EXTRA_DISCONNECT_REASON, reason);
            LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(intent);
            cancel();
        }
    }

    /**
     * Verifica si el socket Bluetooth está conectado y el hilo está activo.
     * @return `true` si hay conexión y el hilo está activo, `false` en caso contrario.
     */
    public boolean isConnected() {
        return mmSocket != null && mmSocket.isConnected() && activo;
    }

}