package com.robloxai.player;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.nio.ByteBuffer;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 4102;
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private TextView status;
    private Button startButton;
    private Button stopButton;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 40, 28, 28);
        root.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("ROBLOX AI PLAYER");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(24);
        title.setPadding(0, 0, 0, 24);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Ekran gözlem modu\nRoblox'u kendin aç. Ekran görüntüsü almak için aşağıdaki düğmeye bas ve Android izin penceresini onayla.");
        info.setTextColor(0xFFD1D5DB);
        info.setTextSize(16);
        info.setPadding(0, 0, 0, 24);
        root.addView(info);

        status = new TextView(this);
        status.setText("Durum: Bekliyor");
        status.setTextColor(0xFF93C5FD);
        status.setTextSize(16);
        status.setPadding(0, 0, 0, 24);
        root.addView(status);

        startButton = new Button(this);
        startButton.setText("Ekran gözlemini başlat");
        startButton.setOnClickListener(v -> requestCapture());
        root.addView(startButton);

        stopButton = new Button(this);
        stopButton.setText("Durdur");
        stopButton.setEnabled(false);
        stopButton.setOnClickListener(v -> stopCapture());
        root.addView(stopButton);

        setContentView(root);
    }

    private void requestCapture() {
        MediaProjectionManager manager =
            (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CAPTURE) return;

        if (resultCode != RESULT_OK || data == null) {
            status.setText("Durum: Ekran izni verilmedi");
            return;
        }

        try {
            MediaProjectionManager manager =
                (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            projection = manager.getMediaProjection(resultCode, data);

            DisplayMetrics metrics = new DisplayMetrics();
            WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            Display display = wm.getDefaultDisplay();
            display.getRealMetrics(metrics);

            int width = Math.max(1, metrics.widthPixels);
            int height = Math.max(1, metrics.heightPixels);
            int density = metrics.densityDpi;

            imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2);
            imageReader.setOnImageAvailableListener(reader -> {
                Image image = null;
                try {
                    image = reader.acquireLatestImage();
                    if (image == null) return;
                    Image.Plane plane = image.getPlanes()[0];
                    ByteBuffer buffer = plane.getBuffer();
                    int pixelStride = plane.getPixelStride();
                    int rowStride = plane.getRowStride();
                    int rowPadding = rowStride - pixelStride * width;
                    Bitmap bitmap = Bitmap.createBitmap(
                        width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888);
                    bitmap.copyPixelsFromBuffer(buffer);
                    Bitmap frame = Bitmap.createBitmap(bitmap, 0, 0, width, height);
                    bitmap.recycle();
                    frame.recycle();
                    runOnUiThread(() -> status.setText("Durum: Ekran alınıyor • Görüntü cihazda işleniyor"));
                } catch (Exception e) {
                    runOnUiThread(() -> status.setText("Durum: Görüntü alınamadı"));
                } finally {
                    if (image != null) image.close();
                }
            }, null);

            virtualDisplay = projection.createVirtualDisplay(
                "RobloxAIPlayerCapture", width, height, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader.getSurface(), null, null);

            status.setText("Durum: Gözlem açık");
            startButton.setEnabled(false);
            stopButton.setEnabled(true);
        } catch (Exception e) {
            status.setText("Durum: Başlatılamadı");
            stopCapture();
            Toast.makeText(this, "Ekran gözlemi başlatılamadı.", Toast.LENGTH_LONG).show();
        }
    }

    private void stopCapture() {
        if (virtualDisplay != null) {
            virtualDisplay.release();
            virtualDisplay = null;
        }
        if (imageReader != null) {
            imageReader.close();
            imageReader = null;
        }
        if (projection != null) {
            projection.stop();
            projection = null;
        }
        if (status != null) status.setText("Durum: Durduruldu");
        if (startButton != null) startButton.setEnabled(true);
        if (stopButton != null) stopButton.setEnabled(false);
    }

    @Override
    protected void onDestroy() {
        stopCapture();
        super.onDestroy();
    }
}
