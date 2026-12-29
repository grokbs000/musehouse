package tw.muse30;

public class MuseUrlTest {
    public static void main(String[] args) {
        assert MuseUrl.HOME.equals(MuseUrl.page("https://muse.ai"));
        String path = "https://muse.ai/example/1";
        assert path.equals(MuseUrl.page(path));
        for (String bad : new String[]{null,"http://muse.ai/","https://musi.ai/",
                "https://muse.ai.example.org/","https://muse.ai@other.org/",
                "https://muse.ai/\\other.org","javascript:alert(1)"}) {
            assert MuseUrl.page(bad)==null : bad;
        }
        System.out.println("Muse URL tests passed");
    }
}
