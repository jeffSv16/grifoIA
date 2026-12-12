import { motion } from "framer-motion";

import { Button } from "@/components/ui/button";

type HeroProps = {
  onEnter: () => void;
  provider?: string;
};

export function Hero({ onEnter, provider }: HeroProps) {
  return (
    <section className="relative flex min-h-screen items-center px-6 py-[12vh] md:px-12">
      <div className="mx-auto w-full max-w-5xl">
        <motion.p
          initial={{ opacity: 0, y: 24 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.7 }}
          className="font-display text-[clamp(4.5rem,14vw,9rem)] leading-[0.88] font-bold tracking-[-0.04em]"
        >
          Grifo
        </motion.p>

        <motion.h1
          initial={{ opacity: 0, y: 24 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.7, delay: 0.1 }}
          className="font-display mt-4 max-w-[14ch] text-[clamp(1.8rem,4vw,3rem)] leading-[1.1] font-medium"
        >
          Mesa de documentos.
        </motion.h1>

        <motion.p
          initial={{ opacity: 0, y: 24 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.7, delay: 0.18 }}
          className="mt-4 max-w-[36ch] text-[clamp(1rem,2vw,1.15rem)] text-muted-foreground"
        >
          Sobe o texto, pergunta o que importa. A resposta só sai com citação no trecho.
        </motion.p>

        <motion.div
          initial={{ opacity: 0, y: 24 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.7, delay: 0.28 }}
          className="mt-8 flex flex-wrap items-center gap-3"
        >
          <Button size="lg" onClick={onEnter}>
            Abrir a mesa
          </Button>
          {provider ? (
            <span className="text-sm text-muted-foreground">provedor ativo: {provider}</span>
          ) : null}
        </motion.div>
      </div>
    </section>
  );
}
