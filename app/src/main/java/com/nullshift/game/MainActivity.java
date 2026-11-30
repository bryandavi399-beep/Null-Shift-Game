package com.nullshift.game;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.View;
public class MainActivity extends Activity {
 private WebView webView;
 @Override public void onCreate(Bundle b) { super.onCreate(b);
 getWindow().getDecorView().setSystemUiVisibility(5894);
 webView=new WebView(this); webView.setWebViewClient(new WebViewClient());
 webView.getSettings().setJavaScriptEnabled(true);
 webView.getSettings().setDomStorageEnabled(true);
 webView.getSettings().setAllowFileAccess(true);
 webView.getSettings().setAllowContentAccess(false);
 setContentView(webView); webView.loadUrl("file:///android_asset/index.html"); }
 @Override public void onBackPressed(){webView.evaluateJavascript("document.getElementById('pause').click()",null);}
}