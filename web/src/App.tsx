import { useEffect, useState } from "react";

import { AskPanel } from "@/components/AskPanel";
import { BrandMark } from "@/components/BrandMark";
import { DocumentPanel } from "@/components/DocumentPanel";
import { HistoryPanel } from "@/components/HistoryPanel";
import { UsagePanel } from "@/components/UsagePanel";
import { Badge } from "@/components/ui/badge";
import { fetchHealth } from "@/lib/api";

export default function App() {
  const [provider, setProvider] = useState<string>();
  const [usageKey, setUsageKey] = useState(0);

  useEffect(() => {
    fetchHealth()
      .then((health) => setProvider(health.provider))
      .catch(() => setProvider(undefined));
  }, []);

  function bumpUsage() {
    setUsageKey((value) => value + 1);
  }

  return (
    <div className="min-h-dvh bg-background text-foreground">
      <header className="sticky top-0 z-10 border-b border-border bg-background/95 backdrop-blur-sm">
        <div className="mx-auto flex w-full max-w-6xl items-center justify-between gap-3 px-3 py-3 sm:gap-4 sm:px-6 sm:py-4">
          <div className="flex min-w-0 items-center gap-2.5 sm:gap-3">
            <BrandMark className="h-8 w-8 shrink-0 sm:h-10 sm:w-10" />
            <div className="min-w-0">
              <h1 className="truncate text-lg font-bold tracking-tight sm:text-2xl">Grifo</h1>
              <p className="truncate text-xs text-muted-foreground sm:text-sm">Mesa de documentos</p>
            </div>
          </div>
          {provider ? (
            <Badge variant="outline" className="shrink-0 max-w-[40%] truncate">
              {provider}
            </Badge>
          ) : null}
        </div>
      </header>

      <main className="mx-auto grid w-full max-w-6xl grid-cols-1 gap-3 px-3 py-3 sm:gap-4 sm:px-6 sm:py-6 md:grid-cols-2 md:gap-6">
        <DocumentPanel onSaved={bumpUsage} refreshKey={usageKey} />
        <AskPanel onAsked={bumpUsage} />
        <div className="md:col-span-2">
          <HistoryPanel refreshKey={usageKey} />
        </div>
        <div className="md:col-span-2">
          <UsagePanel refreshKey={usageKey} />
        </div>
      </main>
    </div>
  );
}
