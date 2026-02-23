package com.example.prototipotfg;

import android.animation.AnimatorInflater;
import android.animation.AnimatorSet;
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
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Gestiona la interfaz y lógica de la partida desde la perspectiva del anfitrión, incluyendo la visualización de la carta, gestión de preguntas
 * de jugadores y control de la partida por Bluetooth.
 */
public class Sala_Juego_Anfitrion extends Fragment {

    private static final String TAG = "Sala_Juego_Anfitrion";
    private TextView textViewNombreAnfitrionJuego;
    private TextView textViewPistaCartaAnfitrion;
    private ImageView imageCartaFront;
    private TextView textViewTituloCartaFront;
    private LinearLayout imageCartaBack;
    private RelativeLayout cardContainer;
    private ImageButton buttonFlipCard;

    private RecyclerView recyclerViewPreguntas;
    private PreguntasAdapter preguntasAdapter;
    private List<Pregunta> preguntasList;

    private ImageButton buttonResponderSi;
    private ImageButton buttonResponderNo;
    private ImageButton buttonFinalizarPartidaAnfitrion;

    private Pregunta preguntaActivaParaResponder = null;

    private BluetoothServerThread servidorBluetooth;
    private GestorBD dbHelper;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ExecutorService gameExecutor;

    private int idPartida;
    private String nombreAnfitrion;
    private int idAnfitrion;
    private int cartaId;
    private String tituloCarta;
    private String pistaCarta;
    private String historiaCarta;

    private AnimatorSet mSetRightOut;
    private AnimatorSet mSetLeftIn;
    private boolean mIsBackVisible = false;

    // Interfaz de callback para comunicarse con la actividad contenedora.
    public interface OnFragmentInteractionListener {
        void onHostGameFinished();
        void onPlayerWantsToResolve(String playerName, String playerAddress, String proposedSolution);
    }

    // Listener para la comunicación con la actividad
    private OnFragmentInteractionListener mListener;

    /**
     * Crea una nueva instancia del fragmento con los datos de la partida.
     * @param idPartida ID de la partida.
     * @param nombreAnfitrion Nombre del anfitrión.
     * @param idAnfitrion ID del anfitrión.
     * @param cartaId ID de la carta.
     * @param tituloCarta Título de la carta.
     * @param pistaCarta Pista de la carta.
     * @return Nueva instancia de Sala_Juego_Anfitrion.
     */
    public static Sala_Juego_Anfitrion newInstance(int idPartida, String nombreAnfitrion, int idAnfitrion, int cartaId, String tituloCarta, String pistaCarta) {
        Sala_Juego_Anfitrion fragment = new Sala_Juego_Anfitrion();
        Bundle args = new Bundle();
        args.putInt("idPartida", idPartida);
        args.putString("nombreAnfitrion", nombreAnfitrion);
        args.putInt("idAnfitrion", idAnfitrion);
        args.putInt("cartaId", cartaId);
        args.putString("tituloCarta", tituloCarta);
        args.putString("pistaCarta", pistaCarta);
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * Inicializa datos y la base de datos.
     * @param savedInstanceState Datos guardados de la instancia anterior.
     */
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            idPartida = getArguments().getInt("idPartida");
            nombreAnfitrion = getArguments().getString("nombreAnfitrion");
            idAnfitrion = getArguments().getInt("idAnfitrion");
            cartaId = getArguments().getInt("cartaId");
            tituloCarta = getArguments().getString("tituloCarta");
            pistaCarta = getArguments().getString("pistaCarta");
        }
        dbHelper = new GestorBD(getContext());
        historiaCarta = dbHelper.obtenerHistoriaCarta(cartaId);
        if (historiaCarta == null) {
            historiaCarta = "Historia no disponible.";
        }

        gameExecutor = Executors.newSingleThreadExecutor();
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
        View view = inflater.inflate(R.layout.activity_sala_juego_anfitrion, container, false);

