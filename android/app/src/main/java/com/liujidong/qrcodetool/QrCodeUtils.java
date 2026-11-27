package com.liujidong.qrcodetool;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.Result;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * 二维码生成 / 识别 / 图片 Base64，对应桌面版的 utils.zxing.CreateQRCode、
 * utils.zxing.ReadQRCode 以及 MainFrame 里的 imageToBase64。
 */
public final class QrCodeUtils {

    /** 与桌面版保持一致：800x800 像素、纠错等级 M、留白 2 个模块。 */
    public static final int DEFAULT_SIZE = 800;

    private QrCodeUtils() {
    }

    /** 文本转二维码位图。 */
    public static Bitmap encode(String content) throws WriterException {
        return encode(content, DEFAULT_SIZE);
    }

    public static Bitmap encode(String content, int size) throws WriterException {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);

        BitMatrix matrix = new MultiFormatWriter()
                .encode(content, BarcodeFormat.QR_CODE, size, size, hints);

        int width = matrix.getWidth();
        int height = matrix.getHeight();
        int[] pixels = new int[width * height];
        for (int y = 0; y < height; y++) {
            int offset = y * width;
            for (int x = 0; x < width; x++) {
                pixels[offset + x] = matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
            }
        }
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return bitmap;
    }

    /**
     * 识别二维码，识别失败返回 null。
     *
     * @param logoMode 中间带 LOGO 时启用 PURE_BARCODE，和桌面版一致
     */
    public static String decode(Bitmap bitmap, boolean logoMode) {
        if (bitmap == null) {
            return null;
        }
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        BinaryBitmap binaryBitmap = new BinaryBitmap(
                new HybridBinarizer(new RGBLuminanceSource(width, height, pixels)));

        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        if (logoMode) {
            hints.put(DecodeHintType.PURE_BARCODE, Boolean.TRUE);
        }

        try {
            Result result = new MultiFormatReader().decode(binaryBitmap, hints);
            return result.getText();
        } catch (ReaderException e) {
            // NotFoundException / ChecksumException / FormatException 均视为识别失败
            return null;
        }
    }

    /** 位图转 data:image/png;base64,xxx 字符串。 */
    public static String toPngBase64(Bitmap bitmap) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        return "data:image/png;base64,"
                + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    /** 解析剪贴板里的 data:image/...;base64,xxx，失败返回 null。 */
    public static Bitmap decodeDataUrl(String text) {
        if (text == null) {
            return null;
        }
        int index = text.indexOf("base64,");
        if (!text.startsWith("data:image") || index < 0) {
            return null;
        }
        try {
            byte[] bytes = Base64.decode(text.substring(index + 7), Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** 按需降采样读取图片，避免大图在低端机（API 21）上 OOM。 */
    public static Bitmap loadBitmap(Context context, Uri uri, int maxSize) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            BitmapFactory.decodeStream(in, null, bounds);
        }

        int sample = 1;
        while (Math.max(bounds.outWidth / sample, bounds.outHeight / sample) > maxSize) {
            sample *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            return BitmapFactory.decodeStream(in, null, options);
        }
    }

    /** 逐行去首尾空白，对应桌面版 trimByLine。 */
    public static String trimByLine(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String[] lines = value.split("\n", -1);
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                builder.append('\n');
            }
            builder.append(lines[i].trim());
        }
        return builder.toString();
    }
}