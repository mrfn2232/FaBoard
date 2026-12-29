// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
final class NativeAsr {
    static { System.loadLibrary("parsvoice"); }
    static native long load(String model, String vad, int threads);
    static native void freeModel(long model);
    static native long start(long model, String language);
    static native String push(long session, short[] pcm, int count);
    static native String finish(long session);
    static native void freeSession(long session);
    private NativeAsr() {}
}
