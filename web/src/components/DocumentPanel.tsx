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
  mobile?: boolean;
};

export function DocumentPanel({ onSaved, refreshKey, mobile = false }: DocumentPanelProps) {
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
    <Card
      className={
        mobile
          ? "min-w-0 overflow-hidden rounded-xl border border-border shadow-none"
          : "h-full min-w-0 overflow-hidden rounded-none border border-border shadow-none sm:rounded-lg"
      }
    >
      <CardHeader>
        <CardTitle className="text-base font-semibold sm:text-lg">
          {mobile ? "Enviar documento" : "Documento"}
        </CardTitle>
        <CardDescription>
          {mobile
            ? "Comece por aqui: PDF, foto ou texto. Depois vá em Pergunta."
            : "Texto, PDF, foto ou PDF escaneado."}
        </CardDescription>
      </CardHeader>
      <CardContent className="min-w-0 space-y-4">
        <Tabs defaultValue="arquivo">
          <TabsList className="grid w-full grid-cols-2 sm:inline-flex sm:w-auto">
            <TabsTrigger value="arquivo" className="px-3 sm:px-4">
              Arquivo
            </TabsTrigger>
            <TabsTrigger value="texto" className="px-3 sm:px-4">
              Texto
            </TabsTrigger>
          </TabsList>

          <TabsContent value="arquivo" className="mt-4">
            <form className="space-y-4" onSubmit={handleFile}>
              <div className="min-w-0 space-y-2">
                <Label htmlFor="file">Arquivo</Label>
                <Input
                  ref={fileInputRef}
                  id="file"
                  type="file"
                  accept=".pdf,.txt,.md,image/*"
                  className="max-w-full text-sm file:mr-2 file:max-w-[50%] file:truncate"
                  onChange={(e) => setFile(e.target.files?.[0] ?? null)}
                />
                {file ? (
                  <div className="flex min-w-0 flex-col gap-2 sm:flex-row sm:items-center">
                    <span className="min-w-0 flex-1 truncate text-sm font-medium" title={file.name}>
                      {file.name}
                    </span>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      disabled={busy}
                      className="w-full shrink-0 sm:w-auto"
                      onClick={clearSelectedFile}
                    >
                      Remover seleção
                    </Button>
                  </div>
                ) : (
                  <p className="text-sm text-muted-foreground">Nenhum arquivo selecionado.</p>
                )}
              </div>
              <Button
                type="submit"
                disabled={busy || !file}
                className={mobile ? "w-full" : "w-full sm:w-auto"}
              >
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
                  className="min-h-28 sm:min-h-36"
                />
              </div>
              <Button type="submit" disabled={busy} className="w-full sm:w-auto">
                Guardar texto
              </Button>
            </form>
          </TabsContent>
        </Tabs>

        {status ? (
          <p className={`break-words text-sm ${error ? "text-foreground" : "text-muted-foreground"}`}>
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
                  className="flex min-w-0 flex-col gap-2 border-b border-border pb-3 text-sm last:border-b-0 last:pb-0 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="flex min-w-0 flex-1 flex-col gap-1 sm:flex-row sm:flex-wrap sm:items-center sm:gap-2">
                    <span className="truncate font-medium" title={doc.title}>
                      {doc.title}
                    </span>
                    <div className="flex min-w-0 flex-wrap items-center gap-2">
                      <Badge variant="outline" className="max-w-full truncate">
                        {doc.sourceName}
                      </Badge>
                      <span className="shrink-0 text-muted-foreground">{doc.chunkCount} trechos</span>
                    </div>
                  </div>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={busy}
                    className="w-full shrink-0 sm:w-auto"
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
