package com.example.prototipotfg;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

public class Pantalla_espera extends Fragment {

    private static final String TAG = "Pantalla_espera";
    private static final String ARG_NOMBRE_JUGADOR = "nombreJugador";
    private static final String ARG_ID_JUGADOR_BD = "idJugadorBD";

    private TextView textViewAnfitrion;
    private TextView textViewEspera;
    private String nombreAnfitrionSala;
    private String nombreJugador;
    private int idJugadorBD;

    private Handler handler = new Handler(Looper.getMainLooper());

    public interface OnFragmentInteractionListener {
        void onGameStartedAsPlayer(String nombreAnfitrion, String nombreJugador, String tituloCarta, String pistaCarta, int idJugadorBD);

        void onPlayerGameFinished();
    }

    private OnFragmentInteractionListener mListener;

    public static Pantalla_espera newInstance(String nombreJugador, int idJugadorBD) {
        Pantalla_espera fragment = new Pantalla_espera();
        Bundle args = new Bundle();
        args.putString(ARG_NOMBRE_JUGADOR, nombreJugador);
        args.putInt(ARG_ID_JUGADOR_BD, idJugadorBD);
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
            nombreJugador = getArguments().getString(ARG_NOMBRE_JUGADOR);
            idJugadorBD = getArguments().getInt(ARG_ID_JUGADOR_BD);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_pantalla_espera, container, false);

        textViewAnfitrion = view.findViewById(R.id.textViewNombreAnfitrion2);
        textViewEspera = view.findViewById(R.id.textViewEspera);

        String initialHostName = BluetoothClientManager.getCurrentHostGameName();
        if (initialHostName != null && !initialHostName.isEmpty()) {
            nombreAnfitrionSala = initialHostName; // Actualiza la variable de instancia
            textViewAnfitrion.setText("Anfitrión: " + nombreAnfitrionSala);
            Log.d(TAG, "DEBUG_PANTALLA_ESPERA: Nombre anfitrión inicial desde Manager: " + nombreAnfitrionSala);
        } else {

            textViewAnfitrion.setText("Anfitrión: Obteniendo nombre...");
            Log.d(TAG, "DEBUG_PANTALLA_ESPERA: Nombre anfitrión no disponible globalmente, esperando broadcast.");
        }

        textViewEspera.setText("Esperando a inicio de partida...");
        Log.d(TAG, "Pantalla_espera iniciada. Nombre Anfitrión Sala: " + nombreAnfitrionSala + ", Nombre Jugador: " + nombreJugador);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mGameStartedReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_GAME_STARTED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mGameStartedReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_DISCONNECTED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mHostNameReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_HOST_NAME_RECEIVED));
    }

    private final BroadcastReceiver mHostNameReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothClientThread.ACTION_HOST_NAME_RECEIVED.equals(action)) {
                String receivedHostName = intent.getStringExtra(BluetoothClientThread.EXTRA_HOST_NAME);
                if (receivedHostName != null && !receivedHostName.isEmpty()) {
                    nombreAnfitrionSala = receivedHostName;
                    handler.post(() -> {
                        textViewAnfitrion.setText("Anfitrión: " + nombreAnfitrionSala);
                        Toast.makeText(getContext(), "Conectado a la sala de " + nombreAnfitrionSala, Toast.LENGTH_SHORT).show();
                        Log.d(TAG, "Nombre de anfitrión actualizado a: " + nombreAnfitrionSala);
                    });
                } else {
                    handler.post(() -> {
                        textViewAnfitrion.setText("Anfitrión: Desconocido");
                        Toast.makeText(getContext(), "Nombre de anfitrión no recibido o vacío.", Toast.LENGTH_LONG).show();
                    });
                }
            }
        }
    };

    private final BroadcastReceiver mGameStartedReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothClientThread.ACTION_GAME_STARTED.equals(action)) {
                String tituloCarta = intent.getStringExtra(BluetoothClientThread.EXTRA_CARTA_TITULO);
                String pistaCarta = intent.getStringExtra(BluetoothClientThread.EXTRA_CARTA_PISTA);
                Log.d(TAG, "Mensaje de inicio de partida recibido. Título: " + tituloCarta + ", Pista: " + pistaCarta);

                if (mListener != null) {
                    handler.post(() -> mListener.onGameStartedAsPlayer(nombreAnfitrionSala, nombreJugador, tituloCarta, pistaCarta, idJugadorBD));
                }
            } else if (BluetoothClientThread.ACTION_DISCONNECTED.equals(action)) {
                String reason = intent.getStringExtra(BluetoothClientThread.EXTRA_DISCONNECT_REASON);
                Log.d(TAG, "Desconectado del anfitrión en Pantalla_espera: " + reason);
                handler.post(() -> {
                    Toast.makeText(getContext(), "El anfitrión ha cerrado la sala o se ha desconectado: " + reason, Toast.LENGTH_LONG).show();
                    if (mListener != null) mListener.onPlayerGameFinished();
                });
            }
        }
    };

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (mGameStartedReceiver != null) {
            LocalBroadcastManager.getInstance(getContext()).unregisterReceiver(mGameStartedReceiver);
            Log.d(TAG, "BroadcastReceiver de inicio de partida desregistrado en onDestroyView.");
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        mListener = null;
    }
}