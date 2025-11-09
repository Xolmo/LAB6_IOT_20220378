package com.example.lab6_iot_20220378.main.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.lab6_iot_20220378.R;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.text.SimpleDateFormat;
import java.util.*;

public class SummaryFragment extends Fragment {

    private BarChart barChart;
    private PieChart pieChart;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_summary, container, false);

        barChart = v.findViewById(R.id.barChart);
        pieChart = v.findViewById(R.id.pieChart);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        loadCharts();

        return v;
    }

    private void loadCharts() {
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("fuel_records")
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener(query -> {
                    Map<String, Float> litrosPorMes = new HashMap<>();
                    Map<String, Float> consumoPorTipo = new HashMap<>();

                    SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    SimpleDateFormat sdfMes = new SimpleDateFormat("MMM", Locale.getDefault());

                    for (DocumentSnapshot d : query) {
                        try {
                            String dateStr = d.getString("date");
                            Date date = sdfInput.parse(dateStr);
                            String mes = sdfMes.format(date);
                            float litros = Float.parseFloat(d.get("liters").toString());
                            String tipo = d.getString("fuelType");

                            // Agrupar por mes
                            litrosPorMes.put(mes, litrosPorMes.getOrDefault(mes, 0f) + litros);

                            // Agrupar por tipo
                            consumoPorTipo.put(tipo, consumoPorTipo.getOrDefault(tipo, 0f) + litros);

                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    setupBarChart(litrosPorMes);
                    setupPieChart(consumoPorTipo);
                });
    }

    private void setupBarChart(Map<String, Float> data) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>(data.keySet());
        Collections.sort(labels);

        for (int i = 0; i < labels.size(); i++) {
            entries.add(new BarEntry(i, data.get(labels.get(i))));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Litros por mes");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.BLACK);

        BarData barData = new BarData(dataSet);
        barChart.setData(barData);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.getXAxis().setGranularity(1f);
        barChart.getXAxis().setTextSize(12f);
        barChart.getDescription().setText("");
        barChart.animateY(1000);
        barChart.invalidate();
    }

    private void setupPieChart(Map<String, Float> data) {
        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Float> entry : data.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        PieDataSet dataSet = new PieDataSet(entries, "Consumo por tipo de combustible");
        dataSet.setColors(ColorTemplate.COLORFUL_COLORS);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);

        PieData pieData = new PieData(dataSet);
        pieChart.setData(pieData);

        pieChart.setUsePercentValues(true);
        Description desc = new Description();
        desc.setText("");
        pieChart.setDescription(desc);

        pieChart.setCenterText("Tipos de Combustible");
        pieChart.setCenterTextSize(14f);
        pieChart.animateY(1000);
        pieChart.invalidate();
    }
}
