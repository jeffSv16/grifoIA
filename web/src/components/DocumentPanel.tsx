import { useState, type FormEvent } from "react";

import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Separator } from "@/components/ui/separator";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Textarea } from "@/components/ui/textarea";
import { saveFile, saveText } from "@/lib/api";

type DocumentPanelProps = {
  onSaved: () => void;
  onContinue: () => void;
};

export function DocumentPanel({ onSaved, onContinue }: DocumentPanelProps) {
  const [title, setTitle] = useState("");
  const [text, setText] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [status, setStatus] = useState<string | null>(null);
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);

  async function handleText(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(false);
    setStatus("Guardando…");
    try {
      const doc = await saveText(title.trim(), text);
      setStatus(`Guardado: ${doc.title} (${doc.chunkCount} trecho${doc.chunkCount === 1 ? "" : "s"}).`);
      setTitle("");
      setText("");
      onSaved();
    } catch (err) {
      setError(true);
      setStatus(err instanceof Error ? err.message : "Falha ao guardar.");
    } finally {
      setBusy(false);
    }
  }

  async function handleFile(event: FormEvent) {
    event.preventDefault();
    if (!file) {
      setError(true);
      setStatus("Escolha um arquivo.");
      return;
    }
    setBusy(true);
    setError(false);
    setStatus("Enviando arquivo…");
    try {
      const doc = await saveFile(file);
      setStatus(`Arquivo guardado: ${doc.title} (${doc.chunkCount} trecho${doc.chunkCount === 1 ? "" : "s"}).`);
      setFile(null);
      onSaved();
    } catch (err) {
      setError(true);
      setStatus(err instanceof Error ? err.message : "Falha ao enviar.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Documento</CardTitle>
        <CardDescription>Texto puro, PDF, foto ou PDF escaneado.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-5">
        <Tabs defaultValue="texto">
          <TabsList>
            <TabsTrigger value="texto">Texto</TabsTrigger>
            <TabsTrigger value="arquivo">Arquivo</TabsTrigger>
          </TabsList>

          <TabsContent value="texto">
            <form className="space-y-4" onSubmit={handleText}>
              <div className="space-y-2">
                <Label htmlFor="title">Título</Label>
                <Input
                  id="title"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  maxLength={180}
                  required
                  placeholder="Contrato"
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="text">Texto</Label>
                <Textarea
                  id="text"
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  required
                  placeholder="Cole o trecho aqui."
                />
              </div>
              <Button type="submit" disabled={busy}>
                Guardar texto
              </Button>
            </form>
          </TabsContent>

          <TabsContent value="arquivo">
            <form className="space-y-4" onSubmit={handleFile}>
              <div className="space-y-2">
                <Label htmlFor="file">Arquivo</Label>
                <Input
                  id="file"
                  type="file"
                  accept=".pdf,.txt,.md,image/*"
                  onChange={(e) => setFile(e.target.files?.[0] ?? null)}
                  required
                />
              </div>
              <Button type="submit" disabled={busy}>
                Enviar arquivo
              </Button>
            </form>
          </TabsContent>
        </Tabs>

        {status ? (
          <p className={error ? "text-sm text-[#8a3b16]" : "text-sm text-primary"}>{status}</p>
        ) : null}

        <Separator />

        <div className="flex justify-end">
          <Button variant="secondary" onClick={onContinue}>
            Ir para pergunta
          </Button>
        </div>
      </CardContent>
    </Card>
  );
}
