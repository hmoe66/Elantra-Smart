package com.elantra.assistant;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class VoiceHelper {

    private Context context;
    private TextToSpeech tts;
    private SpeechRecognizer speechRecognizer;
    private Dialog orbDialog;
    private HyundaiOrbView orbView;
    private HyundaiOrbView miniOrbButton;
    private EdgeLightView edgeLightView;

    private boolean isTtsReady = false;
    private boolean hasWelcomed = false;
    private boolean isSportMode = false;

    public VoiceHelper(Context context) {
        this.context = context;

        orbView = new HyundaiOrbView(context);
        orbView.setMiniButton(false);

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
                    tts.setLanguage(new Locale("ar"));
                    isTtsReady = true;
                    setupTtsListener();
                    if (!hasWelcomed) {
                        hasWelcomed = true;
                        playWelcomeGreeting();
                    }
                }
            }
        });

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                showOrb();
                orbView.setState(isSportMode ? HyundaiOrbView.STATE_SPORT : HyundaiOrbView.STATE_LISTENING);
            }

            @Override
            public void onBeginningOfSpeech() {}

            @Override
            public void onRmsChanged(float rmsdB) {
                orbView.updateVoiceLevel(rmsdB);
            }

            @Override
            public void onBufferReceived(byte[] buffer) {}

            @Override
            public void onEndOfSpeech() {
                orbView.updateVoiceLevel(0f);
                orbView.setState(isSportMode ? HyundaiOrbView.STATE_SPORT : HyundaiOrbView.STATE_IDLE);
            }

            @Override
            public void onError(int error) {
                orbView.updateVoiceLevel(0f);
                hideOrb();
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    executeCommand(matches.get(0));
                } else {
                    hideOrb();
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {}

            @Override
            public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void setupTtsListener() {
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        orbView.setState(isSportMode ? HyundaiOrbView.STATE_SPORT : HyundaiOrbView.STATE_SPEAKING);
                        orbView.updateVoiceLevel(7f);
                    }
                });
            }

            @Override
            public void onDone(String utteranceId) {
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        orbView.updateVoiceLevel(0f);
                        orbView.setState(isSportMode ? HyundaiOrbView.STATE_SPORT : HyundaiOrbView.STATE_IDLE);
                    }
                });
            }

            @Override
            public void onError(String utteranceId) {}
        });
    }

    public void attachToActivity(Activity activity) {
        if (activity == null) return;

        // 1. إضافة الإضاءة المحيطية على حواف الشاشة
        edgeLightView = new EdgeLightView(activity);
        FrameLayout.LayoutParams edgeParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        activity.addContentView(edgeLightView, edgeParams);

        // 2. إضافة الكرة العائمة المصغرة بدون ملامح وجه في الزاوية السفلية اليمنى
        miniOrbButton = new HyundaiOrbView(activity);
        miniOrbButton.setMiniButton(true);

        FrameLayout.LayoutParams btnParams = new FrameLayout.LayoutParams(125, 125);
        btnParams.gravity = Gravity.BOTTOM | Gravity.RIGHT;
        btnParams.setMargins(30, 30, 30, 30);

        miniOrbButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerAssistant();
            }
        });

        activity.addContentView(miniOrbButton, btnParams);
    }

    public void triggerAssistant() {
        showOrb();
        if (edgeLightView != null && !isSportMode) {
            edgeLightView.showAppTheme("default", false);
        }
        startListening();
    }

    public void playWelcomeGreeting() {
        showOrb();
        if (edgeLightView != null) {
            edgeLightView.showAppTheme("default", false);
        }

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

    public void speak(String text) {
        if (isTtsReady && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ID1");
        }
    }

    public void startListening() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar");
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        speechRecognizer.startListening(intent);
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

    private void executeCommand(String cmd) {
        if (cmd.contains("مرحبا")) {
            speak("مرحبا، آمرني، شلون أقدر أساعدك؟");
        } else if (cmd.contains("إعدادات") || cmd.contains("أذونات") || cmd.contains("صلاحيات")) {
            speak("جاري فتح الإعدادات والأذونات");
            openAppSettings();
        } else if (cmd.contains("رياضي")) {
            isSportMode = true;
            int redColor = Color.parseColor("#E60012");
            orbView.setModeColor(redColor);
            orbView.setState(HyundaiOrbView.STATE_SPORT);
            if (miniOrbButton != null) miniOrbButton.setModeColor(redColor);
            if (edgeLightView != null) edgeLightView.showAppTheme("sport", true);
            speak("تم تفعيل الوضع الرياضي");
        } else if (cmd.contains("مريح") || cmd.contains("عادي")) {
            isSportMode = false;
            int blueColor = Color.parseColor("#00A8FF");
            orbView.setModeColor(blueColor);
            orbView.setState(HyundaiOrbView.STATE_IDLE);
            if (miniOrbButton != null) miniOrbButton.setModeColor(blueColor);
            if (edgeLightView != null) edgeLightView.hideEdgeLight();
            speak("تم تفعيل الوضع المريح");
        } else if (cmd.contains("ساعة") || cmd.contains("وقت")) {
            String time = new SimpleDateFormat("hh:mm a", new Locale("ar")).format(new Date());
            speak("الساعة الآن " + time);
        } else if (cmd.contains("تاريخ") || cmd.contains("يوم")) {
            String date = new SimpleDateFormat("EEEE، d MMMM", new Locale("ar")).format(new Date());
            speak("اليوم هو " + date);
        } else if (cmd.contains("فحص") || cmd.contains("معلومات") || cmd.contains("السيارة")) {
            speak("جاري فحص المركبة وعرض المعلومات");
