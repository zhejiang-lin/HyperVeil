package miui.security;
// Compile only. Xiaomi supplies this class at runtime.
public abstract class SecurityManager {
    public abstract java.util.List<String> getAllPrivacyApps(int userId);
    public abstract void setPrivacyApp(String name, int userId, boolean hidden);
}
