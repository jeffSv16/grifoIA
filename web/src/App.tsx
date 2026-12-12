import { AnimatePresence, motion } from "framer-motion";
import { useEffect, useState } from "react";

import { AskPanel } from "@/components/AskPanel";
import { DeskShell, type DeskView } from "@/components/DeskShell";
import { DocumentPanel } from "@/components/DocumentPanel";
import { Hero } from "@/components/Hero";
import { UsagePanel } from "@/components/UsagePanel";
import { fetchHealth } from "@/lib/api";

type Screen = "hero" | "desk";

export default function App() {
  const [screen, setScreen] = useState<Screen>("hero");
  const [view, setView] = useState<DeskView>("documento");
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
    <>
      <div className="atmosphere" aria-hidden="true" />
      <AnimatePresence mode="wait">
        {screen === "hero" ? (
          <motion.div
            key="hero"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0, y: -20 }}
            transition={{ duration: 0.35 }}
          >
            <Hero
              provider={provider}
              onEnter={() => {
                setScreen("desk");
                setView("documento");
              }}
            />
          </motion.div>
        ) : (
          <motion.div
            key="desk"
            initial={{ opacity: 0, y: 24 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.35 }}
          >
            <DeskShell
              view={view}
              onViewChange={setView}
              onBack={() => setScreen("hero")}
              provider={provider}
            >
              {view === "documento" ? (
                <DocumentPanel
                  onSaved={bumpUsage}
                  onContinue={() => setView("pergunta")}
                />
              ) : null}
              {view === "pergunta" ? <AskPanel onAsked={bumpUsage} /> : null}
              {view === "uso" ? <UsagePanel refreshKey={usageKey} /> : null}
            </DeskShell>
          </motion.div>
        )}
      </AnimatePresence>
    </>
  );
}
