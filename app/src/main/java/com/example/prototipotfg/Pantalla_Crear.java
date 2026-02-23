package com.example.prototipotfg;

import android.content.Context;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

public class Pantalla_Crear extends Fragment {

    private GestorBD dbHelper;
    private Spinner spinnerCartas;
    private List<Carta> listaCartas;
    private ImageView imageCarta;
    private TextView textPista;
    private EditText editTextNombreAnfitrion;

    private int idCartaSeleccionada = -1;
    private String tituloCartaSeleccionada = "";
    private String pistaCartaSeleccionada = "";

    public interface OnFragmentInteractionListener {
        void onHostRoomCreated(int idPartida, String nombreAnfitrion, int idAnfitrion, int cartaSeleccionadaId, String tituloCarta, String pistaCarta);
    }

    private OnFragmentInteractionListener mListener;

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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_pantalla_crear, container, false);

        spinnerCartas = view.findViewById(R.id.spinnerCartas);
        imageCarta = view.findViewById(R.id.imageCarta);
        textPista = view.findViewById(R.id.textViewPistaCarta);
        editTextNombreAnfitrion = view.findViewById(R.id.etUsuario);

        dbHelper = new GestorBD(getContext()); // Use getContext()

        listaCartas = new ArrayList<>();
        listaCartas.add(new Carta(-1, "Aleatoria", "Se seleccionará una carta al azar al iniciar la partida.", ""));

        cargarCartasDesdeBD();

        ArrayAdapter<Carta> adapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_spinner_item, listaCartas);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCartas.setAdapter(adapter);

        spinnerCartas.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Carta seleccionada = listaCartas.get(position);
                if (seleccionada.getId() == -1) {
                    imageCarta.setVisibility(View.GONE);
                    textPista.setText("Pista: " + seleccionada.getPista());
                    idCartaSeleccionada = -1;
                    tituloCartaSeleccionada = seleccionada.getTitulo();
                    pistaCartaSeleccionada = seleccionada.getPista();
                } else {
                    imageCarta.setVisibility(View.VISIBLE);
                    textPista.setText("Pista: " + seleccionada.getPista());
                    idCartaSeleccionada = seleccionada.getId();
                    tituloCartaSeleccionada = seleccionada.getTitulo();
                    pistaCartaSeleccionada = seleccionada.getPista();
                }
                Log.d("Pantalla_Crear", "Carta seleccionada en Spinner: ID=" + idCartaSeleccionada + ", Título=" + tituloCartaSeleccionada + ", Pista=" + pistaCartaSeleccionada);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // No hacer nada
            }
        });

        view.findViewById(R.id.btnCrear).setOnClickListener(v -> {
            String nombre = editTextNombreAnfitrion.getText().toString().trim();
            if (nombre.isEmpty()) {
                Toast.makeText(getContext(), "Por favor, introduce tu nombre de anfitrión.", Toast.LENGTH_SHORT).show();
                return;
            }

            long idAnfitrion = dbHelper.insertarUsuario(nombre, "anfitrion");
            if (idAnfitrion == -1) {
                Toast.makeText(getContext(), "Error al guardar el anfitrión.", Toast.LENGTH_SHORT).show();
                return;
            }

            int cartaFinalId = idCartaSeleccionada;
            String cartaFinalTitulo = tituloCartaSeleccionada;
            String cartaFinalPista = pistaCartaSeleccionada;

            if (cartaFinalId == -1) {
                Cursor c = null;
                try {
                    c = dbHelper.obtenerCartasAleatorias(1);
                    if (c != null && c.moveToFirst()) {
                        cartaFinalId = c.getInt(c.getColumnIndexOrThrow("id"));
                        String[] datosCartaAleatoria = dbHelper.obtenerTituloYPistaCarta(cartaFinalId);
                        if (datosCartaAleatoria != null && datosCartaAleatoria.length == 2) {
                            cartaFinalTitulo = datosCartaAleatoria[0];
                            cartaFinalPista = datosCartaAleatoria[1];
                        } else {
                            Log.e("Pantalla_Crear", "No se pudo obtener título o pista para la carta aleatoria ID: " + cartaFinalId);
                            Toast.makeText(getContext(), "Error al seleccionar carta aleatoria (datos incompletos).", Toast.LENGTH_SHORT).show();
                            if (c != null) c.close();
                            return;
                        }
                    } else {
                        Toast.makeText(getContext(), "No hay cartas disponibles para seleccionar aleatoriamente.", Toast.LENGTH_SHORT).show();
                        if (c != null) c.close();
                        return;
                    }
                } catch (Exception e) {
                    Log.e("Pantalla_Crear", "Error al seleccionar carta aleatoria desde la BD: " + e.getMessage(), e);
                    Toast.makeText(getContext(), "Error al seleccionar carta aleatoria.", Toast.LENGTH_SHORT).show();
                    return;
                } finally {
                    if (c != null) c.close();
                }
            }

            if (cartaFinalId == -1) {
                Toast.makeText(getContext(), "No se ha podido seleccionar una carta para la partida.", Toast.LENGTH_SHORT).show();
                return;
            }

            long idPartida = dbHelper.crearPartida((int) idAnfitrion, cartaFinalId);
            if (idPartida == -1) {
                Toast.makeText(getContext(), "Error al crear la partida.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (mListener != null) {
                mListener.onHostRoomCreated((int) idPartida, nombre, (int) idAnfitrion, cartaFinalId, cartaFinalTitulo, cartaFinalPista);
            }
            Log.d("Pantalla_Crear", "Iniciando SalaAnfitrion con Partida ID: " + idPartida + ", Carta ID: " + cartaFinalId + ", Título: " + cartaFinalTitulo + ", Pista: " + cartaFinalPista);
        });

        return view;
    }

    private void cargarCartasDesdeBD() {
        Cursor cursor = null;
        try {
            cursor = dbHelper.obtenerTodasLasCartas();
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    int idIndex = cursor.getColumnIndexOrThrow("id");
                    int tituloIndex = cursor.getColumnIndexOrThrow("titulo");
                    int pistaIndex = cursor.getColumnIndexOrThrow("pista");
                    int historiaIndex = cursor.getColumnIndexOrThrow("historia");

                    int id = cursor.getInt(idIndex);
                    String titulo = cursor.getString(tituloIndex);
                    String pista = cursor.getString(pistaIndex);
                    String historia = cursor.getString(historiaIndex);
                    listaCartas.add(new Carta(id, titulo, pista, historia));
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e("Pantalla_Crear", "Error al cargar cartas desde la BD: " + e.getMessage(), e);
            Toast.makeText(getContext(), "Error al cargar cartas.", Toast.LENGTH_SHORT).show();
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        mListener = null;
    }
}