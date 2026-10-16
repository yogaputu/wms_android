package com.budimas.wms;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** UI-only fixtures: no production endpoints, data writes or scanner camera activity. */
public class LoadingReferenceInstrumentation extends Instrumentation {
    private MainActivity activity;
    private FakeApi api;
    private int checks;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            activity=(MainActivity)startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            api=new FakeApi(new AuthSession(activity));
            onUi(()->field("apiClient").set(activity,api));
            for(String theme:new String[]{"Terang","Gelap"}){
                if(theme.equals("Gelap"))Thread.sleep(3000); // Let deliberate guard-test toasts disappear from visual review.
                JSONArray rows=fixtures();String before=rows.toString();String suffix=theme.equals("Terang")?"light":"dark";
                onUi(()->{
                    activity.getSharedPreferences("budimas_wms_ui",Context.MODE_PRIVATE).edit().putString("theme_mode",theme).commit();
                    field("loadingByVariant").setBoolean(activity,true);field("loadingItemSearch").set(activity,"");
                    ((java.util.Set<?>)field("loadingExpandedGroups").get(activity)).clear();
                    field("loadingProgress").set(activity,new JSONArray()
                        .put(new JSONObject().put("reference","DRB26100110").put("picked_items",49).put("total_items",64).put("note_count",2).put("checked_items",48).put("picker_name","RIDWAN"))
                        .put(new JSONObject().put("reference","DRB26100111").put("picked_items",129).put("total_items",134).put("note_count",1).put("checked_items",127).put("picker_name","SATRIA")));
                    call("renderLoadingConfirm",new Class[]{JSONArray.class},rows);
                    check(before.equals(rows.toString()),"Rendering summaries must not alter transaction data");
                    check(text("89.9% Selesai")!=null,"Combined picking progress is accurate");
                    check(description("QR draf DRB26100110")!=null&&description("QR draf DRB26100111")!=null,"Actual reference strings have QR cards");
                    check(text("By Varian").isSelected(),"By Varian initially selected");
                });
                screenshot("reference-overview-"+suffix);
                onUi(()->description("Buka rincian NS BLEWAH PLS 4PX40SX11G").requestRectangleOnScreen(new android.graphics.Rect(0,0,200,600),true));
                screenshot("reference-collapsed-"+suffix);
                onUi(()->{
                    description("Buka rincian NS BLEWAH PLS 4PX40SX11G").performClick();
                    check(description("Tutup rincian NS BLEWAH PLS 4PX40SX11G").isSelected(),"Product details expand");
                    description("Tutup rincian NS BLEWAH PLS 4PX40SX11G").requestRectangleOnScreen(new android.graphics.Rect(0,0,200,600),true);
                });
                screenshot("reference-expanded-"+suffix);
                onUi(()->{
                    input("CT atau unit",1).setText("4");
                    groupCheck("NS BLEWAH PLS 4PX40SX11G").setChecked(true);
                    check(!groupCheck("NS BLEWAH PLS 4PX40SX11G").isChecked(),"Group cannot bypass wrong quantity");
                    check(!rows.getJSONObject(1).getBoolean("loading_verified"),"Wrong counts clear the line's verification");
                    input("CT atau unit",1).setText("3");
                    groupCheck("NS BLEWAH PLS 4PX40SX11G").setChecked(true);
                    check(rows.getJSONObject(0).getBoolean("loading_verified")&&rows.getJSONObject(1).getBoolean("loading_verified"),"Group checks only exact allocations");
                    input("PCS lepas",0).setText("18");
                    text("By Nota").performClick();
                    check(text("By Nota").isSelected(),"By Nota tab is selected");
                    check(input("PCS lepas",0).getText().toString().equals("18"),"Counts retained between views");
                    text("By Varian").performClick();
                    check(input("PCS lepas",0).getText().toString().equals("18"),"Counts retained returning to variants");
                    search().setText("749921011053");
                    check(description("Periksa seluruh alokasi NS BLEWAH PLS 4PX40SX11G").isShown(),"EAN search shows its variant");
                    check(!description("Periksa seluruh alokasi NS LECI PLS 4PX40SX11G").isShown(),"Search hides unrelated product");
                    text("By Nota").performClick();
                    check(search().getText().toString().equals("749921011053"),"Search survives changing tabs");
                    text("Selesaikan Loading").performClick();
                    check(api.writes==0,"Completion cannot bypass an unchecked hidden line");
                    field("scanMode").set(activity,"LOADING_SEARCH");
                    call("handleScanResult",new Class[]{String.class},"749921011053");
                    check(search().getText().toString().equals("749921011053"),"Scan result only updates local search");
                    text("By Varian").performClick();search().setText("");
                    check(api.writes==0&&api.reads==0,"Rendering and local searches never call APIs");
                });
            }
            result.putString("stream","PASS: "+checks+" loading reference checks: layout, QR/progress, tabs, retained counts, guarded group checklist, EAN/scan search and hidden-line validation. All local fixtures.\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable error){try{screenshot("reference-failure");}catch(Exception ignored){}
            result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(error));finish(Activity.RESULT_CANCELED,result);}
    }
    private JSONArray fixtures()throws Exception{
        JSONArray rows=new JSONArray();
        rows.put(line(1,"NS BLEWAH PLS 4PX40SX11G","1101522453","749921011053","SNP26100401","KOP MILIK BERSAMA (JAPFA)",20,0,20));
        rows.put(line(2,"NS BLEWAH PLS 4PX40SX11G","1101522453","749921011053","SNP26100441","MAKMUR",480,3,0));
        rows.put(line(3,"NS LECI PLS 4PX40SX11G","1101531453","","SNP26100401","KOP MILIK BERSAMA (JAPFA)",500,3,20));
        rows.put(line(4,"NS ANGGUR HIJAU PLS 4PX40SX11G","1101538453","","SNP26100442","TOKO MELATI",500,3,20));
        return rows;
    }
    private JSONObject line(int id,String name,String sku,String ean,String nota,String customer,int pcs,int ct,int pc)throws Exception{
        return new JSONObject().put("wms_task_detail_id",id).put("ScheduleStatus","SCHEDULED").put("ScheduleKey","8|12|2026-10-14|3")
            .put("ScheduledDriverId",8).put("ScheduledArmadaId",12).put("ScheduledDeliveryDate","2026-10-14")
            .put("DriverRencana","BUDI DANIEL").put("ArmadaRencana","AD 9728 TA - TRUK ENGKEL").put("HelperRencana","OKTAVONDA")
            .put("ShipmentReference",id==4?"DRB26100111":"DRB26100110").put("loading_status","LOADING")
            .put("NoFaktur",nota).put("NamaBarang",name).put("KodeBarang",sku).put("EAN",ean).put("CustomerName",customer)
            .put("CustomerAddress","Jl. Sragen–Solo · data contoh lokal").put("required_quantity",pcs).put("picked_quantity",pcs).put("PerUnit",160)
            .put("loaded_cartons",ct).put("loaded_pieces",pc).put("loading_verified",true);
    }
    private interface Work{void run()throws Exception;}
    private void onUi(Work work)throws Exception{Throwable[] err={null};runOnMainSync(()->{try{work.run();}catch(Throwable e){err[0]=e;}});if(err[0]!=null)throw new Exception(err[0]);waitForIdleSync();}
    private Field field(String name)throws Exception{Field f=MainActivity.class.getDeclaredField(name);f.setAccessible(true);return f;}
    private Object call(String name,Class<?>[] types,Object...args)throws Exception{Method m=MainActivity.class.getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(activity,args);}
    private void check(boolean valid,String label){if(!valid)throw new AssertionError(label);checks++;}
    private List<View> views(){List<View> all=new ArrayList<>();for(View root:WindowInspector.getGlobalWindowViews())append(root,all);return all;}
    private void append(View v,List<View> all){all.add(v);if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)append(((ViewGroup)v).getChildAt(i),all);}
    private TextView text(String value){for(View v:views())if(v instanceof TextView&&((TextView)v).getText().toString().equals(value))return (TextView)v;throw new AssertionError(value);}
    private View description(String prefix){for(View v:views())if(v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(prefix))return v;throw new AssertionError(prefix);}
    private CheckBox groupCheck(String name){return (CheckBox)description("Periksa seluruh alokasi "+name);}
    private EditText input(String prefix,int index){int n=0;for(View v:views())if(v instanceof EditText&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(prefix)){if(n++==index)return (EditText)v;}throw new AssertionError(prefix);}
    private EditText search(){for(View v:views())if(v instanceof EditText&&((EditText)v).getHint()!=null&&((EditText)v).getHint().toString().equals("Cari barang / faktur / EAN"))return (EditText)v;throw new AssertionError("search");}
    private void screenshot(String name)throws Exception{waitForIdleSync();Thread.sleep(250);Bitmap b=getUiAutomation().takeScreenshot();if(b==null)throw new AssertionError("screenshot");try(FileOutputStream stream=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,stream);}b.recycle();}
    private static class FakeApi extends BudimasApiClient{
        volatile int reads,writes;FakeApi(AuthSession auth){super(auth);}
        @Override public JSONObject getWmsReadyToLoad(String search,JSONObject selection)throws Exception{reads++;return new JSONObject().put("data",new JSONArray());}
        @Override public JSONObject processWmsLoading(JSONObject payload)throws Exception{writes++;throw new AssertionError("No transactions allowed in UI fixture test");}
    }
}
