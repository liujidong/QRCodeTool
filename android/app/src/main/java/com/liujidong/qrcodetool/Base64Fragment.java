package com.liujidong.qrcodetool;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** 页签三：图片转 Base64（对应桌面版 initPane3）。 */
public class Base64Fragment extends Fragment {

    private static final int MAX_IMAGE_SIZE = 2000;

    private EditText output;

    private final ActivityResultLauncher<String[]> pickLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri != null) {
                            convert(uri);
                        }
                    });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_base64, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        output = view.findViewById(R.id.output_base64);
        view.findViewById(R.id.button_base64_pick).setOnClickListener(v ->
                pickLauncher.launch(new String[]{"image/*"}));
        view.findViewById(R.id.button_base64_clipboard).setOnClickListener(v -> fromClipboard());
        view.findViewById(R.id.button_base64_copy).setOnClickListener(v -> copyOutput());
    }

    private void convert(Uri uri) {
        final Context appContext = requireContext().getApplicationContext();
        new Thread(() -> {
            String base64 = null;
            try {
                Bitmap bitmap = QrCodeUtils.loadBitmap(appContext, uri, MAX_IMAGE_SIZE);
                if (bitmap != null) {
                    base64 = QrCodeUtils.toPngBase64(bitmap);
                }
            } catch (Exception e) {
                base64 = null;
            }
            final String result = base64;
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) {
                    return;
                }
                if (result == null) {
                    Toast.makeText(requireContext(), R.string.toast_read_failed,
                            Toast.LENGTH_SHORT).show();
                } else {
                    output.setText(result);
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
        CharSequence text = item.coerceToText(requireContext());
        if (text != null && text.toString().startsWith("data:image")) {
            output.setText(text.toString());
            return;
        }
        Uri uri = item.getUri();
        if (uri != null) {
            convert(uri);
            return;
        }
        Toast.makeText(requireContext(), R.string.toast_clipboard_no_image,
                Toast.LENGTH_SHORT).show();
    }

    private void copyOutput() {
        String text = output.getText().toString();
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(requireContext(), R.string.toast_nothing_to_copy,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager manager = (ClipboardManager)
                requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager != null) {
            manager.setPrimaryClip(ClipData.newPlainText("base64", text));
            Toast.makeText(requireContext(), R.string.toast_copy_ok, Toast.LENGTH_SHORT).show();
        }
    }
}