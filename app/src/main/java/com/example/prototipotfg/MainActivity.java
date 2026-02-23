package com.example.prototipotfg;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

/**
 * Controlador central para la navegación entre los diferentes fragments del juego. Implementa interfaces de comunicación de todos los
 * fragments para manejar las interacciones del usuario y los eventos del juego.
 */

public class MainActivity extends AppCompatActivity implements
        Pantalla_inicio.OnFragmentInteractionListener,
        Pantalla_CrearUnirse.OnFragmentInteractionListener,
        Pantalla_Crear.OnFragmentInteractionListener,
        Pantalla_Unirse.OnFragmentInteractionListener,
        SalaAnfitrion.OnFragmentInteractionListener,
        Pantalla_espera.OnFragmentInteractionListener,
        Sala_Juego_Anfitrion.OnFragmentInteractionListener,
        Sala_Juego_Jugador.OnFragmentInteractionListener {

    private static final String TAG = "MainActivity";

    /**
     * Se llama cuando la actividad es creada por primera vez. Configura la UI y carga el fragmento inicial.
     * @param savedInstanceState Si la actividad se está recreando, este es el estado guardado.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        if (savedInstanceState == null) {
            loadFragment(new Pantalla_inicio(), false);
        }
    }

    /**
     * Carga un fragmento en el contenedor principal de la actividad.
     * @param fragment El fragmento a cargar.
     * @param addToBackStack Si es 'true', el fragmento se añade a la pila de retroceso.
     */
    public void loadFragment(Fragment fragment, boolean addToBackStack) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
        fragmentTransaction.replace(R.id.fragment_container, fragment);
        if (addToBackStack) {
            fragmentTransaction.addToBackStack(null);
        }
        fragmentTransaction.commit();
        Log.d(TAG, "Fragment loaded: " + fragment.getClass().getSimpleName() + ", BackStack: " + addToBackStack);
    }


    // Pantalla_inicio
    @Override
    public void onStartGameClicked() {
        loadFragment(new Pantalla_CrearUnirse(), true);
    }

    @Override
    public void onInstructionsClicked() {
        loadFragment(new Pantalla_Instrucciones(), true);
    }

    // Pantalla_CrearUnirse
    @Override
    public void onCreateRoomClicked() {
        loadFragment(new Pantalla_Crear(), true);
    }

    @Override
    public void onJoinRoomClicked() {
        loadFragment(new Pantalla_Unirse(), true);
    }

    /**
     * Se llama cuando la sala de anfitrión ha sido creada exitosamente.
     * @param idPartida ID de la nueva partida.
     * @param nombreAnfitrion Nombre del anfitrión.
     * @param idAnfitrion ID del anfitrión en la BD.
     * @param cartaSeleccionadaId ID de la carta seleccionada.
     * @param tituloCarta Título de la carta.
     * @param pistaCarta Pista de la carta.
     */
    @Override
    public void onHostRoomCreated(int idPartida, String nombreAnfitrion, int idAnfitrion, int cartaSeleccionadaId, String tituloCarta, String pistaCarta) {
        SalaAnfitrion salaAnfitrionFragment = SalaAnfitrion.newInstance(idPartida, nombreAnfitrion, idAnfitrion, cartaSeleccionadaId, tituloCarta, pistaCarta);
        loadFragment(salaAnfitrionFragment, true);
        Log.d(TAG, "Host Room Created, loading SalaAnfitrion.");
    }

    /**
     * Se llama cuando un jugador se ha unido a una partida exitosamente.
     * @param nombreAnfitrion Nombre del anfitrión de la partida.
     * @param nombreJugador Nombre del jugador.
     * @param tituloCarta Título de la carta de la partida.
     * @param pistaCarta Pista de la carta de la partida.
     * @param idJugadorBD ID del jugador en la BD.
     */
    @Override
    public void onPlayerJoinedGame(String nombreAnfitrion, String nombreJugador, String tituloCarta, String pistaCarta, int idJugadorBD) {
        Pantalla_espera pantallaEsperaFragment = Pantalla_espera.newInstance(nombreJugador, idJugadorBD);
        loadFragment(pantallaEsperaFragment, true);
        Log.d(TAG, "Player Joined Game, loading Pantalla_espera.");
    }

    /**
     * Se llama cuando el anfitrión ha iniciado la partida.
     * @param idPartida ID de la partida.
     * @param nombreAnfitrion Nombre del anfitrión.
     * @param idAnfitrion ID del anfitrión en la BD.
     * @param cartaId ID de la carta seleccionada.
     * @param tituloCarta Título de la carta.
     * @param pistaCarta Pista de la carta.
     */
    @Override
    public void onGameStartedAsHost(int idPartida, String nombreAnfitrion, int idAnfitrion, int cartaId, String tituloCarta, String pistaCarta) {
        Sala_Juego_Anfitrion salaJuegoAnfitrionFragment = Sala_Juego_Anfitrion.newInstance(idPartida, nombreAnfitrion, idAnfitrion, cartaId, tituloCarta, pistaCarta);
        loadFragment(salaJuegoAnfitrionFragment, true);
        Log.d(TAG, "Game Started as Host, loading Sala_Juego_Anfitrion.");
    }

    @Override
    public void onHostRoomClosed() {
        Toast.makeText(this, "Sala de anfitrión cerrada.", Toast.LENGTH_SHORT).show();
        getSupportFragmentManager().popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        loadFragment(new Pantalla_inicio(), false);
    }

    /**
     * Se llama cuando el juego ha comenzado para un jugador.
     * @param nombreAnfitrion Nombre del anfitrión.
     * @param nombreJugador Nombre del jugador.
     * @param tituloCarta Título de la carta.
     * @param pistaCarta Pista de la carta.
     * @param idJugadorBD ID del jugador en la BD.
     */
    @Override
    public void onGameStartedAsPlayer(String nombreAnfitrion, String nombreJugador, String tituloCarta, String pistaCarta, int idJugadorBD) {
        Sala_Juego_Jugador salaJuegoJugadorFragment = Sala_Juego_Jugador.newInstance(nombreJugador, tituloCarta, pistaCarta, idJugadorBD);
        loadFragment(salaJuegoJugadorFragment, true);
        Log.d(TAG, "Game Started as Player, loading Sala_Juego_Jugador.");
    }

    // Sala_Juego_Anfitrion
    @Override
    public void onHostGameFinished() {
        Toast.makeText(this, "Partida finalizada por el anfitrión.", Toast.LENGTH_SHORT).show();
        BluetoothServerManager.getInstance(getApplicationContext()).stopServer();
        getSupportFragmentManager().popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        loadFragment(new Pantalla_inicio(), false);
    }

    // Sala_Juego_Jugador
    @Override
    public void onPlayerGameFinished() {
        Toast.makeText(this, "Partida finalizada. Desconectado del anfitrión.", Toast.LENGTH_SHORT).show();
        BluetoothClientManager.getInstance(getApplicationContext()).disconnectClient();
        BluetoothClientManager.clearCurrentHostGameName();
        getSupportFragmentManager().popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        loadFragment(new Pantalla_inicio(), false);
    }

    /**
     * Se llama cuando un jugador quiere proponer una solución.
     * @param playerName Nombre del jugador que propone la solución.
     * @param playerAddress Dirección Bluetooth del jugador.
     * @param proposedSolution La solución propuesta por el jugador.
     */
    @Override
    public void onPlayerWantsToResolve(String playerName, String playerAddress, String proposedSolution) {
        Log.d(TAG, "Jugador " + playerName + " quiere resolver con: " + proposedSolution);
        Toast.makeText(this, playerName + " propone: " + proposedSolution, Toast.LENGTH_LONG).show();

        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (currentFragment instanceof Sala_Juego_Anfitrion) {
            ((Sala_Juego_Anfitrion) currentFragment).handlePlayerSolutionProposal(playerName, playerAddress, proposedSolution);
        } else {
            Log.e(TAG, "Sala_Juego_Anfitrion no es el fragmento activo para manejar la resolución.");
            Toast.makeText(this, "El anfitrión no está en la sala de juego para ver tu propuesta.", Toast.LENGTH_LONG).show();
        }
    }
}