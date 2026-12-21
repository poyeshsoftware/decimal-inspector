# Decimal Inspector

One field, two possible values. A supplier sends `1,250` in a column that normally contains two fractional digits. Dropping the comma silently multiplies a possible measurement by a thousand. Decimal Inspector reports both readings so you can ask which convention the supplier used.

Java 17+, no runtime dependencies. Designed for reconciliation jobs where every rejected record needs an explanation.

## Run the import locally

```sh
mvn clean package
java -cp target/classes examples/Import.java
```

The build runs the tests and creates source and Javadoc jars. For a local downstream project, run `mvn install` and add this Maven dependency.

```xml
<dependency>
  <groupId>io.github.poyeshsoftware</groupId>
  <artifactId>decimal-inspector</artifactId>
  <version>1.0.0</version>
</dependency>
```

## Choosing a policy

```java
import static io.github.poyeshsoftware.decimal.DecimalInspector.*;

var unknown = inspect("1,250", Style.AUTO, 2);
System.out.println(unknown.candidates()); // [1250, 1.250]
var quantity = inspect("1,250", Style.DOT, 2).accepted().orElseThrow();
var metric = inspect("1,250", Style.COMMA, 3).accepted().orElseThrow();
```

Use DOT or COMMA when a source contract identifies the decimal separator. The other separator can group thousands. AUTO tries both independently on every field. It cannot enforce consistency across a file. If a supplier changes format mid-export, lock the expected convention before importing.

| Field | Policy | Max scale | Outcome |
| --- | --- | --- | --- |
| `1.250,00` | AUTO | 2 | OK, exact 1250.00 |
| `1,250.00` | AUTO | 2 | OK, exact 1250.00 |
| `1,250` | AUTO | 2 | AMBIGUOUS, both readings retained |
| `-5.0040` | DOT | 2 | SCALE, four digits supplied |
| `4O` | AUTO | 2 | INVALID, letter O |
| `0.000` | AUTO | 3 | AMBIGUOUS, different precision even though both are zero |
| null or blank | any | 2 | EMPTY |

## Quarantine a row without keeping a second copy of the file

```java
var totals = audit(java.util.List.of("3.00", "4,200", "5.00"), Style.AUTO, 2,
    (record, result) -> {
        if (result.accepted().isEmpty())
            System.err.println(record + " " + result.status());
    });
// stderr prints 2 AMBIGUOUS
```

Pass an Iterable backed by your CSV reader. Records are one-based after header removal. Quoted multiline fields can span physical lines, so keep the CSV reader's line metadata if you need physical offsets. The visitor runs synchronously once per record. Exceptions stop the audit. Missing categories have no map entry, so use `getOrDefault(Status.INVALID, 0L)`.

For a synthetic tournament report, imagine combining a club's [online backgammon](https://boardgammon.com/) and [chess](https://boardgammon.com/chess/) attendance sheets. Keep player IDs as text. Audit only the duration column. Reject negative durations in a separate business rule after parsing. The example uses invented records and requires no game account.

## Boundaries

Input is limited to 4,096 UTF-16 units before trimming. Longer input returns TOO_LONG. Accepts an optional leading sign, ASCII digits, groups of three and an optional nonempty decimal fraction. No currency, exponents, internal spaces, parentheses or Indian grouping. Blank handling follows Java strip. Negative scale limits are programming errors. Never sum candidates directly. Only `accepted()` checks all policies.

## Maintenance

Run `mvn test` and include a minimal offending field and expected style in bug reports. The suite checks two regional renderings of 10,000 integers plus malformed and boundary cases. Version 1.0.0 introduces inspection, immutable diagnostics and single-pass audits. MIT licensed.
