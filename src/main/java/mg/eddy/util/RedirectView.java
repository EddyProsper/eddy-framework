package mg.eddy.util;

public final class RedirectView {

    private final String path;

    public RedirectView(String path) {
        if (path == null || !path.startsWith("/") || path.startsWith("//")) {
            throw new IllegalArgumentException("A local absolute path is required");
        }
        this.path = path;
    }

    public String getPath() {
        return path;
    }
}
