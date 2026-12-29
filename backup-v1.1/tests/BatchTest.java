package tw.muse30;
import java.util.*;

public class BatchTest {
    public static void main(String[] args) {
        Set<Integer> all = new LinkedHashSet<>();
        for (int i=1; i<=30; i++) all.add(i);
        for (int limit : new int[]{1, 3, 30}) {
            Batch b = new Batch(all, limit);
            Set<Integer> seen = new HashSet<>();
            while (!b.done()) {
                List<Integer> running = new ArrayList<>();
                Integer id;
                while ((id=b.next())!=null) {
                    assert seen.add(id);
                    running.add(id);
                }
                assert running.size()==limit;
                Collections.reverse(running);
                for (int target : running) {
                    assert b.finish(target);
                    assert !b.finish(target);
                }
            }
            assert seen.equals(all);
        }
        Batch b = new Batch(all,3);
        int first=b.next();
        b.next();
        assert b.finish(first);
        assert b.cancel().size()==29;
        assert b.done() && b.next()==null && !b.finish(2);
        System.out.println("Batch tests passed");
    }
}
