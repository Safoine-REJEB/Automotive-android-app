package com.example.automotiveapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MenuTab extends AppCompatActivity {

    ImageView imageView;
    ImageView imageView2;
    ImageView imageView3;
    ImageView imageView5;
    ImageView imageView7;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_menu_tab);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        imageView = findViewById(R.id.imageView);
        imageView2 = findViewById(R.id.imageView2);
        imageView3 = findViewById(R.id.imageView3);
        imageView5 = findViewById(R.id.imageView5);
        imageView7 = findViewById(R.id.imageView7);

        imageView.setOnClickListener(v -> {
            Intent intent = new Intent(MenuTab.this, LightControl.class);
            startActivity(intent);
        });

        imageView2.setOnClickListener(v -> {
            Intent intent = new Intent(MenuTab.this, LockCar.class);
            startActivity(intent);
        });

        imageView3.setOnClickListener(v -> {
            Intent intent = new Intent(MenuTab.this, LocateCar.class);
            startActivity(intent);
        });

        imageView5.setOnClickListener(v -> {
            Intent intent = new Intent(MenuTab.this, FanControl.class);
            startActivity(intent);
        });

        imageView7.setOnClickListener(v -> {
            Intent intent = new Intent(MenuTab.this, ParkAssist.class);
            startActivity(intent);
        });
    }
}