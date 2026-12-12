package th.family.slipledger.lint;

import com.android.tools.lint.client.api.IssueRegistry;
import com.android.tools.lint.client.api.Vendor;
import com.android.tools.lint.detector.api.ApiKt;
import com.android.tools.lint.detector.api.Issue;
import java.util.List;

public final class TessIssueRegistry extends IssueRegistry {
    @Override public List<Issue> getIssues() { return List.of(NoLoggingDetector.ISSUE); }
    @Override public int getApi() { return ApiKt.CURRENT_API; }
    @Override public Vendor getVendor() { return new Vendor("TESS", "th.family.slipledger", null, null); }
}
