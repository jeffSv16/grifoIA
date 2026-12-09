# Grifo

Mesa de documentos. Você sobe um texto ou um PDF, faz uma pergunta, e a API só devolve a resposta se cada citação for um trecho que acabou de ser recuperado da base.

O modelo escreve. O Java decide se a resposta pode sair.

## O que esta versão faz

- Recebe texto (`POST /api/documents/text`) ou PDF/txt/md (`POST /api/documents/file`).
- Quebra o texto em trechos de até 800 caracteres.
- Recupera até 4 trechos por sobreposição de palavras.
- Com o provedor `local`, cita o melhor trecho sem chamar a rede. Serve para rodar e para os testes.
- Com o perfil `openai`, chama o `gpt-5-mini` pelo Spring AI 2.1 e exige um JSON `answer` + `citations`.
- Recusa resposta vazia, JSON ilegível, citação ausente ou citação de um id que não estava no contexto.
- Guarda em memória as últimas chamadas em `GET /api/usage`. O processo reinicia e isso some.
- Com o perfil `supabase`, documento e trecho ficam no Postgres do Supabase. A busca ainda é por palavras, lendo os trechos de lá.

Sem esse perfil, a base é em memória. Reiniciar o processo esvazia os documentos.

## O que ainda não existe

- pgvector e embedding. A busca deste corte é lexical de propósito: a trava de citação não depende do vetor.
- Claude, Gemini e Ollama. A porta `ChatPort` é o lugar deles.
- Foto e PDF escaneado. PDF sem texto selecionável é recusado.
- Teto de custo persistido e tela.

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

Uma pergunta sem palavra em comum com a base volta `NO_SOURCE` e o modelo não é chamado.

## OpenAI

A chave fica fora do Git.

```powershell
$env:OPENAI_API_KEY = "cole-a-chave"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=openai
```

O `gpt-5-mini` não recebe `temperature`. O prompt versionado é `lastro-ask-v1`.

## Supabase

A URL é a conexão direta do projeto, na porta 5432. A senha fica fora do Git. O modelo está em `.env.example`.

```powershell
$env:SUPABASE_DB_URL = "jdbc:postgresql://db.SEU_PROJETO.supabase.co:5432/postgres"
$env:SUPABASE_DB_USER = "postgres"
$env:SUPABASE_DB_PASSWORD = "a-senha"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=supabase
```

Na primeira subida o Flyway cria as tabelas `document` e `chunk`.

## Próximo corte

Gravar o embedding com `text-embedding-3-small` no pgvector e buscar por vetor. A trava de citação fica.
