package com.njkworkz.beastvoice;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

/**
 * BeastVoice — real native voice for the BeAst APK.
 * TextToSpeech speaks answers aloud (Web Speech speechSynthesis does not
 * reliably work in Android WebView). SpeechRecognizer listens with the
 * device mic (Web Speech recognition is NOT available in WebView at all).
 * No audio leaves the phone: TTS and recognition run on-device / via the
 * device's own speech service. No API key, no cloud call.
 */
@CapacitorPlugin(name = "BeastVoice")
public class BeastVoicePlugin extends Plugin {

    private static final int REQ_MIC = 1001;

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private SpeechRecognizer recognizer;
    private PluginCall listenCall;

    @Override
    public void load() {
        super.load();
        initTts();
    }

    private void initTts() {
        try {
            Context ctx = getContext();
            if (ctx == null || tts != null) return;
            tts = new TextToSpeech(ctx, status -> {
                ttsReady = (status == TextToSpeech.SUCCESS);
                if (ttsReady) {
                    applyLanguage("en-IN");
                }
            });
        } catch (Exception e) {
            tts = null;
            ttsReady = false;
        }
    }

    private void applyLanguage(String lang) {
        if (tts == null) return;
        Locale loc = parseLocale(lang);
        int r = tts.setLanguage(loc);
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US);
        }
    }

    private Locale parseLocale(String lang) {
        if (lang == null) return new Locale("en", "IN");
        String[] parts = lang.split("[-_]");
        if (parts.length >= 2) return new Locale(parts[0], parts[1]);
        return new Locale(parts[0]);
    }

    private void runOnUi(Runnable r) {
        try {
            if (getActivity() != null) getActivity().runOnUiThread(r);
            else r.run();
        } catch (Exception e) {
            r.run();
        }
    }

    @PluginMethod
    public void warmup(PluginCall call) {
        if (tts == null) initTts();
        JSObject ret = new JSObject();
        ret.put("ttsReady", ttsReady);
        call.resolve(ret);
    }

    @PluginMethod
    public void isAvailable(PluginCall call) {
        boolean stt = false;
        try {
            stt = getContext() != null && SpeechRecognizer.isRecognitionAvailable(getContext());
        } catch (Exception ignored) {}
        JSObject ret = new JSObject();
        ret.put("tts", ttsReady);
        ret.put("stt", stt);
        call.resolve(ret);
    }

    @PluginMethod
    public void speak(PluginCall call) {
        String text = call.getString("text");
        if (text == null || text.trim().isEmpty()) {
            call.reject("EMPTY_TEXT");
            return;
        }
        if (tts == null || !ttsReady) {
            call.reject("TTS_NOT_AVAILABLE");
            return;
        }
        String lang = call.getString("lang", "en-IN");
        float rate = call.getFloat("rate", 1.05f);
        applyLanguage(lang);
        tts.setSpeechRate(rate);
        tts.setPitch(1.0f);
        final String uid = UUID.randomUUID().toString();
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String utteranceId) {}
            @Override public void onDone(String utteranceId) {
                if (uid.equals(utteranceId)) {
                    runOnUi(() -> call.resolve(new JSObject().put("spoken", true)));
                }
            }
            @Override public void onError(String utteranceId) {
                if (uid.equals(utteranceId)) {
                    runOnUi(() -> call.reject("TTS_ERROR"));
                }
            }
            @Override public void onError(String utteranceId, int errorCode) {
                onError(utteranceId);
            }
        });
        Bundle params = new Bundle();
        int r = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, uid);
        if (r != TextToSpeech.SUCCESS) {
            call.reject("TTS_START_FAILED");
        }
    }

    @PluginMethod
    public void stop(PluginCall call) {
        try {
            if (tts != null) tts.stop();
        } catch (Exception ignored) {}
        call.resolve();
    }

    @PluginMethod
    public void listen(PluginCall call) {
        if (listenCall != null) {
            call.reject("ALREADY_LISTENING");
            return;
        }
        Context ctx = getContext();
        if (ctx == null || !SpeechRecognizer.isRecognitionAvailable(ctx)) {
            call.reject("STT_NOT_AVAILABLE");
            return;
        }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            listenCall = call;
            try {
                ActivityCompat.requestPermissions(getActivity(),
                        new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            } catch (Exception e) {
                listenCall = null;
                call.reject("MIC_PERMISSION_REQUEST_FAILED");
            }
            return;
        }
        startListening(call);
    }

    @Override
    protected void handleRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode != REQ_MIC) return;
        PluginCall call = listenCall;
        listenCall = null;
        if (call == null) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startListening(call);
        } else {
            call.reject("MIC_PERMISSION_DENIED");
        }
    }

    private void startListening(PluginCall call) {
        try {
            recognizer = SpeechRecognizer.createSpeechRecognizer(getContext());
        } catch (Exception e) {
            call.reject("STT_START_FAILED");
            return;
        }
        listenCall = call;
        String lang = call.getString("lang", "en-IN");
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onPartialResults(Bundle results) {}
            @Override public void onEvent(int eventType, Bundle params) {}
            @Override public void onResults(Bundle results) {
                ArrayList<String> res = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                PluginCall c = listenCall;
                cleanupRecognizer();
                if (c == null) return;
                if (res != null && !res.isEmpty() && res.get(0) != null && !res.get(0).trim().isEmpty()) {
                    JSObject ret = new JSObject();
                    ret.put("transcript", res.get(0));
                    c.resolve(ret);
                } else {
                    c.reject("STT_NO_SPEECH");
                }
            }
            @Override public void onError(int error) {
                PluginCall c = listenCall;
                cleanupRecognizer();
                if (c == null) return;
                c.reject("STT_ERROR_" + error);
            }
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        try {
            recognizer.startListening(intent);
        } catch (Exception e) {
            cleanupRecognizer();
            call.reject("STT_START_FAILED");
        }
    }

    @PluginMethod
    public void cancelListen(PluginCall call) {
        PluginCall c = listenCall;
        cleanupRecognizer();
        if (c != null) c.reject("CANCELLED");
        call.resolve();
    }

    private void cleanupRecognizer() {
        listenCall = null;
        try {
            if (recognizer != null) {
                recognizer.cancel();
                recognizer.destroy();
            }
        } catch (Exception ignored) {}
        recognizer = null;
    }

    @Override
    protected void handleOnDestroy() {
        cleanupRecognizer();
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
            }
        } catch (Exception ignored) {}
        tts = null;
        ttsReady = false;
        super.handleOnDestroy();
    }
}
