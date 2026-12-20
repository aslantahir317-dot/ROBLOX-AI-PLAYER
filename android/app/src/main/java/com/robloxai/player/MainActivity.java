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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.ViewGroup;

import java.nio.ByteBuffer;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 4102;
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private TextView status;
    private Button startButton;
    private Button stopButton;
    private ImageView preview;
    private Bitmap latestFrame;
    private volatile long lastFrameUpdate;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 32, 24, 24);
        root.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("ROBLOX AI PLAYER");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(23);
        title.setPadding(0, 0, 0, 12);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Ekran gözlem modu\nRoblox'u aç, gözlem iznini ver ve oyuna dön. Uygulamaya geri geldiğinde alınan son kareyi burada görebilirsin.");
        info.setTextColor(0xFFD1D5DB);
        info.setTextSize(14);
        info.setPadding(0, 0, 0, 12);
        root.addView(info);

        status = new TextView(this);
        status.setText("Durum: Bekliyor");
        status.setTextColor(0xFF93C5FD);
        status.setTextSize(15);
        status.setPadding(0, 0, 0, 12);
        root.addView(status);

        preview = new ImageView(this);
        preview.setBackgroundColor(0xFF050A12);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(preview, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(280)));

        startButton = new Button(this);
        startButton.setText("Ekran gözlemini başlat");
        startButton.setOnClickListener(v -> requestCapture());
        root.addView(startButton);

        stopButton = new Button(this);
        stopButton.setText("Gözlemi durdur");
        stopButton.setEnabled(false);
        stopButton.setOnClickListener(v -> stopCapture());
        root.addView(stopButton);

        setContentView(root);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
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
            projection.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() {
                    runOnUiThread(() -> stopCapture());
                }
            }, null);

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
                Bitmap padded = null;
                Bitmap frame = null;
                try {
                    image = reader.acquireLatestImage();
                    if (image == null) return;

                    Image.Plane plane = image.getPlanes()[0];
                    ByteBuffer buffer = plane.getBuffer();
                    int pixelStride = plane.getPixelStride();
                    int rowStride = plane.getRowStride();
                    int rowPadding = rowStride - pixelStride * width;

                    padded = Bitmap.createBitmap(
                        width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888);
                    buffer.rewind();
                    padded.copyPixelsFromBuffer(buffer);
                    frame = Bitmap.createBitmap(padded, 0, 0, width, height);
                    Bitmap deliver = frame;
                    frame = null;

                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) {
                            deliver.recycle();
                            return;
                        }
                        Bitmap previous = latestFrame;
                        latestFrame = deliver;
                        preview.setImageBitmap(latestFrame);
                        if (previous != null && previous != deliver && !previous.isRecycled()) {
                            previous.recycle();
                        }
                        long now = System.currentTimeMillis();
                        if (now - lastFrameUpdate > 1500) {
                            lastFrameUpdate = now;
                            status.setText("Durum: Ekran görüntüsü alınıyor • Henüz AI analizi yok");
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> status.setText("Durum: Görüntü alınamadı"));
                } finally {
                    if (frame != null && !frame.isRecycled()) frame.recycle();
                    if (padded != null && !padded.isRecycled()) padded.recycle();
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
        }
    }

    private void stopCapture() {
        if (virtualDisplay != null) {
            virtualDisplay.release();
            virtualDisplay = null;
        }
        if (imageReader != null) {
            imageReader.setOnImageAvailableListener(null, null);
            imageReader.close();
            imageReader = null;
        }
        if (projection != null) {
            MediaProjection old = projection;
            projection = null;
            old.stop();
        }
        if (status != null) status.setText("Durum: Durduruldu");
        if (startButton != null) startButton.setEnabled(true);
        if (stopButton != null) stopButton.setEnabled(false);
    }

    @Override
    protected void onDestroy() {
        stopCapture();
        if (latestFrame != null && !latestFrame.isRecycled()) {
            latestFrame.recycle();
            latestFrame = null;
        }
        super.onDestroy();
    }
}
