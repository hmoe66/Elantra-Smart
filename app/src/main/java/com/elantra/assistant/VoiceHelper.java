package com.elantra.assistant;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import java.util.ArrayList;
import java.util.Locale;

public class VoiceHelper {

    private Context context;
    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private boolean isTtsReady = false;

    public VoiceHelper(Context ctx) {
        this.context = ctx;

        tts = new TextToSpeech(context, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    int result = tts.setLanguage(new Locale("ar"));
                    if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                        isTtsReady = true;
                    }
                }
            }
        });

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                speak("نعم، تفضل");
            }

            @Override
            public void onBeginningOfSpeech() {}

            @Override
            public void onRmsChanged(float rmsdB) {}

            @Override
            public void onBufferReceived(byte[] buffer) {}

            @Override
            public void onEndOfSpeech() {}

            @Override
            public void onError(int error) {
                speak("لم أسمعك جيداً، حاول مرة أخرى");
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    String command = matches.get(0);
                    executeCommand(command);
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {}

            @Override
            public void onEvent(int eventType, Bundle params) {}
        });
    }

    public void startListening() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-IQ");
        speechRecognizer.startListening(intent);
    }

    private void executeCommand(String cmd) {
        if (cmd.contains("فحص") || cmd.contains("معلومات") || cmd.contains("السيارة")) {
            speak("جاري فتح معلومات السيارة وفحص الحالة");
            Intent intent = new Intent("COM_ELANTRA_OPEN_VEHICLE_INFO");
            context.sendBroadcast(intent);

        } else if (cmd.contains("خرائط") || cmd.contains("طريق") || cmd.contains("موقع")) {
            speak("جاري تشغيل الخرائط");
            openApp("com.google.android.apps.maps");

        } else if (cmd.contains("يوتيوب") || cmd.contains("اغاني") || cmd.contains("قران")) {
            speak("جاري فتح يوتيوب");
            openApp("com.google.android.youtube");

        } else {
            speak("أمر غير معروف، قلت: " + cmd);
        }
    }

    private void openApp(String packageName) {
        Intent launchIntent = context.getPackageManager().getLaunchIntentForPackage(packageName);
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(launchIntent);
        } else {
            speak("التطبيق غير مثبت على الشاشة");
        }
    }

    public void speak(String text) {
        if (isTtsReady && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ID1");
        }
    }
}
