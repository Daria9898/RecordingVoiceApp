package com.example.recordingvoiceapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity implements RecognitionListener {

    private static final int REQUEST_RECORD_AUDIO_PERMISSION = 1;

    private SpeechRecognizer speechRecognizer;
    private TextView tvStatus, tvResult, tvPartialResult;
    private Button btnStart, btnStop;
    private boolean isListening = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupSpeechRecognizer();
        setupButtons();
    }

    private void initializeViews() {
        tvStatus = findViewById(R.id.tvStatus);
        tvResult = findViewById(R.id.tvResult);
        tvPartialResult = findViewById(R.id.tvPartialResult);
        btnStart = findViewById(R.id.btnStart);
        btnStop = findViewById(R.id.btnStop);

        updateStatus("Готов к работе");
    }

    private void setupSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(this);
        } else {
            showErrorDialog("На вашем устройстве недоступно распознавание речи");
        }
    }

    private void setupButtons() {
        btnStart.setOnClickListener(v -> startListening());
        btnStop.setOnClickListener(v -> stopListening());

        // Изначально кнопка стоп неактивна
        btnStop.setEnabled(false);
    }

    private void startListening() {
        if (!checkPermission()) {
            requestPermission();
            return;
        }

        if (speechRecognizer != null) {
            try {
                android.content.Intent intent = new android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU"); // Русский язык

                speechRecognizer.startListening(intent);
                isListening = true;
                updateStatus("Слушаю...");
                btnStart.setEnabled(false);
                btnStop.setEnabled(true);

            } catch (Exception e) {
                showError("Ошибка запуска: " + e.getMessage());
            }
        }
    }

    private void stopListening() {
        if (speechRecognizer != null && isListening) {
            speechRecognizer.stopListening();
            isListening = false;
            updateStatus("Обработка...");
            btnStop.setEnabled(false);
        }
    }

    private boolean checkPermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                REQUEST_RECORD_AUDIO_PERMISSION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Разрешение получено", Toast.LENGTH_SHORT).show();
            } else {
                showErrorDialog("Для работы приложения необходимо разрешение на использование микрофона");
            }
        }
    }

    // Методы RecognitionListener
    @Override
    public void onReadyForSpeech(Bundle params) {
        runOnUiThread(() -> {
            tvPartialResult.setText("");
            tvPartialResult.setHint("Говорите...");
        });
    }

    @Override
    public void onBeginningOfSpeech() {
        runOnUiThread(() -> {
            tvPartialResult.setHint("Распознавание началось");
        });
    }

    @Override
    public void onRmsChanged(float rmsdB) {
        // Можно использовать для визуализации громкости
    }

    @Override
    public void onBufferReceived(byte[] buffer) {
        // Не используется в обычном распознавании
    }

    @Override
    public void onEndOfSpeech() {
        runOnUiThread(() -> {
            updateStatus("Завершение обработки...");
            btnStart.setEnabled(true);
        });
    }

    @Override
    public void onError(int error) {
        runOnUiThread(() -> {
            isListening = false;
            btnStart.setEnabled(true);
            btnStop.setEnabled(false);

            String errorMessage = getErrorText(error);
            updateStatus("Ошибка: " + errorMessage);

            if (error != SpeechRecognizer.ERROR_NO_MATCH) {
                showError("Ошибка распознавания: " + errorMessage);
            }
        });
    }

    @Override
    public void onResults(Bundle results) {
        runOnUiThread(() -> {
            ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (matches != null && !matches.isEmpty()) {
                String finalText = matches.get(0);
                tvResult.setText(finalText);
                tvPartialResult.setText("");
                updateStatus("Распознавание завершено");
            }
            btnStart.setEnabled(true);
            btnStop.setEnabled(false);
            isListening = false;
        });
    }

    @Override
    public void onPartialResults(Bundle partialResults) {
        runOnUiThread(() -> {
            ArrayList<String> partialMatches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (partialMatches != null && !partialMatches.isEmpty()) {
                String partialText = partialMatches.get(0);
                tvPartialResult.setText(partialText);
            }
        });
    }

    @Override
    public void onEvent(int eventType, Bundle params) {
        // Для специальных событий
    }

    private String getErrorText(int errorCode) {
        String message;
        switch (errorCode) {
            case SpeechRecognizer.ERROR_AUDIO:
                message = "Ошибка аудио";
                break;
            case SpeechRecognizer.ERROR_CLIENT:
                message = "Ошибка клиента";
                break;
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                message = "Недостаточно прав";
                break;
            case SpeechRecognizer.ERROR_NETWORK:
                message = "Ошибка сети";
                break;
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                message = "Таймаут сети";
                break;
            case SpeechRecognizer.ERROR_NO_MATCH:
                message = "Не удалось распознать речь";
                break;
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                message = "Распознаватель занят";
                break;
            case SpeechRecognizer.ERROR_SERVER:
                message = "Ошибка сервера";
                break;
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                message = "Таймаут речи";
                break;
            default:
                message = "Неизвестная ошибка";
        }
        return message;
    }

    private void updateStatus(String status) {
        tvStatus.setText("Статус: " + status);
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void showErrorDialog(String message) {
        new AlertDialog.Builder(this)
                .setTitle("Ошибка")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
    }
}