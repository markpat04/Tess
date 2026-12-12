package th.family.slipledger.lint;

import static com.android.tools.lint.checks.infrastructure.TestFiles.java;
import static com.android.tools.lint.checks.infrastructure.TestFiles.kotlin;
import static com.android.tools.lint.checks.infrastructure.TestLintTask.lint;

import org.junit.Test;

public class NoLoggingDetectorTest {
    private static final com.android.tools.lint.checks.infrastructure.TestFile LOG_STUB = java(
            "package android.util;\n"
                    + "public final class Log { public static int d(String tag, String msg) { return 0; } }\n");

    @Test public void flagsAndroidLogAndPrintln() {
        lint().allowMissingSdk().files(LOG_STUB, kotlin(
                "package th.family.slipledger\n"
                        + "import android.util.Log\n"
                        + "fun save(amount: Long) {\n"
                        + "    Log.d(\"TESS\", \"saved $amount\")\n"
                        + "    println(amount)\n"
                        + "}\n"))
                .issues(NoLoggingDetector.ISSUE)
                .run()
                .expectErrorCount(2);
    }

    @Test public void allowsOrdinaryCalls() {
        lint().allowMissingSdk().files(kotlin(
                "package th.family.slipledger\n"
                        + "class Ledger { fun d(x: String) = x }\n"
                        + "fun save() { Ledger().d(\"ok\") }\n"))
                .issues(NoLoggingDetector.ISSUE)
                .run()
                .expectClean();
    }
}
