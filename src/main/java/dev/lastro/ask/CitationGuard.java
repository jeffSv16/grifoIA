package dev.lastro.ask;

import java.util.Set;

public final class CitationGuard {

    private CitationGuard() {
    }

    public static Verdict check(DraftAnswer draft, Set<String> allowedIds) {
        if (draft.answer() == null || draft.answer().isBlank()) {
            return Verdict.reject("EMPTY_ANSWER");
        }
        if (draft.citations() == null || draft.citations().isEmpty()) {
            return Verdict.reject("MISSING_CITATION");
        }
        for (String id : draft.citations()) {
            if (id == null || id.isBlank() || !allowedIds.contains(id)) {
                return Verdict.reject("CITATION_NOT_IN_CONTEXT");
            }
        }
        return Verdict.ok();
    }

    public record Verdict(boolean accepted, String reason) {

        public static Verdict ok() {
            return new Verdict(true, null);
        }

        public static Verdict reject(String reason) {
            return new Verdict(false, reason);
        }
    }
}
