package com.example.prototipotfg;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.util.Log;

import androidx.core.util.Consumer;

// Clase Singleton que gestiona la instancia de BluetoothServerThread
public class BluetoothServerManager {

    private static final String TAG = "BluetoothServerManager";
    private static BluetoothServerManager instance;
    private BluetoothServerThread serverThread;
    private Context applicationContext;

    // Constructor privado para asegurar que getInstance cree la instancia
    private BluetoothServerManager(Context context) {
        this.applicationContext = context.getApplicationContext();
    }

    /**
     * Obtiene la instancia única del gestor, creándola si es necesario.
     * @param context Contexto de la aplicación.
     * @return Instancia del gestor.
     */
    public static synchronized BluetoothServerManager getInstance(Context context) {
        if (instance == null) {
            instance = new BluetoothServerManager(context.getApplicationContext());
        }
        return instance;
    }

    /**
     * Establece el hilo del servidor, cancelando el anterior si estaba activo.
     * @param thread Nuevo hilo del servidor Bluetooth.
     */
    public void setServerThread(BluetoothServerThread thread) {
        if (this.serverThread != null && this.serverThread.isAlive()) {
            Log.d(TAG, "Cancelando hilo servidor anterior antes de establecer uno nuevo.");
            this.serverThread.cancelar();
            try {
                this.serverThread.join();
                Log.d(TAG, "Hilo servidor anterior terminado.");
            } catch (InterruptedException e) {
                Log.e(TAG, "Error al esperar el hilo servidor anterior", e);
                Thread.currentThread().interrupt();
            }
        }
        this.serverThread = thread;
        Log.d(TAG, "BluetoothServerThread establecido.");
    }

    /**
     * Obtiene el hilo del servidor Bluetooth actual.
     * @return Hilo del servidor Bluetooth.
     */
    public BluetoothServerThread getServerThread() {
        return serverThread;
    }


    // Detiene el servidor Bluetooth, cerrando el socket del servidor y todos los sockets de cliente
    public void stopServer() {
        if (serverThread != null) {
            Log.d(TAG, "Iniciando detención del servidor Bluetooth.");
            serverThread.cancelar();
            try {
                serverThread.join();
                Log.d(TAG, "Hilo servidor terminado después de la detención.");
            } catch (InterruptedException e) {
                Log.e(TAG, "Error al esperar que el hilo del servidor termine al detener", e);
                Thread.currentThread().interrupt();
            } finally {
                serverThread = null;
                Log.d(TAG, "Servidor Bluetooth detenido y recursos liberados.");
            }
        } else {
            Log.d(TAG, "No hay servidor Bluetooth para detener.");
        }
    }
}