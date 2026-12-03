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
            if (edgeLightView != null && !isSportMode) edgeLightView.showAppTheme("default", false);
            context.sendBroadcast(new Intent("COM_ELANTRA_OPEN_VEHICLE_INFO"));
        } else if (cmd.contains("خرائط") || cmd.contains("طريق")) {
            speak("جاري تشغيل الخرائط");
            if (edgeLightView != null && !isSportMode) edgeLightView.showAppTheme("maps", false);
            openApp("com.google.android.apps.maps");
        } else if (cmd.contains("يوتيوب") || cmd.contains("قران") || cmd.contains("قرآن")) {
            speak("جاري فتح يوتيوب");
            if (edgeLightView != null && !isSportMode) edgeLightView.showAppTheme("youtube", false);
            openApp("com.google.android.youtube");
        } else if (cmd.contains("راديو")) {
            speak("جاري تشغيل الراديو");
            if (edgeLightView != null && !isSportMode) edgeLightView.showAppTheme("radio", false);
            openRadio();
        } else if (cmd.contains("موسيقى") || cmd.contains("أغاني") || cmd.contains("اغاني")) {
            speak("جاري فتح مشغل الموسيقى");
            if (edgeLightView != null && !isSportMode) edgeLightView.showAppTheme("music", false);
            openMusic();
        } else if (cmd.contains("اتصل") || cmd.contains("خابر")) {
            handleBluetoothCall(cmd);
        } else if (cmd.contains("فول") || cmd.contains("أعلى")) {
            setVolumeLevel(30);
            speak("تم رفع الصوت للحد الأقصى");
        } else if (cmd.contains("نص") || cmd.contains("نصف")) {
            setVolumeLevel(15);
            speak("تم ضبط الصوت على النصف");
        } else if (cmd.contains("كتم") || cmd.contains("صامت")) {
            setVolumeLevel(0);
            speak("تم كتم الصوت");
        } else if (cmd.contains("ارفع") || cmd.contains("علي")) {
            adjustVolumeStep(1);
            speak("تم رفع الصوت");
        } else if (cmd.contains("اخفض") || cmd.contains("وطي") || cmd.contains("نصي")) {
            adjustVolumeStep(-1);
            speak("تم خفض الصوت");
        } else if (cmd.contains("صوت") || cmd.contains("خلي")) {
            if (!extractAndSetVolume(cmd)) {
                speak("حدد درجة الصوت من صفر إلى ثلاثين");
            }
        } else {
            speak("أمر غير معروف، قلت: " + cmd);
        }

        startListening();
    }

    private void handleBluetoothCall(String cmd) {
        String target = cmd.replace("اتصل على", "")
                .replace("اتصل ب", "")
                .replace("اتصل", "")
                .replace("خابر على", "")
                .replace("خابر", "")
                .trim();

        if (target.isEmpty()) {
            speak("من تريد أن أتصل به؟");
            return;
        }

        String digits = target.replaceAll("[^0-9+]", "");
        if (digits.length() >= 5) {
            if (edgeLightView != null && !isSportMode) edgeLightView.showAppTheme("call", false);
            speak("جاري الاتصال بالرقم " + digits);
            dialNumber(digits);
            return;
        }

        String foundNumber = findContactNumber(target);
        if (foundNumber != null) {
            if (edgeLightView != null && !isSportMode) edgeLightView.showAppTheme("call", false);
            speak("جاري الاتصال على " + target);
            dialNumber(foundNumber);
        } else {
            speak("لم أجد الاسم " + target + " في جهات الاتصال");
        }
    }

    private String findContactNumber(String nameQuery) {
        Cursor cursor = null;
        try {
            Uri uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;
            String[] projection = new String[]{
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
            };
            cursor = context.getContentResolver().query(uri, projection, null, null, null);
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String name = cursor.getString(0);
                    String number = cursor.getString(1);
                    if (name != null && name.toLowerCase().contains(nameQuery.toLowerCase())) {
                        return number;
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        return null;
    }

    private void dialNumber(String phoneNumber) {
        try {
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + Uri.encode(phoneNumber)));
            callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(callIntent);
        } catch (Exception e) {
            try {
                Intent dialIntent = new Intent(Intent.ACTION_DIAL);
                dialIntent.setData(Uri.parse("tel:" + Uri.encode(phoneNumber)));
                dialIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(dialIntent);
            } catch (Exception ignored) {
                speak("تعذر إجراء الاتصال");
            }
        }
    }

    private boolean extractAndSetVolume(String cmd) {
        String numStr = cmd.replaceAll("[^0-9]", "");
        if (numStr.isEmpty()) return false;
        try {
            int level = Integer.parseInt(numStr);
            if (level > 30) level = 30;
            if (level < 0) level = 0;
            setVolumeLevel(level);
            speak("تم ضبط الصوت على " + level);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void setVolumeLevel(int levelOutOf30) {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audio != null) {
            int maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int targetVol = (levelOutOf30 * maxVol) / 30;
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, AudioManager.FLAG_SHOW_UI);
        }
    }

    private void adjustVolumeStep(int direction) {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audio != null) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
        }
    }

    private void openRadio() {
        if (!tryOpenPackageSilent("com.ts.MainUI") &&
            !tryOpenPackageSilent("com.android.fmradio") &&
            !tryOpenPackageSilent("com.microntek.radio")) {
            speak("تطبيق الراديو غير موجود");
        }
    }

    private void openMusic() {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_APP_MUSIC);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            speak("تطبيق الموسيقى غير موجود");
        }
    }

    private boolean tryOpenPackageSilent(String pkg) {
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        }
        return false;
    }

    private void openApp(String pkg) {
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } else {
            speak("التطبيق غير مثبت");
        }
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", context.getPackageName(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
                }
