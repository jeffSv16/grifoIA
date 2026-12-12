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
    <div className="min-h-screen bg-background text-foreground">
      <header className="border-b border-border">
        <div className="mx-auto flex w-full max-w-6xl items-center justify-between gap-4 px-4 py-4 sm:px-6">
          <div className="flex items-center gap-3">
            <BrandMark className="h-9 w-9 shrink-0 text-foreground sm:h-10 sm:w-10" />
            <div>
              <h1 className="text-xl font-bold tracking-tight sm:text-2xl">Grifo</h1>
              <p className="text-sm text-muted-foreground">Mesa de documentos</p>
            </div>
          </div>
          {provider ? <Badge variant="outline">{provider}</Badge> : null}
        </div>
      </header>

      <main className="mx-auto grid w-full max-w-6xl gap-4 px-4 py-4 sm:px-6 sm:py-6 lg:grid-cols-2 lg:gap-6">
        <DocumentPanel onSaved={bumpUsage} refreshKey={usageKey} />
        <AskPanel onAsked={bumpUsage} />
        <div className="lg:col-span-2">
          <HistoryPanel refreshKey={usageKey} />
        </div>
        <div className="lg:col-span-2">
          <UsagePanel refreshKey={usageKey} />
        </div>
      </main>
    </div>
  );
}
