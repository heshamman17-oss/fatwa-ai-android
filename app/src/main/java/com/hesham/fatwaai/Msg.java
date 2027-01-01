package com.hesham.fatwaai;

import java.util.ArrayList;
import java.util.List;

/** One chat bubble. */
public class Msg {
    public static final int USER = 0;
    public static final int AI = 1;
    public static final int SYS = 2;
    public static final int TYPING = 3;

    public int kind;
    public String text = "";
    public String ruling = "";
    public String summary = "";
    public String condition = "";
    public String notice = "";
    public String videoUrl = "";
    public String videoTitle = "";
    public String linkUrl = "";
    public String linkText = "";
    public List<Src> sources = new ArrayList<>();
    public List<Src> matches = new ArrayList<>();

    public Msg(int kind, String text) {
        this.kind = kind;
        this.text = text == null ? "" : text;
    }

    public static boolean isBigRuling(String r) {
        if (r == null) return false;
        String t = r.trim();
        return t.equals("حرام") || t.equals("حلال") || t.equals("واجب")
                || t.equals("مستحب") || t.equals("مكروه");
    }
}
