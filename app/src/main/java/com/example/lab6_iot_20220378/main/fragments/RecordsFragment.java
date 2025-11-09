package com.example.lab6_iot_20220378.main.fragments;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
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

public class RecordsFragment extends Fragment {

    private RecyclerView recyclerRecords;
    private FloatingActionButton fabAdd;
    private Spinner spFilterVehicle;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private ArrayList<Map<String, Object>> recordList;
    private ArrayList<String> vehicleNames;
    private RecordAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_records, container, false);

        recyclerRecords = v.findViewById(R.id.recyclerRecords);
        fabAdd = v.findViewById(R.id.fabAddRecord);
        spFilterVehicle = v.findViewById(R.id.spFilterVehicle);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        recordList = new ArrayList<>();
        vehicleNames = new ArrayList<>();

        recyclerRecords.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new RecordAdapter(recordList);
        recyclerRecords.setAdapter(adapter);

        loadVehiclesForFilter();
        loadRecords(null);

        fabAdd.setOnClickListener(v1 -> showAddDialog(null, -1));

        spFilterVehicle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = position == 0 ? null : vehicleNames.get(position);
                loadRecords(selected);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        return v;
    }

    private void loadVehiclesForFilter() {
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("vehicles").whereEqualTo("userId", uid)
                .get().addOnSuccessListener(query -> {
                    vehicleNames.clear();
                    vehicleNames.add("Todos los vehículos");
                    for (DocumentSnapshot doc : query) {
                        String name = doc.getString("nickname");
                        vehicleNames.add(name);
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                            android.R.layout.simple_spinner_dropdown_item, vehicleNames);
                    spFilterVehicle.setAdapter(adapter);
                });
    }

    private void loadRecords(String vehicleFilter) {
        String uid = mAuth.getCurrentUser().getUid();
        CollectionReference ref = db.collection("fuel_records");
        Query q = ref.whereEqualTo("userId", uid);
        if (vehicleFilter != null) q = q.whereEqualTo("vehicle", vehicleFilter);
        q.orderBy("date", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    recordList.clear();
                    for (DocumentSnapshot doc : snap) {
                        Map<String, Object> data = doc.getData();
                        data.put("id", doc.getId());
                        recordList.add(data);
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void showAddDialog(Map<String, Object> existing, int pos) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_record, null);

        Spinner spVehicle = dialogView.findViewById(R.id.spVehicle);
        EditText etDate = dialogView.findViewById(R.id.etDate);
        EditText etLiters = dialogView.findViewById(R.id.etLiters);
        EditText etKm = dialogView.findViewById(R.id.etKm);
        EditText etPrice = dialogView.findViewById(R.id.etPrice);
        Spinner spFuelType = dialogView.findViewById(R.id.spFuelType);

        ArrayAdapter<String> fuelAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Gasolina", "GLP", "GNV"});
        spFuelType.setAdapter(fuelAdapter);

        loadVehiclesIntoSpinner(spVehicle);

        etDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(getContext(), (view, year, month, day) ->
                    etDate.setText(year + "-" + (month + 1) + "-" + day),
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        if (existing != null) {
            spVehicle.setSelection(vehicleNames.indexOf(existing.get("vehicle")));
            etDate.setText((String) existing.get("date"));
            etLiters.setText(existing.get("liters").toString());
            etKm.setText(existing.get("km").toString());
            etPrice.setText(existing.get("price").toString());
            spFuelType.setSelection(fuelAdapter.getPosition(existing.get("fuelType").toString()));
        }

        new AlertDialog.Builder(getContext())
                .setTitle(existing == null ? "Registrar carga" : "Editar registro")
                .setView(dialogView)
                .setPositiveButton(existing == null ? "Guardar" : "Actualizar", (dialog, which) -> {
                    String vehicle = spVehicle.getSelectedItem().toString();
                    String date = etDate.getText().toString().trim();
                    String litersStr = etLiters.getText().toString().trim();
                    String kmStr = etKm.getText().toString().trim();
                    String priceStr = etPrice.getText().toString().trim();
                    String fuelType = spFuelType.getSelectedItem().toString();

                    if (TextUtils.isEmpty(vehicle) || TextUtils.isEmpty(date) ||
                            TextUtils.isEmpty(litersStr) || TextUtils.isEmpty(kmStr) || TextUtils.isEmpty(priceStr)) {
                        Toast.makeText(getContext(), "Complete todos los campos", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double liters = Double.parseDouble(litersStr);
                    double price = Double.parseDouble(priceStr);
                    double km = Double.parseDouble(kmStr);

                    // Validar kilometraje
                    checkKilometrajeAndSave(existing, vehicle, date, liters, km, price, fuelType);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void checkKilometrajeAndSave(Map<String, Object> existing, String vehicle, String date,
                                         double liters, double km, double price, String fuelType) {
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("fuel_records")
                .whereEqualTo("vehicle", vehicle)
                .whereEqualTo("userId", uid)
                .orderBy("km", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .addOnSuccessListener(qs -> {
                    double lastKm = qs.isEmpty() ? 0 : qs.getDocuments().get(0).getDouble("km");
                    if (km <= lastKm) {
                        Toast.makeText(getContext(),
                                "El kilometraje debe ser mayor al último registrado (" + lastKm + " km)",
                                Toast.LENGTH_LONG).show();
                    } else {
                        saveRecord(existing, vehicle, date, liters, km, price, fuelType);
                    }
                });
    }

    private void saveRecord(Map<String, Object> existing, String vehicle, String date,
                            double liters, double km, double price, String fuelType) {
        Map<String, Object> record = new HashMap<>();
        record.put("recordId", generateRecordId());
        record.put("vehicle", vehicle);
        record.put("date", date);
        record.put("liters", liters);
        record.put("km", km);
        record.put("price", price);
        record.put("fuelType", fuelType);
        record.put("userId", mAuth.getCurrentUser().getUid());

        if (existing == null) {
            db.collection("fuel_records").add(record);
        } else {
            db.collection("fuel_records").document(existing.get("id").toString()).set(record);
        }
    }

    private String generateRecordId() {
        Random random = new Random();
        return String.format("%05d", random.nextInt(99999));
    }

    private void loadVehiclesIntoSpinner(Spinner spinner) {
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("vehicles").whereEqualTo("userId", uid).get()
                .addOnSuccessListener(q -> {
                    List<String> names = new ArrayList<>();
                    for (DocumentSnapshot d : q) names.add(d.getString("nickname"));
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                            android.R.layout.simple_spinner_dropdown_item, names);
                    spinner.setAdapter(adapter);
                });
    }

    // --- Adaptader ---
    class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.ViewHolder> {
        ArrayList<Map<String, Object>> list;
        RecordAdapter(ArrayList<Map<String, Object>> list) { this.list = list; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_record, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
            Map<String, Object> item = list.get(pos);
            h.tvVehicle.setText(item.get("vehicle").toString());
            h.tvDate.setText("Fecha: " + item.get("date"));
            h.tvKm.setText("Km: " + item.get("km"));
            h.tvLiters.setText("Litros: " + item.get("liters"));
            h.tvPrice.setText("Precio: S/ " + item.get("price"));
            h.tvFuelType.setText("Combustible: " + item.get("fuelType"));

            h.btnEdit.setOnClickListener(v -> showAddDialog(item, pos));
            h.btnDelete.setOnClickListener(v -> new AlertDialog.Builder(getContext())
                    .setMessage("¿Eliminar este registro?")
                    .setPositiveButton("Sí", (dialog, w) -> {
                        db.collection("fuel_records").document(item.get("id").toString()).delete();
                    })
                    .setNegativeButton("No", null)
                    .show());
        }

        @Override
        public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvVehicle, tvDate, tvKm, tvLiters, tvPrice, tvFuelType;
            ImageButton btnEdit, btnDelete;
            ViewHolder(View itemView) {
                super(itemView);
                tvVehicle = itemView.findViewById(R.id.tvVehicle);
                tvDate = itemView.findViewById(R.id.tvDate);
                tvKm = itemView.findViewById(R.id.tvKm);
                tvLiters = itemView.findViewById(R.id.tvLiters);
                tvPrice = itemView.findViewById(R.id.tvPrice);
                tvFuelType = itemView.findViewById(R.id.tvFuelType);
                btnEdit = itemView.findViewById(R.id.btnEdit);
                btnDelete = itemView.findViewById(R.id.btnDelete);
            }
        }
    }
}
