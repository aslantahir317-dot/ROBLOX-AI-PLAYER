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
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;
import android.view.ViewGroup;

import java.nio.ByteBuffer;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 4102;
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private TextView status;
    private TextView analysis;
    private TextView advice;
    private Button startButton;
    private Button stopButton;
    private ImageView preview;
    private Bitmap latestFrame;
    private Bitmap previousAnalysisFrame;
    private AiCore aiCore;
    private volatile long lastAnalysisTime;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22, 28, 22, 20);
        root.setBackgroundColor(0xFF101827);
        aiCore = new AiCore(this);

        TextView title = new TextView(this);
        title.setText("ROBLOX AI PLAYER");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(23);
        title.setPadding(0, 0, 0, 10);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Roblox'u açıp ekran gözlem iznini ver. Bu sürüm görüntüdeki parlaklık ve hareket değişimini cihazda ölçer; oyun nesnelerini veya görevleri henüz tanımaz.");
        info.setTextColor(0xFFD1D5DB);
        info.setTextSize(13);
        info.setPadding(0, 0, 0, 10);
        root.addView(info);

        status = new TextView(this);
        status.setText("Durum: Bekliyor");
        status.setTextColor(0xFF93C5FD);
        status.setTextSize(14);
        status.setPadding(0, 0, 0, 8);
        root.addView(status);

        preview = new ImageView(this);
        preview.setBackgroundColor(0xFF050A12);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(preview, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

        analysis = new TextView(this);
        analysis.setText("Görüntü analizi: Henüz veri yok");
        analysis.setTextColor(0xFFE5E7EB);
        analysis.setTextSize(14);
        analysis.setPadding(0, 12, 0, 6);
        root.addView(analysis);

        advice = new TextView(this);
        advice.setText("Öneri: Ekran gözlemini başlat.");
        advice.setTextColor(0xFF86EFAC);
        advice.setTextSize(14);
        advice.setPadding(0, 0, 0, 8);
        root.addView(advice);

        TextView hubTitle = new TextView(this);
        hubTitle.setText("ÇOK AMAÇLI AI MERKEZİ");
        hubTitle.setTextColor(0xFFFFFFFF);
        hubTitle.setTextSize(17);
        hubTitle.setPadding(0, 14, 0, 6);
        root.addView(hubTitle);

        EditText taskInput = new EditText(this);
        taskInput.setSingleLine(false);
        taskInput.setMinLines(2);
        taskInput.setHint("Görevini yaz: oyun, kodlama, araştırma veya genel...");
        taskInput.setTextColor(0xFFFFFFFF);
        taskInput.setHintTextColor(0xFF9CA3AF);
        taskInput.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF64748B));
        root.addView(taskInput, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(76)));

        TextView taskResult = new TextView(this);
        taskResult.setText("AI merkezi hazır • " + aiCore.getTaskCount() + " kayıtlı görev");
        taskResult.setTextColor(0xFFD1D5DB);
        taskResult.setTextSize(13);
        taskResult.setPadding(0, 6, 0, 6);
        root.addView(taskResult);

        Button runTaskButton = new Button(this);
        runTaskButton.setText("AI GÖREVİNİ YÖNLENDİR");
        runTaskButton.setOnClickListener(v -> {
            AiCore.Reply reply = aiCore.handle(taskInput.getText().toString());
            taskResult.setText(reply.title + "\n" + reply.message
                .replace("\\n", "\n")
                + "\nToplam görev: " + aiCore.getTaskCount());
        });
        root.addView(runTaskButton);

        startButton = new Button(this);
        startButton.setText("Ekran gözlemini başlat");
        startButton.setOnClickListener(v -> requestCapture());
        root.addView(startButton);

        stopButton = new Button(this);
        stopButton.setText("Gözlemi durdur");
        stopButton.setEnabled(false);
        stopButton.setOnClickListener(v -> stopCapture());
        root.addView(stopButton);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root);
        setContentView(scroll);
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

                    runOnUiThread(() -> showFrame(deliver));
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

    private void showFrame(Bitmap frame) {
        if (isFinishing() || isDestroyed()) {
            frame.recycle();
            return;
        }

        Bitmap oldFull = latestFrame;
        latestFrame = frame;
        preview.setImageBitmap(frame);
        if (oldFull != null && oldFull != frame && !oldFull.isRecycled()) oldFull.recycle();

        long now = System.currentTimeMillis();
        if (now - lastAnalysisTime < 1200) return;
        lastAnalysisTime = now;

        Bitmap small = Bitmap.createScaledBitmap(frame, 160, 90, true);
        GameAdvisor.Result result = GameAdvisor.analyze(small, previousAnalysisFrame);
        analysis.setText("Analiz: " + result.details);
        advice.setText("Öneri: " + result.advice);

        if (previousAnalysisFrame != null && !previousAnalysisFrame.isRecycled()) {
            previousAnalysisFrame.recycle();
        }
        previousAnalysisFrame = small;
        status.setText("Durum: Gözlem açık • Yerel analiz etkin");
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
        if (previousAnalysisFrame != null && !previousAnalysisFrame.isRecycled()) {
            previousAnalysisFrame.recycle();
            previousAnalysisFrame = null;
        }
        super.onDestroy();
    }
}
