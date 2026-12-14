package ru.courier.money;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String PREFS = "courier_money";
    private static final String ORDERS_KEY = "simple_orders_v1";
    private final ArrayList<Order> orders = new ArrayList<>();
    private final DecimalFormat money = new DecimalFormat("#,##0.##");
    private EditText amountInput, countInput;
    private CheckBox multiCheck;
    private LinearLayout ordersList;
    private TextView totalView, countView, averageView, emptyView;
    private LinearLayout promoSummary;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        loadOrders();
        buildScreen();
        refresh();
    }

    @Override protected void onResume() {
        super.onResume();
        if (promoSummary != null) updatePromotionSummary();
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
    private EditText moneyField(String hint) {
        EditText e = new EditText(this);
        e.setSingleLine(true); e.setTextSize(18); e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setPadding(dp(14), dp(10), dp(14), dp(10));
        e.setBackground(shape(Color.WHITE, 0xffdce3eb, 12));
        return e;
    }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false);
        b.setTextSize(15); b.setTextColor(0xff174f83);
        b.setBackground(shape(0xfff0f5fb, 0xffd5e0ec, 12));
        return b;
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(24));
        root.setBackgroundColor(0xfff4f6f9);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(18), dp(18), dp(18), dp(18));
        header.setBackground(shape(0xffe7f0fc, 0xffd6e2f1, 18));
        header.addView(text("Courier Money", 27, true, 0xff172b40), full());
        header.addView(text("Простой учёт заработка", 15, false, 0xff607287), full());
        root.addView(header, full());

        LinearLayout stats = new LinearLayout(this);
        stats.setPadding(0, dp(12), 0, dp(12));
        stats.setOrientation(LinearLayout.HORIZONTAL);
        totalView = statBox(stats, "ЗАРАБОТОК", "0 ₽");
        countView = statBox(stats, "ЗАКАЗЫ", "0");
        averageView = statBox(stats, "СРЕДНИЙ", "0 ₽");
        LinearLayout.LayoutParams statParams = full();
        statParams.topMargin = dp(8);
        root.addView(stats, statParams);

        promoSummary = new LinearLayout(this);
        promoSummary.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams promoSummaryP=full(); promoSummaryP.bottomMargin=dp(10);
        root.addView(promoSummary,promoSummaryP);

        Button promotions = button("🎯  Акции");
        promotions.setTextColor(Color.WHITE);
        promotions.setBackground(shape(0xff176b55, 0, 12));
        LinearLayout.LayoutParams promotionsP = full(); promotionsP.bottomMargin = dp(12);
        root.addView(promotions, promotionsP);
        promotions.setOnClickListener(v -> startActivity(new android.content.Intent(this, PromotionsActivity.class)));

        LinearLayout inputCard = new LinearLayout(this);
        inputCard.setOrientation(LinearLayout.VERTICAL);
        inputCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        inputCard.setBackground(shape(Color.WHITE, 0xffe2e7ed, 16));
        inputCard.addView(text("Добавить заработок", 19, true, 0xff1d2c3b), full());
        TextView amountLabel = text("Сумма за заказ или весь мультизаказ", 14, false, 0xff68798b);
        LinearLayout.LayoutParams labelP = full(); labelP.topMargin = dp(10);
        inputCard.addView(amountLabel, labelP);
        amountInput = moneyField("Например, 450");
        LinearLayout.LayoutParams fieldP = full(); fieldP.topMargin = dp(6);
        inputCard.addView(amountInput, fieldP);

        multiCheck = new CheckBox(this);
        multiCheck.setText("Это мультизаказ");
        multiCheck.setTextSize(16);
        multiCheck.setTextColor(0xff25384b);
        LinearLayout.LayoutParams checkP = full(); checkP.topMargin = dp(8);
        inputCard.addView(multiCheck, checkP);

        countInput = moneyField("Количество заказов");
        countInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        countInput.setVisibility(android.view.View.GONE);
        LinearLayout.LayoutParams countP = full(); countP.topMargin = dp(4);
        inputCard.addView(countInput, countP);
        multiCheck.setOnCheckedChangeListener((v, checked) -> {
            countInput.setVisibility(checked ? android.view.View.VISIBLE : android.view.View.GONE);
            if (!checked) countInput.setText("");
            else countInput.requestFocus();
        });

        Button add = button("＋  Добавить заказ");
        add.setTextColor(Color.WHITE);
        add.setBackground(shape(0xff2475c5, 0, 12));
        LinearLayout.LayoutParams addP = full(); addP.topMargin = dp(12);
        inputCard.addView(add, addP);
        add.setOnClickListener(v -> addOrder());
        LinearLayout.LayoutParams cardP = full(); cardP.topMargin = dp(4);
        root.addView(inputCard, cardP);

        LinearLayout listHeader = new LinearLayout(this);
        listHeader.setGravity(Gravity.CENTER_VERTICAL);
        listHeader.setPadding(0, dp(18), 0, dp(8));
        TextView title = text("История заказов", 20, true, 0xff1d2c3b);
        listHeader.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button clear = button("Очистить");
        clear.setTextSize(13);
        listHeader.addView(clear);
        clear.setOnClickListener(v -> clearOrders());
        root.addView(listHeader, full());

        emptyView = text("Пока заказов нет.\nДобавь первую сумму выше.", 15, false, 0xff7a8795);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(dp(12), dp(28), dp(12), dp(28));
        ordersList = new LinearLayout(this);
        ordersList.setOrientation(LinearLayout.VERTICAL);
        root.addView(emptyView, full());
        root.addView(ordersList, full());

        scroll.addView(root);
        setContentView(scroll);
    }

    private void updatePromotionSummary() {
        promoSummary.removeAllViews();
        String raw=getSharedPreferences(PREFS,MODE_PRIVATE).getString("promotions_v1","");
        JSONArray promos;
        try { promos=new JSONArray(raw); } catch(Exception e) { return; }
        Calendar now=Calendar.getInstance();
        String today=String.format(Locale.US,"%04d-%02d-%02d",now.get(Calendar.YEAR),now.get(Calendar.MONTH)+1,now.get(Calendar.DAY_OF_MONTH));
        int minute=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
        int totalOrders=0;
        for(Order o:orders) totalOrders+=o.count;
        for(int i=0;i<promos.length();i++) {
            JSONObject p=promos.optJSONObject(i); if(p==null) continue;
            String type=p.optString("type","period");
            boolean active;
            if("daily".equals(type)) {
                int from=p.optInt("from",480), to=p.optInt("to",780);
                active=minute>=from && minute<=to;
            } else {
                String start=p.optString("start",""), end=p.optString("end","");
                active=!start.isEmpty() && !end.isEmpty() && today.compareTo(start)>=0 && today.compareTo(end)<=0;
            }
            if(!active) continue;
            String name=p.optString("name","Акция");
            int done=0, target=p.optInt("target",1);
            if("daily".equals(type)) {
                JSONArray orderArray;
                try { orderArray=new JSONArray(getSharedPreferences(PREFS,MODE_PRIVATE).getString(ORDERS_KEY,"")); }
                catch(Exception e) { orderArray=new JSONArray(); }
                for(int j=0;j<orderArray.length();j++) {
                    JSONObject o=orderArray.optJSONObject(j); if(o==null) continue;
                    Calendar c=Calendar.getInstance(); c.setTimeInMillis(o.optLong("created"));
                    String orderDay=String.format(Locale.US,"%04d-%02d-%02d",c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));
                    int orderMinute=c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);
                    if(today.equals(orderDay)&&orderMinute>=p.optInt("from",480)&&orderMinute<=p.optInt("to",780)) done+=o.optInt("count",1);
                }
            } else {
                JSONArray orderArray;
                try { orderArray=new JSONArray(getSharedPreferences(PREFS,MODE_PRIVATE).getString(ORDERS_KEY,"")); }
                catch(Exception e) { orderArray=new JSONArray(); }
                JSONArray workDays=p.optJSONArray("workDays");
                for(int j=0;j<orderArray.length();j++) {
                    JSONObject o=orderArray.optJSONObject(j); if(o==null) continue;
                    Calendar c=Calendar.getInstance(); c.setTimeInMillis(o.optLong("created"));
                    String day=String.format(Locale.US,"%04d-%02d-%02d",c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));
                    boolean work=false;
                    if(workDays!=null) for(int k=0;k<workDays.length();k++) if(day.equals(workDays.optString(k))) { work=true; break; }
                    if(work && day.compareTo(p.optString("start",""))>=0 && day.compareTo(p.optString("end",""))<=0) done+=o.optInt("count",1);
                }
            }
            int nextGoal=target; int reward=0;
            if(!"daily".equals(type)) {
                JSONArray tiers=p.optJSONArray("tiers");
                if(tiers!=null && tiers.length()>0) {
                    nextGoal=0;
                    for(int t=0;t<tiers.length();t++) {
                        JSONObject tier=tiers.optJSONObject(t); if(tier==null) continue;
                        if(done<tier.optInt("orders")) { nextGoal=tier.optInt("orders"); reward=tier.optInt("reward"); break; }
                    }
                    if(nextGoal==0) nextGoal=tiers.optJSONObject(tiers.length()-1).optInt("orders");
                }
            }
            int left=Math.max(0,nextGoal-done);
            LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14),dp(12),dp(14),dp(12));
            card.setBackground(shape(0xfff0f7f4,0xffcfe4d9,14));
            card.addView(text(name,16,true,0xff174b3a),full());
            String label;
            if("daily".equals(type)) label="Сегодня · осталось "+left+" из "+target+" заказов";
            else label="До следующей ступени осталось "+left+" заказов"+(reward>0?" · "+money.format(reward)+" ₽":"");
            card.addView(text(label,14,true,0xff345b4d),full());
            ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            bar.setMax(Math.max(1,nextGoal)); bar.setProgress(Math.min(done,nextGoal));
            LinearLayout.LayoutParams bp=full(); bp.topMargin=dp(7); bp.bottomMargin=dp(3); card.addView(bar,bp);
            if(left==0) card.addView(text("Цель выполнена!",12,true,0xff176b55),full());
            LinearLayout.LayoutParams cp=full(); cp.bottomMargin=dp(7); promoSummary.addView(card,cp);
        }
    }

    private TextView statBox(LinearLayout parent, String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(9), dp(12), dp(9), dp(12));
        box.setBackground(shape(Color.WHITE, 0xffe2e7ed, 13));
        TextView v = text(value, 19, true, 0xff1b5d9b);
        TextView l = text(label, 10, true, 0xff718093);
        l.setPadding(0, dp(3), 0, 0);
        box.addView(v, full()); box.addView(l, full());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(3), 0, dp(3), 0);
        parent.addView(box, p);
        return v;
    }

    private void addOrder() {
        double amount = parseAmount(amountInput.getText().toString());
        if (amount <= 0) { amountInput.setError("Введи сумму больше нуля"); return; }
        boolean multi = multiCheck.isChecked();
        int count = 1;
        if (multi) {
            try { count = Integer.parseInt(countInput.getText().toString().trim()); }
            catch (Exception e) { count = 0; }
            if (count < 2 || count > 100) { countInput.setError("Укажи от 2 до 100 заказов"); return; }
        }
        orders.add(new Order(amount, count, multi, System.currentTimeMillis()));
        saveOrders(); amountInput.setText(""); countInput.setText(""); multiCheck.setChecked(false);
        refresh();
        Toast.makeText(this, "Заказ добавлен", Toast.LENGTH_SHORT).show();
    }

    private double parseAmount(String s) {
        try {
            double v = Double.parseDouble(s.trim().replace(" ", "").replace(',', '.'));
            return Double.isFinite(v) && v > 0 ? v : 0;
        } catch (Exception e) { return 0; }
    }

    private void refresh() {
        double total = 0; int orderCount = 0;
        for (Order o : orders) { total += o.amount; orderCount += o.count; }
        totalView.setText(money.format(total) + " ₽");
        countView.setText(String.valueOf(orderCount));
        averageView.setText(money.format(orderCount == 0 ? 0 : total / orderCount) + " ₽");
        updatePromotionSummary();
        ordersList.removeAllViews();
        emptyView.setVisibility(orders.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
        ArrayList<Order> reversed = new ArrayList<>(orders);
        Collections.reverse(reversed);
        for (Order o : reversed) addOrderCard(o);
    }

    private void addOrderCard(Order o) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(13), dp(15), dp(12));
        card.setBackground(shape(Color.WHITE, 0xffe2e7ed, 14));
        TextView amount = text(money.format(o.amount) + " ₽", 22, true, 0xff176b48);
        card.addView(amount, full());
        String detail = o.multi ? ("Мультизаказ · " + o.count + " заказа") : "Обычный заказ";
        card.addView(text(detail, 14, false, 0xff6a7888), full());
        LinearLayout actions = new LinearLayout(this);
        Button edit = button("Изменить");
        Button delete = button("Удалить");
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.topMargin = dp(8); p.rightMargin = dp(6);
        actions.addView(edit, p);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -2, 1);
        p2.topMargin = dp(8); p2.leftMargin = dp(6);
        actions.addView(delete, p2);
        card.addView(actions, full());
        edit.setOnClickListener(v -> editOrder(o));
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle("Удалить запись?")
            .setMessage("Сумма " + money.format(o.amount) + " ₽")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Удалить", (d, w) -> { orders.remove(o); saveOrders(); refresh(); })
            .show());
        LinearLayout.LayoutParams cp = full(); cp.bottomMargin = dp(8);
        ordersList.addView(card, cp);
    }

    private void editOrder(Order o) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), 0, dp(18), 0);
        EditText amount = moneyField("Сумма, ₽");
        amount.setText(String.valueOf(o.amount));
        box.addView(text("Общая сумма", 14, false, 0xff66788a), full());
        box.addView(amount, full());
        CheckBox multi = new CheckBox(this);
        multi.setText("Это мультизаказ"); multi.setChecked(o.multi);
        box.addView(multi, full());
        EditText count = moneyField("Количество заказов");
        count.setInputType(InputType.TYPE_CLASS_NUMBER);
        count.setText(o.multi ? String.valueOf(o.count) : "");
        count.setVisibility(o.multi ? android.view.View.VISIBLE : android.view.View.GONE);
        box.addView(count, full());
        multi.setOnCheckedChangeListener((v, checked) -> count.setVisibility(checked ? android.view.View.VISIBLE : android.view.View.GONE));
        new AlertDialog.Builder(this).setTitle("Изменить запись").setView(box)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", (d, w) -> {
                double a = parseAmount(amount.getText().toString());
                int c = 1;
                if (multi.isChecked()) {
                    try { c = Integer.parseInt(count.getText().toString().trim()); } catch (Exception ignored) { c = 0; }
                }
                if (a <= 0 || (multi.isChecked() && (c < 2 || c > 100))) {
                    Toast.makeText(this, "Проверь сумму и количество заказов", Toast.LENGTH_LONG).show();
                    return;
                }
                o.amount = a; o.multi = multi.isChecked(); o.count = c;
                saveOrders(); refresh();
            }).show();
    }

    private void clearOrders() {
        if (orders.isEmpty()) return;
        new AlertDialog.Builder(this).setTitle("Очистить историю?")
            .setMessage("Все записи о заработке будут удалены.")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Очистить", (d, w) -> { orders.clear(); saveOrders(); refresh(); })
            .show();
    }

    private void loadOrders() {
        String raw = getSharedPreferences(PREFS, MODE_PRIVATE).getString(ORDERS_KEY, "");
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i);
                orders.add(new Order(j.optDouble("amount"), j.optInt("count", 1),
                    j.optBoolean("multi"), j.optLong("created")));
            }
        } catch (Exception ignored) { }
    }
    private void saveOrders() {
        JSONArray a = new JSONArray();
        for (Order o : orders) {
            JSONObject j = new JSONObject();
            try {
                j.put("amount", o.amount); j.put("count", o.count);
                j.put("multi", o.multi); j.put("created", o.created); a.put(j);
            } catch (Exception ignored) { }
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(ORDERS_KEY, a.toString()).apply();
    }

    private static class Order {
        double amount; int count; boolean multi; final long created;
        Order(double amount, int count, boolean multi, long created) {
            this.amount = amount; this.count = count; this.multi = multi; this.created = created;
        }
    }
}
