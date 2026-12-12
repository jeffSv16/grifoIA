const uploadStatus = document.getElementById("upload-status");
const answerBox = document.getElementById("answer");
const usageBox = document.getElementById("usage");

function setStatus(el, message, ok) {
  el.textContent = message;
  el.classList.toggle("ok", Boolean(ok));
  el.classList.toggle("err", ok === false);
}

async function readError(response) {
  try {
    const body = await response.json();
    return body.message || body.error || response.statusText;
  } catch {
    return response.statusText || "Falha na requisição.";
  }
}

document.getElementById("text-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const button = event.submitter;
  button.disabled = true;
  setStatus(uploadStatus, "Guardando…");
  try {
    const response = await fetch("/api/documents/text", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        title: document.getElementById("title").value.trim(),
        text: document.getElementById("text").value,
      }),
    });
    if (!response.ok) {
      throw new Error(await readError(response));
    }
    const documentBody = await response.json();
    setStatus(
      uploadStatus,
      `Guardado: ${documentBody.title} (${documentBody.chunkCount} trecho${documentBody.chunkCount === 1 ? "" : "s"}).`,
      true
    );
    event.target.reset();
    refreshUsage();
  } catch (error) {
    setStatus(uploadStatus, error.message, false);
  } finally {
    button.disabled = false;
  }
});

document.getElementById("file-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const button = event.submitter;
  button.disabled = true;
  setStatus(uploadStatus, "Enviando arquivo…");
  try {
    const file = document.getElementById("file").files[0];
    if (!file) {
      throw new Error("Escolha um arquivo.");
    }
    const body = new FormData();
    body.append("file", file);
    const response = await fetch("/api/documents/file", {
      method: "POST",
      body,
    });
    if (!response.ok) {
      throw new Error(await readError(response));
    }
    const documentBody = await response.json();
    setStatus(
      uploadStatus,
      `Arquivo guardado: ${documentBody.title} (${documentBody.chunkCount} trecho${documentBody.chunkCount === 1 ? "" : "s"}).`,
      true
    );
    event.target.reset();
    refreshUsage();
  } catch (error) {
    setStatus(uploadStatus, error.message, false);
  } finally {
    button.disabled = false;
  }
});

document.getElementById("ask-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const button = event.submitter;
  button.disabled = true;
  answerBox.hidden = true;
  try {
    const response = await fetch("/api/asks", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        question: document.getElementById("question").value.trim(),
      }),
    });
    const body = await response.json();
    if (!response.ok && !body.status) {
      throw new Error(body.message || body.error || response.statusText);
    }
    renderAnswer(body);
    refreshUsage();
  } catch (error) {
    answerBox.hidden = false;
    answerBox.innerHTML = `<h3>Erro</h3><p>${escapeHtml(error.message)}</p>`;
  } finally {
    button.disabled = false;
  }
});

function renderAnswer(body) {
  answerBox.hidden = false;
  if (body.status === "ANSWERED") {
    const citations = (body.citations || [])
      .map(
        (item) =>
          `<li><strong>${escapeHtml(item.documentTitle)}</strong>${escapeHtml(item.excerpt || "")}</li>`
      )
      .join("");
    answerBox.innerHTML = `
      <h3>Resposta</h3>
      <p>${escapeHtml(body.answer || "")}</p>
      <ul class="citations">${citations}</ul>
      <p class="usage">Provedor: ${escapeHtml(body.provider || "-")}</p>
    `;
    return;
  }
  answerBox.innerHTML = `
    <h3>${escapeHtml(body.status || "Sem resposta")}</h3>
    <p>${escapeHtml(body.message || body.reason || "Sem detalhes.")}</p>
  `;
}

async function refreshUsage() {
  try {
    const response = await fetch("/api/usage");
    if (!response.ok) {
      throw new Error(await readError(response));
    }
    const report = await response.json();
    const ceiling =
      report.tokenCeiling > 0
        ? `${report.usedTokens} / ${report.tokenCeiling} tokens no mês`
        : `${report.usedTokens} tokens no mês (teto desligado)`;
    usageBox.textContent = ceiling;
  } catch (error) {
    usageBox.textContent = error.message;
  }
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

refreshUsage();
