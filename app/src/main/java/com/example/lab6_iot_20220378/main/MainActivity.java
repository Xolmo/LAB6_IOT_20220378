package com.example.lab6_iot_20220378.main;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.lab6_iot_20220378.R;
import com.example.lab6_iot_20220378.login.LoginActivity;
import com.example.lab6_iot_20220378.main.fragments.*;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Fragment inicial
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, new VehiclesFragment())
                .commit();

        bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_vehicles) {
                selectedFragment = new VehiclesFragment();
            } else if (id == R.id.nav_records) {
                selectedFragment = new RecordsFragment();
            } else if (id == R.id.nav_summary) {
                selectedFragment = new SummaryFragment();
            } else if (id == R.id.nav_logout) {
                FirebaseAuth.getInstance().signOut();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return true;
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragmentContainer, selectedFragment)
                        .commit();
            }

            return true;
        });

    }
}
