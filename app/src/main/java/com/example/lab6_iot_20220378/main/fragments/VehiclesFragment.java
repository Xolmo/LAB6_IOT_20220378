package com.example.lab6_iot_20220378.main.fragments;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.lab6_iot_20220378.R;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class VehiclesFragment extends Fragment {

    private RecyclerView recyclerView;
    private FloatingActionButton fabAdd;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private ArrayList<Map<String, Object>> vehicleList;
    private VehicleAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_vehicles, container, false);

        recyclerView = view.findViewById(R.id.recyclerVehicles);
        fabAdd = view.findViewById(R.id.fabAddVehicle);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        vehicleList = new ArrayList<>();

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new VehicleAdapter(vehicleList);
        recyclerView.setAdapter(adapter);

        loadVehicles();

        fabAdd.setOnClickListener(v -> showAddDialog(null, -1));

        return view;
    }

    private void loadVehicles() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        db.collection("vehicles")
                .whereEqualTo("userId", uid)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    vehicleList.clear();
                    for (DocumentSnapshot doc : snapshots) {
                        Map<String, Object> data = doc.getData();
                        data.put("id", doc.getId());
                        vehicleList.add(data);
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void showAddDialog(Map<String, Object> existing, int position) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_vehicle, null);
        EditText etNickname = dialogView.findViewById(R.id.etNickname);
        EditText etPlate = dialogView.findViewById(R.id.etPlate);
        EditText etBrand = dialogView.findViewById(R.id.etBrand);
        EditText etYear = dialogView.findViewById(R.id.etYear);
        EditText etRevision = dialogView.findViewById(R.id.etRevisionDate);

        if (existing != null) {
            etNickname.setText((String) existing.get("nickname"));
            etPlate.setText((String) existing.get("plate"));
            etBrand.setText((String) existing.get("brandModel"));
            etYear.setText((String) existing.get("year"));
            etRevision.setText((String) existing.get("revisionDate"));
        }

        new AlertDialog.Builder(getContext())
                .setTitle(existing == null ? "Registrar vehículo" : "Editar vehículo")
                .setView(dialogView)
                .setPositiveButton(existing == null ? "Guardar" : "Actualizar", (dialog, which) -> {
                    String nickname = etNickname.getText().toString().trim();
                    String plate = etPlate.getText().toString().trim();
                    String brand = etBrand.getText().toString().trim();
                    String year = etYear.getText().toString().trim();
                    String revision = etRevision.getText().toString().trim();

                    if (TextUtils.isEmpty(nickname) || TextUtils.isEmpty(plate)) {
                        Toast.makeText(getContext(), "Complete los campos obligatorios", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> vehicle = new HashMap<>();
                    vehicle.put("nickname", nickname);
                    vehicle.put("plate", plate);
                    vehicle.put("brandModel", brand);
                    vehicle.put("year", year);
                    vehicle.put("revisionDate", revision);
                    vehicle.put("userId", mAuth.getCurrentUser().getUid());

                    if (existing == null) {
                        db.collection("vehicles").add(vehicle);
                    } else {
                        db.collection("vehicles").document(existing.get("id").toString()).set(vehicle);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // --- Adaptader interno ---
    class VehicleAdapter extends RecyclerView.Adapter<VehicleAdapter.ViewHolder> {

        ArrayList<Map<String, Object>> list;

        VehicleAdapter(ArrayList<Map<String, Object>> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_vehicle, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = list.get(position);
            holder.tvName.setText(item.get("nickname") + " (" + item.get("plate") + ")");
            holder.tvBrand.setText(item.get("brandModel") + " - " + item.get("year"));
            holder.tvRevision.setText("Última revisión: " + item.get("revisionDate"));

            holder.btnEdit.setOnClickListener(v -> showAddDialog(item, position));
            holder.btnDelete.setOnClickListener(v -> {
                new AlertDialog.Builder(getContext())
                        .setMessage("¿Eliminar este vehículo?")
                        .setPositiveButton("Sí", (dialog, which) -> {
                            db.collection("vehicles").document(item.get("id").toString()).delete();
                        })
                        .setNegativeButton("No", null)
                        .show();
            });
            holder.itemView.setOnClickListener(v -> showVehicleQR(item));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvBrand, tvRevision;
            ImageButton btnEdit, btnDelete;

            ViewHolder(View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvVehicleName);
                tvBrand = itemView.findViewById(R.id.tvBrand);
                tvRevision = itemView.findViewById(R.id.tvRevision);
                btnEdit = itemView.findViewById(R.id.btnEdit);
                btnDelete = itemView.findViewById(R.id.btnDelete);
            }
        }
    }
    //LLM: ChatGPT 5
    //Prompt: Ahora agrega esto al VehicleFragment:Cada vez que se vaya a realizar una Revisión Técnica Vehicular,
    // la aplicación deberá generar un código QR que contenga información clave del vehículo seleccionado. Requisitos:
    // • El código QR debe representar: o Placa del vehículo o Último kilometraje registrado o Fecha de última revisión técnica
    // • La generación del QR debe realizarse dinámicamente al seleccionar el vehículo desde la sección “Mis Vehículos”
    // • El QR solo debe mostrarse en pantalla
    private void showVehicleQR(Map<String, Object> vehicle) {
        String nickname = safeString(vehicle.get("nickname"));
        String plate = safeString(vehicle.get("plate"));
        String revisionDate = safeString(vehicle.get("revisionDate"));

        String uid = mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : null;
        if (uid == null) {
            Toast.makeText(getContext(), "Sesión no iniciada", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("fuel_records")
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener(query -> {
                    double lastKm = 0;
                    String vehicleMatch = nickname;

                    for (DocumentSnapshot doc : query) {
                        Object vehField = doc.get("vehicle");
                        if (vehField != null && vehField.toString().equalsIgnoreCase(vehicleMatch)) {
                            Double kmValue = doc.getDouble("km");
                            if (kmValue != null && kmValue > lastKm) {
                                lastKm = kmValue;
                            }
                        }
                    }

                    String qrData = "VEHÍCULO: " + nickname +
                            "\nPlaca: " + plate +
                            "\nÚltimo kilometraje: " + (lastKm > 0 ? lastKm + " km" : "No disponible") +
                            "\nÚltima revisión: " + (revisionDate.isEmpty() ? "No registrada" : revisionDate);

                    generateAndShowQR(nickname, qrData);

                })
                .addOnFailureListener(e -> {
                    e.printStackTrace();
                    Toast.makeText(getContext(), "Error al obtener kilometraje", Toast.LENGTH_SHORT).show();
                });
    }

    private String safeString(Object obj) {
        return obj != null ? obj.toString().trim() : "";
    }

    private void generateAndShowQR(String title, String data) {
        try {
            com.journeyapps.barcodescanner.BarcodeEncoder encoder = new com.journeyapps.barcodescanner.BarcodeEncoder();
            Bitmap bitmap = encoder.encodeBitmap(data, com.google.zxing.BarcodeFormat.QR_CODE, 700, 700);

            ImageView imageView = new ImageView(getContext());
            imageView.setImageBitmap(bitmap);
            imageView.setPadding(32, 32, 32, 32);

            new AlertDialog.Builder(getContext())
                    .setTitle("Código QR - " + title)
                    .setMessage("Escanea este código para ver la información del vehículo.")
                    .setView(imageView)
                    .setPositiveButton("Cerrar", null)
                    .show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Error al generar QR", Toast.LENGTH_SHORT).show();
        }
    }


}
