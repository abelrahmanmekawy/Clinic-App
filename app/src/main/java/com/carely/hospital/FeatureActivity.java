package com.carely.hospital;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class FeatureActivity extends Activity {
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }
    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(getColor(color));
        t.setPadding(0, dp(8), 0, dp(8)); return t;
    }
    private EditText field(String hint) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setHint(hint); e.setTextSize(16);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, dp(5), 0, dp(9)); e.setLayoutParams(lp); return e;
    }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextColor(getColor(R.color.white)); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.teal)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, dp(12), 0, dp(8)); b.setLayoutParams(lp); return b;
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_feature);
        getWindow().setStatusBarColor(getColor(R.color.background));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        String feature = getIntent().getStringExtra("feature"); if (feature == null) feature = "Carely";
        final String selected = feature;
        ((TextView)findViewById(R.id.feature_title)).setText(feature);
        ((TextView)findViewById(R.id.back_button)).setOnClickListener(v -> finish());
        TextView description = findViewById(R.id.feature_description);
        LinearLayout content = findViewById(R.id.feature_content);
        if (feature.equals("Book appointment")) {
            description.setText("Request an appointment with your care team.");
            EditText name = field("Full name"); EditText doctor = field("Doctor or specialty"); EditText date = field("Preferred date (e.g. 25 Oct 2026)"); EditText reason = field("Reason for visit");
            content.addView(name); content.addView(doctor); content.addView(date); content.addView(reason);
            Button submit = button("Save appointment request"); content.addView(submit);
            submit.setOnClickListener(v -> {
                if (name.getText().toString().trim().isEmpty() || doctor.getText().toString().trim().isEmpty() || date.getText().toString().trim().isEmpty()) {
                    Toast.makeText(this, "Please enter your name, doctor and preferred date.", Toast.LENGTH_LONG).show(); return;
                }
                getSharedPreferences("carely_local", MODE_PRIVATE).edit().putString("last_appointment", name.getText()+" | "+doctor.getText()+" | "+date.getText()+" | "+reason.getText()).apply();
                Toast.makeText(this, "Request saved on this device. It has not been sent to a hospital.", Toast.LENGTH_LONG).show(); finish();
            });
        } else if (feature.equals("My doctors")) {
            description.setText("Keep your care team easy to find.");
            String saved = getSharedPreferences("carely_local", MODE_PRIVATE).getString("doctors", "");
            content.addView(text(saved.isEmpty() ? "No doctors added yet." : saved, 18, R.color.teal_dark));
            EditText doctor = field("Doctor name and specialty"); content.addView(doctor);
            Button add = button("Add doctor"); content.addView(add);
            add.setOnClickListener(v -> { String value=doctor.getText().toString().trim(); if(value.isEmpty()){doctor.setError("Enter a doctor name");return;} String old=getSharedPreferences("carely_local",MODE_PRIVATE).getString("doctors",""); String updated=old.isEmpty()?"• "+value:old+"\n• "+value; getSharedPreferences("carely_local",MODE_PRIVATE).edit().putString("doctors",updated).apply(); Toast.makeText(this,"Doctor saved on this device.",Toast.LENGTH_SHORT).show(); finish(); });
        } else if (feature.equals("Medical records")) {
            description.setText("Add a simple note to keep track of your health documents.");
            String saved = getSharedPreferences("carely_local", MODE_PRIVATE).getString("records", "");
            content.addView(text(saved.isEmpty() ? "No records saved yet." : saved, 17, R.color.teal_dark));
            EditText title = field("Record title (e.g. Blood test)"); EditText details = field("Notes or document reference"); content.addView(title); content.addView(details);
            Button add = button("Save record note"); content.addView(add);
            add.setOnClickListener(v -> { if(title.getText().toString().trim().isEmpty()){title.setError("Enter a title");return;} String entry=title.getText()+"\n"+details.getText(); String old=getSharedPreferences("carely_local",MODE_PRIVATE).getString("records",""); String updated=old.isEmpty()?entry:old+"\n\n"+entry; getSharedPreferences("carely_local",MODE_PRIVATE).edit().putString("records",updated).apply(); Toast.makeText(this,"Record note saved on this device.",Toast.LENGTH_SHORT).show(); finish(); });
            content.addView(text("Privacy note: this prototype stores notes locally on this device. Do not use it for real patient data until secure storage and access controls are implemented.", 13, R.color.muted));
        }
    }
}
