package com.carely.hospital;

import android.Manifest;
import android.app.Activity;
import android.graphics.Bitmap;
import android.content.Intent;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(getColor(R.color.background));
        getWindow().setNavigationBarColor(getColor(R.color.white));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        setContentView(R.layout.activity_main);
        findViewById(R.id.book_card).setOnClickListener(v -> openFeature("Book appointment"));
        findViewById(R.id.doctors_card).setOnClickListener(v -> openFeature("My doctors"));
        findViewById(R.id.records_card).setOnClickListener(v -> openFeature("Medical records"));
        findViewById(R.id.emergency_card).setOnClickListener(v -> callEmergency());

        findViewById(R.id.services_button).setOnClickListener(v -> showServices());

        // Bottom menu
        findViewById(R.id.nav_home).setOnClickListener(v -> ((ScrollView) findViewById(R.id.main_scroll)).smoothScrollTo(0, 0));
        findViewById(R.id.nav_book).setOnClickListener(v -> openFeature("Book appointment"));
        findViewById(R.id.nav_doctors).setOnClickListener(v -> openFeature("My doctors"));
        findViewById(R.id.nav_records).setOnClickListener(v -> openFeature("Medical records"));
        findViewById(R.id.nav_sos).setOnClickListener(v -> callEmergency());
    }
    private static final int REQ_STORAGE = 71;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    /** Android 9 and older ask for storage permission first; newer versions need none for the app's own pictures. */
    private void showServices() {
        if (ServiceGallery.needsPermission(this)) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE);
        } else {
            showServicesDialog();
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_STORAGE) showServicesDialog(); // without permission, built-in pictures are used
    }

    private void showServicesDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View root = LayoutInflater.from(this).inflate(R.layout.dialog_services, null);
        LinearLayout list = root.findViewById(R.id.services_list);
        TextView source = root.findViewById(R.id.services_source);
        int count = ServiceGallery.NAMES.length;
        ImageView[] pictures = new ImageView[count];
        for (int i = 0; i < count; i++) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_service, list, false);
            pictures[i] = row.findViewById(R.id.service_image);
            ((TextView) row.findViewById(R.id.service_name)).setText(ServiceGallery.NAMES[i]);
            ((TextView) row.findViewById(R.id.service_price)).setText(ServiceGallery.PRICES[i] + " EGP");
            list.addView(row);
        }
        source.setText("Loading pictures from your gallery…");

        // Save the pictures to MediaStore if needed, then read them back from MediaStore.
        int size = (int) (84 * getResources().getDisplayMetrics().density);
        io.execute(() -> {
            Map<String, Uri> uris = ServiceGallery.loadServiceImages(getApplicationContext());
            Bitmap[] bitmaps = new Bitmap[count];
            for (int i = 0; i < count; i++) {
                Uri uri = uris.get(ServiceGallery.KEYS[i]);
                if (uri != null) bitmaps[i] = ServiceGallery.loadThumbnail(getApplicationContext(), uri, size);
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || !dialog.isShowing()) return;
                int fromGallery = 0;
                for (int i = 0; i < count; i++) {
                    if (bitmaps[i] != null) {
                        pictures[i].setImageBitmap(bitmaps[i]);
                        fromGallery++;
                    } else {
                        pictures[i].setImageResource(ServiceGallery.DRAWABLES[i]);
                    }
                }
                source.setText(fromGallery == count
                        ? "Pictures from your gallery · Pictures/" + ServiceGallery.ALBUM
                        : fromGallery + " of " + count + " pictures from your gallery · Pictures/" + ServiceGallery.ALBUM);
            });
        });

        root.findViewById(R.id.services_close).setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.92f);
            int height = (int) (getResources().getDisplayMetrics().heightPixels * 0.85f);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(android.view.Gravity.CENTER);
            root.setMinimumHeight(0);
            root.post(() -> { if (root.getHeight() > height) w.setLayout(width, height); });
        }
        dialog.show();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }
    private void callEmergency() {
        // Replace 123 with your local emergency or hospital number before release.
        String emergencyNumber = "123";
        try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + emergencyNumber))); }
        catch (Exception e) { Toast.makeText(this, "No phone dialer is available.", Toast.LENGTH_LONG).show(); }
    }
    private void openFeature(String name) {
        Intent intent = new Intent(this, FeatureActivity.class);
        intent.putExtra("feature", name);
        startActivity(intent);
    }
}
