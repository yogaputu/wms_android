package com.budimas.wms;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;
import com.journeyapps.barcodescanner.CameraPreview;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;
import com.journeyapps.barcodescanner.DefaultDecoderFactory;
import java.util.Arrays;

/** Bundled, on-device decoder: no Play Services, login, network, or stored photos. */
public class WmsScannerActivity extends Activity {
    static final String EXTRA_PROMPT = "wms.scan.prompt";
    static final String EXTRA_PAYLOAD = "wms.scan.payload";
    static final String EXTRA_TICKET = "wms.scan.ticket";
    private static final int REQUEST_CAMERA = 703;
    private DecoratedBarcodeView preview;
    private TextView status;
    private Button retry, settings, torch;
    private boolean resumed, requestingPermission, completed, cameraFailed, torchOn, cameraStarted;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(0);
        setContentView(R.layout.activity_wms_scanner);
        View root = findViewById(R.id.scanner_root);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(padding + bars.left, padding + bars.top, padding + bars.right, padding + bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
        ((TextView) findViewById(R.id.scanner_prompt)).setText(getIntent().getStringExtra(EXTRA_PROMPT));
        status = findViewById(R.id.scanner_status);
        retry = findViewById(R.id.scanner_retry);
        settings = findViewById(R.id.scanner_settings);
        torch = findViewById(R.id.scanner_torch);
        preview = findViewById(R.id.scanner_preview);
        preview.setStatusText("Arahkan QR / barcode ke dalam kotak");
        preview.setDecoderFactory(new DefaultDecoderFactory(Arrays.asList(
                BarcodeFormat.QR_CODE, BarcodeFormat.CODE_128, BarcodeFormat.CODE_39,
                BarcodeFormat.CODE_93, BarcodeFormat.EAN_13, BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A, BarcodeFormat.UPC_E)));
        preview.getBarcodeView().addStateListener(new CameraPreview.StateListener() {
            public void previewSized() { }
            public void previewStopped() { }
            public void cameraClosed() { }
            public void previewStarted() {
                if (!resumed || completed) return;
                status.setText("Kamera aktif · Scan diproses langsung di perangkat.");
                retry.setVisibility(View.GONE);
                settings.setVisibility(View.GONE);
                torch.setVisibility(getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH) ? View.VISIBLE : View.GONE);
            }
            public void cameraError(Exception error) { showCameraError(); }
        });
        retry.setOnClickListener(v -> {
            cameraFailed = false;
            if (cameraAllowed()) startPreview(); else requestCamera();
        });
        settings.setOnClickListener(v -> {
            cameraFailed = false;
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            } catch (RuntimeException e) {
                status.setText("Buka Pengaturan Android → Aplikasi → Budimas WMS → Izin → Kamera.");
            }
        });
        torch.setOnClickListener(v -> {
            torchOn = !torchOn;
            if (torchOn) preview.setTorchOn(); else preview.setTorchOff();
            torch.setText(torchOn ? "Matikan Senter" : "Nyalakan Senter");
        });
        findViewById(R.id.scanner_close).setOnClickListener(v -> finish());
        setResult(RESULT_CANCELED, new Intent().putExtra(EXTRA_TICKET, ticket()));
        requestingPermission = state != null && state.getBoolean("requestingPermission");
        // Do not repeatedly prompt after a denial or recreation.
        if (state == null && !cameraAllowed()) requestCamera();
    }

    private int ticket() { return getIntent().getIntExtra(EXTRA_TICKET, 0); }

    private boolean cameraAllowed() {
        return Build.VERSION.SDK_INT < 23 || checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCamera() {
        if (requestingPermission || completed) return;
        if (cameraAllowed()) { startPreview(); return; }
        requestingPermission = true;
        status.setText("Izinkan kamera agar QR / barcode dapat dipindai.");
        requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (cameraAllowed() && !cameraFailed) startPreview();
        else if (!requestingPermission && !cameraAllowed()) showPermissionHelp();
    }

    @Override protected void onPause() {
        resumed = false;
        cameraStarted = false;
        preview.pause();
        torchOn = false;
        preview.setTorchOff();
        torch.setText("Nyalakan Senter");
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("requestingPermission", requestingPermission);
        super.onSaveInstanceState(state);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code != REQUEST_CAMERA) return;
        requestingPermission = false;
        if (results.length > 0 && cameraAllowed()) {
            cameraFailed = false;
            startPreview();
        } else showPermissionHelp();
    }

    private void showPermissionHelp() {
        status.setText("Izin kamera belum diberikan. Izinkan kamera atau buka Pengaturan Izin, lalu kembali ke scanner.");
        settings.setVisibility(View.VISIBLE);
        retry.setText("Izinkan Kamera");
        retry.setVisibility(Build.VERSION.SDK_INT >= 23 && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) ? View.GONE : View.VISIBLE);
        torch.setVisibility(View.GONE);
    }

    private void startPreview() {
        if (!resumed || completed || cameraFailed || !cameraAllowed() || cameraStarted) return;
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            status.setText("Perangkat ini tidak memiliki kamera yang dapat digunakan.");
            retry.setVisibility(View.GONE); settings.setVisibility(View.GONE);
            return;
        }
        status.setText("Membuka kamera…");
        retry.setVisibility(View.GONE); settings.setVisibility(View.GONE);
        preview.decodeSingle(new BarcodeCallback() {
            @Override public void barcodeResult(BarcodeResult result) {
                if (result != null) completeScan(result.getText());
            }
        });
        try { cameraStarted = true; preview.resume(); } catch (RuntimeException e) { showCameraError(); }
    }

    private void completeScan(String payload) {
        if (!resumed || completed || payload == null || payload.trim().isEmpty()) return;
        completed = true;
        preview.pause();
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_TICKET, ticket())
                .putExtra(EXTRA_PAYLOAD, payload.trim()));
        finish();
    }

    private void showCameraError() {
        if (completed || isFinishing() || !resumed) return;
        cameraFailed = true;
        cameraStarted = false;
        preview.pause();
        status.setText("Kamera belum bisa dibuka. Pastikan Akses Kamera Android aktif dan tutup aplikasi lain yang memakai kamera, lalu coba lagi.");
        retry.setText("Coba Kamera Lagi"); retry.setVisibility(View.VISIBLE);
        settings.setVisibility(View.VISIBLE); torch.setVisibility(View.GONE);
    }
}
