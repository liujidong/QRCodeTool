package com.liujidong.qrcodetool;

import android.graphics.Bitmap;

/** 三个页签之间共享的内存状态（应用内临时数据，不落盘）。 */
public final class QrImageStore {

    private static Bitmap current;
    private static int version;
    private static String pendingText;

    private QrImageStore() {
    }

    public static void setCurrent(Bitmap bitmap) {
        current = bitmap;
        version++;
    }

    public static Bitmap getCurrent() {
        return current;
    }

    public static int getVersion() {
        return version;
    }

    public static void setPendingText(String text) {
        pendingText = text;
    }

    public static String takePendingText() {
        String text = pendingText;
        pendingText = null;
        return text;
    }
}