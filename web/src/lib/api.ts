export type StoredDocument = {
  id: string;
  title: string;
  sourceName: string;
  characters: number;
  chunkCount: number;
  createdAt: string;
};

export type Citation = {
  chunkId: string;
  documentId: string;
  documentTitle: string;
  excerpt: string;
};

export type AskOutcome = {
  status: "ANSWERED" | "NO_SOURCE" | "REJECTED" | "COST_CEILING";
  answer?: string;
  citations?: Citation[];
  provider?: string;
  promptVersion?: string;
  reason?: string;
  message?: string;
};

export type UsageReport = {
  tokenCeiling: number;
  usedTokens: number;
  remainingTokens: number | null;
  entries: unknown[];
};

async function readError(response: Response) {
  try {
    const body = await response.json();
    return body.message || body.error || response.statusText;
  } catch {
    return response.statusText || "Falha na requisição.";
  }
}

export async function saveText(title: string, text: string) {
  const response = await fetch("/api/documents/text", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ title, text }),
  });
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as StoredDocument;
}

export async function saveFile(file: File) {
  const body = new FormData();
  body.append("file", file);
  const response = await fetch("/api/documents/file", { method: "POST", body });
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as StoredDocument;
}

export async function askQuestion(question: string) {
  const response = await fetch("/api/asks", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ question }),
  });
  const body = (await response.json()) as AskOutcome & { message?: string; error?: string };
  if (!response.ok && !body.status) {
    throw new Error(body.message || body.error || response.statusText);
  }
  return body;
}

export async function fetchUsage() {
  const response = await fetch("/api/usage");
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as UsageReport;
}

export async function fetchHealth() {
  const response = await fetch("/api/health");
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as { status: string; provider: string; promptVersion: string };
}

export async function fetchDocuments() {
  const response = await fetch("/api/documents");
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as StoredDocument[];
}

export async function deleteDocument(id: string) {
  const response = await fetch(`/api/documents/${id}`, { method: "DELETE" });
  if (!response.ok) throw new Error(await readError(response));
}

export type AskHistoryEntry = {
  at: string;
  question: string;
  status: AskOutcome["status"];
  answer?: string | null;
  provider?: string | null;
  reason?: string | null;
  message?: string | null;
};

export async function fetchAskHistory() {
  const response = await fetch("/api/asks/history");
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as AskHistoryEntry[];
}
