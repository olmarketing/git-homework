package online.psimarketing.goals2027;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import android.graphics.Color;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int REQ_IMPORT=1001, REQ_EXPORT=1002;
    private WebView webView;
    private String pendingExport;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        webView=new WebView(this);
        int statusId=getResources().getIdentifier("status_bar_height","dimen","android");
        int top=statusId>0?getResources().getDimensionPixelSize(statusId):0;
        webView.setPadding(0,top,0,0);
        webView.setClipToPadding(false);
        setContentView(webView);
        webView.setBackgroundColor(0xFF070707);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setAllowContentAccess(true);
        webView.addJavascriptInterface(new Bridge(),"AndroidApp");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl("file:///android_asset/index.html");
    }

    private String readAll(InputStream is) throws Exception {
        BufferedReader br=new BufferedReader(new InputStreamReader(is,StandardCharsets.UTF_8));
        StringBuilder sb=new StringBuilder(); String line;
        while((line=br.readLine())!=null) sb.append(line).append('\n');
        return sb.toString();
    }

    public class Bridge {
        @JavascriptInterface public void importJson() {
            runOnUiThread(() -> {
                Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                startActivityForResult(i,REQ_IMPORT);
            });
        }
        @JavascriptInterface public void exportJson(String json) {
            pendingExport=json;
            runOnUiThread(() -> {
                Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE,"Цели-2027-backup.json");
                startActivityForResult(i,REQ_EXPORT);
            });
        }
        @JavascriptInterface public void toast(String msg) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this,msg,Toast.LENGTH_SHORT).show());
        }
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK || data==null) return;
        Uri uri=data.getData(); if(uri==null) return;
        try {
            if(requestCode==REQ_IMPORT) {
                String json=readAll(getContentResolver().openInputStream(uri));
                String q=org.json.JSONObject.quote(json);
                webView.evaluateJavascript("window.importStateFromNative("+q+")",null);
            } else if(requestCode==REQ_EXPORT && pendingExport!=null) {
                OutputStream out=getContentResolver().openOutputStream(uri);
                out.write(pendingExport.getBytes(StandardCharsets.UTF_8)); out.close();
                Toast.makeText(this,"Резервная копия сохранена",Toast.LENGTH_SHORT).show();
            }
        } catch(Exception e) {
            Toast.makeText(this,"Ошибка работы с файлом",Toast.LENGTH_LONG).show();
        }
    }

    @Override public void onBackPressed() {
        if(webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
}