# R8 Full Mode rules for Digit.

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static boolean isLoggable(java.lang.String, int);
}

-keepclassmembers class io.github.dhritishkalita.digit.ui.DigitViewModel {
    public <init>(android.app.Application, androidx.lifecycle.SavedStateHandle);
}

-keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context, android.util.AttributeSet);
}
