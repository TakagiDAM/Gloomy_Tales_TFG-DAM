package com.example.prototipotfg;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

public class Pantalla_CrearUnirse extends Fragment {

    ImageButton btnCrearSala;
    ImageButton btnUnirseSala;

    private static final int REQUEST_BLUETOOTH_PERMISSIONS = 1;

    private String[] bluetoothPermissions = new String[]{
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT
    };

    public interface OnFragmentInteractionListener {
        void onCreateRoomClicked();
        void onJoinRoomClicked();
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
        View view = inflater.inflate(R.layout.activity_pantalla_crear_unirse, container, false);

        btnCrearSala = view.findViewById(R.id.btnCrearSala);
        btnUnirseSala = view.findViewById(R.id.btnUnirseSala);

        btnCrearSala.setEnabled(false);
        btnUnirseSala.setEnabled(false);

        checkAndRequestBluetoothPermissions();

        btnCrearSala.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mListener != null) {
                    mListener.onCreateRoomClicked();
                }
            }
        });

        btnUnirseSala.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mListener != null) {
                    mListener.onJoinRoomClicked();
                }
            }
        });

        return view;
    }

    private void checkAndRequestBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            boolean allPermissionsGranted = true;
            for (String permission : bluetoothPermissions) {
                if (ContextCompat.checkSelfPermission(getContext(), permission) != PackageManager.PERMISSION_GRANTED) {
                    allPermissionsGranted = false;
                    break;
                }
            }

            if (allPermissionsGranted) {
                enableBluetoothButtons();
            } else {
                requestPermissions(bluetoothPermissions, REQUEST_BLUETOOTH_PERMISSIONS);
            }
        } else {
            if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_BLUETOOTH_PERMISSIONS);
            } else {
                Toast.makeText(getContext(), "Permisos de Bluetooth y Ubicación concedidos.", Toast.LENGTH_SHORT).show();
                enableBluetoothButtons();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_BLUETOOTH_PERMISSIONS) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }

            if (allGranted) {
                Toast.makeText(getContext(), "Permisos de Bluetooth concedidos.", Toast.LENGTH_SHORT).show();
                enableBluetoothButtons();
            } else {
                Toast.makeText(getContext(), "Se requieren permisos de Bluetooth para usar esta aplicación.", Toast.LENGTH_LONG).show();
                disableBluetoothButtons();
            }
        }
    }

    private void enableBluetoothButtons() {
        if (btnCrearSala != null) btnCrearSala.setEnabled(true);
        if (btnUnirseSala != null) btnUnirseSala.setEnabled(true);
    }

    private void disableBluetoothButtons() {
        if (btnCrearSala != null) btnCrearSala.setEnabled(false);
        if (btnUnirseSala != null) btnUnirseSala.setEnabled(false);
    }

    @Override
    public void onDetach() {
        super.onDetach();
        mListener = null;
    }
}