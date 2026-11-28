import java.io.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;

public class FontTest {
    public static void main(String[] args) throws Exception {
        for (String path : args) {
            try {
                PDDocument doc = new PDDocument();
                PDPage page = new PDPage(PDRectangle.A4);
                doc.addPage(page);
                PDType0Font font = PDType0Font.load(doc, new FileInputStream(path), true);
                PDPageContentStream cs = new PDPageContentStream(doc, page);
                cs.beginText();
                cs.setFont(font, 18);
                cs.newLineAtOffset(60, 700);
                cs.showText("\u5371\u9669 \u6807\u7b7e \u751f\u4ea7\u4f01\u4e1a\u4fe1\u606f");
                cs.endText();
                cs.close();
                File out = new File(path + ".test.pdf");
                doc.save(out);
                doc.close();
                System.out.println("FONT_OK " + path + " -> " + out.length() + " bytes");
            } catch (Throwable e) {
                System.out.println("FONT_FAIL " + path + " : " + e.getClass().getSimpleName() + " " + e.getMessage());
            }
        }
    }
}
