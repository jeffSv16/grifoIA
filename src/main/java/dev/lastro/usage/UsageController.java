package dev.lastro.usage;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UsageController {

    private final UsageLog usageLog;

    public UsageController(UsageLog usageLog) {
        this.usageLog = usageLog;
    }

    @GetMapping("/api/usage")
    public UsageReport list() {
        return usageLog.report();
    }
}
