package com.elantra.assistant;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

public class VoiceHelper {

    private static VoiceHelper instance;
    private EdgeLightView edgeLightView;
    private HyundaiOrbView miniOrbButton;

    public static synchronized VoiceHelper getInstance() {
        if (instance == null) {
            instance = new VoiceHelper();
        }
        return instance;
    }

    public void attachToActivity(final Activity activity) {
        if (activity == null) return;

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    ViewGroup rootView = (ViewGroup) activity.findViewById(android.R.id.content);
                    if (rootView == null) return;

                    // 1. الإضاءة المحيطية (غير قابلة للمس حتى لا تمنع لمس أزرار الشاشة)
                    edgeLightView = new EdgeLightView(activity);
                    edgeLightView.setClickable(false);
                    edgeLightView.setFocusable(false);
                    FrameLayout.LayoutParams edgeParams = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                    );
                    rootView.addView(edgeLightView, edgeParams);

                    // 2. الكرة العائمة المصغرة في الزاوية السفلية اليمنى
                    miniOrbButton = new HyundaiOrbView(activity);
                    miniOrbButton.setMiniButton(true);

                    FrameLayout.LayoutParams btnParams = new FrameLayout.LayoutParams(130, 130);
                    btnParams.gravity = Gravity.BOTTOM | Gravity.RIGHT;
                    btnParams.setMargins(35, 35, 35, 35);

                    miniOrbButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            triggerAssistant();
                        }
                    });

                    rootView.addView(miniOrbButton, btnParams);
                    miniOrbButton.bringToFront();
                } catch (Exception ignored) {
                }
            }
        }, 1200);
    }

    public void triggerAssistant() {
        if (edgeLightView != null) {
            edgeLightView.setVisibility(View.VISIBLE);
        }
    }
}
