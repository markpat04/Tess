package th.family.slipledger.lint;

import com.android.tools.lint.detector.api.*;
import com.intellij.psi.PsiMethod;
import java.util.EnumSet;
import java.util.List;
import org.jetbrains.uast.UCallExpression;

/** Ledger data must never reach logcat or stdout: bans android.util.Log and println in app code. */
public final class NoLoggingDetector extends Detector implements SourceCodeScanner {
    public static final Issue ISSUE = Issue.create(
            "TessNoLogging",
            "Logging is banned in app code",
            "TESS handles private financial data offline. `android.util.Log`, `print` and `println` "
                    + "can leak it to logcat or bug reports, so app code must not call them.",
            Category.SECURITY, 8, Severity.ERROR,
            new Implementation(NoLoggingDetector.class, EnumSet.of(Scope.JAVA_FILE)));

    @Override public List<String> getApplicableMethodNames() {
        return List.of("v", "d", "i", "w", "e", "wtf", "println", "print");
    }

    @Override public void visitMethodCall(JavaContext context, UCallExpression node, PsiMethod method) {
        var evaluator = context.getEvaluator();
        boolean banned = evaluator.isMemberInClass(method, "android.util.Log")
                || evaluator.isMemberInClass(method, "kotlin.io.ConsoleKt")
                || evaluator.isMemberInClass(method, "java.io.PrintStream");
        if (banned) {
            context.report(ISSUE, node, context.getLocation(node),
                    "Do not log in app code; ledger data must stay on the device.");
        }
    }
}
