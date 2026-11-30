---
name: esteira
description: Uma rodada da esteira agêntica do Naval Battle — Suporte faz a triagem de issues e feedback, PO propõe melhorias e ordena a Fila, e se nada estiver em andamento toda a Fila é implementada num lote e publicada numa versão só (Tech Lead, Dev, Release), e o QA (tarefa própria) valida o que a Play liberou. Use na tarefa agendada da esteira ou quando o John pedir "roda a esteira" ou "olha a fila".
---

# Rodada da esteira

Processo, quadro e regras: `docs/ESTEIRA.md` (ler inteiro antes). Agentes em `.claude/agents/`.
Fale em português do Brasil. Você é o orquestrador: chama cada agente com o Agent tool
(`subagent_type` = nome do agente) e passa a eles o que precisam; não faça o trabalho deles.

## Passos

0. **Manutenção diária e denúncias (#58):** `select * from public.purge_moderation();` (retenção de 12 meses), `select public.purge_activity();` (#97), `select public.purge_funnel();` (#137, 365 dias), `select public.purge_bots();` (#105, 90 dias), `select * from public.async_expire_due();` e `select * from public.purge_async();` (#140: vence as partidas por turnos com prazo passado, manda o aviso de prazo acabando e apaga as encerradas há 30 dias), `select * from public.purge_push_outbox();` (#185, 30 dias) e `select * from public.reports_pending();`
   no SQL; se houver denúncias abertas, avise o John com a lista (a skill `feedback-triage` tem o passo). Nada é aplicado sem o OK dele.
1. **Estado:** `git -C D:/sourcecode/batalha-naval fetch origin`, issues abertas e cartões do quadro
   (comandos no `docs/ESTEIRA.md`).
2. **Suporte** (`suporte`): triagem de issues novas e feedback pendente. Bug → Fila; melhoria →
   Aguardando aprovação.
3. **PO** (`po`): proposta nas melhorias novas; move para a Fila as que o John aprovou por comentário;
   ordena a Fila (P0, P1, melhorias aprovadas).
4. **Implementação**, só se nada estiver **Em andamento**:
   - **lote = toda a Fila** no início da rodada; mova todos para **Em andamento**;
   - melhoria ou bug não trivial: **Tech Lead** desenha (comentário na issue);
   - **Dev** implementa o lote num worktree só: um commit por item (`Refs #N`), e no fim um commit
     com a subida de versão, notas da Play e CHANGELOG citando todos os itens;
   - item que travar (precisa do John, permissão negada): volta para a Fila com comentário e sai do
     lote; o resto segue;
   - **Tech Lead** revisa o diff; CORRIGIR volta ao Dev (até 3 voltas; depois disso, pare e reporte);
   - APROVADO: Dev faz o push; **Release** acompanha o CI e move **todos os cartões do lote** para **Publicado**.
   - Item **Em andamento** há mais de 3 h sem commit: retome do worktree se existir, senão devolva
     à Fila com comentário.
5. **QA**: não é chamado aqui. Tem tarefa agendada própria (`esteira-qa-naval-battle`, às 7h, 12h e 18h) e é o
   único que liga os emuladores. **A rodada do QA chama o PO (`po`) para atestar cada história** a partir do relatório
   e depois o Release (`release`): promote em 20% quando todos os cartões da versão estão em **Em produção**, o PO
   atestou e o **John autorizou no chat** (o PM passa a autorização no briefing), advance para 50% e 100% (≥ 24 h do *Published*, vitals
   OK), halt automático se houver pico de falhas; comentário "Produção: N%" em cada issue. Ver
   `docs/ESTEIRA.md` → Produção e liberação gradual.
6. **Relatório** (resposta final, curta): triagem feita, item publicado (versão), o que está
   aguardando o John (melhorias para aprovar, decisões, e `promote`/`advance` pendente do OK do John: versionCode N, próxima fração, condições já cumpridas: QA, PO, 24 h, vitals). Rodada sem nada novo: uma linha.

## Modelo e esforço por demanda (#76)

O `model` do cabeçalho do agente é só o padrão: **em toda delegação o PM escolhe `model` e `effort` pela
complexidade** (parâmetros da ferramenta Agent) e os informa no briefing. Detalhes e exemplos em
`docs/ESTEIRA.md` → Modelo e esforço por demanda.

- Trivial com conferência objetiva (texto, curl/grep/SQL, abrir issue por modelo, triagem simples): `haiku`, esforço baixo.
- Rotina (funcionalidade em código conhecido, revisão de diff pequeno, QA visual): `sonnet`, esforço médio (padrão).
- Complexa ou arriscada (desenho técnico novo, segurança, bug de causa desconhecida, multiarquivo): `opus`, esforço alto,
  só `tech-lead` e `dev` quando necessário.
- Haiku só onde o resultado se confere por teste; falhou, sobe um degrau. Revisão de diff do Tech Lead em `sonnet`;
  `opus` só para desenho e segurança. A edição vai ao `dev`, com revisão do `tech-lead`.

## Limites

- Um lote por rodada (uma versão). Nunca dois ao mesmo tempo.
- Nunca: aprovar feedback, mover melhoria para a Fila sem aprovação do John, mexer em
  `.github/workflows`, adicionar dependência, digitar senha ou mudar secrets. O Release só dispara
  `promote`/`advance` e mexe em flags de produção com o OK explícito do John; `halt` por ALARME/P0 é exceção protetora
  (faz e avisa depois).
- Algo que precisa do John (decisão, permissão negada, CI quebrado 3 vezes): pare o item, comente na
  issue e diga no relatório.
