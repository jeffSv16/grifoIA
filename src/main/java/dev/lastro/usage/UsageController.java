package dev.lastro.usage;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class UsageController {

    private final UsageLog usageLog;

    public UsageController(UsageLog usageLog) {
        this.usageLog = usageLog;
    }

    @GetMapping("/api/usage")
    public List<UsageEntry> list() {
        return usageLog.list();
    }
}
