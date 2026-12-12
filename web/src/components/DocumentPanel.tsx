import { useEffect, useRef, useState, type FormEvent } from "react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Textarea } from "@/components/ui/textarea";
import { deleteDocument, fetchDocuments, saveFile, saveText, type StoredDocument } from "@/lib/api";

type DocumentPanelProps = {
  onSaved: () => void;
  refreshKey: number;
};

export function DocumentPanel({ onSaved, refreshKey }: DocumentPanelProps) {
  const [title, setTitle] = useState("");
  const [text, setText] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [status, setStatus] = useState<string | null>(null);
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);
  const [documents, setDocuments] = useState<StoredDocument[]>([]);
  const fileInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    let alive = true;
    fetchDocuments()
      .then((items) => {
        if (alive) setDocuments(items);
      })
      .catch(() => {
        if (alive) setDocuments([]);
      });
    return () => {
      alive = false;
    };
  }, [refreshKey]);

  function clearSelectedFile() {
    setFile(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = "";
    }
  }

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
      clearSelectedFile();
      onSaved();
    } catch (err) {
      setError(true);
      setStatus(err instanceof Error ? err.message : "Falha ao enviar.");
    } finally {
      setBusy(false);
    }
  }

  async function handleDelete(id: string, docTitle: string) {
    setBusy(true);
    setError(false);
    setStatus(`Removendo ${docTitle}…`);
    try {
      await deleteDocument(id);
      setStatus(`Removido: ${docTitle}.`);
      onSaved();
    } catch (err) {
      setError(true);
      setStatus(err instanceof Error ? err.message : "Falha ao remover.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <Card className="h-full rounded-none border border-border shadow-none sm:rounded-lg">
      <CardHeader>
        <CardTitle className="text-lg font-semibold">Documento</CardTitle>
        <CardDescription>Texto, PDF, foto ou PDF escaneado.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        <Tabs defaultValue="arquivo">
          <TabsList className="w-full sm:w-auto">
            <TabsTrigger value="arquivo" className="flex-1 sm:flex-none">
              Arquivo
            </TabsTrigger>
            <TabsTrigger value="texto" className="flex-1 sm:flex-none">
              Texto
            </TabsTrigger>
          </TabsList>

          <TabsContent value="arquivo" className="mt-4">
            <form className="space-y-4" onSubmit={handleFile}>
              <div className="space-y-2">
                <Label htmlFor="file">Arquivo</Label>
                <Input
                  ref={fileInputRef}
                  id="file"
                  type="file"
                  accept=".pdf,.txt,.md,image/*"
                  onChange={(e) => setFile(e.target.files?.[0] ?? null)}
                />
                {file ? (
                  <div className="flex flex-wrap items-center gap-2 text-sm">
                    <span className="font-medium">{file.name}</span>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      disabled={busy}
                      onClick={clearSelectedFile}
                    >
                      Remover seleção
                    </Button>
                  </div>
                ) : (
                  <p className="text-sm text-muted-foreground">Nenhum arquivo selecionado.</p>
                )}
              </div>
              <Button type="submit" disabled={busy || !file} className="w-full sm:w-auto">
                Enviar arquivo
              </Button>
            </form>
          </TabsContent>

          <TabsContent value="texto" className="mt-4">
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
                  className="min-h-36"
                />
              </div>
              <Button type="submit" disabled={busy} className="w-full sm:w-auto">
                Guardar texto
              </Button>
            </form>
          </TabsContent>
        </Tabs>

        {status ? (
          <p className={error ? "text-sm text-foreground" : "text-sm text-muted-foreground"}>
            {status}
          </p>
        ) : null}

        <div className="space-y-2 border-t border-border pt-4">
          <p className="text-sm font-semibold">Na mesa agora</p>
          {documents.length === 0 ? (
            <p className="text-sm text-muted-foreground">Nenhum documento carregado.</p>
          ) : (
            <ul className="space-y-3">
              {[...documents].reverse().map((doc) => (
                <li
                  key={doc.id}
                  className="flex flex-wrap items-center justify-between gap-2 border-b border-border pb-3 text-sm last:border-b-0 last:pb-0"
                >
                  <div className="flex min-w-0 flex-wrap items-center gap-2">
                    <span className="font-medium">{doc.title}</span>
                    <Badge variant="outline">{doc.sourceName}</Badge>
                    <span className="text-muted-foreground">{doc.chunkCount} trechos</span>
                  </div>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={busy}
                    onClick={() => handleDelete(doc.id, doc.title)}
                  >
                    Deletar
                  </Button>
                </li>
              ))}
            </ul>
          )}
        </div>
      </CardContent>
    </Card>
  );
}
