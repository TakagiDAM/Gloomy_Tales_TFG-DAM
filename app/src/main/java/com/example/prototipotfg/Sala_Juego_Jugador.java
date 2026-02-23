package com.example.prototipotfg;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog; // Para el pop-up de resolver
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

/**
 * Gestiona la interfaz y la lógica de la partida desde la perspectiva del jugador, permitiendo enviar preguntas,
 * recibir respuestas del anfitrión y proponer soluciones.
 */
public class Sala_Juego_Jugador extends Fragment {

    // Claves necesarias para la clase
    private static final String TAG = "Sala_Juego_Jugador";
    private static final String ARG_NOMBRE_ANFITRION = "nombreAnfitrion";
    private static final String ARG_NOMBRE_JUGADOR = "nombreJugador";
    private static final String ARG_TITULO_CARTA = "tituloCarta";
    private static final String ARG_PISTA_CARTA = "pistaCarta";
    private static final String ARG_ID_JUGADOR_BD = "idJugadorBD";
    private Context activityContext;

    private TextView textViewAnfitrionJuegoJugador;
    private TextView textViewJugadorNombreJuego;
    private TextView textViewPistaCartaJugador;
    private TextView textViewEstadoJuegoJugador;
    private EditText editTextPregunta;
    private ImageButton buttonEnviarPregunta;
    private LinearLayout layoutHistorialPreguntasRespuestas;
    private ImageButton buttonResolver;

    private String nombreAnfitrion;
    private String nombreJugador;
    private String tituloCarta;
    private String pistaCarta;
    private int idJugadorBD;

    private BluetoothClientThread clienteBluetooth;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean JuegoAcabado = false;

    // Interfaz para comunicar eventos con la actividad
    public interface OnFragmentInteractionListener {
        void onPlayerGameFinished();
    }

    // Listener para la comunicación con la actividad
    private OnFragmentInteractionListener mListener;

    /**
     * Crea una nueva instancia del fragment con los argumentos necesarios.
     * @param nombreJugador Nombre del jugador.
     * @param tituloCarta Título de la carta del juego.
     * @param pistaCarta Pista de la carta del juego.
     * @param idJugadorBD ID del jugador en la base de datos.
     * @return Una nueva instancia de Sala_Juego_Jugador.
     */
    public static Sala_Juego_Jugador newInstance(String nombreJugador, String tituloCarta, String pistaCarta, int idJugadorBD) {
        Sala_Juego_Jugador fragment = new Sala_Juego_Jugador();
        Bundle args = new Bundle();
        args.putString(ARG_NOMBRE_JUGADOR, nombreJugador);
        args.putString(ARG_TITULO_CARTA, tituloCarta);
        args.putString(ARG_PISTA_CARTA, pistaCarta);
        args.putInt(ARG_ID_JUGADOR_BD, idJugadorBD);
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * Inicializa el contexto de la actividad y el listener.
     * @param context El contexto de la actividad.
     */
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        this.activityContext = context;
        if (context instanceof OnFragmentInteractionListener) {
            mListener = (OnFragmentInteractionListener) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement OnFragmentInteractionListener");
        }
    }