        textViewNombreAnfitrionJuego = view.findViewById(R.id.textViewNombreAnfitrionJuego);
        textViewPistaCartaAnfitrion = view.findViewById(R.id.textViewPistaCartaAnfitrion);
        textViewTituloCartaFront = view.findViewById(R.id.textViewTituloCarta);
        imageCartaFront = view.findViewById(R.id.imageCartaFront);
        imageCartaBack = view.findViewById(R.id.layoutCartaBack);
        cardContainer = view.findViewById(R.id.cardContainer);
        buttonFlipCard = view.findViewById(R.id.buttonFlipCard);

        recyclerViewPreguntas = view.findViewById(R.id.recyclerViewPreguntasRecibidas);
        buttonResponderSi = view.findViewById(R.id.buttonResponderSi);
        buttonResponderNo = view.findViewById(R.id.buttonResponderNo);
        buttonFinalizarPartidaAnfitrion = view.findViewById(R.id.buttonFinalizarPartidaAnfitrion);

        textViewNombreAnfitrionJuego.setText("Anfitrión: " + nombreAnfitrion);
        textViewPistaCartaAnfitrion.setText("Pista de la carta: " + pistaCarta);

        preguntasList = Collections.synchronizedList(new ArrayList<>());
        preguntasAdapter = new PreguntasAdapter(getContext(), preguntasList);
        recyclerViewPreguntas.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewPreguntas.setAdapter(preguntasAdapter);

        // Cargar animaciones para el giro de la carta

        loadAnimations();
        changeCameraDistance();

        textViewTituloCartaFront.setText(tituloCarta);
        imageCartaFront.setVisibility(View.VISIBLE);
        textViewTituloCartaFront.setVisibility(View.VISIBLE);
        imageCartaBack.setVisibility(View.GONE);
        mIsBackVisible = false;

        ((TextView) view.findViewById(R.id.textViewHistoriaCartaBack)).setText(historiaCarta);

        buttonFlipCard.setOnClickListener(v -> flipCard());
        buttonResponderSi.setOnClickListener(v -> responderPregunta("Sí"));
        buttonResponderNo.setOnClickListener(v -> responderPregunta("No"));
        buttonFinalizarPartidaAnfitrion.setOnClickListener(v -> finalizarPartida());

        hideResponseButtons();

