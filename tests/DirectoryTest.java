package la.sevenviewer.tv;

import java.util.Arrays;

public class DirectoryTest {
    public static void main(String[] args) throws Exception {
        String update = "<a class=site href='https://new.example/'>New</a>"
            + "<a class=site href='http://old.example'>Old</a>"
            + "<a data-host='good.example' href='https://wrong.example/'>Mismatch</a>"
            + "<a href='https://advert.example/'>Unrelated</a>"
            + "<a data-host='other.example' href='https://other.example/'>Other</a>";
        if (!Directory.parse(update + update).equals(Arrays.asList("new.example", "other.example")))
            throw new AssertionError("Unexpected sites");
        if (!Directory.parse("<html>Unavailable</html>").isEmpty())
            throw new AssertionError("Unexpected links on error page");
        if(args.length>0) System.out.println(Directory.fetch());
    }
}