    /**
     * Recupera los argumentos pasados al fragment.
     * @param savedInstanceState Datos guardados de la instancia anterior.
     */
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            nombreAnfitrion = getArguments().getString(ARG_NOMBRE_ANFITRION);
            nombreJugador = getArguments().getString(ARG_NOMBRE_JUGADOR);
            tituloCarta = getArguments().getString(ARG_TITULO_CARTA);
            pistaCarta = getArguments().getString(ARG_PISTA_CARTA);
            idJugadorBD = getArguments().getInt(ARG_ID_JUGADOR_BD);
        }
    }

    /**
     * Crea y retorna la jerarquía de vistas asociada al fragment.
     * @param inflater El objeto LayoutInflater que puede inflar cualquier vista en el layout.
     * @param container Si no es nulo, este es el ViewGroup padre al que se adjuntará la vista.
     * @param savedInstanceState Si no es nulo, este fragmento está siendo reconstruido.
     * @return La vista raíz del fragmento.
     */
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_sala_juego_jugador, container, false);

        textViewAnfitrionJuegoJugador = view.findViewById(R.id.AnfitrionJuegoJugador);
        textViewJugadorNombreJuego = view.findViewById(R.id.JugadorNombreJuego);
        textViewPistaCartaJugador = view.findViewById(R.id.PistaCartaJugador);
        textViewEstadoJuegoJugador = view.findViewById(R.id.textViewEstadoJuegoJugador);
        editTextPregunta = view.findViewById(R.id.editTextPregunta);
        buttonEnviarPregunta = view.findViewById(R.id.ButtonPregunta);
        layoutHistorialPreguntasRespuestas = view.findViewById(R.id.PreguntasRespuestas);
        buttonResolver = view.findViewById(R.id.ButtonResolver);

        // Obtener el nombre del anfitrión del Manager
        String initialHostName = BluetoothClientManager.getCurrentHostGameName();
        if (initialHostName != null && !initialHostName.isEmpty()) {
            nombreAnfitrion = initialHostName;
            textViewAnfitrionJuegoJugador.setText("Anfitrión: " + nombreAnfitrion);
            Log.d(TAG, "DEBUG_SALA_JUEGO_JUGADOR: Nombre anfitrión inicial desde Manager: " + nombreAnfitrion);
        } else {
            textViewAnfitrionJuegoJugador.setText("Anfitrión: Obteniendo nombre...");
            Log.d(TAG, "DEBUG_SALA_JUEGO_JUGADOR: Nombre anfitrión no disponible globalmente, esperando broadcast.");
        }

        textViewJugadorNombreJuego.setText("Tú eres: " + nombreJugador);
        textViewPistaCartaJugador.setText("Pista de la carta: " + pistaCarta);

        TextView textViewHistoriaCarta = view.findViewById(R.id.HistoriaCartaJugador);
        textViewHistoriaCarta.setText("Historia: " + tituloCarta);

        textViewEstadoJuegoJugador.setText("¡Es tu momento de preguntar!");
        buttonEnviarPregunta.setEnabled(true);
        editTextPregunta.setEnabled(true);

        buttonEnviarPregunta.setOnClickListener(v -> enviarPregunta());
        buttonResolver.setOnClickListener(v -> mostrarDialogoResolver());

        return view;
    }

    /**
     * Configura el cliente Bluetooth y registra los BroadcastReceivers.
     * @param view La vista creada por onCreateView.
     * @param savedInstanceState Datos guardados de la instancia anterior.
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        clienteBluetooth = BluetoothClientManager.getInstance(getContext() != null ? getContext().getApplicationContext() : null).getClientThread();
        if (clienteBluetooth == null) {
            if (getContext() != null) {
                Toast.makeText(getContext(), "Error: Cliente Bluetooth no conectado.", Toast.LENGTH_LONG).show();
            }
            if (mListener != null) mListener.onPlayerGameFinished();
            return;
        }

        // Registra BroadcastReceivers para diferentes acciones del cliente
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mMessageReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_ANSWER_RECEIVED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mMessageReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_DISCONNECTED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mMessageReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_GAME_ENDED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mHostNameReceiver,
                new IntentFilter(BluetoothClientThread.ACTION_HOST_NAME_RECEIVED));
    }

    // Receptor de Broadcast para actualizar el nombre del anfitrión cuando se recibe
    private final BroadcastReceiver mHostNameReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothClientThread.ACTION_HOST_NAME_RECEIVED.equals(action)) {
                String receivedHostName = intent.getStringExtra(BluetoothClientThread.EXTRA_HOST_NAME);
                if (receivedHostName != null && !receivedHostName.isEmpty()) {
                    nombreAnfitrion = receivedHostName; // Actualizar la variable de instancia
                    handler.post(() -> {
                        textViewAnfitrionJuegoJugador.setText("Anfitrión: " + nombreAnfitrion);
                        Log.d(TAG, "Nombre de anfitrión actualizado en Sala_Juego_Jugador: " + nombreAnfitrion);
                        // Opcional: Toast para confirmar que se ha actualizado
                        // Toast.makeText(getContext(), "Nombre del anfitrión actualizado a: " + nombreAnfitrion, Toast.LENGTH_SHORT).show();
                    });
                } else {
                    handler.post(() -> {
                        Log.w(TAG, "Nombre de anfitrión recibido en Sala_Juego_Jugador es nulo o vacío.");
                        // Opcional: Mostrar un mensaje de error o fallback
                        // textViewAnfitrionJuegoJugador.setText("Anfitrión: Error al obtener nombre");
                    });
                }
            }
        }
    };

    // Receptor de Broadcast para manejar mensajes del anfitrión (respuestas, desconexiones, fin de juego)
    private final BroadcastReceiver mMessageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();

            if (JuegoAcabado) {
                Log.d(TAG, "Juego ya finalizado, ignorando mensaje: " + action);
                return;
            }

            if (BluetoothClientThread.ACTION_ANSWER_RECEIVED.equals(action)) {
                String originalQuestion = intent.getStringExtra(BluetoothClientThread.EXTRA_ORIGINAL_QUESTION);
                String answer = intent.getStringExtra(BluetoothClientThread.EXTRA_ANSWER_TEXT);
                handler.post(() -> {

                    if (JuegoAcabado || !isAdded() || activityContext == null) { // <-- Cambio aquí
                        Log.w(TAG, "Fragmento no está añadido a la actividad, activityContext es nulo o juego ya finalizado. No se puede procesar la respuesta.");
                        return;
                    }
                    addQuestionAnswerToHistory(nombreJugador, originalQuestion, answer);

                    String toastMessage;
                    if ("CORRECTA".equals(answer)) {
                        toastMessage = "¡Tu solución es CORRECTA! Has ganado.";
                        JuegoAcabado = true;

                        if (mListener != null) {
                            mListener.onPlayerGameFinished();
                        }
                    } else if ("INCORRECTA".equals(answer)) {
                        toastMessage = "Tu solución es INCORRECTA. Intenta de nuevo.";
                    } else if (answer != null && answer.startsWith("PISTA:")) {
                        toastMessage = "El anfitrión te ha enviado una " + answer;
                    } else {
                        toastMessage = "Respuesta del anfitrión: " + answer;
                    }

                    if (!"CORRECTA".equals(answer)) {
                        textViewEstadoJuegoJugador.setText("Sigue preguntando!");
                    }
                    textViewEstadoJuegoJugador.setText("Sigue preguntando!");
                });
            } else if (BluetoothClientThread.ACTION_DISCONNECTED.equals(action)) {
                String reason = intent.getStringExtra(BluetoothClientThread.EXTRA_DISCONNECT_REASON);
                handler.post(() -> {
                    JuegoAcabado = true;
                    if (activityContext == null || !isAdded()) {
                        Log.w(TAG, "Activity context es nulo o fragmento no está añadido. No se puede mostrar Toast de desconexión.");
                        if (mListener != null) mListener.onPlayerGameFinished();
                        return;
                    }
                    Toast.makeText(getContext(), "El anfitrión ha desconectado: " + reason, Toast.LENGTH_LONG).show();
                    if (mListener != null) mListener.onPlayerGameFinished();
                });
            } else if (BluetoothClientThread.ACTION_GAME_ENDED.equals(action)) {
                String reason = intent.getStringExtra(BluetoothClientThread.EXTRA_MESSAGE);
                handler.post(() -> {

                    JuegoAcabado = true;
                    if (activityContext == null || !isAdded()) {
                        Log.w(TAG, "Activity context es nulo o fragmento no está añadido. No se puede mostrar Toast de desconexión.");
                        if (mListener != null) mListener.onPlayerGameFinished();
                        return;
                    }
                    Toast.makeText(getContext(), reason, Toast.LENGTH_LONG).show();
                    if (mListener != null) mListener.onPlayerGameFinished();
                });
            }
        }
    };

    // Envía la pregunta del jugador al anfitrión a través de Bluetooth
    private void enviarPregunta() {
        String pregunta = editTextPregunta.getText().toString().trim();
        if (pregunta.isEmpty()) {
            editTextPregunta.setError("La pregunta no puede estar vacía.");
            return;
        }

        if (clienteBluetooth != null && clienteBluetooth.isConnected()) {
            clienteBluetooth.write("PREGUNTA:" + pregunta);
            editTextPregunta.setText("");
            textViewEstadoJuegoJugador.setText("Pregunta enviada. Esperando respuesta...");
            Toast.makeText(getContext(), "Pregunta enviada.", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(getContext(), "No estás conectado al anfitrión.", Toast.LENGTH_SHORT).show();
            if (mListener != null) mListener.onPlayerGameFinished();
        }
    }

    /**
     * Agrega una pregunta y su respuesta al historial visible en la UI.
     * @param playerName Nombre del jugador.
     * @param question Texto de la pregunta.
     * @param answer Texto de la respuesta del anfitrión.
     */
    private void addQuestionAnswerToHistory(String playerName, String question, String answer) {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        @SuppressLint("InflateParams") View qaView = inflater.inflate(R.layout.item_pregunta_respuesta, null);

        TextView tvPlayerQuestion = qaView.findViewById(R.id.tvPlayerQuestion);
        TextView tvHostAnswer = qaView.findViewById(R.id.tvHostAnswer);

        int answerColor;
        if (answer.equalsIgnoreCase("Sí") || answer.equalsIgnoreCase("Correcta")) {
            answerColor = Color.parseColor("#4CAF50");
        } else if (answer.equalsIgnoreCase("No") || answer.equalsIgnoreCase("Incorrecta")) {
            answerColor = Color.parseColor("#F44336");
        } else if (answer.startsWith("PISTA:")) {
            answerColor = Color.parseColor("#FFC107");
            answer = "Pista: " + answer.substring("PISTA:".length());
        } else {
            answerColor = Color.parseColor("#808080");
        }

        tvPlayerQuestion.setText("Tú preguntaste: " + question);
        tvHostAnswer.setText("Anfitrión respondió: " + answer);
        tvHostAnswer.setTextColor(answerColor);

        layoutHistorialPreguntasRespuestas.addView(qaView);
        if (layoutHistorialPreguntasRespuestas.getParent() instanceof ViewGroup) {
            ((ViewGroup) layoutHistorialPreguntasRespuestas.getParent()).post(() ->
                    ((ViewGroup) layoutHistorialPreguntasRespuestas.getParent()).scrollTo(0, layoutHistorialPreguntasRespuestas.getBottom())
            );
        }
    }

    // Muestra un diálogo al jugador para que proponga una solución a la partida
    private void mostrarDialogoResolver() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("¡Resolver la Partida!");

        final EditText input = new EditText(getContext());
        input.setHint("Introduce el título de la carta aquí...");
        builder.setView(input);

        builder.setPositiveButton("Enviar Solución", (dialog, which) -> {
            String proposedSolution = input.getText().toString().trim();
            if (!proposedSolution.isEmpty()) {
                if (clienteBluetooth != null && clienteBluetooth.isConnected()) {
                    clienteBluetooth.write("RESOLVER:" + proposedSolution);
                    Toast.makeText(getContext(), "Solución propuesta enviada al anfitrión.", Toast.LENGTH_LONG).show();
                    textViewEstadoJuegoJugador.setText("Has propuesto una solución. Esperando la decisión del anfitrión...");
                } else {
                    Toast.makeText(getContext(), "No estás conectado al anfitrión.", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(getContext(), "Por favor, introduce tu solución.", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    // Limpia el Handler y desregistra los BroadcastReceivers
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        if (mMessageReceiver != null) {
            if (getContext() != null) {
                LocalBroadcastManager.getInstance(getContext()).unregisterReceiver(mMessageReceiver);
            }
            Log.d(TAG, "BroadcastReceiver del jugador desregistrado en onDestroyView.");
        }
    }

    // Limpia el listener y el contexto de la actividad
    @Override
    public void onDetach() {
        super.onDetach();
        mListener = null;
        this.activityContext = null;
    }
}