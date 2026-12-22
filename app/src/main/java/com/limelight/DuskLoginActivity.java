package com.limelight;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.maplehugs.duskshine.mobile.Mobile;

// Email + password login; on success the PC list (PcView) takes over.
public class DuskLoginActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(pad, pad * 2, pad, pad);

        TextView title = new TextView(this);
        title.setText("duskshine");
        title.setTextSize(32);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, pad);
        col.addView(title);

        final EditText server = field(col, "servidor", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        server.setText(Duskshine.DEFAULT_SERVER);
        final EditText email = field(col, "email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        final EditText password = field(col, getString(R.string.dusk_password), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        final Button go = new Button(this);
        go.setText(R.string.dusk_sign_in);
        col.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final TextView status = new TextView(this);
        status.setPadding(0, pad / 2, 0, 0);
        status.setGravity(Gravity.CENTER);
        col.addView(status);
        TextView signup = new TextView(this);
        signup.setText(R.string.dusk_sign_up);
        signup.setOnClickListener((View v) -> {
            String url = server.getText().toString().trim().replaceAll("/+$", "") + "/signup";
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (ActivityNotFoundException ex) { // no browser, e.g. on a TV
                status.setText(url);
            }
        });
        signup.setGravity(Gravity.CENTER);
        signup.setPadding(0, pad, 0, 0);
        signup.setAlpha(0.7f);
        col.addView(signup);

        go.setOnClickListener((View v) -> {
            go.setEnabled(false);
            status.setText(R.string.dusk_connecting);
            final String s = server.getText().toString().trim();
            final String e = email.getText().toString().trim();
            final String p = password.getText().toString();
            new Thread(() -> {
                String err = null;
                try {
                    Duskshine.identify(this);
                    Mobile.login(Duskshine.dir(this), s, e, p, Duskshine.deviceName());
                } catch (Exception ex) {
                    err = ex.getMessage();
                }
                final String fe = err;
                runOnUiThread(() -> {
                    if (fe == null) {
                        startActivity(new Intent(this, PcView.class));
                        finish();
                    } else {
                        status.setText(fe);
                        go.setEnabled(true);
                    }
                });
            }).start();
        });

        // debug builds only: `am start -e server … -e email … -e password …` fills the form and logs in (for adb tests)
        if (BuildConfig.DEBUG && getIntent().hasExtra("email")) {
            server.setText(getIntent().getStringExtra("server"));
            email.setText(getIntent().getStringExtra("email"));
            password.setText(getIntent().getStringExtra("password"));
            go.performClick();
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(col);
        setContentView(scroll);
    }

    private EditText field(LinearLayout parent, String hint, int type) {
        EditText t = new EditText(this);
        t.setHint(hint);
        t.setInputType(type);
        t.setSingleLine(true);
        // keep the form visible in landscape instead of a fullscreen text box
        t.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        if ((type & InputType.TYPE_TEXT_VARIATION_PASSWORD) == InputType.TYPE_TEXT_VARIATION_PASSWORD) {
            // setSingleLine drops the password masking, so put it back
            t.setTransformationMethod(PasswordTransformationMethod.getInstance());
        }
        parent.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }
}
