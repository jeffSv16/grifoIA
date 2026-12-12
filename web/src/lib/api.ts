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

async function request(input: RequestInfo, init?: RequestInit) {
  try {
    return await fetch(input, init);
  } catch {
    throw new Error("Não consegui falar com o servidor. Confira se o Grifo está rodando na porta 8080.");
  }
}

export async function saveText(title: string, text: string) {
  const response = await request("/api/documents/text", {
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
  const response = await request("/api/documents/file", { method: "POST", body });
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as StoredDocument;
}

export async function askQuestion(question: string) {
  const response = await request("/api/asks", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ question }),
  });
  return readAskOutcome(response);
}

export async function transcriptDocument() {
  const response = await request("/api/asks/transcript", { method: "POST" });
  return readAskOutcome(response);
}

async function readAskOutcome(response: Response) {
  let body: AskOutcome & { message?: string; error?: string };
  try {
    body = (await response.json()) as AskOutcome & { message?: string; error?: string };
  } catch {
    throw new Error("O servidor não respondeu. Tente enviar o arquivo de novo.");
  }
  if (!response.ok && !body.status) {
    throw new Error(body.message || body.error || response.statusText);
  }
  return body;
}

export async function fetchUsage() {
  const response = await request("/api/usage");
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as UsageReport;
}

export async function fetchHealth() {
  const response = await request("/api/health");
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as { status: string; provider: string; promptVersion: string };
}

export async function fetchDocuments() {
  const response = await request("/api/documents");
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as StoredDocument[];
}

export async function deleteDocument(id: string) {
  const response = await request(`/api/documents/${id}`, { method: "DELETE" });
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
  const response = await request("/api/asks/history");
  if (!response.ok) throw new Error(await readError(response));
  return (await response.json()) as AskHistoryEntry[];
}
