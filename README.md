# Grifo

Mesa de documentos. Você sobe um texto ou um PDF, faz uma pergunta, e a API só devolve a resposta se cada citação for um trecho que acabou de ser recuperado da base.

O modelo escreve. O Java decide se a resposta pode sair.

## O que esta versão faz

- Recebe texto (`POST /api/documents/text`) ou PDF/txt/md/imagem (`POST /api/documents/file`). Remove com `DELETE /api/documents/{id}`.
- Guarda o histórico de perguntas em `data/asks.jsonl` (ou na tabela `ask_history` no Supabase). `GET /api/asks/history` lista as últimas.
- PDF com texto selecionável usa o PDFBox. PDF escaneado e foto passam pelo OCR (Tesseract, `por+eng`).
- Quebra o texto em trechos de até 800 caracteres.
- Recupera até 4 trechos. Em memória, a comparação é por palavra. No Supabase, a comparação é por vetor.
- Com o provedor `local`, cita o melhor trecho sem chamar o chat. Serve para rodar e para os testes.
- Com o perfil `openai`, o chat chama o `gpt-5-mini` pelo Spring AI 2.1 e exige um JSON `answer` + `citations`.
- Com o perfil `gemini`, o chat chama o `gemini-2.5-flash` pela mesma porta `ChatPort` e o mesmo JSON.
- Com o perfil `supabase`, cada trecho vira um embedding `text-embedding-3-small` e o pgvector devolve os mais próximos.
- Recusa resposta vazia, JSON ilegível, citação ausente ou citação de um id que não estava no contexto.
- Persiste o uso em `data/usage.jsonl` (ou na tabela `usage_entry` no Supabase). `GET /api/usage` devolve teto, tokens do mês e as últimas chamadas.
- Com `lastro.cost.token-ceiling` > 0, a pergunta é bloqueada com `COST_CEILING` quando o mês estoura o teto.

Sem o perfil `supabase`, a base de documentos é em memória. Reiniciar o processo esvazia os documentos, mas o arquivo de uso permanece.


## Como rodar

Requisito: JDK 21.

```powershell
cd lastro
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

```powershell
curl -s http://localhost:8080/api/health

curl -s -X POST http://localhost:8080/api/documents/text `
  -H "Content-Type: application/json" `
  -d "{\"title\":\"Contrato\",\"text\":\"O prazo de pagamento do contrato e de trinta dias apos a entrega.\"}"

curl -s -X POST http://localhost:8080/api/asks `
  -H "Content-Type: application/json" `
  -d "{\"question\":\"Qual e o prazo de pagamento do contrato?\"}"
```

Pergunta de visão geral (“do que se trata?”, “o pdf se trata?”) usa o documento mais recente. Se a pergunta não combina com o PDF, a resposta avisa: “Essa pergunta não faz sentido com o PDF.” Sem documento na mesa, avisa que não tem arquivo pra responder.

## OpenAI

A chave fica fora do Git.

```powershell
$env:OPENAI_API_KEY = "cole-a-chave"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=openai
```

O `gpt-5-mini` não recebe `temperature`. O prompt versionado é `lastro-ask-v3`: resposta curta, só com o que está no documento.

## Gemini

A chave fica fora do Git. A busca e a trava de citação são as mesmas.

```powershell
$env:GOOGLE_API_KEY = "cole-a-chave"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=gemini
```

O modelo é o `gemini-2.5-flash`. O prompt continua `lastro-ask-v3`.

Com documentos no Supabase e resposta pelo Gemini: `supabase,gemini`.

## Supabase

A URL é a conexão direta do projeto, na porta 5432. A senha fica fora do Git. O modelo está em `.env.example`.

```powershell
$env:OPENAI_API_KEY = "cole-a-chave"
$env:SUPABASE_DB_URL = "jdbc:postgresql://db.SEU_PROJETO.supabase.co:5432/postgres"
$env:SUPABASE_DB_USER = "postgres"
$env:SUPABASE_DB_PASSWORD = "a-senha"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=supabase"
```

Na primeira subida o Flyway cria as tabelas e a coluna `embedding`. Documento antigo, gravado antes disso, fica de fora da busca até ser enviado de novo.

O chat local cita o trecho vencedor. Para o `gpt-5-mini` escrever a resposta, ligue os dois perfis: `supabase,openai`. Para o Gemini: `supabase,gemini`.

## OCR

Requisito no host: `tesseract-ocr` com os pacotes `por` e `eng`. No Ubuntu:

```powershell
sudo apt-get install -y tesseract-ocr tesseract-ocr-por tesseract-ocr-eng
```

A pasta padrão é `/usr/share/tesseract-ocr/5/tessdata`. Dá pra apontar outra em `lastro.ocr.datapath`.

## Teto de custo

Por padrão o teto está desligado (`lastro.cost.token-ceiling=0`). Para limitar o mês:

```properties
lastro.cost.token-ceiling=200000
```

O contador soma `prompt_tokens + completion_tokens` das chamadas do mês UTC. No modo local os tokens vêm nulos e não consomem o teto.

## Tela

Frontend React + shadcn em `web/`. O build cai em `src/main/resources/static`.

```powershell
cd web
npm install
npm run build
cd ..
.\mvnw.cmd spring-boot:run
```

Com a API no ar, abre `http://localhost:8080/`. Documento, pergunta e uso ficam na mesma tela.

No desenvolvimento da UI:

```powershell
cd web
npm run dev
```

O Vite sobe em outra porta e encaminha `/api` para `http://localhost:8080`.
