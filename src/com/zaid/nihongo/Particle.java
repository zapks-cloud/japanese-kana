package com.zaid.nihongo;

import java.util.ArrayList;
import java.util.List;

/** One particle (grammar tool) with its explanation and two examples. */
public class Particle {

    public static class Example {
        public String japanese = "";
        public String readingAr = "";
        public String meaningAr = "";
    }

    public String id = "";
    public String ch = "";
    public String readingAr = "";
    public String nameAr = "";
    public String explanationAr = "";
    public String source = "";
    public final List<Example> examples = new ArrayList<Example>();
}
