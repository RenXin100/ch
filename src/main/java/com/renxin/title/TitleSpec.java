package com.renxin.title;
public record TitleSpec(String title, Mode mode, int[] colors) {
    public enum Mode { SINGLE, PALETTE }
}