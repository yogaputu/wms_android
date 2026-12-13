package com.budimas.wms;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Emulator-only visual review. Fixture data remains on-device; no API calls. */
public class AppearanceInstrumentation extends Instrumentation {
    private MainActivity activity;
    private int checks;
    private FakeApi api;
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            activity = (MainActivity) startActivitySync(new Intent(getTargetContext(),MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            // This activity's dashboard and scan-entry pages make no requests.
            // Direct render methods below take local JSON rather than fetching.
            onUi(() -> new AuthSession(activity).save(new JSONObject().put("access_token","emulator-ui-fixture")
                    .put("user",new JSONObject().put("nama","Ridwan Wijaya").put("nama_cabang","SOLO")
                    .put("nama_jabatan","Operator Gudang"))));
            api=new FakeApi(new AuthSession(activity));
            onUi(() -> {Field field=MainActivity.class.getDeclaredField("apiClient");field.setAccessible(true);field.set(activity,api);});
            for (String mode : new String[]{"Terang","Gelap"}) {
                String suffix = mode.equals("Terang") ? "light" : "dark";
                onUi(() -> { theme(mode); call("applyThemeColors"); call("showLogin"); });
                screenshot("ui-login-"+suffix);
                onUi(() -> {
                    call("showDashboard");
                    check(text("Incoming").getParent() instanceof LinearLayout,"Incoming menu remains available");
                    check(text("Retur").getParent() instanceof LinearLayout,"Return menu remains available");
                    check(text("Stock Opname")!=null && text("Transaksi")!=null,"All control menus remain available");
                    check(ColorUtils.calculateContrast(text("Penerimaan & penempatan").getCurrentTextColor(), color("BG")) >= 4.5,"Section text readable");
                });
                screenshot("ui-dashboard-"+suffix);
                onUi(() -> {
                    View tile=(View)text("Incoming").getParent().getParent();
                    View row=(View)tile.getParent();
                    check(tile.getTop()>=0 && tile.getTop()+tile.getHeight()<=row.getHeight(),"Dashboard card is not clipped by its row");
                });
                onUi(() -> {
                    ScrollView scroll = findScroll();
                    scroll.fullScroll(View.FOCUS_DOWN);
                });
                screenshot("ui-dashboard-bottom-"+suffix);
                onUi(() -> {
                    Rect titleRect=new Rect();
                    check(text("BUDIMAS WMS").getGlobalVisibleRect(titleRect),"Header stays visible while scrolling");
                    call("showApiPicking");
                    check(text("Scan QR Draf Kiriman").isEnabled(),"Picking scan action preserved");
                    check(ColorUtils.calculateContrast(text("Scan QR Draf Kiriman").getCurrentTextColor(),0xff2563eb)>=4.5,"Primary action contrast");
                });
                screenshot("ui-picking-"+suffix);
                onUi(() -> call("showApiIncoming"));
                screenshot("ui-incoming-"+suffix);
                for(boolean pallet:new boolean[]{true,false}) {
                    onUi(() -> {
                        Class<?> actionType=Class.forName("com.budimas.wms.MainActivity$MasterSelectionAction");
                        Object action=Proxy.newProxyInstance(actionType.getClassLoader(),new Class[]{actionType},(proxy,method,args)->null);
                        call("showIncomingPlacementPicker",new Class[]{boolean.class,String.class,actionType},pallet,"5",action);
                    });
                    awaitPrefix(pallet ? "PLT-5-00068" : "G99R01L01K01N01");
                    onUi(() -> check(ColorUtils.calculateContrast(text(pallet ? "Pilih Pallet" : "Pilih Rak Titipan").getCurrentTextColor(),color("CARD"))>=4.5,"Dialog title follows theme and is readable"));
                    screenshot("ui-"+(pallet?"pallet-modal-":"rack-modal-")+suffix);
                    onUi(() -> text("Batal").performClick());
                }
                onUi(() -> {
                    JSONArray vehicles=new JSONArray().put(new JSONObject().put("id",12).put("id_armada",12)
                        .put("kode","ARM-012").put("no_pelat","AD 9728 TA").put("nama","TRUK ENGKEL"));
                    JSONArray drivers=new JSONArray().put(new JSONObject().put("id",8).put("id_driver",8).put("nama","Budi Daniel"));
                    JSONObject selected=new JSONObject().put("id_armada",12).put("id_driver",8).put("delivery_date","2026-10-14");
                    call("renderLoadingAssignmentForm",new Class[]{JSONArray.class,JSONArray.class,JSONObject.class},vehicles,drivers,selected);
                    check(text("Tampilkan Barang Lolos Checker").isEnabled(),"Loading selection validation preserved");
                });
                screenshot("ui-loading-"+suffix);
                onUi(() -> {
                    JSONObject line=new JSONObject().put("ScheduleStatus","SCHEDULED").put("ScheduleKey","8|12|2026-10-14|3")
                        .put("loading_status","LOADING").put("wms_task_detail_id",1).put("NoFaktur","NPBMMSLO-2610000013")
                        .put("KodeBarang","P3P1").put("NamaBarang","P3 - Produk 1").put("CustomerName","Customer 1 (Test)")
                        .put("required_quantity",91).put("picked_quantity",91).put("PerUnit",12)
                        .put("uom2_nama","Carton").put("uom2_factor",12).put("uom3_nama","Box").put("uom3_factor",120)
                        .put("loaded_cartons",0).put("loaded_pieces",0);
                    call("renderLoadingConfirm",new Class[]{JSONArray.class},new JSONArray().put(line));
                    text("Isi Full").performClick();
                    check(inputDescription("CT atau unit").getText().toString().equals("7"),"91 PCS gives seven CT, not 91 CT or zero higher-level boxes");
                    check(inputDescription("PCS lepas").getText().toString().equals("7"),"91 PCS gives seven loose PCS");
                    findScroll().fullScroll(View.FOCUS_DOWN);
                });
                onUi(() -> findScroll().fullScroll(View.FOCUS_DOWN));
                screenshot("ui-loading-91-"+suffix);
                onUi(() -> {
                    JSONObject detail=new JSONObject().put("id",1).put("nama_barang","P3 - Produk 1").put("kode_barang","P3P1")
                        .put("picked_quantity",91).put("packing_factor",12).put("checker_required_quantity",7).put("auto_checked_quantity",84)
                        .put("uom2_nama","Carton").put("uom2_factor",12).put("uom3_nama","Box").put("uom3_factor",120);
                    JSONObject task=new JSONObject().put("id",1).put("nota","NPBMMSLO-2610000013").put("loading_dock","DOCK-A")
                        .put("details",new JSONArray().put(detail));
                    call("showCheckerConfirm",new Class[]{JSONObject.class},task);
                    inputHint("Hasil hitung").setText("7");
                    inputHint("Nama checker").setText("Checker Uji");
                    text("Simpan Checker OK / NG").performClick();
                });
                awaitPrefix("Pemeriksaan OK");
                onUi(() -> {
                    check(api.checker.getString("quantity_mode").equals("LOOSE_PCS"),"Checker sends explicit loose-PCS mode");
                    check(api.checker.getJSONArray("items").getJSONObject(0).getInt("checked_quantity")==7,"Checker submits seven PCS, not full 91");
                });
                onUi(() -> call("showSettings"));
                screenshot("ui-settings-"+suffix);
                onUi(() -> {
                    // The Settings entry is a clickable card, not a text button.
                    ((View) text("Notifikasi").getParent().getParent()).performClick();
                    check(hasText("Pengaturan Notifikasi"), "Notification settings use a screen");
                    check(findView("Kembali") instanceof android.widget.ImageButton, "Settings has a back icon");
                });
                screenshot("ui-notification-settings-"+suffix);
                onUi(() -> {
                    findView("Kembali").performClick();
                    check(hasText("Scanner Kamera"), "Back returns to Settings");
                    call("showDashboard");
                });
                onUi(() -> {
                    View bell = findView("Notifikasi");
                    View logout = findView("Keluar");
                    check(bell instanceof android.widget.ImageButton && logout instanceof android.widget.ImageButton
                            && bell.getLeft() < logout.getLeft(), "Bell is to the left of the logout icon");
                    bell.performClick();
                });
                awaitPrefix("Penerimaan siap");
                onUi(() -> check(!hasText("Pemberitahuan perangkat"), "Inbox is separate from settings"));
                screenshot("ui-inbox-"+suffix);
            }
            onUi(() -> { theme("Terang"); call("showDashboard"); });
            result.putString("stream","PASS: "+checks+" appearance checks; screenshots saved for light/dark login, dashboard, picking, incoming, loading and settings. No network or transaction actions.\n");
            finish(Activity.RESULT_OK,result);
        } catch(Throwable error) {
            try { screenshot("ui-review-failure"); } catch(Exception ignored) { }
            result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(error));
            finish(Activity.RESULT_CANCELED,result);
        }
    }
    private interface Work {void run() throws Exception;}
    private void onUi(Work work) throws Exception {
        Throwable[] failure={null};
        runOnMainSync(() -> {try{work.run();}catch(Throwable e){failure[0]=e;}});
        if(failure[0]!=null)throw new Exception(failure[0]);
        waitForIdleSync();
    }
    private void theme(String mode) {activity.getSharedPreferences("budimas_wms_ui",Context.MODE_PRIVATE).edit().putString("theme_mode",mode).commit();}
    private Object call(String name) throws Exception {return call(name,new Class[]{});}
    private Object call(String name,Class[] types,Object...args) throws Exception {
        Method method=MainActivity.class.getDeclaredMethod(name,types);method.setAccessible(true);return method.invoke(activity,args);
    }
    private int color(String name) throws Exception {Field field=MainActivity.class.getDeclaredField(name);field.setAccessible(true);return field.getInt(activity);}
    private void check(boolean valid,String detail) {if(!valid)throw new AssertionError(detail);checks++;}
    private List<View> views() {List<View> all=new ArrayList<>();for(View root:WindowInspector.getGlobalWindowViews())append(root,all);return all;}
    private void append(View view,List<View> all) {all.add(view);if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)append(group.getChildAt(i),all);}}
    private TextView text(String label) {for(View view:views())if(view instanceof TextView && ((TextView)view).getText().toString().equals(label))return (TextView)view;throw new AssertionError("Missing text "+label);}
    private boolean hasText(String label) {
        return views().stream().anyMatch(view -> view instanceof TextView
                && label.contentEquals(((TextView) view).getText()));
    }
    private View findView(String label) {
        return views().stream().filter(view -> label.contentEquals(
                view.getContentDescription() == null ? "" : view.getContentDescription()))
                .findFirst().orElseThrow(() -> new AssertionError("Missing action " + label));
    }
    private ScrollView findScroll() {for(View view:views())if(view instanceof ScrollView)return (ScrollView)view;throw new AssertionError("Missing scroll view");}
    private EditText inputDescription(String prefix) {for(View view:views())if(view instanceof EditText && view.getContentDescription()!=null && view.getContentDescription().toString().startsWith(prefix))return (EditText)view;throw new AssertionError(prefix);}
    private EditText inputHint(String prefix) {for(View view:views())if(view instanceof EditText && ((EditText)view).getHint()!=null && ((EditText)view).getHint().toString().startsWith(prefix))return (EditText)view;throw new AssertionError(prefix);}
    private void awaitPrefix(String prefix) throws Exception {
        for(int i=0;i<100;i++) {
            boolean[] found={false};onUi(() -> {for(View view:views())if(view instanceof TextView && ((TextView)view).getText().toString().startsWith(prefix))found[0]=true;});
            if(found[0])return;Thread.sleep(100);
        }
        throw new AssertionError("Missing text "+prefix);
    }
    private static class FakeApi extends BudimasApiClient {
        volatile JSONObject checker;
        FakeApi(AuthSession auth){super(auth);}
        @Override public JSONArray getNotifications() throws Exception {
            return new JSONArray().put(new JSONObject().put("title", "Penerimaan siap")
                    .put("message", "Periksa dokumen penerimaan gudang."));
        }
        @Override public JSONObject getIncomingPlacementOptions(boolean pallet,String branch,String search) throws Exception {
            JSONObject row=pallet ? new JSONObject().put("kode_pallet","PLT-5-00068").put("used_qty_pcs",980)
                : new JSONObject().put("kode_rak","G99R01L01K01N01");
            return new JSONObject().put("data",new JSONArray().put(row));
        }
        @Override public JSONObject confirmWmsChecker(JSONObject payload) throws Exception {
            checker=payload;return new JSONObject().put("next_step","READY_DOCK").put("message","OK");
        }
    }
    private void screenshot(String name) throws Exception {
        waitForIdleSync();Thread.sleep(300);
        Bitmap bitmap=getUiAutomation().takeScreenshot();
        if(bitmap==null)throw new AssertionError("Missing screenshot");
        File output=new File(getTargetContext().getExternalFilesDir(null),name+".png");
        try(FileOutputStream stream=new FileOutputStream(output)){bitmap.compress(Bitmap.CompressFormat.PNG,100,stream);}bitmap.recycle();
    }
}
