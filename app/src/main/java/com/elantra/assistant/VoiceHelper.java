package com.elantra.assistant;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Window;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class VoiceHelper {

    private Context context;
    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private boolean isTtsReady = false;
    private Dialog orbDialog;
    private HyundaiOrbView orbView;
    private boolean hasWelcomed = false;

    public VoiceHelper(Context ctx) {
        this.context = ctx;

        orbView = new HyundaiOrbView(context);
        orbDialog = new Dialog(context);
        orbDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        orbDialog.setContentView(orbView);
        if (orbDialog.getWindow() != null) {
            orbDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            orbDialog.getWindow().setLayout(450, 450);
        }

        tts = new TextToSpeech(context, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    tts.setPitch(0.90f);
                    tts.setSpeechRate(0.95f);
                    int result = tts.setLanguage(new Locale("ar"));
                    if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                        isTtsReady = true;
                        if (!hasWelcomed) {
                            hasWelcomed = true;
                            playWelcomeGreeting();
                        }
                    }
                }
            }
        });

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                showOrb();
                speak("نعم، تفضل");
            }

            @Override
            public void onBeginningOfSpeech() {}

            @Override
            public void onRmsChanged(float rmsdB) {
                if (orbView != null) {
                    orbView.updateVoiceLevel(rmsdB);
                }
            }

            @Override
            public void onBufferReceived(byte[] buffer) {}

            @Override
            public void onEndOfSpeech() {}

            @Override
            public void onError(int error) {
                hideOrb();
                speak("لم أسمعك جيداً، حاول مرة أخرى");
            }

            @Override
            public void onResults(Bundle results) {
                hideOrb();
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    executeCommand(matches.get(0));
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {}

            @Override
            public void onEvent(int eventType, Bundle params) {}
        });
    }

    public void playWelcomeGreeting() {
        showOrb();
        orbView.updateVoiceLevel(8.0f);

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting;

        if (hour >= 5 && hour < 12) {
            greeting = "صباح الخير، أهلاً بك في هيونداي إلنترا. جميع الأنظمة جاهزة، نتمنى لك قيادة آمنة.";
        } else if (hour >= 12 && hour < 18) {
            greeting = "مساء الخير، أهلاً بك في هيونداي إلنترا. يرجى ربط حزام الأمان، قيادة ممتعة.";
        } else {
            greeting = "مساء النور، أهلاً بك في هيونداي إلنترا. جميع الأنظمة تعمل بكفاءة، انتبه للطريق.";
        }

        speak(greeting);

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                hideOrb();
            }
        }, 5500);
    }

    private void showOrb() {
        if (orbDialog != null && !orbDialog.isShowing()) {
            orbDialog.show();
        }
    }

    private void hideOrb() {
        if (orbDialog != null && orbDialog.isShowing()) {
            orbDialog.dismiss();
        }
    }

    public void startListening() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-IQ");
        speechRecognizer.startListening(intent);
    }

    private void executeCommand(String cmd) {
        if (cmd.contains("رياضي")) {
            orbView.setModeColor(Color.parseColor("#E60012"));
            speak("تم تفعيل الوضع الرياضي");
        } else if (cmd.contains("مريح") || cmd.contains("عادي")) {
            orbView.setModeColor(Color.parseColor("#00A8FF"));
            speak("تم تفعيل الوضع المريح");
        } else if (cmd.contains("ساعة") || cmd.contains("وقت")) {
            String time = new SimpleDateFormat("hh:mm a", new Locale("ar")).format(new Date());
            speak("الساعة الآن " + time);
        } else if (cmd.contains("تاريخ") || cmd.contains("يوم")) {
            String date = new SimpleDateFormat("EEEE، d MMMM", new Locale("ar")).format(new Date());
            speak("اليوم هو " + date);
        } else if (cmd.contains("فحص") || cmd.contains("معلومات") || cmd.contains("السيارة")) {
            speak("جاري فحص المركبة وعرض المعلومات");
            context.sendBroadcast(new Intent("COM_ELANTRA_OPEN_VEHICLE_INFO"));
        } else if (cmd.contains("خرائط") || cmd.contains("طريق")) {
            speak("جاري تشغيل الخرائط");
            openApp("com.google.android.apps.maps");
        } else if (cmd.contains("يوتيوب") || cmd.contains("قران")) {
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
            speak("التطبيق غير مثبت");
        }
    }

    public void speak(String text) {
        if (isTtsReady && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ID1");
        }
    }
}
