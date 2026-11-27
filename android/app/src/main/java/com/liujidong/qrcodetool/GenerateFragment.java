package com.liujidong.qrcodetool;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.zxing.WriterException;

/** 页签一：文本转二维码（对应桌面版 initPane1）。 */
public class GenerateFragment extends Fragment {

    private EditText input;
    private CheckBox trimCheck;
    private Button generateButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_generate, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        input = view.findViewById(R.id.input_text);
        trimCheck = view.findViewById(R.id.check_trim);
        generateButton = view.findViewById(R.id.button_generate);

        trimCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                input.setText(QrCodeUtils.trimByLine(input.getText().toString()));
            }
        });

        generateButton.setOnClickListener(v -> generate());
    }

    @Override
    public void onResume() {
        super.onResume();
        // 识别成功后回填的文本
        String pending = QrImageStore.takePendingText();
        if (pending != null && input != null) {
            input.setText(pending);
            input.setSelection(pending.length());
        }
    }

    private void generate() {
        String content = input.getText().toString();
        if (trimCheck.isChecked()) {
            content = QrCodeUtils.trimByLine(content);
            input.setText(content);
        }
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(requireContext(), R.string.toast_input_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        final String text = content;
        generateButton.setEnabled(false);
        // 800x800 编码在低端机上耗时可达数百毫秒，放到后台线程
        new Thread(() -> {
            Bitmap bitmap = null;
            try {
                bitmap = QrCodeUtils.encode(text);
            } catch (WriterException | OutOfMemoryError e) {
                // 内容过长时 zxing 会抛 WriterException
            }
            final Bitmap result = bitmap;
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                generateButton.setEnabled(true);
                if (result == null) {
                    Toast.makeText(requireContext(), R.string.toast_generate_failed,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                QrImageStore.setCurrent(result);
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showQrPreview();
                }
            });
        }).start();
    }
}