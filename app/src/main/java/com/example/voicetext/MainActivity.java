package com.example.voicetext;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISO_MICROFONO = 101;
    private static final int PERMISO_LLAMADA = 102;
    private static final int PERMISO_CAMARA = 103;

    private final Locale idioma = Locale.forLanguageTag("es-MX");

    private SpeechRecognizer reconocedor;
    private TextToSpeech voz;

    private boolean escuchando = false;
    private boolean vozLista = false;
    private boolean destruida = false;

    private TextView txtEstado, txtReconocido, txtRespuesta;
    private Button btnEscuchar, btnCancelar;
    private LinearLayout mainPanel, panelCalculadora;
    private EditText numA, numB;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtEstado = findViewById(R.id.txtEstado);
        txtReconocido = findViewById(R.id.txtReconocido);
        txtRespuesta = findViewById(R.id.txtRespuesta);

        btnEscuchar = findViewById(R.id.btnEscuchar);
        btnCancelar = findViewById(R.id.btnCancelar);

        mainPanel = findViewById(R.id.mainPanel);
        panelCalculadora = findViewById(R.id.panelCalculadora);

        numA = findViewById(R.id.numA);
        numB = findViewById(R.id.numB);

        btnEscuchar.setOnClickListener(v -> solicitarOEscuchar());
        btnCancelar.setOnClickListener(v -> cancelarEscucha());
        findViewById(R.id.btnSumar).setOnClickListener(v -> sumar());
        findViewById(R.id.btnCerrarCalc).setOnClickListener(v -> {
            panelCalculadora.setVisibility(View.GONE);
            responder("Calculadora cerrada");
        });

        btnCancelar.setEnabled(false);

        prepararVoz();
        prepararReconocimiento();
    }

    // --- Procesar comandos ---
    private void procesarComando(String frase) {
        String comando = normalizar(frase);

        if (comando.equals("hola cesba") || comando.equals("hola")) {
            responder("Hola. Bienvenido a CESBA Voice Control.");

        } else if (comando.contains("que hora es") || comando.equals("hora")) {
            String hora = new SimpleDateFormat("HH:mm", idioma).format(new Date());
            responder("Son las " + hora);

        } else if (comando.contains("que fecha es") || comando.contains("fecha de hoy")) {
            String fecha = new SimpleDateFormat("EEEE d 'de' MMMM 'de' yyyy", idioma).format(new Date());
            responder("Hoy es " + fecha);

        } else if (comando.equals("cambiar a azul")) {
            mainPanel.setBackgroundColor(Color.rgb(24, 42, 87));
            responder("Color azul aplicado");

        } else if (comando.equals("cambiar a rojo")) {
            mainPanel.setBackgroundColor(Color.rgb(126, 34, 52));
            responder("Color rojo aplicado");

        } else if (comando.equals("abrir calculadora")) {
            panelCalculadora.setVisibility(View.VISIBLE);
            responder("Calculadora abierta");

        } else if (comando.equals("leer mensaje")) {
            responder("La programación móvil permite crear aplicaciones Android.");

        } else if (comando.equals("ayuda")) {
            responder("Puedes decir: hola CESBA, qué hora es, qué fecha es hoy, cambiar a azul, cambiar a rojo, abrir calculadora, leer mensaje, encender linterna, apagar linterna, abrir Google, llamar a un número, abrir WhatsApp, voz masculina o voz femenina.");

            // 🔦 Linterna
        } else if (comando.equals("encender linterna")) {
            try {
                CameraManager camManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
                String cameraId = camManager.getCameraIdList()[0];
                camManager.setTorchMode(cameraId, true);
                responder("Linterna encendida");
            } catch (Exception e) {
                responder("No se pudo encender la linterna");
            }

        } else if (comando.equals("apagar linterna")) {
            try {
                CameraManager camManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
                String cameraId = camManager.getCameraIdList()[0];
                camManager.setTorchMode(cameraId, false);
                responder("Linterna apagada");
            } catch (Exception e) {
                responder("No se pudo apagar la linterna");
            }

            // 🌐 Abrir Google
        } else if (comando.equals("abrir google")) {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"));
            startActivity(intent);
            responder("Abriendo Google");

            // 📞 Llamar
        } else if (comando.startsWith("llamar a")) {
            String numero = comando.replace("llamar a", "").trim();
            Intent intent = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + numero));
            if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                startActivity(intent);
                responder("Llamando al número " + numero);
            } else {
                requestPermissions(new String[]{Manifest.permission.CALL_PHONE}, PERMISO_LLAMADA);
                responder("Debes autorizar el permiso de llamadas");
            }

            // 💬 WhatsApp
        } else if (comando.equals("abrir whatsapp")) {
            Intent intent = getPackageManager().getLaunchIntentForPackage("com.whatsapp");
            if (intent != null) {
                startActivity(intent);
                responder("Abriendo WhatsApp");
            } else {
                responder("WhatsApp no está instalado");
            }

            // 🎙️ Cambiar voz
        } else if (comando.equals("voz masculina")) {
            if (voz != null) {
                for (Voice v : voz.getVoices()) {
                    if (v.getName().toLowerCase().contains("male")) {
                        voz.setVoice(v);
                        responder("Voz masculina activada");
                        return;
                    }
                }
                responder("No encontré voz masculina en este dispositivo");
            }

        } else if (comando.equals("voz femenina")) {
            if (voz != null) {
                for (Voice v : voz.getVoices()) {
                    if (v.getName().toLowerCase().contains("female")) {
                        voz.setVoice(v);
                        responder("Voz femenina activada");
                        return;
                    }
                }
                responder("No encontré voz femenina en este dispositivo");
            }

        } else {
            responder("Comando desconocido. Di ayuda para conocer las instrucciones.");
        }
    }

    // --- Normalizar texto ---
    private String normalizar(String texto) {
        if (texto == null) return "";
        String resultado = Normalizer.normalize(texto.toLowerCase(idioma), Normalizer.Form.NFD);
        return resultado.replaceAll("\\p{M}", "");
    }

    private void solicitarOEscuchar() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            comenzarAEscuchar();
        } else {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, PERMISO_MICROFONO);
        }
    }

    private void comenzarAEscuchar() {
        if (reconocedor == null) {
            prepararReconocimiento();
        }
        if (reconocedor != null && !escuchando) {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma.toString());
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, idioma.toString());

            txtEstado.setText("Estado: escuchando...");
            escuchando = true;
            btnEscuchar.setEnabled(false);
            btnCancelar.setEnabled(true);

            reconocedor.startListening(intent);
        }
    }

    private void cancelarEscucha() {
        if (reconocedor != null && escuchando) {
            reconocedor.cancel();
            escuchando = false;
            txtEstado.setText("Estado: cancelado");
            btnEscuchar.setEnabled(true);
            btnCancelar.setEnabled(false);
        }
    }

    private void prepararReconocimiento() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            txtEstado.setText("Estado: Reconocimiento no disponible");
            return;
        }

        if (reconocedor != null) {
            reconocedor.destroy();
        }

        reconocedor = SpeechRecognizer.createSpeechRecognizer(this);
        reconocedor.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                txtEstado.setText("Estado: Di algo...");
            }

            @Override
            public void onBeginningOfSpeech() {
                txtEstado.setText("Estado: Escuchando...");
            }

            @Override
            public void onRmsChanged(float rmsdB) {}

            @Override
            public void onBufferReceived(byte[] buffer) {}

            @Override
            public void onEndOfSpeech() {
                txtEstado.setText("Estado: Procesando...");
            }

            @Override
            public void onError(int error) {
                escuchando = false;
                btnEscuchar.setEnabled(true);
                btnCancelar.setEnabled(false);
                txtEstado.setText("Estado: Error (" + error + ")");
            }

            @Override
            public void onResults(Bundle results) {
                escuchando = false;
                btnEscuchar.setEnabled(true);
                btnCancelar.setEnabled(false);
                txtEstado.setText("Estado: Listo");

                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    String texto = matches.get(0);
                    txtReconocido.setText(texto);
                    procesarComando(texto);
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {}

            @Override
            public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void prepararVoz() {
        voz = new TextToSpeech(this, status -> {
            if (destruida) return;
            if (status == TextToSpeech.SUCCESS) {
                int result = voz.setLanguage(idioma);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    txtEstado.setText("Estado: Idioma TTS no soportado");
                } else {
                    vozLista = true;
                    txtEstado.setText("Estado: Listo");
                }
            } else {
                txtEstado.setText("Estado: Error al inicializar TTS");
            }
        });
    }

    private void responder(String texto) {
        txtRespuesta.setText(texto);
        if (vozLista && voz != null) {
            voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "UtteranceId");
        }
    }

    private void sumar() {
        try {
            double a = Double.parseDouble(numA.getText().toString());
            double b = Double.parseDouble(numB.getText().toString());
            double res = a + b;
            String respuesta = "El resultado de la suma es " + res;
            responder(respuesta);
        } catch (Exception e) {
            responder("Por favor ingresa números válidos");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISO_MICROFONO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                comenzarAEscuchar();
            } else {
                responder("Se requiere permiso de micrófono para escuchar comandos.");
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        destruida = true;
        if (reconocedor != null) {
            reconocedor.destroy();
        }
        if (voz != null) {
            voz.stop();
            voz.shutdown();
        }
    }
}