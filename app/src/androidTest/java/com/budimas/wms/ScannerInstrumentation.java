package com.budimas.wms;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.BitMatrix;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;

/** Disposable emulator only. No login, warehouse payload dispatch, or API writes. */
public class ScannerInstrumentation extends Instrumentation {
    private boolean denied, freshPermission;
    private int checks;
    private MainActivity main;
    private WmsScannerActivity scanner;
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        denied = args != null && "denied".equals(args.getString("scenario"));
        freshPermission = args != null && "fresh".equals(args.getString("scenario"));
        start();
    }
    @Override public void onStart() {
        Bundle output = new Bundle();
        try {
            if (!android.os.Build.FINGERPRINT.contains("generic") && !android.os.Build.MODEL.contains("sdk"))
                throw new AssertionError("Only disposable emulator permitted");
            main = (MainActivity) startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            check(!new AuthSession(main).isLoggedIn(), "No production login permitted");
            ActivityMonitor monitor = addMonitor(WmsScannerActivity.class.getName(), null, false);
            onUi(() -> {
                field(MainActivity.class,"scanMode").set(main,"SCANNER_TEST_ONLY");
                ScannerSession session = (ScannerSession)field(MainActivity.class,"scannerSession").get(main);
                int ticket = session.begin("login");
                call(main,"useScannerFallback",new Class[]{int.class,String.class,Exception.class},
                        ticket,"Scan QR / barcode uji",new IllegalStateException("Failed to scan code"));
            });
            scanner = (WmsScannerActivity)waitForMonitorWithTimeout(monitor,10000);
            check(scanner != null, "Google failure opens native activity");
            check(main.getSharedPreferences("budimas_wms_ui",Context.MODE_PRIVATE).getBoolean("prefer_native_scanner",false),"Fallback preference retained");
            if (freshPermission) allowCameraDialog();
            if (denied) {
                await(() -> check(status().contains("Izin kamera belum diberikan"),"Permission guidance visible"));
                onUi(() -> check(scanner.findViewById(R.id.scanner_settings).getVisibility()==View.VISIBLE,"Settings action available"));
                screenshot("scanner-denied");
                onUi(() -> scanner.findViewById(R.id.scanner_close).performClick());
                await(() -> check(scanner.isFinishing(),"Cancel exits without result"));
            } else {
                await(() -> check(status().contains("Kamera aktif"),"Real emulator camera preview active"));
                screenshot("scanner-camera");
                onUi(() -> {
                    DecoratedBarcodeView view=scanner.findViewById(R.id.scanner_preview);
                    check(view.getBarcodeView().isPreviewActive(),"Camera lifecycle started");
                    decode(view,BarcodeFormat.QR_CODE,"DRF-5-12345");
                    decode(view,BarcodeFormat.EAN_13,"8991234567891");
                    decode(view,BarcodeFormat.CODE_128,"G99R01L0K01N03");
                    call(scanner,"showCameraError",new Class[]{});
                    check(status().contains("Kamera belum bisa dibuka"),"Camera error is actionable");
                    scanner.findViewById(R.id.scanner_retry).performClick();
                });
                await(() -> check(status().contains("Kamera aktif"),"Camera retry resumes preview"));
                onUi(() -> call(scanner,"completeScan",new Class[]{String.class},"SCANNER-TEST-NO-API"));
                await(() -> check(scanner.isFinishing(),"Decoded result finishes scanner"));
                await(() -> check(field(MainActivity.class,"nativeScanTicket").getInt(main)==0 && main.hasWindowFocus(),"Parent has consumed result"));
                removeMonitor(monitor);
                monitor = addMonitor(WmsScannerActivity.class.getName(), null, false);
                onUi(() -> {
                    check("login".equals(field(MainActivity.class,"currentScreen").get(main)),"Result returns to original screen");
                    call(main,"startScanner",new Class[]{String.class},"SCANNER_TEST_ONLY");
                });
                WmsScannerActivity next = (WmsScannerActivity)waitForMonitorWithTimeout(monitor,10000);
                check(next != null && next != scanner,"Next scan opens native without Google");
                scanner = next;
                await(() -> check(status().contains("Kamera aktif"),"Repeated scan opens camera"));
                onUi(() -> scanner.findViewById(R.id.scanner_close).performClick());
            }
            onUi(() -> main.finish());
            output.putString("stream","Scanner checks passed: "+checks+" ("+(denied?"denied":"camera")+")\n");
            finish(Activity.RESULT_OK,output);
        } catch(Throwable error) {
            output.putString("stream",android.util.Log.getStackTraceString(error));
            finish(Activity.RESULT_CANCELED,output);
        }
    }
    private String status() {return ((TextView)scanner.findViewById(R.id.scanner_status)).getText().toString();}
    private void allowCameraDialog() throws Exception {
        for (int i=0;i<100;i++) {
            AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();
            if (root!=null && root.getPackageName()!=null && root.getPackageName().toString().contains("permissioncontroller")) {
                for (AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText("While using the app")) {
                    if(node.isClickable() && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {checks++;return;}
                }
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Android camera permission dialog missing");
    }
    private void decode(DecoratedBarcodeView view, BarcodeFormat format,String payload) throws Exception {
        BitMatrix bits=new MultiFormatWriter().encode(payload,format,480,480);
        int[] pixels=new int[bits.getWidth()*bits.getHeight()];
        for(int y=0;y<bits.getHeight();y++)for(int x=0;x<bits.getWidth();x++)pixels[y*bits.getWidth()+x]=bits.get(x,y)?0xff000000:0xffffffff;
        Result result=view.getDecoderFactory().createDecoder(Collections.emptyMap()).decode(new RGBLuminanceSource(bits.getWidth(),bits.getHeight(),pixels));
        check(result!=null && payload.equals(result.getText()),"Offline decode "+format);
    }
    private void screenshot(String name) throws Exception {
        await(() -> check(scanner.hasWindowFocus(), "Scanner visible before screenshot"));
        waitForIdleSync();
        Thread.sleep(400);
        Bitmap bitmap=getUiAutomation().takeScreenshot();
        try(FileOutputStream stream=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),name+".png"))){bitmap.compress(Bitmap.CompressFormat.PNG,100,stream);}
        bitmap.recycle();
    }
    private Field field(Class<?> type,String name) throws Exception {Field f=type.getDeclaredField(name);f.setAccessible(true);return f;}
    private Object call(Object target,String name,Class<?>[] types,Object... args) throws Exception {
        Method method=target.getClass().getDeclaredMethod(name,types);method.setAccessible(true);return method.invoke(target,args);
    }
    private void check(boolean valid,String message) {if(!valid)throw new AssertionError(message);checks++;}
    private interface Work {void run() throws Exception;}
    private void onUi(Work work) throws Exception {
        Throwable[] error={null};runOnMainSync(()->{try{work.run();}catch(Throwable e){error[0]=e;}});
        if(error[0]!=null)throw new Exception(error[0]);waitForIdleSync();
    }
    private void await(Work work) throws Exception {
        Exception last=null;for(int i=0;i<100;i++){try{onUi(work);return;}catch(Exception e){last=e;Thread.sleep(100);}}throw last;
    }
}
