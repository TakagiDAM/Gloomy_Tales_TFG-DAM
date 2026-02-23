// SalaAnfitrion.java (Fragment version)
package com.example.prototipotfg;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SalaAnfitrion extends Fragment {

    private static final String TAG = "SalaAnfitrion";
    private static final String ARG_ID_PARTIDA = "idPartida";
    private static final String ARG_NOMBRE_ANFITRION = "nombreAnfitrion";
    private static final String ARG_ID_ANFITRION = "idAnfitrion";
    private static final String ARG_CARTA_ID = "cartaId";
    private static final String ARG_TITULO_CARTA = "tituloCarta";
    private static final String ARG_PISTA_CARTA = "pistaCarta";

    private TextView textViewJugadores;
    private TextView textViewAnfitrionNombre;
    private ImageButton buttonIniciar;
    private BluetoothAdapter bluetoothAdapter;

    private int idPartida;
    private String nombreAnfitrion;
    private int idAnfitrion;
    private int cartaId;
    private String tituloCarta;
    private String pistaCarta;

    private GestorBD dbHelper;
    private Handler handler = new Handler(Looper.getMainLooper());

    public interface OnFragmentInteractionListener {
        void onGameStartedAsHost(int idPartida, String nombreAnfitrion, int idAnfitrion, int cartaId, String tituloCarta, String pistaCarta);
        void onHostRoomClosed();
    }

    private OnFragmentInteractionListener mListener;

    public static SalaAnfitrion newInstance(int idPartida, String nombreAnfitrion, int idAnfitrion, int cartaId, String tituloCarta, String pistaCarta) {
        SalaAnfitrion fragment = new SalaAnfitrion();
        Bundle args = new Bundle();
        args.putInt(ARG_ID_PARTIDA, idPartida);
        args.putString(ARG_NOMBRE_ANFITRION, nombreAnfitrion);
        args.putInt(ARG_ID_ANFITRION, idAnfitrion);
        args.putInt(ARG_CARTA_ID, cartaId);
        args.putString(ARG_TITULO_CARTA, tituloCarta);
        args.putString(ARG_PISTA_CARTA, pistaCarta);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnFragmentInteractionListener) {
            mListener = (OnFragmentInteractionListener) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement OnFragmentInteractionListener");
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            idPartida = getArguments().getInt(ARG_ID_PARTIDA);
            nombreAnfitrion = getArguments().getString(ARG_NOMBRE_ANFITRION);
            idAnfitrion = getArguments().getInt(ARG_ID_ANFITRION);
            cartaId = getArguments().getInt(ARG_CARTA_ID);
            tituloCarta = getArguments().getString(ARG_TITULO_CARTA);
            pistaCarta = getArguments().getString(ARG_PISTA_CARTA);
        }

        dbHelper = new GestorBD(getContext());
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        if (cartaId == -1) {
            seleccionarCartaAleatoria();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_sala_anfitrion, container, false);

        textViewJugadores = view.findViewById(R.id.textViewJugadores);
        textViewAnfitrionNombre = view.findViewById(R.id.textViewNombreAnfitrion);
        buttonIniciar = view.findViewById(R.id.buttonIniciarPartida);

        textViewAnfitrionNombre.setText("Anfitrión: " + nombreAnfitrion);
        buttonIniciar.setEnabled(false);

        buttonIniciar.setOnClickListener(v -> iniciarPartida());

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        checkBluetoothAndStartServer();
        // Registra el BroadcastReceiver para actualizar la lista de jugadores
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mPlayerStatusReceiver,
                new IntentFilter(BluetoothServerThread.ACTION_PLAYER_CONNECTED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mPlayerStatusReceiver,
                new IntentFilter(BluetoothServerThread.ACTION_PLAYER_DISCONNECTED));
    }

    private void checkBluetoothAndStartServer() {
        if (bluetoothAdapter == null) {
            Toast.makeText(getContext(), "El dispositivo no soporta Bluetooth", Toast.LENGTH_LONG).show();
            if (mListener != null) mListener.onHostRoomClosed();
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            startActivityForResult(enableBtIntent, 1);
        } else {
            activarVisibilidadYIniciarServidor();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1) { // REQUEST_ENABLE_BT
            if (resultCode == getActivity().RESULT_OK) {
                Toast.makeText(getContext(), "Bluetooth activado", Toast.LENGTH_SHORT).show();
                activarVisibilidadYIniciarServidor();
            } else {
                Toast.makeText(getContext(), "Debes activar Bluetooth para crear una sala", Toast.LENGTH_LONG).show();
                if (mListener != null) mListener.onHostRoomClosed();
            }
        }
    }

    private void activarVisibilidadYIniciarServidor() {
        if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(getContext(), "Permiso BLUETOOTH_ADVERTISE no concedido. No se puede hacer visible.", Toast.LENGTH_LONG).show();
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_ADVERTISE}, 2);
            return;
        }

        // Asegurarse de que el dispositivo es detectable
        Intent discoverableIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
        discoverableIntent.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300);
        startActivity(discoverableIntent);

        // Iniciar el servidor Bluetooth a través del Manager
        BluetoothServerManager serverManager = BluetoothServerManager.getInstance(getContext());
        BluetoothServerThread servidorBluetooth = serverManager.getServerThread();

        if (servidorBluetooth == null || !servidorBluetooth.isAlive()) {
            servidorBluetooth = new BluetoothServerThread(getContext(), bluetoothAdapter, handler,
                    (players) -> handler.post(() -> updateJugadoresUI()), nombreAnfitrion);
            serverManager.setServerThread(servidorBluetooth);
            servidorBluetooth.start();
            Log.d(TAG, "Servidor Bluetooth iniciado.");
            Toast.makeText(getContext(), "Esperando conexiones...", Toast.LENGTH_SHORT).show();
        } else {
            Log.d(TAG, "Servidor Bluetooth ya está activo.");
            updateJugadoresUI();
        }
    }

    private void updateJugadoresUI() {
        BluetoothServerManager serverManager = BluetoothServerManager.getInstance(getContext());
        if (serverManager != null && serverManager.getServerThread() != null) {
            List<String> jugadoresConectados = serverManager.getServerThread().getConnectedPlayers();
            StringBuilder sb = new StringBuilder("Jugadores conectados:\n");
            if (jugadoresConectados.isEmpty()) {
                sb.append("Ninguno");
                buttonIniciar.setEnabled(false);
            } else {
                for (String jugador : jugadoresConectados) {
                    sb.append("- ").append(jugador).append("\n");
                }
                buttonIniciar.setEnabled(true);
            }
            textViewJugadores.setText(sb.toString());
        } else {
            textViewJugadores.setText("Error: Servidor no disponible.");
            buttonIniciar.setEnabled(false);
        }
    }

    private void iniciarPartida() {
        if (mListener != null) {
            if (cartaId == -1 || tituloCarta.isEmpty() || pistaCarta.isEmpty()) {
                Toast.makeText(getContext(), "Error: Carta no seleccionada o datos incompletos.", Toast.LENGTH_SHORT).show();
                return;
            }

            BluetoothServerManager serverManager = BluetoothServerManager.getInstance(getContext());
            BluetoothServerThread serverThread = serverManager.getServerThread();

            if (serverThread != null) {
                serverThread.sendGameStartToAllClients(tituloCarta, pistaCarta);
                Log.d(TAG, "Mensaje de inicio de juego enviado a todos los clientes desde SalaAnfitrion.");
            } else {
                Log.e(TAG, "ServerThread no disponible al intentar enviar mensaje de inicio de partida.");
                Toast.makeText(getContext(), "Error al comunicar con jugadores. Servidor no disponible.", Toast.LENGTH_SHORT).show();
            }



            mListener.onGameStartedAsHost(idPartida, nombreAnfitrion, idAnfitrion, cartaId, tituloCarta, pistaCarta);
        }
    }

    private void seleccionarCartaAleatoria() {
        Cursor c = null;
        try {
            c = dbHelper.obtenerCartasAleatorias(1);
            if (c != null && c.moveToFirst()) {
                cartaId = c.getInt(c.getColumnIndexOrThrow("id"));
                String[] datosCartaAleatoria = dbHelper.obtenerTituloYPistaCarta(cartaId);
                if (datosCartaAleatoria != null && datosCartaAleatoria.length == 2) {
                    tituloCarta = datosCartaAleatoria[0];
                    pistaCarta = datosCartaAleatoria[1];
                } else {
                    Log.e(TAG, "No se pudo obtener título o pista para la carta aleatoria ID: " + cartaId);
                    Toast.makeText(getContext(), "Error al seleccionar carta aleatoria (datos incompletos).", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(getContext(), "No hay cartas disponibles para seleccionar aleatoriamente.", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error al seleccionar carta aleatoria desde la BD: " + e.getMessage(), e);
            Toast.makeText(getContext(), "Error al seleccionar carta aleatoria.", Toast.LENGTH_SHORT).show();
        } finally {
            if (c != null) c.close();
        }
    }

    private final BroadcastReceiver mPlayerStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            handler.post(() -> updateJugadoresUI());
        }
    };

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        LocalBroadcastManager.getInstance(getContext()).unregisterReceiver(mPlayerStatusReceiver);
        Log.d(TAG, "BroadcastReceiver de jugador desregistrado en onDestroyView.");
    }

    @Override
    public void onDetach() {
        super.onDetach();
        mListener = null;
        if (dbHelper != null) {
            dbHelper.close();
            Log.d(TAG, "Conexión a la base de datos cerrada en onDetach.");
        }
    }
}