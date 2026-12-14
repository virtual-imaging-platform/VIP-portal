package fr.insalyon.creatis.vip.core.client.view;

import jsinterop.annotations.JsPackage;
import jsinterop.annotations.JsType;

@JsType(isNative = true, name = "console", namespace = JsPackage.GLOBAL)
public class Console {
    public static native void log(Object message);
}
