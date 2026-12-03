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
import android.os.Build;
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
import android.view.WindowManager;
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
    private Dialog miniDialog;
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

    public void attachToActivity(final Activity activity) {
        if (activity == null) return;

        try {
            if (Build.VERSION.SDK_INT >= 23) {
                activity.requestPermissions(new String[]{
                        android.Manifest.permission.RECORD_AUDIO,
                        android.Manifest.permission.READ_CONTACTS,
                        android.Manifest.permission.CALL_PHONE
                }, 101);
            }
        } catch (Exception ignored) {}

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    ViewGroup rootView = (ViewGroup) activity.findViewById(android.R.id.content);
                    if (rootView != null) {
                        edgeLightView = new EdgeLightView(activity);
                        edgeLightView.setClickable(false);
                        edgeLightView.setFocusable(false);
                        FrameLayout.LayoutParams edgeParams = new FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                        );
                        rootView.addView(edgeLightView, edgeParams);
                    }

                    miniOrbButton = new HyundaiOrbView(activity);
                    miniOrbButton.setMiniButton(true);

                    miniDialog = new Dialog(activity);
                    miniDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
                    miniDialog.setContentView(miniOrbButton);
                    miniDialog.setCancelable(false);

                    Window win = miniDialog.getWindow();
                    if (win != null) {
                        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                        win.setLayout(130, 130);
                        WindowManager.LayoutParams lp = win.getAttributes();
                        lp.gravity = Gravity.BOTTOM | Gravity.RIGHT;
                        lp.x = 30;
                        lp.y = 30;
                        win.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
                        win.setAttributes(lp);
                    }

                    miniOrbButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            triggerAssistant();
                        }
                    });

                    miniDialog.show();
                } catch (Exception ignored) {}
            }
        }, 1000);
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
