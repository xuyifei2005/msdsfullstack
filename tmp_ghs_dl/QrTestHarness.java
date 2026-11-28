import com.ruoyi.system.util.QrCodeEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class QrTestHarness {
    public static void main(String[] args) throws Exception {
        List<String> lines = Files.readAllLines(Paths.get(args[0]), StandardCharsets.UTF_8);
        int idx = 0;
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            String[] p = line.split("\t", -1);
            String content = p[0];
            QrCodeEncoder.Ecc ecc = QrCodeEncoder.Ecc.valueOf(p[1]);
            int ver = Integer.parseInt(p[2]);
            int mask = Integer.parseInt(p[3]);
            System.out.println("###CASE " + (idx++) + " ver=" + ver + " mask=" + mask + " ecc=" + p[1]);
            System.out.print(QrCodeEncoder.encode(content, ecc, ver, mask).toText());
        }
    }
}
