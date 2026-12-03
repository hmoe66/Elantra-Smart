public void attachToActivity(final Activity activity) {
        if (activity == null) return;

        // 1. طلب أذونات الميكروفون وجهات الاتصال والهاتف تلقائياً عند التشغيل
        try {
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                activity.requestPermissions(new String[]{
                        android.Manifest.permission.RECORD_AUDIO,
                        android.Manifest.permission.READ_CONTACTS,
                        android.Manifest.permission.CALL_PHONE
                }, 101);
            }
        } catch (Exception ignored) {}

        // 2. إظهار الكرة الصغيرة كنافذة عائمة فوق كل عناصر الشاشة
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    miniOrbButton = new HyundaiOrbView(activity);
                    miniOrbButton.setMiniButton(true);

                    Dialog miniDialog = new Dialog(activity);
                    miniDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
                    miniDialog.setContentView(miniOrbButton);
                    miniDialog.setCancelable(false);

                    Window win = miniDialog.getWindow();
                    if (win != null) {
                        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                        win.setLayout(130, 130);
                        android.view.WindowManager.LayoutParams lp = win.getAttributes();
                        lp.gravity = Gravity.BOTTOM | Gravity.RIGHT;
                        lp.x = 30;
                        lp.y = 30;
                        // السماح بلمس بقية أزرار اللانشر خلف النافذة الصغيرة
                        win.addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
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
