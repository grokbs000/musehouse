package tw.muse30;

import java.net.URI;

final class MuseUrl {
    static final String HOME = "https://muse.ai/";

    static String page(String value) {
        if ("https://muse.ai".equals(value)) return HOME;
        if (value == null || !value.startsWith(HOME)) return null;
        try {
            URI uri = URI.create(value);
            if (!"muse.ai".equals(uri.getRawAuthority())) return null;
            return uri.normalize().toASCIIString();
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }
}
