package com.liujidong.qrcodetool;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.io.IOException;
import java.io.OutputStream;

/** 页签二：二维码预览 / 识别 / 保存（对应桌面版 initPane2）。 */
public class DecodeFragment extends Fragment {

    private static final int MAX_IMAGE_SIZE = 1600;

    private ImageView imageView;
    private TextView emptyView;
    private CheckBox logoCheck;
    private Button saveButton;
    private Bitmap bitmap;
    private int seenVersion = -1;

    /** 打开二维码图片：系统文件选择器（Storage Access Framework），无需存储权限。 */
    private final ActivityResultLauncher<String[]> pickLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri != null) {
                            loadAndDecode(uri);
                        }
                    });

    /** 保存二维码：系统"另存为"对话框，无需存储权限。 */
    private final ActivityResultLauncher<String> saveLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("image/png"),
                    uri -> {
                        if (uri != null) {
                            saveTo(uri);
                        }
                    });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_decode, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        imageView = view.findViewById(R.id.image_qr);
        emptyView = view.findViewById(R.id.text_empty);
        logoCheck = view.findViewById(R.id.check_logo);
        saveButton = view.findViewById(R.id.button_save);

        view.findViewById(R.id.button_pick).setOnClickListener(v ->
                pickLauncher.launch(new String[]{"image/*"}));
        view.findViewById(R.id.button_clipboard).setOnClickListener(v -> fromClipboard());
        saveButton.setOnClickListener(v -> saveLauncher.launch("qrcode.png"));
        saveButton.setEnabled(false);
    }

    @Override
    public void onResume() {
        super.onResume();
        // 首页生成二维码后跳转过来，这里负责显示最新图片
        if (QrImageStore.getVersion() != seenVersion) {
            seenVersion = QrImageStore.getVersion();
            Bitmap current = QrImageStore.getCurrent();
            if (current != null) {
                showBitmap(current);
            }
        }
    }

    private void showBitmap(Bitmap source) {
        bitmap = source;
        imageView.setImageBitmap(source);
        emptyView.setVisibility(View.GONE);
        saveButton.setEnabled(true);
    }

    private void loadAndDecode(Uri uri) {
        final Context appContext = requireContext().getApplicationContext();
        final boolean logoMode = logoCheck.isChecked();
        Toast.makeText(getContext(), R.string.toast_decoding, Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            Bitmap loaded = null;
            String text = null;
            try {
                loaded = QrCodeUtils.loadBitmap(appContext, uri, MAX_IMAGE_SIZE);
                if (loaded != null) {
                    text = QrCodeUtils.decode(loaded, logoMode);
                }
            } catch (IOException | OutOfMemoryError e) {
                loaded = null;
            }
            final Bitmap resultBitmap = loaded;
            final String resultText = text;
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) {
                    return;
                }
                if (resultBitmap == null) {
                    Toast.makeText(requireContext(), R.string.toast_read_failed,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                QrImageStore.setCurrent(resultBitmap);
                seenVersion = QrImageStore.getVersion();
                showBitmap(resultBitmap);

                if (resultText != null) {
                    Toast.makeText(requireContext(), R.string.toast_decode_ok,
                            Toast.LENGTH_SHORT).show();
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).showDecodedText(resultText);
                    }
                } else {
                    Toast.makeText(requireContext(), R.string.toast_decode_failed,
                            Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    private void fromClipboard() {
        ClipboardManager manager = (ClipboardManager)
                requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager == null || !manager.hasPrimaryClip()) {
            Toast.makeText(requireContext(), R.string.toast_clipboard_empty,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        ClipData clip = manager.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            Toast.makeText(requireContext(), R.string.toast_clipboard_empty,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        ClipData.Item item = clip.getItemAt(0);
        Uri uri = item.getUri();
        if (uri != null) {
            loadAndDecode(uri);
            return;
        }
        CharSequence text = item.coerceToText(requireContext());
        Bitmap fromDataUrl = QrCodeUtils.decodeDataUrl(text == null ? null : text.toString());
        if (fromDataUrl != null) {
            QrImageStore.setCurrent(fromDataUrl);
            seenVersion = QrImageStore.getVersion();
            showBitmap(fromDataUrl);
            String decoded = QrCodeUtils.decode(fromDataUrl, logoCheck.isChecked());
            if (decoded != null && getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showDecodedText(decoded);
            }
            return;
        }
        Toast.makeText(requireContext(), R.string.toast_clipboard_no_image,
                Toast.LENGTH_SHORT).show();
    }

    private void saveTo(Uri uri) {
        if (bitmap == null) {
            return;
        }
        try (OutputStream out = requireContext().getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                throw new IOException("openOutputStream returned null");
            }
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw new IOException("compress failed");
            }
            Toast.makeText(requireContext(), R.string.toast_save_ok, Toast.LENGTH_SHORT).show();
        } catch (IOException | NullPointerException e) {
            Toast.makeText(requireContext(), R.string.toast_save_failed, Toast.LENGTH_SHORT).show();
        }
    }
}