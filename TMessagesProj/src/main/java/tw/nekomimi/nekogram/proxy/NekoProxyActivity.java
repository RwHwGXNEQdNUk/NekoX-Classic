package tw.nekomimi.nekogram.proxy;

import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

public class NekoProxyActivity extends BaseFragment {

    private EditTextBoldCursor linkField;
    private TextCheckCell enableCell;
    private TextSettingsCell applyCell;
    private TextView statusView;

    public NekoProxyActivity() {
        super();
    }

    private EditTextBoldCursor mkCursor(Context context) {
        EditTextBoldCursor cursor = new EditTextBoldCursor(context);
        cursor.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        cursor.setHintColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        cursor.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        cursor.setBackground(null);
        cursor.setCursorColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        cursor.setCursorSize(AndroidUtilities.dp(20));
        cursor.setCursorWidth(1.5f);
        cursor.setSingleLine(false);
        cursor.setMaxLines(4);
        cursor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        cursor.setHint("vmess://, trojan://, ss:// or ssr://...");
        cursor.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        cursor.setHeaderHintColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        cursor.setTransformHintToHeader(true);
        cursor.setLineColors(Theme.getColor(Theme.key_windowBackgroundWhiteInputField), Theme.getColor(Theme.key_windowBackgroundWhiteInputFieldActivated), Theme.getColor(Theme.key_text_RedRegular));
        return cursor;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("NekoX Proxy");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        ScrollView scrollView = new ScrollView(context);
        root.addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scrollView.addView(layout, new ScrollView.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextInfoPrivacyCell intro = new TextInfoPrivacyCell(context);
        intro.setText("Built-in V2Ray proxy from NekoX. Paste a vmess://, trojan://, ss:// (SIP002/legacy) or ssr:// share link, then enable it. The app routes its connections through 127.0.0.1.");
        intro.setBackgroundDrawable(Theme.getThemedDrawable(context, R.drawable.greydivider, Theme.key_windowBackgroundGrayShadow));
        layout.addView(intro, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        linkField = mkCursor(context);
        linkField.setText(NekoProxyManager.getLink());
        layout.addView(linkField, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 14, 18, 8));

        enableCell = new TextCheckCell(context);
        enableCell.setTextAndCheck("Enable built-in proxy", NekoProxyManager.isEnabled(), true);
        enableCell.setOnClickListener(v -> {
            boolean enable = !NekoProxyManager.isEnabled();
            NekoProxyManager.setLink(linkField.getText().toString());
            if (enable) {
                if (!NekoProxyManager.start()) {
                    Toast.makeText(getParentActivity(), NekoProxyManager.getLastError(), Toast.LENGTH_LONG).show();
                }
            } else {
                NekoProxyManager.stop();
            }
            enableCell.setTextAndCheck("Enable built-in proxy", NekoProxyManager.isEnabled(), true);
            updateStatus();
        });
        layout.addView(enableCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        applyCell = new TextSettingsCell(context);
        applyCell.setText("Save link and reconnect", false);
        applyCell.setOnClickListener(v -> {
            NekoProxyManager.setLink(linkField.getText().toString());
            if (NekoProxyManager.isEnabled()) {
                NekoProxyManager.stop();
                if (NekoProxyManager.start()) {
                    Toast.makeText(getParentActivity(), "NekoX proxy connected", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getParentActivity(), NekoProxyManager.getLastError(), Toast.LENGTH_LONG).show();
                    NekoProxyManager.setEnabled(false);
                }
            } else {
                Toast.makeText(getParentActivity(), "Link saved. Enable the proxy to connect.", Toast.LENGTH_SHORT).show();
            }
            enableCell.setTextAndCheck("Enable built-in proxy", NekoProxyManager.isEnabled(), true);
            updateStatus();
        });
        layout.addView(applyCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        statusView = new TextView(context);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        statusView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        statusView.setPadding(AndroidUtilities.dp(18), AndroidUtilities.dp(10), AndroidUtilities.dp(18), AndroidUtilities.dp(14));
        statusView.setTypeface(Typeface.DEFAULT);
        layout.addView(statusView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateStatus();
        fragmentView = root;
        return root;
    }

    private void updateStatus() {
        if (statusView == null) {
            return;
        }
        if (NekoProxyManager.isEnabled() && NekoProxyManager.getLocalPort() > 0) {
            statusView.setText("Connected on 127.0.0.1:" + NekoProxyManager.getLocalPort());
        } else if (NekoProxyManager.isEnabled()) {
            statusView.setText("Enabled, starting... " + NekoProxyManager.getLastError());
        } else {
            statusView.setText("Disabled");
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (linkField != null) {
            String current = linkField.getText().toString();
            if (current.isEmpty()) {
                linkField.setText(NekoProxyManager.getLink());
            }
        }
        if (enableCell != null) {
            enableCell.setTextAndCheck("Enable built-in proxy", NekoProxyManager.isEnabled(), true);
        }
        updateStatus();
    }
}
