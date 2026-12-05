package dev.astra.nothingaccenticons;

import java.lang.reflect.Method;

public final class DrawMethodLookupTest {
    public static void main(String[] args) {
        DrawMethodLookup lookup = new DrawMethodLookup(Object.class);
        Method first = lookup.find(Clock.class);
        check(first != null && first.getDeclaringClass() == Clock.class, "Discover the actual declared drawing method");
        for (int layout = 0; layout < 10_000; layout++) {
            check(lookup.find(Clock.class) == first, "Repeated layouts reuse the resolved Method");
            check(lookup.find(NoDraw.class) == null, "Remember classes without a drawing method");
        }
        Method animated = lookup.find(Animation.class);
        check(animated != null && animated.getDeclaringClass() == Animation.class,
                "A newly attached widget class is still discovered");
        check(lookup.find(Inherited.class) == null, "Superclass handling remains with the caller");
        check(lookup.find(WrongSignature.class) == null, "Do not hook an unrelated overload");
        check(new DrawMethodLookup(String.class).find(WrongSignature.class) != null,
                "The requested Canvas type is part of the lookup instance");
        System.out.println("DrawMethodLookup: all checks passed");
    }

    static class Clock { protected void onDraw(Object canvas) { } }
    static class Animation { protected void onDraw(Object canvas) { } }
    static class NoDraw { }
    static class Inherited extends Clock { }
    static class WrongSignature { protected void onDraw(String value) { } }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
