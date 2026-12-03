package com.elantra.assistant;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VoiceHelper {

    private static final String TAG = "VoiceHelper";
    private static final int PERMISSION_REQUEST_CODE = 101;

    private final Context context;
    private Dialog miniDialog;
    private HyundaiOrbView miniOrbButton;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    public VoiceHelper(Context context) {
        this.context = context.getApplicationContext();
        initTextToSpeech();
    }

    private void initTextToSpeech() {
        try {
            tts = new TextToSpeech(context, new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS) {
                        int result = tts.setLanguage(new Locale("ar"));
                        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                            tts.setLanguage(Locale.getDefault());
                        }
                        ttsReady = true;
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "TTS init failed", e);
        }
    }

    public void attachToActivity(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                List<String> neededPermissions = new ArrayList<>();
                String[] candidates = new String[]{
                        android.Manifest.permission.RECORD_AUDIO,
                        android.Manifest.permission.READ_CONTACTS,
                        android.Manifest.permission.CALL_PHONE
                };
                for (String perm : candidates) {
                    if (activity.checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
                        neededPermissions.add(perm);
                    }
                }
                if (!neededPermissions.isEmpty()) {
                    activity.requestPermissions(neededPermissions.toArray(new String[0]), PERMISSION_REQUEST_CODE);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Permission request failed", e);
        }

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                try {
                    if (miniDialog != null && miniDialog.isShowing()) {
                        miniDialog.dismiss();
                    }

                    miniOrbButton = new HyundaiOrbView(activity);
                    miniOrbButton.setMiniButton(true);

                    float density = activity.getResources().getDisplayMetrics().density;
                    int sizePx = (int) (48 * density);
                    int marginPx = (int) (12 * density);

                    miniDialog = new Dialog(activity);
                    miniDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
                    miniDialog.setContentView(miniOrbButton);
                    miniDialog.setCancelable(false);
                    miniDialog.setCanceledOnTouchOutside(false);

                    Window win = miniDialog.getWindow();
                    if (win != null) {
                        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                        win.setLayout(sizePx, sizePx);
                        win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                        win.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);

                        WindowManager.LayoutParams lp = win.getAttributes();
                        lp.gravity = Gravity.BOTTOM | Gravity.END;
                        lp.x = marginPx;
                        lp.y = marginPx;
                        win.setAttributes(lp);
                    }

                    miniOrbButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            triggerAssistant();
                        }
                    });

                    miniDialog.show();
                } catch (Exception e) {
                    Log.e(TAG, "Failed to show mini orb", e);
                }
            }
        }, 1000);
    }

    public void triggerAssistant() {
        speak("أهلاً بك، كيف يمكنني مساعدتك؟");
    }

    public void openRadio() {
        String[] radioPackages = new String[]{
                "com.android.fmradio",
                "com.microntek.radio"
        };

        for (String pkg : radioPackages) {
            if (tryOpenPackageSilent(pkg)) {
                return;
            }
        }
        speak("تطبيق الراديو غير موجود");
    }

    public void openMusic() {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_APP_MUSIC);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return;
        } catch (Exception ignored) {
        }

        String[] fallbackMusicPackages = new String[]{
                "com.android.music",
                "com.microntek.music",
                "com.google.android.music"
        };

        for (String pkg : fallbackMusicPackages) {
            if (tryOpenPackageSilent(pkg)) {
                return;
            }
        }

        speak("تطبيق الموسيقى غير موجود");
    }

    public boolean tryOpenPackageSilent(String pkg) {
        try {
            if (pkg == null || pkg.isEmpty()) return false;
            Intent intent = context.getPackageManager().getLaunchIntentForPackage(pkg);
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to open package: " + pkg, e);
        }
        return false;
    }

    public void openApp(String pkg) {
        if (!tryOpenPackageSilent(pkg)) {
            speak("التطبيق غير مثبت");
        }
    }

    public void openAppSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package", context.getPackageName(), null));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to open app settings", e);
            speak("تعذر فتح إعدادات التطبيق");
        }
    }

    public void speak(String text) {
        if (text == null || text.isEmpty()) return;
        try {
            if (tts != null && ttsReady) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "assistant_utterance");
                } else {
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
                }
            } else {
                Log.d(TAG, "TTS message: " + text);
            }
        } catch (Exception e) {
            Log.e(TAG, "Speak failed", e);
        }
    }

    public void destroy() {
        try {
            if (miniDialog != null) {
                if (miniDialog.isShowing()) {
                    miniDialog.dismiss();
                }
                miniDialog = null;
            }
        } catch (Exception ignored) {
        }

        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
                tts = null;
            }
        } catch (Exception ignored) {
        }
    }
}
