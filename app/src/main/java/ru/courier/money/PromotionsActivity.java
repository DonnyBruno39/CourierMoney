package ru.courier.money;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class PromotionsActivity extends Activity {
    private static final String PREFS = "courier_money";
    private static final String ORDERS_KEY = "simple_orders_v1";
    private static final String PROMOTIONS_KEY = "promotions_v1";
    private final ArrayList<Promotion> promotions = new ArrayList<>();
    private final ArrayList<OrderRecord> orders = new ArrayList<>();
    private final DecimalFormat number = new DecimalFormat("#,##0.##");
    private LinearLayout list;
    private TextView empty;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        loadData();
        buildScreen();
        refresh();
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private TextView text(String value, int size, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private LinearLayout.LayoutParams full() { return new LinearLayout.LayoutParams(-1, -2); }
    private EditText field(String hint, boolean numeric) {
        EditText e = new EditText(this);
        e.setSingleLine(true); e.setTextSize(16); e.setHint(hint);
        e.setInputType(numeric ? 2 : 1);
        e.setPadding(dp(12), dp(8), dp(12), dp(8));
        e.setBackground(shape(Color.WHITE, 0xffdce3eb, 10));
        return e;
    }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false);
        b.setTextSize(14); b.setTextColor(0xff174f83);
        b.setBackground(shape(0xfff0f5fb, 0xffd5e0ec, 10));
        return b;
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));
        root.setBackgroundColor(0xfff4f6f9);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(16), dp(15), dp(16), dp(15));
        header.setBackground(shape(0xffe7f0fc, 0xffd6e2f1, 16));
        header.addView(text("Акции", 25, true, 0xff172b40), full());
        header.addView(text("Цели на период и ежедневные временные интервалы", 14, false, 0xff607287), full());
        root.addView(header, full());

        Button addPeriod = button("＋  Добавить акцию на период");
        addPeriod.setTextColor(Color.WHITE);
        addPeriod.setBackground(shape(0xff2475c5, 0, 12));
        LinearLayout.LayoutParams p = full(); p.topMargin = dp(12);
        root.addView(addPeriod, p);
        addPeriod.setOnClickListener(v -> showPeriodDialog());

        Button addDaily = button("＋  Добавить ежедневную акцию");
        addDaily.setTextColor(Color.WHITE);
        addDaily.setBackground(shape(0xff176b55, 0, 12));
        LinearLayout.LayoutParams p2 = full(); p2.topMargin = dp(8);
        root.addView(addDaily, p2);
        addDaily.setOnClickListener(v -> showDailyDialog());

        TextView hint = text("Ежедневные акции считаются отдельно за каждый день и только в заданное время. Мультизаказ засчитывается по фактическому количеству заказов.", 13, false, 0xff68798b);
        hint.setPadding(dp(2), dp(10), dp(2), dp(8));
        root.addView(hint, full());

        empty = text("Акций пока нет. Добавь акцию на период или ежедневный интервал.", 15, false, 0xff7a8795);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(12), dp(28), dp(12), dp(28));
        root.addView(empty, full());

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list, full());

        scroll.addView(root);
        setContentView(scroll);
    }

    private void showPeriodDialog() {
        LinearLayout box = dialogBox();
        EditText name = field("Название акции", false);
        EditText target = field("Сколько заказов нужно выполнить", true);
        box.addView(label("Название"), full()); box.addView(name, full());
        addGap(box, 8); box.addView(label("Цель за весь период"), full()); box.addView(target, full());

        Calendar today = Calendar.getInstance();
        final Calendar start = (Calendar) today.clone();
        final Calendar end = (Calendar) today.clone();
        final boolean[] startChosen = {false};
        final boolean[] endChosen = {false};
        TextView dates = text("Начало: не выбрано\nОкончание: не выбрано", 14, false, 0xff40556b);
        dates.setPadding(0, dp(10), 0, dp(4));
        Button chooseStart = button("Выбрать дату начала");
        Button chooseEnd = button("Выбрать дату окончания");
        box.addView(chooseStart, full()); box.addView(chooseEnd, full()); box.addView(dates, full());

        chooseStart.setOnClickListener(v -> new DatePickerDialog(this, (view,y,m,d) -> {
            start.set(y,m,d); startChosen[0]=true; updateDateLabel(dates,start,end,startChosen[0],endChosen[0]);
        }, start.get(Calendar.YEAR),start.get(Calendar.MONTH),start.get(Calendar.DAY_OF_MONTH)).show());
        chooseEnd.setOnClickListener(v -> new DatePickerDialog(this, (view,y,m,d) -> {
            end.set(y,m,d); endChosen[0]=true; updateDateLabel(dates,start,end,startChosen[0],endChosen[0]);
        }, end.get(Calendar.YEAR),end.get(Calendar.MONTH),end.get(Calendar.DAY_OF_MONTH)).show());

        new AlertDialog.Builder(this).setTitle("Новая акция на период").setView(box)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Далее", (d,w) -> {
                String n=name.getText().toString().trim();
                int goal=parseInt(target.getText().toString());
                if(n.isEmpty() || goal<1 || !startChosen[0] || !endChosen[0] || end.before(start)) {
                    Toast.makeText(this,"Заполни название, цель и корректные даты",Toast.LENGTH_LONG).show(); return;
                }
                chooseWorkDates(n,goal,start,end);
            }).show();
    }

    private void chooseWorkDates(String name, int goal, Calendar start, Calendar end) {
        ArrayList<String> keys = new ArrayList<>();
        Calendar c=(Calendar)start.clone();
        c.set(Calendar.HOUR_OF_DAY,0); c.set(Calendar.MINUTE,0); c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0);
        Calendar last=(Calendar)end.clone(); last.set(Calendar.HOUR_OF_DAY,0); last.set(Calendar.MINUTE,0); last.set(Calendar.SECOND,0); last.set(Calendar.MILLISECOND,0);
        while(!c.after(last) && keys.size()<100) { keys.add(dayKey(c)); c.add(Calendar.DATE,1); }
        String[] labels=new String[keys.size()];
        boolean[] checked=new boolean[keys.size()];
        for(int i=0;i<keys.size();i++) {
            Calendar day=parseDay(keys.get(i));
            labels[i]=dateFormat.format(day.getTime())+" · "+weekday(day);
            int dow=day.get(Calendar.DAY_OF_WEEK);
            checked[i]=(dow!=Calendar.SATURDAY && dow!=Calendar.SUNDAY);
        }
        new AlertDialog.Builder(this).setTitle("Выбери рабочие дни")
            .setMultiChoiceItems(labels,checked,(dialog,which,isChecked)->checked[which]=isChecked)
            .setNegativeButton("Назад", (dialog,which)->showPeriodDialog())
            .setPositiveButton("Сохранить", (dialog,which)->{
                Set<String> selected=new HashSet<>();
                for(int i=0;i<keys.size();i++) if(checked[i]) selected.add(keys.get(i));
                if(selected.isEmpty()) { Toast.makeText(this,"Выбери хотя бы один рабочий день",Toast.LENGTH_LONG).show(); return; }
                Promotion p=new Promotion(); p.id=System.currentTimeMillis(); p.type="period"; p.name=name; p.target=goal;
                p.start=dayKey(start); p.end=dayKey(end); p.workDays=selected;
                promotions.add(p); savePromotions(); refresh();
                Toast.makeText(this,"Акция добавлена",Toast.LENGTH_SHORT).show();
            }).show();
    }

    private void showDailyDialog() {
        LinearLayout box=dialogBox();
        EditText name=field("Например, Утренняя акция",false);
        EditText target=field("Цель заказов за один интервал",true);
        box.addView(label("Название"),full()); box.addView(name,full());
        addGap(box,8); box.addView(label("Цель за каждый день"),full()); box.addView(target,full());
        final int[] from={8*60}, to={13*60};
        TextView time=text("Время: 08:00 – 13:00",15,true,0xff28435d);
        Button morning=button("Утро · 08:00–13:00");
        Button evening=button("Вечер · 19:00–23:59");
        Button custom=button("Настроить своё время");
        box.addView(morning,full()); box.addView(evening,full()); box.addView(custom,full()); box.addView(time,full());
        morning.setOnClickListener(v->{from[0]=480;to[0]=780;time.setText("Время: 08:00 – 13:00");});
        evening.setOnClickListener(v->{from[0]=1140;to[0]=1439;time.setText("Время: 19:00 – 23:59");});
        custom.setOnClickListener(v->{
            TimePickerDialog a=new TimePickerDialog(this,(view,h,m)->{
                from[0]=h*60+m;
                TimePickerDialog b=new TimePickerDialog(this,(view2,h2,m2)->{
                    to[0]=h2*60+m2;
                    time.setText("Время: "+clock(from[0])+" – "+clock(to[0]));
                },19,0,true); b.setTitle("Время окончания"); b.show();
            },8,0,true); a.setTitle("Время начала"); a.show();
        });

        new AlertDialog.Builder(this).setTitle("Новая ежедневная акция").setView(box)
            .setNegativeButton("Отмена",null)
            .setPositiveButton("Добавить",(d,w)->{
                String n=name.getText().toString().trim(); int goal=parseInt(target.getText().toString());
                if(n.isEmpty()||goal<1||to[0]<from[0]) {
                    Toast.makeText(this,"Проверь название, цель и время",Toast.LENGTH_LONG).show(); return;
                }
                Promotion p=new Promotion(); p.id=System.currentTimeMillis(); p.type="daily"; p.name=n; p.target=goal;
                p.from=from[0]; p.to=to[0]; promotions.add(p); savePromotions(); refresh();
                Toast.makeText(this,"Ежедневная акция добавлена",Toast.LENGTH_SHORT).show();
            }).show();
    }

    private LinearLayout dialogBox() {
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20),dp(4),dp(20),0); return box;
    }
    private TextView label(String s) { return text(s,13,false,0xff68798b); }
    private void addGap(LinearLayout box,int h) { TextView gap=new TextView(this); box.addView(gap,new LinearLayout.LayoutParams(1,dp(h))); }
    private void updateDateLabel(TextView view,Calendar a,Calendar b,boolean ac,boolean bc) {
        view.setText("Начало: "+(ac?dateFormat.format(a.getTime()):"не выбрано")+"\nОкончание: "+(bc?dateFormat.format(b.getTime()):"не выбрано"));
    }

    private void refresh() {
        list.removeAllViews();
        empty.setVisibility(promotions.isEmpty()?android.view.View.VISIBLE:android.view.View.GONE);
        ArrayList<Promotion> copy=new ArrayList<>(promotions);
        Collections.reverse(copy);
        for(Promotion p:copy) addPromotionCard(p);
    }

    private void addPromotionCard(Promotion p) {
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15),dp(13),dp(15),dp(13)); card.setBackground(shape(Color.WHITE,0xffe2e7ed,14));
        card.addView(text(p.name,18,true,0xff1d2c3b),full());
        String details;
        if("daily".equals(p.type)) {
            int done=countDaily(p,Calendar.getInstance());
            int left=Math.max(0,p.target-done);
            details="Ежедневно · "+clock(p.from)+"–"+clock(p.to)+"\nЦель: "+p.target+" заказов за день\nСегодня: "+done+" / "+p.target+" · осталось "+left;
            if(done>=p.target) details+="\nЦель на сегодня выполнена!";
        } else {
            int done=countPeriod(p);
            int remaining=Math.max(0,p.target-done);
            int workRemaining=remainingWorkDays(p);
            int workTotal=p.workDays.size();
            int elapsed=elapsedWorkDays(p);
            int expected=workTotal==0?0:(int)Math.ceil((double)p.target*elapsed/workTotal);
            int perDay=workRemaining==0?0:(int)Math.ceil((double)remaining/workRemaining);
            details="Период: "+formatKey(p.start)+" – "+formatKey(p.end)
                +"\nВыполнено: "+done+" / "+p.target+" · осталось "+remaining
                +"\nРабочих дней осталось: "+workRemaining
                +"\nНужно делать в день: "+(remaining==0?0:perDay);
            if(remaining==0) details+="\nЦель выполнена!";
            else if(workRemaining==0) details+="\nНет оставшихся рабочих дней — измени календарь.";
            else if(done>=expected) details+="\nИдёшь с опережением плана.";
            else details+="\nОтстаёшь от планового темпа.";
        }
        TextView info=text(details,14,false,0xff68798b); info.setPadding(0,dp(7),0,dp(5)); card.addView(info,full());
        if("period".equals(p.type)) {
            Button calendar=button("Изменить рабочие дни");
            calendar.setOnClickListener(v->editWorkDays(p));
            card.addView(calendar,full());
        }
        Button remove=button("Удалить акцию");
        remove.setTextColor(0xffa43e3e);
        remove.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Удалить акцию?")
            .setMessage(p.name).setNegativeButton("Отмена",null)
            .setPositiveButton("Удалить",(d,w)->{promotions.remove(p);savePromotions();refresh();}).show());
        LinearLayout.LayoutParams rp=full(); rp.topMargin=dp(5); card.addView(remove,rp);
        LinearLayout.LayoutParams cp=full(); cp.bottomMargin=dp(9); list.addView(card,cp);
    }

    private void editWorkDays(Promotion p) {
        ArrayList<String> keys=new ArrayList<>(); Calendar c=parseDay(p.start), last=parseDay(p.end);
        while(!c.after(last)&&keys.size()<100){keys.add(dayKey(c));c.add(Calendar.DATE,1);}
        String[] labels=new String[keys.size()]; boolean[] checked=new boolean[keys.size()];
        for(int i=0;i<keys.size();i++){Calendar day=parseDay(keys.get(i));labels[i]=dateFormat.format(day.getTime())+" · "+weekday(day);checked[i]=p.workDays.contains(keys.get(i));}
        new AlertDialog.Builder(this).setTitle("Рабочие дни: "+p.name)
            .setMultiChoiceItems(labels,checked,(d,w,on)->checked[w]=on)
            .setNegativeButton("Отмена",null)
            .setPositiveButton("Сохранить",(d,w)->{
                p.workDays.clear();for(int i=0;i<keys.size();i++)if(checked[i])p.workDays.add(keys.get(i));
                savePromotions();refresh();
            }).show();
    }

    private int countPeriod(Promotion p) {
        int count=0;
        for(OrderRecord o:orders) {
            Calendar c=Calendar.getInstance();c.setTimeInMillis(o.created);String key=dayKey(c);
            if(key.compareTo(p.start)>=0&&key.compareTo(p.end)<=0&&p.workDays.contains(key))count+=o.count;
        }
        return count;
    }
    private int countDaily(Promotion p,Calendar day) {
        String key=dayKey(day); int count=0;
        for(OrderRecord o:orders) {
            Calendar c=Calendar.getInstance();c.setTimeInMillis(o.created);
            int minute=c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);
            if(dayKey(c).equals(key)&&minute>=p.from&&minute<=p.to)count+=o.count;
        }
        return count;
    }
    private int remainingWorkDays(Promotion p) {
        String today=dayKey(Calendar.getInstance()); int n=0;
        for(String d:p.workDays)if(d.compareTo(today)>=0&&d.compareTo(p.end)<=0)n++;
        return n;
    }
    private int elapsedWorkDays(Promotion p) {
        String today=dayKey(Calendar.getInstance()); int n=0;
        for(String d:p.workDays)if(d.compareTo(p.start)>=0&&d.compareTo(today)<0)n++;
        return n;
    }

    private void loadData() {
        android.content.SharedPreferences prefs=getSharedPreferences(PREFS,MODE_PRIVATE);
        try {
            JSONArray a=new JSONArray(prefs.getString(ORDERS_KEY,""));
            for(int i=0;i<a.length();i++){JSONObject j=a.getJSONObject(i);orders.add(new OrderRecord(j.optInt("count",1),j.optLong("created")));}
        } catch(Exception ignored) {}
        try {
            JSONArray a=new JSONArray(prefs.getString(PROMOTIONS_KEY,""));
            for(int i=0;i<a.length();i++){
                JSONObject j=a.getJSONObject(i);Promotion p=new Promotion();
                p.id=j.optLong("id");p.type=j.optString("type","period");p.name=j.optString("name","Акция");p.target=j.optInt("target",1);
                p.start=j.optString("start","");p.end=j.optString("end","");p.from=j.optInt("from",480);p.to=j.optInt("to",780);
                JSONArray days=j.optJSONArray("workDays");if(days!=null)for(int k=0;k<days.length();k++)p.workDays.add(days.optString(k));
                promotions.add(p);
            }
        } catch(Exception ignored) {}
    }
    private void savePromotions() {
        JSONArray a=new JSONArray();
        for(Promotion p:promotions)try{
            JSONObject j=new JSONObject();j.put("id",p.id);j.put("type",p.type);j.put("name",p.name);j.put("target",p.target);
            j.put("start",p.start);j.put("end",p.end);j.put("from",p.from);j.put("to",p.to);
            JSONArray days=new JSONArray();for(String day:p.workDays)days.put(day);j.put("workDays",days);a.put(j);
        }catch(Exception ignored){}
        getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString(PROMOTIONS_KEY,a.toString()).apply();
    }

    private int parseInt(String s){try{return Integer.parseInt(s.trim());}catch(Exception e){return 0;}}
    private String dayKey(Calendar c){return String.format(Locale.US,"%04d-%02d-%02d",c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));}
    private Calendar parseDay(String key){
        Calendar c=Calendar.getInstance();
        try{String[] a=key.split("-");c.set(Integer.parseInt(a[0]),Integer.parseInt(a[1])-1,Integer.parseInt(a[2]),0,0,0);c.set(Calendar.MILLISECOND,0);}catch(Exception ignored){}
        return c;
    }
    private String formatKey(String key){try{return dateFormat.format(parseDay(key).getTime());}catch(Exception e){return key;}}
    private String weekday(Calendar c){return new SimpleDateFormat("EEEE",Locale.getDefault()).format(c.getTime());}
    private String clock(int minutes){return String.format(Locale.getDefault(),"%02d:%02d",minutes/60,minutes%60);}

    private static class OrderRecord { int count; long created; OrderRecord(int count,long created){this.count=count;this.created=created;} }
    private static class Promotion {
        long id; String type,name,start="",end=""; int target,from=480,to=780;
        Set<String> workDays=new HashSet<>();
    }
}