        return view;
    }

    /**
     * Configura el servidor Bluetooth y los BroadcastReceivers.
     * @param view La vista creada por onCreateView.
     * @param savedInstanceState Datos guardados de la instancia anterior.
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        servidorBluetooth = BluetoothServerManager.getInstance(getContext().getApplicationContext()).getServerThread();
        if (servidorBluetooth == null) {
            Toast.makeText(getContext(), "Error: Servidor Bluetooth no iniciado.", Toast.LENGTH_LONG).show();
            if (mListener != null) mListener.onHostGameFinished();
            return;
        }

        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mMessageReceiver,
                new IntentFilter(BluetoothServerThread.ACTION_MESSAGE_RECEIVED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mMessageReceiver,
                new IntentFilter(BluetoothServerThread.ACTION_PLAYER_DISCONNECTED));
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(mMessageReceiver,
                new IntentFilter(BluetoothServerThread.ACTION_SOLUTION_PROPOSED));
    }

    // Receptor de mensajes para manejar eventos del servidor Bluetooth
    private final BroadcastReceiver mMessageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            String message = intent.getStringExtra(BluetoothServerThread.EXTRA_MESSAGE);

            if (BluetoothServerThread.ACTION_MESSAGE_RECEIVED.equals(action)) {
                String senderAddress = intent.getStringExtra(BluetoothServerThread.EXTRA_SENDER_ADDRESS);
                String senderName = intent.getStringExtra(BluetoothServerThread.EXTRA_SENDER_NAME);

                Log.d(TAG, "Mensaje recibido de " + senderName + " (acción MESSAGE_RECEIVED): " + message);

                if (message != null && message.startsWith("PREGUNTA:")) {
                    String preguntaTexto = message.substring("PREGUNTA:".length());
                    Pregunta nuevaPregunta = new Pregunta(senderName, senderAddress, preguntaTexto);
                    handler.post(() -> {
                        preguntasList.add(nuevaPregunta);
                        preguntasAdapter.notifyItemInserted(preguntasList.size() - 1);
                        recyclerViewPreguntas.scrollToPosition(preguntasList.size() - 1);
                        Toast.makeText(getContext(), "Nueva pregunta de " + senderName, Toast.LENGTH_SHORT).show();
                    });
                }
            }

            // Manejo de la desconexión del jugador
            else if (BluetoothServerThread.ACTION_PLAYER_DISCONNECTED.equals(action)) {
                String playerName = intent.getStringExtra(BluetoothServerThread.EXTRA_PLAYER_NAME);
                handler.post(() -> {
                    Toast.makeText(getContext(), playerName + " se ha desconectado.", Toast.LENGTH_SHORT).show();
                });
            }else if (BluetoothServerThread.ACTION_SOLUTION_PROPOSED.equals(action)) {
                String senderAddress = intent.getStringExtra(BluetoothServerThread.EXTRA_SENDER_ADDRESS);
                String senderName = intent.getStringExtra(BluetoothServerThread.EXTRA_SENDER_NAME);
                String proposedSolution = message.substring("RESOLVER:".length());

                Log.d(TAG, "DEBUG_ANFITRION: Broadcast de SOLUCION_PROPOSED recibido. Jugador: " + senderName + ", Solución: " + proposedSolution);

                if (mListener != null) {
                    handler.post(() -> {
                        Log.d(TAG, "DEBUG_ANFITRION: Llamando a onPlayerWantsToResolve desde fragment. Listener es NO nulo. Jugador: " + senderName + ", Solución: " + proposedSolution);
                        mListener.onPlayerWantsToResolve(senderName, senderAddress, proposedSolution);
                    });
                } else {
                    Log.e(TAG, "DEBUG_ANFITRION: Error: mListener es NULL en Sala_Juego_Anfitrion al intentar llamar a onPlayerWantsToResolve.");
                    handler.post(() -> Toast.makeText(getContext(), "Error interno: El anfitrión no puede procesar la solución ahora.", Toast.LENGTH_LONG).show());
                }
            }
        }
    };

    /**
     * Maneja la propuesta de solución de un jugador, mostrando un diálogo al anfitrión.
     * @param playerName Nombre del jugador que propone.
     * @param playerAddress Dirección del jugador.
     * @param proposedSolution Solución propuesta por el jugador.
     */
    public void handlePlayerSolutionProposal(String playerName, String playerAddress, String proposedSolution) {
        handler.post(() -> {
            mostrarDialogoPropuestaResolucion(playerName, playerAddress, proposedSolution);
        });
    }

    /**
     * Muestra un diálogo de alerta para que el anfitrión responda a una propuesta de solución.
     * @param playerName Nombre del jugador que propone.
     * @param playerAddress Dirección del jugador.
     * @param proposedSolution Solución propuesta.
     */
    private void mostrarDialogoPropuestaResolucion(String playerName, String playerAddress, String proposedSolution) {
        Log.d(TAG, "Diálogo de propuesta de solución: " + playerName + " propone: " + proposedSolution);
        Toast.makeText(getContext(), playerName + " propone la solución: '" + proposedSolution + "'.", Toast.LENGTH_LONG).show();

        new android.app.AlertDialog.Builder(getContext())
                .setTitle("Propuesta de Solución de " + playerName)
                .setMessage("¿Es la historia '" + proposedSolution + "' la respuesta correcta?")
                .setPositiveButton("Sí, es correcta", (dialog, which) -> {
                    // Aquí el anfitrión acepta la solución
                    servidorBluetooth.sendHostAnswerToClient(playerAddress, "RESOLVER", "CORRECTA");
                    Toast.makeText(getContext(), "Has aceptado la solución de " + playerName + ".", Toast.LENGTH_SHORT).show();

                    finalizarPartida();
                })
                .setNegativeButton("No, no es correcta", (dialog, which) -> {
                    // Aquí el anfitrión rechaza la solución
                    servidorBluetooth.sendHostAnswerToClient(playerAddress, "RESOLVER", "INCORRECTA");
                    Toast.makeText(getContext(), "Has rechazado la solución de " + playerName + ".", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Pista", (dialog, which) -> {
                    // El anfitrión puede dar una pista si la solución no es correcta
                    servidorBluetooth.sendHostAnswerToClient(playerAddress, "RESOLVER", "PISTA:" + pistaCarta);
                    Toast.makeText(getContext(), "Has enviado una pista a " + playerName + ".", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    /**
     * Responde a la pregunta activa seleccionada con "Sí" o "No".
     * @param respuesta La respuesta del anfitrión ("Sí" o "No").
     */
    private void responderPregunta(String respuesta) {
        if (preguntaActivaParaResponder != null) {
            servidorBluetooth.sendHostAnswerToClient(preguntaActivaParaResponder.getJugadorAddress(),
                    preguntaActivaParaResponder.getPreguntaTexto(), respuesta);

            // Actualizar la pregunta en la lista y en el adaptador
            int index = preguntasList.indexOf(preguntaActivaParaResponder);
            if (index != -1) {
                Pregunta p = preguntasList.get(index);
                p.setRespuestaAnfitrion(respuesta);
                preguntasAdapter.notifyItemChanged(index);
            }

            preguntaActivaParaResponder = null;
            hideResponseButtons();
            Toast.makeText(getContext(), "Respuesta enviada: " + respuesta, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(getContext(), "Selecciona una pregunta para responder.", Toast.LENGTH_SHORT).show();
        }
    }

    // Muestra los botones para responder a una pregunta
    private void mostrarBotonesRespuesta() {
        if (buttonResponderSi != null) buttonResponderSi.setVisibility(View.VISIBLE);
        if (buttonResponderNo != null) buttonResponderNo.setVisibility(View.VISIBLE);
    }

    // Oculta los botones para responder a una pregunta
    private void hideResponseButtons() {
        if (buttonResponderSi != null) buttonResponderSi.setVisibility(View.GONE);
        if (buttonResponderNo != null) buttonResponderNo.setVisibility(View.GONE);
    }

    // Finaliza la partida, notificando a los clientes y a la actividad principal
    private void finalizarPartida() {
        if (servidorBluetooth != null) {
            servidorBluetooth.broadcastMessage("FIN_PARTIDA:El anfitrión ha finalizado la partida.");
        }
        if (mListener != null) {
            mListener.onHostGameFinished();
        }
    }

    // Carga las animaciones para el giro de la carta desde archivos XML
    private void loadAnimations() {
        mSetRightOut = (AnimatorSet) AnimatorInflater.loadAnimator(getContext(), R.animator.card_flip_out);
        mSetLeftIn = (AnimatorSet) AnimatorInflater.loadAnimator(getContext(), R.animator.card_flip_in);
    }

    // Ajusta la distancia de la cámara para la animación 3D de la carta
    private void changeCameraDistance() {
        float distance = 8000;
        float scale = getResources().getDisplayMetrics().density * distance;
        cardContainer.setCameraDistance(scale);
    }

    // Realiza la animación de giro de la carta, mostrando el frente o la parte trasera
    @SuppressLint("ResourceType")
    private void flipCard() {
        if (!mIsBackVisible) {
            mSetRightOut.setTarget(imageCartaFront);
            textViewPistaCartaAnfitrion.setVisibility(View.GONE);
            mSetLeftIn.setTarget(imageCartaBack);
            mSetRightOut.start();
            mSetLeftIn.start();
            handler.postDelayed(() -> {
                imageCartaFront.setVisibility(View.GONE);
                textViewPistaCartaAnfitrion.setVisibility(View.GONE);
                imageCartaBack.setVisibility(View.VISIBLE);
            }, mSetRightOut.getDuration());

            mIsBackVisible = true;
            buttonFlipCard.setImageResource(R.drawable.btn_ver_pista);
        } else {
            mSetRightOut.setTarget(imageCartaBack);
            mSetLeftIn.setTarget(imageCartaFront);
            mSetRightOut.start();
            mSetLeftIn.start();
            handler.postDelayed(() -> {
                imageCartaBack.setVisibility(View.GONE);
                imageCartaFront.setVisibility(View.VISIBLE);
                textViewPistaCartaAnfitrion.setVisibility(View.VISIBLE);
            }, mSetRightOut.getDuration());

            mIsBackVisible = false;
            buttonFlipCard.setImageResource(R.drawable.btn_ver_historia);


        }
    }

    // Se llama cuando la vista del fragmento va a ser destruida; desregistra el BroadcastReceiver
    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (mMessageReceiver != null) {
            LocalBroadcastManager.getInstance(getContext()).unregisterReceiver(mMessageReceiver);
            Log.d(TAG, "BroadcastReceiver de Sala_Juego_Anfitrion desregistrado.");
        }
    }

    // Se llama cuando el fragmento se desvincula de su actividad. Cierra la BD y el ExecutorService
    @Override
    public void onDetach() {
        super.onDetach();
        mListener = null;
        if (dbHelper != null) {
            dbHelper.close();
            Log.d(TAG, "Conexión a la base de datos cerrada en onDetach.");
        }
        if (gameExecutor != null && !gameExecutor.isShutdown()) {
            gameExecutor.shutdownNow();
            Log.d(TAG, "Game Executor Service shutdown.");
        }
    }

    /**
     * Se llama cuando el fragmento se adjunta a su actividad. Establece el listener de interacción.
     * @param context El contexto de la actividad.
     */
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnFragmentInteractionListener) {
            mListener = (OnFragmentInteractionListener) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement OnFragmentInteractionListener");
        }
    }

    // Clase interna que representa una pregunta enviada por un jugador
    private static class Pregunta {
        private String nombreJugador;
        private String jugadorAddress;
        private String preguntaTexto;
        private String respuestaAnfitrion;

        /**
         * Constructor: Crea una nueva instancia de Pregunta.
         * @param nombreJugador Nombre del jugador.
         * @param jugadorAddress Dirección del jugador.
         * @param preguntaTexto Texto de la pregunta.
         */
        public Pregunta(String nombreJugador, String jugadorAddress, String preguntaTexto) {
            this.nombreJugador = nombreJugador;
            this.jugadorAddress = jugadorAddress;
            this.preguntaTexto = preguntaTexto;
        }

        public String getNombreJugador() {
            return nombreJugador;
        }

        public String getJugadorAddress() {
            return jugadorAddress;
        }

        public String getPreguntaTexto() {
            return preguntaTexto;
        }

        public String getRespuestaAnfitrion() {
            return respuestaAnfitrion;
        }

        public void setRespuestaAnfitrion(String respuestaAnfitrion) {
            this.respuestaAnfitrion = respuestaAnfitrion;
        }
    }

    // Adaptador para el RecyclerView que muestra la lista de preguntas recibidas
    private class PreguntasAdapter extends RecyclerView.Adapter<PreguntasAdapter.PreguntaViewHolder> {

        private Context context;
        private List<Pregunta> preguntasList;

        /**
         * Constructor: Inicializa el adaptador.
         * @param context Contexto.
         * @param preguntasList Lista de preguntas.
         */
        public PreguntasAdapter(Context context, List<Pregunta> preguntasList) {
            this.context = context;
            this.preguntasList = preguntasList;
        }

        /**
         * Crea nuevas vistas de elementos (ViewHolder) para el RecyclerView.
         * @param parent El ViewGroup en el que se inflará la nueva vista.
         * @param viewType El tipo de vista del nuevo elemento.
         * @return Un nuevo PreguntaViewHolder.
         */
        @NonNull
        @Override
        public PreguntaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_pregunta_recibida, parent, false);
            return new PreguntaViewHolder(view);
        }

        /**
         * Une los datos de una pregunta a la vista del ViewHolder.
         * @param holder El ViewHolder a actualizar.
         * @param position La posición del elemento en la lista.
         */
        @Override
        public void onBindViewHolder(@NonNull PreguntaViewHolder holder, int position) {
            Pregunta pregunta = preguntasList.get(position);
            holder.textViewNombreJugador.setText(pregunta.getNombreJugador() + " preguntó:");
            holder.textViewPregunta.setText(pregunta.getPreguntaTexto());

            if (pregunta.getRespuestaAnfitrion() != null && !pregunta.getRespuestaAnfitrion().isEmpty()) {
                holder.textViewRespuestaAnfitrion.setVisibility(View.VISIBLE);
                holder.textViewRespuestaAnfitrion.setText("Respuesta: " + pregunta.getRespuestaAnfitrion());

                int color;
                if (pregunta.getRespuestaAnfitrion().equalsIgnoreCase("Sí") || pregunta.getRespuestaAnfitrion().equalsIgnoreCase("Correcta")) {
                    color = Color.parseColor("#4CAF50");
                } else if (pregunta.getRespuestaAnfitrion().equalsIgnoreCase("No") || pregunta.getRespuestaAnfitrion().equalsIgnoreCase("Incorrecta")) {
                    color = Color.parseColor("#F44336");
                } else if (pregunta.getRespuestaAnfitrion().startsWith("PISTA:")) {
                    color = Color.parseColor("#FFC107");
                } else {
                    color = Color.parseColor("#808080");
                }
                holder.textViewRespuestaAnfitrion.setTextColor(color);
            } else {
                holder.textViewRespuestaAnfitrion.setVisibility(View.GONE);
            }
        }

        /**
         * Retorna el número total de elementos en la lista de preguntas.
         * @return Número de preguntas.
         */
        @Override
        public int getItemCount() {
            return preguntasList.size();
        }

        // Clase ViewHolder para los elementos individuales de la lista de preguntas
        public class PreguntaViewHolder extends RecyclerView.ViewHolder {
            TextView textViewNombreJugador;
            TextView textViewPregunta;
            TextView textViewRespuestaAnfitrion;

            /**
             * Constructor: Inicializa las vistas del elemento de la lista y su listener de click.
             * @param itemView La vista del elemento individual.
             */
            public PreguntaViewHolder(@NonNull View itemView) {
                super(itemView);
                textViewNombreJugador = itemView.findViewById(R.id.textViewNombreJugador);
                textViewPregunta = itemView.findViewById(R.id.textViewPregunta);
                textViewRespuestaAnfitrion = itemView.findViewById(R.id.textViewRespuestaAnfitrion);

                itemView.setOnClickListener(v -> {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        Pregunta preguntaSeleccionada = preguntasList.get(position);
                        if (preguntaSeleccionada.getRespuestaAnfitrion() == null || preguntaSeleccionada.getRespuestaAnfitrion().isEmpty()) {
                            preguntaActivaParaResponder = preguntaSeleccionada;
                            mostrarBotonesRespuesta();
                            Toast.makeText(context, "Seleccionada pregunta de " + preguntaSeleccionada.getNombreJugador(), Toast.LENGTH_SHORT).show();
                        } else {
                            preguntaActivaParaResponder = null;
                            hideResponseButtons();
                            Toast.makeText(context, "Esta pregunta ya ha sido respondida.", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        }
    }
}