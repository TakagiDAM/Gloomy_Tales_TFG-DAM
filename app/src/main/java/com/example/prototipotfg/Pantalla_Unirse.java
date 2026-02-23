package com.example.prototipotfg;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Pantalla_Unirse extends Fragment {

    private static final String TAG = "Pantalla_Unirse";
    private static final UUID APP_UUID = UUID.fromString("a60f35f0-b93a-11de-8a39-08002009c666");

    private BluetoothAdapter bluetoothAdapter;
    private ArrayAdapter<String> dispositivosAdapter;
    private List<BluetoothDevice> dispositivosEncontrados = new ArrayList<>();
    private ListView lista;
    private EditText nombreInput;
    private ImageButton btnBuscar, btnConectar;
    private boolean buscando = false;
    private final Handler handler = new Handler();

    private BluetoothDevice dispositivoSeleccionado;
    private String nombreJugador;

    private ExecutorService bluetoothExecutor;

    private final int REQUEST_BLUETOOTH_PERMISSIONS = 1;
    private final int REQUEST_ENABLE_BT = 2;

    private GestorBD dbHelper;
    private int idJugadorBD;

    public interface OnFragmentInteractionListener {
        void onPlayerJoinedGame(String nombreAnfitrion, String nombreJugador, String tituloCarta, String pistaCarta, int idJugadorBD);
    }

    private OnFragmentInteractionListener mListener;

    private BroadcastReceiver clientMessageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothClientThread.ACTION_DISCONNECTED.equals(action)) {
                String reason = intent.getStringExtra(BluetoothClientThread.EXTRA_DISCONNECT_REASON);
                Log.d(TAG, "Cliente desconectado: " + reason);
                handler.post(() -> {
                    Toast.makeText(getContext(), "Desconectado del anfitrión: " + reason, Toast.LENGTH_LONG).show();
                    if (btnConectar != null) {
                        btnConectar.setEnabled(true);
                    }
                });
            }
        }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (device != null && device.getName() != null && !dispositivosEncontrados.contains(device)) {
                    if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                        Log.d(TAG, "Dispositivo encontrado: " + device.getName() + " (" + device.getAddress() + ")");
                        dispositivosEncontrados.add(device);
                        dispositivosAdapter.add(device.getName() + " (" + device.getAddress() + ")");
                        dispositivosAdapter.notifyDataSetChanged();
                    } else {
                        Log.w(TAG, "Permiso BLUETOOTH_CONNECT no concedido para obtener nombre/dirección.");
                    }
                }
            } else if (BluetoothAdapter.ACTION_DISCOVERY_STARTED.equals(action)) {
                Log.d(TAG, "Inicio de descubrimiento Bluetooth.");
                buscando = true;
                if (btnBuscar != null) btnBuscar.setImageResource( R.drawable.btn_buscando);
                dispositivosEncontrados.clear();
                dispositivosAdapter.clear();
                dispositivosAdapter.notifyDataSetChanged();
                Toast.makeText(getContext(), "Buscando dispositivos...", Toast.LENGTH_SHORT).show();
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                Log.d(TAG, "Fin de descubrimiento Bluetooth.");
                buscando = false;
                if (btnBuscar != null) btnBuscar.setImageResource( R.drawable.btn_buscar_partida);
                Toast.makeText(getContext(), "Búsqueda finalizada.", Toast.LENGTH_SHORT).show();
                if (dispositivosEncontrados.isEmpty()) {
                    Toast.makeText(getContext(), "No se encontraron dispositivos.", Toast.LENGTH_LONG).show();
                }
            } else if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
                final int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
                if (state == BluetoothAdapter.STATE_OFF) {
                    Toast.makeText(getContext(), "Bluetooth desactivado", Toast.LENGTH_SHORT).show();
                    // Optionally, navigate back or disable functionality
                }
            }
        }
    };

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnFragmentInteractionListener) {
            mListener = (OnFragmentInteractionListener) context;
        } else {
            throw new RuntimeException(context.toString()
                    + " must implement OnFragmentInteractionListener");
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null) {
            Toast.makeText(getContext(), "El dispositivo no soporta Bluetooth", Toast.LENGTH_LONG).show();
            if (getActivity() != null) getActivity().onBackPressed();
        }
        dbHelper = new GestorBD(getContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_pantalla_unirse, container, false);

        lista = view.findViewById(R.id.listaDispositivos);
        nombreInput = view.findViewById(R.id.editTextNombreJugador);
        btnBuscar = view.findViewById(R.id.buttonBuscar);
        btnConectar = view.findViewById(R.id.buttonUnirse);

        dispositivosAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1);
        lista.setAdapter(dispositivosAdapter);

        btnBuscar.setOnClickListener(v -> buscarDispositivos());
        btnConectar.setOnClickListener(v -> conectarADispositivo());

        lista.setOnItemClickListener((parent, view1, position, id) -> {
            dispositivoSeleccionado = dispositivosEncontrados.get(position);
            Toast.makeText(getContext(), "Dispositivo seleccionado: " + dispositivoSeleccionado.getName(), Toast.LENGTH_SHORT).show();
            btnConectar.setEnabled(true);
        });

        bluetoothExecutor = Executors.newSingleThreadExecutor();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        IntentFilter filter = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        getContext().registerReceiver(receiver, filter);

        LocalBroadcastManager.getInstance(getContext()).registerReceiver(clientMessageReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_DISCONNECTED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(clientMessageReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_GAME_STARTED));

        checkBluetoothPermissions();
    }

    private void checkBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(getContext(), Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT},
                        REQUEST_BLUETOOTH_PERMISSIONS);
            } else {
                enableBluetooth();
            }
        } else {
            if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                        REQUEST_BLUETOOTH_PERMISSIONS);
            } else {
                enableBluetooth();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_BLUETOOTH_PERMISSIONS) {
            boolean allPermissionsGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allPermissionsGranted = false;
                    break;
                }
            }
            if (allPermissionsGranted) {
                enableBluetooth();
            } else {
                Toast.makeText(getContext(), "Permisos Bluetooth necesarios para funcionar", Toast.LENGTH_LONG).show();
                if (getActivity() != null) getActivity().onBackPressed();
            }
        }
    }

    private void enableBluetooth() {
        if (bluetoothAdapter != null && !bluetoothAdapter.isEnabled()) {
            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ENABLE_BT) {
            if (resultCode == getActivity().RESULT_OK) {
                Toast.makeText(getContext(), "Bluetooth activado", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Bluetooth debe estar activado para unirse a una sala", Toast.LENGTH_LONG).show();
                if (getActivity() != null) getActivity().onBackPressed();
            }
        }
    }

    private void buscarDispositivos() {
        if (bluetoothAdapter == null) {
            Toast.makeText(getContext(), "Bluetooth no está disponible en este dispositivo.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Permiso BLUETOOTH_SCAN no concedido. No se puede iniciar el descubrimiento.");
            checkBluetoothPermissions();
            return;
        }

        if (bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
            Log.d(TAG, "Cancelando descubrimiento anterior.");
        }

        Log.d(TAG, "Iniciando descubrimiento Bluetooth.");
        bluetoothAdapter.startDiscovery();
    }

    private void conectarADispositivo() {
        nombreJugador = nombreInput.getText().toString().trim();
        if (nombreJugador.isEmpty()) {
            nombreInput.setError("Introduce tu nombre");
            return;
        }
        if (dispositivoSeleccionado == null) {
            Toast.makeText(getContext(), "Por favor, selecciona un dispositivo para conectar.", Toast.LENGTH_SHORT).show();
            return;
        }

        idJugadorBD = (int) dbHelper.insertarUsuario(nombreJugador, "Jugador");
        if (idJugadorBD == -1) {
            Toast.makeText(getContext(), "Error al guardar el nombre del jugador.", Toast.LENGTH_LONG).show();
            Log.e(TAG, "Error al insertar el jugador en la BD.");
            return;
        }

        btnConectar.setEnabled(false);
        Toast.makeText(getContext(), "Conectando a " + dispositivoSeleccionado.getName() + "...", Toast.LENGTH_SHORT).show();

        if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Permiso BLUETOOTH_SCAN no concedido. No se puede cancelar el descubrimiento.");
            return;
        }
        if (bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
            Log.d(TAG, "Descubrimiento cancelado antes de conectar.");
        }

        bluetoothExecutor.execute(() -> {
            BluetoothSocket socket = null;
            BluetoothSocket finalSocketError = null;
            try {
                if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    Log.e(TAG, "Permiso BLUETOOTH_CONNECT no concedido para crear socket.");
                    handler.post(() -> {
                        Toast.makeText(getContext(), "Permiso Bluetooth no concedido para conexión.", Toast.LENGTH_LONG).show();
                        if (btnConectar != null) btnConectar.setEnabled(true);
                    });
                    return;
                }
                socket = dispositivoSeleccionado.createRfcommSocketToServiceRecord(APP_UUID);
                Log.d(TAG, "Intentando conectar al socket: " + socket.getRemoteDevice().getName());
                socket.connect();
                Log.d(TAG, "Conexión Bluetooth establecida con: " + dispositivoSeleccionado.getName());

                String nombreAnfitrion = dispositivoSeleccionado.getName();
                if (nombreAnfitrion == null || nombreAnfitrion.isEmpty()) {
                    nombreAnfitrion = "Anfitrión Desconocido";
                }

                BluetoothClientThread clientThread = new BluetoothClientThread(socket, getContext(), nombreAnfitrion, nombreJugador);
                BluetoothClientManager.getInstance(getContext()).setClientThread(clientThread);
                clientThread.start();

                Thread.sleep(500);
                clientThread.write("NOMBRE:" + nombreJugador);

                if (mListener != null) {
                    mListener.onPlayerJoinedGame(null, nombreJugador, null, null, idJugadorBD);
                    Log.d(TAG, "Llamando a onPlayerJoinedGame en MainActivity para cargar Pantalla_espera.");
                } else {
                    Log.e(TAG, "mListener es null en Pantalla_Unirse al intentar cargar Pantalla_espera.");
                }

                handler.post(() -> {
                    Toast.makeText(getContext(), "Conectado a " + dispositivoSeleccionado.getName(), Toast.LENGTH_SHORT).show();
                });

            } catch (IOException e) {
                Log.e(TAG, "Error al conectar o configurar flujos Bluetooth: " + e.getMessage(), e);
                finalSocketError = socket;
                BluetoothSocket finalSocketError1 = finalSocketError;
                handler.post(() -> {
                    Toast.makeText(getContext(), "Fallo al conectar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    if (finalSocketError1 != null) {
                        try {
                            finalSocketError1.close();
                            Log.d(TAG, "Socket fallido cerrado.");
                        } catch (IOException closeException) {
                            Log.e(TAG, "Error al cerrar el socket fallido", closeException);
                        }
                    }
                    if (btnConectar != null) btnConectar.setEnabled(true);
                });
            } catch (InterruptedException e) {
                Log.e(TAG, "Hilo interrumpido durante la conexión Bluetooth", e);
                Thread.currentThread().interrupt();
                handler.post(() -> {
                    Toast.makeText(getContext(), "Conexión interrumpida.", Toast.LENGTH_LONG).show();
                    if (btnConectar != null) btnConectar.setEnabled(true);
                });
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (receiver != null) {
            try {
                getContext().unregisterReceiver(receiver);
                Log.d(TAG, "BroadcastReceiver de Bluetooth desregistrado.");
            } catch (IllegalArgumentException e) {
                Log.e(TAG, "Receiver not registered, cannot unregister", e);
            }
        }
        if (clientMessageReceiver != null) {
            try {
                LocalBroadcastManager.getInstance(getContext()).unregisterReceiver(clientMessageReceiver);
                Log.d(TAG, "LocalBroadcastReceiver del cliente desregistrado.");
            } catch (IllegalArgumentException e) {
                Log.e(TAG, "LocalBroadcastReceiver not registered, cannot unregister", e);
            }
        }

        if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Permiso BLUETOOTH_SCAN no concedido en onDestroyView. No se puede cancelar el descubrimiento.");
        } else {
            if (bluetoothAdapter != null && bluetoothAdapter.isDiscovering()) {
                bluetoothAdapter.cancelDiscovery();
                Log.d(TAG, "Búsqueda de Bluetooth cancelada en onDestroyView.");
            }
        }

        // Shut down the executor
        if (bluetoothExecutor != null && !bluetoothExecutor.isShutdown()) {
            bluetoothExecutor.shutdownNow();
            Log.d(TAG, "Bluetooth Executor Service shutdown.");
        }
        Log.d(TAG, "onDestroyView de Pantalla_Unirse ejecutado.");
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