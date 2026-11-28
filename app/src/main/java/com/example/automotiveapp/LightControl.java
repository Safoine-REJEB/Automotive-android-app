package com.example.automotiveapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LightControl extends AppCompatActivity {

    ImageView lighton, lightoff;
    Button lightswitch;
    boolean isFirstVisible = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_light_control);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        lighton = findViewById(R.id.lighton);
        lightoff = findViewById(R.id.lightoff);
        lightswitch = findViewById(R.id.lightswitch);


        ImageView backArrow2 = findViewById(R.id.backarrow2);

        backArrow2.setOnClickListener(v -> {
            Intent intent = new Intent(LightControl.this, MenuTab.class);
            startActivity(intent);
            finish();

        });

        lightswitch.setOnClickListener(v -> {
            if (isFirstVisible) {
                lightoff.setVisibility(View.GONE);
                lighton.setVisibility(View.VISIBLE);
            } else {
                lightoff.setVisibility(View.VISIBLE);
                lighton.setVisibility(View.GONE);
            }

            isFirstVisible = !isFirstVisible;
        });
    }
}