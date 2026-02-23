package com.example.prototipotfg;

import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.util.Log;

import androidx.core.util.Consumer;

// Clase Singleton para manejar la instancia de BluetoothClientThread
public class BluetoothClientManager {

    private static final String TAG = "BluetoothClientManager";
    private static BluetoothClientManager instance;
    private BluetoothClientThread clientThread;
    private Context applicationContext;
    private static String currentHostGameName = null;

    /**
     * El constructor es privado para asegurar que solo `getInstance` pueda crear este gestor.
     * @param context El contexto de la aplicación.
     */
    private BluetoothClientManager(Context context) {
        this.applicationContext = context.getApplicationContext();
    }

    /**
     * Obtiene la única instancia de este gestor. Si no existe, la crea.
     * Así, todas las partes de la app usan el mismo gestor de Bluetooth.
     * @param context El contexto de la aplicación.
     * @return La instancia del gestor de clientes Bluetooth.
     */
    public static synchronized BluetoothClientManager getInstance(Context context) {
        if (instance == null) {
            instance = new BluetoothClientManager(context.getApplicationContext());
        }
        return instance;
    }

    /**
     * Establece o actualiza el hilo de conexión Bluetooth.
     * Si ya hay una conexión activa, la cierra primero para empezar una nueva de forma limpia.
     * @param thread El nuevo hilo de cliente Bluetooth.
     */
    public void setClientThread(BluetoothClientThread thread) {
        if (this.clientThread != null && this.clientThread.isAlive()) {
            Log.d(TAG, "Cancelando hilo cliente anterior antes de establecer uno nuevo.");
            this.clientThread.cancel();
            try {
                this.clientThread.join();
                Log.d(TAG, "Hilo cliente anterior terminado.");
            } catch (InterruptedException e) {
                Log.e(TAG, "Error al esperar el hilo cliente anterior", e);

                Thread.currentThread().interrupt();
            }
        }
        this.clientThread = thread;
        Log.d(TAG, "BluetoothClientThread establecido.");
    }

    /**
     * Guarda el nombre del juego al que nos hemos conectado.
     * @param name El nombre del juego del anfitrión.
     */
    public static void setCurrentHostGameName(String name) {
        currentHostGameName = name;
        Log.d("BluetoothClientManager", "Nombre del anfitrión global establecido a: " + name);
    }

    /**
     * Obtiene el nombre del juego al que estamos conectados.
     * @return El nombre del juego del anfitrión.
     */
    public static String getCurrentHostGameName() {
        return currentHostGameName;
    }

    // Limpia el nombre del anfitrión
    public static void clearCurrentHostGameName() {
        currentHostGameName = null;
        Log.d("BluetoothClientManager", "Nombre del anfitrión global limpiado.");
    }

    /**
     * Obtiene el hilo de conexión Bluetooth que está activo en este momento.
     * @return El hilo de cliente Bluetooth actual.
     */
    public BluetoothClientThread getClientThread() {
        return clientThread;
    }

    // Desconecta el cliente Bluetooth activo
    public void disconnectClient() {
        if (clientThread != null) {
            Log.d(TAG, "Iniciando desconexión de cliente Bluetooth.");
            clientThread.cancel();
            try {
                clientThread.join();
                Log.d(TAG, "Hilo cliente terminado después de desconexión.");
            } catch (InterruptedException e) {
                Log.e(TAG, "Error al esperar el hilo cliente al desconectar", e);

                Thread.currentThread().interrupt();
            } finally {
                clientThread = null;
                Log.d(TAG, "Cliente Bluetooth desconectado y recursos liberados.");
            }
        } else {
            Log.d(TAG, "No hay cliente Bluetooth para desconectar.");
        }
    }
}