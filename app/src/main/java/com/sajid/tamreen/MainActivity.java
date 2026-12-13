package com.sajid.tamreen;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.Calendar;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Vibrator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.media.AudioManager;
import android.media.ToneGenerator;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root, content, nav, pageContent;
    private int page = 0;
    private boolean dark = false, vibration = true, sound = false;
    private boolean running = false, paused = false;
    private boolean reminderEnabled = false;
    private int reminderHour = 8, reminderMinute = 0;
    private int tasbeeh = 0, remaining = 4, phase = 0;
    private String selectedDhikr = "سبحان الله";
    private CountDownTimer timer;
    private TextView breathPhase, breathTimer, breathDhikr, tasbeehNumber;
    private Button breathStart;
    private final String[] adhkar = {"سبحان الله", "الحمد لله", "لا إله إلا الله", "الله أكبر", "أستغفر الله", "اللهم صلِّ وسلم على نبينا محمد"};

    private int bg, surface, text, muted, accent, accentSoft, line;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("tamreen", MODE_PRIVATE);
        reminderEnabled = prefs.getBoolean("reminder_enabled", false);
        reminderHour = prefs.getInt("reminder_hour", 8);
        reminderMinute = prefs.getInt("reminder_minute", 0);
        createNotificationChannel();
        requestNotificationPermission();
        if (reminderEnabled) scheduleReminder();
        dark = prefs.getBoolean("dark", false);
        vibration = prefs.getBoolean("vibration", true);
        sound = prefs.getBoolean("sound", false);
        tasbeeh = prefs.getInt("tasbeeh", 0);
        selectedDhikr = prefs.getString("dhikr", "سبحان الله");
        applyPalette();
        showPage(0);
    }

    private void applyPalette() {
        if (dark) {
            bg = Color.rgb(17, 29, 27); surface = Color.rgb(28, 43, 39); text = Color.rgb(239, 245, 239);
            muted = Color.rgb(171, 190, 181); accent = Color.rgb(119, 190, 159); accentSoft = Color.rgb(43, 75, 63); line = Color.rgb(54, 72, 65);
        } else {
            bg = Color.rgb(244, 247, 243); surface = Color.WHITE; text = Color.rgb(36, 55, 47);
            muted = Color.rgb(111, 130, 119); accent = Color.rgb(54, 126, 99); accentSoft = Color.rgb(224, 239, 229); line = Color.rgb(226, 234, 227);
        }
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }

    private void showPage(int which) {
        page = which;
        applyPalette();
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(bg);
        setContentView(root);
        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.VERTICAL); header.setPadding(dp(22), dp(20), dp(22), dp(10));
        TextView brand = label("تَمْرِين", 25, text, true); header.addView(brand);
        TextView sub = label("تنفّس بهدوء، واذكر الله، وداوم على التمرين", 13, muted, false); header.addView(sub);
        root.addView(header);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(18), dp(8), dp(18), dp(20)); pageContent = content;
        scroll.addView(content); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (which == 0) homePage(); else if (which == 1) breathingPage(); else if (which == 2) tasbeehPage(); else settingsPage();
        buildNav();
    }

    private void homePage() {
        card();
        TextView welcome = label("خذ لحظة هدوء", 22, text, true); content.addView(welcome);
        addSpace(content, 8);
        content.addView(label("تنفّس بهدوء، واذكر الله، ولا تستعجل. اجعل اللحظة مريحة لك.", 15, muted, false));
        closeCard();
        addSpace(content, 14);
        sectionTitle("ابدأ من هنا");
        actionCard("🌿  تمرين التنفس", "شهيق ٤ • توقف ٢ • زفير ٦ ثوانٍ", "ابدأ التمرين", () -> showPage(1));
        actionCard("📿  المسبحة الإلكترونية", "عداد بسيط يحفظ عدد تسبيحاتك", "افتح المسبحة", () -> showPage(2));
        addSpace(content, 8);
        card(); content.addView(label("تذكير لطيف", 16, accent, true));
        content.addView(label("لا تضغط على نفسك. أوقف التمرين أو خذ نفساً طبيعياً متى احتجت.", 14, muted, false)); closeCard();
    }

    private void breathingPage() {
        sectionTitle("تمرين التنفس");
        card();
        TextView intro = label("تنفّس بشكل طبيعي ومريح", 17, text, true); intro.setGravity(Gravity.CENTER); content.addView(intro);
        addSpace(content, 16);
        breathPhase = label("استعد", 25, accent, true); breathPhase.setGravity(Gravity.CENTER); content.addView(breathPhase);
        breathTimer = label("٤", 58, text, true); breathTimer.setGravity(Gravity.CENTER); content.addView(breathTimer);
        addSpace(content, 8);
        TextView pattern = label("شهيق ٤ ثوانٍ   •   توقف ٢ ثانية   •   زفير ٦ ثوانٍ", 13, muted, false); pattern.setGravity(Gravity.CENTER); content.addView(pattern);
        addSpace(content, 14);
        breathDhikr = label("أثناء الزفير: " + selectedDhikr, 15, accent, true); breathDhikr.setGravity(Gravity.CENTER); content.addView(breathDhikr);
        addSpace(content, 16);
        breathStart = button("ابدأ التمرين", true); content.addView(breathStart);
        breathStart.setOnClickListener(v -> { if (!running) startBreathing(); else if (paused) resumeBreathing(); else pauseBreathing(); });
        addSpace(content, 10);
        Button stop = button("إنهاء التمرين", false); content.addView(stop); stop.setOnClickListener(v -> stopBreathing());
        closeCard();
        addSpace(content, 12);
        Button choose = button("اختيار الذكر", false); content.addView(choose); choose.setOnClickListener(v -> chooseDhikr());
    }

    private void startBreathing() {
        running = true; paused = false; phase = 0; remaining = 4;
        if (breathStart != null) breathStart.setText("إيقاف مؤقت");
        updateBreath(); tick();
    }
    private void resumeBreathing() { paused = false; breathStart.setText("إيقاف مؤقت"); tick(); }
    private void pauseBreathing() { paused = true; if (timer != null) timer.cancel(); breathStart.setText("متابعة التمرين"); breathPhase.setText("متوقف مؤقتاً"); }
    private void stopBreathing() {
        if (timer != null) timer.cancel(); running = false; paused = false; phase = 0; remaining = 4;
        if (breathStart != null) breathStart.setText("ابدأ التمرين");
        if (breathPhase != null) breathPhase.setText("استعد"); if (breathTimer != null) breathTimer.setText("٤");
    }
    private void tick() {
        if (!running || paused) return;
        timer = new CountDownTimer(remaining * 1000L, 1000L) {
            @Override public void onTick(long ms) { remaining = (int)Math.ceil(ms / 1000.0); updateBreath(); }
            @Override public void onFinish() { advancePhase(); }
        }.start();
    }
    private void advancePhase() {
        if (!running || paused) return;
        phase = (phase + 1) % 3;
        remaining = phase == 0 ? 4 : (phase == 1 ? 2 : 6);
        updateBreath(); if (vibration) vibrate(35); if (sound) tone(); tick();
    }
    private void updateBreath() {
        if (breathPhase == null) return;
        String stage = phase == 0 ? "شهيق" : (phase == 1 ? "توقف" : "زفير");
        breathPhase.setText(stage); breathTimer.setText(arabicNumber(remaining));
        breathDhikr.setVisibility(phase == 2 ? View.VISIBLE : View.INVISIBLE);
        breathDhikr.setText("أثناء الزفير: " + selectedDhikr);
    }
    private void chooseDhikr() {
        new AlertDialog.Builder(this).setTitle("اختر الذكر أثناء الزفير").setSingleChoiceItems(adhkar, java.util.Arrays.asList(adhkar).indexOf(selectedDhikr), (d, which) -> {
            selectedDhikr = adhkar[which]; prefs.edit().putString("dhikr", selectedDhikr).apply(); d.dismiss();
            if (breathDhikr != null) breathDhikr.setText("أثناء الزفير: " + selectedDhikr);
        }).setNegativeButton("إلغاء", null).show();
    }

    private void tasbeehPage() {
        sectionTitle("المسبحة الإلكترونية");
        card();
        TextView hint = label("سبّح على مهل وطمأنينة", 16, muted, false); hint.setGravity(Gravity.CENTER); content.addView(hint);
        addSpace(content, 20);
        tasbeehNumber = label(arabicNumber(tasbeeh), 64, text, true); tasbeehNumber.setGravity(Gravity.CENTER); content.addView(tasbeehNumber);
        TextView caption = label("إجمالي التسبيحات", 13, muted, false); caption.setGravity(Gravity.CENTER); content.addView(caption);
        addSpace(content, 20);
        Button count = button("تسبيح  +", true); count.setTextSize(20); content.addView(count);
        count.setOnClickListener(v -> { tasbeeh++; prefs.edit().putInt("tasbeeh", tasbeeh).apply(); tasbeehNumber.setText(arabicNumber(tasbeeh)); if (vibration) vibrate(22); if (sound) tone(); });
        addSpace(content, 12);
        Button reset = button("تصفير العداد", false); content.addView(reset);
        reset.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("تصفير العداد؟").setMessage("هل تريد إعادة العداد إلى الصفر؟").setNegativeButton("إلغاء", null).setPositiveButton("تصفير", (d,w) -> { tasbeeh=0; prefs.edit().putInt("tasbeeh",0).apply(); tasbeehNumber.setText("٠"); }).show());
        closeCard();
    }

    private void settingsPage() {
        sectionTitle("الإعدادات");
        card();
        content.addView(label("منبّه التمرين", 18, text, true));
        addSpace(content, 6);
        content.addView(label("اختر وقتاً يصلك فيه إشعار يومي لتذكيرك بتمرين التنفس.", 13, muted, false));
        addSpace(content, 12);
        Button timeButton = button("وقت التذكير: " + formatTime(reminderHour, reminderMinute), false);
        content.addView(timeButton);
        timeButton.setOnClickListener(v -> new TimePickerDialog(this, (view, hour, minute) -> {
            reminderHour = hour; reminderMinute = minute;
            prefs.edit().putInt("reminder_hour", hour).putInt("reminder_minute", minute).apply();
            timeButton.setText("وقت التذكير: " + formatTime(hour, minute));
            if (reminderEnabled) scheduleReminder();
        }, reminderHour, reminderMinute, false).show());
        addSpace(content, 8);
        Button reminderButton = button(reminderEnabled ? "إيقاف التذكير اليومي" : "تفعيل التذكير اليومي", true);
        content.addView(reminderButton);
        reminderButton.setOnClickListener(v -> {
            reminderEnabled = !reminderEnabled;
            prefs.edit().putBoolean("reminder_enabled", reminderEnabled).apply();
            if (reminderEnabled) { scheduleReminder(); requestNotificationPermission(); Toast.makeText(this, "تم تفعيل تذكير التمرين", Toast.LENGTH_SHORT).show(); }
            else { cancelReminder(); Toast.makeText(this, "تم إيقاف التذكير", Toast.LENGTH_SHORT).show(); }
            showPage(3);
        });
        closeCard();
        addSpace(content, 12);
        settingRow("الوضع الداكن", dark ? "مفعّل" : "متوقف", () -> { dark = !dark; prefs.edit().putBoolean("dark", dark).apply(); showPage(3); });
        settingRow("الاهتزاز", vibration ? "مفعّل" : "متوقف", () -> { vibration = !vibration; prefs.edit().putBoolean("vibration", vibration).apply(); showPage(3); });
        settingRow("الصوت الخفيف", sound ? "مفعّل" : "متوقف", () -> { sound = !sound; prefs.edit().putBoolean("sound", sound).apply(); showPage(3); });
        addSpace(content, 14);
        card(); content.addView(label("عن تمرين", 17, text, true)); addSpace(content, 6);
        content.addView(label("تطبيق للتنفس الهادئ والذكر والمسبحة مع تذكير يومي بموعد التمرين. يعمل دون إنترنت.", 14, muted, false));
        addSpace(content, 10);
        content.addView(label("برعاية البرنامج الإرشادي المعرفي السلوكي الديني (CBR)", 13, accent, true)); closeCard();
        addSpace(content, 12);
        TextView version = label("الإصدار 1.0", 12, muted, false); version.setGravity(Gravity.CENTER); content.addView(version);
    }

    private String formatTime(int hour, int minute) {
        Calendar c = Calendar.getInstance(); c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, minute);
        return String.format(java.util.Locale.getDefault(), "%02d:%02d", hour, minute);
    }
    private PendingIntent reminderPendingIntent() {
        android.content.Intent intent = new android.content.Intent(this, ReminderReceiver.class);
        return PendingIntent.getBroadcast(this, 721, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    private void scheduleReminder() {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (am == null) return;
        Calendar when = Calendar.getInstance();
        when.set(Calendar.HOUR_OF_DAY, reminderHour); when.set(Calendar.MINUTE, reminderMinute); when.set(Calendar.SECOND, 0); when.set(Calendar.MILLISECOND, 0);
        if (when.getTimeInMillis() <= System.currentTimeMillis()) when.add(Calendar.DAY_OF_YEAR, 1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), reminderPendingIntent());
    }
    private void cancelReminder() {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (am != null) am.cancel(reminderPendingIntent());
    }
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel("tamreen_reminders", "تذكير التمرين", android.app.NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("إشعار يومي بموعد تمرين التنفس");
            android.app.NotificationManager manager = getSystemService(android.app.NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 730);
        }
    }

    private void settingRow(String title, String state, Runnable action) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(16), dp(16), dp(16), dp(16));
        row.setBackground(round(surface, 18, line));
        TextView name = label(title, 16, text, true); row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = label(state + "   ›", 14, accent, true); row.addView(value);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.bottomMargin=dp(10); content.addView(row,lp); row.setOnClickListener(v -> action.run());
    }
    private void actionCard(String title, String desc, String action, Runnable run) {
        card(); content.addView(label(title, 18, text, true)); addSpace(content, 5); content.addView(label(desc, 13, muted, false)); addSpace(content, 12);
        Button b=button(action,true); content.addView(b); b.setOnClickListener(v -> run.run()); closeCard(); addSpace(content,10);
    }
    private void sectionTitle(String s) { TextView t=label(s,19,text,true); t.setPadding(dp(2),dp(4),dp(2),dp(12)); content.addView(t); }
    private void card() { LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(18),dp(18),dp(18),dp(18)); c.setBackground(round(surface,22,line)); pageContent.addView(c,new LinearLayout.LayoutParams(-1,-2)); content=c; }
    private void closeCard() { content=pageContent; }
    private void buildNav() {
        nav = new LinearLayout(this); nav.setOrientation(LinearLayout.HORIZONTAL); nav.setPadding(dp(6),dp(8),dp(6),dp(8)); nav.setBackgroundColor(surface);
        String[] names={"الرئيسية","التنفس","التسبيح","الإعدادات"}; String[] icons={"⌂","◉","۞","⚙"};
        for(int i=0;i<4;i++){ final int index=i; LinearLayout item=new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL); item.setGravity(Gravity.CENTER); TextView ic=label(icons[i],21,i==page?accent:muted,true); ic.setGravity(Gravity.CENTER); TextView tx=label(names[i],11,i==page?accent:muted,i==page); tx.setGravity(Gravity.CENTER); item.addView(ic); item.addView(tx); nav.addView(item,new LinearLayout.LayoutParams(0,-2,1)); item.setOnClickListener(v -> { if (running && page==1 && index!=1) stopBreathing(); showPage(index); }); }
        root.addView(nav);
    }
    private TextView label(String s,int size,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.RIGHT); t.setTextDirection(View.TEXT_DIRECTION_RTL); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
    private Button button(String s,boolean primary){ Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(15); b.setTextColor(primary?Color.WHITE:accent); b.setBackground(round(primary?accent:accentSoft,16,primary?accent:line)); b.setPadding(dp(12),dp(9),dp(12),dp(9)); return b; }
    private GradientDrawable round(int color,int radius,int stroke){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); d.setStroke(dp(1),stroke); return d; }
    private void addSpace(LinearLayout box,int h){ View v=new View(this); box.addView(v,new LinearLayout.LayoutParams(1,dp(h))); }
    private int dp(float n){ return (int)(n*getResources().getDisplayMetrics().density+0.5f); }
    private String arabicNumber(int n){ String s=String.valueOf(n); return s.replace('0','٠').replace('1','١').replace('2','٢').replace('3','٣').replace('4','٤').replace('5','٥').replace('6','٦').replace('7','٧').replace('8','٨').replace('9','٩'); }
    private void vibrate(long ms){ try { Vibrator v=(Vibrator)getSystemService(Context.VIBRATOR_SERVICE); if(v!=null && v.hasVibrator()) v.vibrate(ms); } catch(Exception ignored){} }
    private void tone(){ try { ToneGenerator t=new ToneGenerator(AudioManager.STREAM_SYSTEM,35); t.startTone(ToneGenerator.TONE_PROP_BEEP,65); } catch(Exception ignored){} }
    @Override protected void onPause(){ super.onPause(); if(timer!=null) timer.cancel(); if(running && !paused){ paused=true; if(breathStart!=null) breathStart.setText("متابعة التمرين"); } }
    @Override protected void onDestroy(){ if(timer!=null)timer.cancel(); super.onDestroy(); }
}