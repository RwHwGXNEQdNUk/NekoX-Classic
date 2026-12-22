package tw.nekomimi.nekogram.settings;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;

import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.proxy.NekoProxyActivity;

public class NekoSettingsActivity extends BaseFragment {

    private TextCheckCell disableVibrationCell;
    private TextCheckCell useSystemEmojiCell;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("NekoX Settings");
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
        intro.setText("Partial NekoX settings ported from NekoX 9.5.6-preview01. More NekoX settings will be added incrementally.");
        intro.setBackgroundDrawable(Theme.getThemedDrawable(context, R.drawable.greydivider, Theme.key_windowBackgroundGrayShadow));
        layout.addView(intro, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        disableVibrationCell = new TextCheckCell(context);
        disableVibrationCell.setTextAndCheck("Disable vibration", NekoConfig.disableVibration.Bool(), true);
        disableVibrationCell.setOnClickListener(v -> {
            boolean checked = !NekoConfig.disableVibration.Bool();
            NekoConfig.disableVibration.setConfigBool(checked);
            disableVibrationCell.setChecked(checked);
        });
        layout.addView(disableVibrationCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        useSystemEmojiCell = new TextCheckCell(context);
        useSystemEmojiCell.setTextAndCheck("Use system emoji", NekoConfig.useSystemEmoji.Bool(), true);
        useSystemEmojiCell.setOnClickListener(v -> {
            boolean checked = !NekoConfig.useSystemEmoji.Bool();
            NekoConfig.useSystemEmoji.setConfigBool(checked);
            useSystemEmojiCell.setChecked(checked);
        });
        layout.addView(useSystemEmojiCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextSettingsCell proxyCell = new TextSettingsCell(context);
        proxyCell.setText("NekoX Proxy settings", true);
        proxyCell.setOnClickListener(v -> presentFragment(new NekoProxyActivity()));
        layout.addView(proxyCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView footer = new TextView(context);
        footer.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        footer.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        footer.setPadding(AndroidUtilities.dp(18), AndroidUtilities.dp(10), AndroidUtilities.dp(18), AndroidUtilities.dp(14));
        footer.setGravity(Gravity.LEFT);
        footer.setText("Proxy support: VMess, Trojan, Shadowsocks, ShadowsocksR.");
        layout.addView(footer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        fragmentView = root;
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (disableVibrationCell != null) {
            disableVibrationCell.setChecked(NekoConfig.disableVibration.Bool());
        }
        if (useSystemEmojiCell != null) {
            useSystemEmojiCell.setChecked(NekoConfig.useSystemEmoji.Bool());
        }
    }
}
