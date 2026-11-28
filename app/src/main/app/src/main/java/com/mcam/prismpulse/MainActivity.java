package com.mcam.prismpulse;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.*;
import android.media.MediaPlayer;
import android.media.audiofx.Visualizer;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.IOException;

public class MainActivity extends Activity {

    MediaPlayer player;
    Visualizer visualizer;
    PrismView prism;
    TextView status;
    Button playButton;

    static final int PICK_AUDIO = 1;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().getDecorView().setSystemUiVisibility(
            5894 | 1024 | 512
        );

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Color.BLACK);

        prism = new PrismView();
        layout.addView(prism, new LinearLayout.LayoutParams(
            -1, 0, 1
        ));

        status = new TextView(this);
        status.setText("MCAM PRISM PULSE");
        status.setTextColor(Color.WHITE);
        status.setGravity(Gravity.CENTER);
        layout.addView(status);

        Button choose = new Button(this);
        choose.setText("CHOOSE MUSIC");
        choose.setOnClickListener(v -> chooseMusic());
        layout.addView(choose);

        playButton = new Button(this);
        playButton.setText("PLAY");
        playButton.setOnClickListener(v -> togglePlay());
        layout.addView(playButton);

        setContentView(layout);
    }

    void chooseMusic() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("audio/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_AUDIO);
    }

    @Override
    protected void onActivityResult(int requestCode,
        int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_AUDIO &&
            resultCode == RESULT_OK && data != null) {

            releasePlayer();

            try {
                Uri uri = data.getData();
                player = new MediaPlayer();
                player.setDataSource(this, uri);
                player.prepare();
                status.setText("MCAM PRISM PULSE");
                playButton.setText("PLAY");
            } catch (IOException e) {
                status.setText("Unable to load track");
            }
        }
    }

    void togglePlay() {
        if (player == null) {
            status.setText("Choose a track first");
            return;
        }

        if (player.isPlaying()) {
            player.pause();
            stopVisualizer();
            playButton.setText("PLAY");
        } else {
            player.start();
            startVisualizer();
            playButton.setText("PAUSE");
        }
    }

    void startVisualizer() {
        try {
            stopVisualizer();
            visualizer = new Visualizer(player.getAudioSessionId());
            visualizer.setCaptureSize(
                Visualizer.getCaptureSizeRange()[1]
            );

            visualizer.setDataCaptureListener(
                new Visualizer.OnDataCaptureListener() {
                    public void onWaveFormDataCapture(
                        Visualizer v, byte[] data, int rate) {
                        prism.setAudio(data);
                    }

                    public void onFftDataCapture(
                        Visualizer v, byte[] data, int rate) {}
                }, Visualizer.getMaxCaptureRate() / 2,
                true, false
            );

            visualizer.setEnabled(true);
        } catch (Exception e) {
            status.setText("Visualiser unavailable");
        }
    }

    void stopVisualizer() {
        if (visualizer != null) {
            visualizer.setEnabled(false);
            visualizer.release();
            visualizer = null;
        }
    }

    void releasePlayer() {
        stopVisualizer();
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }

    class PrismView extends View {
        Paint paint = new Paint(3);
        byte[] audio;
        float rotation = 0;

        PrismView() {
            super(MainActivity.this);
        }

        void setAudio(byte[] data) {
            audio = data.clone();
            postInvalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = Math.min(cx, cy) * 0.55f;

            canvas.drawColor(Color.rgb(4, 0, 18));

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);

            for (int i = 0; i < 6; i++) {
                paint.setColor(Color.HSVToColor(
                    new float[]{(rotation + i * 60) % 360, 1, 1}
                ));
                paint.setShadowLayer(18, 0, 0, paint.getColor());

                float r = radius * (0.5f + i * 0.13f);
                canvas.drawCircle(cx, cy, r, paint);
            }

            paint.clearShadowLayer();

            if (audio != null) {
                for (int i = 0; i < audio.length; i += 3) {
                    float level = Math.abs(audio[i]) / 128f;
                    double angle = i * Math.PI * 2 / audio.length;

                    float x1 = cx + (float)Math.cos(angle) * radius;
                    float y1 = cy + (float)Math.sin(angle) * radius;
                    float x2 = cx + (float)Math.cos(angle) *
                        (radius + level * 100);
                    float y2 = cy + (float)Math.sin(angle) *
                        (radius + level * 100);

                    paint.setColor(Color.HSVToColor(
                        new float[]{(i * 360f / audio.length +
                        rotation) % 360, 1, 1}
                    ));
                    canvas.drawLine(x1, y1, x2, y2, paint);
                }
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(34);
            paint.setTypeface(Typeface.create(
                "sans-serif", Typeface.BOLD
            ));
            paint.setColor(Color.WHITE);
            canvas.drawText("MCAM", cx, cy + 12, paint);

            rotation += 1.5f;
            postInvalidateDelayed(33);
        }
    }
            }
