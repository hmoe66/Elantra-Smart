public void attachToActivity(final Activity activity) {
    if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;

    // 1. التحقق وطلب الأذونات غير الممنوحة فقط
    try {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            java.util.List<String> neededPermissions = new java.util.ArrayList<>();
            String[] candidates = new String[]{
                    android.Manifest.permission.RECORD_AUDIO,
                    android.Manifest.permission.READ_CONTACTS,
                    android.Manifest.permission.CALL_PHONE
            };
            for (String perm : candidates) {
                if (activity.checkSelfPermission(perm) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    neededPermissions.add(perm);
                }
            }
            if (!neededPermissions.isEmpty()) {
                activity.requestPermissions(neededPermissions.toArray(new String[0]), 101);
            }
        }
    } catch (Exception e) {
        android.util.Log.e("AssistantOrb", "Permission request failed", e);
    }

    // 2. إظهار الكرة الصغيرة بعد التحقق من حالة الـ Activity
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

                int sizePx = (int) (48 * activity.getResources().getDisplayMetrics().density);
                int marginPx = (int) (12 * activity.getResources().getDisplayMetrics().density);

                miniDialog = new Dialog(activity);
                miniDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
                miniDialog.setContentView(miniOrbButton);
                miniDialog.setCancelable(false);
                miniDialog.setCanceledOnTouchOutside(false);

                Window win = miniDialog.getWindow();
                if (win != null) {
                    win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                    win.setLayout(sizePx, sizePx);
                    win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                    win.addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);

                    android.view.WindowManager.LayoutParams lp = win.getAttributes();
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
                android.util.Log.e("AssistantOrb", "Failed to show mini orb", e);
            }
        }
    }, 1000);
}
