package com.murdemessages.admin;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class AdminActivity extends Activity {
    private static final String PREFS = "mur_admin_private";
    private static final String ORIGIN = "https://mur-message.vercel.app";
    private EditText urlField;
    private TextView status;
    private WebView web;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        showStart();
    }

    private void showStart() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(44, 60, 44, 36);
        page.setBackgroundColor(Color.rgb(34, 26, 19));
        TextView title = new TextView(this);
        title.setText("Administration · Mur de Messages");
        title.setTextColor(Color.rgb(251, 246, 234));
        title.setTextSize(24);
        title.setPadding(0, 0, 0, 18);
        page.addView(title);
        TextView hint = new TextView(this);
        hint.setText("Colle ton lien admin privé. Le serveur demandera ensuite le code d’accès.");
        hint.setTextColor(Color.rgb(220, 204, 177));
        hint.setTextSize(15);
        page.addView(hint);
        urlField = new EditText(this);
        urlField.setSingleLine(true);
        urlField.setHint("https://mur-message.vercel.app/…");
        urlField.setTextColor(Color.WHITE);
        urlField.setHintTextColor(Color.LTGRAY);
        urlField.setText(getPreferences(MODE_PRIVATE).getString("admin_url", ""));
        urlField.setPadding(18, 10, 18, 10);
        page.addView(urlField);
        status = new TextView(this);
        status.setTextColor(Color.rgb(255, 180, 160));
        page.addView(status);
        Button open = new Button(this);
        open.setText("Ouvrir l’espace privé");
        open.setOnClickListener(view -> openAdmin());
        page.addView(open);
        setContentView(page);
    }

    private void openAdmin() {
        String url = urlField.getText().toString().trim();
        if (!url.startsWith(ORIGIN + "/") || url.contains("?password=")) {
            status.setText("Utilise le lien privé mur-message.vercel.app, sans code dans l’adresse.");
            return;
        }
        getPreferences(MODE_PRIVATE).edit().putString("admin_url", url).apply();
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(34, 26, 19));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, String next) {
                return !next.startsWith(ORIGIN + "/");
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web);
        web.loadUrl(url);
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else { web = null; showStart(); }
    }
}
