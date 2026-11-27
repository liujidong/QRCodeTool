package com.liujidong.qrcodetool;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * 单 Activity + 三个页签，对应桌面版 JTabbedPane：
 * 0 文本转二维码 / 1 识别二维码 / 2 图片转 Base64。
 */
public class MainActivity extends AppCompatActivity {

    private static final int TAB_GENERATE = 0;
    private static final int TAB_DECODE = 1;

    private ViewPager2 pager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.title_toolbar);

        TabLayout tabs = findViewById(R.id.tabs);
        pager = findViewById(R.id.pager);
        pager.setOffscreenPageLimit(2);
        pager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                switch (position) {
                    case TAB_GENERATE:
                        return new GenerateFragment();
                    case TAB_DECODE:
                        return new DecodeFragment();
                    default:
                        return new Base64Fragment();
                }
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });

        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            switch (position) {
                case TAB_GENERATE:
                    tab.setText(R.string.tab_generate);
                    break;
                case TAB_DECODE:
                    tab.setText(R.string.tab_decode);
                    break;
                default:
                    tab.setText(R.string.tab_base64);
                    break;
            }
        }).attach();
    }

    /** 生成成功后跳到「识别二维码」页预览，和桌面版行为一致。 */
    public void showQrPreview() {
        pager.setCurrentItem(TAB_DECODE, true);
    }

    /** 识别成功后回填文本并跳到首页，和桌面版行为一致。 */
    public void showDecodedText(String text) {
        QrImageStore.setPendingText(text);
        pager.setCurrentItem(TAB_GENERATE, true);
    }
}