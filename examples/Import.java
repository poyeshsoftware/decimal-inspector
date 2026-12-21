import static io.github.poyeshsoftware.decimal.DecimalInspector.*;
import java.util.List;

class Import {
    public static void main(String[] args) {
        var totals = audit(List.of("1,250.00", "1.250,00", "1,250", "", "-5.0040", "4O"),
            Style.AUTO, 2, (row, r) -> {
                if (r.accepted().isEmpty())
                    System.out.println(row + " " + r.status() + " " + r.candidates());
            });
        System.out.println(totals);
    }
}
